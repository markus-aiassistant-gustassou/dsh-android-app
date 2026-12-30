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
import android.webkit.SslErrorHandler;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.net.http.SslError;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.List;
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
    private List<String> serverUrls;
    private boolean destroyed;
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
        this.serverUrls = servers == null
                ? new ArrayList<String>() : new ArrayList<>(servers);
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
            if (!destroyed && web.canGoBack()) {
                web.goBack();
            }
        });
        forwardButton.setOnClickListener(v -> {
            if (!destroyed && web.canGoForward()) {
                web.goForward();
            }
        });
        reloadButton.setOnClickListener(v -> {
            if (!destroyed) {
                web.reload();
            }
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
            hideError();
            if (!destroyed && web.getUrl() != null) {
                web.reload();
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
        serverUrls = servers == null
                ? new ArrayList<String>() : new ArrayList<>(servers);
    }

    void loadParsed(String raw) {
        if (destroyed || raw == null || raw.trim().isEmpty()) {
            return;
        }
        BrowserUrlRules.Result result = BrowserUrlRules.parse(raw, serverUrls);
        if (!result.ok) {
            address.setError(context.getString(errorRes(result.error)));
            showError(R.string.browser_error_load_title,
                    errorRes(result.error));
            return;
        }
        hideError();
        address.setText(result.url);
        web.loadUrl(result.url);
    }

    boolean canGoBack() {
        return !destroyed && web.canGoBack();
    }

    void goBack() {
        if (!destroyed && web.canGoBack()) {
            web.goBack();
        }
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
        web.setWebViewClient(new BrowserWebClient());
        web.setWebChromeClient(new BrowserWebChromeClient());
        web.setDownloadListener((url, userAgent, contentDisposition,
                                 mimeType, contentLength) ->
                openExternalUrl(url));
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
        if (BrowserUrlRules.parse(url, serverUrls).error
                == BrowserUrlRules.Error.SERVER) {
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
            // window.open e target=_blank carregam na mesma sessão: o WebView
            // de transporte só pega o endereço e entrega para este.
            WebView transport = new WebView(context);
            transport.getSettings().setJavaScriptEnabled(true);
            transport.setWebViewClient(new WebViewClient() {
                @Override
                public void onPageStarted(WebView startedView, String url,
                                          Bitmap favicon) {
                    BrowserUrlRules.Result result = BrowserUrlRules.parse(
                            url, serverUrls);
                    if (result.ok && !destroyed) {
                        hideError();
                        web.loadUrl(result.url);
                    }
                    startedView.post(startedView::destroy);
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
            mainUrl = url;
            hideError();
            if (url != null
                    && BrowserUrlRules.parse(url, serverUrls).error
                            == BrowserUrlRules.Error.SERVER) {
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
