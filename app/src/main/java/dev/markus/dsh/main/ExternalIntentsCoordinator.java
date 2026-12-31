package dev.markus.dsh.main;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.OpenableColumns;
import android.speech.RecognizerIntent;
import android.util.Base64;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.webkit.MimeTypeMap;
import androidx.core.content.FileProvider;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.RandomAccessFile;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import dev.markus.dsh.R;
import dev.markus.dsh.DshApp;
import dev.markus.dsh.config.AppModules;
import dev.markus.dsh.config.ModuleId;
import dev.markus.dsh.downloads.DownloadRules;
import dev.markus.dsh.integrations.AppShortcuts;
import dev.markus.dsh.integrations.ShareRules;
import dev.markus.dsh.integrations.VoiceRules;
import dev.markus.dsh.notifications.NotificationCenter;
import dev.markus.dsh.notifications.NotificationRules;
import dev.markus.dsh.web.PageScripts;

/**
 * Intenções externas da tela principal: compartilhamento, atalhos, respostas
 * de aprovação e de notificação, voz e seleção de arquivos do WebView.
 */
final class ExternalIntentsCoordinator {

    interface Host {
        WebView webView();

        PageScripts pageScripts();

        boolean isPageLoaded();

        boolean isRendererGone();

        boolean isErrorVisible();

        boolean isSameServer(Uri uri);

        boolean isActivityResumed();

        boolean isNotifyServiceStarted();

        void openSettings();

        void reloadPage();

        void toast(String message);
    }

    private static final int REQ_FILE = 1001;
    private static final int REQ_VOICE = 1005;
    private static final String SHARE_FOLDER = "share_inbox";

    private static final class SharedFile {
        final File file;
        final String name;
        final String mime;
        final long size;

        SharedFile(File file, String name, String mime, long size) {
            this.file = file;
            this.name = name;
            this.mime = mime;
            this.size = size;
        }
    }

    private static final class CopyTooLargeException extends Exception {
    }

    private static final class UnsupportedShareException extends Exception {
    }

    private static final long RETENTION_TTL_MS = 5L * 60L * 1000L;
    private static final Object RETAINED_LOCK = new Object();
    private static RetainedIntents retainedIntents;

    private static final class RetainedIntents {
        final long createdAtMs = SystemClock.elapsedRealtime();
        final String shareText;
        final String shortcut;
        final String approvalId;
        final String approvalDecision;
        final String replyKind;
        final String replyId;
        final String replyText;
        final File inboxDir;
        final List<SharedFile> shareFiles;
        final List<Uri> shareUris;
        final String shareFallbackMime;

        RetainedIntents(String shareText, String shortcut,
                        String approvalId, String approvalDecision,
                        String replyKind, String replyId, String replyText,
                        File inboxDir, List<SharedFile> shareFiles,
                        List<Uri> shareUris, String shareFallbackMime) {
            this.shareText = shareText;
            this.shortcut = shortcut;
            this.approvalId = approvalId;
            this.approvalDecision = approvalDecision;
            this.replyKind = replyKind;
            this.replyId = replyId;
            this.replyText = replyText;
            this.inboxDir = inboxDir;
            this.shareFiles = shareFiles == null
                    ? new ArrayList<>() : new ArrayList<>(shareFiles);
            this.shareUris = shareUris == null
                    ? new ArrayList<>() : new ArrayList<>(shareUris);
            this.shareFallbackMime = shareFallbackMime;
        }

        boolean isEmpty() {
            return (shareText == null || shareText.isEmpty())
                    && (shortcut == null || shortcut.isEmpty())
                    && (approvalId == null || approvalId.isEmpty())
                    && (replyText == null || replyText.isEmpty())
                    && shareFiles.isEmpty() && shareUris.isEmpty();
        }
    }

    private final Activity activity;
    private final Host host;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService ioExecutor = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "dsh-share-files");
        thread.setDaemon(true);
        return thread;
    });
    private String pendingShareText;
    private String pendingShortcut;
    private String pendingApprovalId;
    private String pendingApprovalDecision;
    private String pendingReplyKind;
    private String pendingReplyId;
    private String pendingReplyText;
    private final WebActionRetrier shareRetrier = new WebActionRetrier();
    private final WebActionRetrier approvalRetrier = new WebActionRetrier();
    private final WebActionRetrier replyRetrier = new WebActionRetrier();
    private final WebActionRetrier newChatRetrier = new WebActionRetrier();
    private ValueCallback<Uri[]> fileCallback;
    private boolean resumeForReplyPending;
    private boolean resumeForApprovalPending;
    private String activeReplyAttemptId;
    private long replyAttemptSeq;

    private final List<SharedFile> pendingShareFiles = new ArrayList<>();
    private final List<SharedFile> activeTransferFiles = new ArrayList<>();
    private List<Uri> shareSourceUris = new ArrayList<>();
    private String shareFallbackMime;
    private File shareInboxDir;
    private int shareGeneration;
    private Future<?> shareTask;
    private boolean transferActive;
    private boolean transferFileBegun;
    private int transferIndex;
    private long transferOffset;
    private String transferToken;
    private volatile RandomAccessFile transferInput;
    private Uri[] fallbackChooserUris;

    ExternalIntentsCoordinator(Activity activity, Host host) {
        this(activity, host, null);
    }

    ExternalIntentsCoordinator(Activity activity, Host host, Bundle restoredState) {
        this.activity = activity;
        this.host = host;
        restoreRetained();
        restoreState(restoredState);
        sweepOrphanInbox();
    }

    private static final String STATE_SHARE_TEXT = "ext.shareText";
    private static final String STATE_SHORTCUT = "ext.shortcut";
    private static final String STATE_APPROVAL_ID = "ext.approvalId";
    private static final String STATE_APPROVAL_DECISION = "ext.approvalDecision";
    private static final String STATE_REPLY_KIND = "ext.replyKind";
    private static final String STATE_REPLY_ID = "ext.replyId";
    private static final String STATE_REPLY_TEXT = "ext.replyText";
    private static final String STATE_FALLBACK_MIME = "ext.fallbackMime";
    private static final String STATE_INBOX_DIR = "ext.inboxDir";
    private static final String STATE_SHARE_URIS = "ext.shareUris";
    private static final String STATE_FILE_PATHS = "ext.filePaths";
    private static final String STATE_FILE_NAMES = "ext.fileNames";
    private static final String STATE_FILE_MIMES = "ext.fileMimes";
    private static final String STATE_FILE_SIZES = "ext.fileSizes";

    /**
     * Guarda as intenções ainda não aplicadas para sobreviver à morte do
     * processo, não só à recriação da Activity. Arquivos do share já foram
     * copiados para o cache interno na recepção; ao restaurar, só os que
     * ainda existem voltam como pendentes.
     */
    void saveState(Bundle outState) {
        if (outState == null) {
            return;
        }
        outState.putString(STATE_SHARE_TEXT, pendingShareText);
        outState.putString(STATE_SHORTCUT, pendingShortcut);
        outState.putString(STATE_APPROVAL_ID, pendingApprovalId);
        outState.putString(STATE_APPROVAL_DECISION, pendingApprovalDecision);
        outState.putString(STATE_REPLY_KIND, pendingReplyKind);
        outState.putString(STATE_REPLY_ID, pendingReplyId);
        outState.putString(STATE_REPLY_TEXT, pendingReplyText);
        outState.putString(STATE_FALLBACK_MIME, shareFallbackMime);
        outState.putString(STATE_INBOX_DIR,
                shareInboxDir == null ? null : shareInboxDir.getAbsolutePath());
        ArrayList<String> uris = new ArrayList<>();
        for (Uri uri : shareSourceUris) {
            uris.add(uri.toString());
        }
        outState.putStringArrayList(STATE_SHARE_URIS, uris);
        ArrayList<String> paths = new ArrayList<>();
        ArrayList<String> names = new ArrayList<>();
        ArrayList<String> mimes = new ArrayList<>();
        long[] sizes = new long[pendingShareFiles.size()];
        for (int i = 0; i < pendingShareFiles.size(); i++) {
            SharedFile file = pendingShareFiles.get(i);
            paths.add(file.file.getAbsolutePath());
            names.add(file.name);
            mimes.add(file.mime);
            sizes[i] = file.size;
        }
        outState.putStringArrayList(STATE_FILE_PATHS, paths);
        outState.putStringArrayList(STATE_FILE_NAMES, names);
        outState.putStringArrayList(STATE_FILE_MIMES, mimes);
        outState.putLongArray(STATE_FILE_SIZES, sizes);
    }

    void restoreState(Bundle state) {
        if (state == null) {
            return;
        }
        String previousShareText = pendingShareText;
        String savedShareText = state.getString(STATE_SHARE_TEXT);
        pendingShareText = savedShareText != null ? savedShareText : previousShareText;
        if (state.getString(STATE_SHORTCUT) != null) {
            pendingShortcut = state.getString(STATE_SHORTCUT);
        }
        if (state.getString(STATE_APPROVAL_ID) != null) {
            pendingApprovalId = state.getString(STATE_APPROVAL_ID);
            pendingApprovalDecision = state.getString(STATE_APPROVAL_DECISION);
        }
        if (state.getString(STATE_REPLY_TEXT) != null) {
            pendingReplyKind = state.getString(STATE_REPLY_KIND);
            pendingReplyId = state.getString(STATE_REPLY_ID);
            pendingReplyText = state.getString(STATE_REPLY_TEXT);
        }
        if (state.getString(STATE_FALLBACK_MIME) != null) {
            shareFallbackMime = state.getString(STATE_FALLBACK_MIME);
        }
        if (state.getString(STATE_INBOX_DIR) != null) {
            shareInboxDir = new File(state.getString(STATE_INBOX_DIR));
        }
        ArrayList<String> paths = state.getStringArrayList(STATE_FILE_PATHS);
        ArrayList<String> names = state.getStringArrayList(STATE_FILE_NAMES);
        ArrayList<String> mimes = state.getStringArrayList(STATE_FILE_MIMES);
        long[] sizes = state.getLongArray(STATE_FILE_SIZES);
        if (paths != null && names != null && mimes != null && sizes != null) {
            List<SharedFile> restoredFiles = new ArrayList<>();
            int count = Math.min(paths.size(),
                    Math.min(names.size(), Math.min(mimes.size(), sizes.length)));
            for (int i = 0; i < count; i++) {
                File file = new File(paths.get(i));
                if (file.exists()) {
                    restoredFiles.add(new SharedFile(file, names.get(i), mimes.get(i), sizes[i]));
                }
            }
            if (!restoredFiles.isEmpty()) {
                pendingShareFiles.clear();
                pendingShareFiles.addAll(restoredFiles);
            }
        }
        if (pendingShareFiles.isEmpty()) {
            ArrayList<String> uris = state.getStringArrayList(STATE_SHARE_URIS);
            if (uris != null && !uris.isEmpty()) {
                List<Uri> restoredUris = new ArrayList<>();
                for (String uri : uris) {
                    restoredUris.add(Uri.parse(uri));
                }
                copySharedUris(restoredUris, shareFallbackMime);
            }
        }
    }

    static void retain(RetainedIntents state) {
        if (state == null || state.isEmpty()) {
            return;
        }
        synchronized (RETAINED_LOCK) {
            retainedIntents = state;
        }
    }

    static RetainedIntents take() {
        synchronized (RETAINED_LOCK) {
            RetainedIntents snapshot = retainedIntents;
            retainedIntents = null;
            if (snapshot == null) {
                return null;
            }
            long now = SystemClock.elapsedRealtime();
            if (now < snapshot.createdAtMs
                    || now - snapshot.createdAtMs > RETENTION_TTL_MS) {
                return null;
            }
            return snapshot;
        }
    }

    private void restoreRetained() {
        RetainedIntents restored = take();
        if (restored == null) {
            return;
        }
        pendingShareText = restored.shareText;
        pendingShortcut = restored.shortcut;
        pendingApprovalId = restored.approvalId;
        pendingApprovalDecision = restored.approvalDecision;
        pendingReplyKind = restored.replyKind;
        pendingReplyId = restored.replyId;
        pendingReplyText = restored.replyText;
        shareInboxDir = restored.inboxDir;
        pendingShareFiles.clear();
        pendingShareFiles.addAll(restored.shareFiles);
        if (pendingShareFiles.isEmpty() && !restored.shareUris.isEmpty()) {
            copySharedUris(new ArrayList<>(restored.shareUris), restored.shareFallbackMime);
        }
    }

    private void sweepOrphanInbox() {
        final File root = new File(activity.getCacheDir(), SHARE_FOLDER);
        final long cutoff = System.currentTimeMillis() - 24L * 60L * 60L * 1000L;
        ioExecutor.submit(() -> {
            File[] children = root.listFiles();
            if (children == null) {
                return;
            }
            for (File child : children) {
                if (child.lastModified() < cutoff) {
                    deleteRecursive(child);
                }
            }
        });
    }

    void captureIntent(Intent intent) {
        if (intent == null) {
            return;
        }
        String action = intent.getAction();
        if (Intent.ACTION_SEND.equals(action)
                || Intent.ACTION_SEND_MULTIPLE.equals(action)) {
            captureShare(intent, action);
            return;
        }
        if (AppShortcuts.ACTION_RELOAD.equals(action)
                || AppShortcuts.ACTION_SETTINGS.equals(action)
                || AppShortcuts.ACTION_VOICE.equals(action)
                || AppShortcuts.ACTION_NEW_CHAT.equals(action)) {
            pendingShortcut = action;
        }
    }

    private void captureShare(Intent intent, String action) {
        beginNewShare();
        String type = intent.getType();
        CharSequence rawText = intent.getCharSequenceExtra(Intent.EXTRA_TEXT);
        String subject = intent.getStringExtra(Intent.EXTRA_SUBJECT);
        String text = ShareRules.combineSubjectAndText(subject,
                rawText == null ? null : rawText.toString());
        List<Uri> uris = collectSharedUris(intent, action);
        boolean broadType = type == null || "*/*".equals(type);
        if (!broadType && !ShareRules.isSupportedMime(type)) {
            host.toast(activity.getString(R.string.toast_share_unsupported));
            return;
        }
        if (uris.isEmpty()) {
            if (!text.isEmpty()) {
                pendingShareText = text;
            } else if (type == null || !ShareRules.isSupportedMime(type)) {
                host.toast(activity.getString(R.string.toast_share_unsupported));
            }
            return;
        }
        if (!text.isEmpty()) {
            pendingShareText = text;
        }
        String fallbackMime = broadType ? "application/octet-stream" : type;
        copySharedUris(uris, fallbackMime);
    }

    private List<Uri> collectSharedUris(Intent intent, String action) {
        List<Uri> uris = new ArrayList<>();
        ClipData clip = intent.getClipData();
        if (clip != null) {
            for (int index = 0; index < clip.getItemCount(); index++) {
                addUri(uris, clip.getItemAt(index).getUri());
            }
        }
        if (Intent.ACTION_SEND_MULTIPLE.equals(action)) {
            ArrayList<Uri> extra = intent.getParcelableArrayListExtra(
                    Intent.EXTRA_STREAM, Uri.class);
            if (extra != null) {
                for (Uri uri : extra) {
                    addUri(uris, uri);
                }
            }
        } else {
            addUri(uris, intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri.class));
        }
        return uris;
    }

    private static void addUri(List<Uri> uris, Uri uri) {
        if (uri != null && !uris.contains(uri)) {
            uris.add(uri);
        }
    }

    private void beginNewShare() {
        shareGeneration++;
        shareRetrier.cancel();
        if (shareTask != null) {
            shareTask.cancel(true);
            shareTask = null;
        }
        cancelFileTransfer();
        pendingShareText = null;
        pendingShareFiles.clear();
        shareSourceUris.clear();
        shareFallbackMime = null;
        fallbackChooserUris = null;
        cleanupInbox();
    }

    private void copySharedUris(final List<Uri> uris, final String fallbackMime) {
        final int generation = shareGeneration;
        shareSourceUris = new ArrayList<>(uris);
        shareFallbackMime = fallbackMime;
        final File root = new File(activity.getCacheDir(), SHARE_FOLDER);
        final File inbox = new File(root,
                "share-" + System.currentTimeMillis() + "-" + generation);
        final List<SharedFile> copied = new ArrayList<>();
        final int[] errorRes = new int[]{0};
        try {
            shareTask = ioExecutor.submit(() -> {
                long total = 0L;
                try {
                    if (!inbox.mkdirs() && !inbox.isDirectory()) {
                        throw new java.io.IOException("diretório temporário indisponível");
                    }
                    for (Uri uri : uris) {
                        if (Thread.currentThread().isInterrupted()
                                || generation != shareGeneration) {
                            deleteRecursive(inbox);
                            return;
                        }
                        String mime = activity.getContentResolver().getType(uri);
                        if (mime == null || mime.trim().isEmpty()) {
                            mime = fallbackMime;
                        }
                        mime = mime == null ? "application/octet-stream" : mime.trim();
                        String rawName = displayName(uri);
                        if ("application/octet-stream".equals(mime)) {
                            String resolved = mimeFromExtension(rawName);
                            if (resolved != null) {
                                mime = resolved;
                            }
                        }
                        if (!ShareRules.isSupportedMime(mime)) {
                            throw new UnsupportedShareException();
                        }
                        String name = ShareRules.sanitizeName(rawName);
                        File target = new File(inbox,
                                (copied.size() + 1) + "-" + name);
                        long size = 0L;
                        try (InputStream in = activity.getContentResolver()
                                .openInputStream(uri)) {
                            if (in == null) {
                                throw new java.io.IOException("sem fluxo de entrada");
                            }
                            try (OutputStream out = new FileOutputStream(target)) {
                                byte[] buffer = new byte[64 * 1024];
                                int read;
                                while ((read = in.read(buffer)) >= 0) {
                                    if (Thread.currentThread().isInterrupted()
                                            || generation != shareGeneration) {
                                        throw new InterruptedException();
                                    }
                                    size += read;
                                    if (!ShareRules.isAllowedFileSize(size)
                                            || !ShareRules.canAcceptFile(
                                                    copied.size(), total, size)) {
                                        throw new CopyTooLargeException();
                                    }
                                    out.write(buffer, 0, read);
                                }
                            }
                        }
                        total += size;
                        copied.add(new SharedFile(target, name, mime, size));
                    }
                } catch (CopyTooLargeException tooLarge) {
                    copied.clear();
                    deleteRecursive(inbox);
                    errorRes[0] = R.string.toast_share_file_too_large;
                } catch (UnsupportedShareException unsupported) {
                    copied.clear();
                    deleteRecursive(inbox);
                    errorRes[0] = R.string.toast_share_unsupported;
                } catch (Exception error) {
                    copied.clear();
                    deleteRecursive(inbox);
                    errorRes[0] = R.string.toast_share_file_failed;
                }
                if (generation != shareGeneration) {
                    deleteRecursive(inbox);
                    return;
                }
                main.post(() -> {
                    if (generation != shareGeneration) {
                        deleteRecursive(inbox);
                        return;
                    }
                    shareTask = null;
                    if (copied.isEmpty()) {
                        shareSourceUris.clear();
                        shareFallbackMime = null;
                        if (errorRes[0] != 0) {
                            host.toast(activity.getString(errorRes[0]));
                        }
                        if (pendingShareText != null) {
                            applyPendingShare();
                        } else {
                            cleanupInbox();
                        }
                        return;
                    }
                    shareInboxDir = inbox;
                    pendingShareFiles.clear();
                    pendingShareFiles.addAll(copied);
                    shareSourceUris.clear();
                    shareFallbackMime = null;
                    applyPendingShare();
                });
            });
        } catch (Exception error) {
            shareSourceUris.clear();
            shareFallbackMime = null;
            deleteRecursive(inbox);
            host.toast(activity.getString(R.string.toast_share_file_failed));
        }
    }

    private String displayName(Uri uri) {
        try (Cursor cursor = activity.getContentResolver().query(
                uri, new String[]{OpenableColumns.DISPLAY_NAME},
                null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (index >= 0) {
                    String value = cursor.getString(index);
                    if (value != null && !value.trim().isEmpty()) {
                        return value;
                    }
                }
            }
        } catch (Exception ignored) {
            // Sem nome pelo provedor: usa o último segmento da URI.
        }
        String last = uri.getLastPathSegment();
        return last == null ? "" : last;
    }

    private static String mimeFromExtension(String fileName) {
        String extension = ShareRules.extensionOf(fileName);
        if (extension.isEmpty()) {
            return null;
        }
        String mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension);
        return mime == null ? null : DownloadRules.concreteMime(mime);
    }

    private void cleanupInbox() {
        shareInboxDir = null;
        final int generation = shareGeneration;
        final File root = new File(activity.getCacheDir(), SHARE_FOLDER);
        try {
            ioExecutor.submit(() -> {
                if (generation == shareGeneration) {
                    deleteRecursive(root);
                }
            });
        } catch (RuntimeException ignored) {
            // Executor encerrado: o shutdown chama a versão síncrona.
        }
    }

    private void cleanupInboxSync() {
        shareInboxDir = null;
        File root = new File(activity.getCacheDir(), SHARE_FOLDER);
        deleteRecursive(root);
    }

    private static void deleteRecursive(File file) {
        if (file == null || !file.exists()) {
            return;
        }
        File[] children = file.listFiles();
        if (children != null) {
            for (File child : children) {
                deleteRecursive(child);
            }
        }
        //noinspection ResultOfMethodCallIgnored
        file.delete();
    }

    void applyPendingShortcut() {
        if (pendingShortcut == null || host.webView() == null) {
            return;
        }
        String action = pendingShortcut;
        if (AppShortcuts.ACTION_SETTINGS.equals(action)) {
            pendingShortcut = null;
            host.openSettings();
        } else if (AppShortcuts.ACTION_RELOAD.equals(action) && host.isPageLoaded()) {
            pendingShortcut = null;
            host.reloadPage();
        } else if (AppShortcuts.ACTION_VOICE.equals(action) && host.isPageLoaded()) {
            if (!AppModules.isEnabled(activity, ModuleId.SHORTCUT_VOICE)
                    && !AppModules.isEnabled(activity, ModuleId.VOICE_INPUT)) {
                pendingShortcut = null;
                return;
            }
            if (!isPageOnServer(host.webView())) {
                return;
            }
            pendingShortcut = null;
            startVoiceInput();
        } else if (AppShortcuts.ACTION_NEW_CHAT.equals(action) && host.isPageLoaded()) {
            if (!AppModules.isEnabled(activity, ModuleId.SHORTCUT_NEW_CHAT)) {
                pendingShortcut = null;
                return;
            }
            PageScripts pageScripts = host.pageScripts();
            if (pageScripts == null || host.isRendererGone()
                    || !isPageOnServer(host.webView())) {
                return;
            }
            if (newChatRetrier.isScheduled()) {
                return;
            }
            pendingShortcut = null;
            newChatRetrier.run(callback -> pageScripts.clickNewChat(callback),
                    new WebActionRetrier.Callback() {
                        @Override
                        public void onOk() {
                        }

                        @Override
                        public void onFailed() {
                            host.toast(activity.getString(
                                    R.string.shortcut_new_chat_failed));
                        }
                    });
        }
    }

    void applyPendingShare() {
        WebView web = host.webView();
        PageScripts pageScripts = host.pageScripts();
        if (web == null || pageScripts == null || shareRetrier.isScheduled()
                || transferActive) {
            return;
        }
        if (pendingShareText == null && pendingShareFiles.isEmpty()
                || !host.isPageLoaded()) {
            return;
        }
        if (!isPageOnServer(web)) {
            return;
        }
        if (pendingShareText != null) {
            final String shared = pendingShareText;
            shareRetrier.run(callback -> pageScripts.insertShareText(shared, callback),
                    new WebActionRetrier.Callback() {
                        @Override
                        public void onOk() {
                            if (shared.equals(pendingShareText)) {
                                pendingShareText = null;
                            }
                            applyPendingShare();
                        }

                        @Override
                        public void onFailed() {
                            if (shared.equals(pendingShareText)) {
                                copyShareAndClear();
                            }
                            applyPendingShare();
                        }
                    });
            return;
        }
        startFileTransfer();
    }

    private boolean isPageOnServer(WebView web) {
        String currentUrl = web.getUrl();
        if (currentUrl == null || currentUrl.isEmpty()) {
            return false;
        }
        try {
            return host.isSameServer(Uri.parse(currentUrl));
        } catch (RuntimeException error) {
            return false;
        }
    }

    private void startFileTransfer() {
        WebView web = host.webView();
        PageScripts pageScripts = host.pageScripts();
        if (web == null || pageScripts == null || host.isRendererGone()
                || !host.isPageLoaded() || !isPageOnServer(web)) {
            return;
        }
        activeTransferFiles.clear();
        activeTransferFiles.addAll(pendingShareFiles);
        transferActive = true;
        transferFileBegun = false;
        transferIndex = 0;
        transferOffset = 0L;
        transferToken = "share-" + System.currentTimeMillis() + "-" + shareGeneration;
        pageScripts.beginShareSession(transferToken);
        transferNextFile();
    }

    private void transferNextFile() {
        if (!transferActive) {
            return;
        }
        PageScripts pageScripts = host.pageScripts();
        if (pageScripts == null || transferIndex >= activeTransferFiles.size()) {
            finishFileTransfer();
            return;
        }
        final SharedFile file = activeTransferFiles.get(transferIndex);
        if (!transferFileBegun) {
            try {
                closeTransferInput();
                transferInput = new RandomAccessFile(file.file, "r");
            } catch (Exception error) {
                failFileTransfer();
                return;
            }
            pageScripts.beginShareFile(transferToken + "-" + transferIndex,
                    file.name, file.mime, file.size);
            transferFileBegun = true;
        }
        if (transferOffset >= file.size) {
            closeTransferInput();
            transferIndex++;
            transferOffset = 0L;
            transferFileBegun = false;
            transferNextFile();
            return;
        }
        final int length = (int) Math.min(
                ShareRules.CHUNK_BYTES, file.size - transferOffset);
        final long offset = transferOffset;
        final String sessionToken = transferToken;
        final int fileIndex = transferIndex;
        try {
            ioExecutor.submit(() -> {
                try {
                    byte[] data = new byte[length];
                    RandomAccessFile input = transferInput;
                    if (input == null) {
                        throw new java.io.IOException("arquivo de transferência fechado");
                    }
                    synchronized (input) {
                        input.seek(offset);
                        input.readFully(data);
                    }
                    String base64 = Base64.encodeToString(data, Base64.NO_WRAP);
                    main.post(() -> {
                        if (!transferActive || pageScripts == null
                                || !sessionToken.equals(transferToken)
                                || transferIndex != fileIndex) {
                            return;
                        }
                        pageScripts.appendShareFileChunk(
                                sessionToken + "-" + fileIndex,
                                base64, value -> {
                                    if (!transferActive
                                            || !sessionToken.equals(transferToken)
                                            || transferIndex != fileIndex) {
                                        return;
                                    }
                                    if ("\"ok\"".equals(value)) {
                                        transferOffset += length;
                                        transferNextFile();
                                    } else {
                                        failFileTransfer();
                                    }
                                });
                    });
                } catch (Exception error) {
                    main.post(() -> {
                        if (sessionToken.equals(transferToken)
                                && transferIndex == fileIndex && transferActive) {
                            failFileTransfer();
                        }
                    });
                }
            });
        } catch (Exception error) {
            failFileTransfer();
        }
    }

    private void finishFileTransfer() {
        closeTransferInput();
        PageScripts pageScripts = host.pageScripts();
        if (pageScripts == null) {
            failFileTransfer();
            return;
        }
        pageScripts.attachSharedFiles(value -> {
            if ("\"ok\"".equals(value)) {
                transferActive = false;
                activeTransferFiles.clear();
                pendingShareFiles.clear();
                cleanupInbox();
            } else if ("\"fallback\"".equals(value)) {
                transferActive = false;
                pendingShareFiles.clear();
                startFileChooserFallback();
            } else {
                failFileTransfer();
            }
        });
    }

    private void startFileChooserFallback() {
        PageScripts pageScripts = host.pageScripts();
        if (pageScripts == null || activeTransferFiles.isEmpty()) {
            failFileTransfer();
            return;
        }
        List<Uri> uris = new ArrayList<>();
        try {
            for (SharedFile file : activeTransferFiles) {
                uris.add(FileProvider.getUriForFile(activity,
                        activity.getPackageName() + ".fileprovider", file.file));
            }
        } catch (Exception error) {
            failFileTransfer();
            return;
        }
        fallbackChooserUris = uris.toArray(new Uri[0]);
        final String sessionToken = transferToken;
        pageScripts.openFileInput(value -> {
            if (!"\"ok\"".equals(value)) {
                failFileTransfer();
                return;
            }
            main.postDelayed(() -> {
                if (sessionToken != null && sessionToken.equals(transferToken)
                        && fallbackChooserUris != null && !transferActive) {
                    failFileTransfer();
                }
            }, 10000L);
        });
    }

    private void failFileTransfer() {
        closeTransferInput();
        transferActive = false;
        fallbackChooserUris = null;
        activeTransferFiles.clear();
        pendingShareFiles.clear();
        cleanupInbox();
        host.toast(activity.getString(R.string.toast_share_file_failed));
    }

    private void closeTransferInput() {
        RandomAccessFile input = transferInput;
        transferInput = null;
        if (input != null) {
            try {
                synchronized (input) {
                    input.close();
                }
            } catch (Exception ignored) {
                // Descritor já fechado ou ilegível: nada a fazer.
            }
        }
    }

    private void cancelFileTransfer() {
        closeTransferInput();
        transferActive = false;
        transferToken = null;
        fallbackChooserUris = null;
        activeTransferFiles.clear();
    }

    private void copyShareAndClear() {
        String text = pendingShareText;
        pendingShareText = null;
        if (text == null) {
            return;
        }
        ClipboardManager clipboard = (ClipboardManager) activity.getSystemService(
                Context.CLIPBOARD_SERVICE);
        if (clipboard != null) {
            clipboard.setPrimaryClip(ClipData.newPlainText("DSH", text));
        }
        host.toast(activity.getString(R.string.toast_share_copied));
    }

    void applyReplyAction(String kind, String id, String text) {
        if (!NotificationRules.hasReplyAction(kind) || id == null || id.isEmpty()
                || text == null || text.trim().isEmpty()) {
            return;
        }
        if (!AppModules.isEnabled(activity, ModuleId.NOTIFICATIONS)
                || !AppModules.isEnabled(activity, ModuleId.NOTIFY_ACTIONS)) {
            return;
        }
        clearActiveReplyAttempt();
        if (host.isErrorVisible()) {
            pendingReplyKind = null;
            pendingReplyId = null;
            pendingReplyText = null;
            NotificationCenter.actionFailed(activity);
            return;
        }
        WebView web = host.webView();
        PageScripts pageScripts = host.pageScripts();
        if (web == null || pageScripts == null || host.isRendererGone()) {
            pendingReplyKind = null;
            pendingReplyId = null;
            pendingReplyText = null;
            NotificationCenter.actionFailed(activity);
            return;
        }
        String currentUrl = web.getUrl();
        if (!host.isPageLoaded() || currentUrl == null || currentUrl.isEmpty()) {
            pendingReplyKind = kind;
            pendingReplyId = id;
            pendingReplyText = text;
            return;
        }
        boolean sameServer;
        try {
            sameServer = host.isSameServer(Uri.parse(currentUrl));
        } catch (RuntimeException error) {
            sameServer = false;
        }
        if (!sameServer) {
            pendingReplyKind = null;
            pendingReplyId = null;
            pendingReplyText = null;
            NotificationCenter.actionFailed(activity);
            return;
        }
        pendingReplyKind = kind;
        pendingReplyId = id;
        pendingReplyText = text;
        final String attemptId = "reply-" + (++replyAttemptSeq);
        activeReplyAttemptId = attemptId;
        final boolean resumeForReply = !host.isActivityResumed()
                && !host.isNotifyServiceStarted();
        if (resumeForReply) {
            resumeForReplyPending = true;
            web.onResume();
        }
        replyRetrier.run(callback ->
                        pageScripts.insertReplyAndSend(text, attemptId, callback),
                new WebActionRetrier.Callback() {
                    @Override
                    public void onOk() {
                        finishReplyAttempt(attemptId);
                        clearPendingReply(text);
                        pauseWebIfStillBackground(resumeForReply);
                    }

                    @Override
                    public void onFailed() {
                        clearReplyInsertAttempt(attemptId);
                        finishReplyAttempt(attemptId);
                        clearPendingReply(text);
                        NotificationCenter.actionFailed(activity);
                        pauseWebIfStillBackground(resumeForReply);
                    }
                });
    }

    private void finishReplyAttempt(String attemptId) {
        if (attemptId != null && attemptId.equals(activeReplyAttemptId)) {
            activeReplyAttemptId = null;
        }
    }

    private void clearReplyInsertAttempt(String attemptId) {
        if (attemptId == null) {
            return;
        }
        PageScripts pageScripts = host.pageScripts();
        if (pageScripts != null) {
            pageScripts.clearReplyInsertState(attemptId);
        }
    }

    private void clearActiveReplyAttempt() {
        String attemptId = activeReplyAttemptId;
        activeReplyAttemptId = null;
        clearReplyInsertAttempt(attemptId);
    }

    private void clearPendingReply(String text) {
        if (text != null && text.equals(pendingReplyText)) {
            pendingReplyKind = null;
            pendingReplyId = null;
            pendingReplyText = null;
        }
    }

    void applyPendingReply() {
        if (pendingReplyText == null || replyRetrier.isScheduled()) {
            return;
        }
        if (host.webView() == null || host.pageScripts() == null
                || host.isRendererGone()) {
            pendingReplyKind = null;
            pendingReplyId = null;
            pendingReplyText = null;
            NotificationCenter.actionFailed(activity);
            return;
        }
        if (!host.isPageLoaded()) {
            return;
        }
        applyReplyAction(pendingReplyKind, pendingReplyId, pendingReplyText);
    }

    void applyApprovalAction(String id, String decision) {
        WebView web = host.webView();
        PageScripts pageScripts = host.pageScripts();
        if (web == null || pageScripts == null || host.isRendererGone()) {
            NotificationCenter.actionFailed(activity);
            return;
        }
        if (approvalRetrier.isScheduled()) {
            // O toque novo substitui o que ainda esta em repeticao: guarda a
            // decisao mais recente para aplicar assim que a tentativa atual
            // terminar, sem repetir o id antigo por cima.
            pendingApprovalId = id;
            pendingApprovalDecision = decision;
            return;
        }
        if (host.isErrorVisible()) {
            pendingApprovalId = null;
            pendingApprovalDecision = null;
            NotificationCenter.actionFailed(activity);
            return;
        }
        String currentUrl = web.getUrl();
        if (!host.isPageLoaded() || currentUrl == null || currentUrl.isEmpty()) {
            pendingApprovalId = id;
            pendingApprovalDecision = decision;
            return;
        }
        boolean sameServer;
        try {
            sameServer = host.isSameServer(Uri.parse(currentUrl));
        } catch (RuntimeException error) {
            sameServer = false;
        }
        if (!sameServer) {
            pendingApprovalId = null;
            pendingApprovalDecision = null;
            NotificationCenter.actionFailed(activity);
            return;
        }
        int index = NotificationRules.approvalButtonIndex(decision);
        if (index < 0) {
            return;
        }
        pendingApprovalId = id;
        pendingApprovalDecision = decision;
        final boolean resumeForApproval = !host.isActivityResumed()
                && !host.isNotifyServiceStarted();
        if (resumeForApproval) {
            resumeForApprovalPending = true;
            web.onResume();
        }
        final String attemptedId = id;
        final String attemptedDecision = decision;
        approvalRetrier.run(callback -> pageScripts.clickApprovalButton(id, index, callback),
                new WebActionRetrier.Callback() {
                    private boolean hasPendingReplacement() {
                        return pendingApprovalId != null
                                && pendingApprovalDecision != null
                                && (!attemptedId.equals(pendingApprovalId)
                                || !attemptedDecision.equals(pendingApprovalDecision));
                    }

                    @Override
                    public void onOk() {
                        boolean next = hasPendingReplacement();
                        if (!next) {
                            pendingApprovalId = null;
                            pendingApprovalDecision = null;
                        }
                        pauseWebIfStillBackground(resumeForApproval);
                        if (next) {
                            applyPendingApproval();
                        }
                    }

                    @Override
                    public void onFailed() {
                        boolean next = hasPendingReplacement();
                        if (!next) {
                            pendingApprovalId = null;
                            pendingApprovalDecision = null;
                        }
                        pauseWebIfStillBackground(resumeForApproval);
                        if (next) {
                            applyPendingApproval();
                        } else {
                            NotificationCenter.actionFailed(activity);
                        }
                    }
                });
    }

    private void pauseWebIfStillBackground(boolean resumeForApproval) {
        if (resumeForApproval) {
            resumeForReplyPending = false;
            resumeForApprovalPending = false;
        }
        WebView web = host.webView();
        if (resumeForApproval && web != null
                && !host.isActivityResumed()
                && !host.isNotifyServiceStarted()) {
            web.onPause();
        }
    }

    void applyPendingApproval() {
        if (pendingApprovalId == null || pendingApprovalDecision == null
                || approvalRetrier.isScheduled()) {
            return;
        }
        if (host.webView() == null || host.isRendererGone()) {
            pendingApprovalId = null;
            pendingApprovalDecision = null;
            NotificationCenter.actionFailed(activity);
            return;
        }
        applyApprovalAction(pendingApprovalId, pendingApprovalDecision);
    }

    void onPageStarted() {
        // Navegação nova troca o documento: retentativa antiga aplicaria na
        // página seguinte. Os campos pendentes ficam; o fim da nova carga
        // reaplica quem ainda estiver pendente.
        shareRetrier.cancel();
        approvalRetrier.cancel();
        replyRetrier.cancel();
        newChatRetrier.cancel();
        // A transferência ativa pertence ao documento antigo; os arquivos
        // pendentes ficam guardados e são transferidos de novo no fim da
        // nova carga.
        cancelFileTransfer();
    }

    void onMainFrameError() {
        if (pendingShareText != null) {
            copyShareAndClear();
        }
        if (!pendingShareFiles.isEmpty() || transferActive) {
            cancelFileTransfer();
            pendingShareFiles.clear();
            cleanupInbox();
        }
        if (pendingApprovalId != null) {
            pendingApprovalId = null;
            pendingApprovalDecision = null;
            NotificationCenter.actionFailed(activity);
        }
        if (pendingReplyText != null) {
            pendingReplyKind = null;
            pendingReplyId = null;
            pendingReplyText = null;
            clearActiveReplyAttempt();
            replyRetrier.cancel();
            NotificationCenter.actionFailed(activity);
        }
        clearActiveReplyAttempt();
        shareRetrier.cancel();
        approvalRetrier.cancel();
        newChatRetrier.cancel();
        pauseWebIfStillBackground(resumeForReplyPending || resumeForApprovalPending);
    }

    void startVoiceInput() {
        if (host.webView() == null
                || !(AppModules.isEnabled(activity, ModuleId.VOICE_INPUT)
                || AppModules.isEnabled(activity, ModuleId.SHORTCUT_VOICE))) {
            return;
        }
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        android.os.LocaleList locales =
                activity.getResources().getConfiguration().getLocales();
        Locale locale = locales.isEmpty() ? null : locales.get(0);
        String language = VoiceRules.languageTag(locale);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, language);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, language);
        intent.putExtra(RecognizerIntent.EXTRA_PROMPT,
                activity.getString(R.string.voice_prompt));
        if (intent.resolveActivity(activity.getPackageManager()) == null) {
            host.toast(activity.getString(R.string.voice_unavailable));
            return;
        }
        try {
            activity.startActivityForResult(intent, REQ_VOICE);
        } catch (Exception error) {
            host.toast(activity.getString(R.string.voice_unavailable));
        }
    }

    private void handleVoiceResult(int resultCode, Intent data) {
        if (resultCode != Activity.RESULT_OK || data == null) {
            return;
        }
        ArrayList<String> results =
                data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
        String text = VoiceRules.firstResult(results);
        if (text.isEmpty()) {
            return;
        }
        WebView web = host.webView();
        PageScripts pageScripts = host.pageScripts();
        boolean voiceAllowed = AppModules.isEnabled(activity, ModuleId.VOICE_INPUT)
                || AppModules.isEnabled(activity, ModuleId.SHORTCUT_VOICE);
        if (web == null || pageScripts == null || !host.isPageLoaded()
                || !voiceAllowed) {
            host.toast(activity.getString(R.string.voice_failed));
            return;
        }
        pageScripts.insertShareText(text, value -> {
            if (!"\"ok\"".equals(value)) {
                host.toast(activity.getString(R.string.voice_failed));
            }
        });
    }

    boolean openFileChooser(ValueCallback<Uri[]> callback,
                            WebChromeClient.FileChooserParams params) {
        if (fallbackChooserUris != null && fallbackChooserUris.length > 0) {
            Uri[] uris = fallbackChooserUris;
            fallbackChooserUris = null;
            callback.onReceiveValue(uris);
            pendingShareFiles.clear();
            activeTransferFiles.clear();
            return true;
        }
        if (fileCallback != null) {
            fileCallback.onReceiveValue(null);
        }
        fileCallback = callback;
        try {
            activity.startActivityForResult(params.createIntent(), REQ_FILE);
        } catch (Exception e) {
            fileCallback = null;
            return false;
        }
        return true;
    }

    boolean onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode == REQ_FILE) {
            if (fileCallback != null) {
                fileCallback.onReceiveValue(
                        WebChromeClient.FileChooserParams.parseResult(resultCode, data));
                fileCallback = null;
            }
            return true;
        }
        if (requestCode == REQ_VOICE) {
            handleVoiceResult(resultCode, data);
            return true;
        }
        return false;
    }

    void shutdown() {
        clearActiveReplyAttempt();
        shareRetrier.cancel();
        approvalRetrier.cancel();
        replyRetrier.cancel();
        resumeForReplyPending = false;
        resumeForApprovalPending = false;
        boolean recreating = activity.isChangingConfigurations()
                || DshApp.isInternalRecreation(activity);
        boolean retained = false;
        if (recreating) {
            retain(new RetainedIntents(
                    pendingShareText,
                    pendingShortcut,
                    pendingApprovalId,
                    pendingApprovalDecision,
                    pendingReplyKind,
                    pendingReplyId,
                    pendingReplyText,
                    shareInboxDir,
                    pendingShareFiles,
                    shareSourceUris,
                    shareFallbackMime));
            retained = pendingShareText != null || pendingShortcut != null
                    || pendingApprovalId != null || pendingReplyText != null
                    || !pendingShareFiles.isEmpty() || !shareSourceUris.isEmpty();
        }
        pendingReplyKind = null;
        pendingReplyId = null;
        pendingReplyText = null;
        newChatRetrier.cancel();
        if (shareTask != null) {
            shareTask.cancel(true);
            shareTask = null;
        }
        ioExecutor.shutdownNow();
        cancelFileTransfer();
        if (retained) {
            if (shareInboxDir == null || pendingShareFiles.isEmpty()) {
                cleanupInboxSync();
            }
        } else {
            cleanupInboxSync();
        }
        main.removeCallbacksAndMessages(null);
    }
}
