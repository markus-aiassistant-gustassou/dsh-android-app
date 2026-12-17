package dev.markus.dsh.sidebar;

import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class SideBarDragRulesTest {

    @Test
    public void hideSwipeDependsOnTheSideAndTheThreshold() {
        // barra à direita: arrastar para a direita esconde
        assertTrue(SideBarDragRules.isHideSwipe(false, 30f, 0f, 24));
        assertFalse(SideBarDragRules.isHideSwipe(false, -30f, 0f, 24));
        assertFalse(SideBarDragRules.isHideSwipe(false, 10f, 0f, 24));
        // barra à esquerda: espelho
        assertTrue(SideBarDragRules.isHideSwipe(true, -30f, 0f, 24));
        assertFalse(SideBarDragRules.isHideSwipe(true, 30f, 0f, 24));
        // movimento mais vertical que horizontal não esconde
        assertFalse(SideBarDragRules.isHideSwipe(false, 30f, 40f, 24));
    }

    @Test
    public void tapIsShortInBothAxes() {
        assertTrue(SideBarDragRules.isTap(5f, -8f, 24));
        assertFalse(SideBarDragRules.isTap(30f, 0f, 24));
        assertFalse(SideBarDragRules.isTap(0f, 30f, 24));
    }

    @Test
    public void handleOpensOnTapAlwaysAndOnDragOnlyWhenDragIsOn() {
        assertTrue(SideBarDragRules.shouldOpenHandle(true, 200f, 0f, 24));
        assertTrue(SideBarDragRules.shouldOpenHandle(true, 5f, 0f, 24));
        assertTrue(SideBarDragRules.shouldOpenHandle(false, 5f, 0f, 24));
        assertFalse(SideBarDragRules.shouldOpenHandle(false, 80f, 0f, 24));
        assertFalse(SideBarDragRules.shouldOpenHandle(false, 0f, 80f, 24));
    }

    @Test
    public void arrowHideSwipeAcceptsBothHorizontalSides() {
        assertTrue(SideBarDragRules.isArrowHideSwipe(30f, 0f, 16));
        assertTrue(SideBarDragRules.isArrowHideSwipe(-30f, 0f, 16));
        assertFalse(SideBarDragRules.isArrowHideSwipe(10f, 0f, 16));
        assertFalse(SideBarDragRules.isArrowHideSwipe(-10f, 0f, 16));
        assertFalse(SideBarDragRules.isArrowHideSwipe(30f, 40f, 16));
        assertFalse(SideBarDragRules.isArrowHideSwipe(0f, 30f, 16));
    }

    @Test
    public void handleStaysAtTheBaseMarginWhenDragIsOff() {
        assertEquals(18, SideBarDragRules.handleEdgeMarginPx(
                false, 18, 72, 12, 84));
    }

    @Test
    public void handleUsesTheSafeMinimumWhenTheSystemReportsNoGestureInset() {
        assertEquals(84, SideBarDragRules.handleEdgeMarginPx(
                true, 18, 0, 12, 84));
        assertEquals(84, SideBarDragRules.handleEdgeMarginPx(
                true, 18, -24, 12, 84));
    }

    @Test
    public void handleMovesPastTheSystemGestureInsetWithAGap() {
        // faixa de 72 px mais 12 px de folga ainda cabe no mínimo de 84 px
        assertEquals(84, SideBarDragRules.handleEdgeMarginPx(
                true, 18, 72, 12, 84));
        // faixa maior que o mínimo: a margem acompanha a faixa do sistema
        assertEquals(132, SideBarDragRules.handleEdgeMarginPx(
                true, 18, 120, 12, 84));
    }
}
