package dev.markus.dsh.notifications;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;




public class NotificationRulesTest {

    @Test
    public void downloadSavedUsesItsOwnChannelAndId() {
        assertEquals("dsh_downloads", NotificationRules.CHANNEL_DOWNLOAD);
    }

    @Test
    public void serviceTimeoutUsesItsOwnAlertChannel() {
        assertEquals("dsh_servico_avisos", NotificationRules.CHANNEL_SERVICE_ALERTS);
        assertFalse(NotificationRules.CHANNEL_SERVICE
                .equals(NotificationRules.CHANNEL_SERVICE_ALERTS));
    }

    @Test
    public void downloadIdsCycleInsideReservedRange() {
        Set<Integer> seen = new HashSet<>();
        int first = NotificationRules.nextDownloadId();
        assertTrue(first >= 1100 && first <= 1199);
        seen.add(first);
        for (int index = 1; index < 100; index++) {
            int id = NotificationRules.nextDownloadId();
            assertTrue(id >= 1100 && id <= 1199);
            assertTrue(seen.add(id));
        }
        assertEquals(first, NotificationRules.nextDownloadId());
    }

    @Test
    public void attentionKindsUseAttentionChannel() {
        assertEquals(NotificationRules.CHANNEL_ATTENTION,
                NotificationRules.channelFor(NotificationRules.KIND_APPROVAL));
        assertEquals(NotificationRules.CHANNEL_ATTENTION,
                NotificationRules.channelFor(NotificationRules.KIND_QUESTION));
        assertEquals(NotificationRules.CHANNEL_ATTENTION,
                NotificationRules.channelFor(NotificationRules.KIND_PLAN));
    }

    @Test
    public void turnUsesMessagesChannel() {
        assertEquals(NotificationRules.CHANNEL_MESSAGES,
                NotificationRules.channelFor(NotificationRules.KIND_TURN));
    }

    @Test
    public void shouldNotifyRespectsEachPreference() {
        assertTrue(NotificationRules.shouldNotify(
                NotificationRules.KIND_APPROVAL, true, false, false, false));
        assertTrue(NotificationRules.shouldNotify(
                NotificationRules.KIND_QUESTION, false, true, false, false));
        assertTrue(NotificationRules.shouldNotify(
                NotificationRules.KIND_PLAN, false, false, true, false));
        assertTrue(NotificationRules.shouldNotify(
                NotificationRules.KIND_TURN, false, false, false, true));
        assertFalse(NotificationRules.shouldNotify(
                NotificationRules.KIND_APPROVAL, false, true, true, true));
        assertFalse(NotificationRules.shouldNotify(
                NotificationRules.KIND_TURN, true, true, true, false));
        assertFalse(NotificationRules.shouldNotify(
                "desconhecido", true, true, true, true));
    }

    @Test
    public void compactJoinsWhitespaceAndTruncates() {
        assertEquals("uma frase curta",
                NotificationRules.compact("  uma\n\tfrase   curta  ", 80));
        assertEquals("12345…", NotificationRules.compact("1234567890", 6));
        assertEquals("", NotificationRules.compact(null, 10));
    }

    @Test
    public void dedupeKeySeparatesKindsAndIds() {
        assertEquals("approval:abc",
                NotificationRules.dedupeKey(NotificationRules.KIND_APPROVAL, "abc"));
        assertFalse(NotificationRules.dedupeKey(NotificationRules.KIND_APPROVAL, "abc")
                .equals(NotificationRules.dedupeKey(NotificationRules.KIND_QUESTION, "abc")));
    }

    @Test
    public void pruneSeenKeepsRecentKeysAndDropsExpiredOnes() {
        Map<String, Long> seen = new HashMap<>();
        seen.put("old", 100L);
        seen.put("edge", 201L);
        seen.put("recent", 250L);
        NotificationRules.pruneSeen(seen, 300L, 100L);
        assertFalse(seen.containsKey("old"));
        assertTrue(seen.containsKey("edge"));
        assertTrue(seen.containsKey("recent"));
    }

    @Test
    public void notificationIdsAreStable() {
        assertEquals(NotificationRules.ID_APPROVAL,
                NotificationRules.notificationId(NotificationRules.KIND_APPROVAL));
        assertEquals(NotificationRules.ID_QUESTION,
                NotificationRules.notificationId(NotificationRules.KIND_QUESTION));
        assertEquals(NotificationRules.ID_PLAN,
                NotificationRules.notificationId(NotificationRules.KIND_PLAN));
        assertEquals(NotificationRules.ID_TURN,
                NotificationRules.notificationId(NotificationRules.KIND_TURN));
    }

    @Test
    public void onlyApprovalHasQuickActions() {
        assertTrue(NotificationRules.hasApprovalActions(NotificationRules.KIND_APPROVAL));
        assertFalse(NotificationRules.hasApprovalActions(NotificationRules.KIND_QUESTION));
        assertFalse(NotificationRules.hasApprovalActions(NotificationRules.KIND_PLAN));
        assertFalse(NotificationRules.hasApprovalActions(NotificationRules.KIND_TURN));
    }

    @Test
    public void approvalDecisionMapsToCardButtonIndex() {
        assertEquals(1, NotificationRules.approvalButtonIndex(NotificationRules.DECISION_ALLOW));
        assertEquals(0, NotificationRules.approvalButtonIndex(NotificationRules.DECISION_REJECT));
        assertEquals(-1, NotificationRules.approvalButtonIndex("outra"));
        assertEquals(-1, NotificationRules.approvalButtonIndex(null));
    }

    @Test
    public void smartBackgroundKeepsServiceOnlyWhileTheSessionIsActive() {
        // Último parâmetro: appVisible. Em segundo plano (false), a regra
        // inteligente continua valendo como antes.
        assertTrue(NotificationRules.shouldKeepService(
                true, true, true, false, false, false));
        assertTrue(NotificationRules.shouldKeepService(
                true, true, true, false, true, false));
        assertTrue(NotificationRules.shouldKeepService(
                true, true, true, true, true, false));
        assertFalse(NotificationRules.shouldKeepService(
                true, true, true, true, false, false));
        assertFalse(NotificationRules.shouldKeepService(
                false, true, true, false, true, false));
        assertFalse(NotificationRules.shouldKeepService(
                true, false, true, false, true, false));
        assertFalse(NotificationRules.shouldKeepService(
                true, true, false, false, true, false));
        assertFalse(NotificationRules.shouldKeepService(
                true, false, true, true, true, false));
    }

    @Test
    public void visibleAppNeverKeepsBackgroundService() {
        // Com o app visível, o serviço em primeiro plano para mesmo com a
        // sessão ativa, para não gastar a cota dataSync de 6h em 24h.
        assertFalse(NotificationRules.shouldKeepService(
                true, true, true, false, false, true));
        assertFalse(NotificationRules.shouldKeepService(
                true, true, true, false, true, true));
        assertFalse(NotificationRules.shouldKeepService(
                true, true, true, true, true, true));
        assertFalse(NotificationRules.shouldKeepService(
                true, true, true, true, false, true));
        assertTrue(NotificationRules.shouldKeepService(
                true, true, true, true, true, false));
    }

    @Test
    public void backgroundForegroundServiceFailureKeepsWebViewRunningOnlyInActiveSmartMode() {
        // App em primeiro plano ou serviço ativo: nunca pausa.
        assertFalse(NotificationRules.shouldPauseWebViewInBackground(
                true, false, true, false));
        assertFalse(NotificationRules.shouldPauseWebViewInBackground(
                true, true, true, true));
        assertFalse(NotificationRules.shouldPauseWebViewInBackground(
                false, true, true, true));
        // Segundo plano sem serviço e modo inteligente inativo: pausa.
        assertTrue(NotificationRules.shouldPauseWebViewInBackground(
                false, false, true, false));
        // Modo inteligente com sessão ativa: o Android 12+ pode bloquear o
        // start em segundo plano; manter o WebView evita perder o turno.
        assertFalse(NotificationRules.shouldPauseWebViewInBackground(
                false, false, true, true));
        // Modo comum sem serviço em segundo plano: pausa.
        assertTrue(NotificationRules.shouldPauseWebViewInBackground(
                false, false, false, true));
        assertTrue(NotificationRules.shouldPauseWebViewInBackground(
                false, false, false, false));
    }

    @Test
    public void turnTitleUsesChatNameWhenPresent() {
        assertEquals("Plano de estudos 2027",
                NotificationRules.titleWithChat(
                        NotificationRules.KIND_TURN, "Plano de estudos 2027", "O DSH terminou"));
    }

    @Test
    public void turnTitleFallsBackWithoutChatName() {
        assertEquals("O DSH terminou",
                NotificationRules.titleWithChat(
                        NotificationRules.KIND_TURN, null, "O DSH terminou"));
        assertEquals("O DSH terminou",
                NotificationRules.titleWithChat(
                        NotificationRules.KIND_TURN, "   ", "O DSH terminou"));
    }

    @Test
    public void otherKindsKeepTheirTitleEvenWithChatName() {
        assertEquals("O DSH pede autorização",
                NotificationRules.titleWithChat(
                        NotificationRules.KIND_APPROVAL, "Plano de estudos 2027",
                        "O DSH pede autorização"));
    }

    @Test
    public void turnTitleCompactsLongChatName() {
        String longName = "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"
                + "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa";
        String title = NotificationRules.titleWithChat(
                NotificationRules.KIND_TURN, longName, "reserva");
        assertEquals(80, title.length());
        assertTrue(title.endsWith("…"));
        assertTrue(title.startsWith("aaaaaaaaaa"));
    }

    @Test
    public void screenOffLocksRequireAllConditionsAndAnActiveSession() {
        for (int mask = 0; mask < 16; mask++) {
            boolean notifications = (mask & 1) != 0;
            boolean background = (mask & 2) != 0;
            boolean screenOff = (mask & 4) != 0;
            boolean active = (mask & 8) != 0;
            boolean expected = notifications && background && screenOff && active;
            assertEquals("mask=" + mask, expected,
                    NotificationRules.shouldHoldScreenOffLocks(
                            notifications, background, screenOff, active));
        }
    }

    @Test
    public void quickActionsHideOnlyWhenOptedInAndLockIsActive() {
        assertTrue(NotificationRules.shouldAttachQuickActions(true, false, false));
        assertTrue(NotificationRules.shouldAttachQuickActions(true, true, false));
        assertTrue(NotificationRules.shouldAttachQuickActions(true, false, true));
        assertFalse(NotificationRules.shouldAttachQuickActions(true, true, true));
        assertFalse(NotificationRules.shouldAttachQuickActions(false, false, false));
        assertFalse(NotificationRules.shouldAttachQuickActions(false, true, true));
    }

    @Test
    public void visibleScreenSuppressesOnlyWhenUnlockedAndInteractive() {
        // App visível, tela acesa e aparelho desbloqueado: já está aberto.
        assertTrue(NotificationRules.shouldSuppressWhileVisible(true, true, false));
        // Tela acesa sobre o app, mas bloqueada: o aviso precisa aparecer.
        assertFalse(NotificationRules.shouldSuppressWhileVisible(true, true, true));
        assertFalse(NotificationRules.shouldSuppressWhileVisible(true, false, false));
        assertFalse(NotificationRules.shouldSuppressWhileVisible(false, true, false));
        assertFalse(NotificationRules.shouldSuppressWhileVisible(false, false, true));
    }

    @Test
    public void lockRenewDelayIsHalfOfTheLockTimeout() {
        assertEquals(1_800_000L, NotificationRules.lockRenewDelayMs(3_600_000L));
        assertEquals(0L, NotificationRules.lockRenewDelayMs(0L));
        assertEquals(0L, NotificationRules.lockRenewDelayMs(-1L));
    }

    @Test
    public void pendingReplyFreshOnlyInsideTheRetentionWindow() {
        long ttl = NotificationRules.PENDING_REPLY_TTL_MS;
        assertTrue(NotificationRules.isPendingReplyFresh(1000L, 1000L));
        assertTrue(NotificationRules.isPendingReplyFresh(1000L, 1000L + ttl));
        assertFalse(NotificationRules.isPendingReplyFresh(1000L, 1000L + ttl + 1));
        assertFalse(NotificationRules.isPendingReplyFresh(0L, 1000L));
        assertFalse(NotificationRules.isPendingReplyFresh(2000L, 1000L));
    }
}
