package dev.markus.dsh.config;

import android.content.Context;
import java.util.LinkedHashMap;
import java.util.Map;
import dev.markus.dsh.sidebar.SideBarOrder;
import dev.markus.dsh.web.TouchStyle;




/**
 * Lê e aplica as configurações de um perfil personalizado usando as mesmas
 * preferências e setters do restante do app.
 */
public final class AppProfiles {

    private AppProfiles() {
    }

    public static ProfileSettings capture(Context context) {
        Map<String, String> values = new LinkedHashMap<>();
        for (ProfileSettings.Field field : ProfileSettings.fields()) {
            if (field.module != null) {
                values.put(field.key,
                        String.valueOf(AppModules.rawEnabled(context, field.module)));
            } else if (ProfileSettings.KEY_THEME.equals(field.key)) {
                values.put(field.key, String.valueOf(AppConfig.themeMode(context)));
            } else if (ProfileSettings.KEY_BAR_POSITION.equals(field.key)) {
                values.put(field.key, String.valueOf(AppConfig.barPosition(context)));
            } else if (ProfileSettings.KEY_BAR_SLOTS.equals(field.key)) {
                values.put(field.key, String.valueOf(AppConfig.barSlots(context)));
            } else if (ProfileSettings.KEY_ANIMATION.equals(field.key)) {
                values.put(field.key, String.valueOf(AppConfig.animationDuration(context)));
            } else if (ProfileSettings.KEY_TEXT_SIZE.equals(field.key)) {
                values.put(field.key, String.valueOf(AppConfig.textSize(context)));
            } else if (ProfileSettings.KEY_ACCENT.equals(field.key)) {
                values.put(field.key, String.valueOf(AppConfig.accentColor(context)));
            } else if (ProfileSettings.KEY_SIDE_ORDER.equals(field.key)) {
                values.put(field.key, SideBarOrder.join(
                        SideBarOrder.parse(AppConfig.sideOrder(context))));
            }
        }
        return ProfileSettings.from(values);
    }

    public static void apply(Context context, ProfileSettings settings) {
        if (settings == null) {
            return;
        }
        for (Map.Entry<String, String> entry : settings.values().entrySet()) {
            ProfileSettings.Field field = ProfileSettings.field(entry.getKey());
            if (field == null) {
                continue;
            }
            if (field.module != null) {
                Boolean enabled = parseBoolean(entry.getValue());
                if (enabled != null) {
                    AppModules.setEnabled(context, field.module, enabled);
                }
            } else {
                applyOption(context, field.key, entry.getValue());
            }
        }
    }

    private static void applyOption(Context context, String key, String raw) {
        Integer number = parseInteger(raw);
        if (ProfileSettings.KEY_THEME.equals(key)) {
            if (number != null && number >= AppConfig.THEME_SYSTEM
                    && number <= AppConfig.THEME_DARK) {
                AppConfig.setThemeMode(context, number);
            }
        } else if (ProfileSettings.KEY_BAR_POSITION.equals(key)) {
            if (number != null && (number == AppConfig.POSITION_LEFT
                    || number == AppConfig.POSITION_RIGHT)) {
                AppConfig.setBarPosition(context, number);
            }
        } else if (ProfileSettings.KEY_BAR_SLOTS.equals(key)) {
            if (number != null) {
                AppConfig.setBarSlots(context, number);
            }
        } else if (ProfileSettings.KEY_ANIMATION.equals(key)) {
            if (number != null) {
                AppConfig.setAnimationDuration(context,
                        SettingOptions.durationFor(SettingOptions.animationIndex(number)));
            }
        } else if (ProfileSettings.KEY_TEXT_SIZE.equals(key)) {
            if (number != null && number >= TouchStyle.TEXT_NORMAL
                    && number <= TouchStyle.TEXT_EXTRA_LARGE) {
                AppConfig.setTextSize(context, number);
            }
        } else if (ProfileSettings.KEY_ACCENT.equals(key)) {
            if (number != null && number >= 0
                    && number < SettingOptions.accentCount()) {
                AppConfig.setAccentColor(context, number);
            }
        } else if (ProfileSettings.KEY_SIDE_ORDER.equals(key) && raw != null
                && !raw.isEmpty()) {
            AppConfig.setSideOrder(context,
                    SideBarOrder.join(SideBarOrder.parse(raw)));
        }
    }

    private static Boolean parseBoolean(String raw) {
        if ("true".equalsIgnoreCase(raw)) {
            return Boolean.TRUE;
        }
        if ("false".equalsIgnoreCase(raw)) {
            return Boolean.FALSE;
        }
        return null;
    }

    private static Integer parseInteger(String raw) {
        if (raw == null) {
            return null;
        }
        try {
            return Integer.valueOf(raw.trim());
        } catch (NumberFormatException ignored) {
            return null;
        }
    }
}
