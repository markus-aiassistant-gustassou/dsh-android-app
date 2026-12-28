package dev.markus.dsh.main;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

/**
 * Valores de ActivityInfo usados nos casos: UNSPECIFIED vale -1, PORTRAIT
 * vale 0 e LANDSCAPE vale 1.
 */
public class TableOrientationRulesTest {

    private static final int UNSPECIFIED = -1;
    private static final int PORTRAIT = 0;
    private static final int LANDSCAPE = 1;

    @Test
    public void autoRotationOnReturnsToSensor() {
        assertEquals(UNSPECIFIED,
                TableOrientationRules.restoreOrientation(true, PORTRAIT, LANDSCAPE));
    }

    @Test
    public void autoRotationOffReturnsPreviousOrientation() {
        assertEquals(PORTRAIT,
                TableOrientationRules.restoreOrientation(false, PORTRAIT, LANDSCAPE));
    }

    @Test
    public void autoRotationOffWithoutPreviousUsesCurrentOrientation() {
        assertEquals(LANDSCAPE,
                TableOrientationRules.restoreOrientation(false, UNSPECIFIED, LANDSCAPE));
    }
}
