package dev.markus.dsh.web;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.Test;

import static org.junit.Assert.assertTrue;

public class PlanSelectionGuardTest {

    private static String raw(String name) throws IOException {
        Path path = Paths.get("src/main/res/raw/" + name);
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/res/raw/" + name);
        }
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    private static String javaSource(String name) throws IOException {
        Path path = Paths.get("src/main/java/dev/markus/dsh/web/" + name);
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/java/dev/markus/dsh/web/" + name);
        }
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    @Test
    public void selectionIsDisabledOutsideFullscreenPlanAndRestoredInsideIt() throws IOException {
        String css = raw("plan_selection.css");
        assertTrue(css.contains("html.dsh-plan-preview-fullscreen"));
        assertTrue(css.contains("html.dsh-plan-preview-fullscreen body"));
        assertTrue(css.contains("[data-plan-preview]"));
        assertTrue(css.contains("-webkit-user-select: none"));
        assertTrue(css.contains("user-select: none"));
        assertTrue(css.contains("-webkit-user-select: text"));
        assertTrue(css.contains("user-select: text"));
        assertTrue(css.contains("[data-plan-preview] button"));
        assertTrue(css.contains("[data-plan-preview] [role=\"button\"]"));
    }

    @Test
    public void classIsToggledOnlyForVisibleFullscreenPlanPreview() throws IOException {
        String js = raw("panel_state.js");
        assertTrue(js.contains("function hasVisiblePlanPreview()"));
        assertTrue(js.contains("[data-sidebar-right-session][data-sidebar-right-open]"));
        assertTrue(js.contains("[data-sidebar-right-panel=\"fullscreen\"] [data-plan-preview]"));
        assertTrue(js.contains("getBoundingClientRect"));
        assertTrue(js.contains("rect.width <= 0 || rect.height <= 0"));
        assertTrue(js.contains("style.visibility === 'hidden'"));
        assertTrue(js.contains("style.display === 'none'"));
        assertTrue(js.contains("function syncPlanSelection()"));
        assertTrue(js.contains("classList.add('dsh-plan-preview-fullscreen')"));
        assertTrue(js.contains("classList.remove('dsh-plan-preview-fullscreen')"));
        int refreshStart = js.indexOf("function refreshPanels()");
        int refreshEnd = js.indexOf("function scheduleRefresh", refreshStart);
        assertTrue(refreshStart >= 0 && refreshEnd > refreshStart);
        String refresh = js.substring(refreshStart, refreshEnd);
        assertTrue(refresh.contains("report(false, rightState)"));
        assertTrue(refresh.indexOf("syncPlanSelection()") > refresh.indexOf("report(false, rightState)"));
        int initial = js.indexOf("var initialRightState = rightPanelState()");
        assertTrue(initial >= 0);
        assertTrue(js.substring(initial).contains("syncPlanSelection()"));
        int pagehide = js.indexOf("window.addEventListener('pagehide'");
        assertTrue(pagehide >= 0);
        assertTrue(js.substring(pagehide)
                .contains("classList.remove('dsh-plan-preview-fullscreen')"));
        int observerStart = js.indexOf("var observer = new MutationObserver");
        int observerEnd = js.indexOf("window.addEventListener('pagehide'", observerStart);
        assertTrue(observerStart >= 0 && observerEnd > observerStart);
        assertTrue(js.substring(observerStart, observerEnd)
                .contains("'data-sidebar-right-panel'"));
    }

    @Test
    public void selectionCssIsInjectedOnEveryPageLoad() throws IOException {
        String scripts = javaSource("PageScripts.java");
        assertTrue(scripts.contains("applyPlanSelectionCss"));
        assertTrue(scripts.contains("R.raw.plan_selection"));
        assertTrue(scripts.contains("dsh-plan-selection-style"));
        String features = javaSource("PageFeatures.java");
        assertTrue(features.contains("scripts.applyPlanSelectionCss()"));
    }
}
