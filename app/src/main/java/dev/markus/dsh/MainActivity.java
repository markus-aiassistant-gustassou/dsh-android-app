package dev.markus.dsh;

import android.app.Activity;
import android.app.ActionBar;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.SubMenu;
import android.view.View;
import android.view.WindowManager;
import android.webkit.ConsoleMessage;
import android.webkit.CookieManager;
import android.webkit.DownloadListener;
import android.webkit.HttpAuthHandler;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

/**
 * Tela principal: mostra a interface do DSH dentro de um WebView e resolve o
 * Basic Auth do proxy sem incomodar o usuário a cada abertura.
 */
public class MainActivity extends Activity {

    private static final String TAG = "DSH";
    private static final String TAILSCALE_PACKAGE = "com.tailscale.ipn";
    private static final int REQ_FILE = 1001;
    private static final int REQ_SETUP = 1002;
    private static final int MENU_RELOAD = 1;
    private static final int MENU_SETUP = 2;
    private static final int MENU_RECOVERY = 3;
    private static final int MENU_KEEP_SCREEN = 4;
    private static final int MENU_FULLSCREEN = 5;
    private static final int MENU_THEME = 6;
    private static final int MENU_THEME_SYSTEM = 7;
    private static final int MENU_THEME_LIGHT = 8;
    private static final int MENU_THEME_DARK = 9;

    private WebView web;
    private ProgressBar progress;
    private View errorPanel;
    private TextView errorText;
    private ValueCallback<Uri[]> fileCallback;
    private int authFailures;
    private long lastAuthMs;
    private boolean rendererGone;
    private boolean keepScreenOn;
    private boolean barHidden;
    private String baseUrl;
    private Uri baseUri;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeUtil.apply(this);
        super.onCreate(savedInstanceState);
        if (!AppConfig.isConfigured(this)) {
            startActivityForResult(new Intent(this, SetupActivity.class), REQ_SETUP);
            return;
        }
        showApp();
    }

    private void showApp() {
        baseUrl = AppConfig.url(this);
        baseUri = Uri.parse(baseUrl);
        setContentView(R.layout.activity_main);

        progress = findViewById(R.id.progress);
        errorPanel = findViewById(R.id.errorPanel);
        errorText = findViewById(R.id.errorText);
        web = findViewById(R.id.web);

        boolean debuggable = (getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0;
        if (debuggable) {
            WebView.setWebContentsDebuggingEnabled(true);
        }

        WebSettings settings = web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setLoadsImagesAutomatically(true);
        settings.setSupportZoom(false);
        settings.setBuiltInZoomControls(false);
        settings.setUseWideViewPort(false);

        web.setWebViewClient(new Client());
        web.setWebChromeClient(new Chrome());
        web.setDownloadListener(new DownloadListener() {
            @Override
            public void onDownloadStart(String url, String userAgent, String contentDisposition,
                                        String mimeType, long contentLength) {
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
                } catch (Exception e) {
                    toast(getString(R.string.toast_download));
                }
            }
        });

        findViewById(R.id.btnRetry).setOnClickListener(v -> retry());
        findViewById(R.id.btnTailscale).setOnClickListener(v -> openTailscale());
        findViewById(R.id.btnRecovery).setOnClickListener(v -> loadPath("/__dsh-recovery"));
        findViewById(R.id.btnSetup).setOnClickListener(v -> startActivityForResult(
                new Intent(MainActivity.this, SetupActivity.class), REQ_SETUP));
        findViewById(R.id.restoreBar).setOnClickListener(v -> setBarHidden(false));

        barHidden = AppConfig.isBarHidden(this);
        applyBarVisibility();
        loadPath("");
    }

    private void loadPath(String path) {
        hideError();
        progress.setVisibility(View.VISIBLE);
        progress.setProgress(0);
        web.loadUrl(path.isEmpty() ? baseUrl : baseUrl + path);
    }

    private void retry() {
        authFailures = 0;
        hideError();
        if (rendererGone) {
            rendererGone = false;
            recreate();
            return;
        }
        loadPath("");
    }

    private void openTailscale() {
        Intent intent = getPackageManager().getLaunchIntentForPackage(TAILSCALE_PACKAGE);
        if (intent == null) {
            toast(getString(R.string.toast_no_tailscale));
            return;
        }
        try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        } catch (Exception e) {
            toast(getString(R.string.toast_no_tailscale));
        }
    }

    private void showError(String message, boolean offline) {
        progress.setVisibility(View.GONE);
        errorText.setText(message);
        findViewById(R.id.btnTailscale).setVisibility(offline ? View.VISIBLE : View.GONE);
        errorPanel.setVisibility(View.VISIBLE);
    }

    private void hideError() {
        if (errorPanel != null) {
            errorPanel.setVisibility(View.GONE);
        }
    }

    private boolean isSameServer(Uri uri) {
        if (baseUri == null || uri == null) {
            return false;
        }
        String scheme = uri.getScheme();
        if (!"http".equals(scheme) && !"https".equals(scheme)) {
            return false;
        }
        String host = baseUri.getHost();
        if (host == null || !host.equalsIgnoreCase(uri.getHost())) {
            return false;
        }
        return portOf(baseUri) == portOf(uri);
    }

    private static int portOf(Uri uri) {
        int port = uri.getPort();
        if (port != -1) {
            return port;
        }
        return "https".equals(uri.getScheme()) ? 443 : 80;
    }

    private void toast(String text) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (web != null) {
            web.onResume();
        }
    }

    @Override
    protected void onPause() {
        if (web != null) {
            web.onPause();
        }
        CookieManager.getInstance().flush();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (web != null) {
            web.destroy();
            web = null;
        }
        super.onDestroy();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode == REQ_FILE) {
            if (fileCallback != null) {
                fileCallback.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(resultCode, data));
                fileCallback = null;
            }
            return;
        }
        if (requestCode == REQ_SETUP) {
            if (resultCode == RESULT_OK) {
                authFailures = 0;
                if (web == null) {
                    recreate();
                } else {
                    baseUrl = AppConfig.url(this);
                    baseUri = Uri.parse(baseUrl);
                    loadPath("");
                }
            } else if (web == null) {
                finish();
            }
            return;
        }
        super.onActivityResult(requestCode, resultCode, data);
    }

    @Override
    public void onBackPressed() {
        if (barHidden) {
            setBarHidden(false);
            return;
        }
        if (web != null && web.canGoBack()) {
            web.goBack();
            return;
        }
        super.onBackPressed();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        menu.add(0, MENU_RELOAD, 0, R.string.menu_reload);
        menu.add(0, MENU_SETUP, 1, R.string.menu_setup);
        menu.add(0, MENU_RECOVERY, 2, R.string.menu_recovery);
        MenuItem keep = menu.add(0, MENU_KEEP_SCREEN, 3, R.string.menu_keep_screen);
        keep.setCheckable(true);
        MenuItem full = menu.add(0, MENU_FULLSCREEN, 4, R.string.menu_fullscreen);
        full.setCheckable(true);
        SubMenu theme = menu.addSubMenu(0, MENU_THEME, 5, R.string.menu_theme);
        theme.setGroupCheckable(0, true, true);
        theme.add(0, MENU_THEME_SYSTEM, 0, R.string.theme_system).setCheckable(true);
        theme.add(0, MENU_THEME_LIGHT, 1, R.string.theme_light).setCheckable(true);
        theme.add(0, MENU_THEME_DARK, 2, R.string.theme_dark).setCheckable(true);
        return true;
    }

    @Override
    public boolean onPrepareOptionsMenu(Menu menu) {
        MenuItem keep = menu.findItem(MENU_KEEP_SCREEN);
        if (keep != null) {
            keep.setChecked(keepScreenOn);
        }
        MenuItem full = menu.findItem(MENU_FULLSCREEN);
        if (full != null) {
            full.setChecked(barHidden);
        }
        int mode = AppConfig.themeMode(this);
        MenuItem system = menu.findItem(MENU_THEME_SYSTEM);
        if (system != null) {
            system.setChecked(mode == AppConfig.THEME_SYSTEM);
        }
        MenuItem light = menu.findItem(MENU_THEME_LIGHT);
        if (light != null) {
            light.setChecked(mode == AppConfig.THEME_LIGHT);
        }
        MenuItem dark = menu.findItem(MENU_THEME_DARK);
        if (dark != null) {
            dark.setChecked(mode == AppConfig.THEME_DARK);
        }
        return super.onPrepareOptionsMenu(menu);
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        switch (item.getItemId()) {
            case MENU_RELOAD:
                retry();
                return true;
            case MENU_SETUP:
                startActivityForResult(new Intent(this, SetupActivity.class), REQ_SETUP);
                return true;
            case MENU_RECOVERY:
                loadPath("/__dsh-recovery");
                return true;
            case MENU_KEEP_SCREEN:
                keepScreenOn = !keepScreenOn;
                item.setChecked(keepScreenOn);
                if (keepScreenOn) {
                    getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                } else {
                    getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                }
                return true;
            case MENU_FULLSCREEN:
                setBarHidden(!barHidden);
                return true;
            case MENU_THEME_SYSTEM:
                changeTheme(AppConfig.THEME_SYSTEM);
                return true;
            case MENU_THEME_LIGHT:
                changeTheme(AppConfig.THEME_LIGHT);
                return true;
            case MENU_THEME_DARK:
                changeTheme(AppConfig.THEME_DARK);
                return true;
            default:
                return super.onOptionsItemSelected(item);
        }
    }

    private void changeTheme(int mode) {
        AppConfig.setThemeMode(this, mode);
        recreate();
    }

    private void setBarHidden(boolean hidden) {
        barHidden = hidden;
        AppConfig.setBarHidden(this, hidden);
        applyBarVisibility();
        invalidateOptionsMenu();
    }

    private void applyBarVisibility() {
        ActionBar bar = getActionBar();
        if (bar != null) {
            if (barHidden) {
                bar.hide();
            } else {
                bar.show();
            }
        }
        View handle = findViewById(R.id.restoreBar);
        if (handle != null) {
            handle.setVisibility(barHidden ? View.VISIBLE : View.GONE);
        }
    }

    private class Client extends WebViewClient {

        @Override
        public void onPageStarted(WebView view, String url, Bitmap favicon) {
            progress.setVisibility(View.VISIBLE);
        }

        @Override
        public void onPageFinished(WebView view, String url) {
            progress.setVisibility(View.GONE);
        }

        @Override
        public void onReceivedHttpAuthRequest(WebView view, HttpAuthHandler handler, String host, String realm) {
            long now = System.currentTimeMillis();
            if (now - lastAuthMs > 15000L) {
                authFailures = 0;
            }
            lastAuthMs = now;

            // Só entrega credenciais ao próprio servidor configurado.
            if (baseUri == null || baseUri.getHost() == null
                    || !baseUri.getHost().equalsIgnoreCase(host)) {
                handler.cancel();
                return;
            }

            String user = AppConfig.user(MainActivity.this);
            String pass = AppConfig.pass(MainActivity.this);
            if (user.isEmpty() && pass.isEmpty()) {
                handler.cancel();
                startActivityForResult(new Intent(MainActivity.this, SetupActivity.class), REQ_SETUP);
                return;
            }
            if (authFailures >= 2) {
                handler.cancel();
                showError(getString(R.string.error_auth), false);
                return;
            }
            authFailures++;
            handler.proceed(user, pass);
        }

        @Override
        public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
            if (request.isForMainFrame()) {
                showError(getString(R.string.error_offline), true);
            }
        }

        @Override
        public void onReceivedHttpError(WebView view, WebResourceRequest request, WebResourceResponse response) {
            if (request.isForMainFrame() && response.getStatusCode() >= 500) {
                showError(getString(R.string.error_server), false);
            }
        }

        @Override
        public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
            Uri uri = request.getUrl();
            if (isSameServer(uri)) {
                return false;
            }
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, uri));
            } catch (Exception e) {
                toast(getString(R.string.toast_link));
            }
            return true;
        }

        @Override
        public boolean onRenderProcessGone(WebView view, RenderProcessGoneDetail detail) {
            rendererGone = true;
            showError(getString(R.string.error_interface), true);
            return true;
        }
    }

    private class Chrome extends WebChromeClient {

        @Override
        public void onProgressChanged(WebView view, int newProgress) {
            progress.setProgress(newProgress);
            if (newProgress >= 100) {
                progress.setVisibility(View.GONE);
            } else {
                progress.setVisibility(View.VISIBLE);
            }
        }

        @Override
        public boolean onConsoleMessage(ConsoleMessage message) {
            Log.d(TAG, "console: " + message.message() + " (" + message.lineNumber() + ")");
            return true;
        }

        @Override
        public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback, FileChooserParams params) {
            if (fileCallback != null) {
                fileCallback.onReceiveValue(null);
            }
            fileCallback = callback;
            try {
                startActivityForResult(params.createIntent(), REQ_FILE);
            } catch (Exception e) {
                fileCallback = null;
                return false;
            }
            return true;
        }
    }
}
