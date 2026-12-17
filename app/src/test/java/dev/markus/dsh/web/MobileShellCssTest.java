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
    public void cssKeepsTriggerMenuReadable() throws IOException {
        String css = raw("mobile_shell.css");
        int composerRule = css.indexOf("[data-composer-seat] button {");
        int menuOverride = css.indexOf("[data-composer-seat] [data-trigger-menu] button {");
        assertTrue(composerRule >= 0);
        assertTrue(menuOverride > composerRule);
        assertTrue(css.substring(composerRule, menuOverride).contains("max-width: 42vw;"));
        String menuCss = css.substring(menuOverride);
        assertTrue(menuCss.contains("max-width: none;"));
        assertTrue(menuCss.contains("flex-shrink: 0;"));
        assertTrue(css.contains("[data-trigger-menu] button[role=\"option\"] {"));
        assertTrue(css.contains("flex-shrink: 1;"));
        assertTrue(css.contains("white-space: normal;"));
        assertTrue(css.contains("overflow-wrap: anywhere;"));
    }

    @Test
    public void cssKeepsQuestionCardReadable() throws IOException {
        String css = raw("mobile_shell.css");
        int composerRule = css.indexOf("[data-composer-seat] button {");
        int questionOverride = css.indexOf("[data-composer-seat] [data-question-key] button {");
        assertTrue(composerRule >= 0);
        assertTrue(questionOverride > composerRule);
        String questionCss = css.substring(questionOverride);
        assertTrue(questionCss.contains("max-width: none;"));
        assertTrue(questionCss.contains("overflow: visible;"));
        assertTrue(questionCss.contains("text-overflow: clip;"));
        assertTrue(questionCss.contains("white-space: normal;"));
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
