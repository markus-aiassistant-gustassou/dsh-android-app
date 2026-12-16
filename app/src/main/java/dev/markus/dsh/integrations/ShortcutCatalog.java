package dev.markus.dsh.integrations;

import java.util.ArrayList;
import java.util.List;



/**
 * Quais atalhos o ícone deve mostrar. Configurar é a saída de emergência para
 * abrir as configurações e não pode sumir.
 */
public final class ShortcutCatalog {

    static final String ID_RELOAD = "reload";
    static final String ID_VOICE = "voice";
    static final String ID_NEW_CHAT = "newChat";
    static final String ID_SETTINGS = "settings";

    private ShortcutCatalog() {
    }

    static List<String> active(boolean reloadEnabled) {
        return active(reloadEnabled, false, false);
    }

    static List<String> active(boolean reloadEnabled, boolean voiceEnabled,
                               boolean newChatEnabled) {
        List<String> ids = new ArrayList<>();
        if (reloadEnabled) {
            ids.add(ID_RELOAD);
        }
        if (voiceEnabled) {
            ids.add(ID_VOICE);
        }
        if (newChatEnabled) {
            ids.add(ID_NEW_CHAT);
        }
        ids.add(ID_SETTINGS);
        return ids;
    }
}
