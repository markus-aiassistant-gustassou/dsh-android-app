package dev.markus.dsh.web;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class PluginBackTransitionCssTest {

    private static String raw(String name) throws IOException {
        Path path = Paths.get("src/main/res/raw/" + name);
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/res/raw/" + name);
        }
        assertTrue("arquivo ausente: " + name, Files.exists(path));
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    private static String javaSource(String name) throws IOException {
        Path path = Paths.get("src/main/java/dev/markus/dsh/web/" + name);
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/java/dev/markus/dsh/web/" + name);
        }
        assertTrue("arquivo ausente: " + name, Files.exists(path));
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    @Test
    public void cssSlidesPluginPanelLeftFasterWithDshColorTokens() throws IOException {
        String css = raw("plugin_back.css");
        assertTrue(css.contains("[data-global-panel]"));
        assertTrue(css.contains("view-transition-name: dsh-plugin-panel;"));
        assertTrue(css.contains("::view-transition-old(dsh-plugin-panel)"));
        assertTrue(css.contains("translateX(-100%)"));
        assertTrue(css.contains("180ms"));
        assertTrue(css.contains("cubic-bezier(0.2, 0, 0, 1)"));
        assertFalse(css.contains("var(--ds-transition-duration-slow"));
        assertFalse(css.contains("var(--ds-ease-in-out"));
        assertTrue(css.contains("--dsw-alias-bg-base"));
    }

    @Test
    public void cssPaintsPanelBackgroundInsideBodyScope() throws IOException {
        String css = raw("plugin_back.css");
        int panelRule = css.indexOf("html.dsh-plugin-back-transition [data-global-panel] {");
        assertTrue(panelRule >= 0);
        int panelEnd = css.indexOf("}", panelRule);
        String panelBlock = css.substring(panelRule, panelEnd);
        assertTrue(panelBlock.contains("background-color: var(--dsw-alias-bg-base);"));

        int oldRule = css.indexOf("::view-transition-old(dsh-plugin-panel) {");
        assertTrue(oldRule >= 0);
        int oldEnd = css.indexOf("}", oldRule);
        String oldBlock = css.substring(oldRule, oldEnd);
        assertFalse(oldBlock.contains("background"));
    }

    @Test
    public void cssKeepsRootStillAndRespectsReducedMotion() throws IOException {
        String css = raw("plugin_back.css");
        assertTrue(css.contains("::view-transition-old(root)"));
        assertTrue(css.contains("::view-transition-new(root)"));
        assertTrue(css.contains("animation: none;"));
        assertTrue(css.contains("@media (prefers-reduced-motion: reduce)"));
    }

    @Test
    public void cssIsInjectedAfterPanelStateWithoutCondition() throws IOException {
        String scripts = javaSource("PageScripts.java");
        assertTrue(scripts.contains("applyPluginBackCss()"));
        assertTrue(scripts.contains("R.raw.plugin_back"));
        assertTrue(scripts.contains("dsh-plugin-back-style"));

        String features = javaSource("PageFeatures.java");
        int load = features.indexOf("applyAfterLoad");
        int panelState = features.indexOf("scripts.applyPanelState()", load);
        int pluginBack = features.indexOf("scripts.applyPluginBackCss()", load);
        assertTrue(panelState >= 0 && pluginBack > panelState);
    }
}
