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
 * Guardas do encaixe da barra lateral no topo quando o celular está
 * deitado: leitura da opção, gravidade superior, animação vertical no
 * eixo Y, gestos para cima e arrasto usando o eixo X.
 */
public class SideBarTopLandscapeGuardTest {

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
    public void controllerReadsTopLandscapeOptionInInstallAndRefresh() throws IOException {
        String controller = read("java/dev/markus/dsh/sidebar/SideBarController.java");
        String install = region(controller, "public void install()",
                "public void refresh()");
        assertTrue(install.contains("ModuleId.SIDEBAR_TOP_LANDSCAPE"));
        String refresh = region(controller, "public void refresh()",
                "public void relayout()");
        assertTrue(refresh.contains("ModuleId.SIDEBAR_TOP_LANDSCAPE"));
        assertTrue(refresh.contains("topLandscape"));
    }

    @Test
    public void buildPlacesBarAtTopCenterInLandscape() throws IOException {
        String controller = read("java/dev/markus/dsh/sidebar/SideBarController.java");
        String build = region(controller, "private void buildLayout()",
                "private List<String> visibleSlots()");
        assertTrue(build.contains("SideBarLayout.topLandscape("));
        assertTrue(build.contains("Gravity.TOP | Gravity.CENTER_HORIZONTAL"));
        assertTrue(build.contains("SideBarLayout.barLengthPx("));
    }

    @Test
    public void hideArrowPointsUpAtTop() throws IOException {
        String controller = read("java/dev/markus/dsh/sidebar/SideBarController.java");
        String configure = region(controller, "private void configureSideBar()",
                "private int menuSurfaceColor()");
        assertTrue(configure.contains("R.drawable.ic_chevron_up"));
    }

    @Test
    public void animationSlidesVerticallyAtTop() throws IOException {
        String controller = read("java/dev/markus/dsh/sidebar/SideBarController.java");
        String animate = region(controller, "private void animateSideBar(",
                "private float[] floatingBounds()");
        assertTrue(animate.contains("translationY"));
    }

    @Test
    public void hideSwipeGoesUpAtTop() throws IOException {
        String controller = read("java/dev/markus/dsh/sidebar/SideBarController.java");
        String hide = region(controller,
                "private boolean isHideSwipe(",
                "@SuppressLint(\"ClickableViewAccessibility\")\n    private void installRestoreGesture()");
        assertTrue(hide.contains("isHideSwipeTop"));
    }

    @Test
    public void dragUsesHorizontalAxisAtTop() throws IOException {
        String drag = read("java/dev/markus/dsh/sidebar/SideBarDragController.java");
        String move = region(drag, "private void moveSideDrag(",
                "private void endSideDrag(");
        assertTrue(move.contains("horizontalBar()"));
        String drop = region(drag, "private void showDropLine(",
                "private void hideDropLine()");
        assertTrue(drop.contains("slotCenterX"));
    }

    @Test
    public void applyDropUsesBarAxisLengthAtTop() throws IOException {
        String controller = read("java/dev/markus/dsh/sidebar/SideBarController.java");
        String drop = region(controller, "private void applyDrop(String draggedKey, int target)",
                "private void placeSideButton(");
        assertFalse(drop.contains("layoutSideButtons(sideBar.getHeight())"));
        assertTrue(drop.contains("isTopBar()"));
        assertTrue(drop.contains("sideBar.getWidth()"));
        assertTrue(drop.contains("SideBarLayout.barLengthPx("));
        assertTrue(drop.contains("content.getPaddingLeft()"));
        assertTrue(drop.contains("content.getPaddingRight()"));
    }

    @Test
    public void overflowBadgeUsesFormulaLengthAtTop() throws IOException {
        String controller = read("java/dev/markus/dsh/sidebar/SideBarController.java");
        String badge = region(controller, "private void positionSideOverflowBadge()",
                "private void updateBadgeVisibility()");
        assertTrue(badge.contains("isTopBar()"));
        assertTrue(badge.contains("SideBarLayout.barLengthPx("));
        assertTrue(badge.contains("content.getWidth()"));
        assertTrue(badge.contains("content.getPaddingLeft()"));
        assertTrue(badge.contains("content.getPaddingRight()"));
        assertTrue(badge.contains("Math.max("));
        assertTrue(badge.contains("sideBar.getWidth()"));
    }
}
