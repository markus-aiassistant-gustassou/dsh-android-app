package dev.markus.dsh.web;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class BackNavigationScriptTest {

    private static String raw(String name) throws IOException {
        Path path = Paths.get("src/main/res/raw/" + name);
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/res/raw/" + name);
        }
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    @Test
    public void pageBackFindsTheParentBreadcrumbWithoutTranslatedLabels() throws IOException {
        String js = raw("panel_state.js");
        assertTrue(js.contains("header[data-window-drag]"));
        assertTrue(js.contains("[data-conversation-header-corner]"));
        assertTrue(js.contains("aria-haspopup"));
        assertTrue(js.contains("querySelectorAll('nav button')"));
        assertTrue(js.contains("[data-plugin-panel]"));
        assertTrue(js.contains("firstElementChild"));
        assertTrue(js.contains("button.click()"));
        assertTrue(js.contains("window.__dshBack"));
        assertTrue(js.contains("pageBackAvailable"));
        assertTrue(js.contains("pagehide"));
        assertFalse(js.contains("aria-label"));
        assertFalse(js.contains("Hierarquia"));
    }

    @Test
    public void sidebarSubagentChatIsReportedToTheBridge() throws IOException {
        String js = raw("panel_state.js");
        assertTrue(js.contains("[data-sidebar-right-session][data-sidebar-right-open]"));
        assertTrue(js.contains("[data-sidebar-chat]"));
        assertTrue(js.contains("sidebarChatOpen"));
        assertTrue(js.contains("type: 'sidebarChatOpen'"));
        assertTrue(js.contains("window.DSHNotify.postMessage"));
        assertTrue(js.contains("reportSidebarChat"));
        assertFalse(js.contains("aria-label"));
    }
}
