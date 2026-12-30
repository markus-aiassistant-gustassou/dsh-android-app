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
 * A tela do navegador nativo nunca recebe a ponte DSHNotify nem credencial do
 * servidor: é um WebView comum, com o bloqueio do app e certificado inválido
 * sempre recusado. Endereços de servidores configurados, inclusive os dos
 * perfis de acesso, são recusados antes de carregar.
 */
public class BrowserActivityGuardTest {

    private static String read(String relative) throws IOException {
        Path path = Paths.get("src/main/" + relative);
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/" + relative);
        }
        assertTrue("arquivo ausente: " + relative, Files.exists(path));
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    @Test
    public void activityHasNoBridgeAndRefusesCertificates() throws IOException {
        String activity = read(
                "java/dev/markus/dsh/browser/BrowserActivity.java");
        assertFalse(activity.contains("DSHNotify"));
        assertFalse(activity.contains("addJavascriptInterface"));
        assertFalse(activity.contains("addWebMessageListener"));
        assertTrue(activity.contains("onReceivedSslError"));
        assertTrue(activity.contains("handler.cancel()"));
        assertTrue(activity.contains("onReceivedHttpAuthRequest"));
    }

    @Test
    public void activityUsesAppLockAndUrlRules() throws IOException {
        String activity = read(
                "java/dev/markus/dsh/browser/BrowserActivity.java");
        assertTrue(activity.contains("AppLockGuard"));
        assertTrue(activity.contains("blocksOnCreate()"));
        assertTrue(activity.contains("blocksWithCover()"));
        assertTrue(activity.contains("BrowserUrlRules.parse"));
        assertTrue(activity.contains("AccessProfileStore.loadAll"));
        assertTrue(activity.contains("alternativeUrls"));
    }

    @Test
    public void layoutHasToolbarWebViewAndErrorPanel() throws IOException {
        String layout = read("res/layout/activity_browser.xml");
        assertTrue(layout.contains("@+id/browserWeb"));
        assertTrue(layout.contains("@+id/browserAddress"));
        assertTrue(layout.contains("@+id/browserBack"));
        assertTrue(layout.contains("@+id/browserForward"));
        assertTrue(layout.contains("@+id/browserReload"));
        assertTrue(layout.contains("@+id/browserExternal"));
        assertTrue(layout.contains("@+id/browserProgress"));
        assertTrue(layout.contains("@+id/browserErrorPanel"));
        assertTrue(layout.contains("@+id/browserRetry"));
    }

    @Test
    public void manifestRegistersSingleTopPrivateActivity() throws IOException {
        String manifest = read("AndroidManifest.xml");
        int at = manifest.indexOf(".browser.BrowserActivity");
        assertTrue("BrowserActivity ausente no manifesto", at >= 0);
        String tag = manifest.substring(at, manifest.indexOf(">", at));
        assertTrue(tag.contains("android:exported=\"false\""));
        assertTrue(tag.contains("android:launchMode=\"singleTop\""));
    }
}
