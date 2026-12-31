package dev.markus.dsh.main;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.Test;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ReplyAndShareGuardTest {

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
        int to = source.indexOf(end, from + start.length());
        assertTrue("trecho ausente: " + start, from >= 0);
        assertTrue("fim ausente: " + end, to > from);
        return source.substring(from, to);
    }

    @Test
    public void replyWithoutWebViewFailsLoudlyInsteadOfQueueingSilently() throws IOException {
        String ref = read("java/dev/markus/dsh/main/MainActivityRef.java");
        String reply = region(ref, "public static boolean dispatchReplyAction(",
                "public static void retainPendingReply(");
        assertTrue(reply.contains("if (activity.webView() == null)"));
        int nullCheck = reply.indexOf("if (activity.webView() == null)");
        String nullBranch = reply.substring(nullCheck,
                reply.indexOf("activity.runOnUiThread(", nullCheck));
        assertFalse("não pode gravar pendingReply e devolver true",
                nullBranch.contains("pendingReply ="));
        assertTrue(nullBranch.contains("return false;"));
        String receiver = read("java/dev/markus/dsh/notifications/NotificationActionReceiver.java");
        assertTrue(receiver.contains("if (!MainActivityRef.dispatchReplyAction(kind, id, reply))"));
        assertTrue(receiver.contains("NotificationCenter.actionFailed(context)"));
        String approval = region(receiver, "String decision = intent.getStringExtra(EXTRA_DECISION)",
                "private void handleReply");
        int approvalDispatch = approval.indexOf("MainActivityRef.dispatchApprovalAction");
        int approvalDismiss = approval.indexOf("NotificationCenter.dismiss");
        assertTrue("aprovacao só apaga o aviso depois de despachar",
                approvalDispatch >= 0 && approvalDismiss > approvalDispatch);
        String replyBranch = region(receiver, "private void handleReply",
                "}\n}");
        int replyDispatch = replyBranch.indexOf("MainActivityRef.dispatchReplyAction");
        int replyDismiss = replyBranch.indexOf("NotificationCenter.dismiss");
        assertTrue("resposta só apaga o aviso depois de despachar",
                replyDispatch >= 0 && replyDismiss > replyDispatch);
        for (String locale : new String[]{
                "values", "values-pt-rBR", "values-es", "values-zh-rCN"}) {
            String strings = read("res/" + locale + "/strings.xml");
            String line = region(strings, "<string name=\"notify_action_failed_body\">",
                    "</string>");
            assertTrue(locale + " precisa orientar abrir ou desbloquear",
                    line.toLowerCase().contains("unlock")
                            || line.toLowerCase().contains("desbloque")
                            || line.toLowerCase().contains("bloque")
                            || line.contains("解锁"));
        }
    }

    @Test
    public void shareReceiveBuildsCleanClipDataWithAllStreamUris() throws IOException {
        String share = read("java/dev/markus/dsh/integrations/ShareReceiveActivity.java");
        assertTrue("lê as URIs que alguns apps só mandam no ClipData",
                share.contains("received.getClipData()"));
        assertFalse("não reaproveita clip sujo da origem",
                share.contains("forward.setClipData(received"));
        assertTrue(share.contains("receivedClip.getItemAt("));
        assertTrue(share.contains("new ClipData("));
        assertTrue(share.contains("ClipDescription"));
        assertTrue(share.contains("forward.setClipData(clip)"));
        assertTrue(share.contains("FLAG_GRANT_READ_URI_PERMISSION"));
        String manifest = read("AndroidManifest.xml");
        String activity = region(manifest,
                "android:name=\".integrations.ShareReceiveActivity\"",
                "</activity>");
        assertTrue(activity.contains("android:noHistory=\"true\""));
        assertTrue(activity.contains("android:excludeFromRecents=\"true\""));
    }
}
