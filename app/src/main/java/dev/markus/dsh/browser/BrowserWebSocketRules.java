package dev.markus.dsh.browser;

import java.net.URI;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Bloqueia WebSocket para os mesmos hosts e portas dos servidores DSH
 * configurados. O WebView nao intercepta o handshake pelo cliente, entao a
 * barreira roda em JavaScript no inicio do documento e compara host e porta
 * normalizados com a lista gerada aqui.
 */
public final class BrowserWebSocketRules {

    public static final class Endpoint {
        public final String host;
        public final int port;

        Endpoint(String host, int port) {
            this.host = host;
            this.port = port;
        }

        @Override
        public boolean equals(Object other) {
            if (!(other instanceof Endpoint)) {
                return false;
            }
            Endpoint endpoint = (Endpoint) other;
            return port == endpoint.port && host.equals(endpoint.host);
        }

        @Override
        public int hashCode() {
            return 31 * host.hashCode() + port;
        }
    }

    private BrowserWebSocketRules() {
    }

    public static List<Endpoint> blockedEndpoints(List<String> serverUrls) {
        if (serverUrls == null || serverUrls.isEmpty()) {
            return Collections.emptyList();
        }
        Set<String> seen = new LinkedHashSet<>();
        List<Endpoint> endpoints = new ArrayList<>();
        for (String raw : serverUrls) {
            if (raw == null || raw.trim().isEmpty()) {
                continue;
            }
            try {
                URI uri = new URI(raw.trim());
                String scheme = lower(uri.getScheme());
                String host = normalizeHost(uri.getHost());
                if (host.isEmpty()
                        || (!"http".equals(scheme) && !"https".equals(scheme))) {
                    continue;
                }
                int port = effectivePort(scheme, uri.getPort());
                if (port <= 0 || port > 65535) {
                    continue;
                }
                Endpoint endpoint = new Endpoint(host, port);
                if (seen.add(host + ":" + port)) {
                    endpoints.add(endpoint);
                }
            } catch (Exception ignored) {
                // Endereco guardado invalido nao vira regra de bloqueio.
            }
        }
        return Collections.unmodifiableList(endpoints);
    }

    public static boolean isBlocked(String wsUrl, List<String> serverUrls) {
        if (wsUrl == null || wsUrl.trim().isEmpty()) {
            return false;
        }
        try {
            URI uri = new URI(wsUrl.trim());
            String scheme = lower(uri.getScheme());
            if (!"ws".equals(scheme) && !"wss".equals(scheme)) {
                return false;
            }
            String host = normalizeHost(uri.getHost());
            if (host.isEmpty()) {
                return false;
            }
            int port = effectivePort(scheme, uri.getPort());
            for (Endpoint endpoint : blockedEndpoints(serverUrls)) {
                if (endpoint.host.equals(host) && endpoint.port == port) {
                    return true;
                }
            }
        } catch (Exception ignored) {
            return false;
        }
        return false;
    }

    public static String documentStartScript(List<String> serverUrls) {
        StringBuilder blocked = new StringBuilder();
        for (Endpoint endpoint : blockedEndpoints(serverUrls)) {
            if (blocked.length() > 0) {
                blocked.append(',');
            }
            blocked.append("{\"h\":\"").append(jsString(endpoint.host))
                    .append("\",\"p\":").append(endpoint.port).append('}');
        }
        return "(function(){\n"
                + "if(window.__dshWebSocketBlocked)return;"
                + "window.__dshWebSocketBlocked=true;\n"
                + "var blocked=[" + blocked + "];\n"
                + "var NativeWebSocket=window.WebSocket;\n"
                + "function normalizeHost(value){return String(value||'')"
                + ".toLowerCase().replace(/^\\[|\\]$/g,'');}\n"
                + "function blockedTarget(input){\n"
                + "var parsed;try{parsed=new URL(String(input),"
                + "document.baseURI||location.href);}catch(error){return false;}\n"
                + "if(parsed.protocol!=='ws:'&&parsed.protocol!=='wss:')"
                + "return false;\n"
                + "var host=normalizeHost(parsed.hostname);\n"
                + "var port=parsed.port?Number(parsed.port):"
                + "(parsed.protocol==='wss:'?443:80);\n"
                + "for(var i=0;i<blocked.length;i++){"
                + "if(blocked[i].h===host&&blocked[i].p===port)return true;}"
                + "return false;}\n"
                + "function BlockedWebSocket(url,protocols){\n"
                + "if(blockedTarget(url)){throw new DOMException("
                + "'Conexao WebSocket bloqueada pelo app','SecurityError');}\n"
                + "if(protocols===undefined)return new NativeWebSocket(url);\n"
                + "return new NativeWebSocket(url,protocols);}\n"
                + "if(typeof NativeWebSocket==='function'){\n"
                + "BlockedWebSocket.prototype=NativeWebSocket.prototype;\n"
                + "var constants=['CONNECTING','OPEN','CLOSING','CLOSED'];\n"
                + "for(var c=0;c<constants.length;c++){try{"
                + "Object.defineProperty(BlockedWebSocket,constants[c],{"
                + "value:NativeWebSocket[constants[c]],enumerable:true});"
                + "}catch(error){}}\n"
                + "try{window.WebSocket=BlockedWebSocket;}catch(error){try{"
                + "Object.defineProperty(window,'WebSocket',{value:BlockedWebSocket,"
                + "writable:true,configurable:true});}catch(ignored){}}\n"
                + "}\n"
                + "var NativeWebSocketStream=window.WebSocketStream;\n"
                + "if(typeof NativeWebSocketStream==='function'){\n"
                + "function BlockedWebSocketStream(url,options){\n"
                + "if(blockedTarget(url)){throw new DOMException("
                + "'Conexao WebSocket bloqueada pelo app','SecurityError');}\n"
                + "return options===undefined?new NativeWebSocketStream(url):"
                + "new NativeWebSocketStream(url,options);}\n"
                + "BlockedWebSocketStream.prototype=NativeWebSocketStream.prototype;\n"
                + "try{window.WebSocketStream=BlockedWebSocketStream;}"
                + "catch(error){}}\n"
                + "})();";
    }

    private static int effectivePort(String scheme, int port) {
        if (port >= 0) {
            return port;
        }
        if ("https".equals(scheme) || "wss".equals(scheme)) {
            return 443;
        }
        return 80;
    }

    private static String normalizeHost(String host) {
        String value = host == null ? "" : host.trim().toLowerCase(Locale.ROOT);
        if (value.startsWith("[")) {
            value = value.substring(1);
        }
        if (value.endsWith("]")) {
            value = value.substring(0, value.length() - 1);
        }
        return value;
    }

    private static String lower(String value) {
        return value == null ? "" : value.toLowerCase(Locale.ROOT);
    }

    private static String jsString(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\n", "\\n").replace("\r", "\\r");
    }
}
