package dev.markus.dsh.config;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.junit.Test;
import dev.markus.dsh.sidebar.SideBarOrder;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertFalse;





public class ProfileSettingsTest {

    @Test
    public void catalogHasAllAllowedModulesAndOptions() {
        Set<String> keys = new HashSet<>();
        int modules = 0;
        for (ProfileSettings.Field field : ProfileSettings.fields()) {
            assertTrue("chave repetida: " + field.key, keys.add(field.key));
            if (field.module != null) {
                modules++;
            }
        }
        assertEquals(ModuleId.values().length, modules);
        assertNotNull(ProfileSettings.field(ModuleId.SIDEBAR.key()));
        assertNotNull(ProfileSettings.field(ModuleId.SIDEBAR_SHOW_RELOAD.key()));
        assertNotNull(ProfileSettings.field(ModuleId.NOTIFY_BACKGROUND.key()));
        assertNotNull(ProfileSettings.field(ModuleId.APP_LOCK.key()));
        assertNotNull(ProfileSettings.field(ModuleId.LOCK_CONFIRM_DISABLE.key()));
        assertNotNull(ProfileSettings.field(ModuleId.LOCK_HIDE_NOTIFICATION_ACTIONS.key()));
        assertNotNull(ProfileSettings.field(ModuleId.LOCK_SECURE_SCREEN.key()));
        assertNotNull(ProfileSettings.field(ModuleId.NOTIFY_PRIVATE.key()));
        assertNotNull(ProfileSettings.field(ModuleId.SECURITY_WARNINGS.key()));
        assertNotNull(ProfileSettings.field(ModuleId.EXPORT_PROFILE_PASSWORDS.key()));
        assertNotNull(ProfileSettings.field(ProfileSettings.KEY_THEME));
        assertNotNull(ProfileSettings.field(ProfileSettings.KEY_BAR_POSITION));
        assertNotNull(ProfileSettings.field(ProfileSettings.KEY_BAR_SLOTS));
        assertNotNull(ProfileSettings.field(ProfileSettings.KEY_ANIMATION));
        assertNotNull(ProfileSettings.field(ProfileSettings.KEY_TEXT_SIZE));
        assertNotNull(ProfileSettings.field(ProfileSettings.KEY_ACCENT));
        assertNotNull(ProfileSettings.field(ProfileSettings.KEY_SIDE_ORDER));
        assertNotNull(ProfileSettings.field(ProfileSettings.KEY_LOCK_TIMEOUT));
        assertNotNull(ProfileSettings.field(ProfileSettings.KEY_BAR_HIDDEN));
        assertNotNull(ProfileSettings.field(ProfileSettings.KEY_FLOATING_BAR_X));
        assertNotNull(ProfileSettings.field(ProfileSettings.KEY_FLOATING_BAR_Y));
        assertNotNull(ProfileSettings.field(ProfileSettings.KEY_ACCESS_PROFILES));
        assertEquals(modules + 12, keys.size());
    }

    @Test
    public void securityFieldsAreInProfilesButOneShotStateStaysOut() {
        for (String key : new String[]{
                "appLock", "lockTimeout", "notifyPrivate", "barHidden",
                "confirmDisableLock", "hideActionsWhenLocked", "securityWarnings",
                "secureScreen", "floatingBarXRatio", "floatingBarYRatio",
                "accessProfiles"}) {
            assertNotNull("campo esperado: " + key, ProfileSettings.field(key));
        }
        for (String key : new String[]{
                "url", "user", "pass", "passUnreadable", "altUrls",
                "notifyAsked", "notifyAttention"}) {
            assertNull("campo proibido: " + key, ProfileSettings.field(key));
        }
    }

    @Test
    public void defaultProfileFollowsModuleAndOptionDefaults() {
        ProfileSettings defaults = ProfileSettings.defaults();
        assertEquals(ProfileSettings.fields().size() - 1, defaults.values().size());
        assertNull(defaults.get(ProfileSettings.KEY_ACCESS_PROFILES));
        assertFalse(defaults.values().containsKey(ProfileSettings.KEY_ACCESS_PROFILES));
        assertEquals("true", defaults.get(ModuleId.SIDEBAR.key()));
        assertEquals("true", defaults.get(ModuleId.PANEL_SWIPE.key()));
        assertEquals("true", defaults.get(ModuleId.PLUGIN_SWIPE.key()));
        assertEquals("true", defaults.get(ModuleId.SETTINGS_SWIPE.key()));
        assertEquals("true", defaults.get(ModuleId.NOTIFICATIONS.key()));
        assertEquals("true", defaults.get(ModuleId.NOTIFY_BACKGROUND.key()));
        assertEquals("false", defaults.get(ModuleId.KEEP_SCREEN.key()));
        assertEquals("false", defaults.get(ModuleId.NOTIFY_SCREEN_OFF.key()));
        assertEquals("false", defaults.get(ModuleId.APP_LOCK.key()));
        assertEquals("false", defaults.get(ModuleId.NOTIFY_PRIVATE.key()));
        assertEquals("false", defaults.get(ModuleId.SECURITY_WARNINGS.key()));
        assertEquals("false", defaults.get(ModuleId.EXPORT_PROFILE_PASSWORDS.key()));
        assertEquals("false", defaults.get(ModuleId.LOCK_CONFIRM_DISABLE.key()));
        assertEquals("false", defaults.get(ModuleId.LOCK_HIDE_NOTIFICATION_ACTIONS.key()));
        assertEquals("false", defaults.get(ModuleId.LOCK_SECURE_SCREEN.key()));
        assertEquals("true", defaults.get(ModuleId.SHARE_TARGET.key()));
        assertEquals("true", defaults.get(ModuleId.WEB_COMPAT.key()));
        assertEquals("false", defaults.get(ModuleId.MOBILE_SHELL.key()));
        assertEquals("true", defaults.get(ModuleId.ENTER_NEWLINE.key()));
        assertEquals("false", defaults.get(ModuleId.VOICE_INPUT.key()));
        assertEquals("true", defaults.get(ModuleId.NATIVE_DOWNLOAD.key()));
        assertEquals("false", defaults.get(ModuleId.SERVER_FAILOVER.key()));
        assertEquals("true", defaults.get(ModuleId.UPDATE_NOTIFY.key()));
        assertEquals("true", defaults.get(ModuleId.UPDATE_BANNER.key()));
        assertEquals("true", defaults.get(ModuleId.UPDATE_NOTIFY_ANDROID.key()));
        assertEquals("true", defaults.get(ModuleId.CONFIRM_EXIT.key()));
        assertEquals("true", defaults.get(ModuleId.SIDEBAR_TRANSPARENT_HANDLE.key()));
        assertEquals("true", defaults.get(ModuleId.SIDEBAR_TOP_LANDSCAPE.key()));
        assertEquals("true", defaults.get(ModuleId.TABLE_FULLSCREEN.key()));
        assertEquals("true", defaults.get(ModuleId.SIDEBAR_SHOW_SERVERS.key()));
        assertEquals("false", defaults.get(ModuleId.SIDEBAR_BAR_DRAG.key()));
        assertEquals("0", defaults.get(ProfileSettings.KEY_THEME));
        assertEquals("2", defaults.get(ProfileSettings.KEY_BAR_POSITION));
        assertEquals("6", defaults.get(ProfileSettings.KEY_BAR_SLOTS));
        assertEquals("200", defaults.get(ProfileSettings.KEY_ANIMATION));
        assertEquals("0", defaults.get(ProfileSettings.KEY_TEXT_SIZE));
        assertEquals("0", defaults.get(ProfileSettings.KEY_ACCENT));
        assertEquals("60000", defaults.get(ProfileSettings.KEY_LOCK_TIMEOUT));
        assertEquals("false", defaults.get(ProfileSettings.KEY_BAR_HIDDEN));
        assertEquals("-1", defaults.get(ProfileSettings.KEY_FLOATING_BAR_X));
        assertEquals("-1", defaults.get(ProfileSettings.KEY_FLOATING_BAR_Y));
        assertEquals(SideBarOrder.DEFAULT_ORDER,
                defaults.get(ProfileSettings.KEY_SIDE_ORDER));
    }

    @Test
    public void fromKeepsOnlyKnownKeys() {
        Map<String, String> raw = new HashMap<>();
        raw.put("theme", "2");
        raw.put("moduleSidebar", "true");
        raw.put("unknown", "value");
        raw.put("pass", "segredo");
        ProfileSettings settings = ProfileSettings.from(raw);

        assertEquals(2, settings.values().size());
        assertEquals("2", settings.get("theme"));
        assertEquals("true", settings.get("moduleSidebar"));
        assertNull(settings.get("unknown"));
        assertNull(settings.get("pass"));
    }

    @Test
    public void equalityUsesTheStoredValues() {
        Map<String, String> first = new HashMap<>();
        first.put("theme", "2");
        Map<String, String> second = new HashMap<>();
        second.put("theme", "2");
        Map<String, String> third = new HashMap<>();
        third.put("theme", "1");

        assertEquals(ProfileSettings.from(first), ProfileSettings.from(second));
        assertEquals(ProfileSettings.from(first).hashCode(),
                ProfileSettings.from(second).hashCode());
        assertTrue(!ProfileSettings.from(first).equals(ProfileSettings.from(third)));
    }

    @Test
    public void accentColorIsAnOptionalProfileField() {
        Map<String, String> values = new HashMap<>();
        values.put(ProfileSettings.KEY_ACCENT, "2");
        ProfileSettings settings = ProfileSettings.from(values);

        assertEquals("2", settings.get(ProfileSettings.KEY_ACCENT));
        assertEquals(1, settings.values().size());

        Map<String, String> noAccent = new HashMap<>();
        noAccent.put(ProfileSettings.KEY_THEME, "2");
        assertNull(ProfileSettings.from(noAccent).get(ProfileSettings.KEY_ACCENT));
    }

    @Test
    public void dynamicAccentIsKeptInProfileSettings() {
        Map<String, String> values = new HashMap<>();
        values.put(ProfileSettings.KEY_ACCENT, "5");
        ProfileSettings settings = ProfileSettings.from(values);
        assertEquals("5", settings.get(ProfileSettings.KEY_ACCENT));
        assertEquals("0", ProfileSettings.defaults().get(ProfileSettings.KEY_ACCENT));
    }
}
