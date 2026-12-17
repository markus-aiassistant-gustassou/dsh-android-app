package dev.markus.dsh.lock;

import dev.markus.dsh.R;

import android.app.Activity;
import android.hardware.biometrics.BiometricManager;
import android.hardware.biometrics.BiometricPrompt;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.window.OnBackInvokedCallback;
import android.window.OnBackInvokedDispatcher;
import dev.markus.dsh.ui.ThemeUtil;



/**
 * Cobre o app enquanto pede biometria ou a credencial do aparelho.
 */
public class LockActivity extends Activity {

    private boolean prompting;
    private CancellationSignal cancellationSignal;
    private final OnBackInvokedCallback backCallback = () -> cancelAuth();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeUtil.apply(this);
        super.onCreate(savedInstanceState);
        ThemeUtil.applySystemBars(this);
        setContentView(R.layout.activity_lock);
        getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                OnBackInvokedDispatcher.PRIORITY_DEFAULT, backCallback);
        findViewById(R.id.btnUnlock).setOnClickListener(v -> authenticate());
        authenticate();
    }

    @Override
    protected void onResume() {
        super.onResume();
        ThemeUtil.applySystemBars(this);
    }

    private void authenticate() {
        if (prompting || isFinishing() || isDestroyed()) {
            return;
        }
        prompting = true;
        final CancellationSignal signal = new CancellationSignal();
        cancellationSignal = signal;
        try {
            BiometricPrompt prompt = new BiometricPrompt.Builder(this)
                    .setTitle(getString(R.string.lock_title))
                    .setSubtitle(getString(R.string.lock_subtitle))
                    .setAllowedAuthenticators(
                            BiometricManager.Authenticators.BIOMETRIC_WEAK
                                    | BiometricManager.Authenticators.DEVICE_CREDENTIAL)
                    .build();
            prompt.authenticate(signal, getMainExecutor(),
                    new BiometricPrompt.AuthenticationCallback() {
                        @Override
                        public void onAuthenticationSucceeded(
                                BiometricPrompt.AuthenticationResult result) {
                            if (signal != cancellationSignal) {
                                return;
                            }
                            cancellationSignal = null;
                            prompting = false;
                            succeed();
                        }

                        @Override
                        public void onAuthenticationError(int errorCode, CharSequence errString) {
                            if (signal != cancellationSignal) {
                                return;
                            }
                            cancellationSignal = null;
                            prompting = false;
                            if (errorCode == BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED) {
                                cancelAuth();
                            }
                        }
                    });
            return;
        } catch (Exception ignored) {
            if (cancellationSignal == signal) {
                cancelPendingPrompt();
            }
            prompting = false;
        }
    }

    private void succeed() {
        if (isFinishing()) {
            return;
        }
        cancelPendingPrompt();
        setResult(RESULT_OK);
        finish();
    }

    private void cancelAuth() {
        if (isFinishing()) {
            return;
        }
        cancelPendingPrompt();
        setResult(RESULT_CANCELED);
        finish();
    }

    private void cancelPendingPrompt() {
        CancellationSignal signal = cancellationSignal;
        cancellationSignal = null;
        if (signal == null) {
            return;
        }
        try {
            signal.cancel();
        } catch (Exception ignored) {
            // O prompt pode já ter sido encerrado pelo sistema.
        }
    }

    @Override
    protected void onDestroy() {
        getOnBackInvokedDispatcher().unregisterOnBackInvokedCallback(backCallback);
        cancelPendingPrompt();
        super.onDestroy();
    }
}
