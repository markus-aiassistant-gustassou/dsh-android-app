package dev.markus.dsh.config;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Regras puras de importação de perfis: valida nomes, configurações repetidas
 * e o limite total, renomeando conflitos de nome de forma determinística.
 */
public final class CustomProfileImportRules {

    public static final class ImportPlan {
        public final List<CustomProfile> accepted;
        public final int imported;
        public final int ignored;

        ImportPlan(List<CustomProfile> accepted, int ignored) {
            this.accepted = Collections.unmodifiableList(accepted);
            this.imported = accepted.size();
            this.ignored = ignored;
        }
    }

    private CustomProfileImportRules() {
    }

    public static ImportPlan plan(List<CustomProfile> imported,
                                  List<CustomProfile> existing) {
        List<CustomProfile> working = new ArrayList<>();
        if (existing != null) {
            working.addAll(existing);
        }
        List<CustomProfile> accepted = new ArrayList<>();
        int ignored = 0;
        if (imported != null) {
            for (CustomProfile profile : imported) {
                if (profile == null || profile.settings() == null
                        || profile.settings().isEmpty()
                        || CustomProfileRules.isFactoryDefault(
                                profile.settings())) {
                    ignored++;
                    continue;
                }
                String name = CustomProfileRules.normalizeName(profile.name());
                if (name.isEmpty()
                        || name.length() > CustomProfileRules.MAX_NAME_LENGTH) {
                    ignored++;
                    continue;
                }
                if (!CustomProfileRules.canAdd(working.size())) {
                    ignored++;
                    continue;
                }
                if (CustomProfileRules.findDuplicateSettings(
                        profile.settings(), working, null) != null) {
                    ignored++;
                    continue;
                }
                String uniqueName = uniqueName(name, working);
                CustomProfile acceptedProfile = new CustomProfile(
                        working.size() + 1L, uniqueName, profile.settings());
                working.add(acceptedProfile);
                accepted.add(acceptedProfile);
            }
        }
        return new ImportPlan(accepted, ignored);
    }

    private static String uniqueName(String name, List<CustomProfile> existing) {
        if (CustomProfileRules.findNameConflict(name, existing, null) == null) {
            return name;
        }
        int counter = 2;
        while (true) {
            String suffix = " (" + counter + ")";
            String base = name;
            if (base.length() + suffix.length() > CustomProfileRules.MAX_NAME_LENGTH) {
                int keep = Math.max(0,
                        CustomProfileRules.MAX_NAME_LENGTH - suffix.length());
                base = base.substring(0, keep).trim();
            }
            String candidate = base + suffix;
            if (CustomProfileRules.findNameConflict(candidate, existing, null) == null) {
                return candidate;
            }
            counter++;
        }
    }
}
