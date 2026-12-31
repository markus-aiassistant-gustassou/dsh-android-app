package dev.markus.dsh.notifications;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.Test;

import static org.junit.Assert.assertTrue;

public class NotificationChannelGuardTest {

    private static String read(String relative) throws IOException {
        Path path = Paths.get("src/main/" + relative);
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/" + relative);
        }
        assertTrue("arquivo ausente: " + relative, Files.exists(path));
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    private static String region(String source, String start, String end) {
        int from = source.indexOf(start);
        assertTrue("trecho ausente: " + start, from >= 0);
        int to = source.indexOf(end, from + start.length());
        assertTrue("fim ausente: " + end, to > from);
        return source.substring(from, to);
    }

    @Test
    public void timeoutAlertHasItsOwnDefaultImportanceChannel() throws IOException {
        String center = read(
                "java/dev/markus/dsh/notifications/NotificationCenter.java");
        String create = region(center, "public static void ensureChannels(",
                "public static boolean canPost(");
        int alertsStart = create.indexOf(
                "NotificationChannel serviceAlerts = new NotificationChannel(");
        assertTrue("canal de alertas ausente", alertsStart >= 0);
        String alerts = create.substring(alertsStart,
                create.indexOf(";", alertsStart));
        assertTrue(alerts.contains("NotificationRules.CHANNEL_SERVICE_ALERTS"));
        assertTrue(alerts.contains("R.string.notify_channel_service_alerts"));
        assertTrue("o canal de alertas precisa ser visível",
                alerts.contains("NotificationManager.IMPORTANCE_DEFAULT"));

        int serviceStart = create.indexOf(
                "NotificationChannel service = new NotificationChannel(");
        assertTrue("canal fixo do serviço ausente", serviceStart >= 0);
        String serviceChannel = create.substring(serviceStart,
                create.indexOf(";", serviceStart));
        assertTrue(serviceChannel.contains("NotificationRules.CHANNEL_SERVICE,"));
        assertTrue("o canal fixo do serviço continua discreto",
                serviceChannel.contains("NotificationManager.IMPORTANCE_MIN"));
        assertTrue(create.contains(
                "attention, messages, service, serviceAlerts, update, downloads"));

        String timeout = region(center, "public static void notifyServiceTimeout(",
                "public static boolean notifyUpdateAvailable(");
        assertTrue(timeout.contains("NotificationRules.CHANNEL_SERVICE_ALERTS"));
        assertTrue(timeout.contains("ensureChannels(context)"));

        String service = region(center, "static Notification buildServiceNotification(",
                "public static void notifyServiceTimeout(");
        assertTrue("a notificação fixa não pode usar o canal de alertas",
                service.contains("context, NotificationRules.CHANNEL_SERVICE)"));
    }
}
