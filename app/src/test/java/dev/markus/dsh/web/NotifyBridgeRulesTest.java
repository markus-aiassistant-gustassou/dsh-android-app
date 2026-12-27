package dev.markus.dsh.web;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * A ponte é registrada uma única vez por WebView. Trocar as origens dos
 * servidores nunca recadastra o listener: o recadastro com documento aberto
 * derruba o processo no Chromium, como provado no Moto G52 ao trocar um
 * endereço alternativo com a página carregada (mesmo pc do crash de 24/12).
 * A validação de origem fica no callback da ponte.
 */
public class NotifyBridgeRulesTest {

    @Test
    public void registrationHappensOnlyUntilItSucceedsOnce() {
        assertTrue(NotifyBridgeRules.needsRegistration(false));
        assertFalse(NotifyBridgeRules.needsRegistration(true));
    }

    @Test
    public void reloadOnlyWhenFirstRegistrationLandsOnLoadedPage() {
        assertTrue(NotifyBridgeRules.shouldReload(true, true));
        assertFalse(NotifyBridgeRules.shouldReload(true, false));
        assertFalse(NotifyBridgeRules.shouldReload(false, true));
        assertFalse(NotifyBridgeRules.shouldReload(false, false));
    }
}
