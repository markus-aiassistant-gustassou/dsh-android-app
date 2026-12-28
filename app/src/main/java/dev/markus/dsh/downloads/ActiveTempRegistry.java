package dev.markus.dsh.downloads;

import java.util.Collections;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Registro de processo dos temporários de download blob em andamento,
 * guardados pelo caminho absoluto.
 *
 * A instância de NativeDownload nasce e morre com a Activity. Sem este
 * registro, a limpeza da instância nova apagaria o temporário que a
 * instância antiga ainda está copiando para o MediaStore.
 */
public final class ActiveTempRegistry {

    private static final Set<String> ACTIVE =
            Collections.newSetFromMap(new ConcurrentHashMap<>());

    private ActiveTempRegistry() {
    }

    public static void register(String absolutePath) {
        if (absolutePath != null && !absolutePath.isEmpty()) {
            ACTIVE.add(absolutePath);
        }
    }

    public static void clear(String absolutePath) {
        if (absolutePath != null && !absolutePath.isEmpty()) {
            ACTIVE.remove(absolutePath);
        }
    }

    public static boolean isActive(String absolutePath) {
        return absolutePath != null && !absolutePath.isEmpty()
                && ACTIVE.contains(absolutePath);
    }
}
