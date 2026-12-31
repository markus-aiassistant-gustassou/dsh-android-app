package dev.markus.dsh.ui;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.Test;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Guardas do accent dinamico e da harmonia da barra lateral.
 */
public class ThemeUtilDynamicGuardTest {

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
        assertTrue("marcador ausente: " + start, from >= 0);
        int to = source.indexOf(end, from + start.length());
        assertTrue("fim ausente: " + end, to > from);
        return source.substring(from, to);
    }

    @Test
    public void settingsApplyDynamicColorsOnlyForDynamicAccent() throws IOException {
        String theme = read("java/dev/markus/dsh/ui/ThemeUtil.java");
        String apply = region(theme, "public static void applySettings(Activity activity)",
                "public static void applySwipeSettings(Activity activity)");
        assertTrue(apply.contains("SettingOptions.ACCENT_DYNAMIC"));
        assertTrue(apply.contains("DynamicColors.applyToActivityIfAvailable(activity)"));
        assertTrue(apply.contains("applyAccent(activity, dark, accent)"));
        String swipe = region(theme,
                "public static void applySwipeSettings(Activity activity)",
                "public static Context settingsContext(Activity activity)");
        assertTrue(swipe.contains("SettingOptions.ACCENT_DYNAMIC"));
        assertTrue(swipe.contains("DynamicColors.applyToActivityIfAvailable(activity)"));
        assertTrue(swipe.contains("applyAccent(activity, dark, accent)"));
        String platform = region(theme, "public static void apply(Activity activity)",
                "public static void applySettings(Activity activity)");
        assertFalse(platform.contains("DynamicColors"));
    }

    @Test
    public void accentColorResolvesSystemAccentsAndKeepsStaticPalette() throws IOException {
        String theme = read("java/dev/markus/dsh/ui/ThemeUtil.java");
        assertTrue(theme.contains("public static int accentColor(Context context)"));
        assertTrue(theme.contains(
                "public static int accentColor(Context context, boolean dark, int accent)"));
        assertTrue(theme.contains("DynamicColors.isDynamicColorAvailable()"));
        assertTrue(theme.contains("android.R.color.system_accent1_200"));
        assertTrue(theme.contains("android.R.color.system_accent1_600"));
        assertTrue(theme.contains("AppConfig.DEFAULT_ACCENT"));
        assertTrue(theme.contains("menu_indigo_light_primary"));
        assertTrue(theme.contains("menu_blue_dark_primary"));
    }

    @Test
    public void sidebarBadgeAndDropLineUseResolvedAccentColor() throws IOException {
        String sidebar = read("java/dev/markus/dsh/sidebar/SideBarController.java");
        String badge = region(sidebar, "private void applyUpdateBadgeTheme()",
                "private GradientDrawable badgeDrawable(");
        assertTrue(badge.contains("ThemeUtil.accentColor(activity)"));
        assertFalse(badge.contains("R.color.accent"));
        String drag = read(
                "java/dev/markus/dsh/sidebar/SideBarDragController.java");
        String drop = region(drag, "private void applyDropLineColor()",
                "@SuppressLint(\"ClickableViewAccessibility\")");
        assertTrue(drop.contains("ThemeUtil.accentColor(activity)"));
        assertFalse(drop.contains("android.R.attr.colorAccent"));
    }

    @Test
    public void previewUsesContextAwareAccent() throws IOException {
        String panel = read("java/dev/markus/dsh/settings/SettingsPanel.java");
        String preview = region(panel, "private void setColorPreview(",
                "\n}");
        assertTrue(preview.contains("ThemeUtil.accentColor("));
        assertTrue(preview.contains("activity, ThemeUtil.isDark(activity), accent"));
    }
}
