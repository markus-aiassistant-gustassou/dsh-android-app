package dev.markus.dsh;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.view.SubMenu;
import android.view.View;
import android.view.WindowManager;
import android.view.animation.AccelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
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
import android.widget.PopupMenu;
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
    private WebView web;
    private ProgressBar progress;
    private View errorPanel;
    private TextView errorText;
    private View topBar;
    private View content;
    private View restoreBar;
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
        topBar = findViewById(R.id.topBar);
        content = findViewById(R.id.content);
        restoreBar = findViewById(R.id.restoreBar);
        findViewById(R.id.overflow).setOnClickListener(this::showMenu);
        findViewById(R.id.hideBar).setOnClickListener(v -> setBarHidden(true));
        installTopBarGesture();
        installRestoreGesture();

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

    private void showMenu(View anchor) {
        PopupMenu popup = new PopupMenu(this, anchor);
        popup.getMenuInflater().inflate(R.menu.main_menu, popup.getMenu());
        Menu menu = popup.getMenu();
        MenuItem keep = menu.findItem(R.id.menu_keep_screen);
        if (keep != null) {
            keep.setChecked(keepScreenOn);
        }
        MenuItem full = menu.findItem(R.id.menu_fullscreen);
        if (full != null) {
            full.setChecked(barHidden);
        }
        int mode = AppConfig.themeMode(this);
        MenuItem themeItem = menu.findItem(R.id.menu_theme);
        SubMenu theme = themeItem == null ? null : themeItem.getSubMenu();
        if (theme != null) {
            int checkedId = mode == AppConfig.THEME_LIGHT
                    ? R.id.menu_theme_light
                    : mode == AppConfig.THEME_DARK ? R.id.menu_theme_dark : R.id.menu_theme_system;
            MenuItem checked = theme.findItem(checkedId);
            if (checked != null) {
                checked.setChecked(true);
            }
        }
        popup.setOnMenuItemClickListener(this::onMenuAction);
        popup.show();
    }

    private boolean onMenuAction(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.menu_reload) {
            retry();
            return true;
        }
        if (id == R.id.menu_setup) {
            startActivityForResult(new Intent(this, SetupActivity.class), REQ_SETUP);
            return true;
        }
        if (id == R.id.menu_recovery) {
            loadPath("/__dsh-recovery");
            return true;
        }
        if (id == R.id.menu_keep_screen) {
            keepScreenOn = !keepScreenOn;
            item.setChecked(keepScreenOn);
            if (keepScreenOn) {
                getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            } else {
                getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            }
            return true;
        }
        if (id == R.id.menu_fullscreen) {
            setBarHidden(!barHidden);
            return true;
        }
        if (id == R.id.menu_theme_system) {
            changeTheme(AppConfig.THEME_SYSTEM);
            return true;
        }
        if (id == R.id.menu_theme_light) {
            changeTheme(AppConfig.THEME_LIGHT);
            return true;
        }
        if (id == R.id.menu_theme_dark) {
            changeTheme(AppConfig.THEME_DARK);
            return true;
        }
        return false;
    }

    private void changeTheme(int mode) {
        AppConfig.setThemeMode(this, mode);
        recreate();
    }

    private void setBarHidden(boolean hidden) {
        if (barHidden == hidden) {
            return;
        }
        barHidden = hidden;
        AppConfig.setBarHidden(this, hidden);
        animateBar(hidden);
    }

    private void applyBarVisibility() {
        if (topBar != null) {
            topBar.setVisibility(barHidden ? View.GONE : View.VISIBLE);
            topBar.setTranslationY(0f);
            topBar.setAlpha(1f);
        }
        if (content != null) {
            content.setTranslationY(0f);
        }
        if (restoreBar != null) {
            restoreBar.setVisibility(barHidden ? View.VISIBLE : View.GONE);
            restoreBar.setAlpha(1f);
        }
    }

    private void animateBar(final boolean hidden) {
        final float height = getResources().getDisplayMetrics().density * 56f;
        final int duration = AppConfig.animationDuration(this);
        final int handleDuration = Math.max(80, duration / 2);
        topBar.animate().cancel();
        content.animate().cancel();

        if (hidden) {
            topBar.animate()
                    .translationY(-height)
                    .alpha(0f)
                    .setDuration(duration)
                    .setInterpolator(new AccelerateInterpolator())
                    .withEndAction(new Runnable() {
                        @Override
                        public void run() {
                            if (!barHidden) {
                                return;
                            }
                            content.animate().cancel();
                            topBar.setVisibility(View.GONE);
                            topBar.setTranslationY(0f);
                            topBar.setAlpha(1f);
                            content.setTranslationY(0f);
                            restoreBar.setVisibility(View.VISIBLE);
                            restoreBar.setAlpha(0f);
                            restoreBar.animate().alpha(1f).setDuration(handleDuration).start();
                        }
                    })
                    .start();
            content.animate()
                    .translationY(-height)
                    .setDuration(duration)
                    .setInterpolator(new AccelerateInterpolator())
                    .start();
        } else {
            topBar.setVisibility(View.VISIBLE);
            topBar.setTranslationY(-height);
            topBar.setAlpha(0f);
            content.setTranslationY(-height);
            if (restoreBar.getVisibility() == View.VISIBLE) {
                restoreBar.animate()
                        .alpha(0f)
                        .setDuration(handleDuration)
                        .withEndAction(new Runnable() {
                            @Override
                            public void run() {
                                if (barHidden) {
                                    return;
                                }
                                restoreBar.setVisibility(View.GONE);
                                restoreBar.setAlpha(1f);
                            }
                        })
                        .start();
            }
            topBar.animate()
                    .translationY(0f)
                    .alpha(1f)
                    .setDuration(duration)
                    .setInterpolator(new DecelerateInterpolator())
                    .start();
            content.animate()
                    .translationY(0f)
                    .setDuration(duration)
                    .setInterpolator(new DecelerateInterpolator())
                    .start();
        }
    }

    private void installTopBarGesture() {
        final int threshold = (int) (48 * getResources().getDisplayMetrics().density);
        topBar.setOnTouchListener(new View.OnTouchListener() {
            private float downX;
            private float downY;

            @Override
            public boolean onTouch(View view, MotionEvent event) {
                switch (event.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        downX = event.getX();
                        downY = event.getY();
                        return true;
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL: {
                        float dx = event.getX() - downX;
                        float dy = event.getY() - downY;
                        if (Math.abs(dy) > Math.abs(dx) && dy < -threshold) {
                            setBarHidden(true);
                        }
                        return true;
                    }
                    default:
                        return true;
                }
            }
        });
    }

    private void installRestoreGesture() {
        restoreBar.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View view, MotionEvent event) {
                if (event.getActionMasked() == MotionEvent.ACTION_UP) {
                    setBarHidden(false);
                }
                return true;
            }
        });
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
