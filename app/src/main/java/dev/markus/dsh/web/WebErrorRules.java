package dev.markus.dsh.web;

/**
 * Regras puras dos erros do WebView, sem dependência do Android. Os códigos
 * são os de WebViewClient (ERROR_UNSUPPORTED_SCHEME vale -10).
 */
public final class WebErrorRules {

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
}
