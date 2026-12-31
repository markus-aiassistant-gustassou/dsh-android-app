package dev.markus.dsh.ui;

/**
 * Decide se um arrasto horizontal para a direita pode fechar a tela.
 * Classe pura para testar na JVM.
 */
public final class SwipeDismissRules {

    static final float HORIZONTAL_RATIO = 1.5f;
    static final float DISMISS_FRACTION = 0.25f;
    static final float FLING_VELOCITY_DP = 800f;

    private SwipeDismissRules() {
    }

    public static boolean shouldStart(float dx, float dy, float touchSlop) {
        return dx > touchSlop && dx >= Math.abs(dy) * HORIZONTAL_RATIO;
    }

    public static float progress(float dx, float width) {
        if (width <= 0f || dx <= 0f) {
            return 0f;
        }
        return Math.min(1f, dx / width);
    }

    public static float translationPx(float dx, float width) {
        if (width <= 0f || dx <= 0f) {
            return 0f;
        }
        return Math.min(width, dx);
    }

    public static boolean shouldDismiss(float dx, float width,
                                        float velocityX, float density) {
        if (width <= 0f || dx <= 0f) {
            return false;
        }
        if (dx >= width * DISMISS_FRACTION) {
            return true;
        }
        return density > 0f && velocityX >= FLING_VELOCITY_DP * density;
    }

    public static int scrimAlpha(float progress, int maxAlpha) {
        if (maxAlpha <= 0 || progress <= 0f || progress >= 1f) {
            return 0;
        }
        return Math.round(maxAlpha * (1f - progress));
    }
}
