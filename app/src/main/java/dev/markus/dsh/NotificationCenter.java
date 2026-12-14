package dev.markus.dsh;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.PowerManager;
import android.os.SystemClock;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Central de avisos locais.
 *
 * A página do DSH chama a ponte JavaScript, que chega aqui. A decisão de
 * notificar fica concentrada neste arquivo para que o bridge e o serviço não
 * precisem repetir permissão, canal e deduplicação.
 */
final class NotificationCenter {

    private static final long DEDUPE_MS = 15_000L;
    private static final AtomicBoolean APP_VISIBLE = new AtomicBoolean(false);
    private static final Map<String, Long> LAST_SEEN = new HashMap<>();

    private NotificationCenter() {
    }

    static void setAppVisible(boolean visible) {
        APP_VISIBLE.set(visible);
    }

    static void ensureChannels(Context context) {
        NotificationManager manager = manager(context);
        if (manager == null) {
            return;
        }
        NotificationChannel attention = new NotificationChannel(
                NotificationRules.CHANNEL_ATTENTION,
                context.getString(R.string.notify_channel_attention),
                NotificationManager.IMPORTANCE_HIGH);
        attention.setDescription(context.getString(R.string.notify_channel_attention_desc));
        attention.enableVibration(true);

        NotificationChannel messages = new NotificationChannel(
                NotificationRules.CHANNEL_MESSAGES,
                context.getString(R.string.notify_channel_messages),
                NotificationManager.IMPORTANCE_DEFAULT);
        messages.setDescription(context.getString(R.string.notify_channel_messages_desc));

        NotificationChannel service = new NotificationChannel(
                NotificationRules.CHANNEL_SERVICE,
                context.getString(R.string.notify_channel_service),
                NotificationManager.IMPORTANCE_MIN);
        service.setDescription(context.getString(R.string.notify_channel_service_desc));
        service.setShowBadge(false);

        manager.createNotificationChannels(Arrays.asList(attention, messages, service));
    }

    static boolean canPost(Context context) {
        NotificationManager manager = manager(context);
        if (manager == null || !manager.areNotificationsEnabled()) {
            return false;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                    == PackageManager.PERMISSION_GRANTED;
        }
        return true;
    }

    static void notify(Context context, String kind, String id, String title, String body) {
        if (!NotificationRules.isKnownKind(kind) || !canPost(context)) {
            return;
        }
        if (APP_VISIBLE.get() && isScreenOn(context)) {
            return;
        }
        if (!NotificationRules.shouldNotify(kind,
                AppConfig.isNotifyAttention(context),
                AppConfig.isNotifyTurn(context))) {
            return;
        }

        String key = NotificationRules.dedupeKey(kind, id);
        long now = SystemClock.elapsedRealtime();
        synchronized (LAST_SEEN) {
            Long previous = LAST_SEEN.get(key);
            if (previous != null && now - previous < DEDUPE_MS) {
                return;
            }
            if (LAST_SEEN.size() > 32) {
                LAST_SEEN.clear();
            }
            LAST_SEEN.put(key, now);
        }

        String safeTitle = NotificationRules.compact(title, 80);
        if (safeTitle.isEmpty()) {
            safeTitle = context.getString(R.string.app_name);
        }
        String safeBody = NotificationRules.compact(body, 180);
        if (safeBody.isEmpty()) {
            safeBody = context.getString(R.string.notify_open_hint);
        }

        Notification notification = new Notification.Builder(
                context, NotificationRules.channelFor(kind))
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(safeTitle)
                .setContentText(safeBody)
                .setStyle(new Notification.BigTextStyle().bigText(safeBody))
                .setContentIntent(openAppIntent(context))
                .setAutoCancel(true)
                .setCategory(Notification.CATEGORY_MESSAGE)
                .setColor(context.getColor(R.color.accent))
                .build();

        NotificationManager manager = manager(context);
        if (manager != null) {
            manager.notify(NotificationRules.notificationId(kind), notification);
        }
    }

    static void dismiss(Context context, String kind) {
        if (!NotificationRules.isKnownKind(kind)) {
            return;
        }
        NotificationManager manager = manager(context);
        if (manager != null) {
            manager.cancel(NotificationRules.notificationId(kind));
        }
        synchronized (LAST_SEEN) {
            LAST_SEEN.keySet().removeIf(key -> key.startsWith(kind + ":"));
        }
    }

    static Notification buildServiceNotification(Context context) {
        PendingIntent settings = PendingIntent.getActivity(
                context,
                2,
                new Intent(context, SetupActivity.class)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Builder(context, NotificationRules.CHANNEL_SERVICE)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(context.getString(R.string.notify_service_title))
                .setContentText(context.getString(R.string.notify_service_text))
                .setContentIntent(openAppIntent(context))
                .setOngoing(true)
                .setShowWhen(false)
                .setCategory(Notification.CATEGORY_SERVICE)
                .setPriority(Notification.PRIORITY_MIN)
                .addAction(0, context.getString(R.string.notify_service_settings), settings)
                .build();
    }

    private static PendingIntent openAppIntent(Context context) {
        return PendingIntent.getActivity(
                context,
                1,
                new Intent(context, MainActivity.class)
                        .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static NotificationManager manager(Context context) {
        return (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
    }

    private static boolean isScreenOn(Context context) {
        PowerManager power = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
        return power != null && power.isInteractive();
    }
}
