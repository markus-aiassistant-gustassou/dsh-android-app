package dev.markus.dsh;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.EnumMap;
import java.util.Map;

import org.junit.Test;

public class SettingsProfilesTest {

    @Test
    public void fullProfileMatchesCurrentDefaults() {
        Map<ModuleId, Boolean> full = SettingsProfiles.values(SettingsProfileId.FULL);
        assertTrue(full.get(ModuleId.SIDEBAR));
        assertTrue(full.get(ModuleId.SHARE_TARGET));
        assertTrue(full.get(ModuleId.SHORTCUT_RELOAD));
        assertTrue(full.get(ModuleId.NOTIFY_BACKGROUND));
        assertFalse(full.get(ModuleId.KEEP_SCREEN));
        assertFalse(full.get(ModuleId.NOTIFY_SCREEN_OFF));
    }

    @Test
    public void compactProfileTurnsOffExtras() {
        Map<ModuleId, Boolean> compact = SettingsProfiles.values(SettingsProfileId.COMPACT);
        assertTrue(compact.get(ModuleId.SIDEBAR));
        assertTrue(compact.get(ModuleId.NOTIFICATIONS));
        assertTrue(compact.get(ModuleId.NOTIFY_APPROVAL));
        assertFalse(compact.get(ModuleId.NOTIFY_BACKGROUND));
        assertFalse(compact.get(ModuleId.SHARE_TARGET));
        assertFalse(compact.get(ModuleId.SHORTCUT_RELOAD));
    }

    @Test
    public void silentProfileTurnsOffNotifications() {
        Map<ModuleId, Boolean> silent = SettingsProfiles.values(SettingsProfileId.SILENT);
        assertFalse(silent.get(ModuleId.NOTIFICATIONS));
        assertTrue(silent.get(ModuleId.NOTIFY_APPROVAL));
        assertFalse(silent.get(ModuleId.NOTIFY_BACKGROUND));
        assertFalse(silent.get(ModuleId.SHARE_TARGET));
        assertFalse(silent.get(ModuleId.SHORTCUT_RELOAD));
    }

    @Test
    public void securityAndPrivacyAreNotManagedByProfiles() {
        assertFalse(SettingsProfiles.managedModules().contains(ModuleId.APP_LOCK));
        assertFalse(SettingsProfiles.managedModules().contains(ModuleId.NOTIFY_PRIVATE));
        assertNull(SettingsProfiles.values(SettingsProfileId.FULL).get(ModuleId.APP_LOCK));
        assertNull(SettingsProfiles.values(SettingsProfileId.FULL).get(ModuleId.NOTIFY_PRIVATE));
    }

    @Test
    public void detectsPresetFromRawValues() {
        assertEquals(SettingsProfileId.FULL,
                SettingsProfiles.detect(new EnumMap<>(SettingsProfiles.values(SettingsProfileId.FULL))));
        assertEquals(SettingsProfileId.COMPACT,
                SettingsProfiles.detect(new EnumMap<>(SettingsProfiles.values(SettingsProfileId.COMPACT))));
        assertEquals(SettingsProfileId.SILENT,
                SettingsProfiles.detect(new EnumMap<>(SettingsProfiles.values(SettingsProfileId.SILENT))));
    }

    @Test
    public void changingManagedModuleBecomesCustom() {
        Map<ModuleId, Boolean> raw = new EnumMap<>(
                SettingsProfiles.values(SettingsProfileId.COMPACT));
        raw.put(ModuleId.SHARE_TARGET, true);
        assertEquals(SettingsProfileId.CUSTOM, SettingsProfiles.detect(raw));
    }

    @Test
    public void securityAndPrivacyDoNotChangeDetectedProfile() {
        Map<ModuleId, Boolean> raw = new EnumMap<>(
                SettingsProfiles.values(SettingsProfileId.FULL));
        raw.put(ModuleId.APP_LOCK, true);
        raw.put(ModuleId.NOTIFY_PRIVATE, true);
        assertEquals(SettingsProfileId.FULL, SettingsProfiles.detect(raw));
    }

    @Test
    public void customHasNoPresetValues() {
        assertTrue(SettingsProfiles.values(SettingsProfileId.CUSTOM).isEmpty());
    }
}
