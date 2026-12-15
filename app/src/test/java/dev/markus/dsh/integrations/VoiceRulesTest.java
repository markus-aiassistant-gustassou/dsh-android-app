package dev.markus.dsh.integrations;

import java.util.Arrays;
import java.util.Collections;
import org.junit.Test;
import static org.junit.Assert.assertEquals;





public class VoiceRulesTest {

    @Test
    public void picksFirstNonEmptyTrimmedResult() {
        assertEquals("olá", VoiceRules.firstResult(Arrays.asList("  ", null, " olá ")));
        assertEquals("", VoiceRules.firstResult(Collections.emptyList()));
        assertEquals("", VoiceRules.firstResult(null));
    }
}
