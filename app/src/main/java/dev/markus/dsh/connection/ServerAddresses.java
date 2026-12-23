package dev.markus.dsh.connection;

import java.net.URI;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;



/**
 * Regras puras da lista de endereços alternativos do DSH.
 */
public final class ServerAddresses {

    static final int MAX_ALTERNATIVES = 5;

    public enum Error {
        NONE,
        INVALID_FORMAT,
        DUPLICATE_PRIMARY,
        DUPLICATE,
        TOO_MANY
    }

    public static final class SaveResult {
        public final List<String> urls;
        public final Error error;
        public final int line;

        SaveResult(List<String> urls, Error error, int line) {
            this.urls = urls;
            this.error = error;
            this.line = line;
        }
    }

    private ServerAddresses() {
    }

    public static List<String> parseStored(String raw) {
        List<String> urls = new ArrayList<>();
        if (raw == null) {
            return urls;
        }
        String[] lines = raw.split("\\r?\\n");
        for (String line : lines) {
            String url = UrlRules.normalize(line);
            if (url.isEmpty() || UrlRules.validate(url) != null) {
                continue;
            }
            if (!contains(urls, url) && urls.size() < MAX_ALTERNATIVES) {
                urls.add(url);
            }
        }
        return urls;
    }

    public static String join(List<String> urls) {
        if (urls == null || urls.isEmpty()) {
            return "";
        }
        StringBuilder builder = new StringBuilder();
        for (String raw : urls) {
            String url = UrlRules.normalize(raw);
            if (url.isEmpty() || UrlRules.validate(url) != null) {
                continue;
            }
            if (builder.length() > 0) {
                builder.append('\n');
            }
            builder.append(url);
        }
        return builder.toString();
    }

    public static SaveResult parseForSave(String primary, String raw) {
        String normalizedPrimary = UrlRules.normalize(primary);
        List<String> urls = new ArrayList<>();
        if (raw == null) {
            return new SaveResult(urls, Error.NONE, 0);
        }
        String[] lines = raw.split("\\r?\\n", -1);
        for (int index = 0; index < lines.length; index++) {
            String trimmed = lines[index].trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            int lineNumber = index + 1;
            String url = UrlRules.normalize(trimmed);
            if (UrlRules.validate(url) != null) {
                return new SaveResult(urls, Error.INVALID_FORMAT, lineNumber);
            }
            if (!normalizedPrimary.isEmpty()
                    && ServerRules.isSameServerUrl(normalizedPrimary, url)) {
                return new SaveResult(urls, Error.DUPLICATE_PRIMARY, lineNumber);
            }
            if (containsEquivalent(urls, url)) {
                return new SaveResult(urls, Error.DUPLICATE, lineNumber);
            }
            if (urls.size() >= MAX_ALTERNATIVES) {
                return new SaveResult(urls, Error.TOO_MANY, lineNumber);
            }
            urls.add(url);
        }
        return new SaveResult(urls, Error.NONE, 0);
    }

    public static List<String> candidates(String primary, List<String> alternatives) {
        List<String> result = new ArrayList<>();
        String normalizedPrimary = UrlRules.normalize(primary);
        if (!normalizedPrimary.isEmpty() && UrlRules.validate(normalizedPrimary) == null) {
            result.add(normalizedPrimary);
        }
        if (alternatives != null) {
            for (String raw : alternatives) {
                String url = UrlRules.normalize(raw);
                if (url.isEmpty() || UrlRules.validate(url) != null) {
                    continue;
                }
                if (!containsEquivalent(result, url) && result.size() < MAX_ALTERNATIVES + 1) {
                    result.add(url);
                }
            }
        }
        return result;
    }

    public static Set<String> originRules(String primary, List<String> alternatives) {
        Set<String> origins = new LinkedHashSet<>();
        addOrigin(origins, primary);
        if (alternatives != null) {
            for (String raw : alternatives) {
                addOrigin(origins, raw);
            }
        }
        return origins;
    }

    private static void addOrigin(Set<String> origins, String raw) {
        String url = UrlRules.normalize(raw);
        if (url.isEmpty() || UrlRules.validate(url) != null) {
            return;
        }
        try {
            URI uri = new URI(url);
            String scheme = uri.getScheme();
            String host = uri.getHost();
            if (scheme == null || host == null || host.isEmpty()) {
                return;
            }
            scheme = scheme.toLowerCase(Locale.ROOT);
            host = host.toLowerCase(Locale.ROOT);
            if (host.indexOf(':') >= 0 && !host.startsWith("[")) {
                host = "[" + host + "]";
            }
            int port = uri.getPort();
            boolean defaultPort = port == -1
                    || ("http".equals(scheme) && port == 80)
                    || ("https".equals(scheme) && port == 443);
            origins.add(defaultPort
                    ? scheme + "://" + host
                    : scheme + "://" + host + ":" + port);
        } catch (Exception ignored) {
            // Endereço inválido: não vira regra de origem.
        }
    }

    public static List<String> failoverOrder(String primary, List<String> alternatives,
                                      String failedUrl) {
        List<String> all = candidates(primary, alternatives);
        String failed = UrlRules.normalize(failedUrl);
        if (failed.isEmpty()) {
            return all;
        }
        List<String> ordered = new ArrayList<>();
        boolean found = false;
        for (String url : all) {
            if (ServerRules.isSameServerUrl(url, failed)) {
                found = true;
                continue;
            }
            ordered.add(url);
        }
        if (found) {
            ordered.add(failed);
        }
        return ordered;
    }

    public static boolean isConfiguredServer(String scheme, String host, int port,
                                      List<String> urls) {
        if (urls == null) {
            return false;
        }
        for (String raw : urls) {
            if (!UrlRules.hasValidScheme(raw)) {
                continue;
            }
            try {
                URI uri = new URI(UrlRules.normalize(raw));
                if (ServerRules.isSameServer(
                        uri.getScheme(), uri.getHost(), uri.getPort(),
                        scheme, host, port)) {
                    return true;
                }
            } catch (Exception ignored) {
                // Endereço inválido guardado: ignora.
            }
        }
        return false;
    }

    public static boolean isConfiguredHost(String host, List<String> urls) {
        if (host == null || host.isEmpty() || urls == null) {
            return false;
        }
        for (String raw : urls) {
            if (!UrlRules.hasValidScheme(raw)) {
                continue;
            }
            try {
                URI uri = new URI(UrlRules.normalize(raw));
                if (uri.getHost() != null && uri.getHost().equalsIgnoreCase(host)) {
                    return true;
                }
            } catch (Exception ignored) {
                // Endereço inválido guardado: ignora.
            }
        }
        return false;
    }

    public static boolean isActiveHost(String host, String activeUrl) {
        if (host == null || host.isEmpty() || activeUrl == null || activeUrl.isEmpty()) {
            return false;
        }
        if (!UrlRules.hasValidScheme(activeUrl)) {
            return false;
        }
        try {
            URI uri = new URI(UrlRules.normalize(activeUrl));
            return uri.getHost() != null && uri.getHost().equalsIgnoreCase(host);
        } catch (Exception ignored) {
            return false;
        }
    }

    private static boolean contains(List<String> urls, String url) {
        return containsEquivalent(urls, url);
    }

    private static boolean containsEquivalent(List<String> urls, String url) {
        for (String existing : urls) {
            if (ServerRules.isSameServerUrl(existing, url)) {
                return true;
            }
        }
        return false;
    }
}
