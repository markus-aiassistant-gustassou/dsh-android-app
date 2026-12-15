package dev.markus.dsh;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.Map;

/**
 * Leitura e gravação dos módulos, com compatibilidade para as preferências
 * antigas.
 */
final class AppModules {

    private AppModules() {
    }

    static boolean rawEnabled(Context context, ModuleId id) {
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

    static boolean isEnabled(Context context, ModuleId id) {
        if (!rawEnabled(context, id)) {
            return false;
        }
        ModuleId parent = id.parent();
        return parent == null || isEnabled(context, parent);
    }

    static void setEnabled(Context context, ModuleId id, boolean enabled) {
        AppConfig.prefs(context).edit().putBoolean(id.key(), enabled).apply();
    }

    static void applyProfile(Context context, SettingsProfileId profile) {
        Map<ModuleId, Boolean> values = SettingsProfiles.values(profile);
        if (values.isEmpty()) {
            return;
        }
        SharedPreferences.Editor editor = AppConfig.prefs(context).edit();
        for (Map.Entry<ModuleId, Boolean> entry : values.entrySet()) {
            editor.putBoolean(entry.getKey().key(), entry.getValue());
        }
        editor.apply();
    }
}
