package dev.markus.dsh.notifications;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ForegroundStartGateTest {

    @Test
    public void beginStartMarksPendingAndBlocksSecondBegin() {
        ForegroundStartGate gate = new ForegroundStartGate();

        assertTrue(gate.beginStart());
        assertTrue(gate.isPending());
        assertFalse(gate.isForegroundStarted());
        assertFalse(gate.beginStart());
    }

    @Test
    public void stopServiceIsBlockedWhileStartIsPending() {
        ForegroundStartGate gate = new ForegroundStartGate();
        gate.beginStart();

        assertFalse(gate.shouldStopService());
    }

    @Test
    public void foregroundStartedClearsPendingAndAllowsStopService() {
        ForegroundStartGate gate = new ForegroundStartGate();
        gate.beginStart();

        gate.onForegroundStarted();

        assertFalse(gate.isPending());
        assertTrue(gate.isForegroundStarted());
        assertTrue(gate.shouldStopService());
    }

    @Test
    public void startFailureClearsPendingAndAllowsANewAttempt() {
        ForegroundStartGate gate = new ForegroundStartGate();
        gate.beginStart();

        gate.onStartFailed();

        assertFalse(gate.isPending());
        assertFalse(gate.isForegroundStarted());
        assertTrue(gate.shouldStopService());
        assertTrue(gate.beginStart());
    }

    @Test
    public void stoppedClearsStartedState() {
        ForegroundStartGate gate = new ForegroundStartGate();
        gate.beginStart();
        gate.onForegroundStarted();

        gate.onStopped();

        assertFalse(gate.isPending());
        assertFalse(gate.isForegroundStarted());
        assertTrue(gate.beginStart());
    }
}
