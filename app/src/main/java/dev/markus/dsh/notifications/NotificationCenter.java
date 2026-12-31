package dev.markus.dsh.notifications;

import dev.markus.dsh.R;

import android.Manifest;
import android.app.KeyguardManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.RemoteInput;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.drawable.Icon;
import android.net.Uri;
import android.os.PowerManager;
import android.os.SystemClock;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import dev.markus.dsh.config.AppModules;
import dev.markus.dsh.config.ModuleId;
import dev.markus.dsh.integrations.DshTileService;
import dev.markus.dsh.main.MainActivity;
import dev.markus.dsh.settings.SetupActivity;




/**
 * Central de avisos locais.
 *
 * A página do DSH chama a ponte JavaScript, que chega aqui. A decisão de
 * notificar fica concentrada neste arquivo para que o bridge e o serviço não
 * precisem repetir permissão, canal e deduplicação.
 */
public final class NotificationCenter {

    private static final long DEDUPE_MS = 15_000L;
    private static final AtomicBoolean APP_VISIBLE = new AtomicBoolean(false);
    private static final AtomicBoolean SESSION_ACTIVE = new AtomicBoolean(false);
    private static final Map<String, Long> LAST_SEEN = new HashMap<>();

    private NotificationCenter() {
    }

    public static void setAppVisible(boolean visible) {
        APP_VISIBLE.set(visible);
    }

    public static void setSessionActive(boolean active) {
        setSessionActive(null, active);
    }

    public static void setSessionActive(Context context, boolean active) {
        SESSION_ACTIVE.set(active);
        DshTileService.refresh(context);
    }

    public static boolean isSessionActive() {
        return SESSION_ACTIVE.get();
    }

    public static void ensureChannels(Context context) {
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

        NotificationChannel serviceAlerts = new NotificationChannel(
                NotificationRules.CHANNEL_SERVICE_ALERTS,
                context.getString(R.string.notify_channel_service_alerts),
                NotificationManager.IMPORTANCE_DEFAULT);
        serviceAlerts.setDescription(context.getString(
                R.string.notify_channel_service_alerts_desc));
        serviceAlerts.setShowBadge(false);

        NotificationChannel update = new NotificationChannel(
                NotificationRules.CHANNEL_UPDATE,
                context.getString(R.string.update_notification_channel),
                NotificationManager.IMPORTANCE_DEFAULT);
        update.setDescription(context.getString(
                R.string.update_notification_channel_desc));

        NotificationChannel downloads = new NotificationChannel(
                NotificationRules.CHANNEL_DOWNLOAD,
                context.getString(R.string.notify_channel_downloads),
                NotificationManager.IMPORTANCE_DEFAULT);
        downloads.setDescription(context.getString(
                R.string.notify_channel_downloads_desc));

        manager.createNotificationChannels(Arrays.asList(
                attention, messages, service, serviceAlerts, update, downloads));
    }

    public static boolean canPost(Context context) {
        NotificationManager manager = manager(context);
        if (manager == null || !manager.areNotificationsEnabled()) {
            return false;
        }
        return context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED;
    }

    static boolean shouldKeepService(Context context) {
        return NotificationRules.shouldKeepService(
                AppModules.isEnabled(context, ModuleId.NOTIFICATIONS),
                AppModules.isEnabled(context, ModuleId.NOTIFY_BACKGROUND),
                canPost(context),
                AppModules.isEnabled(context, ModuleId.NOTIFY_BACKGROUND_SMART),
                SESSION_ACTIVE.get(),
                APP_VISIBLE.get());
    }

    static boolean shouldAttachQuickActions(Context context) {
        KeyguardManager keyguard = (KeyguardManager) context.getSystemService(
                Context.KEYGUARD_SERVICE);
        boolean appLockActive = AppModules.isEnabled(context, ModuleId.APP_LOCK)
                && keyguard != null && keyguard.isDeviceSecure();
        return NotificationRules.shouldAttachQuickActions(
                AppModules.isEnabled(context, ModuleId.NOTIFY_ACTIONS),
                appLockActive,
                AppModules.isEnabled(context, ModuleId.LOCK_HIDE_NOTIFICATION_ACTIONS));
    }

    public static void notify(Context context, String kind, String id, String title,
                              String body, String chat) {
        notifyInternal(context, kind, id, title, body, chat, true);
    }

    /**
     * Aviso publicado pelo host sem Activity. Não anexa ações rápidas, porque
     * elas dependem da tela viva para chegar à página.
     */
    public static void notifyFromBackground(Context context, String kind, String id,
                                            String title, String body, String chat) {
        notifyInternal(context, kind, id, title, body, chat, false);
    }

    private static void notifyInternal(Context context, String kind, String id,
                                       String title, String body, String chat,
                                       boolean allowQuickActions) {
        if (!NotificationRules.isKnownKind(kind) || !canPost(context)) {
            return;
        }
        if (!AppModules.isEnabled(context, ModuleId.NOTIFICATIONS)) {
            return;
        }
        if (NotificationRules.shouldSuppressWhileVisible(
                APP_VISIBLE.get(), isScreenOn(context), isDeviceLocked(context))) {
            return;
        }
        if (!NotificationRules.shouldNotify(kind,
                AppModules.isEnabled(context, ModuleId.NOTIFY_APPROVAL),
                AppModules.isEnabled(context, ModuleId.NOTIFY_QUESTION),
                AppModules.isEnabled(context, ModuleId.NOTIFY_PLAN),
                AppModules.isEnabled(context, ModuleId.NOTIFY_TURN))) {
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
                NotificationRules.pruneSeen(LAST_SEEN, now, DEDUPE_MS);
            }
            LAST_SEEN.put(key, now);
        }

        String safeTitle = NotificationRules.compact(title, 80);
        if (safeTitle.isEmpty()) {
            safeTitle = titleFor(context, kind);
            String chatTitle = NotificationRules.titleWithChat(kind, chat, "");
            if (!chatTitle.isEmpty()) {
                // O nome já vem cortado em 80; o título formatado pode passar
                // disso por causa do verbo, e o Android trunca na exibição.
                safeTitle = context.getString(R.string.notify_title_turn_chat, chatTitle);
            }
        }
        String safeBody = NotificationRules.compact(body, 180);
        if (safeBody.isEmpty()) {
            safeBody = fallbackFor(context, kind);
        }

        Notification.Builder builder = new Notification.Builder(
                context, NotificationRules.channelFor(kind))
                .setSmallIcon(R.drawable.ic_notification_whale)
                .setContentTitle(safeTitle)
                .setContentText(safeBody)
                .setStyle(new Notification.BigTextStyle().bigText(safeBody))
                .setContentIntent(openAppIntent(context))
                .setAutoCancel(true)
                .setCategory(Notification.CATEGORY_MESSAGE)
                .setColor(context.getColor(R.color.accent))
                .setLocalOnly(true);

        boolean attachQuickActions = allowQuickActions
                && shouldAttachQuickActions(context);

        if (NotificationRules.hasApprovalActions(kind)
                && attachQuickActions
                && id != null && !id.isEmpty()) {
            builder.addAction(new Notification.Action.Builder(
                    Icon.createWithResource(context, R.drawable.ic_check_circle),
                    context.getString(R.string.notify_action_allow),
                    approvalActionIntent(context, kind, id,
                            NotificationRules.DECISION_ALLOW, 10)).build());
            builder.addAction(new Notification.Action.Builder(
                    Icon.createWithResource(context, R.drawable.ic_close),
                    context.getString(R.string.notify_action_reject),
                    approvalActionIntent(context, kind, id,
                            NotificationRules.DECISION_REJECT, 11)).build());
        }
        if (NotificationRules.hasReplyAction(kind)
                && attachQuickActions
                && id != null && !id.isEmpty()) {
            RemoteInput remoteInput = new RemoteInput.Builder(
                    NotificationRules.REMOTE_INPUT_KEY)
                    .setLabel(context.getString(R.string.notify_reply_hint))
                    .build();
            Notification.Action reply = new Notification.Action.Builder(
                    Icon.createWithResource(context, R.drawable.ic_notification_whale),
                    context.getString(R.string.notify_action_reply),
                    replyActionIntent(context, kind, id))
                    .addRemoteInput(remoteInput)
                    .build();
            builder.addAction(reply);
        }

        if (AppModules.isEnabled(context, ModuleId.NOTIFY_PRIVATE)) {
            Notification publicVersion = new Notification.Builder(
                    context, NotificationRules.channelFor(kind))
                    .setSmallIcon(R.drawable.ic_notification_whale)
                    .setContentTitle(context.getString(R.string.app_name))
                    .setContentText(context.getString(R.string.notify_private_body))
                    .setContentIntent(openAppIntent(context))
                    .setAutoCancel(true)
                    .setColor(context.getColor(R.color.accent))
                    .build();
            builder.setVisibility(Notification.VISIBILITY_PRIVATE);
            builder.setPublicVersion(publicVersion);
        }

        NotificationManager manager = manager(context);
        if (manager != null) {
            manager.notify(NotificationRules.notificationId(kind), builder.build());
            if (NotificationRules.KIND_APPROVAL.equals(kind)) {
                manager.cancel(NotificationRules.ID_ACTION_FAILED);
            }
        }
    }

    public static void actionFailed(Context context) {
        if (!canPost(context) || !AppModules.isEnabled(context, ModuleId.NOTIFICATIONS)) {
            return;
        }
        String title = context.getString(R.string.notify_action_failed_title);
        String body = context.getString(R.string.notify_action_failed_body);
        Notification notification = new Notification.Builder(
                context, NotificationRules.CHANNEL_ATTENTION)
                .setSmallIcon(R.drawable.ic_notification_whale)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(new Notification.BigTextStyle().bigText(body))
                .setContentIntent(openAppIntent(context))
                .setAutoCancel(true)
                .setCategory(Notification.CATEGORY_ERROR)
                .setColor(context.getColor(R.color.accent))
                .setLocalOnly(true)
                .build();
        NotificationManager manager = manager(context);
        if (manager != null) {
            manager.notify(NotificationRules.ID_ACTION_FAILED, notification);
        }
    }

    private static String titleFor(Context context, String kind) {
        if (NotificationRules.KIND_APPROVAL.equals(kind)) {
            return context.getString(R.string.notify_title_approval);
        }
        if (NotificationRules.KIND_QUESTION.equals(kind)) {
            return context.getString(R.string.notify_title_question);
        }
        if (NotificationRules.KIND_PLAN.equals(kind)) {
            return context.getString(R.string.notify_title_plan);
        }
        return context.getString(R.string.notify_title_turn);
    }

    private static String fallbackFor(Context context, String kind) {
        if (NotificationRules.KIND_APPROVAL.equals(kind)) {
            return context.getString(R.string.notify_fallback_approval);
        }
        if (NotificationRules.KIND_QUESTION.equals(kind)) {
            return context.getString(R.string.notify_fallback_question);
        }
        if (NotificationRules.KIND_PLAN.equals(kind)) {
            return context.getString(R.string.notify_fallback_plan);
        }
        return context.getString(R.string.notify_fallback_turn);
    }

    public static void dismiss(Context context, String kind) {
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

    public static void cancelAll(Context context) {
        NotificationManager manager = manager(context);
        if (manager != null) {
            manager.cancel(NotificationRules.ID_APPROVAL);
            manager.cancel(NotificationRules.ID_QUESTION);
            manager.cancel(NotificationRules.ID_PLAN);
            manager.cancel(NotificationRules.ID_TURN);
            manager.cancel(NotificationRules.ID_ACTION_FAILED);
            manager.cancel(NotificationRules.ID_SERVICE);
            manager.cancel(NotificationRules.ID_SERVICE_TIMEOUT);
        }
        synchronized (LAST_SEEN) {
            LAST_SEEN.clear();
        }
    }

    /**
     * Remove só os avisos do DSH para que privacidade e ações rápidas voltem a
     * valer em notificações já visíveis, sem tocar na notificação do serviço em
     * primeiro plano nem no aviso independente de atualização.
     */
    public static void refreshVisibleAlerts(Context context) {
        NotificationManager manager = manager(context);
        if (manager == null) {
            return;
        }
        manager.cancel(NotificationRules.ID_APPROVAL);
        manager.cancel(NotificationRules.ID_QUESTION);
        manager.cancel(NotificationRules.ID_PLAN);
        manager.cancel(NotificationRules.ID_TURN);
        manager.cancel(NotificationRules.ID_ACTION_FAILED);
        synchronized (LAST_SEEN) {
            LAST_SEEN.clear();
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
                .setSmallIcon(R.drawable.ic_notification_whale)
                .setContentTitle(context.getString(R.string.notify_service_title))
                .setContentText(context.getString(R.string.notify_service_text))
                .setContentIntent(openAppIntent(context))
                .setOngoing(true)
                .setShowWhen(false)
                .setCategory(Notification.CATEGORY_SERVICE)
                .addAction(new Notification.Action.Builder(
                        Icon.createWithResource(context, R.drawable.ic_gear),
                        context.getString(R.string.notify_service_settings),
                        settings).build())
                .build();
    }

    public static void notifyServiceTimeout(Context context) {
        if (!canPost(context)
                || !AppModules.isEnabled(context, ModuleId.NOTIFICATIONS)) {
            return;
        }
        ensureChannels(context);
        String body = context.getString(R.string.notify_service_timeout_body);
        Notification notification = new Notification.Builder(
                context, NotificationRules.CHANNEL_SERVICE_ALERTS)
                .setSmallIcon(R.drawable.ic_notification_whale)
                .setContentTitle(context.getString(
                        R.string.notify_service_timeout_title))
                .setContentText(body)
                .setStyle(new Notification.BigTextStyle().bigText(body))
                .setContentIntent(openAppIntent(context))
                .setAutoCancel(true)
                .setCategory(Notification.CATEGORY_STATUS)
                .setColor(context.getColor(R.color.accent))
                .setLocalOnly(true)
                .build();
        NotificationManager manager = manager(context);
        if (manager != null) {
            manager.notify(NotificationRules.ID_SERVICE_TIMEOUT, notification);
        }
    }

    public static boolean notifyUpdateAvailable(Context context, String version) {
        if (!canPost(context)) {
            return false;
        }
        ensureChannels(context);
        String safeVersion = NotificationRules.compact(version, 40);
        String body = context.getString(R.string.update_notification_body, safeVersion);
        PendingIntent settings = PendingIntent.getActivity(
                context,
                3,
                new Intent(context, SetupActivity.class)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification notification = new Notification.Builder(context,
                NotificationRules.CHANNEL_UPDATE)
                .setSmallIcon(R.drawable.ic_notification_whale)
                .setContentTitle(context.getString(R.string.update_notification_title))
                .setContentText(body)
                .setStyle(new Notification.BigTextStyle().bigText(body))
                .setContentIntent(settings)
                .setAutoCancel(true)
                .setCategory(Notification.CATEGORY_STATUS)
                .setColor(context.getColor(R.color.accent))
                .setLocalOnly(true)
                .build();
        NotificationManager manager = manager(context);
        if (manager == null) {
            return false;
        }
        manager.notify(NotificationRules.ID_UPDATE, notification);
        return true;
    }

    public static boolean notifyDownloadSaved(Context context, Uri uri,
                                              String name, String mime) {
        if (!canPost(context) || uri == null) {
            return false;
        }
        ensureChannels(context);
        NotificationManager channelManager = manager(context);
        if (channelManager == null) {
            return false;
        }
        NotificationChannel downloadChannel =
                channelManager.getNotificationChannel(NotificationRules.CHANNEL_DOWNLOAD);
        if (downloadChannel != null
                && downloadChannel.getImportance() == NotificationManager.IMPORTANCE_NONE) {
            return false;
        }
        Intent view = new Intent(Intent.ACTION_VIEW);
        view.setDataAndType(uri, mime == null || mime.isEmpty()
                ? "application/octet-stream" : mime);
        view.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                | Intent.FLAG_GRANT_READ_URI_PERMISSION);
        int downloadId = NotificationRules.nextDownloadId();
        PendingIntent open = PendingIntent.getActivity(
                context,
                downloadId,
                view,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        String body = context.getString(R.string.download_saved,
                NotificationRules.compact(name, 80));
        Notification notification = new Notification.Builder(context,
                NotificationRules.CHANNEL_DOWNLOAD)
                .setSmallIcon(R.drawable.ic_notification_whale)
                .setContentTitle(context.getString(R.string.download_saved_title))
                .setContentText(body)
                .setStyle(new Notification.BigTextStyle().bigText(body))
                .setContentIntent(open)
                .setAutoCancel(true)
                .setCategory(Notification.CATEGORY_STATUS)
                .setColor(context.getColor(R.color.accent))
                .setLocalOnly(true)
                .build();
        NotificationManager manager = manager(context);
        if (manager == null) {
            return false;
        }
        manager.notify(downloadId, notification);
        return true;
    }

    public static void cancelUpdateAvailable(Context context) {
        NotificationManager manager = manager(context);
        if (manager != null) {
            manager.cancel(NotificationRules.ID_UPDATE);
        }
    }

    private static PendingIntent openAppIntent(Context context) {
        return PendingIntent.getActivity(
                context,
                1,
                new Intent(context, MainActivity.class)
                        .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static PendingIntent approvalActionIntent(Context context, String kind,
                                                      String id, String decision,
                                                      int requestCode) {
        Intent intent = new Intent(context, NotificationActionReceiver.class);
        intent.setAction(NotificationActionReceiver.ACTION_APPROVAL);
        intent.putExtra(NotificationActionReceiver.EXTRA_KIND, kind);
        intent.putExtra(NotificationActionReceiver.EXTRA_ID, id);
        intent.putExtra(NotificationActionReceiver.EXTRA_DECISION, decision);
        return PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static PendingIntent replyActionIntent(Context context, String kind, String id) {
        Intent intent = new Intent(context, NotificationActionReceiver.class);
        intent.setAction(NotificationActionReceiver.ACTION_REPLY);
        intent.putExtra(NotificationActionReceiver.EXTRA_KIND, kind);
        intent.putExtra(NotificationActionReceiver.EXTRA_ID, id);
        return PendingIntent.getBroadcast(
                context,
                20 + NotificationRules.notificationId(kind),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_MUTABLE);
    }

    private static NotificationManager manager(Context context) {
        return (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
    }

    private static boolean isDeviceLocked(Context context) {
        KeyguardManager keyguard = (KeyguardManager) context.getSystemService(
                Context.KEYGUARD_SERVICE);
        return keyguard != null && keyguard.isKeyguardLocked();
    }

    private static boolean isScreenOn(Context context) {
        PowerManager power = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
        return power != null && power.isInteractive();
    }
}
