package dev.markus.dsh.connection;

import java.nio.charset.StandardCharsets;
import java.util.Base64;



/**
 * Regra pura para saber se uma URL pertence ao mesmo servidor configurado.
 */
public final class ServerRules {

    private ServerRules() {
    }

    static boolean isSameServer(String baseScheme, String baseHost, int basePort,
                                String scheme, String host, int port) {
        if (!"http".equals(scheme) && !"https".equals(scheme)) {
            return false;
        }
        if (baseHost == null || !baseHost.equalsIgnoreCase(host)) {
            return false;
        }
        return effectivePort(baseScheme, basePort) == effectivePort(scheme, port);
    }

    static int effectivePort(String scheme, int port) {
        if (port != -1) {
            return port;
        }
        return "https".equals(scheme) ? 443 : 80;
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
