package dev.markus.dsh.config;

import dev.markus.dsh.lock.LockRules;


/**
 * Conversões puras entre valores salvos e posições dos seletores da tela
 * Configurar.
 */
public final class SettingOptions {

    static final int[] ANIMATION_DURATIONS = {120, 200, 350};
    static final int[] LOCK_TIMEOUTS = {
            LockRules.LOCK_ONE_MINUTE,
            LockRules.LOCK_IMMEDIATE,
            LockRules.LOCK_FIVE_MINUTES,
            LockRules.LOCK_ON_OPEN_ONLY
    };
    public static final int ACCENT_DYNAMIC = 5;
    private static final int ACCENT_COUNT = ACCENT_DYNAMIC + 1;
    private static final int MOTION_MIN_DURATION_MS = 150;
    private static final int MOTION_MAX_DURATION_MS = 250;

    private SettingOptions() {
    }

    public static int slotsIndex(int slots) {
        return slots == 2 ? 0 : slots == 4 ? 1 : slots == 8 ? 3 : 2;
    }

    public static int slotsFor(int index) {
        return index == 0 ? 2 : index == 1 ? 4 : index == 3 ? 8 : 6;
    }

    public static int durationFor(int index) {
        if (index < 0 || index >= ANIMATION_DURATIONS.length) {
            return AppConfig.ANIMATION_DEFAULT;
        }
        return ANIMATION_DURATIONS[index];
    }

    public static int animationIndex(int duration) {
        return duration <= 150 ? 0 : duration >= 300 ? 2 : 1;
    }

    public static int lockTimeoutIndex(int timeoutMs) {
        int safe = LockRules.normalizeTimeout(timeoutMs);
        for (int index = 0; index < LOCK_TIMEOUTS.length; index++) {
            if (LOCK_TIMEOUTS[index] == safe) {
                return index;
            }
        }
        return 0;
    }

    public static int lockTimeoutFor(int index) {
        return index >= 0 && index < LOCK_TIMEOUTS.length
                ? LOCK_TIMEOUTS[index]
                : LockRules.LOCK_ONE_MINUTE;
    }

    public static int barPositionIndex(int position) {
        return position == AppConfig.POSITION_LEFT ? 0 : 1;
    }

    public static int barPositionFor(int index) {
        return index == 0 ? AppConfig.POSITION_LEFT : AppConfig.POSITION_RIGHT;
    }

    public static int accentIndex(int accent) {
        return accent >= 0 && accent < ACCENT_COUNT ? accent : AppConfig.DEFAULT_ACCENT;
    }

    public static int accentCount() {
        return ACCENT_COUNT;
    }

    public static int motionDuration(int configuredMs) {
        return Math.max(MOTION_MIN_DURATION_MS,
                Math.min(MOTION_MAX_DURATION_MS, configuredMs));
    }
}
