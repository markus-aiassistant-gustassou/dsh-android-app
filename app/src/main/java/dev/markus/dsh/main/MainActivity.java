package dev.markus.dsh.main;

import dev.markus.dsh.R;

import android.app.Activity;
import android.content.pm.ActivityInfo;
import android.view.inputmethod.InputMethodManager;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.res.Configuration;
import android.provider.Settings;
import android.view.Display;
import android.view.Surface;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.webkit.CookieManager;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebStorage;
import android.webkit.WebView;
import android.webkit.WebViewDatabase;
import android.widget.Toast;
import android.window.OnBackInvokedCallback;
import android.window.OnBackInvokedDispatcher;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;
import androidx.webkit.WebViewCompat;
import androidx.webkit.WebViewFeature;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import dev.markus.dsh.DshApp;
import dev.markus.dsh.config.AccessProfile;
import dev.markus.dsh.config.AccessProfileRules;
import dev.markus.dsh.config.AccessProfileStore;
import dev.markus.dsh.config.AppConfig;
import dev.markus.dsh.config.AppModules;
import dev.markus.dsh.config.ModuleId;
import dev.markus.dsh.connection.ConnectionMessages;
import dev.markus.dsh.connection.ConnectivityInspector;
import dev.markus.dsh.connection.ConnectivityRules;
import dev.markus.dsh.connection.CredentialsProbe;
import dev.markus.dsh.connection.ProbeConnectionTracker;
import dev.markus.dsh.connection.ProbeRetryGate;
import dev.markus.dsh.connection.ServerRules;
import dev.markus.dsh.connection.UrlRules;
import dev.markus.dsh.connection.UserAgent;
import dev.markus.dsh.diagnostics.DiagnosticsActivity;
import dev.markus.dsh.credentials.AccessProfileEditorActivity;
import dev.markus.dsh.credentials.AccessProfilesActivity;
import dev.markus.dsh.credentials.CredentialsActivity;
import dev.markus.dsh.downloads.NativeDownload;
import dev.markus.dsh.lock.AppLockGuard;
import dev.markus.dsh.lock.SecureScreen;
import dev.markus.dsh.notifications.NotificationCenter;
import dev.markus.dsh.notifications.NotificationRules;
import dev.markus.dsh.notifications.NotifyService;
import dev.markus.dsh.notifications.BackgroundSessionRules;
import dev.markus.dsh.prompts.LegacyPromptMigration;
import dev.markus.dsh.settings.SetupActivity;
import dev.markus.dsh.browser.BrowserPaneManager;
import dev.markus.dsh.browser.BrowserPaneRules;
import dev.markus.dsh.sidebar.SideBarController;
import dev.markus.dsh.ui.FullscreenController;
import dev.markus.dsh.ui.ThemeUtil;
import dev.markus.dsh.updates.UpdateNoticeManager;
import dev.markus.dsh.web.DshChromeClient;
import dev.markus.dsh.web.DshNotifyBridge;
import dev.markus.dsh.web.DshWebViewClient;
import dev.markus.dsh.web.EdgeSwipeLayout;
import dev.markus.dsh.web.EdgeSwipeRules;
import dev.markus.dsh.web.ExternalLinkRules;
import dev.markus.dsh.web.HapticRules;
import dev.markus.dsh.web.NotifyBridgeRules;
import dev.markus.dsh.web.PageFeatures;
import dev.markus.dsh.web.PageScripts;
import dev.markus.dsh.web.PageState;
import dev.markus.dsh.web.WebErrorRules;

/**
 * Tela principal: mostra a interface do DSH dentro de um WebView e resolve o
 * Basic Auth do proxy sem incomodar o usuário a cada abertura.
 */
public class MainActivity extends Activity {

    public static final String EXTRA_SETUP_ACTION = "action";
    private static final String STATE_BASE_URL = "state.baseUrl";
    private static final String STATE_PAGE_URL = "state.pageUrl";
    private static final String STATE_SETUP_ACTION = "state.setupAction";
    private static final String STATE_EXT_INTENTS = "state.extIntents";
    private static final String TAILSCALE_PACKAGE = "com.tailscale.ipn";
    private static final int REQ_SETUP = 1002;
    private static final int REQ_CREDENTIALS = 1003;
    private static final int REQ_ACCESS_PROFILES = 1004;
    private static final long LOAD_TIMEOUT_MS = 30000L;

    private WebView web;
    private PageScripts pageScripts;
    private PageFeatures pageFeatures;
    private BrowserPaneManager browserPanes;
    private volatile EdgeSwipeLayout edgeSwipe;
    private SwipeRefreshLayout swipe;
    private MainViews views;
    private SideBarController sideBarController;
    private volatile ServerSessionRouter sessionRouter;
    private ExternalIntentsCoordinator externalIntents;
    private DshNotifyBridge notifyBridge;
    private boolean bridgeRegistered;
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
    private boolean tableFullscreenActive;
    private int tablePrevOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED;
    private volatile String pageUrl;
    private String restoredBaseUrl;
    private String restoredPageUrl;
    private Bundle restoredExtIntentsState;
    private boolean pageLoaded;
    private boolean mainLoadInProgress;
    private boolean mainLoadFailed;
    private boolean leftPanelOpen;
    private boolean rightPanelOpen;
    private boolean sidebarChatOpen;
    private boolean pageBackAvailable;
    private boolean settingsOpen;
    private boolean settingsLaunchPending;
    private boolean pluginPageOpen;
    private boolean previousSessionAvailable;
    private boolean pluginSwipeAvailable;
    private boolean returnToSessionPending;
    private int returnToSessionGeneration;
    private boolean clearHistoryAfterLoad;
    private int reloadGeneration;
    private final ExecutorService connectionTestExecutor =
            Executors.newSingleThreadExecutor(r -> {
                Thread thread = new Thread(r, "dsh-error-panel-test");
                thread.setDaemon(true);
                return thread;
            });
    private Future<?> connectionTestTask;
    private volatile ProbeConnectionTracker connectionTestTracker;
    private int connectionTestGeneration;
    private final ProbeRetryGate probeRetryGate = new ProbeRetryGate();
    private boolean connectivityGateBypassNextLoad;
    private long lastExitBackAt;
    private KeyboardWatcher keyboardWatcher;
    private volatile NativeDownload nativeDownload;
    private volatile DownloadBridgeController downloadBridge;
    private WebContextMenuController webContextMenu;
    private String pendingSetupAction;
    private MainPickerDialogs pickerDialogs;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final Runnable relayoutSideBarRunnable = () -> {
        if (sideBarController != null) {
            sideBarController.relayout();
        }
    };
    private final Runnable updateNoticeCallback = () -> refreshUpdateBadge();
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
    private final Runnable loadTimeoutRunnable = () -> {
        if (!mainLoadInProgress || mainLoadFailed || rendererGone
                || isFinishing() || isDestroyed()) {
            return;
        }
        mainLoadInProgress = false;
        if (web != null) {
            web.stopLoading();
        }
        onWebError(true, -8);
    };
    private AppLockGuard lockGuard;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeUtil.apply(this);
        super.onCreate(savedInstanceState);
        getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                OnBackInvokedDispatcher.PRIORITY_DEFAULT, backCallback);
        ThemeUtil.applySystemBars(this);
        SecureScreen.apply(this);
        MainActivityRef.attach(this);
        if (savedInstanceState != null) {
            restoredExtIntentsState = savedInstanceState.getBundle(STATE_EXT_INTENTS);
        }
        externalIntents = createExternalIntents();
        lockGuard = new AppLockGuard(this);
        if (savedInstanceState != null) {
            lockGuard.restoreState(savedInstanceState);
        }
        if (savedInstanceState != null) {
            restoredBaseUrl = savedInstanceState.getString(STATE_BASE_URL);
            restoredPageUrl = savedInstanceState.getString(STATE_PAGE_URL);
            pendingSetupAction = savedInstanceState.getString(STATE_SETUP_ACTION);
        }
        captureSetupAction(getIntent());
        externalIntents.captureIntent(getIntent());
        setIntent(new Intent(Intent.ACTION_MAIN));
        if (!AppConfig.isConfigured(this)) {
            startActivityForResult(new Intent(this, CredentialsActivity.class), REQ_CREDENTIALS);
            return;
        }
        if (lockGuard.blocksOnCreate()) {
            return;
        }
        showApp();
        externalIntents.applyPendingShortcut();
        applyPendingReplyFromQueue();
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
            public boolean isErrorVisible() {
                return views != null && views.isErrorVisible();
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
        }, restoredExtIntentsState);
    }

    private DownloadBridgeController downloadBridge() {
        if (downloadBridge == null) {
            downloadBridge = new DownloadBridgeController(this,
                    new DownloadBridgeController.Host() {
                        @Override
                        public boolean isCurrentPageConfigured() {
                            return MainActivity.this.isCurrentPageConfigured();
                        }

                        @Override
                        public String username() {
                            return MainActivity.this.username();
                        }

                        @Override
                        public String password() {
                            return MainActivity.this.password();
                        }

                        @Override
                        public boolean isSameServer(Uri uri) {
                            return MainActivity.this.isSameServer(uri);
                        }

                        @Override
                        public NativeDownload nativeDownload() {
                            return nativeDownload;
                        }

                        @Override
                        public PageScripts pageScripts() {
                            return pageScripts;
                        }

                        @Override
                        public void toast(String message) {
                            MainActivity.this.toast(message);
                        }
                    });
        }
        return downloadBridge;
    }

    private WebContextMenuController webContextMenu() {
        if (webContextMenu == null) {
            webContextMenu = new WebContextMenuController(this,
                    new WebContextMenuController.Host() {
                        @Override
                        public void openExternal(Uri uri) {
                            MainActivity.this.openExternal(uri);
                        }

                        @Override
                        public void toast(String message) {
                            MainActivity.this.toast(message);
                        }

                        @Override
                        public NativeDownload nativeDownload() {
                            return nativeDownload;
                        }

                        @Override
                        public PageScripts pageScripts() {
                            return pageScripts;
                        }

                        @Override
                        public String username() {
                            return MainActivity.this.username();
                        }

                        @Override
                        public String password() {
                            return MainActivity.this.password();
                        }

                        @Override
                        public boolean isSameServer(Uri uri) {
                            return MainActivity.this.isSameServer(uri);
                        }
                    });
        }
        return webContextMenu;
    }

    private void showApp() {
        String savedBaseUrl = restoredBaseUrl;
        String savedPageUrl = restoredPageUrl;
        restoredBaseUrl = null;
        restoredPageUrl = null;
        pageUrl = null;
        leftPanelOpen = false;
        rightPanelOpen = false;
        pluginSwipeAvailable = false;
        setContentView(R.layout.activity_main);
        createMainParts(savedBaseUrl);
        downloadBridge();
        applyInitialSettings();
        refreshUpdateBadge();
        configureWebView();
        installNotifyBridge();
        installDownloadListener();
        installMainButtonsAndKeyboard();
        pageScripts.setCompatEnabled(
                AppModules.isEnabled(this, ModuleId.WEB_COMPAT));
        applySystemBarsAndFullscreen();
        if (!consumePendingSetupAction()) {
            loadInitialPage(savedPageUrl);
        }
    }

    private boolean recreateAfterResultIfRendererGone() {
        if (!rendererGone) {
            return false;
        }
        DshApp.recreate(this);
        return true;
    }

    private void captureSetupAction(Intent intent) {
        if (intent == null) {
            return;
        }
        String action = intent.getStringExtra(EXTRA_SETUP_ACTION);
        if (action != null && !action.isEmpty()) {
            pendingSetupAction = action;
        }
    }

    private boolean consumePendingSetupAction() {
        if (pendingSetupAction == null || pendingSetupAction.isEmpty()
                || web == null || sessionRouter == null) {
            return false;
        }
        String action = pendingSetupAction;
        pendingSetupAction = null;
        if (!"recovery".equals(action) && !"credentials".equals(action)) {
            return false;
        }
        applySetupAction(action);
        return true;
    }

    private void applySetupAction(String action) {
        if (web == null || sessionRouter == null || action == null) {
            return;
        }
        if ("recovery".equals(action)) {
            loadPath("/__dsh-recovery");
        } else if ("credentials".equals(action)) {
            reloadActiveAccess(true);
        }
    }

    private void reloadActiveAccess(boolean clearCookies) {
        if (web == null || sessionRouter == null) {
            return;
        }
        if (webClient != null) {
            webClient.resetAuthFailures();
        }
        probeRetryGate.arm();
        int generation = ++reloadGeneration;
        if (clearCookies) {
            CookieManager.getInstance().removeAllCookies(removed -> runOnUiThread(() -> {
                if (generation != reloadGeneration || isFinishing() || isDestroyed()
                        || web == null || sessionRouter == null) {
                    return;
                }
                CookieManager.getInstance().flush();
                sessionRouter.cancelReconnect();
                sessionRouter.cancelFailover();
                reloadServerPreferences();
                sessionRouter.resetToPrimary();
                clearWebViewSessionData();
                clearHistoryAfterLoad = true;
                loadPath("");
                updateAccessProfileButtonLabel();
            }));
            return;
        }
        sessionRouter.cancelReconnect();
        sessionRouter.cancelFailover();
        reloadServerPreferences();
        sessionRouter.resetToPrimary();
        web.clearHistory();
        clearHistoryAfterLoad = true;
        loadPath("");
        updateAccessProfileButtonLabel();
    }

    /**
     * Limpa os dados do WebView ao trocar de servidor ou perfil de acesso:
     * além de cookies e histórico, saem armazenamento local, cache HTTP e
     * credenciais HTTP guardadas, para a sessão antiga não vazar para a nova.
     */
    private void clearWebViewSessionData() {
        try {
            WebStorage.getInstance().deleteAllData();
            WebViewDatabase.getInstance(this).clearHttpAuthUsernamePassword();
        } catch (RuntimeException ignored) {
            // Limpeza em melhor esforço: a carga nova não depende dela.
        }
        if (web != null) {
            web.clearCache(true);
            web.clearHistory();
        }
    }

    void reloadActiveAccessFromSettings(boolean clearCookies) {
        reloadActiveAccess(clearCookies);
    }

    private void switchAccessProfile(long profileId) {
        if (sessionRouter == null) {
            return;
        }
        AccessProfile target = AccessProfileStore.load(this, profileId);
        if (target == null) {
            return;
        }
        AccessProfile current = AccessProfileStore.active(this);
        if (current != null && current.id() == profileId) {
            return;
        }
        boolean clearCookies = AccessProfileRules.connectionChanged(current, target);
        if (!AccessProfileStore.activate(this, profileId)) {
            return;
        }
        reloadActiveAccess(clearCookies);
        Toast.makeText(this, getString(R.string.access_profile_active, target.name()),
                Toast.LENGTH_SHORT).show();
    }

    private void updateAccessProfileButtonLabel() {
        if (sideBarController == null) {
            return;
        }
        AccessProfile active = AccessProfileStore.active(this);
        sideBarController.setAccessProfileName(active == null ? null : active.name());
    }

    private MainPickerDialogs pickerDialogs() {
        if (pickerDialogs == null) {
            pickerDialogs = new MainPickerDialogs(this, new MainPickerDialogs.Host() {
                @Override
                public boolean hasSessionRouter() {
                    return sessionRouter != null;
                }

                @Override
                public java.util.List<String> configuredServers() {
                    return sessionRouter == null ? java.util.Collections.emptyList()
                            : sessionRouter.configuredServers();
                }

                @Override
                public String activeServerUrl() {
                    return sessionRouter == null ? "" : sessionRouter.baseUrl();
                }

                @Override
                public void onAccessProfileChosen(long profileId) {
                    switchAccessProfile(profileId);
                }

                @Override
                public void onServerChosen(String url) {
                    selectManualServer(url);
                }

                @Override
                public void openAccessProfiles() {
                    startActivityForResult(
                            new Intent(MainActivity.this, AccessProfilesActivity.class),
                            REQ_ACCESS_PROFILES);
                }
            });
        }
        return pickerDialogs;
    }

    private void showAccessProfileSelector() {
        pickerDialogs().showAccessProfileSelector();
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
                String active = sessionRouter.baseUrl();
                String host = active;
                try {
                    String parsedHost = Uri.parse(active).getHost();
                    if (parsedHost != null && !parsedHost.isEmpty()) {
                        host = parsedHost;
                    }
                } catch (RuntimeException ignored) {
                    // Mantém o endereço completo como identificação.
                }
                toast(getString(R.string.toast_failover_active, host));
                connectivityGateBypassNextLoad = true;
                retryNow();
            }

            @Override
            public void onFailoverUnauthorized() {
                showAuthError();
            }

            @Override
            public void onFailoverAllFailed() {
                showMainFrameError(WebErrorRules.Kind.FAILOVER_ALL_FAILED, 0, 0);
                sessionRouter.scheduleReconnect();
            }
        });
        sessionRouter.load(savedBaseUrl);
        web = findViewById(R.id.web);
        pageScripts = new PageScripts(this, web);
        pageFeatures = new PageFeatures(this, pageScripts);
        nativeDownload = new NativeDownload(this);
        edgeSwipe = findViewById(R.id.edgeSwipe);
        swipe = findViewById(R.id.swipe);
        browserPanes = new BrowserPaneManager(this, edgeSwipe, web);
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
            public void openAccessProfileSelector() {
                MainActivity.this.showAccessProfileSelector();
            }

            @Override
            public void toggleDshPanel(boolean leftSide) {
                MainActivity.this.toggleDshPanel(leftSide);
            }
        });
        sideBarController.install();
    }

    private void loadInitialPage(String savedPageUrl) {
        pageUrl = null;
        pageLoaded = false;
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
        resetTouchBlockers();
        syncWebViewNetworkAvailable();
        if (blockLoadForConnectivity(target)) {
            return;
        }
        prepareMainFrameLoad();
        web.loadUrl(target);
    }

    private void applyInitialSettings() {
        muted = AppModules.isEnabled(this, ModuleId.MUTE_START);
        sideBarController.setMuted(muted);
        updateAccessProfileButtonLabel();
        appliedTheme = AppConfig.themeMode(this);
        appliedDark = ThemeUtil.isDark(this);
        views.applyThemeColors();
        appliedFullscreen = AppModules.isEnabled(this, ModuleId.FULLSCREEN);
        sideBarController.setFullscreen(appliedFullscreen);
        pullRefresh = AppModules.isEnabled(this, ModuleId.PULL_REFRESH);
        keepScreenOn = AppModules.isEnabled(this, ModuleId.KEEP_SCREEN);
        swipe.setEnabled(pullRefresh);
        swipe.setOnRefreshListener(() -> {
            syncWebViewNetworkAvailable();
            prepareMainFrameLoad();
            web.reload();
        });
        edgeSwipe.setOnEdgeSwipeListener(new EdgeSwipeLayout.OnEdgeSwipeListener() {
            @Override
            public void onEdgeSwipe(EdgeSwipeRules.Side side, boolean opening) {
                if (opening) {
                    openDshPanel(side);
                } else {
                    closeDshPanel(side);
                }
            }

            @Override
            public void onPluginPageDrag(float progress) {
                dragPluginPageBySwipe(progress);
            }

            @Override
            public void onPluginPageDragEnd(boolean commit) {
                endPluginPageDragBySwipe(commit);
            }
        });
        edgeSwipe.setPanelSwipeEnabled(
                AppModules.isEnabled(this, ModuleId.PANEL_SWIPE));
        edgeSwipe.setPluginSwipeEnabled(
                AppModules.isEnabled(this, ModuleId.PLUGIN_SWIPE));
        applyGestureExclusion();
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
        installWebContextMenu();
    }

    private void installWebContextMenu() {
        webContextMenu().install(web);
    }

    private void installNotifyBridge() {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) {
            Log.w("DSH", "WebMessageListener indisponível; ponte DSHNotify não será exposta");
            return;
        }
        notifyBridge = new DshNotifyBridge(new MainNotifyListener(this),
                this::isSameServer);
        registerNotifyBridge();
    }

    private boolean registerNotifyBridge() {
        if (web == null || notifyBridge == null
                || !WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) {
            return false;
        }
        if (!NotifyBridgeRules.needsRegistration(bridgeRegistered)) {
            return false;
        }
        try {
            // Uma vez só por WebView, sem lista de origens: recadastrar com
            // documento aberto derruba o processo no Chromium. A ponte
            // confere quadro principal e servidor configurado em cada
            // mensagem, então trocar endereço ou perfil não pede registro novo.
            WebViewCompat.addWebMessageListener(
                    web, "DSHNotify", Collections.singleton("*"), notifyBridge);
            bridgeRegistered = true;
            boolean newlyRegistered = true;
            return NotifyBridgeRules.shouldReload(newlyRegistered, pageLoaded);
        } catch (RuntimeException error) {
            bridgeRegistered = false;
            Log.w("DSH", "ponte DSHNotify não registrada: " + error.getMessage());
            return false;
        }
    }

    private boolean reloadServerPreferences() {
        if (sessionRouter != null) {
            sessionRouter.reloadPreferences();
        }
        if (pageScripts != null) {
            pageScripts.setCompatEnabled(
                    AppModules.isEnabled(this, ModuleId.WEB_COMPAT));
        }
        return registerNotifyBridge();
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
        NotificationCenter.setSessionActive(this, active);
        notifyServiceStarted = NotifyService.sync(this);
        // No Android 12+ o startForegroundService em segundo plano pode ser
        // bloqueado pelo sistema. Em modo inteligente, com a sessão ainda
        // ativa, manter o WebView retomado evita perder o turno por causa da
        // restrição de FGS; quem não precisa do serviço continua pausando.
        if (web != null && NotificationRules.shouldPauseWebViewInBackground(
                activityResumed, notifyServiceStarted,
                AppModules.isEnabled(this, ModuleId.NOTIFY_BACKGROUND_SMART),
                NotificationCenter.isSessionActive())) {
            web.onPause();
        }
    }

    private void clearSessionActive() {
        if (!NotificationCenter.isSessionActive()) {
            return;
        }
        NotificationCenter.setSessionActive(this, false);
        notifyServiceStarted = NotifyService.sync(this);
    }

    void onNotifyServiceStopped() {
        notifyServiceStarted = false;
        if (web != null && NotificationRules.shouldPauseWebViewInBackground(
                activityResumed, notifyServiceStarted,
                AppModules.isEnabled(this, ModuleId.NOTIFY_BACKGROUND_SMART),
                NotificationCenter.isSessionActive())) {
            web.onPause();
        }
    }

    void bridgeStartVoice() {
        if (!isCurrentPageConfigured()) {
            return;
        }
        if (externalIntents != null) {
            externalIntents.startVoiceInput();
        }
    }

    void bridgeLegacyPromptImport() {
        LegacyPromptMigration.markDone(this);
    }

    boolean bridgeDownloadStart(String token, String name, String mime, long size) {
        return downloadBridge().downloadStart(token, name, mime, size);
    }

    boolean bridgeDownloadChunk(String token, String base64) {
        return downloadBridge().downloadChunk(token, base64);
    }

    boolean bridgeDownloadFinish(String token) {
        return downloadBridge().downloadFinish(token);
    }

    void bridgeDownloadCancel(String token) {
        downloadBridge().downloadCancel(token);
    }

    void bridgeDownloadFailed(String token, String reason) {
        downloadBridge().downloadFailed(token, reason);
    }

    void bridgeDownloadName(String name) {
        downloadBridge().downloadName(name);
    }

    void bridgeHorizontalScroll(boolean horizontal) {
        if (isCurrentPageConfigured() && edgeSwipe != null) {
            edgeSwipe.setHorizontalContent(horizontal);
        }
    }

    void bridgePlanHandleDrag(boolean blocked) {
        if (isCurrentPageConfigured() && edgeSwipe != null) {
            edgeSwipe.setPlanHandleDrag(blocked);
        }
    }

    void bridgeTableFullscreen(boolean open) {
        if (!isCurrentPageConfigured()) {
            return;
        }
        if (open) {
            enterTableFullscreen();
        } else {
            leaveTableFullscreen(false);
        }
    }

    void bridgeBrowserPane(String action, String key, String url,
                           BrowserPaneRules.Frame frame) {
        if (!isCurrentPageConfigured()) {
            return;
        }
        if (!AppModules.isEnabled(this, ModuleId.IN_APP_BROWSER)) {
            if (browserPanes != null) {
                browserPanes.destroyAll();
            }
            return;
        }
        Runnable run = () -> {
            if (browserPanes != null) {
                browserPanes.dispatch(action, key, url, frame);
            }
        };
        if (Looper.myLooper() == Looper.getMainLooper()) {
            run.run();
        } else {
            runOnUiThread(run);
        }
    }

    private boolean tableModeWanted() {
        return tableFullscreenActive
                && AppModules.isEnabled(this, ModuleId.TABLE_FULLSCREEN);
    }

    private void enterTableFullscreen() {
        if (tableFullscreenActive
                || !AppModules.isEnabled(this, ModuleId.TABLE_FULLSCREEN)) {
            return;
        }
        tableFullscreenActive = true;
        if (browserPanes != null) {
            browserPanes.setSuspended(true);
        }
        int previous = getRequestedOrientation();
        tablePrevOrientation = previous == ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                ? currentConcreteOrientation() : previous;
        View focus = getCurrentFocus();
        if (focus != null) {
            focus.clearFocus();
        }
        hideSoftwareKeyboard();
        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
        if (sideBarController != null) {
            sideBarController.setMainBarSuppressed(true);
        }
        applyTableTouchPolicy();
        applySystemBarsAndFullscreen();
        applyGestureExclusion();
    }

    private void leaveTableFullscreen(boolean closeOverlay) {
        if (!tableFullscreenActive) {
            return;
        }
        tableFullscreenActive = false;
        if (browserPanes != null) {
            browserPanes.setSuspended(false);
        }
        if (closeOverlay && pageScripts != null) {
            pageScripts.closeTableFullscreen();
        }
        restoreRequestedOrientation();
        if (sideBarController != null) {
            sideBarController.setMainBarSuppressed(false);
        }
        applyTableTouchPolicy();
        applyFullscreenForState();
        applyGestureExclusion();
    }

    /**
     * Depois de sair da tabela, volta a orientação que o aparelho tinha ao
     * entrar. Com a rotação automática ligada, a Activity volta a seguir o
     * sensor; com ela desligada, fixa na orientação guardada na entrada,
     * nunca na rotação atual, que ainda é a paisagem pedida pela tabela.
     */
    private void restoreRequestedOrientation() {
        boolean autoRotation = Settings.System.getInt(getContentResolver(),
                Settings.System.ACCELEROMETER_ROTATION, 1) == 1;
        setRequestedOrientation(TableOrientationRules.restoreOrientation(
                autoRotation, tablePrevOrientation, currentConcreteOrientation()));
    }

    private int currentConcreteOrientation() {
        Display display = getDisplay();
        int rotation = display != null
                ? display.getRotation()
                : getWindowManager().getDefaultDisplay().getRotation();
        if (rotation == Surface.ROTATION_90) {
            return ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE;
        }
        if (rotation == Surface.ROTATION_270) {
            return ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE;
        }
        return rotation == Surface.ROTATION_180
                ? ActivityInfo.SCREEN_ORIENTATION_REVERSE_PORTRAIT
                : ActivityInfo.SCREEN_ORIENTATION_PORTRAIT;
    }

    private void applyTableTouchPolicy() {
        boolean blocked = tableModeWanted();
        if (edgeSwipe != null) {
            edgeSwipe.setPanelSwipeEnabled(
                    !blocked && AppModules.isEnabled(this, ModuleId.PANEL_SWIPE));
            edgeSwipe.setPluginSwipeEnabled(
                    !blocked && AppModules.isEnabled(this, ModuleId.PLUGIN_SWIPE));
        }
        if (swipe != null) {
            swipe.setEnabled(!blocked && AppModules.isEnabled(this, ModuleId.PULL_REFRESH));
        }
    }

    private void applyFullscreenForState() {
        boolean fullscreen = AppModules.isEnabled(this, ModuleId.FULLSCREEN)
                || tableModeWanted();
        FullscreenController.apply(this, fullscreen, this::onKeyboardInsetsChanged);
    }

    @SuppressWarnings("deprecation")
    private void hideSoftwareKeyboard() {
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        View decor = getWindow() != null ? getWindow().getDecorView() : null;
        if (imm != null && decor != null) {
            imm.hideSoftInputFromWindow(decor.getWindowToken(), 0);
        }
    }

    void bridgeHaptic(int kind) {
        if (!isCurrentPageConfigured()
                || !AppModules.isEnabled(this, ModuleId.HAPTIC_FEEDBACK)) {
            return;
        }
        HapticRules.Feedback feedback = HapticRules.fromCode(kind);
        if (feedback == null || web == null) {
            return;
        }
        int constant;
        if (feedback == HapticRules.Feedback.CONFIRM) {
            constant = HapticFeedbackConstants.CONFIRM;
        } else if (feedback == HapticRules.Feedback.CONTEXT_CLICK) {
            constant = HapticFeedbackConstants.CONTEXT_CLICK;
        } else {
            constant = HapticFeedbackConstants.CLOCK_TICK;
        }
        web.performHapticFeedback(constant);
    }

    private void installDownloadListener() {
        downloadBridge().install(web);
    }

    private void installMainButtonsAndKeyboard() {
        findViewById(R.id.btnRetry).setOnClickListener(v -> retry());
        findViewById(R.id.btnTestConnection).setOnClickListener(v -> {
            probeRetryGate.arm();
            runConnectionTest();
        });
        findViewById(R.id.btnDiagnostics).setOnClickListener(v -> startActivity(
                new Intent(MainActivity.this, DiagnosticsActivity.class)));
        findViewById(R.id.btnTailscale).setOnClickListener(v -> openTailscale());
        findViewById(R.id.btnRecovery).setOnClickListener(v -> loadPath("/__dsh-recovery"));
        findViewById(R.id.btnCredentials).setOnClickListener(v -> startActivityForResult(
                new Intent(MainActivity.this, CredentialsActivity.class), REQ_CREDENTIALS));

        if (edgeSwipe != null) {
            keyboardWatcher = new KeyboardWatcher(edgeSwipe,
                    this::requestSideBarRelayout);
            keyboardWatcher.install();
        }
    }

    private void requestSideBarRelayout() {
        if (edgeSwipe == null) {
            return;
        }
        edgeSwipe.removeCallbacks(relayoutSideBarRunnable);
        edgeSwipe.post(relayoutSideBarRunnable);
    }

    void applyApprovalFromNotification(String id, String decision) {
        if (externalIntents != null) {
            externalIntents.applyApprovalAction(id, decision);
        }
    }

    void applyReplyFromNotification(String kind, String id, String text) {
        if (externalIntents != null) {
            externalIntents.applyReplyAction(kind, id, text);
        }
    }

    private void applyPendingReplyFromQueue() {
        MainActivityRef.PendingReply reply = MainActivityRef.takePendingReply();
        if (reply != null && externalIntents != null) {
            externalIntents.applyReplyAction(reply.kind, reply.id, reply.text);
        }
    }

    private void syncWebViewNetworkAvailable() {
        if (web == null) {
            return;
        }
        // O cliente do DSH lê navigator.onLine ao carregar e só volta a
        // conectar quando o navegador dispara o evento online. Se o
        // Chromium começar a carga vendo a rede como indisponível (por
        // exemplo, só com a VPN ativa) e nenhuma transição acontecer
        // depois, a página fica em Disconnected para sempre. A
        // conectividade real do Android, com a VPN do rastreador, manda
        // no estado que o WebView anuncia para a página.
        boolean available = ConnectivityInspector.read(this)
                != ConnectivityRules.State.OFFLINE;
        web.setNetworkAvailable(available);
    }

    private void loadPath(String path) {
        if (web == null) {
            return;
        }
        sessionRouter.cancelFailover();
        resetTouchBlockers();
        syncWebViewNetworkAvailable();
        pageUrl = null;
        pageLoaded = false;
        String target = path.isEmpty() ? sessionRouter.baseUrl()
                : sessionRouter.baseUrl() + path;
        if (blockLoadForConnectivity(target)) {
            return;
        }
        prepareMainFrameLoad();
        web.loadUrl(target);
    }

    private void resetTouchBlockers() {
        if (edgeSwipe != null) {
            edgeSwipe.setHorizontalContent(false);
            edgeSwipe.setPlanHandleDrag(false);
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
        if (rendererGone) {
            rendererGone = false;
            DshApp.recreate(this);
            return;
        }
        loadPath("");
    }

    private boolean startFailover() {
        if (sessionRouter != null && sessionRouter.startFailover()) {
            sessionRouter.cancelReconnect();
            toast(getString(R.string.failover_testing));
            return true;
        }
        return false;
    }

    private void selectManualServer(String url) {
        if (sessionRouter == null || !sessionRouter.selectServer(url)) {
            return;
        }
        probeRetryGate.arm();
        if (webClient != null) {
            webClient.resetAuthFailures();
        }
        String host = url;
        try {
            String parsedHost = Uri.parse(url).getHost();
            if (parsedHost != null && !parsedHost.isEmpty()) {
                host = parsedHost;
            }
        } catch (RuntimeException ignored) {
            // Mantém o endereço completo como identificação.
        }
        toast(getString(R.string.toast_server_selected, host));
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

    /**
     * Pré-checagem antes de qualquer carga: sem internet, ou com internet
     * sem VPN para endereço na faixa do Tailscale, o painel de ajuda abre na
     * hora em vez de deixar o WebView pendurado numa conexão sem resposta
     * (ou mostrando a página padrão de erro do Chromium).
     */
    private boolean blockLoadForConnectivity(String targetUrl) {
        if (connectivityGateBypassNextLoad) {
            connectivityGateBypassNextLoad = false;
            return false;
        }
        ConnectivityRules.State state = ConnectivityInspector.read(this);
        boolean tailscaleRange = UrlRules.looksLikeTailscaleAddress(targetUrl);
        boolean loopback = UrlRules.isLoopbackAddress(targetUrl);
        if (!WebErrorRules.shouldBlockLoad(state, tailscaleRange, loopback)) {
            return false;
        }
        WebErrorRules.Kind kind = state == ConnectivityRules.State.OFFLINE
                ? WebErrorRules.Kind.NO_INTERNET
                : WebErrorRules.Kind.NO_VPN;
        clearSessionActive();
        clearPageState();
        showMainFrameError(kind, 0, 0);
        if (externalIntents != null) {
            externalIntents.onMainFrameError();
        }
        if (!startFailover()) {
            sessionRouter.scheduleReconnect();
        }
        return true;
    }

    private void showMainFrameError(WebErrorRules.Kind kind, int httpStatus, int webErrorCode) {
        if (views == null) {
            return;
        }
        cancelLoadTimeout();
        mainLoadInProgress = false;
        mainLoadFailed = true;
        cancelConnectionTest();
        ConnectivityRules.State state = ConnectivityInspector.read(this);
        views.showTroubleshooting(kind, httpStatus, webErrorCode,
                UrlRules.redactUserInfo(activeAddressForError()), state);
        if (web != null) {
            web.setVisibility(View.INVISIBLE);
        }
        if (shouldAutoRunConnectionTest(kind)) {
            runConnectionTest();
        }
    }

    private boolean shouldAutoRunConnectionTest(WebErrorRules.Kind kind) {
        return kind == WebErrorRules.Kind.SERVER_UNREACHABLE
                || kind == WebErrorRules.Kind.SERVER_ERROR
                || kind == WebErrorRules.Kind.FAILOVER_ALL_FAILED
                || kind == WebErrorRules.Kind.GENERIC;
    }

    private String activeAddressForError() {
        String active = sessionRouter != null ? sessionRouter.baseUrl() : null;
        if (active == null || active.isEmpty()) {
            active = AppConfig.url(this);
        }
        return active == null ? "" : active;
    }

    /**
     * Toda carga do quadro principal começa coberta pela tela nativa de
     * conexão: o WebView fica invisível até uma carga terminar sem erro,
     * para a página padrão de erro do Chromium nunca aparecer, nem na
     * primeira abertura nem durante um retry.
     */
    private void prepareMainFrameLoad() {
        cancelConnectionTest();
        mainLoadFailed = false;
        mainLoadInProgress = true;
        if (web != null) {
            web.setVisibility(View.INVISIBLE);
        }
        if (views != null) {
            views.showConnecting();
            views.showLoading();
        }
        scheduleLoadTimeout();
    }

    private void revealWebContent() {
        cancelLoadTimeout();
        mainLoadInProgress = false;
        mainLoadFailed = false;
        if (views != null) {
            views.hideSupport();
        }
        if (web != null) {
            web.setVisibility(View.VISIBLE);
        }
    }

    private void scheduleLoadTimeout() {
        mainHandler.removeCallbacks(loadTimeoutRunnable);
        mainHandler.postDelayed(loadTimeoutRunnable, LOAD_TIMEOUT_MS);
    }

    private void cancelLoadTimeout() {
        mainHandler.removeCallbacks(loadTimeoutRunnable);
    }

    private void runConnectionTest() {
        if (views == null || !views.isErrorVisible() || isFinishing() || isDestroyed()) {
            return;
        }
        if (connectionTestTask != null && !connectionTestTask.isDone()) {
            return;
        }
        final String url = activeAddressForError();
        if (url.isEmpty()) {
            views.setDiagnosisText(getString(R.string.diagnostics_connect_unreachable));
            return;
        }
        if (connectionTestTracker != null) {
            connectionTestTracker.disconnect();
            connectionTestTracker = null;
        }
        final ProbeConnectionTracker tracker = new ProbeConnectionTracker();
        connectionTestTracker = tracker;
        final int generation = ++connectionTestGeneration;
        views.setTestRunning(true);
        views.setDiagnosisText(getString(R.string.diagnostics_testing));
        final String cookie = CookieManager.getInstance().getCookie(url);
        final String userAgent = UserAgent.defaultUserAgent(this);
        try {
            connectionTestTask = connectionTestExecutor.submit(() -> {
                String authorization = ServerRules.optionalAuthorization(
                        AppConfig.user(this), AppConfig.passUncached(this));
                CredentialsProbe.Result result = CredentialsProbe.test(
                        url, authorization, cookie, userAgent, 3000,
                        Locale.getDefault(), tracker);
                String message = ConnectionMessages.diagnosticsMessage(this, result);
                mainHandler.post(() -> {
                    if (isFinishing() || isDestroyed() || generation != connectionTestGeneration
                            || views == null) {
                        return;
                    }
                    views.setTestRunning(false);
                    views.setDiagnosisText(message);
                    if (result.outcome == CredentialsProbe.Outcome.UNAUTHORIZED) {
                        views.setCredentialsVisible(true);
                    }
                    if (probeRetryGate.allowAutoReload(
                            result.outcome == CredentialsProbe.Outcome.STATUS_OK
                                    || result.outcome == CredentialsProbe.Outcome.ROOT_OK)) {
                        connectivityGateBypassNextLoad = true;
                        retryNow();
                    }
                });
            });
        } catch (RuntimeException rejected) {
            connectionTestTask = null;
            views.setTestRunning(false);
            views.setDiagnosisText(getString(R.string.diagnostics_connect_unreachable));
        }
    }

    private void cancelConnectionTest() {
        connectionTestGeneration++;
        if (connectionTestTracker != null) {
            connectionTestTracker.disconnect();
            connectionTestTracker = null;
        }
        if (connectionTestTask != null) {
            connectionTestTask.cancel(true);
            connectionTestTask = null;
        }
        if (views != null) {
            views.setTestRunning(false);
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

    private boolean isSameServerUrl(String url) {
        if (url == null || url.isEmpty()) {
            return false;
        }
        try {
            return isSameServer(Uri.parse(url));
        } catch (RuntimeException ignored) {
            return false;
        }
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
        applyFullscreenForState();
    }

    private void onKeyboardInsetsChanged(boolean open) {
        if (keyboardWatcher == null || !keyboardWatcher.setKeyboardOpen(open)) {
            return;
        }
        if (pageScripts != null) {
            pageScripts.setKeyboardOpen(open);
        }
        if (open && (AppModules.isEnabled(this, ModuleId.FULLSCREEN)
                || tableModeWanted())) {
            FullscreenController.hideSystemBars(this);
        }
    }

    private void applyGestureExclusion() {
        if (edgeSwipe == null) {
            return;
        }
        boolean blocked = tableModeWanted();
        boolean panelSwipe = !blocked && AppModules.isEnabled(this, ModuleId.PANEL_SWIPE);
        boolean pluginSwipe = !blocked
                && AppModules.isEnabled(this, ModuleId.PLUGIN_SWIPE)
                && pluginSwipeAvailable;
        boolean sidebar = !blocked && AppModules.isEnabled(this, ModuleId.SIDEBAR);
        boolean left = false;
        boolean right = false;
        if (panelSwipe) {
            left = true;
            right = true;
        } else if (pluginSwipe) {
            // O voltar do sistema começa na borda direita indo para a esquerda,
            // o mesmo sentido do fechamento da página de plugin.
            right = true;
        }
        if (sidebar) {
            if (AppConfig.barPosition(this) == AppConfig.POSITION_LEFT) {
                left = true;
            } else {
                right = true;
            }
        }
        edgeSwipe.setGestureExclusionSides(left, right);
    }

    private void reapplyFullscreenIfEnabled() {
        if (AppModules.isEnabled(this, ModuleId.FULLSCREEN) || tableModeWanted()) {
            FullscreenController.apply(this, true, this::onKeyboardInsetsChanged);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        NotifyService.stopBackgroundHost();
        activityResumed = true;
        settingsLaunchPending = false;
        applySystemBarsAndFullscreen();
        if (lockGuard != null && lockGuard.blocksWithCover()) {
            return;
        }
        NotificationCenter.setAppVisible(true);
        notifyServiceStarted = NotifyService.sync(this);
        if (web != null) {
            DshApp.clearBackgroundSince();
            sessionRouter.setResumed(true);
            sessionRouter.setReconnectEnabled(
                    AppModules.isEnabled(this, ModuleId.AUTO_RECONNECT));
        }
        if (web != null) {
            if (themeNeedsRecreate()) {
                refreshAppliedSettings();
                return;
            }
            web.onResume();
            if (browserPanes != null) {
                browserPanes.onResume();
            }
            if (mainLoadInProgress && !mainLoadFailed) {
                scheduleLoadTimeout();
            }
            syncWebViewNetworkAvailable();
            if (refreshAppliedSettings()) {
                return;
            }
            refreshUpdateBadge();
            UpdateNoticeManager.checkOnOpen(this, updateNoticeCallback);
            externalIntents.applyPendingShare();
            externalIntents.applyPendingShortcut();
            applyPendingReplyFromQueue();
            externalIntents.applyPendingReply();
        }
    }

    private boolean themeNeedsRecreate() {
        int theme = AppConfig.themeMode(this);
        if (theme != appliedTheme) {
            return true;
        }
        return theme == AppConfig.THEME_SYSTEM && ThemeUtil.isDark(this) != appliedDark;
    }

    private boolean refreshAppliedSettings() {
        if (web == null) {
            return false;
        }
        int theme = AppConfig.themeMode(this);
        if (theme != appliedTheme) {
            appliedTheme = theme;
            appliedDark = ThemeUtil.isDark(this);
            DshApp.recreate(this);
            return true;
        }
        boolean dark = ThemeUtil.isDark(this);
        if (theme == AppConfig.THEME_SYSTEM && dark != appliedDark) {
            appliedDark = dark;
            DshApp.recreate(this);
            return true;
        }
        boolean bridgeChanged = reloadServerPreferences();
        boolean activeUrlReset = sessionRouter.resetActiveUrlIfNeeded();
        if (bridgeChanged || (activeUrlReset && pageLoaded)) {
            loadPath("");
        }
        sideBarController.refresh();
        sideBarController.applyTheme();
        updateAccessProfileButtonLabel();
        refreshUpdateBadge();
        views.applyThemeColors();
        if (tableFullscreenActive
                && !AppModules.isEnabled(this, ModuleId.TABLE_FULLSCREEN)) {
            leaveTableFullscreen(true);
        }
        applyTableTouchPolicy();
        applyGestureExclusion();
        keepScreenOn = AppModules.isEnabled(this, ModuleId.KEEP_SCREEN);
        applyKeepScreen();
        SecureScreen.apply(this);
        PageState pageState = pageFeatures.applyLive(pageLoaded,
                keyboardWatcher != null && keyboardWatcher.isOpen());
        muted = pageState.muted;
        pullRefresh = AppModules.isEnabled(this, ModuleId.PULL_REFRESH);
        applyTableTouchPolicy();
        sideBarController.setMuted(muted);
        if (!pageState.nativeDownload && downloadBridge != null) {
            downloadBridge.clearPendingName();
        }
        if (!pageState.inAppBrowser && browserPanes != null) {
            browserPanes.destroyAll();
        }
        boolean fullscreen = AppModules.isEnabled(this, ModuleId.FULLSCREEN);
        if (fullscreen != appliedFullscreen) {
            appliedFullscreen = fullscreen;
            applySystemBarsAndFullscreen();
            sideBarController.setFullscreen(fullscreen);
        }
        sideBarController.setMainBarSuppressed(tableModeWanted());
        sessionRouter.setReconnectEnabled(
                AppModules.isEnabled(this, ModuleId.AUTO_RECONNECT));
        return false;
    }

    void applySettingsNow() {
        refreshAppliedSettings();
    }

    void refreshUpdateBadge() {
        if (sideBarController == null || isFinishing() || isDestroyed()) {
            return;
        }
        sideBarController.setUpdateBadgeVisible(
                UpdateNoticeManager.shouldShowBadge(this));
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
            DshApp.recreate(this);
            return;
        }
        if (sideBarController != null) {
            requestSideBarRelayout();
        }
        applyGestureExclusion();
        reapplyFullscreenIfEnabled();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus && (AppModules.isEnabled(this, ModuleId.FULLSCREEN)
                || tableModeWanted())) {
            FullscreenController.hideSystemBars(this);
        }
    }

    @Override
    protected void onPause() {
        activityResumed = false;
        resetBackExit();
        NotificationCenter.setAppVisible(false);
        if (pageScripts != null && !isChangingConfigurations()
                && !DshApp.isInternalRecreation(this)) {
            pageScripts.rescanNotifyForBackground();
        }
        if (!isChangingConfigurations() && !DshApp.isInternalRecreation(this)) {
            notifyServiceStarted = NotifyService.sync(this);
        }
        if (sideBarController != null) {
            sideBarController.onPause();
        }
        if (sessionRouter != null) {
            sessionRouter.setResumed(false);
            sessionRouter.cancelFailover();
        }
        cancelConnectionTest();
        cancelLoadTimeout();
        if (web != null && NotificationRules.shouldPauseWebViewInBackground(
                false, notifyServiceStarted,
                AppModules.isEnabled(this, ModuleId.NOTIFY_BACKGROUND_SMART),
                NotificationCenter.isSessionActive())) {
            web.onPause();
        }
        if (browserPanes != null) {
            browserPanes.onPause();
        }
        CookieManager.getInstance().flush();
        super.onPause();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (lockGuard != null) {
            lockGuard.onSaveInstanceState(outState);
        }
        if (externalIntents != null) {
            Bundle extState = new Bundle();
            externalIntents.saveState(extState);
            outState.putBundle(STATE_EXT_INTENTS, extState);
        }
        if (pendingSetupAction != null && !pendingSetupAction.isEmpty()) {
            outState.putString(STATE_SETUP_ACTION, pendingSetupAction);
        }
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
        boolean changingConfigurations = isChangingConfigurations()
                || DshApp.isInternalRecreation(this);
        boolean backgroundHostStarted = false;
        if (!changingConfigurations && BackgroundSessionRules.shouldStartHost(
                isFinishing(), changingConfigurations, pageLoaded,
                isSameServerUrl(pageUrl), NotifyService.isRunning())) {
            backgroundHostStarted =
                    NotifyService.startBackgroundHost(this, pageUrl);
        }
        if (!changingConfigurations && !backgroundHostStarted) {
            NotificationCenter.setSessionActive(this, false);
        }
        if (sessionRouter != null) {
            sessionRouter.shutdown();
        }
        mainHandler.removeCallbacks(recoveryRunnable);
        mainHandler.removeCallbacks(loadTimeoutRunnable);
        cancelConnectionTest();
        connectionTestExecutor.shutdownNow();
        if (externalIntents != null) {
            externalIntents.shutdown();
        }
        MainActivityRef.detach(this);
        UpdateNoticeManager.cancelPendingCheck();
        if (!changingConfigurations && !backgroundHostStarted) {
            NotifyService.stop(this);
        }
        if (keyboardWatcher != null) {
            keyboardWatcher.destroy();
            keyboardWatcher = null;
        }
        if (edgeSwipe != null) {
            edgeSwipe.removeCallbacks(relayoutSideBarRunnable);
        }
        if (sideBarController != null) {
            sideBarController.destroy();
        }
        if (notifyBridge != null) {
            notifyBridge.shutdown();
            notifyBridge = null;
        }
        destroyWebView();
        if (nativeDownload != null) {
            nativeDownload.shutdown();
            nativeDownload = null;
        }
        if (webContextMenu != null) {
            webContextMenu.dismissDialog();
        }
        if (pickerDialogs != null) {
            pickerDialogs.dismissAll();
        }
        super.onDestroy();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (externalIntents != null
                && externalIntents.onActivityResult(requestCode, resultCode, data)) {
            return;
        }
        if (lockGuard != null && lockGuard.handleResult(requestCode, resultCode)) {
            if (!isFinishing()) {
                if (web == null) {
                    if (recreateAfterResultIfRendererGone()) {
                        return;
                    }
                    showApp();
                    externalIntents.applyPendingShortcut();
                    externalIntents.applyPendingShare();
                    applyPendingReplyFromQueue();
                } else {
                    consumePendingSetupAction();
                    externalIntents.applyPendingShare();
                    externalIntents.applyPendingShortcut();
                    externalIntents.applyPendingApproval();
                    applyPendingReplyFromQueue();
                }
            }
            return;
        }
        if (requestCode == REQ_SETUP) {
            if (resultCode == RESULT_OK && data != null) {
                String action = data.getStringExtra(EXTRA_SETUP_ACTION);
                if (action != null && !action.isEmpty()) {
                    if (web == null || sessionRouter == null) {
                        pendingSetupAction = action;
                        if (recreateAfterResultIfRendererGone()) {
                            return;
                        }
                        showApp();
                        externalIntents.applyPendingShortcut();
                        externalIntents.applyPendingShare();
                        applyPendingReplyFromQueue();
                    } else {
                        applySetupAction(action);
                    }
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
                    if (recreateAfterResultIfRendererGone()) {
                        return;
                    }
                    showApp();
                    externalIntents.applyPendingShortcut();
                    externalIntents.applyPendingShare();
                    applyPendingReplyFromQueue();
                } else {
                    reloadActiveAccess(true);
                    applyPendingReplyFromQueue();
                }
            } else if (web == null) {
                finish();
            }
            return;
        }
        if (requestCode == REQ_ACCESS_PROFILES) {
            if (resultCode == RESULT_OK && data != null
                    && data.getBooleanExtra(
                            AccessProfileEditorActivity.EXTRA_ACTIVE_CHANGED, false)) {
                if (web == null || sessionRouter == null) {
                    if (recreateAfterResultIfRendererGone()) {
                        return;
                    }
                    showApp();
                    externalIntents.applyPendingShortcut();
                    externalIntents.applyPendingShare();
                    applyPendingReplyFromQueue();
                } else {
                    reloadActiveAccess(true);
                }
            }
            return;
        }
        super.onActivityResult(requestCode, resultCode, data);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        captureSetupAction(intent);
        externalIntents.captureIntent(intent);
        setIntent(new Intent(Intent.ACTION_MAIN));
        if (!AppConfig.isConfigured(this)) {
            startActivityForResult(new Intent(this, CredentialsActivity.class), REQ_CREDENTIALS);
            return;
        }
        if (lockGuard != null && lockGuard.blocksWithCover()) {
            return;
        }
        consumePendingSetupAction();
        externalIntents.applyPendingShare();
        externalIntents.applyPendingShortcut();
        applyPendingReplyFromQueue();
    }

    private void handleBack() {
        BackNavigationRules.Action action = BackNavigationRules.decide(
                tableFullscreenActive,
                AppModules.isEnabled(this, ModuleId.BACK_CLOSES_PANELS),
                leftPanelOpen,
                rightPanelOpen,
                sidebarChatOpen,
                pageBackAvailable,
                browserPanes != null && browserPanes.canGoBack(),
                web != null && web.canGoBack(),
                settingsOpen,
                pluginPageOpen,
                previousSessionAvailable);
        if (action != BackNavigationRules.Action.FINISH
                && action != BackNavigationRules.Action.RETURN_TO_SESSION) {
            resetBackExit();
        }
        switch (action) {
            case CLOSE_TABLE_FULLSCREEN:
                leaveTableFullscreen(true);
                return;
            case CLOSE_LEFT_PANEL:
                closeDshPanelForBack(EdgeSwipeRules.Side.LEFT);
                return;
            case CLOSE_RIGHT_PANEL:
                closeDshPanelForBack(EdgeSwipeRules.Side.RIGHT);
                return;
            case RETURN_TO_SESSION:
                returnToSession();
                return;
            case PAGE_BACK:
                if (pageScripts != null) {
                    pageScripts.clickPageBack();
                }
                return;
            case BROWSER_BACK:
                if (browserPanes != null) {
                    browserPanes.goBack();
                }
                return;
            case WEB_BACK:
                if (web != null) {
                    web.goBack();
                }
                return;
            default:
                handleExitBack();
        }
    }

    private void handleExitBack() {
        long now = SystemClock.elapsedRealtime();
        BackExitRules.Decision decision = BackExitRules.decide(
                AppModules.isEnabled(this, ModuleId.CONFIRM_EXIT),
                lastExitBackAt,
                now);
        if (decision == BackExitRules.Decision.EXIT) {
            lastExitBackAt = 0L;
            finish();
        } else {
            lastExitBackAt = now;
            toast(getString(R.string.toast_exit_confirm));
        }
    }

    private void returnToSession() {
        if (isFinishing() || isDestroyed() || web == null || pageScripts == null
                || isRendererGone()) {
            handleExitBack();
            return;
        }
        if (returnToSessionPending) {
            return;
        }
        returnToSessionPending = true;
        final int generation = ++returnToSessionGeneration;
        mainHandler.postDelayed(() -> {
            if (generation == returnToSessionGeneration) {
                returnToSessionGeneration++;
                returnToSessionPending = false;
            }
        }, 3000L);
        pageScripts.returnToSession(value -> {
            if (generation != returnToSessionGeneration) {
                return;
            }
            returnToSessionGeneration++;
            returnToSessionPending = false;
            if (isFinishing() || isDestroyed()) {
                return;
            }
            if ("\"true\"".equals(value)) {
                resetBackExit();
                return;
            }
            if (isCurrentPageConfigured()) {
                handleExitBack();
            }
        });
    }

    private void resetBackExit() {
        lastExitBackAt = 0L;
    }

    private void openSettings() {
        if (settingsLaunchPending) {
            return;
        }
        settingsLaunchPending = true;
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
        resetTouchBlockers();
        pageScripts.closePanel(side);
    }

    private boolean canDrivePluginSwipe() {
        return web != null && pageScripts != null && !isFinishing() && !isDestroyed()
                && !isRendererGone() && isCurrentPageConfigured()
                && AppModules.isEnabled(this, ModuleId.PLUGIN_SWIPE)
                && !settingsOpen && !leftPanelOpen && !rightPanelOpen
                && pluginPageOpen && previousSessionAvailable
                && pluginSwipeAvailable;
    }

    private void dragPluginPageBySwipe(float progress) {
        if (!canDrivePluginSwipe() || progress <= 0f) {
            return;
        }
        pageScripts.dragPluginPage(progress);
    }

    private void endPluginPageDragBySwipe(boolean commit) {
        if (web == null || pageScripts == null || isFinishing() || isDestroyed()
                || isRendererGone() || !isCurrentPageConfigured()) {
            return;
        }
        boolean allowed = commit && canDrivePluginSwipe();
        resetTouchBlockers();
        pageScripts.endPluginPageDrag(allowed);
    }

    private void toggleDshPanel(boolean leftSide) {
        if (web == null || pageScripts == null || isRendererGone()) {
            return;
        }
        EdgeSwipeRules.Side side = leftSide
                ? EdgeSwipeRules.Side.LEFT : EdgeSwipeRules.Side.RIGHT;
        boolean open = leftSide ? leftPanelOpen : rightPanelOpen;
        if (open) {
            closeDshPanelForBack(side);
        } else {
            pageScripts.openPanel(side);
        }
    }

    private void closeDshPanelForBack(EdgeSwipeRules.Side side) {
        if (web == null || side == null) {
            return;
        }
        resetTouchBlockers();
        pageScripts.closePanel(side);
    }

    void notifyPost(String kind, String id, String title, String body, String chat) {
        if (!isCurrentPageConfigured()) {
            return;
        }
        NotificationCenter.notify(this, kind, id, title, body, chat);
    }

    void notifyPanelState(boolean leftOpen, boolean rightOpen) {
        if (!isCurrentPageConfigured()) {
            return;
        }
        if (leftPanelOpen != leftOpen || rightPanelOpen != rightOpen) {
            resetBackExit();
        }
        leftPanelOpen = leftOpen;
        rightPanelOpen = rightOpen;
        if (!rightOpen) {
            sidebarChatOpen = false;
        }
        if (sideBarController != null) {
            sideBarController.setPanelStates(leftOpen, rightOpen);
        }
        if (edgeSwipe != null) {
            edgeSwipe.setOpenPanels(leftOpen, rightOpen);
            if (!leftOpen && !rightOpen) {
                resetTouchBlockers();
            }
        }
    }

    void notifyPageBackAvailable(boolean available) {
        boolean next = isCurrentPageConfigured() && available;
        if (pageBackAvailable != next) {
            resetBackExit();
        }
        pageBackAvailable = next;
    }

    void notifySidebarChatOpen(boolean open) {
        boolean next = isCurrentPageConfigured() && open;
        if (sidebarChatOpen != next) {
            resetBackExit();
        }
        sidebarChatOpen = next;
    }

    void notifyPluginBackState(boolean nextSettingsOpen, boolean nextPluginPageOpen,
                                boolean nextPreviousSessionAvailable,
                                boolean nextSwipeAvailable) {
        boolean configured = isCurrentPageConfigured();
        boolean nextSettings = configured && nextSettingsOpen;
        boolean nextPluginPage = configured && nextPluginPageOpen;
        boolean nextPrevious = configured && nextPreviousSessionAvailable;
        boolean nextSwipe = configured && nextSwipeAvailable && nextPluginPage
                && nextPrevious && !nextSettings;
        if (settingsOpen != nextSettings || pluginPageOpen != nextPluginPage
                || previousSessionAvailable != nextPrevious) {
            resetBackExit();
        }
        settingsOpen = nextSettings;
        pluginPageOpen = nextPluginPage;
        previousSessionAvailable = nextPrevious;
        pluginSwipeAvailable = nextSwipe;
        if (edgeSwipe != null) {
            edgeSwipe.setPluginPageDismissible(nextSwipe);
        }
        applyGestureExclusion();
    }

    public void onPageStarted(String url) {
        if (url != null && (url.startsWith("chrome-error://")
                || url.startsWith("about:"))) {
            return;
        }
        if (tableFullscreenActive) {
            leaveTableFullscreen(false);
        }
        if (externalIntents != null) {
            externalIntents.onPageStarted();
        }
        clearSessionActive();
        if (downloadBridge != null) {
            downloadBridge.clearPendingName();
        }
        pageBackAvailable = false;
        sidebarChatOpen = false;
        leftPanelOpen = false;
        rightPanelOpen = false;
        settingsOpen = false;
        pluginPageOpen = false;
        previousSessionAvailable = false;
        pluginSwipeAvailable = false;
        returnToSessionPending = false;
        returnToSessionGeneration++;
        resetBackExit();
        resetTouchBlockers();
        if (browserPanes != null) {
            browserPanes.destroyAll();
        }
        if (sideBarController != null) {
            sideBarController.setPanelStates(false, false);
        }
        if (edgeSwipe != null) {
            edgeSwipe.setOpenPanels(false, false);
            edgeSwipe.setPluginPageDismissible(false);
        }
        applyGestureExclusion();
        // Erro HTTP pode chegar antes deste evento: nesse caso o painel já
        // está visível e a carga marcada como falha, e preparar de novo
        // apagaria o erro e revelaria o corpo da resposta.
        if (!mainLoadInProgress && !mainLoadFailed
                && !views.isErrorVisible() && isSameServerUrl(url)) {
            prepareMainFrameLoad();
        }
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
        views.hideProgress();
        if (swipe != null) {
            swipe.setRefreshing(false);
        }
        if (url != null && (url.startsWith("chrome-error://")
                || url.startsWith("about:"))) {
            return;
        }
        if (rendererGone || mainLoadFailed || views.isErrorVisible()) {
            return;
        }
        revealWebContent();
        probeRetryGate.arm();
        pageUrl = url;
        pageLoaded = true;
        if (clearHistoryAfterLoad && web != null) {
            clearHistoryAfterLoad = false;
            web.clearHistory();
        }
        if (webClient != null) {
            webClient.resetAuthFailures();
        }
        sessionRouter.resetReconnectAttempt();
        PageState pageState = pageFeatures.applyAfterLoad(
                keyboardWatcher != null && keyboardWatcher.isOpen());
        muted = pageState.muted;
        if (sideBarController != null) {
            sideBarController.setMuted(muted);
        }
        migrateLegacyPrompts();
        externalIntents.applyPendingShare();
        externalIntents.applyPendingShortcut();
        externalIntents.applyPendingApproval();
        applyPendingReplyFromQueue();
        externalIntents.applyPendingReply();
    }

    private void migrateLegacyPrompts() {
        if (!isCurrentPageConfigured() || pageScripts == null) {
            return;
        }
        List<LegacyPromptMigration.Entry> prompts = LegacyPromptMigration.pending(this);
        if (!prompts.isEmpty()) {
            pageScripts.migrateLegacyPrompts(prompts);
        }
    }

    Uri baseUri() {
        return sessionRouter == null ? null : sessionRouter.baseUri();
    }

    public String activeBaseUrl() {
        return sessionRouter == null ? null : sessionRouter.baseUrl();
    }

    public String authNavigationUrl() {
        return pageUrl;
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

    private void clearPageState() {
        if (tableFullscreenActive) {
            leaveTableFullscreen(false);
        }
        pageBackAvailable = false;
        sidebarChatOpen = false;
        leftPanelOpen = false;
        rightPanelOpen = false;
        settingsOpen = false;
        pluginPageOpen = false;
        previousSessionAvailable = false;
        pluginSwipeAvailable = false;
        returnToSessionPending = false;
        returnToSessionGeneration++;
        clearHistoryAfterLoad = false;
        resetBackExit();
        pageUrl = null;
        pageLoaded = false;
        if (sideBarController != null) {
            sideBarController.setPanelStates(false, false);
        }
        if (edgeSwipe != null) {
            edgeSwipe.setOpenPanels(false, false);
            edgeSwipe.setPluginPageDismissible(false);
        }
        applyGestureExclusion();
    }

    public void showAuthError() {
        clearSessionActive();
        clearPageState();
        WebErrorRules.Kind kind = AppConfig.hasPasswordError(this)
                ? WebErrorRules.Kind.PASSWORD_UNREADABLE
                : WebErrorRules.Kind.AUTH;
        showMainFrameError(kind, 0, 0);
        if (externalIntents != null) {
            externalIntents.onMainFrameError();
        }
    }

    public void onSslError(String url) {
        clearSessionActive();
        clearPageState();
        if (sessionRouter != null) {
            sessionRouter.cancelReconnect();
            sessionRouter.cancelFailover();
        }
        showMainFrameError(WebErrorRules.Kind.SSL, 0, 0);
        if (externalIntents != null) {
            externalIntents.onMainFrameError();
        }
    }

    public void onWebError(boolean mainFrame, int errorCode) {
        if (mainFrame && swipe != null) {
            swipe.setRefreshing(false);
        }
        if (mainFrame) {
            clearSessionActive();
            clearPageState();
            WebErrorRules.Kind kind = WebErrorRules.classifyNetwork(errorCode,
                    ConnectivityInspector.read(this),
                    UrlRules.looksLikeTailscaleAddress(activeAddressForError()));
            showMainFrameError(kind, 0, errorCode);
            if (!startFailover()) {
                sessionRouter.scheduleReconnect();
            }
            if (externalIntents != null) {
                externalIntents.onMainFrameError();
            }
        }
    }

    public void onWebHttpError(boolean mainFrame, int statusCode,
                               boolean hasAuthChallenge) {
        if (mainFrame && swipe != null) {
            swipe.setRefreshing(false);
        }
        if (WebErrorRules.shouldShowHttpErrorPanel(mainFrame, statusCode, hasAuthChallenge)) {
            clearSessionActive();
            clearPageState();
            showMainFrameError(WebErrorRules.classifyHttp(statusCode), statusCode, 0);
            if (!startFailover()) {
                sessionRouter.scheduleReconnect();
            }
            if (externalIntents != null) {
                externalIntents.onMainFrameError();
            }
        }
    }

    public void openExternal(Uri uri) {
        if (uri == null || !ExternalLinkRules.isAllowedScheme(uri.getScheme())) {
            toast(getString(R.string.toast_link));
            return;
        }
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, uri));
        } catch (Exception e) {
            toast(getString(R.string.toast_link));
        }
    }

    public boolean hasPasswordError() {
        return AppConfig.hasPasswordError(this);
    }

    /**
     * Remove e destrói o WebView, anulando as referências que apontavam para
     * ele. Usado no fim da tela e quando o renderer morre: devolver true em
     * onRenderProcessGone obriga destruir o WebView, e o objeto morto não
     * pode continuar recebendo chamadas.
     */
    private void destroyWebView() {
        if (browserPanes != null) {
            browserPanes.destroyAll();
        }
        if (web == null) {
            return;
        }
        if (bridgeRegistered
                && WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) {
            try {
                WebViewCompat.removeWebMessageListener(web, "DSHNotify");
            } catch (RuntimeException ignored) {
                // A página pode já ter sido destruída.
            }
        }
        bridgeRegistered = false;
        web.stopLoading();
        web.setWebChromeClient(null);
        web.setWebViewClient(null);
        web.setDownloadListener(null);
        if (web.getParent() instanceof ViewGroup) {
            ((ViewGroup) web.getParent()).removeView(web);
        }
        web.destroy();
        web = null;
        pageScripts = null;
    }

    public void onRendererGone() {
        clearSessionActive();
        clearPageState();
        rendererGone = true;
        destroyWebView();
        showMainFrameError(WebErrorRules.Kind.INTERFACE, 0, 0);
        if (externalIntents != null) {
            externalIntents.onMainFrameError();
        }
        if (AppModules.isEnabled(this, ModuleId.WEBVIEW_RECOVERY)
                && DshApp.allowRendererRecovery()) {
            sessionRouter.cancelReconnect();
            mainHandler.removeCallbacks(recoveryRunnable);
            mainHandler.postDelayed(recoveryRunnable, 350L);
        }
    }

    public void onProgress(int newProgress) {
        if (views == null || views.isErrorVisible()) {
            return;
        }
        views.setProgress(newProgress);
    }

    public boolean onFileChooser(ValueCallback<Uri[]> callback,
                          WebChromeClient.FileChooserParams params) {
        return externalIntents != null
                && externalIntents.openFileChooser(callback, params);
    }
}
