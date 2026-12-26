package dev.markus.dsh.settings;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.Test;
import static org.junit.Assert.assertTrue;

/**
 * Guarda da transição curta de abertura e fechamento da busca em Configurar,
 * com duração limitada e cancelamento na rotação.
 */
public class SetupMotionGuardTest {

    private static String read(String relative) throws IOException {
        Path path = Paths.get("src/main/" + relative);
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/" + relative);
        }
        assertTrue("arquivo ausente: " + relative, Files.exists(path));
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    @Test
    public void searchExpansionUsesClampedTransitionAndClearsOnRotation() throws IOException {
        String setup = read("java/dev/markus/dsh/settings/SetupActivity.java");
        String expand = setup.substring(setup.indexOf("private void setSearchExpanded("),
                setup.indexOf("private ViewGroup settingsSearchParent("));
        assertTrue(expand.contains("TransitionManager.beginDelayedTransition("));
        assertTrue(expand.contains("new AutoTransition()"));
        assertTrue(expand.contains("SettingOptions.motionDuration("));
        assertTrue(expand.contains("AppConfig.animationDuration(this)"));
        assertTrue(expand.contains("contentReady"));
        assertTrue(expand.contains("settingsSearchLayout.isAttachedToWindow()"));
        String save = setup.substring(setup.indexOf("protected void onSaveInstanceState("),
                setup.indexOf("protected void onDestroy("));
        assertTrue(save.contains("endSearchTransition()"));
        String destroy = setup.substring(setup.indexOf("protected void onDestroy("),
                setup.indexOf("private static void dismissDialog("));
        assertTrue(destroy.contains("endSearchTransition()"));
        String helper = setup.substring(setup.indexOf("private void endSearchTransition("),
                setup.indexOf("private void applySettingsSearch("));
        assertTrue(helper.contains("TransitionManager.endTransitions(parent)"));
    }
}
