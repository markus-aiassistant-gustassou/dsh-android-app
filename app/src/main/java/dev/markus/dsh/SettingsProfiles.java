package dev.markus.dsh;

import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Perfis de comportamento. Eles não mexem em tema, layout, segurança nem
 * privacidade; isso continua sendo escolha explícita do usuário.
 */
final class SettingsProfiles {

    private static final Map<ModuleId, Boolean> FULL = buildFull();
    private static final Map<ModuleId, Boolean> COMPACT = buildCompact();
    private static final Map<ModuleId, Boolean> SILENT = buildSilent();

    private static final List<ModuleId> MANAGED = Collections.unmodifiableList(
            Arrays.asList(
                    ModuleId.SIDEBAR,
                    ModuleId.TOUCH,
                    ModuleId.PULL_REFRESH,
                    ModuleId.MUTE_START,
                    ModuleId.KEEP_SCREEN,
                    ModuleId.NOTIFICATIONS,
                    ModuleId.NOTIFY_APPROVAL,
                    ModuleId.NOTIFY_QUESTION,
                    ModuleId.NOTIFY_PLAN,
                    ModuleId.NOTIFY_TURN,
                    ModuleId.NOTIFY_ACTIONS,
                    ModuleId.NOTIFY_BACKGROUND,
                    ModuleId.NOTIFY_SCREEN_OFF,
                    ModuleId.SHARE_TARGET,
                    ModuleId.SHORTCUT_RELOAD));

    private SettingsProfiles() {
    }

    static List<ModuleId> managedModules() {
        return MANAGED;
    }

    static Map<ModuleId, Boolean> values(SettingsProfileId id) {
        if (id == SettingsProfileId.FULL) {
            return new EnumMap<>(FULL);
        }
        if (id == SettingsProfileId.COMPACT) {
            return new EnumMap<>(COMPACT);
        }
        if (id == SettingsProfileId.SILENT) {
            return new EnumMap<>(SILENT);
        }
        return new EnumMap<>(ModuleId.class);
    }

    static SettingsProfileId detect(Map<ModuleId, Boolean> raw) {
        if (matches(FULL, raw)) {
            return SettingsProfileId.FULL;
        }
        if (matches(COMPACT, raw)) {
            return SettingsProfileId.COMPACT;
        }
        if (matches(SILENT, raw)) {
            return SettingsProfileId.SILENT;
        }
        return SettingsProfileId.CUSTOM;
    }

    private static boolean matches(Map<ModuleId, Boolean> profile,
                                   Map<ModuleId, Boolean> raw) {
        for (ModuleId id : MANAGED) {
            boolean expected = Boolean.TRUE.equals(profile.get(id));
            boolean actual = raw.containsKey(id)
                    ? Boolean.TRUE.equals(raw.get(id))
                    : id.defaultEnabled();
            if (expected != actual) {
                return false;
            }
        }
        return true;
    }

    private static Map<ModuleId, Boolean> buildFull() {
        Map<ModuleId, Boolean> map = new EnumMap<>(ModuleId.class);
        map.put(ModuleId.SIDEBAR, true);
        map.put(ModuleId.TOUCH, true);
        map.put(ModuleId.PULL_REFRESH, true);
        map.put(ModuleId.MUTE_START, true);
        map.put(ModuleId.KEEP_SCREEN, false);
        map.put(ModuleId.NOTIFICATIONS, true);
        map.put(ModuleId.NOTIFY_APPROVAL, true);
        map.put(ModuleId.NOTIFY_QUESTION, true);
        map.put(ModuleId.NOTIFY_PLAN, true);
        map.put(ModuleId.NOTIFY_TURN, true);
        map.put(ModuleId.NOTIFY_ACTIONS, true);
        map.put(ModuleId.NOTIFY_BACKGROUND, true);
        map.put(ModuleId.NOTIFY_SCREEN_OFF, false);
        map.put(ModuleId.SHARE_TARGET, true);
        map.put(ModuleId.SHORTCUT_RELOAD, true);
        return Collections.unmodifiableMap(map);
    }

    private static Map<ModuleId, Boolean> buildCompact() {
        Map<ModuleId, Boolean> map = new EnumMap<>(buildFull());
        map.put(ModuleId.NOTIFY_BACKGROUND, false);
        map.put(ModuleId.SHARE_TARGET, false);
        map.put(ModuleId.SHORTCUT_RELOAD, false);
        return Collections.unmodifiableMap(map);
    }

    private static Map<ModuleId, Boolean> buildSilent() {
        Map<ModuleId, Boolean> map = new EnumMap<>(buildCompact());
        map.put(ModuleId.NOTIFICATIONS, false);
        return Collections.unmodifiableMap(map);
    }
}
