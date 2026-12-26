package dev.markus.dsh.settings;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.Test;
import static org.junit.Assert.assertTrue;

/**
 * Guarda do FLAG_SECURE nas telas de configuração do Lote 1.
 */
public class SecureScreenSettingsGuardTest {

    private static String read(String relative) throws IOException {
        Path path = Paths.get("src/main/" + relative);
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/" + relative);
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

    private static String region(String source, String start, String end) {
        int from = source.indexOf(start);
        assertTrue("trecho ausente: " + start, from >= 0);
        int to = source.indexOf(end, from + start.length());
        assertTrue("fim ausente: " + end, to > from);
        return source.substring(from, to);
    }

    @Test
    public void setupAppliesSecureScreenAcrossLifecycle() throws IOException {
        String setup = read("java/dev/markus/dsh/settings/SetupActivity.java");
        assertTrue(setup.contains("import dev.markus.dsh.lock.SecureScreen;"));
        assertTrue("aplicações em SetupActivity: " + count(setup, "SecureScreen.apply(this)"),
                count(setup, "SecureScreen.apply(this)") >= 5);
        String onCreate = region(setup, "protected void onCreate", "private void buildContent");
        assertTrue(onCreate.contains("SecureScreen.apply(this)"));
        String build = region(setup, "private void buildContent", "private void onModuleChanged");
        assertTrue(build.contains("SecureScreen.apply(this)"));
        String resume = region(setup, "protected void onResume()", "protected void onSaveInstanceState");
        assertTrue(resume.contains("SecureScreen.apply(this)"));
        String changed = region(setup, "private void onModuleChanged(ModuleId id)",
                "static void applyModuleSideEffects");
        assertTrue(changed.contains("ModuleId.LOCK_SECURE_SCREEN"));
        assertTrue(changed.contains("ModuleId.APP_LOCK"));
        assertTrue(changed.contains("SecureScreen.apply(this)"));
        String profile = region(setup, "private void applySettingsProfile",
                "private void onModuleChanged");
        assertTrue(profile.contains("SecureScreen.apply(this)"));
        String reset = region(setup, "private void restoreDefaults()",
                "private void finishWithAction");
        assertTrue(reset.contains("SecureScreen.apply(this)"));
    }

    @Test
    public void detailAppliesSecureScreenAcrossLifecycle() throws IOException {
        String detail = read("java/dev/markus/dsh/settings/SettingsDetailActivity.java");
        assertTrue(detail.contains("import dev.markus.dsh.lock.SecureScreen;"));
        assertTrue("aplicações em SettingsDetailActivity: "
                        + count(detail, "SecureScreen.apply("),
                count(detail, "SecureScreen.apply(") >= 4);
        String onCreate = region(detail, "protected void onCreate", "private void buildContent");
        assertTrue(onCreate.contains("SecureScreen.apply(this)"));
        String build = region(detail, "private void buildContent", "private void scrollToFocusRow");
        assertTrue(build.contains("SecureScreen.apply(this)"));
        String changed = region(detail, "public void onModuleChanged(ModuleId id)",
                "public void onOptionChanged()");
        assertTrue(changed.contains("ModuleId.LOCK_SECURE_SCREEN"));
        assertTrue(changed.contains("ModuleId.APP_LOCK"));
        assertTrue(changed.contains("SecureScreen.apply(SettingsDetailActivity.this)"));
        String resume = region(detail, "protected void onResume()", "protected void onSaveInstanceState");
        assertTrue(resume.contains("SecureScreen.apply(this)"));
    }
}
