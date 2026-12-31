package dev.markus.dsh.downloads;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.Test;
import static org.junit.Assert.assertTrue;

/**
 * Guarda da corrida entre instâncias do NativeDownload: o temporário de um
 * download blob em andamento precisa estar no registro estático do processo
 * para a limpeza da instância nova não apagar o arquivo da antiga.
 */
public class NativeDownloadGuardTest {

    private static String readNativeDownload() throws IOException {
        Path path = Paths.get("src/main/java/dev/markus/dsh/downloads/NativeDownload.java");
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/java/dev/markus/dsh/downloads/NativeDownload.java");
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
    public void blobStartAndFinishRegisterActiveTemp() throws IOException {
        String source = readNativeDownload();
        String start = region(source, "public synchronized boolean startBlob(",
                "public synchronized boolean appendBlob(");
        assertTrue("início da sessão registra o temporário",
                start.contains("ActiveTempRegistry.register("));
        String finish = region(source, "public boolean finishBlob(",
                "public synchronized void cancelBlob(");
        assertTrue("fase de cópia registra o temporário",
                finish.contains("ActiveTempRegistry.register("));
    }

    @Test
    public void copyEndFailureAndDisposeClearActiveTemp() throws IOException {
        String source = readNativeDownload();
        String finish = region(source, "public boolean finishBlob(",
                "public synchronized void cancelBlob(");
        assertTrue("fim da cópia e rejeições limpam o registro",
                finish.contains("ActiveTempRegistry.clear("));
        String dispose = region(source, "private void dispose(Session session)",
                "private static void copy(");
        assertTrue("descarte da sessão limpa o registro",
                dispose.contains("ActiveTempRegistry.clear("));
    }

    @Test
    public void orphanCleanupConsultsProcessRegistry() throws IOException {
        String source = readNativeDownload();
        String cleanup = region(source, "private void cleanupOrphanTemps()",
                "private boolean isActiveTempLocked(");
        assertTrue("limpeza usa a checagem de temporário ativo",
                cleanup.contains("isActiveTempLocked(file, name)"));
        String activeCheck = region(source, "private boolean isActiveTempLocked(",
                "private Uri saveFinished(");
        assertTrue("checagem consulta o registro do processo além da instância",
                activeCheck.contains("ActiveTempRegistry.isActive("));
    }

    @Test
    public void startingAgainCannotReuseTokenStillBeingCopied() throws IOException {
        String source = readNativeDownload();
        String start = region(source, "public synchronized boolean startBlob(",
                "public synchronized boolean appendBlob(");
        assertTrue(start.contains("finishingTemps.contains(token + \".tmp\")"));
    }
}
