package dev.markus.dsh.config;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class CustomProfileImportRulesTest {

    private static ProfileSettings settings(String theme, String animation) {
        Map<String, String> values = new HashMap<>();
        values.put(ProfileSettings.KEY_THEME, theme);
        values.put(ProfileSettings.KEY_ANIMATION, animation);
        return ProfileSettings.from(values);
    }

    private static CustomProfile profile(long id, String name, ProfileSettings settings) {
        return new CustomProfile(id, name, settings);
    }

    @Test
    public void renamesConflictingNamesWithinTheLengthLimit() {
        List<CustomProfile> existing = new ArrayList<>();
        existing.add(profile(1, "Trabalho", settings("2", "200")));
        List<CustomProfile> imported = new ArrayList<>();
        imported.add(profile(2, "trabalho", settings("1", "120")));

        CustomProfileImportRules.ImportPlan plan =
                CustomProfileImportRules.plan(imported, existing);

        assertEquals(1, plan.imported);
        assertEquals(0, plan.ignored);
        assertEquals("trabalho (2)", plan.accepted.get(0).name());

        String longName = "123456789012345678901234567890";
        existing.clear();
        existing.add(profile(1, longName, settings("2", "200")));
        imported.clear();
        imported.add(profile(2, longName, settings("1", "120")));
        CustomProfileImportRules.ImportPlan renamed =
                CustomProfileImportRules.plan(imported, existing);
        assertEquals(1, renamed.imported);
        assertEquals(CustomProfileRules.MAX_NAME_LENGTH,
                renamed.accepted.get(0).name().length());
        assertTrue(renamed.accepted.get(0).name().endsWith(" (2)"));
    }

    @Test
    public void skipsDuplicateSettingsAndInvalidNames() {
        List<CustomProfile> existing = new ArrayList<>();
        existing.add(profile(1, "Trabalho", settings("2", "200")));
        List<CustomProfile> imported = new ArrayList<>();
        imported.add(profile(2, "Cópia", settings("2", "200")));
        imported.add(profile(3, "  ", settings("1", "120")));
        imported.add(profile(4, "1234567890123456789012345678901",
                settings("0", "350")));
        imported.add(profile(5, "A", settings("1", "120")));
        imported.add(profile(6, "B", settings("1", "120")));

        CustomProfileImportRules.ImportPlan plan =
                CustomProfileImportRules.plan(imported, existing);

        assertEquals(1, plan.imported);
        assertEquals(4, plan.ignored);
        assertEquals("A", plan.accepted.get(0).name());
    }

    @Test
    public void skipsProfilesEqualToDefaultSettings() {
        List<CustomProfile> imported = new ArrayList<>();
        imported.add(profile(2, "Padrão", ProfileSettings.defaults()));
        imported.add(profile(3, "Válido", settings("1", "120")));

        CustomProfileImportRules.ImportPlan plan =
                CustomProfileImportRules.plan(imported, new ArrayList<>());

        assertEquals(1, plan.imported);
        assertEquals(1, plan.ignored);
        assertEquals("Válido", plan.accepted.get(0).name());
    }

    @Test
    public void profileDifferingOnlyInAccessProfilesIsNotSkippedAsDefault() {
        java.util.Map<String, String> values =
                new java.util.HashMap<>(ProfileSettings.defaults().values());
        values.put(ProfileSettings.KEY_ACCESS_PROFILES, "snapshot");
        List<CustomProfile> imported = new ArrayList<>();
        imported.add(profile(2, "Só acesso", ProfileSettings.from(values)));

        CustomProfileImportRules.ImportPlan plan =
                CustomProfileImportRules.plan(imported, new ArrayList<>());

        assertEquals(1, plan.imported);
        assertEquals(0, plan.ignored);
    }

    @Test
    public void respectsTheTwentyProfileLimit() {
        List<CustomProfile> existing = new ArrayList<>();
        for (int index = 0; index < 18; index++) {
            existing.add(profile(index + 1, "Existente " + index,
                    settings("2", String.valueOf(1000 + index))));
        }
        List<CustomProfile> imported = new ArrayList<>();
        for (int index = 0; index < 5; index++) {
            imported.add(profile(index + 1, "Importado " + index,
                    settings("1", String.valueOf(2000 + index))));
        }

        CustomProfileImportRules.ImportPlan plan =
                CustomProfileImportRules.plan(imported, existing);

        assertEquals(2, plan.imported);
        assertEquals(3, plan.ignored);
        assertEquals(2, plan.accepted.size());
        assertFalse(plan.accepted.get(0).settings()
                .equals(plan.accepted.get(1).settings()));
    }
}
