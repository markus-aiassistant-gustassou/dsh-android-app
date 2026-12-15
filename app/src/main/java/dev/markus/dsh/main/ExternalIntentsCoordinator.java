package dev.markus.dsh.main;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.speech.RecognizerIntent;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import java.util.ArrayList;
import dev.markus.dsh.R;
import dev.markus.dsh.config.AppModules;
import dev.markus.dsh.config.ModuleId;
import dev.markus.dsh.integrations.AppShortcuts;
import dev.markus.dsh.integrations.VoiceRules;
import dev.markus.dsh.notifications.NotificationCenter;
import dev.markus.dsh.notifications.NotificationRules;
import dev.markus.dsh.web.PageScripts;

/**
 * Intenções externas da tela principal: compartilhamento, atalhos, respostas
 * de aprovação, voz e seleção de arquivos do WebView.
 */
final class ExternalIntentsCoordinator {

    interface Host {
        WebView webView();

        PageScripts pageScripts();

        boolean isPageLoaded();

        boolean isRendererGone();

        boolean isSameServer(Uri uri);

        boolean isActivityResumed();

        boolean isNotifyServiceStarted();

        void openSettings();

        void reloadPage();

        void toast(String message);
    }

    private static final int REQ_FILE = 1001;
    private static final int REQ_VOICE = 1005;

    private final Activity activity;
    private final Host host;
    private String pendingShareText;
    private String pendingShortcut;
    private String pendingApprovalId;
    private String pendingApprovalDecision;
    private final WebActionRetrier shareRetrier = new WebActionRetrier();
    private final WebActionRetrier approvalRetrier = new WebActionRetrier();
    private ValueCallback<Uri[]> fileCallback;

    ExternalIntentsCoordinator(Activity activity, Host host) {
        this.activity = activity;
        this.host = host;
    }

    void captureIntent(Intent intent) {
        if (intent == null) {
            return;
        }
        String action = intent.getAction();
        if (Intent.ACTION_SEND.equals(action)) {
            CharSequence text = intent.getCharSequenceExtra(Intent.EXTRA_TEXT);
            if (text != null) {
                String value = text.toString();
                if (!value.trim().isEmpty()) {
                    pendingShareText = value;
                }
            }
            return;
        }
        if (AppShortcuts.ACTION_RELOAD.equals(action)
                || AppShortcuts.ACTION_SETTINGS.equals(action)) {
            pendingShortcut = action;
        }
    }

    void applyPendingShortcut() {
        if (pendingShortcut == null || host.webView() == null) {
            return;
        }
        String action = pendingShortcut;
        if (AppShortcuts.ACTION_SETTINGS.equals(action)) {
            pendingShortcut = null;
            host.openSettings();
        } else if (AppShortcuts.ACTION_RELOAD.equals(action) && host.isPageLoaded()) {
            pendingShortcut = null;
            host.reloadPage();
        }
    }

    void applyPendingShare() {
        WebView web = host.webView();
        PageScripts pageScripts = host.pageScripts();
        if (pendingShareText == null || web == null || pageScripts == null
                || shareRetrier.isScheduled()) {
            return;
        }
        String currentUrl = web.getUrl();
        if (!host.isPageLoaded() || currentUrl == null || currentUrl.isEmpty()) {
            return;
        }
        boolean sameServer;
        try {
            sameServer = host.isSameServer(Uri.parse(currentUrl));
        } catch (RuntimeException error) {
            sameServer = false;
        }
        if (!sameServer) {
            return;
        }
        final String shared = pendingShareText;
        shareRetrier.run(callback -> pageScripts.insertShareText(shared, callback),
                new WebActionRetrier.Callback() {
                    @Override
                    public void onOk() {
                        if (shared.equals(pendingShareText)) {
                            pendingShareText = null;
                        }
                    }

                    @Override
                    public void onFailed() {
                        if (shared.equals(pendingShareText)) {
                            copyShareAndClear();
                        }
                    }
                });
    }

    private void copyShareAndClear() {
        String text = pendingShareText;
        pendingShareText = null;
        if (text == null) {
            return;
        }
        ClipboardManager clipboard = (ClipboardManager) activity.getSystemService(
                Context.CLIPBOARD_SERVICE);
        if (clipboard != null) {
            clipboard.setPrimaryClip(ClipData.newPlainText("DSH", text));
        }
        host.toast(activity.getString(R.string.toast_share_copied));
    }

    void applyApprovalAction(String id, String decision) {
        WebView web = host.webView();
        PageScripts pageScripts = host.pageScripts();
        if (web == null || pageScripts == null || host.isRendererGone()) {
            NotificationCenter.actionFailed(activity);
            return;
        }
        String currentUrl = web.getUrl();
        if (!host.isPageLoaded() || currentUrl == null || currentUrl.isEmpty()) {
            pendingApprovalId = id;
            pendingApprovalDecision = decision;
            return;
        }
        boolean sameServer;
        try {
            sameServer = host.isSameServer(Uri.parse(currentUrl));
        } catch (RuntimeException error) {
            sameServer = false;
        }
        if (!sameServer) {
            pendingApprovalId = null;
            pendingApprovalDecision = null;
            NotificationCenter.actionFailed(activity);
            return;
        }
        int index = NotificationRules.approvalButtonIndex(decision);
        if (index < 0) {
            return;
        }
        pendingApprovalId = id;
        pendingApprovalDecision = decision;
        final boolean resumeForApproval = !host.isActivityResumed()
                && !host.isNotifyServiceStarted();
        if (resumeForApproval) {
            web.onResume();
        }
        approvalRetrier.run(callback -> pageScripts.clickApprovalButton(id, index, callback),
                new WebActionRetrier.Callback() {
                    @Override
                    public void onOk() {
                        pendingApprovalId = null;
                        pendingApprovalDecision = null;
                        pauseWebIfStillBackground(resumeForApproval);
                    }

                    @Override
                    public void onFailed() {
                        pendingApprovalId = null;
                        pendingApprovalDecision = null;
                        NotificationCenter.actionFailed(activity);
                        pauseWebIfStillBackground(resumeForApproval);
                    }
                });
    }

    private void pauseWebIfStillBackground(boolean resumeForApproval) {
        WebView web = host.webView();
        if (resumeForApproval && web != null
                && !host.isActivityResumed()
                && !host.isNotifyServiceStarted()) {
            web.onPause();
        }
    }

    void applyPendingApproval() {
        if (pendingApprovalId == null || pendingApprovalDecision == null
                || approvalRetrier.isScheduled()) {
            return;
        }
        if (host.webView() == null || host.isRendererGone()) {
            pendingApprovalId = null;
            pendingApprovalDecision = null;
            NotificationCenter.actionFailed(activity);
            return;
        }
        applyApprovalAction(pendingApprovalId, pendingApprovalDecision);
    }

    void onMainFrameError() {
        if (pendingShareText != null) {
            copyShareAndClear();
        }
        if (pendingApprovalId != null) {
            pendingApprovalId = null;
            pendingApprovalDecision = null;
            NotificationCenter.actionFailed(activity);
        }
    }

    void startVoiceInput() {
        if (host.webView() == null
                || !AppModules.isEnabled(activity, ModuleId.VOICE_INPUT)) {
            return;
        }
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR");
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "pt-BR");
        intent.putExtra(RecognizerIntent.EXTRA_PROMPT,
                activity.getString(R.string.voice_prompt));
        if (intent.resolveActivity(activity.getPackageManager()) == null) {
            host.toast(activity.getString(R.string.voice_unavailable));
            return;
        }
        try {
            activity.startActivityForResult(intent, REQ_VOICE);
        } catch (Exception error) {
            host.toast(activity.getString(R.string.voice_unavailable));
        }
    }

    private void handleVoiceResult(int resultCode, Intent data) {
        if (resultCode != Activity.RESULT_OK || data == null) {
            return;
        }
        ArrayList<String> results =
                data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
        String text = VoiceRules.firstResult(results);
        if (text.isEmpty()) {
            return;
        }
        WebView web = host.webView();
        PageScripts pageScripts = host.pageScripts();
        if (web == null || pageScripts == null || !host.isPageLoaded()
                || !AppModules.isEnabled(activity, ModuleId.VOICE_INPUT)) {
            host.toast(activity.getString(R.string.voice_failed));
            return;
        }
        pageScripts.insertShareText(text, value -> {
            if (!"\"ok\"".equals(value)) {
                host.toast(activity.getString(R.string.voice_failed));
            }
        });
    }

    boolean openFileChooser(ValueCallback<Uri[]> callback,
                            WebChromeClient.FileChooserParams params) {
        if (fileCallback != null) {
            fileCallback.onReceiveValue(null);
        }
        fileCallback = callback;
        try {
            activity.startActivityForResult(params.createIntent(), REQ_FILE);
        } catch (Exception e) {
            fileCallback = null;
            return false;
        }
        return true;
    }

    boolean onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode == REQ_FILE) {
            if (fileCallback != null) {
                fileCallback.onReceiveValue(
                        WebChromeClient.FileChooserParams.parseResult(resultCode, data));
                fileCallback = null;
            }
            return true;
        }
        if (requestCode == REQ_VOICE) {
            handleVoiceResult(resultCode, data);
            return true;
        }
        return false;
    }

    void shutdown() {
        shareRetrier.cancel();
        approvalRetrier.cancel();
    }
}
