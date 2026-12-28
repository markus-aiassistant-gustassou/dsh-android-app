package dev.markus.dsh.web;

import dev.markus.dsh.connection.ConnectivityRules;

/**
 * Regras puras dos erros do WebView, sem dependência do Android. Os códigos
 * são os de WebViewClient (ERROR_UNSUPPORTED_SCHEME vale -10 e
 * ERROR_FAILED_SSL_HANDSHAKE vale -11). O tipo devolvido aqui decide título,
 * lista de conferências e botões do painel de erro da tela principal.
 */
public final class WebErrorRules {

    public enum Kind {
        NO_INTERNET,
        NO_VPN,
        SERVER_UNREACHABLE,
        SERVER_ERROR,
        AUTH,
        PASSWORD_UNREADABLE,
        SSL,
        INTERFACE,
        FAILOVER_ALL_FAILED,
        GENERIC
    }

    private WebErrorRules() {
    }

    /**
     * Esquema não suportado dentro da página (navegação tratada externamente
     * via shouldOverrideUrlLoading) não é queda de conexão e não deve abrir
     * o painel de erro. Os demais códigos continuam sendo reportados.
     */
    static boolean shouldReport(int errorCode) {
        return errorCode != -10;
    }

    /**
     * Todo erro de quadro principal é entregue para a tela nativa de apoio,
     * inclusive esquema não suportado (-10): a página padrão de erro do
     * WebView nunca pode aparecer. Sub-recurso só filtra o esquema não
     * suportado, como antes.
     */
    public static boolean shouldDeliverError(boolean mainFrame, int errorCode) {
        if (mainFrame) {
            return true;
        }
        return shouldReport(errorCode);
    }

    public static boolean isNetworkError(int errorCode) {
        return errorCode == -1 || errorCode == -2 || errorCode == -6
                || errorCode == -7 || errorCode == -8;
    }

    public static Kind classifyNetwork(int errorCode,
                                       ConnectivityRules.State state,
                                       boolean tailscaleRangeAddress) {
        if (errorCode == -11) {
            return Kind.SSL;
        }
        if (!isNetworkError(errorCode)) {
            return Kind.GENERIC;
        }
        if (state == ConnectivityRules.State.OFFLINE) {
            return Kind.NO_INTERNET;
        }
        if (state == ConnectivityRules.State.ONLINE_NO_VPN && tailscaleRangeAddress) {
            return Kind.NO_VPN;
        }
        return Kind.SERVER_UNREACHABLE;
    }

    /**
     * O erro SSL não diz se veio do quadro principal. Sem navegação
     * conhecida vale o comportamento antigo de escalar para o painel; com
     * a navegação principal em curso, só a URL dela é quadro principal, e
     * o sub-recurso fica só no cancelamento do carregamento.
     */
    static boolean isMainFrameSslError(String errorUrl, String navigationUrl) {
        if (navigationUrl == null || navigationUrl.isEmpty()) {
            return true;
        }
        return navigationUrl.equals(errorUrl);
    }

    /**
     * O painel abre para qualquer resposta de erro do quadro principal,
     * do 400 ao 599. A única exceção é o 401 com desafio de autenticação,
     * que o fluxo de autenticação do WebView trata como já acontece com o
     * proxy; se ele falhar, esse fluxo abre o painel de autenticação.
     */
    public static boolean shouldShowHttpErrorPanel(boolean mainFrame, int statusCode,
                                                   boolean hasAuthChallenge) {
        if (!mainFrame) {
            return false;
        }
        if (statusCode == 401 && hasAuthChallenge) {
            return false;
        }
        return statusCode >= 400;
    }

    public static Kind classifyHttp(int statusCode) {
        if (statusCode == 401) {
            return Kind.AUTH;
        }
        if (statusCode == 408 || statusCode == 429 || statusCode >= 500) {
            return Kind.SERVER_ERROR;
        }
        return Kind.GENERIC;
    }

    /**
     * Quando a carga nem deve começar: sem internet (exceto loopback, que é
     * o caso do desenvolvimento local) ou internet sem VPN para um endereço
     * na faixa do Tailscale. Nesses casos o painel abre na hora, sem esperar
     * o tempo longo de uma conexão TCP sem resposta.
     */
    public static boolean shouldBlockLoad(ConnectivityRules.State state,
                                          boolean tailscaleRangeAddress,
                                          boolean loopbackAddress) {
        if (loopbackAddress || state == null) {
            return false;
        }
        if (state == ConnectivityRules.State.OFFLINE) {
            return true;
        }
        return state == ConnectivityRules.State.ONLINE_NO_VPN && tailscaleRangeAddress;
    }
}
