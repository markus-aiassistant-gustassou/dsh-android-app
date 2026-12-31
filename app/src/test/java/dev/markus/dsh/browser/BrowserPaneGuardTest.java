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

    @Test
    public void paneBlocksServerRequestsAndThirdPartyCookies() throws IOException {
        String session = read("java/dev/markus/dsh/browser/BrowserTabSession.java");
        assertTrue(session.contains("volatile List<String> serverUrls"));
        assertTrue(session.contains(
                "setAcceptThirdPartyCookies(web, false)"));
        assertTrue(session.contains(
                "public WebResourceResponse shouldInterceptRequest("));
        assertTrue(session.contains("isConfiguredServerRequest("));
        String popup = region(session, "public boolean onCreateWindow(",
                "private final class BrowserWebClient");
        assertTrue(popup.contains("setJavaScriptEnabled(false)"));
        assertTrue(popup.contains("shouldInterceptRequest("));
        assertTrue(popup.contains("capture(request.getUrl().toString())"));
    }

    @Test
    public void managerKeepsTabPageAndSuspendsForTableFullscreen()
            throws IOException {
        String manager = read("java/dev/markus/dsh/browser/BrowserPaneManager.java");
        String attach = region(manager, "private void attach(",
                "private void navigate(");
        assertTrue(attach.contains("if (existing == null)"));
        assertTrue(attach.contains("lastUrls.get(key)"));
        assertTrue(manager.contains("lastUrls.put(evictKey"));
        assertTrue(manager.contains("public void setSuspended("));
        assertTrue(manager.contains("public boolean canGoBack()"));
        String main = read("java/dev/markus/dsh/main/MainActivity.java");
        String enter = region(main, "private void enterTableFullscreen()",
                "private void leaveTableFullscreen(");
        assertTrue(enter.contains("browserPanes.setSuspended(true)"));
        String leave = region(main, "private void leaveTableFullscreen(",
                "private void restoreRequestedOrientation()");
        assertTrue(leave.contains("browserPanes.setSuspended(false)"));
        String back = region(main, "private void handleBack()",
                "private void handleExitBack()");
        assertFalse(back.contains("browserPanes.onBackPressed()"));
        assertTrue(back.contains("browserPanes.canGoBack()"));
        assertTrue(back.contains("case BROWSER_BACK:"));
    }

    @Test
    public void paneBlocksWebSocketAtDocumentStartAndFailsClosed() throws IOException {
        String session = read("java/dev/markus/dsh/browser/BrowserTabSession.java");
        assertTrue(session.contains("BrowserWebSocketRules.documentStartScript(serverUrls)"));
        assertTrue(session.contains("WebViewCompat.addDocumentStartJavaScript("));
        assertTrue(session.contains("WebViewFeature.DOCUMENT_START_SCRIPT"));
        assertTrue(session.contains("webSocketHandler.remove()"));
        assertTrue(session.contains("webSocketRuleReady"));
        assertTrue(session.contains("ensureWebSocketRuleForLoad()"));
        assertTrue(session.contains("R.string.browser_error_webview_update"));
        String update = region(session, "void updateServers(",
                "String loadParsed(");
        assertTrue("troca de servidores atualiza o script",
                update.contains("updateWebSocketRule()"));
        assertTrue("troca de servidores decide o que fazer com a página aberta",
                update.contains("BrowserWebSocketRules.pageActionAfterServerChange("));
        String clear = region(session, "private void clearBlockedPage(",
                "private void updateWebSocketRule(");
        assertTrue("página bloqueada precisa sair do documento antigo",
                clear.contains("loadUrl(\"about:blank\")"));
        assertTrue(clear.contains("showError("));
        String destroy = region(session, "void destroy()",
                "private void configureWebView()");
        assertTrue(destroy.contains("webSocketHandler.remove()"));
        String load = region(session, "String loadParsed(",
                "String currentUrl(");
        assertTrue(load.contains("ensureWebSocketRuleForLoad()"));
        String navigation = region(session, "void goBack()",
                "void pauseWeb()");
        assertTrue("voltar e avançar também verificam a regra",
                navigation.contains("ensureWebSocketRuleForLoad()"));
        assertTrue("recarregar passa pela mesma verificação",
                session.contains("private boolean reloadWithGuard()"));
        assertTrue(session.contains("reloadWithGuard();"));
        String submit = region(session, "private void submitAddress()",
                "private int errorRes(");
        assertTrue(submit.contains("ensureWebSocketRuleForLoad()"));
        for (String locale : new String[]{
                "values", "values-pt-rBR", "values-es", "values-zh-rCN"}) {
            String strings = read("res/" + locale + "/strings.xml");
            assertTrue(locale + " sem browser_error_webview_update",
                    strings.contains("name=\"browser_error_webview_update\""));
        }
    }

    private static String region(String source, String start, String end) {
        int from = source.indexOf(start);
        int to = source.indexOf(end, from + start.length());
        assertTrue("trecho ausente: " + start, from >= 0);
        assertTrue("fim ausente: " + end, to > from);
        return source.substring(from, to);
    }
}
