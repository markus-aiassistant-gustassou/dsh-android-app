package dev.markus.dsh.integrations;

import java.util.List;



/**
 * Escolhe o texto devolvido pelo serviço de reconhecimento de voz.
 */
public final class VoiceRules {

    private VoiceRules() {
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
