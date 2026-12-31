package dev.markus.dsh.browser;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * O painel Navegador do DSH continua sendo só o ponto de partida: o script
 * observa o botão Navegador do guia, o iframe do painel e a aba ativa, e
 * avisa o lado nativo pela ponte para o painel nativo cobrir o corpo da aba.
 * A abertura volta a conferir módulo, servidor configurado e endereço do
 * lado de cá, e não existe mais uma tela separada.
 */
public class BrowserDelegateGuardTest {

    private static String read(String relative) throws IOException {
        Path path = Paths.get("src/main/" + relative);
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/" + relative);
        }
        assertTrue("arquivo ausente: " + relative, Files.exists(path));
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    @Test
    public void delegateScriptWatchesGuideIframeAndActiveTab() throws IOException {
        String script = read("res/raw/browser_delegate.js");
        assertTrue(script.contains("data-sidebar-right-guide-entry"));
        assertTrue(script.contains(
                "iframe[data-sidebar-browser-frame=\"iframe\"]"));
        assertTrue(script.contains("browserPane"));
        assertTrue(script.contains("attach"));
        assertTrue(script.contains("navigate"));
        assertTrue(script.contains("dispose"));
        assertTrue(script.contains("__dshInAppBrowserEnabled"));
        assertTrue(script.contains("MutationObserver"));
        assertTrue(script.contains("about:blank"));
        assertFalse(script.contains("openBrowser"));
    }

    @Test
    public void pageScriptsInjectsDelegateWithModuleFlag() throws IOException {
        String scripts = read("java/dev/markus/dsh/web/PageScripts.java");
        assertTrue(scripts.contains("applyBrowserDelegate"));
        assertTrue(scripts.contains("R.raw.browser_delegate"));
        String features = read("java/dev/markus/dsh/web/PageFeatures.java");
        assertTrue(features.contains("applyBrowserDelegate"));
    }

    @Test
    public void bridgeCarriesBrowserPaneEvent() throws IOException {
        String bridge = read("java/dev/markus/dsh/web/DshNotifyBridge.java");
        assertTrue(bridge.contains("onBrowserPane"));
        assertTrue(bridge.contains("\"browserPane\""));
        assertFalse(bridge.contains("onOpenBrowser"));
        String listener = read("java/dev/markus/dsh/main/MainNotifyListener.java");
        assertTrue(listener.contains("onBrowserPane"));
        assertTrue(listener.contains("bridgeBrowserPane"));
    }

    @Test
    public void mainActivityValidatesBeforeDrivingPane() throws IOException {
        String main = read("java/dev/markus/dsh/main/MainActivity.java");
        assertTrue(main.contains("bridgeBrowserPane"));
        assertTrue(main.contains("ModuleId.IN_APP_BROWSER"));
        assertTrue(main.contains("BrowserPaneManager"));
        assertFalse(main.contains("BrowserActivity"));
        assertFalse(main.contains("browser_opened_in_app"));
    }

    @Test
    public void moduleIsDeclaredOnByDefaultAndInSettingsCatalog()
            throws IOException {
        String module = read("java/dev/markus/dsh/config/ModuleId.java");
        assertTrue(module.contains(
                "IN_APP_BROWSER(\"inAppBrowser\", true, null)"));
        String catalog = read("java/dev/markus/dsh/config/SettingsCatalog.java");
        assertTrue(catalog.contains("ModuleId.IN_APP_BROWSER"));
        assertTrue(catalog.contains("group_integrations_browser"));
    }

    @Test
    public void delegatePreservesPagesAndAvoidsCoveringDshOverlays()
            throws IOException {
        String script = read("res/raw/browser_delegate.js");
        assertTrue(script.contains("elementFromPoint"));
        assertTrue(script.contains("restoreFrames()"));
        assertTrue(script.contains("tabChipOpen(entry)"));
        assertTrue(script.contains("data-dockkit-tab="));
        assertTrue(script.contains("known ? null : src"));
        assertTrue(script.contains("if (!delivered)"));
        assertTrue(script.contains("entry.frameEl = frameEl;"));
        assertTrue(script.contains("handled: false"));
        assertTrue(script.contains("prior.handled"));
        assertTrue(script.contains("entry.handled = true;"));
        assertTrue(script.contains("if (!entry.handled)"));
        assertTrue(script.contains("handleFrame(frameEl)"));
        int disabled = script.indexOf("if (!enabled())");
        assertTrue(script.substring(disabled).contains("entries.size > 0"));
        assertTrue(script.substring(disabled).contains("restoreFrames()"));
    }

    @Test
    public void delegateDoesNotScanTheWholePageOnEveryFrame()
            throws IOException {
        String script = read("res/raw/browser_delegate.js");
        assertFalse(script.contains("function loop()"));
        assertFalse(script.contains("requestAnimationFrame(loop)"));
        assertTrue(script.contains("function trackFrame()"));
        assertTrue(script.contains("startFrameTracking()"));
        assertTrue(script.contains("stopFrameTracking()"));
        assertTrue(script.contains("scheduleIdleSync()"));
        assertTrue(script.contains("scheduleMissingCleanup()"));
        assertTrue(script.contains("stopMissingCleanup()"));
        assertTrue(script.contains("pendingMissing"));
        assertTrue(script.contains("IDLE_SYNC_MS"));
        assertTrue(script.contains("cancelScheduledScan()"));
        assertTrue(script.contains("window.addEventListener('scroll'"));
        assertTrue(script.contains("window.addEventListener('resize'"));
        assertTrue(script.contains("window.addEventListener('pageshow'"));
        assertTrue("o quadro anexado acompanha a geometria",
                script.contains("entry.tabEl.getBoundingClientRect()"));
        assertTrue("a sincronização por mutação precisa atualizar o painel",
                script.contains("scan();\n      update();"));
    }
}
