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
 * Guarda da limpeza de cookies e da retomada do WebView do Lote 1.
 */
public class ReloadCookiesGuardTest {

    private static String readMain() throws IOException {
        Path path = Paths.get("src/main/java/dev/markus/dsh/main/MainActivity.java");
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/java/dev/markus/dsh/main/MainActivity.java");
        }
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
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
    public void cookieCallbackGatesFlushResetAndLoad() throws IOException {
        String source = readMain();
        int from = source.indexOf("private void reloadActiveAccess(boolean clearCookies)");
        assertTrue(from >= 0);
        int to = source.indexOf("private void switchAccessProfile", from);
        assertTrue(to > from);
        String reload = source.substring(from, to);
        assertTrue(reload.contains("removeAllCookies(removed ->"));
        int callbackOpen = reload.indexOf("removeAllCookies(removed ->");
        assertTrue("callback de cookies na UI thread",
                reload.indexOf("runOnUiThread(", callbackOpen) > callbackOpen);
        assertTrue(reload.contains("reloadGeneration"));
        assertTrue(reload.contains("generation != reloadGeneration"));
        assertTrue(reload.contains("isFinishing() || isDestroyed()"));
        int callback = reload.indexOf("runOnUiThread(", callbackOpen);
        int flush = reload.indexOf(".flush()", callback);
        int reset = reload.indexOf("sessionRouter.resetToPrimary()", callback);
        int load = reload.indexOf("loadPath(\"\")", callback);
        assertTrue("ordem callback < flush < reset < load",
                callback >= 0 && flush > callback && reset > flush && load > reset);
    }

    @Test
    public void onResumeResumesWebViewBeforeReapplyingSettings() throws IOException {
        String source = readMain();
        int from = source.indexOf("protected void onResume()");
        assertTrue(from >= 0);
        int to = source.indexOf("private boolean refreshAppliedSettings()", from);
        assertTrue(to > from);
        String resume = source.substring(from, to);
        int themeCheck = resume.indexOf("themeNeedsRecreate()");
        int webResume = resume.indexOf("web.onResume()");
        int sync = resume.indexOf("syncWebViewNetworkAvailable()", webResume);
        int reapply = resume.indexOf("refreshAppliedSettings()", webResume);
        assertTrue("tema -> web.onResume -> rede -> refreshAppliedSettings",
                themeCheck >= 0 && webResume > themeCheck
                        && sync > webResume && reapply > sync);
        assertEquals(1, count(resume, "web.onResume()"));
    }
}
