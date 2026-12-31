package dev.markus.dsh.connection;

import java.util.Arrays;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;




public class ReconnectRulesTest {

    @Test
    public void delaysDoubleUntilTheCap() {
        assertEquals(3_000L, ReconnectRules.delayMs(1));
        assertEquals(6_000L, ReconnectRules.delayMs(2));
        assertEquals(12_000L, ReconnectRules.delayMs(3));
        assertEquals(24_000L, ReconnectRules.delayMs(4));
        assertEquals(48_000L, ReconnectRules.delayMs(5));
        assertEquals(60_000L, ReconnectRules.delayMs(6));
        assertEquals(60_000L, ReconnectRules.delayMs(7));
        assertEquals(60_000L, ReconnectRules.delayMs(100));
    }

    @Test
    public void invalidAttemptUsesBaseDelay() {
        assertEquals(3_000L, ReconnectRules.delayMs(0));
        assertEquals(3_000L, ReconnectRules.delayMs(-3));
    }

    @Test
    public void networkCoalesceWindowIsShort() {
        assertEquals(300L, ReconnectRules.NETWORK_COALESCE_MS);
    }

    @Test
    public void suppressesNetworksAlreadyActiveAtRegistration() {
        ReconnectRules.NetworkGate<String> gate =
                new ReconnectRules.NetworkGate<>(Arrays.asList("wifi", "vpn"));
        assertFalse(gate.onAvailable("wifi"));
        assertFalse(gate.onAvailable("wifi"));
        assertFalse(gate.onAvailable("vpn"));
        assertFalse(gate.onAvailable("vpn"));
    }

    @Test
    public void reactsOnceToEachNewNetwork() {
        ReconnectRules.NetworkGate<String> gate =
                new ReconnectRules.NetworkGate<>(Arrays.asList("wifi"));
        assertTrue(gate.onAvailable("cell"));
        assertFalse(gate.onAvailable("cell"));
        assertTrue(gate.onAvailable("vpn"));
        assertFalse(gate.onAvailable("vpn"));
    }

    @Test
    public void lostNetworkCanReturnAndTriggerAgain() {
        ReconnectRules.NetworkGate<String> gate =
                new ReconnectRules.NetworkGate<>(Arrays.asList("wifi"));
        assertFalse(gate.onAvailable("wifi"));
        gate.onLost("wifi");
        assertTrue(gate.onAvailable("wifi"));
        gate.onLost("wifi");
        gate.onLost("wifi");
        assertTrue(gate.onAvailable("wifi"));
    }

    @Test
    public void lostInitialNetworkBeforeCallbackIsNotSuppressed() {
        ReconnectRules.NetworkGate<String> gate =
                new ReconnectRules.NetworkGate<>(Arrays.asList("wifi"));
        gate.onLost("wifi");
        assertTrue(gate.onAvailable("wifi"));
    }

    @Test
    public void gateReportsWhetherAnyNetworkRemains() {
        ReconnectRules.NetworkGate<String> gate =
                new ReconnectRules.NetworkGate<>(Arrays.asList("wifi", "vpn"));
        assertTrue(gate.hasActive());
        gate.onLost("wifi");
        assertTrue(gate.hasActive());
        gate.onLost("vpn");
        assertFalse(gate.hasActive());
        assertTrue(gate.onAvailable("cell"));
        assertTrue(gate.hasActive());
    }

    @Test
    public void ignoresNullNetworks() {
        ReconnectRules.NetworkGate<String> gate =
                new ReconnectRules.NetworkGate<>(Arrays.asList(null, "wifi"));
        assertFalse(gate.onAvailable(null));
        gate.onLost(null);
        assertFalse(gate.onAvailable("wifi"));
        assertTrue(gate.onAvailable("cell"));
    }
}
