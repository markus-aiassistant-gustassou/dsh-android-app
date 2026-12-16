package dev.markus.dsh.sidebar;

/**
 * Regras puras dos gestos de deslizar na barra lateral nativa. O deslize
 * para fora esconde a barra; o toque curto continua sendo clique.
 */
public final class SideBarDragRules {

    private SideBarDragRules() {
    }

    public static boolean isHideSwipe(boolean leftBar, float dx, float dy, int threshold) {
        if (leftBar) {
            return Math.abs(dx) > Math.abs(dy) && dx < -threshold;
        }
        return Math.abs(dx) > Math.abs(dy) && dx > threshold;
    }

    public static boolean isTap(float dx, float dy, int threshold) {
        return Math.abs(dx) < threshold && Math.abs(dy) < threshold;
    }

    /**
     * A alça que mostra a barra nativa abre no toque curto; o arrasto só abre
     * quando o deslize da barra está ligado.
     */
    public static boolean shouldOpenHandle(boolean dragEnabled, float dx, float dy,
                                            int threshold) {
        return dragEnabled || isTap(dx, dy, threshold);
    }
}
