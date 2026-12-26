package dev.markus.dsh.web;

import org.junit.Test;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import static org.junit.Assert.assertEquals;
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
    public void recordFailureCountsOnlyFreshChallenges() {
        assertEquals(1, HttpAuthRules.recordFailure(0, false));
        assertEquals(2, HttpAuthRules.recordFailure(1, false));
        assertEquals(0, HttpAuthRules.recordFailure(0, true));
        assertEquals(1, HttpAuthRules.recordFailure(1, true));
    }

    @Test
    public void clientCountsBeforeBlockingToRespectTheLimit() throws IOException {
        Path path = Paths.get("src/main/java/dev/markus/dsh/web/DshWebViewClient.java");
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/java/dev/markus/dsh/web/DshWebViewClient.java");
        }
        String client = new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
        int count = client.indexOf("HttpAuthRules.recordFailure(");
        int block = client.indexOf("HttpAuthRules.shouldBlock(", count);
        assertTrue("conta antes de bloquear", count >= 0 && block > count);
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
