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
     * Um perfil antigo pode não ter todos os campos atuais. Os campos
     * ausentes são completados com os padrões de fábrica antes de comparar,
     * então o perfil parcial só casa quando o estado atual completo é igual
     * ao perfil completado. A igualdade exata continua com precedência.
     * {@code accessProfiles} não tem padrão de fábrica: quando o perfil
     * salvo tem o campo, ele precisa ser igual ao atual (ausente no atual
     * não casa); perfil legado sem o campo continua casando só pelos
     * escalares completados.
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
        ProfileSettings defaults = ProfileSettings.defaults();
        for (CustomProfile profile : profiles) {
            ProfileSettings saved = profile.settings();
            if (saved.isEmpty()) {
                continue;
            }
            String savedAccess = saved.get(ProfileSettings.KEY_ACCESS_PROFILES);
            if (savedAccess != null
                    && !savedAccess.equals(
                            current.get(ProfileSettings.KEY_ACCESS_PROFILES))) {
                continue;
            }
            boolean matches = true;
            for (Map.Entry<String, String> entry : defaults.values().entrySet()) {
                String expected = saved.get(entry.getKey());
                if (expected == null) {
                    expected = entry.getValue();
                }
                if (!expected.equals(current.get(entry.getKey()))) {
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

    /**
     * Verdadeiro quando todos os campos de fábrica batem. Chave ausente no
     * perfil conta como valor padrão (perfis antigos são parciais) e
     * {@code accessProfiles} é ignorado, porque não tem valor de fábrica:
     * um perfil que só troca os perfis de acesso continua salvável.
     */
    public static boolean matchesFactoryDefaults(ProfileSettings settings) {
        if (settings == null) {
            return false;
        }
        ProfileSettings defaults = ProfileSettings.defaults();
        for (Map.Entry<String, String> entry : defaults.values().entrySet()) {
            String actual = settings.get(entry.getKey());
            if (actual == null) {
                continue;
            }
            ProfileSettings.Field field = ProfileSettings.field(entry.getKey());
            if (field != null && field.kind == ProfileSettings.Kind.FLOAT) {
                Float actualNumber = parseFloat(actual);
                Float defaultNumber = parseFloat(entry.getValue());
                if (actualNumber == null || defaultNumber == null
                        || Float.compare(actualNumber, defaultNumber) != 0) {
                    return false;
                }
            } else if (!entry.getValue().equals(actual)) {
                return false;
            }
        }
        return true;
    }

    /**
     * Verdadeiro quando o perfil é o próprio Padrão: escalares nos padrões e
     * nenhum conjunto de perfis de acesso guardado. Um perfil que só troca os
     * perfis de acesso não é o Padrão e pode ser salvo e importado.
     */
    public static boolean isFactoryDefault(ProfileSettings settings) {
        return settings != null
                && settings.get(ProfileSettings.KEY_ACCESS_PROFILES) == null
                && matchesFactoryDefaults(settings);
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
