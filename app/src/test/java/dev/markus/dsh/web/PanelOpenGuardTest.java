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
 * Guardas da abertura dos painéis: no layout estreito o botão de abrir a
 * barra é o data-sidebar-opener; no layout largo a barra recolhida mostra o
 * data-sidebar-toggle. A ordem importa e o primeiro botão clicável encerra a
 * busca, sem clicar em botão escondido atrás da página ou de um modal.
 */
public class PanelOpenGuardTest {

    private static String source(String relative) throws IOException {
        Path path = Paths.get("src/main/" + relative);
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/" + relative);
        }
        assertTrue("arquivo ausente: " + relative, Files.exists(path));
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    private static String region(String text, String start, String end) {
        int from = text.indexOf(start);
        assertTrue("marcador ausente: " + start, from >= 0);
        int to = text.indexOf(end, from + start.length());
        assertTrue("fim ausente: " + end, to > from);
        return text.substring(from, to);
    }

    @Test
    public void openPanelTriesTheOpenerBeforeTheCollapsedSidebarToggle()
            throws IOException {
        String pageScripts = source("java/dev/markus/dsh/web/PageScripts.java");
        String open = region(pageScripts, "public void openPanel(", "public void clickNewChat(");
        assertTrue(open.contains(
                "clickFirstUsable(\"[data-sidebar-opener]\", \"[data-sidebar-toggle]\")"));
        assertTrue(open.contains("clickFirstUsable(\"[data-sidebar-right-expand]\")"));
        int opener = open.indexOf("[data-sidebar-opener]");
        int toggle = open.indexOf("[data-sidebar-toggle]");
        assertTrue(opener >= 0 && toggle > opener);
        assertFalse(open.contains(
                "\"[data-sidebar-toggle]\", \"[data-sidebar-opener]\""));
    }

    @Test
    public void clickHelperStopsAtTheFirstReachableButton() throws IOException {
        String pageScripts = source("java/dev/markus/dsh/web/PageScripts.java");
        String helper = region(pageScripts, "private void clickFirstUsable(",
                "private String readRaw(");
        assertTrue(helper.contains("var groups=["));
        assertTrue(helper.contains("for(var g=0;g<groups.length;g++)"));
        assertTrue(helper.contains("b.click();return;"));
        assertTrue(helper.contains("document.elementFromPoint("));
        assertTrue(helper.contains("e===b||b.contains(e)"));
        assertTrue(helper.contains("s.visibility==='hidden'"));
        assertTrue(helper.contains("s.display==='none'"));
    }
}
