package dev.markus.dsh.config;

import org.junit.Test;
import dev.markus.dsh.lock.LockRules;
import static org.junit.Assert.assertEquals;




public class SettingOptionsTest {

    @Test
    public void slotsConvertBetweenIndexAndValue() {
        assertEquals(0, SettingOptions.slotsIndex(2));
        assertEquals(1, SettingOptions.slotsIndex(4));
        assertEquals(2, SettingOptions.slotsIndex(6));
        assertEquals(3, SettingOptions.slotsIndex(8));
        assertEquals(2, SettingOptions.slotsFor(0));
        assertEquals(4, SettingOptions.slotsFor(1));
        assertEquals(6, SettingOptions.slotsFor(2));
        assertEquals(8, SettingOptions.slotsFor(3));
    }

    @Test
    public void slotsFallBackToSix() {
        assertEquals(2, SettingOptions.slotsIndex(3));
        assertEquals(6, SettingOptions.slotsFor(-1));
        assertEquals(6, SettingOptions.slotsFor(4));
    }

    @Test
    public void durationMapsToSpinnerPosition() {
        assertEquals(0, SettingOptions.animationIndex(100));
        assertEquals(0, SettingOptions.animationIndex(150));
        assertEquals(1, SettingOptions.animationIndex(151));
        assertEquals(1, SettingOptions.animationIndex(299));
        assertEquals(2, SettingOptions.animationIndex(300));
        assertEquals(2, SettingOptions.animationIndex(500));
    }

    @Test
    public void durationForFallsBackToDefault() {
        assertEquals(120, SettingOptions.durationFor(0));
        assertEquals(200, SettingOptions.durationFor(1));
        assertEquals(350, SettingOptions.durationFor(2));
        assertEquals(AppConfig.ANIMATION_DEFAULT, SettingOptions.durationFor(-1));
        assertEquals(AppConfig.ANIMATION_DEFAULT, SettingOptions.durationFor(3));
    }

    @Test
    public void lockTimeoutMapsKnownValues() {
        assertEquals(0, SettingOptions.lockTimeoutIndex(LockRules.LOCK_ONE_MINUTE));
        assertEquals(1, SettingOptions.lockTimeoutIndex(LockRules.LOCK_IMMEDIATE));
        assertEquals(2, SettingOptions.lockTimeoutIndex(LockRules.LOCK_FIVE_MINUTES));
        assertEquals(3, SettingOptions.lockTimeoutIndex(LockRules.LOCK_ON_OPEN_ONLY));
        assertEquals(LockRules.LOCK_ONE_MINUTE, SettingOptions.lockTimeoutFor(0));
        assertEquals(LockRules.LOCK_IMMEDIATE, SettingOptions.lockTimeoutFor(1));
        assertEquals(LockRules.LOCK_FIVE_MINUTES, SettingOptions.lockTimeoutFor(2));
        assertEquals(LockRules.LOCK_ON_OPEN_ONLY, SettingOptions.lockTimeoutFor(3));
    }

    @Test
    public void lockTimeoutUnknownFallsBackToOneMinute() {
        assertEquals(0, SettingOptions.lockTimeoutIndex(123));
        assertEquals(LockRules.LOCK_ONE_MINUTE, SettingOptions.lockTimeoutFor(-1));
        assertEquals(LockRules.LOCK_ONE_MINUTE, SettingOptions.lockTimeoutFor(4));
    }

    @Test
    public void barPositionMapsSpinnerIndex() {
        assertEquals(0, SettingOptions.barPositionIndex(AppConfig.POSITION_LEFT));
        assertEquals(1, SettingOptions.barPositionIndex(AppConfig.POSITION_RIGHT));
        assertEquals(1, SettingOptions.barPositionIndex(99));
        assertEquals(AppConfig.POSITION_LEFT, SettingOptions.barPositionFor(0));
        assertEquals(AppConfig.POSITION_RIGHT, SettingOptions.barPositionFor(1));
        assertEquals(AppConfig.POSITION_RIGHT, SettingOptions.barPositionFor(-1));
    }

    @Test
    public void accentIndexKeepsValidValuesAndFallsBackToIndigo() {
        assertEquals(0, SettingOptions.accentIndex(0));
        assertEquals(4, SettingOptions.accentIndex(4));
        assertEquals(5, SettingOptions.accentIndex(5));
        assertEquals(0, SettingOptions.accentIndex(-1));
        assertEquals(0, SettingOptions.accentIndex(6));
        assertEquals(6, SettingOptions.accentCount());
        assertEquals(5, SettingOptions.ACCENT_DYNAMIC);
    }

    @Test
    public void motionDurationStaysShortAndRespectsConfiguredRange() {
        assertEquals(150, SettingOptions.motionDuration(-10));
        assertEquals(150, SettingOptions.motionDuration(0));
        assertEquals(150, SettingOptions.motionDuration(120));
        assertEquals(200, SettingOptions.motionDuration(200));
        assertEquals(250, SettingOptions.motionDuration(350));
        assertEquals(250, SettingOptions.motionDuration(5000));
    }
}
