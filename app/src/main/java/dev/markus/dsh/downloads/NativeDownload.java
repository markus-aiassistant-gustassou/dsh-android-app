package dev.markus.dsh.downloads;

import dev.markus.dsh.R;

import android.app.DownloadManager;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.net.Uri;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.MediaStore;
import android.util.Base64;
import android.webkit.CookieManager;
import android.widget.Toast;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import dev.markus.dsh.connection.ServerRules;
import dev.markus.dsh.notifications.NotificationCenter;




/**
 * Downloads nativos: DownloadManager para HTTP e gravação em blocos para
 * endereços blob e data.
 */
public final class NativeDownload {

    private static final int MAX_SESSIONS = 5;

    private static final String FOLDER = "DSH";

    private static final class Session {
        final String token;
        final String name;
        final String mime;
        final File temp;
        FileOutputStream output;
        long written;
        final long expectedSize;
        long lastActivityMs;

        Session(String token, String name, String mime, File temp, FileOutputStream output,
                long expectedSize) {
            this.token = token;
            this.name = name;
            this.mime = mime;
            this.temp = temp;
            this.output = output;
            this.expectedSize = expectedSize;
            this.lastActivityMs = SystemClock.elapsedRealtime();
        }
    }

    private final Context context;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Map<String, Session> sessions = new HashMap<>();
    private final Set<String> finishingTemps = new HashSet<>();
    private final File workDir;
    private final ExecutorService ioExecutor = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "dsh-blob-save");
        thread.setDaemon(true);
        return thread;
    });
    private final Runnable idleSweep = this::expireIdleSessions;

    public NativeDownload(Context context) {
        this.context = context.getApplicationContext();
        this.workDir = new File(this.context.getCacheDir(), "downloads");
        try {
            ioExecutor.execute(this::cleanupOrphanTemps);
        } catch (RejectedExecutionException ignored) {
            // Sem executor não há download de blob nesta instância.
        }
    }

    public void startHttp(String url, String userAgent, String contentDisposition,
                   String mimeType, String preferredName, String user, String pass,
                   boolean sameServer) {
        try {
            String concreteMime = DownloadRules.concreteMime(mimeType);
            String name = preferredName == null || preferredName.isEmpty()
                    ? DownloadRules.suggestName(url, contentDisposition, concreteMime)
                    : DownloadRules.suggestNameForFile(
                            preferredName, contentDisposition, concreteMime);
            DownloadManager.Request request = new DownloadManager.Request(Uri.parse(url));
            request.setDestinationInExternalPublicDir(
                    Environment.DIRECTORY_DOWNLOADS, FOLDER + "/" + name);
            request.setNotificationVisibility(
                    DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            request.setTitle(name);
            if (!concreteMime.isEmpty()) {
                request.setMimeType(concreteMime);
            }
            if (sameServer) {
                String authorization = ServerRules.optionalAuthorization(user, pass);
                if (!authorization.isEmpty()) {
                    request.addRequestHeader("Authorization",
                            authorization);
                }
                String cookie = CookieManager.getInstance().getCookie(url);
                if (cookie != null && !cookie.isEmpty()) {
                    request.addRequestHeader("Cookie", cookie);
                }
            }
            if (userAgent != null && !userAgent.isEmpty()) {
                request.addRequestHeader("User-Agent", userAgent);
            }
            DownloadManager manager =
                    (DownloadManager) context.getSystemService(Context.DOWNLOAD_SERVICE);
            if (manager == null) {
                toast(R.string.download_failed);
                return;
            }
            manager.enqueue(request);
            toast(R.string.download_started);
        } catch (Exception error) {
            toast(R.string.download_failed);
        }
    }

    public synchronized boolean startBlob(String token, String name, String mime, long size) {
        if (!validToken(token) || !DownloadRules.isAllowedBlobSize(size)) {
            return false;
        }
        expireIdleSessions();
        if (sessions.containsKey(token)
                || finishingTemps.contains(token + ".tmp")) {
            return false;
        }
        if (sessions.size() >= MAX_SESSIONS) {
            return false;
        }
        try {
            if (!workDir.exists() && !workDir.mkdirs()) {
                return false;
            }
            String safeName = DownloadRules.suggestNameForFile(name, null, mime);
            String concreteMime = DownloadRules.concreteMime(mime);
            String safeMime = concreteMime.isEmpty()
                    ? "application/octet-stream" : concreteMime;
            File temp = new File(workDir, token + ".tmp");
            FileOutputStream output = new FileOutputStream(temp);
            sessions.put(token, new Session(token, safeName, safeMime, temp, output, size));
            ActiveTempRegistry.register(temp.getAbsolutePath());
            scheduleIdleSweepLocked();
            return true;
        } catch (Exception error) {
            return false;
        }
    }

    public synchronized boolean appendBlob(String token, String base64) {
        expireIdleSessions();
        Session session = token == null ? null : sessions.get(token);
        if (session == null || base64 == null) {
            return false;
        }
        try {
            byte[] bytes = Base64.decode(base64, Base64.DEFAULT);
            if (session.written + bytes.length > DownloadRules.MAX_BLOB_BYTES) {
                dispose(session);
                sessions.remove(token);
                scheduleIdleSweepLocked();
                toast(R.string.download_too_large);
                return false;
            }
            session.output.write(bytes);
            session.written += bytes.length;
            session.lastActivityMs = SystemClock.elapsedRealtime();
            scheduleIdleSweepLocked();
            return true;
        } catch (Exception error) {
            dispose(session);
            sessions.remove(token);
            scheduleIdleSweepLocked();
            return false;
        }
    }

    public boolean finishBlob(String token) {
        Session session;
        boolean sizeMatches;
        synchronized (this) {
            expireIdleSessions();
            session = token == null ? null : sessions.remove(token);
            if (session == null) {
                return false;
            }
            sizeMatches = DownloadRules.matchesDeclaredSize(
                    session.expectedSize, session.written);
            finishingTemps.add(session.temp.getName());
            ActiveTempRegistry.register(session.temp.getAbsolutePath());
            scheduleIdleSweepLocked();
            try {
                if (session.output != null) {
                    session.output.close();
                    session.output = null;
                }
            } catch (Exception ignored) {
                // A cópia abaixo ainda pode aproveitar o que foi gravado.
            }
        }
        if (!sizeMatches) {
            // Total escrito diferente do declarado no início: a página pode
            // ter sido interrompida no meio. Nada vai para Downloads/DSH.
            synchronized (this) {
                finishingTemps.remove(session.temp.getName());
            }
            //noinspection ResultOfMethodCallIgnored
            session.temp.delete();
            ActiveTempRegistry.clear(session.temp.getAbsolutePath());
            toast(R.string.download_failed);
            return false;
        }
        // A sessão já saiu do mapa: nenhum appendBlob a alcança mais. A cópia
        // para o MediaStore roda em segundo plano para não prender a thread
        // da ponte JavaScript, que pode levar até 100 MB. O true abaixo só
        // confirma que a cópia foi enfileirada: se o saveFinished falhar, o
        // JavaScript já recebeu ok e o aviso ao usuário é o Toast daqui.
        try {
            ioExecutor.execute(() -> {
                Uri savedUri = null;
                try {
                    savedUri = saveFinished(session.temp, session.name, session.mime);
                } catch (Exception error) {
                    savedUri = null;
                } finally {
                    //noinspection ResultOfMethodCallIgnored
                    session.temp.delete();
                    ActiveTempRegistry.clear(session.temp.getAbsolutePath());
                    synchronized (NativeDownload.this) {
                        finishingTemps.remove(session.temp.getName());
                    }
                }
                if (savedUri == null) {
                    toast(R.string.download_blob_failed);
                } else if (!NotificationCenter.notifyDownloadSaved(
                        context, savedUri, session.name, session.mime)) {
                    toastMessage(context.getString(R.string.download_saved, session.name));
                }
            });
            return true;
        } catch (RejectedExecutionException error) {
            synchronized (this) {
                finishingTemps.remove(session.temp.getName());
            }
            //noinspection ResultOfMethodCallIgnored
            session.temp.delete();
            ActiveTempRegistry.clear(session.temp.getAbsolutePath());
            return false;
        }
    }

    public synchronized void cancelBlob(String token) {
        Session session = token == null ? null : sessions.remove(token);
        if (session != null) {
            dispose(session);
        }
        scheduleIdleSweepLocked();
    }

    public void failedBlob(String token) {
        cancelBlob(token);
        toast(R.string.download_blob_failed);
    }

    public void shutdown() {
        List<Session> pending;
        synchronized (this) {
            pending = new ArrayList<>(sessions.values());
            sessions.clear();
            main.removeCallbacks(idleSweep);
        }
        for (Session session : pending) {
            dispose(session);
        }
        ioExecutor.shutdown();
    }

    private synchronized void expireIdleSessions() {
        long now = SystemClock.elapsedRealtime();
        Iterator<Map.Entry<String, Session>> iterator = sessions.entrySet().iterator();
        while (iterator.hasNext()) {
            Session session = iterator.next().getValue();
            if (DownloadRules.isBlobSessionExpired(session.lastActivityMs, now)) {
                iterator.remove();
                dispose(session);
            }
        }
        scheduleIdleSweepLocked();
    }

    private void scheduleIdleSweepLocked() {
        main.removeCallbacks(idleSweep);
        if (sessions.isEmpty()) {
            return;
        }
        long now = SystemClock.elapsedRealtime();
        long next = Long.MAX_VALUE;
        for (Session session : sessions.values()) {
            long expiry = session.lastActivityMs
                    + DownloadRules.BLOB_SESSION_IDLE_MS;
            if (expiry < next) {
                next = expiry;
            }
        }
        long delay = Math.max(1L, next - now);
        main.postDelayed(idleSweep, delay);
    }

    private void cleanupOrphanTemps() {
        try {
            File[] files = workDir.listFiles();
            if (files == null) {
                return;
            }
            synchronized (this) {
                for (File file : files) {
                    if (file == null || !file.isFile()) {
                        continue;
                    }
                    String name = file.getName();
                    if (!name.endsWith(".tmp") || isActiveTempLocked(file, name)) {
                        continue;
                    }
                    try {
                        //noinspection ResultOfMethodCallIgnored
                        file.delete();
                    } catch (Exception ignored) {
                        // Limpeza é melhor esforço.
                    }
                }
            }
        } catch (Exception ignored) {
            // Falha ao varrer a pasta não pode afetar downloads novos.
        }
    }

    private boolean isActiveTempLocked(File file, String name) {
        if (ActiveTempRegistry.isActive(file.getAbsolutePath())) {
            return true;
        }
        if (finishingTemps.contains(name)) {
            return true;
        }
        for (Session session : sessions.values()) {
            if (session.temp != null && session.temp.equals(file)) {
                return true;
            }
        }
        return false;
    }

    private Uri saveFinished(File temp, String name, String mime) throws IOException {
        ContentResolver resolver = context.getContentResolver();
        ContentValues values = new ContentValues();
        values.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
        values.put(MediaStore.MediaColumns.MIME_TYPE, mime);
        values.put(MediaStore.MediaColumns.RELATIVE_PATH,
                Environment.DIRECTORY_DOWNLOADS + "/" + FOLDER);
        values.put(MediaStore.MediaColumns.IS_PENDING, 1);
        Uri uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
        if (uri == null) {
            return null;
        }
        try (InputStream input = new FileInputStream(temp);
             OutputStream output = resolver.openOutputStream(uri)) {
            if (output == null) {
                throw new IOException("sem fluxo de saída");
            }
            copy(input, output);
        } catch (Exception error) {
            resolver.delete(uri, null, null);
            return null;
        }
        ContentValues done = new ContentValues();
        done.put(MediaStore.MediaColumns.IS_PENDING, 0);
        try {
            if (resolver.update(uri, done, null, null) <= 0) {
                throw new IOException("pendência não removida");
            }
        } catch (Exception error) {
            try {
                resolver.delete(uri, null, null);
            } catch (Exception ignored) {
                // A entrada pendente não pôde ser removida; não há mais o que fazer.
            }
            return null;
        }
        return uri;
    }

    private void dispose(Session session) {
        try {
            if (session.output != null) {
                session.output.close();
            }
        } catch (Exception ignored) {
            // Arquivo temporário será removido de qualquer forma.
        }
        //noinspection ResultOfMethodCallIgnored
        session.temp.delete();
        ActiveTempRegistry.clear(session.temp.getAbsolutePath());
    }

    private static void copy(InputStream input, OutputStream output) throws IOException {
        byte[] buffer = new byte[16 * 1024];
        int read;
        while ((read = input.read(buffer)) >= 0) {
            output.write(buffer, 0, read);
        }
    }

    private static boolean validToken(String token) {
        return token != null && !token.isEmpty() && token.length() <= 64
                && token.matches("[A-Za-z0-9_-]+");
    }

    private void toast(int resId) {
        toastMessage(context.getString(resId));
    }

    private void toastMessage(String message) {
        main.post(() -> Toast.makeText(context, message, Toast.LENGTH_SHORT).show());
    }
}
