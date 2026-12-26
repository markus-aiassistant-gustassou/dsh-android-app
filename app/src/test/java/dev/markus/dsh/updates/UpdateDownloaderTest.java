package dev.markus.dsh.updates;

import org.junit.Test;
import static org.junit.Assert.assertEquals;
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
    public void absoluteCeilingIs150MiB() {
        assertEquals(150L * 1024L * 1024L, UpdateDownloader.MAX_APK_BYTES);
        assertFalse(UpdateDownloader.exceedsSizeLimit(
                UpdateDownloader.MAX_APK_BYTES, 0L));
        assertTrue(UpdateDownloader.exceedsSizeLimit(
                UpdateDownloader.MAX_APK_BYTES + 1L, 0L));
    }

    @Test
    public void declaredSizeIsAnEarlierCeilingWhenKnown() {
        assertFalse(UpdateDownloader.exceedsSizeLimit(100L, 100L));
        assertTrue(UpdateDownloader.exceedsSizeLimit(101L, 100L));
        assertFalse(UpdateDownloader.exceedsSizeLimit(100L, 0L));
        assertFalse(UpdateDownloader.exceedsSizeLimit(100L, -1L));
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
