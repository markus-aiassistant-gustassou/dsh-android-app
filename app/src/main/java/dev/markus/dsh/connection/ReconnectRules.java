package dev.markus.dsh.connection;



/**
 * Espera crescente entre tentativas de reconexão automática.
 */
public final class ReconnectRules {

    static final long BASE_DELAY_MS = 3_000L;
    static final long MAX_DELAY_MS = 60_000L;

    private ReconnectRules() {
    }

    public static long delayMs(int attempt) {
        if (attempt <= 1) {
            return BASE_DELAY_MS;
        }
        long delay = BASE_DELAY_MS;
        for (int index = 2; index <= attempt && delay < MAX_DELAY_MS; index++) {
            delay = Math.min(MAX_DELAY_MS, delay * 2);
        }
        return delay;
    }
}
