package dev.markus.dsh.ui;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;

/**
 * Fundo leve para o edge-to-edge: pinta a área central com a cor da tela e
 * apenas as faixas de insets com a cor das barras do sistema.
 */
public final class SystemBarScrimDrawable extends Drawable {

    private final Paint paint = new Paint();
    private int backgroundColor;
    private int barColor;
    private int insetLeft;
    private int insetTop;
    private int insetRight;
    private int insetBottom;
    private boolean fillCenter = true;

    public SystemBarScrimDrawable(int backgroundColor, int barColor) {
        this.backgroundColor = backgroundColor;
        this.barColor = barColor;
        paint.setStyle(Paint.Style.FILL);
    }

    public void configure(int backgroundColor, int barColor,
                          int left, int top, int right, int bottom) {
        int safeLeft = Math.max(0, left);
        int safeTop = Math.max(0, top);
        int safeRight = Math.max(0, right);
        int safeBottom = Math.max(0, bottom);
        if (this.backgroundColor == backgroundColor
                && this.barColor == barColor
                && insetLeft == safeLeft
                && insetTop == safeTop
                && insetRight == safeRight
                && insetBottom == safeBottom) {
            return;
        }
        this.backgroundColor = backgroundColor;
        this.barColor = barColor;
        insetLeft = safeLeft;
        insetTop = safeTop;
        insetRight = safeRight;
        insetBottom = safeBottom;
        invalidateSelf();
    }

    public void setColors(int backgroundColor, int barColor) {
        if (this.backgroundColor == backgroundColor && this.barColor == barColor) {
            return;
        }
        this.backgroundColor = backgroundColor;
        this.barColor = barColor;
        invalidateSelf();
    }

    public void setFillCenter(boolean fillCenter) {
        if (this.fillCenter == fillCenter) {
            return;
        }
        this.fillCenter = fillCenter;
        invalidateSelf();
    }

    @Override
    public void draw(Canvas canvas) {
        Rect bounds = getBounds();
        if (bounds.isEmpty()) {
            return;
        }
        int left = bounds.left;
        int top = bounds.top;
        int right = bounds.right;
        int bottom = bounds.bottom;
        if (fillCenter) {
            paint.setColor(backgroundColor);
            canvas.drawRect(left, top, right, bottom, paint);
        }
        if (insetLeft == 0 && insetTop == 0
                && insetRight == 0 && insetBottom == 0) {
            return;
        }
        paint.setColor(barColor);
        if (insetTop > 0) {
            canvas.drawRect(left, top, right, Math.min(bottom, top + insetTop), paint);
        }
        if (insetBottom > 0) {
            canvas.drawRect(left, Math.max(top, bottom - insetBottom), right, bottom, paint);
        }
        if (insetLeft > 0) {
            canvas.drawRect(left, top, Math.min(right, left + insetLeft), bottom, paint);
        }
        if (insetRight > 0) {
            canvas.drawRect(Math.max(left, right - insetRight), top, right, bottom, paint);
        }
    }

    @Override
    public void setAlpha(int alpha) {
        paint.setAlpha(alpha);
        invalidateSelf();
    }

    @Override
    public void setColorFilter(ColorFilter colorFilter) {
        paint.setColorFilter(colorFilter);
        invalidateSelf();
    }

    @Override
    @SuppressWarnings("deprecation")
    public int getOpacity() {
        return fillCenter ? PixelFormat.OPAQUE : PixelFormat.TRANSLUCENT;
    }
}
