package dev.markus.dsh.config;

import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;



public class SettingsSearchRulesTest {

    @Test
    public void normalizeLowercasesAndStripsAccents() {
        assertEquals("voz configuracao", SettingsSearchRules.normalize(" VOZ  Configuração "));
        assertEquals("notificacoes", SettingsSearchRules.normalize("NOTIFICAÇÕES"));
    }

    @Test
    public void normalizeNullBecomesEmpty() {
        assertEquals("", SettingsSearchRules.normalize(null));
        assertEquals("", SettingsSearchRules.normalize("   "));
    }

    @Test
    public void joinFieldsSkipsNullAndBlankParts() {
        assertEquals("Tema Sistema Claro Escuro",
                SettingsSearchRules.joinFields("Tema", null, "", "Sistema Claro Escuro"));
        assertEquals("", SettingsSearchRules.joinFields(null, "  "));
        assertEquals("", SettingsSearchRules.joinFields());
    }

    @Test
    public void queryMatchesOptionLabelsInJoinedField() {
        String options = SettingsSearchRules.joinFields("Sistema", "Claro", "Escuro");
        assertTrue(SettingsSearchRules.matches("escuro", "Tema", options));
        assertTrue(SettingsSearchRules.matches("MUITO GRANDE", "Tamanho do texto",
                SettingsSearchRules.joinFields("Normal", "Grande", "Muito grande")));
        assertFalse(SettingsSearchRules.matches("escuro", "Tema", "Sistema Claro"));
    }

    @Test
    public void emptyQueryMatchesEverything() {
        assertTrue(SettingsSearchRules.matches("", "Tema"));
        assertTrue(SettingsSearchRules.matches("   ", "Tema"));
        assertTrue(SettingsSearchRules.matches(null, "Tema"));
    }

    @Test
    public void queryMatchesIgnoringCaseAndAccents() {
        assertTrue(SettingsSearchRules.matches("voz", "Ditado por voz"));
        assertTrue(SettingsSearchRules.matches("CONFIGURACAO", "Configuração"));
        assertTrue(SettingsSearchRules.matches("barra", "Barra lateral"));
    }

    @Test
    public void everyWordMustMatchSomewhereInAnyField() {
        assertTrue(SettingsSearchRules.matches("conversa nova", "Nova conversa", "Atalho"));
        assertTrue(SettingsSearchRules.matches("nova atalho", "Nova conversa", "Atalho no ícone"));
        assertFalse(SettingsSearchRules.matches("nova inexistente", "Nova conversa", "Atalho"));
    }

    @Test
    public void missingWordDoesNotMatch() {
        assertFalse(SettingsSearchRules.matches("teclado", "Tema", "Texto"));
    }

    @Test
    public void chineseTextMatchesBySubstring() {
        assertTrue(SettingsSearchRules.matches("设置", "设置和恢复"));
        assertFalse(SettingsSearchRules.matches("通知", "设置和恢复"));
    }

    @Test
    public void blankFieldsDoNotBreakMatching() {
        assertFalse(SettingsSearchRules.matches("tema", "", null, "Texto"));
        assertTrue(SettingsSearchRules.matches("texto", "", null, "Texto"));
    }
}
