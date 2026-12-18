package dev.markus.dsh.web;

import java.util.Locale;

/**
 * Regras puras para abrir links fora do WebView sem entregar ao Android
 * esquemas arbitrários como file, content, intent, javascript ou blob.
 */
public final class ExternalLinkRules {

    private ExternalLinkRules() {
    }

    public static boolean isAllowedScheme(String scheme) {
        if (scheme == null) {
            return false;
        }
        String normalized = scheme.trim().toLowerCase(Locale.ROOT);
        return "http".equals(normalized)
                || "https".equals(normalized)
                || "mailto".equals(normalized)
                || "tel".equals(normalized);
    }
}
