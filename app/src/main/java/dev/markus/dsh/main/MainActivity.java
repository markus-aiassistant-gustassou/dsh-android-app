package dev.markus.dsh.main;

import dev.markus.dsh.R;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.res.Configuration;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.SystemClock;
import android.util.Log;
import android.view.HapticFeedbackConstants;
import android.view.ViewGroup;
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
import androidx.webkit.WebViewCompat;
import androidx.webkit.WebViewFeature;
import java.util.List;
import java.util.Set;
import dev.markus.dsh.DshApp;
import dev.markus.dsh.config.AppConfig;
import dev.markus.dsh.config.AppModules;
import dev.markus.dsh.config.ModuleId;
import dev.markus.dsh.connection.ConnectivityInspector;
import dev.markus.dsh.connection.ConnectivityRules;
import dev.markus.dsh.connection.ServerAddresses;
import dev.markus.dsh.connection.UserAgent;
import dev.markus.dsh.credentials.CredentialsActivity;
import dev.markus.dsh.downloads.DownloadRules;
import dev.markus.dsh.downloads.NativeDownload;
import dev.markus.dsh.lock.AppLockGuard;
import dev.markus.dsh.lock.SecureScreen;
import dev.markus.dsh.notifications.NotificationCenter;
import dev.markus.dsh.notifications.NotifyService;
import dev.markus.dsh.prompts.LegacyPromptMigration;
import dev.markus.dsh.settings.SetupActivity;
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
import dev.markus.dsh.web.ContextMenuRules;
import dev.markus.dsh.web.PageFeatures;
import dev.markus.dsh.web.PageScripts;
import dev.markus.dsh.web.PageState;

/**
 * Tela principal: mostra a interface do DSH dentro de um WebView e resolve o
 * Basic Auth do proxy sem incomodar o usuário a cada abertura.
 */
public class MainActivity extends Activity {

    public static final String EXTRA_SETUP_ACTION = "action";
    private static final String STATE_BASE_URL = "state.baseUrl";
    private static final String STATE_PAGE_URL = "state.pageUrl";
    private static final String STATE_SETUP_ACTION = "state.setupAction";
    private static final String TAILSCALE_PACKAGE = "com.tailscale.ipn";
    private static final int REQ_SETUP = 1002;
    private static final int REQ_CREDENTIALS = 1003;

    private WebView web;
    private PageScripts pageScripts;
    private PageFeatures pageFeatures;
    private volatile EdgeSwipeLayout edgeSwipe;
    private SwipeRefreshLayout swipe;
    private MainViews views;
    private SideBarController sideBarController;
    private volatile ServerSessionRouter sessionRouter;
    private ExternalIntentsCoordinator externalIntents;
    private DshNotifyBridge notifyBridge;
    private Set<String> registeredBridgeOrigins;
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
    private volatile String pageUrl;
    private String restoredBaseUrl;
    private String restoredPageUrl;
    private boolean pageLoaded;
    private boolean leftPanelOpen;
    private boolean rightPanelOpen;
    private boolean sidebarChatOpen;
    private boolean pageBackAvailable;
    private long lastExitBackAt;
    private KeyboardWatcher keyboardWatcher;
    private volatile NativeDownload nativeDownload;
    private final Object downloadNameLock = new Object();
    private String pendingDownloadName;
    private long pendingDownloadNameAt;
    private String pendingSetupAction;
    private AlertDialog webContextMenuDialog;
    private AlertDialog serverSelectorDialog;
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
        externalIntents = createExternalIntents();
        lockGuard = new AppLockGuard(this);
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
            reloadServerPreferences();
            sessionRouter.resetToPrimary();
            loadPath("");
        }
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
                retryNow();
            }

            @Override
            public void onFailoverUnauthorized() {
                showAuthError();
            }

            @Override
            public void onFailoverAllFailed() {
                showError(getString(R.string.failover_all_failed),
                        ConnectivityRules.shouldOfferTailscale(
                                ConnectivityInspector.read(MainActivity.this)));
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
            public void openServerSelector() {
                MainActivity.this.showServerSelector();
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
        hideError();
        views.showLoading();
        resetTouchBlockers();
        web.loadUrl(target);
    }

    private void applyInitialSettings() {
        muted = AppModules.isEnabled(this, ModuleId.MUTE_START);
        sideBarController.setMuted(muted);
        appliedTheme = AppConfig.themeMode(this);
        appliedDark = ThemeUtil.isDark(this);
        views.applyThemeColors();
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
        web.setOnLongClickListener(v -> {
            WebView.HitTestResult result = web.getHitTestResult();
            if (result == null) {
                return false;
            }
            ContextMenuRules.Target target;
            int type = result.getType();
            if (type == WebView.HitTestResult.SRC_ANCHOR_TYPE) {
                target = ContextMenuRules.Target.LINK;
            } else if (type == WebView.HitTestResult.IMAGE_TYPE) {
                target = ContextMenuRules.Target.IMAGE;
            } else if (type == WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE) {
                requestImageLinkMenu(result);
                return true;
            } else {
                return false;
            }
            String url = result.getExtra();
            if (url == null || url.trim().isEmpty()) {
                return false;
            }
            if (target == ContextMenuRules.Target.LINK) {
                showWebContextMenu(target, url, null);
            } else {
                showWebContextMenu(target, null, url);
            }
            return true;
        });
    }

    private void requestImageLinkMenu(WebView.HitTestResult result) {
        final String fallbackImage = result.getExtra();
        Handler handler = new Handler(Looper.getMainLooper(), message -> {
            if (isFinishing() || isDestroyed()) {
                return true;
            }
            Bundle data = message.getData();
            String link = data.getString("url");
            String image = data.getString("src");
            if (image == null || image.trim().isEmpty()) {
                image = fallbackImage;
            }
            if ((link == null || link.trim().isEmpty())
                    && (image == null || image.trim().isEmpty())) {
                return true;
            }
            showWebContextMenu(ContextMenuRules.Target.IMAGE_LINK, link, image);
            return true;
        });
        if (web == null) {
            showWebContextMenu(ContextMenuRules.Target.IMAGE_LINK, null, fallbackImage);
            return;
        }
        Message message = Message.obtain(handler);
        web.requestFocusNodeHref(message);
    }

    private void showWebContextMenu(ContextMenuRules.Target target, final String linkUrl,
                                   final String imageUrl) {
        final List<ContextMenuRules.Action> actions = ContextMenuRules.actionsFor(target);
        if (actions.isEmpty()) {
            return;
        }
        String[] labels = new String[actions.size()];
        for (int index = 0; index < actions.size(); index++) {
            ContextMenuRules.Action action = actions.get(index);
            int labelRes;
            if (action == ContextMenuRules.Action.COPY_LINK) {
                labelRes = R.string.context_menu_copy_link;
            } else if (action == ContextMenuRules.Action.OPEN_BROWSER) {
                labelRes = R.string.context_menu_open_browser;
            } else {
                labelRes = R.string.context_menu_download_image;
            }
            labels[index] = getString(labelRes);
        }
        if (webContextMenuDialog != null) {
            webContextMenuDialog.dismiss();
        }
        webContextMenuDialog = new AlertDialog.Builder(this)
                .setOnDismissListener(dialog -> {
                    if (webContextMenuDialog == dialog) {
                        webContextMenuDialog = null;
                    }
                })
                .setItems(labels, (dialog, which) ->
                        runContextMenuAction(actions.get(which),
                                ContextMenuRules.urlFor(actions.get(which), target,
                                        linkUrl, imageUrl)))
                .show();
    }

    private void runContextMenuAction(ContextMenuRules.Action action, String url) {
        if (action == ContextMenuRules.Action.COPY_LINK) {
            ClipboardManager clipboard = (ClipboardManager) getSystemService(
                    Context.CLIPBOARD_SERVICE);
            if (clipboard != null) {
                clipboard.setPrimaryClip(ClipData.newPlainText("DSH", url));
                toast(getString(R.string.toast_link_copied));
            }
        } else if (action == ContextMenuRules.Action.OPEN_BROWSER) {
            openExternal(Uri.parse(url));
        } else if (action == ContextMenuRules.Action.DOWNLOAD_IMAGE) {
            if (!AppModules.isEnabled(this, ModuleId.NATIVE_DOWNLOAD)
                    || nativeDownload == null) {
                toast(getString(R.string.download_failed));
                return;
            }
            DownloadRules.Scheme scheme = DownloadRules.schemeOf(url);
            if (scheme == DownloadRules.Scheme.HTTP) {
                Uri uri = Uri.parse(url);
                nativeDownload.startHttp(url, UserAgent.defaultUserAgent(this),
                        null, null, null, username(), password(), isSameServer(uri));
            } else if (scheme == DownloadRules.Scheme.BLOB) {
                if (pageScripts == null) {
                    toast(getString(R.string.download_failed));
                    return;
                }
                pageScripts.startBlobDownload(url, DownloadRules.suggestBlobName(url));
            } else if (scheme == DownloadRules.Scheme.DATA) {
                if (pageScripts == null) {
                    toast(getString(R.string.download_failed));
                    return;
                }
                pageScripts.startBlobDownload(url,
                        DownloadRules.suggestName(url, null, null));
            } else {
                toast(getString(R.string.download_failed));
            }
        }
    }

    private void installNotifyBridge() {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) {
            Log.w("DSH", "WebMessageListener indisponível; ponte DSHNotify não será exposta");
            return;
        }
        notifyBridge = new DshNotifyBridge(this, new MainNotifyListener(this),
                this::isSameServer);
        registerNotifyBridge();
    }

    private boolean registerNotifyBridge() {
        if (web == null || notifyBridge == null
                || !WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) {
            return false;
        }
        Set<String> origins = ServerAddresses.originRules(
                AppConfig.url(this), AppConfig.alternativeUrls(this));
        if (!NotifyBridgeRules.needsRegistration(
                registeredBridgeOrigins, origins)) {
            return false;
        }
        boolean hadRegistration =
                NotifyBridgeRules.needsRemoval(registeredBridgeOrigins);
        try {
            if (hadRegistration) {
                WebViewCompat.removeWebMessageListener(web, "DSHNotify");
                registeredBridgeOrigins = null;
            }
            if (origins.isEmpty()) {
                Log.w("DSH", "ponte DSHNotify sem origem válida para registrar");
                return hadRegistration;
            }
            WebViewCompat.addWebMessageListener(web, "DSHNotify", origins, notifyBridge);
            registeredBridgeOrigins = origins;
            return hadRegistration;
        } catch (RuntimeException error) {
            registeredBridgeOrigins = null;
            Log.w("DSH", "ponte DSHNotify não registrada: " + error.getMessage());
            return hadRegistration;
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
        NotificationCenter.setSessionActive(active);
        notifyServiceStarted = NotifyService.sync(this);
    }

    private void clearSessionActive() {
        if (!NotificationCenter.isSessionActive()) {
            return;
        }
        NotificationCenter.setSessionActive(false);
        notifyServiceStarted = NotifyService.sync(this);
    }

    void onNotifyServiceStopped() {
        notifyServiceStarted = false;
        if (!activityResumed && web != null) {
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
        if (!isCurrentPageConfigured()
                || !AppModules.isEnabled(this, ModuleId.NATIVE_DOWNLOAD)) {
            toast(getString(R.string.download_failed));
            return false;
        }
        if (!DownloadRules.isAllowedBlobSize(size)) {
            toast(getString(R.string.download_too_large));
            return false;
        }
        boolean started = nativeDownload != null
                && nativeDownload.startBlob(token, name, mime, size);
        if (!started) {
            toast(getString(R.string.download_failed));
        }
        return started;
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

    void bridgeDownloadFailed(String token, String reason) {
        if (isCurrentPageConfigured() && nativeDownload != null) {
            if ("too_large".equals(reason)) {
                nativeDownload.cancelBlob(token);
                toast(getString(R.string.download_too_large));
            } else {
                nativeDownload.failedBlob(token);
            }
        }
    }

    void bridgeDownloadName(String name) {
        if (!isCurrentPageConfigured()
                || !AppModules.isEnabled(this, ModuleId.NATIVE_DOWNLOAD)) {
            return;
        }
        synchronized (downloadNameLock) {
            pendingDownloadName = name;
            pendingDownloadNameAt = SystemClock.elapsedRealtime();
        }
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
                                : DownloadRules.suggestNameForFile(
                                        hinted, contentDisposition, mimeType);
                        pageScripts.startBlobDownload(url, name);
                        return;
                    }
                }
                try {
                    Uri uri = Uri.parse(url);
                    if (ExternalLinkRules.isAllowedScheme(uri.getScheme())) {
                        startActivity(new Intent(Intent.ACTION_VIEW, uri));
                    } else {
                        toast(getString(R.string.toast_download));
                    }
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

    private void loadPath(String path) {
        sessionRouter.cancelFailover();
        hideError();
        views.showLoading();
        resetTouchBlockers();
        pageUrl = null;
        pageLoaded = false;
        web.loadUrl(path.isEmpty() ? sessionRouter.baseUrl() : sessionRouter.baseUrl() + path);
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
        hideError();
        if (rendererGone) {
            rendererGone = false;
            DshApp.recreate(this);
            return;
        }
        loadPath("");
    }

    private void startFailover() {
        if (sessionRouter != null && sessionRouter.startFailover()) {
            toast(getString(R.string.failover_testing));
        }
    }

    private void showServerSelector() {
        if (sessionRouter == null) {
            return;
        }
        final List<String> servers = sessionRouter.configuredServers();
        if (servers.isEmpty()) {
            return;
        }
        String active = sessionRouter.baseUrl();
        int checked = -1;
        for (int index = 0; index < servers.size(); index++) {
            if (servers.get(index).equals(active)) {
                checked = index;
                break;
            }
        }
        if (serverSelectorDialog != null) {
            serverSelectorDialog.dismiss();
        }
        serverSelectorDialog = new AlertDialog.Builder(this)
                .setOnDismissListener(dialog -> {
                    if (serverSelectorDialog == dialog) {
                        serverSelectorDialog = null;
                    }
                })
                .setTitle(R.string.server_selector_title)
                .setSingleChoiceItems(servers.toArray(new String[0]), checked,
                        (dialog, which) -> {
                            dialog.dismiss();
                            selectManualServer(servers.get(which));
                        })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void selectManualServer(String url) {
        if (sessionRouter == null || !sessionRouter.selectServer(url)) {
            return;
        }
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
        FullscreenController.apply(this, AppModules.isEnabled(this, ModuleId.FULLSCREEN),
                this::onKeyboardInsetsChanged);
    }

    private void onKeyboardInsetsChanged(boolean open) {
        if (keyboardWatcher == null || !keyboardWatcher.setKeyboardOpen(open)) {
            return;
        }
        if (pageScripts != null) {
            pageScripts.setKeyboardOpen(open);
        }
        if (open && AppModules.isEnabled(this, ModuleId.FULLSCREEN)) {
            FullscreenController.hideSystemBars(this);
        }
    }

    private void applyGestureExclusion() {
        if (edgeSwipe == null) {
            return;
        }
        boolean panelSwipe = AppModules.isEnabled(this, ModuleId.PANEL_SWIPE);
        boolean sidebar = AppModules.isEnabled(this, ModuleId.SIDEBAR);
        boolean left = false;
        boolean right = false;
        if (panelSwipe) {
            left = true;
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
        if (AppModules.isEnabled(this, ModuleId.FULLSCREEN)) {
            FullscreenController.apply(this, true, this::onKeyboardInsetsChanged);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        activityResumed = true;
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
            if (refreshAppliedSettings()) {
                return;
            }
            refreshUpdateBadge();
            UpdateNoticeManager.checkOnOpen(this, updateNoticeCallback);
            externalIntents.applyPendingShare();
            externalIntents.applyPendingShortcut();
            applyPendingReplyFromQueue();
            externalIntents.applyPendingReply();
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
        refreshUpdateBadge();
        views.applyThemeColors();
        if (edgeSwipe != null) {
            edgeSwipe.setSwipeEnabled(
                    AppModules.isEnabled(this, ModuleId.PANEL_SWIPE));
        }
        applyGestureExclusion();
        keepScreenOn = AppModules.isEnabled(this, ModuleId.KEEP_SCREEN);
        applyKeepScreen();
        SecureScreen.apply(this);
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
                pendingDownloadNameAt = 0L;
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
        if (hasFocus && AppModules.isEnabled(this, ModuleId.FULLSCREEN)) {
            FullscreenController.hideSystemBars(this);
        }
    }

    @Override
    protected void onPause() {
        activityResumed = false;
        resetBackExit();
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
        UpdateNoticeManager.cancelPendingCheck();
        if (!changingConfigurations) {
            NotifyService.stop(this);
        }
        if (keyboardWatcher != null) {
            keyboardWatcher.destroy();
            keyboardWatcher = null;
        }
        if (edgeSwipe != null) {
            edgeSwipe.removeCallbacks(relayoutSideBarRunnable);
        }
        if (notifyBridge != null) {
            notifyBridge.shutdown();
            notifyBridge = null;
        }
        if (web != null) {
            if (registeredBridgeOrigins != null
                    && WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) {
                try {
                    WebViewCompat.removeWebMessageListener(web, "DSHNotify");
                } catch (RuntimeException ignored) {
                    // A página pode já ter sido destruída.
                }
            }
            registeredBridgeOrigins = null;
            web.stopLoading();
            web.setWebChromeClient(null);
            web.setWebViewClient(null);
            web.setDownloadListener(null);
            if (web.getParent() instanceof ViewGroup) {
                ((ViewGroup) web.getParent()).removeView(web);
            }
            web.destroy();
            web = null;
        }
        if (nativeDownload != null) {
            nativeDownload.shutdown();
            nativeDownload = null;
        }
        if (webContextMenuDialog != null) {
            if (webContextMenuDialog.isShowing()) {
                webContextMenuDialog.dismiss();
            }
            webContextMenuDialog = null;
        }
        if (serverSelectorDialog != null) {
            if (serverSelectorDialog.isShowing()) {
                serverSelectorDialog.dismiss();
            }
            serverSelectorDialog = null;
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
                    showApp();
                    externalIntents.applyPendingShortcut();
                    externalIntents.applyPendingShare();
                    applyPendingReplyFromQueue();
                } else {
                    reloadServerPreferences();
                    sessionRouter.resetToPrimary();
                    loadPath("");
                    applyPendingReplyFromQueue();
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
                AppModules.isEnabled(this, ModuleId.BACK_CLOSES_PANELS),
                leftPanelOpen,
                rightPanelOpen,
                sidebarChatOpen,
                pageBackAvailable,
                web != null && web.canGoBack());
        if (action != BackNavigationRules.Action.FINISH) {
            resetBackExit();
        }
        switch (action) {
            case CLOSE_LEFT_PANEL:
                closeDshPanelForBack(EdgeSwipeRules.Side.LEFT);
                return;
            case CLOSE_RIGHT_PANEL:
                closeDshPanelForBack(EdgeSwipeRules.Side.RIGHT);
                return;
            case PAGE_BACK:
                if (pageScripts != null) {
                    pageScripts.clickPageBack();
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

    private void resetBackExit() {
        lastExitBackAt = 0L;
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
        resetTouchBlockers();
        pageScripts.closePanel(side);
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

    public void onPageStarted(String url) {
        clearSessionActive();
        synchronized (downloadNameLock) {
            pendingDownloadName = null;
            pendingDownloadNameAt = 0L;
        }
        pageBackAvailable = false;
        sidebarChatOpen = false;
        resetBackExit();
        resetTouchBlockers();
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
        if (rendererGone || views.isErrorVisible()) {
            return;
        }
        pageUrl = url;
        pageLoaded = true;
        if (webClient != null) {
            webClient.resetAuthFailures();
        }
        sessionRouter.resetReconnectAttempt();
        PageState pageState = pageFeatures.applyAfterLoad(
                keyboardWatcher != null && keyboardWatcher.isOpen());
        muted = pageState.muted;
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

    private String takePendingDownloadName() {
        synchronized (downloadNameLock) {
            String name = pendingDownloadName;
            long savedAt = pendingDownloadNameAt;
            pendingDownloadName = null;
            pendingDownloadNameAt = 0L;
            return DownloadRules.isPendingNameFresh(
                    savedAt, SystemClock.elapsedRealtime()) ? name : null;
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
        clearSessionActive();
        String message = AppConfig.hasPasswordError(this)
                ? getString(R.string.error_pass_unreadable)
                : getString(R.string.error_auth);
        showError(message, false);
        if (externalIntents != null) {
            externalIntents.onMainFrameError();
        }
    }

    public void onWebError(boolean mainFrame) {
        if (swipe != null) {
            swipe.setRefreshing(false);
        }
        if (mainFrame) {
            clearSessionActive();
            pageBackAvailable = false;
            sidebarChatOpen = false;
            resetBackExit();
            pageUrl = null;
            pageLoaded = false;
            views.showOfflineError(ConnectivityInspector.read(this));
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
            clearSessionActive();
            pageBackAvailable = false;
            sidebarChatOpen = false;
            resetBackExit();
            pageUrl = null;
            pageLoaded = false;
            showError(getString(R.string.error_server), false);
            sessionRouter.scheduleReconnect();
            startFailover();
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

    public void onRendererGone() {
        clearSessionActive();
        pageBackAvailable = false;
        sidebarChatOpen = false;
        resetBackExit();
        pageUrl = null;
        pageLoaded = false;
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
