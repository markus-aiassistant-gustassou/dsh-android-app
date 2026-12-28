package dev.markus.dsh.main;

import android.os.Handler;
import android.os.Looper;
import android.webkit.ValueCallback;

/**
 * Executa uma chamada JavaScript que pode responder "missing" e tenta de novo,
 * algumas vezes, com intervalo fixo. O agendamento fica na thread principal e
 * é cancelado no onDestroy da tela.
 */
final class WebActionRetrier {

    interface Starter {
        void start(ValueCallback<String> callback);
    }

    interface Callback {
        void onOk();

        void onFailed();
    }

    private static final int MAX_RETRIES = 20;
    private static final long RETRY_DELAY_MS = 250L;

    private final Handler main = new Handler(Looper.getMainLooper());
    private int tries;
    private int generation;
    private boolean scheduled;
    private boolean running;
    private Runnable pending;

    void run(Starter starter, Callback callback) {
        cancel();
        final int current = ++generation;
        tries = 0;
        running = true;
        attempt(current, starter, callback);
    }

    private void attempt(int current, Starter starter, Callback callback) {
        starter.start(value -> {
            if (current != generation) {
                return;
            }
            if ("\"ok\"".equals(value)) {
                tries = 0;
                running = false;
                callback.onOk();
            } else if (("\"missing\"".equals(value) || "\"pending\"".equals(value))
                    && tries < MAX_RETRIES) {
                tries++;
                scheduled = true;
                pending = () -> {
                    scheduled = false;
                    pending = null;
                    attempt(current, starter, callback);
                };
                main.postDelayed(pending, RETRY_DELAY_MS);
            } else {
                tries = 0;
                running = false;
                callback.onFailed();
            }
        });
    }

    boolean isScheduled() {
        return scheduled || running;
    }

    void cancel() {
        generation++;
        if (pending != null) {
            main.removeCallbacks(pending);
            pending = null;
        }
        scheduled = false;
        running = false;
        tries = 0;
    }
}
