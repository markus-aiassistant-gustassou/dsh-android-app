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
 * Guardas do retorno à sessão anterior a partir de páginas de plugin,
 * Configurações do DSH e painel lateral: seletores estáveis do DSH, ponte
 * com o app e comando de retorno executado na página.
 */
public class PluginBackNavigationGuardTest {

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

    @Test
    public void scriptDetectsPluginSurfacesAndRemembersLastSession() throws IOException {
        String js = raw("panel_state.js");
        assertTrue(js.contains("[data-conversation-session]"));
        assertTrue(js.contains("[data-global-panel]"));
        assertTrue(js.contains("[data-shortcut-modal=\"settings\"]"));
        assertTrue(js.contains("type: 'pluginBackState'"));
        assertTrue(js.contains("pluginPageOpen"));
        assertTrue(js.contains("previousSessionAvailable"));
        assertTrue(js.contains("swipeAvailable"));
        assertTrue(js.contains("reportPluginBackState"));
        assertTrue(js.contains("'data-global-panel'"));
        assertFalse(js.contains("aria-label"));
    }

    @Test
    public void scriptReturnCommandClosesTopLayerAndReturnsToSessionRow() throws IOException {
        String js = raw("panel_state.js");
        assertTrue(js.contains("window.__dshReturnToSession"));
        assertTrue(js.contains("Escape"));
        assertTrue(js.contains("[data-sidebar-right-toggle]"));
        assertTrue(js.contains("data-row-key^=\"session:\""));
        assertTrue(js.contains("aria-selected"));
        assertTrue(js.contains("lastSessionId"));
    }

    @Test
    public void scriptAnimatesPluginExitWithViewTransitionAndFallsBackToClick() throws IOException {
        String js = raw("panel_state.js");
        assertTrue(js.contains("startViewTransition"));
        assertTrue(js.contains("dsh-plugin-back-transition"));
        assertTrue(js.contains("prefers-reduced-motion: reduce"));
        assertTrue(js.contains("pluginBackTransitionActive"));
        assertTrue(js.contains("transition.finished"));
        assertTrue(js.contains("waitForPluginExit"));
        assertTrue(js.contains("row.click()"));
        int hide = js.indexOf("window.addEventListener('pagehide'");
        assertTrue(hide >= 0);
        assertTrue(js.substring(hide).contains("dsh-plugin-back-transition"));
    }

    @Test
    public void scriptResetsPluginBackStateOnPageHideAndReportsOnPageshow() throws IOException {
        String js = raw("panel_state.js");
        int pagehide = js.indexOf("window.addEventListener('pagehide'");
        assertTrue(pagehide >= 0);
        String hide = js.substring(pagehide);
        assertTrue(hide.contains("notifyPluginBackState(false, false, false, false)"));
        int pageshow = js.indexOf("window.addEventListener('pageshow'");
        assertTrue(pageshow >= 0);
        String show = js.substring(pageshow);
        assertTrue(show.contains("reportPluginBackState(true)"));
    }

    @Test
    public void bridgeCarriesPluginBackStateToMainActivity() throws IOException {
        String bridge = source("java/dev/markus/dsh/web/DshNotifyBridge.java");
        assertTrue(bridge.contains("onPluginBackState"));
        assertTrue(bridge.contains("\"pluginBackState\""));

        String listener = source("java/dev/markus/dsh/main/MainNotifyListener.java");
        assertTrue(listener.contains("onPluginBackState"));
        assertTrue(listener.contains("notifyPluginBackState"));
        assertTrue(bridge.contains("swipeAvailable"));
        assertTrue(listener.contains("swipeAvailable"));

        String scripts = source("java/dev/markus/dsh/web/PageScripts.java");
        assertTrue(scripts.contains("returnToSession"));
        assertTrue(scripts.contains("__dshReturnToSession"));

        String main = source("java/dev/markus/dsh/main/MainActivity.java");
        assertTrue(main.contains("RETURN_TO_SESSION"));
        assertTrue(main.contains("notifyPluginBackState"));
        assertTrue(main.contains("settingsOpen"));
        assertTrue(main.contains("pluginPageOpen"));
        assertTrue(main.contains("previousSessionAvailable"));
        assertTrue(main.contains("pluginSwipeAvailable"));
    }

    @Test
    public void scriptDragEndKeepsTopModalGuardsAndDoesNotExit() throws IOException {
        String js = raw("panel_state.js");
        int start = js.indexOf("window.__dshPluginDragEnd = function");
        int end = js.indexOf("window.__dshReturnToSession", start);
        assertTrue(start >= 0 && end > start);
        String dragEnd = js.substring(start, end);
        assertTrue(dragEnd.contains("blockingOverlay()"));
        assertTrue(dragEnd.contains("settingsDialog()"));
        assertTrue(dragEnd.contains("findSessionRow()"));
        assertTrue(dragEnd.contains("row.click()"));
        assertTrue(dragEnd.contains("lastPluginDismissAt"));
        assertTrue(dragEnd.contains("PLUGIN_DISMISS_GUARD_MS"));
        assertTrue(dragEnd.contains("waitForPluginExit()"));
        assertFalse(dragEnd.contains("dispatchEscapeKey"));
        assertFalse(dragEnd.contains("__dshReturnToSession"));
        assertFalse(dragEnd.contains("handleExitBack"));
    }

    @Test
    public void scriptSharesThePluginExitAnimationWithBack() throws IOException {
        String js = raw("panel_state.js");
        assertTrue(js.contains("function closePluginToSession(row)"));
        int close = js.indexOf("function closePluginToSession(row)");
        String closeBody = js.substring(close,
                js.indexOf("function resetPluginDragPanel", close));
        assertTrue(closeBody.contains("animatePluginBack(row)"));
        assertTrue(closeBody.contains("row.click()"));
        assertTrue(js.indexOf("closePluginToSession(row)", close + 1)
                < js.indexOf("window.__dshReturnToSession", close));
        assertTrue(js.substring(js.indexOf("window.__dshReturnToSession"))
                .contains("closePluginToSession(row)"));
    }
}
