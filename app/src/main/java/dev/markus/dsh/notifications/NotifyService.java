package dev.markus.dsh.notifications;

import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.net.wifi.WifiManager;
import android.os.IBinder;
import android.os.Handler;
import android.os.Looper;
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
    private static final ForegroundStartGate START_GATE = new ForegroundStartGate();
    private static volatile NotifyService current;

    private PowerManager.WakeLock wakeLock;
    private WifiManager.WifiLock wifiLock;
    private final Handler lockHandler = new Handler(Looper.getMainLooper());
    private final Runnable renewLocksRunnable = () -> updateLocks();
    private volatile boolean destroyed;
    private BackgroundNotifyHost backgroundHost;

    public static boolean isRunning() {
        return RUNNING.get();
    }

    static boolean start(Context context) {
        if (START_GATE.isPending()) {
            // Já há um startForegroundService aguardando entrega: repetir o
            // pedido só multiplicaria as entregas que o sistema espera.
            return true;
        }
        if (RUNNING.get()) {
            reconcileLocks();
            return true;
        }
        if (!START_GATE.beginStart()) {
            return START_GATE.isForegroundStarted();
        }
        try {
            context.startForegroundService(new Intent(context, NotifyService.class));
            return true;
        } catch (Exception error) {
            START_GATE.onStartFailed();
            // No Android 12+ o sistema pode recusar o start em segundo plano
            // (ForegroundServiceStartNotAllowedException); o host decide se
            // pausa o WebView conforme NotificationRules.
            Log.w(TAG, "aviso: serviço não iniciou: " + error.getMessage());
            return false;
        }
    }

    /**
     * Sobre um serviço já rodando, a reconciliação não manda intento novo:
     * ela posta a revisão dos locks na thread do serviço. Mandar um intento
     * a cada sync reabriria a janela de prazo do foreground por nada.
     */
    private static void reconcileLocks() {
        NotifyService service = current;
        if (service != null && !service.destroyed) {
            service.lockHandler.post(() -> service.updateLocks());
        }
    }

    public static void stop(Context context) {
        if (!START_GATE.shouldStopService()) {
            // Start ainda pendente de entrega: parar agora disputaria com o
            // startForeground que o sistema espera. A reverificação dentro
            // do onStartCommand para o serviço quando ele não deve ficar.
            return;
        }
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

    /**
     * Abre o host sem interface quando a MainActivity e destruida pelo
     * sistema. Exige o servico ja rodando para o processo continuar
     * priorizado; qualquer duvida devolve false e o chamador segue o
     * encerramento normal.
     */
    public static boolean startBackgroundHost(Context context, String pageUrl) {
        NotifyService service = current;
        if (service == null || service.destroyed || !RUNNING.get()
                || context == null || pageUrl == null || pageUrl.isEmpty()) {
            return false;
        }
        if (!NotificationCenter.shouldKeepService(context)) {
            return false;
        }
        return service.startBackgroundHostInternal(pageUrl);
    }

    public static void stopBackgroundHost() {
        NotifyService service = current;
        if (service != null) {
            service.stopBackgroundHostInternal();
        }
    }

    private boolean startBackgroundHostInternal(String pageUrl) {
        if (destroyed || !RUNNING.get()) {
            return false;
        }
        BackgroundNotifyHost host = backgroundHost;
        if (host != null && host.isActive()) {
            if (pageUrl.equals(host.pageUrl())) {
                return true;
            }
            host.stop();
            backgroundHost = null;
        }
        BackgroundNotifyHost created = new BackgroundNotifyHost(this);
        if (!created.start(pageUrl)) {
            created.stop();
            return false;
        }
        backgroundHost = created;
        return true;
    }

    private void stopBackgroundHostInternal() {
        BackgroundNotifyHost host = backgroundHost;
        backgroundHost = null;
        if (host != null) {
            host.stop();
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        current = this;
        destroyed = false;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        try {
            NotificationCenter.ensureChannels(this);
        } catch (RuntimeException error) {
            Log.w(TAG, "aviso: canais não criados: " + error.getMessage());
        }
        try {
            startForeground(NotificationRules.ID_SERVICE,
                    NotificationCenter.buildServiceNotification(this),
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);
        } catch (RuntimeException error) {
            START_GATE.onStartFailed();
            RUNNING.set(false);
            Log.w(TAG, "serviço em primeiro plano não iniciou: " + error.getMessage());
            releaseLocks();
            MainActivityRef.notifyServiceStopped();
            stopSelf();
            return START_NOT_STICKY;
        }
        START_GATE.onForegroundStarted();
        RUNNING.set(true);
        DshTileService.refresh(this);
        if (!NotificationCenter.shouldKeepService(this)) {
            stopBackgroundHostInternal();
            notifyServiceStoppedOnce();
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
        stopBackgroundHostInternal();
        NotificationCenter.notifyServiceTimeout(this);
        RUNNING.set(false);
        MainActivityRef.notifyServiceStopped();
        releaseLocks();
        DshTileService.refresh(this);
        stopSelf();
    }

    @Override
    public void onTaskRemoved(Intent rootIntent) {
        stopBackgroundHostInternal();
        stopSelf();
        super.onTaskRemoved(rootIntent);
    }

    @Override
    public void onDestroy() {
        destroyed = true;
        stopBackgroundHostInternal();
        if (current == this) {
            current = null;
        }
        lockHandler.removeCallbacksAndMessages(null);
        START_GATE.onStopped();
        notifyServiceStoppedOnce();
        releaseLocks();
        DshTileService.refresh(this);
        stopForeground(STOP_FOREGROUND_REMOVE);
        super.onDestroy();
    }

    // Avisa a MainActivity só na transição de rodando para parado, para um
    // mesmo fim de serviço não gerar aviso duplicado entre os caminhos.
    private void notifyServiceStoppedOnce() {
        if (RUNNING.getAndSet(false)) {
            MainActivityRef.notifyServiceStopped();
        }
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private void updateLocks() {
        if (destroyed) {
            return;
        }
        boolean wanted = NotificationRules.shouldHoldScreenOffLocks(
                AppModules.isEnabled(this, ModuleId.NOTIFICATIONS),
                AppModules.isEnabled(this, ModuleId.NOTIFY_BACKGROUND),
                AppModules.isEnabled(this, ModuleId.NOTIFY_SCREEN_OFF),
                NotificationCenter.isSessionActive());
        if (!wanted) {
            lockHandler.removeCallbacks(renewLocksRunnable);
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
            if (wakeLock.isHeld()) {
                wakeLock.release();
            }
            wakeLock.acquire(WAKE_LOCK_TIMEOUT_MS);
        }
        acquireWifiLock();
        lockHandler.removeCallbacks(renewLocksRunnable);
        long renewDelayMs = NotificationRules.lockRenewDelayMs(WAKE_LOCK_TIMEOUT_MS);
        if (renewDelayMs > 0L) {
            lockHandler.postDelayed(renewLocksRunnable, renewDelayMs);
        }
    }

    private void acquireWifiLock() {
        if (wifiLock != null) {
            try {
                if (wifiLock.isHeld()) {
                    wifiLock.release();
                }
                wifiLock.acquire();
            } catch (RuntimeException error) {
                try {
                    if (wifiLock.isHeld()) {
                        wifiLock.release();
                    }
                } catch (RuntimeException ignored) {
                    // O lock pode já ter sido liberado pelo sistema.
                }
                wifiLock = null;
                Log.w(TAG, "aviso: wifi lock indisponível: " + error.getMessage());
            }
            return;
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
        lockHandler.removeCallbacks(renewLocksRunnable);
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
