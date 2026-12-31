package dev.markus.dsh.lock;

import dev.markus.dsh.R;

import android.app.Activity;
import android.content.res.Configuration;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.window.OnBackInvokedCallback;
import android.window.OnBackInvokedDispatcher;
import dev.markus.dsh.DshApp;
import dev.markus.dsh.ui.ThemeUtil;



/**
 * Cobre o app enquanto pede biometria ou a credencial do aparelho.
 */
public class LockActivity extends Activity {

    private boolean prompting;
    private StepUpPrompt stepUpPrompt;
    private TextView errorView;
    private boolean appliedDark;
    private final OnBackInvokedCallback backCallback = () -> cancelAuth();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeUtil.apply(this);
        super.onCreate(savedInstanceState);
        appliedDark = ThemeUtil.isDark(this);
        ThemeUtil.applySystemBars(this);
        SecureScreen.apply(this);
        setContentView(R.layout.activity_lock);
        errorView = findViewById(R.id.lockError);
        getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                OnBackInvokedDispatcher.PRIORITY_DEFAULT, backCallback);
        findViewById(R.id.btnUnlock).setOnClickListener(v -> authenticate());
        authenticate();
    }

    @Override
    protected void onResume() {
        super.onResume();
        ThemeUtil.applySystemBars(this);
        SecureScreen.apply(this);
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        ThemeUtil.applySystemBars(this);
        SecureScreen.apply(this);
        if (ThemeUtil.isDark(this) != appliedDark) {
            appliedDark = ThemeUtil.isDark(this);
            DshApp.recreate(this);
        }
    }

    private void authenticate() {
        if (prompting || isFinishing() || isDestroyed()) {
            return;
        }
        prompting = true;
        if (errorView != null) {
            errorView.setVisibility(View.GONE);
        }
        final StepUpPrompt[] current = new StepUpPrompt[1];
        StepUpPrompt prompt = new StepUpPrompt(this, R.string.lock_title,
                R.string.lock_subtitle, new StepUpPrompt.Callback() {
            @Override
            public void onSuccess() {
                if (stepUpPrompt != current[0]) {
                    return;
                }
                stepUpPrompt = null;
                prompting = false;
                succeed();
            }

            @Override
            public void onCancel() {
                if (stepUpPrompt != current[0]) {
                    return;
                }
                stepUpPrompt = null;
                prompting = false;
                cancelAuth();
            }

            @Override
            public void onError(int errorCode) {
                if (stepUpPrompt != current[0]) {
                    return;
                }
                stepUpPrompt = null;
                prompting = false;
                if (errorView != null) {
                    errorView.setText(R.string.lock_error);
                    errorView.setVisibility(View.VISIBLE);
                }
            }
        });
        current[0] = prompt;
        stepUpPrompt = prompt;
        prompt.start();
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
        setResult(AppLockGuard.RESULT_USER_CANCELED);
        finish();
    }

    private void cancelPendingPrompt() {
        StepUpPrompt prompt = stepUpPrompt;
        stepUpPrompt = null;
        if (prompt != null) {
            prompt.cancel();
        }
    }

    @Override
    protected void onDestroy() {
        getOnBackInvokedDispatcher().unregisterOnBackInvokedCallback(backCallback);
        cancelPendingPrompt();
        super.onDestroy();
    }
}
