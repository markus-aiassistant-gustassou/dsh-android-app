package dev.markus.dsh.sidebar;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.List;

import org.junit.Test;

public class SideBarLayoutTest {

    private static final List<String> SLOTS = Arrays.asList(
            "reload", "mute", "gear", "empty", "empty", "empty");

    @Test
    public void barHeightFollowsSlotsAndContentLimit() {
        assertEquals(400, SideBarLayout.barHeightPx(6, 0, 1f));
        assertEquals(300, SideBarLayout.barHeightPx(6, 300, 1f));
        assertEquals(176, SideBarLayout.barHeightPx(2, 0, 1f));
    }

    @Test
    public void slotHeightIsClampedBetweenMinimumAndMaximum() {
        assertEquals(56, SideBarLayout.slotHeight(400, 6, 1f));
        assertEquals(32, SideBarLayout.slotHeight(200, 6, 1f));
        assertEquals(56, SideBarLayout.slotHeight(1000, 6, 1f));
    }

    @Test
    public void slotCenterStacksAboveAndBelowArrow() {
        assertEquals(36, SideBarLayout.slotCenter(0, 400, SLOTS, 3, 1f));
        assertEquals(148, SideBarLayout.slotCenter(2, 400, SLOTS, 3, 1f));
        assertEquals(252, SideBarLayout.slotCenter(3, 400, SLOTS, 3, 1f));
    }

    @Test
    public void targetIndexPicksNearestSlot() {
        assertEquals(2, SideBarLayout.targetIndex(148, 400, SLOTS, 3, 1f));
        assertEquals(3, SideBarLayout.targetIndex(252, 400, SLOTS, 3, 1f));
        assertEquals(0, SideBarLayout.targetIndex(0, 400, SLOTS, 3, 1f));
    }

    @Test
    public void topLandscapeNeedsOptionLandscapeAndNonFloating() {
        assertTrue(SideBarLayout.topLandscape(true, false, true));
        assertFalse(SideBarLayout.topLandscape(false, false, true));
        assertFalse(SideBarLayout.topLandscape(true, false, false));
        assertFalse(SideBarLayout.topLandscape(true, true, true));
    }

    @Test
    public void barLengthUsesTheSameSlotFormulaAsBarHeight() {
        assertEquals(400, SideBarLayout.barLengthPx(6, 0, 1f));
        assertEquals(300, SideBarLayout.barLengthPx(6, 300, 1f));
        assertEquals(176, SideBarLayout.barLengthPx(2, 0, 1f));
    }

    @Test
    public void slotCenterXStacksLeftAndRightOfArrow() {
        assertEquals(36, SideBarLayout.slotCenterX(0, 400, SLOTS, 3, 1f));
        assertEquals(148, SideBarLayout.slotCenterX(2, 400, SLOTS, 3, 1f));
        assertEquals(252, SideBarLayout.slotCenterX(3, 400, SLOTS, 3, 1f));
    }
}
