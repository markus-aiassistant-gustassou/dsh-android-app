package dev.markus.dsh;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.KeyguardManager;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.content.pm.ApplicationInfo;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.SystemClock;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewTreeObserver;
import android.view.WindowManager;
import android.view.animation.AccelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.webkit.ConsoleMessage;
import android.webkit.CookieManager;
import android.webkit.DownloadListener;
import android.webkit.HttpAuthHandler;
import android.webkit.JavascriptInterface;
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
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.lang.ref.WeakReference;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Tela principal: mostra a interface do DSH dentro de um WebView e resolve o
 * Basic Auth do proxy sem incomodar o usuário a cada abertura.
 */
public class MainActivity extends Activity {

    private static final String TAG = "DSH";
    private static final String TAILSCALE_PACKAGE = "com.tailscale.ipn";
    private static final int BAR_WIDTH_DP = 56;
    private static final int REQ_FILE = 1001;
    private static final int REQ_SETUP = 1002;
    private static final int REQ_CREDENTIALS = 1003;
    private static final int REQ_LOCK = 1004;
    private static WeakReference<MainActivity> current = new WeakReference<>(null);
    private WebView web;
    private EdgeSwipeLayout edgeSwipe;
    private SwipeRefreshLayout swipe;
    private ProgressBar progress;
    private View errorPanel;
    private TextView errorText;
    private View sideBar;
    private ImageButton sideHide;
    private ImageButton sideOverflow;
    private ImageButton sideMute;
    private ImageButton sideReload;
    private View content;
    private View dropLine;
    private String draggedKey;
    private ImageView dragIcon;
    private View dragButton;
    private boolean dragActive;
    private int dragTouchOffsetX;
    private int dragTouchOffsetY;
    private ImageButton restoreBar;
    private ImageButton settingsFallback;
    private ValueCallback<Uri[]> fileCallback;
    private int authFailures;
    private long lastAuthMs;
    private boolean rendererGone;
    private boolean keepScreenOn;
    private boolean barHidden;
    private boolean muted;
    private boolean showMute;
    private boolean showReload;
    private boolean sidebarEnabled;
    private boolean appliedSidebarEnabled;
    private boolean pullRefresh;
    private boolean notifyServiceStarted;
    private int position;
    private int appliedPosition;
    private int barSlots;
    private int appliedBarSlots;
    private String appliedSideOrder;
    private int appliedTheme;
    private boolean appliedTouchMode;
    private int appliedTextSize;
    private int lastContentHeight;
    private ViewTreeObserver.OnGlobalLayoutListener layoutListener;
    private String baseUrl;
    private Uri baseUri;
    private boolean pageLoaded;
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
        setContentView(R.layout.activity_main);

        progress = findViewById(R.id.progress);
        errorPanel = findViewById(R.id.errorPanel);
        errorText = findViewById(R.id.errorText);
        web = findViewById(R.id.web);
        edgeSwipe = findViewById(R.id.edgeSwipe);
        swipe = findViewById(R.id.swipe);
        sideBar = findViewById(R.id.sideBar);
        sideHide = findViewById(R.id.sideHide);
        sideOverflow = findViewById(R.id.sideOverflow);
        sideMute = findViewById(R.id.sideMute);
        sideReload = findViewById(R.id.sideReload);
        content = findViewById(android.R.id.content);
        restoreBar = findViewById(R.id.restoreBar);
        settingsFallback = findViewById(R.id.settingsFallback);
        settingsFallback.setOnClickListener(v -> openSettings());
        position = AppConfig.barPosition(this);
        appliedPosition = position;
        barSlots = AppConfig.barSlots(this);
        appliedBarSlots = barSlots;
        appliedSideOrder = AppConfig.sideOrder(this);
        barHidden = AppConfig.isBarHidden(this);
        sidebarEnabled = AppModules.isEnabled(this, ModuleId.SIDEBAR);
        appliedSidebarEnabled = sidebarEnabled;
        muted = AppModules.isEnabled(this, ModuleId.MUTE_START);
        showMute = AppModules.isEnabled(this, ModuleId.SIDEBAR_SHOW_MUTE);
        showReload = AppModules.isEnabled(this, ModuleId.SIDEBAR_SHOW_RELOAD);
        pullRefresh = AppModules.isEnabled(this, ModuleId.PULL_REFRESH);
        appliedTheme = AppConfig.themeMode(this);
        appliedTouchMode = AppModules.isEnabled(this, ModuleId.TOUCH);
        appliedTextSize = AppConfig.textSize(this);
        keepScreenOn = AppModules.isEnabled(this, ModuleId.KEEP_SCREEN);
        buildLayout();
        installHideGesture(sideHide);
        installBarGesture();
        installRestoreGesture();
        installSideDrag(sideMute, SideBarOrder.MUTE, this::toggleMute);
        installSideDrag(sideReload, SideBarOrder.RELOAD, this::retry);
        installSideDrag(sideOverflow, SideBarOrder.GEAR, this::openSettings);
        createDropLine();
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
        updateMuteUi();
        updateMuteVisibility();
        updateReloadVisibility();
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

        web.setWebViewClient(new Client());
        web.setWebChromeClient(new Chrome());
        web.addJavascriptInterface(new NotifyBridge(), "DSHNotify");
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

        applyBarVisibility();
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
        String script = "(function(){var el=document.querySelector('[data-composer-input]');"
                + "if(!el)return 'missing';try{el.focus();var sel=window.getSelection();"
                + "var range=document.createRange();range.selectNodeContents(el);"
                + "range.collapse(false);sel.removeAllRanges();sel.addRange(range);"
                + "var ok=document.execCommand('insertText',false," + JSONObject.quote(shared) + ");"
                + "if(!ok && !el.textContent)return 'missing';return 'ok';}catch(e){return 'error';}})()";
        web.evaluateJavascript(script, value -> {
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
        String script = "(function(){var id=" + JSONObject.quote(id)
                + ";var cards=document.querySelectorAll('[data-approval-key]');"
                + "var card=null;for(var i=0;i<cards.length;i++){"
                + "if(cards[i].getAttribute('data-approval-key')===id){card=cards[i];break;}}"
                + "if(!card)return 'missing';var buttons=card.querySelectorAll('button');"
                + "if(buttons.length<2)return 'missing';var button=buttons[" + index + "];"
                + "if(button.disabled)return 'disabled';button.click();return 'ok';})()";
        web.evaluateJavascript(script, value -> {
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
        ThemeUtil.applySystemBars(this);
        if (lockRequested) {
            return;
        }
        NotificationCenter.setAppVisible(true);
        syncNotifyService();
        if (web != null && needsLock()) {
            requestLock();
            return;
        }
        if (web != null) {
            DshApp.clearBackgroundSince();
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
        int pos = AppConfig.barPosition(this);
        int slots = AppConfig.barSlots(this);
        boolean newSidebarEnabled = AppModules.isEnabled(this, ModuleId.SIDEBAR);
        boolean newShowMute = AppModules.isEnabled(this, ModuleId.SIDEBAR_SHOW_MUTE);
        boolean newShowReload = AppModules.isEnabled(this, ModuleId.SIDEBAR_SHOW_RELOAD);
        String newSideOrder = AppConfig.sideOrder(this);
        boolean layoutChanged = pos != appliedPosition
                || slots != appliedBarSlots
                || !newSideOrder.equals(appliedSideOrder)
                || newShowMute != showMute
                || newShowReload != showReload
                || newSidebarEnabled != appliedSidebarEnabled;
        position = pos;
        appliedPosition = pos;
        barSlots = slots;
        appliedBarSlots = slots;
        appliedSideOrder = newSideOrder;
        sidebarEnabled = newSidebarEnabled;
        appliedSidebarEnabled = newSidebarEnabled;
        showMute = newShowMute;
        showReload = newShowReload;
        int theme = AppConfig.themeMode(this);
        if (theme != appliedTheme) {
            appliedTheme = theme;
            applyThemeInPlace();
        }
        if (layoutChanged) {
            buildLayout();
            applyBarVisibility();
        }
        boolean newTouchMode = AppModules.isEnabled(this, ModuleId.TOUCH);
        int newTextSize = AppConfig.textSize(this);
        if (newTouchMode != appliedTouchMode) {
            appliedTouchMode = newTouchMode;
            applyTouchCss();
            applyTextSize();
        }
        if (newTextSize != appliedTextSize) {
            appliedTextSize = newTextSize;
            applyTextSize();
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
        updateMuteUi();
        updateMuteVisibility();
        updateReloadVisibility();
        applyMute();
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
        buildLayout();
        applyBarVisibility();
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
                buildLayout();
                applyBarVisibility();
            }
        };
        content.getViewTreeObserver().addOnGlobalLayoutListener(layoutListener);
    }

    @Override
    protected void onPause() {
        NotificationCenter.setAppVisible(false);
        if (web != null && !notifyServiceStarted) {
            web.onPause();
        }
        CookieManager.getInstance().flush();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        NotificationCenter.setAppVisible(false);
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
                authFailures = 0;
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
        if (sidebarEnabled && barHidden) {
            setBarHidden(false);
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

    private void setBarHidden(boolean hidden) {
        if (barHidden == hidden) {
            return;
        }
        barHidden = hidden;
        AppConfig.setBarHidden(this, hidden);
        animateSideBar(hidden);
    }

    @SuppressLint("RtlHardcoded")
    private void buildLayout() {
        // A posição é física (esquerda ou direita), escolhida pelo usuário.
        sideBar.setTranslationX(0f);
        sideBar.setTranslationY(0f);
        sideBar.setAlpha(1f);
        content.setTranslationX(0f);
        content.setTranslationY(0f);

        sideBar.setVisibility(View.VISIBLE);
        int barHeight = barHeightPx();
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(dp(BAR_WIDTH_DP), barHeight);
        lp.gravity = (position == AppConfig.POSITION_LEFT ? Gravity.LEFT : Gravity.RIGHT)
                | Gravity.CENTER_VERTICAL;
        sideBar.setLayoutParams(lp);
        configureSideBar();
        configureHandle();
        layoutSideButtons(barHeight);
    }

    private int barHeightPx() {
        int height = dp(barSlots * 56 + 48 + 16);
        int available = content.getHeight();
        if (available > 0) {
            height = Math.min(height, available);
        }
        return height;
    }

    private List<String> visibleSlots() {
        String fitted = SideBarOrder.fitOrder(
                AppConfig.sideOrder(this), barSlots, showMute, showReload);
        return SideBarOrder.visibleSlots(SideBarOrder.split(fitted), barSlots);
    }

    private int aboveCountFor(List<String> slots) {
        return SideBarOrder.aboveCount(
                SideBarOrder.visibleButtonCount(slots, showMute, showReload));
    }

    private int slotHeight(int barHeight, int slots) {
        int available = barHeight - dp(48) - dp(16);
        int height = available / Math.max(slots, 1);
        return Math.max(dp(32), Math.min(dp(56), height));
    }

    private int slotCenter(int index, int barHeight, List<String> slots) {
        int aboveCount = aboveCountFor(slots);
        int arrowHalf = dp(24);
        int slot = slotHeight(barHeight, slots.size());
        int center = barHeight / 2;
        if (index < aboveCount) {
            int slotIndex = aboveCount - 1 - index;
            return center - arrowHalf - slot / 2 - slotIndex * slot;
        }
        int slotIndex = index - aboveCount;
        return center + arrowHalf + slot / 2 + slotIndex * slot;
    }

    private void layoutSideButtons(int barHeight) {
        sideReload.setVisibility(View.GONE);
        sideMute.setVisibility(View.GONE);
        sideOverflow.setVisibility(View.GONE);
        List<String> slots = visibleSlots();
        int aboveCount = aboveCountFor(slots);
        int slot = slotHeight(barHeight, slots.size());
        int arrowHalf = dp(24);
        int center = barHeight / 2;
        for (int i = 0; i < slots.size(); i++) {
            View button = buttonFor(slots.get(i));
            if (button == null) {
                continue;
            }
            button.setVisibility(View.VISIBLE);
            int centerY;
            if (i < aboveCount) {
                int slotIndex = aboveCount - 1 - i;
                centerY = center - arrowHalf - slot / 2 - slotIndex * slot;
            } else {
                int slotIndex = i - aboveCount;
                centerY = center + arrowHalf + slot / 2 + slotIndex * slot;
            }
            placeSideButton(button, centerY);
        }
    }

    private View buttonFor(String key) {
        if (SideBarOrder.EMPTY.equals(key)) {
            return null;
        }
        if (SideBarOrder.RELOAD.equals(key)) {
            return showReload ? sideReload : null;
        }
        if (SideBarOrder.MUTE.equals(key)) {
            return showMute ? sideMute : null;
        }
        return sideOverflow;
    }

    private void createDropLine() {
        dropLine = new View(this);
        TypedValue accent = new TypedValue();
        getTheme().resolveAttribute(android.R.attr.colorAccent, accent, true);
        int color = accent.data;
        GradientDrawable highlight = new GradientDrawable();
        highlight.setColor(Color.argb(48,
                Color.red(color), Color.green(color), Color.blue(color)));
        highlight.setCornerRadius(dp(16));
        dropLine.setBackground(highlight);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(dp(44), dp(44));
        lp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        dropLine.setLayoutParams(lp);
        dropLine.setVisibility(View.GONE);
        ((FrameLayout) sideBar).addView(dropLine);
    }

    @SuppressLint("ClickableViewAccessibility")
    private void installSideDrag(View button, String key, Runnable tapAction) {
        final int threshold = gestureThreshold();
        final boolean[] dragging = {false};
        final float[] downX = {0f};
        final float[] downY = {0f};
        final Runnable longPress = () -> {
            dragging[0] = true;
            beginSideDrag(button, key, downX[0], downY[0]);
        };
        button.setOnClickListener(v -> tapAction.run());
        button.setOnTouchListener((view, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    downX[0] = event.getX();
                    downY[0] = event.getY();
                    dragging[0] = false;
                    view.postDelayed(longPress, 400);
                    return true;
                case MotionEvent.ACTION_MOVE: {
                    float dx = event.getX() - downX[0];
                    float dy = event.getY() - downY[0];
                    if (dragging[0]) {
                        moveSideDrag(event.getRawX(), event.getRawY());
                    } else if (Math.abs(dx) > threshold || Math.abs(dy) > threshold) {
                        view.removeCallbacks(longPress);
                    }
                    return true;
                }
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL: {
                    view.removeCallbacks(longPress);
                    if (dragging[0]) {
                        endSideDrag(event.getRawX(), event.getRawY(),
                                event.getActionMasked() == MotionEvent.ACTION_UP);
                        return true;
                    }
                    float ux = event.getX() - downX[0];
                    float uy = event.getY() - downY[0];
                    if (isHideSwipe(ux, uy, threshold)) {
                        setBarHidden(true);
                    } else if (Math.abs(ux) < threshold && Math.abs(uy) < threshold) {
                        view.performClick();
                    }
                    return true;
                }
                default:
                    return true;
            }
        });
    }

    private void beginSideDrag(View button, String key, float localX, float localY) {
        if (barHidden || dragActive) {
            return;
        }
        dragActive = true;
        draggedKey = key;
        dragButton = button;
        button.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        button.setAlpha(0.25f);

        dragIcon = new ImageView(this);
        if (button instanceof ImageButton) {
            ImageButton imageButton = (ImageButton) button;
            dragIcon.setImageDrawable(imageButton.getDrawable());
            dragIcon.setImageTintList(imageButton.getImageTintList());
        }
        dragIcon.setAlpha(0.9f);
        dragIcon.setElevation(dp(8));

        int[] buttonLoc = new int[2];
        button.getLocationInWindow(buttonLoc);
        int[] contentLoc = new int[2];
        content.getLocationInWindow(contentLoc);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                button.getWidth(), button.getHeight());
        lp.leftMargin = buttonLoc[0] - contentLoc[0];
        lp.topMargin = buttonLoc[1] - contentLoc[1];
        dragIcon.setLayoutParams(lp);
        ((FrameLayout) content).addView(dragIcon);

        dragTouchOffsetX = Math.round(localX);
        dragTouchOffsetY = Math.round(localY);
        moveSideDrag(buttonLoc[0] + localX, buttonLoc[1] + localY);
    }

    private void moveSideDrag(float rawX, float rawY) {
        if (!dragActive || dragIcon == null) {
            return;
        }
        int[] contentLoc = new int[2];
        content.getLocationInWindow(contentLoc);
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) dragIcon.getLayoutParams();
        lp.leftMargin = Math.round(rawX - dragTouchOffsetX - contentLoc[0]);
        lp.topMargin = Math.round(rawY - dragTouchOffsetY - contentLoc[1]);
        dragIcon.setLayoutParams(lp);

        int[] barLoc = new int[2];
        sideBar.getLocationInWindow(barLoc);
        float iconCenterY = lp.topMargin + contentLoc[1] - barLoc[1]
                + dragIcon.getHeight() / 2f;
        showDropLine(iconCenterY);
    }

    private void endSideDrag(float rawX, float rawY, boolean apply) {
        if (!dragActive) {
            return;
        }
        if (apply && dragIcon != null) {
            int[] barLoc = new int[2];
            sideBar.getLocationInWindow(barLoc);
            int[] contentLoc = new int[2];
            content.getLocationInWindow(contentLoc);
            FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) dragIcon.getLayoutParams();
            float iconCenterY = lp.topMargin + contentLoc[1] - barLoc[1]
                    + dragIcon.getHeight() / 2f;
            boolean inside = rawX >= barLoc[0]
                    && rawX <= barLoc[0] + sideBar.getWidth()
                    && rawY >= barLoc[1]
                    && rawY <= barLoc[1] + sideBar.getHeight();
            if (inside) {
                applyDrop(iconCenterY);
            }
        }
        hideDropLine();
        if (dragIcon != null) {
            ((FrameLayout) content).removeView(dragIcon);
            dragIcon = null;
        }
        if (dragButton != null) {
            dragButton.setAlpha(1f);
            dragButton = null;
        }
        dragActive = false;
        draggedKey = null;
    }

    private void showDropLine(float y) {
        if (dropLine == null) {
            return;
        }
        List<String> slots = visibleSlots();
        if (slots.isEmpty()) {
            return;
        }
        int target = Math.max(0, Math.min(targetIndex(y), slots.size() - 1));
        int centerY = slotCenter(target, sideBar.getHeight(), slots);
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) dropLine.getLayoutParams();
        lp.topMargin = centerY - dp(22);
        dropLine.setLayoutParams(lp);
        dropLine.setVisibility(View.VISIBLE);
    }

    private void hideDropLine() {
        if (dropLine != null) {
            dropLine.setVisibility(View.GONE);
        }
    }

    private int targetIndex(float y) {
        List<String> slots = visibleSlots();
        if (slots.isEmpty()) {
            return 0;
        }
        int barHeight = sideBar.getHeight();
        int best = 0;
        int bestDistance = Integer.MAX_VALUE;
        for (int i = 0; i < slots.size(); i++) {
            int distance = Math.abs(slotCenter(i, barHeight, slots) - Math.round(y));
            if (distance < bestDistance) {
                bestDistance = distance;
                best = i;
            }
        }
        return best;
    }

    private void applyDrop(float y) {
        if (draggedKey == null) {
            return;
        }
        List<String> slots = visibleSlots();
        int from = slots.indexOf(draggedKey);
        if (from < 0) {
            return;
        }
        int target = Math.max(0, Math.min(targetIndex(y), slots.size() - 1));
        String fitted = SideBarOrder.fitOrder(
                AppConfig.sideOrder(this), barSlots, showMute, showReload);
        String order = SideBarOrder.swap(fitted, from, target);
        AppConfig.setSideOrder(this, order);
        layoutSideButtons(sideBar.getHeight());
    }

    private void placeSideButton(View button, int centerY) {
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) button.getLayoutParams();
        lp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        lp.bottomMargin = 0;
        lp.topMargin = centerY - lp.height / 2;
        button.setLayoutParams(lp);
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

    @SuppressLint("RtlHardcoded")
    private void configureHandle() {
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) restoreBar.getLayoutParams();
        lp.leftMargin = 0;
        lp.topMargin = 0;
        lp.rightMargin = 0;
        lp.bottomMargin = 0;
        if (position == AppConfig.POSITION_LEFT) {
            lp.width = dp(36);
            lp.height = dp(64);
            lp.gravity = Gravity.LEFT | Gravity.CENTER_VERTICAL;
            lp.leftMargin = dp(6);
            restoreBar.setImageResource(R.drawable.ic_chevron_right);
            restoreBar.setPadding(dp(6), dp(6), dp(6), dp(6));
        } else {
            lp.width = dp(36);
            lp.height = dp(64);
            lp.gravity = Gravity.RIGHT | Gravity.CENTER_VERTICAL;
            lp.rightMargin = dp(6);
            restoreBar.setImageResource(R.drawable.ic_chevron_left);
            restoreBar.setPadding(dp(6), dp(6), dp(6), dp(6));
        }
        restoreBar.setLayoutParams(lp);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void applyBarVisibility() {
        sideBar.setVisibility(sidebarEnabled && !barHidden ? View.VISIBLE : View.GONE);
        sideBar.setTranslationX(0f);
        sideBar.setTranslationY(0f);
        sideBar.setAlpha(1f);
        content.setTranslationX(0f);
        content.setTranslationY(0f);
        restoreBar.setVisibility(sidebarEnabled && barHidden ? View.VISIBLE : View.GONE);
        restoreBar.setAlpha(1f);
        settingsFallback.setVisibility(sidebarEnabled ? View.GONE : View.VISIBLE);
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
                ? R.string.action_unmute : R.string.action_mute)
                + ". " + getString(R.string.drag_hint));
    }

    private void updateMuteVisibility() {
        if (sideMute != null && !showMute) {
            sideMute.setVisibility(View.GONE);
        }
    }

    private void updateReloadVisibility() {
        if (sideReload != null && !showReload) {
            sideReload.setVisibility(View.GONE);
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
        configureSideBar();
        if (dropLine != null) {
            TypedValue accent = new TypedValue();
            getTheme().resolveAttribute(android.R.attr.colorAccent, accent, true);
            dropLine.setBackgroundColor(accent.data);
        }
        ColorStateList tint = ColorStateList.valueOf(dark ? Color.WHITE : Color.BLACK);
        sideHide.setImageTintList(tint);
        sideMute.setImageTintList(tint);
        sideReload.setImageTintList(tint);
        sideOverflow.setImageTintList(tint);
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

    private void applyMute() {
        if (web != null) {
            web.evaluateJavascript(muteScript(muted), null);
        }
    }

    private String muteScript(boolean muted) {
        return readRaw(R.raw.mute).replace("__MUTED__", muted ? "true" : "false");
    }

    private void applyNotifyScript() {
        if (web != null) {
            web.evaluateJavascript(readRaw(R.raw.notify), null);
        }
    }

    private void applyPanelStateScript() {
        if (web != null) {
            web.evaluateJavascript(readRaw(R.raw.panel_state), null);
        }
    }

    private void applyTouchCss() {
        if (web == null) {
            return;
        }
        String css = AppModules.isEnabled(this, ModuleId.TOUCH) ? readRaw(R.raw.touch) : "";
        String js = "(function(){"
                + "var id='dsh-touch-style';"
                + "var old=document.getElementById(id);if(old)old.remove();"
                + (css.isEmpty() ? "" : "var s=document.createElement('style');s.id=id;"
                        + "s.textContent=" + JSONObject.quote(css) + ";document.head.appendChild(s);")
                + "})();";
        web.evaluateJavascript(js, null);
    }

    private void openDshPanel(EdgeSwipeRules.Side side) {
        if (web == null || side == null
                || !AppModules.isEnabled(this, ModuleId.PANEL_SWIPE)) {
            return;
        }
        clickFirstUsable(side == EdgeSwipeRules.Side.LEFT
                ? "[data-sidebar-opener]" : "[data-sidebar-right-expand]");
    }

    private void closeDshPanel(EdgeSwipeRules.Side side) {
        if (web == null || side == null
                || !AppModules.isEnabled(this, ModuleId.PANEL_SWIPE)) {
            return;
        }
        clickFirstUsable(side == EdgeSwipeRules.Side.LEFT
                ? "[data-shortcut-modal='sidebar'][aria-modal='true'] [data-sidebar-toggle]"
                : "[data-sidebar-right-session][data-sidebar-right-open]"
                        + " [data-sidebar-right-toggle]");
    }

    private void clickFirstUsable(String selector) {
        if (web == null) {
            return;
        }
        String js = "(function(){"
                + "var nodes=document.querySelectorAll(" + JSONObject.quote(selector) + ");"
                + "for(var i=0;i<nodes.length;i++){"
                + "var b=nodes[i],r=b.getBoundingClientRect();"
                + "if(b.disabled||r.width<=0||r.height<=0)continue;"
                + "var s=window.getComputedStyle(b);"
                + "if(s.visibility==='hidden'||s.display==='none')continue;"
                + "var e=document.elementFromPoint("
                + "r.left+r.width/2,r.top+r.height/2);"
                + "if(!e||!(e===b||b.contains(e)))continue;"
                + "b.click();return;"
                + "}"
                + "})();";
        web.evaluateJavascript(js, null);
    }

    private void applyTextSize() {
        if (web == null) {
            return;
        }
        String css = AppModules.isEnabled(this, ModuleId.TOUCH)
                ? TouchStyle.fontCss(AppConfig.textSize(this)) : "";
        String js = "(function(){"
                + "var id='dsh-font-style';"
                + "var old=document.getElementById(id);if(old)old.remove();"
                + "var s=document.createElement('style');s.id=id;"
                + "s.textContent=" + JSONObject.quote(css) + ";document.head.appendChild(s);"
                + "})();";
        web.evaluateJavascript(js, null);
    }

    private String readRaw(int resId) {
        try (InputStream in = getResources().openRawResource(resId)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] chunk = new byte[4096];
            int read;
            while ((read = in.read(chunk)) > 0) {
                out.write(chunk, 0, read);
            }
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        } catch (Exception e) {
            return "";
        }
    }

    private void syncNotifyService() {
        boolean active = NotificationCenter.shouldKeepService(this);
        notifyServiceStarted = active;
        if (active) {
            NotifyService.start(this);
        } else {
            NotifyService.stop(this);
            if (!AppModules.isEnabled(this, ModuleId.NOTIFICATIONS)) {
                NotificationCenter.cancelAll(this);
            }
        }
    }

    private void animateSideBar(final boolean hidden) {
        final int extent = dp(BAR_WIDTH_DP);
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
    @SuppressLint("ClickableViewAccessibility")
    private void installBarGesture() {
        // A barra só trata o gesto de deslize. A ação acessível equivalente é
        // a seta de ocultar, que tem clique próprio.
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
                        } else if (event.getActionMasked() == MotionEvent.ACTION_UP) {
                            EdgeSwipeRules.Side side = position == AppConfig.POSITION_RIGHT
                                    ? EdgeSwipeRules.Side.RIGHT : EdgeSwipeRules.Side.LEFT;
                            if (EdgeSwipeRules.isInward(side, dx, dy, dp(40))) {
                                openDshPanel(side);
                            }
                        }
                        return true;
                    }
                    default:
                        return true;
                }
            }
        };
        sideBar.setOnTouchListener(listener);
    }

    private int gestureThreshold() {
        // A barra lateral tem só 56dp; um limite menor evita exigir um deslize
        // maior do que o espaço disponível.
        return dp(24);
    }

    private void installHideGesture(View button) {
        final int threshold = gestureThreshold();
        button.setOnClickListener(v -> setBarHidden(true));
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
                        if (tap) {
                            view.performClick();
                        } else if (isHideSwipe(dx, dy, threshold)) {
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

    private boolean isHideSwipe(float dx, float dy, int threshold) {
        if (position == AppConfig.POSITION_LEFT) {
            return Math.abs(dx) > Math.abs(dy) && dx < -threshold;
        }
        return Math.abs(dx) > Math.abs(dy) && dx > threshold;
    }

    @SuppressLint("ClickableViewAccessibility")
    private void installRestoreGesture() {
        // O ImageButton padrão já implementa performClick; o toque só
        // antecipa o clique no ACTION_UP.
        restoreBar.setOnClickListener(v -> setBarHidden(false));
        restoreBar.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View view, MotionEvent event) {
                if (event.getActionMasked() == MotionEvent.ACTION_UP) {
                    view.performClick();
                }
                return true;
            }
        });
    }

    /**
     * Ponte chamada pelo notify.js. Só aceita a página do próprio DSH, no
     * mesmo host, porta e esquema configurados.
     */
    private class NotifyBridge {

        @JavascriptInterface
        public void post(String kind, String id, String title, String body) {
            runOnUiThread(() -> {
                if (web == null) {
                    return;
                }
                String current = web.getUrl();
                if (current == null || !isSameServer(Uri.parse(current))) {
                    return;
                }
                NotificationCenter.notify(MainActivity.this, kind, id, title, body);
            });
        }

        @JavascriptInterface
        public void dismiss(String kind) {
            runOnUiThread(() -> NotificationCenter.dismiss(MainActivity.this, kind));
        }

        @JavascriptInterface
        public void panelState(boolean leftOpen, boolean rightOpen) {
            runOnUiThread(() -> {
                if (web == null) {
                    return;
                }
                String current = web.getUrl();
                if (current == null || !isSameServer(Uri.parse(current))) {
                    return;
                }
                if (edgeSwipe != null) {
                    edgeSwipe.setOpenPanels(leftOpen, rightOpen);
                }
            });
        }
    }

    private class Client extends WebViewClient {

        @Override
        public void onPageStarted(WebView view, String url, Bitmap favicon) {
            pageLoaded = false;
            progress.setVisibility(View.VISIBLE);
        }

        @Override
        public void onPageFinished(WebView view, String url) {
            pageLoaded = true;
            progress.setVisibility(View.GONE);
            if (swipe != null) {
                swipe.setRefreshing(false);
            }
            applyMute();
            applyNotifyScript();
            applyPanelStateScript();
            applyTouchCss();
            applyTextSize();
            applyPendingShare();
            applyPendingApproval();
        }

        @Override
        public void onReceivedHttpAuthRequest(WebView view, HttpAuthHandler handler, String host, String realm) {
            long now = System.currentTimeMillis();
            if (now - lastAuthMs > 15000L) {
                authFailures = 0;
            }
            lastAuthMs = now;

            // Só entrega credenciais ao próprio servidor configurado, na mesma
            // porta e no mesmo esquema da URL atual.
            String currentUrl = view.getUrl();
            Uri current = currentUrl == null ? null : Uri.parse(currentUrl);
            if (baseUri == null || baseUri.getHost() == null
                    || current == null || !isSameServer(current)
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
            if (swipe != null) {
                swipe.setRefreshing(false);
            }
            if (request.isForMainFrame()) {
                showError(getString(R.string.error_offline), true);
                if (pendingShareText != null) {
                    copyShareAndClear();
                }
                if (pendingApprovalId != null) {
                    pendingApprovalId = null;
                    pendingApprovalDecision = null;
                    NotificationCenter.actionFailed(MainActivity.this);
                }
            }
        }

        @Override
        public void onReceivedHttpError(WebView view, WebResourceRequest request, WebResourceResponse response) {
            if (swipe != null) {
                swipe.setRefreshing(false);
            }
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
