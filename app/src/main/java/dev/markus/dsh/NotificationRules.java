package dev.markus.dsh;

/**
 * Regras puras dos avisos, sem dependência do Android.
 *
 * Os nomes dos tipos vêm do script injetado na página do DSH. Manter a
 * classificação aqui permite testar a decisão sem abrir o WebView.
 */
final class NotificationRules {

    static final String KIND_APPROVAL = "approval";
    static final String KIND_QUESTION = "question";
    static final String KIND_PLAN = "plan";
    static final String KIND_TURN = "turn";

    static final String CHANNEL_ATTENTION = "dsh_atencao";
    static final String CHANNEL_MESSAGES = "dsh_mensagens";
    static final String CHANNEL_SERVICE = "dsh_servico";

    static final int ID_APPROVAL = 1001;
    static final int ID_QUESTION = 1002;
    static final int ID_PLAN = 1003;
    static final int ID_TURN = 1004;
    static final int ID_SERVICE = 2001;

    private NotificationRules() {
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

    static boolean shouldNotify(String kind, boolean attentionEnabled, boolean turnEnabled) {
        if (isAttention(kind)) {
            return attentionEnabled;
        }
        if (KIND_TURN.equals(kind)) {
            return turnEnabled;
        }
        return false;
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
