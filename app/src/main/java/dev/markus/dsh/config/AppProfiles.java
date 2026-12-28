package dev.markus.dsh.config;

import android.content.Context;
import java.util.LinkedHashMap;
import java.util.Map;
import dev.markus.dsh.sidebar.SideBarOrder;
import dev.markus.dsh.web.TouchStyle;




/**
 * Lê e aplica as configurações de um perfil personalizado usando as mesmas
 * preferências e setters do restante do app. O perfil guarda todas as
 * configurações do usuário, inclusive Segurança e perfis de acesso.
 */
public final class AppProfiles {

    public static final class ApplyResult {
        public final boolean applied;
        public final boolean reloadActiveAccess;
        public final boolean clearCookies;
        public final boolean accessProfilesChanged;

        ApplyResult(boolean applied, boolean reloadActiveAccess,
                    boolean clearCookies, boolean accessProfilesChanged) {
            this.applied = applied;
            this.reloadActiveAccess = reloadActiveAccess;
            this.clearCookies = clearCookies;
            this.accessProfilesChanged = accessProfilesChanged;
        }

        static ApplyResult failed() {
            return new ApplyResult(false, false, false, false);
        }
    }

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
            } else if (ProfileSettings.KEY_LOCK_TIMEOUT.equals(field.key)) {
                values.put(field.key, String.valueOf(AppConfig.lockTimeout(context)));
            } else if (ProfileSettings.KEY_BAR_HIDDEN.equals(field.key)) {
                values.put(field.key, String.valueOf(AppConfig.isBarHidden(context)));
            } else if (ProfileSettings.KEY_FLOATING_BAR_X.equals(field.key)) {
                values.put(field.key,
                        ratioString(AppConfig.floatingBarCenterXRatio(context)));
            } else if (ProfileSettings.KEY_FLOATING_BAR_Y.equals(field.key)) {
                values.put(field.key,
                        ratioString(AppConfig.floatingBarCenterYRatio(context)));
            } else if (ProfileSettings.KEY_ACCESS_PROFILES.equals(field.key)) {
                AccessProfileSnapshot snapshot = AccessProfileStore.snapshot(context);
                if (!snapshot.isEmpty()) {
                    values.put(field.key,
                            AccessProfileSnapshotCodec.encodeStored(snapshot));
                }
            }
        }
        return ProfileSettings.from(values);
    }

    public static ApplyResult apply(Context context, ProfileSettings settings) {
        if (settings == null || !isValid(settings)) {
            return ApplyResult.failed();
        }
        boolean accessChanged = false;
        boolean reload = false;
        boolean clearCookies = false;
        String rawAccess = settings.get(ProfileSettings.KEY_ACCESS_PROFILES);
        if (rawAccess != null) {
            AccessProfileSnapshot novo =
                    AccessProfileSnapshotCodec.decodeStored(rawAccess);
            if (novo == null) {
                return ApplyResult.failed();
            }
            AccessProfileSnapshot anterior = AccessProfileStore.snapshot(context);
            accessChanged = !anterior.equals(novo);
            if (accessChanged) {
                if (!AccessProfileStore.replaceAll(context, novo)) {
                    return ApplyResult.failed();
                }
                clearCookies = AccessProfileRules.connectionChanged(
                        anterior.active(), novo.active());
                reload = anterior.activeId() != novo.activeId() || clearCookies;
            }
        }
        for (Map.Entry<String, String> entry : settings.values().entrySet()) {
            if (ProfileSettings.KEY_ACCESS_PROFILES.equals(entry.getKey())) {
                continue;
            }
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
        return new ApplyResult(true, reload, clearCookies, accessChanged);
    }

    static boolean isValid(ProfileSettings settings) {
        return isValid(settings, false);
    }

    static boolean isValid(ProfileSettings settings, boolean portableAccess) {
        if (settings == null) {
            return false;
        }
        for (Map.Entry<String, String> entry : settings.values().entrySet()) {
            ProfileSettings.Field field = ProfileSettings.field(entry.getKey());
            if (field == null) {
                return false;
            }
            String raw = entry.getValue();
            if (field.module != null || field.kind == ProfileSettings.Kind.BOOLEAN) {
                if (parseBoolean(raw) == null) {
                    return false;
                }
            } else if (field.kind == ProfileSettings.Kind.INT) {
                Integer number = parseInteger(raw);
                if (number == null) {
                    return false;
                }
                if (ProfileSettings.KEY_THEME.equals(field.key)
                        && (number < AppConfig.THEME_SYSTEM
                                || number > AppConfig.THEME_DARK)) {
                    return false;
                }
                if (ProfileSettings.KEY_BAR_POSITION.equals(field.key)
                        && number != AppConfig.POSITION_LEFT
                        && number != AppConfig.POSITION_RIGHT) {
                    return false;
                }
                if (ProfileSettings.KEY_TEXT_SIZE.equals(field.key)
                        && (number < TouchStyle.TEXT_NORMAL
                                || number > TouchStyle.TEXT_EXTRA_LARGE)) {
                    return false;
                }
                if (ProfileSettings.KEY_ACCENT.equals(field.key)
                        && (number < 0 || number >= SettingOptions.accentCount())) {
                    return false;
                }
            } else if (field.kind == ProfileSettings.Kind.FLOAT) {
                if (!isValidRatio(raw)) {
                    return false;
                }
            } else if (ProfileSettings.KEY_SIDE_ORDER.equals(field.key)) {
                if (raw == null || raw.isEmpty()) {
                    return false;
                }
            } else if (ProfileSettings.KEY_ACCESS_PROFILES.equals(field.key)) {
                AccessProfileSnapshot decodedAccess = portableAccess
                        ? AccessProfileSnapshotCodec.decodePortable(raw)
                        : AccessProfileSnapshotCodec.decodeStored(raw);
                if (decodedAccess == null) {
                    return false;
                }
            }
        }
        return true;
    }

    private static boolean isValidRatio(String raw) {
        Float value = parseFloat(raw);
        return value != null && (value == -1f || (value >= 0f && value <= 1f));
    }

    private static String ratioString(float value) {
        if (!Float.isFinite(value) || value < 0f) {
            return "-1";
        }
        if (value > 1f) {
            return "1";
        }
        return Float.toString(value);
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
        } else if (ProfileSettings.KEY_LOCK_TIMEOUT.equals(key)) {
            if (number != null) {
                AppConfig.setLockTimeout(context, number);
            }
        } else if (ProfileSettings.KEY_BAR_HIDDEN.equals(key)) {
            Boolean hidden = parseBoolean(raw);
            if (hidden != null) {
                AppConfig.setBarHidden(context, hidden);
            }
        } else if (ProfileSettings.KEY_FLOATING_BAR_X.equals(key)
                || ProfileSettings.KEY_FLOATING_BAR_Y.equals(key)) {
            applyFloatingRatio(context, key, raw);
        }
    }

    private static void applyFloatingRatio(Context context, String key, String raw) {
        Float value = parseFloat(raw);
        if (value == null) {
            return;
        }
        float currentX = AppConfig.floatingBarCenterXRatio(context);
        float currentY = AppConfig.floatingBarCenterYRatio(context);
        if (ProfileSettings.KEY_FLOATING_BAR_X.equals(key)) {
            AppConfig.setFloatingBarCenterRatios(context, value,
                    currentY);
        } else {
            AppConfig.setFloatingBarCenterRatios(context, currentX, value);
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

    private static Float parseFloat(String raw) {
        if (raw == null) {
            return null;
        }
        try {
            float value = Float.parseFloat(raw.trim());
            return Float.isFinite(value) ? value : null;
        } catch (NumberFormatException ignored) {
            return null;
        }
    }
}
