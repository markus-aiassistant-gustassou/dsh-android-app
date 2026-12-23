package dev.markus.dsh.connection;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;





public class ServerAddressesTest {

    @Test
    public void parseStoredNormalizesDeduplicatesAndLimits() {
        String raw = " 192.0.2.10:8080 \n\nhttp://192.0.2.10:8080/ \n"
                + "https://example.test/dsh\ninválido\n"
                + "http://192.0.2.11:1\nhttp://192.0.2.12:1\n"
                + "http://192.0.2.13:1\nhttp://192.0.2.14:1\nhttp://192.0.2.15:1";
        List<String> urls = ServerAddresses.parseStored(raw);
        assertEquals(5, urls.size());
        assertEquals("http://192.0.2.10:8080", urls.get(0));
        assertEquals("https://example.test/dsh", urls.get(1));
    }

    @Test
    public void parseForSaveReportsInvalidLine() {
        ServerAddresses.SaveResult result = ServerAddresses.parseForSave(
                "http://192.0.2.10:3080", "http://192.0.2.11:3080\nftp://x\n");
        assertEquals(ServerAddresses.Error.INVALID_FORMAT, result.error);
        assertEquals(2, result.line);
    }

    @Test
    public void parseForSaveRejectsPrimaryAndDuplicates() {
        ServerAddresses.SaveResult primary = ServerAddresses.parseForSave(
                "http://192.0.2.10:3080", "http://192.0.2.10:3080/\n");
        assertEquals(ServerAddresses.Error.DUPLICATE_PRIMARY, primary.error);
        assertEquals(1, primary.line);

        ServerAddresses.SaveResult duplicate = ServerAddresses.parseForSave(
                "http://192.0.2.10:3080",
                "http://192.0.2.11:3080\nhttp://192.0.2.11:3080\n");
        assertEquals(ServerAddresses.Error.DUPLICATE, duplicate.error);
        assertEquals(2, duplicate.line);
    }

    @Test
    public void parseForSaveKeepsHttpAndHttpsOnTheSameCustomPort() {
        ServerAddresses.SaveResult result = ServerAddresses.parseForSave(
                "http://192.0.2.10:8080",
                "https://192.0.2.10:8080\n");
        assertEquals(ServerAddresses.Error.NONE, result.error);
        assertEquals(Collections.singletonList("https://192.0.2.10:8080"), result.urls);
    }

    @Test
    public void parseForSaveLimitsAlternatives() {
        StringBuilder raw = new StringBuilder();
        for (int i = 1; i <= 6; i++) {
            raw.append("http://192.0.2.").append(20 + i).append(":3080\n");
        }
        ServerAddresses.SaveResult result = ServerAddresses.parseForSave(
                "http://192.0.2.10:3080", raw.toString());
        assertEquals(ServerAddresses.Error.TOO_MANY, result.error);
        assertEquals(6, result.line);
        assertEquals(5, result.urls.size());
    }

    @Test
    public void parseForSaveAcceptsValidListAndJoinRoundTrips() {
        ServerAddresses.SaveResult result = ServerAddresses.parseForSave(
                "http://192.0.2.10:3080",
                "http://192.0.2.11:3080\n https://example.test/dsh/ \n");
        assertEquals(ServerAddresses.Error.NONE, result.error);
        assertEquals(Arrays.asList("http://192.0.2.11:3080",
                "https://example.test/dsh"), result.urls);
        assertEquals("http://192.0.2.11:3080\nhttps://example.test/dsh",
                ServerAddresses.join(result.urls));
    }

    @Test
    public void failoverTriesOtherAddressesBeforeFailedOne() {
        List<String> order = ServerAddresses.failoverOrder(
                "http://192.0.2.10:3080",
                Arrays.asList("http://192.0.2.11:3080", "http://192.0.2.12:3080"),
                "http://192.0.2.10:3080");
        assertEquals(Arrays.asList("http://192.0.2.11:3080",
                "http://192.0.2.12:3080", "http://192.0.2.10:3080"), order);
    }

    @Test
    public void candidatesIncludePrimaryOnce() {
        List<String> candidates = ServerAddresses.candidates(
                "http://192.0.2.10:3080/",
                Arrays.asList("http://192.0.2.10:3080", "http://192.0.2.11:3080"));
        assertEquals(Arrays.asList("http://192.0.2.10:3080",
                "http://192.0.2.11:3080"), candidates);
        assertEquals(Collections.singletonList("http://192.0.2.10:3080"),
                ServerAddresses.candidates("http://192.0.2.10:3080", null));
    }

    @Test
    public void configuredServerMatchesHostSchemeAndPort() {
        List<String> urls = Arrays.asList("http://192.0.2.10:3080",
                "https://example.test/dsh");
        assertTrue(ServerAddresses.isConfiguredServer(
                "http", "192.0.2.10", 3080, urls));
        assertTrue(ServerAddresses.isConfiguredServer(
                "https", "example.test", -1, urls));
        assertFalse(ServerAddresses.isConfiguredServer(
                "http", "192.0.2.10", 3081, urls));
        assertFalse(ServerAddresses.isConfiguredServer(
                "http", "192.0.2.99", 3080, urls));
    }

    @Test
    public void configuredHostMatchesOnlyHostsInTheList() {
        List<String> urls = Arrays.asList("http://192.0.2.10:3080",
                "https://example.test/dsh", "ftp://inválido");
        assertTrue(ServerAddresses.isConfiguredHost("192.0.2.10", urls));
        assertTrue(ServerAddresses.isConfiguredHost("EXAMPLE.TEST", urls));
        assertFalse(ServerAddresses.isConfiguredHost("192.0.2.99", urls));
        assertFalse(ServerAddresses.isConfiguredHost("", urls));
        assertFalse(ServerAddresses.isConfiguredHost(null, urls));
        assertFalse(ServerAddresses.isConfiguredHost("example.test", null));
        assertFalse(ServerAddresses.isConfiguredHost(
                "example.test", Collections.emptyList()));
    }

    @Test
    public void activeHostMatchesOnlyTheActiveUrlHost() {
        assertTrue(ServerAddresses.isActiveHost(
                "192.0.2.10", "http://192.0.2.10:3080"));
        assertTrue(ServerAddresses.isActiveHost(
                "EXAMPLE.TEST", "https://example.test/dsh"));
        assertFalse(ServerAddresses.isActiveHost(
                "192.0.2.11", "http://192.0.2.10:3080"));
        assertFalse(ServerAddresses.isActiveHost("", "http://192.0.2.10:3080"));
        assertFalse(ServerAddresses.isActiveHost("192.0.2.10", ""));
        assertFalse(ServerAddresses.isActiveHost("192.0.2.10", null));
        assertFalse(ServerAddresses.isActiveHost(null, "http://192.0.2.10:3080"));
    }

    @Test
    public void originRulesUseSchemeHostAndNonDefaultPort() {
        Set<String> rules = ServerAddresses.originRules(
                "http://192.0.2.10:3080/dsh/",
                Arrays.asList(
                        "http://192.0.2.10:3080/",
                        "https://example.test:443/dsh/",
                        "http://192.0.2.10:8080/path",
                        "http://192.0.2.11:80/",
                        "ftp://inválido",
                        "http://",
                        null));
        assertEquals(new LinkedHashSet<>(Arrays.asList(
                "http://192.0.2.10:3080",
                "https://example.test",
                "http://192.0.2.10:8080",
                "http://192.0.2.11")), rules);
        assertEquals(Collections.singleton("http://192.0.2.10:3080"),
                ServerAddresses.originRules("http://192.0.2.10:3080/path", null));
        assertTrue(ServerAddresses.originRules(null, null).isEmpty());
    }
}
