package dev.markus.dsh.web;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;





public class RecoveryRulesTest {

    @Test
    public void pruneKeepsOnlyAttemptsInsideTheWindow() {
        long now = 100_000L;
        List<Long> pruned = RecoveryRules.prune(
                Arrays.asList(now - 61_000L, now - 60_000L, now - 1_000L, now + 1L),
                now);
        assertEquals(Arrays.asList(now - 60_000L, now - 1_000L), pruned);
    }

    @Test
    public void allowsAtMostThreeAttempts() {
        assertTrue(RecoveryRules.canAttempt(0));
        assertTrue(RecoveryRules.canAttempt(1));
        assertTrue(RecoveryRules.canAttempt(2));
        assertFalse(RecoveryRules.canAttempt(3));
        assertFalse(RecoveryRules.canAttempt(10));
    }

    @Test
    public void expiredAttemptsFreeTheLimit() {
        long now = 200_000L;
        List<Long> old = Arrays.asList(now - 70_000L, now - 50_000L, now - 10_000L);
        List<Long> recent = RecoveryRules.prune(old, now);
        assertEquals(2, recent.size());
        assertTrue(RecoveryRules.canAttempt(recent.size()));
        assertEquals(0, RecoveryRules.prune(Collections.emptyList(), now).size());
    }
}
