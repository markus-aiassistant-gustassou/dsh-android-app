package dev.markus.dsh.config;

import java.io.StringWriter;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

public class CustomProfileBundleCodecTest {

    private static CustomProfile profile(long id, String name, String theme, String slots) {
        Map<String, String> values = new HashMap<>();
        values.put(ProfileSettings.KEY_THEME, theme);
        values.put(ProfileSettings.KEY_BAR_SLOTS, slots);
        return new CustomProfile(id, name, ProfileSettings.from(values));
    }

    @Test
    public void roundTripKeepsNamesAndSettingsWithoutCredentials() {
        CustomProfile first = profile(1, "Trabalho", "2", "6");
        CustomProfile second = profile(2, "Noite (café)", "1", "4");

        String encoded = CustomProfileBundleCodec.encode(Arrays.asList(first, second));
        CustomProfileBundleCodec.Decoded decoded =
                CustomProfileBundleCodec.decode(encoded);

        assertNotNull(decoded);
        assertEquals(0, decoded.ignored);
        assertEquals(2, decoded.profiles.size());
        assertEquals("Trabalho", decoded.profiles.get(0).name());
        assertEquals("Noite (café)", decoded.profiles.get(1).name());
        assertEquals(first.settings(), decoded.profiles.get(0).settings());
        assertEquals(second.settings(), decoded.profiles.get(1).settings());
        assertFalse(encoded.contains("setting.pass"));
        assertFalse(encoded.contains("setting.url"));
        assertFalse(encoded.contains("setting.user"));
    }

    @Test
    public void invalidEntryIsCountedAndSkipped() throws Exception {
        CustomProfile valid = profile(1, "Válido", "2", "6");
        Properties bundle = new Properties();
        bundle.setProperty("version", "1");
        bundle.setProperty("count", "2");
        bundle.setProperty("profile.0", CustomProfileCodec.encode(valid));
        bundle.setProperty("profile.1", "lixo");
        StringWriter writer = new StringWriter();
        bundle.store(writer, null);

        CustomProfileBundleCodec.Decoded decoded =
                CustomProfileBundleCodec.decode(writer.toString());

        assertNotNull(decoded);
        assertEquals(1, decoded.profiles.size());
        assertEquals(1, decoded.ignored);
        assertEquals("Válido", decoded.profiles.get(0).name());
    }

    @Test
    public void roundTripKeepsDynamicAccentColor() {
        Map<String, String> values = new HashMap<>();
        values.put(ProfileSettings.KEY_ACCENT, "5");
        CustomProfile original = new CustomProfile(1, "Dinâmica",
                ProfileSettings.from(values));
        CustomProfileBundleCodec.Decoded decoded = CustomProfileBundleCodec.decode(
                CustomProfileBundleCodec.encode(
                        java.util.Collections.singletonList(original)));
        assertNotNull(decoded);
        assertEquals(1, decoded.profiles.size());
        assertEquals("5", decoded.profiles.get(0).settings()
                .get(ProfileSettings.KEY_ACCENT));
    }

    @Test
    public void rejectsMissingVersionOrOversizedBundle() {
        assertNull(CustomProfileBundleCodec.decode(null));
        assertNull(CustomProfileBundleCodec.decode(""));
        assertNull(CustomProfileBundleCodec.decode(
                "version=2\ncount=0\n"));
        assertNull(CustomProfileBundleCodec.decode(
                "version=1\ncount=abc\n"));
        StringBuilder huge = new StringBuilder(
                CustomProfileBundleCodec.MAX_BUNDLE_CHARS + 8);
        for (int index = 0; index <= CustomProfileBundleCodec.MAX_BUNDLE_CHARS; index++) {
            huge.append('x');
        }
        assertNull(CustomProfileBundleCodec.decode(huge.toString()));
    }

    @Test
    public void legacyFileIgnoresNewFieldsInjectedByHand() throws Exception {
        String inner = "version=1\nname=Antigo\nsetting.theme=2\n"
                + "setting.appLock=true\nsetting.accessProfiles=lixo\n"
                + "setting.lockTimeout=0\nsetting.barHidden=true\n"
                + "setting.exportProfilePasswords=true\n";
        Properties bundle = new Properties();
        bundle.setProperty("version", "1");
        bundle.setProperty("count", "1");
        bundle.setProperty("profile.0", inner);
        StringWriter writer = new StringWriter();
        bundle.store(writer, null);

        CustomProfileBundleCodec.Decoded decoded =
                CustomProfileBundleCodec.decode(writer.toString());

        assertNotNull(decoded);
        assertEquals(1, decoded.profiles.size());
        assertEquals("2", decoded.profiles.get(0).settings()
                .get(ProfileSettings.KEY_THEME));
        assertNull(decoded.profiles.get(0).settings().get(ModuleId.APP_LOCK.key()));
        assertNull(decoded.profiles.get(0).settings()
                .get(ProfileSettings.KEY_ACCESS_PROFILES));
        assertNull(decoded.profiles.get(0).settings()
                .get(ProfileSettings.KEY_LOCK_TIMEOUT));
        assertNull(decoded.profiles.get(0).settings()
                .get(ProfileSettings.KEY_BAR_HIDDEN));
        assertNull(decoded.profiles.get(0).settings()
                .get(ModuleId.EXPORT_PROFILE_PASSWORDS.key()));
    }

    @Test
    public void legacyFileIgnoresModulesCreatedAfterV1() throws Exception {
        String inner = "version=1\nname=Antigo\nsetting.theme=2\n"
                + "setting.sidebarTopLandscape=false\n"
                + "setting.tableFullscreen=false\n"
                + "setting.fullscreen=true\n";
        Properties bundle = new Properties();
        bundle.setProperty("version", "1");
        bundle.setProperty("count", "1");
        bundle.setProperty("profile.0", inner);
        StringWriter writer = new StringWriter();
        bundle.store(writer, null);

        CustomProfileBundleCodec.Decoded decoded =
                CustomProfileBundleCodec.decode(writer.toString());

        assertNotNull(decoded);
        assertEquals(1, decoded.profiles.size());
        assertEquals("2", decoded.profiles.get(0).settings()
                .get(ProfileSettings.KEY_THEME));
        assertNull(decoded.profiles.get(0).settings()
                .get(ModuleId.SIDEBAR_TOP_LANDSCAPE.key()));
        assertNull(decoded.profiles.get(0).settings()
                .get(ModuleId.TABLE_FULLSCREEN.key()));
        assertEquals("true", decoded.profiles.get(0).settings()
                .get(ModuleId.FULLSCREEN.key()));
    }

    private static ProfileSettings portableSettings(String theme, String rawAccess) {
        Map<String, String> values = new HashMap<>();
        values.put(ProfileSettings.KEY_THEME, theme);
        if (rawAccess != null) {
            values.put(ProfileSettings.KEY_ACCESS_PROFILES, rawAccess);
        }
        return ProfileSettings.from(values);
    }

    @Test
    public void portableInvalidValuesAreCountedAsIgnored() {
        CustomProfile valid = new CustomProfile(1, "Válido",
                portableSettings("1", null));
        CustomProfile badTheme = new CustomProfile(2, "Tema99",
                portableSettings("99", null));
        Map<String, String> badBoolValues = new HashMap<>();
        badBoolValues.put(ModuleId.TOUCH.key(), "banana");
        CustomProfile badBoolean = new CustomProfile(3, "Bool",
                ProfileSettings.from(badBoolValues));

        String encoded = CustomProfileBundleCodec.encodePortable(
                Arrays.asList(valid, badTheme, badBoolean));
        CustomProfileBundleCodec.Decoded decoded =
                CustomProfileBundleCodec.decodePortable(encoded);

        assertNotNull(decoded);
        assertEquals(1, decoded.profiles.size());
        assertEquals(2, decoded.ignored);
        assertEquals("Válido", decoded.profiles.get(0).name());
    }

    @Test
    public void portableAccessProfilesStillDecodeWhenScalarsAreValid() {
        AccessProfileSnapshot snapshot = new AccessProfileSnapshot(
                java.util.Collections.singletonList(new AccessProfile(1L, "PC",
                        "http://192.0.2.10:3080", java.util.Collections.emptyList(),
                        "usuario", "senha", false)), 1L);
        String rawAccess = AccessProfileSnapshotCodec.encodePortable(snapshot);
        CustomProfile valid = new CustomProfile(1, "Com acesso",
                portableSettings("1", rawAccess));
        CustomProfile badTheme = new CustomProfile(2, "Tema99",
                portableSettings("99", rawAccess));

        CustomProfileBundleCodec.Decoded decoded =
                CustomProfileBundleCodec.decodePortable(
                        CustomProfileBundleCodec.encodePortable(
                                Arrays.asList(valid, badTheme)));

        assertNotNull(decoded);
        assertEquals(1, decoded.profiles.size());
        assertEquals(1, decoded.ignored);
        assertEquals("Com acesso", decoded.profiles.get(0).name());
        assertEquals(rawAccess, decoded.profiles.get(0).settings()
                .get(ProfileSettings.KEY_ACCESS_PROFILES));
    }
}
