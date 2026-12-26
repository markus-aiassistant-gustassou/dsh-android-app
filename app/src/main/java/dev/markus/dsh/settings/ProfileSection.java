package dev.markus.dsh.settings;

import dev.markus.dsh.R;

import android.app.Activity;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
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
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import dev.markus.dsh.config.AppProfiles;
import dev.markus.dsh.config.CustomProfile;
import dev.markus.dsh.config.CustomProfileBundleCodec;
import dev.markus.dsh.config.CustomProfileImportRules;
import dev.markus.dsh.config.CustomProfileRules;
import dev.markus.dsh.config.CustomProfileStore;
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
        boolean defaultMatched = current.equals(ProfileSettings.defaults());
        CustomProfile matched = defaultMatched
                ? null : CustomProfileRules.findCurrent(profiles, current);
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

    void shutdown() {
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
            if (snapshot.equals(ProfileSettings.defaults())) {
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
                exportTo(data.getData());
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

    private void exportTo(Uri uri) {
        final String encoded;
        try {
            encoded = CustomProfileBundleCodec.encode(
                    CustomProfileStore.loadAll(activity));
        } catch (Exception error) {
            showToast(R.string.profile_export_failed);
            return;
        }
        try {
            ioExecutor.execute(() -> {
                boolean success = true;
                try (OutputStream output = activity.getContentResolver()
                        .openOutputStream(uri, "wt")) {
                    if (output == null) {
                        throw new java.io.IOException("sem fluxo de saída");
                    }
                    output.write(encoded.getBytes(StandardCharsets.UTF_8));
                    output.flush();
                } catch (Exception error) {
                    success = false;
                }
                showToast(success
                        ? R.string.profile_export_saved
                        : R.string.profile_export_failed);
            });
        } catch (RejectedExecutionException ignored) {
            // A tela já foi encerrada.
        }
    }

    private void importFrom(Uri uri) {
        try {
            ioExecutor.execute(() -> {
                CustomProfileBundleCodec.Decoded decoded = null;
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
                        if (total > CustomProfileBundleCodec.MAX_BUNDLE_CHARS) {
                            throw new java.io.IOException("arquivo grande demais");
                        }
                        output.write(buffer, 0, read);
                    }
                    String raw = new String(output.toByteArray(), StandardCharsets.UTF_8);
                    decoded = CustomProfileBundleCodec.decode(raw);
                } catch (Exception error) {
                    decoded = null;
                }
                final CustomProfileBundleCodec.Decoded result = decoded;
                activity.runOnUiThread(() -> finishImport(result));
            });
        } catch (RejectedExecutionException ignored) {
            // A tela já foi encerrada.
        }
    }

    private void finishImport(CustomProfileBundleCodec.Decoded decoded) {
        if (activity.isFinishing() || activity.isDestroyed()) {
            return;
        }
        if (decoded == null) {
            Toast.makeText(activity, R.string.profile_import_failed,
                    Toast.LENGTH_SHORT).show();
            return;
        }
        List<CustomProfile> existing = CustomProfileStore.loadAll(activity);
        CustomProfileImportRules.ImportPlan plan =
                CustomProfileImportRules.plan(decoded.profiles, existing);
        for (CustomProfile profile : plan.accepted) {
            CustomProfileStore.create(activity, profile.name(), profile.settings());
        }
        int ignored = decoded.ignored + plan.ignored;
        String importedText = activity.getResources().getQuantityString(
                R.plurals.profile_imported, plan.imported, plan.imported);
        String ignoredText = activity.getResources().getQuantityString(
                R.plurals.profile_ignored, ignored, ignored);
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
        CustomProfile profile = findProfile(CustomProfileStore.loadAll(activity), id);
        if (profile == null) {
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
        if (snapshot.equals(ProfileSettings.defaults())) {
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
