package dev.markus.dsh.config;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;





public class CustomProfileRulesTest {

    private static ProfileSettings settings(String theme, String slots) {
        Map<String, String> values = new HashMap<>();
        values.put(ProfileSettings.KEY_THEME, theme);
        values.put(ProfileSettings.KEY_BAR_SLOTS, slots);
        return ProfileSettings.from(values);
    }

    private static final class Fixture {
        final List<CustomProfile> profiles = new ArrayList<>();
        final CustomProfile first = add(1, "Trabalho", "2", "6");
        final CustomProfile second = add(2, "Noite", "1", "4");

        private CustomProfile add(long id, String name, String theme, String slots) {
            CustomProfile profile = new CustomProfile(id, name, settings(theme, slots));
            profiles.add(profile);
            return profile;
        }
    }

    @Test
    public void nameIsTrimmedAndNotEmpty() {
        assertEquals("Noite", CustomProfileRules.normalizeName("  Noite  "));
        assertEquals(CustomProfileRules.NameError.EMPTY,
                CustomProfileRules.nameError("   ", new ArrayList<>(), null));
        assertEquals(CustomProfileRules.NameError.EMPTY,
                CustomProfileRules.nameError(null, new ArrayList<>(), null));
    }

    @Test
    public void nameHasMaximumLength() {
        String longName = "1234567890123456789012345678901";
        assertEquals(31, longName.length());
        assertEquals(CustomProfileRules.NameError.TOO_LONG,
                CustomProfileRules.nameError(longName, new ArrayList<>(), null));
        assertNull(CustomProfileRules.nameError(
                "123456789012345678901234567890", new ArrayList<>(), null));
    }

    @Test
    public void duplicateNameIgnoresCaseAndTheEditedProfile() {
        Fixture fixture = new Fixture();
        assertEquals(CustomProfileRules.NameError.DUPLICATE,
                CustomProfileRules.nameError("trabalho", fixture.profiles, null));
        assertEquals(CustomProfileRules.NameError.DUPLICATE,
                CustomProfileRules.nameError("  NOITE ", fixture.profiles, null));
        assertNull(CustomProfileRules.nameError("Trabalho", fixture.profiles, fixture.first.id()));
        assertSame(fixture.first,
                CustomProfileRules.findNameConflict("TRABALHO", fixture.profiles, null));
    }

    @Test
    public void limitIsTwentyProfiles() {
        assertTrue(CustomProfileRules.canAdd(19));
        assertFalse(CustomProfileRules.canAdd(20));
    }

    @Test
    public void duplicateSettingsAreBlockedExceptForTheSameProfile() {
        Fixture fixture = new Fixture();
        ProfileSettings sameAsFirst = settings("2", "6");
        assertSame(fixture.first,
                CustomProfileRules.findDuplicateSettings(sameAsFirst, fixture.profiles, null));
        assertNull(CustomProfileRules.findDuplicateSettings(
                sameAsFirst, fixture.profiles, fixture.first.id()));
        assertNull(CustomProfileRules.findDuplicateSettings(
                settings("0", "6"), fixture.profiles, null));
        assertNull(CustomProfileRules.findDuplicateSettings(null, fixture.profiles, null));
    }

    @Test
    public void encodedAccessProfilesKeepIdentityAndDuplicateDetectionAfterTime() throws Exception {
        AccessProfile profile = new AccessProfile(1L, "PC", "http://192.0.2.10:3080",
                new ArrayList<>(), "usuario", "v1:abc:def", false);
        AccessProfileSnapshot snapshot = new AccessProfileSnapshot(
                new ArrayList<>(java.util.Collections.singletonList(profile)), 1L);
        Map<String, String> savedValues = new HashMap<>();
        savedValues.put(ProfileSettings.KEY_THEME, "2");
        savedValues.put(ProfileSettings.KEY_ACCESS_PROFILES,
                AccessProfileSnapshotCodec.encodeStored(snapshot));
        CustomProfile saved = new CustomProfile(7L, "Trabalho",
                ProfileSettings.from(savedValues));
        Thread.sleep(1100L);
        Map<String, String> currentValues = new HashMap<>(savedValues);
        currentValues.put(ProfileSettings.KEY_ACCESS_PROFILES,
                AccessProfileSnapshotCodec.encodeStored(snapshot));
        ProfileSettings current = ProfileSettings.from(currentValues);
        List<CustomProfile> profiles = new ArrayList<>();
        profiles.add(saved);
        assertSame(saved, CustomProfileRules.findCurrent(profiles, current));
        assertSame(saved, CustomProfileRules.findDuplicateSettings(current, profiles, null));
    }

    @Test
    public void currentProfileUsesFirstMatchingSavedProfile() {
        Fixture fixture = new Fixture();
        CustomProfile current = CustomProfileRules.findCurrent(
                fixture.profiles, settings("1", "4"));
        assertSame(fixture.second, current);
        assertNull(CustomProfileRules.findCurrent(fixture.profiles, settings("2", "8")));
    }

    @Test
    public void olderProfileWithoutAllFieldsStillMatches() {
        Fixture fixture = new Fixture();
        Map<String, String> onlyTheme = new HashMap<>();
        onlyTheme.put(ProfileSettings.KEY_THEME, "1");
        CustomProfile old = new CustomProfile(3, "Antigo",
                ProfileSettings.from(onlyTheme));
        fixture.profiles.add(old);
        Map<String, String> currentValues =
                new HashMap<>(ProfileSettings.defaults().values());
        currentValues.put(ProfileSettings.KEY_THEME, "1");
        assertSame(old, CustomProfileRules.findCurrent(
                fixture.profiles, ProfileSettings.from(currentValues)));
    }

    @Test
    public void partialProfileWithOnlyTouchModeOffDoesNotMatchDarkThemeCurrent() {
        Map<String, String> onlyTouchMode = new HashMap<>();
        onlyTouchMode.put(ModuleId.TOUCH.key(), "false");
        CustomProfile partial = new CustomProfile(4, "Legado",
                ProfileSettings.from(onlyTouchMode));
        List<CustomProfile> profiles = new ArrayList<>();
        profiles.add(partial);

        Map<String, String> currentValues =
                new HashMap<>(ProfileSettings.defaults().values());
        currentValues.put(ModuleId.TOUCH.key(), "false");
        currentValues.put(ProfileSettings.KEY_THEME,
                String.valueOf(AppConfig.THEME_DARK));
        ProfileSettings current = ProfileSettings.from(currentValues);

        assertNull(CustomProfileRules.findCurrent(profiles, current));
    }

    @Test
    public void partialProfileWithOnlyTouchModeOffMatchesDefaultsWithTouchModeOff() {
        Map<String, String> onlyTouchMode = new HashMap<>();
        onlyTouchMode.put(ModuleId.TOUCH.key(), "false");
        CustomProfile partial = new CustomProfile(4, "Legado",
                ProfileSettings.from(onlyTouchMode));
        List<CustomProfile> profiles = new ArrayList<>();
        profiles.add(partial);

        Map<String, String> currentValues =
                new HashMap<>(ProfileSettings.defaults().values());
        currentValues.put(ModuleId.TOUCH.key(), "false");
        ProfileSettings current = ProfileSettings.from(currentValues);

        assertSame(partial, CustomProfileRules.findCurrent(profiles, current));
    }

    @Test
    public void exactProfileWinsOverOlderPartialProfile() {
        Fixture fixture = new Fixture();
        Map<String, String> onlyTheme = new HashMap<>();
        onlyTheme.put(ProfileSettings.KEY_THEME, "1");
        CustomProfile old = new CustomProfile(3, "Antigo",
                ProfileSettings.from(onlyTheme));
        fixture.profiles.add(0, old);
        assertSame(fixture.second, CustomProfileRules.findCurrent(
                fixture.profiles, settings("1", "4")));
    }

    private static ProfileSettings currentWithAccess(String theme, String access) {
        Map<String, String> values =
                new HashMap<>(ProfileSettings.defaults().values());
        values.put(ProfileSettings.KEY_THEME, theme);
        if (access != null) {
            values.put(ProfileSettings.KEY_ACCESS_PROFILES, access);
        }
        return ProfileSettings.from(values);
    }

    private static CustomProfile partialWithAccess(long id, String name,
                                                   String theme, String access) {
        Map<String, String> values = new HashMap<>();
        values.put(ProfileSettings.KEY_THEME, theme);
        values.put(ProfileSettings.KEY_ACCESS_PROFILES, access);
        return new CustomProfile(id, name, ProfileSettings.from(values));
    }

    @Test
    public void olderProfileWithDifferentAccessProfilesDoesNotMatch() {
        List<CustomProfile> profiles = new ArrayList<>();
        profiles.add(partialWithAccess(5, "Com acesso", "1", "snapshot-a"));

        assertNull(CustomProfileRules.findCurrent(profiles,
                currentWithAccess("1", "snapshot-b")));
        assertNull(CustomProfileRules.findCurrent(profiles,
                currentWithAccess("1", null)));
    }

    @Test
    public void olderProfileWithSameAccessProfilesMatches() {
        CustomProfile partial = partialWithAccess(5, "Com acesso", "1", "snapshot-a");
        List<CustomProfile> profiles = new ArrayList<>();
        profiles.add(partial);

        assertSame(partial, CustomProfileRules.findCurrent(profiles,
                currentWithAccess("1", "snapshot-a")));
    }

    @Test
    public void legacyProfileWithoutAccessProfilesStillMatchesByScalars() {
        Map<String, String> onlyTheme = new HashMap<>();
        onlyTheme.put(ProfileSettings.KEY_THEME, "1");
        CustomProfile legacy = new CustomProfile(6, "Legado",
                ProfileSettings.from(onlyTheme));
        List<CustomProfile> profiles = new ArrayList<>();
        profiles.add(legacy);

        assertSame(legacy, CustomProfileRules.findCurrent(profiles,
                currentWithAccess("1", "snapshot-a")));
    }

    @Test
    public void emptySavedSettingsNeverMatch() {
        Fixture fixture = new Fixture();
        fixture.profiles.add(0, new CustomProfile(0, "Vazio",
                ProfileSettings.from(new HashMap<>())));
        assertSame(fixture.first, CustomProfileRules.findCurrent(
                fixture.profiles, settings("2", "6")));
    }

    @Test
    public void factoryDefaultsMatchIgnoresAccessProfilesAndMissingKeys() {
        Map<String, String> onlyAccess = new HashMap<>(ProfileSettings.defaults().values());
        onlyAccess.put(ProfileSettings.KEY_ACCESS_PROFILES, "qualquer");
        assertTrue(CustomProfileRules.matchesFactoryDefaults(
                ProfileSettings.from(onlyAccess)));

        assertTrue(CustomProfileRules.matchesFactoryDefaults(
                ProfileSettings.from(new HashMap<>())));

        Map<String, String> divergente = new HashMap<>(ProfileSettings.defaults().values());
        divergente.put(ModuleId.APP_LOCK.key(), "true");
        assertFalse(CustomProfileRules.matchesFactoryDefaults(
                ProfileSettings.from(divergente)));

        Map<String, String> novoCampo = new HashMap<>();
        novoCampo.put(ProfileSettings.KEY_FLOATING_BAR_X, "-1.0");
        assertTrue(CustomProfileRules.matchesFactoryDefaults(
                ProfileSettings.from(novoCampo)));
        assertFalse(CustomProfileRules.matchesFactoryDefaults(null));
    }
}
