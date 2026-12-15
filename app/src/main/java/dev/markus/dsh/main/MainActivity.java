package dev.markus.dsh.main;

import dev.markus.dsh.R;

import android.app.Activity;
import android.app.KeyguardManager;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.res.Configuration;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.WindowManager;
import android.webkit.CookieManager;
import android.webkit.DownloadListener;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.widget.Toast;
import android.window.OnBackInvokedCallback;
import android.window.OnBackInvokedDispatcher;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;
import dev.markus.dsh.DshApp;
import dev.markus.dsh.config.AppConfig;
import dev.markus.dsh.config.AppModules;
import dev.markus.dsh.config.ModuleId;
import dev.markus.dsh.credentials.CredentialsActivity;
import dev.markus.dsh.downloads.DownloadRules;
import dev.markus.dsh.downloads.NativeDownload;
import dev.markus.dsh.lock.LockActivity;
import dev.markus.dsh.lock.LockRules;
import dev.markus.dsh.notifications.NotificationCenter;
import dev.markus.dsh.notifications.NotifyService;
import dev.markus.dsh.settings.SetupActivity;
import dev.markus.dsh.sidebar.SideBarController;
import dev.markus.dsh.ui.FullscreenController;
import dev.markus.dsh.ui.ThemeUtil;
import dev.markus.dsh.web.DshChromeClient;
import dev.markus.dsh.web.DshNotifyBridge;
import dev.markus.dsh.web.DshWebViewClient;
import dev.markus.dsh.web.EdgeSwipeLayout;
import dev.markus.dsh.web.EdgeSwipeRules;
import dev.markus.dsh.web.PageFeatures;
import dev.markus.dsh.web.PageScripts;
import dev.markus.dsh.web.PageState;

/**
 * Tela principal: mostra a interface do DSH dentro de um WebView e resolve o
 * Basic Auth do proxy sem incomodar o usuário a cada abertura.
 */
public class MainActivity extends Activity {

    private static final String STATE_BASE_URL = "state.baseUrl";
    private static final String STATE_PAGE_URL = "state.pageUrl";
    private static final String TAILSCALE_PACKAGE = "com.tailscale.ipn";
    private static final int REQ_SETUP = 1002;
    private static final int REQ_CREDENTIALS = 1003;
    private static final int REQ_LOCK = 1004;

    private WebView web;
    private PageScripts pageScripts;
    private PageFeatures pageFeatures;
    private EdgeSwipeLayout edgeSwipe;
    private SwipeRefreshLayout swipe;
    private MainViews views;
    private SideBarController sideBarController;
    private ServerSessionRouter sessionRouter;
    private ExternalIntentsCoordinator externalIntents;
    private DshWebViewClient webClient;
    private boolean rendererGone;
    private boolean keepScreenOn;
    private boolean muted;
    private boolean pullRefresh;
    private boolean notifyServiceStarted;
    private boolean activityResumed;
    private int appliedTheme;
    private boolean appliedDark;
    private boolean appliedFullscreen;
    private String pageUrl;
    private String restoredBaseUrl;
    private String restoredPageUrl;
    private boolean pageLoaded;
    private boolean leftPanelOpen;
    private boolean rightPanelOpen;
    private KeyboardWatcher keyboardWatcher;
    private NativeDownload nativeDownload;
    private final Object downloadNameLock = new Object();
    private String pendingDownloadName;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final OnBackInvokedCallback backCallback = () -> handleBack();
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
    private boolean lockRequested;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeUtil.apply(this);
        super.onCreate(savedInstanceState);
        getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                OnBackInvokedDispatcher.PRIORITY_DEFAULT, backCallback);
        ThemeUtil.applySystemBars(this);
        MainActivityRef.attach(this);
        externalIntents = createExternalIntents();
        if (savedInstanceState != null) {
            restoredBaseUrl = savedInstanceState.getString(STATE_BASE_URL);
            restoredPageUrl = savedInstanceState.getString(STATE_PAGE_URL);
        }
        externalIntents.captureIntent(getIntent());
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
        externalIntents.applyPendingShortcut();
    }

    private ExternalIntentsCoordinator createExternalIntents() {
        return new ExternalIntentsCoordinator(this, new ExternalIntentsCoordinator.Host() {
            @Override
            public WebView webView() {
                return web;
            }

            @Override
            public PageScripts pageScripts() {
                return pageScripts;
            }

            @Override
            public boolean isPageLoaded() {
                return pageLoaded;
            }

            @Override
            public boolean isRendererGone() {
                return rendererGone;
            }

            @Override
            public boolean isSameServer(Uri uri) {
                return MainActivity.this.isSameServer(uri);
            }

            @Override
            public boolean isActivityResumed() {
                return activityResumed;
            }

            @Override
            public boolean isNotifyServiceStarted() {
                return notifyServiceStarted;
            }

            @Override
            public void openSettings() {
                MainActivity.this.openSettings();
            }

            @Override
            public void reloadPage() {
                retry();
            }

            @Override
            public void toast(String message) {
                MainActivity.this.toast(message);
            }
        });
    }

    private void showApp() {
        String savedBaseUrl = restoredBaseUrl;
        String savedPageUrl = restoredPageUrl;
        restoredBaseUrl = null;
        restoredPageUrl = null;
        pageUrl = null;
        leftPanelOpen = false;
        rightPanelOpen = false;
        setContentView(R.layout.activity_main);
        createMainParts(savedBaseUrl);
        applyInitialSettings();
        configureWebView();
        installNotifyBridge();
        installDownloadListener();
        installMainButtonsAndKeyboard();
        pageScripts.setCompatEnabled(
                AppModules.isEnabled(this, ModuleId.WEB_COMPAT));
        applySystemBarsAndFullscreen();
        loadInitialPage(savedPageUrl);
    }

    private void createMainParts(String savedBaseUrl) {
        views = new MainViews(this);
        sessionRouter = new ServerSessionRouter(this, new ServerSessionRouter.Host() {
            @Override
            public boolean canRetry() {
                return web != null && !isFinishing() && !isDestroyed();
            }

            @Override
            public boolean isErrorVisible() {
                return views != null && views.isErrorVisible();
            }

            @Override
            public void onReconnectDue() {
                retryNow();
            }

            @Override
            public boolean canStartFailover() {
                return web != null && !isFinishing() && !isDestroyed();
            }

            @Override
            public void onFailoverServerChosen() {
                if (webClient != null) {
                    webClient.resetAuthFailures();
                }
                retryNow();
            }

            @Override
            public void onFailoverUnauthorized() {
                showAuthError();
            }
        });
        sessionRouter.load(savedBaseUrl);
        web = findViewById(R.id.web);
        pageScripts = new PageScripts(this, web);
        pageFeatures = new PageFeatures(this, pageScripts);
        nativeDownload = new NativeDownload(this);
        edgeSwipe = findViewById(R.id.edgeSwipe);
        swipe = findViewById(R.id.swipe);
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
            public void toggleFullscreen() {
                MainActivity.this.toggleFullscreen();
            }

            @Override
            public void openDshPanel(EdgeSwipeRules.Side side) {
                MainActivity.this.openDshPanel(side);
            }
        });
        sideBarController.install();
    }

    private void loadInitialPage(String savedPageUrl) {
        String target = null;
        if (savedPageUrl != null && !savedPageUrl.isEmpty()) {
            try {
                Uri uri = Uri.parse(savedPageUrl);
                if (sessionRouter.isSameServer(uri)) {
                    target = savedPageUrl;
                }
            } catch (RuntimeException ignored) {
                // URL salva inválida: segue para a raiz do servidor ativo.
            }
        }
        if (target == null) {
            loadPath("");
            return;
        }
        sessionRouter.cancelFailover();
        hideError();
        views.showLoading();
        resetHorizontalContent();
        web.loadUrl(target);
    }

    private void applyInitialSettings() {
        muted = AppModules.isEnabled(this, ModuleId.MUTE_START);
        sideBarController.setMuted(muted);
        appliedTheme = AppConfig.themeMode(this);
        appliedDark = ThemeUtil.isDark(this);
        appliedFullscreen = AppModules.isEnabled(this, ModuleId.FULLSCREEN);
        sideBarController.setFullscreen(appliedFullscreen);
        pullRefresh = AppModules.isEnabled(this, ModuleId.PULL_REFRESH);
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
    }

    private void configureWebView() {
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
    }

    private void installNotifyBridge() {
        web.addJavascriptInterface(new DshNotifyBridge(this, new MainNotifyListener(this)), "DSHNotify");
    }

    void bridgeDismiss(String kind) {
        if (!isCurrentPageConfigured()) {
            return;
        }
        NotificationCenter.dismiss(this, kind);
    }

    void bridgeSessionState(boolean active) {
        if (!isCurrentPageConfigured()) {
            return;
        }
        NotificationCenter.setSessionActive(active);
        notifyServiceStarted = NotifyService.sync(this);
    }

    void bridgeStartVoice() {
        if (!isCurrentPageConfigured()) {
            return;
        }
        if (externalIntents != null) {
            externalIntents.startVoiceInput();
        }
    }

    boolean bridgeDownloadStart(String token, String name, String mime, long size) {
        if (!isCurrentPageConfigured()
                || !AppModules.isEnabled(this, ModuleId.NATIVE_DOWNLOAD)) {
            return false;
        }
        if (!DownloadRules.isAllowedBlobSize(size)) {
            toast(getString(R.string.download_too_large));
            return false;
        }
        return nativeDownload != null && nativeDownload.startBlob(token, name, mime, size);
    }

    boolean bridgeDownloadChunk(String token, String base64) {
        return isCurrentPageConfigured()
                && nativeDownload != null && nativeDownload.appendBlob(token, base64);
    }

    boolean bridgeDownloadFinish(String token) {
        return isCurrentPageConfigured()
                && nativeDownload != null && nativeDownload.finishBlob(token);
    }

    void bridgeDownloadCancel(String token) {
        if (isCurrentPageConfigured() && nativeDownload != null) {
            nativeDownload.cancelBlob(token);
        }
    }

    void bridgeDownloadFailed(String token) {
        if (isCurrentPageConfigured() && nativeDownload != null) {
            nativeDownload.failedBlob(token);
        }
    }

    void bridgeDownloadName(String name) {
        if (!isCurrentPageConfigured()
                || !AppModules.isEnabled(this, ModuleId.NATIVE_DOWNLOAD)) {
            return;
        }
        synchronized (downloadNameLock) {
            pendingDownloadName = name;
        }
    }

    void bridgeHorizontalScroll(boolean horizontal) {
        if (isCurrentPageConfigured() && edgeSwipe != null) {
            edgeSwipe.setHorizontalContent(horizontal);
        }
    }

    private void installDownloadListener() {
        web.setDownloadListener(new DownloadListener() {
            @Override
            public void onDownloadStart(String url, String userAgent, String contentDisposition,
                                        String mimeType, long contentLength) {
                String hinted = takePendingDownloadName();
                if (AppModules.isEnabled(MainActivity.this, ModuleId.NATIVE_DOWNLOAD)) {
                    DownloadRules.Scheme scheme = DownloadRules.schemeOf(url);
                    if (scheme == DownloadRules.Scheme.HTTP) {
                        Uri target = Uri.parse(url);
                        nativeDownload.startHttp(url, userAgent, contentDisposition, mimeType,
                                hinted, username(), password(), isSameServer(target));
                        return;
                    }
                    if (scheme == DownloadRules.Scheme.BLOB
                            || scheme == DownloadRules.Scheme.DATA) {
                        String name = hinted == null || hinted.isEmpty()
                                ? DownloadRules.suggestName(url, contentDisposition, mimeType)
                                : DownloadRules.suggestName(
                                        "x/" + hinted, contentDisposition, mimeType);
                        pageScripts.startBlobDownload(url, name);
                        return;
                    }
                }
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
                } catch (Exception e) {
                    toast(getString(R.string.toast_download));
                }
            }
        });
    }

    private void installMainButtonsAndKeyboard() {
        findViewById(R.id.btnRetry).setOnClickListener(v -> retry());
        findViewById(R.id.btnTailscale).setOnClickListener(v -> openTailscale());
        findViewById(R.id.btnRecovery).setOnClickListener(v -> loadPath("/__dsh-recovery"));
        findViewById(R.id.btnCredentials).setOnClickListener(v -> startActivityForResult(
                new Intent(MainActivity.this, CredentialsActivity.class), REQ_CREDENTIALS));

        if (edgeSwipe != null) {
            keyboardWatcher = new KeyboardWatcher(edgeSwipe,
                    getResources().getDisplayMetrics().density,
                    new KeyboardWatcher.Listener() {
                        @Override
                        public void onKeyboardChanged(boolean open) {
                            if (pageScripts != null) {
                                pageScripts.setKeyboardOpen(open);
                            }
                            if (open) {
                                reapplyFullscreenIfEnabled();
                            }
                        }

                        @Override
                        public void onContentHeightChanged() {
                            sideBarController.relayout();
                        }
                    });
            keyboardWatcher.install();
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

    void applyApprovalFromNotification(String id, String decision) {
        if (externalIntents != null) {
            externalIntents.applyApprovalAction(id, decision);
        }
    }

    private void loadPath(String path) {
        sessionRouter.cancelFailover();
        hideError();
        views.showLoading();
        resetHorizontalContent();
        web.loadUrl(path.isEmpty() ? sessionRouter.baseUrl() : sessionRouter.baseUrl() + path);
    }

    private void resetHorizontalContent() {
        if (edgeSwipe != null) {
            edgeSwipe.setHorizontalContent(false);
        }
    }

    private void retry() {
        sessionRouter.resetReconnectAttempt();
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

    private void startFailover() {
        if (sessionRouter != null && sessionRouter.startFailover()) {
            toast(getString(R.string.failover_testing));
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
        views.showError(message, offline);
    }

    private void hideError() {
        if (views != null) {
            views.hideError();
        }
    }

    boolean isCurrentPageConfigured() {
        String url = pageUrl;
        if (url == null || url.isEmpty()) {
            return false;
        }
        try {
            return isSameServer(Uri.parse(url));
        } catch (RuntimeException error) {
            return false;
        }
    }

    public boolean isSameServer(Uri uri) {
        return sessionRouter != null && sessionRouter.isSameServer(uri);
    }

    public boolean isAllowedAuthHost(String hostName) {
        return sessionRouter != null && sessionRouter.isAllowedAuthHost(hostName);
    }

    private void toast(String text) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            Toast.makeText(this, text, Toast.LENGTH_SHORT).show();
        } else {
            runOnUiThread(() -> Toast.makeText(this, text, Toast.LENGTH_SHORT).show());
        }
    }

    private void applySystemBarsAndFullscreen() {
        FullscreenController.apply(this, AppModules.isEnabled(this, ModuleId.FULLSCREEN));
    }

    private void reapplyFullscreenIfEnabled() {
        if (AppModules.isEnabled(this, ModuleId.FULLSCREEN)) {
            FullscreenController.apply(this, true);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        activityResumed = true;
        applySystemBarsAndFullscreen();
        if (lockRequested) {
            return;
        }
        NotificationCenter.setAppVisible(true);
        notifyServiceStarted = NotifyService.sync(this);
        if (web != null && needsLock()) {
            requestLock();
            return;
        }
        if (web != null) {
            DshApp.clearBackgroundSince();
            sessionRouter.setResumed(true);
            sessionRouter.setReconnectEnabled(
                    AppModules.isEnabled(this, ModuleId.AUTO_RECONNECT));
        }
        if (web != null) {
            if (refreshAppliedSettings()) {
                return;
            }
            externalIntents.applyPendingShare();
            externalIntents.applyPendingShortcut();
            web.onResume();
        }
    }

    private boolean refreshAppliedSettings() {
        if (web == null) {
            return false;
        }
        int theme = AppConfig.themeMode(this);
        if (theme != appliedTheme) {
            appliedTheme = theme;
            appliedDark = ThemeUtil.isDark(this);
            recreate();
            return true;
        }
        boolean dark = ThemeUtil.isDark(this);
        if (theme == AppConfig.THEME_SYSTEM && dark != appliedDark) {
            appliedDark = dark;
            recreate();
            return true;
        }
        sessionRouter.reloadPreferences();
        if (sessionRouter.resetActiveUrlIfNeeded() && pageLoaded) {
            loadPath("");
        }
        sideBarController.refresh();
        if (edgeSwipe != null) {
            edgeSwipe.setSwipeEnabled(
                    AppModules.isEnabled(this, ModuleId.PANEL_SWIPE));
        }
        keepScreenOn = AppModules.isEnabled(this, ModuleId.KEEP_SCREEN);
        applyKeepScreen();
        PageState pageState = pageFeatures.applyLive(pageLoaded,
                keyboardWatcher != null && keyboardWatcher.isOpen());
        muted = pageState.muted;
        pullRefresh = AppModules.isEnabled(this, ModuleId.PULL_REFRESH);
        if (swipe != null) {
            swipe.setEnabled(pullRefresh);
        }
        sideBarController.setMuted(muted);
        if (!pageState.nativeDownload) {
            synchronized (downloadNameLock) {
                pendingDownloadName = null;
            }
        }
        boolean fullscreen = AppModules.isEnabled(this, ModuleId.FULLSCREEN);
        if (fullscreen != appliedFullscreen) {
            appliedFullscreen = fullscreen;
            applySystemBarsAndFullscreen();
            sideBarController.setFullscreen(fullscreen);
        }
        sessionRouter.setReconnectEnabled(
                AppModules.isEnabled(this, ModuleId.AUTO_RECONNECT));
        return false;
    }

    void applySettingsNow() {
        refreshAppliedSettings();
    }

    WebView webView() {
        return web;
    }

    boolean isRendererGone() {
        return rendererGone;
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        if (web != null && AppConfig.themeMode(this) == AppConfig.THEME_SYSTEM
                && ThemeUtil.isDark(this) != appliedDark) {
            appliedDark = ThemeUtil.isDark(this);
            recreate();
            return;
        }
        if (keyboardWatcher != null) {
            keyboardWatcher.reset();
        }
        if (sideBarController != null) {
            sideBarController.relayout();
        }
        reapplyFullscreenIfEnabled();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            reapplyFullscreenIfEnabled();
        }
    }

    @Override
    protected void onPause() {
        activityResumed = false;
        NotificationCenter.setAppVisible(false);
        if (sessionRouter != null) {
            sessionRouter.setResumed(false);
            sessionRouter.cancelFailover();
        }
        if (web != null && !notifyServiceStarted) {
            web.onPause();
        }
        CookieManager.getInstance().flush();
        super.onPause();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        String activeBaseUrl = sessionRouter != null ? sessionRouter.baseUrl() : restoredBaseUrl;
        if (activeBaseUrl != null && !activeBaseUrl.isEmpty()) {
            outState.putString(STATE_BASE_URL, activeBaseUrl);
        }
        String activePageUrl = pageUrl != null && !pageUrl.isEmpty()
                ? pageUrl : restoredPageUrl;
        if (activePageUrl != null && !activePageUrl.isEmpty()) {
            outState.putString(STATE_PAGE_URL, activePageUrl);
        }
    }

    @Override
    protected void onDestroy() {
        getOnBackInvokedDispatcher().unregisterOnBackInvokedCallback(backCallback);
        NotificationCenter.setAppVisible(false);
        boolean changingConfigurations = isChangingConfigurations();
        if (!changingConfigurations) {
            NotificationCenter.setSessionActive(false);
        }
        if (sessionRouter != null) {
            sessionRouter.shutdown();
        }
        mainHandler.removeCallbacks(recoveryRunnable);
        if (externalIntents != null) {
            externalIntents.shutdown();
        }
        MainActivityRef.detach(this);
        if (!changingConfigurations) {
            NotifyService.stop(this);
        }
        if (keyboardWatcher != null) {
            keyboardWatcher.destroy();
            keyboardWatcher = null;
        }
        if (web != null) {
            web.destroy();
            web = null;
        }
        if (nativeDownload != null) {
            nativeDownload.shutdown();
            nativeDownload = null;
        }
        super.onDestroy();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (externalIntents != null
                && externalIntents.onActivityResult(requestCode, resultCode, data)) {
            return;
        }
        if (requestCode == REQ_LOCK) {
            lockRequested = false;
            if (resultCode == RESULT_OK) {
                DshApp.markUnlocked();
                DshApp.clearBackgroundSince();
                if (web == null) {
                    showApp();
                    externalIntents.applyPendingShortcut();
                    externalIntents.applyPendingShare();
                } else {
                    externalIntents.applyPendingShare();
                    externalIntents.applyPendingShortcut();
                    externalIntents.applyPendingApproval();
                }
            } else {
                lockRequested = true;
                finishAndRemoveTask();
            }
            return;
        }
        if (requestCode == REQ_SETUP) {
            if (resultCode == RESULT_OK && data != null) {
                String action = data.getStringExtra("action");
                if ("recovery".equals(action)) {
                    loadPath("/__dsh-recovery");
                } else if ("credentials".equals(action)) {
                    sessionRouter.reloadPreferences();
                    sessionRouter.resetToPrimary();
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
                if (web == null || sessionRouter == null) {
                    showApp();
                    externalIntents.applyPendingShortcut();
                    externalIntents.applyPendingShare();
                } else {
                    sessionRouter.reloadPreferences();
                    sessionRouter.resetToPrimary();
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
        externalIntents.captureIntent(intent);
        setIntent(new Intent(Intent.ACTION_MAIN));
        if (!AppConfig.isConfigured(this)) {
            startActivityForResult(new Intent(this, CredentialsActivity.class), REQ_CREDENTIALS);
            return;
        }
        if (needsLock()) {
            requestLock();
            return;
        }
        externalIntents.applyPendingShare();
        externalIntents.applyPendingShortcut();
    }

    private void handleBack() {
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
        if (sideBarController != null && sideBarController.handleBackPressed()) {
            return;
        }
        if (web != null && web.canGoBack()) {
            web.goBack();
            return;
        }
        finish();
    }

    private void openSettings() {
        startActivityForResult(new Intent(this, SetupActivity.class), REQ_SETUP);
    }

    private void toggleFullscreen() {
        boolean enabled = !AppModules.isEnabled(this, ModuleId.FULLSCREEN);
        AppModules.setEnabled(this, ModuleId.FULLSCREEN, enabled);
        appliedFullscreen = enabled;
        applySystemBarsAndFullscreen();
        if (sideBarController != null) {
            sideBarController.setFullscreen(enabled);
        }
    }

    private void toggleMute() {
        muted = !muted;
        AppModules.setEnabled(this, ModuleId.MUTE_START, muted);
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
        resetHorizontalContent();
        pageScripts.closePanel(side);
    }

    private void closeDshPanelForBack(EdgeSwipeRules.Side side) {
        if (web == null || side == null) {
            return;
        }
        resetHorizontalContent();
        pageScripts.closePanel(side);
    }

    void notifyPost(String kind, String id, String title, String body) {
        if (!isCurrentPageConfigured()) {
            return;
        }
        NotificationCenter.notify(this, kind, id, title, body);
    }

    void notifyPanelState(boolean leftOpen, boolean rightOpen) {
        if (!isCurrentPageConfigured()) {
            return;
        }
        leftPanelOpen = leftOpen;
        rightPanelOpen = rightOpen;
        if (edgeSwipe != null) {
            edgeSwipe.setOpenPanels(leftOpen, rightOpen);
            if (!leftOpen && !rightOpen) {
                resetHorizontalContent();
            }
        }
    }

    public void onPageStarted(String url) {
        resetHorizontalContent();
        pageUrl = url;
        pageLoaded = false;
        views.showLoading();
        if (AppModules.isEnabled(this, ModuleId.WEB_COMPAT)
                && pageScripts != null
                && !pageScripts.compatDocumentStartSupported()) {
            pageScripts.applyCompatNow();
        }
    }

    public void onPageFinished(String url) {
        pageUrl = url;
        pageLoaded = true;
        views.hideProgress();
        if (!views.isErrorVisible()) {
            sessionRouter.resetReconnectAttempt();
        }
        if (swipe != null) {
            swipe.setRefreshing(false);
        }
        PageState pageState = pageFeatures.applyAfterLoad(
                keyboardWatcher != null && keyboardWatcher.isOpen());
        muted = pageState.muted;
        externalIntents.applyPendingShare();
        externalIntents.applyPendingApproval();
    }

    Uri baseUri() {
        return sessionRouter == null ? null : sessionRouter.baseUri();
    }

    public String activeBaseUrl() {
        return sessionRouter == null ? null : sessionRouter.baseUrl();
    }

    private String takePendingDownloadName() {
        synchronized (downloadNameLock) {
            String name = pendingDownloadName;
            pendingDownloadName = null;
            return name;
        }
    }

    public String username() {
        return AppConfig.user(this);
    }

    public String password() {
        return AppConfig.pass(this);
    }

    public void openCredentials() {
        startActivityForResult(new Intent(this, CredentialsActivity.class), REQ_CREDENTIALS);
    }

    public void showAuthError() {
        showError(getString(R.string.error_auth), false);
    }

    public void onWebError(boolean mainFrame) {
        if (swipe != null) {
            swipe.setRefreshing(false);
        }
        if (mainFrame) {
            pageUrl = null;
            showError(getString(R.string.error_offline), true);
            sessionRouter.scheduleReconnect();
            startFailover();
            if (externalIntents != null) {
                externalIntents.onMainFrameError();
            }
        }
    }

    public void onWebHttpError(boolean mainFrame, int statusCode) {
        if (swipe != null) {
            swipe.setRefreshing(false);
        }
        if (mainFrame && statusCode >= 500) {
            pageUrl = null;
            showError(getString(R.string.error_server), false);
            sessionRouter.scheduleReconnect();
            startFailover();
        }
    }

    public void openExternal(Uri uri) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, uri));
        } catch (Exception e) {
            toast(getString(R.string.toast_link));
        }
    }

    public void onRendererGone() {
        rendererGone = true;
        showError(getString(R.string.error_interface), true);
        if (AppModules.isEnabled(this, ModuleId.WEBVIEW_RECOVERY)
                && DshApp.allowRendererRecovery()) {
            sessionRouter.cancelReconnect();
            mainHandler.removeCallbacks(recoveryRunnable);
            mainHandler.postDelayed(recoveryRunnable, 350L);
        }
    }

    public void onProgress(int newProgress) {
        views.setProgress(newProgress);
    }

    public boolean onFileChooser(ValueCallback<Uri[]> callback,
                          WebChromeClient.FileChooserParams params) {
        return externalIntents != null
                && externalIntents.openFileChooser(callback, params);
    }
}
