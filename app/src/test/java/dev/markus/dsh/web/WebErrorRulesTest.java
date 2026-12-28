package dev.markus.dsh.web;

import dev.markus.dsh.connection.ConnectivityRules;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * O painel de erro escolhe título, lista de conferências e botões a partir
 * do tipo classificado aqui. Se a classificação errar o caso Tailscale
 * desligado, a ajuda mostra o passo errado para a captura mais comum.
 */
public class WebErrorRulesTest {

    @Test
    public void redeSemInternetViraNoInternet() {
        assertEquals(WebErrorRules.Kind.NO_INTERNET,
                WebErrorRules.classifyNetwork(-6,
                        ConnectivityRules.State.OFFLINE, true));
        assertEquals(WebErrorRules.Kind.NO_INTERNET,
                WebErrorRules.classifyNetwork(-8,
                        ConnectivityRules.State.OFFLINE, false));
    }

    @Test
    public void redeComInternetSemVpnNoEnderecoTailscaleViraNoVpn() {
        assertEquals(WebErrorRules.Kind.NO_VPN,
                WebErrorRules.classifyNetwork(-6,
                        ConnectivityRules.State.ONLINE_NO_VPN, true));
        assertEquals(WebErrorRules.Kind.NO_VPN,
                WebErrorRules.classifyNetwork(-2,
                        ConnectivityRules.State.ONLINE_NO_VPN, true));
    }

    @Test
    public void redeComVpnOuForaDaFaixaTailscaleViraServidorInalcancavel() {
        assertEquals(WebErrorRules.Kind.SERVER_UNREACHABLE,
                WebErrorRules.classifyNetwork(-6,
                        ConnectivityRules.State.VPN_ACTIVE, true));
        assertEquals(WebErrorRules.Kind.SERVER_UNREACHABLE,
                WebErrorRules.classifyNetwork(-7,
                        ConnectivityRules.State.ONLINE_NO_VPN, false));
    }

    @Test
    public void codigoQueNaoEhDeRedeViraGenerico() {
        assertEquals(WebErrorRules.Kind.GENERIC,
                WebErrorRules.classifyNetwork(-13,
                        ConnectivityRules.State.VPN_ACTIVE, true));
        assertEquals(WebErrorRules.Kind.GENERIC,
                WebErrorRules.classifyNetwork(0,
                        ConnectivityRules.State.ONLINE_NO_VPN, false));
    }

    @Test
    public void sslEhTipoProprio() {
        assertEquals(WebErrorRules.Kind.SSL,
                WebErrorRules.classifyNetwork(-11,
                        ConnectivityRules.State.VPN_ACTIVE, false));
    }

    @Test
    public void httpClassifica401E5xx() {
        assertEquals(WebErrorRules.Kind.AUTH, WebErrorRules.classifyHttp(401));
        assertEquals(WebErrorRules.Kind.SERVER_ERROR, WebErrorRules.classifyHttp(408));
        assertEquals(WebErrorRules.Kind.SERVER_ERROR, WebErrorRules.classifyHttp(429));
        assertEquals(WebErrorRules.Kind.SERVER_ERROR, WebErrorRules.classifyHttp(500));
        assertEquals(WebErrorRules.Kind.SERVER_ERROR, WebErrorRules.classifyHttp(503));
        assertEquals(WebErrorRules.Kind.SERVER_ERROR, WebErrorRules.classifyHttp(599));
        assertEquals(WebErrorRules.Kind.GENERIC, WebErrorRules.classifyHttp(404));
        assertEquals(WebErrorRules.Kind.GENERIC, WebErrorRules.classifyHttp(403));
    }

    @Test
    public void grupoDeRedeTemCodigosConhecidos() {
        assertTrue(WebErrorRules.isNetworkError(-1));
        assertTrue(WebErrorRules.isNetworkError(-2));
        assertTrue(WebErrorRules.isNetworkError(-6));
        assertTrue(WebErrorRules.isNetworkError(-7));
        assertTrue(WebErrorRules.isNetworkError(-8));
        assertFalse(WebErrorRules.isNetworkError(-10));
        assertFalse(WebErrorRules.isNetworkError(-11));
        assertFalse(WebErrorRules.isNetworkError(0));
    }

    @Test
    public void esquemaNaoSuportadoContinuaSemPainel() {
        assertFalse(WebErrorRules.shouldReport(-10));
        assertTrue(WebErrorRules.shouldReport(-6));
        assertTrue(WebErrorRules.shouldReport(-8));
    }

    @Test
    public void erroDeQuadroPrincipalSempreEhEntregueParaPainelNativo() {
        assertTrue(WebErrorRules.shouldDeliverError(true, -10));
        assertTrue(WebErrorRules.shouldDeliverError(true, -8));
        assertTrue(WebErrorRules.shouldDeliverError(true, -13));
        assertFalse(WebErrorRules.shouldDeliverError(false, -10));
        assertTrue(WebErrorRules.shouldDeliverError(false, -6));
        assertTrue(WebErrorRules.shouldDeliverError(false, -8));
    }

    @Test
    public void sslDeSubRecursoNaoEhQuadroPrincipal() {
        assertTrue(WebErrorRules.isMainFrameSslError("https://host/pagina", null));
        assertTrue(WebErrorRules.isMainFrameSslError("https://host/pagina", ""));
        assertTrue(WebErrorRules.isMainFrameSslError(
                "https://host/pagina", "https://host/pagina"));
        assertFalse(WebErrorRules.isMainFrameSslError(
                "https://host/asset.png", "https://host/pagina"));
        assertFalse(WebErrorRules.isMainFrameSslError(null, "https://host/pagina"));
    }

    @Test
    public void painelHttpAbreParaTodosOs4xxE5xxDeQuadroPrincipal() {
        assertTrue(WebErrorRules.shouldShowHttpErrorPanel(true, 400, false));
        assertTrue(WebErrorRules.shouldShowHttpErrorPanel(true, 403, false));
        assertTrue(WebErrorRules.shouldShowHttpErrorPanel(true, 404, false));
        assertTrue(WebErrorRules.shouldShowHttpErrorPanel(true, 408, false));
        assertTrue(WebErrorRules.shouldShowHttpErrorPanel(true, 429, false));
        assertTrue(WebErrorRules.shouldShowHttpErrorPanel(true, 503, true));
        assertTrue(WebErrorRules.shouldShowHttpErrorPanel(true, 401, false));
        assertFalse(WebErrorRules.shouldShowHttpErrorPanel(true, 401, true));
        assertFalse(WebErrorRules.shouldShowHttpErrorPanel(false, 503, false));
        assertFalse(WebErrorRules.shouldShowHttpErrorPanel(false, 404, false));
        assertFalse(WebErrorRules.shouldShowHttpErrorPanel(true, 302, false));
    }

    @Test
    public void preChecagemBloqueiaSemInternetENoEnderecoTailscaleSemVpn() {
        assertTrue(WebErrorRules.shouldBlockLoad(
                ConnectivityRules.State.OFFLINE, false, false));
        assertTrue(WebErrorRules.shouldBlockLoad(
                ConnectivityRules.State.OFFLINE, true, false));
        assertTrue(WebErrorRules.shouldBlockLoad(
                ConnectivityRules.State.ONLINE_NO_VPN, true, false));
    }

    @Test
    public void preChecagemNaoBloqueiaLoopbackLanEVpnAtiva() {
        assertFalse(WebErrorRules.shouldBlockLoad(
                ConnectivityRules.State.OFFLINE, false, true));
        assertFalse(WebErrorRules.shouldBlockLoad(
                ConnectivityRules.State.ONLINE_NO_VPN, false, false));
        assertFalse(WebErrorRules.shouldBlockLoad(
                ConnectivityRules.State.VPN_ACTIVE, true, false));
        assertFalse(WebErrorRules.shouldBlockLoad(
                ConnectivityRules.State.ONLINE_NO_VPN, true, true));
    }
}
