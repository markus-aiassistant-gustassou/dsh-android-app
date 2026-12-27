package dev.markus.dsh.notifications;

/**
 * Estado do pedido de serviço em primeiro plano entre o
 * {@code startForegroundService} e o {@code startForeground} correspondente.
 *
 * Sem este portão, um {@code stopService} enviado nesse intervalo disputa com
 * a entrega do intento, e o sistema pode matar o processo por não ter
 * recebido o {@code startForeground} no prazo. Com o pedido pendente, quem
 * pede a parada espera: a reverificação dentro do {@code onStartCommand} já
 * para o serviço quando ele não deve continuar.
 */
final class ForegroundStartGate {

    private boolean pending;
    private boolean foregroundStarted;

    synchronized boolean beginStart() {
        if (pending || foregroundStarted) {
            return false;
        }
        pending = true;
        return true;
    }

    synchronized boolean isPending() {
        return pending;
    }

    synchronized boolean isForegroundStarted() {
        return foregroundStarted;
    }

    synchronized void onForegroundStarted() {
        pending = false;
        foregroundStarted = true;
    }

    synchronized void onStartFailed() {
        pending = false;
        foregroundStarted = false;
    }

    synchronized void onStopped() {
        pending = false;
        foregroundStarted = false;
    }

    synchronized boolean shouldStopService() {
        return !pending;
    }
}
