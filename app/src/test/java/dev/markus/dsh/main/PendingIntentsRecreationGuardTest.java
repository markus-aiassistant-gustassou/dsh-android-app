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
 * Intenções externas pendentes sobrevivem à recriação interna da Activity
 * (tema ou recuperação do WebView), sem perder share, atalho, aprovação ou
 * resposta.
 */
public class PendingIntentsRecreationGuardTest {

    private static String readCoordinator() throws IOException {
        Path path = Paths.get(
                "src/main/java/dev/markus/dsh/main/ExternalIntentsCoordinator.java");
        if (!Files.exists(path)) {
            path = Paths.get(
                    "app/src/main/java/dev/markus/dsh/main/ExternalIntentsCoordinator.java");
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
    public void shutdownRetainsEveryPendingIntentWhenRecreating() throws IOException {
        String coordinator = readCoordinator();
        String shutdown = region(coordinator, "void shutdown()", "}\n}");
        assertTrue(shutdown.contains("boolean recreating = activity.isChangingConfigurations()"));
        assertTrue(shutdown.contains("DshApp.isInternalRecreation(activity)"));
        assertTrue(shutdown.contains("pendingShareText"));
        assertTrue(shutdown.contains("pendingShortcut"));
        assertTrue(shutdown.contains("pendingApprovalId"));
        assertTrue(shutdown.contains("pendingReplyKind"));
        assertTrue(shutdown.contains("retain("));
        assertTrue(shutdown.contains("cleanupInboxSync()"));
        assertTrue(shutdown.contains("if (retained)"));
    }

    @Test
    public void constructorRestoresRetainedIntentsAndExpiresStaleOnes() throws IOException {
        String coordinator = readCoordinator();
        String constructor = region(coordinator,
                "ExternalIntentsCoordinator(Activity activity, Host host)",
                "private void sweepOrphanInbox()");
        assertTrue(constructor.contains("restoreRetained()"));
        assertTrue(coordinator.contains("class RetainedIntents"));
        assertTrue(coordinator.contains("static void retain("));
        assertTrue(coordinator.contains("static RetainedIntents take("));
        assertTrue(coordinator.contains("RETENTION_TTL_MS"));
        assertTrue(coordinator.contains("shareInboxDir"));
        assertTrue(coordinator.contains("pendingShareFiles"));
    }

    private static String readMain() throws IOException {
        Path path = Paths.get("src/main/java/dev/markus/dsh/main/MainActivity.java");
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/java/dev/markus/dsh/main/MainActivity.java");
        }
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    @Test
    public void pageStartedCancelsRetriersWithoutClearingPendings() throws IOException {
        String coordinator = readCoordinator();
        String onStarted = region(coordinator, "void onPageStarted()",
                "void onMainFrameError()");
        assertTrue(onStarted.contains("shareRetrier.cancel()"));
        assertTrue(onStarted.contains("approvalRetrier.cancel()"));
        assertTrue(onStarted.contains("replyRetrier.cancel()"));
        assertTrue(onStarted.contains("newChatRetrier.cancel()"));
        assertFalse(onStarted.contains("pendingShareText = null"));
        assertFalse(onStarted.contains("pendingReplyText = null"));
        String main = readMain();
        String pageStarted = region(main, "public void onPageStarted(String url)",
                "public void onPageFinished(String url)");
        assertTrue(pageStarted.contains("externalIntents.onPageStarted()"));
    }

    @Test
    public void pendingIntentsSurviveProcessDeathThroughBundle() throws IOException {
        String coordinator = readCoordinator();
        String save = region(coordinator, "void saveState(Bundle",
                "void restoreState(Bundle");
        assertTrue(save.contains("pendingShareText"));
        assertTrue(save.contains("pendingShortcut"));
        assertTrue(save.contains("pendingApprovalId"));
        assertTrue(save.contains("pendingReplyText"));
        assertTrue(save.contains("shareSourceUris"));
        assertTrue(save.contains("shareInboxDir"));
        String restore = region(coordinator, "void restoreState(Bundle",
                "private void restoreRetained()");
        assertTrue(restore.contains("pendingShareText"));
        assertTrue(restore.contains("pendingReplyText"));
        assertTrue(restore.contains("previous"));
        String main = readMain();
        assertTrue(main.contains("STATE_EXT_INTENTS"));
        assertTrue(main.contains("externalIntents.saveState("));
    }

    @Test
    public void onMainFrameErrorStillCancelsAndClearsEveryRetrier() throws IOException {
        String coordinator = readCoordinator();
        String onError = region(coordinator, "void onMainFrameError()",
                "void startVoiceInput()");
        assertTrue(onError.contains("shareRetrier.cancel()"));
        assertTrue(onError.contains("approvalRetrier.cancel()"));
        assertTrue(onError.contains("replyRetrier.cancel()"));
        assertTrue(onError.contains("newChatRetrier.cancel()"));
        assertFalse(onError.contains("retain("));
    }
}
