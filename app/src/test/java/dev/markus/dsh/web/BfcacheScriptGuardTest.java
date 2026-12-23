package dev.markus.dsh.web;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.Test;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Guardas da restauração de página pelo BFCache e da limpeza de listeners e
 * estado nos scripts injetados.
 */
public class BfcacheScriptGuardTest {

    private static String raw(String name) throws IOException {
        Path path = Paths.get("src/main/res/raw/" + name);
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/res/raw/" + name);
        }
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    private static String source(String relative) throws IOException {
        Path path = Paths.get("src/main/" + relative);
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/" + relative);
        }
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    private static String region(String text, String start, String end) {
        int from = text.indexOf(start);
        int to = text.indexOf(end, from);
        assertTrue("marcador ausente: " + start, from >= 0);
        assertTrue("fim ausente: " + end, to > from);
        return text.substring(from, to);
    }

    @Test
    public void panelStateResetsDedupAndResendsAfterBfcache() throws IOException {
        String js = raw("panel_state.js");
        String hide = region(js, "window.addEventListener('pagehide'", "var initialRightState");
        assertTrue(hide.contains("last = '00';"));
        assertTrue(js.contains("window.addEventListener('pageshow'"));
        assertTrue(js.contains("event.persisted"));
        assertTrue(region(js, "window.addEventListener('pageshow'",
                "var initialRightState").contains("report(true, rightState)"));
    }

    @Test
    public void notifyDismissesCardsOnPageHideAndRescansOnBfcache() throws IOException {
        String js = raw("notify.js");
        String hide = region(js, "window.addEventListener('pagehide'", "window.__dshNotifyHooks = true;");
        assertTrue(hide.contains("dismiss('approval')"));
        assertTrue(hide.contains("dismiss('question')"));
        assertTrue(hide.contains("dismiss('plan')"));
        assertTrue(hide.contains("lastApproval = null;"));
        assertTrue(hide.contains("lastQuestion = null;"));
        assertTrue(hide.contains("lastPlan = null;"));
        assertTrue(js.contains("event.persisted"));
        assertTrue(js.contains("scan();"));
    }

    @Test
    public void muteLifecycleListenersAreInstalledOnceAndVolumeIsNotForced() throws IOException {
        String js = raw("mute.js");
        assertTrue(js.contains("window.__dshMuteLifecycle"));
        String unmute = region(js, "function unmuteElement(", "function eachMedia(");
        assertFalse(unmute.contains("el.volume = 1"));
    }

    @Test
    public void voiceDisconnectsObserverOnPageHide() throws IOException {
        String js = raw("voice.js");
        String hide = region(js, "window.addEventListener('pagehide'", "function updateButtonLabel()");
        assertTrue(hide.contains("observer.disconnect();"));
        assertTrue(hide.contains("observing = false;"));
        assertTrue(js.contains("event.persisted"));
    }

    @Test
    public void shareChunkValidatesOverflowBeforeMutatingState() throws IOException {
        String java = source("java/dev/markus/dsh/web/PageScripts.java");
        String chunk = region(java, "public void appendShareFileChunk(",
                "public void attachSharedFiles(");
        int check = chunk.indexOf("f.received+bytes.length>f.size");
        assertTrue("cabe checar estouro antes de gravar o bloco", check >= 0);
        assertTrue(check < chunk.indexOf("f.parts.push(bytes)"));
    }
}
