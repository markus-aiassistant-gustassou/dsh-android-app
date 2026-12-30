package dev.markus.dsh.browser;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.Test;

import static org.junit.Assert.assertTrue;

/**
 * O painel Navegador do DSH continua sendo só o ponto de partida: o script
 * injetado observa o iframe do painel, avisa a ponte uma vez por quadro e
 * esvazia o endereço para a página de erro do Chromium não ficar na tela. A
 * abertura na tela nativa volta a conferir módulo, servidor configurado e
 * endereço do lado de cá.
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
    public void delegateScriptWatchesSidebarIframeOncePerFrame() throws IOException {
        String script = read("res/raw/browser_delegate.js");
        assertTrue(script.contains(
                "iframe[data-sidebar-browser-frame=\"iframe\"]"));
        assertTrue(script.contains("openBrowser"));
        assertTrue(script.contains("__dshInAppBrowserEnabled"));
        assertTrue(script.contains("MutationObserver"));
        assertTrue(script.contains("about:blank"));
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
    public void bridgeCarriesOpenBrowserEvent() throws IOException {
        String bridge = read("java/dev/markus/dsh/web/DshNotifyBridge.java");
        assertTrue(bridge.contains("onOpenBrowser"));
        assertTrue(bridge.contains("\"openBrowser\""));
        String listener = read("java/dev/markus/dsh/main/MainNotifyListener.java");
        assertTrue(listener.contains("onOpenBrowser"));
        assertTrue(listener.contains("bridgeOpenBrowser"));
    }

    @Test
    public void mainActivityValidatesBeforeOpeningNativeBrowser()
            throws IOException {
        String main = read("java/dev/markus/dsh/main/MainActivity.java");
        assertTrue(main.contains("bridgeOpenBrowser"));
        assertTrue(main.contains("ModuleId.IN_APP_BROWSER"));
        assertTrue(main.contains("BrowserUrlRules.parse"));
        assertTrue(main.contains("BrowserActivity.intent"));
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
}
