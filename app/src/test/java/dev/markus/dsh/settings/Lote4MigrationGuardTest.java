package dev.markus.dsh.settings;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.Test;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Guardas do Lote 4: popups extraídos, telas em AppCompat/Material 3,
 * mensagens de formulário compartilhadas e limpeza do tracker de VPN.
 */
public class Lote4MigrationGuardTest {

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
    public void pickerDialogsOwnThePopupsAndMainDelegates() throws IOException {
        String picker = read("java/dev/markus/dsh/main/MainPickerDialogs.java");
        assertTrue(picker.contains("class MainPickerDialogs"));
        assertTrue(picker.contains("void dismissAll()"));
        assertTrue(picker.contains("private BottomSheetDialog serverSelectorDialog;"));
        assertTrue(picker.contains("private BottomSheetDialog accessProfileDialog;"));
        assertTrue(picker.contains("void showAccessProfileSelector()"));
        assertTrue(picker.contains("void showServerSelector()"));
        String main = read("java/dev/markus/dsh/main/MainActivity.java");
        assertFalse(main.contains("void inflatePickerRow("));
        assertFalse(main.contains("private Dialog serverSelectorDialog;"));
        assertFalse(main.contains("private Dialog accessProfileDialog;"));
        String destroy = region(main, "protected void onDestroy()",
                "protected void onActivityResult(");
        assertTrue(destroy.contains("pickerDialogs.dismissAll()"));
    }

    @Test
    public void settingsScreensUseAppCompatMaterial3Theme() throws IOException {
        String[] files = {
                "java/dev/markus/dsh/credentials/CredentialsActivity.java",
                "java/dev/markus/dsh/credentials/AccessProfilesActivity.java",
                "java/dev/markus/dsh/credentials/AccessProfileEditorActivity.java",
                "java/dev/markus/dsh/diagnostics/DiagnosticsActivity.java"};
        for (String file : files) {
            String source = read(file);
            assertTrue(file + " sem AppCompatActivity",
                    source.contains("extends AppCompatActivity"));
            assertFalse(file + " ainda em Activity de plataforma",
                    source.contains("extends Activity"));
            assertTrue(file + " sem applySettings",
                    source.contains("ThemeUtil.applySettings(this)"));
            assertFalse(file + " ainda com AlertDialog de plataforma",
                    source.contains("import android.app.AlertDialog"));
        }
        String profiles = read(
                "java/dev/markus/dsh/credentials/AccessProfilesActivity.java");
        assertTrue("MaterialAlertDialogBuilder ausente",
                count(profiles, "new MaterialAlertDialogBuilder(this)") >= 3);
        String manifest = read("AndroidManifest.xml");
        int normal = count(manifest,
                "android:theme=\"@style/AppTheme.Settings\"");
        int swipe = count(manifest,
                "android:theme=\"@style/AppTheme.Settings.Swipe\"");
        assertTrue("tema Settings no manifesto: "
                        + normal + " normais e " + swipe + " translúcidos",
                normal + swipe >= 6);
        assertTrue("apenas Configurar e a página de seção podem ser translúcidas",
                swipe == 2);
    }

    @Test
    public void formMessagesLiveInOneSharedHelper() throws IOException {
        String helper = read(
                "java/dev/markus/dsh/credentials/CredentialFormMessages.java");
        assertTrue(helper.contains("public static int errorMessage("));
        assertTrue(helper.contains("public static String httpWarning("));
        assertTrue(helper.contains("public static String addressesError("));
        String[] files = {
                "java/dev/markus/dsh/credentials/CredentialsActivity.java",
                "java/dev/markus/dsh/credentials/AccessProfileEditorActivity.java",
                "java/dev/markus/dsh/settings/SetupActivity.java"};
        for (String file : files) {
            String source = read(file);
            assertTrue(file + " não usa o helper compartilhado",
                    source.contains("CredentialFormMessages."));
            assertFalse(file + " ainda define httpWarning próprio",
                    source.contains("private String httpWarning("));
            assertFalse(file + " ainda define errorMessage próprio",
                    source.contains("private int errorMessage("));
            assertFalse(file + " ainda define addressesError próprio",
                    source.contains("private String addressesError("));
        }
    }

    @Test
    public void vpnSnapshotDropsRedundantSynchronization() throws IOException {
        String tracker = read(
                "java/dev/markus/dsh/connection/VpnNetworkTracker.java");
        String snapshot = region(tracker, "public static Set<Network> snapshot()",
                "}\n}");
        assertFalse(snapshot.contains("synchronized (NETWORKS)"));
        assertTrue(snapshot.contains("new HashSet<>(NETWORKS)"));
    }
}
