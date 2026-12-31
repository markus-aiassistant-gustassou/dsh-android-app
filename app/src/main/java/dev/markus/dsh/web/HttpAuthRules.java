package dev.markus.dsh.web;

/**
 * Regras puras do Basic Auth do proxy, sem dependência do Android.
 */
public final class HttpAuthRules {

    static final int MAX_FAILURES = 2;

    private HttpAuthRules() {
    }

    /**
     * Só o desafio novo, ainda sem usuário e senha aplicados, conta como
     * falha. Desafios simultâneos de sub-recursos já respondidos com as
     * credenciais na mesma carga não contam: sem isso, vários 401 em
     * paralelo antes do primeiro onPageFinished geravam erro de
     * autenticação falso mesmo com a senha certa. O bloqueio pelo contador
     * continua valendo para desafios novos repetidos, que só voltam a
     * aparecer quando as credenciais são recusadas de verdade.
     */
    public static boolean shouldCountFailure(boolean handlerHasCredentials) {
        return !handlerHasCredentials;
    }

    public static boolean shouldBlock(int failures) {
        return failures >= MAX_FAILURES;
    }

    public static int recordFailure(int failures, boolean handlerHasCredentials) {
        return shouldCountFailure(handlerHasCredentials) ? failures + 1 : failures;
    }
}
