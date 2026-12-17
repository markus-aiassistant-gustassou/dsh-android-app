package dev.markus.dsh.web;

import java.util.Set;

/**
 * Regras puras do registro da ponte DSHNotify (WebMessageListener).
 *
 * O listener não pode ser removido e recriado com um documento aberto: o
 * Chromium guarda o host Mojo ligado ao documento e um recadastro em voo
 * provoca falha nativa quando chega a próxima mensagem. Só recadastre quando
 * as origens dos servidores mudarem e recarregue a página carregada depois.
 */
public final class NotifyBridgeRules {

    private NotifyBridgeRules() {
    }

    public static boolean needsRegistration(Set<String> registeredOrigins,
                                            Set<String> nextOrigins) {
        return registeredOrigins == null || !registeredOrigins.equals(nextOrigins);
    }

    public static boolean needsRemoval(Set<String> registeredOrigins) {
        return registeredOrigins != null;
    }

    public static boolean shouldReload(boolean reRegistered, boolean pageLoaded) {
        return reRegistered && pageLoaded;
    }
}
