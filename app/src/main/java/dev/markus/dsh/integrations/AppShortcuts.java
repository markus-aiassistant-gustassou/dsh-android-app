package dev.markus.dsh.integrations;

import dev.markus.dsh.R;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.graphics.drawable.Icon;
import java.util.ArrayList;
import java.util.List;
import dev.markus.dsh.config.AppModules;
import dev.markus.dsh.config.ModuleId;
import dev.markus.dsh.main.MainActivity;




/**
 * Publica os atalhos dinâmicos do ícone. Configurar é obrigatório; Recarregar
 * depende do módulo.
 */
public final class AppShortcuts {

    public static final String ACTION_RELOAD = "dev.markus.dsh.ACTION_RELOAD";
    public static final String ACTION_SETTINGS = "dev.markus.dsh.ACTION_SETTINGS";

    private AppShortcuts() {
    }

    public static void sync(Context context) {
        ShortcutManager manager = context.getSystemService(ShortcutManager.class);
        if (manager == null) {
            return;
        }
        List<ShortcutInfo> shortcuts = new ArrayList<>();
        for (String id : ShortcutCatalog.active(
                AppModules.isEnabled(context, ModuleId.SHORTCUT_RELOAD))) {
            if (ShortcutCatalog.ID_RELOAD.equals(id)) {
                shortcuts.add(new ShortcutInfo.Builder(context, id)
                        .setShortLabel(context.getString(R.string.shortcut_reload_short))
                        .setLongLabel(context.getString(R.string.shortcut_reload_long))
                        .setIcon(Icon.createWithResource(context, R.drawable.ic_refresh))
                        .setIntent(intent(context, ACTION_RELOAD))
                        .build());
            } else if (ShortcutCatalog.ID_SETTINGS.equals(id)) {
                shortcuts.add(new ShortcutInfo.Builder(context, id)
                        .setShortLabel(context.getString(R.string.shortcut_settings_short))
                        .setLongLabel(context.getString(R.string.shortcut_settings_long))
                        .setIcon(Icon.createWithResource(context, R.drawable.ic_gear))
                        .setIntent(intent(context, ACTION_SETTINGS))
                        .build());
            }
        }
        try {
            manager.setDynamicShortcuts(shortcuts);
        } catch (Exception ignored) {
            // O launcher pode limitar a atualização; tenta de novo na próxima abertura.
        }
    }

    private static Intent intent(Context context, String action) {
        return new Intent(action).setClassName(context.getPackageName(),
                MainActivity.class.getName());
    }
}
