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
     * Arrasto horizontal da seta que fecha a barra. Diferente do arrasto no
     * fundo da barra, vale para os dois lados: a seta é um controle de fechar,
     * então puxá-la para dentro ou para fora faz a mesma coisa.
     */
    public static boolean isArrowHideSwipe(float dx, float dy, int threshold) {
        return Math.abs(dx) > Math.abs(dy) && Math.abs(dx) > threshold;
    }

    /**
     * A alça que mostra a barra nativa abre no toque curto; o arrasto só abre
     * quando o deslize da barra está ligado.
     */
    public static boolean shouldOpenHandle(boolean dragEnabled, float dx, float dy,
                                            int threshold) {
        return dragEnabled || isTap(dx, dy, threshold);
    }

    /**
     * Margem lateral da alça oculta. Com o arrasto desligado, ela fica colada
     * na borda, como sempre. Com o arrasto ligado, fica fora da faixa em que o
     * sistema reconhece o gesto de voltar, para o Android não cancelar o
     * arrasto; se o aparelho não informar a faixa, usa o mínimo seguro.
     */
    public static int handleEdgeMarginPx(boolean dragEnabled, int baseMarginPx,
                                         int gestureInsetPx, int gapPx, int safeMinimumPx) {
        if (!dragEnabled) {
            return baseMarginPx;
        }
        int safeInset = Math.max(0, gestureInsetPx);
        return Math.max(safeMinimumPx, safeInset + gapPx);
    }
}
