package dev.markus.dsh.connection;

import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;




public class ServerRulesTest {

    @Test
    public void sameHostSchemeAndDefaultPorts() {
        assertTrue(ServerRules.isSameServer(
                "http", "192.0.2.10", -1,
                "http", "192.0.2.10", 80));
        assertTrue(ServerRules.isSameServer(
                "https", "192.0.2.10", -1,
                "https", "192.0.2.10", 443));
        assertTrue(ServerRules.isSameServer(
                "http", "192.0.2.10", 8080,
                "http", "192.0.2.10", 8080));
        assertEquals(80, ServerRules.effectivePort("http", -1));
        assertEquals(443, ServerRules.effectivePort("https", -1));
        assertEquals(3080, ServerRules.effectivePort("http", 3080));
    }

    @Test
    public void hostComparisonIgnoresCase() {
        assertTrue(ServerRules.isSameServer(
                "http", "Example.TEST", -1,
                "http", "example.test", 80));
    }

    @Test
    public void rejectsDifferentHostSchemeOrPort() {
        assertFalse(ServerRules.isSameServer(
                "http", "192.0.2.10", -1,
                "http", "192.0.2.11", 80));
        assertFalse(ServerRules.isSameServer(
                "https", "192.0.2.10", -1,
                "http", "192.0.2.10", 80));
        assertFalse(ServerRules.isSameServer(
                "http", "192.0.2.10", 3080,
                "http", "192.0.2.10", 3081));
        assertFalse("http e https na mesma porta customizada são servidores diferentes",
                ServerRules.isSameServer(
                        "http", "192.0.2.10", 8080,
                        "https", "192.0.2.10", 8080));
        assertTrue("esquema é comparado sem diferenciar maiúsculas",
                ServerRules.isSameServer(
                        "HTTPS", "192.0.2.10", -1,
                        "https", "192.0.2.10", 443));
    }

    @Test
    public void rejectsInvalidSchemeAndMissingHost() {
        assertFalse(ServerRules.isSameServer(
                "http", "192.0.2.10", -1,
                "ftp", "192.0.2.10", 80));
        assertFalse(ServerRules.isSameServer(
                "http", null, -1,
                "http", "192.0.2.10", 80));
    }

    @Test
    public void sameHostIgnoresCaseAndRejectsBlankValues() {
        assertTrue(ServerRules.sameHost("Example.TEST", "example.test"));
        assertFalse(ServerRules.sameHost("192.0.2.10", "192.0.2.11"));
        assertFalse(ServerRules.sameHost(null, "example.test"));
        assertFalse(ServerRules.sameHost("example.test", ""));
        assertFalse(ServerRules.sameHost(" ", " "));
    }

    @Test
    public void buildsBasicAuthorization() {
        assertEquals("Basic dXNlcjpwYXNz",
                ServerRules.authorization("user", "pass"));
        assertEquals("Basic Og==", ServerRules.authorization("", ""));
        assertEquals("Basic dXNlcjo=", ServerRules.authorization("user", null));
    }

    @Test
    public void optionalAuthorizationSkipsOnlyWhenBothAreBlank() {
        assertEquals("", ServerRules.optionalAuthorization(null, null));
        assertEquals("", ServerRules.optionalAuthorization("", null));
        assertEquals("", ServerRules.optionalAuthorization(null, ""));
        assertEquals("", ServerRules.optionalAuthorization("", ""));
        assertEquals("Basic dXNlcjo=", ServerRules.optionalAuthorization("user", null));
        assertEquals("Basic OnBhc3M=", ServerRules.optionalAuthorization(null, "pass"));
        assertEquals("Basic dXNlcjpwYXNz",
                ServerRules.optionalAuthorization("user", "pass"));
    }
}
