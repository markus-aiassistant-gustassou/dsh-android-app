package dev.markus.dsh.lock;

import android.app.Activity;
import android.view.WindowManager;

import dev.markus.dsh.config.AppModules;
import dev.markus.dsh.config.ModuleId;

/**
 * Liga ou desliga o FLAG_SECURE conforme o módulo de tela segura. Com a flag,
 * o Android não captura a tela nem mostra o conteúdo no resumo de tarefas
 * recentes. Sem o módulo ligado, a flag é removida.
 */
public final class SecureScreen {

    private SecureScreen() {
    }

    public static void apply(Activity activity) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) {
            return;
        }
        if (AppModules.isEnabled(activity, ModuleId.LOCK_SECURE_SCREEN)) {
            activity.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        } else {
            activity.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
        }
    }
}
