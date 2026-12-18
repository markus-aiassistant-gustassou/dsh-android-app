package dev.markus.dsh.prompts;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class PromptLibraryCodecTest {

    @Test
    public void roundTripPreservesAccentsSpacesAndLineBreaks() {
        String name = "Revisar ação";
        String text = "Primeira linha\n  segunda linha com ação e = sinal: 100%\nterceira";
        String encoded = PromptLibraryCodec.encode(name, text);
        PromptItem decoded = PromptLibraryCodec.decode(9L, encoded);
        assertEquals(new PromptItem(9L, name, text), decoded);
    }

    @Test
    public void rejectsInvalidEnvelopeAndInvalidFields() {
        assertNull(PromptLibraryCodec.decode(0L, PromptLibraryCodec.encode("a", "b")));
        assertNull(PromptLibraryCodec.decode(1L, "nada"));
        assertNull(PromptLibraryCodec.decode(1L, "version=1\nname=  \ntext=algo\n"));
        assertNull(PromptLibraryCodec.decode(1L, "version=2\nname=a\ntext=b\n"));
        assertNull(PromptLibraryCodec.decode(1L, "version=1\nname=a\ntext=\n"));
    }
}
