package dev.markus.dsh.web;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.Test;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class SslErrorGuardTest {

    private static String read(String relative) throws IOException {
        Path path = Paths.get("src/main/" + relative);
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/" + relative);
        }
        assertTrue("arquivo ausente: " + relative, Files.exists(path));
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    @Test
    public void sslErrorCancelsAndShowsDedicatedError() throws IOException {
        String client = read("java/dev/markus/dsh/web/DshWebViewClient.java");
        assertTrue(client.contains("onReceivedSslError("));
        int start = client.indexOf("onReceivedSslError(");
        String method = client.substring(start, client.indexOf("onReceivedError(", start));
        assertTrue(method.contains("handler.cancel()"));
        assertFalse("nunca aceita certificado inválido", method.contains("handler.proceed()"));
        assertTrue(method.contains("activity.onSslError("));
        String main = read("java/dev/markus/dsh/main/MainActivity.java");
        String ssl = main.substring(main.indexOf("public void onSslError("),
                main.indexOf("public void onWebError("));
        assertTrue(ssl.contains("WebErrorRules.Kind.SSL"));
        assertTrue(ssl.contains("clearPageState()"));
        String views = read("java/dev/markus/dsh/main/MainViews.java");
        assertTrue(views.contains("R.string.error_ssl"));
        for (String locale : new String[]{
                "values", "values-pt-rBR", "values-es", "values-zh-rCN"}) {
            String strings = read("res/" + locale + "/strings.xml");
            assertTrue(locale + " sem error_ssl", strings.contains("name=\"error_ssl\""));
        }
    }
}
