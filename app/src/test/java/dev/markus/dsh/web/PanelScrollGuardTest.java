package dev.markus.dsh.web;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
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
        assertTrue(js.contains("horizontalScroll"));
        assertTrue(js.contains("lastHorizontal"));
        assertTrue(js.contains("isLeftOpen"));
        assertTrue(js.contains("isRightOpen"));
        assertTrue(js.contains("if (!isLeftOpen && !isRightOpen)"));
        assertTrue(js.contains("reportHorizontal(false, true)"));
    }

    @Test
    public void panelScriptCoalescesMutationsAndCancelsOnPageHide() throws IOException {
        String js = raw("panel_state.js");
        assertTrue(js.contains("REFRESH_DELAY_MS = 200"));
        assertTrue(js.contains("function scheduleRefresh"));
        assertTrue(js.contains("new MutationObserver(scheduleRefresh)"));
        assertFalse(js.contains("new MutationObserver(function"));
        assertTrue(js.contains("requestAnimationFrame"));
        assertTrue(js.contains("cancelAnimationFrame"));
        assertTrue(js.contains("rightPanelState"));
        assertTrue(js.contains("report(false, rightState)"));
        assertTrue(js.contains("reportSidebarChat(false, rightState)"));
        String selector = "[data-sidebar-right-session][data-sidebar-right-open]";
        int first = js.indexOf(selector);
        assertTrue(first >= 0);
        assertEquals(first, js.lastIndexOf(selector));
        int observerStart = js.indexOf("var observer = new MutationObserver");
        int observeCall = js.indexOf("observer.observe", observerStart);
        assertTrue(observerStart >= 0 && observeCall > observerStart);
        String observer = js.substring(observerStart, observeCall);
        assertFalse(observer.contains("report(false)"));
        assertFalse(observer.contains("reportBack(false)"));
        assertFalse(observer.contains("reportSidebarChat(false)"));
        int pagehide = js.indexOf("window.addEventListener('pagehide'");
        assertTrue(pagehide >= 0);
        String exit = js.substring(pagehide);
        assertTrue(exit.contains("clearTimeout(refreshTimer)"));
        assertTrue(exit.contains("cancelAnimationFrame(refreshFrame)"));
        assertTrue(exit.contains("type: 'panelState'"));
        assertTrue(exit.contains("leftOpen: false, rightOpen: false"));
        assertTrue(exit.contains("notifyBack(false)"));
        assertTrue(exit.contains("notifySidebarChat(false)"));
        assertTrue(exit.contains("reportHorizontal(false, true)"));
    }

    private static String java(String relative) throws IOException {
        Path path = Paths.get("src/main/java/" + relative);
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/java/" + relative);
        }
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    @Test
    public void panelScriptReportsPlanHandleDragOnlyNearSelectionEdge() throws IOException {
        String js = raw("panel_state.js");
        assertTrue(js.contains("planHandleDrag"));
        assertTrue(js.contains("function reportPlanHandle"));
        assertTrue(js.contains("getSelection"));
        assertTrue(js.contains("isCollapsed"));
        assertTrue(js.contains("getRangeAt(0)"));
        assertTrue(js.contains("lastPlanHandle"));
        int pagehide = js.indexOf("window.addEventListener('pagehide'");
        assertTrue(pagehide >= 0);
        assertTrue(js.substring(pagehide).contains("reportPlanHandle(false, true)"));
    }

    @Test
    public void javaBridgeWiresPlanHandleDragWithoutBlanketPlanBlock() throws IOException {
        String bridge = java("dev/markus/dsh/web/DshNotifyBridge.java");
        assertTrue(bridge.contains("onPlanHandleDrag"));
        assertTrue(bridge.contains("\"planHandleDrag\""));
        String main = java("dev/markus/dsh/main/MainActivity.java");
        assertFalse(main.contains("setPlanFullscreen"));
        assertTrue(main.contains("setPlanHandleDrag"));
        String layout = java("dev/markus/dsh/web/EdgeSwipeLayout.java");
        assertTrue(layout.contains("setPlanHandleDrag"));
        assertFalse(layout.contains("setPlanFullscreen"));
    }

    @Test
    public void panelScriptExemptsDiffViewFromHorizontalContent() throws IOException {
        String js = raw("panel_state.js");
        int fn = js.indexOf("function hasHorizontalContent");
        int exempt = js.indexOf("[data-review-view]");
        int walk = js.indexOf("while (node && node !== document.documentElement)", fn);
        assertTrue(fn >= 0);
        assertTrue(exempt > fn);
        assertTrue(walk > exempt);
        assertTrue(js.contains("isWideElement(node)"));
        assertTrue(js.contains("scrollWidth > node.clientWidth"));
    }

    @Test
    public void wideElementChecksWidthBeforeComputingStyle() throws IOException {
        String js = raw("panel_state.js");
        int fn = js.indexOf("function isWideElement(node)");
        assertTrue(fn >= 0);
        String body = js.substring(fn, js.indexOf("function hasHorizontalContent", fn));
        int width = body.indexOf("node.scrollWidth > node.clientWidth + 2");
        int style = body.indexOf("window.getComputedStyle(node)");
        assertTrue("largura antes do estilo: " + body, width >= 0 && style > width);
    }

    @Test
    public void panelScriptClosesWorkspacePickerWhenComposerBecomesEditable() throws IOException {
        String js = raw("panel_state.js");
        assertTrue(js.contains("function composerIsWorkspaceTrigger"));
        assertTrue(js.contains("function syncWorkspacePickerAfterResolve"));
        assertTrue(js.contains("lastComposerTrigger"));
        assertTrue(js.contains("REOPEN_GUARD_MS = 600"));
        assertTrue(js.contains("lastPickerOutsideCloseAt"));
        assertTrue(js.contains("new PointerEvent('pointerdown'"));
        assertTrue(js.contains("[data-composer-input]"));
        assertTrue(js.contains("aria-haspopup"));
        int refresh = js.indexOf("function refreshPanels()");
        assertTrue(refresh >= 0);
        String refreshBody = js.substring(refresh, js.indexOf("function scheduleRefresh", refresh));
        assertTrue(refreshBody.contains("syncWorkspacePickerAfterResolve()"));
        int pagehide = js.indexOf("window.addEventListener('pagehide'");
        assertTrue(pagehide >= 0);
        String exit = js.substring(pagehide);
        assertTrue(exit.contains("lastComposerTrigger = null"));
        assertTrue(exit.contains("lastPickerOutsideCloseAt = -10000"));
        assertFalse(js.contains("addEventListener('keydown'"));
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
