package dev.markus.dsh;

import android.app.Activity;
import android.app.KeyguardManager;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.content.pm.ApplicationInfo;
import android.graphics.Color;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewTreeObserver;
import android.view.WindowManager;
import android.webkit.CookieManager;
import android.webkit.DownloadListener;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import java.lang.ref.WeakReference;

/**
 * Tela principal: mostra a interface do DSH dentro de um WebView e resolve o
 * Basic Auth do proxy sem incomodar o usuário a cada abertura.
 */
public class MainActivity extends Activity {

    private static final String TAILSCALE_PACKAGE = "com.tailscale.ipn";
    private static final int REQ_FILE = 1001;
    private static final int REQ_SETUP = 1002;
    private static final int REQ_CREDENTIALS = 1003;
    private static final int REQ_LOCK = 1004;
    private static WeakReference<MainActivity> current = new WeakReference<>(null);
    private WebView web;
    private PageScripts pageScripts;
    private EdgeSwipeLayout edgeSwipe;
    private SwipeRefreshLayout swipe;
    private ProgressBar progress;
    private View errorPanel;
    private TextView errorText;
    private SideBarController sideBarController;
    private View content;
    private ValueCallback<Uri[]> fileCallback;
    private DshWebViewClient webClient;
    private boolean rendererGone;
    private boolean keepScreenOn;
    private boolean muted;
    private boolean pullRefresh;
    private boolean notifyServiceStarted;
    private int appliedTheme;
    private boolean appliedTouchMode;
    private int appliedTextSize;
    private int lastContentHeight;
    private ViewTreeObserver.OnGlobalLayoutListener layoutListener;
    private String baseUrl;
    private Uri baseUri;
    private boolean pageLoaded;
    private boolean leftPanelOpen;
    private boolean rightPanelOpen;
    private boolean autoReconnect;
    private boolean activityResumed;
    private boolean reconnectScheduled;
    private int reconnectAttempt;
    private boolean networkCallbackRegistered;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final Runnable reconnectRunnable = new Runnable() {
        @Override
        public void run() {
            reconnectScheduled = false;
            if (!autoReconnect || !activityResumed || web == null
                    || isFinishing() || isDestroyed()) {
                return;
            }
            reconnectAttempt++;
            retryNow();
        }
    };
    private final Runnable recoveryRunnable = new Runnable() {
        @Override
        public void run() {
            if (!rendererGone || isFinishing() || isDestroyed()) {
                return;
            }
            if (!AppModules.isEnabled(MainActivity.this, ModuleId.WEBVIEW_RECOVERY)) {
                return;
            }
            retryNow();
        }
    };
    private final ConnectivityManager.NetworkCallback networkCallback =
            new ConnectivityManager.NetworkCallback() {
                @Override
                public void onAvailable(Network network) {
                    runOnUiThread(() -> {
                        if (!autoReconnect || !activityResumed || errorPanel == null
                                || errorPanel.getVisibility() != View.VISIBLE) {
                            return;
                        }
                        cancelReconnect();
                        reconnectAttempt = 0;
                        mainHandler.post(() -> {
                            if (autoReconnect && activityResumed && web != null
                                    && !isFinishing() && !isDestroyed()) {
                                retryNow();
                            }
                        });
                    });
                }
            };
    private boolean lockRequested;
    private String pendingShareText;
    private String pendingShortcut;
    private String pendingApprovalId;
    private String pendingApprovalDecision;
    private int shareTries;
    private int approvalTries;
    private boolean shareRetryPending;
    private boolean approvalRetryPending;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeUtil.apply(this);
        super.onCreate(savedInstanceState);
        ThemeUtil.applySystemBars(this);
        current = new WeakReference<>(this);
        captureIntent(getIntent());
        setIntent(new Intent(Intent.ACTION_MAIN));
        if (!AppConfig.isConfigured(this)) {
            startActivityForResult(new Intent(this, CredentialsActivity.class), REQ_CREDENTIALS);
            return;
        }
        if (needsLock()) {
            requestLock();
            return;
        }
        showApp();
        applyPendingShortcut();
    }

    private void showApp() {
        baseUrl = AppConfig.url(this);
        baseUri = Uri.parse(baseUrl);
        leftPanelOpen = false;
        rightPanelOpen = false;
        autoReconnect = AppModules.isEnabled(this, ModuleId.AUTO_RECONNECT);
        setContentView(R.layout.activity_main);

        progress = findViewById(R.id.progress);
        errorPanel = findViewById(R.id.errorPanel);
        errorText = findViewById(R.id.errorText);
        web = findViewById(R.id.web);
        pageScripts = new PageScripts(this, web);
        edgeSwipe = findViewById(R.id.edgeSwipe);
        swipe = findViewById(R.id.swipe);
        content = findViewById(android.R.id.content);
        sideBarController = new SideBarController(this, new SideBarController.Listener() {
            @Override
            public void openSettings() {
                MainActivity.this.openSettings();
            }

            @Override
            public void reloadPage() {
                retry();
            }

            @Override
            public void toggleMute() {
                MainActivity.this.toggleMute();
            }

            @Override
            public void openDshPanel(EdgeSwipeRules.Side side) {
                MainActivity.this.openDshPanel(side);
            }
        });
        sideBarController.install();
        muted = AppModules.isEnabled(this, ModuleId.MUTE_START);
        sideBarController.setMuted(muted);
        pullRefresh = AppModules.isEnabled(this, ModuleId.PULL_REFRESH);
        appliedTheme = AppConfig.themeMode(this);
        appliedTouchMode = AppModules.isEnabled(this, ModuleId.TOUCH);
        appliedTextSize = AppConfig.textSize(this);
        keepScreenOn = AppModules.isEnabled(this, ModuleId.KEEP_SCREEN);
        swipe.setEnabled(pullRefresh);
        swipe.setOnRefreshListener(() -> web.reload());
        edgeSwipe.setOnEdgeSwipeListener((side, opening) -> {
            if (opening) {
                openDshPanel(side);
            } else {
                closeDshPanel(side);
            }
        });
        edgeSwipe.setSwipeEnabled(AppModules.isEnabled(this, ModuleId.PANEL_SWIPE));
        applyKeepScreen();
        NotificationCenter.ensureChannels(this);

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
        settings.setAllowFileAccess(false);

        webClient = new DshWebViewClient(this);
        web.setWebViewClient(webClient);
        web.setWebChromeClient(new DshChromeClient(this));
        web.addJavascriptInterface(new DshNotifyBridge(this, new DshNotifyBridge.Listener() {
            @Override
            public void onPost(String kind, String id, String title, String body) {
                notifyPost(kind, id, title, body);
            }

            @Override
            public void onDismiss(String kind) {
                NotificationCenter.dismiss(MainActivity.this, kind);
            }

            @Override
            public void onPanelState(boolean leftOpen, boolean rightOpen) {
                notifyPanelState(leftOpen, rightOpen);
            }

            @Override
            public void onSessionState(boolean active) {
                NotificationCenter.setSessionActive(active);
                notifyServiceStarted = NotifyService.sync(MainActivity.this);
            }
        }), "DSHNotify");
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
        findViewById(R.id.btnCredentials).setOnClickListener(v -> startActivityForResult(
                new Intent(MainActivity.this, CredentialsActivity.class), REQ_CREDENTIALS));

        installLayoutWatcher();
        loadPath("");
    }

    private void captureIntent(Intent intent) {
        if (intent == null) {
            return;
        }
        String action = intent.getAction();
        if (Intent.ACTION_SEND.equals(action)) {
            CharSequence text = intent.getCharSequenceExtra(Intent.EXTRA_TEXT);
            if (text != null) {
                String value = text.toString();
                if (!value.trim().isEmpty()) {
                    pendingShareText = value;
                    shareTries = 0;
                }
            }
            return;
        }
        if (AppShortcuts.ACTION_RELOAD.equals(action)
                || AppShortcuts.ACTION_SETTINGS.equals(action)) {
            pendingShortcut = action;
        }
    }

    private void applyPendingShortcut() {
        if (pendingShortcut == null || web == null) {
            return;
        }
        String action = pendingShortcut;
        pendingShortcut = null;
        if (AppShortcuts.ACTION_SETTINGS.equals(action)) {
            openSettings();
        } else if (AppShortcuts.ACTION_RELOAD.equals(action)) {
            if (pageLoaded) {
                retry();
            }
        }
    }

    private boolean isDeviceSecure() {
        KeyguardManager manager = (KeyguardManager) getSystemService(KEYGUARD_SERVICE);
        return manager != null && manager.isDeviceSecure();
    }

    private boolean needsLock() {
        boolean enabled = AppModules.isEnabled(this, ModuleId.APP_LOCK);
        boolean secure = isDeviceSecure();
        if (!enabled || !secure) {
            DshApp.markUnlocked();
            return false;
        }
        return LockRules.shouldLock(true, true, DshApp.isUnlocked(),
                DshApp.backgroundSince(), SystemClock.elapsedRealtime(),
                AppConfig.lockTimeout(this));
    }

    private void requestLock() {
        if (lockRequested) {
            return;
        }
        lockRequested = true;
        DshApp.lock();
        startActivityForResult(new Intent(this, LockActivity.class), REQ_LOCK);
    }

    private void applyPendingShare() {
        if (pendingShareText == null || web == null || shareRetryPending) {
            return;
        }
        String currentUrl = web.getUrl();
        if (!pageLoaded || currentUrl == null || !isSameServer(Uri.parse(currentUrl))) {
            return;
        }
        final String shared = pendingShareText;
        pageScripts.insertShareText(shared, value -> {
            if ("\"ok\"".equals(value)) {
                shareTries = 0;
                if (shared.equals(pendingShareText)) {
                    pendingShareText = null;
                }
            } else if ("\"missing\"".equals(value) && shareTries < 20) {
                shareTries++;
                shareRetryPending = true;
                web.postDelayed(() -> {
                    shareRetryPending = false;
                    applyPendingShare();
                }, 250L);
            } else if (shared.equals(pendingShareText)) {
                shareTries = 0;
                copyShareAndClear();
            }
        });
    }

    private void copyShareAndClear() {
        String text = pendingShareText;
        pendingShareText = null;
        if (text == null) {
            return;
        }
        ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard != null) {
            clipboard.setPrimaryClip(ClipData.newPlainText("DSH", text));
        }
        toast(getString(R.string.toast_share_copied));
    }

    static boolean dispatchApprovalAction(String id, String decision) {
        if (id == null || id.isEmpty()
                || NotificationRules.approvalButtonIndex(decision) < 0) {
            return false;
        }
        MainActivity activity = current.get();
        if (activity == null || activity.web == null || activity.rendererGone) {
            return false;
        }
        activity.runOnUiThread(() -> activity.applyApprovalAction(id, decision));
        return true;
    }

    private void applyApprovalAction(String id, String decision) {
        if (web == null || rendererGone) {
            NotificationCenter.actionFailed(this);
            return;
        }
        String currentUrl = web.getUrl();
        if (!pageLoaded || currentUrl == null) {
            pendingApprovalId = id;
            pendingApprovalDecision = decision;
            return;
        }
        if (!isSameServer(Uri.parse(currentUrl))) {
            pendingApprovalId = null;
            pendingApprovalDecision = null;
            NotificationCenter.actionFailed(this);
            return;
        }
        int index = NotificationRules.approvalButtonIndex(decision);
        if (index < 0) {
            return;
        }
        pendingApprovalId = id;
        pendingApprovalDecision = decision;
        pageScripts.clickApprovalButton(id, index, value -> {
            if ("\"ok\"".equals(value)) {
                approvalTries = 0;
                pendingApprovalId = null;
                pendingApprovalDecision = null;
            } else if ("\"missing\"".equals(value) && approvalTries < 20) {
                approvalTries++;
                approvalRetryPending = true;
                web.postDelayed(() -> {
                    approvalRetryPending = false;
                    applyPendingApproval();
                }, 250L);
            } else {
                approvalTries = 0;
                pendingApprovalId = null;
                pendingApprovalDecision = null;
                NotificationCenter.actionFailed(MainActivity.this);
            }
        });
    }

    private void applyPendingApproval() {
        if (pendingApprovalId == null || pendingApprovalDecision == null
                || approvalRetryPending) {
            return;
        }
        if (web == null || rendererGone) {
            pendingApprovalId = null;
            pendingApprovalDecision = null;
            NotificationCenter.actionFailed(this);
            return;
        }
        applyApprovalAction(pendingApprovalId, pendingApprovalDecision);
    }

    private void loadPath(String path) {
        hideError();
        progress.setVisibility(View.VISIBLE);
        progress.setProgress(0);
        web.loadUrl(path.isEmpty() ? baseUrl : baseUrl + path);
    }

    private void retry() {
        cancelReconnect();
        reconnectAttempt = 0;
        DshApp.clearRendererCrashes();
        retryNow();
    }

    private void retryNow() {
        if (webClient != null) {
            webClient.resetAuthFailures();
        }
        hideError();
        if (rendererGone) {
            rendererGone = false;
            recreate();
            return;
        }
        loadPath("");
    }

    private void scheduleReconnect() {
        if (!autoReconnect || !activityResumed || reconnectScheduled || web == null
                || isFinishing() || isDestroyed()
                || !AppModules.isEnabled(this, ModuleId.AUTO_RECONNECT)) {
            return;
        }
        reconnectScheduled = true;
        mainHandler.postDelayed(reconnectRunnable,
                ReconnectRules.delayMs(reconnectAttempt + 1));
    }

    private void cancelReconnect() {
        reconnectScheduled = false;
        mainHandler.removeCallbacks(reconnectRunnable);
    }

    private void registerNetworkCallback() {
        if (networkCallbackRegistered || !autoReconnect) {
            return;
        }
        ConnectivityManager manager =
                (ConnectivityManager) getSystemService(CONNECTIVITY_SERVICE);
        if (manager == null) {
            return;
        }
        try {
            manager.registerDefaultNetworkCallback(networkCallback);
            networkCallbackRegistered = true;
        } catch (Exception ignored) {
            // Sem callback, o temporizador continua tentando.
        }
    }

    private void unregisterNetworkCallback() {
        if (!networkCallbackRegistered) {
            return;
        }
        ConnectivityManager manager =
                (ConnectivityManager) getSystemService(CONNECTIVITY_SERVICE);
        try {
            if (manager != null) {
                manager.unregisterNetworkCallback(networkCallback);
            }
        } catch (Exception ignored) {
            // O callback pode já ter sido removido pelo sistema.
        }
        networkCallbackRegistered = false;
    }

    private void updateAutoReconnectSetting() {
        boolean enabled = AppModules.isEnabled(this, ModuleId.AUTO_RECONNECT);
        if (enabled == autoReconnect) {
            if (enabled && activityResumed && errorPanel != null
                    && errorPanel.getVisibility() == View.VISIBLE) {
                scheduleReconnect();
            }
            return;
        }
        autoReconnect = enabled;
        if (enabled) {
            if (activityResumed) {
                registerNetworkCallback();
            }
            if (errorPanel != null && errorPanel.getVisibility() == View.VISIBLE) {
                scheduleReconnect();
            }
        } else {
            cancelReconnect();
            unregisterNetworkCallback();
        }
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

    boolean isSameServer(Uri uri) {
        if (baseUri == null || uri == null) {
            return false;
        }
        return ServerRules.isSameServer(
                baseUri.getScheme(), baseUri.getHost(), baseUri.getPort(),
                uri.getScheme(), uri.getHost(), uri.getPort());
    }

    private void toast(String text) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        ThemeUtil.applySystemBars(this);
        if (lockRequested) {
            return;
        }
        activityResumed = true;
        NotificationCenter.setAppVisible(true);
        notifyServiceStarted = NotifyService.sync(this);
        if (web != null && needsLock()) {
            requestLock();
            return;
        }
        if (web != null) {
            DshApp.clearBackgroundSince();
            autoReconnect = AppModules.isEnabled(this, ModuleId.AUTO_RECONNECT);
            if (autoReconnect) {
                registerNetworkCallback();
            } else {
                unregisterNetworkCallback();
            }
        }
        if (web != null) {
            refreshAppliedSettings();
            applyPendingShare();
            applyPendingShortcut();
            web.onResume();
            if (autoReconnect && errorPanel != null
                    && errorPanel.getVisibility() == View.VISIBLE) {
                scheduleReconnect();
            }
        }
    }

    private void refreshAppliedSettings() {
        if (web == null) {
            return;
        }
        int theme = AppConfig.themeMode(this);
        if (theme != appliedTheme) {
            appliedTheme = theme;
            applyThemeInPlace();
        }
        sideBarController.refresh();
        boolean newTouchMode = AppModules.isEnabled(this, ModuleId.TOUCH);
        int newTextSize = AppConfig.textSize(this);
        if (newTouchMode != appliedTouchMode) {
            appliedTouchMode = newTouchMode;
            pageScripts.applyTouchCss(newTouchMode);
            pageScripts.applyTextSize(newTouchMode, newTextSize);
        }
        if (newTextSize != appliedTextSize) {
            appliedTextSize = newTextSize;
            pageScripts.applyTextSize(newTouchMode, newTextSize);
        }
        if (edgeSwipe != null) {
            edgeSwipe.setSwipeEnabled(
                    AppModules.isEnabled(this, ModuleId.PANEL_SWIPE));
        }
        keepScreenOn = AppModules.isEnabled(this, ModuleId.KEEP_SCREEN);
        applyKeepScreen();
        muted = AppModules.isEnabled(this, ModuleId.MUTE_START);
        pullRefresh = AppModules.isEnabled(this, ModuleId.PULL_REFRESH);
        if (swipe != null) {
            swipe.setEnabled(pullRefresh);
        }
        sideBarController.setMuted(muted);
        pageScripts.applyMute(muted);
        updateAutoReconnectSetting();
    }

    static void applySettingsLive() {
        MainActivity activity = current.get();
        if (activity == null) {
            return;
        }
        activity.runOnUiThread(() -> {
            if (activity.web != null && !activity.isFinishing() && !activity.isDestroyed()) {
                activity.refreshAppliedSettings();
            }
        });
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        if (web != null && AppConfig.themeMode(this) == AppConfig.THEME_SYSTEM) {
            applyThemeInPlace();
        }
        if (sideBarController != null) {
            sideBarController.relayout();
        }
    }

    private void installLayoutWatcher() {
        if (content == null) {
            return;
        }
        layoutListener = new ViewTreeObserver.OnGlobalLayoutListener() {
            @Override
            public void onGlobalLayout() {
                if (content == null) {
                    return;
                }
                int height = content.getHeight();
                if (height == lastContentHeight) {
                    return;
                }
                lastContentHeight = height;
                sideBarController.relayout();
            }
        };
        content.getViewTreeObserver().addOnGlobalLayoutListener(layoutListener);
    }

    @Override
    protected void onPause() {
        NotificationCenter.setAppVisible(false);
        activityResumed = false;
        cancelReconnect();
        unregisterNetworkCallback();
        if (web != null && !notifyServiceStarted) {
            web.onPause();
        }
        CookieManager.getInstance().flush();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        NotificationCenter.setAppVisible(false);
        NotificationCenter.setSessionActive(false);
        activityResumed = false;
        cancelReconnect();
        unregisterNetworkCallback();
        mainHandler.removeCallbacks(reconnectRunnable);
        mainHandler.removeCallbacks(recoveryRunnable);
        MainActivity cur = current.get();
        if (cur == this) {
            current = new WeakReference<>(null);
        }
        NotifyService.stop(this);
        if (content != null && layoutListener != null) {
            ViewTreeObserver observer = content.getViewTreeObserver();
            if (observer.isAlive()) {
                observer.removeOnGlobalLayoutListener(layoutListener);
            }
        }
        if (web != null) {
            web.destroy();
            web = null;
        }
        super.onDestroy();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode == REQ_LOCK) {
            lockRequested = false;
            if (resultCode == RESULT_OK) {
                DshApp.markUnlocked();
                DshApp.clearBackgroundSince();
                if (web == null) {
                    showApp();
                    applyPendingShortcut();
                    applyPendingShare();
                } else {
                    applyPendingShare();
                    applyPendingShortcut();
                    applyPendingApproval();
                }
            } else {
                lockRequested = true;
                finishAndRemoveTask();
            }
            return;
        }
        if (requestCode == REQ_FILE) {
            if (fileCallback != null) {
                fileCallback.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(resultCode, data));
                fileCallback = null;
            }
            return;
        }
        if (requestCode == REQ_SETUP) {
            if (resultCode == RESULT_OK && data != null) {
                String action = data.getStringExtra("action");
                if ("recovery".equals(action)) {
                    loadPath("/__dsh-recovery");
                } else if ("credentials".equals(action)) {
                    baseUrl = AppConfig.url(this);
                    baseUri = Uri.parse(baseUrl);
                    loadPath("");
                }
            }
            return;
        }
        if (requestCode == REQ_CREDENTIALS) {
            if (resultCode == RESULT_OK) {
                if (webClient != null) {
                    webClient.resetAuthFailures();
                }
                baseUrl = AppConfig.url(this);
                baseUri = Uri.parse(baseUrl);
                if (web == null) {
                    showApp();
                    applyPendingShortcut();
                    applyPendingShare();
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
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        captureIntent(intent);
        setIntent(new Intent(Intent.ACTION_MAIN));
        if (!AppConfig.isConfigured(this)) {
            startActivityForResult(new Intent(this, CredentialsActivity.class), REQ_CREDENTIALS);
            return;
        }
        if (needsLock()) {
            requestLock();
            return;
        }
        applyPendingShare();
        applyPendingShortcut();
    }

    @Override
    public void onBackPressed() {
        if (sideBarController != null && sideBarController.handleBackPressed()) {
            return;
        }
        if (AppModules.isEnabled(this, ModuleId.BACK_CLOSES_PANELS)) {
            if (leftPanelOpen) {
                closeDshPanelForBack(EdgeSwipeRules.Side.LEFT);
                return;
            }
            if (rightPanelOpen) {
                closeDshPanelForBack(EdgeSwipeRules.Side.RIGHT);
                return;
            }
        }
        if (web != null && web.canGoBack()) {
            web.goBack();
            return;
        }
        super.onBackPressed();
    }

    private void openSettings() {
        startActivityForResult(new Intent(this, SetupActivity.class), REQ_SETUP);
    }

    private void toggleMute() {
        muted = !muted;
        AppConfig.setMuted(this, muted);
        sideBarController.setMuted(muted);
        if (pageScripts != null) {
            pageScripts.applyMute(muted);
        }
    }

    private void applyKeepScreen() {
        if (keepScreenOn) {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        } else {
            getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        }
    }

    private void applyThemeInPlace() {
        if (web == null) {
            return;
        }
        ThemeUtil.apply(this);
        boolean dark = ThemeUtil.isDark(this);
        sideBarController.applyTheme();
        ColorStateList tint = ColorStateList.valueOf(dark ? Color.WHITE : Color.BLACK);
        errorPanel.setBackgroundColor(dark ? Color.BLACK : Color.WHITE);
        errorText.setTextColor(tint);
        setTextColor(R.id.btnRetry, tint);
        setTextColor(R.id.btnTailscale, tint);
        setTextColor(R.id.btnRecovery, tint);
        setTextColor(R.id.btnCredentials, tint);
        ThemeUtil.applySystemBars(this);
    }

    private void setTextColor(int id, ColorStateList color) {
        View view = findViewById(id);
        if (view instanceof TextView) {
            ((TextView) view).setTextColor(color);
        }
    }

    private void openDshPanel(EdgeSwipeRules.Side side) {
        if (web == null || side == null
                || !AppModules.isEnabled(this, ModuleId.PANEL_SWIPE)) {
            return;
        }
        pageScripts.openPanel(side);
    }

    private void closeDshPanel(EdgeSwipeRules.Side side) {
        if (web == null || side == null
                || !AppModules.isEnabled(this, ModuleId.PANEL_SWIPE)) {
            return;
        }
        pageScripts.closePanel(side);
    }

    private void closeDshPanelForBack(EdgeSwipeRules.Side side) {
        if (web == null || side == null) {
            return;
        }
        pageScripts.closePanel(side);
    }

    private void notifyPost(String kind, String id, String title, String body) {
        if (web == null) {
            return;
        }
        String current = web.getUrl();
        if (current == null || !isSameServer(Uri.parse(current))) {
            return;
        }
        NotificationCenter.notify(this, kind, id, title, body);
    }

    private void notifyPanelState(boolean leftOpen, boolean rightOpen) {
        if (web == null) {
            return;
        }
        String current = web.getUrl();
        if (current == null || !isSameServer(Uri.parse(current))) {
            return;
        }
        leftPanelOpen = leftOpen;
        rightPanelOpen = rightOpen;
        if (edgeSwipe != null) {
            edgeSwipe.setOpenPanels(leftOpen, rightOpen);
        }
    }

    void onPageStarted() {
        pageLoaded = false;
        progress.setVisibility(View.VISIBLE);
    }

    void onPageFinished() {
        pageLoaded = true;
        progress.setVisibility(View.GONE);
        if (errorPanel == null || errorPanel.getVisibility() != View.VISIBLE) {
            cancelReconnect();
            reconnectAttempt = 0;
        }
        if (swipe != null) {
            swipe.setRefreshing(false);
        }
        boolean touch = AppModules.isEnabled(this, ModuleId.TOUCH);
        pageScripts.applyMute(muted);
        pageScripts.applyNotify();
        pageScripts.applyPanelState();
        pageScripts.applyTouchCss(touch);
        pageScripts.applyTextSize(touch, AppConfig.textSize(this));
        applyPendingShare();
        applyPendingApproval();
    }

    Uri baseUri() {
        return baseUri;
    }

    String username() {
        return AppConfig.user(this);
    }

    String password() {
        return AppConfig.pass(this);
    }

    void openCredentials() {
        startActivityForResult(new Intent(this, CredentialsActivity.class), REQ_CREDENTIALS);
    }

    void showAuthError() {
        showError(getString(R.string.error_auth), false);
    }

    void onWebError(boolean mainFrame) {
        if (swipe != null) {
            swipe.setRefreshing(false);
        }
        if (mainFrame) {
            showError(getString(R.string.error_offline), true);
            scheduleReconnect();
            if (pendingShareText != null) {
                copyShareAndClear();
            }
            if (pendingApprovalId != null) {
                pendingApprovalId = null;
                pendingApprovalDecision = null;
                NotificationCenter.actionFailed(this);
            }
        }
    }

    void onWebHttpError(boolean mainFrame, int statusCode) {
        if (swipe != null) {
            swipe.setRefreshing(false);
        }
        if (mainFrame && statusCode >= 500) {
            showError(getString(R.string.error_server), false);
            scheduleReconnect();
        }
    }

    void openExternal(Uri uri) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, uri));
        } catch (Exception e) {
            toast(getString(R.string.toast_link));
        }
    }

    void onRendererGone() {
        rendererGone = true;
        showError(getString(R.string.error_interface), true);
        if (AppModules.isEnabled(this, ModuleId.WEBVIEW_RECOVERY)
                && DshApp.allowRendererRecovery()) {
            cancelReconnect();
            mainHandler.removeCallbacks(recoveryRunnable);
            mainHandler.postDelayed(recoveryRunnable, 350L);
        }
    }

    void onProgress(int newProgress) {
        progress.setProgress(newProgress);
        if (newProgress >= 100) {
            progress.setVisibility(View.GONE);
        } else {
            progress.setVisibility(View.VISIBLE);
        }
    }

    boolean onFileChooser(ValueCallback<Uri[]> callback,
                          WebChromeClient.FileChooserParams params) {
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
