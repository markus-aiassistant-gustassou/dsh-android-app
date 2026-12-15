package dev.markus.dsh;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.KeyguardManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

/**
 * Tela de configuração com perfis e cartões expansíveis, gerada a partir do
 * SettingsCatalog. O registro de módulos continua sendo a fonte dos valores.
 */
public class SetupActivity extends Activity {

    private static final int REQ_CREDENTIALS = 2001;
    private static final int REQ_NOTIF = 2002;
    private static final String STATE_EXPANDED_CARD = "expandedCardId";
    private static final String STATE_SCROLL_Y = "scrollY";

    private interface ChoiceHandler {
        void onSelected(int index);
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
    private ProfileSection profileSection;
    private TextView notifyPermissionStatus;
    private Button btnNotifyPermission;
    private UpdateFlow updateFlow;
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
        LinearLayout profileList = findViewById(R.id.profileList);
        TextView profileStatus = findViewById(R.id.profileStatus);
        TextView profileEmpty = findViewById(R.id.profileEmpty);
        profileSection = new ProfileSection(this, profileList, profileStatus, profileEmpty,
                new ProfileSection.Listener() {
                    @Override
                    public void onApplyProfile(ProfileSettings settings, String name) {
                        applySettingsProfile(settings, name);
                    }

                    @Override
                    public void onProfileSaved() {
                        rebuildUi();
                    }
                });
        Button btnSaveProfile = findViewById(R.id.btnSaveProfile);
        btnSaveProfile.setOnClickListener(v -> profileSection.showSaveDialog());
        TextView versionInfo = findViewById(R.id.versionInfo);
        String version = "";
        try {
            version = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception ignored) {
            // sem versão: o texto fica só "Versão"
        }
        versionInfo.setText(getString(R.string.version_info, version));
        updateFlow = new UpdateFlow(this, version);
        rebuildUi();
        if (savedInstanceState != null) {
            int scrollY = savedInstanceState.getInt(STATE_SCROLL_Y, 0);
            scrollView.post(() -> scrollView.scrollTo(0, scrollY));
        }
    }

    private void rebuildUi() {
        buildSettings();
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
        profileSection.refresh();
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
                profileSection.refresh();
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
            profileSection.refresh();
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
            rebuildUi();
        }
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
                    valueAt(timeouts, SettingOptions.lockTimeoutIndex(
                            AppConfig.lockTimeout(this))));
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
            int selected = SettingOptions.barPositionIndex(AppConfig.barPosition(this));
            bindSpinner(spinner, R.array.bar_positions, selected,
                    index -> {
                        AppConfig.setBarPosition(this, SettingOptions.barPositionFor(index));
                        onOptionChanged();
                    });
        } else if (SettingsCatalog.CHOICE_BAR_SLOTS.equals(id)) {
            bindSpinner(spinner, R.array.bar_slots,
                    SettingOptions.slotsIndex(AppConfig.barSlots(this)),
                    index -> {
                        AppConfig.setBarSlots(this, SettingOptions.slotsFor(index));
                        onOptionChanged();
                    });
        } else if (SettingsCatalog.CHOICE_ANIMATION.equals(id)) {
            int selected = SettingOptions.animationIndex(
                    AppConfig.animationDuration(this));
            bindSpinner(spinner, R.array.animation_speeds, selected,
                    index -> {
                        AppConfig.setAnimationDuration(this, SettingOptions.durationFor(index));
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
                    SettingOptions.lockTimeoutIndex(AppConfig.lockTimeout(this)),
                    index -> {
                        AppConfig.setLockTimeout(this, SettingOptions.lockTimeoutFor(index));
                        onOptionChanged();
                    });
        }
    }

    private void onOptionChanged() {
        if (binding) {
            return;
        }
        updateCardState();
        profileSection.refresh();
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
        profileSection.refresh();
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
        if (updateFlow != null) {
            updateFlow.onDestroy();
        }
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

    private void handleAction(String id) {
        if (SettingsCatalog.ACTION_BATTERY.equals(id)) {
            openBatterySettings();
        } else if (SettingsCatalog.ACTION_CREDENTIALS.equals(id)) {
            startActivityForResult(new Intent(SetupActivity.this, CredentialsActivity.class),
                    REQ_CREDENTIALS);
        } else if (SettingsCatalog.ACTION_RECOVERY.equals(id)) {
            finishWithAction("recovery");
        } else if (SettingsCatalog.ACTION_UPDATE.equals(id)) {
            updateFlow.checkForUpdates();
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
        if (updateFlow != null
                && updateFlow.onActivityResult(requestCode, resultCode, data)) {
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
