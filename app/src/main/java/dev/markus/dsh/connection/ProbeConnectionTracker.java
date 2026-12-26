package dev.markus.dsh.connection;

import java.net.HttpURLConnection;
import java.util.function.Consumer;

/**
 * Registra a conexão ativa de um teste de credenciais para que o cancelamento
 * ou a destruição da tela consiga interromper o socket imediatamente.
 */
public final class ProbeConnectionTracker implements Consumer<HttpURLConnection> {

    private HttpURLConnection active;

    @Override
    public void accept(HttpURLConnection connection) {
        synchronized (this) {
            active = connection;
        }
    }

    public void disconnect() {
        HttpURLConnection current;
        synchronized (this) {
            current = active;
            active = null;
        }
        if (current != null) {
            try {
                current.disconnect();
            } catch (RuntimeException ignored) {
                // A conexão pode já ter sido encerrada pelo sistema.
            }
        }
    }
}
