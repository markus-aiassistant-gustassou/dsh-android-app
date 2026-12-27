package dev.markus.dsh.web;

/**
 * Regras puras do registro da ponte DSHNotify (WebMessageListener).
 *
 * O listener é registrado uma única vez por WebView, com a regra coringa de
 * origens, e nunca é recadastrado. Remover e recriar o listener com documento aberto
 * derruba o processo no Chromium quando a próxima mensagem chega (provado
 * no aparelho ao trocar um endereço alternativo com a página carregada), e
 * recarregar logo depois não fecha a janela, porque as mensagens da página
 * antiga ainda disputam com o host trocado durante a navegação.
 *
 * Com a regra coringa no registro, quem decide o que entra é o callback da
 * ponte, que confere quadro principal e servidor configurado na origem de
 * cada mensagem, com a configuração do momento.
 */
public final class NotifyBridgeRules {

    private NotifyBridgeRules() {
    }

    public static boolean needsRegistration(boolean registered) {
        return !registered;
    }

    /**
     * Só a primeira instalação com página já carregada pede recarga: o
     * documento aberto nasceu sem {@code window.DSHNotify}.
     */
    public static boolean shouldReload(boolean newlyRegistered, boolean pageLoaded) {
        return newlyRegistered && pageLoaded;
    }
}
