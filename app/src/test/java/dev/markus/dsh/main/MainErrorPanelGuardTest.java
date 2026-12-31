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
 * A tela de ajuda precisa cobrir todo erro de quadro principal sem deixar a
 * página padrão do WebView aparecer: o cliente entrega o código do erro, a
 * pré-checagem abre o painel antes da carga quando a rede não alcança o
 * servidor, e o WebView fica invisível enquanto o painel está visível.
 */
public class MainErrorPanelGuardTest {

    private static String read(String relative) throws IOException {
        Path path = Paths.get("src/main/" + relative);
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/" + relative);
        }
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    private static String region(String source, String start, String end) {
        int from = source.indexOf(start);
        int to = source.indexOf(end, from + start.length());
        assertTrue("trecho ausente: " + start, from >= 0);
        assertTrue("fim ausente: " + end, to > from);
        return source.substring(from, to);
    }

    @Test
    public void clientDeliversErrorCodeForMainFrameClassification() throws IOException {
        String client = read("java/dev/markus/dsh/web/DshWebViewClient.java");
        assertTrue(client.contains(
                "WebErrorRules.shouldDeliverError(request.isForMainFrame(), error.getErrorCode())"));
        assertTrue(client.contains(
                "activity.onWebError(request.isForMainFrame(), error.getErrorCode())"));
        assertTrue(client.contains("handler.cancel();"));
    }

    @Test
    public void showingPanelHidesWebViewAndRunsProbeForServerKinds() throws IOException {
        String main = read("java/dev/markus/dsh/main/MainActivity.java");
        String show = region(main, "private void showMainFrameError(",
                "private String activeAddressForError(");
        assertTrue(show.contains("views.showTroubleshooting("));
        assertTrue(show.contains("web.setVisibility(View.INVISIBLE)"));
        assertTrue(show.contains("cancelLoadTimeout();"));
        assertTrue(show.contains("cancelConnectionTest();"));
        assertTrue(show.contains("runConnectionTest();"));
        String auto = region(main, "private boolean shouldAutoRunConnectionTest(",
                "private String activeAddressForError(");
        assertTrue(auto.contains("SERVER_UNREACHABLE"));
        assertTrue(auto.contains("SERVER_ERROR"));
        assertTrue(auto.contains("FAILOVER_ALL_FAILED"));
        assertTrue(auto.contains("GENERIC"));
        assertFalse(auto.contains("NO_VPN"));
    }

    @Test
    public void preparingLoadCancelsProbeAndKeepsWebViewHidden() throws IOException {
        String main = read("java/dev/markus/dsh/main/MainActivity.java");
        String prepare = region(main, "private void prepareMainFrameLoad()",
                "private void revealWebContent()");
        assertTrue(prepare.contains("cancelConnectionTest();"));
        assertTrue(prepare.contains("views.showConnecting()"));
        assertTrue(prepare.contains("web.setVisibility(View.INVISIBLE)"));
        assertFalse(prepare.contains("web.setVisibility(View.VISIBLE)"));
        String reveal = region(main, "private void revealWebContent()",
                "private void scheduleLoadTimeout()");
        assertTrue(reveal.contains("views.hideSupport()"));
        assertTrue(reveal.contains("web.setVisibility(View.VISIBLE)"));
        String cancel = region(main, "private void cancelConnectionTest()",
                "public boolean isSameServer(");
        assertTrue(cancel.contains("connectionTestTracker.disconnect();"));
        assertTrue(cancel.contains("connectionTestTask.cancel(true)"));
    }

    @Test
    public void preCheckBlocksLoadBeforeWebViewLoads() throws IOException {
        String main = read("java/dev/markus/dsh/main/MainActivity.java");
        String loadPath = region(main, "private void loadPath(String path)",
                "private void resetTouchBlockers(");
        int gate = loadPath.indexOf("blockLoadForConnectivity(");
        int load = loadPath.indexOf("web.loadUrl(");
        assertTrue("pré-checagem antes de loadUrl em loadPath", gate >= 0 && load > gate);
        String initial = region(main, "private void loadInitialPage(String savedPageUrl)",
                "private void applyInitialSettings(");
        int gateInitial = initial.indexOf("blockLoadForConnectivity(");
        assertTrue("pré-checagem na carga inicial", gateInitial >= 0);
        String gateBody = region(main, "private boolean blockLoadForConnectivity(",
                "private void showMainFrameError(");
        assertTrue(gateBody.contains("WebErrorRules.shouldBlockLoad("));
        assertTrue(gateBody.contains("UrlRules.looksLikeTailscaleAddress("));
        assertTrue(gateBody.contains("UrlRules.isLoopbackAddress("));
        assertTrue(gateBody.contains("showMainFrameError(kind"));
    }

    @Test
    public void panelButtonsWireTestAndDiagnostics() throws IOException {
        String main = read("java/dev/markus/dsh/main/MainActivity.java");
        String buttons = region(main, "private void installMainButtonsAndKeyboard()",
                "private void requestSideBarRelayout(");
        assertTrue(buttons.contains("R.id.btnTestConnection"));
        assertTrue(buttons.contains("runConnectionTest()"));
        assertTrue(buttons.contains("R.id.btnDiagnostics"));
        assertTrue(buttons.contains("DiagnosticsActivity.class"));
    }

    @Test
    public void probeUsesTrackerGenerationAndUnauthorizedRevealsCredentials() throws IOException {
        String main = read("java/dev/markus/dsh/main/MainActivity.java");
        String probe = region(main, "private void runConnectionTest()",
                "private void cancelConnectionTest()");
        assertTrue(probe.contains("new ProbeConnectionTracker()"));
        assertTrue(probe.contains("++connectionTestGeneration"));
        assertTrue(probe.contains("CredentialsProbe.test("));
        assertTrue(probe.contains("ConnectionMessages.diagnosticsMessage("));
        assertTrue(probe.contains("Outcome.UNAUTHORIZED"));
        assertTrue(probe.contains("views.setCredentialsVisible(true)"));
        assertTrue(probe.contains("isFinishing()"));
    }

    @Test
    public void probeReloadsThePageAtMostOncePerFailureEpisode()
            throws IOException {
        String main = read("java/dev/markus/dsh/main/MainActivity.java");
        String show = region(main, "private void showMainFrameError(",
                "private String activeAddressForError(");
        assertFalse("o erro não pode rearmar a recarga automática",
                show.contains("probeRetryGate.arm()"));
        assertFalse(show.contains("connectionTestRetried"));

        String probe = region(main, "private void runConnectionTest()",
                "private void cancelConnectionTest()");
        assertTrue(probe.contains("probeRetryGate.allowAutoReload("));
        assertFalse(probe.contains("connectionTestRetried"));

        String finish = region(main, "public void onPageFinished(String url)",
                "private void migrateLegacyPrompts()");
        assertTrue("carga concluída rearma a próxima falha",
                finish.contains("probeRetryGate.arm()"));

        String reload = region(main, "private void reloadActiveAccess(",
                "private void clearWebViewSessionData()");
        assertTrue("trocar perfil ou credencial rearma",
                reload.contains("probeRetryGate.arm()"));

        String select = region(main, "private void selectManualServer(",
                "private void openTailscale()");
        assertTrue("trocar servidor rearma",
                select.contains("probeRetryGate.arm()"));

        String buttons = region(main, "private void installMainButtonsAndKeyboard()",
                "private void requestSideBarRelayout(");
        assertTrue("o teste manual do usuário pode tentar uma vez",
                buttons.contains("probeRetryGate.arm()"));
        assertTrue(buttons.indexOf("probeRetryGate.arm()")
                < buttons.indexOf("runConnectionTest()"));
    }

    @Test
    public void probeLifecycleEndsOnPauseAndDestroy() throws IOException {
        String main = read("java/dev/markus/dsh/main/MainActivity.java");
        String pause = region(main, "protected void onPause()", "protected void onSaveInstanceState(");
        assertTrue(pause.contains("cancelConnectionTest();"));
        String destroy = region(main, "protected void onDestroy()",
                "protected void onActivityResult(");
        assertTrue(destroy.contains("cancelConnectionTest();"));
        assertTrue(destroy.contains("connectionTestExecutor.shutdownNow();"));
    }

    @Test
    public void panelViewsRenderKindTitleChecklistDiagnosisAndDetails() throws IOException {
        String views = read("java/dev/markus/dsh/main/MainViews.java");
        assertTrue(views.contains("void showTroubleshooting("));
        for (String id : new String[]{"R.id.errorTitle", "R.id.errorChecklist",
                "R.id.errorDiagnosis", "R.id.errorDetails",
                "R.id.btnTestConnection", "R.id.btnDiagnostics"}) {
            assertTrue("id ausente em MainViews: " + id, views.contains(id));
        }
        assertTrue(views.contains("case NO_VPN:"));
        assertTrue(views.contains("Kind.SSL"));
        assertTrue(views.contains("Kind.FAILOVER_ALL_FAILED"));
        assertTrue(views.contains("void setCredentialsVisible(boolean visible)"));
        assertTrue(views.contains("void setDiagnosisText(String text)"));
        assertFalse(views.contains("void showOfflineError("));
    }

    @Test
    public void manifestDeclaresTailscalePackageVisibility() throws IOException {
        String manifest = read("AndroidManifest.xml");
        assertTrue(manifest.contains("<package android:name=\"com.tailscale.ipn\" />"));
    }

    @Test
    public void panelLayoutScrollsAndUsesOnlyStringResources() throws IOException {
        String panel = read("res/layout/view_main_error_panel.xml");
        assertTrue(panel.contains("<ScrollView"));
        for (String id : new String[]{"errorTitle", "errorChecklist", "errorDiagnosis",
                "errorDetails", "btnTestConnection", "btnDiagnostics"}) {
            assertTrue("id ausente no layout: " + id, panel.contains("@+id/" + id));
        }
        assertTrue(panel.contains("android:text=\"@string/diagnostics_test\""));
        assertTrue(panel.contains("android:text=\"@string/btn_diagnostics\""));
        assertTrue(panel.contains("android:textIsSelectable=\"true\""));
        assertFalse(panel.contains("android:hint="));
    }
}
