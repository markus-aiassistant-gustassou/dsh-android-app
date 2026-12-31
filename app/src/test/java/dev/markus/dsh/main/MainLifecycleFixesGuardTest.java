package dev.markus.dsh.main;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Guardas das correções de ciclo de vida da tela principal: ação web em voo
 * não roda duas vezes, WebView morto é destruído, o voltar preserva a
 * confirmação de saída quando o retorno à sessão falha, o estado dos painéis
 * é zerado no erro e a troca de servidor limpa os dados do WebView.
 */
public class MainLifecycleFixesGuardTest {

    private static String read(String relative) throws IOException {
        Path path = Paths.get("src/main/" + relative);
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/" + relative);
        }
        assertTrue("arquivo ausente: " + relative, Files.exists(path));
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    private static String region(String source, String start, String end) {
        int from = source.indexOf(start);
        assertTrue("marcador ausente: " + start, from >= 0);
        int to = source.indexOf(end, from + start.length());
        assertTrue("fim ausente: " + end, to > from);
        return source.substring(from, to);
    }

    @Test
    public void retrierTreatsInFlightCallAsBusy() throws IOException {
        String retrier = read("java/dev/markus/dsh/main/WebActionRetrier.java");
        assertTrue(retrier.contains("private boolean running;"));
        assertTrue("chamada em voo conta como ocupada",
                retrier.contains("return scheduled || running;"));
        int cleared = retrier.indexOf("running = false;");
        int ok = retrier.indexOf("callback.onOk();", cleared);
        assertTrue("running é limpo antes do callback de sucesso",
                cleared >= 0 && ok > cleared);
        String coordinator = read("java/dev/markus/dsh/main/ExternalIntentsCoordinator.java");
        String approval = region(coordinator, "void applyApprovalAction(",
                "private void pauseWebIfStillBackground(");
        assertTrue("aprovação em voo não é disparada de novo",
                approval.contains("approvalRetrier.isScheduled()"));
    }

    @Test
    public void rendererGoneDestroysWebView() throws IOException {
        String main = read("java/dev/markus/dsh/main/MainActivity.java");
        String gone = region(main, "public void onRendererGone()",
                "public void onProgress(");
        assertTrue(gone.contains("destroyWebView();"));
        String destroy = region(main, "private void destroyWebView()",
                "public void onRendererGone(");
        assertTrue(destroy.contains("removeView(web)"));
        assertTrue(destroy.contains("web.destroy();"));
        assertTrue(destroy.contains("web = null;"));
        assertTrue(destroy.contains("pageScripts = null;"));
    }

    @Test
    public void rendererGoneRecreatesInsteadOfShowingAppAgain() throws IOException {
        String main = read("java/dev/markus/dsh/main/MainActivity.java");
        String helper = region(main, "private boolean recreateAfterResultIfRendererGone()",
                "private void captureSetupAction(");
        assertTrue(helper.contains("if (!rendererGone)"));
        assertTrue(helper.contains("DshApp.recreate(this)"));
        String results = region(main, "protected void onActivityResult(",
                "protected void onNewIntent(");
        int first = results.indexOf("recreateAfterResultIfRendererGone()");
        int second = results.indexOf("recreateAfterResultIfRendererGone()", first + 1);
        int third = results.indexOf("recreateAfterResultIfRendererGone()", second + 1);
        int fourth = results.indexOf("recreateAfterResultIfRendererGone()", third + 1);
        assertTrue("os quatro retornos precisam recriar com renderer morto",
                first >= 0 && second > first && third > second && fourth > third);
        String lock = results.substring(0, results.indexOf("if (requestCode == REQ_SETUP)"));
        assertTrue("retorno do bloqueio também recria",
                lock.contains("recreateAfterResultIfRendererGone()"));
        assertTrue("ação pendente é guardada antes de recriar",
                results.indexOf("pendingSetupAction = action;")
                        < results.indexOf("recreateAfterResultIfRendererGone()",
                                results.indexOf("pendingSetupAction = action;")));
    }

    @Test
    public void backFallbackPreservesExitConfirmation() throws IOException {
        String main = read("java/dev/markus/dsh/main/MainActivity.java");
        String back = region(main, "private void handleBack()",
                "private void handleExitBack()");
        assertTrue("RETURN_TO_SESSION não zera a confirmação antes da tentativa",
                back.contains("action != BackNavigationRules.Action.RETURN_TO_SESSION"));
    }

    @Test
    public void clearPageStateResetsPanelState() throws IOException {
        String main = read("java/dev/markus/dsh/main/MainActivity.java");
        String clear = region(main, "private void clearPageState()",
                "public void showAuthError()");
        assertTrue(clear.contains("leftPanelOpen = false;"));
        assertTrue(clear.contains("rightPanelOpen = false;"));
        assertTrue(clear.contains("setPanelStates(false, false)"));
        assertTrue(clear.contains("setOpenPanels(false, false)"));
        assertTrue(clear.contains("pluginSwipeAvailable = false;"));
        assertTrue(clear.contains("setPluginPageDismissible(false)"));
    }

    @Test
    public void approvalFailsWhileErrorPanelIsVisible() throws IOException {
        String coordinator = read("java/dev/markus/dsh/main/ExternalIntentsCoordinator.java");
        String approval = region(coordinator, "void applyApprovalAction(",
                "private void pauseWebIfStillBackground(");
        int busyCheck = approval.indexOf("if (approvalRetrier.isScheduled())");
        int errorCheck = approval.indexOf("host.isErrorVisible()");
        int pending = approval.indexOf("pendingApprovalId = id;", errorCheck);
        assertTrue("decisão nova durante repetição precisa ficar guardada",
                busyCheck >= 0 && approval.substring(busyCheck, errorCheck)
                        .contains("pendingApprovalId = id;"));
        assertTrue("painel de erro é conferido antes de guardar a pendência",
                errorCheck >= 0 && pending > errorCheck);
        assertTrue(approval.contains("NotificationCenter.actionFailed(activity);"));
        assertTrue(approval.contains("hasPendingReplacement()"));
        assertTrue(approval.contains("applyPendingApproval();"));
    }

    @Test
    public void sessionSwitchClearsWebViewData() throws IOException {
        String main = read("java/dev/markus/dsh/main/MainActivity.java");
        String reload = region(main, "private void reloadActiveAccess(",
                "void reloadActiveAccessFromSettings(");
        assertTrue(reload.contains("clearWebViewSessionData();"));
        String clear = region(main, "private void clearWebViewSessionData()",
                "void reloadActiveAccessFromSettings(");
        assertTrue(clear.contains("WebStorage.getInstance().deleteAllData()"));
        assertTrue(clear.contains("clearHttpAuthUsernamePassword()"));
        assertTrue(clear.contains("clearCache(true)"));
        String credentials = read("java/dev/markus/dsh/credentials/CredentialsActivity.java");
        assertTrue("credenciais também limpam o armazenamento web",
                credentials.contains("deleteAllData()"));
        assertTrue(credentials.contains("clearHttpAuthUsernamePassword()"));
    }

    @Test
    public void subresourceErrorKeepsPullRefreshIndicator() throws IOException {
        String main = read("java/dev/markus/dsh/main/MainActivity.java");
        String webError = region(main, "public void onWebError(",
                "public void onWebHttpError(");
        assertTrue("erro de rede só para o indicador no quadro principal",
                webError.indexOf("if (mainFrame && swipe != null)") >= 0
                        && webError.indexOf("if (mainFrame && swipe != null)")
                        < webError.indexOf("swipe.setRefreshing(false)"));
        String httpError = region(main, "public void onWebHttpError(",
                "public void openExternal(");
        assertTrue("erro HTTP só para o indicador no quadro principal",
                httpError.indexOf("if (mainFrame && swipe != null)") >= 0
                        && httpError.indexOf("if (mainFrame && swipe != null)")
                        < httpError.indexOf("swipe.setRefreshing(false)"));
    }

    @Test
    public void navigationCancelsActiveTransferWithoutDroppingFiles() throws IOException {
        String coordinator = read("java/dev/markus/dsh/main/ExternalIntentsCoordinator.java");
        String started = region(coordinator, "void onPageStarted()",
                "void onMainFrameError()");
        assertTrue(started.contains("cancelFileTransfer();"));
        assertFalse("arquivos pendentes sobrevivem à navegação",
                started.contains("pendingShareFiles.clear()"));
    }
}
