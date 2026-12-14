package dev.markus.dsh;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.graphics.Bitmap;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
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
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * Tela principal: mostra a interface do DSH dentro de um WebView e resolve o
 * Basic Auth do proxy sem incomodar o usuário a cada abertura.
 */
public class MainActivity extends Activity {

    private static final String TAG = "DSH";
    private static final String TAILSCALE_PACKAGE = "com.tailscale.ipn";
    private static final int REQ_FILE = 1001;
    private static final int REQ_SETUP = 1002;
    private static final int REQ_CREDENTIALS = 1003;
    private WebView web;
    private ProgressBar progress;
    private View errorPanel;
    private TextView errorText;
    private View topBar;
    private View sideBar;
    private ImageButton sideHide;
    private ImageButton sideOverflow;
    private ImageButton sideMute;
    private ImageButton sideFullscreen;
    private View content;
    private ImageButton restoreBar;
    private ValueCallback<Uri[]> fileCallback;
    private int authFailures;
    private long lastAuthMs;
    private boolean rendererGone;
    private boolean keepScreenOn;
    private boolean barHidden;
    private boolean muted;
    private boolean showMute;
    private boolean showFullscreen;
    private int position;
    private int appliedPosition;
    private String baseUrl;
    private Uri baseUri;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeUtil.apply(this);
        super.onCreate(savedInstanceState);
        if (!AppConfig.isConfigured(this)) {
            startActivityForResult(new Intent(this, CredentialsActivity.class), REQ_CREDENTIALS);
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
        sideBar = findViewById(R.id.sideBar);
        sideHide = findViewById(R.id.sideHide);
        sideOverflow = findViewById(R.id.sideOverflow);
        sideMute = findViewById(R.id.sideMute);
        sideFullscreen = findViewById(R.id.sideFullscreen);
        content = findViewById(R.id.content);
        restoreBar = findViewById(R.id.restoreBar);
        position = AppConfig.barPosition(this);
        appliedPosition = position;
        barHidden = AppConfig.isBarHidden(this);
        muted = AppConfig.isMuted(this);
        showMute = AppConfig.isShowMute(this);
        showFullscreen = AppConfig.isShowFullscreen(this);
        View overflowButton = findViewById(R.id.overflow);
        View hideButton = findViewById(R.id.hideBar);
        buildLayout();
        installOverflowGesture(overflowButton);
        installOverflowGesture(sideOverflow);
        installHideGesture(hideButton);
        installHideGesture(sideHide);
        installBarGesture();
        installRestoreGesture();
        sideMute.setOnClickListener(v -> toggleMute());
        sideFullscreen.setOnClickListener(v -> setBarHidden(true));
        updateMuteUi();
        updateMuteVisibility();
        updateFullscreenVisibility();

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
                new Intent(MainActivity.this, CredentialsActivity.class), REQ_CREDENTIALS));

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
        if (web != null && AppConfig.barPosition(this) != appliedPosition) {
            recreate();
            return;
        }
        muted = AppConfig.isMuted(this);
        showMute = AppConfig.isShowMute(this);
        showFullscreen = AppConfig.isShowFullscreen(this);
        updateMuteUi();
        updateMuteVisibility();
        updateFullscreenVisibility();
        applyMute();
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
            // Ajustes de exibição: o onResume aplica a posição e os botões.
            return;
        }
        if (requestCode == REQ_CREDENTIALS) {
            if (resultCode == RESULT_OK) {
                authFailures = 0;
                baseUrl = AppConfig.url(this);
                baseUri = Uri.parse(baseUrl);
                if (web == null) {
                    recreate();
                } else {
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
        if (id == R.id.menu_credentials) {
            startActivityForResult(new Intent(this, CredentialsActivity.class), REQ_CREDENTIALS);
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

    private void buildLayout() {
        topBar.setTranslationX(0f);
        topBar.setTranslationY(0f);
        topBar.setAlpha(1f);
        sideBar.setTranslationX(0f);
        sideBar.setTranslationY(0f);
        sideBar.setAlpha(1f);
        content.setTranslationX(0f);
        content.setTranslationY(0f);

        if (position == AppConfig.POSITION_TOP) {
            topBar.setVisibility(View.VISIBLE);
            sideBar.setVisibility(View.GONE);
        } else {
            topBar.setVisibility(View.GONE);
            sideBar.setVisibility(View.VISIBLE);
            // Altura limitada ao tamanho das laterais de cima e de baixo da
            // tela (a largura), centrada na altura do conteúdo.
            int sideHeight = getResources().getDisplayMetrics().widthPixels;
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(dp(56), sideHeight);
            lp.gravity = (position == AppConfig.POSITION_LEFT ? Gravity.LEFT : Gravity.RIGHT)
                    | Gravity.CENTER_VERTICAL;
            sideBar.setLayoutParams(lp);
            configureSideBar();
        }
        configureHandle();
    }

    private void configureSideBar() {
        boolean left = position == AppConfig.POSITION_LEFT;
        sideHide.setImageResource(left
                ? R.drawable.ic_chevron_left : R.drawable.ic_chevron_right);
        TypedValue value = new TypedValue();
        getTheme().resolveAttribute(android.R.attr.colorPrimary, value, true);
        GradientDrawable background = new GradientDrawable();
        background.setColor(value.data);
        float radius = dp(16);
        if (left) {
            background.setCornerRadii(new float[]{
                    0f, 0f, radius, radius, radius, radius, 0f, 0f});
        } else {
            background.setCornerRadii(new float[]{
                    radius, radius, 0f, 0f, 0f, 0f, radius, radius});
        }
        sideBar.setBackground(background);
    }

    private void configureHandle() {
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) restoreBar.getLayoutParams();
        lp.leftMargin = 0;
        lp.topMargin = 0;
        lp.rightMargin = 0;
        lp.bottomMargin = 0;
        switch (position) {
            case AppConfig.POSITION_LEFT:
                lp.width = dp(28);
                lp.height = dp(64);
                lp.gravity = Gravity.LEFT | Gravity.CENTER_VERTICAL;
                lp.leftMargin = dp(6);
                restoreBar.setImageResource(R.drawable.ic_chevron_right);
                restoreBar.setPadding(dp(2), dp(2), dp(2), dp(2));
                break;
            case AppConfig.POSITION_RIGHT:
                lp.width = dp(28);
                lp.height = dp(64);
                lp.gravity = Gravity.RIGHT | Gravity.CENTER_VERTICAL;
                lp.rightMargin = dp(6);
                restoreBar.setImageResource(R.drawable.ic_chevron_left);
                restoreBar.setPadding(dp(2), dp(2), dp(2), dp(2));
                break;
            default:
                lp.width = dp(64);
                lp.height = dp(28);
                lp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
                lp.topMargin = dp(6);
                restoreBar.setImageResource(R.drawable.ic_chevron_down);
                restoreBar.setPadding(dp(6), dp(6), dp(6), dp(6));
                break;
        }
        restoreBar.setLayoutParams(lp);
    }

    private View activeBar() {
        return position == AppConfig.POSITION_TOP ? topBar : sideBar;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void applyBarVisibility() {
        if (position == AppConfig.POSITION_TOP) {
            topBar.setVisibility(barHidden ? View.GONE : View.VISIBLE);
        } else {
            sideBar.setVisibility(barHidden ? View.GONE : View.VISIBLE);
        }
        topBar.setTranslationX(0f);
        topBar.setTranslationY(0f);
        topBar.setAlpha(1f);
        sideBar.setTranslationX(0f);
        sideBar.setTranslationY(0f);
        sideBar.setAlpha(1f);
        content.setTranslationX(0f);
        content.setTranslationY(0f);
        restoreBar.setVisibility(barHidden ? View.VISIBLE : View.GONE);
        restoreBar.setAlpha(1f);
    }

    private void toggleMute() {
        muted = !muted;
        AppConfig.setMuted(this, muted);
        updateMuteUi();
        applyMute();
    }

    private void updateMuteUi() {
        if (sideMute == null) {
            return;
        }
        sideMute.setImageResource(muted ? R.drawable.ic_volume_off : R.drawable.ic_volume_up);
        sideMute.setContentDescription(getString(muted
                ? R.string.action_unmute : R.string.action_mute));
    }

    private void updateMuteVisibility() {
        if (sideMute != null) {
            sideMute.setVisibility(showMute ? View.VISIBLE : View.GONE);
        }
    }

    private void updateFullscreenVisibility() {
        if (sideFullscreen != null) {
            sideFullscreen.setVisibility(showFullscreen ? View.VISIBLE : View.GONE);
        }
    }

    private void applyMute() {
        if (web != null) {
            web.evaluateJavascript(muteScript(muted), null);
        }
    }

    private String muteScript(boolean muted) {
        try (InputStream in = getResources().openRawResource(R.raw.mute)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] chunk = new byte[4096];
            int read;
            while ((read = in.read(chunk)) > 0) {
                out.write(chunk, 0, read);
            }
            String script = new String(out.toByteArray(), StandardCharsets.UTF_8);
            return script.replace("__MUTED__", muted ? "true" : "false");
        } catch (Exception e) {
            return "";
        }
    }

    private void animateBar(final boolean hidden) {
        if (position == AppConfig.POSITION_TOP) {
            animateTopBar(hidden);
        } else {
            animateSideBar(hidden);
        }
    }

    private void animateTopBar(final boolean hidden) {
        final int extent = dp(56);
        final int duration = AppConfig.animationDuration(this);
        final int handleDuration = Math.max(80, duration / 2);
        topBar.animate().cancel();
        content.animate().cancel();

        Runnable endAction = new Runnable() {
            @Override
            public void run() {
                if (!barHidden) {
                    return;
                }
                content.animate().cancel();
                topBar.setVisibility(View.GONE);
                topBar.setTranslationX(0f);
                topBar.setTranslationY(0f);
                topBar.setAlpha(1f);
                content.setTranslationX(0f);
                content.setTranslationY(0f);
                restoreBar.setVisibility(View.VISIBLE);
                restoreBar.setAlpha(0f);
                restoreBar.animate().alpha(1f).setDuration(handleDuration).start();
            }
        };

        if (hidden) {
            topBar.animate()
                    .translationY(-extent)
                    .alpha(0f)
                    .setDuration(duration)
                    .setInterpolator(new AccelerateInterpolator())
                    .withEndAction(endAction)
                    .start();
            content.animate()
                    .translationY(-extent)
                    .setDuration(duration)
                    .setInterpolator(new AccelerateInterpolator())
                    .start();
        } else {
            topBar.setVisibility(View.VISIBLE);
            topBar.setTranslationY(-extent);
            topBar.setAlpha(0f);
            content.setTranslationY(-extent);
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

    private void animateSideBar(final boolean hidden) {
        final int extent = dp(56);
        final int duration = AppConfig.animationDuration(this);
        final int handleDuration = Math.max(80, duration / 2);
        final float offset = position == AppConfig.POSITION_RIGHT ? extent : -extent;
        sideBar.animate().cancel();

        if (hidden) {
            sideBar.animate()
                    .translationX(offset)
                    .alpha(0f)
                    .setDuration(duration)
                    .setInterpolator(new AccelerateInterpolator())
                    .withEndAction(new Runnable() {
                        @Override
                        public void run() {
                            if (!barHidden) {
                                return;
                            }
                            sideBar.setVisibility(View.GONE);
                            sideBar.setTranslationX(0f);
                            sideBar.setAlpha(1f);
                            restoreBar.setVisibility(View.VISIBLE);
                            restoreBar.setAlpha(0f);
                            restoreBar.animate().alpha(1f).setDuration(handleDuration).start();
                        }
                    })
                    .start();
        } else {
            sideBar.setVisibility(View.VISIBLE);
            sideBar.setTranslationX(offset);
            sideBar.setAlpha(0f);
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
            sideBar.animate()
                    .translationX(0f)
                    .alpha(1f)
                    .setDuration(duration)
                    .setInterpolator(new DecelerateInterpolator())
                    .start();
        }
    }
    private void installBarGesture() {
        final int threshold = gestureThreshold();
        View.OnTouchListener listener = new View.OnTouchListener() {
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
                        if (isHideSwipe(dx, dy, threshold)) {
                            setBarHidden(true);
                        }
                        return true;
                    }
                    default:
                        return true;
                }
            }
        };
        topBar.setOnTouchListener(listener);
        sideBar.setOnTouchListener(listener);
    }

    private int gestureThreshold() {
        // Na lateral a faixa tem só 56dp; um limite menor evita exigir um
        // deslize maior do que o próprio espaço da barra.
        return position == AppConfig.POSITION_TOP ? dp(48) : dp(24);
    }

    private void installHideGesture(View button) {
        final int threshold = gestureThreshold();
        button.setOnTouchListener(new View.OnTouchListener() {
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
                        boolean tap = Math.abs(dx) < threshold && Math.abs(dy) < threshold;
                        if (tap || isHideSwipe(dx, dy, threshold)) {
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

    private void installOverflowGesture(View button) {
        final int threshold = gestureThreshold();
        button.setOnTouchListener(new View.OnTouchListener() {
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
                        if (isHideSwipe(dx, dy, threshold)) {
                            setBarHidden(true);
                        } else if (Math.abs(dx) < threshold && Math.abs(dy) < threshold) {
                            showMenu(view);
                        }
                        return true;
                    }
                    default:
                        return true;
                }
            }
        });
    }

    private boolean isHideSwipe(float dx, float dy, int threshold) {
        if (position == AppConfig.POSITION_LEFT) {
            return Math.abs(dx) > Math.abs(dy) && dx < -threshold;
        }
        if (position == AppConfig.POSITION_RIGHT) {
            return Math.abs(dx) > Math.abs(dy) && dx > threshold;
        }
        return Math.abs(dy) > Math.abs(dx) && dy < -threshold;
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
            applyMute();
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
                startActivityForResult(new Intent(MainActivity.this, CredentialsActivity.class), REQ_CREDENTIALS);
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
