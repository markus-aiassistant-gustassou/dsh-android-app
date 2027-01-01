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
    public void scriptDragStartsAndEndsOnlyWithGuards() throws IOException {
        String js = raw("panel_state.js");
        String drag = region(js, "window.__dshPluginDrag = function",
                "window.__dshPluginDragEnd = function");
        assertTrue(drag.contains("pluginDragActive"));
        assertTrue(drag.contains("pluginDragBlocked"));
        assertTrue(drag.contains("pluginBackTransitionActive"));
        assertTrue(drag.contains("PLUGIN_DISMISS_GUARD_MS"));
        assertTrue(drag.contains("settingsDialog() !== null"));
        assertTrue(drag.contains("!globalPanelElement()"));
        assertTrue(drag.contains("blockingOverlay()"));
        assertTrue(drag.contains("translate3d("));
        assertFalse(drag.contains("dispatchEscapeKey"));
        assertFalse(drag.contains("__dshReturnToSession"));
        assertFalse(drag.contains("handleExitBack"));
        assertFalse(drag.contains("startViewTransition"));
        assertFalse(drag.contains("row.click()"));

        String end = region(js, "window.__dshPluginDragEnd = function",
                "window.__dshReturnToSession");
        assertTrue(end.contains("!commit"));
        assertTrue(end.contains("resetPluginDragPanel(panel)"));
        assertTrue(end.contains("pluginBackTransitionActive"));
        assertTrue(end.contains("lastPluginDismissAt"));
        assertTrue(end.contains("PLUGIN_DISMISS_GUARD_MS"));
        assertTrue(end.contains("settingsDialog() !== null"));
        assertTrue(end.contains("blockingOverlay()"));
        assertTrue(end.contains("findSessionRow()"));
        assertTrue(end.contains("row.click()"));
        assertTrue(end.contains("waitForPluginExit()"));
        assertFalse(end.contains("dispatchEscapeKey"));
        assertFalse(end.contains("__dshReturnToSession"));
        assertFalse(end.contains("handleExitBack"));
        assertFalse(end.contains("startViewTransition"));
        assertFalse(js.contains("__dshDismissPluginPage"));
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
        assertTrue(js.contains("pluginDragBlocked = horizontal;"));
        assertTrue(js.contains("pluginDragBlocked = false;"));
        assertTrue(js.contains("}, { capture: true, passive: true });"));
    }

    @Test
    public void appDrivesThePluginDragThroughItsOwnCommands() throws IOException {
        String pageScripts = source("java/dev/markus/dsh/web/PageScripts.java");
        String drag = region(pageScripts,
                "public void dragPluginPage(float progress)",
                "public void applyPluginBackCss()");
        assertTrue(drag.contains("__dshPluginDrag"));
        assertTrue(drag.contains("__dshPluginDragEnd"));
        assertTrue(drag.contains("Float.toString(progress)"));
        assertTrue(drag.contains("commit ? \"true\" : \"false\""));
        assertFalse(drag.contains("__dshDismissPluginPage"));
        assertFalse(drag.contains("__dshReturnToSession"));
        assertFalse(drag.contains("clickPageBack"));

        String main = source("java/dev/markus/dsh/main/MainActivity.java");
        String nativeDrag = region(main, "private boolean canDrivePluginSwipe()",
                "private void toggleDshPanel(");
        assertTrue(nativeDrag.contains("pluginSwipeAvailable"));
        assertTrue(nativeDrag.contains("pluginPageOpen"));
        assertTrue(nativeDrag.contains("previousSessionAvailable"));
        assertTrue(nativeDrag.contains("ModuleId.PLUGIN_SWIPE"));
        assertFalse(nativeDrag.contains("ModuleId.PANEL_SWIPE"));
        assertTrue(nativeDrag.contains("pageScripts.dragPluginPage(progress)"));
        assertTrue(nativeDrag.contains("pageScripts.endPluginPageDrag(allowed)"));
        assertTrue(nativeDrag.contains("resetTouchBlockers()"));
        assertFalse(nativeDrag.contains("returnToSession()"));
        assertFalse(nativeDrag.contains("handleExitBack()"));
        assertTrue(main.contains("onPluginPageDrag(float progress)"));
        assertTrue(main.contains("onPluginPageDragEnd(boolean commit)"));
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
        assertTrue(layout.contains("void onPluginPageDrag(float progress)"));
        assertTrue(layout.contains("void onPluginPageDragEnd(boolean commit)"));
        assertFalse(layout.contains("onPluginPageSwipe"));
        assertTrue(layout.contains("pluginDragging"));
        assertTrue(layout.contains("private void startPluginDrag("));
        assertTrue(layout.contains("private void finishPluginDrag(boolean commit)"));
        assertTrue(layout.contains("private float pluginProgress(float dx)"));
        assertTrue(layout.contains("listener.onPluginPageDrag(pluginProgress(dx));"));
        assertTrue(layout.contains(
                "listener.onPluginPageDragEnd(commit && pluginSwipeEnabled);"));
        assertTrue(layout.contains("setPluginPageDismissible(boolean dismissible)"));
        assertTrue(layout.contains("setPanelSwipeEnabled(boolean enabled)"));
        assertTrue(layout.contains("setPluginSwipeEnabled(boolean enabled)"));
        assertTrue(layout.contains("panelSwipeEnabled, pluginSwipeEnabled"));
        assertFalse(layout.contains("setSwipeEnabled"));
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
        assertTrue(notify.contains("applyGestureExclusion()"));

        String started = region(main, "public void onPageStarted(", "public void onPageFinished(");
        assertTrue(started.contains("pluginSwipeAvailable = false"));
        assertTrue(started.contains("edgeSwipe.setPluginPageDismissible(false)"));
        String clear = region(main, "private void clearPageState()", "public void showAuthError()");
        assertTrue(clear.contains("pluginSwipeAvailable = false"));
        assertTrue(clear.contains("edgeSwipe.setPluginPageDismissible(false)"));
        assertTrue(clear.contains("applyGestureExclusion()"));
    }

    @Test
    public void pluginGestureHasItsOwnSwitchAndKeepsTheRightEdgeForItself()
            throws IOException {
        String main = source("java/dev/markus/dsh/main/MainActivity.java");
        String initial = region(main, "private void applyInitialSettings()",
                "private void configureWebView()");
        assertTrue(initial.contains("setPanelSwipeEnabled"));
        assertTrue(initial.contains("setPluginSwipeEnabled"));
        assertTrue(initial.contains("ModuleId.PANEL_SWIPE"));
        assertTrue(initial.contains("ModuleId.PLUGIN_SWIPE"));

        String policy = region(main, "private void applyTableTouchPolicy()",
                "private void applyFullscreenForState()");
        assertTrue(policy.contains("setPanelSwipeEnabled"));
        assertTrue(policy.contains("setPluginSwipeEnabled"));
        assertTrue(policy.contains("ModuleId.PLUGIN_SWIPE"));

        String exclusion = region(main, "private void applyGestureExclusion()",
                "private void openDshPanel(");
        assertTrue(exclusion.contains("ModuleId.PLUGIN_SWIPE"));
        assertTrue(exclusion.contains("pluginSwipeAvailable"));
        assertTrue(exclusion.contains("else if (pluginSwipe)"));
    }

    @Test
    public void pluginGestureUsesAShorterDistanceThanPanels() throws IOException {
        String layout = source("java/dev/markus/dsh/web/EdgeSwipeLayout.java");
        assertTrue(layout.contains("CLOSE_DISTANCE_DP = 36"));
        assertTrue(layout.contains("PLUGIN_CLOSE_DISTANCE_DP = 16"));
        assertTrue(layout.contains(
                "pluginCloseDistancePx = PLUGIN_CLOSE_DISTANCE_DP * density"));
        assertTrue(layout.contains("closeDistancePx, pluginCloseDistancePx"));
        String rules = source("java/dev/markus/dsh/web/EdgeSwipeRules.java");
        assertTrue(rules.contains("float panelDistance, float pluginDistance"));
        assertTrue(rules.contains("isOutward(Side.LEFT, dx, dy, panelDistance)"));
        assertTrue(rules.contains("isOutward(Side.LEFT, dx, dy, pluginDistance)"));
    }

    @Test
    public void pluginPageOpensTheLeftPanelOnlyAfterClosingFindsNothing()
            throws IOException {
        String layout = source("java/dev/markus/dsh/web/EdgeSwipeLayout.java");
        int horizontal = layout.indexOf("if (closingMode && horizontalContent)");
        int target = layout.indexOf(
                "EdgeSwipeRules.CloseTarget target = EdgeSwipeRules.closingTarget(");
        int opening = layout.indexOf("EdgeSwipeRules.pluginOpeningSide(");
        int dispatch = layout.indexOf("dispatch(opening, true);");
        assertTrue(horizontal >= 0);
        assertTrue(target > horizontal);
        assertTrue(opening > target);
        assertTrue(dispatch > opening);
        assertTrue(layout.contains("EdgeSwipeRules.Side opening ="));
        assertTrue(layout.contains("if (opening != null) {"));
        String rules = source("java/dev/markus/dsh/web/EdgeSwipeRules.java");
        assertTrue(rules.contains("static Side pluginOpeningSide("));
        assertTrue(rules.contains("if (!panelSwipeEnabled || leftOpen || rightOpen)"));
        assertTrue(rules.contains(
                "if (!isInward(Side.LEFT, x - startX, y - startY, distance))"));
    }

    @Test
    public void pluginGestureArmsAsSoonAsThePageOpensAndWaitsByMutation()
            throws IOException {
        String js = raw("panel_state.js");
        assertTrue(js.contains(
                "var pluginStateObserver = new MutationObserver(reportPluginStateNow);"));
        assertTrue(js.contains("function reportPluginStateNow()"));
        int observer = js.indexOf("var pluginStateObserver");
        int observe = js.indexOf("pluginStateObserver.observe", observer);
        int observeEnd = js.indexOf("});", observe);
        assertTrue(observer >= 0 && observe > observer && observeEnd > observe);
        String block = js.substring(observer, observeEnd);
        assertTrue(block.contains("subtree: true"));
        assertTrue(block.contains("attributes: true"));
        assertTrue(block.contains("'aria-modal'"));
        assertTrue(block.contains("'data-menu-popup'"));
        assertTrue(block.contains("'data-global-panel'"));
        assertTrue(block.contains("'hidden'"));
        assertTrue(block.contains("'data-conversation-session'"));
        assertFalse(block.contains("setTimeout"));
        assertTrue(js.contains("new MutationObserver(scheduleRefresh)"));
        assertTrue(js.contains("REFRESH_DELAY_MS = 200"));
        assertTrue(js.contains("function pluginExitReady()"));
        assertTrue(js.contains("new MutationObserver(onExitMutation)"));
        assertFalse(js.contains("setTimeout(check, 16)"));
        assertFalse(js.contains("new MutationObserver(function"));
    }

    @Test
    public void scriptShowsTheCachedConversationBehindThePluginDuringTheDrag()
            throws IOException {
        String js = raw("panel_state.js");
        assertTrue(js.contains("function sanitizeConversationSnapshot(root)"));
        assertTrue(js.contains("function showConversationSnapshot(panel)"));
        assertTrue(js.contains("function hideConversationSnapshot()"));
        assertTrue(js.contains("function clearConversationSnapshot()"));
        assertTrue(js.contains("function rememberConversationScroll()"));
        assertTrue(js.contains("conversationSnapshot = removedNode"));
        assertTrue(js.contains("'data-composer-input'"));
        assertTrue(js.contains("'data-conversation-session'"));
        assertTrue(js.contains("showConversationSnapshot(pluginDragPanel)"));
        assertTrue(js.contains("data-dsh-conversation-cache"));
        assertTrue(js.contains("pluginDragSaved"));
        assertTrue(js.contains("backgroundColor = 'var(--dsw-alias-bg-base)'"));
        assertTrue(js.contains("pluginDragPanel.style.position = 'relative'"));
        assertTrue(js.contains("pluginDragPanel.style.zIndex = '1'"));
        assertTrue(js.contains("conversationCacheObserver"));
        assertTrue(js.contains("onConversationCacheMutation"));
        assertFalse(js.contains("new MutationObserver(function"));
    }
}
