package dev.markus.dsh.lock;

import dev.markus.dsh.R;

import android.app.Activity;
import android.app.KeyguardManager;
import android.content.Intent;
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

    private static final int REQ_CREDENTIAL = 3001;
    private boolean prompting;
    private boolean fallbackStarted;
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
        if (prompting || isFinishing()) {
            return;
        }
        prompting = true;
        try {
            BiometricPrompt prompt = new BiometricPrompt.Builder(this)
                    .setTitle(getString(R.string.lock_title))
                    .setSubtitle(getString(R.string.lock_subtitle))
                    .setNegativeButton(getString(R.string.lock_use_password),
                            getMainExecutor(), (dialog, which) -> fallbackCredential())
                    .build();
            prompt.authenticate(new CancellationSignal(), getMainExecutor(),
                    new BiometricPrompt.AuthenticationCallback() {
                        @Override
                        public void onAuthenticationSucceeded(
                                BiometricPrompt.AuthenticationResult result) {
                            succeed();
                        }

                        @Override
                        public void onAuthenticationError(int errorCode, CharSequence errString) {
                            if (fallbackStarted) {
                                return;
                            }
                            if (errorCode == BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED
                                    || errorCode == BiometricPrompt.BIOMETRIC_ERROR_CANCELED) {
                                cancelAuth();
                            } else {
                                fallbackCredential();
                            }
                        }
                    });
            return;
        } catch (Exception ignored) {
            // Sem biometria disponível: tenta a senha do aparelho.
        }
        fallbackCredential();
    }

    private void fallbackCredential() {
        if (isFinishing() || fallbackStarted) {
            return;
        }
        fallbackStarted = true;
        KeyguardManager manager = (KeyguardManager) getSystemService(KEYGUARD_SERVICE);
        Intent intent = manager == null ? null : manager.createConfirmDeviceCredentialIntent(
                getString(R.string.lock_title), getString(R.string.lock_subtitle));
        if (intent == null) {
            cancelAuth();
            return;
        }
        try {
            startActivityForResult(intent, REQ_CREDENTIAL);
        } catch (Exception error) {
            cancelAuth();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode == REQ_CREDENTIAL) {
            if (resultCode == RESULT_OK) {
                succeed();
            } else {
                cancelAuth();
            }
            return;
        }
        super.onActivityResult(requestCode, resultCode, data);
    }

    private void succeed() {
        if (isFinishing()) {
            return;
        }
        setResult(RESULT_OK);
        finish();
    }

    private void cancelAuth() {
        if (isFinishing()) {
            return;
        }
        setResult(RESULT_CANCELED);
        finish();
    }

    @Override
    protected void onDestroy() {
        getOnBackInvokedDispatcher().unregisterOnBackInvokedCallback(backCallback);
        super.onDestroy();
    }
}
