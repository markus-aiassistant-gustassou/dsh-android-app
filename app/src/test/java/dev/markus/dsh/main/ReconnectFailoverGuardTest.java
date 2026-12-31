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
 * A reconexão automática de 3 s não pode cancelar o failover iniciado no
 * mesmo erro de quadro principal. O timer só entra quando o failover não pode
 * começar ou quando todos os candidatos falham.
 */
public class ReconnectFailoverGuardTest {

    private static String readMain() throws IOException {
        Path path = Paths.get("src/main/java/dev/markus/dsh/main/MainActivity.java");
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/java/dev/markus/dsh/main/MainActivity.java");
        }
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    private static String readReconnect() throws IOException {
        Path path = Paths.get(
                "src/main/java/dev/markus/dsh/connection/ReconnectController.java");
        if (!Files.exists(path)) {
            path = Paths.get(
                    "app/src/main/java/dev/markus/dsh/connection/ReconnectController.java");
        }
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    @Test
    public void reconnectTimerRequiresVisibleError() throws IOException {
        String reconnect = readReconnect();
        String timer = region(reconnect, "private final Runnable reconnectRunnable",
                "private final Runnable networkRetryRunnable");
        assertTrue(timer.contains("host.isErrorVisible()"));
    }

    @Test
    public void lostLastNetworkCancelsPendingNetworkRetry() throws IOException {
        String reconnect = readReconnect();
        String lost = region(reconnect, "private void handleNetworkLost(",
                "private void registerCallback()");
        assertTrue(lost.contains("networkGate.onLost(network)"));
        assertTrue(lost.contains("if (!networkGate.hasActive())"));
        assertTrue(lost.contains("cancelNetworkRetry()"));
    }

    @Test
    public void probeSuccessAndFailoverSuccessCancelEachOtherThroughRetry()
            throws IOException {
        String main = readMain();
        String loadPath = region(main, "private void loadPath(String path)",
                "private void resetTouchBlockers()");
        String retryNow = region(main, "private void retryNow()",
                "private boolean startFailover()");
        String prepare = region(main, "private void prepareMainFrameLoad()",
                "private void revealWebContent()");
        assertTrue(loadPath.contains("sessionRouter.cancelFailover()"));
        assertTrue(loadPath.contains("prepareMainFrameLoad()"));
        assertTrue(retryNow.contains("loadPath(\"\")"));
        assertFalse(retryNow.contains("setVisibility(View.VISIBLE)"));
        assertTrue(prepare.contains("cancelConnectionTest()"));
    }

    private static String region(String source, String start, String end) {
        int from = source.indexOf(start);
        int to = source.indexOf(end, from + start.length());
        assertTrue("trecho ausente: " + start, from >= 0);
        assertTrue("fim ausente: " + end, to > from);
        return source.substring(from, to);
    }

    @Test
    public void failoverSuccessCancelsReconnectAndReturnsWinningState() throws IOException {
        String main = readMain();
        String failover = region(main,
                "private boolean startFailover()", "private void selectManualServer(");
        assertTrue(failover.contains("sessionRouter.startFailover()"));
        assertTrue(failover.contains("sessionRouter.cancelReconnect()"));
        assertTrue(failover.contains("return true;"));
        assertTrue(failover.contains("return false;"));
    }

    @Test
    public void webErrorsScheduleReconnectOnlyWhenFailoverDidNotStart() throws IOException {
        String main = readMain();
        String web = region(main, "public void onWebError(", "public void onWebHttpError(");
        String http = region(main, "public void onWebHttpError(", "public void openExternal(");
        for (String block : new String[]{web, http}) {
            assertFalse(block.contains("sessionRouter.scheduleReconnect();\n            startFailover();"));
            int failover = block.indexOf("startFailover()");
            int schedule = block.indexOf("sessionRouter.scheduleReconnect()");
            assertTrue("failover antes do reconnect condicional",
                    failover >= 0 && schedule > failover);
            assertTrue(block.contains("if (!startFailover())"));
            assertTrue(block.substring(failover).contains("sessionRouter.scheduleReconnect()"));
        }
    }

    @Test
    public void allFailoverFailedSchedulesReconnectAfterShowingError() throws IOException {
        String main = readMain();
        String callback = region(main,
                "public void onFailoverAllFailed()", "});");
        assertTrue(callback.contains("showMainFrameError("));
        assertTrue(callback.contains("sessionRouter.scheduleReconnect()"));
        assertTrue(callback.indexOf("showMainFrameError(")
                < callback.indexOf("sessionRouter.scheduleReconnect()"));
    }
}
