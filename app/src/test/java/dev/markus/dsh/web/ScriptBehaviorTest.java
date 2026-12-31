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

    private static String mainSource(String relative) throws IOException {
        Path path = Paths.get("src/main/" + relative);
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/" + relative);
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
    public void notifySendsChatNameCapturedWhileRunning() throws IOException {
        String js = raw("notify.js");
        assertTrue(js.contains("lastChatName"));
        assertTrue(js.contains("function chatName(runningElement)"));
        assertTrue(js.contains("[data-conversation-header-corner]"));
        assertTrue(js.contains("header[data-window-drag]"));
        assertTrue(js.contains("document.title"));
        assertTrue(js.contains("lastChatName = chatName(runningElement)"));
        assertTrue(js.contains("data-conversation-session"));
        assertTrue(js.contains("runningSession"));
        assertTrue(js.contains("[data-subagent-action]"));
        assertTrue(js.contains("[data-sidebar-chat]"));
        assertTrue(js.contains("chat: chat"));
        assertTrue(js.contains("post('turn'"));
        int running = js.indexOf("function scanRunning()");
        assertTrue(running >= 0);
        String scan = js.substring(running, js.indexOf("function reportActivity()", running));
        assertTrue(scan.contains("lastChatName = ''"));
        int pagehide = js.indexOf("window.addEventListener('pagehide'");
        assertTrue(pagehide >= 0);
        assertTrue(js.substring(pagehide).contains("lastChatName = ''"));
        assertFalse(js.contains("terminou"));
        String bridge = javaSource("DshNotifyBridge.java");
        assertTrue(bridge.contains("string(json, \"chat\")"));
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
    public void injectedUiCopyComesFromResources() throws IOException {
        String notifyJs = raw("notify.js");
        assertFalse(notifyJs.contains("O DSH pede"));
        assertFalse(notifyJs.contains("Abra o DSH"));
        String voiceJs = raw("voice.js");
        assertFalse(voiceJs.contains("Ditar mensagem"));
    }

    @Test
    public void sharedAndVoiceInsertionPreservesMultiLineTextWithoutInsertLineBreak()
            throws IOException {
        String source = javaSource("PageScripts.java");
        assertTrue(source.contains("text.split("));
        assertTrue(source.contains("lines[i].length>0"));
        assertTrue(source.contains("shiftKey:true"));
        assertTrue(source.contains("el.dispatchEvent(synthetic)"));
        assertFalse(source.contains("insertLineBreak"));
    }

    @Test
    public void legacyPromptsAreSentOnceOnlyAfterThePluginAnswers() throws IOException {
        String source = javaSource("PageScripts.java");
        assertTrue(source.contains("migrateLegacyPrompts"));
        assertTrue(source.contains("skill-hub/prompt-library"));
        assertTrue(source.contains("d.version===1"));
        assertTrue(source.contains("Array.isArray(d.prompts)"));
        assertTrue(source.contains("legacyPromptImport"));
        assertFalse(source.contains("__dshPrompts"));
        assertFalse(source.contains("promptLibrarySelect"));
    }

    @Test
    public void downloadSendsBlobInThreeByteAlignedChunks() throws IOException {
        String js = raw("download.js");
        assertTrue(js.contains("MAX_BYTES = 100 * 1024 * 1024"));
        assertTrue(js.contains("CHUNK_BYTES = 258 * 1024"));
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
        assertTrue(panel.contains("type: 'pluginBackState'"));
        assertFalse(panel.contains("window.DSHNotify.panelState("));
        assertFalse(panel.contains("window.DSHNotify.pageBackAvailable("));
        assertFalse(panel.contains("window.DSHNotify.sidebarChatOpen("));
        assertFalse(panel.contains("window.DSHNotify.horizontalScroll("));
        assertFalse(panel.contains("window.DSHNotify.pluginBackState("));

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
        assertFalse(js.contains("this.volume = 0"));
        int installPlayHook = js.indexOf("function installPlayHook");
        int pageshow = js.indexOf("addEventListener('pageshow'");
        assertTrue(installPlayHook >= 0);
        assertTrue(pageshow > installPlayHook);
        assertTrue(js.contains("pagehide"));
        assertTrue(js.contains("window.__dshMutePlayHook"));
        assertFalse(js.contains("MEDIA_REFRESH_MS"));
    }

    @Test
    public void notifyCapturesChatNameOnlyOnTransitionOrWhileEmpty() throws IOException {
        String js = raw("notify.js");
        int running = js.indexOf("function scanRunning()");
        assertTrue(running >= 0);
        String scan = js.substring(running, js.indexOf("function reportActivity()", running));
        int guard = scan.indexOf("if (!running || session !== runningSession)");
        int capture = scan.indexOf("lastChatName = chatName(runningElement)");
        assertTrue("captura fora da transição: " + scan,
                guard >= 0 && capture > guard);
        assertTrue(scan.contains("else if (!lastChatName)"));
    }

    @Test
    public void notifyTurnSuppressedWhenSwitchingConversation() throws IOException {
        String js = raw("notify.js");
        int running = js.indexOf("function scanRunning()");
        assertTrue(running >= 0);
        String scan = js.substring(running, js.indexOf("function reportActivity()", running));
        assertTrue(js.contains("function sessionOf("));
        assertTrue(js.contains("function currentConversationSession("));
        assertTrue(js.contains("[data-conversation-session]"));
        assertTrue(scan.contains("var finishedSession = runningSession;"));
        assertTrue(scan.contains("var activeSession = currentConversationSession();"));
        assertTrue(scan.contains(
                "if (finishedSession && activeSession && finishedSession !== activeSession)"));
        assertFalse(scan.contains("if (finishedSession && finishedSession !== activeSession)"));
        int guard = scan.indexOf("finishedSession !== activeSession");
        int post = scan.indexOf("post('turn'");
        assertTrue("post de turn depois da checagem de sessão", post > guard);
        assertTrue(scan.contains("lastAnswerText(finishedSession)"));
        assertTrue(js.contains("'data-conversation-session'"));
    }

    @Test
    public void replyInsertUsesUniqueAttemptAndClearsStaleState() throws IOException {
        String source = javaSource("PageScripts.java");
        int start = source.indexOf("public void insertReplyAndSend(");
        int end = source.indexOf("public void beginShareSession(", start);
        assertTrue(start >= 0 && end > start);
        String method = source.substring(start, end);
        assertTrue(method.contains("String attemptId"));
        assertTrue(method.contains("attemptId:attemptId"));
        assertTrue(method.contains("state.attemptId!==attemptId"));
        assertTrue(method.contains("text.split("));
        assertTrue(method.contains("shiftKey:true"));
        assertTrue(method.contains("el.dispatchEvent(synthetic)"));
        assertFalse(method.contains("insertLineBreak"));
        assertTrue(source.contains("public void clearReplyInsertState("));
        assertTrue(method.contains("[data-conversation-session]"));
        assertTrue(method.contains("state.session"));
        String coordinator = javaSource("../main/ExternalIntentsCoordinator.java");
        assertTrue(coordinator.contains("insertReplyAndSend(text, attemptId, callback)"));
        assertTrue(coordinator.contains("clearReplyInsertState("));
    }

    @Test
    public void downloadHookHonoursEnabledFlagAndProtectsImmediateBlobRevocation()
            throws IOException {
        String source = javaSource("PageScripts.java");
        int start = source.indexOf("public void applyDownloadHook(");
        int end = source.indexOf("public void applyTouchCss(", start);
        assertTrue(start >= 0 && end > start);
        String method = source.substring(start, end);
        assertTrue(method.contains("window.__dshDownloadEnabled"));
        assertTrue(method.contains("false"));
        String js = raw("download.js");
        assertTrue(js.contains("window.__dshDownloadEnabled === false"));
        assertTrue(js.contains("prefetchBlob"));
        assertTrue(js.contains("consumePrefetchedBlob"));
        int click = js.indexOf("document.addEventListener('click'");
        assertTrue(click >= 0);
        assertTrue(js.substring(click).contains("window.__dshDownloadEnabled === false"));
        assertTrue(js.substring(click).contains("prefetchBlob(href)"));
    }

    @Test
    public void downloadRegistersReplyListenerOnceAndThrowsWhenStartRefused()
            throws IOException {
        String js = raw("download.js");
        assertTrue(js.contains("addEventListener('message', handleReply)"));
        assertTrue(js.contains("replyListenerRegistered"));
        assertTrue(js.contains("throw new Error('início recusado')"));
    }

    @Test
    public void notifyRescansPendingCardsWhenAppLeavesForeground()
            throws IOException {
        String js = raw("notify.js");
        assertTrue(js.contains("function rescanForBackground()"));
        assertTrue(js.contains("window.__dshNotifyRescan = rescanForBackground"));
        assertTrue(js.contains("document.addEventListener('visibilitychange'"));
        String scripts = javaSource("PageScripts.java");
        assertTrue(scripts.contains("public void rescanNotifyForBackground()"));
        assertTrue(scripts.contains("window.__dshNotifyRescan"));
        String main = mainSource("java/dev/markus/dsh/main/MainActivity.java");
        int pause = main.indexOf("protected void onPause()");
        int pauseEnd = main.indexOf("protected void onSaveInstanceState", pause);
        String block = main.substring(pause, pauseEnd);
        int visible = block.indexOf("NotificationCenter.setAppVisible(false)");
        int rescan = block.indexOf("pageScripts.rescanNotifyForBackground()");
        int webPause = block.indexOf("web.onPause()");
        assertTrue("rescan depois de marcar invisível",
                visible >= 0 && rescan > visible);
        assertTrue("rescan antes de pausar o WebView",
                webPause < 0 || rescan < webPause);
    }
}
