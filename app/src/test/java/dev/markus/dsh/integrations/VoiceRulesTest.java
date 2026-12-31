package dev.markus.dsh.integrations;

import java.util.Arrays;
import java.util.Collections;
import java.util.Locale;
import org.junit.Test;
import static org.junit.Assert.assertEquals;





public class VoiceRulesTest {

    @Test
    public void languageTagFollowsTheAppLocale() {
        assertEquals("pt-BR", VoiceRules.languageTag(new Locale("pt", "BR")));
        assertEquals("en", VoiceRules.languageTag(Locale.ENGLISH));
        assertEquals("es", VoiceRules.languageTag(new Locale("es")));
        assertEquals("zh-CN", VoiceRules.languageTag(new Locale("zh", "CN")));
    }

    @Test
    public void languageTagFallsBackToEnglishForUnsupportedLanguages() {
        assertEquals("en", VoiceRules.languageTag(new Locale("fr", "FR")));
        assertEquals("pt-BR", VoiceRules.languageTag(new Locale("pt", "PT")));
    }

    @Test
    public void languageTagFallsBackToEnglishWhenUnknown() {
        assertEquals("en", VoiceRules.languageTag(null));
        assertEquals("en", VoiceRules.languageTag(Locale.ROOT));
        assertEquals("en", VoiceRules.languageTag(new Locale("und")));
    }

    @Test
    public void picksFirstNonEmptyTrimmedResult() {
        assertEquals("olá", VoiceRules.firstResult(Arrays.asList("  ", null, " olá ")));
        assertEquals("", VoiceRules.firstResult(Collections.emptyList()));
        assertEquals("", VoiceRules.firstResult(null));
    }
}
