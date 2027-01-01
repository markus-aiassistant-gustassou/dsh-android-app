package dev.markus.dsh.web;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Rect;
import android.util.AttributeSet;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.ViewConfiguration;
import android.widget.FrameLayout;
import androidx.core.view.ViewCompat;
import java.util.ArrayList;
import java.util.List;
import dev.markus.dsh.config.AppModules;
import dev.markus.dsh.config.ModuleId;



/**
 * Envolve apenas o WebView. Um arrasto que começa junto a uma borda e vai
 * para dentro abre o painel do DSH daquele lado. Com um painel aberto, um
 * arrasto para fora fecha esse painel. Com uma página de plugin aberta, um
 * arrasto para a esquerda fecha a página. Os dois gestos têm ligação própria.
 * Toques comuns, rolagem e o puxar para atualizar continuam com os filhos.
 */
public final class EdgeSwipeLayout extends FrameLayout {

    private static final int EDGE_WIDTH_DP = 48;
    private static final int OPEN_DISTANCE_DP = 28;
    private static final int CLOSE_DISTANCE_DP = 36;
    private static final int PLUGIN_CLOSE_DISTANCE_DP = 16;

    public interface OnEdgeSwipeListener {
        void onEdgeSwipe(EdgeSwipeRules.Side side, boolean opening);
        void onPluginPageSwipe();
    }

    private final float edgeWidthPx;
    private final float openDistancePx;
    private final float closeDistancePx;
    private final float pluginCloseDistancePx;
    private final float touchSlopPx;
    private OnEdgeSwipeListener listener;
    private boolean panelSwipeEnabled = true;
    private boolean pluginSwipeEnabled = true;
    private boolean tracking;
    private boolean intercepted;
    private boolean closingMode;
    private boolean leftOpen;
    private boolean rightOpen;
    private boolean pluginPageDismissible;
    private boolean exclusionLeft;
    private boolean exclusionRight;
    private volatile boolean horizontalContent;
    private volatile boolean planHandleDrag;
    private float startX;
    private float startY;
    private int activePointerId = -1;

    public EdgeSwipeLayout(Context context, AttributeSet attrs) {
        super(context, attrs);
        float density = context.getResources().getDisplayMetrics().density;
        edgeWidthPx = EDGE_WIDTH_DP * density;
        openDistancePx = OPEN_DISTANCE_DP * density;
        closeDistancePx = CLOSE_DISTANCE_DP * density;
        pluginCloseDistancePx = PLUGIN_CLOSE_DISTANCE_DP * density;
        touchSlopPx = ViewConfiguration.get(context).getScaledTouchSlop();
    }

    public void setOnEdgeSwipeListener(OnEdgeSwipeListener listener) {
        this.listener = listener;
    }

    public void setPanelSwipeEnabled(boolean enabled) {
        panelSwipeEnabled = enabled;
        if (!enabled) {
            clearGesture();
        }
    }

    public void setPluginSwipeEnabled(boolean enabled) {
        pluginSwipeEnabled = enabled;
        if (!enabled) {
            clearGesture();
        }
    }

    public void setOpenPanels(boolean leftOpen, boolean rightOpen) {
        this.leftOpen = leftOpen;
        this.rightOpen = rightOpen;
    }

    public void setPluginPageDismissible(boolean dismissible) {
        pluginPageDismissible = dismissible;
        if (!dismissible && !leftOpen && !rightOpen) {
            clearGesture();
        }
    }

    public void setHorizontalContent(boolean horizontal) {
        horizontalContent = horizontal;
    }

    public void setPlanHandleDrag(boolean blocked) {
        this.planHandleDrag = blocked;
    }

    public void setGestureExclusionSides(boolean left, boolean right) {
        exclusionLeft = left;
        exclusionRight = right;
        applyGestureExclusionRects();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        applyGestureExclusionRects();
    }

    private void applyGestureExclusionRects() {
        List<GestureExclusionRules.ExclusionRect> bands = GestureExclusionRules.compute(
                getWidth(), getHeight(), getResources().getDisplayMetrics().density,
                exclusionLeft, exclusionRight);
        List<Rect> rects = new ArrayList<>(bands.size());
        for (GestureExclusionRules.ExclusionRect band : bands) {
            rects.add(new Rect(band.left, band.top, band.right, band.bottom));
        }
        ViewCompat.setSystemGestureExclusionRects(this, rects);
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: {
                clearGesture();
                // horizontalContent é atualizado pelo touchstart/touchend da
                // página e limpo ao fechar painel ou recarregar. Não zere aqui
                // para não sobrescrever o touchstart concorrente do WebView.
                if (event.getPointerCount() != 1) {
                    return false;
                }
                startX = event.getX();
                startY = event.getY();
                boolean panelClosing = panelSwipeEnabled && (leftOpen || rightOpen);
                boolean pluginClosing = pluginSwipeEnabled && pluginPageDismissible
                        && !leftOpen && !rightOpen;
                closingMode = panelClosing || pluginClosing;
                boolean edgeStart = panelSwipeEnabled
                        && (startX <= edgeWidthPx
                        || startX >= getWidth() - edgeWidthPx);
                if (closingMode || edgeStart) {
                    tracking = true;
                    activePointerId = event.getPointerId(0);
                }
                return false;
            }
            case MotionEvent.ACTION_POINTER_DOWN:
                clearGesture();
                return false;
            case MotionEvent.ACTION_MOVE: {
                if (!tracking) {
                    return intercepted;
                }
                int index = event.findPointerIndex(activePointerId);
                if (index < 0) {
                    clearGesture();
                    return false;
                }
                float x = event.getX(index);
                float y = event.getY(index);
                float dx = x - startX;
                float dy = y - startY;
                if (closingMode && horizontalContent) {
                    tracking = false;
                    return false;
                }
                if (Math.abs(dy) > touchSlopPx && Math.abs(dy) > Math.abs(dx)) {
                    tracking = false;
                    return false;
                }
                if (closingMode) {
                    EdgeSwipeRules.CloseTarget target = EdgeSwipeRules.closingTarget(
                            leftOpen, rightOpen, pluginPageDismissible,
                            panelSwipeEnabled, pluginSwipeEnabled,
                            planHandleDrag, dx, dy,
                            closeDistancePx, pluginCloseDistancePx);
                    if (target == null) {
                        return false;
                    }
                    intercepted = true;
                    tracking = false;
                    dispatchClose(target);
                    return true;
                }
                EdgeSwipeRules.Side side;
                boolean leftEdge = startX <= edgeWidthPx;
                if (leftEdge ? dx < -touchSlopPx : dx > touchSlopPx) {
                    tracking = false;
                    return false;
                }
                side = EdgeSwipeRules.decide(
                        getWidth(), edgeWidthPx, openDistancePx,
                        startX, startY, x, y);
                if (side != null) {
                    intercepted = true;
                    tracking = false;
                    dispatch(side, true);
                    return true;
                }
                return false;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                clearGesture();
                return false;
            default:
                return false;
        }
    }

    // O gesto dispara ao cruzar o limite, ainda com o dedo na tela. Depois
    // disso o restante do toque é consumido até soltar.
    @SuppressLint("ClickableViewAccessibility")
    @Override
    public boolean onTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                clearGesture();
                return true;
            default:
                return true;
        }
    }

    private void dispatch(EdgeSwipeRules.Side side, boolean opening) {
        if (panelSwipeEnabled && listener != null) {
            if (AppModules.isEnabled(getContext(), ModuleId.HAPTIC_FEEDBACK)) {
                performHapticFeedback(opening
                        ? HapticFeedbackConstants.CLOCK_TICK
                        : HapticFeedbackConstants.CONTEXT_CLICK);
            }
            listener.onEdgeSwipe(side, opening);
        }
    }

    private void dispatchClose(EdgeSwipeRules.CloseTarget target) {
        if (target == EdgeSwipeRules.CloseTarget.PLUGIN_PAGE) {
            if (pluginSwipeEnabled && listener != null) {
                if (AppModules.isEnabled(getContext(), ModuleId.HAPTIC_FEEDBACK)) {
                    performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
                }
                listener.onPluginPageSwipe();
            }
            return;
        }
        dispatch(target == EdgeSwipeRules.CloseTarget.LEFT_PANEL
                ? EdgeSwipeRules.Side.LEFT : EdgeSwipeRules.Side.RIGHT, false);
    }

    private void clearGesture() {
        tracking = false;
        intercepted = false;
        closingMode = false;
        activePointerId = -1;
    }
}
