package dev.markus.dsh.updates;

import dev.markus.dsh.R;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.os.Handler;
import android.os.Looper;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;





/**
 * Consulta a release estável mais nova no GitHub e escolhe o APK Android.
 */
public final class UpdateChecker {

    private static volatile String installedVersionCache;

    static final String RELEASES_URL =
            "https://github.com/markus-aiassistant-gustassou/dsh-android-app/releases";
    private static final String API_URL =
            "https://api.github.com/repos/markus-aiassistant-gustassou/"
                    + "dsh-android-app/releases/latest";
    private static final int MAX_RESPONSE_BYTES = 1024 * 1024;

    interface Callback {
        void onUpdate(UpdateRelease release);

        void onUpToDate(String currentVersion);

        void onError(int messageRes);
    }

    public static final class Task {
        private volatile boolean cancelled;
        private volatile HttpURLConnection connection;

        public void cancel() {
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

    private static final class CheckException extends Exception {
        final int messageRes;

        CheckException(int messageRes) {
            this.messageRes = messageRes;
        }
    }

    private UpdateChecker() {
    }

    static Task check(Context context, Callback callback) {
        Context app = context.getApplicationContext();
        Handler main = new Handler(Looper.getMainLooper());
        Task task = new Task();
        Thread thread = new Thread(() -> {
            try {
                String current = installedVersion(app);
                UpdateRelease release = fetch(app, current, task);
                main.post(() -> {
                    if (task.isCancelled()) {
                        return;
                    }
                    if (release == null) {
                        callback.onUpToDate(current);
                    } else {
                        callback.onUpdate(release);
                    }
                });
            } catch (CheckException error) {
                main.post(() -> {
                    if (!task.isCancelled()) {
                        callback.onError(error.messageRes);
                    }
                });
            } catch (Exception error) {
                main.post(() -> {
                    if (!task.isCancelled()) {
                        callback.onError(R.string.update_check_failed);
                    }
                });
            }
        }, "dsh-update-check");
        thread.setDaemon(true);
        thread.start();
        return task;
    }

    /**
     * Devolve null quando a versão instalada já está atualizada.
     */
    private static UpdateRelease fetch(Context context, String currentVersion, Task task)
            throws Exception {
        HttpURLConnection connection = null;
        try {
            if (task.isCancelled()) {
                return null;
            }
            connection = (HttpURLConnection) new URL(API_URL).openConnection();
            task.connection = connection;
            if (task.isCancelled()) {
                return null;
            }
            connection.setConnectTimeout(10000);
            connection.setReadTimeout(20000);
            connection.setInstanceFollowRedirects(false);
            connection.setRequestProperty("Accept", "application/vnd.github+json");
            connection.setRequestProperty("X-GitHub-Api-Version", "2022-11-28");
            connection.setRequestProperty("User-Agent", "DSH-Android/" + currentVersion);
            String storedEtag = UpdateNoticeStore.etag(context);
            String available = UpdateNoticeStore.availableVersion(context);
            boolean hasCachedRelease = !available.isEmpty()
                    && UpdateNoticeManager.cachedReleaseFor(context) != null;
            if (UpdateNoticeRules.shouldSendEtag(storedEtag, available, hasCachedRelease)) {
                connection.setRequestProperty("If-None-Match", storedEtag);
            }
            int status = connection.getResponseCode();
            if (task.isCancelled()) {
                return null;
            }
            if (status == 304) {
                UpdateNoticeRules.NotModifiedAction action =
                        UpdateNoticeRules.actionOnNotModified(available, hasCachedRelease);
                if (action == UpdateNoticeRules.NotModifiedAction.USE_CACHED_RELEASE) {
                    UpdateRelease cached = UpdateNoticeManager.cachedReleaseFor(context);
                    if (cached != null) {
                        return cached;
                    }
                    throw new CheckException(R.string.update_check_failed);
                }
                if (action == UpdateNoticeRules.NotModifiedAction.FAIL) {
                    throw new CheckException(R.string.update_check_failed);
                }
                return null;
            }
            if (status < 200 || status >= 300) {
                throw new CheckException(R.string.update_check_failed);
            }
            String responseEtag = connection.getHeaderField("ETag");
            String body = readBody(connection.getInputStream());
            JSONObject json = new JSONObject(body);
            if (json.optBoolean("draft") || json.optBoolean("prerelease")) {
                throw new CheckException(R.string.update_check_failed);
            }
            String tag = json.optString("tag_name", "");
            String version;
            try {
                version = UpdateVersion.normalize(tag);
            } catch (IllegalArgumentException error) {
                throw new CheckException(R.string.update_check_failed);
            }
            String releaseUrl = safeReleaseUrl(json.optString("html_url"));
            if (!UpdateVersion.isNewer(version, currentVersion)) {
                persistEtag(context, responseEtag);
                return null;
            }
            List<UpdateAsset> assets = readAssets(json.optJSONArray("assets"));
            UpdateAsset asset = UpdateAssetSelector.find(
                    version, assets, isDebugBuild(context));
            if (asset == null) {
                throw new CheckException(R.string.update_release_missing);
            }
            persistEtag(context, responseEtag);
            return new UpdateRelease(version, tag, json.optString("body", ""),
                    releaseUrl, asset);
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    /**
     * O ETag só é persistido depois que a resposta foi validada e já há um
     * desfecho: gravar antes faria o próximo check receber 304 de uma
     * resposta que nunca foi aceita e responder "já está atualizado".
     */
    private static void persistEtag(Context context, String responseEtag) {
        if (responseEtag != null && !responseEtag.isEmpty()) {
            UpdateNoticeStore.setEtag(context, responseEtag);
        }
    }

    private static List<UpdateAsset> readAssets(JSONArray array) {
        List<UpdateAsset> assets = new ArrayList<>();
        if (array == null) {
            return assets;
        }
        for (int index = 0; index < array.length(); index++) {
            JSONObject item = array.optJSONObject(index);
            if (item == null) {
                continue;
            }
            assets.add(new UpdateAsset(
                    item.optString("name", ""),
                    item.optString("browser_download_url", ""),
                    item.optLong("size", 0L),
                    UpdateAssetSelector.normalizeDigest(item.optString("digest", ""))));
        }
        return assets;
    }

    private static String safeReleaseUrl(String raw) {
        if (raw != null && raw.startsWith(
                "https://github.com/markus-aiassistant-gustassou/dsh-android-app/releases/")) {
            return raw;
        }
        return RELEASES_URL;
    }

    private static boolean isDebugBuild(Context context) {
        ApplicationInfo info = context.getApplicationInfo();
        return info != null
                && (info.flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0;
    }

    private static String readBody(InputStream input) throws Exception {
        try (InputStream stream = input;
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[8192];
            int read;
            int total = 0;
            while ((read = stream.read(buffer)) >= 0) {
                total += read;
                if (total > MAX_RESPONSE_BYTES) {
                    throw new CheckException(R.string.update_check_failed);
                }
                output.write(buffer, 0, read);
            }
            return output.toString(StandardCharsets.UTF_8.name());
        }
    }

    static String installedVersion(Context context) {
        String cached = installedVersionCache;
        if (cached != null) {
            return cached;
        }
        try {
            PackageInfo info = context.getPackageManager()
                    .getPackageInfo(context.getPackageName(), 0);
            String version = info.versionName == null ? "0" : info.versionName;
            installedVersionCache = version;
            return version;
        } catch (Exception ignored) {
            return "0";
        }
    }
}
