package dev.markus.dsh.credentials;

import dev.markus.dsh.R;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

import dev.markus.dsh.config.AccessProfile;
import dev.markus.dsh.config.AccessProfileRules;
import dev.markus.dsh.config.AccessProfileStore;
import dev.markus.dsh.connection.UrlRules;
import dev.markus.dsh.lock.AppLockGuard;
import dev.markus.dsh.lock.SecureScreen;
import dev.markus.dsh.ui.ThemeUtil;

/**
 * Lista e gerencia os perfis de acesso salvos. A conexão ativa continua
 * espelhada em AppConfig; esta tela só troca ou edita os perfis.
 */
public class AccessProfilesActivity extends AppCompatActivity {

    private static final int REQ_EDITOR = 3010;

    private LinearLayout profileList;
    private TextView empty;
    private TextView activeText;
    private AlertDialog activeDialog;
    private AppLockGuard lockGuard;
    private boolean contentReady;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeUtil.applySettings(this);
        super.onCreate(savedInstanceState);
        ThemeUtil.applySystemBars(this);
        SecureScreen.apply(this);
        lockGuard = new AppLockGuard(this);
        lockGuard.restoreState(savedInstanceState);
        if (lockGuard.blocksOnCreate()) {
            return;
        }
        buildContent();
    }

    private void buildContent() {
        setContentView(R.layout.activity_access_profiles);
        SecureScreen.apply(this);
        profileList = findViewById(R.id.accessProfilesList);
        empty = findViewById(R.id.accessProfilesEmpty);
        activeText = findViewById(R.id.accessProfilesActive);
        findViewById(R.id.btnAddAccessProfile).setOnClickListener(v -> addProfile());
        contentReady = true;
        refresh();
    }

    @Override
    protected void onResume() {
        super.onResume();
        ThemeUtil.applySystemBars(this);
        SecureScreen.apply(this);
        if (!contentReady || lockGuard.blocksWithCover()) {
            return;
        }
        refresh();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (lockGuard.handleResult(requestCode, resultCode)) {
            if (resultCode == RESULT_OK && !isFinishing() && !contentReady) {
                buildContent();
            }
            return;
        }
        if (requestCode == REQ_EDITOR) {
            if (resultCode == RESULT_OK && data != null
                    && data.getBooleanExtra(AccessProfileEditorActivity.EXTRA_ACTIVE_CHANGED, false)) {
                markActiveChanged();
            }
            refresh();
            return;
        }
        super.onActivityResult(requestCode, resultCode, data);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        if (lockGuard != null) {
            lockGuard.onSaveInstanceState(outState);
        }
        super.onSaveInstanceState(outState);
    }

    private void refresh() {
        List<AccessProfile> profiles = AccessProfileStore.loadAll(this);
        long activeId = AccessProfileStore.activeId(this);
        AccessProfile active = null;
        for (AccessProfile profile : profiles) {
            if (profile.id() == activeId) {
                active = profile;
                break;
            }
        }
        profileList.removeAllViews();
        empty.setVisibility(profiles.isEmpty() ? View.VISIBLE : View.GONE);
        if (active != null) {
            activeText.setText(getString(R.string.access_profile_active, active.name()));
            activeText.setVisibility(View.VISIBLE);
        } else {
            activeText.setVisibility(View.GONE);
        }
        LayoutInflater inflater = LayoutInflater.from(this);
        for (AccessProfile profile : profiles) {
            View row = inflater.inflate(R.layout.item_access_profile, profileList, false);
            row.setSaveFromParentEnabled(false);
            RadioButton radio = row.findViewById(R.id.accessProfileRadio);
            Button options = row.findViewById(R.id.accessProfileOptions);
            TextView url = row.findViewById(R.id.accessProfileUrl);
            radio.setSaveEnabled(false);
            options.setSaveEnabled(false);
            radio.setText(profile.name());
            radio.setChecked(profile.id() == activeId);
            url.setText(UrlRules.redactUserInfo(profile.url()));
            final AccessProfile clicked = profile;
            radio.setOnClickListener(v -> activateProfile(clicked));
            options.setContentDescription(getString(
                    R.string.access_profile_options_desc, profile.name()));
            options.setOnClickListener(v -> showProfileOptions(clicked));
            profileList.addView(row);
        }
    }

    private void addProfile() {
        List<AccessProfile> profiles = AccessProfileStore.loadAll(this);
        if (!AccessProfileRules.canAdd(profiles.size())) {
            Toast.makeText(this, R.string.access_profile_limit, Toast.LENGTH_LONG).show();
            return;
        }
        Intent intent = new Intent(this, AccessProfileEditorActivity.class);
        startActivityForResult(intent, REQ_EDITOR);
    }

    private void editProfile(AccessProfile profile) {
        Intent intent = new Intent(this, AccessProfileEditorActivity.class);
        intent.putExtra(AccessProfileEditorActivity.EXTRA_PROFILE_ID, profile.id());
        startActivityForResult(intent, REQ_EDITOR);
    }

    private void activateProfile(AccessProfile profile) {
        if (profile.id() == AccessProfileStore.activeId(this)) {
            refresh();
            return;
        }
        if (!AccessProfileStore.activate(this, profile.id())) {
            Toast.makeText(this, R.string.access_profile_save_failed, Toast.LENGTH_SHORT).show();
            refresh();
            return;
        }
        markActiveChanged();
        Toast.makeText(this, getString(R.string.access_profile_active, profile.name()),
                Toast.LENGTH_SHORT).show();
        finish();
    }

    private void showProfileOptions(AccessProfile profile) {
        dismissActiveDialog();
        CharSequence[] items = new CharSequence[]{
                getString(R.string.access_profile_edit),
                getString(R.string.access_profile_rename),
                getString(R.string.access_profile_delete)
        };
        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(profile.name())
                .setItems(items, (d, which) -> {
                    if (which == 0) {
                        editProfile(profile);
                    } else if (which == 1) {
                        showRenameDialog(profile);
                    } else {
                        showDeleteDialog(profile);
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .create();
        trackDialog(dialog);
        dialog.show();
    }

    private void showRenameDialog(AccessProfile profile) {
        View view = getLayoutInflater().inflate(R.layout.dialog_access_profile_name, null);
        EditText input = view.findViewById(R.id.accessProfileNameInput);
        TextView error = view.findViewById(R.id.accessProfileNameError);
        input.setText(profile.name());
        input.setSelection(input.getText().length());
        dismissActiveDialog();
        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.access_profile_rename_title)
                .setView(view)
                .setPositiveButton(android.R.string.ok, null)
                .setNegativeButton(android.R.string.cancel, null)
                .create();
        trackDialog(dialog);
        dialog.setOnShowListener(ignored -> dialog.getButton(
                DialogInterface.BUTTON_POSITIVE).setOnClickListener(v -> {
            String rawName = input.getText().toString();
            List<AccessProfile> profiles = AccessProfileStore.loadAll(this);
            AccessProfileRules.NameError nameError =
                    AccessProfileRules.nameError(rawName, profiles, profile.id());
            if (nameError != null) {
                error.setText(nameErrorText(nameError, rawName));
                error.setVisibility(View.VISIBLE);
                return;
            }
            if (!AccessProfileStore.rename(this, profile.id(), rawName)) {
                error.setText(R.string.access_profile_save_failed);
                error.setVisibility(View.VISIBLE);
                return;
            }
            dialog.dismiss();
            refresh();
        }));
        dialog.show();
    }

    private void showDeleteDialog(AccessProfile profile) {
        if (AccessProfileStore.loadAll(this).size() <= 1) {
            Toast.makeText(this, R.string.access_profile_delete_last, Toast.LENGTH_LONG).show();
            return;
        }
        dismissActiveDialog();
        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.access_profile_delete_title)
                .setMessage(getString(R.string.access_profile_delete_message, profile.name()))
                .setPositiveButton(android.R.string.ok, (d, which) -> deleteProfile(profile))
                .setNegativeButton(android.R.string.cancel, null)
                .create();
        trackDialog(dialog);
        dialog.show();
    }

    private void deleteProfile(AccessProfile profile) {
        AccessProfileStore.DeleteResult result = AccessProfileStore.delete(this, profile.id());
        if (result == AccessProfileStore.DeleteResult.DELETED_ACTIVE) {
            markActiveChanged();
        } else if (result == AccessProfileStore.DeleteResult.LAST_PROFILE) {
            Toast.makeText(this, R.string.access_profile_delete_last, Toast.LENGTH_LONG).show();
            return;
        } else if (result == AccessProfileStore.DeleteResult.NOT_FOUND) {
            return;
        }
        Toast.makeText(this, R.string.access_profile_deleted, Toast.LENGTH_SHORT).show();
        refresh();
    }

    private void markActiveChanged() {
        Intent result = new Intent();
        result.putExtra(AccessProfileEditorActivity.EXTRA_ACTIVE_CHANGED, true);
        setResult(RESULT_OK, result);
    }

    private void trackDialog(AlertDialog dialog) {
        activeDialog = dialog;
        dialog.setOnDismissListener(d -> {
            if (activeDialog == d) {
                activeDialog = null;
            }
        });
    }

    private void dismissActiveDialog() {
        if (activeDialog != null) {
            if (activeDialog.isShowing()) {
                activeDialog.dismiss();
            }
            activeDialog = null;
        }
    }

    private String nameErrorText(AccessProfileRules.NameError error, String rawName) {
        switch (error) {
            case EMPTY:
                return getString(R.string.access_profile_name_empty);
            case TOO_LONG:
                return getString(R.string.access_profile_name_too_long);
            case DUPLICATE:
            default:
                return getString(R.string.access_profile_name_duplicate,
                        AccessProfileRules.normalizeName(rawName));
        }
    }

    @Override
    protected void onDestroy() {
        dismissActiveDialog();
        super.onDestroy();
    }

}
