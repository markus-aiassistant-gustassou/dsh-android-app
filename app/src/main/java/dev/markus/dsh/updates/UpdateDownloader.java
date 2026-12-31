package dev.markus.dsh.updates;

import dev.markus.dsh.R;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.util.Locale;




/**
 * Baixa e valida o APK da atualização em uma thread de trabalho.
 */
public final class UpdateDownloader {

    static final long STALE_UPDATE_MS = 24L * 60L * 60L * 1000L;
    static final long MAX_APK_BYTES = 150L * 1024L * 1024L;
    static final int MAX_REDIRECTS = 5;

    static boolean exceedsSizeLimit(long readTotal, long declaredSize) {
        if (readTotal > MAX_APK_BYTES) {
            return true;
        }
        return declaredSize > 0L && readTotal > declaredSize;
    }

    interface Listener {
        void onProgress(int percent);

        void onComplete(File file);

        void onError(int messageRes);
    }

    static final class Task {
        private volatile boolean cancelled;
        private volatile HttpURLConnection connection;

        void cancel() {
            cancelled = true;
            HttpURLConnection current = connection;
            if (current != null) {
                current.disconnect();
            }
        }

        boolean isCancelled() {
            return cancelled;
        }
    }

    private UpdateDownloader() {
    }

    static Task start(Context context, UpdateRelease release, Listener listener) {
        Context app = context.getApplicationContext();
        Task task = new Task();
        Handler main = new Handler(Looper.getMainLooper());
        new Thread(() -> download(app, release, task, main, listener),
                "dsh-update-download").start();
        return task;
    }

    static String resolveAllowedRedirect(String currentUrl, String location) {
        if (currentUrl == null || location == null || location.trim().isEmpty()) {
            return null;
        }
        try {
            URL base = new URL(currentUrl);
            URL next = new URL(base, location.trim());
            String candidate = next.toString();
            return UpdateAssetSelector.isAllowedRedirectUrl(candidate) ? candidate : null;
        } catch (Exception ignored) {
            return null;
        }
    }

    static File resolveUpdateFile(File updatesDir, String path) {
        if (updatesDir == null || path == null || path.isEmpty()) {
            return null;
        }
        try {
            File root = updatesDir.getCanonicalFile();
            File candidate = new File(path).getCanonicalFile();
            String prefix = root.getPath().endsWith(File.separator)
                    ? root.getPath() : root.getPath() + File.separator;
            if (!candidate.getPath().startsWith(prefix) || !candidate.isFile()) {
                return null;
            }
            return candidate;
        } catch (Exception ignored) {
            return null;
        }
    }

    private static void download(Context context, UpdateRelease release, Task task,
                                 Handler main, Listener listener) {
        File directory = new File(context.getCacheDir(), "updates");
        if (!directory.exists() && !directory.mkdirs()) {
            post(main, task, () -> listener.onError(R.string.update_error_download));
            return;
        }
        cleanup(directory, System.currentTimeMillis());
        File target = new File(directory, fileName(release.version, System.nanoTime()));
        HttpURLConnection connection = null;
        InputStream input = null;
        FileOutputStream output = null;
        try {
            if (task.isCancelled()) {
                return;
            }
            String targetUrl = release.asset.url;
            int redirects = 0;
            while (true) {
                if (task.isCancelled()) {
                    delete(target);
                    return;
                }
                if (!UpdateAssetSelector.isAllowedRedirectUrl(targetUrl)) {
                    throw new IllegalStateException("redirect nao permitido");
                }
                connection = (HttpURLConnection) new URL(targetUrl).openConnection();
                task.connection = connection;
                if (task.isCancelled()) {
                    delete(target);
                    return;
                }
                connection.setInstanceFollowRedirects(false);
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(30000);
                connection.setRequestProperty("User-Agent", "DSH-Android");
                int status = connection.getResponseCode();
                if (task.isCancelled()) {
                    delete(target);
                    return;
                }
                if (status >= 300 && status < 400) {
                    String location = connection.getHeaderField("Location");
                    String next = resolveAllowedRedirect(targetUrl, location);
                    connection.disconnect();
                    connection = null;
                    task.connection = null;
                    if (next == null) {
                        throw new IllegalStateException("redirect nao permitido");
                    }
                    redirects++;
                    if (redirects > MAX_REDIRECTS) {
                        throw new IllegalStateException("redirects demais");
                    }
                    targetUrl = next;
                    continue;
                }
                if (status < 200 || status >= 300) {
                    throw new IllegalStateException("HTTP " + status);
                }
                if (!UpdateAssetSelector.isAllowedRedirectUrl(
                        connection.getURL().toString())) {
                    throw new IllegalStateException("redirect nao permitido");
                }
                break;
            }
            long total = release.asset.size > 0
                    ? release.asset.size : connection.getContentLengthLong();
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            input = connection.getInputStream();
            output = new FileOutputStream(target);
            byte[] buffer = new byte[8192];
            long readTotal = 0L;
            int lastPercent = -2;
            int read;
            while ((read = input.read(buffer)) >= 0) {
                if (task.isCancelled()) {
                    delete(target);
                    return;
                }
                readTotal += read;
                if (exceedsSizeLimit(readTotal, release.asset.size)) {
                    delete(target);
                    post(main, task,
                            () -> listener.onError(R.string.update_error_length));
                    return;
                }
                output.write(buffer, 0, read);
                digest.update(buffer, 0, read);
                int percent = total > 0
                        ? (int) Math.min(100L, readTotal * 100L / total)
                        : -1;
                if (percent != lastPercent) {
                    lastPercent = percent;
                    post(main, task, () -> listener.onProgress(percent));
                }
            }
            output.flush();
            output.close();
            output = null;
            if (task.isCancelled()) {
                delete(target);
                return;
            }
            if (release.asset.size > 0 && readTotal != release.asset.size) {
                delete(target);
                post(main, task, () -> listener.onError(R.string.update_error_length));
                return;
            }
            String actual = hex(digest.digest());
            if (release.asset.sha256 != null
                    && !release.asset.sha256.equalsIgnoreCase(actual)) {
                delete(target);
                post(main, task, () -> listener.onError(R.string.update_error_digest));
                return;
            }
            int verification = ApkUpdateVerifier.verify(context, target);
            if (verification != 0) {
                delete(target);
                post(main, task, () -> listener.onError(verification));
                return;
            }
            if (task.isCancelled()) {
                delete(target);
                return;
            }
            main.post(() -> {
                if (task.isCancelled()) {
                    delete(target);
                } else {
                    listener.onComplete(target);
                }
            });
        } catch (Exception error) {
            delete(target);
            if (!task.isCancelled()) {
                post(main, task, () -> listener.onError(R.string.update_error_download));
            }
        } finally {
            if (input != null) {
                try {
                    input.close();
                } catch (Exception ignored) {
                    // O arquivo parcial é apagado no catch.
                }
            }
            if (output != null) {
                try {
                    output.close();
                } catch (Exception ignored) {
                    // O arquivo parcial é apagado no catch.
                }
            }
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private static void post(Handler main, Task task, Runnable action) {
        main.post(() -> {
            if (task.isCancelled()) return;
            action.run();
        });
    }

    static String fileName(String version, long nonce) {
        String safe = version == null ? "" : version.replaceAll("[^A-Za-z0-9._-]", "_");
        if (safe.isEmpty()) {
            safe = "update";
        }
        return "dsh-update-" + safe + "-" + nonce + ".apk";
    }

    static boolean isStale(long lastModified, long now) {
        return lastModified <= 0L || now > lastModified
                && now - lastModified >= STALE_UPDATE_MS;
    }

    private static void cleanup(File directory, long now) {
        File[] files = directory.listFiles();
        if (files == null) {
            return;
        }
        for (File file : files) {
            if (file.isFile() && file.getName().startsWith("dsh-update-")
                    && isStale(file.lastModified(), now)) {
                delete(file);
            }
        }
    }

    private static void delete(File file) {
        try {
            if (file.exists()) {
                file.delete();
            }
        } catch (Exception ignored) {
            // O arquivo pode estar aberto em outro processo.
        }
    }

    private static String hex(byte[] bytes) {
        StringBuilder builder = new StringBuilder(bytes.length * 2);
        for (byte value : bytes) {
            builder.append(String.format(Locale.ROOT, "%02x", value & 0xff));
        }
        return builder.toString();
    }
}
