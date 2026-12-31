package dev.markus.dsh.browser;

import dev.markus.dsh.connection.ServerAddresses;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Regras puras do endereço do navegador nativo, sem dependência do Android.
 *
 * Espelha a validação do painel Navegador do DSH: endereço sem esquema vira
 * https, host com porta sem esquema não é tratado como esquema, e o limite de
 * tamanho é o mesmo dos dois lados. Só http e https passam; credencial
 * embutida é recusada e nenhum endereço pode apontar para um servidor DSH
 * configurado, para o navegador nunca virar cliente do próprio servidor com
 * as credenciais guardadas no app.
 */
public final class BrowserUrlRules {

    public enum Error {
        EMPTY,
        TOO_LONG,
        INVALID,
        PROTOCOL,
        CREDENTIALS,
        SERVER
    }

    public static final class Result {
        public final boolean ok;
        public final String url;
        public final Error error;

        private Result(boolean ok, String url, Error error) {
            this.ok = ok;
            this.url = url;
            this.error = error;
        }

        static Result success(String url) {
            return new Result(true, url, null);
        }

        static Result failure(Error error) {
            return new Result(false, null, error);
        }
    }

    static final int MAX_URL_LENGTH = 16 * 1024;

    // Um "host:porta" sem esquema não é esquema: depois dos dois pontos vem
    // número seguido de fim, barra, query ou fragmento.
    private static final Pattern SCHEME = Pattern.compile(
            "^[A-Za-z][A-Za-z0-9+.-]*:(?!\\d+(?:[/?#]|$))");

    private BrowserUrlRules() {
    }

    public static Result parse(String raw) {
        return parse(raw, null);
    }

    public static Result parse(String raw, List<String> serverUrls) {
        String trimmed = raw == null ? "" : raw.trim();
        if (trimmed.isEmpty()) {
            return Result.failure(Error.EMPTY);
        }
        if (trimmed.length() > MAX_URL_LENGTH) {
            return Result.failure(Error.TOO_LONG);
        }
        String candidate = SCHEME.matcher(trimmed).find()
                ? trimmed : "https://" + trimmed;
        URI uri;
        try {
            uri = new URI(candidate);
        } catch (URISyntaxException error) {
            return Result.failure(Error.INVALID);
        }
        String scheme = uri.getScheme();
        if (scheme != null) {
            scheme = scheme.toLowerCase(Locale.ROOT);
        }
        if (!"http".equals(scheme) && !"https".equals(scheme)) {
            return Result.failure(Error.PROTOCOL);
        }
        if (uri.getRawUserInfo() != null) {
            return Result.failure(Error.CREDENTIALS);
        }
        String host = uri.getHost();
        if (host == null || host.isEmpty()) {
            return Result.failure(Error.INVALID);
        }
        int port = uri.getPort();
        if (port > 65535) {
            return Result.failure(Error.INVALID);
        }
        List<String> servers = serverUrls == null
                ? Collections.<String>emptyList() : serverUrls;
        if (ServerAddresses.isConfiguredServer(scheme, host, port, servers)) {
            return Result.failure(Error.SERVER);
        }
        return Result.success(scheme + "://" + hostForUrl(host)
                + (port >= 0 ? ":" + port : "")
                + nullToEmpty(uri.getRawPath())
                + queryAndFragment(uri));
    }

    /**
     * Verdadeiro para qualquer pedido HTTP(S) que aponte para um servidor DSH
     * configurado, inclusive subrecursos, iframes e destinos de redirecionamento.
     * Diferente de parse, nao valida nem reescreve o endereco: so responde se o
     * pedido precisa ser barrado antes de sair do aparelho.
     */
    public static boolean isConfiguredServerRequest(String raw,
                                                    List<String> serverUrls) {
        if (raw == null || serverUrls == null || serverUrls.isEmpty()) {
            return false;
        }
        String trimmed = raw.trim();
        if (trimmed.isEmpty()) {
            return false;
        }
        try {
            URI uri = new URI(trimmed);
            String scheme = uri.getScheme();
            String host = uri.getHost();
            if (scheme == null || host == null || host.isEmpty()) {
                return false;
            }
            scheme = scheme.toLowerCase(Locale.ROOT);
            if (!"http".equals(scheme) && !"https".equals(scheme)) {
                return false;
            }
            return ServerAddresses.isConfiguredServer(
                    scheme, host, uri.getPort(), serverUrls);
        } catch (URISyntaxException error) {
            return false;
        }
    }

    private static String hostForUrl(String host) {
        String lower = host.toLowerCase(Locale.ROOT);
        if (lower.indexOf(':') >= 0 && !lower.startsWith("[")) {
            return "[" + lower + "]";
        }
        return lower;
    }

    private static String queryAndFragment(URI uri) {
        StringBuilder builder = new StringBuilder();
        if (uri.getRawQuery() != null) {
            builder.append('?').append(uri.getRawQuery());
        }
        if (uri.getRawFragment() != null) {
            builder.append('#').append(uri.getRawFragment());
        }
        return builder.toString();
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
