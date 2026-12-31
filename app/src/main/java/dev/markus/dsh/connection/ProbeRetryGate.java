package dev.markus.dsh.connection;

/**
 * Controla a recarga automática depois de uma sonda de conexão bem-sucedida.
 * Uma mesma falha da página só pode gerar uma recarga automática; a chance
 * volta quando a página carrega ou quando o usuário muda servidor, perfil ou
 * pede outro teste.
 */
public final class ProbeRetryGate {

    private boolean spent;

    public boolean allowAutoReload(boolean probeSucceeded) {
        if (!probeSucceeded || spent) {
            return false;
        }
        spent = true;
        return true;
    }

    public void arm() {
        spent = false;
    }
}
