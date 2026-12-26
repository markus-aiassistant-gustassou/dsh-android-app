package dev.markus.dsh.web;

import org.junit.Test;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Regras puras do Basic Auth e dos erros benignos do WebView (Lote 3).
 */
public class HttpAuthRulesTest {

    @Test
    public void onlyFreshChallengesCountAsAuthFailures() {
        // Desafio sem credenciais já aplicadas: conta para o bloqueio.
        assertTrue(HttpAuthRules.shouldCountFailure(false));
        // Desafio já respondido com usuário e senha (sub-recurso repetido na
        // mesma carga): não conta, para não gerar falso positivo antes do
        // primeiro onPageFinished quando as credenciais estão certas.
        assertFalse(HttpAuthRules.shouldCountFailure(true));
    }

    @Test
    public void blockAfterTwoCountedFailures() {
        assertFalse(HttpAuthRules.shouldBlock(0));
        assertFalse(HttpAuthRules.shouldBlock(1));
        assertTrue(HttpAuthRules.shouldBlock(2));
        assertTrue(HttpAuthRules.shouldBlock(3));
    }

    @Test
    public void unsupportedSchemeIsNotAConnectivityFailure() {
        // WebViewClient.ERROR_UNSUPPORTED_SCHEME: navegação tratada fora do
        // WebView, sem queda real de conexão.
        assertFalse(WebErrorRules.shouldReport(-10));
        assertTrue(WebErrorRules.shouldReport(-2));
        assertTrue(WebErrorRules.shouldReport(-6));
        assertTrue(WebErrorRules.shouldReport(-8));
        assertTrue(WebErrorRules.shouldReport(-1));
    }
}
