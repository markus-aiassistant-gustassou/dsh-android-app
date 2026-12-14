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

    private WebView web;
    private ProgressBar progress;
    private View errorPanel;
    private TextView errorText;
    private ValueCallback<Uri[]> fileCallback;
    private int authFailures;
    private long lastAuthMs;
    private boolean rendererGone;
    private boolean keepScreenOn;
    private String baseUrl;
    private Uri baseUri;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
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
        if (web != null && web.canGoBack()) {
            web.goBack();
            return;
        }
        super.onBackPressed();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        menu.add(0, 1, 0, R.string.menu_reload);
        menu.add(0, 2, 1, R.string.menu_setup);
        menu.add(0, 3, 2, R.string.menu_recovery);
        MenuItem keep = menu.add(0, 4, 3, R.string.menu_keep_screen);
        keep.setCheckable(true);
        keep.setChecked(keepScreenOn);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        switch (item.getItemId()) {
            case 1:
                retry();
                return true;
            case 2:
                startActivityForResult(new Intent(this, SetupActivity.class), REQ_SETUP);
                return true;
            case 3:
                loadPath("/__dsh-recovery");
                return true;
            case 4:
                keepScreenOn = !keepScreenOn;
                item.setChecked(keepScreenOn);
                if (keepScreenOn) {
                    getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                } else {
                    getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                }
                return true;
            default:
                return super.onOptionsItemSelected(item);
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

