package dev.markus.dsh;

import android.app.Activity;
import android.webkit.JavascriptInterface;

/**
 * Ponte DSHNotify usada pelos scripts injetados na página.
 */
final class DshNotifyBridge {

    interface Listener {
        void onPost(String kind, String id, String title, String body);
        void onDismiss(String kind);
        void onPanelState(boolean leftOpen, boolean rightOpen);
        void onSessionState(boolean active);
    }

    private final Activity activity;
    private final Listener listener;

    DshNotifyBridge(Activity activity, Listener listener) {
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
    public void sessionState(boolean active) {
        activity.runOnUiThread(() -> listener.onSessionState(active));
    }
}
