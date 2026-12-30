package dev.markus.dsh.browser;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

/**
 * A caixa que o script mede no DOM do DSH vem em pixels CSS; o painel nativo
 * precisa dela em pixels físicos, deslocada para dentro do contêiner do app
 * e cortada aos limites da tela. Caixa inválida ou fora da tela não gera
 * painel nenhum.
 */
public class BrowserPaneRulesTest {

    @Test
    public void scalesCssByDprAndAddsOffset() {
        BrowserPaneRules.Box box = BrowserPaneRules.toBox(
                new BrowserPaneRules.Frame(10, 20, 100, 50, 2),
                5, 7, 1080, 2400);
        assertEquals(25, box.left);
        assertEquals(47, box.top);
        assertEquals(200, box.width);
        assertEquals(100, box.height);
    }

    @Test
    public void clampsPartiallyVisibleFrameToContainer() {
        BrowserPaneRules.Box box = BrowserPaneRules.toBox(
                new BrowserPaneRules.Frame(-20, -10, 100, 50, 1),
                0, 0, 80, 40);
        assertEquals(0, box.left);
        assertEquals(0, box.top);
        assertEquals(80, box.width);
        assertEquals(40, box.height);
    }

    @Test
    public void rejectsInvalidFrames() {
        assertNull(BrowserPaneRules.toBox(null, 0, 0, 1080, 2400));
        assertNull(BrowserPaneRules.toBox(
                new BrowserPaneRules.Frame(0, 0, 0, 50, 1), 0, 0, 1080, 2400));
        assertNull(BrowserPaneRules.toBox(
                new BrowserPaneRules.Frame(0, 0, 100, -5, 1), 0, 0, 1080, 2400));
        assertNull(BrowserPaneRules.toBox(
                new BrowserPaneRules.Frame(0, 0, 100, 50, 0), 0, 0, 1080, 2400));
        assertNull(BrowserPaneRules.toBox(
                new BrowserPaneRules.Frame(Double.NaN, 0, 100, 50, 1),
                0, 0, 1080, 2400));
        assertNull(BrowserPaneRules.toBox(
                new BrowserPaneRules.Frame(0, 0, 100, 50, 1),
                0, 0, 0, 2400));
    }

    @Test
    public void rejectsFrameFullyOutsideContainer() {
        assertNull(BrowserPaneRules.toBox(
                new BrowserPaneRules.Frame(500, 0, 10, 10, 1),
                0, 0, 100, 100));
        assertNull(BrowserPaneRules.toBox(
                new BrowserPaneRules.Frame(0, -500, 10, 10, 1),
                0, 0, 100, 100));
    }
}
