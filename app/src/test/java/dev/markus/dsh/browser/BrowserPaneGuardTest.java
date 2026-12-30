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
 * O painel nativo dentro do corpo da aba do DSH nunca recebe a ponte
 * DSHNotify nem credencial do servidor: é um WebView comum, com o bloqueio
 * do app respeitado pela tela principal e certificado inválido sempre
 * recusado. Endereços de servidores configurados, inclusive os dos perfis de
 * acesso, são recusados antes de carregar.
 */
public class BrowserPaneGuardTest {

    private static String read(String relative) throws IOException {
        Path path = Paths.get("src/main/" + relative);
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/" + relative);
        }
        assertTrue("arquivo ausente: " + relative, Files.exists(path));
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    @Test
    public void paneHasNoBridgeAndRefusesCertificatesAndAuth() throws IOException {
        String session = read("java/dev/markus/dsh/browser/BrowserTabSession.java");
        assertFalse(session.contains("DSHNotify"));
        assertFalse(session.contains("addJavascriptInterface"));
        assertFalse(session.contains("addWebMessageListener"));
        assertTrue(session.contains("onReceivedSslError"));
        assertTrue(session.contains("handler.cancel()"));
        assertTrue(session.contains("onReceivedHttpAuthRequest"));
    }

    @Test
    public void paneUsesUrlRulesAndServerList() throws IOException {
        String session = read("java/dev/markus/dsh/browser/BrowserTabSession.java");
        String manager = read("java/dev/markus/dsh/browser/BrowserPaneManager.java");
        String servers = read("java/dev/markus/dsh/browser/BrowserServerList.java");
        assertTrue(session.contains("BrowserUrlRules.parse"));
        assertTrue(manager.contains("BrowserPaneRules.toBox"));
        assertTrue(servers.contains("AccessProfileStore.loadAll"));
        assertTrue(servers.contains("alternativeUrls"));
    }

    @Test
    public void layoutHasToolbarWebViewAndErrorPanel() throws IOException {
        String layout = read("res/layout/view_browser_pane.xml");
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
    public void noSeparateBrowserActivityRemains() throws IOException {
        String manifest = read("AndroidManifest.xml");
        assertFalse(manifest.contains("BrowserActivity"));
    }
}
