package dev.markus.dsh.connection;

import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;




public class UrlRulesTest {

    @Test
    public void aceitaIpComPorta() {
        assertEquals("http://192.0.2.10:3080", UrlRules.normalize("192.0.2.10:3080"));
        assertNull(UrlRules.validate("192.0.2.10:3080"));
    }

    @Test
    public void removeBarrasFinais() {
        assertEquals("http://host:3080", UrlRules.normalize("http://host:3080///"));
        assertNull(UrlRules.validate("http://host:3080/"));
    }

    @Test
    public void mantemHttps() {
        assertEquals("https://host:3080", UrlRules.normalize("https://host:3080"));
        assertNull(UrlRules.validate("https://host:3080"));
    }

    @Test
    public void normalizaEsquemaEmMaiusculasSemAlterarOCaminho() {
        assertEquals("https://Host/Caminho", UrlRules.normalize("HTTPS://Host/Caminho"));
        assertNull(UrlRules.validate("HTTPS://Host/Caminho"));
    }

    @Test
    public void recusaVazio() {
        assertEquals("", UrlRules.normalize("   "));
        assertNotNull(UrlRules.validate("   "));
    }

    @Test
    public void recusaUsuarioESenhaDentroDoEndereco() {
        assertEquals(UrlRules.Error.HOST,
                UrlRules.validate("http://user:secret@192.0.2.10:3080"));
    }

    @Test
    public void redactUserInfoRemoveCredenciaisDoEndereco() {
        assertEquals("http://192.0.2.10:3080/dsh",
                UrlRules.redactUserInfo("http://user:secret@192.0.2.10:3080/dsh"));
        assertEquals("http://192.0.2.10:3080",
                UrlRules.redactUserInfo("http://192.0.2.10:3080"));
    }

    @Test
    public void redactUserInfoNaoDevolveSegredoEmEnderecoMalformado() {
        assertEquals("http://192.0.2.10:3080/x",
                UrlRules.redactUserInfo("http://user:pa ss@192.0.2.10:3080/x"));
        assertEquals("<invalid-url>",
                UrlRules.redactUserInfo("user:secret@192.0.2.10"));
        assertEquals("http://ho st:8080",
                UrlRules.redactUserInfo("http://ho st:8080"));
    }

    @Test
    public void recusaEsquemaInvalido() {
        assertNotNull(UrlRules.validate("ftp://host"));
    }

    @Test
    public void recusaHostVazio() {
        assertNotNull(UrlRules.validate("http://"));
    }

    @Test
    public void recusaHostVazioMesmoDepoisDeNormalizar() {
        assertNotNull(UrlRules.validate(UrlRules.normalize("http://")));
        assertNotNull(UrlRules.validate(UrlRules.normalize("https://")));
        assertNotNull(UrlRules.validate("http:3080"));
    }

    @Test
    public void reconheceRedePrivadaLocalETailscale() {
        assertTrue(UrlRules.isPrivateOrLocalHost("http://localhost:3080"));
        assertTrue(UrlRules.isPrivateOrLocalHost("http://127.0.0.1:3080"));
        assertTrue(UrlRules.isPrivateOrLocalHost(
                String.format("http://%d.%d.%d.%d:3080", 10, 0, 0, 5)));
        assertTrue(UrlRules.isPrivateOrLocalHost(
                String.format("http://%d.%d.%d.%d:3080", 172, 16, 0, 5)));
        assertTrue(UrlRules.isPrivateOrLocalHost(
                String.format("http://%d.%d.%d.%d:3080", 172, 31, 255, 5)));
        assertTrue(UrlRules.isPrivateOrLocalHost(
                String.format("http://%d.%d.%d.%d:3080", 192, 168, 1, 5)));
        assertTrue(UrlRules.isPrivateOrLocalHost("http://meu-host.minha-tailscale.ts.net:3080"));
        String cgnatLow = String.format("http://%d.%d.0.1:3080", 100, 64);
        String cgnatHigh = String.format("http://%d.%d.0.1:3080", 100, 127);
        String outsideCgnat = String.format("http://%d.%d.0.1:3080", 100, 128);
        assertTrue(UrlRules.isPrivateOrLocalHost(cgnatLow));
        assertTrue(UrlRules.isPrivateOrLocalHost(cgnatHigh));
        assertFalse(UrlRules.isPrivateOrLocalHost(outsideCgnat));
        assertFalse(UrlRules.isPrivateOrLocalHost(
                String.format("http://%d.%d.%d.%d:3080", 172, 32, 0, 5)));
        assertFalse(UrlRules.isPrivateOrLocalHost("http://192.0.2.10:3080"));
        assertFalse(UrlRules.isPrivateOrLocalHost("https://example.com"));
        assertFalse(UrlRules.isPrivateOrLocalHost(""));
        assertFalse(UrlRules.isPrivateOrLocalHost(null));
    }

    @Test
    public void reconheceEnderecoNaFaixaDoTailscale() {
        assertTrue(UrlRules.looksLikeTailscaleAddress(
                String.format("http://%d.%d.%d.%d:3080", 100, 68, 1, 2)));
        assertTrue(UrlRules.looksLikeTailscaleAddress(
                String.format("http://%d.%d.0.1:3080", 100, 64)));
        assertTrue(UrlRules.looksLikeTailscaleAddress(
                String.format("http://%d.%d.0.1:3080", 100, 127)));
        assertTrue(UrlRules.looksLikeTailscaleAddress(
                "http://meu-pc.minha-tailscale.ts.net:3080"));
        assertFalse(UrlRules.looksLikeTailscaleAddress(
                String.format("http://%d.%d.0.1:3080", 100, 63)));
        assertFalse(UrlRules.looksLikeTailscaleAddress(
                String.format("http://%d.%d.0.1:3080", 100, 128)));
        assertFalse(UrlRules.looksLikeTailscaleAddress(
                String.format("http://%d.%d.%d.%d:3080", 192, 168, 1, 5)));
        assertFalse(UrlRules.looksLikeTailscaleAddress(
                String.format("http://%d.%d.%d.%d:3080", 10, 0, 0, 5)));
        assertFalse(UrlRules.looksLikeTailscaleAddress("http://localhost:3080"));
        assertFalse(UrlRules.looksLikeTailscaleAddress("https://example.com"));
        assertFalse(UrlRules.looksLikeTailscaleAddress(""));
        assertFalse(UrlRules.looksLikeTailscaleAddress(null));
    }

    @Test
    public void reconheceLoopback() {
        assertTrue(UrlRules.isLoopbackAddress("http://localhost:3080"));
        assertTrue(UrlRules.isLoopbackAddress("http://127.0.0.1:3080"));
        assertTrue(UrlRules.isLoopbackAddress(
                String.format("http://%d.%d.%d.%d:3080", 127, 1, 2, 3)));
        assertTrue(UrlRules.isLoopbackAddress("http://[::1]:3080"));
        assertFalse(UrlRules.isLoopbackAddress(
                String.format("http://%d.%d.%d.%d:3080", 192, 168, 1, 5)));
        assertFalse(UrlRules.isLoopbackAddress(
                String.format("http://%d.%d.%d.%d:3080", 100, 68, 1, 2)));
        assertFalse(UrlRules.isLoopbackAddress("https://example.com"));
        assertFalse(UrlRules.isLoopbackAddress(""));
        assertFalse(UrlRules.isLoopbackAddress(null));
    }

    @Test
    public void reconheceIpv6LocalEntreColchetes() {
        assertTrue(UrlRules.isPrivateOrLocalHost("http://[::1]:3080"));
        assertTrue(UrlRules.isPrivateOrLocalHost("http://[fc" + "00::1]:3080"));
        assertTrue(UrlRules.isPrivateOrLocalHost(
                "http://[fd" + "7a:115c:a1e0::1]:3080"));
        assertTrue(UrlRules.isPrivateOrLocalHost("http://[fe" + "80::1]:3080"));
        assertFalse(UrlRules.isPrivateOrLocalHost("http://[2606:" + "4700::1]:3080"));
    }
}
