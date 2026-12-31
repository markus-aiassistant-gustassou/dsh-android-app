package dev.markus.dsh.browser;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class BrowserWebSocketRulesTest {

    private static final List<String> SERVERS = Collections.unmodifiableList(Arrays.asList(
            "http://192.0.2.10:3080",
            "https://dsh.example.test",
            "http://[2001:db8::1]:8080",
            "ftp://ignored.example"));

    @Test
    public void endpointsNormalizeHostDefaultPortAndIPv6() {
        List<BrowserWebSocketRules.Endpoint> endpoints =
                BrowserWebSocketRules.blockedEndpoints(SERVERS);
        assertEquals(3, endpoints.size());
        assertEquals(new BrowserWebSocketRules.Endpoint("192.0.2.10", 3080),
                endpoints.get(0));
        assertEquals(new BrowserWebSocketRules.Endpoint("dsh.example.test", 443),
                endpoints.get(1));
        assertEquals(new BrowserWebSocketRules.Endpoint("2001:db8::1", 8080),
                endpoints.get(2));
        assertTrue(BrowserWebSocketRules.blockedEndpoints(null).isEmpty());
        assertTrue(BrowserWebSocketRules.blockedEndpoints(
                Collections.singletonList("endereco-invalido")).isEmpty());
    }

    @Test
    public void blocksWebSocketToConfiguredHostAndPortOnly() {
        assertTrue(BrowserWebSocketRules.isBlocked(
                "ws://192.0.2.10:3080/socket", SERVERS));
        assertTrue(BrowserWebSocketRules.isBlocked(
                "wss://192.0.2.10:3080/socket", SERVERS));
        assertTrue(BrowserWebSocketRules.isBlocked(
                "wss://DSH.EXAMPLE.TEST/socket", SERVERS));
        assertTrue(BrowserWebSocketRules.isBlocked(
                "ws://[2001:db8::1]:8080/socket", SERVERS));
        assertFalse(BrowserWebSocketRules.isBlocked(
                "ws://192.0.2.10:9999/socket", SERVERS));
        assertFalse(BrowserWebSocketRules.isBlocked(
                "ws://dsh.example.test/socket", SERVERS));
        assertFalse(BrowserWebSocketRules.isBlocked(
                "ws://example.test:443/socket", SERVERS));
        assertFalse(BrowserWebSocketRules.isBlocked(
                "http://192.0.2.10:3080/", SERVERS));
        assertFalse(BrowserWebSocketRules.isBlocked("ws://192.0.2.10:3080/",
                Collections.<String>emptyList()));
        assertFalse(BrowserWebSocketRules.isBlocked(null, SERVERS));
    }

    @Test
    public void scriptCarriesEndpointsAndWrapsBothConstructors() {
        String script = BrowserWebSocketRules.documentStartScript(SERVERS);
        assertTrue(script.contains("{\"h\":\"192.0.2.10\",\"p\":3080}"));
        assertTrue(script.contains("{\"h\":\"dsh.example.test\",\"p\":443}"));
        assertTrue(script.contains("{\"h\":\"2001:db8::1\",\"p\":8080}"));
        assertTrue(script.contains("__dshWebSocketBlocked"));
        assertTrue(script.contains("window.WebSocket=BlockedWebSocket"));
        assertTrue(script.contains("window.WebSocketStream=BlockedWebSocketStream"));
        assertTrue("Worker também precisa ser bloqueado",
                script.contains("blockGlobal('Worker'"));
        assertTrue("SharedWorker também precisa ser bloqueado",
                script.contains("blockGlobal('SharedWorker'"));
        assertTrue(script.contains("DOMException"));
        assertTrue(script.contains("SecurityError"));
        assertTrue(script.contains("new URL(String(input),"));
        assertFalse(script.contains("ws://192.0.2.10"));
    }

    @Test
    public void serverChangeReloadsOrUnloadsTheOpenPage() {
        assertEquals(BrowserWebSocketRules.PageAction.RELOAD,
                BrowserWebSocketRules.pageActionAfterServerChange(
                        "https://example.test/page", SERVERS, true));
        assertEquals(BrowserWebSocketRules.PageAction.BLOCK_SERVER,
                BrowserWebSocketRules.pageActionAfterServerChange(
                        "http://192.0.2.10:3080/chat", SERVERS, true));
        assertEquals(BrowserWebSocketRules.PageAction.BLOCK_UNSUPPORTED,
                BrowserWebSocketRules.pageActionAfterServerChange(
                        "https://example.test/page", SERVERS, false));
        assertEquals(BrowserWebSocketRules.PageAction.RELOAD,
                BrowserWebSocketRules.pageActionAfterServerChange(
                        "https://example.test/page",
                        Collections.<String>emptyList(), false));
        assertEquals(BrowserWebSocketRules.PageAction.KEEP,
                BrowserWebSocketRules.pageActionAfterServerChange(
                        "about:blank", SERVERS, false));
        assertEquals(BrowserWebSocketRules.PageAction.KEEP,
                BrowserWebSocketRules.pageActionAfterServerChange(
                        null, SERVERS, true));
    }
}
