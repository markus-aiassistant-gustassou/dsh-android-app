package dev.markus.dsh.integrations;

/**
 * Regra pura do estado do bloco das Configurações Rápidas.
 */
public final class TileRules {

    private TileRules() {
    }

    public static boolean isActive(boolean sessionActive, boolean serviceRunning) {
        return sessionActive || serviceRunning;
    }
}
