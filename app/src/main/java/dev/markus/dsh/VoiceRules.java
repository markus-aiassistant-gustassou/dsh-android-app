package dev.markus.dsh;

import java.util.List;

/**
 * Escolhe o texto devolvido pelo serviço de reconhecimento de voz.
 */
final class VoiceRules {

    private VoiceRules() {
    }

    static String firstResult(List<String> results) {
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
