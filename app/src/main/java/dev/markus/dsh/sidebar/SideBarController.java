package dev.markus.dsh.sidebar;

import dev.markus.dsh.R;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.AccelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import java.util.List;
import dev.markus.dsh.config.AppConfig;
import dev.markus.dsh.config.AppModules;
import dev.markus.dsh.config.ModuleId;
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
        void openServerSelector();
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
    private final ImageButton settingsFallback;
    private final View settingsFallbackBadge;
    private final SideBarDragController dragController;
    private boolean barHidden;
    private boolean showMute;
    private boolean showReload;
    private boolean showFullscreen;
    private boolean showServers;
    private boolean showPanels;
    private boolean panelLeftOpen;
    private boolean panelRightOpen;
    private boolean barDragEnabled;
    private boolean isFullscreen;
    private boolean muted;
    private boolean sidebarEnabled;
    private boolean appliedSidebarEnabled;
    private boolean updateBadgeVisible;
    private boolean draggingGear;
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
            public int barHeight() {
                return sideBar.getHeight();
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
                return barHidden;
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
        }, sideBar, content);
    }

    public void install() {
        settingsFallback.setOnClickListener(v -> listener.openSettings());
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
        buildLayout();
        installHideGesture(sideHide);
        installBarGesture();
        installRestoreGesture();
        applyBarTouch();
        dragController.installSideDrag(sideMute, SideBarOrder.MUTE, listener::toggleMute);
        dragController.installSideDrag(sideFullscreen, SideBarOrder.FULLSCREEN,
                listener::toggleFullscreen);
        dragController.installSideDrag(sideReload, SideBarOrder.RELOAD, listener::reloadPage);
        dragController.installSideDrag(sideServers, SideBarOrder.SERVERS,
                listener::openServerSelector);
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
        String newSideOrder = AppConfig.sideOrder(activity);
        boolean layoutChanged = pos != appliedPosition
                || slots != appliedBarSlots
                || !newSideOrder.equals(appliedSideOrder)
                || newShowMute != showMute
                || newShowReload != showReload
                || newShowFullscreen != showFullscreen
                || newShowServers != showServers
                || newShowPanels != showPanels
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
        showFullscreen = newShowFullscreen;
        showServers = newShowServers;
        showPanels = newShowPanels;
        if (layoutChanged) {
            buildLayout();
            applyBarVisibility();
            applyTheme();
        }
        applyBarTouch();
        updateMuteVisibility();
        updateReloadVisibility();
        updateFullscreenVisibility();
        updateServersVisibility();
        updatePanelsVisibility();
        updateBadgeVisibility();
    }

    public void relayout() {
        cancelBarAnimations();
        buildLayout();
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
        if (AppModules.isEnabled(activity, ModuleId.SIDEBAR_TRANSPARENT_HANDLE)) {
            restoreBar.setBackground(null);
        } else {
            GradientDrawable handleBackground = new GradientDrawable();
            handleBackground.setColor(ThemeUtil.isDark(activity)
                    ? Color.argb(170, 0, 0, 0)
                    : Color.argb(190, 255, 255, 255));
            handleBackground.setCornerRadius(dp(18));
            int inset = dp((HANDLE_TOUCH_HEIGHT_DP - HANDLE_VISUAL_HEIGHT_DP) / 2);
            restoreBar.setBackground(new InsetDrawable(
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
        isFullscreen = fullscreen;
        sideFullscreen.setImageResource(fullscreen
                ? R.drawable.ic_fullscreen_exit : R.drawable.ic_fullscreen);
        sideFullscreen.setContentDescription(activity.getString(fullscreen
                ? R.string.action_exit_fullscreen : R.string.action_fullscreen)
                + (barDragEnabled ? ". " + activity.getString(R.string.drag_hint) : ""));
        sideFullscreen.setAlpha(0.35f);
        sideFullscreen.setTranslationY(dp(4));
        sideFullscreen.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(160L)
                .start();
    }

    public void setMuted(boolean muted) {
        if (sideMute == null) {
            return;
        }
        this.muted = muted;
        sideMute.setImageResource(muted
                ? R.drawable.ic_volume_off : R.drawable.ic_volume_up);
        sideMute.setContentDescription(activity.getString(muted
                ? R.string.action_unmute : R.string.action_mute)
                + (barDragEnabled ? ". " + activity.getString(R.string.drag_hint) : ""));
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
        String suffix = barDragEnabled ? ". " + activity.getString(R.string.drag_hint) : "";
        sidePanelLeft.setContentDescription(activity.getString(panelLeftOpen
                ? R.string.action_close_left_panel : R.string.action_open_left_panel) + suffix);
        sidePanelRight.setContentDescription(activity.getString(panelRightOpen
                ? R.string.action_close_right_panel : R.string.action_open_right_panel) + suffix);
    }

    public void setUpdateBadgeVisible(boolean visible) {
        updateBadgeVisible = visible;
        updateBadgeVisibility();
    }

    private void onDragStarted(String key) {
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
    }

    private void setBarHidden(boolean hidden) {
        if (barHidden == hidden) {
            return;
        }
        barHidden = hidden;
        AppConfig.setBarHidden(activity, hidden);
        updateBadgeVisibility();
        animateSideBar(hidden);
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

        sideBar.setVisibility(View.VISIBLE);
        int barHeight = SideBarLayout.barHeightPx(barSlots, content.getHeight(), density());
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

    private void layoutSideButtons(int barHeight) {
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
            int centerY = SideBarLayout.slotCenter(i, barHeight, slots, aboveCount, density());
            placeSideButton(button, centerY);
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
        activity.getTheme().resolveAttribute(android.R.attr.colorPrimary, value, true);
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
        sideBar.setVisibility(sidebarEnabled && !barHidden ? View.VISIBLE : View.GONE);
        sideBar.setTranslationX(0f);
        sideBar.setTranslationY(0f);
        sideBar.setAlpha(1f);
        content.setTranslationX(0f);
        content.setTranslationY(0f);
        restoreBar.setVisibility(sidebarEnabled && barHidden ? View.VISIBLE : View.GONE);
        restoreBar.setAlpha(1f);
        settingsFallback.setVisibility(sidebarEnabled ? View.GONE : View.VISIBLE);
        positionSideOverflowBadge();
        updateBadgeVisibility();
    }

    private void cancelBarAnimations() {
        sideBar.animate().withEndAction(null).cancel();
        restoreBar.animate().withEndAction(null).cancel();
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
        TypedValue value = new TypedValue();
        activity.getTheme().resolveAttribute(android.R.attr.colorPrimary, value, true);
        int accent = activity.getColor(R.color.accent);
        int border = value.data;
        if (sideOverflowBadge != null) {
            sideOverflowBadge.setBackground(badgeDrawable(accent, border));
        }
        if (settingsFallbackBadge != null) {
            settingsFallbackBadge.setBackground(badgeDrawable(accent, border));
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
        badge.rightMargin = Math.max(0, (barWidth - gearWidth) / 2) + dp(4);
        badge.leftMargin = 0;
        badge.bottomMargin = 0;
        sideOverflowBadge.setLayoutParams(badge);
    }

    private void updateBadgeVisibility() {
        if (sideOverflowBadge == null || settingsFallbackBadge == null) {
            return;
        }
        boolean showSide = updateBadgeVisible
                && sidebarEnabled
                && !barHidden
                && !draggingGear
                && sideOverflow.getVisibility() == View.VISIBLE;
        sideOverflowBadge.setVisibility(showSide ? View.VISIBLE : View.GONE);
        boolean showFallback = updateBadgeVisible && !sidebarEnabled;
        settingsFallbackBadge.setVisibility(showFallback ? View.VISIBLE : View.GONE);
    }

    private void animateSideBar(final boolean hidden) {
        final int extent = dp(SideBarLayout.BAR_WIDTH_DP);
        final int duration = AppConfig.animationDuration(activity);
        final int handleDuration = Math.max(80, duration / 2);
        final float offset = position == AppConfig.POSITION_RIGHT ? extent : -extent;
        cancelBarAnimations();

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
                    case MotionEvent.ACTION_UP: {
                        float dx = event.getX() - downX;
                        float dy = event.getY() - downY;
                        boolean tap = SideBarDragRules.isTap(dx, dy, threshold);
                        if (tap) {
                            view.performClick();
                        } else if (isBarDragEnabledNow()
                                && SideBarDragRules.isArrowHideSwipe(dx, dy,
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
        sideHide.setContentDescription(activity.getString(R.string.hide_bar) + suffix);
        sideMute.setContentDescription(activity.getString(muted
                ? R.string.action_unmute : R.string.action_mute) + suffix);
        sideFullscreen.setContentDescription(activity.getString(isFullscreen
                ? R.string.action_exit_fullscreen : R.string.action_fullscreen) + suffix);
        refreshPanelDescriptions();
    }

    private boolean isBarDragEnabledNow() {
        return AppModules.isEnabled(activity, ModuleId.SIDEBAR_BAR_DRAG);
    }

    private boolean isHideSwipe(float dx, float dy, int threshold) {
        return SideBarDragRules.isHideSwipe(position == AppConfig.POSITION_LEFT, dx, dy, threshold);
    }

    @SuppressLint("ClickableViewAccessibility")
    private void installRestoreGesture() {
        final int threshold = gestureThreshold();
        restoreBar.setOnClickListener(v -> setBarHidden(false));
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
