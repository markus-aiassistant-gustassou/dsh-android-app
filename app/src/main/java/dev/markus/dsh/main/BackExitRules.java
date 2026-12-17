package dev.markus.dsh.main;

/**
 * Decide se o primeiro toque em voltar ja pode sair do app ou se precisa
 * mostrar o aviso e esperar um segundo toque dentro da janela.
 */
public final class BackExitRules {

    public static final long CONFIRM_WINDOW_MS = 2000L;

    public enum Decision {
        CONFIRM_EXIT,
        EXIT
    }

    private BackExitRules() {
    }

    public static Decision decide(boolean confirmEnabled, long lastPressMs, long nowMs) {
        if (!confirmEnabled) {
            return Decision.EXIT;
        }
        if (lastPressMs > 0L && nowMs >= lastPressMs
                && nowMs - lastPressMs <= CONFIRM_WINDOW_MS) {
            return Decision.EXIT;
        }
        return Decision.CONFIRM_EXIT;
    }
}
