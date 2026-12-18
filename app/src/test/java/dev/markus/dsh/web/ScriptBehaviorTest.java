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

    private static String javaSource(String name) throws IOException {
        Path path = Paths.get("src/main/java/dev/markus/dsh/web/" + name);
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/java/dev/markus/dsh/web/" + name);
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
        int hooks = js.indexOf("window.__dshNotifyHooks = true");
        int observe = js.indexOf("new MutationObserver(scheduleScan).observe");
        assertTrue(hooks > observe);
        int start = js.indexOf("function scheduleScan()");
        int end = js.indexOf("try {", start);
        assertTrue(start >= 0 && end > start);
        String schedule = js.substring(start, end);
        assertFalse(schedule.contains("clearTimeout"));
        assertTrue(schedule.contains("if (scanTimer === null)"));
        assertTrue(js.contains("post('turn'"));
        assertTrue(js.contains("haptic(1)"));
        assertTrue(js.contains("type: 'sessionState'"));
        assertTrue(js.contains("window.DSHNotify.postMessage"));
        int pagehide = js.indexOf("window.addEventListener('pagehide'");
        assertTrue(pagehide >= 0);
        assertTrue(js.substring(pagehide).contains("clearTimeout(scanTimer)"));
        assertTrue(js.substring(pagehide).contains("type: 'sessionState'"));
        assertTrue(js.substring(pagehide).contains("active: false"));
    }

    @Test
    public void voiceDebouncesObserverRepaints() throws IOException {
        String js = raw("voice.js");
        assertTrue(js.contains("function scheduleEnsureButton"));
        assertTrue(js.contains("200"));
        assertTrue(js.contains("setTimeout"));
        assertTrue(js.contains("clearTimeout"));
        assertFalse(js.contains("new MutationObserver(function"));
        assertTrue(js.contains("var observing = false"));
        assertTrue(js.contains("if (!observing)"));
        assertTrue(js.contains("observer.disconnect()"));
        int setEnabled = js.indexOf("setEnabled: function");
        int observe = js.indexOf("observer.observe");
        assertTrue(setEnabled >= 0 && observe > setEnabled);
        int schedule = js.indexOf("function scheduleEnsureButton()");
        int scheduleEnd = js.indexOf("var observer", schedule);
        assertTrue(schedule >= 0 && scheduleEnd > schedule);
        String body = js.substring(schedule, scheduleEnd);
        assertTrue(body.contains("if (!enabled || document.getElementById(buttonId))"));
        int pagehide = js.indexOf("window.addEventListener('pagehide'");
        assertTrue(pagehide >= 0);
        assertTrue(js.substring(pagehide).contains("clearTimeout(ensureTimer)"));
    }

    @Test
    public void promptLibraryOnlyAsksAndroidToOpenTheMenu() throws IOException {
        String js = raw("prompts.js");
        assertTrue(js.contains("window.__dshPrompts"));
        assertTrue(js.contains("[data-composer-seat]"));
        assertTrue(js.contains("[data-slot=\"conversation.input.left\"]"));
        assertTrue(js.contains("type: 'openPromptLibrary'"));
        assertTrue(js.contains("window.DSHNotify.postMessage"));
        assertFalse(js.contains("insertText"));
        assertFalse(js.contains("Rode os testes"));
        assertFalse(js.contains("execCommand"));
        assertTrue(js.contains("observer.disconnect()"));
        assertTrue(js.contains("removeButton()"));
        assertTrue(js.contains("clearTimeout(ensureTimer)"));
        assertTrue(js.contains("pagehide"));
    }

    @Test
    public void promptLibraryBuildsAccessibleDshMenuAndNeverReceivesPromptText()
            throws IOException {
        String js = raw("prompts.js");
        assertTrue(js.contains("card.setAttribute('role', 'menu')"));
        assertTrue(js.contains("button.setAttribute('role', 'menuitem')"));
        assertTrue(js.contains("aria-expanded"));
        assertTrue(js.contains("aria-haspopup"));
        assertTrue(js.contains("var(--dsw-radius-lg, 16px)"));
        assertTrue(js.contains("var(--dsw-menu-surface-fill, Canvas)"));
        assertTrue(js.contains("var(--dsw-elevation-prominent"));
        assertTrue(js.contains("promptLibrarySelect"));
        assertTrue(js.contains("promptLibraryAction"));
        assertTrue(js.contains("promptLibraryDismissed"));
        assertTrue(js.contains("entries.push({ id: entry.id, name: entry.name })"));
        assertFalse(js.contains("entry.text"));
        assertFalse(js.contains("text: source"));
        assertTrue(js.contains("window.visualViewport"));
        assertTrue(js.contains("pointerdown"));
        assertTrue(js.contains("Escape"));
        assertTrue(js.contains("data-dsh-prompts-menu"));
        assertTrue(js.contains("window.__dshPrompts"));
        assertTrue(js.contains("setMenu: setMenu"));
    }

    @Test
    public void injectedUiCopyComesFromResources() throws IOException {
        String notifyJs = raw("notify.js");
        assertFalse(notifyJs.contains("O DSH pede"));
        assertFalse(notifyJs.contains("Abra o DSH"));
        String voiceJs = raw("voice.js");
        assertFalse(voiceJs.contains("Ditar mensagem"));
        String promptsJs = raw("prompts.js");
        assertFalse(promptsJs.contains("Add prompt"));
        assertFalse(promptsJs.contains("Remove prompt"));
        assertFalse(promptsJs.contains("No prompts saved"));
        assertFalse(promptsJs.contains("Prompt library"));
        assertFalse(promptsJs.contains("Voltar"));
        assertFalse(promptsJs.contains("Prompt 1"));
    }

    @Test
    public void promptInsertionPreservesMultiLineTextWithoutInsertLineBreak()
            throws IOException {
        String source = javaSource("PageScripts.java");
        assertTrue(source.contains("text.split("));
        assertTrue(source.contains("lines[i].length>0"));
        assertTrue(source.contains("shiftKey:true"));
        assertTrue(source.contains("el.dispatchEvent(synthetic)"));
        assertFalse(source.contains("insertLineBreak"));
    }

    @Test
    public void promptMenuPreservesKeyboardAndFocusUntilAChoiceIsMade()
            throws IOException {
        String js = raw("prompts.js");
        assertTrue(js.contains("button.addEventListener('pointerdown'"));
        assertTrue(js.contains("pressHadFocus = isComposerFocused()"));
        assertTrue(js.contains("hadFocus && !isComposerFocused()"));
        assertTrue(js.contains("if (!input || focused)"));
        assertTrue(js.contains("setTimeout(function ()"));
        assertTrue(js.contains("}, 300);"));
        String scripts = javaSource("PageScripts.java");
        assertFalse(scripts.contains("focusComposer"));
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
        assertTrue(js.contains("too_large"));
        assertTrue(js.contains("failure.reason"));
        assertFalse(js.contains("blobToBase64(blob)"));
        assertFalse(js.contains("readAsDataURL(blob)"));
        assertTrue(js.contains("REQUEST_TIMEOUT_MS = 15000"));
        assertTrue(js.contains("clearTimeout"));
        assertTrue(js.contains("tempo esgotado"));
        int pagehide = js.indexOf("window.addEventListener('pagehide'");
        assertTrue(pagehide >= 0);
        assertTrue(js.substring(pagehide).contains("settle("));
        assertTrue(js.contains("function settle("));
        assertTrue(js.contains("clearTimeout(entry.timer)"));
    }

    @Test
    public void injectedScriptsUseJsonWebMessageBridge() throws IOException {
        String notify = raw("notify.js");
        assertTrue(notify.contains("window.DSHNotify.postMessage"));
        assertTrue(notify.contains("type: 'post'"));
        assertTrue(notify.contains("type: 'dismiss'"));
        assertTrue(notify.contains("type: 'haptic'"));
        assertFalse(notify.contains("bridge.post("));
        assertFalse(notify.contains("bridge.dismiss("));
        assertFalse(notify.contains("bridge.haptic("));

        String panel = raw("panel_state.js");
        assertTrue(panel.contains("window.DSHNotify.postMessage"));
        assertTrue(panel.contains("type: 'panelState'"));
        assertTrue(panel.contains("type: 'pageBackAvailable'"));
        assertTrue(panel.contains("type: 'sidebarChatOpen'"));
        assertTrue(panel.contains("type: 'horizontalScroll'"));
        assertFalse(panel.contains("window.DSHNotify.panelState("));
        assertFalse(panel.contains("window.DSHNotify.pageBackAvailable("));
        assertFalse(panel.contains("window.DSHNotify.sidebarChatOpen("));
        assertFalse(panel.contains("window.DSHNotify.horizontalScroll("));

        String voice = raw("voice.js");
        assertTrue(voice.contains("window.DSHNotify.postMessage"));
        assertTrue(voice.contains("type: 'startVoice'"));
        assertFalse(voice.contains("window.DSHNotify.startVoice("));

        String download = raw("download.js");
        assertTrue(download.contains("window.DSHNotify.postMessage"));
        assertTrue(download.contains("window.DSHNotify.onmessage"));
        assertTrue(download.contains("reqId"));
        assertTrue(download.contains("type: 'downloadStart'"));
        assertTrue(download.contains("type: 'downloadChunk'"));
        assertTrue(download.contains("type: 'downloadFinish'"));
        assertTrue(download.contains("type: 'downloadCancel'"));
        assertTrue(download.contains("type: 'downloadFailed'"));
        assertTrue(download.contains("type: 'downloadName'"));
        assertFalse(download.contains("bridge.downloadStart("));
        assertFalse(download.contains("bridge.downloadChunk("));
        assertFalse(download.contains("bridge.downloadFinish("));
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
        assertFalse(js.contains("MutationObserver"));
        assertTrue(js.contains("audio,video"));
        assertFalse(js.contains("window.__dshSyncMuteObserver"));
        assertFalse(js.contains("getElementsByTagName"));
        assertTrue(js.contains("addEventListener('play'"));
        assertTrue(js.contains("removeEventListener('play'"));
        assertTrue(js.contains("pageshow"));
        assertTrue(js.contains("window.__dshMutePlayHook = false"));
        int installPlayHook = js.indexOf("function installPlayHook");
        int pageshow = js.indexOf("addEventListener('pageshow'");
        assertTrue(installPlayHook >= 0);
        assertTrue(pageshow > installPlayHook);
        assertTrue(js.contains("pagehide"));
        assertTrue(js.contains("window.__dshMutePlayHook"));
        assertFalse(js.contains("MEDIA_REFRESH_MS"));
    }
}
