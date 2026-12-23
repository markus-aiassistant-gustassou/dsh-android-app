package dev.markus.dsh.sidebar;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class FloatingBarRulesTest {

    private static final float EPSILON = 0.01f;

    @Test
    public void snapToLongEdgeInPortraitChoosesNearestSide() {
        float[] left = FloatingBarRules.snapToLongEdge(100f, 700f, 48f, 48f, 400f, 800f, 0f, 0f);
        assertEquals(24f, left[0], EPSILON);
        assertEquals(700f, left[1], EPSILON);

        float[] right = FloatingBarRules.snapToLongEdge(300f, 790f, 48f, 48f, 400f, 800f, 0f, 0f);
        assertEquals(376f, right[0], EPSILON);
        assertEquals(776f, right[1], EPSILON);
    }

    @Test
    public void snapExactHalfChoosesSecondEdge() {
        float[] snapped = FloatingBarRules.snapToLongEdge(200f, 400f, 48f, 48f, 400f, 800f, 0f, 0f);
        assertEquals(376f, snapped[0], EPSILON);
    }

    @Test
    public void snapRespectsTopAndBottomInsets() {
        float[] top = FloatingBarRules.snapToLongEdge(100f, 10f, 48f, 48f, 400f, 800f, 30f, 20f);
        assertEquals(54f, top[1], EPSILON);
        float[] bottom = FloatingBarRules.snapToLongEdge(100f, 790f, 48f, 48f, 400f, 800f, 30f, 20f);
        assertEquals(756f, bottom[1], EPSILON);
    }

    @Test
    public void snapToLongEdgeInLandscapeChoosesTopOrBottom() {
        float[] top = FloatingBarRules.snapToLongEdge(700f, 100f, 48f, 48f, 800f, 400f, 0f, 0f);
        assertEquals(700f, top[0], EPSILON);
        assertEquals(24f, top[1], EPSILON);

        float[] bottom = FloatingBarRules.snapToLongEdge(700f, 300f, 48f, 48f, 800f, 400f, 0f, 0f);
        assertEquals(376f, bottom[1], EPSILON);
    }

    @Test
    public void snapDegenerateContainerCentersTheView() {
        float[] snapped = FloatingBarRules.snapToLongEdge(10f, 10f, 500f, 900f, 400f, 800f, 0f, 0f);
        assertEquals(200f, snapped[0], EPSILON);
        assertEquals(400f, snapped[1], EPSILON);
    }

    @Test
    public void clampVelocityKeepsSmallVelocityIntact() {
        float[] clamped = FloatingBarRules.clampVelocity(100f, -50f);
        assertEquals(100f, clamped[0], EPSILON);
        assertEquals(-50f, clamped[1], EPSILON);
    }

    @Test
    public void clampVelocityScalesLargeVelocityPreservingDirection() {
        float[] clamped = FloatingBarRules.clampVelocity(3000f, 4000f);
        assertEquals(2400f, clamped[0], EPSILON);
        assertEquals(3200f, clamped[1], EPSILON);
    }

    @Test
    public void clampVelocityKeepsZeroAndHonoursCustomMax() {
        float[] zero = FloatingBarRules.clampVelocity(0f, 0f);
        assertEquals(0f, zero[0], EPSILON);
        assertEquals(0f, zero[1], EPSILON);

        float[] clamped = FloatingBarRules.clampVelocity(1000f, 0f, 500f);
        assertEquals(500f, clamped[0], EPSILON);
        assertEquals(0f, clamped[1], EPSILON);
    }

    @Test
    public void expandedAndBallKeepTheSameCenter() {
        float[] expanded = FloatingBarRules.expandedTopLeftFromBall(
                176f, 376f, 48f, 56f, 300f, 344f, 500f);
        assertEquals(172f, expanded[0], EPSILON);
        assertEquals(250f, expanded[1], EPSILON);

        float[] ball = FloatingBarRules.ballTopLeftFromExpanded(
                expanded[0], expanded[1], 56f, 300f, 48f, 352f, 752f);
        assertEquals(176f, ball[0], EPSILON);
        assertEquals(376f, ball[1], EPSILON);
    }

    @Test
    public void expandedTopLeftClampsAtTheCorner() {
        float[] expanded = FloatingBarRules.expandedTopLeftFromBall(
                0f, 0f, 48f, 56f, 300f, 344f, 500f);
        assertEquals(0f, expanded[0], EPSILON);
        assertEquals(0f, expanded[1], EPSILON);
    }

    @Test
    public void clampCenterKeepsViewInsideInsets() {
        float[] clamped = FloatingBarRules.clampCenter(10f, 790f, 48f, 48f, 400f, 800f, 30f, 20f);
        assertEquals(24f, clamped[0], EPSILON);
        assertEquals(756f, clamped[1], EPSILON);
    }

    @Test
    public void ratioRoundTripsAndClamps() {
        assertEquals(0.25f, FloatingBarRules.ratioForCenter(100f, 400f), EPSILON);
        assertEquals(100f, FloatingBarRules.centerForRatio(0.25f, 400f, 48f), EPSILON);
        assertEquals(376f, FloatingBarRules.centerForRatio(1.2f, 400f, 48f), EPSILON);
        assertEquals(200f, FloatingBarRules.centerForRatio(Float.NaN, 400f, 48f), EPSILON);
    }
}
