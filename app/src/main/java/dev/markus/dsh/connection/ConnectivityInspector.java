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
            Network active = manager.getActiveNetwork();
            NetworkCapabilities capabilities =
                    active == null ? null : manager.getNetworkCapabilities(active);
            if (capabilities != null) {
                hasInternet = capabilities.hasCapability(
                        NetworkCapabilities.NET_CAPABILITY_INTERNET);
                hasVpn = capabilities.hasTransport(
                        NetworkCapabilities.TRANSPORT_VPN);
            }
            if (!hasVpn && VpnNetworkTracker.hasActiveVpn()) {
                hasVpn = true;
            }
            if (!hasInternet) {
                for (Network vpn : VpnNetworkTracker.snapshot()) {
                    try {
                        NetworkCapabilities vpnCapabilities =
                                manager.getNetworkCapabilities(vpn);
                        if (vpnCapabilities != null && vpnCapabilities.hasCapability(
                                NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
                            hasInternet = true;
                            break;
                        }
                    } catch (RuntimeException ignored) {
                        // Uma rede rastreada pode ter sumido; tentar as demais.
                    }
                }
            }
        } catch (RuntimeException ignored) {
            // Sem rede ativa legível: o estado cai para offline.
        }
        return ConnectivityRules.classify(hasInternet, hasVpn);
    }
}
