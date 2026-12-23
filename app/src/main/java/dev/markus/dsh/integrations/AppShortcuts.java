package dev.markus.dsh.integrations;

import dev.markus.dsh.R;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.graphics.drawable.Icon;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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
    public static final String ACTION_VOICE = "dev.markus.dsh.ACTION_VOICE";
    public static final String ACTION_NEW_CHAT = "dev.markus.dsh.ACTION_NEW_CHAT";

    private AppShortcuts() {
    }

    public static void sync(Context context) {
        ShortcutManager manager = context.getSystemService(ShortcutManager.class);
        if (manager == null) {
            return;
        }
        List<ShortcutInfo> shortcuts = new ArrayList<>();
        List<String> activeIds = ShortcutCatalog.active(
                AppModules.isEnabled(context, ModuleId.SHORTCUT_RELOAD),
                AppModules.isEnabled(context, ModuleId.SHORTCUT_VOICE),
                AppModules.isEnabled(context, ModuleId.SHORTCUT_NEW_CHAT));
        for (int index = 0; index < activeIds.size(); index++) {
            String id = activeIds.get(index);
            if (ShortcutCatalog.ID_RELOAD.equals(id)) {
                shortcuts.add(new ShortcutInfo.Builder(context, id)
                        .setShortLabel(context.getString(R.string.shortcut_reload_short))
                        .setLongLabel(context.getString(R.string.shortcut_reload_long))
                        .setIcon(Icon.createWithResource(context, R.drawable.ic_refresh))
                        .setIntent(intent(context, ACTION_RELOAD))
                        .setRank(index)
                        .build());
            } else if (ShortcutCatalog.ID_SETTINGS.equals(id)) {
                shortcuts.add(new ShortcutInfo.Builder(context, id)
                        .setShortLabel(context.getString(R.string.shortcut_settings_short))
                        .setLongLabel(context.getString(R.string.shortcut_settings_long))
                        .setIcon(Icon.createWithResource(context, R.drawable.ic_gear))
                        .setIntent(intent(context, ACTION_SETTINGS))
                        .setRank(index)
                        .build());
            } else if (ShortcutCatalog.ID_VOICE.equals(id)) {
                shortcuts.add(new ShortcutInfo.Builder(context, id)
                        .setShortLabel(context.getString(R.string.shortcut_voice_short))
                        .setLongLabel(context.getString(R.string.shortcut_voice_long))
                        .setIcon(Icon.createWithResource(context, R.drawable.ic_mic))
                        .setIntent(intent(context, ACTION_VOICE))
                        .setRank(index)
                        .build());
            } else if (ShortcutCatalog.ID_NEW_CHAT.equals(id)) {
                shortcuts.add(new ShortcutInfo.Builder(context, id)
                        .setShortLabel(context.getString(R.string.shortcut_new_chat_short))
                        .setLongLabel(context.getString(R.string.shortcut_new_chat_long))
                        .setIcon(Icon.createWithResource(context, R.drawable.ic_new_chat))
                        .setIntent(intent(context, ACTION_NEW_CHAT))
                        .setRank(index)
                        .build());
            }
        }
        try {
            if (sameShortcuts(manager.getDynamicShortcuts(), shortcuts)) {
                return;
            }
            manager.setDynamicShortcuts(shortcuts);
        } catch (Exception ignored) {
            // O launcher pode limitar a atualização; tenta de novo na próxima abertura.
        }
    }

    private static boolean sameShortcuts(List<ShortcutInfo> current,
                                         List<ShortcutInfo> desired) {
        if (current == null || current.size() != desired.size()) {
            return false;
        }
        Map<String, ShortcutInfo> publishedById = new HashMap<>();
        for (ShortcutInfo publishedInfo : current) {
            publishedById.put(publishedInfo.getId(), publishedInfo);
        }
        for (ShortcutInfo next : desired) {
            ShortcutInfo published = publishedById.get(next.getId());
            if (published == null || published.getRank() != next.getRank()) {
                return false;
            }
            if (!next.getId().equals(published.getId())
                    || !label(next.getShortLabel()).equals(label(published.getShortLabel()))
                    || !label(next.getLongLabel()).equals(label(published.getLongLabel()))) {
                return false;
            }
            String nextAction = next.getIntent() == null ? null : next.getIntent().getAction();
            String publishedAction = published.getIntent() == null
                    ? null : published.getIntent().getAction();
            if (nextAction == null ? publishedAction != null
                    : !nextAction.equals(publishedAction)) {
                return false;
            }
        }
        return true;
    }

    private static String label(CharSequence value) {
        return value == null ? "" : value.toString();
    }

    private static Intent intent(Context context, String action) {
        return new Intent(action).setClassName(context.getPackageName(),
                MainActivity.class.getName());
    }
}
