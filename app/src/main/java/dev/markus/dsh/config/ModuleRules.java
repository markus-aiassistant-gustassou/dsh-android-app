package dev.markus.dsh.config;

import java.util.Map;



/**
 * Regras puras de ativação dos módulos.
 *
 * Um módulo filho guarda o próprio valor, mas só fica efetivo quando todos os
 * pais também estão ligados.
 */
public final class ModuleRules {

    private ModuleRules() {
    }

    static boolean effective(ModuleId id, Map<ModuleId, Boolean> raw) {
        boolean value = raw.containsKey(id)
                ? Boolean.TRUE.equals(raw.get(id))
                : ModuleRegistry.defaultEnabled(id);
        if (!value) {
            return false;
        }
        ModuleId parent = ModuleRegistry.parentOf(id);
        return parent == null || effective(parent, raw);
    }
}
