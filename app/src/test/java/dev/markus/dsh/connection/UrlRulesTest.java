package dev.markus.dsh.connection;

import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;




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
    public void recusaEsquemaInvalido() {
        assertNotNull(UrlRules.validate("ftp://host"));
    }

    @Test
    public void recusaHostVazio() {
        assertNotNull(UrlRules.validate("http://"));
    }
}
