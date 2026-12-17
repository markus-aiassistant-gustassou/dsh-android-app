package dev.markus.dsh.web;

import android.app.Activity;
import android.webkit.JavascriptInterface;



/**
 * Ponte DSHNotify usada pelos scripts injetados na página.
 */
public final class DshNotifyBridge {

    public interface Listener {
        void onPost(String kind, String id, String title, String body);
        void onDismiss(String kind);
        void onPanelState(boolean leftOpen, boolean rightOpen);
        void onPageBackAvailable(boolean available);
        void onSidebarChatOpen(boolean open);
        void onSessionState(boolean active);
        void onStartVoice();
        boolean onDownloadStart(String token, String name, String mime, long size);
        boolean onDownloadChunk(String token, String base64);
        boolean onDownloadFinish(String token);
        void onDownloadCancel(String token);
        void onDownloadFailed(String token);
        void onDownloadName(String name);
        void onHorizontalScroll(boolean horizontal);
        void onHaptic(int kind);
    }

    private final Activity activity;
    private final Listener listener;

    public DshNotifyBridge(Activity activity, Listener listener) {
        this.activity = activity;
        this.listener = listener;
    }

    @JavascriptInterface
    public void post(String kind, String id, String title, String body) {
        activity.runOnUiThread(() -> listener.onPost(kind, id, title, body));
    }

    @JavascriptInterface
    public void dismiss(String kind) {
        activity.runOnUiThread(() -> listener.onDismiss(kind));
    }

    @JavascriptInterface
    public void panelState(boolean leftOpen, boolean rightOpen) {
        activity.runOnUiThread(() -> listener.onPanelState(leftOpen, rightOpen));
    }

    @JavascriptInterface
    public void pageBackAvailable(boolean available) {
        activity.runOnUiThread(() -> listener.onPageBackAvailable(available));
    }

    @JavascriptInterface
    public void sidebarChatOpen(boolean open) {
        activity.runOnUiThread(() -> listener.onSidebarChatOpen(open));
    }

    @JavascriptInterface
    public void sessionState(boolean active) {
        activity.runOnUiThread(() -> listener.onSessionState(active));
    }

    @JavascriptInterface
    public void startVoice() {
        activity.runOnUiThread(() -> listener.onStartVoice());
    }

    @JavascriptInterface
    public boolean downloadStart(String token, String name, String mime, double size) {
        return listener.onDownloadStart(token, name, mime, (long) size);
    }

    @JavascriptInterface
    public boolean downloadChunk(String token, String base64) {
        return listener.onDownloadChunk(token, base64);
    }

    @JavascriptInterface
    public boolean downloadFinish(String token) {
        return listener.onDownloadFinish(token);
    }

    @JavascriptInterface
    public void downloadCancel(String token) {
        listener.onDownloadCancel(token);
    }

    @JavascriptInterface
    public void downloadFailed(String token) {
        listener.onDownloadFailed(token);
    }

    @JavascriptInterface
    public void downloadName(String name) {
        listener.onDownloadName(name);
    }

    @JavascriptInterface
    public void horizontalScroll(boolean horizontal) {
        listener.onHorizontalScroll(horizontal);
    }

    @JavascriptInterface
    public void haptic(int kind) {
        activity.runOnUiThread(() -> listener.onHaptic(kind));
    }
}
