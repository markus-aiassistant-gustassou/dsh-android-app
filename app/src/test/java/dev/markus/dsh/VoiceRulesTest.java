package dev.markus.dsh;

import static org.junit.Assert.assertEquals;

import java.util.Arrays;
import java.util.Collections;

import org.junit.Test;

public class VoiceRulesTest {

    @Test
    public void picksFirstNonEmptyTrimmedResult() {
        assertEquals("olá", VoiceRules.firstResult(Arrays.asList("  ", null, " olá ")));
        assertEquals("", VoiceRules.firstResult(Collections.emptyList()));
        assertEquals("", VoiceRules.firstResult(null));
    }
}
