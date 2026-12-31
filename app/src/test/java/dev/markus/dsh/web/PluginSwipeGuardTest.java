package dev.markus.dsh.web;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Guardas do fechamento de página de plugin por arrasto: o script só libera
 * o gesto quando há sessão anterior e nenhuma camada por cima, o conteúdo
 * horizontal e os campos preservam o toque, e o app usa o comando próprio
 * do gesto em vez do caminho de saída do botão Voltar.
 */
public class PluginSwipeGuardTest {

    private static String raw(String name) throws IOException {
        Path path = Paths.get("src/main/res/raw/" + name);
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/res/raw/" + name);
        }
        assertTrue("arquivo ausente: " + name, Files.exists(path));
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    private static String source(String relative) throws IOException {
        Path path = Paths.get("src/main/" + relative);
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/" + relative);
        }
        assertTrue("arquivo ausente: " + relative, Files.exists(path));
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    private static String region(String text, String start, String end) {
        int from = text.indexOf(start);
        assertTrue("marcador ausente: " + start, from >= 0);
        int to = text.indexOf(end, from + start.length());
        assertTrue("fim ausente: " + end, to > from);
        return text.substring(from, to);
    }

    @Test
    public void scriptReportsWhenSwipeCanStartAndResetsTheNewState() throws IOException {
        String js = raw("panel_state.js");
        assertTrue(js.contains("swipeAvailable: !!swipeAvailable"));
        assertTrue(js.contains("var swipe = pluginPage && previous && !settings"));
        assertTrue(js.contains("!pluginBackTransitionActive && !blockingOverlay()"));
        assertTrue(js.contains("function blockingOverlay()"));
        assertTrue(js.contains("[role=\"dialog\"][aria-modal=\"true\"]"));
        assertTrue(js.contains("[data-menu-popup]"));
        String hide = js.substring(js.indexOf("window.addEventListener('pagehide'"));
        assertTrue(hide.contains("notifyPluginBackState(false, false, false, false)"));
        assertTrue(hide.contains("lastPluginDismissAt = -10000"));
        assertTrue(hide.contains("lastPluginBackKey = '0000'"));
    }

    @Test
    public void scriptDismissOnlyClosesWhenPluginIsTopmostAndSessionExists() throws IOException {
        String js = raw("panel_state.js");
        String dismiss = region(js, "window.__dshDismissPluginPage = function",
                "window.__dshReturnToSession");
        assertTrue(dismiss.contains("pluginBackTransitionActive"));
        assertTrue(dismiss.contains("lastPluginDismissAt"));
        assertTrue(dismiss.contains("PLUGIN_DISMISS_GUARD_MS"));
        assertTrue(dismiss.contains("settingsDialog() !== null"));
        assertTrue(dismiss.contains("!globalPanelElement()"));
        assertTrue(dismiss.contains("blockingOverlay()"));
        assertTrue(dismiss.contains("findSessionRow()"));
        assertTrue(dismiss.contains("closePluginToSession(row)"));
        assertFalse(dismiss.contains("dispatchEscapeKey"));
        assertFalse(dismiss.contains("__dshReturnToSession"));
        assertFalse(dismiss.contains("handleExitBack"));
        assertFalse(dismiss.contains("startViewTransition"));
        assertFalse(dismiss.contains("row.click()"));
    }

    @Test
    public void scriptKeepsHorizontalContentFieldsAndSelectionOutOfTheSwipe() throws IOException {
        String js = raw("panel_state.js");
        assertTrue(js.contains("function pluginContentOwnsDrag(target, pluginRoot)"));
        assertTrue(js.contains("pluginContentOwnsDrag(event.target, pluginRoot)"));
        assertTrue(js.contains("[contenteditable]"));
        assertTrue(js.contains("[role=\"textbox\"]"));
        assertTrue(js.contains("selection.isCollapsed"));
        assertTrue(js.contains("pluginRoot.contains(range.commonAncestorContainer)"));
        assertTrue(js.contains("var pluginRoot = null;"));
        assertTrue(js.contains("pluginRoot = globalPanelElement();"));
        assertTrue(js.contains("reportHorizontal(horizontal);"));
        assertTrue(js.contains("}, { capture: true, passive: true });"));
    }

    @Test
    public void appDismissesThePageThroughItsOwnCommand() throws IOException {
        String pageScripts = source("java/dev/markus/dsh/web/PageScripts.java");
        String dismiss = region(pageScripts,
                "public void dismissPluginPageBySwipe()",
                "public void applyPluginBackCss()");
        assertTrue(dismiss.contains("__dshDismissPluginPage"));
        assertFalse(dismiss.contains("__dshReturnToSession"));
        assertFalse(dismiss.contains("clickPageBack"));

        String main = source("java/dev/markus/dsh/main/MainActivity.java");
        String nativeDismiss = region(main, "private void dismissPluginPageBySwipe()",
                "private void toggleDshPanel(");
        assertTrue(nativeDismiss.contains("!pluginSwipeAvailable"));
        assertTrue(nativeDismiss.contains("!pluginPageOpen"));
        assertTrue(nativeDismiss.contains("!previousSessionAvailable"));
        assertTrue(nativeDismiss.contains("pageScripts.dismissPluginPageBySwipe()"));
        assertFalse(nativeDismiss.contains("returnToSession()"));
        assertFalse(nativeDismiss.contains("handleExitBack()"));
    }

    @Test
    public void bridgeAndGestureCarryThePluginTarget() throws IOException {
        String bridge = source("java/dev/markus/dsh/web/DshNotifyBridge.java");
        assertTrue(bridge.contains("boolean swipeAvailable"));
        assertTrue(bridge.contains("json.optBoolean(\"swipeAvailable\")"));
        String listener = source(
                "java/dev/markus/dsh/main/MainNotifyListener.java");
        assertTrue(listener.contains("swipeAvailable"));
        assertTrue(listener.contains("notifyPluginBackState(settingsOpen, pluginPageOpen,"));

        String layout = source("java/dev/markus/dsh/web/EdgeSwipeLayout.java");
        assertTrue(layout.contains("void onPluginPageSwipe()"));
        assertTrue(layout.contains("setPluginPageDismissible(boolean dismissible)"));
        assertTrue(layout.contains("closingTarget("));
        assertTrue(layout.contains("EdgeSwipeRules.CloseTarget.PLUGIN_PAGE"));
        assertFalse(layout.contains("closingSide("));

        String rules = source("java/dev/markus/dsh/web/EdgeSwipeRules.java");
        assertTrue(rules.contains("enum CloseTarget"));
        assertTrue(rules.contains("PLUGIN_PAGE"));
        assertTrue(rules.contains("static CloseTarget closingTarget("));
    }

    @Test
    public void mainActivityArmsAndClearsThePluginSwipe() throws IOException {
        String main = source("java/dev/markus/dsh/main/MainActivity.java");
        String notify = region(main,
                "void notifyPluginBackState(",
                "public void onPageStarted(");
        assertTrue(notify.contains("nextSwipeAvailable"));
        assertTrue(notify.contains("pluginSwipeAvailable = nextSwipe"));
        assertTrue(notify.contains("edgeSwipe.setPluginPageDismissible(nextSwipe)"));

        String started = region(main, "public void onPageStarted(", "public void onPageFinished(");
        assertTrue(started.contains("pluginSwipeAvailable = false"));
        assertTrue(started.contains("edgeSwipe.setPluginPageDismissible(false)"));
        String clear = region(main, "private void clearPageState()", "public void showAuthError()");
        assertTrue(clear.contains("pluginSwipeAvailable = false"));
        assertTrue(clear.contains("edgeSwipe.setPluginPageDismissible(false)"));
    }
}
