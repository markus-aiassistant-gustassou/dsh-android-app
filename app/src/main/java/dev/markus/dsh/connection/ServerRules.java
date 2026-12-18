package dev.markus.dsh.connection;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Locale;



/**
 * Regra pura para saber se uma URL pertence ao mesmo servidor configurado.
 */
public final class ServerRules {

    private ServerRules() {
    }

    static boolean isSameServer(String baseScheme, String baseHost, int basePort,
                                String scheme, String host, int port) {
        if (baseScheme == null || scheme == null) {
            return false;
        }
        String normalizedScheme = scheme.toLowerCase(Locale.ROOT);
        String normalizedBaseScheme = baseScheme.toLowerCase(Locale.ROOT);
        if (!"http".equals(normalizedScheme) && !"https".equals(normalizedScheme)) {
            return false;
        }
        if (!normalizedBaseScheme.equals(normalizedScheme)) {
            return false;
        }
        if (baseHost == null || !baseHost.equalsIgnoreCase(host)) {
            return false;
        }
        return effectivePort(normalizedBaseScheme, basePort)
                == effectivePort(normalizedScheme, port);
    }

    static int effectivePort(String scheme, int port) {
        if (port != -1) {
            return port;
        }
        return "https".equalsIgnoreCase(scheme) ? 443 : 80;
    }

    /**
     * Compara apenas o host, sem diferenciar maiúsculas. Usado para conferir
     * o destino de um pedido de autenticação HTTP.
     */
    public static boolean sameHost(String first, String second) {
        if (first == null || second == null) {
            return false;
        }
        String a = first.trim();
        String b = second.trim();
        if (a.isEmpty() || b.isEmpty()) {
            return false;
        }
        return a.equalsIgnoreCase(b);
    }

    static boolean isSameServerUrl(String first, String second) {
        try {
            java.net.URI a = new java.net.URI(UrlRules.normalize(first));
            java.net.URI b = new java.net.URI(UrlRules.normalize(second));
            return isSameServer(a.getScheme(), a.getHost(), a.getPort(),
                    b.getScheme(), b.getHost(), b.getPort());
        } catch (Exception ignored) {
            return false;
        }
    }

    public static String authorization(String user, String pass) {
        String safeUser = user == null ? "" : user;
        String safePass = pass == null ? "" : pass;
        String raw = safeUser + ":" + safePass;
        return "Basic " + Base64.getEncoder().encodeToString(
                raw.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Gera o Basic Auth apenas quando há usuário ou senha preenchidos, para
     * não enviar um cabeçalho vazio que alguns proxies recusam.
     */
    public static String optionalAuthorization(String user, String pass) {
        boolean noUser = user == null || user.isEmpty();
        boolean noPass = pass == null || pass.isEmpty();
        if (noUser && noPass) {
            return "";
        }
        return authorization(user, pass);
    }
}
