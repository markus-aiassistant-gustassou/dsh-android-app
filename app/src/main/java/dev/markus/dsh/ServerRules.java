package dev.markus.dsh;

/**
 * Regra pura para saber se uma URL pertence ao mesmo servidor configurado.
 */
final class ServerRules {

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
}
