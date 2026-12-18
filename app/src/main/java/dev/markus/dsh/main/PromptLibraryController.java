package dev.markus.dsh.main;

import android.app.Activity;
import android.content.Context;
import android.content.DialogInterface;
import android.os.Handler;
import android.os.Looper;
import android.view.ContextThemeWrapper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.WindowManager;
import android.widget.TextView;
import androidx.appcompat.app.AlertDialog;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import dev.markus.dsh.R;
import dev.markus.dsh.prompts.PromptItem;
import dev.markus.dsh.prompts.PromptLibraryRules;
import dev.markus.dsh.prompts.PromptLibraryStore;
import dev.markus.dsh.ui.ThemeUtil;
import dev.markus.dsh.web.PageScripts;
import java.util.List;
import java.util.UUID;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * Controla a biblioteca de prompts. O cartão do menu é desenhado na página do
 * DSH por prompts.js; o app guarda os prompts, valida as escolhas e somente
 * ele busca o texto completo para inserir no compositor.
 */
final class PromptLibraryController {

    interface Host {
        PageScripts pageScripts();

        boolean canUsePromptLibrary();

        void showPromptLibraryUnavailable();
    }

    private static final long FOCUS_SETTLE_MS = 300L;

    private final Activity activity;
    private final Host host;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final Object pendingOpen = new Object();
    private AlertDialog dialog;
    private boolean opening;
    private String activeToken;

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
        activeToken = null;
        String token = UUID.randomUUID().toString();
        opening = true;
        mainHandler.postDelayed(() -> openMenu(token, scripts), pendingOpen,
                FOCUS_SETTLE_MS);
    }

    void selectPrompt(String token, String rawId) {
        if (!isActiveToken(token) || !host.canUsePromptLibrary()) {
            return;
        }
        long id = parseId(rawId);
        PromptItem prompt = PromptLibraryStore.find(activity, id);
        if (prompt == null) {
            return;
        }
        PageScripts scripts = host.pageScripts();
        if (scripts == null) {
            host.showPromptLibraryUnavailable();
            return;
        }
        activeToken = null;
        scripts.insertShareText(prompt.text(), value -> {
            if ("\"ok\"".equals(value)
                    || activity.isFinishing() || activity.isDestroyed()) {
                return;
            }
            host.showPromptLibraryUnavailable();
        });
    }

    void handleAction(String token, String action, String rawId) {
        if (!isActiveToken(token) || !host.canUsePromptLibrary()) {
            return;
        }
        if (dialog != null && dialog.isShowing()) {
            return;
        }
        if ("add".equals(action)) {
            activeToken = null;
            showAddDialog();
        } else if ("remove".equals(action)) {
            long id = parseId(rawId);
            PromptItem prompt = PromptLibraryStore.find(activity, id);
            if (prompt == null) {
                refreshMenu(token);
                return;
            }
            confirmRemove(prompt, token);
        }
    }

    void notifyDismissed(String token) {
        if (isActiveToken(token)) {
            activeToken = null;
        }
    }

    private void openMenu(String token, PageScripts focusedOn) {
        opening = false;
        if (activity.isFinishing() || activity.isDestroyed()
                || (dialog != null && dialog.isShowing())
                || !host.canUsePromptLibrary() || host.pageScripts() != focusedOn) {
            return;
        }
        activeToken = token;
        focusedOn.showPromptLibraryMenu(token,
                menuPayload(PromptLibraryStore.loadAll(activity)));
    }

    private void refreshMenu(String token) {
        if (!isActiveToken(token) || !host.canUsePromptLibrary()) {
            return;
        }
        PageScripts scripts = host.pageScripts();
        if (scripts == null) {
            return;
        }
        scripts.showPromptLibraryMenu(token,
                menuPayload(PromptLibraryStore.loadAll(activity)));
    }

    private String menuPayload(List<PromptItem> prompts) {
        try {
            JSONObject data = new JSONObject();
            data.put("title", activity.getString(R.string.prompt_library_title));
            data.put("empty", activity.getString(R.string.prompt_library_empty));
            data.put("add", activity.getString(R.string.prompt_library_add));
            data.put("remove", activity.getString(R.string.prompt_library_remove));
            data.put("back", activity.getString(R.string.prompt_library_back));
            JSONArray entries = new JSONArray();
            for (PromptItem prompt : prompts) {
                JSONObject entry = new JSONObject();
                entry.put("id", Long.toString(prompt.id()));
                entry.put("name", prompt.name());
                entries.put(entry);
            }
            data.put("entries", entries);
            return data.toString();
        } catch (JSONException impossible) {
            return "{}";
        }
    }

    private void showAddDialog() {
        if (activity.isFinishing() || activity.isDestroyed()) {
            return;
        }
        Context themed = dialogContext();
        View content = LayoutInflater.from(themed)
                .inflate(R.layout.dialog_prompt_editor, null);
        TextInputLayout nameLayout = content.findViewById(R.id.promptNameLayout);
        TextInputEditText nameInput = content.findViewById(R.id.promptNameInput);
        TextInputLayout textLayout = content.findViewById(R.id.promptTextLayout);
        TextInputEditText textInput = content.findViewById(R.id.promptTextInput);
        TextView formError = content.findViewById(R.id.promptFormError);

        AlertDialog next = new MaterialAlertDialogBuilder(themed)
                .setTitle(R.string.prompt_library_add)
                .setView(content)
                .setPositiveButton(R.string.prompt_save, null)
                .setNegativeButton(android.R.string.cancel, null)
                .create();
        trackDialog(next);
        next.setOnShowListener(ignored -> {
            next.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener(view -> {
                nameLayout.setError(null);
                textLayout.setError(null);
                formError.setText("");
                formError.setVisibility(View.GONE);
                PromptLibraryRules.AddError error = PromptLibraryStore.add(activity,
                        nameInput.getText().toString(),
                        textInput.getText().toString());
                if (error != null) {
                    showAddError(error, nameLayout, textLayout, formError);
                    return;
                }
                next.dismiss();
                mainHandler.postDelayed(PromptLibraryController.this::show,
                        pendingOpen, 0L);
            });
            nameInput.requestFocus();
        });
        next.show();
        if (next.getWindow() != null) {
            next.getWindow().setSoftInputMode(
                    WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
        }
    }

    private void showAddError(PromptLibraryRules.AddError error,
                              TextInputLayout nameLayout, TextInputLayout textLayout,
                              TextView formError) {
        switch (error) {
            case NAME_EMPTY:
                nameLayout.setError(activity.getString(R.string.prompt_name_empty));
                break;
            case NAME_TOO_LONG:
                nameLayout.setError(activity.getString(R.string.prompt_name_too_long));
                break;
            case TEXT_EMPTY:
                textLayout.setError(activity.getString(R.string.prompt_text_empty));
                break;
            case TEXT_TOO_LONG:
                textLayout.setError(activity.getString(R.string.prompt_text_too_long));
                break;
            case DUPLICATE:
                nameLayout.setError(activity.getString(R.string.prompt_name_duplicate));
                break;
            case LIMIT:
                formError.setText(activity.getString(R.string.prompt_limit_reached));
                formError.setVisibility(View.VISIBLE);
                break;
            default:
                break;
        }
    }

    private void confirmRemove(PromptItem prompt, String token) {
        Context themed = dialogContext();
        AlertDialog next = new MaterialAlertDialogBuilder(themed)
                .setTitle(R.string.prompt_library_remove)
                .setMessage(activity.getString(R.string.prompt_remove_message, prompt.name()))
                .setPositiveButton(R.string.prompt_remove_confirm, (ignored, which) -> {
                    PromptLibraryStore.delete(activity, prompt.id());
                    refreshMenu(token);
                })
                .setNegativeButton(android.R.string.cancel, null)
                .create();
        trackDialog(next);
        next.show();
    }

    private void trackDialog(AlertDialog next) {
        if (dialog != null && dialog.isShowing()) {
            dialog.dismiss();
        }
        dialog = next;
        next.setOnDismissListener(dismissed -> {
            if (dialog == dismissed) {
                dialog = null;
            }
        });
    }

    private Context dialogContext() {
        return new ContextThemeWrapper(activity, ThemeUtil.isDark(activity)
                ? R.style.AppTheme_Settings_Dark : R.style.AppTheme_Settings);
    }

    private boolean isActiveToken(String token) {
        return token != null && !token.isEmpty() && token.equals(activeToken);
    }

    private static long parseId(String raw) {
        try {
            return Long.parseLong(raw == null ? "" : raw);
        } catch (NumberFormatException invalid) {
            return -1L;
        }
    }

    void dismiss() {
        mainHandler.removeCallbacksAndMessages(pendingOpen);
        opening = false;
        activeToken = null;
        if (dialog != null) {
            if (dialog.isShowing()) {
                dialog.dismiss();
            }
            dialog = null;
        }
    }
}
