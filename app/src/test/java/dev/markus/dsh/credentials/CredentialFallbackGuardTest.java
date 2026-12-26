package dev.markus.dsh.credentials;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.Test;

import static org.junit.Assert.assertTrue;

public class CredentialFallbackGuardTest {

    private static String read(String relative) throws IOException {
        Path path = Paths.get("src/main/" + relative);
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/" + relative);
        }
        assertTrue("arquivo ausente: " + relative, Files.exists(path));
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    @Test
    public void plaintextFallbackIsVisibleWhenSaving() throws IOException {
        String cipher = read("java/dev/markus/dsh/config/CredentialCipher.java");
        assertTrue(cipher.contains("class EncryptResult"));
        assertTrue(cipher.contains("encryptWithStatus("));
        assertTrue(cipher.contains("plaintextFallback"));
        String config = read("java/dev/markus/dsh/config/AppConfig.java");
        assertTrue(config.contains("encryptWithStatus("));
        assertTrue(config.contains("public static boolean save("));
        String credentials = read("java/dev/markus/dsh/credentials/CredentialsActivity.java");
        assertTrue(credentials.contains("boolean encrypted = AppConfig.save("));
        assertTrue(credentials.contains("R.string.credentials_saved_unencrypted"));
        String editor = read(
                "java/dev/markus/dsh/credentials/AccessProfileEditorActivity.java");
        assertTrue(editor.contains("R.string.credentials_saved_unencrypted"));
        assertTrue(editor.contains("CredentialFormat.decode("));
        for (String locale : new String[]{
                "values", "values-pt-rBR", "values-es", "values-zh-rCN"}) {
            String strings = read("res/" + locale + "/strings.xml");
            assertTrue(locale + " sem credentials_saved_unencrypted",
                    strings.contains("name=\"credentials_saved_unencrypted\""));
        }
    }
}
