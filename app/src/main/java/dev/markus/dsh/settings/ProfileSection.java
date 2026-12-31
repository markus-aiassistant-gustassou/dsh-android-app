package dev.markus.dsh.settings;

import dev.markus.dsh.R;

import android.app.Activity;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputFilter;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.view.ContextThemeWrapper;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.PopupMenu;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import dev.markus.dsh.config.AppModules;
import dev.markus.dsh.config.AppProfiles;
import dev.markus.dsh.config.CustomProfile;
import dev.markus.dsh.config.CustomProfileBundleCodec;
import dev.markus.dsh.config.ProfileCredentialTransfer;
import dev.markus.dsh.config.ProfileExportCodec;
import dev.markus.dsh.config.CustomProfileImportRules;
import dev.markus.dsh.config.CustomProfileRules;
import dev.markus.dsh.config.CustomProfileStore;
import dev.markus.dsh.config.ModuleId;
import dev.markus.dsh.config.ProfileSettings;
import dev.markus.dsh.ui.ThemeUtil;




/**
 * Lista de perfis e diálogos de salvar, renomear, atualizar e excluir perfil
 * da tela Configurar.
 */
public final class ProfileSection {

    interface Listener {
        void onApplyProfile(ProfileSettings settings, String name);
        void onProfileSaved();
        void onProfilesChanged();
    }

    private interface NameSubmit {
        String submit(String rawName);
    }

    private static final int PROFILE_MENU_RENAME = 1;
    private static final int PROFILE_MENU_UPDATE = 2;
    private static final int PROFILE_MENU_DELETE = 3;
    private static final int REQ_EXPORT_PROFILES = 2010;
    private static final int REQ_IMPORT_PROFILES = 2011;

    private final Activity activity;
    private final LinearLayout profileList;
    private final TextView profileStatus;
    private final TextView profileEmpty;
    private final Listener listener;
    private AlertDialog activeDialog;
    private PopupMenu activePopup;
    private int importGeneration;
    private String pendingImportRaw;
    private final ExecutorService ioExecutor = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "dsh-profile-io");
        thread.setDaemon(true);
        return thread;
    });

    ProfileSection(Activity activity, LinearLayout profileList,
                   TextView profileStatus, TextView profileEmpty, Listener listener) {
        this.activity = activity;
        this.profileList = profileList;
        this.profileStatus = profileStatus;
        this.profileEmpty = profileEmpty;
        this.listener = listener;
    }

    void refresh() {
        List<CustomProfile> profiles = CustomProfileStore.loadAll(activity);
        ProfileSettings current = AppProfiles.capture(activity);
        boolean defaultMatched = CustomProfileRules.isFactoryDefault(current);
        CustomProfile matched = CustomProfileRules.findCurrent(profiles, current);
        profileList.removeAllViews();
        profileEmpty.setVisibility(profiles.isEmpty() ? View.VISIBLE : View.GONE);
        LayoutInflater inflater = LayoutInflater.from(activity);
        for (CustomProfile profile : profiles) {
            View row = inflater.inflate(R.layout.item_setting_profile, profileList, false);
            row.setSaveFromParentEnabled(false);
            RadioButton radio = row.findViewById(R.id.profileRadio);
            Button options = row.findViewById(R.id.profileOptions);
            radio.setSaveEnabled(false);
            options.setSaveEnabled(false);
            radio.setText(profile.name());
            radio.setChecked(matched != null && matched.id() == profile.id());
            radio.setOnClickListener(v -> applyCustomProfile(profile.id()));
            options.setContentDescription(activity.getString(
                    R.string.profile_options_desc, profile.name()));
            options.setOnClickListener(v -> showProfileOptions(v, profile));
            profileList.addView(row);
        }
        if (matched != null) {
            profileStatus.setText(activity.getString(R.string.profile_current, matched.name()));
        } else if (defaultMatched) {
            profileStatus.setText(activity.getString(R.string.profile_current,
                    activity.getString(R.string.profile_default)));
        } else {
            profileStatus.setText(activity.getString(R.string.profile_current,
                    activity.getString(R.string.profile_custom)));
        }
    }

    void saveImportState(Bundle outState) {
        if (outState != null && pendingImportRaw != null) {
            outState.putString("profileSection.pendingImportRaw", pendingImportRaw);
        }
    }

    void restoreImportState(Bundle savedInstanceState) {
        if (savedInstanceState == null) {
            return;
        }
        String raw = savedInstanceState.getString("profileSection.pendingImportRaw");
        if (raw != null && !raw.isEmpty()) {
            pendingImportRaw = raw;
            showImportPasswordDialog();
        }
    }

    void shutdown() {
        importGeneration++;
        pendingImportRaw = null;
        if (activePopup != null) {
            activePopup.dismiss();
            activePopup = null;
        }
        if (activeDialog != null) {
            if (activeDialog.isShowing()) {
                activeDialog.dismiss();
            }
            activeDialog = null;
        }
        ioExecutor.shutdownNow();
    }

    void showSaveDialog() {
        if (!CustomProfileRules.canAdd(CustomProfileStore.loadAll(activity).size())) {
            Toast.makeText(activity, R.string.profile_limit, Toast.LENGTH_LONG).show();
            return;
        }
        final ProfileSettings snapshot = AppProfiles.capture(activity);
        showProfileNameDialog(R.string.profile_save_title, R.string.profile_btn_save,
                "", rawName -> {
            List<CustomProfile> existing = CustomProfileStore.loadAll(activity);
            String error = validateProfileName(rawName, existing, null);
            if (error != null) {
                return error;
            }
            if (CustomProfileRules.isFactoryDefault(snapshot)) {
                return activity.getString(R.string.profile_settings_default_duplicate);
            }
            CustomProfile duplicate = CustomProfileRules.findDuplicateSettings(
                    snapshot, existing, null);
            if (duplicate != null) {
                return activity.getString(
                        R.string.profile_settings_duplicate, duplicate.name());
            }
            String name = CustomProfileRules.normalizeName(rawName);
            CustomProfileStore.create(activity, name, snapshot);
            Toast.makeText(activity,
                    activity.getString(R.string.toast_profile_saved, name),
                    Toast.LENGTH_SHORT).show();
            listener.onProfileSaved();
            return null;
        });
    }

    void startExport() {
        if (CustomProfileStore.loadAll(activity).isEmpty()) {
            Toast.makeText(activity, R.string.profile_export_empty,
                    Toast.LENGTH_SHORT).show();
            return;
        }
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT)
                .addCategory(Intent.CATEGORY_OPENABLE)
                .setType("text/plain")
                .putExtra(Intent.EXTRA_TITLE,
                        activity.getString(R.string.profile_export_file_name));
        try {
            activity.startActivityForResult(intent, REQ_EXPORT_PROFILES);
        } catch (Exception error) {
            Toast.makeText(activity, R.string.profile_export_failed,
                    Toast.LENGTH_SHORT).show();
        }
    }

    void startImport() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT)
                .addCategory(Intent.CATEGORY_OPENABLE)
                .setType("*/*")
                .putExtra(Intent.EXTRA_MIME_TYPES,
                        new String[]{"text/plain", "application/octet-stream"});
        try {
            activity.startActivityForResult(intent, REQ_IMPORT_PROFILES);
        } catch (Exception error) {
            Toast.makeText(activity, R.string.profile_import_failed,
                    Toast.LENGTH_SHORT).show();
        }
    }

    boolean onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode == REQ_EXPORT_PROFILES) {
            if (resultCode == Activity.RESULT_OK && data != null && data.getData() != null) {
                showExportPasswordDialog(data.getData());
            }
            return true;
        }
        if (requestCode == REQ_IMPORT_PROFILES) {
            if (resultCode == Activity.RESULT_OK && data != null && data.getData() != null) {
                importFrom(data.getData());
            }
            return true;
        }
        return false;
    }

    private void showExportPasswordDialog(final Uri uri) {
        View content = activity.getLayoutInflater().inflate(
                R.layout.dialog_profile_password, null);
        TextView message = content.findViewById(R.id.profilePasswordMessage);
        EditText input = content.findViewById(R.id.profilePasswordInput);
        EditText confirm = content.findViewById(R.id.profilePasswordConfirmInput);
        TextView errorView = content.findViewById(R.id.profilePasswordError);
        final boolean includePasswords = AppModules.isEnabled(activity,
                ModuleId.EXPORT_PROFILE_PASSWORDS);
        message.setText(includePasswords
                ? R.string.profile_export_password_message
                : R.string.profile_export_password_message_without_passwords);
        AlertDialog dialog = new MaterialAlertDialogBuilder(activity)
                .setTitle(R.string.profile_export_password_title)
                .setView(content)
                .setPositiveButton(R.string.btn_export_profiles, null)
                .setNegativeButton(android.R.string.cancel, null)
                .create();
        trackPasswordDialog(dialog, input, confirm, null);
        dialog.setOnShowListener(ignored -> dialog.getButton(DialogInterface.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    String first = input.getText().toString();
                    String second = confirm.getText().toString();
                    if (first.length() < ProfileExportCodec.MIN_PASSWORD_LENGTH
                            || first.length() > ProfileExportCodec.MAX_PASSWORD_LENGTH) {
                        errorView.setText(R.string.profile_password_too_short);
                        errorView.setVisibility(View.VISIBLE);
                        return;
                    }
                    if (!first.equals(second)) {
                        errorView.setText(R.string.profile_password_mismatch);
                        errorView.setVisibility(View.VISIBLE);
                        return;
                    }
                    char[] password = first.toCharArray();
                    input.setText("");
                    confirm.setText("");
                    dialog.dismiss();
                    exportTo(uri, password, includePasswords);
                }));
        dialog.show();
    }

    private void exportTo(Uri uri, char[] password, boolean includePasswords) {
        final List<CustomProfile> profiles = CustomProfileStore.loadAll(activity);
        final android.content.Context appContext = activity.getApplicationContext();
        try {
            ioExecutor.execute(() -> {
                boolean success = true;
                try {
                    List<CustomProfile> portable = new ArrayList<>();
                    for (CustomProfile profile : profiles) {
                        portable.add(profile.withSettings(
                                ProfileCredentialTransfer.toPortableSettings(
                                        appContext, profile.settings(), includePasswords)));
                    }
                    String plain = CustomProfileBundleCodec.encodePortable(portable);
                    String envelope = ProfileExportCodec.encrypt(plain, password);
                    try (OutputStream output = activity.getContentResolver()
                            .openOutputStream(uri, "wt")) {
                        if (output == null) {
                            throw new java.io.IOException("sem fluxo de saída");
                        }
                        output.write(envelope.getBytes(StandardCharsets.UTF_8));
                        output.flush();
                    }
                } catch (Exception error) {
                    success = false;
                } finally {
                    Arrays.fill(password, '\0');
                }
                showToast(success
                        ? R.string.profile_export_saved
                        : R.string.profile_export_failed);
            });
        } catch (RejectedExecutionException ignored) {
            Arrays.fill(password, '\0');
        }
    }

    private void importFrom(Uri uri) {
        try {
            ioExecutor.execute(() -> {
                String raw = null;
                try (InputStream input = activity.getContentResolver()
                        .openInputStream(uri)) {
                    if (input == null) {
                        throw new java.io.IOException("sem fluxo de entrada");
                    }
                    ByteArrayOutputStream output = new ByteArrayOutputStream();
                    byte[] buffer = new byte[8192];
                    int total = 0;
                    int read;
                    while ((read = input.read(buffer)) >= 0) {
                        total += read;
                        if (total > ProfileExportCodec.MAX_ENVELOPE_CHARS) {
                            throw new java.io.IOException("arquivo grande demais");
                        }
                        output.write(buffer, 0, read);
                    }
                    raw = new String(output.toByteArray(), StandardCharsets.UTF_8);
                } catch (Exception error) {
                    raw = null;
                }
                final String result = raw;
                activity.runOnUiThread(() -> handleImportRaw(result));
            });
        } catch (RejectedExecutionException ignored) {
            // A tela já foi encerrada.
        }
    }

    private void handleImportRaw(String raw) {
        if (activity.isFinishing() || activity.isDestroyed()) {
            return;
        }
        if (raw == null) {
            Toast.makeText(activity, R.string.profile_import_failed,
                    Toast.LENGTH_SHORT).show();
            return;
        }
        if (ProfileExportCodec.isEncrypted(raw)) {
            pendingImportRaw = raw;
            showImportPasswordDialog();
        } else {
            // Arquivo antigo (0.56.0/1.0.0): aberto e sem senha. Os campos
            // novos são filtrados na leitura.
            finishImport(CustomProfileBundleCodec.decode(raw));
        }
    }

    private void showImportPasswordDialog() {
        View content = activity.getLayoutInflater().inflate(
                R.layout.dialog_profile_password, null);
        TextView message = content.findViewById(R.id.profilePasswordMessage);
        EditText input = content.findViewById(R.id.profilePasswordInput);
        View confirmLayout = content.findViewById(R.id.profilePasswordConfirmLayout);
        TextView errorView = content.findViewById(R.id.profilePasswordError);
        message.setText(R.string.profile_import_password_message);
        confirmLayout.setVisibility(View.GONE);
        final AlertDialog dialog = new MaterialAlertDialogBuilder(activity)
                .setTitle(R.string.profile_import_password_title)
                .setView(content)
                .setPositiveButton(R.string.btn_import_profiles, null)
                .setNegativeButton(android.R.string.cancel, null)
                .create();
        trackPasswordDialog(dialog, input, null, () -> {
            importGeneration++;
            pendingImportRaw = null;
        });
        dialog.setOnShowListener(ignored -> dialog.getButton(DialogInterface.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    String text = input.getText().toString();
                    if (text.length() < ProfileExportCodec.MIN_PASSWORD_LENGTH
                            || text.length() > ProfileExportCodec.MAX_PASSWORD_LENGTH) {
                        errorView.setText(R.string.profile_password_too_short);
                        errorView.setVisibility(View.VISIBLE);
                        return;
                    }
                    char[] password = text.toCharArray();
                    input.setText("");
                    dialog.getButton(DialogInterface.BUTTON_POSITIVE).setEnabled(false);
                    decryptImport(password, dialog, errorView);
                }));
        dialog.show();
    }

    private void decryptImport(char[] password, AlertDialog dialog, TextView errorView) {
        final String raw = pendingImportRaw;
        if (raw == null) {
            Arrays.fill(password, '\0');
            return;
        }
        final int generation = ++importGeneration;
        final android.content.Context appContext = activity.getApplicationContext();
        try {
            ioExecutor.execute(() -> {
                CustomProfileBundleCodec.Decoded decoded = null;
                List<CustomProfile> converted = new ArrayList<>();
                int ignoredCount = 0;
                boolean fallback = false;
                try {
                    String plain = ProfileExportCodec.decrypt(raw, password);
                    if (plain != null) {
                        decoded = CustomProfileBundleCodec.decodePortable(plain);
                    }
                    if (decoded != null) {
                        List<CustomProfile> existingPortable = new ArrayList<>();
                        for (CustomProfile existing :
                                CustomProfileStore.loadAll(appContext)) {
                            existingPortable.add(existing.withSettings(
                                    ProfileCredentialTransfer.toPortableSettings(
                                            appContext, existing.settings())));
                        }
                        CustomProfileImportRules.ImportPlan plan =
                                CustomProfileImportRules.plan(
                                        decoded.profiles, existingPortable);
                        int ignored = decoded.ignored + plan.ignored;
                        for (CustomProfile profile : plan.accepted) {
                            ProfileCredentialTransfer.SettingsConversion conversion =
                                    ProfileCredentialTransfer.toStoredSettings(
                                            appContext, profile.settings());
                            if (!conversion.valid) {
                                ignored++;
                                continue;
                            }
                            fallback |= conversion.plaintextFallback;
                            converted.add(profile.withSettings(conversion.settings));
                        }
                        ignoredCount = ignored;
                    }
                } catch (Exception error) {
                    decoded = null;
                } finally {
                    Arrays.fill(password, '\0');
                }
                final CustomProfileBundleCodec.Decoded result = decoded;
                final List<CustomProfile> convertedResult = converted;
                final int ignoredResult = decoded == null ? 0 : ignoredCount;
                final boolean fallbackResult = fallback;
                activity.runOnUiThread(() -> {
                    if (generation != importGeneration || activity.isFinishing()
                            || activity.isDestroyed()) {
                        return;
                    }
                    if (result == null) {
                        dialog.getButton(DialogInterface.BUTTON_POSITIVE).setEnabled(true);
                        errorView.setText(R.string.profile_password_wrong);
                        errorView.setVisibility(View.VISIBLE);
                        return;
                    }
                    pendingImportRaw = null;
                    dialog.dismiss();
                    finishConvertedImport(convertedResult, ignoredResult, fallbackResult);
                });
            });
        } catch (RejectedExecutionException ignored) {
            Arrays.fill(password, '\0');
        }
    }

    private void trackPasswordDialog(AlertDialog dialog, EditText input,
                                     EditText confirm, Runnable onDismissExtra) {
        if (activeDialog != null) {
            activeDialog.dismiss();
        }
        activeDialog = dialog;
        dialog.setOnDismissListener(dismissed -> {
            if (activeDialog == dismissed) {
                activeDialog = null;
            }
            input.setText("");
            if (confirm != null) {
                confirm.setText("");
            }
            if (onDismissExtra != null) {
                onDismissExtra.run();
            }
        });
    }

    private void finishImport(CustomProfileBundleCodec.Decoded decoded) {
        if (decoded == null) {
            Toast.makeText(activity, R.string.profile_import_failed,
                    Toast.LENGTH_SHORT).show();
            return;
        }
        finishImport(decoded.profiles, decoded.ignored, false);
    }

    private void finishImport(List<CustomProfile> importedProfiles, int ignoredBefore,
                              boolean plaintextFallback) {
        if (activity.isFinishing() || activity.isDestroyed()) {
            return;
        }
        if (importedProfiles == null) {
            Toast.makeText(activity, R.string.profile_import_failed,
                    Toast.LENGTH_SHORT).show();
            return;
        }
        List<CustomProfile> existing = CustomProfileStore.loadAll(activity);
        CustomProfileImportRules.ImportPlan plan =
                CustomProfileImportRules.plan(importedProfiles, existing);
        for (CustomProfile profile : plan.accepted) {
            CustomProfileStore.create(activity, profile.name(), profile.settings());
        }
        showImportResult(plan.imported, ignoredBefore + plan.ignored,
                plaintextFallback);
    }

    private void finishConvertedImport(List<CustomProfile> convertedProfiles,
                                       int ignored, boolean plaintextFallback) {
        if (activity.isFinishing() || activity.isDestroyed()) {
            return;
        }
        if (convertedProfiles == null) {
            Toast.makeText(activity, R.string.profile_import_failed,
                    Toast.LENGTH_SHORT).show();
            return;
        }
        for (CustomProfile profile : convertedProfiles) {
            CustomProfileStore.create(activity, profile.name(), profile.settings());
        }
        showImportResult(convertedProfiles.size(), ignored, plaintextFallback);
    }

    private void showImportResult(int importedCount, int ignoredCount,
                                  boolean plaintextFallback) {
        String importedText = activity.getResources().getQuantityString(
                R.plurals.profile_imported, importedCount, importedCount);
        String ignoredText = activity.getResources().getQuantityString(
                R.plurals.profile_ignored, ignoredCount, ignoredCount);
        if (plaintextFallback) {
            Toast.makeText(activity, R.string.credentials_saved_unencrypted,
                    Toast.LENGTH_LONG).show();
        }
        Toast.makeText(activity, importedText + ", " + ignoredText + ".",
                Toast.LENGTH_LONG).show();
        listener.onProfilesChanged();
    }

    private void showToast(int messageRes) {
        activity.runOnUiThread(() -> {
            if (activity.isFinishing() || activity.isDestroyed()) {
                return;
            }
            Toast.makeText(activity, messageRes, Toast.LENGTH_SHORT).show();
        });
    }

    private void applyCustomProfile(long id) {
        List<CustomProfile> profiles = CustomProfileStore.loadAll(activity);
        CustomProfile profile = findProfile(profiles, id);
        if (profile == null) {
            refresh();
            return;
        }
        CustomProfile currentMatched = CustomProfileRules.findCurrent(
                profiles, AppProfiles.capture(activity));
        if (currentMatched != null && currentMatched.id() == profile.id()) {
            refresh();
            return;
        }
        listener.onApplyProfile(profile.settings(), profile.name());
    }

    private void showRenameProfileDialog(CustomProfile profile) {
        showProfileNameDialog(R.string.profile_rename_title,
                R.string.profile_action_rename, profile.name(), rawName -> {
            List<CustomProfile> existing = CustomProfileStore.loadAll(activity);
            String error = validateProfileName(rawName, existing, profile.id());
            if (error != null) {
                return error;
            }
            String name = CustomProfileRules.normalizeName(rawName);
            if (!CustomProfileStore.rename(activity, profile.id(), name)) {
                refresh();
                return null;
            }
            Toast.makeText(activity, R.string.toast_profile_renamed,
                    Toast.LENGTH_SHORT).show();
            refresh();
            return null;
        });
    }

    private void showProfileNameDialog(int titleRes, int positiveRes, String initial,
                                       NameSubmit submit) {
        View content = activity.getLayoutInflater().inflate(
                R.layout.dialog_profile_name, null);
        EditText input = content.findViewById(R.id.profileNameInput);
        TextView errorView = content.findViewById(R.id.profileNameError);
        input.setFilters(new InputFilter[]{
                new InputFilter.LengthFilter(CustomProfileRules.MAX_NAME_LENGTH)});
        input.setText(initial);
        input.setSelection(input.getText().length());
        AlertDialog dialog = new MaterialAlertDialogBuilder(activity)
                .setTitle(titleRes)
                .setView(content)
                .setPositiveButton(positiveRes, null)
                .setNegativeButton(android.R.string.cancel, null)
                .create();
        if (activeDialog != null) {
            activeDialog.dismiss();
        }
        activeDialog = dialog;
        dialog.setOnDismissListener(dismissed -> {
            if (activeDialog == dismissed) {
                activeDialog = null;
            }
        });
        dialog.setOnShowListener(ignored -> dialog.getButton(DialogInterface.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    String error = submit.submit(input.getText().toString());
                    if (error != null) {
                        errorView.setText(error);
                        errorView.setVisibility(View.VISIBLE);
                        return;
                    }
                    dialog.dismiss();
                }));
        dialog.show();
    }

    private String validateProfileName(String rawName, List<CustomProfile> existing,
                                       Long ignoreId) {
        CustomProfileRules.NameError error =
                CustomProfileRules.nameError(rawName, existing, ignoreId);
        if (error == null) {
            return null;
        }
        if (error == CustomProfileRules.NameError.EMPTY) {
            return activity.getString(R.string.profile_name_empty);
        }
        if (error == CustomProfileRules.NameError.TOO_LONG) {
            return activity.getString(R.string.profile_name_too_long);
        }
        CustomProfile conflict =
                CustomProfileRules.findNameConflict(rawName, existing, ignoreId);
        String name = conflict != null
                ? conflict.name() : CustomProfileRules.normalizeName(rawName);
        return activity.getString(R.string.profile_name_duplicate, name);
    }

    private void showProfileOptions(View anchor, CustomProfile profile) {
        if (activePopup != null) {
            activePopup.dismiss();
        }
        PopupMenu popup = new PopupMenu(new ContextThemeWrapper(activity,
                R.style.ThemeOverlay_Dsh_ProfilePopupMenu), anchor);
        activePopup = popup;
        popup.setGravity(Gravity.END);
        popup.setOnDismissListener(dismissed -> {
            if (activePopup == popup) {
                activePopup = null;
            }
        });
        popup.getMenu().add(0, PROFILE_MENU_RENAME, 0, R.string.profile_action_rename);
        popup.getMenu().add(0, PROFILE_MENU_UPDATE, 1, R.string.profile_action_update);
        String deleteText = activity.getString(R.string.profile_action_delete);
        SpannableString deleteTitle = new SpannableString(deleteText);
        deleteTitle.setSpan(new ForegroundColorSpan(popupErrorColor()), 0,
                deleteTitle.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        popup.getMenu().add(0, PROFILE_MENU_DELETE, 2, deleteTitle);
        popup.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == PROFILE_MENU_RENAME) {
                showRenameProfileDialog(profile);
            } else if (item.getItemId() == PROFILE_MENU_UPDATE) {
                confirmUpdateProfile(profile);
            } else if (item.getItemId() == PROFILE_MENU_DELETE) {
                confirmDeleteProfile(profile);
            }
            return true;
        });
        popup.show();
    }

    private int popupErrorColor() {
        return activity.getColor(ThemeUtil.isDark(activity)
                ? R.color.menu_error_dark : R.color.menu_error_light);
    }

    private void confirmUpdateProfile(CustomProfile profile) {
        showTracked(new MaterialAlertDialogBuilder(activity)
                .setTitle(R.string.profile_update_title)
                .setMessage(activity.getString(R.string.profile_update_message, profile.name()))
                .setPositiveButton(R.string.profile_btn_update,
                        (dialog, which) -> updateCustomProfile(profile.id()))
                .setNegativeButton(android.R.string.cancel, null));
    }

    private void updateCustomProfile(long id) {
        List<CustomProfile> existing = CustomProfileStore.loadAll(activity);
        CustomProfile profile = findProfile(existing, id);
        if (profile == null) {
            refresh();
            return;
        }
        ProfileSettings snapshot = AppProfiles.capture(activity);
        if (CustomProfileRules.isFactoryDefault(snapshot)) {
            Toast.makeText(activity, R.string.profile_settings_default_duplicate,
                    Toast.LENGTH_LONG).show();
            return;
        }
        CustomProfile duplicate = CustomProfileRules.findDuplicateSettings(
                snapshot, existing, id);
        if (duplicate != null) {
            Toast.makeText(activity,
                    activity.getString(R.string.profile_settings_duplicate, duplicate.name()),
                    Toast.LENGTH_LONG).show();
            return;
        }
        if (!CustomProfileStore.update(activity, id, snapshot)) {
            refresh();
            return;
        }
        Toast.makeText(activity,
                activity.getString(R.string.toast_profile_updated, profile.name()),
                Toast.LENGTH_SHORT).show();
        refresh();
    }

    private void confirmDeleteProfile(CustomProfile profile) {
        showTracked(new MaterialAlertDialogBuilder(activity)
                .setTitle(R.string.profile_delete_title)
                .setMessage(activity.getString(R.string.profile_delete_message, profile.name()))
                .setPositiveButton(R.string.profile_btn_delete,
                        (dialog, which) -> deleteCustomProfile(profile.id(), profile.name()))
                .setNegativeButton(android.R.string.cancel, null));
    }

    private AlertDialog showTracked(MaterialAlertDialogBuilder builder) {
        if (activePopup != null) {
            activePopup.dismiss();
            activePopup = null;
        }
        if (activeDialog != null) {
            activeDialog.dismiss();
        }
        AlertDialog dialog = builder.create();
        activeDialog = dialog;
        dialog.setOnDismissListener(dismissed -> {
            if (activeDialog == dismissed) {
                activeDialog = null;
            }
        });
        dialog.show();
        return dialog;
    }

    private void deleteCustomProfile(long id, String name) {
        if (CustomProfileStore.delete(activity, id)) {
            Toast.makeText(activity,
                    activity.getString(R.string.toast_profile_deleted, name),
                    Toast.LENGTH_SHORT).show();
        }
        refresh();
    }

    private static CustomProfile findProfile(List<CustomProfile> profiles, long id) {
        for (CustomProfile profile : profiles) {
            if (profile.id() == id) {
                return profile;
            }
        }
        return null;
    }
}
