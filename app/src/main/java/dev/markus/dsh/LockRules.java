package dev.markus.dsh;

/**
 * Regra pura do bloqueio do app.
 *
 * O app bloqueia na abertura fria e depois de ficar tempo suficiente em
 * segundo plano. Voltar de uma tela interna não conta como segundo plano.
 */
final class LockRules {

    static final long TIMEOUT_MS = 60_000L;

    private LockRules() {
    }

    static boolean shouldLock(boolean enabled, boolean secure, boolean unlocked,
                              long backgroundSince, long now) {
        if (!enabled || !secure) {
            return false;
        }
        if (!unlocked) {
            return true;
        }
        return backgroundSince > 0L && now - backgroundSince >= TIMEOUT_MS;
    }
}
