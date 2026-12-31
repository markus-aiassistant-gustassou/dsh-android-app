package dev.markus.dsh.ui;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityManager;
import android.view.animation.DecelerateInterpolator;
import android.widget.AbsSeekBar;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.FrameLayout;
import androidx.core.content.ContextCompat;
import com.google.android.material.slider.RangeSlider;
import com.google.android.material.slider.Slider;
import com.google.android.material.textfield.TextInputLayout;
import dev.markus.dsh.R;

/**
 * Contêiner de uma página que acompanha o dedo ao ser arrastada para a
 * direita e pode fechar a tela. O filho precisa ser opaco; o contêiner desenha
 * o fundo escurecido e a página translúcida por trás deixa a tela anterior
 * aparecer.
 */
public final class SwipeDismissLayout extends FrameLayout {

    private static final long SETTLE_DURATION_MS = 160L;
    private static final long DISMISS_DURATION_MS = 180L;

    public interface OnDismissListener {
        void onDismiss();
    }

    private final int touchSlop;
    private final int maxScrimAlpha;
    private final Paint scrimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private OnDismissListener listener;
    private VelocityTracker velocityTracker;
    private ValueAnimator animator;
    private int activePointerId = -1;
    private float startX;
    private float startY;
    private float translation;
    private int scrimAlpha;
    private boolean tracking;
    private boolean dragging;
    private boolean settling;
    private boolean dismissed;
    private boolean excludedDown;
    private boolean swipeEnabled = true;

    public SwipeDismissLayout(Context context, AttributeSet attrs) {
        super(context, attrs);
        setWillNotDraw(false);
        touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
        int scrimColor = ContextCompat.getColor(context, R.color.swipe_dismiss_scrim);
        maxScrimAlpha = Color.alpha(scrimColor);
        scrimPaint.setColor(scrimColor);
    }

    public void setOnDismissListener(OnDismissListener listener) {
        this.listener = listener;
    }

    public void setSwipeEnabled(boolean enabled) {
        if (swipeEnabled == enabled) {
            return;
        }
        swipeEnabled = enabled;
        if (!enabled) {
            cancelInteraction();
        }
    }

    public void cancelInteraction() {
        if (animator != null) {
            ValueAnimator running = animator;
            animator = null;
            running.cancel();
        }
        dragging = false;
        tracking = false;
        settling = false;
        activePointerId = -1;
        releaseVelocityTracker();
        if (getParent() != null) {
            getParent().requestDisallowInterceptTouchEvent(false);
        }
        resetVisual();
    }

    @Override
    protected void onDetachedFromWindow() {
        cancelInteraction();
        super.onDetachedFromWindow();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (oldw != 0 && oldw != w) {
            cancelInteraction();
        }
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            excludedDown = touchExplorationEnabled()
                    || excludedTarget(event.getX(), event.getY());
        }
        if ((action == MotionEvent.ACTION_UP
                || action == MotionEvent.ACTION_CANCEL)
                && !dragging && !settling) {
            clearTracking();
        }
        return super.dispatchTouchEvent(event);
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: {
                clearTracking();
                if (settling) {
                    return true;
                }
                if (!canStart(event)) {
                    return false;
                }
                startX = event.getX();
                startY = event.getY();
                activePointerId = event.getPointerId(0);
                tracking = true;
                velocityTracker = VelocityTracker.obtain();
                velocityTracker.addMovement(event);
                return false;
            }
            case MotionEvent.ACTION_POINTER_DOWN:
                clearTracking();
                return false;
            case MotionEvent.ACTION_MOVE: {
                if (!tracking) {
                    return false;
                }
                int index = event.findPointerIndex(activePointerId);
                if (index < 0) {
                    clearTracking();
                    return false;
                }
                float x = event.getX(index);
                float y = event.getY(index);
                if (velocityTracker != null) {
                    velocityTracker.addMovement(event);
                }
                float dx = x - startX;
                float dy = y - startY;
                if (SwipeDismissRules.shouldStart(dx, dy, touchSlop)) {
                    beginDrag();
                    updateDrag(dx);
                    return true;
                }
                if (dx < -touchSlop
                        || (Math.abs(dy) > touchSlop && Math.abs(dy) > Math.abs(dx))) {
                    clearTracking();
                }
                return false;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                clearTracking();
                return false;
            default:
                return false;
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (settling) {
            if (event.getActionMasked() == MotionEvent.ACTION_UP
                    || event.getActionMasked() == MotionEvent.ACTION_CANCEL) {
                if (getParent() != null) {
                    getParent().requestDisallowInterceptTouchEvent(false);
                }
            }
            return true;
        }
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                return true;
            case MotionEvent.ACTION_POINTER_DOWN:
                if (dragging) {
                    settleBack();
                }
                return true;
            case MotionEvent.ACTION_MOVE: {
                if (!dragging) {
                    return true;
                }
                int index = event.findPointerIndex(activePointerId);
                if (index < 0) {
                    settleBack();
                    return true;
                }
                if (velocityTracker != null) {
                    velocityTracker.addMovement(event);
                }
                updateDrag(event.getX(index) - startX);
                return true;
            }
            case MotionEvent.ACTION_UP: {
                if (!dragging) {
                    return true;
                }
                if (velocityTracker != null) {
                    velocityTracker.addMovement(event);
                    velocityTracker.computeCurrentVelocity(1000);
                }
                float velocityX = velocityTracker == null
                        ? 0f : velocityTracker.getXVelocity(activePointerId);
                finishDrag(velocityX);
                return true;
            }
            case MotionEvent.ACTION_CANCEL:
                if (dragging) {
                    settleBack();
                }
                return true;
            default:
                return true;
        }
    }

    @Override
    protected void dispatchDraw(Canvas canvas) {
        if (scrimAlpha > 0) {
            scrimPaint.setAlpha(scrimAlpha);
            canvas.drawRect(0f, 0f, getWidth(), getHeight(), scrimPaint);
        }
        super.dispatchDraw(canvas);
    }

    private boolean canStart(MotionEvent event) {
        return listener != null
                && isEnabled()
                && swipeEnabled
                && !dismissed
                && !excludedDown
                && event.getPointerCount() == 1;
    }

    private void beginDrag() {
        tracking = false;
        dragging = true;
        if (getParent() != null) {
            getParent().requestDisallowInterceptTouchEvent(true);
        }
    }

    private void updateDrag(float dx) {
        View child = getChildAt(0);
        if (child == null) {
            return;
        }
        float width = getWidth();
        translation = SwipeDismissRules.translationPx(dx, width);
        child.setTranslationX(translation);
        setScrimProgress(SwipeDismissRules.progress(dx, width));
    }

    private void finishDrag(float velocityX) {
        dragging = false;
        tracking = false;
        activePointerId = -1;
        releaseVelocityTracker();
        if (getParent() != null) {
            getParent().requestDisallowInterceptTouchEvent(false);
        }
        float width = getWidth();
        float density = getResources().getDisplayMetrics().density;
        boolean dismiss = listener != null && SwipeDismissRules.shouldDismiss(
                translation, width, velocityX, density);
        if (dismiss) {
            animateTo(width, true, DISMISS_DURATION_MS);
        } else {
            animateTo(0f, false, SETTLE_DURATION_MS);
        }
    }

    private void settleBack() {
        dragging = false;
        tracking = false;
        activePointerId = -1;
        releaseVelocityTracker();
        if (getParent() != null) {
            getParent().requestDisallowInterceptTouchEvent(false);
        }
        animateTo(0f, false, SETTLE_DURATION_MS);
    }

    private void animateTo(float target, boolean dismiss, long duration) {
        if (animator != null) {
            ValueAnimator running = animator;
            animator = null;
            running.cancel();
        }
        settling = true;
        final ValueAnimator next = ValueAnimator.ofFloat(translation, target);
        animator = next;
        next.setDuration(duration);
        next.setInterpolator(new DecelerateInterpolator());
        next.addUpdateListener(animation -> {
            if (animator != animation) {
                return;
            }
            translation = (Float) animation.getAnimatedValue();
            View child = getChildAt(0);
            if (child != null) {
                child.setTranslationX(translation);
            }
            float width = getWidth();
            setScrimProgress(width > 0f ? translation / width : 0f);
        });
        next.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                if (animator != animation) {
                    return;
                }
                animator = null;
                settling = false;
                if (dismiss) {
                    if (listener != null && !dismissed) {
                        dismissed = true;
                        listener.onDismiss();
                    }
                } else {
                    resetVisual();
                }
            }
        });
        next.start();
    }

    private void resetVisual() {
        translation = 0f;
        scrimAlpha = 0;
        View child = getChildAt(0);
        if (child != null) {
            child.setTranslationX(0f);
        }
        invalidate();
    }

    private void setScrimProgress(float progress) {
        int next = SwipeDismissRules.scrimAlpha(progress, maxScrimAlpha);
        if (scrimAlpha != next) {
            scrimAlpha = next;
            invalidate();
        }
    }

    private void clearTracking() {
        tracking = false;
        activePointerId = -1;
        releaseVelocityTracker();
    }

    private void releaseVelocityTracker() {
        if (velocityTracker != null) {
            velocityTracker.recycle();
            velocityTracker = null;
        }
    }

    private boolean touchExplorationEnabled() {
        AccessibilityManager manager = (AccessibilityManager) getContext()
                .getSystemService(Context.ACCESSIBILITY_SERVICE);
        return manager != null && manager.isTouchExplorationEnabled();
    }

    private boolean excludedTarget(float x, float y) {
        View child = getChildAt(0);
        return child != null && excludedAt(child, x, y);
    }

    private boolean excludedAt(View view, float x, float y) {
        if (view.getVisibility() != View.VISIBLE
                || x < 0f || y < 0f
                || x >= view.getWidth() || y >= view.getHeight()) {
            return false;
        }
        if (isExcluded(view)) {
            return true;
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int index = group.getChildCount() - 1; index >= 0; index--) {
                View child = group.getChildAt(index);
                if (child.getVisibility() != View.VISIBLE) {
                    continue;
                }
                float childX = x + group.getScrollX()
                        - child.getLeft() - child.getTranslationX();
                float childY = y + group.getScrollY()
                        - child.getTop() - child.getTranslationY();
                if (childX >= 0f && childY >= 0f
                        && childX < child.getWidth() && childY < child.getHeight()) {
                    return excludedAt(child, childX, childY);
                }
            }
        }
        return false;
    }

    private boolean isExcluded(View view) {
        return view instanceof EditText
                || view instanceof TextInputLayout
                || view instanceof CompoundButton
                || view instanceof AbsSeekBar
                || view instanceof Slider
                || view instanceof RangeSlider
                || view.canScrollHorizontally(-1)
                || view.canScrollHorizontally(1);
    }
}
