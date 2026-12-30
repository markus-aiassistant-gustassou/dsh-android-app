package dev.markus.dsh.browser;

/**
 * Regras puras da caixa do painel do navegador, sem dependência do Android.
 *
 * O script na página mede o corpo da aba do DSH em pixels CSS. O painel
 * nativo precisa dessa caixa em pixels físicos, deslocada para dentro do
 * contêiner do app e cortada aos limites dele. Caixa inválida ou totalmente
 * fora do contêiner não gera painel nenhum.
 */
public final class BrowserPaneRules {

    public static final class Frame {
        public final double x;
        public final double y;
        public final double width;
        public final double height;
        public final double dpr;

        public Frame(double x, double y, double width, double height, double dpr) {
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
            this.dpr = dpr;
        }
    }

    public static final class Box {
        public final int left;
        public final int top;
        public final int width;
        public final int height;

        private Box(int left, int top, int width, int height) {
            this.left = left;
            this.top = top;
            this.width = width;
            this.height = height;
        }
    }

    /** Máximo de sessões de navegador mantidas vivas ao mesmo tempo. */
    static final int MAX_SESSIONS = 4;

    private BrowserPaneRules() {
    }

    public static Box toBox(Frame frame, double offsetX, double offsetY,
                            int containerWidth, int containerHeight) {
        if (!isUsable(frame) || containerWidth <= 0 || containerHeight <= 0
                || !isFinite(offsetX) || !isFinite(offsetY)) {
            return null;
        }
        double left = frame.x * frame.dpr + offsetX;
        double top = frame.y * frame.dpr + offsetY;
        double right = left + frame.width * frame.dpr;
        double bottom = top + frame.height * frame.dpr;
        double clampedLeft = Math.max(0, left);
        double clampedTop = Math.max(0, top);
        double clampedRight = Math.min(containerWidth, right);
        double clampedBottom = Math.min(containerHeight, bottom);
        if (clampedRight <= clampedLeft || clampedBottom <= clampedTop) {
            return null;
        }
        return new Box((int) Math.round(clampedLeft),
                (int) Math.round(clampedTop),
                (int) Math.round(clampedRight - clampedLeft),
                (int) Math.round(clampedBottom - clampedTop));
    }

    private static boolean isUsable(Frame frame) {
        return frame != null
                && isFinite(frame.x) && isFinite(frame.y)
                && isFinite(frame.width) && isFinite(frame.height)
                && isFinite(frame.dpr)
                && frame.width > 0 && frame.height > 0 && frame.dpr > 0;
    }

    private static boolean isFinite(double value) {
        return !Double.isNaN(value) && !Double.isInfinite(value);
    }
}
