package dev.markus.dsh.web;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ScriptBehaviorTest {

    private static String raw(String name) throws IOException {
        Path path = Paths.get("src/main/res/raw/" + name);
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/res/raw/" + name);
        }
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    @Test
    public void notifyThrottlesMutationBurstsWithoutDroppingTheTail() throws IOException {
        String js = raw("notify.js");
        assertTrue(js.contains("function scheduleScan"));
        assertTrue(js.contains("SCAN_INTERVAL_MS = 200"));
        assertTrue(js.contains("function runScan"));
        assertTrue(js.contains("scanPending"));
        assertTrue(js.contains("lastScanAt"));
        assertTrue(js.contains("setTimeout"));
        assertTrue(js.contains("new MutationObserver(scheduleScan)"));
        assertFalse(js.contains("new MutationObserver(scan)"));
        int start = js.indexOf("function scheduleScan()");
        int end = js.indexOf("try {", start);
        assertTrue(start >= 0 && end > start);
        String schedule = js.substring(start, end);
        assertFalse(schedule.contains("clearTimeout"));
        assertTrue(schedule.contains("if (scanTimer === null)"));
        assertTrue(js.contains("post('turn'"));
        assertTrue(js.contains("haptic(1)"));
        assertTrue(js.contains("bridge.sessionState(active)"));
    }

    @Test
    public void voiceDebouncesObserverRepaints() throws IOException {
        String js = raw("voice.js");
        assertTrue(js.contains("function scheduleEnsureButton"));
        assertTrue(js.contains("200"));
        assertTrue(js.contains("setTimeout"));
        assertTrue(js.contains("clearTimeout"));
        assertFalse(js.contains("new MutationObserver(function"));
    }

    @Test
    public void injectedUiCopyComesFromResources() throws IOException {
        String notifyJs = raw("notify.js");
        assertFalse(notifyJs.contains("O DSH pede"));
        assertFalse(notifyJs.contains("Abra o DSH"));
        String voiceJs = raw("voice.js");
        assertFalse(voiceJs.contains("Ditar mensagem"));
    }

    @Test
    public void downloadSendsBlobInThreeByteAlignedChunks() throws IOException {
        String js = raw("download.js");
        assertTrue(js.contains("MAX_BYTES = 100 * 1024 * 1024"));
        assertTrue(js.contains("CHUNK_BYTES = 96 * 1024"));
        assertTrue(js.contains("blobToBase64(part)"));
        assertTrue(js.contains("blob.slice("));
        assertTrue(js.contains("downloadChunk"));
        assertTrue(js.contains("downloadFinish"));
        assertTrue(js.contains("downloadFailed"));
        assertFalse(js.contains("blobToBase64(blob)"));
        assertFalse(js.contains("readAsDataURL(blob)"));
    }

    @Test
    public void muteRoutesWebAudioGainsAndKeepsThemInSync() throws IOException {
        String js = raw("mute.js");
        assertTrue(js.contains("window.__dshSyncAudioGains"));
        assertTrue(js.contains("WeakRef"));
        assertTrue(js.contains("deref"));
        assertTrue(js.contains("destination === this.context.destination"));
        assertFalse(js.contains("window.__dshMuted && destination"));
        assertTrue(js.contains("window.__dshMuted ? 0 : 1"));
        assertTrue(js.contains("window.__dshSyncAudioGains();"));
        assertTrue(js.contains("MutationObserver"));
        assertTrue(js.contains("audio,video"));
    }
}
