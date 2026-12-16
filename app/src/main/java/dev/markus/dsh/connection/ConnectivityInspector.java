package dev.markus.dsh.connection;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;

/**
 * Lê as redes ativas do Android e entrega o estado já classificado pelas
 * regras puras de conectividade.
 */
public final class ConnectivityInspector {

    private ConnectivityInspector() {
    }

    public static ConnectivityRules.State read(Context context) {
        ConnectivityManager manager = (ConnectivityManager) context.getApplicationContext()
                .getSystemService(Context.CONNECTIVITY_SERVICE);
        if (manager == null) {
            return ConnectivityRules.State.OFFLINE;
        }
        boolean hasInternet = false;
        boolean hasVpn = false;
        try {
            @SuppressWarnings("deprecation")
            Network[] networks = manager.getAllNetworks();
            if (networks != null) {
                for (Network network : networks) {
                    NetworkCapabilities capabilities =
                            manager.getNetworkCapabilities(network);
                    if (capabilities == null) {
                        continue;
                    }
                    if (capabilities.hasCapability(
                            NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
                        hasInternet = true;
                    }
                    if (capabilities.hasTransport(
                            NetworkCapabilities.TRANSPORT_VPN)) {
                        hasVpn = true;
                    }
                }
            }
        } catch (RuntimeException ignored) {
            // Alguns fabricantes restringem a listagem; cai na rede ativa.
        }
        if (!hasInternet || !hasVpn) {
            Network active = manager.getActiveNetwork();
            NetworkCapabilities capabilities =
                    active == null ? null : manager.getNetworkCapabilities(active);
            if (capabilities != null) {
                if (capabilities.hasCapability(
                        NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
                    hasInternet = true;
                }
                if (capabilities.hasTransport(
                        NetworkCapabilities.TRANSPORT_VPN)) {
                    hasVpn = true;
                }
            }
        }
        return ConnectivityRules.classify(hasInternet, hasVpn);
    }
}
