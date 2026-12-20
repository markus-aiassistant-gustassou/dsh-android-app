package dev.markus.dsh.web;

import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;




public class TouchStyleTest {

    @Test
    public void normalUsaOsValoresPadraoDoDsh() {
        String css = TouchStyle.fontCss(TouchStyle.TEXT_NORMAL);
        assertTrue(css.contains("--dsh-content-font-size:14px !important"));
        assertTrue(css.contains("--dsh-content-font-delta:0px !important"));
        assertTrue(css.contains("--dsh-content-font-size-secondary:13px !important"));
        assertTrue(css.contains("--dsh-content-font-delta-secondary:0px !important"));
    }

    @Test
    public void grandeAumentaFonteELinha() {
        String css = TouchStyle.fontCss(TouchStyle.TEXT_LARGE);
        assertTrue(css.contains("--dsh-content-font-size:16px !important"));
        assertTrue(css.contains("--dsh-content-font-delta:2px !important"));
        assertTrue(css.contains("--dsh-content-font-size-secondary:14px !important"));
        assertTrue(css.contains("--dsh-content-font-delta-secondary:1px !important"));
    }

    @Test
    public void muitoGrandeAumentaMais() {
        String css = TouchStyle.fontCss(TouchStyle.TEXT_EXTRA_LARGE);
        assertTrue(css.contains("--dsh-content-font-size:18px !important"));
        assertTrue(css.contains("--dsh-content-font-delta:4px !important"));
        assertTrue(css.contains("--dsh-content-font-size-secondary:16px !important"));
        assertTrue(css.contains("--dsh-content-font-delta-secondary:3px !important"));
    }

    @Test
    public void cssEscreveAsVariaveisTambemNoBody() {
        // O DSH define o tamanho do texto inline no body e os descendentes
        // herdam dele. Escrever só no html não muda o texto da conversa.
        assertTrue(TouchStyle.fontCss(TouchStyle.TEXT_NORMAL).startsWith("html,body{"));
        assertTrue(TouchStyle.fontCss(TouchStyle.TEXT_LARGE).startsWith("html,body{"));
        assertTrue(TouchStyle.fontCss(TouchStyle.TEXT_EXTRA_LARGE).startsWith("html,body{"));
    }

    @Test
    public void modoInvalidoCaiNoNormal() {
        assertEquals(TouchStyle.TEXT_NORMAL, TouchStyle.clampTextSize(-1));
        assertEquals(TouchStyle.TEXT_NORMAL, TouchStyle.clampTextSize(99));
        assertEquals(TouchStyle.TEXT_LARGE, TouchStyle.clampTextSize(TouchStyle.TEXT_LARGE));
        assertEquals(TouchStyle.TEXT_EXTRA_LARGE,
                TouchStyle.clampTextSize(TouchStyle.TEXT_EXTRA_LARGE));
    }
}
