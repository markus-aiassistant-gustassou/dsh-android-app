package dev.markus.dsh.diagnostics;



/**
 * Regras puras para identificar a versão do WebView no User-Agent.
 */
public final class DiagnosticsRules {

    private static final int MIN_RECOMMENDED_CHROME = 116;

    private DiagnosticsRules() {
    }

    static String chromeVersion(String userAgent) {
        if (userAgent == null) {
            return "";
        }
        int index = userAgent.indexOf("Chrome/");
        if (index < 0) {
            return "";
        }
        int start = index + "Chrome/".length();
        int end = start;
        while (end < userAgent.length()) {
            char c = userAgent.charAt(end);
            if (c == ' ' || c == ';' || c == ')' || c == '\t' || c == '\n') {
                break;
            }
            end++;
        }
        return end > start ? userAgent.substring(start, end) : "";
    }

    static int major(String version) {
        if (version == null) {
            return 0;
        }
        String trimmed = version.trim();
        int end = 0;
        while (end < trimmed.length() && Character.isDigit(trimmed.charAt(end))) {
            end++;
        }
        if (end == 0) {
            return 0;
        }
        try {
            return Integer.parseInt(trimmed.substring(0, end));
        } catch (NumberFormatException error) {
            return 0;
        }
    }

    static boolean compatRecommended(int chromeMajor) {
        return chromeMajor > 0 && chromeMajor < MIN_RECOMMENDED_CHROME;
    }
}
