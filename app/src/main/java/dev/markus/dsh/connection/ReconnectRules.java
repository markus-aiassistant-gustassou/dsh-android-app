package dev.markus.dsh.connection;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;


/**
 * Espera crescente entre tentativas de reconexão automática.
 */
public final class ReconnectRules {

    static final long BASE_DELAY_MS = 3_000L;
    static final long MAX_DELAY_MS = 60_000L;
    public static final long NETWORK_COALESCE_MS = 300L;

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

    /**
     * Distingue redes que já existiam no registro dos callbacks de redes que
     * realmente apareceram depois. A primeira notificação de uma rede já ativa
     * é ignorada, mas a rede volta a valer se for perdida e reaparecer.
     */
    public static final class NetworkGate<T> {

        private final Set<T> active = new HashSet<>();
        private final Set<T> pendingInitial = new HashSet<>();

        public NetworkGate(Collection<? extends T> activeAtRegistration) {
            if (activeAtRegistration == null) {
                return;
            }
            for (T network : activeAtRegistration) {
                if (network == null) {
                    continue;
                }
                active.add(network);
                pendingInitial.add(network);
            }
        }

        public boolean onAvailable(T network) {
            if (network == null) {
                return false;
            }
            if (pendingInitial.remove(network)) {
                return false;
            }
            return active.add(network);
        }

        public void onLost(T network) {
            if (network == null) {
                return;
            }
            pendingInitial.remove(network);
            active.remove(network);
        }

        public boolean hasActive() {
            return !active.isEmpty();
        }
    }
}
