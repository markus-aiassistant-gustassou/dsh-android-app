package dev.markus.dsh.config;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import org.junit.Test;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ProfileApplyRulesTest {

    private static ProfileSettings settings(String... pairs) {
        Map<String, String> values = new HashMap<>();
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            values.put(pairs[i], pairs[i + 1]);
        }
        return ProfileSettings.from(values);
    }

    private static AccessProfile access(long id, String name, String url) {
        return new AccessProfile(id, name, url, Collections.emptyList(),
                "usuario", "v1:abc:def", false);
    }

    @Test
    public void securityConfirmationOnlyWhenDisablingProtectionWithGuardOn() {
        ProfileSettings guardOn = settings(
                ModuleId.APP_LOCK.key(), "true",
                ModuleId.LOCK_CONFIRM_DISABLE.key(), "true");
        assertTrue(ProfileApplyRules.requiresSecurityConfirmation(guardOn,
                settings(ModuleId.APP_LOCK.key(), "false"), true));
        assertTrue(ProfileApplyRules.requiresSecurityConfirmation(guardOn,
                settings(ModuleId.LOCK_CONFIRM_DISABLE.key(), "false"), true));
        assertFalse(ProfileApplyRules.requiresSecurityConfirmation(guardOn,
                settings(ModuleId.APP_LOCK.key(), "true"), true));
        assertFalse(ProfileApplyRules.requiresSecurityConfirmation(guardOn,
                settings(ProfileSettings.KEY_THEME, "2"), true));
        assertFalse(ProfileApplyRules.requiresSecurityConfirmation(guardOn,
                settings(ModuleId.APP_LOCK.key(), "false"), false));
        ProfileSettings guardOff = settings(
                ModuleId.APP_LOCK.key(), "true",
                ModuleId.LOCK_CONFIRM_DISABLE.key(), "false");
        assertFalse(ProfileApplyRules.requiresSecurityConfirmation(guardOff,
                settings(ModuleId.APP_LOCK.key(), "false"), true));
        assertFalse(ProfileApplyRules.requiresSecurityConfirmation(null,
                settings(ModuleId.APP_LOCK.key(), "false"), true));
        assertFalse(ProfileApplyRules.requiresSecurityConfirmation(guardOn, null, true));
    }

    @Test
    public void resetAsksForSecurityConfirmationOnlyWithGuardAndSecureDevice() {
        ProfileSettings guardOn = settings(
                ModuleId.APP_LOCK.key(), "true",
                ModuleId.LOCK_CONFIRM_DISABLE.key(), "true");
        assertTrue(ProfileApplyRules.requiresResetSecurityConfirmation(guardOn, true));
        assertFalse(ProfileApplyRules.requiresResetSecurityConfirmation(guardOn, false));
        ProfileSettings guardOff = settings(
                ModuleId.APP_LOCK.key(), "true",
                ModuleId.LOCK_CONFIRM_DISABLE.key(), "false");
        assertFalse(ProfileApplyRules.requiresResetSecurityConfirmation(guardOff, true));
        assertFalse(ProfileApplyRules.requiresResetSecurityConfirmation(null, true));
    }

    @Test
    public void replacementWarningOnlyWhenRemovingOrChangingExistingProfiles() {
        AccessProfile pc = access(1L, "PC", "http://192.0.2.10:3080");
        AccessProfile tel = access(2L, "Celular", "http://192.0.2.11:3080");
        AccessProfileSnapshot novo = new AccessProfileSnapshot(
                Arrays.asList(pc, tel), 1L);
        assertFalse(ProfileApplyRules.replacesExistingAccessProfiles(
                Collections.singletonList(pc), novo));
        assertFalse(ProfileApplyRules.replacesExistingAccessProfiles(
                Collections.emptyList(), novo));
        assertTrue(ProfileApplyRules.replacesExistingAccessProfiles(
                Arrays.asList(pc, tel),
                new AccessProfileSnapshot(Collections.singletonList(pc), 1L)));
        AccessProfile alterado = access(1L, "PC", "http://192.0.2.99:3080");
        assertTrue(ProfileApplyRules.replacesExistingAccessProfiles(
                Collections.singletonList(pc),
                new AccessProfileSnapshot(Collections.singletonList(alterado), 1L)));
        assertFalse(ProfileApplyRules.replacesExistingAccessProfiles(
                Collections.singletonList(pc), null));
    }

    @Test
    public void connectionChangeComparesUrlUserAndStoredPassword() {
        AccessProfile a = access(1L, "PC", "http://192.0.2.10:3080");
        AccessProfile nomeMudou = a.withName("Outro");
        assertFalse(AccessProfileRules.connectionChanged(a, nomeMudou));
        AccessProfile urlMudou = access(1L, "PC", "http://192.0.2.11:3080");
        assertTrue(AccessProfileRules.connectionChanged(a, urlMudou));
        assertTrue(AccessProfileRules.connectionChanged(a, null));
        assertFalse(AccessProfileRules.connectionChanged(null, null));
    }
}
