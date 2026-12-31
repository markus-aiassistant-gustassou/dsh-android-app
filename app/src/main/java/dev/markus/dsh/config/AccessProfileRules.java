package dev.markus.dsh.config;

import java.net.URI;
import java.util.List;
import dev.markus.dsh.connection.ServerAddresses;
import dev.markus.dsh.connection.UrlRules;

/**
 * Regras puras dos perfis de acesso: nome, limite e nome inicial derivado do
 * endereço. Não depende do Android.
 */
public final class AccessProfileRules {

    public static final int MAX_PROFILES = 5;
    public static final int MAX_NAME_LENGTH = 30;

    public enum NameError {
        EMPTY,
        TOO_LONG,
        DUPLICATE
    }

    private AccessProfileRules() {
    }

    public static String normalizeName(String raw) {
        return raw == null ? "" : raw.trim();
    }

    public static NameError nameError(String raw, List<AccessProfile> existing,
                                      Long ignoreId) {
        String name = normalizeName(raw);
        if (name.isEmpty()) {
            return NameError.EMPTY;
        }
        if (name.length() > MAX_NAME_LENGTH) {
            return NameError.TOO_LONG;
        }
        return findNameConflict(name, existing, ignoreId) == null
                ? null : NameError.DUPLICATE;
    }

    public static AccessProfile findNameConflict(String raw,
                                                 List<AccessProfile> existing,
                                                 Long ignoreId) {
        String name = normalizeName(raw);
        if (existing == null) {
            return null;
        }
        for (AccessProfile profile : existing) {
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

    /**
     * A conexão mudou de verdade quando endereço, usuário ou senha guardada
     * mudaram. Só trocar o nome não conta como mudança de conexão.
     */
    public static boolean connectionChanged(AccessProfile anterior, AccessProfile novo) {
        if (anterior == null || novo == null) {
            return anterior != novo;
        }
        return !anterior.url().equals(novo.url())
                || !anterior.username().equals(novo.username())
                || !anterior.storedPassword().equals(novo.storedPassword());
    }

    /**
     * Confere se o espelho em dsh_credentials ainda representa o perfil
     * ativo. A senha é comparada no formato guardado, sem decifrar.
     */
    public static boolean mirrorMatches(AccessProfile active,
                                        String url, String alternativeUrls,
                                        String user, String storedPassword,
                                        boolean passwordUnreadable) {
        if (active == null) {
            return false;
        }
        return active.url().equals(url == null ? "" : url)
                && ServerAddresses.join(active.alternativeUrls()).equals(
                        alternativeUrls == null ? "" : alternativeUrls)
                && active.username().equals(user == null ? "" : user)
                && active.storedPassword().equals(
                        storedPassword == null ? "" : storedPassword)
                && active.passwordUnreadable() == passwordUnreadable;
    }

    public static String uniqueName(String base, List<AccessProfile> existing) {
        String name = truncate(normalizeName(base));
        if (nameError(name, existing, null) == null) {
            return name;
        }
        for (int number = 2; number < 10000; number++) {
            String suffix = " " + number;
            int room = Math.max(0, MAX_NAME_LENGTH - suffix.length());
            String prefix = name.length() > room ? name.substring(0, room).trim() : name;
            String candidate = prefix + suffix;
            if (nameError(candidate, existing, null) == null) {
                return candidate;
            }
        }
        return truncate(name);
    }

    public static String defaultNameForUrl(String rawUrl, String fallback) {
        String host = "";
        try {
            URI uri = new URI(UrlRules.normalize(rawUrl));
            String parsed = uri.getHost();
            if (parsed != null) {
                if (parsed.startsWith("[") && parsed.endsWith("]")
                        && parsed.length() > 2) {
                    parsed = parsed.substring(1, parsed.length() - 1);
                }
                host = parsed.trim();
            }
        } catch (Exception ignored) {
            // Endereço inválido: usa o texto alternativo.
        }
        String name = host.isEmpty() ? normalizeName(fallback) : host;
        if (name.length() > MAX_NAME_LENGTH) {
            name = name.substring(0, MAX_NAME_LENGTH).trim();
        }
        return name;
    }

    private static String truncate(String name) {
        return name.length() > MAX_NAME_LENGTH
                ? name.substring(0, MAX_NAME_LENGTH).trim() : name;
    }
}
