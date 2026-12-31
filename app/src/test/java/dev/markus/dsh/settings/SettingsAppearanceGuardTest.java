package dev.markus.dsh.settings;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.Test;
import static org.junit.Assert.assertTrue;

/**
 * Guardas da nova seção Aparência e toque: a cor escolhida precisa ser
 * pesquisável, gravável, recriar a tela quando muda e ficar restrita aos
 * menus de Configurar.
 */
public class SettingsAppearanceGuardTest {

    private static String read(String relative) throws IOException {
        Path path = Paths.get("src/main/" + relative);
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/" + relative);
        }
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    private static String region(String source, String start, String end) {
        int from = source.indexOf(start);
        int to = source.indexOf(end, from);
        assertTrue("marcador ausente: " + start, from >= 0);
        assertTrue("fim ausente: " + end, to > from);
        return source.substring(from, to);
    }

    @Test
    public void accentChoiceIsMappedInSearchAndSpinnerBinding() throws IOException {
        String panel = read("java/dev/markus/dsh/settings/SettingsPanel.java");
        assertTrue(panel.contains("void onAccentChanged();"));
        String labels = region(panel, "private int arrayResForChoice(",
                "private String permissionTitleText(");
        assertTrue(labels.contains("SettingsCatalog.CHOICE_ACCENT"));
        assertTrue(labels.contains("R.array.accent_colors"));
        String binding = region(panel, "private void bindChoice(",
                "void updateNotifyUi()");
        assertTrue(binding.contains("SettingsCatalog.CHOICE_ACCENT"));
        assertTrue(binding.contains("AppConfig.setAccentColor("));
        assertTrue(binding.contains("listener.onAccentChanged()"));
    }

    @Test
    public void settingsScreensRecreateOnceWhenDarkOrAccentChanges() throws IOException {
        String setup = read("java/dev/markus/dsh/settings/SetupActivity.java");
        assertTrue(setup.contains("appliedAccent = ThemeUtil.accentIndex(this);"));
        String profile = region(setup, "private void applySettingsProfile(",
                "private void onModuleChanged(");
        assertTrue(profile.contains("ThemeUtil.accentIndex(this) != appliedAccent"));
        assertTrue(profile.contains("DshApp.recreate(this)"));
        String resume = region(setup, "protected void onResume()",
                "protected void onSaveInstanceState(");
        assertTrue(resume.contains("ThemeUtil.accentIndex(this) != appliedAccent"));
        assertTrue(resume.contains("DshApp.recreate(this)"));
        String detail = read("java/dev/markus/dsh/settings/SettingsDetailActivity.java");
        String detailResume = region(detail, "protected void onResume()",
                "protected void onSaveInstanceState(");
        assertTrue(detailResume.contains("ThemeUtil.isDark(this) != appliedDark"));
        assertTrue(detailResume.contains("ThemeUtil.accentIndex(this) != appliedAccent"));
        assertTrue(detailResume.contains("DshApp.recreate(this)"));
    }

    @Test
    public void themeUtilAppliesAccentOverlayOnlyInSettingsScreens() throws IOException {
        String theme = read("java/dev/markus/dsh/ui/ThemeUtil.java");
        assertTrue(theme.contains("accentIndex("));
        assertTrue(theme.contains("accentStyle("));
        assertTrue(theme.contains("applyStyle("));
        String settings = region(theme, "public static void applySettings(",
                "public static void applySwipeSettings(");
        assertTrue(settings.contains("applyAccent("));
        String swipe = region(theme, "public static void applySwipeSettings(",
                "public static Context settingsContext(");
        assertTrue(swipe.contains("applyAccent("));
        String platform = region(theme, "public static void apply(Activity activity)",
                "public static void applySettings(");
        assertTrue(!platform.contains("applyAccent("));
    }

    @Test
    public void accentSettingIsInPreferencesAndProfilesWithValidation() throws IOException {
        String config = read("java/dev/markus/dsh/config/AppConfig.java");
        assertTrue(config.contains("KEY_ACCENT = \"accentColor\""));
        assertTrue(config.contains("DEFAULT_ACCENT"));
        String profiles = read("java/dev/markus/dsh/config/AppProfiles.java");
        assertTrue(profiles.contains("ProfileSettings.KEY_ACCENT"));
        assertTrue(profiles.contains("AppConfig.setAccentColor("));
        String settings = read("java/dev/markus/dsh/config/ProfileSettings.java");
        assertTrue(settings.contains("KEY_ACCENT = \"accentColor\""));
        assertTrue(settings.contains("new Field(KEY_ACCENT"));
    }

    @Test
    public void disabledToggleLabelIsNotAClickTarget() throws IOException {
        String panel = read("java/dev/markus/dsh/settings/SettingsPanel.java");
        String addToggle = region(panel, "private void addToggle(",
                "private void addChoice(");
        assertTrue(!addToggle.contains("label.setOnClickListener"));
    }

    @Test
    public void noteCalloutUsesReadableSurfaceBackground() throws IOException {
        String note = read("res/drawable/bg_setting_note.xml");
        assertTrue(note.contains("?attr/colorSurface"));
        assertTrue(!note.contains("colorSurfaceVariant"));
    }

    @Test
    public void sectionSummaryIsNotTruncated() throws IOException {
        String layout = read("res/layout/item_setting_section.xml");
        assertTrue(!layout.contains("android:ellipsize"));
        assertTrue(!layout.contains("android:maxLines"));
    }
}
