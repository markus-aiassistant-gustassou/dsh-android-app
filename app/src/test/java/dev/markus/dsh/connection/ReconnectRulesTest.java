package dev.markus.dsh.connection;

import org.junit.Test;
import static org.junit.Assert.assertEquals;




public class ReconnectRulesTest {

    @Test
    public void delaysDoubleUntilTheCap() {
        assertEquals(3_000L, ReconnectRules.delayMs(1));
        assertEquals(6_000L, ReconnectRules.delayMs(2));
        assertEquals(12_000L, ReconnectRules.delayMs(3));
        assertEquals(24_000L, ReconnectRules.delayMs(4));
        assertEquals(48_000L, ReconnectRules.delayMs(5));
        assertEquals(60_000L, ReconnectRules.delayMs(6));
        assertEquals(60_000L, ReconnectRules.delayMs(7));
        assertEquals(60_000L, ReconnectRules.delayMs(100));
    }

    @Test
    public void invalidAttemptUsesBaseDelay() {
        assertEquals(3_000L, ReconnectRules.delayMs(0));
        assertEquals(3_000L, ReconnectRules.delayMs(-3));
    }
}
