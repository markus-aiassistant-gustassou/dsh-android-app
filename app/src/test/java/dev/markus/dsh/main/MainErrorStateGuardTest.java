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
 * Guardas dos caminhos de erro do quadro principal, das intenções pendentes
 * e da ponte de downloads. Um erro de autenticação ou a morte do renderer
 * precisa limpar o mesmo estado dos demais erros e cancelar as retentativas,
 * senão ações de notificação e compartilhamento agem sobre página inválida.
 */
public class MainErrorStateGuardTest {

    private static String read(String relative) throws IOException {
        Path path = Paths.get("src/main/" + relative);
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/" + relative);
        }
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    private static String region(String source, String startMarker, String endMarker) {
        int start = source.indexOf(startMarker);
        int end = source.indexOf(endMarker, start);
        assertTrue("marcador ausente: " + startMarker, start >= 0);
        assertTrue("fim ausente: " + endMarker, end > start);
        return source.substring(start, end);
    }

    @Test
    public void allMainFrameErrorsClearPageStateAndPendingIntents() throws IOException {
        String main = read("java/dev/markus/dsh/main/MainActivity.java");
        String helper = region(main, "private void clearPageState()", "public void openExternal(");
        assertTrue(helper.contains("pageBackAvailable = false;"));
        assertTrue(helper.contains("sidebarChatOpen = false;"));
        assertTrue(helper.contains("settingsOpen = false;"));
        assertTrue(helper.contains("pluginPageOpen = false;"));
        assertTrue(helper.contains("previousSessionAvailable = false;"));
        assertTrue(helper.contains("pluginSwipeAvailable = false;"));
        assertTrue(helper.contains("setPluginPageDismissible(false)"));
        assertTrue(helper.contains("resetBackExit();"));
        assertTrue(helper.contains("pageUrl = null;"));
        assertTrue(helper.contains("pageLoaded = false;"));

        String auth = region(main, "public void showAuthError()", "public void onWebError(");
        String web = region(main, "public void onWebError(", "public void onWebHttpError(");
        String http = region(main, "public void onWebHttpError(", "public void openExternal(");
        String renderer = region(main, "public void onRendererGone()", "public void onProgress(");
        assertTrue(auth.contains("clearPageState();"));
        assertTrue(web.contains("clearPageState();"));
        assertTrue(http.contains("clearPageState();"));
        assertTrue(renderer.contains("clearPageState();"));
        assertTrue(renderer.contains("externalIntents.onMainFrameError();"));
        assertFalse(renderer.contains("showError(getString(R.string.error_interface), true);"));
    }

    @Test
    public void mainFrameErrorCancelsEveryRetrierAndRestoresBackgroundWeb() throws IOException {
        String coordinator = read(
                "java/dev/markus/dsh/main/ExternalIntentsCoordinator.java");
        String onError = region(coordinator, "void onMainFrameError()", "void startVoiceInput()");
        assertTrue(onError.contains("shareRetrier.cancel()"));
        assertTrue(onError.contains("approvalRetrier.cancel()"));
        assertTrue(onError.contains("replyRetrier.cancel()"));
        assertTrue(onError.contains("newChatRetrier.cancel()"));
        assertTrue(onError.contains("pauseWebIfStillBackground("));
    }

    @Test
    public void approvalDispatchGuardsFinishingAndDestroyedActivity() throws IOException {
        String ref = read("java/dev/markus/dsh/main/MainActivityRef.java");
        String approval = region(ref,
                "public static boolean dispatchApprovalAction(",
                "public static boolean dispatchReplyAction(");
        assertTrue(approval.contains("activity.isFinishing()"));
        assertTrue(approval.contains("activity.isDestroyed()"));
    }

    @Test
    public void contextMenuFallsBackWhenHrefRequestFailsAndClearsHandler() throws IOException {
        String menu = read("java/dev/markus/dsh/main/WebContextMenuController.java");
        String request = region(menu,
                "private void requestImageLinkMenu(",
                "private void showMenu(");
        assertTrue(request.contains("web.requestFocusNodeHref(hrefMessage);"));
        assertTrue(request.contains("postDelayed(hrefFallback"));
        assertTrue(request.contains("showMenu(ContextMenuRules.Target.IMAGE_LINK, null, fallbackImage)"));
        String dismiss = region(menu, "void dismissDialog()", "private void requestImageLinkMenu(");
        assertTrue(dismiss.contains("clearHrefRequest()"));
        assertTrue(menu.contains("hrefHandler.removeCallbacksAndMessages(null)"));
    }

    @Test
    public void replyActionReadsCurrentUrlOnlyOnce() throws IOException {
        String coordinator = read(
                "java/dev/markus/dsh/main/ExternalIntentsCoordinator.java");
        String reply = region(coordinator,
                "void applyReplyAction(", "private void clearPendingReply(");
        assertFalse(reply.contains("isPageOnServer(web)"));
        assertTrue(reply.contains("host.isSameServer(Uri.parse(currentUrl))"));
    }

    @Test
    public void blobCancelFailureAndFinishDoNotRequireCurrentPage() throws IOException {
        String bridge = read("java/dev/markus/dsh/main/DownloadBridgeController.java");
        String chunk = region(bridge, "boolean downloadChunk(", "void downloadName(");
        assertTrue(chunk.contains("host.isCurrentPageConfigured()"));
        String cancel = region(bridge, "boolean downloadFinish(", "void downloadName(");
        assertFalse(cancel.contains("host.isCurrentPageConfigured()"));
        assertTrue(cancel.contains("download.cancelBlob(token)"));
        assertTrue(cancel.contains("download.finishBlob(token)"));
        assertTrue(cancel.contains("download.failedBlob(token)"));
    }

    @Test
    public void mainBridgeAndDownloadSizeAreThreadSafe() throws IOException {
        String main = read("java/dev/markus/dsh/main/MainActivity.java");
        assertTrue(main.contains("private volatile DownloadBridgeController downloadBridge;"));
        String showApp = region(main, "private void showApp()", "private void captureSetupAction(");
        int init = showApp.indexOf("downloadBridge();");
        int installBridge = showApp.indexOf("installNotifyBridge();");
        assertTrue("downloadBridge inicializado antes da ponte",
                init >= 0 && installBridge > init);
        String bridge = read("java/dev/markus/dsh/web/DshNotifyBridge.java");
        assertTrue(bridge.contains("DownloadRules.validatedSize("));
        assertFalse(bridge.contains("(long) json.optDouble(\"size\""));
    }

    @Test
    public void bridgeRegistrationOnLoadedPageSignalsReload() throws IOException {
        String main = read("java/dev/markus/dsh/main/MainActivity.java");
        String register = region(main, "private boolean registerNotifyBridge()",
                "private boolean reloadServerPreferences()");
        assertTrue(register.contains("NotifyBridgeRules.shouldReload(newlyRegistered, pageLoaded)"));
        assertFalse(register.contains("removeWebMessageListener"));
    }

    @Test
    public void pageFinishedSyncsMuteButtonAfterApplyingPageFeatures() throws IOException {
        String main = read("java/dev/markus/dsh/main/MainActivity.java");
        String finished = region(main, "public void onPageFinished(",
                "private void migrateLegacyPrompts()");
        int apply = finished.indexOf("pageFeatures.applyAfterLoad(");
        int muted = finished.indexOf("sideBarController.setMuted(muted)");
        assertTrue("setMuted depois de applyAfterLoad", apply >= 0 && muted > apply);
    }
}
