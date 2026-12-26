package dev.markus.dsh.main;

import android.os.SystemClock;

import java.lang.ref.WeakReference;

import dev.markus.dsh.notifications.NotificationRules;

/**
 * Único ponto de acesso global à MainActivity atual. Guarda uma referência
 * fraca e concentra as chamadas que outras telas ou notificações fazem para a
 * tela principal, para que ela não exponha estado estático próprio.
 */
public final class MainActivityRef {

    private static WeakReference<MainActivity> current = new WeakReference<>(null);
    private static final Object PENDING_REPLY_LOCK = new Object();
    private static PendingReply pendingReply;

    public static final class PendingReply {
        public final String kind;
        public final String id;
        public final String text;
        public final long createdAtMs;

        PendingReply(String kind, String id, String text, long createdAtMs) {
            this.kind = kind;
            this.id = id;
            this.text = text;
            this.createdAtMs = createdAtMs;
        }
    }

    private MainActivityRef() {
    }

    public static void attach(MainActivity activity) {
        current = new WeakReference<>(activity);
    }

    public static void detach(MainActivity activity) {
        if (current.get() == activity) {
            current = new WeakReference<>(null);
        }
    }

    public static MainActivity current() {
        return current.get();
    }

    public static void applySettingsLive() {
        MainActivity activity = current();
        if (activity == null) {
            return;
        }
        activity.runOnUiThread(() -> {
            if (activity.webView() != null
                    && !activity.isFinishing() && !activity.isDestroyed()) {
                activity.applySettingsNow();
            }
        });
    }

    public static void reloadActiveAccess(boolean clearCookies) {
        MainActivity activity = current();
        if (activity == null) {
            return;
        }
        activity.runOnUiThread(() -> {
            if (activity.webView() != null
                    && !activity.isFinishing() && !activity.isDestroyed()) {
                activity.reloadActiveAccessFromSettings(clearCookies);
            }
        });
    }

    public static void refreshUpdateBadge() {
        MainActivity activity = current();
        if (activity == null) {
            return;
        }
        activity.runOnUiThread(() -> {
            if (!activity.isFinishing() && !activity.isDestroyed()) {
                activity.refreshUpdateBadge();
            }
        });
    }

    public static boolean dispatchApprovalAction(String id, String decision) {
        if (id == null || id.isEmpty()
                || NotificationRules.approvalButtonIndex(decision) < 0) {
            return false;
        }
        MainActivity activity = current();
        if (activity == null || activity.isFinishing() || activity.isDestroyed()
                || activity.webView() == null || activity.isRendererGone()) {
            return false;
        }
        activity.runOnUiThread(() -> activity.applyApprovalFromNotification(id, decision));
        return true;
    }

    public static boolean dispatchReplyAction(String kind, String id, String text) {
        if (!NotificationRules.hasReplyAction(kind) || id == null || id.isEmpty()
                || text == null || text.trim().isEmpty()) {
            return false;
        }
        MainActivity activity = current();
        if (activity == null || activity.isFinishing() || activity.isDestroyed()
                || activity.isRendererGone()) {
            return false;
        }
        if (activity.webView() == null) {
            // Sem WebView a resposta não pode ser aplicada agora. Devolver
            // false faz o NotificationActionReceiver publicar actionFailed
            // com a orientação de abrir/desbloquear o app e responder
            // manualmente, em vez de dispensar a notificação em silêncio.
            return false;
        }
        activity.runOnUiThread(
                () -> activity.applyReplyFromNotification(kind, id, text));
        return true;
    }

    public static void retainPendingReply(String kind, String id, String text) {
        if (!NotificationRules.hasReplyAction(kind) || id == null || id.isEmpty()
                || text == null || text.trim().isEmpty()) {
            return;
        }
        synchronized (PENDING_REPLY_LOCK) {
            pendingReply = new PendingReply(kind, id, text,
                    SystemClock.elapsedRealtime());
        }
    }

    public static PendingReply takePendingReply() {
        synchronized (PENDING_REPLY_LOCK) {
            PendingReply reply = pendingReply;
            pendingReply = null;
            return reply != null && NotificationRules.isPendingReplyFresh(
                    reply.createdAtMs, SystemClock.elapsedRealtime()) ? reply : null;
        }
    }

    public static void notifyServiceStopped() {
        MainActivity activity = current();
        if (activity == null) {
            return;
        }
        activity.runOnUiThread(() -> {
            if (!activity.isFinishing() && !activity.isDestroyed()) {
                activity.onNotifyServiceStopped();
            }
        });
    }
}
