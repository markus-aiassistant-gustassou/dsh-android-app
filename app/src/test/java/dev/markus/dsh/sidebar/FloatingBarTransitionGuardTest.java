package dev.markus.dsh.sidebar;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import org.junit.Test;

import static org.junit.Assert.assertTrue;

/**
 * Guarda da troca entre o modo flutuante e a barra antiga: a translação que
 * posiciona a bolinha precisa ser zerada ao voltar para o layout antigo,
 * senão a alça nasce deslocada para fora da tela. A alça central do menu
 * flutuante também precisa ficar acima da barra expandida, que tem
 * elevation de 4 dp no XML, para ser visível e receber o toque.
 */
public class FloatingBarTransitionGuardTest {

    private static String sideBarSource() throws IOException {
        Path path = Paths.get("src/main/java/dev/markus/dsh/sidebar/SideBarController.java");
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/java/dev/markus/dsh/sidebar/SideBarController.java");
        }
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    private static String region(String source, String startMarker, String endMarker) {
        int start = source.indexOf(startMarker);
        int end = source.indexOf(endMarker, start);
        assertTrue(start >= 0 && end > start);
        return source.substring(start, end);
    }

    @Test
    public void buildLayoutResetsFloatingTranslations() throws IOException {
        String buildLayout = region(sideBarSource(),
                "private void buildLayout()",
                "private List<String> visibleSlots()");
        assertTrue(buildLayout.contains("restoreBar.setTranslationX(0f);"));
        assertTrue(buildLayout.contains("restoreBar.setTranslationY(0f);"));
        assertTrue(buildLayout.contains("floatingGrip.setTranslationX(0f);"));
        assertTrue(buildLayout.contains("floatingGrip.setTranslationY(0f);"));
        assertTrue(buildLayout.contains("restoreBarBadge.setTranslationX(0f);"));
        assertTrue(buildLayout.contains("restoreBarBadge.setTranslationY(0f);"));
    }

    @Test
    public void legacyVisibilityResetsHandleTranslation() throws IOException {
        String visibility = region(sideBarSource(),
                "private void applyBarVisibility()",
                "private void cancelBarAnimations()");
        String legacy = visibility.substring(visibility.indexOf("sideHide.setVisibility(View.VISIBLE);"));
        assertTrue(legacy.contains("restoreBar.setTranslationX(0f);"));
        assertTrue(legacy.contains("restoreBar.setTranslationY(0f);"));
        assertTrue(legacy.contains(
                "restoreBar.setContentDescription(activity.getString(R.string.restore_bar));"));
    }

    @Test
    public void floatingGripStaysAboveElevatedBar() throws IOException {
        String source = sideBarSource();
        assertTrue(source.contains("floatingGrip.setElevation(dp(8));"));
    }
}
