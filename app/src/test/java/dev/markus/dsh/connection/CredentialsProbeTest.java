package dev.markus.dsh.connection;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;





public class CredentialsProbeTest {

    private static final class Request {
        final String method;
        final String path;
        final Map<String, String> headers;

        Request(String method, String path, Map<String, String> headers) {
            this.method = method;
            this.path = path;
            this.headers = headers;
        }

        String header(String name) {
            return headers.get(name.toLowerCase(Locale.ROOT));
        }
    }

    private static final class Response {
        private final OutputStream out;

        Response(OutputStream out) {
            this.out = out;
        }

        void send(int code, String body) throws IOException {
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            String head = "HTTP/1.1 " + code + " X\r\n"
                    + "Content-Length: " + bytes.length + "\r\n"
                    + "Content-Type: text/html; charset=utf-8\r\n"
                    + "Connection: close\r\n\r\n";
            out.write(head.getBytes(StandardCharsets.US_ASCII));
            out.write(bytes);
        }

        void redirect(String location) throws IOException {
            String head = "HTTP/1.1 302 Found\r\n"
                    + "Location: " + location + "\r\n"
                    + "Content-Length: 0\r\n"
                    + "Connection: close\r\n\r\n";
            out.write(head.getBytes(StandardCharsets.US_ASCII));
        }
    }

    private interface Handler {
        void handle(Request request, Response response) throws IOException;
    }

    private static final class LocalHttpServer implements AutoCloseable {
        private final ServerSocket socket;
        private final Handler handler;

        LocalHttpServer(Handler handler) throws IOException {
            this.handler = handler;
            socket = new ServerSocket(0, 50, InetAddress.getByName("127.0.0.1"));
            Thread thread = new Thread(this::serve, "credentials-probe-test");
            thread.setDaemon(true);
            thread.start();
        }

        private void serve() {
            while (!socket.isClosed()) {
                try (Socket client = socket.accept()) {
                    InputStream input = client.getInputStream();
                    BufferedReader reader = new BufferedReader(
                            new InputStreamReader(input, StandardCharsets.UTF_8));
                    String line = reader.readLine();
                    if (line == null || line.isEmpty()) {
                        continue;
                    }
                    String[] requestLine = line.split(" ");
                    if (requestLine.length < 2) {
                        continue;
                    }
                    Map<String, String> headers = new HashMap<>();
                    while ((line = reader.readLine()) != null && !line.isEmpty()) {
                        int colon = line.indexOf(':');
                        if (colon > 0) {
                            headers.put(
                                    line.substring(0, colon).trim().toLowerCase(Locale.ROOT),
                                    line.substring(colon + 1).trim());
                        }
                    }
                    OutputStream out = client.getOutputStream();
                    handler.handle(new Request(requestLine[0], requestLine[1], headers),
                            new Response(out));
                    out.flush();
                } catch (IOException ignored) {
                    // O cliente pode fechar a conexão; o servidor continua atendendo.
                }
            }
        }

        String baseUrl() {
            return "http://127.0.0.1:" + socket.getLocalPort();
        }

        @Override
        public void close() throws IOException {
            socket.close();
        }
    }

    @Test
    public void statusOkReturnsBody() throws IOException {
        try (LocalHttpServer server = new LocalHttpServer((request, response) -> {
            if ("/__dsh-status".equals(request.path)) {
                response.send(200, "{\"dsh\":\"1.2.3\"}");
            } else {
                response.send(404, "");
            }
        })) {
            CredentialsProbe.Result result = CredentialsProbe.test(
                    server.baseUrl(), "Basic abc", "", "Mozilla/5.0");
            assertEquals(CredentialsProbe.Outcome.STATUS_OK, result.outcome);
            assertEquals("{\"dsh\":\"1.2.3\"}", result.body);
        }
    }

    @Test
    public void missingStatusChecksTheSameRootWithBrowserHeaders() throws IOException {
        try (LocalHttpServer server = new LocalHttpServer((request, response) -> {
            if ("/dsh/__dsh-status".equals(request.path)
                    || "/dsh/".equals(request.path)) {
                response.send(404, "");
            } else if ("/dsh".equals(request.path)
                    && "Mozilla/5.0".equals(request.header("user-agent"))
                    && "session=abc".equals(request.header("cookie"))
                    && "Basic abc".equals(request.header("authorization"))
                    && request.header("accept") != null
                    && request.header("accept").contains("text/html")) {
                response.send(200, "<html></html>");
            } else {
                response.send(404, "");
            }
        })) {
            String url = server.baseUrl() + "/dsh";
            CredentialsProbe.Result result = CredentialsProbe.test(
                    url, "Basic abc", "session=abc", "Mozilla/5.0");
            assertEquals(CredentialsProbe.Outcome.ROOT_OK, result.outcome);

            CredentialsProbe.Result withoutCookie = CredentialsProbe.test(
                    url, "Basic abc", null, "Mozilla/5.0");
            assertEquals(CredentialsProbe.Outcome.HTTP_ERROR, withoutCookie.outcome);
            assertEquals(404, withoutCookie.code);
        }
    }

    @Test
    public void statusUnauthorizedDoesNotTryRoot() throws IOException {
        try (LocalHttpServer server = new LocalHttpServer(
                (request, response) -> response.send(401, ""))) {
            CredentialsProbe.Result result = CredentialsProbe.test(
                    server.baseUrl(), "Basic abc", "", "Mozilla/5.0");
            assertEquals(CredentialsProbe.Outcome.UNAUTHORIZED, result.outcome);
        }
    }

    @Test
    public void rootUnauthorizedIsReportedAsUnauthorized() throws IOException {
        try (LocalHttpServer server = new LocalHttpServer((request, response) -> {
            if ("/".equals(request.path)) {
                response.send(401, "");
            } else {
                response.send(404, "");
            }
        })) {
            CredentialsProbe.Result result = CredentialsProbe.test(
                    server.baseUrl(), "Basic abc", "", "Mozilla/5.0");
            assertEquals(CredentialsProbe.Outcome.UNAUTHORIZED, result.outcome);
        }
    }

    @Test
    public void otherStatusCodesBecomeHttpErrors() throws IOException {
        try (LocalHttpServer server = new LocalHttpServer(
                (request, response) -> response.send(500, ""))) {
            CredentialsProbe.Result result = CredentialsProbe.test(
                    server.baseUrl(), "Basic abc", "", "Mozilla/5.0");
            assertEquals(CredentialsProbe.Outcome.HTTP_ERROR, result.outcome);
            assertEquals(500, result.code);
        }
    }

    @Test
    public void rootServerErrorBecomesHttpErrorWithRootCode() throws IOException {
        try (LocalHttpServer server = new LocalHttpServer((request, response) -> {
            if ("/".equals(request.path)) {
                response.send(503, "");
            } else {
                response.send(404, "");
            }
        })) {
            CredentialsProbe.Result result = CredentialsProbe.test(
                    server.baseUrl(), "Basic abc", "", "Mozilla/5.0");
            assertEquals(CredentialsProbe.Outcome.HTTP_ERROR, result.outcome);
            assertEquals(503, result.code);
        }
    }

    @Test
    public void closedPortIsUnreachable() throws IOException {
        int port;
        try (ServerSocket socket = new ServerSocket(
                0, 50, InetAddress.getByName("127.0.0.1"))) {
            port = socket.getLocalPort();
        }
        CredentialsProbe.Result result = CredentialsProbe.test(
                "http://127.0.0.1:" + port, "Basic abc", "", "Mozilla/5.0");
        assertEquals(CredentialsProbe.Outcome.UNREACHABLE, result.outcome);
    }

    @Test
    public void redirectIsNotFollowedWithCredentials() throws IOException {
        AtomicBoolean secondServerHit = new AtomicBoolean(false);
        try (LocalHttpServer second = new LocalHttpServer((request, response) -> {
            secondServerHit.set(true);
            response.send(200, "não deveria ser chamado");
        }); LocalHttpServer first = new LocalHttpServer((request, response) ->
                response.redirect(second.baseUrl() + "/destino"))) {
            CredentialsProbe.Result result = CredentialsProbe.test(
                    first.baseUrl(), "Basic abc", "session=abc", "Mozilla/5.0");
            assertEquals(CredentialsProbe.Outcome.HTTP_ERROR, result.outcome);
            assertEquals(302, result.code);
            assertTrue(!secondServerHit.get());
        }
    }

    @Test
    public void blankAuthorizationHeaderIsOmitted() throws IOException {
        try (LocalHttpServer server = new LocalHttpServer((request, response) -> {
            if ("/__dsh-status".equals(request.path)
                    && request.header("authorization") == null) {
                response.send(200, "{\"dsh\":\"1.2.3\"}");
            } else {
                response.send(401, "");
            }
        })) {
            CredentialsProbe.Result result = CredentialsProbe.test(
                    server.baseUrl(), "", "", "Mozilla/5.0");
            assertEquals(CredentialsProbe.Outcome.STATUS_OK, result.outcome);
        }
    }

    @Test
    public void readStopsAtSixtyFourKilobytes() throws IOException {
        StringBuilder huge = new StringBuilder("{\"dsh\":\"1.2.3\"}");
        for (int i = 0; i < 70_000; i++) {
            huge.append('x');
        }
        String body = huge.toString();
        try (LocalHttpServer server = new LocalHttpServer((request, response) ->
                response.send(200, body))) {
            CredentialsProbe.Result result = CredentialsProbe.test(
                    server.baseUrl(), "", "", "Mozilla/5.0");
            assertEquals(CredentialsProbe.Outcome.STATUS_OK, result.outcome);
            assertEquals(64 * 1024, result.body.getBytes(StandardCharsets.UTF_8).length);
            assertTrue(result.body.startsWith("{\"dsh\":\"1.2.3\"}"));
        }
    }

    @Test
    public void trailingSlashDoesNotDuplicateInStatusPath() throws IOException {
        try (LocalHttpServer server = new LocalHttpServer((request, response) -> {
            if ("/__dsh-status".equals(request.path)) {
                response.send(200, "{\"dsh\":\"1.2.3\"}");
            } else {
                response.send(404, "");
            }
        })) {
            CredentialsProbe.Result result = CredentialsProbe.test(
                    server.baseUrl() + "/", "Basic abc", "", "Mozilla/5.0");
            assertEquals(CredentialsProbe.Outcome.STATUS_OK, result.outcome);
        }
    }

    // No JDK de mesa, disconnect() durante a leitura não aborta a resposta;
    // no Android, fechar o socket acorda a leitura com exceção. O que este
    // teste prova na JVM é o registro da conexão ativa para o cancelamento.
    @Test
    public void registeredConnectionIsExposedWhileProbeIsInFlight()
            throws Exception {
        try (LocalHttpServer server = new LocalHttpServer((request, response) -> {
            try {
                Thread.sleep(1500L);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
            response.send(200, "{}");
        })) {
            AtomicReference<HttpURLConnection> active = new AtomicReference<>();
            CountDownLatch registered = new CountDownLatch(1);
            AtomicReference<CredentialsProbe.Result> outcome = new AtomicReference<>();
            Thread probeThread = new Thread(() -> outcome.set(
                    CredentialsProbe.test(server.baseUrl(), "Basic abc", "", "Mozilla/5.0",
                            10000, Locale.getDefault(), connection -> {
                                active.set(connection);
                                if (connection != null) {
                                    registered.countDown();
                                }
                            })), "probe-disconnect-test");
            probeThread.setDaemon(true);
            probeThread.start();
            assertTrue("conexão não registrada a tempo",
                    registered.await(3L, TimeUnit.SECONDS));
            HttpURLConnection connection = active.get();
            assertTrue(connection != null);
            connection.disconnect();
            probeThread.join(6000L);
            assertTrue("probe não terminou após disconnect", !probeThread.isAlive());
            assertTrue(outcome.get() != null);
            assertTrue(active.get() == null);
        }
    }

    @Test
    public void acceptLanguageUsesGivenLocaleWithoutDuplicatingFallback() {
        assertEquals("es,en;q=0.8",
                CredentialsProbe.acceptLanguage(Locale.forLanguageTag("es")));
        assertEquals("pt-BR,pt;q=0.9,en;q=0.8",
                CredentialsProbe.acceptLanguage(Locale.forLanguageTag("pt-BR")));
        assertEquals("pt-PT,pt;q=0.9,en;q=0.8",
                CredentialsProbe.acceptLanguage(Locale.forLanguageTag("pt-PT")));
        assertEquals("pt,en;q=0.8",
                CredentialsProbe.acceptLanguage(Locale.forLanguageTag("pt")));
        assertEquals("en",
                CredentialsProbe.acceptLanguage(Locale.forLanguageTag("en")));
        assertEquals("zh-CN,en;q=0.8",
                CredentialsProbe.acceptLanguage(Locale.forLanguageTag("zh-CN")));
        assertEquals("pt-BR,pt;q=0.9,en;q=0.8",
                CredentialsProbe.acceptLanguage(null));
    }

    @Test
    public void slowBodyCannotExtendProbePastTheTotalTimeout() throws Exception {
        try (LocalHttpServer server = new LocalHttpServer((request, response) -> {
            response.out.write(("HTTP/1.1 200 OK\r\n"
                    + "Content-Length: 100000\r\n"
                    + "Content-Type: text/plain\r\n"
                    + "Connection: close\r\n\r\n")
                    .getBytes(StandardCharsets.US_ASCII));
            response.out.flush();
            for (int i = 0; i < 60; i++) {
                response.out.write('.');
                response.out.flush();
                try {
                    Thread.sleep(60L);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
        })) {
            long started = System.nanoTime();
            CredentialsProbe.Result result = CredentialsProbe.test(
                    server.baseUrl(), "Basic abc", "", "Mozilla/5.0",
                    250, Locale.getDefault());
            long elapsedMs = TimeUnit.NANOSECONDS.toMillis(
                    System.nanoTime() - started);
            assertEquals(CredentialsProbe.Outcome.UNREACHABLE, result.outcome);
            assertTrue("sonda passou do prazo total: " + elapsedMs + " ms",
                    elapsedMs < 2000L);
        }
    }
}
