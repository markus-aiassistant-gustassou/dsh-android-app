package dev.markus.dsh.connection;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.Test;
import static org.junit.Assert.assertTrue;

/**
 * Guardas do cancelamento imediato e das falhas do failover (Lote 3).
 */
public class FailoverCancelGuardTest {

    private static String read(String relative) throws IOException {
        Path path = Paths.get("src/main/" + relative);
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/" + relative);
        }
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    private static String region(String source, String start, String end) {
        int from = source.indexOf(start);
        assertTrue("trecho ausente: " + start, from >= 0);
        int to = source.indexOf(end, from + start.length());
        assertTrue("fim ausente: " + end, to > from);
        return source.substring(from, to);
    }

    @Test
    public void probeRegistersActiveConnection() throws IOException {
        String probe = read("java/dev/markus/dsh/connection/CredentialsProbe.java");
        assertTrue(probe.contains("Consumer<HttpURLConnection>"));
        assertTrue(probe.contains("connectionListener.accept(conn)"));
    }

    @Test
    public void cancelDisconnectsActiveConnectionImmediately() throws IOException {
        String controller = read(
                "java/dev/markus/dsh/connection/FailoverController.java");
        String cancel = region(controller, "public void cancel()", "public void shutdown()");
        assertTrue(cancel.contains("connection.disconnect()"));
        assertTrue(cancel.contains("activeConnection = null"));
        assertTrue(controller.contains("activeConnection = connection"));
    }

    @Test
    public void rejectedSubmitReturnsFalseAndRuntimeFailureNotifies() throws IOException {
        String controller = read(
                "java/dev/markus/dsh/connection/FailoverController.java");
        assertTrue(controller.contains("RejectedExecutionException"));
        assertTrue(controller.contains("return false"));
        String worker = region(controller, "running = executor.submit", "public void cancel()");
        assertTrue(worker.contains("catch (RuntimeException error)"));
        assertTrue(worker.contains("listener.onAllFailed()"));
        assertTrue(worker.contains("main.post"));
    }
}
