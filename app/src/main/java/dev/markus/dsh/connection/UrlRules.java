package dev.markus.dsh.connection;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;



/**
 * Regras puras de endereço, sem dependência do Android, para poderem ser
 * testadas na JVM.
 */
public final class UrlRules {

    private UrlRules() {
    }

    public static String normalize(String raw) {
        String url = raw == null ? "" : raw.trim();
        if (!url.isEmpty() && !url.contains("://")) {
            // Aceita "100.x.y.z:3080" e também "meu-host" sem esquema.
            url = "http://" + url;
        }
        int separator = url.indexOf("://");
        if (separator > 0) {
            url = url.substring(0, separator).toLowerCase(Locale.ROOT)
                    + url.substring(separator);
        }
        while (url.endsWith("/")) {
            url = url.substring(0, url.length() - 1);
        }
        return url;
    }

    public enum Error {
        EMPTY,
        INVALID,
        SCHEME,
        HOST
    }

    /**
     * Devolve o erro, ou null quando o endereço serve.
     */
    public static Error validate(String raw) {
        String url = normalize(raw);
        if (url.isEmpty()) {
            return Error.EMPTY;
        }
        URI uri;
        try {
            uri = new URI(url);
        } catch (URISyntaxException e) {
            return Error.INVALID;
        }
        String scheme = uri.getScheme();
        if (scheme == null
                || (!"http".equals(scheme.toLowerCase(Locale.ROOT))
                && !"https".equals(scheme.toLowerCase(Locale.ROOT)))) {
            return Error.SCHEME;
        }
        String host = uri.getHost();
        if (host == null || host.isEmpty()) {
            return Error.HOST;
        }
        return null;
    }

    static boolean hasValidScheme(String raw) {
        return validate(raw) == null;
    }
}
