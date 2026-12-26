package dev.markus.dsh.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.Test;
import static org.junit.Assert.assertTrue;

/**
 * Guarda da migração e do cache de credenciais do Lote 1.
 */
public class CredentialsMigrationGuardTest {

    private static String readAppConfig() throws IOException {
        Path path = Paths.get("src/main/java/dev/markus/dsh/config/AppConfig.java");
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/java/dev/markus/dsh/config/AppConfig.java");
        }
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    private static int count(String source, String needle) {
        int total = 0;
        int from = 0;
        while (true) {
            int at = source.indexOf(needle, from);
            if (at < 0) {
                return total;
            }
            total++;
            from = at + needle.length();
        }
    }

    private static String region(String source, String start, String end) {
        int from = source.indexOf(start);
        assertTrue("trecho ausente: " + start, from >= 0);
        int to = source.indexOf(end, from + start.length());
        assertTrue("fim ausente: " + end, to > from);
        return source.substring(from, to);
    }

    @Test
    public void migrationFlagIsSetEvenWithoutPendingMigration() throws IOException {
        String source = readAppConfig();
        String migration = region(source,
                "ensureCredentialsMigrated(Context context)", "credString(Context");
        // Caminho com cópia marca pelo resultado dos commits; sem migração
        // pendente, o ramo else marca a flag diretamente.
        assertTrue(migration.contains("credentialsMigrated = copy.commit()"));
        int elseAt = migration.indexOf("} else {");
        assertTrue("ramo sem migração pendente ausente", elseAt >= 0);
        assertTrue(migration.indexOf("credentialsMigrated = true", elseAt) > elseAt);
    }

    @Test
    public void passwordRewriteSyncsActiveProfileMirror() throws IOException {
        String source = readAppConfig();
        String pass = region(source, "passUncached(Context context)", "hasPasswordError");
        int syncs = count(pass, "AccessProfileStore.onActiveMirrorChanged(context)");
        assertTrue("sincronizações do espelho em passUncached: " + syncs, syncs >= 3);
    }

    @Test
    public void cachedPasswordIsSkippedWhenPasswordHasError() throws IOException {
        String source = readAppConfig();
        String pass = region(source, "public static String pass(Context context)",
                "clearPassCache()");
        assertTrue(pass.contains("!hasPasswordError(context)"));
        assertTrue(pass.contains("cachedPass = plain"));
        assertTrue(pass.indexOf("!hasPasswordError(context)")
                < pass.indexOf("cachedPass = plain"));
    }
}
