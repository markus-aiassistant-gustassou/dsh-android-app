package dev.markus.dsh.browser;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * O navegador nativo só abre http/https validados: endereço sem esquema vira
 * https, credencial embutida nunca entra, e nenhum endereço pode apontar para
 * um servidor DSH configurado, para o navegador não virar cliente do servidor
 * com as credenciais do app.
 */
public class BrowserUrlRulesTest {

    private static final List<String> SERVERS = Collections.unmodifiableList(Arrays.asList(
            "http://192.0.2.10:3080",
            "https://dsh.example.test"));

    @Test
    public void bareDomainBecomesHttps() {
        BrowserUrlRules.Result result = BrowserUrlRules.parse(
                "www.rottentomatoes.com/m/gremlins");
        assertTrue(result.ok);
        assertEquals("https://www.rottentomatoes.com/m/gremlins", result.url);
        assertNull(result.error);
    }

    @Test
    public void trimsAndLowercasesSchemeAndHostKeepingPathCase() {
        BrowserUrlRules.Result result = BrowserUrlRules.parse("  HTTPS://EXAMPLE.COM/Path ");
        assertTrue(result.ok);
        assertEquals("https://example.com/Path", result.url);
    }

    @Test
    public void hostWithPortAndNoSchemeBecomesHttpsWithPort() {
        BrowserUrlRules.Result result = BrowserUrlRules.parse("example.com:8443/x?y=1");
        assertTrue(result.ok);
        assertEquals("https://example.com:8443/x?y=1", result.url);
    }

    @Test
    public void keepsExplicitPortQueryAndFragment() {
        BrowserUrlRules.Result result = BrowserUrlRules.parse(
                "http://192.0.2.10:9999/a/b?x=1#top");
        assertTrue(result.ok);
        assertEquals("http://192.0.2.10:9999/a/b?x=1#top", result.url);
    }

    @Test
    public void emptyIsRejected() {
        assertEquals(BrowserUrlRules.Error.EMPTY,
                BrowserUrlRules.parse(null).error);
        assertEquals(BrowserUrlRules.Error.EMPTY,
                BrowserUrlRules.parse("").error);
        assertEquals(BrowserUrlRules.Error.EMPTY,
                BrowserUrlRules.parse("   ").error);
    }

    @Test
    public void nonHttpSchemesAreRejected() {
        for (String raw : new String[]{
                "javascript:alert(1)",
                "file:///etc/hosts",
                "data:text/html,hi",
                "intent://example.com#Intent;scheme=https;end",
                "mailto:alguem@example.com",
                "ftp://example.com/arquivo"}) {
            BrowserUrlRules.Result result = BrowserUrlRules.parse(raw);
            assertFalse(raw, result.ok);
            assertEquals(raw, BrowserUrlRules.Error.PROTOCOL, result.error);
            assertNull(raw, result.url);
        }
    }

    @Test
    public void embeddedCredentialsAreRejected() {
        assertEquals(BrowserUrlRules.Error.CREDENTIALS,
                BrowserUrlRules.parse("https://user:pass@example.com/").error);
        assertEquals(BrowserUrlRules.Error.CREDENTIALS,
                BrowserUrlRules.parse("https://user@example.com/").error);
    }

    @Test
    public void malformedAddressesAreRejected() {
        assertEquals(BrowserUrlRules.Error.INVALID,
                BrowserUrlRules.parse("https://").error);
        assertEquals(BrowserUrlRules.Error.INVALID,
                BrowserUrlRules.parse("https://exa mple.com/").error);
        assertEquals(BrowserUrlRules.Error.INVALID,
                BrowserUrlRules.parse("https://example.com:99999/").error);
    }

    @Test
    public void overlongAddressIsRejected() {
        StringBuilder builder = new StringBuilder("https://example.com/");
        for (int i = 0; i < 16400; i++) {
            builder.append('a');
        }
        assertEquals(BrowserUrlRules.Error.TOO_LONG,
                BrowserUrlRules.parse(builder.toString()).error);
    }

    @Test
    public void configuredServerOriginsAreRejected() {
        assertEquals(BrowserUrlRules.Error.SERVER,
                BrowserUrlRules.parse("http://192.0.2.10:3080", SERVERS).error);
        assertEquals(BrowserUrlRules.Error.SERVER,
                BrowserUrlRules.parse("http://192.0.2.10:3080/chat?x=1", SERVERS).error);
        assertEquals(BrowserUrlRules.Error.SERVER,
                BrowserUrlRules.parse("https://dsh.example.test/", SERVERS).error);
        // Porta explícita padrão é a mesma origem do servidor configurado.
        assertEquals(BrowserUrlRules.Error.SERVER,
                BrowserUrlRules.parse("https://dsh.example.test:443/", SERVERS).error);
    }

    @Test
    public void sameHostDifferentOriginIsAllowed() {
        assertTrue(BrowserUrlRules.parse("http://192.0.2.10:9999/", SERVERS).ok);
        assertTrue(BrowserUrlRules.parse("https://192.0.2.10:3080/", SERVERS).ok);
        assertTrue(BrowserUrlRules.parse("http://dsh.example.test/", SERVERS).ok);
    }

    @Test
    public void noServerListAllowsAnyValidHttpAddress() {
        assertTrue(BrowserUrlRules.parse("http://192.0.2.10:3080/").ok);
        assertTrue(BrowserUrlRules.parse("http://192.0.2.10:3080/",
                Collections.<String>emptyList()).ok);
        assertTrue(BrowserUrlRules.parse("http://192.0.2.10:3080/",
                null).ok);
    }

    @Test
    public void configuredServerRequestsAreBlockedEvenAsSubresources() {
        assertTrue(BrowserUrlRules.isConfiguredServerRequest(
                "http://192.0.2.10:3080/__dsh-status", SERVERS));
        assertTrue(BrowserUrlRules.isConfiguredServerRequest(
                "https://dsh.example.test:443/image.png", SERVERS));
        assertTrue(BrowserUrlRules.isConfiguredServerRequest(
                "https://user:pass@dsh.example.test/api", SERVERS));
        assertFalse(BrowserUrlRules.isConfiguredServerRequest(
                "http://192.0.2.10:9999/asset.js", SERVERS));
        assertFalse(BrowserUrlRules.isConfiguredServerRequest(
                "https://example.com/asset.js", SERVERS));
        assertFalse(BrowserUrlRules.isConfiguredServerRequest(
                "data:text/plain,oi", SERVERS));
        assertFalse(BrowserUrlRules.isConfiguredServerRequest(null, SERVERS));
        assertFalse(BrowserUrlRules.isConfiguredServerRequest(
                "http://192.0.2.10:3080/", Collections.<String>emptyList()));
    }
}
