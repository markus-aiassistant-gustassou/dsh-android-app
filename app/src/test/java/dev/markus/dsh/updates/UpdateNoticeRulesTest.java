package dev.markus.dsh.updates;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class UpdateNoticeRulesTest {

    private static final long HOUR = 60L * 60L * 1000L;
    private static final long NOW = 1_800_000_000_000L;

    @Test
    public void automaticCheckRequiresNotificationsEnabled() {
        assertFalse(UpdateNoticeRules.shouldCheckAutomatically(false, 0L, NOW));
        assertFalse(UpdateNoticeRules.shouldCheckAutomatically(false, NOW - 24 * HOUR, NOW));
    }

    @Test
    public void automaticCheckRunsWhenNeverChecked() {
        assertTrue(UpdateNoticeRules.shouldCheckAutomatically(true, 0L, NOW));
        assertTrue(UpdateNoticeRules.shouldCheckAutomatically(true, -1L, NOW));
    }

    @Test
    public void automaticCheckWaitsForCooldown() {
        assertFalse(UpdateNoticeRules.shouldCheckAutomatically(
                true, NOW - (UpdateNoticeRules.CHECK_COOLDOWN_MS - 1), NOW));
        assertFalse(UpdateNoticeRules.shouldCheckAutomatically(true, NOW, NOW));
        assertFalse(UpdateNoticeRules.shouldCheckAutomatically(true, NOW + HOUR, NOW));
    }

    @Test
    public void automaticCheckRunsAtAndAfterCooldown() {
        assertTrue(UpdateNoticeRules.shouldCheckAutomatically(
                true, NOW - UpdateNoticeRules.CHECK_COOLDOWN_MS, NOW));
        assertTrue(UpdateNoticeRules.shouldCheckAutomatically(
                true, NOW - UpdateNoticeRules.CHECK_COOLDOWN_MS - HOUR, NOW));
    }

    @Test
    public void pendingUpdateComparesVersionsSafely() {
        assertTrue(UpdateNoticeRules.hasPendingUpdate("0.32.0", "0.31.0"));
        assertTrue(UpdateNoticeRules.hasPendingUpdate("v0.32.0", "0.31.9"));
        assertFalse(UpdateNoticeRules.hasPendingUpdate("0.31.0", "0.31.0"));
        assertFalse(UpdateNoticeRules.hasPendingUpdate("0.31.9", "0.32.0"));
        assertFalse(UpdateNoticeRules.hasPendingUpdate(null, "0.31.0"));
        assertFalse(UpdateNoticeRules.hasPendingUpdate("", "0.31.0"));
        assertFalse(UpdateNoticeRules.hasPendingUpdate("0.32.0-beta", "0.31.0"));
        assertFalse(UpdateNoticeRules.hasPendingUpdate("0.32.0", null));
        assertFalse(UpdateNoticeRules.hasPendingUpdate("0.32.0", ""));
        assertFalse(UpdateNoticeRules.hasPendingUpdate("0.32.0", "versao-invalida"));
        assertFalse(UpdateNoticeRules.hasPendingUpdate(
                "999999999999999999999999999", "0.31.0"));
    }

    @Test
    public void gearBadgeRequiresNotificationsAndPendingUpdate() {
        assertTrue(UpdateNoticeRules.shouldShowGearBadge(true, "0.32.0", "0.31.0"));
        assertFalse(UpdateNoticeRules.shouldShowGearBadge(false, "0.32.0", "0.31.0"));
        assertFalse(UpdateNoticeRules.shouldShowGearBadge(true, "0.31.0", "0.31.0"));
        assertFalse(UpdateNoticeRules.shouldShowGearBadge(true, "", "0.31.0"));
    }

    @Test
    public void settingsBannerRequiresBothModulesAndPendingUpdate() {
        assertTrue(UpdateNoticeRules.shouldShowSettingsBanner(
                true, true, "0.32.0", "0.31.0", ""));
        assertFalse(UpdateNoticeRules.shouldShowSettingsBanner(
                false, true, "0.32.0", "0.31.0", ""));
        assertFalse(UpdateNoticeRules.shouldShowSettingsBanner(
                true, false, "0.32.0", "0.31.0", ""));
        assertFalse(UpdateNoticeRules.shouldShowSettingsBanner(
                true, true, "0.31.0", "0.31.0", ""));
    }

    @Test
    public void dismissedVersionHidesTheBanner() {
        assertFalse(UpdateNoticeRules.shouldShowSettingsBanner(
                true, true, "0.32.0", "0.31.0", "0.32.0"));
        assertFalse(UpdateNoticeRules.shouldShowSettingsBanner(
                true, true, "v0.32.0", "0.31.0", "0.32"));
        assertFalse(UpdateNoticeRules.shouldShowSettingsBanner(
                true, true, "0.32.0", "0.31.0", "v0.32.0"));
        assertTrue(UpdateNoticeRules.shouldShowSettingsBanner(
                true, true, "0.32.0", "0.31.0", "0.31.0"));
        assertTrue(UpdateNoticeRules.shouldShowSettingsBanner(
                true, true, "0.33.0", "0.31.0", "0.32.0"));
    }

    @Test
    public void invalidOrEmptyDismissedVersionDoesNotHideTheBanner() {
        assertTrue(UpdateNoticeRules.shouldShowSettingsBanner(
                true, true, "0.32.0", "0.31.0", null));
        assertTrue(UpdateNoticeRules.shouldShowSettingsBanner(
                true, true, "0.32.0", "0.31.0", ""));
        assertTrue(UpdateNoticeRules.shouldShowSettingsBanner(
                true, true, "0.32.0", "0.31.0", "descartada-invalida"));
    }

    @Test
    public void androidNotificationRequiresModulesAndPendingUpdate() {
        assertTrue(UpdateNoticeRules.shouldShowAndroidNotification(
                true, true, "0.32.0", "0.31.0", ""));
        assertFalse(UpdateNoticeRules.shouldShowAndroidNotification(
                false, true, "0.32.0", "0.31.0", ""));
        assertFalse(UpdateNoticeRules.shouldShowAndroidNotification(
                true, false, "0.32.0", "0.31.0", ""));
        assertFalse(UpdateNoticeRules.shouldShowAndroidNotification(
                true, true, "0.31.0", "0.31.0", ""));
        assertFalse(UpdateNoticeRules.shouldShowAndroidNotification(
                true, true, "", "0.31.0", ""));
    }

    @Test
    public void androidNotificationIsSentOncePerVersion() {
        assertFalse(UpdateNoticeRules.shouldShowAndroidNotification(
                true, true, "0.32.0", "0.31.0", "0.32.0"));
        assertFalse(UpdateNoticeRules.shouldShowAndroidNotification(
                true, true, "v0.32.0", "0.31.0", "0.32"));
        assertFalse(UpdateNoticeRules.shouldShowAndroidNotification(
                true, true, "0.32.0", "0.31.0", "v0.32.0"));
        assertTrue(UpdateNoticeRules.shouldShowAndroidNotification(
                true, true, "0.32.0", "0.31.0", "0.31.0"));
        assertTrue(UpdateNoticeRules.shouldShowAndroidNotification(
                true, true, "0.33.0", "0.31.0", "0.32.0"));
        assertTrue(UpdateNoticeRules.shouldShowAndroidNotification(
                true, true, "0.32.0", "0.31.0", null));
        assertTrue(UpdateNoticeRules.shouldShowAndroidNotification(
                true, true, "0.32.0", "0.31.0", ""));
        assertTrue(UpdateNoticeRules.shouldShowAndroidNotification(
                true, true, "0.32.0", "0.31.0", "avisada-invalida"));
    }

    @Test
    public void obsoletePendingStateIsClearedWhenInstalledCatchesUp() {
        assertTrue(UpdateNoticeRules.shouldClearPending("0.32.0", "0.32.0"));
        assertTrue(UpdateNoticeRules.shouldClearPending("v0.32.0", "0.33.0"));
        assertTrue(UpdateNoticeRules.shouldClearPending("0.32.0", "0.32"));
        assertFalse(UpdateNoticeRules.shouldClearPending("0.32.0", "0.31.9"));
        assertFalse(UpdateNoticeRules.shouldClearPending("", "0.32.0"));
        assertFalse(UpdateNoticeRules.shouldClearPending(null, "0.32.0"));
        assertTrue(UpdateNoticeRules.shouldClearPending("invalida", "0.32.0"));
        assertFalse(UpdateNoticeRules.shouldClearPending("0.32.0", null));
        assertFalse(UpdateNoticeRules.shouldClearPending("0.32.0", "invalida"));
    }
}
