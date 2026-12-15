package dev.markus.dsh.main;

import dev.markus.dsh.R;

import android.app.Activity;
import android.app.KeyguardManager;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Color;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.speech.RecognizerIntent;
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
import java.util.ArrayList;
import java.util.List;
import dev.markus.dsh.DshApp;
import dev.markus.dsh.config.AppConfig;
import dev.markus.dsh.config.AppModules;
import dev.markus.dsh.config.ModuleId;
import dev.markus.dsh.connection.FailoverController;
import dev.markus.dsh.connection.ReconnectController;
import dev.markus.dsh.connection.UserAgent;
import dev.markus.dsh.connection.ReconnectRules;
import dev.markus.dsh.connection.ServerAddresses;
import dev.markus.dsh.connection.ServerRules;
import dev.markus.dsh.credentials.CredentialsActivity;
import dev.markus.dsh.downloads.DownloadRules;
import dev.markus.dsh.downloads.NativeDownload;
import dev.markus.dsh.integrations.AppShortcuts;
import dev.markus.dsh.integrations.VoiceRules;
import dev.markus.dsh.lock.LockActivity;
import dev.markus.dsh.lock.LockRules;
import dev.markus.dsh.notifications.NotificationCenter;
import dev.markus.dsh.notifications.NotificationRules;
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

    private static final String TAILSCALE_PACKAGE = "com.tailscale.ipn";
    private static final int REQ_FILE = 1001;
    private static final int REQ_SETUP = 1002;
    private static final int REQ_CREDENTIALS = 1003;
    private static final int REQ_LOCK = 1004;
    private static final int REQ_VOICE = 1005;
    private WebView web;
    private PageScripts pageScripts;
    private PageFeatures pageFeatures;
    private EdgeSwipeLayout edgeSwipe;
    private SwipeRefreshLayout swipe;
    private MainViews views;
    private SideBarController sideBarController;
    private ValueCallback<Uri[]> fileCallback;
    private DshWebViewClient webClient;
    private boolean rendererGone;
    private boolean keepScreenOn;
    private boolean muted;
    private boolean pullRefresh;
    private boolean notifyServiceStarted;
    private int appliedTheme;
    private boolean appliedFullscreen;
    private String baseUrl;
    private volatile String primaryUrl;
    private volatile List<String> alternativeUrls = new ArrayList<>();
    private volatile String pageUrl;
    private Uri baseUri;
    private boolean pageLoaded;
    private boolean leftPanelOpen;
    private boolean rightPanelOpen;
    private KeyboardWatcher keyboardWatcher;
    private NativeDownload nativeDownload;
    private final FailoverController failoverController = new FailoverController();
    private final Object downloadNameLock = new Object();
    private String pendingDownloadName;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private ReconnectController reconnectController;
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
    private String pendingShareText;
    private String pendingShortcut;
    private String pendingApprovalId;
    private String pendingApprovalDecision;
    private final WebActionRetrier shareRetrier = new WebActionRetrier();
    private final WebActionRetrier approvalRetrier = new WebActionRetrier();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeUtil.apply(this);
        super.onCreate(savedInstanceState);
        ThemeUtil.applySystemBars(this);
        MainActivityRef.attach(this);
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
        primaryUrl = AppConfig.url(this);
        alternativeUrls = AppConfig.alternativeUrls(this);
        baseUrl = primaryUrl;
        baseUri = Uri.parse(baseUrl);
        failoverController.cancel();
        pageUrl = null;
        leftPanelOpen = false;
        rightPanelOpen = false;
        setContentView(R.layout.activity_main);
        createMainParts();
        applyInitialSettings();
        configureWebView();
        installNotifyBridge();
        installDownloadListener();
        installMainButtonsAndKeyboard();
        pageScripts.setCompatEnabled(
                AppModules.isEnabled(this, ModuleId.WEB_COMPAT));
        applySystemBarsAndFullscreen();
        loadPath("");
    }

    private void createMainParts() {
        views = new MainViews(this);
        reconnectController = new ReconnectController(this,
                new ReconnectController.Host() {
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
                });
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

    private void applyInitialSettings() {
        muted = AppModules.isEnabled(this, ModuleId.MUTE_START);
        sideBarController.setMuted(muted);
        sideBarController.setFullscreen(appliedFullscreen);
        pullRefresh = AppModules.isEnabled(this, ModuleId.PULL_REFRESH);
        appliedTheme = AppConfig.themeMode(this);
        appliedFullscreen = AppModules.isEnabled(this, ModuleId.FULLSCREEN);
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
        startVoiceInput();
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

        if (views.content() != null) {
            keyboardWatcher = new KeyboardWatcher(views.content(),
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
        if (AppShortcuts.ACTION_SETTINGS.equals(action)) {
            pendingShortcut = null;
            openSettings();
        } else if (AppShortcuts.ACTION_RELOAD.equals(action) && pageLoaded) {
            pendingShortcut = null;
            retry();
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
        if (pendingShareText == null || web == null || shareRetrier.isScheduled()) {
            return;
        }
        String currentUrl = web.getUrl();
        if (!pageLoaded || currentUrl == null || !isSameServer(Uri.parse(currentUrl))) {
            return;
        }
        final String shared = pendingShareText;
        shareRetrier.run(callback -> pageScripts.insertShareText(shared, callback),
                new WebActionRetrier.Callback() {
                    @Override
                    public void onOk() {
                        if (shared.equals(pendingShareText)) {
                            pendingShareText = null;
                        }
                    }

                    @Override
                    public void onFailed() {
                        if (shared.equals(pendingShareText)) {
                            copyShareAndClear();
                        }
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

    void applyApprovalFromNotification(String id, String decision) {
        applyApprovalAction(id, decision);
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
        approvalRetrier.run(callback -> pageScripts.clickApprovalButton(id, index, callback),
                new WebActionRetrier.Callback() {
                    @Override
                    public void onOk() {
                        pendingApprovalId = null;
                        pendingApprovalDecision = null;
                    }

                    @Override
                    public void onFailed() {
                        pendingApprovalId = null;
                        pendingApprovalDecision = null;
                        NotificationCenter.actionFailed(MainActivity.this);
                    }
                });
    }

    private void applyPendingApproval() {
        if (pendingApprovalId == null || pendingApprovalDecision == null
                || approvalRetrier.isScheduled()) {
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
        failoverController.cancel();
        hideError();
        views.showLoading();
        web.loadUrl(path.isEmpty() ? baseUrl : baseUrl + path);
    }

    private void retry() {
        reconnectController.resetAttempt();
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
        if (!AppModules.isEnabled(this, ModuleId.SERVER_FAILOVER)
                || web == null || isFinishing() || isDestroyed()) {
            return;
        }
        List<String> order = ServerAddresses.failoverOrder(
                primaryUrl, alternativeUrls, baseUrl);
        if (order.size() <= 1) {
            return;
        }
        java.util.Map<String, String> cookies = new java.util.HashMap<>();
        for (String candidate : order) {
            cookies.put(candidate, CookieManager.getInstance().getCookie(candidate));
        }
        String authorization = ServerRules.authorization(username(), password());
        String userAgent = UserAgent.defaultUserAgent(this);
        boolean started = failoverController.start(order, cookies, authorization, userAgent,
                new FailoverController.Listener() {
                    @Override
                    public void onServerChosen(String url) {
                        baseUrl = url;
                        baseUri = Uri.parse(url);
                        if (webClient != null) {
                            webClient.resetAuthFailures();
                        }
                        retryNow();
                    }

                    @Override
                    public void onUnauthorized() {
                        showAuthError();
                    }
                });
        if (started) {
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
        if (uri == null) {
            return false;
        }
        return ServerAddresses.isConfiguredServer(
                uri.getScheme(), uri.getHost(), uri.getPort(), configuredServers());
    }

    private List<String> configuredServers() {
        List<String> servers = new ArrayList<>();
        if (primaryUrl != null && !primaryUrl.isEmpty()) {
            servers.add(primaryUrl);
        }
        if (AppModules.isEnabled(this, ModuleId.SERVER_FAILOVER)) {
            servers.addAll(alternativeUrls);
        }
        return ServerAddresses.candidates("", servers);
    }

    private void toast(String text) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            Toast.makeText(this, text, Toast.LENGTH_SHORT).show();
        } else {
            runOnUiThread(() -> Toast.makeText(this, text, Toast.LENGTH_SHORT).show());
        }
    }

    private void applySystemBarsAndFullscreen() {
        ThemeUtil.applySystemBars(this);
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
            reconnectController.setResumed(true);
            reconnectController.setEnabled(
                    AppModules.isEnabled(this, ModuleId.AUTO_RECONNECT));
        }
        if (web != null) {
            refreshAppliedSettings();
            applyPendingShare();
            applyPendingShortcut();
            web.onResume();
        }
    }

    private void refreshAppliedSettings() {
        if (web == null) {
            return;
        }
        primaryUrl = AppConfig.url(this);
        alternativeUrls = AppConfig.alternativeUrls(this);
        boolean failoverEnabled = AppModules.isEnabled(this, ModuleId.SERVER_FAILOVER);
        boolean resetActiveUrl = false;
        if (!failoverEnabled) {
            resetActiveUrl = primaryUrl != null && !primaryUrl.isEmpty()
                    && !primaryUrl.equals(baseUrl);
        } else if (baseUrl != null && !baseUrl.isEmpty()) {
            Uri active = Uri.parse(baseUrl);
            resetActiveUrl = !ServerAddresses.isConfiguredServer(
                    active.getScheme(), active.getHost(), active.getPort(),
                    configuredServers());
        }
        if (resetActiveUrl && primaryUrl != null && !primaryUrl.isEmpty()) {
            baseUrl = primaryUrl;
            baseUri = Uri.parse(baseUrl);
            failoverController.cancel();
            if (pageLoaded) {
                loadPath("");
            }
        }
        int theme = AppConfig.themeMode(this);
        if (theme != appliedTheme) {
            appliedTheme = theme;
            applyThemeInPlace();
        }
        sideBarController.refresh();
        if (edgeSwipe != null) {
            edgeSwipe.setSwipeEnabled(
                    AppModules.isEnabled(this, ModuleId.PANEL_SWIPE));
        }
        keepScreenOn = AppModules.isEnabled(this, ModuleId.KEEP_SCREEN);
        applyKeepScreen();
        PageState pageState = pageFeatures.applyLive(pageLoaded, keyboardWatcher != null && keyboardWatcher.isOpen());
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
        reconnectController.setEnabled(
                AppModules.isEnabled(this, ModuleId.AUTO_RECONNECT));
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
        if (keyboardWatcher != null) {
            keyboardWatcher.reset();
        }
        if (web != null && AppConfig.themeMode(this) == AppConfig.THEME_SYSTEM) {
            applyThemeInPlace();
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
        NotificationCenter.setAppVisible(false);
        if (reconnectController != null) {
            reconnectController.setResumed(false);
        }
        failoverController.cancel();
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
        if (reconnectController != null) {
            reconnectController.shutdown();
        }
        failoverController.shutdown();
        mainHandler.removeCallbacks(recoveryRunnable);
        shareRetrier.cancel();
        approvalRetrier.cancel();
        MainActivityRef.detach(this);
        NotifyService.stop(this);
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
                    primaryUrl = AppConfig.url(this);
                    alternativeUrls = AppConfig.alternativeUrls(this);
                    baseUrl = primaryUrl;
                    baseUri = Uri.parse(baseUrl);
                    failoverController.cancel();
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
                primaryUrl = AppConfig.url(this);
                alternativeUrls = AppConfig.alternativeUrls(this);
                baseUrl = primaryUrl;
                baseUri = Uri.parse(baseUrl);
                failoverController.cancel();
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
        if (requestCode == REQ_VOICE) {
            handleVoiceResult(resultCode, data);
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
        super.onBackPressed();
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

    private void applyThemeInPlace() {
        if (web == null) {
            return;
        }
        ThemeUtil.apply(this);
        boolean dark = ThemeUtil.isDark(this);
        sideBarController.applyTheme();
        views.applyThemeColors();
        applySystemBarsAndFullscreen();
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
        }
    }

    public void onPageStarted(String url) {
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
            reconnectController.resetAttempt();
        }
        if (swipe != null) {
            swipe.setRefreshing(false);
        }
        PageState pageState = pageFeatures.applyAfterLoad(keyboardWatcher != null && keyboardWatcher.isOpen());
        muted = pageState.muted;
        applyPendingShare();
        applyPendingApproval();
    }

    Uri baseUri() {
        return baseUri;
    }

    public String activeBaseUrl() {
        return baseUrl;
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
            reconnectController.schedule();
            startFailover();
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

    public void onWebHttpError(boolean mainFrame, int statusCode) {
        if (swipe != null) {
            swipe.setRefreshing(false);
        }
        if (mainFrame && statusCode >= 500) {
            pageUrl = null;
            showError(getString(R.string.error_server), false);
            reconnectController.schedule();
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
            reconnectController.cancel();
            mainHandler.removeCallbacks(recoveryRunnable);
            mainHandler.postDelayed(recoveryRunnable, 350L);
        }
    }

    public void onProgress(int newProgress) {
        views.setProgress(newProgress);
    }

    public boolean onFileChooser(ValueCallback<Uri[]> callback,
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

    void startVoiceInput() {
        if (web == null
                || !AppModules.isEnabled(this, ModuleId.VOICE_INPUT)) {
            return;
        }
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR");
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "pt-BR");
        intent.putExtra(RecognizerIntent.EXTRA_PROMPT, getString(R.string.voice_prompt));
        if (intent.resolveActivity(getPackageManager()) == null) {
            toast(getString(R.string.voice_unavailable));
            return;
        }
        try {
            startActivityForResult(intent, REQ_VOICE);
        } catch (Exception error) {
            toast(getString(R.string.voice_unavailable));
        }
    }

    private void handleVoiceResult(int resultCode, Intent data) {
        if (resultCode != RESULT_OK || data == null) {
            return;
        }
        ArrayList<String> results =
                data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
        String text = VoiceRules.firstResult(results);
        if (text.isEmpty()) {
            return;
        }
        if (web == null || pageScripts == null || !pageLoaded
                || !AppModules.isEnabled(this, ModuleId.VOICE_INPUT)) {
            toast(getString(R.string.voice_failed));
            return;
        }
        pageScripts.insertShareText(text, value -> {
            if (!"\"ok\"".equals(value)) {
                toast(getString(R.string.voice_failed));
            }
        });
    }
}
