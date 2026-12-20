package dev.markus.dsh.web;



/**
 * Tamanhos de texto do DSH e o CSS que os aplica. Classe pura para testar na
 * JVM.
 */
public final class TouchStyle {

    public static final int TEXT_NORMAL = 0;
    static final int TEXT_LARGE = 1;
    public static final int TEXT_EXTRA_LARGE = 2;

    private TouchStyle() {
    }

    public static int clampTextSize(int mode) {
        return mode == TEXT_LARGE || mode == TEXT_EXTRA_LARGE ? mode : TEXT_NORMAL;
    }

    static String fontCss(int mode) {
        int base;
        int delta;
        int secondary;
        int secondaryDelta;
        if (mode == TEXT_LARGE) {
            base = 16;
            delta = 2;
            secondary = 14;
            secondaryDelta = 1;
        } else if (mode == TEXT_EXTRA_LARGE) {
            base = 18;
            delta = 4;
            secondary = 16;
            secondaryDelta = 3;
        } else {
            base = 14;
            delta = 0;
            secondary = 13;
            secondaryDelta = 0;
        }
        // O DSH define o tamanho do texto inline no body e os descendentes
        // herdam dele, então escrever só no html não muda a conversa.
        return "html,body{"
                + "--dsh-content-font-size:" + base + "px !important;"
                + "--dsh-content-font-delta:" + delta + "px !important;"
                + "--dsh-content-font-size-secondary:" + secondary + "px !important;"
                + "--dsh-content-font-delta-secondary:" + secondaryDelta + "px !important;"
                + "}";
    }
}
