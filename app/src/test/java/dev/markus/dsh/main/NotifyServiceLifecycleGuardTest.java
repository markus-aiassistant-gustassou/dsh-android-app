package dev.markus.dsh.main;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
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
        assertTrue(bridge.contains("NotificationRules.shouldPauseWebViewInBackground("));
        assertTrue(bridge.contains("ModuleId.NOTIFY_BACKGROUND_SMART"));
        assertTrue(bridge.contains("web.onPause()"));
        assertTrue(bridge.indexOf("NotifyService.sync(this)")
                < bridge.indexOf("web.onPause()"));
    }

    private static String readService() throws IOException {
        Path path = Paths.get("src/main/java/dev/markus/dsh/notifications/NotifyService.java");
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/java/dev/markus/dsh/notifications/NotifyService.java");
        }
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    @Test
    public void wifiLockFailureKeepsValidWakeLock() throws IOException {
        String service = readService();
        String locks = region(service, "private void updateLocks()", "private void releaseLocks()");
        int tryAt = locks.indexOf("try {");
        assertTrue(tryAt >= 0);
        String wifiCatch = locks.substring(locks.indexOf("catch (RuntimeException", tryAt));
        assertTrue(wifiCatch.contains("wifiLock = null;"));
        assertFalse("falha do wifiLock não pode liberar o wakeLock",
                wifiCatch.contains("releaseLocks()"));
    }

    @Test
    public void timeoutAndDestroyRefreshQuickSettingsTile() throws IOException {
        String service = readService();
        String timeout = region(service, "public void onTimeout(", "public void onTaskRemoved(");
        String destroy = region(service, "public void onDestroy()", "public IBinder onBind(");
        assertTrue(timeout.contains("DshTileService.refresh(this)"));
        assertTrue(destroy.contains("DshTileService.refresh(this)"));
    }

    @Test
    public void serviceStartReusesRunningServiceAndServiceNotificationHasNoDeprecatedPriority()
            throws IOException {
        String service = readService();
        String start = region(service, "static boolean start(Context context)",
                "public static void stop(Context context)");
        assertTrue(start.contains("if (RUNNING.get())"));
        assertTrue(start.contains("return true;"));
        Path centerPath = Paths.get(
                "src/main/java/dev/markus/dsh/notifications/NotificationCenter.java");
        if (!Files.exists(centerPath)) {
            centerPath = Paths.get(
                    "app/src/main/java/dev/markus/dsh/notifications/NotificationCenter.java");
        }
        String center = new String(Files.readAllBytes(centerPath), StandardCharsets.UTF_8);
        assertFalse(center.contains("setPriority(Notification.PRIORITY_MIN)"));
    }

    @Test
    public void foregroundFailureAndStopPathsNotifyMainActivityOnce() throws IOException {
        String service = readService();
        String startCommand = region(service, "public int onStartCommand(",
                "public void onTimeout(");
        int failure = startCommand.indexOf("startForeground(NotificationRules.ID_SERVICE");
        assertTrue(failure >= 0);
        String failurePath = startCommand.substring(failure);
        int notifyAt = failurePath.indexOf("MainActivityRef.notifyServiceStopped();");
        int stopSelfAt = failurePath.indexOf("stopSelf();");
        assertTrue("falha do startForeground avisa a MainActivity antes do stopSelf",
                notifyAt >= 0 && stopSelfAt > notifyAt);
        String keepStopped = region(startCommand,
                "if (!NotificationCenter.shouldKeepService(this))", "updateLocks();");
        assertTrue("parada por shouldKeepService falso avisa na transição",
                keepStopped.contains("notifyServiceStoppedOnce();"));
        String destroy = region(service, "public void onDestroy()", "public IBinder onBind(");
        assertTrue("onDestroy avisa na transição",
                destroy.contains("notifyServiceStoppedOnce();"));
        String helper = region(service, "private void notifyServiceStoppedOnce()",
                "private void updateLocks()");
        assertTrue(helper.contains("RUNNING.getAndSet(false)"));
        assertTrue(helper.contains("MainActivityRef.notifyServiceStopped();"));
        String timeout = region(service, "public void onTimeout(", "public void onTaskRemoved(");
        assertTrue("onTimeout marca a transição para o onDestroy não avisar de novo",
                timeout.contains("RUNNING.set(false)"));
        assertTrue(timeout.contains("MainActivityRef.notifyServiceStopped();"));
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
