package dev.markus.dsh.main;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Higiene da preparação 1.0: código morto, imports, margens duplicadas,
 * backup, tráfego claro, logs e regras de build/signing.
 */
public class HygieneConfigGuardTest {

    private static String read(String relative) throws IOException {
        Path path = Paths.get("src/main/" + relative);
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/" + relative);
        }
        if (!Files.exists(path)) {
            path = Paths.get(relative);
        }
        assertTrue("arquivo ausente: " + relative, Files.exists(path));
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    private static String readFirst(String... candidates) throws IOException {
        for (String candidate : candidates) {
            Path path = Paths.get(candidate);
            if (Files.exists(path)) {
                return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
            }
        }
        throw new AssertionError("arquivo ausente: " + String.join(", ", candidates));
    }

    @Test
    public void mainActivityHasNoDeadServerSelectorOrUnusedImports() throws IOException {
        String main = read("java/dev/markus/dsh/main/MainActivity.java");
        assertFalse(main.contains("private void showServerSelector()"));
        assertTrue(main.contains("selectManualServer(String url)"));
        StringBuilder body = new StringBuilder();
        for (String line : main.split("\n")) {
            if (!line.startsWith("import ")) {
                body.append(line).append('\n');
            }
        }
        Matcher imports = Pattern.compile(
                "^import\\s+(?:static\\s+)?([\\w.]+);", Pattern.MULTILINE).matcher(main);
        List<String> unused = new ArrayList<>();
        while (imports.find()) {
            String fq = imports.group(1);
            String simple = fq.substring(fq.lastIndexOf('.') + 1);
            if (!Pattern.compile("\\b" + Pattern.quote(simple) + "\\b")
                    .matcher(body.toString()).find()) {
                unused.add(fq);
            }
        }
        assertTrue("imports não usados: " + unused, unused.isEmpty());
    }

    @Test
    public void mainLayoutHasNoDuplicateBottomMargins() throws IOException {
        String layout = read("res/layout/activity_main.xml");
        Matcher margins = Pattern.compile(
                "android:layout_marginBottom=\"(\\d+)dp\"").matcher(layout);
        Set<String> values = new HashSet<>();
        while (margins.find()) {
            assertTrue("margem repetida: " + margins.group(1),
                    values.add(margins.group(1)));
        }
    }

    @Test
    public void backupRulesExcludeCredentialAndAccessPrefs() throws IOException {
        for (String file : new String[]{
                "res/xml/backup_rules.xml", "res/xml/data_extraction_rules.xml"}) {
            String xml = read(file);
            assertTrue(file + " sem dsh_credentials.xml",
                    xml.contains("path=\"dsh_credentials.xml\""));
            assertTrue(file + " sem dsh_access.xml",
                    xml.contains("path=\"dsh_access.xml\""));
            assertTrue(file + " sem dsh_profiles.xml",
                    xml.contains("path=\"dsh_profiles.xml\""));
        }
        String manifest = read("AndroidManifest.xml");
        assertTrue(manifest.contains("android:allowBackup=\"false\""));
    }

    @Test
    public void cleartextIsExplicitInNetworkSecurityConfigAndLogsAreSafe() throws IOException {
        String manifest = read("AndroidManifest.xml");
        assertTrue(manifest.contains("android:networkSecurityConfig=\"@xml/network_security_config\""));
        assertFalse(manifest.contains("usesCleartextTraffic"));
        String config = read("res/xml/network_security_config.xml");
        assertTrue(config.contains("cleartextTrafficPermitted=\"true\""));
        assertTrue(config.contains("<certificates src=\"system\""));
        Path root = Paths.get("src/main/java");
        if (!Files.exists(root)) {
            root = Paths.get("app/src/main/java");
        }
        List<String> logs = new ArrayList<>();
        Files.walk(root).filter(p -> p.toString().endsWith(".java")).forEach(p -> {
            try {
                String text = new String(Files.readAllBytes(p), StandardCharsets.UTF_8);
                for (String line : text.split("\n")) {
                    if (line.contains("Log.")) {
                        logs.add(line.trim());
                    }
                }
            } catch (IOException ignored) {
                // Sem leitura no teste.
            }
        });
        for (String line : logs) {
            String lower = line.toLowerCase();
            assertFalse("log com senha: " + line,
                    lower.contains("password") || lower.contains("senha")
                            || lower.contains("authorization") || lower.contains("cookie"));
        }
        String chrome = read("java/dev/markus/dsh/web/DshChromeClient.java");
        assertTrue(chrome.contains("FLAG_DEBUGGABLE"));
        assertTrue(chrome.indexOf("FLAG_DEBUGGABLE") < chrome.indexOf("Log.d("));
    }

    @Test
    public void releaseSigningAndProguardConfigAreReady() throws IOException {
        String gradle = readFirst("app/build.gradle", "../app/build.gradle");
        assertTrue(gradle.contains("signingConfigs"));
        assertTrue(gradle.contains("keystore.properties"));
        assertTrue(gradle.contains("DSH_KEYSTORE_FILE"));
        assertTrue(gradle.contains("signingConfig signingConfigs.release"));
        assertTrue(gradle.contains("minifyEnabled true"));
        assertTrue(gradle.contains("shrinkResources true"));
        assertTrue(gradle.contains("versionCode 140"));
        assertTrue(gradle.contains("versionName '1.2.13'"));
        String gitignore = readFirst(".gitignore", "../.gitignore");
        assertTrue(gitignore.contains("keystore.properties"));
        String proguard = readFirst("app/proguard-rules.pro", "../app/proguard-rules.pro",
                "proguard-rules.pro");
        for (String name : new String[]{
                "DshNotifyBridge", "FileProvider", "DshTileService", "NotifyService",
                "NotificationActionReceiver", "ShareReceiveActivity",
                "CredentialCipher", "CredentialFormat", "AccessProfileCodec",
                "CustomProfileCodec", "CustomProfileBundleCodec",
                "AccessProfileSnapshotCodec", "ProfileExportCodec",
                "ProfileCredentialTransfer"}) {
            assertTrue("proguard sem " + name, proguard.contains(name));
        }
        String keep = read("res/raw/keep.xml");
        assertTrue(keep.contains("tools:keep=\"@raw/*\""));
        assertEquals(true, gradle.contains("proguard-rules.pro"));
    }

    @Test
    public void launcherHasMonochromeLayerAndNotificationCenterHasNoDeprecatedApi()
            throws IOException {
        String icon = read("res/mipmap-anydpi/ic_launcher.xml");
        assertTrue(icon.contains("<monochrome"));
        assertTrue(icon.contains("ic_launcher_monochrome"));
        String vector = read("res/drawable/ic_launcher_monochrome.xml");
        assertTrue(vector.contains("android:width=\"108dp\""));
        assertTrue(vector.contains("android:viewportWidth=\"108\""));
        assertTrue(vector.contains("android:fillColor=\"#FFFFFFFF\""));
        assertTrue(vector.contains("android:fillType=\"evenOdd\""));
        String center = read("java/dev/markus/dsh/notifications/NotificationCenter.java");
        assertFalse(center.contains("addAction(0,"));
        assertFalse(center.contains("setPriority(Notification.PRIORITY_MIN)"));
        assertFalse(center.contains("new Notification.Action.Builder(0,"));
    }
}
