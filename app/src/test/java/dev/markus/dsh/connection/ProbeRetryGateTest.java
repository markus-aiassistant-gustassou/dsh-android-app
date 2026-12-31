package dev.markus.dsh.connection;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ProbeRetryGateTest {

    @Test
    public void failedProbeDoesNotSpendTheAutomaticRetry() {
        ProbeRetryGate gate = new ProbeRetryGate();

        assertFalse(gate.allowAutoReload(false));
        assertTrue(gate.allowAutoReload(true));
    }

    @Test
    public void oneSuccessfulProbeAllowsOnlyOneAutomaticRetry() {
        ProbeRetryGate gate = new ProbeRetryGate();

        assertTrue(gate.allowAutoReload(true));
        assertFalse(gate.allowAutoReload(true));
        assertFalse(gate.allowAutoReload(true));
    }

    @Test
    public void armingAllowsAnotherAutomaticRetry() {
        ProbeRetryGate gate = new ProbeRetryGate();

        assertTrue(gate.allowAutoReload(true));
        gate.arm();
        assertFalse(gate.allowAutoReload(false));
        assertTrue(gate.allowAutoReload(true));
    }
}
