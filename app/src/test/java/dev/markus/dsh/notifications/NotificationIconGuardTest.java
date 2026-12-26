package dev.markus.dsh.notifications;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.Test;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;


/**
 * Guarda do ícone pequeno das notificações.
 *
 * O ícone pequeno é uma silhueta tingida pelo sistema: o desenho da baleia
 * precisa ser um vetor branco com o corpo opaco e a barriga e o olho vazados
 * (`evenOdd`), porque o PNG colorido do launcher tem fundo opaco e esses
 * detalhes só se distinguem por cor. O sino continua no bloco de
 * Configurações Rápidas e no ícone da seção Avisos, que não são notificações.
 */
public class NotificationIconGuardTest {

    private static String read(String relative) throws IOException {
        Path path = Paths.get("src/main/" + relative);
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/" + relative);
        }
        if (!Files.exists(path)) {
            return "";
        }
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    private static int count(String source, String needle) {
        int total = 0;
        int from = 0;
        while (true) {
            int at = source.indexOf(needle, from);
            if (at < 0) {
                return total;
            }
            total++;
            from = at + needle.length();
        }
    }

    @Test
    public void notificationWhaleIsWhiteSilhouetteVector() throws IOException {
        Path path = Paths.get("src/main/res/drawable/ic_notification_whale.xml");
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/res/drawable/ic_notification_whale.xml");
        }
        assertTrue("vetor da baleia ausente em res/drawable", Files.exists(path));
        String whale = read("res/drawable/ic_notification_whale.xml");
        assertTrue(whale.contains("android:width=\"24dp\""));
        assertTrue(whale.contains("android:height=\"24dp\""));
        assertTrue(whale.contains("android:viewportWidth=\"24\""));
        assertTrue(whale.contains("android:viewportHeight=\"24\""));
        assertTrue(whale.contains("android:fillColor=\"#FFFFFFFF\""));
        assertTrue(whale.contains("android:fillType=\"evenOdd\""));
        Matcher paths = Pattern.compile("android:pathData=\"([^\"]+)\"").matcher(whale);
        assertTrue(paths.find());
        String data = paths.group(1);
        // Contorno mais os vazados da barriga e do olho: pelo menos três
        // subcaminhos iniciados por M.
        int subpaths = count(data, "M");
        assertTrue("subcaminhos na silhueta: " + subpaths, subpaths >= 3);
        // Nenhuma coordenada fora do viewport de 24.
        Matcher numbers = Pattern.compile("-?\\d+(?:\\.\\d+)?").matcher(data);
        while (numbers.find()) {
            double value = Double.parseDouble(numbers.group());
            assertTrue("coordenada fora do viewport: " + value,
                    value >= 0 && value <= 24);
        }
    }

    @Test
    public void allNotificationBuildersUseWhaleSmallIcon() throws IOException {
        String center = read("java/dev/markus/dsh/notifications/NotificationCenter.java");
        int whaleUses = count(center, ".setSmallIcon(R.drawable.ic_notification_whale)");
        assertTrue("usos da baleia em NotificationCenter: " + whaleUses, whaleUses == 7);
        assertFalse(center.contains(".setSmallIcon(R.drawable.ic_notification)"));
    }

    @Test
    public void bellStaysForTileAndSettingsSection() throws IOException {
        String manifest = read("AndroidManifest.xml");
        assertTrue(manifest.contains("android:icon=\"@drawable/ic_notification\""));
        String panel = read("java/dev/markus/dsh/settings/SettingsPanel.java");
        assertTrue(panel.contains("return R.drawable.ic_notification;"));
        String bell = read("res/drawable/ic_notification.xml");
        assertTrue(bell.contains("android:pathData="));
    }
}
