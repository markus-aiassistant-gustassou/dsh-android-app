package dev.markus.dsh.prompts;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class PromptLibraryRulesTest {

    private static PromptItem item(long id, String name) {
        return new PromptItem(id, name, "texto");
    }

    @Test
    public void trimsNameAndTextButKeepsInnerLineBreaks() {
        assertEquals("Prompt novo", PromptLibraryRules.normalizeName("  Prompt novo \n"));
        assertEquals("linha 1\nlinha 2",
                PromptLibraryRules.normalizeText("\n linha 1\nlinha 2 \n"));
    }

    @Test
    public void rejectsEmptyAndOversizedFields() {
        List<PromptItem> none = Collections.emptyList();
        assertEquals(PromptLibraryRules.AddError.NAME_EMPTY,
                PromptLibraryRules.addError("   ", "texto", none));
        assertEquals(PromptLibraryRules.AddError.TEXT_EMPTY,
                PromptLibraryRules.addError("nome", " \n ", none));
        String longName = new String(new char[PromptLibraryRules.MAX_NAME_LENGTH + 1])
                .replace('\0', 'a');
        String longText = new String(new char[PromptLibraryRules.MAX_TEXT_LENGTH + 1])
                .replace('\0', 'b');
        assertEquals(PromptLibraryRules.AddError.NAME_TOO_LONG,
                PromptLibraryRules.addError(longName, "texto", none));
        assertEquals(PromptLibraryRules.AddError.TEXT_TOO_LONG,
                PromptLibraryRules.addError("nome", longText, none));
    }

    @Test
    public void acceptsExactLimits() {
        List<PromptItem> none = Collections.emptyList();
        String name = new String(new char[PromptLibraryRules.MAX_NAME_LENGTH])
                .replace('\0', 'a');
        String text = new String(new char[PromptLibraryRules.MAX_TEXT_LENGTH])
                .replace('\0', 'b');
        assertNull(PromptLibraryRules.addError(name, text, none));
    }

    @Test
    public void rejectsDuplicateIgnoringCaseAccentsAndExtraSpaces() {
        List<PromptItem> existing = Collections.singletonList(
                item(1L, "Resumir  alterações"));
        assertEquals(PromptLibraryRules.AddError.DUPLICATE,
                PromptLibraryRules.addError("resumir alteracoes", "outro", existing));
        assertEquals(PromptLibraryRules.AddError.DUPLICATE,
                PromptLibraryRules.addError("RESUMIR ALTERAÇÕES", "outro", existing));
        assertNull(PromptLibraryRules.addError("Resumir testes", "outro", existing));
    }

    @Test
    public void limitsTheNumberOfPrompts() {
        List<PromptItem> existing = new ArrayList<>();
        for (int index = 0; index < PromptLibraryRules.MAX_PROMPTS; index++) {
            existing.add(item(index + 1L, "Prompt " + index));
        }
        assertEquals(PromptLibraryRules.AddError.LIMIT,
                PromptLibraryRules.addError("Extra", "texto", existing));
        assertTrue(PromptLibraryRules.addError("Prompt 0", "texto", existing)
                == PromptLibraryRules.AddError.DUPLICATE);
    }

    @Test
    public void findsExistingName() {
        List<PromptItem> existing = Collections.singletonList(item(7L, "Ação"));
        assertTrue(PromptLibraryRules.hasName(existing, "acao"));
        assertFalse(PromptLibraryRules.hasName(existing, "Outra"));
        assertFalse(PromptLibraryRules.hasName(null, "Ação"));
    }
}
