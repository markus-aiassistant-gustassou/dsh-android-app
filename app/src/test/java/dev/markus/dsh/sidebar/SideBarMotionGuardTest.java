package dev.markus.dsh.sidebar;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.Test;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Guardas das microanimações da barra lateral: interpolador Material,
 * encaixe flutuante e troca discreta dos ícones de estado.
 */
public class SideBarMotionGuardTest {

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
    public void sidebarUsesMaterialInterpolatorAndKeepsConfiguredDuration() throws IOException {
        String sidebar = read("java/dev/markus/dsh/sidebar/SideBarController.java");
        assertFalse(sidebar.contains("AccelerateInterpolator"));
        assertFalse(sidebar.contains("DecelerateInterpolator"));
        assertTrue(sidebar.contains(
                "import androidx.interpolator.view.animation.FastOutSlowInInterpolator;"));
        String animate = region(sidebar, "private void animateSideBar(",
                "private float[] floatingBounds()");
        assertTrue(animate.contains("AppConfig.animationDuration(activity)"));
        assertTrue(animate.contains("new FastOutSlowInInterpolator()"));
        String floating = region(sidebar, "private void animateFloatingCenterTo(",
                "private void installFloatingGestures()");
        assertTrue(floating.contains("AppConfig.animationDuration(activity)"));
        assertTrue(floating.contains("new FastOutSlowInInterpolator()"));
    }

    @Test
    public void iconSwapsAreBoundOnceAndAnimateScaleAndAlpha() throws IOException {
        String sidebar = read("java/dev/markus/dsh/sidebar/SideBarController.java");
        assertTrue(sidebar.contains("private boolean mutedIconBound;"));
        assertTrue(sidebar.contains("private boolean fullscreenIconBound;"));
        String fullscreen = region(sidebar, "public void setFullscreen(",
                "public void setMuted(");
        assertTrue(fullscreen.contains("fullscreenIconBound && !changed"));
        assertTrue(fullscreen.contains("isAttachedToWindow()"));
        assertTrue(fullscreen.contains("bindIconButton(sideFullscreen"));
        assertFalse(fullscreen.contains("setTranslationY(dp("));
        String muted = region(sidebar, "public void setMuted(",
                "private void bindIconButton(");
        assertTrue(muted.contains("mutedIconBound && !changed"));
        assertTrue(muted.contains("isAttachedToWindow()"));
        assertTrue(muted.contains("bindIconButton(sideMute"));
        String helper = region(sidebar, "private void bindIconButton(",
                "public void setPanelStates(");
        assertTrue(helper.contains("icon.animate().cancel()"));
        assertTrue(helper.contains("setScaleX(0.86f)"));
        assertTrue(helper.contains("setAlpha(0.35f)"));
        assertTrue(helper.contains("SettingOptions.motionDuration("));
        assertTrue(helper.contains("new FastOutSlowInInterpolator()"));
        assertTrue(helper.contains("icon.setTranslationY(0f)"));
    }
}
