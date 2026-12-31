package dev.markus.dsh.sidebar;

/**
 * Impede que o mesmo botão da barra lateral dispare a ação duas vezes num
 * toque duplo. Cada botão tem a própria instância, então tocar em outro botão
 * logo depois continua valendo. A janela começa no toque que disparou a ação;
 * um toque repetido recusado não a estica.
 */
final class SideBarTapGate {

    static final long REPEAT_WINDOW_MS = 500L;

    private boolean hasLast;
    private long lastAtMs;

    boolean allow(long nowMs) {
        if (hasLast && nowMs >= lastAtMs && nowMs - lastAtMs < REPEAT_WINDOW_MS) {
            return false;
        }
        hasLast = true;
        lastAtMs = nowMs;
        return true;
    }
}
