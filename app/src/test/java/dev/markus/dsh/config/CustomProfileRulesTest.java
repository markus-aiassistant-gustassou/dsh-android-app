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
        assertSame(old, CustomProfileRules.findCurrent(
                fixture.profiles, settings("1", "8")));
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

    @Test
    public void emptySavedSettingsNeverMatch() {
        Fixture fixture = new Fixture();
        fixture.profiles.add(0, new CustomProfile(0, "Vazio",
                ProfileSettings.from(new HashMap<>())));
        assertSame(fixture.first, CustomProfileRules.findCurrent(
                fixture.profiles, settings("2", "6")));
    }
}
