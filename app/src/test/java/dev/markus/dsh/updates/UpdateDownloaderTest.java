package dev.markus.dsh.updates;

import org.junit.Test;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

public class UpdateDownloaderTest {

    @Test
    public void eachAttemptGetsAUniqueSanitizedFileName() {
        String first = UpdateDownloader.fileName("0.38.8", 100L);
        String second = UpdateDownloader.fileName("0.38.8", 101L);
        assertNotEquals(first, second);
        assertTrue(first.startsWith("dsh-update-0.38.8-"));
        assertTrue(first.endsWith(".apk"));
        assertFalse(UpdateDownloader.fileName("../../fora", 1L).contains("/"));
        assertFalse(UpdateDownloader.fileName("../../fora", 1L).contains("\\"));
    }

    @Test
    public void cleanupOnlyRemovesStaleFiles() {
        long now = 1_800_000_000_000L;
        assertTrue(UpdateDownloader.isStale(0L, now));
        assertTrue(UpdateDownloader.isStale(
                now - UpdateDownloader.STALE_UPDATE_MS, now));
        assertFalse(UpdateDownloader.isStale(
                now - UpdateDownloader.STALE_UPDATE_MS + 1L, now));
        assertFalse(UpdateDownloader.isStale(now + 1000L, now));
    }
}
