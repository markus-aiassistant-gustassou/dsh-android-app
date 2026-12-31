package dev.markus.dsh.config;

import java.util.List;

/**
 * Avisos antes de aplicar um perfil salvo: desligar proteção com a guarda
 * ligada e substituir perfis de acesso já existentes.
 */
public final class ProfileApplyRules {

    private ProfileApplyRules() {
    }

    public static boolean requiresSecurityConfirmation(ProfileSettings atual,
                                                       ProfileSettings novo,
                                                       boolean aparelhoSeguro) {
        if (atual == null || novo == null || !aparelhoSeguro) {
            return false;
        }
        if (!Boolean.TRUE.equals(parseBoolean(
                atual.get(ModuleId.LOCK_CONFIRM_DISABLE.key())))) {
            return false;
        }
        return Boolean.FALSE.equals(parseBoolean(
                novo.get(ModuleId.APP_LOCK.key())))
                || Boolean.FALSE.equals(parseBoolean(
                        novo.get(ModuleId.LOCK_CONFIRM_DISABLE.key())));
    }

    /**
     * Restaurar padroes volta ao estado de fabrica, que desliga o bloqueio do
     * app e a confirmacao ao desativar. Com a guarda ligada e aparelho seguro,
     * a mesma confirmacao de identidade exigida ao desligar o modulo precisa
     * vir antes do reset.
     */
    public static boolean requiresResetSecurityConfirmation(
            ProfileSettings atual, boolean aparelhoSeguro) {
        return requiresSecurityConfirmation(
                atual, ProfileSettings.defaults(), aparelhoSeguro);
    }

    /**
     * Verdadeiro quando o conjunto novo removeria ou alteraria um perfil de
     * acesso atual. Só acrescentar perfis novos ou trocar o ativo não avisa.
     */
    public static boolean replacesExistingAccessProfiles(
            List<AccessProfile> atuais, AccessProfileSnapshot novo) {
        if (atuais == null || atuais.isEmpty() || novo == null) {
            return false;
        }
        for (AccessProfile atual : atuais) {
            AccessProfile correspondente = null;
            for (AccessProfile candidato : novo.profiles()) {
                if (candidato.id() == atual.id()) {
                    correspondente = candidato;
                    break;
                }
            }
            if (correspondente == null || !correspondente.equals(atual)) {
                return true;
            }
        }
        return false;
    }

    private static Boolean parseBoolean(String raw) {
        if ("true".equalsIgnoreCase(raw)) {
            return Boolean.TRUE;
        }
        if ("false".equalsIgnoreCase(raw)) {
            return Boolean.FALSE;
        }
        return null;
    }
}
