package dev.markus.dsh.config;

import java.util.EnumMap;
import java.util.Map;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;





public class ModuleRulesTest {

    @Test
    public void defaultsMatchCurrentBehavior() {
        assertTrue(ModuleId.SIDEBAR.defaultEnabled());
        assertTrue(ModuleId.SIDEBAR_SHOW_SERVERS.defaultEnabled());
        assertTrue(ModuleId.TOUCH.defaultEnabled());
        assertTrue(ModuleId.PANEL_SWIPE.defaultEnabled());
        assertTrue(ModuleId.PLUGIN_SWIPE.defaultEnabled());
        assertTrue(ModuleId.SETTINGS_SWIPE.defaultEnabled());
        assertEquals(null, ModuleId.PLUGIN_SWIPE.parent());
        assertEquals(null, ModuleId.SETTINGS_SWIPE.parent());
        assertTrue(ModuleId.NOTIFICATIONS.defaultEnabled());
        assertTrue(ModuleId.NOTIFY_BACKGROUND.defaultEnabled());
        assertFalse(ModuleId.NOTIFY_PRIVATE.defaultEnabled());
        assertFalse(ModuleId.APP_LOCK.defaultEnabled());
        assertTrue(ModuleId.SHARE_TARGET.defaultEnabled());
        assertTrue(ModuleId.SHORTCUT_RELOAD.defaultEnabled());
    }

    @Test
    public void parentDisabledTurnsChildOff() {
        Map<ModuleId, Boolean> raw = new EnumMap<>(ModuleId.class);
        raw.put(ModuleId.NOTIFICATIONS, false);
        raw.put(ModuleId.NOTIFY_BACKGROUND, true);
        raw.put(ModuleId.NOTIFY_SCREEN_OFF, true);

        assertFalse(ModuleRules.effective(ModuleId.NOTIFY_BACKGROUND, raw));
        assertFalse(ModuleRules.effective(ModuleId.NOTIFY_SCREEN_OFF, raw));
    }

    @Test
    public void childWorksWhenParentsAreEnabled() {
        Map<ModuleId, Boolean> raw = new EnumMap<>(ModuleId.class);
        raw.put(ModuleId.NOTIFICATIONS, true);
        raw.put(ModuleId.NOTIFY_BACKGROUND, true);
        raw.put(ModuleId.NOTIFY_SCREEN_OFF, true);

        assertTrue(ModuleRules.effective(ModuleId.NOTIFY_BACKGROUND, raw));
        assertTrue(ModuleRules.effective(ModuleId.NOTIFY_SCREEN_OFF, raw));
    }

    @Test
    public void sidebarButtonsDependOnSidebar() {
        Map<ModuleId, Boolean> raw = new EnumMap<>(ModuleId.class);
        raw.put(ModuleId.SIDEBAR, false);
        raw.put(ModuleId.SIDEBAR_SHOW_MUTE, true);

        assertFalse(ModuleRules.effective(ModuleId.SIDEBAR_SHOW_MUTE, raw));
    }

    @Test
    public void sidebarBarDragStartsOffAndDependsOnSidebar() {
        assertFalse(ModuleId.SIDEBAR_BAR_DRAG.defaultEnabled());
        assertEquals(ModuleId.SIDEBAR, ModuleId.SIDEBAR_BAR_DRAG.parent());
        Map<ModuleId, Boolean> raw = new EnumMap<>(ModuleId.class);
        raw.put(ModuleId.SIDEBAR, true);
        raw.put(ModuleId.SIDEBAR_BAR_DRAG, true);
        assertTrue(ModuleRules.effective(ModuleId.SIDEBAR_BAR_DRAG, raw));
        raw.put(ModuleId.SIDEBAR, false);
        assertFalse(ModuleRules.effective(ModuleId.SIDEBAR_BAR_DRAG, raw));
    }

    @Test
    public void transparentSidebarHandleStartsOnAndDependsOnSidebar() {
        assertTrue(ModuleId.SIDEBAR_TRANSPARENT_HANDLE.defaultEnabled());
        assertEquals(ModuleId.SIDEBAR, ModuleId.SIDEBAR_TRANSPARENT_HANDLE.parent());
        Map<ModuleId, Boolean> raw = new EnumMap<>(ModuleId.class);
        raw.put(ModuleId.SIDEBAR, false);
        raw.put(ModuleId.SIDEBAR_TRANSPARENT_HANDLE, true);
        assertFalse(ModuleRules.effective(ModuleId.SIDEBAR_TRANSPARENT_HANDLE, raw));
    }

    @Test
    public void topLandscapeBarStartsOnAndDependsOnSidebar() {
        assertTrue(ModuleId.SIDEBAR_TOP_LANDSCAPE.defaultEnabled());
        assertEquals(ModuleId.SIDEBAR, ModuleId.SIDEBAR_TOP_LANDSCAPE.parent());
        Map<ModuleId, Boolean> raw = new EnumMap<>(ModuleId.class);
        raw.put(ModuleId.SIDEBAR, false);
        raw.put(ModuleId.SIDEBAR_TOP_LANDSCAPE, true);
        assertFalse(ModuleRules.effective(ModuleId.SIDEBAR_TOP_LANDSCAPE, raw));
    }

    @Test
    public void tableFullscreenStartsOnWithoutParent() {
        assertTrue(ModuleId.TABLE_FULLSCREEN.defaultEnabled());
        assertEquals(null, ModuleId.TABLE_FULLSCREEN.parent());
        Map<ModuleId, Boolean> raw = new EnumMap<>(ModuleId.class);
        assertTrue(ModuleRules.effective(ModuleId.TABLE_FULLSCREEN, raw));
        raw.put(ModuleId.TABLE_FULLSCREEN, false);
        assertFalse(ModuleRules.effective(ModuleId.TABLE_FULLSCREEN, raw));
    }

    @Test
    public void missingRawValueUsesDefault() {
        Map<ModuleId, Boolean> raw = new EnumMap<>(ModuleId.class);
        assertTrue(ModuleRules.effective(ModuleId.SIDEBAR, raw));
        assertFalse(ModuleRules.effective(ModuleId.APP_LOCK, raw));
    }

    @Test
    public void backClosesPanelsStartsOff() {
        assertFalse(ModuleId.BACK_CLOSES_PANELS.defaultEnabled());
    }

    @Test
    public void confirmExitStartsOn() {
        assertTrue(ModuleId.CONFIRM_EXIT.defaultEnabled());
        assertEquals(null, ModuleId.CONFIRM_EXIT.parent());
    }

    @Test
    public void autoReconnectStartsOff() {
        assertFalse(ModuleId.AUTO_RECONNECT.defaultEnabled());
    }

    @Test
    public void webViewRecoveryStartsOff() {
        assertFalse(ModuleId.WEBVIEW_RECOVERY.defaultEnabled());
    }

    @Test
    public void smartBackgroundStartsOffAndRequiresBackground() {
        assertFalse(ModuleId.NOTIFY_BACKGROUND_SMART.defaultEnabled());
        Map<ModuleId, Boolean> raw = new EnumMap<>(ModuleId.class);
        raw.put(ModuleId.NOTIFICATIONS, true);
        raw.put(ModuleId.NOTIFY_BACKGROUND, false);
        raw.put(ModuleId.NOTIFY_BACKGROUND_SMART, true);
        assertFalse(ModuleRules.effective(ModuleId.NOTIFY_BACKGROUND_SMART, raw));
    }

    @Test
    public void phaseTwoDefaultsAndParentDependency() {
        assertTrue(ModuleId.WEB_COMPAT.defaultEnabled());
        assertFalse(ModuleId.MOBILE_SHELL.defaultEnabled());
        assertTrue(ModuleId.ENTER_NEWLINE.defaultEnabled());
        assertFalse(ModuleId.VOICE_INPUT.defaultEnabled());
        assertTrue(ModuleId.NATIVE_DOWNLOAD.defaultEnabled());
        assertFalse(ModuleId.SERVER_FAILOVER.defaultEnabled());

        Map<ModuleId, Boolean> raw = new EnumMap<>(ModuleId.class);
        raw.put(ModuleId.MOBILE_SHELL, false);
        raw.put(ModuleId.ENTER_NEWLINE, true);
        assertTrue(ModuleRules.effective(ModuleId.ENTER_NEWLINE, raw));
    }

    @Test
    public void updateNoticeModulesDefaultOnAndBannerDependsOnNotify() {
        assertTrue(ModuleId.UPDATE_NOTIFY.defaultEnabled());
        assertTrue(ModuleId.UPDATE_BANNER.defaultEnabled());
        assertTrue(ModuleId.UPDATE_NOTIFY_ANDROID.defaultEnabled());
        Map<ModuleId, Boolean> raw = new EnumMap<>(ModuleId.class);
        raw.put(ModuleId.UPDATE_NOTIFY, false);
        raw.put(ModuleId.UPDATE_BANNER, true);
        raw.put(ModuleId.UPDATE_NOTIFY_ANDROID, true);
        assertFalse(ModuleRules.effective(ModuleId.UPDATE_BANNER, raw));
        assertFalse(ModuleRules.effective(ModuleId.UPDATE_NOTIFY_ANDROID, raw));
        raw.put(ModuleId.UPDATE_NOTIFY, true);
        assertTrue(ModuleRules.effective(ModuleId.UPDATE_BANNER, raw));
        assertTrue(ModuleRules.effective(ModuleId.UPDATE_NOTIFY_ANDROID, raw));
    }

    @Test
    public void securityOptionsStartOffAndChildrenDependOnAppLock() {
        assertFalse(ModuleId.LOCK_CONFIRM_DISABLE.defaultEnabled());
        assertEquals(ModuleId.APP_LOCK, ModuleId.LOCK_CONFIRM_DISABLE.parent());
        assertFalse(ModuleId.LOCK_HIDE_NOTIFICATION_ACTIONS.defaultEnabled());
        assertEquals(ModuleId.APP_LOCK, ModuleId.LOCK_HIDE_NOTIFICATION_ACTIONS.parent());
        assertFalse(ModuleId.LOCK_SECURE_SCREEN.defaultEnabled());
        assertEquals(ModuleId.APP_LOCK, ModuleId.LOCK_SECURE_SCREEN.parent());
        assertFalse(ModuleId.SECURITY_WARNINGS.defaultEnabled());
        assertEquals(null, ModuleId.SECURITY_WARNINGS.parent());

        Map<ModuleId, Boolean> raw = new EnumMap<>(ModuleId.class);
        raw.put(ModuleId.APP_LOCK, false);
        raw.put(ModuleId.LOCK_CONFIRM_DISABLE, true);
        raw.put(ModuleId.LOCK_HIDE_NOTIFICATION_ACTIONS, true);
        raw.put(ModuleId.LOCK_SECURE_SCREEN, true);
        raw.put(ModuleId.SECURITY_WARNINGS, true);
        assertFalse(ModuleRules.effective(ModuleId.LOCK_CONFIRM_DISABLE, raw));
        assertFalse(ModuleRules.effective(ModuleId.LOCK_HIDE_NOTIFICATION_ACTIONS, raw));
        assertFalse(ModuleRules.effective(ModuleId.LOCK_SECURE_SCREEN, raw));
        assertTrue(ModuleRules.effective(ModuleId.SECURITY_WARNINGS, raw));

        raw.put(ModuleId.APP_LOCK, true);
        assertTrue(ModuleRules.effective(ModuleId.LOCK_CONFIRM_DISABLE, raw));
        assertTrue(ModuleRules.effective(ModuleId.LOCK_HIDE_NOTIFICATION_ACTIONS, raw));
        assertTrue(ModuleRules.effective(ModuleId.LOCK_SECURE_SCREEN, raw));
    }

    @Test
    public void exportProfilePasswordsStartsOffAndHasNoParent() {
        assertFalse(ModuleId.EXPORT_PROFILE_PASSWORDS.defaultEnabled());
        assertEquals(null, ModuleId.EXPORT_PROFILE_PASSWORDS.parent());
        assertEquals("exportProfilePasswords", ModuleId.EXPORT_PROFILE_PASSWORDS.key());
    }
}
