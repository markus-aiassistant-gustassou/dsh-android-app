package dev.markus.dsh.connection;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.Test;
import static org.junit.Assert.assertTrue;

public class ProbeDisconnectGuardTest {

    private static String read(String relative) throws IOException {
        Path path = Paths.get("src/main/" + relative);
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/" + relative);
        }
        assertTrue("arquivo ausente: " + relative, Files.exists(path));
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    private static String region(String source, String start, String end) {
        int from = source.indexOf(start);
        int to = source.indexOf(end, from + start.length());
        assertTrue("trecho ausente: " + start, from >= 0);
        assertTrue("fim ausente: " + end, to > from);
        return source.substring(from, to);
    }

    @Test
    public void testScreensTrackAndDisconnectProbeConnections() throws IOException {
        for (String file : new String[]{
                "java/dev/markus/dsh/credentials/CredentialsActivity.java",
                "java/dev/markus/dsh/credentials/AccessProfileEditorActivity.java",
                "java/dev/markus/dsh/diagnostics/DiagnosticsActivity.java"}) {
            String source = read(file);
            assertTrue(file + " sem tracker", source.contains("ProbeConnectionTracker"));
            String testMethod = region(source, "private void test", "protected void onDestroy(");
            assertTrue(file + " sem listener no probe",
                    testMethod.contains("CredentialsProbe.test(")
                            && testMethod.contains("tracker)"));
            assertTrue(file + " não desconecta antes de cancelar",
                    testMethod.indexOf("disconnect()") < testMethod.indexOf("testTask.cancel(")
                            || testMethod.contains("probeConnection.disconnect()"));
            String destroy = region(source, "protected void onDestroy()",
                    "private ");
            assertTrue(file + " sem disconnect no onDestroy",
                    destroy.contains("disconnect()"));
        }
        String probe = read("java/dev/markus/dsh/connection/CredentialsProbe.java");
        assertTrue(probe.contains(
                "public static Result test(String baseUrl, String authorization,\n"
                        + "                       String cookie, String userAgent,\n"
                        + "                       Consumer<HttpURLConnection> connectionListener)"));
    }
}
