package dev.markus.dsh.browser;

import dev.markus.dsh.R;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.os.Message;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.webkit.SslErrorHandler;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.net.http.SslError;
import android.view.View;
import android.webkit.HttpAuthHandler;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import android.window.OnBackInvokedCallback;
import android.window.OnBackInvokedDispatcher;
import androidx.appcompat.app.AppCompatActivity;
import java.util.ArrayList;
import java.util.List;
import dev.markus.dsh.config.AccessProfile;
import dev.markus.dsh.config.AccessProfileStore;
import dev.markus.dsh.config.AppConfig;
import dev.markus.dsh.lock.AppLockGuard;
import dev.markus.dsh.lock.SecureScreen;
import dev.markus.dsh.ui.ThemeUtil;
import dev.markus.dsh.web.ExternalLinkRules;

/**
 * Navegador nativo do app para páginas que recusam aparecer dentro de uma
 * moldura, como o painel Navegador do DSH faz por iframe no modo web.
 *
 * É um WebView comum, sem a ponte da página do DSH e sem credencial do
 * servidor: pedido de autenticação é cancelado, certificado inválido é
 * sempre recusado e endereço de servidor configurado nem carrega. O voltar
 * do sistema usa o histórico do WebView e sai desta tela sem histórico.
 */
public class BrowserActivity extends AppCompatActivity {

    public static final String EXTRA_URL = "dev.markus.dsh.browser.URL";

    private static final String STATE_URL = "dev.markus.dsh.browser.stateUrl";
    private static final String STATE_ADDRESS =
            "dev.markus.dsh.browser.stateAddress";
    private static final String STATE_WEBVIEW =
            "dev.markus.dsh.browser.stateWebView";

    private WebView web;
    private EditText address;
    private ImageButton backButton;
    private ImageButton forwardButton;
    private ProgressBar progress;
    private View errorPanel;
    private TextView errorTitle;
    private TextView errorMessage;
    private AppLockGuard lockGuard;
    private List<String> serverUrls = new ArrayList<>();
    private Bundle restoredState;
    private boolean contentReady;
    private boolean fatalError;
    private boolean backRegistered;
    private String mainUrl;

    private final OnBackInvokedCallback backCallback = this::handleBack;

    public static Intent intent(Context context, String url) {
        Intent intent = new Intent(context, BrowserActivity.class);
        intent.putExtra(EXTRA_URL, url);
        return intent;
    }

    /**
     * Servidores DSH configurados: o ativo com os alternativos e todos os
     * perfis de acesso salvos. O navegador nativo nunca abre nenhum deles.
     */
    public static List<String> configuredServerUrls(Context context) {
        List<String> urls = new ArrayList<>();
        addServerUrl(urls, AppConfig.url(context));
        urls.addAll(AppConfig.alternativeUrls(context));
        for (AccessProfile profile : AccessProfileStore.loadAll(context)) {
            addServerUrl(urls, profile.url());
            urls.addAll(profile.alternativeUrls());
        }
        return urls;
    }

    private static void addServerUrl(List<String> urls, String url) {
        if (url != null && !url.trim().isEmpty() && !urls.contains(url)) {
            urls.add(url);
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeUtil.applySettings(this);
        super.onCreate(savedInstanceState);
        ThemeUtil.applySystemBars(this);
        SecureScreen.apply(this);
        restoredState = savedInstanceState;
        lockGuard = new AppLockGuard(this);
        lockGuard.restoreState(savedInstanceState);
        if (lockGuard.blocksOnCreate()) {
            return;
        }
        buildContent();
    }

    private void buildContent() {
        setContentView(R.layout.activity_browser);
        SecureScreen.apply(this);
        serverUrls = configuredServerUrls(this);
        web = findViewById(R.id.browserWeb);
        address = findViewById(R.id.browserAddress);
        backButton = findViewById(R.id.browserBack);
        forwardButton = findViewById(R.id.browserForward);
        ImageButton reloadButton = findViewById(R.id.browserReload);
        progress = findViewById(R.id.browserProgress);
        errorPanel = findViewById(R.id.browserErrorPanel);
        errorTitle = findViewById(R.id.browserErrorTitle);
        errorMessage = findViewById(R.id.browserErrorMessage);
        backButton.setOnClickListener(v -> {
            if (web != null && web.canGoBack()) {
                web.goBack();
            }
        });
        forwardButton.setOnClickListener(v -> {
            if (web != null && web.canGoForward()) {
                web.goForward();
            }
        });
        reloadButton.setOnClickListener(v -> {
            if (web != null) {
                web.reload();
            }
        });
        findViewById(R.id.browserExternal).setOnClickListener(v -> {
            String url = web == null ? null : web.getUrl();
            if (url == null || url.isEmpty()) {
                url = address.getText().toString();
            }
            openExternalUrl(url);
        });
        findViewById(R.id.browserRetry).setOnClickListener(v -> {
            hideError();
            if (web != null && web.getUrl() != null) {
                web.reload();
            } else {
                submitAddress();
            }
        });
        address.setOnEditorActionListener((view, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_GO
                    || actionId == EditorInfo.IME_ACTION_DONE) {
                submitAddress();
                return true;
            }
            return false;
        });
        configureWebView();
        registerBackCallback();
        if (restoredState != null
                && restoredState.containsKey(STATE_WEBVIEW)) {
            web.restoreState(restoredState);
            String savedAddress = restoredState.getString(STATE_ADDRESS);
            if (savedAddress != null) {
                address.setText(savedAddress);
            }
        } else {
            String initial = restoredState == null
                    ? getIntent().getStringExtra(EXTRA_URL)
                    : restoredState.getString(STATE_URL);
            if (initial != null && !initial.trim().isEmpty()) {
                loadParsed(initial);
            }
        }
        updateNavButtons();
        contentReady = true;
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

    private void registerBackCallback() {
        if (backRegistered) {
            return;
        }
        getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                OnBackInvokedDispatcher.PRIORITY_DEFAULT, backCallback);
        backRegistered = true;
    }

    private void handleBack() {
        if (web != null && web.canGoBack()) {
            web.goBack();
        } else {
            finish();
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (!contentReady || web == null) {
            return;
        }
        String url = intent.getStringExtra(EXTRA_URL);
        if (url != null && !url.trim().isEmpty()) {
            loadParsed(url);
        }
    }

    private void loadParsed(String raw) {
        BrowserUrlRules.Result result = BrowserUrlRules.parse(raw, serverUrls);
        if (!result.ok) {
            address.setError(getString(errorRes(result.error)));
            showError(R.string.browser_error_load_title,
                    errorRes(result.error));
            return;
        }
        hideError();
        address.setText(result.url);
        web.loadUrl(result.url);
    }

    private void submitAddress() {
        BrowserUrlRules.Result result = BrowserUrlRules.parse(
                address.getText().toString(), serverUrls);
        if (!result.ok) {
            address.setError(getString(errorRes(result.error)));
            return;
        }
        address.clearFocus();
        InputMethodManager input = (InputMethodManager)
                getSystemService(Context.INPUT_METHOD_SERVICE);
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
        if (url == null || url.trim().isEmpty()) {
            toast(getString(R.string.toast_link));
            return;
        }
        Uri uri;
        try {
            uri = Uri.parse(url.trim());
        } catch (RuntimeException error) {
            toast(getString(R.string.toast_link));
            return;
        }
        if (!ExternalLinkRules.isAllowedScheme(uri.getScheme())) {
            toast(getString(R.string.toast_link));
            return;
        }
        if (BrowserUrlRules.parse(url, serverUrls).error
                == BrowserUrlRules.Error.SERVER) {
            toast(getString(R.string.browser_error_server));
            return;
        }
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, uri));
        } catch (Exception error) {
            toast(getString(R.string.toast_link));
        }
    }

    private void showError(int titleRes, int messageRes) {
        fatalError = true;
        errorTitle.setText(titleRes);
        errorMessage.setText(messageRes);
        errorPanel.setVisibility(View.VISIBLE);
        if (web != null) {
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
        if (web != null) {
            web.setVisibility(View.VISIBLE);
        }
    }

    private void updateNavButtons() {
        if (web == null || backButton == null || forwardButton == null) {
            return;
        }
        backButton.setEnabled(web.canGoBack());
        forwardButton.setEnabled(web.canGoForward());
    }

    private void toast(String text) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        ThemeUtil.applySystemBars(this);
        SecureScreen.apply(this);
        if (!contentReady || lockGuard.blocksWithCover()) {
            return;
        }
        if (web != null) {
            web.onResume();
        }
    }

    @Override
    protected void onPause() {
        if (web != null) {
            web.onPause();
        }
        super.onPause();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode,
                                    Intent data) {
        if (lockGuard.handleResult(requestCode, resultCode)) {
            if (resultCode == RESULT_OK && !isFinishing() && !contentReady) {
                buildContent();
            }
            return;
        }
        super.onActivityResult(requestCode, resultCode, data);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        if (lockGuard != null) {
            lockGuard.onSaveInstanceState(outState);
        }
        if (web != null) {
            web.saveState(outState);
            outState.putBoolean(STATE_WEBVIEW, true);
            String url = web.getUrl();
            outState.putString(STATE_URL, url == null ? mainUrl : url);
            outState.putString(STATE_ADDRESS,
                    address == null ? null : address.getText().toString());
        }
        super.onSaveInstanceState(outState);
    }

    @Override
    protected void onDestroy() {
        if (backRegistered) {
            getOnBackInvokedDispatcher().unregisterOnBackInvokedCallback(
                    backCallback);
            backRegistered = false;
        }
        if (web != null) {
            web.stopLoading();
            web.setWebChromeClient(null);
            web.setWebViewClient(null);
            web.setDownloadListener(null);
            web.destroy();
            web = null;
        }
        super.onDestroy();
    }

    private final class BrowserWebChromeClient extends WebChromeClient {

        @Override
        public void onProgressChanged(WebView view, int newProgress) {
            if (progress == null) {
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
            // window.open e target=_blank carregam na mesma tela: o WebView
            // de transporte só pega o endereço e entrega para este.
            WebView transport = new WebView(BrowserActivity.this);
            transport.getSettings().setJavaScriptEnabled(true);
            transport.setWebViewClient(new WebViewClient() {
                @Override
                public void onPageStarted(WebView startedView, String url,
                                          Bitmap favicon) {
                    BrowserUrlRules.Result result = BrowserUrlRules.parse(
                            url, serverUrls);
                    if (result.ok && web != null) {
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
                        showError(R.string.browser_error_invalid,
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
