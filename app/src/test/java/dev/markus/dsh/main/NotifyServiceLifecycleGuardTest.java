package dev.markus.dsh.main;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * Guarda do ciclo de vida do NotifyService do Lote 2: ele só roda em
 * segundo plano, e o WebView pausa quando o serviço para fora da tela.
 */
public class NotifyServiceLifecycleGuardTest {

    private static String readMain() throws IOException {
        Path path = Paths.get("src/main/java/dev/markus/dsh/main/MainActivity.java");
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/java/dev/markus/dsh/main/MainActivity.java");
        }
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    private static String region(String source, String start, String end) {
        int from = source.indexOf(start);
        assertTrue("trecho ausente: " + start, from >= 0);
        int to = source.indexOf(end, from + start.length());
        assertTrue("fim ausente: " + end, to > from);
        return source.substring(from, to);
    }

    private static int count(String source, String needle) {
        int total = 0;
        int from = 0;
        while (true) {
            int at = source.indexOf(needle, from);
            if (at < 0) {
                return total;
            }
            total++;
            from = at + needle.length();
        }
    }

    @Test
    public void onPauseSyncsServiceBeforePausingWebView() throws IOException {
        String source = readMain();
        String pause = region(source, "protected void onPause()",
                "protected void onSaveInstanceState");
        assertTrue(pause.contains("NotificationCenter.setAppVisible(false)"));
        assertTrue(pause.contains("isChangingConfigurations()"));
        assertTrue(pause.contains("DshApp.isInternalRecreation(this)"));
        int hidden = pause.indexOf("NotificationCenter.setAppVisible(false)");
        int sync = pause.indexOf("NotifyService.sync(this)", hidden);
        int webPause = pause.indexOf("web.onPause()", sync);
        assertTrue("sync antes do web.onPause",
                hidden >= 0 && sync > hidden && webPause > sync);
    }

    @Test
    public void bridgeSessionStatePausesWebViewWhenServiceStopsInBackground()
            throws IOException {
        String source = readMain();
        String bridge = region(source, "void bridgeSessionState(boolean active)",
                "private void clearSessionActive()");
        assertTrue(bridge.contains("notifyServiceStarted = NotifyService.sync(this);"));
        assertTrue(bridge.contains(
                "if (!activityResumed && !notifyServiceStarted && web != null)"));
        assertTrue(bridge.indexOf("NotifyService.sync(this)")
                < bridge.indexOf("web.onPause()"));
    }

    @Test
    public void onResumeStillSyncsServiceAfterMarkingVisible() throws IOException {
        String source = readMain();
        String resume = region(source, "protected void onResume()",
                "private boolean themeNeedsRecreate()");
        int visible = resume.indexOf("NotificationCenter.setAppVisible(true)");
        int sync = resume.indexOf("NotifyService.sync(this)", visible);
        assertTrue(visible >= 0 && sync > visible);
        assertEquals(1, count(resume, "web.onResume()"));
    }
}
