package dev.markus.dsh.connection;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import android.os.Handler;
import android.os.Looper;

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
    private boolean callbackRegistered;
    private boolean vpnCallbackRegistered;
    private int attempt;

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

    private final ConnectivityManager.NetworkCallback networkCallback =
            new ConnectivityManager.NetworkCallback() {
                @Override
                public void onAvailable(Network network) {
                    onNetworkAvailable();
                }
            };

    private final ConnectivityManager.NetworkCallback vpnCallback =
            new ConnectivityManager.NetworkCallback() {
                @Override
                public void onAvailable(Network network) {
                    onNetworkAvailable();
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
            cancelTimer();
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
            cancelTimer();
            unregisterCallback();
        }
    }

    public void schedule() {
        if (!enabled || !resumed || scheduled || !host.canRetry()
                || !AppModules.isEnabled(context, ModuleId.AUTO_RECONNECT)) {
            return;
        }
        scheduled = true;
        main.postDelayed(reconnectRunnable, ReconnectRules.delayMs(attempt + 1));
    }

    public void cancel() {
        cancelTimer();
    }

    public void resetAttempt() {
        cancelTimer();
        attempt = 0;
    }

    public void shutdown() {
        cancelTimer();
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

    private void onNetworkAvailable() {
        main.post(() -> {
            if (!enabled || !resumed || !host.isErrorVisible()
                    || !host.canRetry()) {
                return;
            }
            cancelTimer();
            attempt = 0;
            host.onReconnectDue();
        });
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
                        .addTransportType(NetworkCapabilities.TRANSPORT_VPN)
                        .build();
                manager.registerNetworkCallback(request, vpnCallback);
                vpnCallbackRegistered = true;
            } catch (Exception ignored) {
                // Sem callback específico de VPN, o callback padrão continua valendo.
            }
        }
    }

    private void unregisterCallback() {
        if (!callbackRegistered && !vpnCallbackRegistered) {
            return;
        }
        ConnectivityManager manager =
                (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        if (manager != null) {
            if (callbackRegistered) {
                try {
                    manager.unregisterNetworkCallback(networkCallback);
                } catch (Exception ignored) {
                    // O callback pode já ter sido removido pelo sistema.
                }
            }
            if (vpnCallbackRegistered) {
                try {
                    manager.unregisterNetworkCallback(vpnCallback);
                } catch (Exception ignored) {
                    // O callback pode já ter sido removido pelo sistema.
                }
            }
        }
        callbackRegistered = false;
        vpnCallbackRegistered = false;
    }
}
