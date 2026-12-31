package dev.markus.dsh.main;

/**
 * Decide o que o botao voltar faz. A barra lateral nativa nao participa desta
 * decisao: esconder ou mostrar a barra e responsabilidade da seta, da alca e
 * dos gestos, nunca do botao voltar.
 *
 * Em pagina de plugin, nas Configuracoes do DSH ou no painel lateral direito
 * que nao seja o chat de subagente, o voltar retorna a sessao que o usuario
 * estava vendo antes, quando existe uma. Sem sessao anterior, o voltar segue
 * para a saida do app, com a confirmacao de dois toques quando ligada.
 */
public final class BackNavigationRules {

    public enum Action {
        CLOSE_TABLE_FULLSCREEN,
        CLOSE_LEFT_PANEL,
        CLOSE_RIGHT_PANEL,
        RETURN_TO_SESSION,
        PAGE_BACK,
        BROWSER_BACK,
        WEB_BACK,
        FINISH
    }

    private BackNavigationRules() {
    }

    public static Action decide(boolean tableFullscreenActive,
                                boolean backClosesPanels,
                                boolean leftPanelOpen,
                                boolean rightPanelOpen,
                                boolean sidebarChatOpen,
                                boolean pageBackAvailable,
                                boolean canGoBack,
                                boolean settingsOpen,
                                boolean pluginPageOpen,
                                boolean previousSessionAvailable) {
        return decide(tableFullscreenActive, backClosesPanels, leftPanelOpen,
                rightPanelOpen, sidebarChatOpen, pageBackAvailable, false,
                canGoBack, settingsOpen, pluginPageOpen,
                previousSessionAvailable);
    }

    public static Action decide(boolean tableFullscreenActive,
                                boolean backClosesPanels,
                                boolean leftPanelOpen,
                                boolean rightPanelOpen,
                                boolean sidebarChatOpen,
                                boolean pageBackAvailable,
                                boolean browserCanGoBack,
                                boolean canGoBack,
                                boolean settingsOpen,
                                boolean pluginPageOpen,
                                boolean previousSessionAvailable) {
        if (tableFullscreenActive) {
            return Action.CLOSE_TABLE_FULLSCREEN;
        }
        if (settingsOpen) {
            return previousSessionAvailable ? Action.RETURN_TO_SESSION : Action.FINISH;
        }
        if (backClosesPanels) {
            if (leftPanelOpen) {
                return Action.CLOSE_LEFT_PANEL;
            }
            if (rightPanelOpen) {
                return Action.CLOSE_RIGHT_PANEL;
            }
        }
        if (sidebarChatOpen && rightPanelOpen) {
            return leftPanelOpen ? Action.CLOSE_LEFT_PANEL : Action.CLOSE_RIGHT_PANEL;
        }
        if (pluginPageOpen) {
            return previousSessionAvailable ? Action.RETURN_TO_SESSION : Action.FINISH;
        }
        if (rightPanelOpen && previousSessionAvailable) {
            return Action.RETURN_TO_SESSION;
        }
        if (pageBackAvailable) {
            return Action.PAGE_BACK;
        }
        if (browserCanGoBack) {
            return Action.BROWSER_BACK;
        }
        return canGoBack ? Action.WEB_BACK : Action.FINISH;
    }
}
