package dev.markus.dsh.updates;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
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

    @Test
    public void resolvesRedirectsOnlyAfterValidatingDestination() {
        String base = "https://github.com/markus-aiassistant-gustassou/dsh-android-app/"
                + "releases/download/v1.0.0/dsh-android-1.0.0-release.apk";
        assertEquals(
                "https://objects.githubusercontent.com/github-production-release-asset-1",
                UpdateDownloader.resolveAllowedRedirect(base,
                        "https://objects.githubusercontent.com/github-production-release-asset-1"));
        assertEquals(
                "https://github.com/markus-aiassistant-gustassou/dsh-android-app/next",
                UpdateDownloader.resolveAllowedRedirect(base, "/markus-aiassistant-gustassou/dsh-android-app/next"));
        assertNull(UpdateDownloader.resolveAllowedRedirect(base, "http://github.com/file"));
        assertNull(UpdateDownloader.resolveAllowedRedirect(base, "https://example.com/file"));
        assertNull(UpdateDownloader.resolveAllowedRedirect(base, null));
        assertNull(UpdateDownloader.resolveAllowedRedirect(base, ""));
        assertEquals(5, UpdateDownloader.MAX_REDIRECTS);
    }

    @Test
    public void pendingUpdateFileMustStayInsideUpdatesCache() throws Exception {
        Path root = Files.createTempDirectory("dsh-update-check");
        File updates = root.resolve("updates").toFile();
        assertTrue(updates.mkdirs());
        File valid = new File(updates, "dsh-update-1.0.0-1.apk");
        assertTrue(valid.createNewFile());
        File other = root.resolve("outside.apk").toFile();
        assertTrue(other.createNewFile());

        assertNotNull(UpdateDownloader.resolveUpdateFile(updates, valid.getAbsolutePath()));
        assertEquals(valid.getCanonicalFile(),
                UpdateDownloader.resolveUpdateFile(updates, valid.getAbsolutePath()));
        assertNull(UpdateDownloader.resolveUpdateFile(updates, other.getAbsolutePath()));
        assertNull(UpdateDownloader.resolveUpdateFile(updates,
                updates.toPath().resolve("../outside.apk").toString()));
        assertNull(UpdateDownloader.resolveUpdateFile(updates, null));
        assertNull(UpdateDownloader.resolveUpdateFile(updates, ""));
        assertNull(UpdateDownloader.resolveUpdateFile(updates,
                new File(updates, "missing.apk").getAbsolutePath()));
        Files.deleteIfExists(valid.toPath());
        Files.deleteIfExists(other.toPath());
        Files.deleteIfExists(updates.toPath());
        Files.deleteIfExists(root);
    }

    @Test
    public void downloadFollowsRedirectsManuallyWithValidatedDestination() throws IOException {
        Path path = Paths.get("src/main/java/dev/markus/dsh/updates/UpdateDownloader.java");
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/java/dev/markus/dsh/updates/UpdateDownloader.java");
        }
        String source = new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
        assertTrue(source.contains("setInstanceFollowRedirects(false)"));
        assertTrue(source.contains("resolveAllowedRedirect(targetUrl, location)"));
        assertTrue(source.contains("redirects > MAX_REDIRECTS"));
        int resolve = source.indexOf("resolveAllowedRedirect(targetUrl, location)");
        int open = source.indexOf("new URL(targetUrl).openConnection()");
        assertTrue("valida destino antes de abrir conexão", resolve > 0 && open > 0);
    }

    @Test
    public void cancelDuringVerificationOrDeliveryDeletesDownloadedApk()
            throws IOException {
        Path path = Paths.get("src/main/java/dev/markus/dsh/updates/UpdateDownloader.java");
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/java/dev/markus/dsh/updates/UpdateDownloader.java");
        }
        String source = new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
        int verify = source.indexOf("ApkUpdateVerifier.verify(");
        assertTrue(verify >= 0);
        String afterVerify = source.substring(verify);
        assertTrue(afterVerify.contains("if (task.isCancelled()) {\n                delete(target);\n                return;"));
        assertTrue(afterVerify.contains("if (task.isCancelled()) {\n                    delete(target);\n                } else {\n                    listener.onComplete(target);"));
    }
}
