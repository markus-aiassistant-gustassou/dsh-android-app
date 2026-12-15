package dev.markus.dsh;

import android.annotation.SuppressLint;
import android.content.Context;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.ViewConfiguration;
import android.widget.FrameLayout;

/**
 * Envolve apenas o WebView. Um arrasto que começa junto a uma borda e vai
 * para dentro abre o painel do DSH daquele lado. Com um painel aberto, um
 * arrasto para fora fecha esse painel. Toques comuns, rolagem e o puxar para
 * atualizar continuam com os filhos.
 */
public final class EdgeSwipeLayout extends FrameLayout {

    private static final int EDGE_WIDTH_DP = 24;
    private static final int DISTANCE_DP = 40;

    interface OnEdgeSwipeListener {
        void onEdgeSwipe(EdgeSwipeRules.Side side, boolean opening);
    }

    private final float edgeWidthPx;
    private final float distancePx;
    private final float touchSlopPx;
    private OnEdgeSwipeListener listener;
    private boolean swipeEnabled = true;
    private boolean tracking;
    private boolean intercepted;
    private boolean closingMode;
    private boolean leftOpen;
    private boolean rightOpen;
    private float startX;
    private float startY;
    private int activePointerId = -1;
    private EdgeSwipeRules.Side pendingSide;
    private boolean pendingOpening;

    public EdgeSwipeLayout(Context context, AttributeSet attrs) {
        super(context, attrs);
        float density = context.getResources().getDisplayMetrics().density;
        edgeWidthPx = EDGE_WIDTH_DP * density;
        distancePx = DISTANCE_DP * density;
        touchSlopPx = ViewConfiguration.get(context).getScaledTouchSlop();
    }

    void setOnEdgeSwipeListener(OnEdgeSwipeListener listener) {
        this.listener = listener;
    }

    void setSwipeEnabled(boolean enabled) {
        swipeEnabled = enabled;
        if (!enabled) {
            clearGesture();
        }
    }

    void setOpenPanels(boolean leftOpen, boolean rightOpen) {
        this.leftOpen = leftOpen;
        this.rightOpen = rightOpen;
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: {
                clearGesture();
                if (!swipeEnabled || event.getPointerCount() != 1) {
                    return false;
                }
                startX = event.getX();
                startY = event.getY();
                closingMode = leftOpen || rightOpen;
                if (closingMode || startX <= edgeWidthPx
                        || startX >= getWidth() - edgeWidthPx) {
                    tracking = true;
                    activePointerId = event.getPointerId(0);
                }
                return false;
            }
            case MotionEvent.ACTION_POINTER_DOWN:
                clearGesture();
                return false;
            case MotionEvent.ACTION_MOVE: {
                if (!tracking || pendingSide != null) {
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
                if (Math.abs(dy) > touchSlopPx && Math.abs(dy) > Math.abs(dx)) {
                    tracking = false;
                    return false;
                }
                EdgeSwipeRules.Side side;
                if (closingMode) {
                    side = EdgeSwipeRules.closingSide(
                            leftOpen, rightOpen, dx, dy, distancePx);
                } else {
                    boolean leftEdge = startX <= edgeWidthPx;
                    if (leftEdge ? dx < -touchSlopPx : dx > touchSlopPx) {
                        tracking = false;
                        return false;
                    }
                    side = EdgeSwipeRules.decide(
                            getWidth(), edgeWidthPx, distancePx,
                            startX, startY, x, y);
                }
                if (side != null) {
                    pendingSide = side;
                    pendingOpening = !closingMode;
                    intercepted = true;
                    tracking = false;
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

    // Só consome o arrasto já interceptado; toques simples ficam com o WebView.
    @SuppressLint("ClickableViewAccessibility")
    @Override
    public boolean onTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_UP: {
                EdgeSwipeRules.Side side = pendingSide;
                boolean opening = pendingOpening;
                clearGesture();
                if (side != null && swipeEnabled && listener != null) {
                    listener.onEdgeSwipe(side, opening);
                }
                return true;
            }
            case MotionEvent.ACTION_POINTER_DOWN:
            case MotionEvent.ACTION_POINTER_UP:
                pendingSide = null;
                return true;
            case MotionEvent.ACTION_CANCEL:
                clearGesture();
                return true;
            default:
                return true;
        }
    }

    private void clearGesture() {
        tracking = false;
        intercepted = false;
        closingMode = false;
        activePointerId = -1;
        pendingSide = null;
        pendingOpening = false;
    }
}
