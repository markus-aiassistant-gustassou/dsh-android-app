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

    private UpdateNoticeRules() {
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
