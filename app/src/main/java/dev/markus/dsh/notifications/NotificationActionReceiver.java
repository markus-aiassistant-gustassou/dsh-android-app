package dev.markus.dsh.notifications;

import android.app.RemoteInput;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import dev.markus.dsh.config.AppModules;
import dev.markus.dsh.config.ModuleId;
import dev.markus.dsh.main.MainActivityRef;



/**
 * Recebe os botões de autorização da notificação.
 *
 * Só age enquanto a página do DSH ainda está viva no WebView. Quando não está,
 * publica um aviso pedindo para abrir o app em vez de responder por adivinhação.
 */
public class NotificationActionReceiver extends BroadcastReceiver {

    static final String ACTION_APPROVAL = "dev.markus.dsh.action.APPROVAL";
    static final String ACTION_REPLY = "dev.markus.dsh.action.REPLY";
    static final String EXTRA_KIND = "kind";
    static final String EXTRA_ID = "id";
    static final String EXTRA_DECISION = "decision";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) {
            return;
        }
        if (ACTION_REPLY.equals(intent.getAction())) {
            handleReply(context, intent);
            return;
        }
        if (!ACTION_APPROVAL.equals(intent.getAction())) {
            return;
        }
        String kind = intent.getStringExtra(EXTRA_KIND);
        String id = intent.getStringExtra(EXTRA_ID);
        String decision = intent.getStringExtra(EXTRA_DECISION);
        if (!NotificationRules.hasApprovalActions(kind)
                || NotificationRules.approvalButtonIndex(decision) < 0) {
            return;
        }
        if (!AppModules.isEnabled(context, ModuleId.NOTIFICATIONS)
                || !AppModules.isEnabled(context, ModuleId.NOTIFY_ACTIONS)) {
            return;
        }
        if (!NotificationCenter.shouldAttachQuickActions(context)) {
            return;
        }
        if (!MainActivityRef.dispatchApprovalAction(id, decision)) {
            NotificationCenter.actionFailed(context);
            return;
        }
        NotificationCenter.dismiss(context, kind);
    }

    private void handleReply(Context context, Intent intent) {
        String kind = intent.getStringExtra(EXTRA_KIND);
        String id = intent.getStringExtra(EXTRA_ID);
        if (!NotificationRules.hasReplyAction(kind) || id == null || id.isEmpty()) {
            return;
        }
        Bundle results = RemoteInput.getResultsFromIntent(intent);
        CharSequence value = results == null
                ? null : results.getCharSequence(NotificationRules.REMOTE_INPUT_KEY);
        String reply = value == null ? "" : value.toString().trim();
        if (reply.isEmpty()) {
            return;
        }
        if (!AppModules.isEnabled(context, ModuleId.NOTIFICATIONS)
                || !AppModules.isEnabled(context, ModuleId.NOTIFY_ACTIONS)) {
            return;
        }
        if (!NotificationCenter.shouldAttachQuickActions(context)) {
            return;
        }
        if (!MainActivityRef.dispatchReplyAction(kind, id, reply)) {
            NotificationCenter.actionFailed(context);
            return;
        }
        NotificationCenter.dismiss(context, kind);
    }
}
