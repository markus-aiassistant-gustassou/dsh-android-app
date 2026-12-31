package dev.markus.dsh.main;

import dev.markus.dsh.browser.BrowserPaneRules;
import dev.markus.dsh.web.DshNotifyBridge;

/**
 * Traduz as chamadas da ponte DSHNotify para as ações da tela principal.
 */
final class MainNotifyListener implements DshNotifyBridge.Listener {

    private final MainActivity activity;

    MainNotifyListener(MainActivity activity) {
        this.activity = activity;
    }

    @Override
    public void onPost(String kind, String id, String title, String body, String chat) {
        activity.notifyPost(kind, id, title, body, chat);
    }

    @Override
    public void onDismiss(String kind) {
        activity.bridgeDismiss(kind);
    }

    @Override
    public void onPanelState(boolean leftOpen, boolean rightOpen) {
        activity.notifyPanelState(leftOpen, rightOpen);
    }

    @Override
    public void onPlanHandleDrag(boolean blocked) {
        activity.bridgePlanHandleDrag(blocked);
    }

    @Override
    public void onPageBackAvailable(boolean available) {
        activity.notifyPageBackAvailable(available);
    }

    @Override
    public void onPluginBackState(boolean settingsOpen, boolean pluginPageOpen,
                                   boolean previousSessionAvailable,
                                   boolean swipeAvailable) {
        activity.notifyPluginBackState(settingsOpen, pluginPageOpen,
                previousSessionAvailable, swipeAvailable);
    }

    @Override
    public void onSidebarChatOpen(boolean open) {
        activity.notifySidebarChatOpen(open);
    }

    @Override
    public void onSessionState(boolean active) {
        activity.bridgeSessionState(active);
    }

    @Override
    public void onStartVoice() {
        activity.bridgeStartVoice();
    }

    @Override
    public void onLegacyPromptImport() {
        activity.bridgeLegacyPromptImport();
    }

    @Override
    public boolean onDownloadStart(String token, String name, String mime, long size) {
        return activity.bridgeDownloadStart(token, name, mime, size);
    }

    @Override
    public boolean onDownloadChunk(String token, String base64) {
        return activity.bridgeDownloadChunk(token, base64);
    }

    @Override
    public boolean onDownloadFinish(String token) {
        return activity.bridgeDownloadFinish(token);
    }

    @Override
    public void onDownloadCancel(String token) {
        activity.bridgeDownloadCancel(token);
    }

    @Override
    public void onDownloadFailed(String token, String reason) {
        activity.bridgeDownloadFailed(token, reason);
    }

    @Override
    public void onDownloadName(String name) {
        activity.bridgeDownloadName(name);
    }

    @Override
    public void onHorizontalScroll(boolean horizontal) {
        activity.bridgeHorizontalScroll(horizontal);
    }

    @Override
    public void onHaptic(int kind) {
        activity.bridgeHaptic(kind);
    }

    @Override
    public void onTableFullscreen(boolean open) {
        activity.bridgeTableFullscreen(open);
    }

    @Override
    public void onBrowserPane(String action, String key, String url,
                              double x, double y, double width, double height,
                              double dpr) {
        activity.bridgeBrowserPane(action, key, url,
                new BrowserPaneRules.Frame(x, y, width, height, dpr));
    }
}
