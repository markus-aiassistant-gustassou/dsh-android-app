package dev.markus.dsh.connection;

/**
 * Regras puras para diferenciar falta de internet de uma VPN/Tailscale ausente.
 */
public final class ConnectivityRules {

    public enum State {
        OFFLINE,
        ONLINE_NO_VPN,
        VPN_ACTIVE
    }

    private ConnectivityRules() {
    }

    public static State classify(boolean hasInternet, boolean hasVpn) {
        if (!hasInternet) {
            return State.OFFLINE;
        }
        return hasVpn ? State.VPN_ACTIVE : State.ONLINE_NO_VPN;
    }

    public static boolean shouldOfferTailscale(State state) {
        return state != State.OFFLINE;
    }
}
