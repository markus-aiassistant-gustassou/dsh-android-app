package dev.markus.dsh.notifications;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class BackgroundHostGuardTest {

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
        assertTrue("trecho ausente: " + start, from >= 0);
        int to = source.indexOf(end, from + start.length());
        assertTrue("fim ausente: " + end, to > from);
        return source.substring(from, to);
    }

    @Test
    public void hostOwnsDetachedWebViewWithNotifyBridgeAndServerChecks()
            throws IOException {
        String host = read(
                "java/dev/markus/dsh/notifications/BackgroundNotifyHost.java");
        assertTrue(host.contains("new WebView(context)"));
        assertTrue(host.contains("new DshNotifyBridge("));
        assertTrue(host.contains(
                "WebViewCompat.addWebMessageListener("));
        assertTrue(host.contains("scripts.applyNotify(false)"));
        assertTrue(host.contains("ServerAddresses.isConfiguredServer("));
        assertTrue(host.contains("onReceivedSslError"));
        assertTrue(host.contains("handler.cancel()"));
        assertTrue(host.contains("onReceivedHttpAuthRequest"));
        assertTrue(host.contains("AppConfig.hasPasswordError(context)"));
        assertTrue(host.contains("BackgroundSessionRules.retryDelayMs("));
        assertTrue(host.contains("NotificationCenter.notifyFromBackground("));
        assertTrue(host.contains("NotificationCenter.setSessionActive("));
        String session = region(host, "public void onSessionState(boolean active)",
                "public void onPanelState(");
        assertTrue("o fim da sessão precisa sincronizar serviço e bloqueios",
                session.indexOf("NotificationCenter.setSessionActive(context, active)")
                        < session.indexOf("NotifyService.sync(context)"));
        String stop = region(host, "void stop()", "private void retryLoad()");
        assertTrue(stop.contains("main.removeCallbacks(retryRunnable)"));
        assertTrue(stop.contains("currentWeb.destroy()"));
        assertTrue(stop.contains("currentBridge.shutdown()"));
        assertFalse(host.contains("import android.app.Activity;"));
    }

    @Test
    public void bridgeNoLongerDependsOnActivityAndUsesMainHandler() throws IOException {
        String bridge = read("java/dev/markus/dsh/web/DshNotifyBridge.java");
        assertFalse(bridge.contains("import android.app.Activity;"));
        assertFalse(bridge.contains("private final Activity activity"));
        assertTrue(bridge.contains("new Handler(Looper.getMainLooper())"));
        assertTrue(bridge.contains("main.post(() -> {"));
        assertTrue(bridge.contains("main.removeCallbacksAndMessages(null)"));
        String main = read("java/dev/markus/dsh/main/MainActivity.java");
        assertTrue(main.contains("new DshNotifyBridge(new MainNotifyListener(this),"));
    }

    @Test
    public void mainActivityHandsOffOnlyWhenSystemDestroysAfterLoad()
            throws IOException {
        String main = read("java/dev/markus/dsh/main/MainActivity.java");
        String resume = region(main, "protected void onResume()",
                "private boolean themeNeedsRecreate()");
        assertTrue(resume.contains("NotifyService.stopBackgroundHost()"));
        String destroy = region(main, "protected void onDestroy()",
                "protected void onNewIntent(Intent intent)");
        assertTrue(destroy.contains("BackgroundSessionRules.shouldStartHost("));
        assertTrue(destroy.contains("NotifyService.startBackgroundHost(this, pageUrl)"));
        assertTrue(destroy.contains("backgroundHostStarted"));
        assertTrue(destroy.contains("if (!changingConfigurations && !backgroundHostStarted)"));
        assertTrue("o host assume a sessão antes de apagar SESSION_ACTIVE",
                destroy.indexOf("NotifyService.startBackgroundHost(")
                        < destroy.indexOf("NotificationCenter.setSessionActive(this, false)"));
        assertTrue("serviço não para quando o host assumiu",
                destroy.lastIndexOf("NotifyService.stop(this)") > destroy.indexOf("backgroundHostStarted"));
    }

    @Test
    public void serviceOwnsAndStopsHostOnEveryExitPath() throws IOException {
        String service = read(
                "java/dev/markus/dsh/notifications/NotifyService.java");
        assertTrue(service.contains("public static boolean startBackgroundHost(Context context, String pageUrl)"));
        assertTrue(service.contains("public static void stopBackgroundHost()"));
        assertTrue(service.contains("NotificationCenter.shouldKeepService(context)"));
        String start = region(service,
                "public static boolean startBackgroundHost(Context context, String pageUrl)",
                "public static void stopBackgroundHost()");
        assertTrue(start.contains("service.destroyed"));
        assertTrue(start.contains("RUNNING.get()"));
        assertTrue(start.contains("service.startBackgroundHostInternal(pageUrl)"));
        assertTrue(service.contains("new BackgroundNotifyHost(this)"));
        String startCommand = region(service, "public int onStartCommand(",
                "public void onTimeout(");
        assertTrue(startCommand.contains("stopBackgroundHostInternal();"));
        assertTrue(region(service, "public void onTimeout(",
                "public void onTaskRemoved(").contains("stopBackgroundHostInternal();"));
        assertTrue(region(service, "public void onTaskRemoved(",
                "public void onDestroy(").contains("stopBackgroundHostInternal();"));
        assertTrue(region(service, "public void onDestroy()",
                "private void notifyServiceStoppedOnce()")
                .contains("stopBackgroundHostInternal();"));
    }
}
