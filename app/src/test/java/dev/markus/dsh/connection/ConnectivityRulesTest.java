package dev.markus.dsh.connection;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ConnectivityRulesTest {

    @Test
    public void classifiesOfflineBeforeVpnState() {
        assertEquals(ConnectivityRules.State.OFFLINE,
                ConnectivityRules.classify(false, false));
        assertEquals(ConnectivityRules.State.OFFLINE,
                ConnectivityRules.classify(false, true));
    }

    @Test
    public void classifiesInternetWithAndWithoutVpn() {
        assertEquals(ConnectivityRules.State.ONLINE_NO_VPN,
                ConnectivityRules.classify(true, false));
        assertEquals(ConnectivityRules.State.VPN_ACTIVE,
                ConnectivityRules.classify(true, true));
    }

    @Test
    public void offersTailscaleOnlyWhenTheInternetIsAvailable() {
        assertFalse(ConnectivityRules.shouldOfferTailscale(
                ConnectivityRules.State.OFFLINE));
        assertTrue(ConnectivityRules.shouldOfferTailscale(
                ConnectivityRules.State.ONLINE_NO_VPN));
        assertTrue(ConnectivityRules.shouldOfferTailscale(
                ConnectivityRules.State.VPN_ACTIVE));
    }
}
