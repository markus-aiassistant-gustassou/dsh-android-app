package dev.markus.dsh.main;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class BackExitRulesTest {

    @Test
    public void exitsImmediatelyWhenConfirmationIsDisabled() {
        assertEquals(BackExitRules.Decision.EXIT,
                BackExitRules.decide(false, 0L, 1000L));
        assertEquals(BackExitRules.Decision.EXIT,
                BackExitRules.decide(false, 1000L, 1100L));
    }

    @Test
    public void firstPressAsksForConfirmation() {
        assertEquals(BackExitRules.Decision.CONFIRM_EXIT,
                BackExitRules.decide(true, 0L, 1000L));
    }

    @Test
    public void secondPressInsideTheWindowExits() {
        assertEquals(BackExitRules.Decision.EXIT,
                BackExitRules.decide(true, 1000L, 1500L));
    }

    @Test
    public void secondPressAtTheWindowLimitExits() {
        assertEquals(BackExitRules.Decision.EXIT,
                BackExitRules.decide(true, 1000L, 1000L + BackExitRules.CONFIRM_WINDOW_MS));
    }

    @Test
    public void secondPressAfterTheWindowAsksAgain() {
        assertEquals(BackExitRules.Decision.CONFIRM_EXIT,
                BackExitRules.decide(true, 1000L, 1001L + BackExitRules.CONFIRM_WINDOW_MS));
    }

    @Test
    public void windowIsTwoSeconds() {
        assertEquals(2000L, BackExitRules.CONFIRM_WINDOW_MS);
    }

    @Test
    public void clockGoingBackwardDoesNotExit() {
        assertEquals(BackExitRules.Decision.CONFIRM_EXIT,
                BackExitRules.decide(true, 2000L, 1000L));
    }
}
