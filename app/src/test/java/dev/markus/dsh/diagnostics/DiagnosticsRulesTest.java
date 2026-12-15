package dev.markus.dsh.diagnostics;

import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;




public class DiagnosticsRulesTest {

    @Test
    public void extractsChromeVersionFromUserAgent() {
        String ua = "Mozilla/5.0 (Linux; Android 13; moto g52) AppleWebKit/537.36 "
                + "(KHTML, like Gecko) Version/4.0 Chrome/116.0.5845.163 Mobile Safari/537.36";
        assertEquals("116.0.5845.163", DiagnosticsRules.chromeVersion(ua));
        assertEquals(116, DiagnosticsRules.major(DiagnosticsRules.chromeVersion(ua)));
    }

    @Test
    public void handlesMissingOrBrokenUserAgent() {
        assertEquals("", DiagnosticsRules.chromeVersion(null));
        assertEquals("", DiagnosticsRules.chromeVersion("Mozilla/5.0"));
        assertEquals(0, DiagnosticsRules.major(""));
        assertEquals(0, DiagnosticsRules.major("abc"));
    }

    @Test
    public void recommendsCompatForOldWebView() {
        assertTrue(DiagnosticsRules.compatRecommended(115));
        assertFalse(DiagnosticsRules.compatRecommended(116));
        assertFalse(DiagnosticsRules.compatRecommended(0));
    }
}
