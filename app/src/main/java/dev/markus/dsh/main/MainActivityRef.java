package dev.markus.dsh.main;

import java.lang.ref.WeakReference;

import dev.markus.dsh.notifications.NotificationRules;

/**
 * Único ponto de acesso global à MainActivity atual. Guarda uma referência
 * fraca e concentra as chamadas que outras telas ou notificações fazem para a
 * tela principal, para que ela não exponha estado estático próprio.
 */
public final class MainActivityRef {

    private static WeakReference<MainActivity> current = new WeakReference<>(null);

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

    public static boolean dispatchApprovalAction(String id, String decision) {
        if (id == null || id.isEmpty()
                || NotificationRules.approvalButtonIndex(decision) < 0) {
            return false;
        }
        MainActivity activity = current();
        if (activity == null || activity.webView() == null
                || activity.isRendererGone()) {
            return false;
        }
        activity.runOnUiThread(() -> activity.applyApprovalFromNotification(id, decision));
        return true;
    }
}
