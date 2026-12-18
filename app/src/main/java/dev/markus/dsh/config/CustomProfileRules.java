package dev.markus.dsh.config;

import java.util.List;
import java.util.Map;



/**
 * Regras puras dos perfis personalizados.
 */
public final class CustomProfileRules {

    static final int MAX_PROFILES = 20;
    public static final int MAX_NAME_LENGTH = 30;

    public enum NameError {
        EMPTY,
        TOO_LONG,
        DUPLICATE
    }

    private CustomProfileRules() {
    }

    public static String normalizeName(String raw) {
        return raw == null ? "" : raw.trim();
    }

    public static NameError nameError(String raw, List<CustomProfile> existing, Long ignoreId) {
        String name = normalizeName(raw);
        if (name.isEmpty()) {
            return NameError.EMPTY;
        }
        if (name.length() > MAX_NAME_LENGTH) {
            return NameError.TOO_LONG;
        }
        return findNameConflict(name, existing, ignoreId) == null ? null : NameError.DUPLICATE;
    }

    public static CustomProfile findNameConflict(String raw, List<CustomProfile> existing, Long ignoreId) {
        String name = normalizeName(raw);
        if (existing == null) {
            return null;
        }
        for (CustomProfile profile : existing) {
            if (ignoreId != null && profile.id() == ignoreId) {
                continue;
            }
            if (profile.name().equalsIgnoreCase(name)) {
                return profile;
            }
        }
        return null;
    }

    public static boolean canAdd(int count) {
        return count < MAX_PROFILES;
    }

    public static CustomProfile findDuplicateSettings(ProfileSettings settings,
                                               List<CustomProfile> existing,
                                               Long ignoreId) {
        if (settings == null || settings.isEmpty() || existing == null) {
            return null;
        }
        for (CustomProfile profile : existing) {
            if (ignoreId != null && profile.id() == ignoreId) {
                continue;
            }
            if (settings.equals(profile.settings())) {
                return profile;
            }
        }
        return null;
    }

    /**
     * Um perfil antigo pode não ter todos os campos atuais. Por isso só os
     * valores guardados no perfil precisam bater com os atuais.
     */
    public static CustomProfile findCurrent(List<CustomProfile> profiles, ProfileSettings current) {
        if (profiles == null || current == null) {
            return null;
        }
        for (CustomProfile profile : profiles) {
            ProfileSettings saved = profile.settings();
            if (!saved.isEmpty() && saved.equals(current)) {
                return profile;
            }
        }
        for (CustomProfile profile : profiles) {
            ProfileSettings saved = profile.settings();
            if (saved.isEmpty()) {
                continue;
            }
            boolean matches = true;
            for (Map.Entry<String, String> entry : saved.values().entrySet()) {
                if (!entry.getValue().equals(current.get(entry.getKey()))) {
                    matches = false;
                    break;
                }
            }
            if (matches) {
                return profile;
            }
        }
        return null;
    }
}
