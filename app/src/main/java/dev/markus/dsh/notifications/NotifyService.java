package dev.markus.dsh.notifications;

import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.net.wifi.WifiManager;
import android.os.IBinder;
import android.os.PowerManager;
import android.util.Log;
import java.util.concurrent.atomic.AtomicBoolean;
import dev.markus.dsh.config.AppModules;
import dev.markus.dsh.config.ModuleId;
import dev.markus.dsh.integrations.DshTileService;
import dev.markus.dsh.main.MainActivityRef;



/**
 * Mantém o processo vivo enquanto o app está em segundo plano para que o
 * WebView continue recebendo os eventos do DSH.
 *
 * O serviço não faz rede própria: quem recebe as mensagens é a página do DSH.
 * Ele só impede que o Android suspenda o processo cedo demais.
 */
public class NotifyService extends Service {

    private static final String TAG = "DSH";
    private static final String LOCK_TAG = "DSH:avisos";
    private static final long WAKE_LOCK_TIMEOUT_MS = 60L * 60L * 1000L;
    private static final AtomicBoolean RUNNING = new AtomicBoolean(false);

    private PowerManager.WakeLock wakeLock;
    private WifiManager.WifiLock wifiLock;

    public static boolean isRunning() {
        return RUNNING.get();
    }

    static boolean start(Context context) {
        if (RUNNING.get()) {
            return true;
        }
        try {
            context.startForegroundService(new Intent(context, NotifyService.class));
            DshTileService.refresh(context);
            return true;
        } catch (Exception error) {
            // No Android 12+ o sistema pode recusar o start em segundo plano
            // (ForegroundServiceStartNotAllowedException); o host decide se
            // pausa o WebView conforme NotificationRules.
            Log.w(TAG, "aviso: serviço não iniciou: " + error.getMessage());
            return false;
        }
    }

    public static void stop(Context context) {
        try {
            context.stopService(new Intent(context, NotifyService.class));
            DshTileService.refresh(context);
        } catch (Exception ignored) {
            // O serviço já pode estar parado.
        }
    }

    public static void refresh(Context context) {
        if (NotificationCenter.shouldKeepService(context)) {
            start(context);
        } else {
            stop(context);
        }
    }

    public static boolean sync(Context context) {
        boolean active = NotificationCenter.shouldKeepService(context);
        if (active) {
            return start(context);
        }
        stop(context);
        if (!AppModules.isEnabled(context, ModuleId.NOTIFICATIONS)) {
            NotificationCenter.cancelAll(context);
        }
        return false;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        RUNNING.set(true);
        NotificationCenter.ensureChannels(this);
        DshTileService.refresh(this);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        try {
            startForeground(NotificationRules.ID_SERVICE,
                    NotificationCenter.buildServiceNotification(this),
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);
        } catch (RuntimeException error) {
            Log.w(TAG, "serviço em primeiro plano não iniciou: " + error.getMessage());
            releaseLocks();
            stopSelf();
            return START_NOT_STICKY;
        }
        if (!NotificationCenter.shouldKeepService(this)) {
            releaseLocks();
            stopForeground(STOP_FOREGROUND_REMOVE);
            stopSelf();
            return START_NOT_STICKY;
        }
        updateLocks();
        return START_NOT_STICKY;
    }

    @Override
    public void onTimeout(int startId, int fgsType) {
        NotificationCenter.notifyServiceTimeout(this);
        MainActivityRef.notifyServiceStopped();
        releaseLocks();
        DshTileService.refresh(this);
        stopSelf();
    }

    @Override
    public void onTaskRemoved(Intent rootIntent) {
        stopSelf();
        super.onTaskRemoved(rootIntent);
    }

    @Override
    public void onDestroy() {
        RUNNING.set(false);
        releaseLocks();
        DshTileService.refresh(this);
        stopForeground(STOP_FOREGROUND_REMOVE);
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private void updateLocks() {
        boolean wanted = NotificationRules.shouldHoldScreenOffLocks(
                AppModules.isEnabled(this, ModuleId.NOTIFICATIONS),
                AppModules.isEnabled(this, ModuleId.NOTIFY_BACKGROUND),
                AppModules.isEnabled(this, ModuleId.NOTIFY_SCREEN_OFF),
                NotificationCenter.isSessionActive());
        if (!wanted) {
            releaseLocks();
            return;
        }
        if (wakeLock == null) {
            PowerManager power = (PowerManager) getSystemService(Context.POWER_SERVICE);
            if (power != null) {
                wakeLock = power.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, LOCK_TAG);
                wakeLock.setReferenceCounted(false);
            }
        }
        if (wakeLock != null) {
            wakeLock.acquire(WAKE_LOCK_TIMEOUT_MS);
        }
        if (wifiLock == null) {
            WifiManager.WifiLock candidate = null;
            try {
                WifiManager wifi = (WifiManager) getApplicationContext()
                        .getSystemService(Context.WIFI_SERVICE);
                if (wifi != null) {
                    candidate = wifi.createWifiLock(
                            WifiManager.WIFI_MODE_FULL_LOW_LATENCY, LOCK_TAG);
                    candidate.setReferenceCounted(false);
                    candidate.acquire();
                    wifiLock = candidate;
                }
            } catch (RuntimeException error) {
                if (candidate != null && candidate.isHeld()) {
                    try {
                        candidate.release();
                    } catch (RuntimeException ignored) {
                        // O lock pode já ter sido liberado pelo sistema.
                    }
                }
                wifiLock = null;
                Log.w(TAG, "aviso: wifi lock indisponível: " + error.getMessage());
            }
        }
    }

    private void releaseLocks() {
        if (wakeLock != null) {
            if (wakeLock.isHeld()) {
                wakeLock.release();
            }
            wakeLock = null;
        }
        if (wifiLock != null) {
            if (wifiLock.isHeld()) {
                wifiLock.release();
            }
            wifiLock = null;
        }
    }
}
