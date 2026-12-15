package dev.markus.dsh;

/**
 * Regra pura do bloqueio do app.
 *
 * O app bloqueia na abertura fria e depois de ficar tempo suficiente em
 * segundo plano. Voltar de uma tela interna não conta como segundo plano.
 */
final class LockRules {

    static final int LOCK_ON_OPEN_ONLY = -1;
    static final int LOCK_IMMEDIATE = 0;
    static final int LOCK_ONE_MINUTE = 60_000;
    static final int LOCK_FIVE_MINUTES = 300_000;

    private LockRules() {
    }

    static int normalizeTimeout(int value) {
        if (value == LOCK_ON_OPEN_ONLY || value == LOCK_IMMEDIATE
                || value == LOCK_ONE_MINUTE || value == LOCK_FIVE_MINUTES) {
            return value;
        }
        return LOCK_ONE_MINUTE;
    }

    static boolean shouldLock(boolean enabled, boolean secure, boolean unlocked,
                              long backgroundSince, long now, int timeoutMs) {
        if (!enabled || !secure) {
            return false;
        }
        if (!unlocked) {
            return true;
        }
        if (timeoutMs < 0) {
            return false;
        }
        return backgroundSince > 0L && now - backgroundSince >= timeoutMs;
    }
}
