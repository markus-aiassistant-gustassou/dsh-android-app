package dev.markus.dsh.updates;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;

import dev.markus.dsh.config.AppModules;
import dev.markus.dsh.config.ModuleId;
import dev.markus.dsh.main.MainActivityRef;

/**
 * Coordena o estado do aviso de atualizacao: verificacao automatica com
 * cooldown, verificacao manual, cache do release em memoria e limpeza quando
 * a versao instalada alcanca a disponivel.
 */
public final class UpdateNoticeManager {

    private static final Object LOCK = new Object();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final List<Runnable> CALLBACKS = new ArrayList<>();
    private static UpdateRelease cachedRelease;
    private static UpdateChecker.Task inFlight;
    private static WeakReference<Context> scheduledContext = new WeakReference<>(null);
    private static volatile long lastAttemptMs;
    private static final Runnable PERIODIC_CHECK = () -> {
        Context app = scheduledContext.get();
        if (app == null) {
            return;
        }
        if (!AppModules.isEnabled(app, ModuleId.UPDATE_NOTIFY)) {
            scheduledContext = new WeakReference<>(null);
            return;
        }
        check(app, MainActivityRef::refreshUpdateBadge);
        schedulePeriodicCheck(app);
    };

    private UpdateNoticeManager() {
    }

    public static void checkIfDue(Context context, Runnable onStateChanged) {
        check(context, onStateChanged);
    }

    /**
     * Confere a atualização ao abrir o app respeitando o cooldown de 12 horas
     * e agenda a próxima conferência automática para quando o intervalo
     * vencer, sem adiar nem antecipar a janela a cada retomada.
     */
    public static void checkOnOpen(Context context, Runnable onStateChanged) {
        check(context, onStateChanged);
        schedulePeriodicCheck(context);
    }

    private static void check(Context context, Runnable onStateChanged) {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            MAIN.post(() -> check(context, onStateChanged));
            return;
        }
        Context app = context.getApplicationContext();
        clearObsolete(app);
        if (!AppModules.isEnabled(app, ModuleId.UPDATE_NOTIFY)) {
            UpdateNotifier.cancelAndReset(app);
            return;
        }
        long last = UpdateNoticeStore.lastCheckMs(app);
        long now = System.currentTimeMillis();
        if (!UpdateNoticeRules.shouldCheckAutomatically(true, last, now)) {
            return;
        }
        final UpdateChecker.Task[] holder = new UpdateChecker.Task[1];
        synchronized (LOCK) {
            if (inFlight != null && inFlight.isCancelled()) {
                inFlight = null;
                CALLBACKS.clear();
            }
            if (inFlight != null) {
                addCallbackLocked(onStateChanged);
                return;
            }
            if (UpdateNoticeRules.failureBackoffActive(lastAttemptMs, now)) {
                return;
            }
            CALLBACKS.clear();
            addCallbackLocked(onStateChanged);
            lastAttemptMs = System.currentTimeMillis();
            inFlight = UpdateChecker.check(app, new UpdateChecker.Callback() {
                @Override
                public void onUpdate(UpdateRelease release) {
                    finish(holder[0], false);
                    recordUpdateAvailable(app, release);
                    synchronized (LOCK) {
                        lastAttemptMs = 0L;
                    }
                    UpdateNotifier.notifyIfNeeded(app, release.version);
                    rescheduleIfScheduled(app);
                    runCallbacks();
                }

                @Override
                public void onUpToDate(String currentVersion) {
                    finish(holder[0], false);
                    recordUpToDate(app);
                    synchronized (LOCK) {
                        lastAttemptMs = 0L;
                    }
                    rescheduleIfScheduled(app);
                    runCallbacks();
                }

                @Override
                public void onError(int messageRes) {
                    finish(holder[0], true);
                    rescheduleIfScheduled(app);
                }
            });
            holder[0] = inFlight;
        }
    }

    public static void cancelPendingCheck() {
        cancelScheduledCheck();
        cancelInFlightCheck();
    }

    /**
     * Interrompe só a consulta em andamento, sem remover o timer periódico nem
     * apagar a marca de tentativa falha: a verificação manual não pode zerar
     * o retry de 15 minutos nem destruir o agendamento do aviso no Android.
     */
    public static void cancelInFlightCheck() {
        UpdateChecker.Task task;
        synchronized (LOCK) {
            task = inFlight;
            inFlight = null;
            CALLBACKS.clear();
        }
        if (task != null) {
            task.cancel();
        }
    }

    public static void cancelScheduledCheck() {
        MAIN.removeCallbacks(PERIODIC_CHECK);
        scheduledContext = new WeakReference<>(null);
    }

    private static void schedulePeriodicCheck(Context context) {
        Context app = context.getApplicationContext();
        MAIN.removeCallbacks(PERIODIC_CHECK);
        scheduledContext = new WeakReference<>(app);
        // O relógio de referência é a última checagem concluída (ou a última
        // tentativa que falhou, que usa o retry curto de 15 minutos).
        long delay = UpdateNoticeRules.nextScheduleDelayMs(
                UpdateNoticeStore.lastCheckMs(app), lastAttemptMs,
                System.currentTimeMillis());
        MAIN.postDelayed(PERIODIC_CHECK, delay);
    }

    private static void rescheduleIfScheduled(Context app) {
        if (scheduledContext.get() == app) {
            schedulePeriodicCheck(app);
        }
    }

    /**
     * Sincroniza o aviso do Android com o estado salvo e com os módulos.
     * Também é chamado ao ligar ou desligar os interruptores nas configurações.
     */
    public static void syncUpdateNotification(Context context) {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            MAIN.post(() -> syncUpdateNotification(context));
            return;
        }
        Context app = context.getApplicationContext();
        clearObsolete(app);
        boolean updateNotify = AppModules.isEnabled(app, ModuleId.UPDATE_NOTIFY);
        boolean androidNotify = AppModules.isEnabled(
                app, ModuleId.UPDATE_NOTIFY_ANDROID);
        if (!updateNotify || !androidNotify) {
            UpdateNotifier.cancelAndReset(app);
            return;
        }
        String available = UpdateNoticeStore.availableVersion(app);
        if (available.isEmpty()) {
            return;
        }
        UpdateNotifier.notifyIfNeeded(app, available);
    }

    public static boolean shouldShowBadge(Context context) {
        Context app = context.getApplicationContext();
        clearObsolete(app);
        boolean notify = AppModules.isEnabled(app, ModuleId.UPDATE_NOTIFY);
        return UpdateNoticeRules.shouldShowGearBadge(
                notify,
                UpdateNoticeStore.availableVersion(app),
                UpdateChecker.installedVersion(app));
    }

    public static boolean shouldShowBanner(Context context) {
        Context app = context.getApplicationContext();
        clearObsolete(app);
        boolean notify = AppModules.isEnabled(app, ModuleId.UPDATE_NOTIFY);
        boolean banner = AppModules.isEnabled(app, ModuleId.UPDATE_BANNER);
        return UpdateNoticeRules.shouldShowSettingsBanner(
                notify,
                banner,
                UpdateNoticeStore.availableVersion(app),
                UpdateChecker.installedVersion(app),
                UpdateNoticeStore.dismissedVersion(app));
    }

    public static String availableVersion(Context context) {
        Context app = context.getApplicationContext();
        clearObsolete(app);
        return UpdateNoticeStore.availableVersion(app);
    }

    public static UpdateRelease cachedReleaseFor(Context context) {
        Context app = context.getApplicationContext();
        clearObsolete(app);
        String available = UpdateNoticeStore.availableVersion(app);
        if (available.isEmpty()) {
            return null;
        }
        UpdateRelease release;
        synchronized (LOCK) {
            release = cachedRelease;
        }
        if (release == null) {
            return null;
        }
        try {
            if (UpdateVersion.compare(release.version, available) == 0) {
                return release;
            }
        } catch (RuntimeException ignored) {
            // Versao salva incompativel: nao reaproveita o release em memoria.
        }
        synchronized (LOCK) {
            if (cachedRelease == release) {
                cachedRelease = null;
            }
        }
        return null;
    }

    public static void dismissBanner(Context context) {
        Context app = context.getApplicationContext();
        clearObsolete(app);
        String available = UpdateNoticeStore.availableVersion(app);
        if (available.isEmpty()) {
            return;
        }
        try {
            available = UpdateVersion.normalize(available);
        } catch (RuntimeException ignored) {
            // Mantem o valor salvo quando nao for possivel normalizar.
        }
        UpdateNoticeStore.setDismissedVersion(app, available);
    }

    static void recordUpdateAvailable(Context context, UpdateRelease release) {
        if (release == null || release.version == null) {
            return;
        }
        Context app = context.getApplicationContext();
        UpdateNoticeStore.setAvailableVersion(app, release.version);
        UpdateNoticeStore.setLastCheckMs(app, System.currentTimeMillis());
        synchronized (LOCK) {
            cachedRelease = release;
            lastAttemptMs = 0L;
        }
    }

    static void recordUpToDate(Context context) {
        Context app = context.getApplicationContext();
        UpdateNoticeStore.clearAvailableVersion(app);
        UpdateNoticeStore.setLastCheckMs(app, System.currentTimeMillis());
        UpdateNotifier.cancelAndReset(app);
        synchronized (LOCK) {
            cachedRelease = null;
            lastAttemptMs = 0L;
        }
    }

    private static void clearObsolete(Context app) {
        String available = UpdateNoticeStore.availableVersion(app);
        if (available.isEmpty()) {
            return;
        }
        String installed = UpdateChecker.installedVersion(app);
        if (!UpdateNoticeRules.shouldClearPending(available, installed)) {
            return;
        }
        UpdateNoticeStore.clearAvailableVersion(app);
        UpdateNotifier.cancelAndReset(app);
        synchronized (LOCK) {
            cachedRelease = null;
        }
    }

    private static void finish(UpdateChecker.Task task, boolean clearCallbacks) {
        synchronized (LOCK) {
            if (inFlight == task) {
                inFlight = null;
            }
            if (clearCallbacks) {
                CALLBACKS.clear();
            }
        }
    }

    private static void addCallbackLocked(Runnable callback) {
        if (callback != null && !CALLBACKS.contains(callback)) {
            CALLBACKS.add(callback);
        }
    }

    private static void runCallbacks() {
        final List<Runnable> snapshot;
        synchronized (LOCK) {
            snapshot = new ArrayList<>(CALLBACKS);
            CALLBACKS.clear();
        }
        Runnable runner = () -> {
            for (Runnable callback : snapshot) {
                try {
                    callback.run();
                } catch (RuntimeException ignored) {
                    // Um listener de interface nao impede os demais.
                }
            }
        };
        if (Looper.myLooper() == Looper.getMainLooper()) {
            runner.run();
        } else {
            MAIN.post(runner);
        }
    }
}
