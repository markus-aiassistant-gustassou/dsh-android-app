package dev.markus.dsh.notifications;

/**
 * Decisões puras do host de avisos que o serviço abre quando o Android
 * destrói a MainActivity parada. O host só entra quando a tela saiu sem ser
 * por vontade do usuário e o serviço já estava de pé.
 */
public final class BackgroundSessionRules {

    private static final long BASE_RETRY_MS = 5_000L;
    private static final long MAX_RETRY_MS = 60_000L;

    private BackgroundSessionRules() {
    }

    public static boolean shouldStartHost(boolean finishing,
                                          boolean changingConfigurations,
                                          boolean pageLoaded,
                                          boolean sameServer,
                                          boolean serviceRunning) {
        return !finishing && !changingConfigurations && pageLoaded
                && sameServer && serviceRunning;
    }

    public static long retryDelayMs(int attempt) {
        int steps = Math.max(0, Math.min(attempt, 4));
        long delay = BASE_RETRY_MS << steps;
        return Math.min(MAX_RETRY_MS, delay);
    }
}
