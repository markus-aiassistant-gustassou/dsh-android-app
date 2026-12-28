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
 * Guardas do modo flutuante da barra lateral e da economia de leituras durante
 * o arrasto de reordenação.
 */
public class FloatingBarGuardTest {

    private static String read(String relative) throws IOException {
        Path path = Paths.get("src/main/" + relative);
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/" + relative);
        }
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    private static String region(String source, String startMarker, String endMarker) {
        int start = source.indexOf(startMarker);
        int end = source.indexOf(endMarker, start);
        assertTrue("marcador ausente: " + startMarker, start >= 0);
        assertTrue("fim ausente: " + endMarker, end > start);
        return source.substring(start, end);
    }

    @Test
    public void floatingModeIgnoresLegacyBarHiddenForBadgeAndDrag() throws IOException {
        String controller = read("java/dev/markus/dsh/sidebar/SideBarController.java");
        String badge = region(controller,
                "private void updateBadgeVisibility()", "private void animateSideBar(");
        assertTrue(badge.contains("floatingEnabled ? !floatingCollapsed : !barHidden"));
        assertTrue(controller.contains("floatingEnabled ? floatingCollapsed : barHidden"));
    }

    @Test
    public void floatingBarHeightUsesContentPadding() throws IOException {
        String controller = read("java/dev/markus/dsh/sidebar/SideBarController.java");
        String build = region(controller, "private void buildLayout()", "private List<String> visibleSlots()");
        assertTrue(build.contains("content.getPaddingTop()"));
        assertTrue(build.contains("content.getPaddingBottom()"));
        assertFalse(build.contains("SideBarLayout.barHeightPx(\n                barSlots, content.getHeight(), density())"));
    }

    @Test
    public void hideSwipeFollowsFloatingBallSide() throws IOException {
        String controller = read("java/dev/markus/dsh/sidebar/SideBarController.java");
        String hide = region(controller,
                "private boolean isHideSwipe(", "@SuppressLint(\"ClickableViewAccessibility\")\n    private void installRestoreGesture()");
        assertTrue(hide.contains("floatingEnabled"));
        assertTrue(hide.contains("floatingCenterX"));
    }

    @Test
    public void touchingBallDuringSnapReconcilesLogicalCenter() throws IOException {
        String controller = read("java/dev/markus/dsh/sidebar/SideBarController.java");
        String down = region(controller,
                "case MotionEvent.ACTION_DOWN:\n                    onBarInteraction();\n                    cancelBarAnimations();",
                "case MotionEvent.ACTION_MOVE:");
        assertTrue(down.contains("restoreBar.getTranslationX()"));
        assertTrue(down.contains("restoreBar.getTranslationY()"));
        assertTrue(down.contains("applyFloatingPosition()"));
    }

    @Test
    public void floatingControllerDestroyCleansTimersAndIsCalledByActivity() throws IOException {
        String controller = read("java/dev/markus/dsh/sidebar/SideBarController.java");
        String destroy = region(controller, "void destroy()", "private void setBarHidden(");
        assertTrue(destroy.contains("cancelFloatingIdle()"));
        assertTrue(destroy.contains("cancelBarAnimations()"));
        assertTrue(destroy.contains("dragController.cancelDrag()"));
        String main = read("java/dev/markus/dsh/main/MainActivity.java");
        assertTrue(region(main, "protected void onDestroy()", "protected void onActivityResult(")
                .contains("sideBarController.destroy()"));
    }

    @Test
    public void floatingFormChangesPersistCollapsedState() throws IOException {
        String controller = read("java/dev/markus/dsh/sidebar/SideBarController.java");
        String collapse = region(controller, "private void collapseFloating(boolean immediate)",
                "private void expandFloating(boolean immediate)");
        assertTrue(collapse.contains("AppConfig.setBarHidden(activity, true)"));
        String expand = region(controller, "private void expandFloating(boolean immediate)",
                "private void animateFloatingCenterTo(");
        assertTrue(expand.contains("AppConfig.setBarHidden(activity, false)"));
    }

    @Test
    public void touchingExpandedBarReconcilesTheBallAnchor() throws IOException {
        String controller = read("java/dev/markus/dsh/sidebar/SideBarController.java");
        String down = region(controller,
                "case MotionEvent.ACTION_DOWN:\n                    onBarInteraction();\n                    cancelBarAnimations();",
                "case MotionEvent.ACTION_MOVE:");
        int collapsed = down.indexOf("if (floatingCollapsed)");
        int ball = down.indexOf("restoreBar.getTranslationX()");
        assertTrue("reconciliação da bolinha só recolhida",
                collapsed >= 0 && ball > collapsed);
        assertFalse("âncora da bolinha não deve vir do grip expandido",
                down.contains("floatingGrip.getX()"));
        assertTrue(down.contains("FloatingBarRules.clampCenter("));
        assertTrue(down.contains("applyFloatingPosition()"));
    }

    @Test
    public void controllerOnPauseCancelsAndActivityCallsIt() throws IOException {
        String controller = read("java/dev/markus/dsh/sidebar/SideBarController.java");
        String pause = region(controller, "public void onPause()", "public void destroy()");
        assertTrue(pause.contains("dragController.cancelDrag()"));
        assertTrue(pause.contains("cancelFloatingIdle()"));
        assertTrue(pause.contains("cancelBarAnimations()"));
        assertTrue(pause.contains("floatingTouch.recycleTracker()"));
        String main = read("java/dev/markus/dsh/main/MainActivity.java");
        String activityPause = region(main, "protected void onPause()",
                "protected void onSaveInstanceState");
        assertTrue(activityPause.contains("sideBarController.onPause()"));
    }

    @Test
    public void dragCachesSlotsForTheWholeGesture() throws IOException {
        String drag = read("java/dev/markus/dsh/sidebar/SideBarDragController.java");
        String begin = region(drag, "private void beginSideDrag(", "private void moveSideDrag(");
        assertTrue(begin.contains("dragSlots = host.visibleSlots();"));
        assertTrue(begin.contains("dragAbove = host.aboveCount(dragSlots);"));
        assertTrue(begin.contains("dragBarLength = host.barLength();"));
        String drop = region(drag, "private void showDropLine(", "private void applyDrop(");
        assertFalse(drop.contains("List<String> slots = host.visibleSlots();"));
        assertTrue(drop.contains("dragSlots"));
    }

    @Test
    public void floatingAnchorStaysBallBasedWhenExpanded() throws IOException {
        String controller = read("java/dev/markus/dsh/sidebar/SideBarController.java");
        String layout = region(controller, "private void layoutFloatingBar(", "private void applyFloatingPosition()");
        assertTrue(layout.contains("centerForRatio(ratioX, bounds[0], ball)"));
        assertTrue(layout.contains("centerForRatio(ratioY, bounds[1], ball)"));
        String apply = region(controller, "private void applyFloatingPosition()", "private void saveFloatingRatios()");
        assertTrue(apply.contains("floatingCenterX, floatingCenterY, ball, ball"));
        assertTrue(apply.indexOf("FloatingBarRules.expandedTopLeftFromBall(")
                > apply.indexOf("FloatingBarRules.clampCenter("));
        assertFalse("clamp de formulário expandido não move a âncora",
                apply.contains("formW"));
    }

    @Test
    public void draggingExpandedBarPersistsCollapsedState() throws IOException {
        String controller = read("java/dev/markus/dsh/sidebar/SideBarController.java");
        String move = region(controller,
                "case MotionEvent.ACTION_MOVE:",
                "case MotionEvent.ACTION_UP:");
        int collapse = move.indexOf("setFloatingForm(true)");
        assertTrue(collapse >= 0);
        String after = move.substring(collapse);
        assertTrue(after.contains("barHidden = true;"));
        assertTrue(after.contains("AppConfig.setBarHidden(activity, true)"));
    }

    @Test
    public void floatingCancelDoesNotSnapOrSavePosition() throws IOException {
        String controller = read("java/dev/markus/dsh/sidebar/SideBarController.java");
        String cancel = region(controller, "case MotionEvent.ACTION_CANCEL:",
                "private void snapFloatingFromVelocity()");
        assertFalse(cancel.contains("snapFloatingFromVelocity()"));
        assertFalse(cancel.contains("saveFloatingRatios()"));
    }

    @Test
    public void destroyCancelsDragBeforeFloatingIdle() throws IOException {
        String controller = read("java/dev/markus/dsh/sidebar/SideBarController.java");
        String destroy = region(controller, "public void destroy()",
                "private void setBarHidden(boolean hidden)");
        assertTrue(destroy.indexOf("dragController.cancelDrag()")
                < destroy.indexOf("cancelFloatingIdle()"));
    }

    @Test
    public void collapsedBallExposesSingleAccessibilityTarget() throws IOException {
        String controller = read("java/dev/markus/dsh/sidebar/SideBarController.java");
        assertTrue(controller.contains("IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS"));
    }

    @Test
    public void reorderHintAnnouncedOnEveryReorderableButton() throws IOException {
        String controller = read("java/dev/markus/dsh/sidebar/SideBarController.java");
        String touch = region(controller, "private void applyBarTouch()",
                "private boolean isBarDragEnabledNow()");
        assertTrue(touch.contains("reorderSuffix"));
        assertTrue(touch.contains("sideMute.setContentDescription"));
        String panels = region(controller, "private void refreshPanelDescriptions()",
                "public void setUpdateBadgeVisible(boolean visible)");
        assertTrue(panels.contains("reorderSuffix"));
        assertFalse(panels.contains("barDragEnabled ?"));
    }

    @Test
    public void floatingIdleDoesNotCollapseWhileMainBarSuppressed() throws IOException {
        String controller = read("java/dev/markus/dsh/sidebar/SideBarController.java");
        String idle = region(controller, "private final Runnable floatingIdleCollapse",
                "private int position;");
        assertTrue(idle.contains("!mainBarSuppressed"));
        String schedule = region(controller, "private void scheduleFloatingIdle()",
                "private void cancelFloatingIdle()");
        assertTrue(schedule.contains("!mainBarSuppressed"));
    }

    @Test
    public void pauseSettlesBarVisibilityAfterCancellingAnimations() throws IOException {
        String controller = read("java/dev/markus/dsh/sidebar/SideBarController.java");
        String pause = region(controller, "public void onPause()", "public void destroy()");
        int animations = pause.indexOf("cancelBarAnimations()");
        int settled = pause.indexOf("applyBarVisibility()");
        assertTrue("onPause deve assentar a visibilidade", settled >= 0);
        assertTrue("animações canceladas antes de assentar", animations >= 0 && settled > animations);
        int idle = pause.indexOf("cancelFloatingIdle()", settled);
        assertTrue("idle cancelado depois de assentar a barra", idle > settled);
        String destroy = region(controller, "public void destroy()",
                "private void setBarHidden(boolean hidden)");
        assertFalse(destroy.contains("applyBarVisibility()"));
    }

    @Test
    public void floatingBarRoundsAllCornersAndBadgeMatchesSurfaceBorder() throws IOException {
        String controller = read("java/dev/markus/dsh/sidebar/SideBarController.java");
        String configure = region(controller, "private void configureSideBar()", "private int menuSurfaceColor()");
        assertTrue(configure.contains("if (floatingEnabled)"));
        assertTrue(configure.contains("background.setCornerRadius(radius);"));
        String badge = region(controller, "private void applyUpdateBadgeTheme()", "private GradientDrawable badgeDrawable(");
        assertTrue(badge.contains("menuSurfaceColor()"));
        assertFalse(badge.contains("android.R.attr.colorPrimary"));
    }
}
