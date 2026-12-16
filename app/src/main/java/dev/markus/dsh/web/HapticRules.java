package dev.markus.dsh.web;

/**
 * Códigos leves da ponte JavaScript para o retorno háptico nativo.
 */
public final class HapticRules {

    public enum Feedback {
        CLOCK_TICK,
        CONFIRM,
        CONTEXT_CLICK
    }

    public static final int KIND_TICK = 0;
    public static final int KIND_CONFIRM = 1;
    public static final int KIND_CONTEXT_CLICK = 2;

    private HapticRules() {
    }

    public static Feedback fromCode(int code) {
        if (code == KIND_TICK) {
            return Feedback.CLOCK_TICK;
        }
        if (code == KIND_CONFIRM) {
            return Feedback.CONFIRM;
        }
        if (code == KIND_CONTEXT_CLICK) {
            return Feedback.CONTEXT_CLICK;
        }
        return null;
    }
}
