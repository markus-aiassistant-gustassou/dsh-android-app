package dev.markus.dsh.connection;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Acompanha as redes VPN ativas durante a vida do processo. Em split tunnel,
 * sem exit node, a rede ativa costuma ser Wi-Fi ou dados, então só olhar
 * {@code getActiveNetwork()} não enxerga a VPN já conectada.
 */
public final class VpnNetworkTracker {

    private static final Set<Network> NETWORKS = ConcurrentHashMap.newKeySet();
    private static volatile boolean registered;

    private VpnNetworkTracker() {
    }

    public static synchronized void register(Context context) {
        if (registered || context == null) {
            return;
        }
        ConnectivityManager manager = (ConnectivityManager) context
                .getApplicationContext().getSystemService(Context.CONNECTIVITY_SERVICE);
        if (manager == null) {
            return;
        }
        try {
            NetworkRequest request = new NetworkRequest.Builder()
                    .removeCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
                    .addTransportType(NetworkCapabilities.TRANSPORT_VPN)
                    .build();
            manager.registerNetworkCallback(request,
                    new ConnectivityManager.NetworkCallback() {
                        @Override
                        public void onAvailable(Network network) {
                            NETWORKS.add(network);
                        }

                        @Override
                        public void onLost(Network network) {
                            NETWORKS.remove(network);
                        }
                    });
            registered = true;
        } catch (RuntimeException ignored) {
            // Sem callback, os chamadores seguem só com a rede ativa.
        }
    }

    public static boolean hasActiveVpn() {
        return !NETWORKS.isEmpty();
    }

    public static Set<Network> snapshot() {
        synchronized (NETWORKS) {
            return Collections.unmodifiableSet(new HashSet<>(NETWORKS));
        }
    }
}
