package dev.markus.dsh.config;

import android.content.Context;
import android.content.SharedPreferences;



/**
 * Leitura e gravação dos módulos, com compatibilidade para as preferências
 * antigas.
 */
public final class AppModules {

    private AppModules() {
    }

    public static boolean rawEnabled(Context context, ModuleId id) {
        SharedPreferences prefs = AppConfig.prefs(context);
        if (id == ModuleId.NOTIFY_APPROVAL
                || id == ModuleId.NOTIFY_QUESTION
                || id == ModuleId.NOTIFY_PLAN) {
            if (prefs.contains(id.key())) {
                return prefs.getBoolean(id.key(), id.defaultEnabled());
            }
            // Upgrade da opção única antiga de autorizações, perguntas e planos.
            return prefs.getBoolean("notifyAttention", true);
        }
        return prefs.getBoolean(id.key(), id.defaultEnabled());
    }

    public static boolean isEnabled(Context context, ModuleId id) {
        if (!rawEnabled(context, id)) {
            return false;
        }
        ModuleId parent = id.parent();
        return parent == null || isEnabled(context, parent);
    }

    public static void setEnabled(Context context, ModuleId id, boolean enabled) {
        AppConfig.prefs(context).edit().putBoolean(id.key(), enabled).apply();
    }

}
