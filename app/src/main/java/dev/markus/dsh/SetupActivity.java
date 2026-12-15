package dev.markus.dsh;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.KeyguardManager;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputFilter;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Tela de configuração com perfis e cartões expansíveis, gerada a partir do
 * SettingsCatalog. O registro de módulos continua sendo a fonte dos valores.
 */
public class SetupActivity extends Activity {

    private static final int REQ_CREDENTIALS = 2001;
    private static final int REQ_NOTIF = 2002;
    private static final int REQ_INSTALL_PERMISSION = 2003;
    private static final int PROFILE_MENU_RENAME = 1;
    private static final int PROFILE_MENU_UPDATE = 2;
    private static final int PROFILE_MENU_DELETE = 3;
    private static final String STATE_EXPANDED_CARD = "expandedCardId";
    private static final String STATE_SCROLL_Y = "scrollY";
    private static final int[] ANIMATION_DURATIONS = {120, 200, 350};
    private static final int[] LOCK_TIMEOUT_VALUES = {
            LockRules.LOCK_ONE_MINUTE,
            LockRules.LOCK_IMMEDIATE,
            LockRules.LOCK_FIVE_MINUTES,
            LockRules.LOCK_ON_OPEN_ONLY
    };

    private interface ChoiceHandler {
        void onSelected(int index);
    }

    private interface NameSubmit {
        String submit(String rawName);
    }

    private static final class RowHolder {
        final SettingsCatalog.Row row;
        final View view;
        final CheckBox toggle;
        final TextView summary;
        final Spinner spinner;
        final TextView label;

        RowHolder(SettingsCatalog.Row row, View view, CheckBox toggle,
                  TextView summary, Spinner spinner, TextView label) {
            this.row = row;
            this.view = view;
            this.toggle = toggle;
            this.summary = summary;
            this.spinner = spinner;
            this.label = label;
        }
    }

    private static final class CardHolder {
        final SettingsCatalog.Card card;
        final View root;
        final TextView summary;
        final Switch toggle;
        final LinearLayout detail;
        final ImageView chevron;
        TextView disabledNote;

        CardHolder(SettingsCatalog.Card card, View root, TextView summary,
                   Switch toggle, LinearLayout detail, ImageView chevron) {
            this.card = card;
            this.root = root;
            this.summary = summary;
            this.toggle = toggle;
            this.detail = detail;
            this.chevron = chevron;
        }
    }

    private LinearLayout container;
    private TextView profileStatus;
    private LinearLayout profileList;
    private TextView profileEmpty;
    private TextView notifyPermissionStatus;
    private Button btnNotifyPermission;
    private String currentVersion = "";
    private AlertDialog updateDialog;
    private TextView updateProgressText;
    private ProgressBar updateProgressBar;
    private UpdateDownloader.Task updateTask;
    private File pendingUpdateFile;
    private boolean updateChecking;
    private boolean updateCancelled;
    private final List<RowHolder> rows = new ArrayList<>();
    private final List<CardHolder> cards = new ArrayList<>();
    private boolean binding;
    private String expandedCardId;
    private ScrollView scrollView;
    private boolean appliedDark;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeUtil.apply(this);
        super.onCreate(savedInstanceState);
        ThemeUtil.applySystemBars(this);
        appliedDark = ThemeUtil.isDark(this);
        setContentView(R.layout.activity_setup);
        scrollView = findViewById(R.id.setupScroll);
        if (savedInstanceState != null) {
            expandedCardId = savedInstanceState.getString(STATE_EXPANDED_CARD);
        }
        container = findViewById(R.id.settingsContainer);
        profileStatus = findViewById(R.id.profileStatus);
        profileList = findViewById(R.id.profileList);
        profileEmpty = findViewById(R.id.profileEmpty);
        Button btnSaveProfile = findViewById(R.id.btnSaveProfile);
        btnSaveProfile.setOnClickListener(v -> showSaveProfileDialog());
        TextView versionInfo = findViewById(R.id.versionInfo);
        String version = "";
        try {
            version = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception ignored) {
            // sem versão: o texto fica só "Versão"
        }
        currentVersion = version;
        versionInfo.setText(getString(R.string.version_info, version));
        buildSettings();
        if (savedInstanceState != null) {
            int scrollY = savedInstanceState.getInt(STATE_SCROLL_Y, 0);
            scrollView.post(() -> scrollView.scrollTo(0, scrollY));
        }
    }

    private void buildSettings() {
        binding = true;
        rows.clear();
        cards.clear();
        container.removeAllViews();
        notifyPermissionStatus = null;
        btnNotifyPermission = null;
        LayoutInflater inflater = LayoutInflater.from(this);
        for (SettingsCatalog.Card card : SettingsCatalog.cards()) {
            addCard(inflater, card);
        }
        binding = false;
        refreshRows();
        updateCardState();
        updateProfileUi();
        updateNotifyUi();
    }

    private void addCard(LayoutInflater inflater, SettingsCatalog.Card card) {
        View view = inflater.inflate(R.layout.item_setting_card, container, false);
        view.setBackground(cardBackground());
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = dp(12);
        view.setLayoutParams(params);
        TextView title = view.findViewById(R.id.cardTitle);
        TextView summary = view.findViewById(R.id.cardSummary);
        Switch toggle = view.findViewById(R.id.cardSwitch);
        ImageView chevron = view.findViewById(R.id.cardChevron);
        LinearLayout detail = view.findViewById(R.id.cardDetail);
        View header = view.findViewById(R.id.cardHeader);
        title.setText(card.titleRes);
        CardHolder holder = new CardHolder(card, view, summary, toggle, detail, chevron);
        if (card.master != null) {
            toggle.setVisibility(View.VISIBLE);
            toggle.setSaveEnabled(false);
            toggle.setContentDescription(getString(R.string.card_switch_desc,
                    getString(card.titleRes)));
            toggle.setChecked(AppModules.rawEnabled(this, card.master));
            toggle.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (binding) {
                    return;
                }
                AppModules.setEnabled(SetupActivity.this, card.master, isChecked);
                onModuleChanged(card.master);
                refreshRows();
                updateCardState();
                updateProfileUi();
                updateNotifyUi();
            });
            TextView note = (TextView) inflater.inflate(
                    R.layout.item_setting_note, detail, false);
            detail.addView(note);
            holder.disabledNote = note;
        }
        header.setOnClickListener(v -> toggleCard(card.id));
        for (SettingsCatalog.Row row : card.rows) {
            addRow(inflater, detail, row);
        }
        boolean open = card.id.equals(expandedCardId);
        detail.setVisibility(open ? View.VISIBLE : View.GONE);
        chevron.setRotation(open ? 180f : 0f);
        container.addView(view);
        cards.add(holder);
    }

    private void addRow(LayoutInflater inflater, LinearLayout parent,
                        SettingsCatalog.Row row) {
        switch (row.type) {
            case MODULE_TOGGLE:
                addToggle(inflater, parent, row);
                break;
            case CHOICE:
                addChoice(inflater, parent, row);
                break;
            case ACTION:
                addAction(inflater, parent, row);
                break;
            case PERMISSION:
                addPermission(inflater, parent);
                break;
            case RESET:
                addReset(inflater, parent);
                break;
            default:
                break;
        }
    }

    private void addToggle(LayoutInflater inflater, LinearLayout parent,
                           SettingsCatalog.Row row) {
        View view = inflater.inflate(R.layout.item_setting_toggle, parent, false);
        CheckBox toggle = view.findViewById(R.id.settingToggle);
        TextView summary = view.findViewById(R.id.settingSummary);
        view.setSaveFromParentEnabled(false);
        toggle.setSaveEnabled(false);
        toggle.setText(row.titleRes);
        toggle.setChecked(AppModules.rawEnabled(this, row.module));
        toggle.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (binding) {
                return;
            }
            AppModules.setEnabled(SetupActivity.this, row.module, isChecked);
            onModuleChanged(row.module);
            refreshRows();
            updateCardState();
            updateProfileUi();
            updateNotifyUi();
        });
        parent.addView(view);
        rows.add(new RowHolder(row, view, toggle, summary, null, null));
    }

    private void addChoice(LayoutInflater inflater, LinearLayout parent,
                           SettingsCatalog.Row row) {
        View view = inflater.inflate(R.layout.item_setting_choice, parent, false);
        TextView label = view.findViewById(R.id.settingLabel);
        Spinner spinner = view.findViewById(R.id.settingSpinner);
        view.setSaveFromParentEnabled(false);
        spinner.setSaveEnabled(false);
        label.setText(row.titleRes);
        parent.addView(view);
        rows.add(new RowHolder(row, view, null, null, spinner, label));
        bindChoice(row.id, spinner);
    }

    private void addAction(LayoutInflater inflater, LinearLayout parent,
                           SettingsCatalog.Row row) {
        View view = inflater.inflate(R.layout.item_setting_action, parent, false);
        Button button = view.findViewById(R.id.settingAction);
        button.setText(row.titleRes);
        button.setOnClickListener(v -> handleAction(row.id));
        parent.addView(view);
    }

    private void addPermission(LayoutInflater inflater, LinearLayout parent) {
        View view = inflater.inflate(R.layout.item_setting_permission, parent, false);
        notifyPermissionStatus = view.findViewById(R.id.notifyPermissionStatus);
        btnNotifyPermission = view.findViewById(R.id.btnNotifyPermission);
        btnNotifyPermission.setOnClickListener(v -> requestNotifyPermission());
        parent.addView(view);
    }

    private void addReset(LayoutInflater inflater, LinearLayout parent) {
        View view = inflater.inflate(R.layout.item_setting_reset, parent, false);
        ((Button) view.findViewById(R.id.btnResetDefaults))
                .setOnClickListener(v -> confirmReset());
        parent.addView(view);
    }

    private void toggleCard(String cardId) {
        expandedCardId = cardId.equals(expandedCardId) ? null : cardId;
        for (CardHolder holder : cards) {
            boolean open = holder.card.id.equals(expandedCardId);
            holder.detail.setVisibility(open ? View.VISIBLE : View.GONE);
            holder.chevron.setRotation(open ? 180f : 0f);
        }
    }

    private void updateProfileUi() {
        List<CustomProfile> profiles = CustomProfileStore.loadAll(this);
        ProfileSettings current = AppProfiles.capture(this);
        boolean defaultMatched = current.equals(ProfileSettings.defaults());
        CustomProfile matched = defaultMatched
                ? null : CustomProfileRules.findCurrent(profiles, current);
        profileList.removeAllViews();
        profileEmpty.setVisibility(profiles.isEmpty() ? View.VISIBLE : View.GONE);
        LayoutInflater inflater = LayoutInflater.from(this);
        View defaultRow = inflater.inflate(R.layout.item_setting_profile, profileList, false);
        defaultRow.setSaveFromParentEnabled(false);
        RadioButton defaultRadio = defaultRow.findViewById(R.id.profileRadio);
        Button defaultOptions = defaultRow.findViewById(R.id.profileOptions);
        defaultRadio.setSaveEnabled(false);
        defaultOptions.setVisibility(View.GONE);
        defaultRadio.setText(R.string.profile_default);
        defaultRadio.setChecked(defaultMatched);
        defaultRadio.setOnClickListener(v -> applySettingsProfile(
                ProfileSettings.defaults(), getString(R.string.profile_default)));
        profileList.addView(defaultRow);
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
            options.setContentDescription(getString(
                    R.string.profile_options_desc, profile.name()));
            options.setOnClickListener(v -> showProfileOptions(v, profile));
            profileList.addView(row);
        }
        if (matched != null) {
            profileStatus.setText(getString(R.string.profile_current, matched.name()));
        } else if (defaultMatched) {
            profileStatus.setText(getString(R.string.profile_current,
                    getString(R.string.profile_default)));
        } else {
            profileStatus.setText(getString(R.string.profile_current,
                    getString(R.string.profile_custom)));
        }
    }

    private void applyCustomProfile(long id) {
        CustomProfile profile = findProfile(CustomProfileStore.loadAll(this), id);
        if (profile == null) {
            updateProfileUi();
            return;
        }
        applySettingsProfile(profile.settings(), profile.name());
    }

    private void applySettingsProfile(ProfileSettings settings, String name) {
        AppProfiles.apply(this, settings);
        syncAllModules();
        MainActivity.applySettingsLive();
        Toast.makeText(this,
                getString(R.string.toast_profile_applied, name),
                Toast.LENGTH_SHORT).show();
        if (ThemeUtil.isDark(this) != appliedDark) {
            recreate();
        } else {
            buildSettings();
        }
    }

    private void showSaveProfileDialog() {
        if (!CustomProfileRules.canAdd(CustomProfileStore.loadAll(this).size())) {
            Toast.makeText(this, R.string.profile_limit, Toast.LENGTH_LONG).show();
            return;
        }
        final ProfileSettings snapshot = AppProfiles.capture(this);
        showProfileNameDialog(R.string.profile_save_title, R.string.profile_btn_save, "", rawName -> {
            List<CustomProfile> existing = CustomProfileStore.loadAll(this);
            String error = validateProfileName(rawName, existing, null);
            if (error != null) {
                return error;
            }
            if (snapshot.equals(ProfileSettings.defaults())) {
                return getString(R.string.profile_settings_default_duplicate);
            }
            CustomProfile duplicate = CustomProfileRules.findDuplicateSettings(
                    snapshot, existing, null);
            if (duplicate != null) {
                return getString(R.string.profile_settings_duplicate, duplicate.name());
            }
            String name = CustomProfileRules.normalizeName(rawName);
            CustomProfileStore.create(this, name, snapshot);
            Toast.makeText(this,
                    getString(R.string.toast_profile_saved, name),
                    Toast.LENGTH_SHORT).show();
            buildSettings();
            return null;
        });
    }

    private void showRenameProfileDialog(CustomProfile profile) {
        showProfileNameDialog(R.string.profile_rename_title, R.string.profile_action_rename,
                profile.name(), rawName -> {
            List<CustomProfile> existing = CustomProfileStore.loadAll(this);
            String error = validateProfileName(rawName, existing, profile.id());
            if (error != null) {
                return error;
            }
            String name = CustomProfileRules.normalizeName(rawName);
            if (!CustomProfileStore.rename(this, profile.id(), name)) {
                updateProfileUi();
                return null;
            }
            Toast.makeText(this, R.string.toast_profile_renamed,
                    Toast.LENGTH_SHORT).show();
            updateProfileUi();
            return null;
        });
    }

    private void showProfileNameDialog(int titleRes, int positiveRes, String initial,
                                       NameSubmit submit) {
        View content = getLayoutInflater().inflate(R.layout.dialog_profile_name, null);
        EditText input = content.findViewById(R.id.profileNameInput);
        TextView errorView = content.findViewById(R.id.profileNameError);
        input.setFilters(new InputFilter[]{
                new InputFilter.LengthFilter(CustomProfileRules.MAX_NAME_LENGTH)});
        input.setText(initial);
        input.setSelection(input.getText().length());
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(titleRes)
                .setView(content)
                .setPositiveButton(positiveRes, null)
                .setNegativeButton(android.R.string.cancel, null)
                .create();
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
            return getString(R.string.profile_name_empty);
        }
        if (error == CustomProfileRules.NameError.TOO_LONG) {
            return getString(R.string.profile_name_too_long);
        }
        CustomProfile conflict =
                CustomProfileRules.findNameConflict(rawName, existing, ignoreId);
        String name = conflict != null
                ? conflict.name() : CustomProfileRules.normalizeName(rawName);
        return getString(R.string.profile_name_duplicate, name);
    }

    private void showProfileOptions(View anchor, CustomProfile profile) {
        PopupMenu popup = new PopupMenu(this, anchor);
        popup.getMenu().add(0, PROFILE_MENU_RENAME, 0, R.string.profile_action_rename);
        popup.getMenu().add(0, PROFILE_MENU_UPDATE, 1, R.string.profile_action_update);
        popup.getMenu().add(0, PROFILE_MENU_DELETE, 2, R.string.profile_action_delete);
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

    private void confirmUpdateProfile(CustomProfile profile) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.profile_update_title)
                .setMessage(getString(R.string.profile_update_message, profile.name()))
                .setPositiveButton(R.string.profile_btn_update,
                        (dialog, which) -> updateCustomProfile(profile.id()))
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void updateCustomProfile(long id) {
        List<CustomProfile> existing = CustomProfileStore.loadAll(this);
        CustomProfile profile = findProfile(existing, id);
        if (profile == null) {
            updateProfileUi();
            return;
        }
        ProfileSettings snapshot = AppProfiles.capture(this);
        if (snapshot.equals(ProfileSettings.defaults())) {
            Toast.makeText(this, R.string.profile_settings_default_duplicate,
                    Toast.LENGTH_LONG).show();
            return;
        }
        CustomProfile duplicate = CustomProfileRules.findDuplicateSettings(
                snapshot, existing, id);
        if (duplicate != null) {
            Toast.makeText(this,
                    getString(R.string.profile_settings_duplicate, duplicate.name()),
                    Toast.LENGTH_LONG).show();
            return;
        }
        if (!CustomProfileStore.update(this, id, snapshot)) {
            updateProfileUi();
            return;
        }
        Toast.makeText(this,
                getString(R.string.toast_profile_updated, profile.name()),
                Toast.LENGTH_SHORT).show();
        updateProfileUi();
    }

    private void confirmDeleteProfile(CustomProfile profile) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.profile_delete_title)
                .setMessage(getString(R.string.profile_delete_message, profile.name()))
                .setPositiveButton(R.string.profile_btn_delete,
                        (dialog, which) -> deleteCustomProfile(profile.id(), profile.name()))
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void deleteCustomProfile(long id, String name) {
        if (CustomProfileStore.delete(this, id)) {
            Toast.makeText(this,
                    getString(R.string.toast_profile_deleted, name),
                    Toast.LENGTH_SHORT).show();
        }
        updateProfileUi();
    }

    private static CustomProfile findProfile(List<CustomProfile> profiles, long id) {
        for (CustomProfile profile : profiles) {
            if (profile.id() == id) {
                return profile;
            }
        }
        return null;
    }

    private void refreshRows() {
        for (RowHolder holder : rows) {
            SettingsCatalog.Row row = holder.row;
            if (row.type == SettingsCatalog.Type.MODULE_TOGGLE) {
                boolean parentOn = row.parent == null
                        || AppModules.isEnabled(this, row.parent);
                holder.toggle.setEnabled(parentOn);
                if (!parentOn) {
                    holder.summary.setText(R.string.option_requires_parent);
                    holder.summary.setVisibility(View.VISIBLE);
                } else if (row.summaryRes != 0) {
                    holder.summary.setText(row.summaryRes);
                    holder.summary.setVisibility(View.VISIBLE);
                } else {
                    holder.summary.setVisibility(View.GONE);
                }
            } else if (row.type == SettingsCatalog.Type.CHOICE) {
                boolean parentOn;
                if (row.parent == null) {
                    parentOn = true;
                } else if (row.parent == ModuleId.APP_LOCK && !isDeviceSecure()) {
                    parentOn = false;
                } else {
                    parentOn = AppModules.isEnabled(this, row.parent);
                }
                holder.spinner.setEnabled(parentOn);
                float alpha = parentOn ? 1f : 0.5f;
                holder.spinner.setAlpha(alpha);
                holder.label.setAlpha(alpha);
            }
        }
    }

    private void updateCardState() {
        for (CardHolder holder : cards) {
            holder.summary.setText(summaryFor(holder.card.id));
            if (holder.card.master == null) {
                continue;
            }
            if (holder.card.master == ModuleId.APP_LOCK) {
                boolean secure = isDeviceSecure();
                boolean on = secure && AppModules.isEnabled(this, ModuleId.APP_LOCK);
                holder.toggle.setEnabled(secure);
                if (holder.disabledNote != null) {
                    holder.disabledNote.setText(secure
                            ? R.string.option_requires_parent
                            : R.string.label_app_lock_unavailable);
                    holder.disabledNote.setVisibility(
                            secure && on ? View.GONE : View.VISIBLE);
                }
            } else {
                boolean on = AppModules.isEnabled(this, holder.card.master);
                if (holder.disabledNote != null) {
                    holder.disabledNote.setText(R.string.option_requires_parent);
                    holder.disabledNote.setVisibility(on ? View.GONE : View.VISIBLE);
                }
            }
        }
    }

    private String summaryFor(String cardId) {
        if (SettingsCatalog.CARD_APPEARANCE.equals(cardId)) {
            String[] themes = getResources().getStringArray(R.array.theme_modes);
            String[] sizes = getResources().getStringArray(R.array.text_sizes);
            return getString(R.string.summary_card_appearance,
                    valueAt(themes, AppConfig.themeMode(this)),
                    state(AppModules.isEnabled(this, ModuleId.TOUCH)),
                    valueAt(sizes, AppConfig.textSize(this)));
        }
        if (SettingsCatalog.CARD_SIDEBAR.equals(cardId)) {
            if (!AppModules.isEnabled(this, ModuleId.SIDEBAR)) {
                return getString(R.string.summary_card_sidebar_off);
            }
            String[] positions = getResources().getStringArray(R.array.bar_positions);
            int positionIndex = AppConfig.barPosition(this) == AppConfig.POSITION_LEFT ? 0 : 1;
            return getString(R.string.summary_card_sidebar_on,
                    valueAt(positions, positionIndex), AppConfig.barSlots(this));
        }
        if (SettingsCatalog.CARD_NOTIFICATIONS.equals(cardId)) {
            if (!AppModules.isEnabled(this, ModuleId.NOTIFICATIONS)) {
                return getString(R.string.summary_card_notifications_off);
            }
            int types = 0;
            if (AppModules.isEnabled(this, ModuleId.NOTIFY_APPROVAL)) types++;
            if (AppModules.isEnabled(this, ModuleId.NOTIFY_QUESTION)) types++;
            if (AppModules.isEnabled(this, ModuleId.NOTIFY_PLAN)) types++;
            if (AppModules.isEnabled(this, ModuleId.NOTIFY_TURN)) types++;
            return getString(R.string.summary_card_notifications_on, types,
                    state(AppModules.isEnabled(this, ModuleId.NOTIFY_BACKGROUND)));
        }
        if (SettingsCatalog.CARD_SCREEN_GESTURES.equals(cardId)) {
            return getString(R.string.summary_card_gestures,
                    state(AppModules.isEnabled(this, ModuleId.PULL_REFRESH)),
                    state(AppModules.isEnabled(this, ModuleId.PANEL_SWIPE)),
                    state(AppModules.isEnabled(this, ModuleId.MUTE_START)),
                    state(AppModules.isEnabled(this, ModuleId.KEEP_SCREEN)));
        }
        if (SettingsCatalog.CARD_SECURITY.equals(cardId)) {
            if (!isDeviceSecure() || !AppModules.isEnabled(this, ModuleId.APP_LOCK)) {
                return getString(R.string.summary_card_security_off);
            }
            String[] timeouts = getResources().getStringArray(R.array.lock_timeout_options);
            return getString(R.string.summary_card_security_on,
                    valueAt(timeouts, lockTimeoutIndex(AppConfig.lockTimeout(this))));
        }
        if (SettingsCatalog.CARD_INTEGRATIONS.equals(cardId)) {
            return getString(R.string.summary_card_integrations,
                    state(AppModules.isEnabled(this, ModuleId.SHARE_TARGET)),
                    state(AppModules.isEnabled(this, ModuleId.SHORTCUT_RELOAD)));
        }
        if (SettingsCatalog.CARD_ACCOUNT.equals(cardId)) {
            return getString(R.string.summary_card_account);
        }
        return "";
    }

    private String state(boolean on) {
        return getString(on ? R.string.state_yes : R.string.state_no);
    }

    private static String valueAt(String[] values, int index) {
        if (values.length == 0) {
            return "";
        }
        int safe = Math.max(0, Math.min(index, values.length - 1));
        return values[safe];
    }

    private void bindChoice(String id, Spinner spinner) {
        if (SettingsCatalog.CHOICE_THEME.equals(id)) {
            bindSpinner(spinner, R.array.theme_modes,
                    AppConfig.themeMode(this), index -> {
                        AppConfig.setThemeMode(this, index);
                        if (ThemeUtil.isDark(this) != appliedDark) {
                            MainActivity.applySettingsLive();
                            recreate();
                        } else {
                            onOptionChanged();
                        }
                    });
        } else if (SettingsCatalog.CHOICE_BAR_POSITION.equals(id)) {
            int selected = AppConfig.barPosition(this) == AppConfig.POSITION_LEFT ? 0 : 1;
            bindSpinner(spinner, R.array.bar_positions, selected,
                    index -> {
                        AppConfig.setBarPosition(this,
                                index == 0 ? AppConfig.POSITION_LEFT
                                        : AppConfig.POSITION_RIGHT);
                        onOptionChanged();
                    });
        } else if (SettingsCatalog.CHOICE_BAR_SLOTS.equals(id)) {
            bindSpinner(spinner, R.array.bar_slots,
                    slotsIndex(AppConfig.barSlots(this)),
                    index -> {
                        AppConfig.setBarSlots(this, slotsFor(index));
                        onOptionChanged();
                    });
        } else if (SettingsCatalog.CHOICE_ANIMATION.equals(id)) {
            int current = AppConfig.animationDuration(this);
            int selected = current <= 150 ? 0 : current >= 300 ? 2 : 1;
            bindSpinner(spinner, R.array.animation_speeds, selected,
                    index -> {
                        AppConfig.setAnimationDuration(this, durationFor(index));
                        onOptionChanged();
                    });
        } else if (SettingsCatalog.CHOICE_TEXT_SIZE.equals(id)) {
            bindSpinner(spinner, R.array.text_sizes, AppConfig.textSize(this),
                    index -> {
                        AppConfig.setTextSize(this, index);
                        onOptionChanged();
                    });
        } else if (SettingsCatalog.CHOICE_LOCK_TIMEOUT.equals(id)) {
            bindSpinner(spinner, R.array.lock_timeout_options,
                    lockTimeoutIndex(AppConfig.lockTimeout(this)),
                    index -> {
                        AppConfig.setLockTimeout(this,
                                index >= 0 && index < LOCK_TIMEOUT_VALUES.length
                                        ? LOCK_TIMEOUT_VALUES[index]
                                        : LockRules.LOCK_ONE_MINUTE);
                        onOptionChanged();
                    });
        }
    }

    private void onOptionChanged() {
        if (binding) {
            return;
        }
        updateCardState();
        updateProfileUi();
        MainActivity.applySettingsLive();
    }

    private void bindSpinner(Spinner spinner, int arrayRes, int selected,
                             ChoiceHandler handler) {
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                this, arrayRes, android.R.layout.simple_spinner_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
        int safe = Math.max(0, Math.min(selected, adapter.getCount() - 1));
        spinner.setSelection(safe);
        spinner.post(() -> spinner.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {
                    @Override
                    public void onItemSelected(AdapterView<?> parent, View view,
                                               int position, long id) {
                        if (!binding) {
                            handler.onSelected(position);
                        }
                    }

                    @Override
                    public void onNothingSelected(AdapterView<?> parent) {
                    }
                }));
    }

    private void onModuleChanged(ModuleId id) {
        if (id == ModuleId.NOTIFICATIONS) {
            if (!AppModules.isEnabled(this, ModuleId.NOTIFICATIONS)) {
                NotificationCenter.cancelAll(this);
            }
            NotifyService.refresh(this);
        } else if (id == ModuleId.NOTIFY_BACKGROUND || id == ModuleId.NOTIFY_SCREEN_OFF) {
            NotifyService.refresh(this);
        } else if (id == ModuleId.SHARE_TARGET) {
            AppShareTarget.sync(this);
        } else if (id == ModuleId.SHORTCUT_RELOAD) {
            AppShortcuts.sync(this);
        }
        MainActivity.applySettingsLive();
    }

    private void syncAllModules() {
        if (!AppModules.isEnabled(this, ModuleId.NOTIFICATIONS)) {
            NotificationCenter.cancelAll(this);
        }
        NotifyService.refresh(this);
        AppShareTarget.sync(this);
        AppShortcuts.sync(this);
    }

    private boolean isDeviceSecure() {
        KeyguardManager manager = (KeyguardManager) getSystemService(KEYGUARD_SERVICE);
        return manager != null && manager.isDeviceSecure();
    }

    private Drawable cardBackground() {
        GradientDrawable background = new GradientDrawable();
        background.setColor(ThemeUtil.isDark(this) ? 0xFF1E1E1E : 0xFFF5F6FA);
        background.setCornerRadius(dp(12));
        return background;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onResume() {
        super.onResume();
        ThemeUtil.applySystemBars(this);
        refreshRows();
        updateCardState();
        updateProfileUi();
        updateNotifyUi();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        outState.putString(STATE_EXPANDED_CARD, expandedCardId);
        if (scrollView != null) {
            outState.putInt(STATE_SCROLL_Y, scrollView.getScrollY());
        }
        super.onSaveInstanceState(outState);
    }

    @Override
    protected void onDestroy() {
        updateCancelled = true;
        if (updateTask != null) {
            updateTask.cancel();
            updateTask = null;
        }
        dismissUpdateDialog();
        super.onDestroy();
    }

    private void updateNotifyUi() {
        if (notifyPermissionStatus == null || btnNotifyPermission == null) {
            return;
        }
        boolean granted = NotificationCenter.canPost(this);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notifyPermissionStatus.setText(granted
                    ? R.string.notify_permission_ok : R.string.notify_permission_missing);
            btnNotifyPermission.setVisibility(granted ? View.GONE : View.VISIBLE);
            btnNotifyPermission.setText(AppConfig.isNotifyAsked(this)
                    ? R.string.btn_notify_settings : R.string.btn_notify_permission);
        } else {
            notifyPermissionStatus.setText(R.string.notify_permission_ok);
            btnNotifyPermission.setVisibility(View.GONE);
        }
    }

    private void requestNotifyPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && !AppConfig.isNotifyAsked(this)) {
            AppConfig.setNotifyAsked(this, true);
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIF);
            return;
        }
        openNotificationSettings();
    }

    private void openNotificationSettings() {
        Intent intent = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
        try {
            startActivity(intent);
        } catch (Exception error) {
            Toast.makeText(this, R.string.notify_permission_missing, Toast.LENGTH_SHORT).show();
        }
    }

    private void openBatterySettings() {
        try {
            startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:" + getPackageName())));
        } catch (Exception ignored) {
            // Alguns fabricantes não expõem a tela de detalhes.
        }
    }

    private void checkForUpdates() {
        if (updateChecking || updateTask != null) {
            return;
        }
        updateChecking = true;
        showUpdateProgress(getString(R.string.update_checking), true, false);
        UpdateChecker.check(this, new UpdateChecker.Callback() {
            @Override
            public void onUpdate(UpdateRelease release) {
                updateChecking = false;
                if (isFinishing()) {
                    return;
                }
                dismissUpdateDialog();
                showUpdateAvailable(release);
            }

            @Override
            public void onUpToDate(String version) {
                updateChecking = false;
                if (isFinishing()) {
                    return;
                }
                dismissUpdateDialog();
                Toast.makeText(SetupActivity.this,
                        getString(R.string.update_up_to_date,
                                version.isEmpty() ? currentVersion : version),
                        Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onError(int messageRes) {
                updateChecking = false;
                if (isFinishing()) {
                    return;
                }
                dismissUpdateDialog();
                showUpdateError(messageRes);
            }
        });
    }

    private void showUpdateAvailable(UpdateRelease release) {
        String notes = release.notes == null ? "" : release.notes.trim();
        if (notes.length() > 600) {
            notes = notes.substring(0, 599) + "…";
        }
        String message = notes.isEmpty()
                ? getString(R.string.update_available_message_no_notes, release.version)
                : getString(R.string.update_available_message, release.version, notes);
        new AlertDialog.Builder(this)
                .setTitle(R.string.update_available_title)
                .setMessage(message)
                .setPositiveButton(R.string.btn_download_install,
                        (dialog, which) -> downloadUpdate(release))
                .setNeutralButton(R.string.btn_open_release,
                        (dialog, which) -> openReleasePage(release.releaseUrl))
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void downloadUpdate(UpdateRelease release) {
        updateCancelled = false;
        showUpdateProgress(getString(R.string.update_downloading, release.version),
                false, true);
        updateTask = UpdateDownloader.start(this, release,
                new UpdateDownloader.Listener() {
                    @Override
                    public void onProgress(int percent) {
                        if (updateCancelled || updateProgressBar == null) {
                            return;
                        }
                        if (percent < 0) {
                            updateProgressBar.setIndeterminate(true);
                            updateProgressText.setText(getString(
                                    R.string.update_downloading, release.version));
                        } else {
                            updateProgressBar.setIndeterminate(false);
                            updateProgressBar.setProgress(percent);
                            updateProgressText.setText(getString(
                                    R.string.update_downloading_progress,
                                    release.version, percent));
                        }
                    }

                    @Override
                    public void onComplete(File file) {
                        updateTask = null;
                        if (updateCancelled) {
                            return;
                        }
                        if (isFinishing()) {
                            return;
                        }
                        dismissUpdateDialog();
                        pendingUpdateFile = file;
                        requestInstall(file);
                    }

                    @Override
                    public void onError(int messageRes) {
                        updateTask = null;
                        if (updateCancelled) {
                            return;
                        }
                        if (isFinishing()) {
                            return;
                        }
                        dismissUpdateDialog();
                        showUpdateError(messageRes);
                    }
                });
    }

    private void showUpdateProgress(String message, boolean indeterminate,
                                    boolean cancelable) {
        dismissUpdateDialog();
        View view = getLayoutInflater().inflate(
                R.layout.dialog_update_progress, null);
        updateProgressText = view.findViewById(R.id.updateProgressText);
        updateProgressBar = view.findViewById(R.id.updateProgressBar);
        updateProgressText.setText(message);
        updateProgressBar.setIndeterminate(indeterminate);
        updateProgressBar.setProgress(0);
        updateDialog = new AlertDialog.Builder(this)
                .setTitle(R.string.update_progress_title)
                .setView(view)
                .setCancelable(cancelable)
                .create();
        if (cancelable) {
            updateDialog.setOnCancelListener(dialog -> cancelUpdateDownload());
        }
        updateDialog.show();
    }

    private void cancelUpdateDownload() {
        updateCancelled = true;
        if (updateTask != null) {
            updateTask.cancel();
            updateTask = null;
        }
        dismissUpdateDialog();
    }

    private void showUpdateError(int messageRes) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.update_error_title)
                .setMessage(messageRes)
                .setPositiveButton(R.string.btn_open_release,
                        (dialog, which) -> openReleasePage(UpdateChecker.RELEASES_URL))
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void openReleasePage(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception error) {
            Toast.makeText(this, R.string.toast_link, Toast.LENGTH_SHORT).show();
        }
    }

    private void requestInstall(File file) {
        if (!getPackageManager().canRequestPackageInstalls()) {
            pendingUpdateFile = file;
            try {
                startActivityForResult(new Intent(
                                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                Uri.parse("package:" + getPackageName())),
                        REQ_INSTALL_PERMISSION);
            } catch (Exception error) {
                pendingUpdateFile = null;
                showUpdateError(R.string.update_install_permission_failed);
            }
            return;
        }
        installApk(file);
    }

    private void installApk(File file) {
        try {
            Uri uri = FileProvider.getUriForFile(this,
                    getPackageName() + ".fileprovider", file);
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(uri, "application/vnd.android.package-archive");
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                    | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            pendingUpdateFile = null;
        } catch (Exception error) {
            showUpdateError(R.string.update_install_failed);
        }
    }

    private void dismissUpdateDialog() {
        if (updateDialog != null) {
            if (updateDialog.isShowing()) {
                updateDialog.dismiss();
            }
            updateDialog = null;
        }
        updateProgressText = null;
        updateProgressBar = null;
    }

    private void handleAction(String id) {
        if (SettingsCatalog.ACTION_BATTERY.equals(id)) {
            openBatterySettings();
        } else if (SettingsCatalog.ACTION_CREDENTIALS.equals(id)) {
            startActivityForResult(new Intent(SetupActivity.this, CredentialsActivity.class),
                    REQ_CREDENTIALS);
        } else if (SettingsCatalog.ACTION_RECOVERY.equals(id)) {
            finishWithAction("recovery");
        } else if (SettingsCatalog.ACTION_UPDATE.equals(id)) {
            checkForUpdates();
        } else if (SettingsCatalog.ACTION_CHANGELOG.equals(id)) {
            startActivity(new Intent(SetupActivity.this, ChangelogActivity.class));
        } else if (SettingsCatalog.ACTION_RESET.equals(id)) {
            confirmReset();
        }
    }

    private void confirmReset() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.reset_defaults_title)
                .setMessage(R.string.reset_defaults_message)
                .setPositiveButton(android.R.string.yes, (dialog, which) -> restoreDefaults())
                .setNegativeButton(android.R.string.no, null)
                .show();
    }

    private void restoreDefaults() {
        AppConfig.resetDefaults(this);
        syncAllModules();
        MainActivity.applySettingsLive();
        Toast.makeText(this, R.string.toast_defaults_restored, Toast.LENGTH_SHORT).show();
        recreate();
    }

    private static int slotsIndex(int slots) {
        return slots == 2 ? 0 : slots == 4 ? 1 : slots == 8 ? 3 : 2;
    }

    private static int slotsFor(int index) {
        return index == 0 ? 2 : index == 1 ? 4 : index == 3 ? 8 : 6;
    }

    private static int durationFor(int position) {
        if (position < 0 || position >= ANIMATION_DURATIONS.length) {
            return AppConfig.ANIMATION_DEFAULT;
        }
        return ANIMATION_DURATIONS[position];
    }

    private static int lockTimeoutIndex(int timeout) {
        int safe = LockRules.normalizeTimeout(timeout);
        for (int index = 0; index < LOCK_TIMEOUT_VALUES.length; index++) {
            if (LOCK_TIMEOUT_VALUES[index] == safe) {
                return index;
            }
        }
        return 0;
    }

    private void finishWithAction(String action) {
        Intent result = new Intent();
        result.putExtra("action", action);
        setResult(RESULT_OK, result);
        finish();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions,
                                           int[] grantResults) {
        if (requestCode == REQ_NOTIF) {
            boolean granted = grantResults.length > 0
                    && grantResults[0] == PackageManager.PERMISSION_GRANTED;
            if (granted) {
                NotifyService.refresh(this);
            }
            updateNotifyUi();
            refreshRows();
            return;
        }
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode == REQ_INSTALL_PERMISSION) {
            if (getPackageManager().canRequestPackageInstalls()
                    && pendingUpdateFile != null) {
                File file = pendingUpdateFile;
                pendingUpdateFile = null;
                installApk(file);
            } else {
                pendingUpdateFile = null;
                Toast.makeText(this, R.string.update_permission_needed,
                        Toast.LENGTH_LONG).show();
            }
            return;
        }
        if (requestCode == REQ_CREDENTIALS) {
            if (resultCode == RESULT_OK) {
                finishWithAction("credentials");
            }
            return;
        }
        super.onActivityResult(requestCode, resultCode, data);
    }
}
