package dev.markus.dsh.config;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class AccessProfileRulesTest {

    private static AccessProfile profile(long id, String name) {
        return new AccessProfile(id, name, "http://192.0.2.10:3080",
                Collections.emptyList(), "", "", false);
    }

    @Test
    public void nameValidationRejectsEmptyLongAndDuplicate() {
        assertEquals("PC", AccessProfileRules.normalizeName("  PC  "));
        assertEquals(AccessProfileRules.NameError.EMPTY,
                AccessProfileRules.nameError("   ", Collections.emptyList(), null));
        String longName = "a".repeat(AccessProfileRules.MAX_NAME_LENGTH + 1);
        assertEquals(AccessProfileRules.NameError.TOO_LONG,
                AccessProfileRules.nameError(longName, Collections.emptyList(), null));
        List<AccessProfile> existing = Collections.singletonList(profile(1L, "PC"));
        assertEquals(AccessProfileRules.NameError.DUPLICATE,
                AccessProfileRules.nameError("pc", existing, null));
        assertNull(AccessProfileRules.nameError("PC", existing, 1L));
        assertNull(AccessProfileRules.nameError("Celular", existing, null));
    }

    @Test
    public void canAddAllowsUpToFiveProfiles() {
        assertTrue(AccessProfileRules.canAdd(0));
        assertTrue(AccessProfileRules.canAdd(4));
        assertFalse(AccessProfileRules.canAdd(5));
        assertFalse(AccessProfileRules.canAdd(6));
        assertEquals(5, AccessProfileRules.MAX_PROFILES);
    }

    @Test
    public void mirrorMatchesOnlyTheWholeStoredProfile() {
        AccessProfile profile = new AccessProfile(1L, "PC", "http://192.0.2.10:3080",
                Collections.singletonList("http://192.0.2.11:3080"),
                "usuario", "v1:abc:def", false);
        String alternatives = "http://192.0.2.11:3080";
        assertTrue(AccessProfileRules.mirrorMatches(profile,
                profile.url(), alternatives, profile.username(),
                profile.storedPassword(), profile.passwordUnreadable()));
        assertFalse(AccessProfileRules.mirrorMatches(profile,
                "http://192.0.2.20:3080", alternatives, profile.username(),
                profile.storedPassword(), profile.passwordUnreadable()));
        assertFalse(AccessProfileRules.mirrorMatches(profile,
                profile.url(), "", profile.username(),
                profile.storedPassword(), profile.passwordUnreadable()));
        assertFalse(AccessProfileRules.mirrorMatches(profile,
                profile.url(), alternatives, "outro",
                profile.storedPassword(), profile.passwordUnreadable()));
        assertFalse(AccessProfileRules.mirrorMatches(profile,
                profile.url(), alternatives, profile.username(),
                "v1:outro", profile.passwordUnreadable()));
        assertFalse(AccessProfileRules.mirrorMatches(profile,
                profile.url(), alternatives, profile.username(),
                profile.storedPassword(), true));
        assertFalse(AccessProfileRules.mirrorMatches(null,
                profile.url(), alternatives, profile.username(),
                profile.storedPassword(), false));
    }

    @Test
    public void uniqueNameAvoidsRepeatedNamesAndKeepsLengthLimit() {
        List<AccessProfile> existing = new ArrayList<>();
        assertEquals("PC", AccessProfileRules.uniqueName("  PC ", existing));
        existing.add(profile(1L, "PC"));
        assertEquals("PC 2", AccessProfileRules.uniqueName("PC", existing));
        existing.add(profile(2L, "PC 2"));
        assertEquals("PC 3", AccessProfileRules.uniqueName("PC", existing));

        String longest = "a".repeat(AccessProfileRules.MAX_NAME_LENGTH);
        existing.add(profile(3L, longest));
        String unique = AccessProfileRules.uniqueName(longest, existing);
        assertTrue(unique.length() <= AccessProfileRules.MAX_NAME_LENGTH);
        assertFalse(unique.equalsIgnoreCase(longest));
    }

    @Test
    public void defaultNameForUrlUsesHostAndLimitsSize() {
        assertEquals("192.0.2.10",
                AccessProfileRules.defaultNameForUrl("http://192.0.2.10:3080/path", "DSH"));
        assertEquals("::1",
                AccessProfileRules.defaultNameForUrl("http://[::1]:3080", "DSH"));
        assertEquals("Meu DSH",
                AccessProfileRules.defaultNameForUrl("url invalida", "Meu DSH"));
        assertEquals("Meu DSH", AccessProfileRules.defaultNameForUrl("", "Meu DSH"));
        String longHost = "a".repeat(40) + ".example";
        String name = AccessProfileRules.defaultNameForUrl("http://" + longHost, "DSH");
        assertEquals(AccessProfileRules.MAX_NAME_LENGTH, name.length());
    }
}
