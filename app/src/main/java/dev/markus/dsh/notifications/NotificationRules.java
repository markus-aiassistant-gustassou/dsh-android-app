package dev.markus.dsh.notifications;

import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;


/**
 * Regras puras dos avisos, sem dependência do Android.
 *
 * Os nomes dos tipos vêm do script injetado na página do DSH. Manter a
 * classificação aqui permite testar a decisão sem abrir o WebView.
 */
public final class NotificationRules {

    static final String KIND_APPROVAL = "approval";
    static final String KIND_QUESTION = "question";
    static final String KIND_PLAN = "plan";
    static final String KIND_TURN = "turn";

    static final String DECISION_ALLOW = "allow";
    static final String DECISION_REJECT = "reject";
    static final String REMOTE_INPUT_KEY = "dsh_reply_text";

    static final String CHANNEL_ATTENTION = "dsh_atencao";
    static final String CHANNEL_MESSAGES = "dsh_mensagens";
    static final String CHANNEL_SERVICE = "dsh_servico";
    static final String CHANNEL_SERVICE_ALERTS = "dsh_servico_avisos";
    static final String CHANNEL_UPDATE = "dsh_atualizacoes";
    static final String CHANNEL_DOWNLOAD = "dsh_downloads";

    static final int ID_APPROVAL = 1001;
    static final int ID_QUESTION = 1002;
    static final int ID_PLAN = 1003;
    static final int ID_TURN = 1004;
    static final int ID_ACTION_FAILED = 1005;
    static final int ID_UPDATE = 1006;
    static final int ID_DOWNLOAD_FIRST = 1100;
    static final int ID_DOWNLOAD_LAST = 1199;
    static final int ID_SERVICE = 2001;
    static final int ID_SERVICE_TIMEOUT = 2002;

    private static final AtomicInteger NEXT_DOWNLOAD_ID =
            new AtomicInteger(ID_DOWNLOAD_FIRST);

    public static final long PENDING_REPLY_TTL_MS = 5L * 60L * 1000L;

    private NotificationRules() {
    }

    /**
     * Cada download terminado ganha seu próprio aviso. A faixa reservada tem
     * cem lugares; ao fechar o ciclo, o aviso mais antigo é substituído.
     */
    static int nextDownloadId() {
        return NEXT_DOWNLOAD_ID.getAndUpdate(previous ->
                previous >= ID_DOWNLOAD_LAST ? ID_DOWNLOAD_FIRST : previous + 1);
    }

    static boolean isKnownKind(String kind) {
        return KIND_APPROVAL.equals(kind)
                || KIND_QUESTION.equals(kind)
                || KIND_PLAN.equals(kind)
                || KIND_TURN.equals(kind);
    }

    static boolean isAttention(String kind) {
        return KIND_APPROVAL.equals(kind)
                || KIND_QUESTION.equals(kind)
                || KIND_PLAN.equals(kind);
    }

    static boolean hasApprovalActions(String kind) {
        return KIND_APPROVAL.equals(kind);
    }

    public static boolean hasReplyAction(String kind) {
        return KIND_QUESTION.equals(kind)
                || KIND_PLAN.equals(kind)
                || KIND_TURN.equals(kind);
    }

    public static boolean isPendingReplyFresh(long savedAtMs, long nowMs) {
        return savedAtMs > 0L && nowMs >= savedAtMs
                && nowMs - savedAtMs <= PENDING_REPLY_TTL_MS;
    }

    /**
     * O cartão do DSH mostra Rejeitar primeiro e Permitir depois.
     */
    public static int approvalButtonIndex(String decision) {
        if (DECISION_REJECT.equals(decision)) {
            return 0;
        }
        if (DECISION_ALLOW.equals(decision)) {
            return 1;
        }
        return -1;
    }

    /**
     * Com o app visível e a tela acesa, o aviso é suprimido porque a pessoa
     * já está vendo a página. Com o aparelho bloqueado, a tela acesa sobre o
     * app não mostra a página, então o aviso precisa aparecer.
     */
    static boolean shouldSuppressWhileVisible(boolean appVisible,
                                                boolean screenOn,
                                                boolean deviceLocked) {
        return appVisible && screenOn && !deviceLocked;
    }

    static boolean shouldNotify(String kind, boolean approvalEnabled,
                                boolean questionEnabled, boolean planEnabled,
                                boolean turnEnabled) {
        if (KIND_APPROVAL.equals(kind)) {
            return approvalEnabled;
        }
        if (KIND_QUESTION.equals(kind)) {
            return questionEnabled;
        }
        if (KIND_PLAN.equals(kind)) {
            return planEnabled;
        }
        if (KIND_TURN.equals(kind)) {
            return turnEnabled;
        }
        return false;
    }

    static boolean shouldAttachQuickActions(boolean actionsEnabled,
                                            boolean appLockActive,
                                            boolean hideWhenLocked) {
        return actionsEnabled && !(hideWhenLocked && appLockActive);
    }

    /**
     * No fim de turno, o nome do chat vira o título quando existe; os outros
     * tipos mantêm o título de reserva mesmo com nome presente.
     */
    static String titleWithChat(String kind, String chatName, String fallbackTitle) {
        if (KIND_TURN.equals(kind)) {
            String name = compact(chatName, 80);
            if (!name.isEmpty()) {
                return name;
            }
        }
        return fallbackTitle;
    }

    static boolean shouldKeepService(boolean notificationsEnabled,
                                     boolean backgroundEnabled,
                                     boolean canPost,
                                     boolean smartEnabled,
                                     boolean sessionActive,
                                     boolean appVisible) {
        // Com o app visível, o serviço para: a cota de 6 horas em 24 horas do
        // tipo dataSync não pode ser gasta com a tela aberta.
        return notificationsEnabled && backgroundEnabled && canPost
                && !appVisible && (!smartEnabled || sessionActive);
    }

    static boolean shouldHoldScreenOffLocks(boolean notificationsEnabled,
                                            boolean backgroundEnabled,
                                            boolean screenOffEnabled,
                                            boolean sessionActive) {
        return notificationsEnabled && backgroundEnabled
                && screenOffEnabled && sessionActive;
    }

    /**
     * Os locks de tela desligada são renovados na metade do timeout: o
     * wake lock expira sozinho no prazo cheio, então renovar só no fim
     * deixaria uma janela sem lock; renovar no meio mantém a sessão
     * protegida sem segurar o lock além do necessário entre renovações.
     */
    static long lockRenewDelayMs(long timeoutMs) {
        return timeoutMs > 0L ? timeoutMs / 2L : 0L;
    }

    /**
     * Decide se o WebView deve ser pausado ao ir para segundo plano. O serviço
     * ativo segura o processo; em modo inteligente com sessão ativa, o Android
     * 12+ pode recusar o startForegroundService já em segundo plano, então
     * pausar o WebView por causa dessa recusa perderia o turno em andamento.
     */
    public static boolean shouldPauseWebViewInBackground(boolean appResumed,
                                                         boolean serviceStarted,
                                                         boolean smartEnabled,
                                                         boolean sessionActive) {
        if (appResumed || serviceStarted) {
            return false;
        }
        return !(smartEnabled && sessionActive);
    }

    static String channelFor(String kind) {
        return isAttention(kind) ? CHANNEL_ATTENTION : CHANNEL_MESSAGES;
    }

    static int notificationId(String kind) {
        if (KIND_APPROVAL.equals(kind)) {
            return ID_APPROVAL;
        }
        if (KIND_QUESTION.equals(kind)) {
            return ID_QUESTION;
        }
        if (KIND_PLAN.equals(kind)) {
            return ID_PLAN;
        }
        return ID_TURN;
    }

    static String dedupeKey(String kind, String id) {
        return (kind == null ? "" : kind) + ":" + (id == null ? "" : id);
    }

    static void pruneSeen(Map<String, Long> seen, long nowMs, long dedupeMs) {
        if (seen == null || seen.isEmpty()) {
            return;
        }
        Iterator<Map.Entry<String, Long>> iterator = seen.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<String, Long> entry = iterator.next();
            Long timestamp = entry.getValue();
            if (timestamp == null || nowMs - timestamp >= dedupeMs) {
                iterator.remove();
            }
        }
    }

    /**
     * Junta espaços e quebras de linha e corta o texto no limite pedido.
     */
    static String compact(String raw, int max) {
        if (raw == null) {
            return "";
        }
        String text = raw.replaceAll("\\s+", " ").trim();
        if (max <= 0 || text.length() <= max) {
            return text;
        }
        if (max == 1) {
            return "…";
        }
        return text.substring(0, max - 1) + "…";
    }
}
