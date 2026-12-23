package dev.markus.dsh;

import dev.markus.dsh.config.AppConfig;
import dev.markus.dsh.connection.VpnNetworkTracker;
import dev.markus.dsh.integrations.AppShareTarget;
import dev.markus.dsh.integrations.AppShortcuts;
import dev.markus.dsh.web.RecoveryRules;

import android.app.Activity;
import android.app.Application;
import android.os.Bundle;
import android.os.SystemClock;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

/**
 * Acompanha o ciclo de vida das telas para saber quando o app inteiro foi para
 * segundo plano. Trocar de uma tela interna para outra não conta como sair.
 */
public class DshApp extends Application {

    private static int started;
    private static long backgroundSince;
    private static boolean unlocked;
    private static List<Long> rendererCrashes = new ArrayList<>();
    private static final Set<Activity> INTERNAL_RECREATIONS =
            Collections.newSetFromMap(new IdentityHashMap<Activity, Boolean>());

    @Override
    public void onCreate() {
        super.onCreate();
        VpnNetworkTracker.register(this);
        AppShareTarget.sync(this);
        AppShortcuts.sync(this);
        registerActivityLifecycleCallbacks(new ActivityLifecycleCallbacks() {
            @Override
            public void onActivityCreated(Activity activity, Bundle savedInstanceState) {
            }

            @Override
            public void onActivityStarted(Activity activity) {
                started++;
            }

            @Override
            public void onActivityResumed(Activity activity) {
            }

            @Override
            public void onActivityPaused(Activity activity) {
            }

            @Override
            public void onActivityStopped(Activity activity) {
                started = Math.max(0, started - 1);
                if (started == 0) {
                    if (!activity.isChangingConfigurations()
                            && !isInternalRecreation(activity)) {
                        backgroundSince = SystemClock.elapsedRealtime();
                    }
                }
            }

            @Override
            public void onActivitySaveInstanceState(Activity activity, Bundle outState) {
            }

            @Override
            public void onActivityDestroyed(Activity activity) {
                synchronized (INTERNAL_RECREATIONS) {
                    INTERNAL_RECREATIONS.remove(activity);
                }
            }
        });
    }

    public static boolean isUnlocked() {
        return unlocked;
    }

    public static void markUnlocked() {
        unlocked = true;
    }

    public static void lock() {
        unlocked = false;
        AppConfig.clearPassCache();
    }

    public static long backgroundSince() {
        return backgroundSince;
    }

    public static void clearBackgroundSince() {
        backgroundSince = 0L;
    }

    public static boolean allowRendererRecovery() {
        long now = SystemClock.elapsedRealtime();
        rendererCrashes = RecoveryRules.prune(rendererCrashes, now);
        if (!RecoveryRules.canAttempt(rendererCrashes.size())) {
            return false;
        }
        rendererCrashes.add(now);
        return true;
    }

    public static void clearRendererCrashes() {
        rendererCrashes.clear();
    }

    public static void recreate(Activity activity) {
        if (activity == null) {
            return;
        }
        synchronized (INTERNAL_RECREATIONS) {
            INTERNAL_RECREATIONS.add(activity);
        }
        try {
            activity.recreate();
        } catch (RuntimeException error) {
            synchronized (INTERNAL_RECREATIONS) {
                INTERNAL_RECREATIONS.remove(activity);
            }
            throw error;
        }
    }

    public static boolean isInternalRecreation(Activity activity) {
        if (activity == null) {
            return false;
        }
        synchronized (INTERNAL_RECREATIONS) {
            return INTERNAL_RECREATIONS.contains(activity);
        }
    }
}
