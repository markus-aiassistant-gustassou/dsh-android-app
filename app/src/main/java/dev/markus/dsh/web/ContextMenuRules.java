package dev.markus.dsh.web;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Decide quais ações o menu de contexto nativo oferece para um link ou imagem.
 */
public final class ContextMenuRules {

    public enum Target {
        LINK,
        IMAGE,
        IMAGE_LINK
    }

    public enum Action {
        COPY_LINK,
        OPEN_BROWSER,
        DOWNLOAD_IMAGE
    }

    private ContextMenuRules() {
    }

    public static List<Action> actionsFor(Target target) {
        if (target == null) {
            return Collections.emptyList();
        }
        if (target == Target.LINK) {
            return Arrays.asList(Action.COPY_LINK, Action.OPEN_BROWSER);
        }
        return Arrays.asList(Action.COPY_LINK, Action.OPEN_BROWSER,
                Action.DOWNLOAD_IMAGE);
    }
}
