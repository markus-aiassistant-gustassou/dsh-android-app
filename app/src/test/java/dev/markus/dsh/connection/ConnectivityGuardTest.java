package dev.markus.dsh.connection;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.Test;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * A rede ativa pode ser uma VPN/Tailscale sem a capacidade INTERNET enquanto
 * outra rede rastreada pelo VpnNetworkTracker tem internet. A guarda da VPN
 * não pode impedir a verificação das capacidades de internet das VPNs.
 */
public class ConnectivityGuardTest {

    private static String read(String relative) throws IOException {
        Path path = Paths.get("src/main/" + relative);
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/" + relative);
        }
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    private static String blockFrom(String source, int start) {
        int open = source.indexOf('{', start);
        int depth = 0;
        for (int i = open; i < source.length(); i++) {
            char c = source.charAt(i);
            if (c == '{') {
                depth++;
            } else if (c == '}' && --depth == 0) {
                return source.substring(start, i + 1);
            }
        }
        throw new AssertionError("bloco não fechado");
    }

    @Test
    public void vpnTrackerInternetCheckDoesNotDependOnHasVpn() throws IOException {
        String inspector = read("java/dev/markus/dsh/connection/ConnectivityInspector.java");
        int vpnMark = inspector.indexOf("if (!hasVpn && VpnNetworkTracker.hasActiveVpn())");
        assertTrue(vpnMark >= 0);
        String vpnBlock = blockFrom(inspector, vpnMark);
        assertTrue(vpnBlock.contains("hasVpn = true;"));
        assertFalse("a varredura de VPNs não pode ficar presa à guarda !hasVpn",
                vpnBlock.contains("VpnNetworkTracker.snapshot()"));
        String after = inspector.substring(vpnBlock.length() + vpnMark,
                inspector.indexOf("return ConnectivityRules.classify(", vpnMark));
        assertTrue(after.contains("if (!hasInternet)"));
        assertTrue(after.contains("VpnNetworkTracker.snapshot()"));
    }
}
