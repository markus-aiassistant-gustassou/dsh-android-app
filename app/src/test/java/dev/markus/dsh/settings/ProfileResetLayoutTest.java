package dev.markus.dsh.settings;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.Test;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;



public class ProfileResetLayoutTest {

    private static String read(String relative) throws IOException {
        Path path = Paths.get("src/main/" + relative);
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/" + relative);
        }
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    private static String lineContaining(String content, String marker) {
        for (String line : content.split("\n")) {
            if (line.contains(marker)) {
                return line;
            }
        }
        return "";
    }

    @Test
    public void profileCardHasResetButtonAtTheTop() throws IOException {
        String layout = read("res/layout/activity_setup.xml");
        int button = layout.indexOf("@+id/btnProfileResetDefaults");
        int status = layout.indexOf("@+id/profileStatus");
        assertTrue(button >= 0);
        assertTrue(button < status);
        assertTrue(layout.contains("@string/btn_reset_defaults"));
    }

    @Test
    public void setupActivityWiresProfileButtonToResetAction() throws IOException {
        String activity = read("java/dev/markus/dsh/settings/SetupActivity.java");
        assertTrue(activity.contains("R.id.btnProfileResetDefaults"));
        assertTrue(activity.contains("SettingsCatalog.ACTION_RESET"));
    }

    @Test
    public void profileHintDoesNotMentionTheDefaultProfile() throws IOException {
        assertHint("res/values/strings.xml", "Default profile");
        assertHint("res/values-pt-rBR/strings.xml", "perfil Padrão");
        assertHint("res/values-es/strings.xml", "perfil predeterminado");
        assertHint("res/values-zh-rCN/strings.xml", "默认配置方案");
    }

    private static void assertHint(String path, String forbidden) throws IOException {
        String hint = lineContaining(read(path), "name=\"profile_hint\"");
        assertFalse(path + ": " + hint, hint.contains(forbidden));
    }
}
