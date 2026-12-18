package dev.markus.dsh.connection;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import android.os.Handler;
import android.os.Looper;

import java.util.HashSet;
import java.util.Set;

import dev.markus.dsh.config.AppModules;
import dev.markus.dsh.config.ModuleId;

/**
 * Reconexão automática: temporizador com espera crescente e aviso de rede
 * disponível. Só age com a tela em primeiro plano e o erro visível. O host
 * avisa quando pode tentar de novo; o controlador não guarda Activity fora do
 * host e é desligado no onPause e no onDestroy.
 */
public final class ReconnectController {

    public interface Host {
        boolean canRetry();

        boolean isErrorVisible();

        void onReconnectDue();
    }

    private final Context context;
    private final Host host;
    private final Handler main = new Handler(Looper.getMainLooper());
    private boolean enabled;
    private boolean resumed;
    private boolean scheduled;
    private boolean networkRetryScheduled;
    private boolean callbackRegistered;
    private boolean vpnCallbackRegistered;
    private int attempt;
    private int callbackGeneration;
    private ReconnectRules.NetworkGate<Network> networkGate;
    private ConnectivityManager.NetworkCallback networkCallback;
    private ConnectivityManager.NetworkCallback vpnCallback;

    private final Runnable reconnectRunnable = new Runnable() {
        @Override
        public void run() {
            scheduled = false;
            if (!enabled || !resumed || !host.canRetry()) {
                return;
            }
            attempt++;
            host.onReconnectDue();
        }
    };

    private final Runnable networkRetryRunnable = new Runnable() {
        @Override
        public void run() {
            networkRetryScheduled = false;
            if (!enabled || !resumed || !host.isErrorVisible() || !host.canRetry()) {
                return;
            }
            cancelTimer();
            host.onReconnectDue();
        }
    };

    public ReconnectController(Context context, Host host) {
        this.context = context.getApplicationContext();
        this.host = host;
    }

    public void setResumed(boolean nowResumed) {
        resumed = nowResumed;
        if (resumed) {
            registerCallback();
            scheduleIfNeeded();
        } else {
            cancelPendingRetries();
            unregisterCallback();
        }
    }

    public void setEnabled(boolean nowEnabled) {
        enabled = nowEnabled;
        if (enabled) {
            if (resumed) {
                registerCallback();
            }
            scheduleIfNeeded();
        } else {
            cancelPendingRetries();
            unregisterCallback();
        }
    }

    public void schedule() {
        if (!enabled || !resumed || scheduled || networkRetryScheduled || !host.canRetry()
                || !AppModules.isEnabled(context, ModuleId.AUTO_RECONNECT)) {
            return;
        }
        scheduled = true;
        main.postDelayed(reconnectRunnable, ReconnectRules.delayMs(attempt + 1));
    }

    public void cancel() {
        cancelPendingRetries();
    }

    public void resetAttempt() {
        cancelPendingRetries();
        attempt = 0;
    }

    public void shutdown() {
        cancelPendingRetries();
        unregisterCallback();
        main.removeCallbacksAndMessages(null);
    }

    private void scheduleIfNeeded() {
        if (host.isErrorVisible()) {
            schedule();
        }
    }

    private void cancelTimer() {
        scheduled = false;
        main.removeCallbacks(reconnectRunnable);
    }

    private void cancelNetworkRetry() {
        networkRetryScheduled = false;
        main.removeCallbacks(networkRetryRunnable);
    }

    private void cancelPendingRetries() {
        cancelTimer();
        cancelNetworkRetry();
    }

    private void handleNetworkAvailable(int generation, Network network) {
        if (generation != callbackGeneration || networkGate == null) {
            return;
        }
        if (!networkGate.onAvailable(network)) {
            return;
        }
        if (!enabled || !resumed || !host.isErrorVisible() || !host.canRetry()) {
            return;
        }
        cancelTimer();
        attempt = 0;
        if (networkRetryScheduled) {
            return;
        }
        networkRetryScheduled = true;
        main.postDelayed(networkRetryRunnable, ReconnectRules.NETWORK_COALESCE_MS);
    }

    private void handleNetworkLost(int generation, Network network) {
        if (generation != callbackGeneration || networkGate == null) {
            return;
        }
        networkGate.onLost(network);
    }

    private void registerCallback() {
        if (!enabled) {
            return;
        }
        ConnectivityManager manager =
                (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        if (manager == null) {
            return;
        }
        if (callbackRegistered && vpnCallbackRegistered) {
            return;
        }
        if (callbackRegistered || vpnCallbackRegistered) {
            unregisterCallback();
        }
        final int generation = ++callbackGeneration;
        networkGate = new ReconnectRules.NetworkGate<>(snapshotActiveNetworks(manager));
        networkCallback = new ConnectivityManager.NetworkCallback() {
            @Override
            public void onAvailable(Network network) {
                main.post(() -> handleNetworkAvailable(generation, network));
            }

            @Override
            public void onLost(Network network) {
                main.post(() -> handleNetworkLost(generation, network));
            }
        };
        vpnCallback = new ConnectivityManager.NetworkCallback() {
            @Override
            public void onAvailable(Network network) {
                main.post(() -> handleNetworkAvailable(generation, network));
            }

            @Override
            public void onLost(Network network) {
                main.post(() -> handleNetworkLost(generation, network));
            }
        };
        if (!callbackRegistered) {
            try {
                manager.registerDefaultNetworkCallback(networkCallback);
                callbackRegistered = true;
            } catch (Exception ignored) {
                // Sem callback, o temporizador continua tentando.
            }
        }
        if (!vpnCallbackRegistered) {
            try {
                NetworkRequest request = new NetworkRequest.Builder()
                        .removeCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
                        .addTransportType(NetworkCapabilities.TRANSPORT_VPN)
                        .build();
                manager.registerNetworkCallback(request, vpnCallback);
                vpnCallbackRegistered = true;
            } catch (Exception ignored) {
                // Sem callback específico de VPN, o callback padrão continua valendo.
            }
        }
    }

    private Set<Network> snapshotActiveNetworks(ConnectivityManager manager) {
        Set<Network> active = new HashSet<>();
        try {
            Network current = manager.getActiveNetwork();
            if (current != null) {
                active.add(current);
            }
        } catch (RuntimeException ignored) {
            // Sem permissão ou serviço indisponível: segue sem a rede ativa.
        }
        try {
            @SuppressWarnings("deprecation")
            Network[] networks = manager.getAllNetworks();
            if (networks != null) {
                for (Network network : networks) {
                    if (network == null || active.contains(network)) {
                        continue;
                    }
                    NetworkCapabilities capabilities =
                            manager.getNetworkCapabilities(network);
                    if (capabilities != null
                            && capabilities.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) {
                        active.add(network);
                    }
                }
            }
        } catch (RuntimeException ignored) {
            // Alguns fabricantes restringem a listagem; fica a rede ativa.
        }
        return active;
    }

    private void unregisterCallback() {
        callbackGeneration++;
        networkGate = null;
        ConnectivityManager manager =
                (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        if (manager != null) {
            if (callbackRegistered && networkCallback != null) {
                try {
                    manager.unregisterNetworkCallback(networkCallback);
                } catch (Exception ignored) {
                    // O callback pode já ter sido removido pelo sistema.
                }
            }
            if (vpnCallbackRegistered && vpnCallback != null) {
                try {
                    manager.unregisterNetworkCallback(vpnCallback);
                } catch (Exception ignored) {
                    // O callback pode já ter sido removido pelo sistema.
                }
            }
        }
        networkCallback = null;
        vpnCallback = null;
        callbackRegistered = false;
        vpnCallbackRegistered = false;
    }
}
