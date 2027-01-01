package dev.markus.dsh.web;

import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;




public class EdgeSwipeRulesTest {

    private static final float WIDTH = 432f;
    private static final float EDGE = 24f;
    private static final float DISTANCE = 40f;

    private static EdgeSwipeRules.Side decide(float startX, float startY,
                                              float x, float y) {
        return EdgeSwipeRules.decide(WIDTH, EDGE, DISTANCE, startX, startY, x, y);
    }

    @Test
    public void leftEdgeSwipeRightOpensLeftPanel() {
        assertEquals(EdgeSwipeRules.Side.LEFT, decide(10f, 400f, 80f, 402f));
        assertEquals(EdgeSwipeRules.Side.LEFT, decide(24f, 100f, 64f, 100f));
    }

    @Test
    public void rightEdgeSwipeLeftOpensRightPanel() {
        assertEquals(EdgeSwipeRules.Side.RIGHT, decide(422f, 400f, 352f, 402f));
        assertEquals(EdgeSwipeRules.Side.RIGHT, decide(WIDTH - EDGE, 100f, 368f, 100f));
    }

    @Test
    public void startOutsideEdgeBandDoesNothing() {
        assertNull(decide(25f, 100f, 100f, 100f));
        assertNull(decide(WIDTH - 25f, 100f, 300f, 100f));
        assertNull(decide(200f, 100f, 300f, 100f));
    }

    @Test
    public void movementInWrongDirectionDoesNothing() {
        assertNull(decide(10f, 100f, 0f, 100f));
        assertNull(decide(422f, 100f, 432f, 100f));
    }

    @Test
    public void movementBelowDistanceDoesNothing() {
        assertNull(decide(10f, 100f, 49f, 100f));
        assertNull(decide(422f, 100f, 383f, 100f));
    }

    @Test
    public void verticalScrollDoesNothing() {
        assertNull(decide(10f, 100f, 10f, 200f));
        assertNull(decide(422f, 100f, 422f, 220f));
    }

    @Test
    public void diagonalWithTooMuchVerticalMovementDoesNothing() {
        assertNull(decide(10f, 100f, 60f, 150f));
        assertNull(decide(422f, 100f, 362f, 150f));
    }

    @Test
    public void diagonalWithinRatioOpensPanel() {
        assertEquals(EdgeSwipeRules.Side.LEFT, decide(10f, 100f, 60f, 130f));
        assertEquals(EdgeSwipeRules.Side.RIGHT, decide(422f, 100f, 362f, 130f));
    }

    @Test
    public void inwardDirectionFollowsThePanelSide() {
        assertTrue(EdgeSwipeRules.isInward(EdgeSwipeRules.Side.LEFT, 50f, 5f, 40f));
        assertFalse(EdgeSwipeRules.isInward(EdgeSwipeRules.Side.LEFT, -50f, 5f, 40f));
        assertTrue(EdgeSwipeRules.isInward(EdgeSwipeRules.Side.RIGHT, -50f, 5f, 40f));
        assertFalse(EdgeSwipeRules.isInward(EdgeSwipeRules.Side.RIGHT, 50f, 5f, 40f));
    }

    @Test
    public void openPanelsCloseWhenDraggedTowardTheirEdge() {
        assertEquals(EdgeSwipeRules.Side.LEFT,
                EdgeSwipeRules.closingSide(true, false, -60f, 10f, 40f));
        assertEquals(EdgeSwipeRules.Side.RIGHT,
                EdgeSwipeRules.closingSide(false, true, 60f, 10f, 40f));
        assertNull(EdgeSwipeRules.closingSide(true, false, 60f, 10f, 40f));
        assertNull(EdgeSwipeRules.closingSide(false, true, -60f, 10f, 40f));
        assertNull(EdgeSwipeRules.closingSide(false, false, -60f, 10f, 40f));
    }

    @Test
    public void handleDragBlockedBlocksClosingRightPanelButNotLeft() {
        assertNull(EdgeSwipeRules.closingSide(false, true, true, 60f, 10f, 40f));
        assertEquals(EdgeSwipeRules.Side.RIGHT,
                EdgeSwipeRules.closingSide(false, true, false, 60f, 10f, 40f));
        assertEquals(EdgeSwipeRules.Side.LEFT,
                EdgeSwipeRules.closingSide(true, true, true, -60f, 10f, 40f));
    }

    @Test
    public void closingSwipeIgnoresVerticalMovementAndShortDistance() {
        assertNull(EdgeSwipeRules.closingSide(true, false, -39f, 0f, 40f));
        assertNull(EdgeSwipeRules.closingSide(true, false, -60f, 50f, 40f));
        assertNull(EdgeSwipeRules.closingSide(false, true, 60f, 50f, 40f));
    }

    @Test
    public void pluginPageClosesOnlyWithALeftwardDragWhenPanelsAreClosed() {
        assertEquals(EdgeSwipeRules.CloseTarget.PLUGIN_PAGE,
                EdgeSwipeRules.closingTarget(false, false, true, false,
                        -60f, 10f, 40f));
        assertNull(EdgeSwipeRules.closingTarget(false, false, true, false,
                60f, 10f, 40f));
        assertNull(EdgeSwipeRules.closingTarget(false, false, true, false,
                -39f, 10f, 40f));
        assertNull(EdgeSwipeRules.closingTarget(false, false, true, false,
                -60f, 50f, 40f));
        assertNull(EdgeSwipeRules.closingTarget(false, false, false, false,
                -60f, 10f, 40f));
    }

    @Test
    public void openPanelsTakePriorityOverThePluginPage() {
        assertEquals(EdgeSwipeRules.CloseTarget.LEFT_PANEL,
                EdgeSwipeRules.closingTarget(true, false, true, false,
                        -60f, 10f, 40f));
        assertEquals(EdgeSwipeRules.CloseTarget.LEFT_PANEL,
                EdgeSwipeRules.closingTarget(true, true, true, true,
                        -60f, 10f, 40f));
        assertEquals(EdgeSwipeRules.CloseTarget.RIGHT_PANEL,
                EdgeSwipeRules.closingTarget(false, true, true, false,
                        60f, 10f, 40f));
        assertNull(EdgeSwipeRules.closingTarget(false, true, true, false,
                -60f, 10f, 40f));
        assertNull(EdgeSwipeRules.closingTarget(true, false, true, false,
                60f, 10f, 40f));
    }

    @Test
    public void panelAndPluginSwipeSwitchesAreIndependent() {
        assertEquals(EdgeSwipeRules.CloseTarget.PLUGIN_PAGE,
                EdgeSwipeRules.closingTarget(false, false, true,
                        false, true, false, -60f, 10f, 40f));
        assertNull(EdgeSwipeRules.closingTarget(false, false, true,
                true, false, false, -60f, 10f, 40f));
        assertEquals(EdgeSwipeRules.CloseTarget.LEFT_PANEL,
                EdgeSwipeRules.closingTarget(true, false, false,
                        true, false, false, -60f, 10f, 40f));
        assertNull(EdgeSwipeRules.closingTarget(true, false, true,
                false, true, false, -60f, 10f, 40f));
        assertNull(EdgeSwipeRules.closingTarget(false, true, true,
                false, true, false, 60f, 10f, 40f));
    }

    @Test
    public void pluginPageStillOpensTheLeftPanelFromTheLeftEdge() {
        assertEquals(EdgeSwipeRules.Side.LEFT,
                EdgeSwipeRules.pluginOpeningSide(false, false, true,
                        EDGE, DISTANCE, 10f, 400f, 80f, 402f));
        assertEquals(EdgeSwipeRules.Side.LEFT,
                EdgeSwipeRules.pluginOpeningSide(false, false, true,
                        EDGE, DISTANCE, 10f, 100f, 60f, 130f));
    }

    @Test
    public void pluginPageOpeningUsesTheSameEdgeAndDirectionGuards() {
        assertNull(EdgeSwipeRules.pluginOpeningSide(false, false, true,
                EDGE, DISTANCE, 25f, 100f, 100f, 100f));
        assertNull(EdgeSwipeRules.pluginOpeningSide(false, false, true,
                EDGE, DISTANCE, 10f, 100f, 49f, 100f));
        assertNull(EdgeSwipeRules.pluginOpeningSide(false, false, true,
                EDGE, DISTANCE, 10f, 100f, 0f, 100f));
        assertNull(EdgeSwipeRules.pluginOpeningSide(false, false, true,
                EDGE, DISTANCE, 10f, 100f, 10f, 200f));
        assertNull(EdgeSwipeRules.pluginOpeningSide(false, false, true,
                EDGE, DISTANCE, 422f, 100f, 352f, 100f));
    }

    @Test
    public void pluginPageOpeningNeedsNoOpenPanelAndPanelSwipeEnabled() {
        assertNull(EdgeSwipeRules.pluginOpeningSide(true, false, true,
                EDGE, DISTANCE, 10f, 400f, 80f, 402f));
        assertNull(EdgeSwipeRules.pluginOpeningSide(false, true, true,
                EDGE, DISTANCE, 10f, 400f, 80f, 402f));
        assertNull(EdgeSwipeRules.pluginOpeningSide(false, false, false,
                EDGE, DISTANCE, 10f, 400f, 80f, 402f));
    }

    @Test
    public void pluginClosesBeforeThePanelDistanceIsReached() {
        float panelDistance = 100f;
        float pluginDistance = 44f;
        assertEquals(EdgeSwipeRules.CloseTarget.PLUGIN_PAGE,
                EdgeSwipeRules.closingTarget(false, false, true,
                        true, true, false, -46f, 0f,
                        panelDistance, pluginDistance));
        assertNull(EdgeSwipeRules.closingTarget(false, false, true,
                true, true, false, -43f, 0f, panelDistance, pluginDistance));
        assertNull(EdgeSwipeRules.closingTarget(false, false, true,
                true, true, false, -46f, 40f, panelDistance, pluginDistance));
        assertEquals(EdgeSwipeRules.CloseTarget.LEFT_PANEL,
                EdgeSwipeRules.closingTarget(true, false, false,
                        true, true, false, -100f, 0f,
                        panelDistance, pluginDistance));
        assertNull(EdgeSwipeRules.closingTarget(true, false, false,
                true, true, false, -60f, 0f, panelDistance, pluginDistance));
    }
}
