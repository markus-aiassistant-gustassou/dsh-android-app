package dev.markus.dsh.connection;

import android.os.Handler;
import android.os.Looper;

import java.net.HttpURLConnection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

/**
 * Testa os endereços alternativos em segundo plano e escolhe o primeiro que
 * responde. É dono da thread e do cancelamento; nunca guarda Activity. Os
 * cookies chegam prontos, lidos na thread principal, e o resultado é entregue
 * na thread principal.
 */
public final class FailoverController {

    public interface Listener {
        void onServerChosen(String url);

        void onUnauthorized();

        void onAllFailed();
    }

    private static final int TIMEOUT_MS = 3000;

    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService executor = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "dsh-failover");
        thread.setDaemon(true);
        return thread;
    });
    private final AtomicInteger generation = new AtomicInteger();
    private volatile HttpURLConnection activeConnection;
    private Future<?> running;

    public boolean start(List<String> candidates, Map<String, String> cookies,
                         String authorization, String userAgent, Listener listener) {
        return start(candidates, cookies, () -> authorization, userAgent, listener);
    }

    public boolean start(List<String> candidates, Map<String, String> cookies,
                         Supplier<String> authorizationSupplier, String userAgent,
                         Listener listener) {
        if (running != null && !running.isDone()) {
            return false;
        }
        cancel();
        final int current = generation.incrementAndGet();
        try {
        running = executor.submit(() -> {
            String chosen = null;
            boolean unauthorized = false;
            try {
                String authorization = authorizationSupplier == null
                        ? "" : authorizationSupplier.get();
                for (String candidate : candidates) {
                    if (current != generation.get() || Thread.currentThread().isInterrupted()) {
                        return;
                    }
                    CredentialsProbe.Result result = CredentialsProbe.test(
                            candidate, authorization, cookies.get(candidate),
                            userAgent, TIMEOUT_MS, java.util.Locale.getDefault(),
                            connection -> activeConnection = connection);
                    if (result.outcome == CredentialsProbe.Outcome.STATUS_OK
                            || result.outcome == CredentialsProbe.Outcome.ROOT_OK) {
                        chosen = candidate;
                        break;
                    }
                    if (result.outcome == CredentialsProbe.Outcome.UNAUTHORIZED) {
                        unauthorized = true;
                        break;
                    }
                }
            } catch (RuntimeException error) {
                if (current == generation.get()
                        && !Thread.currentThread().isInterrupted()) {
                    main.post(() -> {
                        if (current == generation.get()) {
                            listener.onAllFailed();
                        }
                    });
                }
                return;
            }
            final String finalChosen = chosen;
            final boolean finalUnauthorized = unauthorized;
            main.post(() -> {
                if (current != generation.get()) {
                    return;
                }
                if (finalChosen != null) {
                    listener.onServerChosen(finalChosen);
                } else if (finalUnauthorized) {
                    listener.onUnauthorized();
                } else {
                    listener.onAllFailed();
                }
            });
        });
        } catch (RejectedExecutionException rejected) {
            running = null;
            return false;
        }
        return true;
    }

    public void cancel() {
        generation.incrementAndGet();
        HttpURLConnection connection = activeConnection;
        activeConnection = null;
        if (connection != null) {
            connection.disconnect();
        }
        Future<?> task = running;
        running = null;
        if (task != null) {
            task.cancel(true);
        }
    }

    public void shutdown() {
        cancel();
        executor.shutdownNow();
    }
}
