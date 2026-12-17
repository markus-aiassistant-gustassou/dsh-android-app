package dev.markus.dsh.web;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.Test;
import static org.junit.Assert.assertTrue;





public class PanelScrollGuardTest {

    private static String raw(String name) throws IOException {
        Path path = Paths.get("src/main/res/raw/" + name);
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/res/raw/" + name);
        }
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    @Test
    public void panelScriptReportsHorizontalContentOnTouch() throws IOException {
        String js = raw("panel_state.js");
        assertTrue(js.contains("horizontalScroll"));
        assertTrue(js.contains("scrollWidth > node.clientWidth"));
        assertTrue(js.contains("rect.width > window.innerWidth"));
        assertTrue(js.contains("touchstart"));
        assertTrue(js.contains("capture: true"));
        assertTrue(js.contains("touchend"));
        assertTrue(js.contains("touchcancel"));
        assertTrue(js.contains("pagehide"));
        assertTrue(js.contains("horizontalScroll(false)"));
    }

    @Test
    public void panelCssLetsTheWholeWorkspaceListUseTheOuterScroll() throws IOException {
        String css = raw("panel_scroll.css");
        assertTrue(css.contains("[data-slot=\"sidebar.workspaces\"]"));
        assertTrue(css.contains("max-height: none !important"));
        assertTrue(css.contains("height: auto !important"));
        assertTrue(css.contains(":has([role=\"treeitem\"])"));
        assertTrue(css.contains("overflow: visible !important"));
    }

    @Test
    public void panelCssKeepsTheArchivePopupAboveTheMobileDrawer() throws IOException {
        String css = raw("panel_scroll.css");
        assertTrue(css.contains("[data-shell-overlay]:has(.dsham_sidebarCardRoot)"));
        assertTrue(css.contains("z-index: 1300 !important"));
    }
}
