package dev.markus.dsh.updates;

/**
 * Regras puras do aviso de atualização disponível. Não conhece Android,
 * Activity, SharedPreferences nem rede.
 */
public final class UpdateNoticeRules {

    /**
     * Intervalo mínimo entre verificações automáticas. A API de releases do
     * GitHub tem limite de requisições por IP sem autenticação.
     */
    public static final long CHECK_COOLDOWN_MS = 12L * 60L * 60L * 1000L;

    /**
     * Piso do agendador para nunca postar um Runnable com atraso zero ou
     * negativo quando o cooldown já venceu.
     */
    public static final long MIN_SCHEDULE_DELAY_MS = 1_000L;
    public static final long FAILURE_RETRY_MS = 15L * 60L * 1000L;

    private UpdateNoticeRules() {
    }

    /**
     * Tempo restante até liberar uma nova verificação automática. Zero quando
     * nunca houve checagem ou o intervalo já passou; nunca devolve negativo.
     */
    public static long remainingCooldownMs(long lastCheckMs, long nowMs) {
        if (lastCheckMs <= 0L) {
            return 0L;
        }
        if (nowMs <= lastCheckMs) {
            return CHECK_COOLDOWN_MS;
        }
        long elapsed = nowMs - lastCheckMs;
        return elapsed >= CHECK_COOLDOWN_MS ? 0L : CHECK_COOLDOWN_MS - elapsed;
    }

    /**
     * Atraso para o próximo disparo do agendador. Se o cooldown já venceu,
     * aplica o mínimo seguro para não criar um laço imediato.
     */
    public static long nextScheduleDelayMs(long lastCheckMs, long nowMs) {
        return Math.max(remainingCooldownMs(lastCheckMs, nowMs),
                MIN_SCHEDULE_DELAY_MS);
    }

    /**
     * Atraso depois de uma tentativa que não concluiu com sucesso. A falha
     * recente usa o retry curto; uma checagem concluída volta à janela normal.
     */
    public static long nextScheduleDelayMs(long lastCheckMs, long lastAttemptMs,
                                           long nowMs) {
        if (lastAttemptMs > lastCheckMs) {
            if (nowMs <= lastAttemptMs) {
                return FAILURE_RETRY_MS;
            }
            return Math.max(FAILURE_RETRY_MS - (nowMs - lastAttemptMs),
                    MIN_SCHEDULE_DELAY_MS);
        }
        return nextScheduleDelayMs(lastCheckMs, nowMs);
    }

    public static boolean shouldCheckAutomatically(boolean notifyEnabled,
                                                   long lastCheckMs, long nowMs) {
        if (!notifyEnabled) {
            return false;
        }
        if (lastCheckMs <= 0L) {
            return true;
        }
        if (nowMs <= lastCheckMs) {
            return false;
        }
        return nowMs - lastCheckMs >= CHECK_COOLDOWN_MS;
    }

    public static boolean failureBackoffActive(long lastAttemptMs, long nowMs) {
        if (lastAttemptMs <= 0L) {
            return false;
        }
        if (nowMs <= lastAttemptMs) {
            return true;
        }
        return nowMs - lastAttemptMs < FAILURE_RETRY_MS;
    }

    public static boolean hasPendingUpdate(String availableVersion,
                                           String installedVersion) {
        try {
            return UpdateVersion.isNewer(availableVersion, installedVersion);
        } catch (RuntimeException error) {
            return false;
        }
    }

    public static boolean shouldShowGearBadge(boolean notifyEnabled,
                                              String availableVersion,
                                              String installedVersion) {
        return notifyEnabled
                && hasPendingUpdate(availableVersion, installedVersion);
    }

    public static boolean shouldShowSettingsBanner(
            boolean notifyEnabled, boolean bannerEnabled,
            String availableVersion, String installedVersion,
            String dismissedBannerVersion) {
        if (!notifyEnabled || !bannerEnabled
                || !hasPendingUpdate(availableVersion, installedVersion)) {
            return false;
        }
        if (dismissedBannerVersion == null
                || dismissedBannerVersion.trim().isEmpty()) {
            return true;
        }
        try {
            String available = UpdateVersion.normalize(availableVersion);
            String dismissed = UpdateVersion.normalize(dismissedBannerVersion);
            return UpdateVersion.compare(available, dismissed) != 0;
        } catch (RuntimeException error) {
            // Um descarte inválido não pode esconder um aviso válido.
            return true;
        }
    }

    /**
     * O aviso do Android aparece uma vez para cada versão nova encontrada.
     * Fechar a notificação não a reabre até surgir outra versão.
     */
    public static boolean shouldShowAndroidNotification(
            boolean notifyEnabled, boolean androidNotifyEnabled,
            String availableVersion, String installedVersion,
            String lastNotifiedVersion) {
        if (!notifyEnabled || !androidNotifyEnabled
                || !hasPendingUpdate(availableVersion, installedVersion)) {
            return false;
        }
        if (lastNotifiedVersion == null || lastNotifiedVersion.trim().isEmpty()) {
            return true;
        }
        try {
            String available = UpdateVersion.normalize(availableVersion);
            String notified = UpdateVersion.normalize(lastNotifiedVersion);
            return UpdateVersion.compare(available, notified) != 0;
        } catch (RuntimeException error) {
            // Um valor salvo inválido não pode esconder um aviso válido.
            return true;
        }
    }

    /**
     * Indica se o estado pendente já ficou para trás. Uma versão instalada
     * igual ou superior limpa o aviso; um valor pendente inválido também é
     * descartado. Sem versão pendente, ou com a instalada ilegível, nada é
     * apagado.
     */
    public enum NotModifiedAction {
        UP_TO_DATE,
        USE_CACHED_RELEASE,
        FAIL
    }

    /**
     * O ETag salvo só vai no If-None-Match quando não há versão pendente sem
     * o release completo em memória. Depois que o processo morre, o release
     * sai da memória mas a versão continua salva; um 304 nesse estado
     * pareceria "app atualizado" e apagaria o aviso pendente.
     */
    public static boolean shouldSendEtag(String etag, String availableVersion,
                                         boolean hasCachedRelease) {
        if (etag == null || etag.trim().isEmpty()) {
            return false;
        }
        boolean pendingWithoutRelease = availableVersion != null
                && !availableVersion.trim().isEmpty() && !hasCachedRelease;
        return !pendingWithoutRelease;
    }

    /**
     * O que fazer com um 304. Sem versão pendente, está atualizado. Com
     * versão pendente e release em memória, reaproveita o release sem tocar
     * no estado pendente. Com versão pendente sem release (corrida rara), a
     * verificação falha sem apagar o aviso.
     */
    public static NotModifiedAction actionOnNotModified(String availableVersion,
                                                        boolean hasCachedRelease) {
        if (availableVersion == null || availableVersion.trim().isEmpty()) {
            return NotModifiedAction.UP_TO_DATE;
        }
        return hasCachedRelease
                ? NotModifiedAction.USE_CACHED_RELEASE
                : NotModifiedAction.FAIL;
    }

    public static boolean shouldClearPending(String availableVersion,
                                             String installedVersion) {
        if (availableVersion == null || availableVersion.trim().isEmpty()) {
            return false;
        }
        try {
            UpdateVersion.normalize(availableVersion);
        } catch (RuntimeException error) {
            return true;
        }
        try {
            UpdateVersion.normalize(installedVersion);
            return UpdateVersion.compare(availableVersion, installedVersion) <= 0;
        } catch (RuntimeException error) {
            return false;
        }
    }
}
