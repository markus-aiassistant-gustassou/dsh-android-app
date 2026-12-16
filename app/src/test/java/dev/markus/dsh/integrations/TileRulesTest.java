package dev.markus.dsh.integrations;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class TileRulesTest {

    @Test
    public void tileIsActiveWhenTheSessionOrServiceIsActive() {
        assertFalse(TileRules.isActive(false, false));
        assertTrue(TileRules.isActive(true, false));
        assertTrue(TileRules.isActive(false, true));
        assertTrue(TileRules.isActive(true, true));
    }
}
