package dev.markus.dsh.lock;

import android.app.Activity;
import android.app.KeyguardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import dev.markus.dsh.DshApp;
import dev.markus.dsh.R;
import dev.markus.dsh.config.AppConfig;
import dev.markus.dsh.config.AppModules;
import dev.markus.dsh.config.ModuleId;
import dev.markus.dsh.ui.ThemeUtil;

/**
 * Porteiro único do bloqueio do app para qualquer Activity, inclusive
 * AppCompatActivity. Centraliza a decisão de LockRules/DshApp, cobre o
 * conteúdo enquanto pede autenticação e encerra a tarefa se ela for cancelada.
 */
public final class AppLockGuard {

    public static final int REQUEST_CODE = 9001;
    public static final int RESULT_USER_CANCELED = Activity.RESULT_FIRST_USER;

    private final Activity activity;
    private boolean requesting;
    private View cover;

    private static final String STATE_REQUESTING =
            "dev.markus.dsh.lock.requesting";

    public AppLockGuard(Activity activity) {
        this.activity = activity;
    }

    /**
     * Recupera o pedido de autenticação que estava em andamento quando a
     * Activity subjacente foi recriada com a LockActivity ainda visível.
     */
    public void restoreState(Bundle savedInstanceState) {
        if (savedInstanceState == null) {
            return;
        }
        requesting = savedInstanceState.getBoolean(STATE_REQUESTING, false);
    }

    public void onSaveInstanceState(Bundle outState) {
        if (outState != null) {
            outState.putBoolean(STATE_REQUESTING, requesting);
        }
    }

    /**
     * Deve ser chamado no início do onCreate, antes de inflar qualquer
     * conteúdo sensível.
     */
    public boolean blocksOnCreate() {
        if (requesting) {
            return true;
        }
        if (!shouldLock()) {
            return false;
        }
        startLock();
        return true;
    }

    /**
     * Deve ser chamado no onResume, e no onNewIntent quando a tela já tem
     * conteúdo. Cobre o conteúdo antes de abrir o LockActivity.
     */
    public boolean blocksWithCover() {
        if (requesting || activity.isFinishing() || activity.isDestroyed()) {
            return true;
        }
        if (!shouldLock()) {
            return false;
        }
        showCover();
        startLock();
        return true;
    }

    /**
     * Interpreta o resultado do LockActivity. Devolve true quando o request
     * code era do bloqueio, tenha sido aceito ou cancelado.
     */
    public boolean handleResult(int requestCode, int resultCode) {
        if (requestCode != REQUEST_CODE) {
            return false;
        }
        requesting = false;
        if (resultCode == Activity.RESULT_OK) {
            DshApp.markUnlocked();
            DshApp.clearBackgroundSince();
            hideCover();
        } else if (resultCode == RESULT_USER_CANCELED) {
            // Cancela o bloqueio: fecha a tarefa inteira para não revelar a
            // tela que estava atrás do pedido de autenticação.
            activity.finishAndRemoveTask();
        } else if (!activity.isFinishing() && !activity.isDestroyed()) {
            // O sistema pode encerrar a LockActivity para entregar uma nova
            // intencao a Activity em singleTask (notificacao, atalho ou
            // compartilhamento). Isso nao e cancelamento do usuario: reabre o
            // pedido e preserva as intencoes ja capturadas.
            showCover();
            startLock();
        }
        return true;
    }

    private boolean shouldLock() {
        boolean enabled = AppModules.isEnabled(activity, ModuleId.APP_LOCK);
        KeyguardManager manager =
                (KeyguardManager) activity.getSystemService(Context.KEYGUARD_SERVICE);
        boolean secure = manager != null && manager.isDeviceSecure();
        boolean locked = LockRules.shouldLock(enabled, secure, DshApp.isUnlocked(),
                DshApp.backgroundSince(), SystemClock.elapsedRealtime(),
                AppConfig.lockTimeout(activity));
        if (!locked) {
            // Qualquer tela que passou pelo porteiro sem bloquear encerra a
            // contagem de segundo plano. Sem isso, voltar para uma tela
            // secundária dentro do timeout deixava o timestamp antigo e uma
            // tela interna posterior podia bloquear o app no meio do uso.
            DshApp.clearBackgroundSince();
            if (!enabled || !secure) {
                DshApp.markUnlocked();
            }
        }
        return locked;
    }

    private void startLock() {
        requesting = true;
        DshApp.lock();
        activity.startActivityForResult(
                new Intent(activity, LockActivity.class), REQUEST_CODE);
    }

    private void showCover() {
        if (cover != null) {
            return;
        }
        cover = new View(activity);
        cover.setBackgroundColor(activity.getColor(ThemeUtil.isDark(activity)
                ? R.color.background_dark : R.color.background_light));
        cover.setClickable(true);
        cover.setFocusable(true);
        activity.addContentView(cover, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
    }

    private void hideCover() {
        if (cover == null) {
            return;
        }
        ViewGroup parent = cover.getParent() instanceof ViewGroup
                ? (ViewGroup) cover.getParent() : null;
        if (parent != null) {
            parent.removeView(cover);
        }
        cover = null;
    }
}
