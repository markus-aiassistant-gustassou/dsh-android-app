package dev.markus.dsh.web;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.Test;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;





public class TouchCssTest {

    private static String css() throws IOException {
        Path path = Paths.get("src/main/res/raw/touch.css");
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/res/raw/touch.css");
        }
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    @Test
    public void headerButtonsKeepSizeAndAreCenteredWithTheTitle() throws IOException {
        String css = css();
        int start = css.indexOf("[data-sidebar-opener]");
        assertTrue("regra dos botões do cabeçalho não encontrada", start >= 0);
        int end = css.indexOf('}', start);
        assertTrue("regra dos botões do cabeçalho sem fechamento", end > start);
        String rule = css.substring(start, end + 1);

        assertTrue(rule.contains("min-width: 36px"));
        assertTrue(rule.contains("min-height: 36px"));
        assertFalse("os botões não devem ser deslocados para cima do título",
                rule.contains("translateY"));
    }

    @Test
    public void narrowComposerButtonsUse36FloorOnlyInTouchMode() throws IOException {
        // Este arquivo só está na página com o modo toque ligado. Em linha
        // de até 360 px o piso de 44 px estoura a linha com o chip Plano,
        // então a linha usa 36 px. Desligar o modo toque remove o arquivo
        // inteiro e os botões voltam ao tamanho do DSH.
        String css = css();
        int start = css.indexOf("@container (max-width: 360px)");
        assertTrue("regra estreita do compositor não encontrada", start >= 0);
        String rule = css.substring(start);
        assertTrue(rule.contains("[data-composer-card] > :last-child button"));
        assertTrue(rule.contains("min-width: 36px;"));
        assertTrue(rule.contains("min-height: 36px;"));
        assertTrue(start > css.indexOf("[data-composer-seat] button"));
    }

    @Test
    public void tabCloseKeepsItsOwnSizeInsideTheRightSidebar() throws IOException {
        String css = css();
        int start = css.indexOf("[data-sidebar-right-session] button");
        assertTrue("regra da barra direita não encontrada", start >= 0);
        int end = css.indexOf('}', start);
        assertTrue("regra da barra direita sem fechamento", end > start);
        String rule = css.substring(start, end + 1);

        assertTrue(rule.contains(":not([data-dockkit-tab-close])"));
        assertTrue(rule.contains("min-width: 36px"));
        assertTrue(rule.contains("min-height: 36px"));
    }
}
