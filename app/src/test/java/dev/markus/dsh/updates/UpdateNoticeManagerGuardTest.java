package dev.markus.dsh.updates;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.Test;
import static org.junit.Assert.assertTrue;

public class UpdateNoticeManagerGuardTest {

    private static String readManager() throws IOException {
        Path path = Paths.get(
                "src/main/java/dev/markus/dsh/updates/UpdateNoticeManager.java");
        if (!Files.exists(path)) {
            path = Paths.get(
                    "app/src/main/java/dev/markus/dsh/updates/UpdateNoticeManager.java");
        }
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
    public void manualRecordsResetAttemptTimerInsideLock() throws IOException {
        String manager = readManager();
        for (String method : new String[]{
                "static void recordUpdateAvailable(Context context, UpdateRelease release)",
                "static void recordUpToDate(Context context)"}) {
            String block = region(manager, method, method.contains("Available")
                    ? "static void recordUpToDate(" : "private static void clearObsolete(");
            int lock = block.indexOf("synchronized (LOCK)");
            int reset = block.indexOf("lastAttemptMs = 0L;", lock);
            assertTrue(method + " sem reset sob LOCK", lock >= 0 && reset > lock);
        }
    }
}
