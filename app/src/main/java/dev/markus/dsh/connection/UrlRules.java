package dev.markus.dsh.connection;

import java.net.URI;
import java.net.URISyntaxException;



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
        while (url.endsWith("/")) {
            url = url.substring(0, url.length() - 1);
        }
        return url;
    }

    /**
     * Devolve a mensagem de erro, ou null quando o endereço serve.
     */
    public static String validate(String raw) {
        String url = normalize(raw);
        if (url.isEmpty()) {
            return "Informe o endereço do DSH.";
        }
        URI uri;
        try {
            uri = new URI(url);
        } catch (URISyntaxException e) {
            return "Endereço inválido.";
        }
        String scheme = uri.getScheme();
        if (scheme == null || (!"http".equals(scheme) && !"https".equals(scheme))) {
            return "O endereço precisa começar com http:// ou https://.";
        }
        String host = uri.getHost();
        if (host == null || host.isEmpty()) {
            return "Endereço sem host válido.";
        }
        return null;
    }

    static boolean hasValidScheme(String raw) {
        return validate(raw) == null;
    }
}
