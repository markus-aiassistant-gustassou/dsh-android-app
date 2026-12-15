package dev.markus.dsh.web;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.Test;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;





public class MobileShellCssTest {

    private static String raw(String name) throws IOException {
        Path path = Paths.get("src/main/res/raw/" + name);
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/res/raw/" + name);
        }
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    @Test
    public void cssLocksZoomBounceAndKeepsTouchTargets() throws IOException {
        String css = raw("mobile_shell.css");
        assertTrue(css.contains("overscroll-behavior: none"));
        assertTrue(css.contains("touch-action: manipulation"));
        assertTrue(css.contains("dsh-keyboard-open"));
        assertTrue(css.contains("dsh-composer-expanded"));
        assertFalse(css.contains("@media (max-width"));
        assertFalse(css.contains("min-width:"));
        assertFalse(css.contains("min-height:"));
    }

    @Test
    public void scriptInterceptsEnterAndHandlesBeforeInput() throws IOException {
        String js = raw("mobile_shell_script.js");
        assertTrue(js.contains("event.key === 'Enter'"));
        assertTrue(js.contains("state.enterNewline"));
        assertTrue(js.contains("beforeinput"));
        assertTrue(js.contains("shiftKey: true"));
        assertTrue(js.contains("dispatchEvent(synthetic)"));
        assertTrue(js.contains("stopImmediatePropagation"));
    }
}
