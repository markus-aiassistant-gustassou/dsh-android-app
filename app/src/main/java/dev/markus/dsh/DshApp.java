package dev.markus.dsh;

import android.app.Activity;
import android.app.Application;
import android.os.Bundle;
import android.os.SystemClock;

import java.util.ArrayList;
import java.util.List;

/**
 * Acompanha o ciclo de vida das telas para saber quando o app inteiro foi para
 * segundo plano. Trocar de uma tela interna para outra não conta como sair.
 */
public class DshApp extends Application {

    private static int started;
    private static long backgroundSince;
    private static boolean unlocked;
    private static List<Long> rendererCrashes = new ArrayList<>();

    @Override
    public void onCreate() {
        super.onCreate();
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
                    backgroundSince = SystemClock.elapsedRealtime();
                }
            }

            @Override
            public void onActivitySaveInstanceState(Activity activity, Bundle outState) {
            }

            @Override
            public void onActivityDestroyed(Activity activity) {
            }
        });
    }

    static boolean isUnlocked() {
        return unlocked;
    }

    static void markUnlocked() {
        unlocked = true;
    }

    static void lock() {
        unlocked = false;
    }

    static long backgroundSince() {
        return backgroundSince;
    }

    static void clearBackgroundSince() {
        backgroundSince = 0L;
    }

    static boolean allowRendererRecovery() {
        long now = SystemClock.elapsedRealtime();
        rendererCrashes = RecoveryRules.prune(rendererCrashes, now);
        if (!RecoveryRules.canAttempt(rendererCrashes.size())) {
            return false;
        }
        rendererCrashes.add(now);
        return true;
    }

    static void clearRendererCrashes() {
        rendererCrashes.clear();
    }
}
