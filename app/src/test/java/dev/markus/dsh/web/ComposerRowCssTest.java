package dev.markus.dsh.web;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ComposerRowCssTest {

    private static String raw(String name) throws IOException {
        Path path = Paths.get("src/main/res/raw/" + name);
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/res/raw/" + name);
        }
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    private static String javaSource(String name) throws IOException {
        Path path = Paths.get("src/main/java/dev/markus/dsh/web/" + name);
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/java/dev/markus/dsh/web/" + name);
        }
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    @Test
    public void rowStaysOnOneLineWithCompactGaps() throws IOException {
        String css = raw("composer_row.css");
        assertTrue(css.contains("[data-composer-card] > :last-child {"));
        assertTrue(css.contains("flex-wrap: nowrap;"));
        assertTrue(css.contains("flex-shrink: 0;"));
        assertTrue(css.contains("gap: 6px;"));
        assertTrue(css.contains("padding-inline: 4px;"));
    }

    @Test
    public void planChipCollapsesToIconAt460() throws IOException {
        String css = raw("composer_row.css");
        int start = css.indexOf("@container (max-width: 460px)");
        assertTrue(start >= 0);
        String rule = css.substring(start);
        assertTrue(rule.contains("[data-slot=\"conversation.input.plan\"] button"));
        assertTrue(rule.contains("font-size: 0;"));
        String chipRule = rule.substring(rule.indexOf("[data-slot=\"conversation.input.plan\"] button"));
        assertFalse(chipRule.contains("display:"));
    }

    @Test
    public void narrowRowKeepsCompactGapsWithoutButtonFloor() throws IOException {
        // O piso de tamanho dos botões mora no touch.css: com o modo toque
        // desligado, esse arquivo sai da página e os botões voltam ao
        // tamanho do DSH. Aqui ficam só os gaps, que valem sempre.
        String css = raw("composer_row.css");
        int start = css.indexOf("@container (max-width: 360px)");
        assertTrue(start >= 0);
        String rule = css.substring(start);
        assertTrue(rule.contains("gap: 4px;"));
        assertFalse(css.contains("min-width: 36px;"));
        assertFalse(css.contains("min-height: 36px;"));
        assertFalse(css.contains("data-trigger-menu"));
        assertFalse(css.contains("data-question-key"));
    }

    @Test
    public void cssIsInjectedAfterTouchWithoutCondition() throws IOException {
        String scripts = javaSource("PageScripts.java");
        assertTrue(scripts.contains("applyComposerRowCss()"));
        assertTrue(scripts.contains("R.raw.composer_row"));
        assertTrue(scripts.contains("dsh-composer-row-style"));
        String features = javaSource("PageFeatures.java");
        int load = features.indexOf("applyAfterLoad");
        int touch = features.indexOf("scripts.applyTouchCss(state.touchMode)", load);
        int row = features.indexOf("scripts.applyComposerRowCss()", load);
        assertTrue(touch >= 0 && row > touch);
    }
}
