package dev.markus.dsh.updates;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.Test;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Guardas do ETag/304 do verificador de atualizações (Lote 3).
 */
public class UpdateEtagGuardTest {

    private static String read(String name) throws IOException {
        Path path = Paths.get("src/main/java/dev/markus/dsh/updates/" + name);
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/java/dev/markus/dsh/updates/" + name);
        }
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    @Test
    public void storePersistsEtag() throws IOException {
        String store = read("UpdateNoticeStore.java");
        assertTrue(store.contains("KEY_ETAG"));
        assertTrue(store.contains("static String etag("));
        assertTrue(store.contains("static void setEtag("));
    }

    @Test
    public void etagPersistedOnlyAfterResponseValidation() throws IOException {
        String checker = read("UpdateChecker.java");
        int fetchStart = checker.indexOf("private static UpdateRelease fetch(");
        assertTrue(fetchStart >= 0);
        String fetch = checker.substring(fetchStart);
        int draft = fetch.indexOf("optBoolean(\"draft\")");
        assertTrue(draft >= 0);
        assertFalse("ETag não pode ser gravado antes de validar o corpo",
                fetch.substring(0, draft).contains("setEtag("));
        int persists = 0;
        int from = 0;
        while (true) {
            int at = fetch.indexOf("persistEtag(context, responseEtag)", from);
            if (at < 0) {
                break;
            }
            persists++;
            assertTrue("persistência do ETag só depois da validação", at > draft);
            from = at + 1;
        }
        assertTrue("up to date válido e release nova persistem o ETag", persists >= 2);
    }

    @Test
    public void checkerSendsStoredEtagAndHandles304() throws IOException {
        String checker = read("UpdateChecker.java");
        assertTrue(checker.contains("If-None-Match"));
        assertTrue(checker.contains("shouldSendEtag"));
        assertTrue(checker.contains("304"));
        assertTrue(checker.contains("actionOnNotModified"));
        assertTrue(checker.contains("UpdateNoticeStore.setEtag("));
        assertTrue(checker.contains("getHeaderField(\"ETag\")"));
    }
}
