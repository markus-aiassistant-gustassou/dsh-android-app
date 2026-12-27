package dev.markus.dsh.config;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class ProfileCredentialTransferTest {

    private static AccessProfileSnapshot storedSnapshot() {
        AccessProfile pc = new AccessProfile(1L, "PC", "http://192.0.2.10:3080",
                Collections.singletonList("http://192.0.2.11:3080"),
                "usuario", "v1:fakeone:fakevalue", false);
        AccessProfile tel = new AccessProfile(2L, "Celular", "http://192.0.2.20:3080",
                Collections.emptyList(), "", "", true);
        return new AccessProfileSnapshot(Arrays.asList(pc, tel), 2L);
    }

    private static ProfileSettings settingsWithAccess(String rawAccess) {
        Map<String, String> values = new HashMap<>();
        values.put(ProfileSettings.KEY_THEME, "1");
        values.put(ProfileSettings.KEY_ACCESS_PROFILES, rawAccess);
        return ProfileSettings.from(values);
    }

    @Test
    public void withoutPasswordsKeepsEverythingExceptPasswords() {
        AccessProfileSnapshot stripped =
                ProfileCredentialTransfer.withoutPasswords(storedSnapshot());

        assertNotNull(stripped);
        assertEquals(2L, stripped.activeId());
        assertEquals(2, stripped.profiles().size());

        AccessProfile pc = stripped.profiles().get(0);
        assertEquals(1L, pc.id());
        assertEquals("PC", pc.name());
        assertEquals("http://192.0.2.10:3080", pc.url());
        assertEquals(Collections.singletonList("http://192.0.2.11:3080"),
                pc.alternativeUrls());
        assertEquals("usuario", pc.username());
        assertEquals("", pc.storedPassword());
        assertFalse(pc.passwordUnreadable());

        AccessProfile tel = stripped.profiles().get(1);
        assertEquals(2L, tel.id());
        assertEquals("Celular", tel.name());
        assertEquals("http://192.0.2.20:3080", tel.url());
        assertEquals("", tel.storedPassword());
        assertFalse(tel.passwordUnreadable());

        assertNull(ProfileCredentialTransfer.withoutPasswords(null));
    }

    @Test
    public void portableWithoutPasswordsHasBlankPasswordsAndNoStoredValues() {
        ProfileSettings settings = settingsWithAccess(
                AccessProfileSnapshotCodec.encodeStored(storedSnapshot()));

        ProfileSettings converted =
                ProfileCredentialTransfer.toPortableSettings(null, settings, false);

        String raw = converted.get(ProfileSettings.KEY_ACCESS_PROFILES);
        assertNotNull(raw);
        assertFalse(raw.contains("v1:fakeone:fakevalue"));
        assertFalse(raw.contains("fakevalue"));

        AccessProfileSnapshot decoded = AccessProfileSnapshotCodec.decodePortable(raw);
        assertNotNull(decoded);
        assertEquals(2L, decoded.activeId());
        assertEquals(2, decoded.profiles().size());
        for (AccessProfile profile : decoded.profiles()) {
            assertEquals("", profile.storedPassword());
            assertFalse(profile.passwordUnreadable());
        }
        assertEquals("PC", decoded.profiles().get(0).name());
        assertEquals("Celular", decoded.profiles().get(1).name());
        assertEquals("1", converted.get(ProfileSettings.KEY_THEME));
    }

    @Test
    public void settingsWithoutAccessProfilesAreReturnedUnchangedWhenExcludingPasswords() {
        Map<String, String> values = new HashMap<>();
        values.put(ProfileSettings.KEY_THEME, "1");
        ProfileSettings settings = ProfileSettings.from(values);

        ProfileSettings converted =
                ProfileCredentialTransfer.toPortableSettings(null, settings, false);

        assertEquals(settings, converted);
        assertNull(converted.get(ProfileSettings.KEY_ACCESS_PROFILES));
    }

    @Test
    public void invalidStoredAccessReturnsSettingsUnchangedWhenExcludingPasswords() {
        ProfileSettings settings = settingsWithAccess("lixo");

        ProfileSettings converted =
                ProfileCredentialTransfer.toPortableSettings(null, settings, false);

        assertEquals(settings, converted);
        assertEquals("lixo", converted.get(ProfileSettings.KEY_ACCESS_PROFILES));
    }

    @Test
    public void blankPortablePasswordsConvertBackToStoredWithoutFallback() {
        ProfileSettings settings = settingsWithAccess(
                AccessProfileSnapshotCodec.encodeStored(storedSnapshot()));
        ProfileSettings portable =
                ProfileCredentialTransfer.toPortableSettings(null, settings, false);

        ProfileCredentialTransfer.SettingsConversion conversion =
                ProfileCredentialTransfer.toStoredSettings(null, portable);

        assertTrue(conversion.valid);
        assertFalse(conversion.plaintextFallback);
        AccessProfileSnapshot stored = AccessProfileSnapshotCodec.decodeStored(
                conversion.settings.get(ProfileSettings.KEY_ACCESS_PROFILES));
        assertNotNull(stored);
        for (AccessProfile profile : stored.profiles()) {
            assertEquals("", profile.storedPassword());
            assertFalse(profile.passwordUnreadable());
        }
    }
}
