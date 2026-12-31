package dev.markus.dsh.sidebar;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;

import java.util.List;

import dev.markus.dsh.ui.ThemeUtil;

/**
 * Arrasto dos ícones da barra lateral: toque longo, ícone flutuante, destaque
 * do slot de destino e troca de posição. A barra informa os slots visíveis e
 * aplica a troca; este controlador cuida apenas do gesto e do desenho do
 * arrasto.
 */
final class SideBarDragController {

    interface Host {
        List<String> visibleSlots();

        int aboveCount(List<String> slots);

        int barLength();

        int barCrossLength();

        boolean horizontalBar();

        float density();

        int dp(int value);

        void setBarHidden(boolean hidden);

        boolean isBarHidden();

        boolean isHideSwipe(float dx, float dy, int threshold);

        void applyDrop(String draggedKey, int targetIndex);

        void onDragStarted(String key);

        void onDragEnded();

        void onBarTouched();
    }

    private final Activity activity;
    private final Host host;
    private final View sideBar;
    private final View content;
    private View dropLine;
    private ImageView dragIcon;
    private View dragButton;
    private boolean dragActive;
    private String draggedKey;
    private int dragTouchOffsetX;
    private int dragTouchOffsetY;
    private boolean tapOnly;
    private View pressButton;
    private Runnable pressLongPress;
    private float pressDownX;
    private float pressDownY;
    private List<String> dragSlots;
    private int dragAbove;
    private int dragBarLength;

    SideBarDragController(Activity activity, Host host, View sideBar, View content) {
        this.activity = activity;
        this.host = host;
        this.sideBar = sideBar;
        this.content = content;
    }

    /**
     * Com o deslize da barra desligado, os ícones aceitam só toque curto e o
     * gesto de arrasto fica inativo; os ouvintes continuam instalados.
     */
    void setTapOnly(boolean tapOnly) {
        this.tapOnly = tapOnly;
    }

    void createDropLine() {
        dropLine = new View(activity);
        applyDropLineColor();
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                host.dp(SideBarLayout.DROP_LINE_DP),
                host.dp(SideBarLayout.DROP_LINE_DP));
        lp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        dropLine.setLayoutParams(lp);
        dropLine.setVisibility(View.GONE);
        ((FrameLayout) sideBar).addView(dropLine);
    }

    void applyTheme() {
        if (dropLine != null) {
            applyDropLineColor();
        }
    }

    private void applyDropLineColor() {
        int color = ThemeUtil.accentColor(activity);
        GradientDrawable highlight = new GradientDrawable();
        highlight.setColor(Color.argb(48,
                Color.red(color), Color.green(color), Color.blue(color)));
        highlight.setCornerRadius(host.dp(16));
        dropLine.setBackground(highlight);
    }

    @SuppressLint("ClickableViewAccessibility")
    void installSideDrag(View button, String key, Runnable tapAction) {
        final int threshold = host.dp(24);
        final SideBarTapGate tapGate = new SideBarTapGate();
        button.setOnClickListener(v -> {
            if (tapGate.allow(SystemClock.elapsedRealtime())) {
                tapAction.run();
            }
        });
        button.setOnTouchListener((view, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    host.onBarTouched();
                    cancelPendingPress();
                    pressButton = button;
                    pressDownX = event.getX();
                    pressDownY = event.getY();
                    view.setPressed(true);
                    // O toque longo para reordenar ícones é independente do
                    // deslize lateral que abre e fecha a barra.
                    pressLongPress = () -> {
                        if (pressButton != button) {
                            return;
                        }
                        pressButton = null;
                        pressLongPress = null;
                        button.setPressed(false);
                        beginSideDrag(button, key, pressDownX, pressDownY);
                    };
                    view.postDelayed(pressLongPress, 400);
                    return true;
                case MotionEvent.ACTION_MOVE: {
                    float dx = event.getX() - pressDownX;
                    float dy = event.getY() - pressDownY;
                    if (dragActive && dragButton == button) {
                        moveSideDrag(event.getRawX(), event.getRawY());
                    } else if (Math.abs(dx) > threshold || Math.abs(dy) > threshold) {
                        cancelPendingPress();
                        view.setPressed(false);
                    }
                    return true;
                }
                case MotionEvent.ACTION_UP: {
                    view.setPressed(false);
                    cancelPendingPress();
                    if (dragActive && dragButton == button) {
                        endSideDrag(event.getRawX(), event.getRawY(),
                                event.getActionMasked() == MotionEvent.ACTION_UP);
                        return true;
                    }
                    float ux = event.getX() - pressDownX;
                    float uy = event.getY() - pressDownY;
                    if (!tapOnly && host.isHideSwipe(ux, uy, threshold)) {
                        host.setBarHidden(true);
                    } else if (SideBarDragRules.isTap(ux, uy, threshold)) {
                        view.performClick();
                    }
                    return true;
                }
                case MotionEvent.ACTION_CANCEL:
                    view.setPressed(false);
                    cancelPendingPress();
                    if (dragActive && dragButton == button) {
                        endSideDrag(event.getRawX(), event.getRawY(), false);
                    }
                    return true;
                default:
                    return true;
            }
        });
    }

    private void cancelPendingPress() {
        if (pressButton != null && pressLongPress != null) {
            pressButton.removeCallbacks(pressLongPress);
        }
        pressButton = null;
        pressLongPress = null;
    }

    private void beginSideDrag(View button, String key, float localX, float localY) {
        if (host.isBarHidden() || dragActive) {
            return;
        }
        dragSlots = host.visibleSlots();
        dragAbove = host.aboveCount(dragSlots);
        dragBarLength = host.barLength();
        dragActive = true;
        draggedKey = key;
        dragButton = button;
        host.onDragStarted(key);
        button.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        button.setAlpha(0.25f);

        dragIcon = new ImageView(activity);
        if (button instanceof ImageButton) {
            ImageButton imageButton = (ImageButton) button;
            dragIcon.setImageDrawable(imageButton.getDrawable());
            dragIcon.setImageTintList(imageButton.getImageTintList());
        }
        dragIcon.setAlpha(0.9f);
        dragIcon.setElevation(host.dp(8));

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
        float iconCenter = host.horizontalBar()
                ? lp.leftMargin + contentLoc[0] - barLoc[0] + dragIcon.getWidth() / 2f
                : lp.topMargin + contentLoc[1] - barLoc[1] + dragIcon.getHeight() / 2f;
        showDropLine(iconCenter);
    }

    private void endSideDrag(float rawX, float rawY, boolean apply) {
        cancelPendingPress();
        if (!dragActive) {
            return;
        }
        if (apply && dragIcon != null) {
            int[] barLoc = new int[2];
            sideBar.getLocationInWindow(barLoc);
            int[] contentLoc = new int[2];
            content.getLocationInWindow(contentLoc);
            FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) dragIcon.getLayoutParams();
            float iconCenterY = host.horizontalBar()
                    ? lp.leftMargin + contentLoc[0] - barLoc[0] + dragIcon.getWidth() / 2f
                    : lp.topMargin + contentLoc[1] - barLoc[1] + dragIcon.getHeight() / 2f;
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
        dragSlots = null;
        host.onDragEnded();
    }

    void cancelDrag() {
        cancelPendingPress();
        if (!dragActive) {
            return;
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
        dragSlots = null;
        host.onDragEnded();
    }

    private void showDropLine(float coord) {
        if (dropLine == null) {
            return;
        }
        List<String> slots = dragSlots != null ? dragSlots : host.visibleSlots();
        if (slots.isEmpty()) {
            return;
        }
        int target = Math.max(0, Math.min(targetIndex(coord), slots.size() - 1));
        int above = dragSlots != null ? dragAbove : host.aboveCount(slots);
        int barLength = dragSlots != null ? dragBarLength : host.barLength();
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) dropLine.getLayoutParams();
        int half = host.dp(SideBarLayout.DROP_LINE_DP / 2);
        int crossCentered = (host.barCrossLength() - host.dp(SideBarLayout.DROP_LINE_DP)) / 2;
        if (host.horizontalBar()) {
            int centerX = SideBarLayout.slotCenterX(target, barLength, slots,
                    above, host.density());
            lp.gravity = Gravity.TOP | Gravity.LEFT;
            lp.leftMargin = centerX - half;
            lp.topMargin = crossCentered;
        } else {
            int centerY = SideBarLayout.slotCenter(target, barLength, slots,
                    above, host.density());
            lp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
            lp.leftMargin = 0;
            lp.topMargin = centerY - half;
        }
        dropLine.setLayoutParams(lp);
        dropLine.setVisibility(View.VISIBLE);
    }

    private void hideDropLine() {
        if (dropLine != null) {
            dropLine.setVisibility(View.GONE);
        }
    }

    private int targetIndex(float coord) {
        List<String> slots = dragSlots != null ? dragSlots : host.visibleSlots();
        int barLength = dragSlots != null ? dragBarLength : host.barLength();
        int above = dragSlots != null ? dragAbove : host.aboveCount(slots);
        return SideBarLayout.targetIndex(coord, barLength, slots, above, host.density());
    }

    private void applyDrop(float coord) {
        if (draggedKey == null) {
            return;
        }
        List<String> slots = host.visibleSlots();
        int from = slots.indexOf(draggedKey);
        if (from < 0) {
            return;
        }
        int target = Math.max(0, Math.min(targetIndex(coord), slots.size() - 1));
        host.applyDrop(draggedKey, target);
    }
}
