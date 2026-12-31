package dev.markus.dsh.ui;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class SwipeDismissRulesTest {

    @Test
    public void startsOnlyWithRightwardHorizontalDominanceAfterSlop() {
        assertTrue(SwipeDismissRules.shouldStart(20f, 5f, 8f));
        assertTrue(SwipeDismissRules.shouldStart(20f, 10f, 8f));
        assertFalse(SwipeDismissRules.shouldStart(8f, 0f, 8f));
        assertFalse(SwipeDismissRules.shouldStart(20f, 20f, 8f));
        assertFalse(SwipeDismissRules.shouldStart(-30f, 0f, 8f));
    }

    @Test
    public void progressAndTranslationStayInsideTheScreen() {
        assertEquals(0.25f, SwipeDismissRules.progress(100f, 400f), 0.0001f);
        assertEquals(0f, SwipeDismissRules.progress(-10f, 400f), 0.0001f);
        assertEquals(1f, SwipeDismissRules.progress(500f, 400f), 0.0001f);
        assertEquals(0f, SwipeDismissRules.progress(100f, 0f), 0.0001f);

        assertEquals(100f, SwipeDismissRules.translationPx(100f, 400f), 0.0001f);
        assertEquals(400f, SwipeDismissRules.translationPx(500f, 400f), 0.0001f);
        assertEquals(0f, SwipeDismissRules.translationPx(-10f, 400f), 0.0001f);
    }

    @Test
    public void dismissesByDistanceOrByRightwardFling() {
        assertTrue(SwipeDismissRules.shouldDismiss(100f, 400f, 0f, 3f));
        assertFalse(SwipeDismissRules.shouldDismiss(99f, 400f, 0f, 3f));
        assertTrue(SwipeDismissRules.shouldDismiss(40f, 400f, 2400f, 3f));
        assertFalse(SwipeDismissRules.shouldDismiss(40f, 400f, 2300f, 3f));
        assertFalse(SwipeDismissRules.shouldDismiss(40f, 400f, -2400f, 3f));
        assertFalse(SwipeDismissRules.shouldDismiss(0f, 400f, 3000f, 3f));
        assertFalse(SwipeDismissRules.shouldDismiss(100f, 0f, 0f, 3f));
    }

    @Test
    public void scrimIsAbsentAtBothEndsAndFadesWithProgress() {
        assertEquals(0, SwipeDismissRules.scrimAlpha(0f, 89));
        assertEquals(0, SwipeDismissRules.scrimAlpha(1f, 89));
        assertEquals(45, SwipeDismissRules.scrimAlpha(0.5f, 89));
        assertEquals(0, SwipeDismissRules.scrimAlpha(0.5f, 0));
    }
}
