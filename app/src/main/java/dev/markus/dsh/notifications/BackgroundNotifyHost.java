package dev.markus.dsh.notifications;

import android.content.Context;
import android.graphics.Bitmap;
import android.net.Uri;
import android.net.http.SslError;
import android.os.Handler;
import android.os.Looper;
import android.webkit.HttpAuthHandler;
import android.webkit.SslErrorHandler;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import androidx.webkit.WebViewCompat;
import androidx.webkit.WebViewFeature;
import java.net.URI;
import java.util.Collections;
import java.util.List;
import dev.markus.dsh.config.AppConfig;
import dev.markus.dsh.config.AppModules;
import dev.markus.dsh.config.ModuleId;
import dev.markus.dsh.connection.ServerAddresses;
import dev.markus.dsh.connection.ServerRules;
import dev.markus.dsh.web.DshNotifyBridge;
import dev.markus.dsh.web.HttpAuthRules;
import dev.markus.dsh.web.PageScripts;

/**
 * WebView sem interface do proprio servico. Ele assume a escuta do DSH
 * somente quando o Android destroi a MainActivity parada, para os avisos
 * de segundo plano nao pararem junto com a tela. Nao recebe credenciais de
 * terceiros: so carrega a pagina atual de um servidor configurado e entrega
 * a ela os eventos de aviso.
 */
final class BackgroundNotifyHost {

    private final Context context;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Runnable retryRunnable = this::retryLoad;
    private WebView web;
    private DshNotifyBridge bridge;
    private PageScripts scripts;
    private String pageUrl;
    private boolean active;
    private boolean mainFrameFailed;
    private boolean retryScheduled;
    private int retryAttempt;
    private int authFailures;

    BackgroundNotifyHost(Context context) {
        this.context = context.getApplicationContext();
    }

    boolean isActive() {
        return active;
    }

    String pageUrl() {
        return pageUrl;
    }

    boolean start(String url) {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            return false;
        }
        if (active) {
            return url != null && url.equals(pageUrl);
        }
        if (url == null || url.trim().isEmpty() || !isAllowedPage(url)) {
            return false;
        }
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) {
            return false;
        }
        pageUrl = url;
        mainFrameFailed = false;
        retryScheduled = false;
        retryAttempt = 0;
        authFailures = 0;
        try {
            WebView created = new WebView(context);
            WebSettings settings = created.getSettings();
            settings.setJavaScriptEnabled(true);
            settings.setDomStorageEnabled(true);
            settings.setLoadsImagesAutomatically(true);
            settings.setAllowFileAccess(false);
            settings.setAllowContentAccess(false);
            settings.setSupportZoom(false);
            created.setWebChromeClient(new WebChromeClient());
            created.setWebViewClient(new BackgroundWebClient());
            scripts = new PageScripts(context, created);
            if (AppModules.isEnabled(context, ModuleId.WEB_COMPAT)) {
                scripts.setCompatEnabled(true);
            }
            bridge = new DshNotifyBridge(
                    new BackgroundListener(context), this::isSameServer);
            WebViewCompat.addWebMessageListener(
                    created, "DSHNotify", Collections.singleton("*"), bridge);
            web = created;
            active = true;
            created.loadUrl(pageUrl);
            return true;
        } catch (RuntimeException error) {
            stop();
            return false;
        }
    }

    void stop() {
        active = false;
        retryScheduled = false;
        main.removeCallbacks(retryRunnable);
        WebView currentWeb = web;
        DshNotifyBridge currentBridge = bridge;
        web = null;
        bridge = null;
        scripts = null;
        if (currentWeb != null) {
            currentWeb.stopLoading();
            currentWeb.setWebViewClient(null);
            currentWeb.setWebChromeClient(null);
            currentWeb.destroy();
        }
        if (currentBridge != null) {
            currentBridge.shutdown();
        }
    }

    private void retryLoad() {
        retryScheduled = false;
        if (!active || web == null) {
            return;
        }
        mainFrameFailed = false;
        authFailures = 0;
        web.loadUrl(pageUrl);
    }

    private void scheduleRetry() {
        if (!active || retryScheduled) {
            return;
        }
        retryScheduled = true;
        long delay = BackgroundSessionRules.retryDelayMs(retryAttempt++);
        main.postDelayed(retryRunnable, delay);
    }

    private boolean isAllowedPage(String url) {
        try {
            URI uri = new URI(url);
            return ServerAddresses.isConfiguredServer(
                    uri.getScheme(), uri.getHost(), uri.getPort(), configuredServers());
        } catch (Exception error) {
            return false;
        }
    }

    private boolean isSameServer(Uri uri) {
        if (uri == null) {
            return false;
        }
        return ServerAddresses.isConfiguredServer(
                uri.getScheme(), uri.getHost(), uri.getPort(), configuredServers());
    }

    private List<String> configuredServers() {
        List<String> alternatives = AppModules.isEnabled(
                context, ModuleId.SERVER_FAILOVER)
                ? AppConfig.alternativeUrls(context)
                : Collections.<String>emptyList();
        return ServerAddresses.candidates(AppConfig.url(context), alternatives);
    }

    private boolean isAllowedAuthHost(String hostName) {
        try {
            URI uri = new URI(pageUrl);
            return ServerRules.sameHost(uri.getHost(), hostName);
        } catch (Exception error) {
            return false;
        }
    }

    private final class BackgroundWebClient extends WebViewClient {

        @Override
        public void onPageStarted(WebView view, String url, Bitmap favicon) {
            if (!active || url == null || url.startsWith("about:")
                    || url.startsWith("chrome-error:")) {
                return;
            }
            mainFrameFailed = false;
            authFailures = 0;
            if (!isAllowedPage(url)) {
                mainFrameFailed = true;
                view.stopLoading();
                scheduleRetry();
            }
        }

        @Override
        public void onPageFinished(WebView view, String url) {
            if (!active || mainFrameFailed || scripts == null) {
                return;
            }
            retryAttempt = 0;
            retryScheduled = false;
            main.removeCallbacks(retryRunnable);
            if (AppModules.isEnabled(context, ModuleId.WEB_COMPAT)
                    && !scripts.compatDocumentStartSupported()) {
                scripts.applyCompatNow();
            }
            scripts.applyNotify(false);
        }

        @Override
        public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
            if (request == null || !request.isForMainFrame()
                    || request.getUrl() == null) {
                return false;
            }
            return !isAllowedPage(request.getUrl().toString());
        }

        @Override
        public void onReceivedError(WebView view, WebResourceRequest request,
                                    WebResourceError error) {
            if (request != null && request.isForMainFrame()) {
                mainFrameFailed = true;
                scheduleRetry();
            }
        }

        @Override
        public void onReceivedHttpError(WebView view, WebResourceRequest request,
                                        WebResourceResponse response) {
            if (request != null && request.isForMainFrame()
                    && response != null && response.getStatusCode() >= 500) {
                mainFrameFailed = true;
                scheduleRetry();
            }
        }

        @Override
        public void onReceivedSslError(WebView view, SslErrorHandler handler,
                                       SslError error) {
            handler.cancel();
            mainFrameFailed = true;
            scheduleRetry();
        }

        @Override
        public void onReceivedHttpAuthRequest(WebView view, HttpAuthHandler handler,
                                              String hostName, String realm) {
            if (!isAllowedAuthHost(hostName) || AppConfig.hasPasswordError(context)) {
                handler.cancel();
                return;
            }
            String user = AppConfig.user(context);
            String pass = AppConfig.pass(context);
            if ((user == null || user.isEmpty()) && (pass == null || pass.isEmpty())) {
                handler.cancel();
                return;
            }
            authFailures = HttpAuthRules.recordFailure(
                    authFailures, handler.useHttpAuthUsernamePassword());
            if (HttpAuthRules.shouldBlock(authFailures)) {
                handler.cancel();
                mainFrameFailed = true;
                scheduleRetry();
                return;
            }
            handler.proceed(user == null ? "" : user, pass == null ? "" : pass);
        }
    }

    private static final class BackgroundListener implements DshNotifyBridge.Listener {
        private final Context context;

        BackgroundListener(Context context) {
            this.context = context;
        }

        @Override
        public void onPost(String kind, String id, String title, String body, String chat) {
            NotificationCenter.notifyFromBackground(context, kind, id, title, body, chat);
        }

        @Override
        public void onDismiss(String kind) {
            NotificationCenter.dismiss(context, kind);
        }

        @Override
        public void onSessionState(boolean active) {
            NotificationCenter.setSessionActive(context, active);
            NotifyService.sync(context);
        }

        @Override
        public void onPanelState(boolean leftOpen, boolean rightOpen) {
        }

        @Override
        public void onPlanHandleDrag(boolean blocked) {
        }

        @Override
        public void onPageBackAvailable(boolean available) {
        }

        @Override
        public void onPluginBackState(boolean settingsOpen, boolean pluginPageOpen,
                                      boolean previousSessionAvailable,
                                      boolean swipeAvailable) {
        }

        @Override
        public void onSidebarChatOpen(boolean open) {
        }

        @Override
        public void onStartVoice() {
        }

        @Override
        public void onLegacyPromptImport() {
        }

        @Override
        public boolean onDownloadStart(String token, String name, String mime, long size) {
            return false;
        }

        @Override
        public boolean onDownloadChunk(String token, String base64) {
            return false;
        }

        @Override
        public boolean onDownloadFinish(String token) {
            return false;
        }

        @Override
        public void onDownloadCancel(String token) {
        }

        @Override
        public void onDownloadFailed(String token, String reason) {
        }

        @Override
        public void onDownloadName(String name) {
        }

        @Override
        public void onHorizontalScroll(boolean horizontal) {
        }

        @Override
        public void onHaptic(int kind) {
        }

        @Override
        public void onTableFullscreen(boolean open) {
        }

        @Override
        public void onBrowserPane(String action, String key, String url,
                                  double x, double y, double width, double height,
                                  double dpr) {
        }
    }
}
