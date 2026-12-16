package dev.markus.dsh.web;

import java.util.List;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class GestureExclusionRulesTest {

    @Test
    public void protectsBothEdgesCenteredAndCappedAtTwoHundredDp() {
        List<GestureExclusionRules.ExclusionRect> rects =
                GestureExclusionRules.compute(1000, 2000, 1f, true, true);
        assertEquals(2, rects.size());
        assertEquals(0, rects.get(0).left);
        assertEquals(900, rects.get(0).top);
        assertEquals(48, rects.get(0).right);
        assertEquals(1100, rects.get(0).bottom);
        assertEquals(952, rects.get(1).left);
        assertEquals(900, rects.get(1).top);
        assertEquals(1000, rects.get(1).right);
        assertEquals(1100, rects.get(1).bottom);
    }

    @Test
    public void convertsDensityAndClampsToViewHeight() {
        List<GestureExclusionRules.ExclusionRect> rects =
                GestureExclusionRules.compute(1000, 300, 2f, true, false);
        assertEquals(1, rects.size());
        assertEquals(0, rects.get(0).left);
        assertEquals(0, rects.get(0).top);
        assertEquals(96, rects.get(0).right);
        assertEquals(300, rects.get(0).bottom);
    }

    @Test
    public void disabledSidesAndEmptyViewReturnNoRects() {
        assertTrue(GestureExclusionRules.compute(1000, 2000, 1f, false, false)
                .isEmpty());
        assertTrue(GestureExclusionRules.compute(0, 2000, 1f, true, true)
                .isEmpty());
        assertTrue(GestureExclusionRules.compute(1000, 0, 1f, true, true)
                .isEmpty());
        assertTrue(GestureExclusionRules.compute(1000, 2000, 0f, true, true)
                .isEmpty());
    }
}
