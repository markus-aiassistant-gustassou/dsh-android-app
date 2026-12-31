package dev.markus.dsh.browser;

import dev.markus.dsh.R;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Message;
import android.view.LayoutInflater;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.webkit.HttpAuthHandler;
import android.webkit.CookieManager;
import android.webkit.SslErrorHandler;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.net.http.SslError;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.webkit.ScriptHandler;
import androidx.webkit.WebViewCompat;
import androidx.webkit.WebViewFeature;
import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import dev.markus.dsh.ui.ThemeUtil;
import dev.markus.dsh.web.ExternalLinkRules;

/**
 * Uma aba do navegador nativo: WebView comum com barra própria, sem a ponte
 * da página do DSH e sem credencial do servidor. Pedido de autenticação é
 * cancelado, certificado inválido é sempre recusado e endereço de servidor
 * configurado nem carrega.
 */
final class BrowserTabSession {

    private final Context context;
    private final String key;
    private final View root;
    private final WebView web;
    private final EditText address;
    private final ImageButton backButton;
    private final ImageButton forwardButton;
    private final ProgressBar progress;
    private final View errorPanel;
    private final TextView errorTitle;
    private final TextView errorMessage;
    private volatile List<String> serverUrls;
    private volatile boolean destroyed;
    private ScriptHandler webSocketHandler;
    private boolean webSocketRuleReady;
    private boolean fatalError;
    private String mainUrl;

    BrowserTabSession(Context context, String key, List<String> servers,
                      android.view.ViewGroup parent) {
        // O layout usa atributos do Material 3, que a tema da tela principal
        // não tem: inflar com o contexto das telas de configuração.
        Context themed = context instanceof Activity
                ? ThemeUtil.settingsContext((Activity) context) : context;
        this.context = themed;
        this.key = key;
        this.serverUrls = immutableServers(servers);
        root = LayoutInflater.from(themed)
                .inflate(R.layout.view_browser_pane, parent, false);
        web = root.findViewById(R.id.browserWeb);
        address = root.findViewById(R.id.browserAddress);
        backButton = root.findViewById(R.id.browserBack);
        forwardButton = root.findViewById(R.id.browserForward);
        ImageButton reloadButton = root.findViewById(R.id.browserReload);
        progress = root.findViewById(R.id.browserProgress);
        errorPanel = root.findViewById(R.id.browserErrorPanel);
        errorTitle = root.findViewById(R.id.browserErrorTitle);
        errorMessage = root.findViewById(R.id.browserErrorMessage);
        backButton.setOnClickListener(v -> {
            goBack();
        });
        forwardButton.setOnClickListener(v -> {
            goForward();
        });
        reloadButton.setOnClickListener(v -> {
            reloadWithGuard();
        });
        android.widget.ImageButton externalButton =
                root.findViewById(R.id.browserExternal);
        applyIconTint(backButton);
        applyIconTint(forwardButton);
        applyIconTint(reloadButton);
        applyIconTint(externalButton);
        externalButton.setOnClickListener(v -> {
            String url = destroyed ? null : web.getUrl();
            if (url == null || url.isEmpty()) {
                url = address.getText().toString();
            }
            openExternalUrl(url);
        });
        root.findViewById(R.id.browserRetry).setOnClickListener(v -> {
            if (!destroyed && web.getUrl() != null) {
                reloadWithGuard();
            } else {
                submitAddress();
            }
        });
        address.setOnEditorActionListener((view, actionId, event) -> {
            boolean enterKey = event != null
                    && event.getKeyCode() == android.view.KeyEvent.KEYCODE_ENTER
                    && event.getAction() == android.view.KeyEvent.ACTION_DOWN;
            if (actionId == EditorInfo.IME_ACTION_GO
                    || actionId == EditorInfo.IME_ACTION_DONE || enterKey) {
                submitAddress();
                return true;
            }
            return false;
        });
        configureWebView();
    }

    // Os desenhos dos ícones são brancos e recebem a cor por código: a tela
    // principal não usa a fábrica do AppCompat, então app:tint do layout
    // seria ignorado aqui.
    private void applyIconTint(ImageButton button) {
        android.util.TypedValue value = new android.util.TypedValue();
        if (context.getTheme().resolveAttribute(
                com.google.android.material.R.attr.colorOnSurface,
                value, true)) {
            button.setImageTintList(
                    android.content.res.ColorStateList.valueOf(value.data));
        }
    }

    String key() {
        return key;
    }

    View root() {
        return root;
    }

    void updateServers(List<String> servers) {
        List<String> next = immutableServers(servers);
        if (next.equals(serverUrls)) {
            return;
        }
        String openUrl = currentUrl();
        serverUrls = next;
        updateWebSocketRule();
        switch (BrowserWebSocketRules.pageActionAfterServerChange(
                openUrl, serverUrls, webSocketRuleReady)) {
            case BLOCK_SERVER:
                clearBlockedPage(R.string.browser_error_server);
                break;
            case BLOCK_UNSUPPORTED:
                clearBlockedPage(R.string.browser_error_webview_update);
                break;
            case RELOAD:
                reloadWithGuard();
                break;
            case KEEP:
            default:
                break;
        }
    }

    String loadParsed(String raw) {
        if (destroyed || raw == null || raw.trim().isEmpty()) {
            return null;
        }
        BrowserUrlRules.Result result = BrowserUrlRules.parse(raw, serverUrls);
        if (!result.ok) {
            address.setError(context.getString(errorRes(result.error)));
            showError(R.string.browser_error_load_title,
                    errorRes(result.error));
            return null;
        }
        if (!ensureWebSocketRuleForLoad()) {
            return null;
        }
        hideError();
        address.setText(result.url);
        web.loadUrl(result.url);
        return result.url;
    }

    String currentUrl() {
        if (mainUrl != null && !mainUrl.isEmpty()) {
            return mainUrl;
        }
        return web == null ? null : web.getUrl();
    }

    boolean canGoBack() {
        return !destroyed && web.canGoBack();
    }

    void goBack() {
        if (destroyed || !web.canGoBack() || !ensureWebSocketRuleForLoad()) {
            return;
        }
        web.goBack();
    }

    void goForward() {
        if (destroyed || !web.canGoForward() || !ensureWebSocketRuleForLoad()) {
            return;
        }
        web.goForward();
    }

    void pauseWeb() {
        if (!destroyed) {
            web.onPause();
        }
    }

    void resumeWeb() {
        if (!destroyed) {
            web.onResume();
        }
    }

    void destroy() {
        if (destroyed) {
            return;
        }
        destroyed = true;
        if (webSocketHandler != null) {
            try {
                webSocketHandler.remove();
            } catch (RuntimeException ignored) {
                // A pagina pode ja ter sido destruida pelo Chromium.
            }
            webSocketHandler = null;
        }
        webSocketRuleReady = false;
        web.stopLoading();
        web.setWebChromeClient(null);
        web.setWebViewClient(null);
        web.setDownloadListener(null);
        web.destroy();
    }

    private void configureWebView() {
        WebSettings settings = web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setLoadsImagesAutomatically(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setSupportMultipleWindows(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, false);
        web.setWebViewClient(new BrowserWebClient());
        web.setWebChromeClient(new BrowserWebChromeClient());
        web.setDownloadListener((url, userAgent, contentDisposition,
                                 mimeType, contentLength) ->
                openExternalUrl(url));
        updateWebSocketRule();
    }

    private void clearBlockedPage(int messageRes) {
        if (destroyed) {
            return;
        }
        web.stopLoading();
        mainUrl = "about:blank";
        address.setText("");
        web.loadUrl("about:blank");
        showError(R.string.browser_error_load_title, messageRes);
    }

    private boolean reloadWithGuard() {
        if (destroyed || !ensureWebSocketRuleForLoad()) {
            return false;
        }
        hideError();
        web.reload();
        return true;
    }

    private void updateWebSocketRule() {
        if (webSocketHandler != null) {
            try {
                webSocketHandler.remove();
            } catch (RuntimeException ignored) {
                // O documento antigo pode ter sido descarregado.
            }
            webSocketHandler = null;
        }
        webSocketRuleReady = false;
        if (destroyed) {
            return;
        }
        try {
            if (!WebViewFeature.isFeatureSupported(
                    WebViewFeature.DOCUMENT_START_SCRIPT)) {
                return;
            }
            webSocketHandler = WebViewCompat.addDocumentStartJavaScript(
                    web,
                    BrowserWebSocketRules.documentStartScript(serverUrls),
                    Collections.singleton("*"));
            webSocketRuleReady = webSocketHandler != null;
        } catch (RuntimeException error) {
            webSocketHandler = null;
            webSocketRuleReady = false;
        }
    }

    private boolean ensureWebSocketRuleForLoad() {
        if (serverUrls.isEmpty() || webSocketRuleReady) {
            return true;
        }
        showError(R.string.browser_error_load_title,
                R.string.browser_error_webview_update);
        return false;
    }

    private void submitAddress() {
        if (destroyed) {
            return;
        }
        BrowserUrlRules.Result result = BrowserUrlRules.parse(
                address.getText().toString(), serverUrls);
        if (!result.ok) {
            address.setError(context.getString(errorRes(result.error)));
            return;
        }
        if (!ensureWebSocketRuleForLoad()) {
            return;
        }
        address.clearFocus();
        InputMethodManager input = (InputMethodManager)
                context.getSystemService(Context.INPUT_METHOD_SERVICE);
        if (input != null) {
            input.hideSoftInputFromWindow(address.getWindowToken(), 0);
        }
        hideError();
        web.loadUrl(result.url);
    }

    private int errorRes(BrowserUrlRules.Error error) {
        if (error == BrowserUrlRules.Error.SERVER) {
            return R.string.browser_error_server;
        }
        return R.string.browser_error_invalid;
    }

    private void openExternalUrl(String url) {
        if (destroyed || url == null || url.trim().isEmpty()) {
            toast(context.getString(R.string.toast_link));
            return;
        }
        Uri uri;
        try {
            uri = Uri.parse(url.trim());
        } catch (RuntimeException error) {
            toast(context.getString(R.string.toast_link));
            return;
        }
        if (!ExternalLinkRules.isAllowedScheme(uri.getScheme())) {
            toast(context.getString(R.string.toast_link));
            return;
        }
        if (BrowserUrlRules.isConfiguredServerRequest(url, serverUrls)) {
            toast(context.getString(R.string.browser_error_server));
            return;
        }
        try {
            context.startActivity(new Intent(Intent.ACTION_VIEW, uri));
        } catch (Exception error) {
            toast(context.getString(R.string.toast_link));
        }
    }

    private void showError(int titleRes, int messageRes) {
        fatalError = true;
        errorTitle.setText(titleRes);
        errorMessage.setText(messageRes);
        errorPanel.setVisibility(View.VISIBLE);
        if (!destroyed) {
            web.setVisibility(View.INVISIBLE);
        }
        if (progress != null) {
            progress.setVisibility(View.GONE);
        }
    }

    private void hideError() {
        fatalError = false;
        if (errorPanel != null) {
            errorPanel.setVisibility(View.GONE);
        }
        if (!destroyed) {
            web.setVisibility(View.VISIBLE);
        }
    }

    private void updateNavButtons() {
        if (destroyed) {
            return;
        }
        backButton.setEnabled(web.canGoBack());
        forwardButton.setEnabled(web.canGoForward());
    }

    private void toast(String text) {
        Toast.makeText(context, text, Toast.LENGTH_SHORT).show();
    }

    private static List<String> immutableServers(List<String> servers) {
        if (servers == null || servers.isEmpty()) {
            return Collections.emptyList();
        }
        return Collections.unmodifiableList(new ArrayList<>(servers));
    }

    private static WebResourceResponse blockedResponse() {
        return new WebResourceResponse("text/plain", "utf-8", 403, "Forbidden",
                Collections.<String, String>emptyMap(),
                new ByteArrayInputStream(new byte[0]));
    }

    private final class BrowserWebChromeClient extends WebChromeClient {

        @Override
        public void onProgressChanged(WebView view, int newProgress) {
            if (progress == null || destroyed) {
                return;
            }
            progress.setVisibility(newProgress >= 100
                    ? View.GONE : View.VISIBLE);
            progress.setProgress(newProgress);
        }

        @Override
        public boolean onCreateWindow(WebView view, boolean isDialog,
                                      boolean isUserGesture,
                                      Message resultMsg) {
            // window.open e target=_blank carregam na mesma sessão. O WebView
            // de transporte nao acessa a rede: intercepta a primeira navegacao,
            // valida o endereco e so entao entrega para este WebView.
            if (resultMsg == null || !(resultMsg.obj instanceof WebView.WebViewTransport)) {
                return false;
            }
            WebView transport = new WebView(context);
            transport.getSettings().setJavaScriptEnabled(false);
            transport.getSettings().setDomStorageEnabled(false);
            transport.getSettings().setAllowFileAccess(false);
            transport.getSettings().setAllowContentAccess(false);
            transport.setWebViewClient(new WebViewClient() {
                private final AtomicBoolean captured = new AtomicBoolean(false);

                private void capture(String url) {
                    if (url == null || url.trim().isEmpty()
                            || !captured.compareAndSet(false, true)) {
                        return;
                    }
                    BrowserUrlRules.Result result = BrowserUrlRules.parse(
                            url, serverUrls);
                    if (result.ok && !destroyed) {
                        web.post(() -> {
                            if (!destroyed && ensureWebSocketRuleForLoad()) {
                                hideError();
                                web.loadUrl(result.url);
                            }
                        });
                    }
                    transport.post(transport::destroy);
                }

                @Override
                public WebResourceResponse shouldInterceptRequest(
                        WebView startedView, WebResourceRequest request) {
                    if (request != null && request.isForMainFrame()
                            && request.getUrl() != null) {
                        capture(request.getUrl().toString());
                    }
                    return blockedResponse();
                }

                @Override
                public boolean shouldOverrideUrlLoading(WebView startedView,
                                                        WebResourceRequest request) {
                    if (request != null && request.getUrl() != null) {
                        capture(request.getUrl().toString());
                    }
                    return true;
                }

                @Override
                public void onPageStarted(WebView startedView, String url,
                                          Bitmap favicon) {
                    capture(url);
                }
            });
            WebView.WebViewTransport transportObject =
                    (WebView.WebViewTransport) resultMsg.obj;
            transportObject.setWebView(transport);
            resultMsg.sendToTarget();
            return true;
        }
    }

    private final class BrowserWebClient extends WebViewClient {

        @Override
        public void onPageStarted(WebView view, String url, Bitmap favicon) {
            if (url != null && url.startsWith("about:")) {
                mainUrl = url;
                updateNavButtons();
                return;
            }
            mainUrl = url;
            hideError();
            if (url != null
                    && (BrowserUrlRules.parse(url, serverUrls).error
                            == BrowserUrlRules.Error.SERVER
                        || BrowserUrlRules.isConfiguredServerRequest(
                                url, serverUrls))) {
                view.stopLoading();
                showError(R.string.browser_error_load_title,
                        R.string.browser_error_server);
                return;
            }
            if (address != null && !address.isFocused()
                    && url != null && !url.isEmpty()) {
                address.setText(url);
            }
            updateNavButtons();
        }

        @Override
        public WebResourceResponse shouldInterceptRequest(
                WebView view, WebResourceRequest request) {
            if (request == null || request.getUrl() == null) {
                return null;
            }
            if (BrowserUrlRules.isConfiguredServerRequest(
                    request.getUrl().toString(), serverUrls)) {
                if (request.isForMainFrame()) {
                    web.post(() -> {
                        if (!destroyed) {
                            web.stopLoading();
                            showError(R.string.browser_error_load_title,
                                    R.string.browser_error_server);
                        }
                    });
                }
                return blockedResponse();
            }
            return null;
        }

        @Override
        public void onPageFinished(WebView view, String url) {
            if (progress != null) {
                progress.setVisibility(View.GONE);
            }
            if (!fatalError) {
                hideError();
            }
            updateNavButtons();
        }

        @Override
        public boolean shouldOverrideUrlLoading(WebView view,
                                                 WebResourceRequest request) {
            if (request == null || !request.isForMainFrame()) {
                return false;
            }
            Uri uri = request.getUrl();
            String scheme = uri == null ? null : uri.getScheme();
            if ("http".equalsIgnoreCase(scheme)
                    || "https".equalsIgnoreCase(scheme)) {
                BrowserUrlRules.Result result = BrowserUrlRules.parse(
                        uri.toString(), serverUrls);
                if (!result.ok) {
                    if (result.error == BrowserUrlRules.Error.SERVER) {
                        showError(R.string.browser_error_load_title,
                                R.string.browser_error_server);
                    }
                    return true;
                }
                return false;
            }
            if (ExternalLinkRules.isAllowedScheme(scheme)) {
                openExternalUrl(uri.toString());
            }
            return true;
        }

        @Override
        public void onReceivedSslError(WebView view,
                                       SslErrorHandler handler,
                                       SslError error) {
            handler.cancel();
            String url = error == null ? null : error.getUrl();
            if (url != null && url.equals(mainUrl)) {
                showError(R.string.browser_error_ssl_title,
                        R.string.browser_error_ssl_message);
            }
        }

        @Override
        public void onReceivedHttpAuthRequest(WebView view,
                                              HttpAuthHandler handler,
                                              String hostName, String realm) {
            handler.cancel();
        }

        @Override
        public void onReceivedError(WebView view,
                                    WebResourceRequest request,
                                    WebResourceError error) {
            if (request != null && request.isForMainFrame()) {
                showError(R.string.browser_error_load_title,
                        R.string.browser_error_load_message);
            }
        }
    }
}
