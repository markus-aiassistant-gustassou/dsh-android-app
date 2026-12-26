package dev.markus.dsh.updates;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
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
    public void remainingCooldownCountsDownFromLastCheck() {
        long last = NOW - 2 * HOUR;
        assertEquals(UpdateNoticeRules.CHECK_COOLDOWN_MS - 2 * HOUR,
                UpdateNoticeRules.remainingCooldownMs(last, NOW));
        assertEquals(1L, UpdateNoticeRules.remainingCooldownMs(
                NOW - (UpdateNoticeRules.CHECK_COOLDOWN_MS - 1L), NOW));
        assertEquals(0L, UpdateNoticeRules.remainingCooldownMs(
                NOW - UpdateNoticeRules.CHECK_COOLDOWN_MS, NOW));
        assertEquals(0L, UpdateNoticeRules.remainingCooldownMs(
                NOW - UpdateNoticeRules.CHECK_COOLDOWN_MS - HOUR, NOW));
    }

    @Test
    public void remainingCooldownHandlesNeverCheckedAndClockSkew() {
        assertEquals(0L, UpdateNoticeRules.remainingCooldownMs(0L, NOW));
        assertEquals(0L, UpdateNoticeRules.remainingCooldownMs(-1L, NOW));
        assertEquals(UpdateNoticeRules.CHECK_COOLDOWN_MS,
                UpdateNoticeRules.remainingCooldownMs(NOW, NOW));
        assertEquals(UpdateNoticeRules.CHECK_COOLDOWN_MS,
                UpdateNoticeRules.remainingCooldownMs(NOW + HOUR, NOW));
    }

    @Test
    public void nextScheduleDelayNeverFiresImmediately() {
        assertEquals(UpdateNoticeRules.MIN_SCHEDULE_DELAY_MS,
                UpdateNoticeRules.nextScheduleDelayMs(0L, NOW));
        assertEquals(UpdateNoticeRules.MIN_SCHEDULE_DELAY_MS,
                UpdateNoticeRules.nextScheduleDelayMs(
                        NOW - UpdateNoticeRules.CHECK_COOLDOWN_MS, NOW));
        assertEquals(UpdateNoticeRules.MIN_SCHEDULE_DELAY_MS,
                UpdateNoticeRules.nextScheduleDelayMs(
                        NOW - UpdateNoticeRules.CHECK_COOLDOWN_MS - HOUR, NOW));
        assertEquals(UpdateNoticeRules.CHECK_COOLDOWN_MS - 2 * HOUR,
                UpdateNoticeRules.nextScheduleDelayMs(NOW - 2 * HOUR, NOW));
        assertEquals(UpdateNoticeRules.CHECK_COOLDOWN_MS,
                UpdateNoticeRules.nextScheduleDelayMs(NOW, NOW));
    }

    @Test
    public void failureBackoffPreventsRequestStorm() {
        assertFalse(UpdateNoticeRules.failureBackoffActive(0L, NOW));
        assertTrue(UpdateNoticeRules.failureBackoffActive(NOW, NOW));
        assertTrue(UpdateNoticeRules.failureBackoffActive(
                NOW - UpdateNoticeRules.FAILURE_RETRY_MS + 1L, NOW));
        assertFalse(UpdateNoticeRules.failureBackoffActive(
                NOW - UpdateNoticeRules.FAILURE_RETRY_MS, NOW));
        assertTrue(UpdateNoticeRules.failureBackoffActive(NOW + HOUR, NOW));
    }

    @Test
    public void failedAttemptSchedulesTheFifteenMinuteRetry() {
        long lastCheck = NOW - 13 * HOUR;
        long attempt = NOW - 60_000L;
        assertEquals(UpdateNoticeRules.FAILURE_RETRY_MS - 60_000L,
                UpdateNoticeRules.nextScheduleDelayMs(lastCheck, attempt, NOW));
        assertEquals(UpdateNoticeRules.FAILURE_RETRY_MS,
                UpdateNoticeRules.nextScheduleDelayMs(lastCheck, NOW + HOUR, NOW));
        assertEquals(UpdateNoticeRules.MIN_SCHEDULE_DELAY_MS,
                UpdateNoticeRules.nextScheduleDelayMs(
                        lastCheck, NOW - UpdateNoticeRules.FAILURE_RETRY_MS, NOW));
    }

    @Test
    public void successfulCheckKeepsTheTwelveHourWindow() {
        long lastCheck = NOW - 2 * HOUR;
        assertEquals(UpdateNoticeRules.CHECK_COOLDOWN_MS - 2 * HOUR,
                UpdateNoticeRules.nextScheduleDelayMs(lastCheck, lastCheck, NOW));
        assertEquals(UpdateNoticeRules.CHECK_COOLDOWN_MS - 2 * HOUR,
                UpdateNoticeRules.nextScheduleDelayMs(
                        lastCheck, lastCheck - HOUR, NOW));
    }

    @Test
    public void reschedulingDoesNotMoveTheTwelveHourWindow() {
        long last = NOW - 2 * HOUR;
        long firstDue = NOW + UpdateNoticeRules.nextScheduleDelayMs(last, NOW);
        long later = NOW + 5L * 60L * 1000L;
        long secondDue = later
                + UpdateNoticeRules.nextScheduleDelayMs(last, later);
        assertEquals(last + UpdateNoticeRules.CHECK_COOLDOWN_MS, firstDue);
        assertEquals(firstDue, secondDue);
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

    @Test
    public void etagIsSentOnlyWithoutPendingVersionMissingItsRelease() {
        // Sem versão pendente, o 304 economiza a cota da API do GitHub.
        assertTrue(UpdateNoticeRules.shouldSendEtag("W/\"abc\"", "", false));
        assertTrue(UpdateNoticeRules.shouldSendEtag("W/\"abc\"", null, false));
        // Pendente com o release em memória: pode enviar, o 304 reaproveita.
        assertTrue(UpdateNoticeRules.shouldSendEtag("W/\"abc\"", "0.55.0", true));
        // Pendente sem release em memória (processo reiniciou): não enviar,
        // senão o 304 viraria um falso "app atualizado".
        assertFalse(UpdateNoticeRules.shouldSendEtag("W/\"abc\"", "0.55.0", false));
        assertFalse(UpdateNoticeRules.shouldSendEtag("", "", false));
        assertFalse(UpdateNoticeRules.shouldSendEtag(null, "", false));
    }

    @Test
    public void notModifiedKeepsPendingReleaseWhenOneIsCached() {
        assertEquals(UpdateNoticeRules.NotModifiedAction.UP_TO_DATE,
                UpdateNoticeRules.actionOnNotModified("", false));
        assertEquals(UpdateNoticeRules.NotModifiedAction.UP_TO_DATE,
                UpdateNoticeRules.actionOnNotModified(null, false));
        assertEquals(UpdateNoticeRules.NotModifiedAction.USE_CACHED_RELEASE,
                UpdateNoticeRules.actionOnNotModified("0.55.0", true));
        assertEquals(UpdateNoticeRules.NotModifiedAction.FAIL,
                UpdateNoticeRules.actionOnNotModified("0.55.0", false));
    }
}
