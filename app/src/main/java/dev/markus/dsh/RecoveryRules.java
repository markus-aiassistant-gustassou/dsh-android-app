package dev.markus.dsh;

import java.util.ArrayList;
import java.util.List;

/**
 * Limite de recriações automáticas do WebView dentro de uma janela de tempo.
 */
final class RecoveryRules {

    static final int MAX_ATTEMPTS = 3;
    static final long WINDOW_MS = 60_000L;

    private RecoveryRules() {
    }

    static List<Long> prune(List<Long> attempts, long now) {
        List<Long> kept = new ArrayList<>();
        if (attempts == null) {
            return kept;
        }
        for (Long timestamp : attempts) {
            if (timestamp == null) {
                continue;
            }
            long age = now - timestamp;
            if (age >= 0L && age <= WINDOW_MS) {
                kept.add(timestamp);
            }
        }
        return kept;
    }

    static boolean canAttempt(int recentCount) {
        return recentCount < MAX_ATTEMPTS;
    }
}
