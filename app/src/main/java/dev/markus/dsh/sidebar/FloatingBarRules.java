package dev.markus.dsh.sidebar;

/**
 * Geometria pura do modo flutuante da barra lateral: encaixe na borda maior,
 * velocidade do arrasto, troca entre barra expandida e bolinha recolhida com
 * o centro preservado, e posição normalizada. Não toca em views.
 *
 * A conta de encaixe e de velocidade segue o menu flutuante do Remote Desk
 * (`ui/PointerMath.kt` daquele app), adaptada para centro em vez de canto.
 */
final class FloatingBarRules {

    static final float MAX_VELOCITY_PX_PER_SEC = 4000f;

    private FloatingBarRules() {
    }

    static float[] clampVelocity(float vx, float vy) {
        return clampVelocity(vx, vy, MAX_VELOCITY_PX_PER_SEC);
    }

    static float[] clampVelocity(float vx, float vy, float maxPxPerSec) {
        if (maxPxPerSec <= 0f) {
            return new float[]{0f, 0f};
        }
        float magnitude = (float) Math.hypot(vx, vy);
        if (magnitude <= maxPxPerSec || magnitude == 0f) {
            return new float[]{vx, vy};
        }
        float scale = maxPxPerSec / magnitude;
        return new float[]{vx * scale, vy * scale};
    }

    /**
     * Encaixa o centro na borda maior mais próxima. Retrato: esquerda ou
     * direita, com a altura livre entre os insets. Paisagem: superior ou
     * inferior, com a largura livre. Centro exatamente na metade escolhe a
     * segunda borda, como no Remote Desk.
     */
    static float[] snapToLongEdge(float centerX, float centerY,
                                  float viewW, float viewH,
                                  float containerW, float containerH,
                                  float topInset, float bottomInset) {
        if (containerW <= 0f || containerH <= 0f) {
            return new float[]{centerX, centerY};
        }
        if (containerH >= containerW) {
            float snappedX = centerX < containerW / 2f
                    ? viewW / 2f : containerW - viewW / 2f;
            return new float[]{
                    clampCenterAxis(snappedX, viewW, containerW),
                    clampCenterAxis(centerY, viewH, containerH, topInset, bottomInset)};
        }
        float snappedY = centerY < containerH / 2f
                ? topInset + viewH / 2f : containerH - bottomInset - viewH / 2f;
        return new float[]{
                clampCenterAxis(centerX, viewW, containerW),
                clampCenterAxis(snappedY, viewH, containerH, topInset, bottomInset)};
    }

    static float[] clampCenter(float centerX, float centerY,
                               float viewW, float viewH,
                               float containerW, float containerH,
                               float topInset, float bottomInset) {
        return new float[]{
                clampCenterAxis(centerX, viewW, containerW),
                clampCenterAxis(centerY, viewH, containerH, topInset, bottomInset)};
    }

    static float[] expandedTopLeftFromBall(float ballX, float ballY, float ballSize,
                                           float expandedW, float expandedH,
                                           float maxX, float maxY) {
        float centerX = ballX + ballSize / 2f;
        float centerY = ballY + ballSize / 2f;
        return new float[]{
                clampTopLeft(centerX - expandedW / 2f, maxX),
                clampTopLeft(centerY - expandedH / 2f, maxY)};
    }

    static float[] ballTopLeftFromExpanded(float expandedX, float expandedY,
                                           float expandedW, float expandedH,
                                           float ballSize, float maxX, float maxY) {
        float centerX = expandedX + expandedW / 2f;
        float centerY = expandedY + expandedH / 2f;
        return new float[]{
                clampTopLeft(centerX - ballSize / 2f, maxX),
                clampTopLeft(centerY - ballSize / 2f, maxY)};
    }

    static float ratioForCenter(float center, float containerSize) {
        if (containerSize <= 0f || Float.isNaN(center)) {
            return 0.5f;
        }
        return clamp01(center / containerSize);
    }

    static float centerForRatio(float ratio, float containerSize, float viewSize) {
        float safeRatio = Float.isNaN(ratio) ? 0.5f : clamp01(ratio);
        return clampCenterAxis(safeRatio * containerSize, viewSize, containerSize);
    }

    private static float clampCenterAxis(float center, float viewSize, float containerSize) {
        return clampCenterAxis(center, viewSize, containerSize, 0f, 0f);
    }

    private static float clampCenterAxis(float center, float viewSize, float containerSize,
                                         float topInset, float bottomInset) {
        if (containerSize <= 0f) {
            return center;
        }
        float min = topInset + viewSize / 2f;
        float max = containerSize - bottomInset - viewSize / 2f;
        if (max < min) {
            return containerSize / 2f;
        }
        if (Float.isNaN(center)) {
            return containerSize / 2f;
        }
        return Math.max(min, Math.min(max, center));
    }

    private static float clampTopLeft(float value, float max) {
        return Math.max(0f, Math.min(Math.max(0f, max), value));
    }

    private static float clamp01(float value) {
        return Math.max(0f, Math.min(1f, value));
    }
}
