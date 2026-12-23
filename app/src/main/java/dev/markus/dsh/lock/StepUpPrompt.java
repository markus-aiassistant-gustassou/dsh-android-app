package dev.markus.dsh.lock;

import android.app.Activity;
import android.hardware.biometrics.BiometricManager;
import android.hardware.biometrics.BiometricPrompt;
import android.os.CancellationSignal;



/**
 * Pedido único de biometria ou credencial do aparelho para confirmar uma
 * ação sensível. O prompt do sistema continua por conta do Android; esta
 * classe só junta o resultado em um retorno único para o chamador.
 */
public final class StepUpPrompt {

    public interface Callback {
        void onSuccess();
        void onCancel();
        void onError(int errorCode);
    }

    private final Activity activity;
    private final int titleRes;
    private final int subtitleRes;
    private final Callback callback;
    private final CancellationSignal signal = new CancellationSignal();
    private boolean done;

    public StepUpPrompt(Activity activity, int titleRes, int subtitleRes, Callback callback) {
        this.activity = activity;
        this.titleRes = titleRes;
        this.subtitleRes = subtitleRes;
        this.callback = callback;
    }

    public void start() {
        if (done) {
            return;
        }
        if (activity.isFinishing() || activity.isDestroyed()) {
            finishError(-1);
            return;
        }
        try {
            BiometricPrompt prompt = new BiometricPrompt.Builder(activity)
                    .setTitle(activity.getString(titleRes))
                    .setSubtitle(activity.getString(subtitleRes))
                    .setAllowedAuthenticators(
                            allowedAuthenticators())
                    .build();
            prompt.authenticate(signal, activity.getMainExecutor(),
                    new BiometricPrompt.AuthenticationCallback() {
                        @Override
                        public void onAuthenticationSucceeded(
                                BiometricPrompt.AuthenticationResult result) {
                            finishSuccess();
                        }

                        @Override
                        public void onAuthenticationError(int errorCode,
                                                          CharSequence errString) {
                            if (errorCode == BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED) {
                                finishCancel();
                            } else {
                                finishError(errorCode);
                            }
                        }
                    });
        } catch (Exception ignored) {
            finishError(-1);
        }
    }

    private int allowedAuthenticators() {
        try {
            BiometricManager manager =
                    activity.getSystemService(BiometricManager.class);
            if (manager != null
                    && manager.canAuthenticate(
                            BiometricManager.Authenticators.BIOMETRIC_STRONG
                                    | BiometricManager.Authenticators.DEVICE_CREDENTIAL)
                    == BiometricManager.BIOMETRIC_SUCCESS) {
                return BiometricManager.Authenticators.BIOMETRIC_STRONG
                        | BiometricManager.Authenticators.DEVICE_CREDENTIAL;
            }
        } catch (RuntimeException ignored) {
            // Sem consulta disponível: fica o conjunto fraco atual.
        }
        return BiometricManager.Authenticators.BIOMETRIC_WEAK
                | BiometricManager.Authenticators.DEVICE_CREDENTIAL;
    }

    public void cancel() {
        if (done) {
            return;
        }
        done = true;
        try {
            signal.cancel();
        } catch (Exception ignored) {
            // O prompt pode já ter sido encerrado pelo sistema.
        }
    }

    private void finishSuccess() {
        if (done) {
            return;
        }
        done = true;
        callback.onSuccess();
    }

    private void finishCancel() {
        if (done) {
            return;
        }
        done = true;
        callback.onCancel();
    }

    private void finishError(int errorCode) {
        if (done) {
            return;
        }
        done = true;
        callback.onError(errorCode);
    }
}
