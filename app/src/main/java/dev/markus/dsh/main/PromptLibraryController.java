package dev.markus.dsh.main;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Handler;
import android.os.Looper;
import dev.markus.dsh.R;
import dev.markus.dsh.web.PageScripts;

/**
 * Menu nativo de prompts frequentes. A escolha apenas acrescenta o texto ao
 * compositor pelo mesmo fluxo do compartilhamento e do ditado por voz.
 */
final class PromptLibraryController {

    interface Host {
        PageScripts pageScripts();

        boolean canUsePromptLibrary();

        void showPromptLibraryUnavailable();
    }

    private static final int[] PROMPT_RES = {
            R.string.prompt_run_tests,
            R.string.prompt_summarize_diff,
            R.string.prompt_explain_before
    };
    private static final long FOCUS_SETTLE_MS = 300L;

    private final Activity activity;
    private final Host host;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final Object pendingOpen = new Object();
    private AlertDialog dialog;
    private boolean opening;

    PromptLibraryController(Activity activity, Host host) {
        this.activity = activity;
        this.host = host;
    }

    void show() {
        if (activity.isFinishing() || activity.isDestroyed()
                || (dialog != null && dialog.isShowing())
                || opening
                || !host.canUsePromptLibrary()) {
            return;
        }
        PageScripts scripts = host.pageScripts();
        if (scripts == null) {
            host.showPromptLibraryUnavailable();
            return;
        }
        // O primeiro foco abre o teclado e redimensiona o WebView. Espere o
        // layout assentar antes de mostrar o menu e inserir sem atraso.
        scripts.focusComposer();
        opening = true;
        mainHandler.postDelayed(() -> showDialog(scripts), pendingOpen,
                FOCUS_SETTLE_MS);
    }

    private void showDialog(PageScripts focusedOn) {
        opening = false;
        if (activity.isFinishing() || activity.isDestroyed()
                || (dialog != null && dialog.isShowing())
                || !host.canUsePromptLibrary() || host.pageScripts() != focusedOn) {
            return;
        }
        String[] prompts = new String[PROMPT_RES.length];
        for (int index = 0; index < PROMPT_RES.length; index++) {
            prompts[index] = activity.getString(PROMPT_RES[index]);
        }
        dialog = new AlertDialog.Builder(activity)
                .setTitle(R.string.prompt_library_title)
                .setItems(prompts, (ignored, which) -> insert(prompts[which]))
                .setNegativeButton(android.R.string.cancel, null)
                .create();
        AlertDialog shown = dialog;
        shown.setOnDismissListener(ignored -> {
            if (dialog == shown) {
                dialog = null;
            }
        });
        shown.show();
    }

    private void insert(String prompt) {
        if (!host.canUsePromptLibrary()) {
            return;
        }
        PageScripts scripts = host.pageScripts();
        if (scripts == null) {
            host.showPromptLibraryUnavailable();
            return;
        }
        scripts.insertShareText(prompt, value -> {
            if ("\"ok\"".equals(value)
                    || activity.isFinishing() || activity.isDestroyed()) {
                return;
            }
            host.showPromptLibraryUnavailable();
        });
    }

    void dismiss() {
        mainHandler.removeCallbacksAndMessages(pendingOpen);
        opening = false;
        if (dialog != null) {
            if (dialog.isShowing()) {
                dialog.dismiss();
            }
            dialog = null;
        }
    }
}
