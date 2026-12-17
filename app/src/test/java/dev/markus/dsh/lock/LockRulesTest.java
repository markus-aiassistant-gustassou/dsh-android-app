package dev.markus.dsh.lock;

import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;




public class LockRulesTest {

    @Test
    public void disabledNeverLocks() {
        assertFalse(LockRules.shouldLock(false, true, false, 0L, 100_000L, 0));
        assertFalse(LockRules.shouldLock(false, true, true, 10L, 100_000L, 0));
    }

    @Test
    public void deviceWithoutSecureLockNeverLocks() {
        assertFalse(LockRules.shouldLock(true, false, false, 0L, 100_000L, 0));
    }

    @Test
    public void coldStartLocksUntilUnlocked() {
        assertTrue(LockRules.shouldLock(true, true, false, 0L, 100_000L, 0));
    }

    @Test
    public void shortBackgroundDoesNotLock() {
        long backgroundSince = 50_000L;
        long now = backgroundSince + LockRules.LOCK_ONE_MINUTE - 1L;
        assertFalse(LockRules.shouldLock(true, true, true, backgroundSince, now,
                LockRules.LOCK_ONE_MINUTE));
    }

    @Test
    public void timeoutInBackgroundLocks() {
        long backgroundSince = 50_000L;
        long now = backgroundSince + LockRules.LOCK_ONE_MINUTE;
        assertTrue(LockRules.shouldLock(true, true, true, backgroundSince, now,
                LockRules.LOCK_ONE_MINUTE));
    }

    @Test
    public void foregroundWithoutBackgroundStaysUnlocked() {
        assertFalse(LockRules.shouldLock(true, true, true, 0L, 100_000L,
                LockRules.LOCK_ONE_MINUTE));
    }

    @Test
    public void internalNavigationWithImmediateTimeoutDoesNotLock() {
        assertFalse(LockRules.shouldLock(true, true, true, 0L, 100_000L,
                LockRules.LOCK_IMMEDIATE));
    }

    @Test
    public void coldOpenLocksWithOnOpenOnly() {
        assertTrue(LockRules.shouldLock(true, true, false, 0L, 100_000L,
                LockRules.LOCK_ON_OPEN_ONLY));
    }

    @Test
    public void immediateLocksAsSoonAsAppGoesToBackground() {
        assertTrue(LockRules.shouldLock(true, true, true, 50_000L, 50_000L,
                LockRules.LOCK_IMMEDIATE));
    }

    @Test
    public void onOpenOnlyIgnoresBackground() {
        assertFalse(LockRules.shouldLock(true, true, true, 50_000L, 500_000L,
                LockRules.LOCK_ON_OPEN_ONLY));
        assertTrue(LockRules.shouldLock(true, true, false, 0L, 500_000L,
                LockRules.LOCK_ON_OPEN_ONLY));
    }

    @Test
    public void fiveMinutesTimeoutIsRespected() {
        long backgroundSince = 50_000L;
        assertFalse(LockRules.shouldLock(true, true, true, backgroundSince,
                backgroundSince + LockRules.LOCK_FIVE_MINUTES - 1L,
                LockRules.LOCK_FIVE_MINUTES));
        assertTrue(LockRules.shouldLock(true, true, true, backgroundSince,
                backgroundSince + LockRules.LOCK_FIVE_MINUTES,
                LockRules.LOCK_FIVE_MINUTES));
    }

    @Test
    public void invalidTimeoutFallsBackToOneMinute() {
        assertEquals(LockRules.LOCK_ONE_MINUTE, LockRules.normalizeTimeout(12345));
        assertEquals(LockRules.LOCK_IMMEDIATE, LockRules.normalizeTimeout(0));
    }
}
