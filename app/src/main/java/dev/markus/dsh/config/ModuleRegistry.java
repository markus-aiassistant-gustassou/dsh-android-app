package dev.markus.dsh.config;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;



/**
 * Catálogo ordenado de módulos. A tela Configurar percorre esta lista para
 * mostrar os interruptores.
 */
public final class ModuleRegistry {

    private static final List<ModuleId> ALL = Collections.unmodifiableList(
            Arrays.asList(ModuleId.values()));

    private ModuleRegistry() {
    }

    static List<ModuleId> all() {
        return ALL;
    }

    static boolean defaultEnabled(ModuleId id) {
        return id.defaultEnabled();
    }

    static ModuleId parentOf(ModuleId id) {
        return id.parent();
    }
}
