package dev.markus.dsh.web;

import android.graphics.Bitmap;
import android.net.Uri;
import android.net.http.SslError;
import android.os.SystemClock;
import android.webkit.HttpAuthHandler;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.SslErrorHandler;
import dev.markus.dsh.connection.ServerRules;
import dev.markus.dsh.main.MainActivity;



/**
 * Navegação, autenticação do proxy e tratamento de erros do WebView.
 */
public final class DshWebViewClient extends WebViewClient {

    private final MainActivity activity;
    private int authFailures;
    private long lastAuthMs;

    public DshWebViewClient(MainActivity activity) {
        this.activity = activity;
    }

    public void resetAuthFailures() {
        authFailures = 0;
        lastAuthMs = 0L;
    }

    @Override
    public void onPageStarted(WebView view, String url, Bitmap favicon) {
        activity.onPageStarted(url);
    }

    @Override
    public void onPageFinished(WebView view, String url) {
        activity.onPageFinished(url);
    }

    @Override
    public void onReceivedHttpAuthRequest(WebView view, HttpAuthHandler handler,
                                          String hostName, String realm) {
        long now = SystemClock.elapsedRealtime();
        if (now - lastAuthMs > 15000L) {
            authFailures = 0;
        }
        lastAuthMs = now;

        // view.getUrl() só muda depois do commit. Numa troca de servidor ou
        // failover, a URL do pedido atual é a navegação principal que está
        // sendo carregada, não a página anterior.
        if (!activity.isAllowedAuthHost(hostName)) {
            handler.cancel();
            return;
        }
        String targetUrl = activity.authNavigationUrl();
        if (targetUrl != null && !targetUrl.isEmpty()) {
            Uri target;
            try {
                target = Uri.parse(targetUrl);
            } catch (RuntimeException error) {
                handler.cancel();
                return;
            }
            if (!activity.isSameServer(target)
                    || !ServerRules.sameHost(target.getHost(), hostName)) {
                handler.cancel();
                return;
            }
        }

        String user = activity.username();
        String pass = activity.password();
        if (user.isEmpty() && pass.isEmpty()) {
            handler.cancel();
            activity.openCredentials();
            return;
        }
        if (activity.hasPasswordError()) {
            handler.cancel();
            activity.showAuthError();
            return;
        }
        authFailures = HttpAuthRules.recordFailure(
                authFailures, handler.useHttpAuthUsernamePassword());
        if (HttpAuthRules.shouldBlock(authFailures)) {
            handler.cancel();
            activity.showAuthError();
            return;
        }
        handler.proceed(user, pass);
    }

    @Override
    public void onReceivedSslError(WebView view, SslErrorHandler handler, SslError error) {
        // Nunca aceite certificado inválido. O painel dedicado só abre para
        // a navegação principal; sub-recurso fica só no cancelamento.
        handler.cancel();
        String url = error == null ? null : error.getUrl();
        if (WebErrorRules.isMainFrameSslError(url, activity.authNavigationUrl())) {
            activity.onSslError(url);
        }
    }

    @Override
    public void onReceivedError(WebView view, WebResourceRequest request,
                                WebResourceError error) {
        if (WebErrorRules.shouldDeliverError(request.isForMainFrame(), error.getErrorCode())) {
            activity.onWebError(request.isForMainFrame(), error.getErrorCode());
        }
    }

    @Override
    public void onReceivedHttpError(WebView view, WebResourceRequest request,
                                    WebResourceResponse response) {
        boolean hasAuthChallenge = false;
        java.util.Map<String, String> headers = response.getResponseHeaders();
        if (headers != null) {
            for (String name : headers.keySet()) {
                if ("WWW-Authenticate".equalsIgnoreCase(name)) {
                    hasAuthChallenge = true;
                    break;
                }
            }
        }
        activity.onWebHttpError(request.isForMainFrame(), response.getStatusCode(),
                hasAuthChallenge);
    }

    @Override
    public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
        Uri uri = request.getUrl();
        if (!request.isForMainFrame()) {
            return false;
        }
        if (activity.isSameServer(uri)) {
            return false;
        }
        if (!ExternalLinkRules.isAllowedScheme(uri.getScheme())) {
            return true;
        }
        activity.openExternal(uri);
        return true;
    }

    @Override
    public boolean onRenderProcessGone(WebView view, RenderProcessGoneDetail detail) {
        activity.onRendererGone();
        return true;
    }
}
