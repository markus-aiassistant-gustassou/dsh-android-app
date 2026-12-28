package dev.markus.dsh.main;

/**
 * Decide o que o botao voltar faz. A barra lateral nativa nao participa desta
 * decisao: esconder ou mostrar a barra e responsabilidade da seta, da alca e
 * dos gestos, nunca do botao voltar.
 */
public final class BackNavigationRules {

    public enum Action {
        CLOSE_TABLE_FULLSCREEN,
        CLOSE_LEFT_PANEL,
        CLOSE_RIGHT_PANEL,
        PAGE_BACK,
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
                                boolean canGoBack) {
        if (tableFullscreenActive) {
            return Action.CLOSE_TABLE_FULLSCREEN;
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
        if (pageBackAvailable) {
            return Action.PAGE_BACK;
        }
        return canGoBack ? Action.WEB_BACK : Action.FINISH;
    }
}
