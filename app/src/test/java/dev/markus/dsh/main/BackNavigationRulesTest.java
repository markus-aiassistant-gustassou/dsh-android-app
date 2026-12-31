package dev.markus.dsh.main;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class BackNavigationRulesTest {

    @Test
    public void closesOpenLeftPanelWhenOptionEnabled() {
        assertEquals(BackNavigationRules.Action.CLOSE_LEFT_PANEL,
                BackNavigationRules.decide(false, true, true, false, false, false, true, false, false, false));
    }

    @Test
    public void closesOpenRightPanelWhenLeftIsClosed() {
        assertEquals(BackNavigationRules.Action.CLOSE_RIGHT_PANEL,
                BackNavigationRules.decide(false, true, false, true, false, false, true, false, false, false));
    }

    @Test
    public void doesNotClosePanelWhenOptionDisabled() {
        assertEquals(BackNavigationRules.Action.WEB_BACK,
                BackNavigationRules.decide(false, false, true, true, false, false, true, false, false, false));
    }

    @Test
    public void webBackTakesPriorityOverFinish() {
        assertEquals(BackNavigationRules.Action.WEB_BACK,
                BackNavigationRules.decide(false, true, false, false, false, false, true, false, false, false));
    }

    @Test
    public void finishesWhenThereIsNoPanelAndNoWebHistory() {
        assertEquals(BackNavigationRules.Action.FINISH,
                BackNavigationRules.decide(false, true, false, false, false, false, false, false, false, false));
    }

    @Test
    public void hiddenSidebarNeverConsumesBack() {
        assertEquals(BackNavigationRules.Action.WEB_BACK,
                BackNavigationRules.decide(false, true, false, false, false, false, true, false, false, false));
        assertEquals(BackNavigationRules.Action.FINISH,
                BackNavigationRules.decide(false, true, false, false, false, false, false, false, false, false));
    }

    @Test
    public void pageBackReturnsToParentBeforeWebHistory() {
        assertEquals(BackNavigationRules.Action.PAGE_BACK,
                BackNavigationRules.decide(false, false, false, false, false, true, true, false, false, false));
    }

    @Test
    public void pageBackTakesPriorityOverFinish() {
        assertEquals(BackNavigationRules.Action.PAGE_BACK,
                BackNavigationRules.decide(false, false, false, false, false, true, false, false, false, false));
    }

    @Test
    public void closesOpenPanelBeforePageBackWhenOptionEnabled() {
        assertEquals(BackNavigationRules.Action.CLOSE_LEFT_PANEL,
                BackNavigationRules.decide(false, true, true, false, false, true, true, false, false, false));
        assertEquals(BackNavigationRules.Action.CLOSE_RIGHT_PANEL,
                BackNavigationRules.decide(false, true, false, true, false, true, true, false, false, false));
    }

    @Test
    public void pageBackWorksWithPanelClosingDisabled() {
        assertEquals(BackNavigationRules.Action.PAGE_BACK,
                BackNavigationRules.decide(false, false, true, true, false, true, true, false, false, false));
    }

    @Test
    public void closesSidebarSubagentChatEvenWhenPanelOptionDisabled() {
        assertEquals(BackNavigationRules.Action.CLOSE_RIGHT_PANEL,
                BackNavigationRules.decide(false, false, false, true, true, false, false, false, false, false));
    }

    @Test
    public void sidebarChatTakesPriorityOverPageBackAndWebHistory() {
        assertEquals(BackNavigationRules.Action.CLOSE_RIGHT_PANEL,
                BackNavigationRules.decide(false, false, false, true, true, true, true, false, false, false));
    }

    @Test
    public void sidebarChatWithoutOpenRightPanelDoesNotConsumeBack() {
        assertEquals(BackNavigationRules.Action.FINISH,
                BackNavigationRules.decide(false, false, false, false, true, false, false, false, false, false));
    }

    @Test
    public void sidebarChatClosesLeftDrawerFirstWhenBothPanelsAreOpen() {
        assertEquals(BackNavigationRules.Action.CLOSE_LEFT_PANEL,
                BackNavigationRules.decide(false, false, true, true, true, false, false, false, false, false));
        assertEquals(BackNavigationRules.Action.CLOSE_LEFT_PANEL,
                BackNavigationRules.decide(false, false, true, true, true, true, true, false, false, false));
    }

    @Test
    public void tableFullscreenClosesBeforeEverythingElse() {
        assertEquals(BackNavigationRules.Action.CLOSE_TABLE_FULLSCREEN,
                BackNavigationRules.decide(true, true, true, true, true, true, true, true, true, true));
        assertEquals(BackNavigationRules.Action.CLOSE_TABLE_FULLSCREEN,
                BackNavigationRules.decide(true, false, false, false, false, false, false, true, true, true));
    }

    @Test
    public void settingsWithPreviousSessionReturnsToSession() {
        assertEquals(BackNavigationRules.Action.RETURN_TO_SESSION,
                BackNavigationRules.decide(false, false, false, false, false, false, false, true, false, true));
        assertEquals(BackNavigationRules.Action.RETURN_TO_SESSION,
                BackNavigationRules.decide(false, true, true, true, false, true, true, true, false, true));
    }

    @Test
    public void settingsWithoutPreviousSessionFinishes() {
        assertEquals(BackNavigationRules.Action.FINISH,
                BackNavigationRules.decide(false, false, false, false, false, true, true, true, false, false));
    }

    @Test
    public void pluginPageWithPreviousSessionReturnsToSessionBeforePageBack() {
        assertEquals(BackNavigationRules.Action.RETURN_TO_SESSION,
                BackNavigationRules.decide(false, false, false, false, false, true, true, false, true, true));
        assertEquals(BackNavigationRules.Action.RETURN_TO_SESSION,
                BackNavigationRules.decide(false, false, false, false, false, true, false, false, true, true));
    }

    @Test
    public void pluginPageWithoutPreviousSessionFinishes() {
        assertEquals(BackNavigationRules.Action.FINISH,
                BackNavigationRules.decide(false, false, false, false, false, true, true, false, true, false));
    }

    @Test
    public void rightPanelTabWithPreviousSessionReturnsToSessionWhenPanelOptionDisabled() {
        assertEquals(BackNavigationRules.Action.RETURN_TO_SESSION,
                BackNavigationRules.decide(false, false, false, true, false, false, true, false, false, true));
    }

    @Test
    public void rightPanelTabWithoutPreviousSessionFallsThrough() {
        assertEquals(BackNavigationRules.Action.PAGE_BACK,
                BackNavigationRules.decide(false, false, false, true, false, true, true, false, false, false));
        assertEquals(BackNavigationRules.Action.WEB_BACK,
                BackNavigationRules.decide(false, false, false, true, false, false, true, false, false, false));
    }

    @Test
    public void sidebarChatClosesBeforeReturningToSessionFromPluginPage() {
        assertEquals(BackNavigationRules.Action.CLOSE_RIGHT_PANEL,
                BackNavigationRules.decide(false, false, false, true, true, true, true, false, true, true));
    }

    @Test
    public void panelClosingOptionClosesDrawerBeforeReturningToSessionFromPluginPage() {
        assertEquals(BackNavigationRules.Action.CLOSE_LEFT_PANEL,
                BackNavigationRules.decide(false, true, true, false, false, false, true, false, true, true));
    }

    @Test
    public void previousSessionAloneDoesNotConsumeBackOnConversation() {
        assertEquals(BackNavigationRules.Action.PAGE_BACK,
                BackNavigationRules.decide(false, false, false, false, false, true, true, false, false, true));
        assertEquals(BackNavigationRules.Action.FINISH,
                BackNavigationRules.decide(false, false, false, false, false, false, false, false, false, true));
    }

    @Test
    public void browserBackComesAfterPageBackAndBeforeWebBack() {
        assertEquals(BackNavigationRules.Action.BROWSER_BACK,
                BackNavigationRules.decide(false, false, false, false, false,
                        false, true, true, false, false, false));
        assertEquals(BackNavigationRules.Action.PAGE_BACK,
                BackNavigationRules.decide(false, false, false, false, false,
                        true, true, true, false, false, false));
        assertEquals(BackNavigationRules.Action.WEB_BACK,
                BackNavigationRules.decide(false, false, false, false, false,
                        false, false, true, false, false, false));
    }

    @Test
    public void overlaysAndPanelsCloseBeforeEmbeddedBrowserBack() {
        assertEquals(BackNavigationRules.Action.CLOSE_TABLE_FULLSCREEN,
                BackNavigationRules.decide(true, false, false, false, false,
                        false, true, true, false, false, false));
        assertEquals(BackNavigationRules.Action.RETURN_TO_SESSION,
                BackNavigationRules.decide(false, false, false, false, false,
                        false, true, true, true, false, true));
        assertEquals(BackNavigationRules.Action.CLOSE_RIGHT_PANEL,
                BackNavigationRules.decide(false, true, false, true, false,
                        false, true, true, false, false, false));
        assertEquals(BackNavigationRules.Action.RETURN_TO_SESSION,
                BackNavigationRules.decide(false, false, false, true, false,
                        false, true, true, false, false, true));
    }
}
