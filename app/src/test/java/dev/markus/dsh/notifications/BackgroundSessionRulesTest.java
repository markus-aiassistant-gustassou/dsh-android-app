package dev.markus.dsh.notifications;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class BackgroundSessionRulesTest {

    @Test
    public void hostStartsOnlyForSystemDestroyWithLoadedPageAndRunningService() {
        assertTrue(BackgroundSessionRules.shouldStartHost(
                false, false, true, true, true));
        assertFalse("saída do usuário",
                BackgroundSessionRules.shouldStartHost(true, false, true, true, true));
        assertFalse("troca de configuração",
                BackgroundSessionRules.shouldStartHost(false, true, true, true, true));
        assertFalse("página não carregada",
                BackgroundSessionRules.shouldStartHost(false, false, false, true, true));
        assertFalse("servidor diferente",
                BackgroundSessionRules.shouldStartHost(false, false, true, false, true));
        assertFalse("serviço parado",
                BackgroundSessionRules.shouldStartHost(false, false, true, true, false));
    }

    @Test
    public void retryBacksOffUpToSixtySeconds() {
        assertEquals(5_000L, BackgroundSessionRules.retryDelayMs(0));
        assertEquals(10_000L, BackgroundSessionRules.retryDelayMs(1));
        assertEquals(20_000L, BackgroundSessionRules.retryDelayMs(2));
        assertEquals(40_000L, BackgroundSessionRules.retryDelayMs(3));
        assertEquals(60_000L, BackgroundSessionRules.retryDelayMs(4));
        assertEquals(60_000L, BackgroundSessionRules.retryDelayMs(20));
        assertEquals(5_000L, BackgroundSessionRules.retryDelayMs(-3));
    }
}
