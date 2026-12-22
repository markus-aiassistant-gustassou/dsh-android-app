package dev.markus.dsh.integrations;

import java.util.List;
import java.util.Locale;



/**
 * Escolhe o texto devolvido pelo serviço de reconhecimento de voz.
 */
public final class VoiceRules {

    private VoiceRules() {
    }

    public static String languageTag(Locale locale) {
        if (locale == null) {
            return "pt-BR";
        }
        String language = locale.getLanguage();
        if (language == null || language.isEmpty() || "und".equals(language)) {
            return "pt-BR";
        }
        // O app só tem inglês, português, espanhol e chinês; fora deles a
        // interface cai para o inglês, e o ditado acompanha.
        switch (language) {
            case "pt":
                return "pt-BR";
            case "es":
                return "es";
            case "zh":
                return "zh-CN";
            default:
                return "en";
        }
    }

    public static String firstResult(List<String> results) {
        if (results == null) {
            return "";
        }
        for (String item : results) {
            if (item == null) {
                continue;
            }
            String text = item.trim();
            if (!text.isEmpty()) {
                return text;
            }
        }
        return "";
    }
}
