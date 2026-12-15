package dev.markus.dsh.sidebar;

import dev.markus.dsh.R;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.AccelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import java.util.List;
import dev.markus.dsh.config.AppConfig;
import dev.markus.dsh.config.AppModules;
import dev.markus.dsh.config.ModuleId;
import dev.markus.dsh.ui.ThemeUtil;
import dev.markus.dsh.web.EdgeSwipeRules;




/**
 * Barra lateral nativa: layout, visibilidade, animação, arrasto dos ícones e
 * gestos da barra, da seta e da alça.
 */
public final class SideBarController {

    public interface Listener {
        void openSettings();
        void reloadPage();
        void toggleMute();
        void openDshPanel(EdgeSwipeRules.Side side);
    }

    private static final int BAR_WIDTH_DP = 56;

    private final Activity activity;
    private final Listener listener;
    private final View sideBar;
    private final ImageButton sideHide;
    private final ImageButton sideOverflow;
    private final ImageButton sideMute;
    private final ImageButton sideReload;
    private final View content;
    private final ImageButton restoreBar;
    private final ImageButton settingsFallback;
    private View dropLine;
    private String draggedKey;
    private ImageView dragIcon;
    private View dragButton;
    private boolean dragActive;
    private int dragTouchOffsetX;
    private int dragTouchOffsetY;
    private boolean barHidden;
    private boolean showMute;
    private boolean showReload;
    private boolean sidebarEnabled;
    private boolean appliedSidebarEnabled;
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
        sideReload = activity.findViewById(R.id.sideReload);
        content = activity.findViewById(android.R.id.content);
        restoreBar = activity.findViewById(R.id.restoreBar);
        settingsFallback = activity.findViewById(R.id.settingsFallback);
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
        buildLayout();
        installHideGesture(sideHide);
        installBarGesture();
        installRestoreGesture();
        installSideDrag(sideMute, SideBarOrder.MUTE, listener::toggleMute);
        installSideDrag(sideReload, SideBarOrder.RELOAD, listener::reloadPage);
        installSideDrag(sideOverflow, SideBarOrder.GEAR, listener::openSettings);
        createDropLine();
        updateMuteVisibility();
        updateReloadVisibility();
        applyBarVisibility();
    }

    public void refresh() {
        int pos = AppConfig.barPosition(activity);
        int slots = AppConfig.barSlots(activity);
        boolean newSidebarEnabled = AppModules.isEnabled(activity, ModuleId.SIDEBAR);
        boolean newShowMute = AppModules.isEnabled(activity, ModuleId.SIDEBAR_SHOW_MUTE);
        boolean newShowReload = AppModules.isEnabled(activity, ModuleId.SIDEBAR_SHOW_RELOAD);
        String newSideOrder = AppConfig.sideOrder(activity);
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
        if (layoutChanged) {
            buildLayout();
            applyBarVisibility();
        }
        updateMuteVisibility();
        updateReloadVisibility();
    }

    public void relayout() {
        buildLayout();
        applyBarVisibility();
    }

    public void applyTheme() {
        configureSideBar();
        if (dropLine != null) {
            TypedValue accent = new TypedValue();
            activity.getTheme().resolveAttribute(android.R.attr.colorAccent, accent, true);
            dropLine.setBackgroundColor(accent.data);
        }
        ColorStateList tint = ColorStateList.valueOf(
                ThemeUtil.isDark(activity) ? Color.WHITE : Color.BLACK);
        sideHide.setImageTintList(tint);
        sideMute.setImageTintList(tint);
        sideReload.setImageTintList(tint);
        sideOverflow.setImageTintList(tint);
    }

    public void setMuted(boolean muted) {
        if (sideMute == null) {
            return;
        }
        sideMute.setImageResource(muted
                ? R.drawable.ic_volume_off : R.drawable.ic_volume_up);
        sideMute.setContentDescription(activity.getString(muted
                ? R.string.action_unmute : R.string.action_mute)
                + ". " + activity.getString(R.string.drag_hint));
    }

    public boolean handleBackPressed() {
        if (sidebarEnabled && barHidden) {
            setBarHidden(false);
            return true;
        }
        return false;
    }

    private void setBarHidden(boolean hidden) {
        if (barHidden == hidden) {
            return;
        }
        barHidden = hidden;
        AppConfig.setBarHidden(activity, hidden);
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
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                dp(BAR_WIDTH_DP), barHeight);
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
                AppConfig.sideOrder(activity), barSlots, showMute, showReload);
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
        dropLine = new View(activity);
        TypedValue accent = new TypedValue();
        activity.getTheme().resolveAttribute(android.R.attr.colorAccent, accent, true);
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

        dragIcon = new ImageView(activity);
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
                AppConfig.sideOrder(activity), barSlots, showMute, showReload);
        String order = SideBarOrder.swap(fitted, from, target);
        AppConfig.setSideOrder(activity, order);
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
        return Math.round(value * activity.getResources().getDisplayMetrics().density);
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

    private void animateSideBar(final boolean hidden) {
        final int extent = dp(BAR_WIDTH_DP);
        final int duration = AppConfig.animationDuration(activity);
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
                                SideBarController.this.listener.openDshPanel(side);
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
}
