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
 * A página padrão de erro do WebView nunca pode aparecer: o WebView nasce
 * invisível e só volta a ficar visível depois de uma carga principal
 * concluída sem erro. Toda nova carga passa pelo modo Conectando nativo.
 */
public class WebSurfaceGuardTest {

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
    public void webViewStartsInvisibleInLayout() throws IOException {
        String layout = read("res/layout/activity_main.xml");
        int webView = layout.indexOf("<WebView");
        assertTrue("WebView ausente no layout", webView >= 0);
        int end = layout.indexOf("/>", webView);
        String tag = layout.substring(webView, end);
        assertTrue("WebView precisa nascer invisível",
                tag.contains("android:visibility=\"invisible\""));
    }

    @Test
    public void webViewBecomesVisibleOnlyWhenRevealingSuccessfulLoad() throws IOException {
        String main = read("java/dev/markus/dsh/main/MainActivity.java");
        assertEquals("só revealWebContent pode mostrar o WebView",
                1, count(main, "web.setVisibility(View.VISIBLE)"));
        String reveal = region(main, "private void revealWebContent()",
                "private void scheduleLoadTimeout()");
        assertTrue(reveal.contains("web.setVisibility(View.VISIBLE)"));
        assertTrue(reveal.contains("views.hideSupport()"));
        assertTrue(reveal.contains("cancelLoadTimeout()"));
        String finished = region(main, "public void onPageFinished(",
                "private void migrateLegacyPrompts()");
        assertTrue(finished.contains("revealWebContent()"));
        assertTrue(finished.contains("mainLoadFailed"));
        String retryNow = region(main, "private void retryNow()",
                "private boolean startFailover()");
        assertFalse(retryNow.contains("setVisibility(View.VISIBLE)"));
        assertFalse(retryNow.contains("hideError()"));
        assertTrue(retryNow.contains("loadPath(\"\")"));
    }

    @Test
    public void everyLoadPreparesConnectingSurfaceBeforeLoading() throws IOException {
        String main = read("java/dev/markus/dsh/main/MainActivity.java");
        String prepare = region(main, "private void prepareMainFrameLoad()",
                "private void revealWebContent()");
        assertTrue(prepare.contains("cancelConnectionTest();"));
        assertTrue(prepare.contains("views.showConnecting()"));
        assertTrue(prepare.contains("views.showLoading()"));
        assertTrue(prepare.contains("web.setVisibility(View.INVISIBLE)"));
        assertTrue(prepare.contains("scheduleLoadTimeout()"));
        assertTrue(prepare.contains("mainLoadFailed = false;"));

        String loadPath = region(main, "private void loadPath(String path)",
                "private void resetTouchBlockers(");
        int gate = loadPath.indexOf("blockLoadForConnectivity(");
        int ready = loadPath.indexOf("prepareMainFrameLoad()");
        int load = loadPath.indexOf("web.loadUrl(");
        assertTrue("pré-checagem antes da preparação", gate >= 0 && ready > gate);
        assertTrue("preparação antes de loadUrl", load > ready);

        String initial = region(main, "private void loadInitialPage(String savedPageUrl)",
                "private void applyInitialSettings(");
        assertTrue(initial.contains("prepareMainFrameLoad()"));
        assertTrue(initial.indexOf("prepareMainFrameLoad()") < initial.indexOf("web.loadUrl("));

        String settings = region(main, "private void applyInitialSettings()",
                "private void configureWebView()");
        assertTrue(settings.contains("prepareMainFrameLoad()"));
        assertTrue(settings.indexOf("prepareMainFrameLoad()") < settings.indexOf("web.reload()"));
    }

    @Test
    public void loadTimeoutTurnsHungLoadIntoSupportPanel() throws IOException {
        String main = read("java/dev/markus/dsh/main/MainActivity.java");
        assertTrue(main.contains("LOAD_TIMEOUT_MS = 30000L"));
        String timeout = region(main, "loadTimeoutRunnable", "private AppLockGuard lockGuard;");
        assertTrue(timeout.contains("web.stopLoading()"));
        assertTrue(timeout.contains("onWebError(true, -8)"));
        String show = region(main, "private void showMainFrameError(",
                "private String activeAddressForError(");
        assertTrue(show.contains("cancelLoadTimeout();"));
        assertTrue(show.contains("mainLoadFailed = true;"));
        assertTrue(show.contains("mainLoadInProgress = false;"));
        String pause = region(main, "protected void onPause()",
                "protected void onSaveInstanceState(");
        assertTrue(pause.contains("cancelLoadTimeout();"));
        String resume = region(main, "protected void onResume()",
                "private boolean themeNeedsRecreate()");
        assertTrue(resume.contains("scheduleLoadTimeout();"));
        String destroy = region(main, "protected void onDestroy()",
                "protected void onActivityResult(");
        assertTrue(destroy.contains("mainHandler.removeCallbacks(loadTimeoutRunnable)"));
    }

    @Test
    public void pageEventsNeverUnhideErrorPageOrWebView() throws IOException {
        String main = read("java/dev/markus/dsh/main/MainActivity.java");
        String started = region(main, "public void onPageStarted(String url)",
                "public void onPageFinished(String url)");
        assertTrue(started.contains("chrome-error://"));
        assertTrue(started.contains("about:"));
        assertTrue(started.contains("prepareMainFrameLoad()"));
        assertTrue("erro HTTP que chega antes de onPageStarted não pode ser apagado",
                started.contains("!mainLoadFailed"));
        String finished = region(main, "public void onPageFinished(String url)",
                "private void migrateLegacyPrompts()");
        assertTrue(finished.contains("chrome-error://"));
        assertTrue(finished.contains("rendererGone || mainLoadFailed"));
        String progress = region(main, "public void onProgress(int newProgress)",
                "public boolean onFileChooser(");
        assertTrue(progress.contains("views.isErrorVisible()"));
    }

    @Test
    public void connectingSurfaceUsesResourcesAndMaterialProgress() throws IOException {
        String views = read("java/dev/markus/dsh/main/MainViews.java");
        assertTrue(views.contains("void showConnecting()"));
        assertTrue(views.contains("void hideSupport()"));
        assertFalse(views.contains("void hideError()"));
        assertTrue(views.contains("errorMode"));
        String layout = read("res/layout/view_main_connecting.xml");
        assertTrue(layout.contains("CircularProgressIndicator"));
        assertTrue(layout.contains("@+id/connectingProgress"));
        assertTrue(layout.contains("@+id/connectingTitle"));
        assertTrue(layout.contains("@+id/connectingText"));
        assertTrue(layout.contains("android:text=\"@string/connecting_title\""));
        assertTrue(layout.contains("android:text=\"@string/connecting_text\""));
    }

    @Test
    public void clientDeliversEveryMainFrameError() throws IOException {
        String client = read("java/dev/markus/dsh/web/DshWebViewClient.java");
        assertTrue(client.contains(
                "WebErrorRules.shouldDeliverError(request.isForMainFrame(), error.getErrorCode())"));
    }
}
