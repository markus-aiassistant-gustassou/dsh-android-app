package dev.markus.dsh.main;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.SystemClock;
import android.webkit.DownloadListener;
import android.webkit.WebView;

import dev.markus.dsh.R;
import dev.markus.dsh.config.AppModules;
import dev.markus.dsh.config.ModuleId;
import dev.markus.dsh.downloads.DownloadRules;
import dev.markus.dsh.downloads.NativeDownload;
import dev.markus.dsh.web.ExternalLinkRules;
import dev.markus.dsh.web.PageScripts;

/**
 * Downloads que chegam pela ponte da página e pelo DownloadListener do
 * WebView: sessão blob, nome pendente sugerido pela página e destino final.
 * Extraído da MainActivity na 0.49.0, sem mudança de comportamento.
 */
final class DownloadBridgeController {

    interface Host {
        boolean isCurrentPageConfigured();

        String username();

        String password();

        boolean isSameServer(Uri uri);

        NativeDownload nativeDownload();

        PageScripts pageScripts();

        void toast(String message);
    }

    private final Activity activity;
    private final Host host;
    private final Object nameLock = new Object();
    private String pendingDownloadName;
    private long pendingDownloadNameAt;

    DownloadBridgeController(Activity activity, Host host) {
        this.activity = activity;
        this.host = host;
    }

    boolean downloadStart(String token, String name, String mime, long size) {
        if (!host.isCurrentPageConfigured()
                || !AppModules.isEnabled(activity, ModuleId.NATIVE_DOWNLOAD)) {
            host.toast(activity.getString(R.string.download_failed));
            return false;
        }
        if (!DownloadRules.isAllowedBlobSize(size)) {
            host.toast(activity.getString(R.string.download_too_large));
            return false;
        }
        NativeDownload download = host.nativeDownload();
        boolean started = download != null && download.startBlob(token, name, mime, size);
        if (!started) {
            host.toast(activity.getString(R.string.download_failed));
        }
        return started;
    }

    boolean downloadChunk(String token, String base64) {
        NativeDownload download = host.nativeDownload();
        return host.isCurrentPageConfigured()
                && AppModules.isEnabled(activity, ModuleId.NATIVE_DOWNLOAD)
                && download != null && download.appendBlob(token, base64);
    }

    boolean downloadFinish(String token) {
        NativeDownload download = host.nativeDownload();
        if (download == null) {
            return false;
        }
        if (!AppModules.isEnabled(activity, ModuleId.NATIVE_DOWNLOAD)) {
            download.cancelBlob(token);
            host.toast(activity.getString(R.string.download_failed));
            return false;
        }
        return download.finishBlob(token);
    }

    void downloadCancel(String token) {
        NativeDownload download = host.nativeDownload();
        if (download != null) {
            download.cancelBlob(token);
        }
    }

    void downloadFailed(String token, String reason) {
        NativeDownload download = host.nativeDownload();
        if (download != null) {
            if ("too_large".equals(reason)) {
                download.cancelBlob(token);
                host.toast(activity.getString(R.string.download_too_large));
            } else {
                download.failedBlob(token);
            }
        }
    }

    void downloadName(String name) {
        if (!host.isCurrentPageConfigured()
                || !AppModules.isEnabled(activity, ModuleId.NATIVE_DOWNLOAD)) {
            return;
        }
        synchronized (nameLock) {
            pendingDownloadName = name;
            pendingDownloadNameAt = SystemClock.elapsedRealtime();
        }
    }

    void clearPendingName() {
        synchronized (nameLock) {
            pendingDownloadName = null;
            pendingDownloadNameAt = 0L;
        }
    }

    void install(WebView web) {
        web.setDownloadListener(new DownloadListener() {
            @Override
            public void onDownloadStart(String url, String userAgent, String contentDisposition,
                                        String mimeType, long contentLength) {
                String hinted = takePendingDownloadName();
                if (AppModules.isEnabled(activity, ModuleId.NATIVE_DOWNLOAD)) {
                    DownloadRules.Scheme scheme = DownloadRules.schemeOf(url);
                    if (scheme == DownloadRules.Scheme.HTTP) {
                        NativeDownload download = host.nativeDownload();
                        if (download != null) {
                            Uri target = Uri.parse(url);
                            download.startHttp(url, userAgent, contentDisposition, mimeType,
                                    hinted, host.username(), host.password(),
                                    host.isSameServer(target));
                        }
                        return;
                    }
                    if (scheme == DownloadRules.Scheme.BLOB
                            || scheme == DownloadRules.Scheme.DATA) {
                        PageScripts scripts = host.pageScripts();
                        if (scripts != null) {
                            String name = hinted == null || hinted.isEmpty()
                                    ? DownloadRules.suggestName(url, contentDisposition, mimeType)
                                    : DownloadRules.suggestNameForFile(
                                            hinted, contentDisposition, mimeType);
                            scripts.startBlobDownload(url, name);
                        }
                        return;
                    }
                }
                try {
                    Uri uri = Uri.parse(url);
                    if (ExternalLinkRules.isAllowedScheme(uri.getScheme())) {
                        activity.startActivity(new Intent(Intent.ACTION_VIEW, uri));
                    } else {
                        host.toast(activity.getString(R.string.toast_download));
                    }
                } catch (Exception e) {
                    host.toast(activity.getString(R.string.toast_download));
                }
            }
        });
    }

    private String takePendingDownloadName() {
        synchronized (nameLock) {
            String name = pendingDownloadName;
            long savedAt = pendingDownloadNameAt;
            pendingDownloadName = null;
            pendingDownloadNameAt = 0L;
            return DownloadRules.isPendingNameFresh(
                    savedAt, SystemClock.elapsedRealtime()) ? name : null;
        }
    }
}
