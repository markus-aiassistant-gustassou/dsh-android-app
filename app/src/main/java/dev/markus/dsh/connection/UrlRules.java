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
        if (!url.isEmpty() && !url.contains("://") && !startsWithHttpScheme(url)) {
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

    private static boolean startsWithHttpScheme(String url) {
        return url.regionMatches(true, 0, "http:", 0, 5)
                || url.regionMatches(true, 0, "https:", 0, 6);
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
        // A autenticação usa os campos próprios de usuário e senha; jamais
        // aceitar credenciais embutidas na URL, que vazariam no Diagnóstico.
        if (uri.getRawUserInfo() != null) {
            return Error.HOST;
        }
        return null;
    }

    /**
     * Remove usuário e senha embutidos num endereço para exibição e cópia.
     */
    public static String redactUserInfo(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return raw;
        }
        if (!raw.contains("://") && raw.contains("@")) {
            return redactMalformed(raw);
        }
        try {
            URI uri = new URI(raw.trim());
            if (uri.getRawUserInfo() == null) {
                return raw;
            }
            StringBuilder builder = new StringBuilder();
            builder.append(uri.getScheme()).append("://");
            if (uri.getHost() != null && uri.getHost().indexOf(':') >= 0) {
                builder.append('[').append(uri.getHost()).append(']');
            } else {
                builder.append(uri.getHost());
            }
            if (uri.getPort() >= 0) {
                builder.append(':').append(uri.getPort());
            }
            if (uri.getRawPath() != null) {
                builder.append(uri.getRawPath());
            }
            if (uri.getRawQuery() != null) {
                builder.append('?').append(uri.getRawQuery());
            }
            if (uri.getRawFragment() != null) {
                builder.append('#').append(uri.getRawFragment());
            }
            return builder.toString();
        } catch (URISyntaxException error) {
            return redactMalformed(raw);
        }
    }

    /**
     * Endereço que nem a URI aceita: sem userinfo volta como está; com
     * arroba, remove a autoridade inteira em vez de devolver o segredo cru
     * para o diagnóstico ou a lista de perfis.
     */
    private static String redactMalformed(String raw) {
        int schemeEnd = raw.indexOf("://");
        if (schemeEnd < 0) {
            return raw.contains("@") ? "<invalid-url>" : raw;
        }
        int authStart = schemeEnd + 3;
        int authEnd = raw.length();
        for (int i = authStart; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (c == '/' || c == '?' || c == '#') {
                authEnd = i;
                break;
            }
        }
        if (authEnd <= authStart) {
            return raw.contains("@") ? "<invalid-url>" : raw;
        }
        int at = raw.lastIndexOf('@', authEnd - 1);
        if (at < authStart) {
            return raw;
        }
        return raw.substring(0, authStart) + raw.substring(at + 1);
    }

    /**
     * Verdadeiro só para a faixa CGNAT 100.64/10 e para nomes `.ts.net` do
     * Tailscale. Rede local comum e loopback voltam falso: sem a VPN eles
     * continuam alcançáveis pela rede atual.
     */
    public static boolean looksLikeTailscaleAddress(String raw) {
        String host = hostOf(raw);
        if (host == null || host.isEmpty()) {
            return false;
        }
        if (host.endsWith(".ts.net")) {
            return true;
        }
        String[] parts = host.split("\\.");
        if (parts.length != 4) {
            return false;
        }
        try {
            int first = Integer.parseInt(parts[0]);
            int second = Integer.parseInt(parts[1]);
            int third = Integer.parseInt(parts[2]);
            int fourth = Integer.parseInt(parts[3]);
            return first == 100 && second >= 64 && second <= 127
                    && third >= 0 && third <= 255 && fourth >= 0 && fourth <= 255;
        } catch (NumberFormatException ignored) {
            return false;
        }
    }

    /**
     * Verdadeiro para a própria máquina (`localhost`, `127.x` e `::1`).
     * Serve para nunca bloquear a carga local na pré-checagem de conexão.
     */
    public static boolean isLoopbackAddress(String raw) {
        String host = hostOf(raw);
        if (host == null || host.isEmpty()) {
            return false;
        }
        if ("localhost".equals(host) || "::1".equals(host)) {
            return true;
        }
        String[] parts = host.split("\\.");
        if (parts.length != 4) {
            return false;
        }
        try {
            if (Integer.parseInt(parts[0]) != 127) {
                return false;
            }
            for (int index = 1; index < 4; index++) {
                int octet = Integer.parseInt(parts[index]);
                if (octet < 0 || octet > 255) {
                    return false;
                }
            }
            return true;
        } catch (NumberFormatException ignored) {
            return false;
        }
    }

    private static String hostOf(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return null;
        }
        try {
            String host = new URI(normalize(raw)).getHost();
            if (host == null) {
                return null;
            }
            host = host.toLowerCase(Locale.ROOT);
            if (host.startsWith("[") && host.endsWith("]") && host.length() > 2) {
                host = host.substring(1, host.length() - 1);
            }
            return host;
        } catch (URISyntaxException ignored) {
            return null;
        }
    }

    /**
     * Verdadeiro quando o endereço aponta para a própria máquina, para a rede
     * local ou para a faixa CGNAT usada pelo Tailscale. Nomes públicos e IPs
     * de internet voltam falso.
     */
    public static boolean isPrivateOrLocalHost(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return false;
        }
        URI uri;
        try {
            uri = new URI(normalize(raw));
        } catch (URISyntaxException e) {
            return false;
        }
        String host = uri.getHost();
        if (host == null || host.isEmpty()) {
            return false;
        }
        host = host.toLowerCase(Locale.ROOT);
        if (host.startsWith("[") && host.endsWith("]") && host.length() > 2) {
            host = host.substring(1, host.length() - 1);
        }
        if ("localhost".equals(host) || "::1".equals(host) || host.endsWith(".ts.net")) {
            return true;
        }
        if (host.indexOf(':') >= 0) {
            return isLocalIpv6(host);
        }
        String[] parts = host.split("\\.");
        if (parts.length != 4) {
            return false;
        }
        int[] octets = new int[4];
        try {
            for (int index = 0; index < parts.length; index++) {
                octets[index] = Integer.parseInt(parts[index]);
                if (octets[index] < 0 || octets[index] > 255) {
                    return false;
                }
            }
        } catch (NumberFormatException e) {
            return false;
        }
        return octets[0] == 10
                || octets[0] == 127
                || (octets[0] == 172 && octets[1] >= 16 && octets[1] <= 31)
                || (octets[0] == 192 && octets[1] == 168)
                || (octets[0] == 100 && octets[1] >= 64 && octets[1] <= 127);
    }

    private static boolean isLocalIpv6(String host) {
        int separator = host.indexOf(':');
        if (separator <= 0) {
            return false;
        }
        try {
            int firstHextet = Integer.parseInt(host.substring(0, separator), 16);
            return (firstHextet >= 0xfc00 && firstHextet <= 0xfdff)
                    || (firstHextet >= 0xfe80 && firstHextet <= 0xfebf);
        } catch (NumberFormatException error) {
            return false;
        }
    }

    static boolean hasValidScheme(String raw) {
        return validate(raw) == null;
    }
}
