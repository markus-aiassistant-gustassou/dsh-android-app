package dev.markus.dsh.web;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class HapticRulesTest {

    @Test
    public void mapsKnownLightFeedbackCodes() {
        assertEquals(HapticRules.Feedback.CLOCK_TICK,
                HapticRules.fromCode(HapticRules.KIND_TICK));
        assertEquals(HapticRules.Feedback.CONFIRM,
                HapticRules.fromCode(HapticRules.KIND_CONFIRM));
        assertEquals(HapticRules.Feedback.CONTEXT_CLICK,
                HapticRules.fromCode(HapticRules.KIND_CONTEXT_CLICK));
    }

    @Test
    public void ignoresUnknownCodes() {
        assertNull(HapticRules.fromCode(-1));
        assertNull(HapticRules.fromCode(99));
    }
}
