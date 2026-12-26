package dev.markus.dsh.ui;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.Test;
import static org.junit.Assert.assertTrue;

public class ThemeUtilSettingsContextGuardTest {

    private static String read(String relative) throws IOException {
        Path path = Paths.get("src/main/" + relative);
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/" + relative);
        }
        assertTrue("arquivo ausente: " + relative, Files.exists(path));
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    @Test
    public void settingsContextBuildsMaterialThemeWithAccentOrDynamicColors() throws IOException {
        String theme = read("java/dev/markus/dsh/ui/ThemeUtil.java");
        int start = theme.indexOf("public static Context settingsContext(Activity activity)");
        int end = theme.indexOf("public static int accentIndex(", start);
        assertTrue("settingsContext ausente", start >= 0 && end > start);
        String method = theme.substring(start, end);
        assertTrue(method.contains("ContextThemeWrapper"));
        assertTrue(method.contains("AppTheme_Settings_Dark : R.style.AppTheme_Settings"));
        assertTrue(method.contains("DynamicColors.wrapContextIfAvailable(wrapper)"));
        assertTrue(method.contains("SettingOptions.ACCENT_DYNAMIC"));
        assertTrue(method.contains("applyStyle(accentStyle(dark, accent), true)"));
    }
}
