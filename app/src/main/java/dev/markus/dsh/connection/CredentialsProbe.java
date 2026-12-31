package dev.markus.dsh.connection;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;



/**
 * Teste HTTP das credenciais. Tenta o diagnóstico do proxy e, quando ele não
 * existe, confere a mesma página que o WebView abre, com os mesmos cookies e
 * identificação de navegador.
 */
public final class CredentialsProbe {

    public enum Outcome {
        STATUS_OK,
        ROOT_OK,
        UNAUTHORIZED,
        HTTP_ERROR,
        UNREACHABLE
    }

    public static final class Result {
        public final Outcome outcome;
        public final int code;
        public final String body;

        private Result(Outcome outcome, int code, String body) {
            this.outcome = outcome;
            this.code = code;
            this.body = body;
        }
    }

    private static final int TIMEOUT_MS = 6000;
    private static final int MAX_BODY_BYTES = 64 * 1024;
    private static final int READ_BUFFER_BYTES = 8 * 1024;
    private static final String ACCEPT =
            "text/html,application/xhtml+xml,application/xml;q=0.9,"
                    + "image/avif,image/webp,*/*;q=0.8";
    private static final ScheduledExecutorService DEADLINES =
            Executors.newSingleThreadScheduledExecutor(r -> {
                Thread thread = new Thread(r, "dsh-probe-deadline");
                thread.setDaemon(true);
                return thread;
            });

    private CredentialsProbe() {
    }

    public static Result test(String baseUrl, String authorization,
                       String cookie, String userAgent) {
        return test(baseUrl, authorization, cookie, userAgent, TIMEOUT_MS,
                Locale.getDefault());
    }

    public static Result test(String baseUrl, String authorization,
                       String cookie, String userAgent, int timeoutMs) {
        return test(baseUrl, authorization, cookie, userAgent, timeoutMs,
                Locale.getDefault());
    }

    public static Result test(String baseUrl, String authorization,
                       String cookie, String userAgent, int timeoutMs, Locale locale) {
        return test(baseUrl, authorization, cookie, userAgent, timeoutMs, locale, null);
    }

    public static Result test(String baseUrl, String authorization,
                       String cookie, String userAgent, int timeoutMs, Locale locale,
                       Consumer<HttpURLConnection> connectionListener) {
        long deadlineNanos = System.nanoTime()
                + TimeUnit.MILLISECONDS.toNanos(Math.max(1, timeoutMs));
        try {
            String base = UrlRules.normalize(baseUrl);
            Probe status = probe(base + "/__dsh-status",
                    authorization, cookie, userAgent, timeoutMs, locale,
                    connectionListener, deadlineNanos);
            if (status.code == 200) {
                return new Result(Outcome.STATUS_OK, 200, status.body);
            }
            if (status.code == 401) {
                return new Result(Outcome.UNAUTHORIZED, 401, "");
            }
            if (status.code == 404) {
                Probe root = probe(base, authorization, cookie, userAgent,
                        timeoutMs, locale, connectionListener, deadlineNanos);
                if (root.code >= 200 && root.code < 400) {
                    return new Result(Outcome.ROOT_OK, root.code, "");
                }
                if (root.code == 401) {
                    return new Result(Outcome.UNAUTHORIZED, 401, "");
                }
                return new Result(Outcome.HTTP_ERROR, root.code, "");
            }
            return new Result(Outcome.HTTP_ERROR, status.code, "");
        } catch (Exception unreachable) {
            return new Result(Outcome.UNREACHABLE, 0, "");
        }
    }

    public static Result test(String baseUrl, String authorization,
                       String cookie, String userAgent,
                       Consumer<HttpURLConnection> connectionListener) {
        return test(baseUrl, authorization, cookie, userAgent, TIMEOUT_MS,
                Locale.getDefault(), connectionListener);
    }

    static String acceptLanguage(Locale locale) {
        String tag = locale == null ? "" : locale.toLanguageTag();
        if (tag.isEmpty() || "und".equals(tag)) {
            tag = "pt-BR";
        }
        List<String> parts = new ArrayList<>();
        parts.add(tag);
        if (tag.startsWith("pt-")) {
            parts.add("pt;q=0.9");
        }
        if (!tag.startsWith("en")) {
            parts.add("en;q=0.8");
        }
        return String.join(",", parts);
    }

    private static final class Probe {
        final int code;
        final String body;

        Probe(int code, String body) {
            this.code = code;
            this.body = body;
        }
    }

    private static Probe probe(String target, String authorization,
                               String cookie, String userAgent, int timeoutMs, Locale locale,
                               Consumer<HttpURLConnection> connectionListener,
                               long deadlineNanos)
            throws Exception {
        HttpURLConnection conn = null;
        ScheduledFuture<?> deadlineTask = null;
        try {
            conn = (HttpURLConnection) new URL(target).openConnection();
            if (connectionListener != null) {
                connectionListener.accept(conn);
            }
            int remaining = remainingMillis(deadlineNanos);
            if (remaining <= 0) {
                throw new java.net.SocketTimeoutException("tempo total esgotado");
            }
            final HttpURLConnection watched = conn;
            deadlineTask = DEADLINES.schedule(() -> {
                try {
                    watched.disconnect();
                } catch (RuntimeException ignored) {
                    // A conexao ja pode ter sido fechada.
                }
            }, remaining, TimeUnit.MILLISECONDS);
            conn.setConnectTimeout(Math.min(timeoutMs, remaining));
            conn.setReadTimeout(Math.min(timeoutMs, remaining));
            conn.setInstanceFollowRedirects(false);
            conn.setRequestProperty("Accept", ACCEPT);
            conn.setRequestProperty("Accept-Language", acceptLanguage(locale));
            if (userAgent != null && !userAgent.isEmpty()) {
                conn.setRequestProperty("User-Agent", userAgent);
            }
            if (authorization != null && !authorization.isEmpty()) {
                conn.setRequestProperty("Authorization", authorization);
            }
            if (cookie != null && !cookie.isEmpty()) {
                conn.setRequestProperty("Cookie", cookie);
            }
            int code = conn.getResponseCode();
            String body = code == 200
                    ? read(conn, conn.getInputStream(), deadlineNanos) : "";
            return new Probe(code, body);
        } finally {
            if (deadlineTask != null) {
                deadlineTask.cancel(false);
            }
            if (connectionListener != null) {
                connectionListener.accept(null);
            }
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    private static String read(HttpURLConnection conn, InputStream in,
                               long deadlineNanos) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (InputStream stream = in) {
            byte[] buffer = new byte[READ_BUFFER_BYTES];
            int total = 0;
            while (total < MAX_BODY_BYTES) {
                int timeLeft = remainingMillis(deadlineNanos);
                if (timeLeft <= 0) {
                    throw new java.net.SocketTimeoutException("tempo total esgotado");
                }
                conn.setReadTimeout(timeLeft);
                int remaining = MAX_BODY_BYTES - total;
                int read = stream.read(buffer, 0, Math.min(buffer.length, remaining));
                if (read <= 0) {
                    break;
                }
                out.write(buffer, 0, read);
                total += read;
            }
        }
        return new String(out.toByteArray(), StandardCharsets.UTF_8);
    }

    private static int remainingMillis(long deadlineNanos) {
        long remainingNanos = deadlineNanos - System.nanoTime();
        if (remainingNanos <= 0) {
            return 0;
        }
        long millis = (remainingNanos + 999_999L) / 1_000_000L;
        return millis > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) millis;
    }
}
