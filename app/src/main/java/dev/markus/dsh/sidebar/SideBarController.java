package dev.markus.dsh.sidebar;

import dev.markus.dsh.R;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import java.util.List;
import androidx.interpolator.view.animation.FastOutSlowInInterpolator;
import dev.markus.dsh.config.AppConfig;
import dev.markus.dsh.config.AppModules;
import dev.markus.dsh.config.ModuleId;
import dev.markus.dsh.config.SettingOptions;
import dev.markus.dsh.ui.ThemeUtil;




/**
 * Barra lateral nativa: layout, visibilidade, animação, arrasto dos ícones e
 * gestos da barra, da seta e da alça.
 */
public final class SideBarController {

    public interface Listener {
        void openSettings();
        void reloadPage();
        void toggleMute();
        void toggleFullscreen();
        void openAccessProfileSelector();
        void toggleDshPanel(boolean leftSide);
    }

    // A área de toque da alça é mais alta que o desenho para o arrasto pegar
    // mesmo começando um pouco acima ou abaixo da seta.
    private static final int HANDLE_TOUCH_HEIGHT_DP = 112;
    private static final int HANDLE_VISUAL_HEIGHT_DP = 64;
    // A alça encosta na borda da tela: o ícone continua no mesmo lugar, mas a
    // área de toque cobre a faixa de 48 dp em que o arrasto das bordas
    // reconhece o gesto. Assim puxar a seta abre a barra nativa, e não o
    // painel do DSH.
    private static final int HANDLE_TOUCH_WIDTH_DP = 48;
    private static final int ARROW_HIDE_THRESHOLD_DP = 16;
    private static final int FLOATING_BALL_DP = 48;
    private static final int FLOATING_GRIP_DP = 48;
    private static final int FLOATING_SLOP_DP = 6;
    private static final long FLOATING_IDLE_MS = 3000L;

    private final Activity activity;
    private final Listener listener;
    private final View sideBar;
    private final ImageButton sideHide;
    private final ImageButton sideOverflow;
    private final ImageButton sideMute;
    private final ImageButton sideFullscreen;
    private final ImageButton sideReload;
    private final ImageButton sideServers;
    private final ImageButton sidePanelLeft;
    private final ImageButton sidePanelRight;
    private final View sideOverflowBadge;
    private final View content;
    private final ImageButton restoreBar;
    private final View restoreBarBadge;
    private final ImageButton floatingGrip;
    private final ImageButton settingsFallback;
    private final View settingsFallbackBadge;
    private final SideBarDragController dragController;
    private final SideBarTapGate barToggleTapGate = new SideBarTapGate();
    private boolean barHidden;
    private float appliedFloatingXRatio = -2f;
    private float appliedFloatingYRatio = -2f;
    private boolean showMute;
    private boolean showReload;
    private boolean showFullscreen;
    private boolean showServers;
    private boolean showPanels;
    private String accessProfileName;
    private boolean panelLeftOpen;
    private boolean panelRightOpen;
    private boolean barDragEnabled;
    private boolean isFullscreen;
    private boolean muted;
    private boolean sidebarEnabled;
    private boolean appliedSidebarEnabled;
    private boolean updateBadgeVisible;
    private boolean draggingGear;
    private boolean mutedIconBound;
    private boolean fullscreenIconBound;
    private boolean floatingEnabled;
    private boolean topLandscapeEnabled;
    private boolean mainBarSuppressed;
    private boolean floatingCollapsed;
    private boolean floatingDragging;
    private float floatingCenterX;
    private float floatingCenterY;
    private int floatingExpandedHeight;
    private final Handler floatingHandler = new Handler(Looper.getMainLooper());
    private final Runnable floatingIdleCollapse = () -> {
        if (floatingEnabled && sidebarEnabled && !floatingCollapsed
                && !mainBarSuppressed && !floatingDragging && !draggingGear) {
            collapseFloating(false);
        }
    };
    private int position;
    private int appliedPosition;
    private int barSlots;
    private int appliedBarSlots;
    private String appliedSideOrder;

    public SideBarController(Activity activity, Listener listener) {
        this.activity = activity;
        this.listener = listener;
        sideBar = activity.findViewById(R.id.sideBar);
        sideHide = activity.findViewById(R.id.sideHide);
        sideOverflow = activity.findViewById(R.id.sideOverflow);
        sideMute = activity.findViewById(R.id.sideMute);
        sideFullscreen = activity.findViewById(R.id.sideFullscreen);
        sideReload = activity.findViewById(R.id.sideReload);
        sideServers = activity.findViewById(R.id.sideServers);
        sidePanelLeft = activity.findViewById(R.id.sidePanelLeft);
        sidePanelRight = activity.findViewById(R.id.sidePanelRight);
        sideOverflowBadge = activity.findViewById(R.id.sideOverflowBadge);
        content = activity.findViewById(android.R.id.content);
        restoreBar = activity.findViewById(R.id.restoreBar);
        restoreBarBadge = activity.findViewById(R.id.restoreBarBadge);
        floatingGrip = activity.findViewById(R.id.floatingGrip);
        settingsFallback = activity.findViewById(R.id.settingsFallback);
        settingsFallbackBadge = activity.findViewById(R.id.settingsFallbackBadge);
        dragController = new SideBarDragController(activity, new SideBarDragController.Host() {
            @Override
            public List<String> visibleSlots() {
                return SideBarController.this.visibleSlots();
            }

            @Override
            public int aboveCount(List<String> slots) {
                return aboveCountFor(slots);
            }

            @Override
            public int barLength() {
                return isTopBar() ? sideBar.getWidth() : sideBar.getHeight();
            }

            @Override
            public int barCrossLength() {
                return isTopBar() ? sideBar.getHeight() : sideBar.getWidth();
            }

            @Override
            public boolean horizontalBar() {
                return isTopBar();
            }

            @Override
            public float density() {
                return activity.getResources().getDisplayMetrics().density;
            }

            @Override
            public int dp(int value) {
                return SideBarController.this.dp(value);
            }

            @Override
            public void setBarHidden(boolean hidden) {
                SideBarController.this.setBarHidden(hidden);
            }

            @Override
            public boolean isBarHidden() {
                return floatingEnabled ? floatingCollapsed : barHidden;
            }

            @Override
            public boolean isHideSwipe(float dx, float dy, int threshold) {
                return SideBarController.this.isHideSwipe(dx, dy, threshold);
            }

            @Override
            public void applyDrop(String draggedKey, int targetIndex) {
                SideBarController.this.applyDrop(draggedKey, targetIndex);
            }

            @Override
            public void onDragStarted(String key) {
                SideBarController.this.onDragStarted(key);
            }

            @Override
            public void onDragEnded() {
                SideBarController.this.onDragEnded();
            }

            @Override
            public void onBarTouched() {
                SideBarController.this.onBarInteraction();
            }
        }, sideBar, content);
    }

    private void installTap(View button, Runnable action) {
        installTap(button, new SideBarTapGate(), action);
    }

    private void installTap(View button, SideBarTapGate tapGate, Runnable action) {
        button.setOnClickListener(v -> {
            if (tapGate.allow(SystemClock.elapsedRealtime())) {
                action.run();
            }
        });
    }

    public void install() {
        installTap(settingsFallback, listener::openSettings);
        position = AppConfig.barPosition(activity);
        appliedPosition = position;
        barSlots = AppConfig.barSlots(activity);
        appliedBarSlots = barSlots;
        appliedSideOrder = AppConfig.sideOrder(activity);
        barHidden = AppConfig.isBarHidden(activity);
        sidebarEnabled = AppModules.isEnabled(activity, ModuleId.SIDEBAR);
        appliedSidebarEnabled = sidebarEnabled;
        showMute = AppModules.isEnabled(activity, ModuleId.SIDEBAR_SHOW_MUTE);
        showReload = AppModules.isEnabled(activity, ModuleId.SIDEBAR_SHOW_RELOAD);
        showFullscreen = AppModules.isEnabled(activity, ModuleId.SIDEBAR_SHOW_FULLSCREEN);
        showServers = AppModules.isEnabled(activity, ModuleId.SIDEBAR_SHOW_SERVERS);
        showPanels = AppModules.isEnabled(activity, ModuleId.SIDEBAR_SHOW_PANELS);
        floatingEnabled = AppModules.isEnabled(activity, ModuleId.SIDEBAR_FLOATING_MENU);
        topLandscapeEnabled = AppModules.isEnabled(activity, ModuleId.SIDEBAR_TOP_LANDSCAPE);
        floatingCollapsed = floatingEnabled && barHidden;
        buildLayout();
        appliedFloatingXRatio = AppConfig.floatingBarCenterXRatio(activity);
        appliedFloatingYRatio = AppConfig.floatingBarCenterYRatio(activity);
        installHideGesture(sideHide);
        installBarGesture();
        installRestoreGesture();
        if (floatingEnabled) {
            installFloatingGestures();
        }
        applyBarTouch();
        dragController.installSideDrag(sideMute, SideBarOrder.MUTE, listener::toggleMute);
        dragController.installSideDrag(sideFullscreen, SideBarOrder.FULLSCREEN,
                listener::toggleFullscreen);
        dragController.installSideDrag(sideReload, SideBarOrder.RELOAD, listener::reloadPage);
        dragController.installSideDrag(sideServers, SideBarOrder.SERVERS,
                listener::openAccessProfileSelector);
        dragController.installSideDrag(sidePanelLeft, SideBarOrder.PANEL_LEFT,
                () -> listener.toggleDshPanel(true));
        dragController.installSideDrag(sidePanelRight, SideBarOrder.PANEL_RIGHT,
                () -> listener.toggleDshPanel(false));
        dragController.installSideDrag(sideOverflow, SideBarOrder.GEAR, listener::openSettings);
        dragController.createDropLine();
        updateMuteVisibility();
        updateReloadVisibility();
        updateFullscreenVisibility();
        updateServersVisibility();
        updatePanelsVisibility();
        applyBarVisibility();
        applyTheme();
        refreshServersDescription();
    }

    public void refresh() {
        int pos = AppConfig.barPosition(activity);
        int slots = AppConfig.barSlots(activity);
        boolean newSidebarEnabled = AppModules.isEnabled(activity, ModuleId.SIDEBAR);
        boolean newShowMute = AppModules.isEnabled(activity, ModuleId.SIDEBAR_SHOW_MUTE);
        boolean newShowReload = AppModules.isEnabled(activity, ModuleId.SIDEBAR_SHOW_RELOAD);
        boolean newShowFullscreen = AppModules.isEnabled(
                activity, ModuleId.SIDEBAR_SHOW_FULLSCREEN);
        boolean newShowServers = AppModules.isEnabled(
                activity, ModuleId.SIDEBAR_SHOW_SERVERS);
        boolean newShowPanels = AppModules.isEnabled(
                activity, ModuleId.SIDEBAR_SHOW_PANELS);
        boolean newFloatingEnabled = AppModules.isEnabled(
                activity, ModuleId.SIDEBAR_FLOATING_MENU);
        boolean newTopLandscape = AppModules.isEnabled(
                activity, ModuleId.SIDEBAR_TOP_LANDSCAPE);
        String newSideOrder = AppConfig.sideOrder(activity);
        boolean newBarHidden = AppConfig.isBarHidden(activity);
        boolean barHiddenChanged = newBarHidden != barHidden;
        float newFloatingXRatio = AppConfig.floatingBarCenterXRatio(activity);
        float newFloatingYRatio = AppConfig.floatingBarCenterYRatio(activity);
        boolean floatingRatioChanged = newFloatingEnabled
                && (Math.abs(newFloatingXRatio - appliedFloatingXRatio) > 0.0001f
                        || Math.abs(newFloatingYRatio - appliedFloatingYRatio) > 0.0001f);
        boolean layoutChanged = pos != appliedPosition
                || slots != appliedBarSlots
                || !newSideOrder.equals(appliedSideOrder)
                || newShowMute != showMute
                || newShowReload != showReload
                || newShowFullscreen != showFullscreen
                || newShowServers != showServers
                || newShowPanels != showPanels
                || newFloatingEnabled != floatingEnabled
                || newTopLandscape != topLandscapeEnabled
                || newSidebarEnabled != appliedSidebarEnabled
                || barHiddenChanged
                || floatingRatioChanged;
        if (pos != appliedPosition && (newFloatingEnabled || floatingEnabled)) {
            float savedY = AppConfig.floatingBarCenterYRatio(activity);
            AppConfig.setFloatingBarCenterRatios(activity,
                    pos == AppConfig.POSITION_LEFT ? 0f : 1f, savedY < 0f ? 0.5f : savedY);
        }
        position = pos;
        appliedPosition = pos;
        barSlots = slots;
        appliedBarSlots = slots;
        appliedSideOrder = newSideOrder;
        sidebarEnabled = newSidebarEnabled;
        appliedSidebarEnabled = newSidebarEnabled;
        showMute = newShowMute;
        showReload = newShowReload;
        showFullscreen = newShowFullscreen;
        showServers = newShowServers;
        showPanels = newShowPanels;
        boolean floatingChanged = newFloatingEnabled != floatingEnabled;
        floatingEnabled = newFloatingEnabled;
        topLandscapeEnabled = newTopLandscape;
        if (floatingChanged && !floatingEnabled) {
            cancelFloatingIdle();
            floatingCollapsed = false;
            floatingDragging = false;
        }
        if (floatingChanged && floatingEnabled) {
            floatingCollapsed = newBarHidden;
        }
        barHidden = newBarHidden;
        if (barHiddenChanged && floatingEnabled && !floatingChanged) {
            floatingCollapsed = newBarHidden;
            if (floatingCollapsed) {
                cancelFloatingIdle();
            }
        }
        if (layoutChanged) {
            buildLayout();
            applyBarVisibility();
            applyTheme();
        }
        if (floatingChanged && floatingEnabled) {
            installFloatingGestures();
        }
        applyBarTouch();
        updateMuteVisibility();
        updateReloadVisibility();
        updateFullscreenVisibility();
        updateServersVisibility();
        updatePanelsVisibility();
        updateBadgeVisibility();
        appliedFloatingXRatio = AppConfig.floatingBarCenterXRatio(activity);
        appliedFloatingYRatio = AppConfig.floatingBarCenterYRatio(activity);
        if (floatingEnabled && !floatingCollapsed) {
            scheduleFloatingIdle();
        }
    }

    public void relayout() {
        cancelBarAnimations();
        buildLayout();
        applyBarVisibility();
    }

    /**
     * Esconde a barra inteira (barra, alça, bolinha, selos e engrenagem de
     * reserva) sem mexer na preferência de barra oculta. Usado enquanto uma
     * tabela está em tela cheia.
     */
    public void setMainBarSuppressed(boolean suppressed) {
        if (mainBarSuppressed == suppressed) {
            return;
        }
        mainBarSuppressed = suppressed;
        applyBarVisibility();
    }

    public void applyTheme() {
        configureSideBar();
        dragController.applyTheme();
        ColorStateList tint = ColorStateList.valueOf(
                ThemeUtil.isDark(activity) ? Color.WHITE : Color.BLACK);
        sideHide.setImageTintList(tint);
        sideMute.setImageTintList(tint);
        sideFullscreen.setImageTintList(tint);
        sideReload.setImageTintList(tint);
        sideServers.setImageTintList(tint);
        sidePanelLeft.setImageTintList(tint);
        sidePanelRight.setImageTintList(tint);
        sideOverflow.setImageTintList(tint);
        restoreBar.setImageTintList(tint);
        floatingGrip.setImageTintList(tint);
        if (floatingEnabled) {
            GradientDrawable ballBackground = new GradientDrawable();
            ballBackground.setColor(menuSurfaceColor());
            ballBackground.setStroke(Math.max(1, Math.round(density())), menuOutlineColor());
            ballBackground.setCornerRadius(dp(16));
            restoreBar.setBackground(ballBackground);
        } else if (AppModules.isEnabled(activity, ModuleId.SIDEBAR_TRANSPARENT_HANDLE)) {
            restoreBar.setBackground(null);
        } else {
            GradientDrawable handleBackground = new GradientDrawable();
            handleBackground.setColor(ThemeUtil.isDark(activity)
                    ? Color.argb(170, 0, 0, 0)
                    : Color.argb(190, 255, 255, 255));
            handleBackground.setCornerRadius(dp(18));
            int inset = dp((HANDLE_TOUCH_HEIGHT_DP - HANDLE_VISUAL_HEIGHT_DP) / 2);
            restoreBar.setBackground(isTopBar()
                    ? new InsetDrawable(handleBackground, inset, dp(6), inset, dp(6))
                    : new InsetDrawable(
                            handleBackground, dp(6), inset, dp(6), inset));
        }
        applyUpdateBadgeTheme();
        positionSideOverflowBadge();
        updateBadgeVisibility();
    }

    public void setFullscreen(boolean fullscreen) {
        if (sideFullscreen == null) {
            return;
        }
        boolean changed = isFullscreen != fullscreen;
        String description = activity.getString(fullscreen
                ? R.string.action_exit_fullscreen : R.string.action_fullscreen)
                + (barDragEnabled ? ". " + activity.getString(R.string.drag_hint) : "");
        if (fullscreenIconBound && !changed) {
            sideFullscreen.setContentDescription(description);
            return;
        }
        isFullscreen = fullscreen;
        boolean animate = fullscreenIconBound && changed
                && sideFullscreen.isAttachedToWindow()
                && sideFullscreen.getVisibility() == View.VISIBLE;
        bindIconButton(sideFullscreen,
                fullscreen ? R.drawable.ic_fullscreen_exit : R.drawable.ic_fullscreen,
                description, animate);
        fullscreenIconBound = true;
    }

    public void setMuted(boolean muted) {
        if (sideMute == null) {
            return;
        }
        boolean changed = this.muted != muted;
        String description = activity.getString(muted
                ? R.string.action_unmute : R.string.action_mute)
                + (barDragEnabled ? ". " + activity.getString(R.string.drag_hint) : "");
        if (mutedIconBound && !changed) {
            sideMute.setContentDescription(description);
            return;
        }
        this.muted = muted;
        boolean animate = mutedIconBound && changed
                && sideMute.isAttachedToWindow()
                && sideMute.getVisibility() == View.VISIBLE;
        bindIconButton(sideMute,
                muted ? R.drawable.ic_volume_off : R.drawable.ic_volume_up,
                description, animate);
        mutedIconBound = true;
    }

    private void bindIconButton(ImageButton icon, int resId, String description,
                                boolean animate) {
        icon.animate().cancel();
        icon.setImageResource(resId);
        icon.setContentDescription(description);
        icon.setTranslationX(0f);
        icon.setTranslationY(0f);
        if (!animate) {
            icon.setScaleX(1f);
            icon.setScaleY(1f);
            icon.setAlpha(1f);
            return;
        }
        icon.setScaleX(0.86f);
        icon.setScaleY(0.86f);
        icon.setAlpha(0.35f);
        icon.animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(SettingOptions.motionDuration(
                        AppConfig.animationDuration(activity)))
                .setInterpolator(new FastOutSlowInInterpolator())
                .start();
    }

    public void setPanelStates(boolean leftOpen, boolean rightOpen) {
        panelLeftOpen = leftOpen;
        panelRightOpen = rightOpen;
        refreshPanelDescriptions();
    }

    private void refreshPanelDescriptions() {
        if (sidePanelLeft == null || sidePanelRight == null) {
            return;
        }
        String reorderSuffix = ". " + activity.getString(R.string.drag_hint);
        sidePanelLeft.setContentDescription(activity.getString(panelLeftOpen
                ? R.string.action_close_left_panel : R.string.action_open_left_panel) + reorderSuffix);
        sidePanelRight.setContentDescription(activity.getString(panelRightOpen
                ? R.string.action_close_right_panel : R.string.action_open_right_panel) + reorderSuffix);
    }

    public void setUpdateBadgeVisible(boolean visible) {
        updateBadgeVisible = visible;
        updateBadgeVisibility();
    }

    public void setAccessProfileName(String name) {
        accessProfileName = name;
        refreshServersDescription();
    }

    private void refreshServersDescription() {
        if (sideServers == null) {
            return;
        }
        if (accessProfileName != null && !accessProfileName.isEmpty()) {
            sideServers.setContentDescription(activity.getString(
                    R.string.side_servers_desc_named, accessProfileName));
        } else {
            sideServers.setContentDescription(activity.getString(
                    R.string.side_servers_desc));
        }
    }

    private void onDragStarted(String key) {
        cancelFloatingIdle();
        if (SideBarOrder.GEAR.equals(key)) {
            draggingGear = true;
            updateBadgeVisibility();
        }
    }

    private void onDragEnded() {
        if (draggingGear) {
            draggingGear = false;
            updateBadgeVisibility();
        }
        onBarInteraction();
    }

    public void onPause() {
        dragController.cancelDrag();
        cancelBarAnimations();
        applyBarVisibility();
        cancelFloatingIdle();
        if (floatingTouch != null) {
            floatingTouch.recycleTracker();
        }
    }

    public void destroy() {
        dragController.cancelDrag();
        cancelFloatingIdle();
        cancelBarAnimations();
        if (floatingTouch != null) {
            floatingTouch.recycleTracker();
        }
    }

    private void setBarHidden(boolean hidden) {
        if (floatingEnabled && sidebarEnabled) {
            if (hidden) {
                collapseFloating(false);
            } else {
                expandFloating(false);
            }
            return;
        }
        if (barHidden == hidden) {
            return;
        }
        barHidden = hidden;
        AppConfig.setBarHidden(activity, hidden);
        updateBadgeVisibility();
        animateSideBar(hidden);
    }

    private boolean isTopBar() {
        return SideBarLayout.topLandscape(topLandscapeEnabled, floatingEnabled,
                activity.getResources().getConfiguration().orientation
                        == Configuration.ORIENTATION_LANDSCAPE);
    }

    @SuppressLint("RtlHardcoded")
    private void buildLayout() {
        dragController.cancelDrag();
        cancelBarAnimations();
        // A posição é física (esquerda ou direita), escolhida pelo usuário.
        sideBar.setTranslationX(0f);
        sideBar.setTranslationY(0f);
        sideBar.setAlpha(1f);
        content.setTranslationX(0f);
        content.setTranslationY(0f);
        // A translação posiciona a bolinha no modo flutuante. Sem zerar
        // aqui, a alça antiga nasce deslocada para fora da tela ao voltar
        // do modo flutuante; o ramo flutuante logo abaixo reaplica a
        // posição em layoutFloatingBar.
        restoreBar.setTranslationX(0f);
        restoreBar.setTranslationY(0f);
        floatingGrip.setTranslationX(0f);
        floatingGrip.setTranslationY(0f);
        restoreBarBadge.setTranslationX(0f);
        restoreBarBadge.setTranslationY(0f);

        int usableHeight = content.getHeight()
                - content.getPaddingTop() - content.getPaddingBottom();
        if (usableHeight <= 0) {
            usableHeight = content.getHeight();
        }

        if (floatingEnabled) {
            int floatingHeight = SideBarLayout.barHeightPx(
                    barSlots, usableHeight, density());
            layoutFloatingBar(floatingHeight);
            layoutSideButtons(floatingHeight);
            return;
        }

        boolean top = SideBarLayout.topLandscape(topLandscapeEnabled, floatingEnabled,
                activity.getResources().getConfiguration().orientation
                        == Configuration.ORIENTATION_LANDSCAPE);
        if (top) {
            sideBar.setVisibility(View.VISIBLE);
            int usableWidth = content.getWidth()
                    - content.getPaddingLeft() - content.getPaddingRight();
            if (usableWidth <= 0) {
                usableWidth = content.getWidth();
            }
            int barLength = SideBarLayout.barLengthPx(barSlots, usableWidth, density());
            FrameLayout.LayoutParams topLp = new FrameLayout.LayoutParams(
                    barLength, dp(SideBarLayout.BAR_WIDTH_DP));
            topLp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
            sideBar.setLayoutParams(topLp);
            configureSideBar();
            configureHandle();
            layoutSideButtons(barLength);
            return;
        }

        sideBar.setVisibility(View.VISIBLE);
        int barHeight = SideBarLayout.barHeightPx(barSlots, usableHeight, density());
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                dp(SideBarLayout.BAR_WIDTH_DP), barHeight);
        lp.gravity = (position == AppConfig.POSITION_LEFT ? Gravity.LEFT : Gravity.RIGHT)
                | Gravity.CENTER_VERTICAL;
        sideBar.setLayoutParams(lp);
        configureSideBar();
        configureHandle();
        layoutSideButtons(barHeight);
    }

    private List<String> visibleSlots() {
        String fitted = SideBarOrder.fitOrder(
                AppConfig.sideOrder(activity), barSlots, showMute, showReload,
                showFullscreen, showServers, showPanels);
        return SideBarOrder.visibleSlots(SideBarOrder.split(fitted), barSlots);
    }

    private int aboveCountFor(List<String> slots) {
        return SideBarOrder.aboveCount(
                SideBarOrder.visibleButtonCount(slots, showMute, showReload,
                        showFullscreen, showServers, showPanels));
    }

    private void layoutSideButtons(int barLength) {
        sideReload.setVisibility(View.GONE);
        sideMute.setVisibility(View.GONE);
        sideFullscreen.setVisibility(View.GONE);
        sideServers.setVisibility(View.GONE);
        sidePanelLeft.setVisibility(View.GONE);
        sidePanelRight.setVisibility(View.GONE);
        sideOverflow.setVisibility(View.GONE);
        List<String> slots = visibleSlots();
        int aboveCount = aboveCountFor(slots);
        for (int i = 0; i < slots.size(); i++) {
            View button = buttonFor(slots.get(i));
            if (button == null) {
                continue;
            }
            button.setVisibility(View.VISIBLE);
            int center = isTopBar()
                    ? SideBarLayout.slotCenterX(i, barLength, slots, aboveCount, density())
                    : SideBarLayout.slotCenter(i, barLength, slots, aboveCount, density());
            placeSideButton(button, center);
        }
        positionSideOverflowBadge();
        updateBadgeVisibility();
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
        if (SideBarOrder.FULLSCREEN.equals(key)) {
            return showFullscreen ? sideFullscreen : null;
        }
        if (SideBarOrder.SERVERS.equals(key)) {
            return showServers ? sideServers : null;
        }
        if (SideBarOrder.PANEL_LEFT.equals(key)) {
            return showPanels ? sidePanelLeft : null;
        }
        if (SideBarOrder.PANEL_RIGHT.equals(key)) {
            return showPanels ? sidePanelRight : null;
        }
        return sideOverflow;
    }

    private void applyDrop(String draggedKey, int target) {
        if (draggedKey == null) {
            return;
        }
        List<String> slots = visibleSlots();
        int from = slots.indexOf(draggedKey);
        if (from < 0) {
            return;
        }
        String order = SideBarOrder.swapVisible(
                AppConfig.sideOrder(activity), barSlots, from, target,
                showMute, showReload, showFullscreen, showServers, showPanels);
        AppConfig.setSideOrder(activity, order);
        appliedSideOrder = order;
        int barLength;
        if (isTopBar()) {
            int usableWidth = content.getWidth()
                    - content.getPaddingLeft() - content.getPaddingRight();
            if (usableWidth <= 0) {
                usableWidth = content.getWidth();
            }
            int formulaLength = SideBarLayout.barLengthPx(barSlots, usableWidth, density());
            barLength = sideBar.getWidth() > 0 ? sideBar.getWidth() : formulaLength;
        } else {
            barLength = sideBar.getHeight();
        }
        layoutSideButtons(barLength);
    }

    private void placeSideButton(View button, int center) {
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) button.getLayoutParams();
        if (isTopBar()) {
            lp.gravity = Gravity.TOP | Gravity.LEFT;
            lp.leftMargin = center - lp.width / 2;
            lp.bottomMargin = 0;
            lp.topMargin = (dp(SideBarLayout.BAR_WIDTH_DP) - lp.height) / 2;
        } else {
            lp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
            lp.leftMargin = 0;
            lp.bottomMargin = 0;
            lp.topMargin = center - lp.height / 2;
        }
        button.setLayoutParams(lp);
    }

    private void configureSideBar() {
        boolean left = position == AppConfig.POSITION_LEFT;
        boolean top = isTopBar();
        sideHide.setImageResource(top ? R.drawable.ic_chevron_up
                : (left ? R.drawable.ic_chevron_left : R.drawable.ic_chevron_right));
        GradientDrawable background = new GradientDrawable();
        background.setColor(menuSurfaceColor());
        background.setStroke(Math.max(1, Math.round(density())), menuOutlineColor());
        float radius = dp(16);
        if (floatingEnabled) {
            background.setCornerRadius(radius);
        } else if (top) {
            background.setCornerRadii(new float[]{
                    0f, 0f, 0f, 0f, radius, radius, radius, radius});
        } else if (left) {
            background.setCornerRadii(new float[]{
                    0f, 0f, radius, radius, radius, radius, 0f, 0f});
        } else {
            background.setCornerRadii(new float[]{
                    radius, radius, 0f, 0f, 0f, 0f, radius, radius});
        }
        sideBar.setBackground(background);
    }

    private int menuSurfaceColor() {
        return activity.getColor(ThemeUtil.isDark(activity)
                ? R.color.menu_surface_dark : R.color.menu_surface_light);
    }

    private int menuOutlineColor() {
        return activity.getColor(ThemeUtil.isDark(activity)
                ? R.color.menu_outline_dark : R.color.menu_outline_light);
    }

    @SuppressLint("RtlHardcoded")
    private void configureHandle() {
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) restoreBar.getLayoutParams();
        lp.leftMargin = 0;
        lp.topMargin = 0;
        lp.rightMargin = 0;
        lp.bottomMargin = 0;
        if (floatingEnabled) {
            lp.width = dp(FLOATING_BALL_DP);
            lp.height = dp(FLOATING_BALL_DP);
            lp.gravity = Gravity.TOP | Gravity.LEFT;
            restoreBar.setImageResource(R.drawable.ic_floating_menu);
            restoreBar.setPadding(dp(6), dp(6), dp(6), dp(6));
            restoreBar.setLayoutParams(lp);
            return;
        }
        if (isTopBar()) {
            // Mesma área de toque da alça lateral, girada: larga no eixo da
            // barra e baixa na travessia.
            lp.width = dp(HANDLE_TOUCH_HEIGHT_DP);
            lp.height = dp(HANDLE_TOUCH_WIDTH_DP);
            lp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
            restoreBar.setImageResource(R.drawable.ic_chevron_down);
            restoreBar.setPadding(dp(6), dp(6), dp(6), dp(6));
        } else if (position == AppConfig.POSITION_LEFT) {
            lp.width = dp(HANDLE_TOUCH_WIDTH_DP);
            lp.height = dp(HANDLE_TOUCH_HEIGHT_DP);
            lp.gravity = Gravity.LEFT | Gravity.CENTER_VERTICAL;
            restoreBar.setImageResource(R.drawable.ic_chevron_right);
            restoreBar.setPadding(dp(6), dp(6), dp(6), dp(6));
        } else {
            lp.width = dp(HANDLE_TOUCH_WIDTH_DP);
            lp.height = dp(HANDLE_TOUCH_HEIGHT_DP);
            lp.gravity = Gravity.RIGHT | Gravity.CENTER_VERTICAL;
            restoreBar.setImageResource(R.drawable.ic_chevron_left);
            restoreBar.setPadding(dp(6), dp(6), dp(6), dp(6));
        }
        restoreBar.setLayoutParams(lp);
    }

    private float density() {
        return activity.getResources().getDisplayMetrics().density;
    }

    private int dp(int value) {
        return SideBarLayout.dp(density(), value);
    }

    private void applyBarVisibility() {
        dragController.cancelDrag();
        cancelBarAnimations();
        if (floatingEnabled) {
            cancelFloatingIdle();
            sideBar.setAlpha(1f);
            restoreBar.setAlpha(1f);
            content.setTranslationX(0f);
            content.setTranslationY(0f);
            if (!sidebarEnabled || mainBarSuppressed) {
                sideBar.setVisibility(View.GONE);
                restoreBar.setVisibility(View.GONE);
                floatingGrip.setVisibility(View.GONE);
                restoreBarBadge.setVisibility(View.GONE);
            } else if (floatingCollapsed) {
                sideBar.setVisibility(View.GONE);
                restoreBar.setVisibility(View.VISIBLE);
                restoreBar.setImportantForAccessibility(
                        View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
                floatingGrip.setVisibility(View.VISIBLE);
                sideHide.setVisibility(View.GONE);
            } else {
                sideBar.setVisibility(View.VISIBLE);
                restoreBar.setVisibility(View.GONE);
                floatingGrip.setVisibility(View.VISIBLE);
                sideHide.setVisibility(View.GONE);
            }
            settingsFallback.setVisibility(
                    sidebarEnabled || mainBarSuppressed ? View.GONE : View.VISIBLE);
            applyFloatingPosition();
            positionSideOverflowBadge();
            updateBadgeVisibility();
            updateFloatingDescriptions();
            scheduleFloatingIdle();
            return;
        }
        floatingGrip.setVisibility(View.GONE);
        restoreBarBadge.setVisibility(View.GONE);
        sideHide.setVisibility(View.VISIBLE);
        restoreBar.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);
        restoreBar.setTranslationX(0f);
        restoreBar.setTranslationY(0f);
        restoreBar.setContentDescription(activity.getString(R.string.restore_bar));
        floatingGrip.setTranslationX(0f);
        floatingGrip.setTranslationY(0f);
        boolean showBar = sidebarEnabled && !mainBarSuppressed && !barHidden;
        boolean showHandle = sidebarEnabled && !mainBarSuppressed && barHidden;
        sideBar.setVisibility(showBar ? View.VISIBLE : View.GONE);
        sideBar.setTranslationX(0f);
        sideBar.setTranslationY(0f);
        sideBar.setAlpha(1f);
        content.setTranslationX(0f);
        content.setTranslationY(0f);
        restoreBar.setVisibility(showHandle ? View.VISIBLE : View.GONE);
        restoreBar.setAlpha(1f);
        settingsFallback.setVisibility(
                sidebarEnabled || mainBarSuppressed ? View.GONE : View.VISIBLE);
        positionSideOverflowBadge();
        updateBadgeVisibility();
    }

    private void cancelBarAnimations() {
        sideBar.animate().withEndAction(null).cancel();
        restoreBar.animate().withEndAction(null).cancel();
        if (floatingGrip != null) {
            floatingGrip.animate().withEndAction(null).cancel();
        }
        if (restoreBarBadge != null) {
            restoreBarBadge.animate().withEndAction(null).cancel();
        }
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

    private void updateFullscreenVisibility() {
        if (sideFullscreen != null && !showFullscreen) {
            sideFullscreen.setVisibility(View.GONE);
        }
    }

    private void updateServersVisibility() {
        if (sideServers != null && !showServers) {
            sideServers.setVisibility(View.GONE);
        }
    }

    private void updatePanelsVisibility() {
        if (!showPanels) {
            if (sidePanelLeft != null) {
                sidePanelLeft.setVisibility(View.GONE);
            }
            if (sidePanelRight != null) {
                sidePanelRight.setVisibility(View.GONE);
            }
        }
    }

    private void applyUpdateBadgeTheme() {
        if (sideOverflowBadge == null && settingsFallbackBadge == null) {
            return;
        }
        int accent = ThemeUtil.accentColor(activity);
        int border = menuSurfaceColor();
        if (sideOverflowBadge != null) {
            sideOverflowBadge.setBackground(badgeDrawable(accent, border));
        }
        if (settingsFallbackBadge != null) {
            settingsFallbackBadge.setBackground(badgeDrawable(accent, border));
        }
        if (restoreBarBadge != null) {
            restoreBarBadge.setBackground(badgeDrawable(accent, border));
        }
    }

    private GradientDrawable badgeDrawable(int accent, int border) {
        GradientDrawable badge = new GradientDrawable();
        badge.setShape(GradientDrawable.OVAL);
        badge.setColor(accent);
        badge.setStroke(Math.max(1, Math.round(1.5f * density())), border);
        return badge;
    }

    @SuppressLint("RtlHardcoded")
    private void positionSideOverflowBadge() {
        if (sideOverflowBadge == null || sideOverflow == null) {
            return;
        }
        if (!(sideOverflow.getLayoutParams() instanceof FrameLayout.LayoutParams)) {
            return;
        }
        FrameLayout.LayoutParams gear =
                (FrameLayout.LayoutParams) sideOverflow.getLayoutParams();
        if (!(sideOverflowBadge.getLayoutParams() instanceof FrameLayout.LayoutParams)) {
            return;
        }
        FrameLayout.LayoutParams badge =
                (FrameLayout.LayoutParams) sideOverflowBadge.getLayoutParams();
        int gearWidth = gear.width > 0 ? gear.width : dp(48);
        int barWidth = dp(SideBarLayout.BAR_WIDTH_DP);
        // O ponto é um adorno físico do canto superior direito do ícone; a
        // posição da barra também é física, então não deve espelhar em RTL.
        badge.gravity = Gravity.TOP | Gravity.RIGHT;
        badge.topMargin = gear.topMargin + dp(6);
        if (isTopBar()) {
            int usableWidth = content.getWidth()
                    - content.getPaddingLeft() - content.getPaddingRight();
            if (usableWidth <= 0) {
                usableWidth = content.getWidth();
            }
            int formulaLength = SideBarLayout.barLengthPx(barSlots, usableWidth, density());
            int barLength = Math.max(formulaLength, sideBar.getWidth());
            badge.rightMargin = Math.max(0, barLength - gear.leftMargin - gearWidth)
                    + dp(4);
        } else {
            badge.rightMargin = Math.max(0, (barWidth - gearWidth) / 2) + dp(4);
        }
        badge.leftMargin = 0;
        badge.bottomMargin = 0;
        sideOverflowBadge.setLayoutParams(badge);
    }

    private void updateBadgeVisibility() {
        if (sideOverflowBadge == null || settingsFallbackBadge == null
                || restoreBarBadge == null) {
            return;
        }
        boolean barVisibleForBadge = floatingEnabled ? !floatingCollapsed : !barHidden;
        boolean showSide = updateBadgeVisible
                && sidebarEnabled
                && barVisibleForBadge
                && !draggingGear
                && sideOverflow.getVisibility() == View.VISIBLE;
        sideOverflowBadge.setVisibility(showSide ? View.VISIBLE : View.GONE);
        boolean showBall = updateBadgeVisible
                && sidebarEnabled
                && floatingEnabled
                && floatingCollapsed
                && !draggingGear;
        restoreBarBadge.setVisibility(showBall ? View.VISIBLE : View.GONE);
        boolean showFallback = updateBadgeVisible && !sidebarEnabled;
        settingsFallbackBadge.setVisibility(showFallback ? View.VISIBLE : View.GONE);
    }

    private void animateSideBar(final boolean hidden) {
        final int extent = dp(SideBarLayout.BAR_WIDTH_DP);
        final int duration = AppConfig.animationDuration(activity);
        final int handleDuration = Math.max(80, duration / 2);
        final boolean top = isTopBar();
        final float offset = top ? -extent
                : (position == AppConfig.POSITION_RIGHT ? extent : -extent);
        cancelBarAnimations();

        if (hidden) {
            android.view.ViewPropertyAnimator hideAnimation = sideBar.animate();
            if (top) {
                hideAnimation.translationY(offset);
            } else {
                hideAnimation.translationX(offset);
            }
            hideAnimation
                    .alpha(0f)
                    .setDuration(duration)
                    .setInterpolator(new FastOutSlowInInterpolator())
                    .withEndAction(new Runnable() {
                        @Override
                        public void run() {
                            if (!barHidden) {
                                return;
                            }
                            sideBar.setVisibility(View.GONE);
                            sideBar.setTranslationX(0f);
                            sideBar.setTranslationY(0f);
                            sideBar.setAlpha(1f);
                            restoreBar.setVisibility(View.VISIBLE);
                            restoreBar.setAlpha(0f);
                            restoreBar.animate().alpha(1f).setDuration(handleDuration).start();
                        }
                    })
                    .start();
        } else {
            sideBar.setVisibility(View.VISIBLE);
            if (top) {
                sideBar.setTranslationX(0f);
                sideBar.setTranslationY(offset);
            } else {
                sideBar.setTranslationY(0f);
                sideBar.setTranslationX(offset);
            }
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
            android.view.ViewPropertyAnimator showAnimation = sideBar.animate();
            if (top) {
                showAnimation.translationY(0f);
            } else {
                showAnimation.translationX(0f);
            }
            showAnimation
                    .alpha(1f)
                    .setDuration(duration)
                    .setInterpolator(new FastOutSlowInInterpolator())
                    .start();
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private float[] floatingBounds() {
        int width = content.getWidth() - content.getPaddingLeft() - content.getPaddingRight();
        int height = content.getHeight() - content.getPaddingTop() - content.getPaddingBottom();
        if (width <= 0 || height <= 0) {
            width = Math.max(width, activity.getResources().getDisplayMetrics().widthPixels);
            height = Math.max(height, activity.getResources().getDisplayMetrics().heightPixels);
        }
        return new float[]{width, height};
    }

    private int floatingExpandedHeightPx() {
        if (floatingExpandedHeight > 0) {
            return floatingExpandedHeight;
        }
        return SideBarLayout.barHeightPx(barSlots,
                Math.round(floatingBounds()[1]), density());
    }

    private void layoutFloatingBar(int barHeight) {
        floatingExpandedHeight = barHeight;
        FrameLayout.LayoutParams barLp = new FrameLayout.LayoutParams(
                dp(SideBarLayout.BAR_WIDTH_DP), barHeight);
        barLp.gravity = Gravity.TOP | Gravity.LEFT;
        barLp.leftMargin = 0;
        barLp.topMargin = 0;
        barLp.rightMargin = 0;
        barLp.bottomMargin = 0;
        sideBar.setLayoutParams(barLp);
        configureHandle();
        FrameLayout.LayoutParams gripLp =
                (FrameLayout.LayoutParams) floatingGrip.getLayoutParams();
        gripLp.width = dp(FLOATING_GRIP_DP);
        gripLp.height = dp(FLOATING_GRIP_DP);
        gripLp.gravity = Gravity.TOP | Gravity.LEFT;
        gripLp.leftMargin = 0;
        gripLp.topMargin = 0;
        gripLp.rightMargin = 0;
        gripLp.bottomMargin = 0;
        floatingGrip.setLayoutParams(gripLp);
        // A barra expandida tem elevation de 4 dp no XML e cobre a alça
        // central no desenho e no toque; elevation maior mantém a alça
        // visível e tocável sobre a barra nos dois formulários.
        floatingGrip.setElevation(dp(8));
        float[] bounds = floatingBounds();
        float ball = dp(FLOATING_BALL_DP);
        float ratioX = AppConfig.floatingBarCenterXRatio(activity);
        if (ratioX < 0f) {
            ratioX = position == AppConfig.POSITION_LEFT ? 0f : 1f;
        }
        float ratioY = AppConfig.floatingBarCenterYRatio(activity);
        if (ratioY < 0f) {
            ratioY = 0.5f;
        }
        floatingCenterX = FloatingBarRules.centerForRatio(ratioX, bounds[0], ball);
        floatingCenterY = FloatingBarRules.centerForRatio(ratioY, bounds[1], ball);
        applyFloatingPosition();
    }

    private void applyFloatingPosition() {
        if (!floatingEnabled) {
            return;
        }
        float[] bounds = floatingBounds();
        float ball = dp(FLOATING_BALL_DP);
        float expandedW = dp(SideBarLayout.BAR_WIDTH_DP);
        float expandedH = floatingExpandedHeightPx();
        float[] clamped = FloatingBarRules.clampCenter(
                floatingCenterX, floatingCenterY, ball, ball, bounds[0], bounds[1], 0f, 0f);
        floatingCenterX = clamped[0];
        floatingCenterY = clamped[1];
        float ballX = Math.max(0f, Math.min(Math.max(0f, bounds[0] - ball),
                floatingCenterX - ball / 2f));
        float ballY = Math.max(0f, Math.min(Math.max(0f, bounds[1] - ball),
                floatingCenterY - ball / 2f));
        float[] expandedTopLeft = FloatingBarRules.expandedTopLeftFromBall(
                ballX, ballY, ball, expandedW, expandedH,
                Math.max(0f, bounds[0] - expandedW), Math.max(0f, bounds[1] - expandedH));
        sideBar.setTranslationX(expandedTopLeft[0]);
        sideBar.setTranslationY(expandedTopLeft[1]);
        restoreBar.setTranslationX(ballX);
        restoreBar.setTranslationY(ballY);
        float grip = dp(FLOATING_GRIP_DP);
        float gripX = floatingCollapsed ? ballX : expandedTopLeft[0] + (expandedW - grip) / 2f;
        float gripY = floatingCollapsed ? ballY : expandedTopLeft[1] + expandedH / 2f - grip / 2f;
        floatingGrip.setTranslationX(gripX);
        floatingGrip.setTranslationY(gripY);
        if (restoreBarBadge != null) {
            restoreBarBadge.setTranslationX(ballX + ball - dp(14));
            restoreBarBadge.setTranslationY(ballY + dp(4));
        }
    }

    private void saveFloatingRatios() {
        float[] bounds = floatingBounds();
        if (bounds[0] <= 0f || bounds[1] <= 0f) {
            return;
        }
        AppConfig.setFloatingBarCenterRatios(activity,
                FloatingBarRules.ratioForCenter(floatingCenterX, bounds[0]),
                FloatingBarRules.ratioForCenter(floatingCenterY, bounds[1]));
    }

    private void scheduleFloatingIdle() {
        cancelFloatingIdle();
        if (floatingEnabled && sidebarEnabled && !floatingCollapsed && !mainBarSuppressed) {
            floatingHandler.postDelayed(floatingIdleCollapse, FLOATING_IDLE_MS);
        }
    }

    private void cancelFloatingIdle() {
        floatingHandler.removeCallbacks(floatingIdleCollapse);
    }

    private void onBarInteraction() {
        scheduleFloatingIdle();
    }

    private void updateFloatingDescriptions() {
        if (floatingGrip == null) {
            return;
        }
        floatingGrip.setContentDescription(activity.getString(floatingCollapsed
                ? R.string.floating_bar_expand : R.string.floating_bar_collapse));
        restoreBar.setContentDescription(activity.getString(R.string.floating_bar_expand));
        sideHide.setContentDescription(activity.getString(R.string.floating_bar_collapse));
    }

    private void setFloatingForm(boolean collapsed) {
        floatingCollapsed = collapsed;
        cancelFloatingIdle();
        sideBar.setVisibility(sidebarEnabled && !collapsed ? View.VISIBLE : View.GONE);
        restoreBar.setVisibility(sidebarEnabled && collapsed ? View.VISIBLE : View.GONE);
        floatingGrip.setVisibility(sidebarEnabled ? View.VISIBLE : View.GONE);
        sideHide.setVisibility(View.GONE);
        updateFloatingDescriptions();
        updateBadgeVisibility();
    }

    private void collapseFloating(boolean immediate) {
        if (!floatingEnabled || floatingCollapsed || !sidebarEnabled) {
            return;
        }
        barHidden = true;
        AppConfig.setBarHidden(activity, true);
        cancelFloatingIdle();
        if (immediate) {
            setFloatingForm(true);
            sideBar.setAlpha(1f);
            restoreBar.setAlpha(1f);
            restoreBar.setVisibility(View.VISIBLE);
            applyFloatingPosition();
            saveFloatingRatios();
            return;
        }
        floatingCollapsed = true;
        sideHide.setVisibility(View.GONE);
        floatingGrip.setVisibility(View.VISIBLE);
        restoreBar.setVisibility(View.VISIBLE);
        restoreBar.setAlpha(0f);
        updateFloatingDescriptions();
        updateBadgeVisibility();
        applyFloatingPosition();
        int duration = AppConfig.animationDuration(activity);
        sideBar.animate().alpha(0f).setDuration(duration)
                .withEndAction(() -> {
                    if (floatingCollapsed && floatingEnabled) {
                        sideBar.setVisibility(View.GONE);
                        sideBar.setAlpha(1f);
                    }
                }).start();
        restoreBar.animate().alpha(1f).setDuration(duration).start();
        saveFloatingRatios();
    }

    private void expandFloating(boolean immediate) {
        if (!floatingEnabled || !floatingCollapsed || !sidebarEnabled) {
            return;
        }
        barHidden = false;
        AppConfig.setBarHidden(activity, false);
        cancelFloatingIdle();
        if (immediate) {
            setFloatingForm(false);
            sideBar.setAlpha(1f);
            restoreBar.setAlpha(1f);
            applyFloatingPosition();
            saveFloatingRatios();
            scheduleFloatingIdle();
            return;
        }
        floatingCollapsed = false;
        sideHide.setVisibility(View.GONE);
        floatingGrip.setVisibility(View.VISIBLE);
        sideBar.setVisibility(View.VISIBLE);
        sideBar.setAlpha(0f);
        updateFloatingDescriptions();
        updateBadgeVisibility();
        applyFloatingPosition();
        int duration = AppConfig.animationDuration(activity);
        sideBar.animate().alpha(1f).setDuration(duration).start();
        restoreBar.animate().alpha(0f).setDuration(duration)
                .withEndAction(() -> {
                    if (!floatingCollapsed && floatingEnabled) {
                        restoreBar.setVisibility(View.GONE);
                        restoreBar.setAlpha(1f);
                    }
                }).start();
        saveFloatingRatios();
        scheduleFloatingIdle();
    }

    private void animateFloatingCenterTo(float targetCenterX, float targetCenterY) {
        cancelBarAnimations();
        float[] bounds = floatingBounds();
        float ball = dp(FLOATING_BALL_DP);
        float ballX = Math.max(0f, Math.min(Math.max(0f, bounds[0] - ball),
                targetCenterX - ball / 2f));
        float ballY = Math.max(0f, Math.min(Math.max(0f, bounds[1] - ball),
                targetCenterY - ball / 2f));
        floatingCenterX = targetCenterX;
        floatingCenterY = targetCenterY;
        int duration = AppConfig.animationDuration(activity);
        restoreBar.animate().translationX(ballX).translationY(ballY)
                .setDuration(duration).setInterpolator(new FastOutSlowInInterpolator())
                .withEndAction(this::applyFloatingPosition).start();
        floatingGrip.animate().translationX(ballX).translationY(ballY)
                .setDuration(duration).setInterpolator(new FastOutSlowInInterpolator()).start();
        if (restoreBarBadge != null) {
            restoreBarBadge.animate()
                    .translationX(ballX + ball - dp(14))
                    .translationY(ballY + dp(4))
                    .setDuration(duration).setInterpolator(new FastOutSlowInInterpolator()).start();
        }
    }

    private void installFloatingGestures() {
        installTap(floatingGrip, () -> {
            onBarInteraction();
            if (floatingCollapsed) {
                expandFloating(false);
            } else {
                collapseFloating(false);
            }
        });
        floatingTouch = new FloatingTouchListener();
        floatingGrip.setOnTouchListener(floatingTouch);
        updateFloatingDescriptions();
    }

    private FloatingTouchListener floatingTouch;

    private final class FloatingTouchListener implements View.OnTouchListener {
        private VelocityTracker tracker;
        private float downX;
        private float downY;
        private float lastX;
        private float lastY;
        private boolean dragging;

        @SuppressLint("ClickableViewAccessibility")
        @Override
        public boolean onTouch(View view, MotionEvent event) {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    onBarInteraction();
                    cancelBarAnimations();
                    // A animação de encaixe atualiza o centro lógico antes de
                    // mover a view. Ao tocar no meio do movimento, reconciliar
                    // a âncora da bolinha com a posição visual evita um salto
                    // no primeiro ACTION_MOVE. A barra expandida continua
                    // girando em torno da âncora, sem deslocar o encaixe.
                    if (floatingCollapsed) {
                        float[] snapBounds = floatingBounds();
                        float snapBall = dp(FLOATING_BALL_DP);
                        float[] reconciled = FloatingBarRules.clampCenter(
                                restoreBar.getTranslationX() + snapBall / 2f,
                                restoreBar.getTranslationY() + snapBall / 2f,
                                snapBall, snapBall, snapBounds[0], snapBounds[1], 0f, 0f);
                        floatingCenterX = reconciled[0];
                        floatingCenterY = reconciled[1];
                    } else {
                        float[] snapBounds = floatingBounds();
                        float snapBall = dp(FLOATING_BALL_DP);
                        float[] reconciled = FloatingBarRules.clampCenter(
                                restoreBar.getTranslationX() + snapBall / 2f,
                                restoreBar.getTranslationY() + snapBall / 2f,
                                snapBall, snapBall, snapBounds[0], snapBounds[1], 0f, 0f);
                        floatingCenterX = reconciled[0];
                        floatingCenterY = reconciled[1];
                    }
                    applyFloatingPosition();
                    recycleTracker();
                    tracker = VelocityTracker.obtain();
                    tracker.addMovement(event);
                    downX = event.getRawX();
                    downY = event.getRawY();
                    lastX = downX;
                    lastY = downY;
                    dragging = false;
                    view.setPressed(true);
                    return true;
                case MotionEvent.ACTION_MOVE:
                    if (tracker != null) {
                        tracker.addMovement(event);
                    }
                    if (!dragging
                            && Math.hypot(event.getRawX() - downX, event.getRawY() - downY)
                            > dp(FLOATING_SLOP_DP)) {
                        dragging = true;
                        floatingDragging = true;
                        cancelFloatingIdle();
                        if (!floatingCollapsed) {
                            setFloatingForm(true);
                            barHidden = true;
                            AppConfig.setBarHidden(activity, true);
                            sideBar.setAlpha(1f);
                            restoreBar.setAlpha(1f);
                            applyFloatingPosition();
                        }
                    }
                    if (dragging) {
                        float dx = event.getRawX() - lastX;
                        float dy = event.getRawY() - lastY;
                        float[] bounds = floatingBounds();
                        float ball = dp(FLOATING_BALL_DP);
                        float[] clamped = FloatingBarRules.clampCenter(
                                floatingCenterX + dx, floatingCenterY + dy,
                                ball, ball, bounds[0], bounds[1], 0f, 0f);
                        floatingCenterX = clamped[0];
                        floatingCenterY = clamped[1];
                        applyFloatingPosition();
                    }
                    lastX = event.getRawX();
                    lastY = event.getRawY();
                    return true;
                case MotionEvent.ACTION_UP:
                    view.setPressed(false);
                    if (dragging) {
                        snapFloatingFromVelocity();
                    } else {
                        recycleTracker();
                        view.performClick();
                    }
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    view.setPressed(false);
                    floatingDragging = false;
                    dragging = false;
                    recycleTracker();
                    return true;
                default:
                    return true;
            }
        }

        private void snapFloatingFromVelocity() {
            float vx = 0f;
            float vy = 0f;
            if (tracker != null) {
                tracker.computeCurrentVelocity(1000);
                vx = tracker.getXVelocity();
                vy = tracker.getYVelocity();
            }
            recycleTracker();
            float[] velocity = FloatingBarRules.clampVelocity(vx, vy);
            float[] bounds = floatingBounds();
            float ball = dp(FLOATING_BALL_DP);
            float[] snapped = FloatingBarRules.snapToLongEdge(
                    floatingCenterX + velocity[0] * 0.15f,
                    floatingCenterY + velocity[1] * 0.15f,
                    ball, ball, bounds[0], bounds[1], 0f, 0f);
            floatingDragging = false;
            dragging = false;
            animateFloatingCenterTo(snapped[0], snapped[1]);
            saveFloatingRatios();
        }

        void recycleTracker() {
            if (tracker != null) {
                tracker.recycle();
                tracker = null;
            }
        }
    }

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
                        onBarInteraction();
                        downX = event.getX();
                        downY = event.getY();
                        return true;
                    case MotionEvent.ACTION_UP: {
                        float dx = event.getX() - downX;
                        float dy = event.getY() - downY;
                        if (!isBarDragEnabledNow()) {
                            return true;
                        }
                        if (isHideSwipe(dx, dy, threshold)) {
                            setBarHidden(true);
                        }
                        return true;
                    }
                    case MotionEvent.ACTION_CANCEL:
                        return true;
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
        installTap(button, barToggleTapGate, () -> setBarHidden(true));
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
                    case MotionEvent.ACTION_UP: {
                        float dx = event.getX() - downX;
                        float dy = event.getY() - downY;
                        boolean tap = SideBarDragRules.isTap(dx, dy, threshold);
                        if (tap) {
                            view.performClick();
                        } else if (isBarDragEnabledNow()
                                && isArrowHideSwipeNow(dx, dy,
                                        dp(ARROW_HIDE_THRESHOLD_DP))) {
                            setBarHidden(true);
                        }
                        return true;
                    }
                    case MotionEvent.ACTION_CANCEL:
                        return true;
                    default:
                        return true;
                }
            }
        });
    }

    @SuppressLint("ClickableViewAccessibility")
    private void applyBarTouch() {
        barDragEnabled = isBarDragEnabledNow();
        // Os ouvintes da barra, da seta, da alça e dos ícones continuam
        // instalados; eles leem o módulo na hora do toque. Trocar o ouvinte
        // por null aqui fazia o toque cair no WebView e abrir o painel do DSH.
        dragController.setTapOnly(!barDragEnabled);
        // Com o deslize desligado, a barra só responde a toques; sem a dica de
        // arrasto na descrição acessível.
        String suffix = barDragEnabled ? ". " + activity.getString(R.string.drag_hint) : "";
        String reorderSuffix = ". " + activity.getString(R.string.drag_hint);
        if (floatingEnabled) {
            updateFloatingDescriptions();
        } else {
            sideHide.setContentDescription(activity.getString(R.string.hide_bar) + suffix);
        }
        sideMute.setContentDescription(activity.getString(muted
                ? R.string.action_unmute : R.string.action_mute) + reorderSuffix);
        sideFullscreen.setContentDescription(activity.getString(isFullscreen
                ? R.string.action_exit_fullscreen : R.string.action_fullscreen) + reorderSuffix);
        refreshPanelDescriptions();
    }

    private boolean isBarDragEnabledNow() {
        return AppModules.isEnabled(activity, ModuleId.SIDEBAR_BAR_DRAG);
    }

    private boolean isHideSwipe(float dx, float dy, int threshold) {
        if (isTopBar()) {
            return SideBarDragRules.isHideSwipeTop(dx, dy, threshold);
        }
        boolean leftBar = position == AppConfig.POSITION_LEFT;
        if (floatingEnabled) {
            leftBar = floatingCenterX < floatingBounds()[0] / 2f;
        }
        return SideBarDragRules.isHideSwipe(leftBar, dx, dy, threshold);
    }

    private boolean isArrowHideSwipeNow(float dx, float dy, int threshold) {
        return isTopBar()
                ? SideBarDragRules.isArrowHideSwipeTop(dx, dy, threshold)
                : SideBarDragRules.isArrowHideSwipe(dx, dy, threshold);
    }

    @SuppressLint("ClickableViewAccessibility")
    private void installRestoreGesture() {
        final int threshold = gestureThreshold();
        installTap(restoreBar, barToggleTapGate, () -> setBarHidden(false));
        restoreBar.setOnTouchListener(new View.OnTouchListener() {
            private float downX;
            private float downY;

            @Override
            public boolean onTouch(View view, MotionEvent event) {
                switch (event.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        downX = event.getX();
                        downY = event.getY();
                        return true;
                    case MotionEvent.ACTION_UP: {
                        float dx = event.getX() - downX;
                        float dy = event.getY() - downY;
                        if (SideBarDragRules.shouldOpenHandle(
                                isBarDragEnabledNow(), dx, dy, threshold)) {
                            view.performClick();
                        }
                        return true;
                    }
                    case MotionEvent.ACTION_CANCEL:
                        return true;
                    default:
                        return true;
                }
            }
        });
    }
}
