package dev.markus.dsh;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class LockRulesTest {

    @Test
    public void disabledNeverLocks() {
        assertFalse(LockRules.shouldLock(false, true, false, 0L, 100_000L));
        assertFalse(LockRules.shouldLock(false, true, true, 10L, 100_000L));
    }

    @Test
    public void deviceWithoutSecureLockNeverLocks() {
        assertFalse(LockRules.shouldLock(true, false, false, 0L, 100_000L));
    }

    @Test
    public void coldStartLocksUntilUnlocked() {
        assertTrue(LockRules.shouldLock(true, true, false, 0L, 100_000L));
    }

    @Test
    public void shortBackgroundDoesNotLock() {
        long backgroundSince = 50_000L;
        long now = backgroundSince + LockRules.TIMEOUT_MS - 1L;
        assertFalse(LockRules.shouldLock(true, true, true, backgroundSince, now));
    }

    @Test
    public void timeoutInBackgroundLocks() {
        long backgroundSince = 50_000L;
        long now = backgroundSince + LockRules.TIMEOUT_MS;
        assertTrue(LockRules.shouldLock(true, true, true, backgroundSince, now));
    }

    @Test
    public void foregroundWithoutBackgroundStaysUnlocked() {
        assertFalse(LockRules.shouldLock(true, true, true, 0L, 100_000L));
    }
}
