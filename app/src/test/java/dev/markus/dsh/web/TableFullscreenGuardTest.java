package dev.markus.dsh.web;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Guardas da tela cheia de tabelas do modelo: seletor estável do DSH,
 * botão e sobreposição na página, ponte com o app e restauração nativa.
 */
public class TableFullscreenGuardTest {

    private static String raw(String name) throws IOException {
        Path path = Paths.get("src/main/res/raw/" + name);
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/res/raw/" + name);
        }
        assertTrue("arquivo ausente: " + name, Files.exists(path));
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    private static String source(String relative) throws IOException {
        Path path = Paths.get("src/main/" + relative);
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/" + relative);
        }
        assertTrue("arquivo ausente: " + relative, Files.exists(path));
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    @Test
    public void scriptTargetsOnlyAssistantTablesWithoutHashedClasses() throws IOException {
        String js = raw("table_fullscreen.js");
        assertTrue(js.contains("[data-chat-flow-kind=\"assistant-step\"] table"));
        assertTrue(js.contains("__dshTableFullscreen"));
        assertTrue(js.contains("setEnabled"));
        assertTrue(js.contains("cloneNode"));
        assertTrue(js.contains("tableFullscreen"));
        assertTrue(js.contains("DSHNotify"));
        assertTrue(js.contains("pagehide"));
        assertTrue(js.contains("pageshow"));
        assertTrue(js.contains("event.persisted"));
        assertTrue(js.contains("cancelRefresh"));
        assertTrue(js.contains("startObserver"));
        int restoredStart = js.indexOf("window.addEventListener('pageshow'");
        assertTrue("tratamento de pageshow ausente", restoredStart >= 0);
        int restoredEnd = js.indexOf("\n  });", restoredStart);
        assertTrue("fim do tratamento de pageshow ausente", restoredEnd > restoredStart);
        String restored = js.substring(restoredStart, restoredEnd);
        assertTrue("a página restaurada precisa religar o observador",
                restored.contains("startObserver();"));
        assertTrue("a página restaurada precisa agendar os botões",
                restored.contains("queueRefresh();"));
        assertFalse(js.contains("G5Nw3G_"));
        assertFalse(js.contains("hWmORq_"));
    }

    @Test
    public void cssMakesOverlayCoverTheWholeScreen() throws IOException {
        String css = raw("table_fullscreen_css.css");
        assertTrue(css.contains(".dsh-table-fs-overlay"));
        assertTrue(css.contains("position: fixed"));
        assertTrue(css.contains("inset: 0"));
        assertTrue(css.contains(".dsh-table-fs-scroller"));
        assertTrue(css.contains("overflow: auto"));
        assertTrue(css.contains(".dsh-table-fs-btn"));
    }

    @Test
    public void pageInjectionWiresModuleStateAndCloseCommand() throws IOException {
        String scripts = source("java/dev/markus/dsh/web/PageScripts.java");
        assertTrue(scripts.contains("applyTableFullscreen"));
        assertTrue(scripts.contains("R.raw.table_fullscreen"));
        assertTrue(scripts.contains("closeTableFullscreen"));
        assertTrue(scripts.contains("R.string.table_fullscreen_open"));
        assertTrue(scripts.contains("R.string.table_fullscreen_close"));

        String features = source("java/dev/markus/dsh/web/PageFeatures.java");
        assertTrue(features.contains("applyTableFullscreen"));
        assertTrue(features.contains("tableFullscreen"));

        String state = source("java/dev/markus/dsh/web/PageState.java");
        assertTrue(state.contains("tableFullscreen"));
        assertTrue(state.contains("ModuleId.TABLE_FULLSCREEN"));
    }

    @Test
    public void bridgeCarriesOpenStateToMainActivity() throws IOException {
        String bridge = source("java/dev/markus/dsh/web/DshNotifyBridge.java");
        assertTrue(bridge.contains("onTableFullscreen"));
        assertTrue(bridge.contains("\"tableFullscreen\""));

        String listener = source("java/dev/markus/dsh/main/MainNotifyListener.java");
        assertTrue(listener.contains("onTableFullscreen"));
        assertTrue(listener.contains("bridgeTableFullscreen"));
    }

    @Test
    public void mainActivityRestoresOrientationChromeAndBack() throws IOException {
        String main = source("java/dev/markus/dsh/main/MainActivity.java");
        assertTrue(main.contains("bridgeTableFullscreen"));
        assertTrue(main.contains("tableFullscreenActive"));
        assertTrue(main.contains("SCREEN_ORIENTATION_SENSOR_LANDSCAPE"));
        assertTrue(main.contains("setRequestedOrientation"));
        assertTrue(main.contains("setMainBarSuppressed"));
        assertTrue(main.contains("CLOSE_TABLE_FULLSCREEN"));
        assertTrue(main.contains("closeTableFullscreen()"));

        String rules = source("java/dev/markus/dsh/main/BackNavigationRules.java");
        assertTrue(rules.contains("CLOSE_TABLE_FULLSCREEN"));
        assertTrue(rules.contains("tableFullscreenActive"));
    }

    @Test
    public void fullscreenButtonStaysInsideVisibleArea() throws IOException {
        String js = raw("table_fullscreen.js");
        assertTrue(js.contains("Math.min("));
        assertTrue(js.contains("bounds.left + 8"));
        assertTrue(js.contains("bounds.top + 8"));
        assertTrue(js.contains("closest('[data-conversation-scroll]')"));
        assertTrue(js.contains("visibleBoundsFor"));
        assertTrue(js.contains("bounds.top"));
        assertTrue(js.contains("bounds.bottom - 52"));
        assertTrue(js.contains("bounds.right - 52"));
        assertFalse(js.contains("window.innerHeight - 52"));
        assertFalse(js.contains("window.innerWidth - 52"));
        assertFalse(js.contains("button.style.top = (rect.top + 8) + 'px';"));
    }

    @Test
    public void fullscreenButtonBackgroundIsTransparent() throws IOException {
        String css = raw("table_fullscreen_css.css");
        int btnStart = css.indexOf(".dsh-table-fs-btn {");
        int btnEnd = css.indexOf(".dsh-table-fs-btn:active");
        assertTrue(btnStart >= 0 && btnEnd > btnStart);
        String btnBlock = css.substring(btnStart, btnEnd);
        assertTrue(btnBlock.contains("background: transparent;"));
        assertFalse(btnBlock.contains("var(--dsw-alias-bg-layer-3"));

        int activeStart = css.indexOf(".dsh-table-fs-btn:active {");
        int overlayStart = css.indexOf(".dsh-table-fs-overlay");
        assertTrue(activeStart >= 0 && overlayStart > activeStart);
        String activeBlock = css.substring(activeStart, overlayStart);
        assertTrue(activeBlock.contains("background: transparent;"));
        assertFalse(activeBlock.contains("var(--dsw-alias-bg-layer-3"));

        int closeStart = css.indexOf(".dsh-table-fs-close {");
        assertTrue(closeStart >= 0);
        String closeBlock = css.substring(closeStart, css.indexOf(".dsh-table-fs-scroller", closeStart));
        assertTrue(closeBlock.contains("var(--dsw-alias-bg-layer-3"));
    }

    @Test
    public void sidebarCanBeSuppressedTemporarily() throws IOException {
        String sidebar = source("java/dev/markus/dsh/sidebar/SideBarController.java");
        assertTrue(sidebar.contains("setMainBarSuppressed"));
        assertTrue(sidebar.contains("mainBarSuppressed"));
    }
}
