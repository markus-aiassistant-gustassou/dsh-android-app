package dev.markus.dsh.notifications;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class NotificationReplyRulesTest {

    @Test
    public void repliesApplyToQuestionPlanAndTurnOnly() {
        assertTrue(NotificationRules.hasReplyAction(NotificationRules.KIND_QUESTION));
        assertTrue(NotificationRules.hasReplyAction(NotificationRules.KIND_PLAN));
        assertTrue(NotificationRules.hasReplyAction(NotificationRules.KIND_TURN));
        assertFalse(NotificationRules.hasReplyAction(NotificationRules.KIND_APPROVAL));
        assertFalse(NotificationRules.hasReplyAction("desconhecido"));
        assertFalse(NotificationRules.hasReplyAction(null));
    }

    @Test
    public void approvalQuickActionsStayUnchanged() {
        assertTrue(NotificationRules.hasApprovalActions(NotificationRules.KIND_APPROVAL));
        assertFalse(NotificationRules.hasApprovalActions(NotificationRules.KIND_QUESTION));
        assertFalse(NotificationRules.hasApprovalActions(NotificationRules.KIND_PLAN));
        assertFalse(NotificationRules.hasApprovalActions(NotificationRules.KIND_TURN));
    }
}
