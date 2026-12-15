package dev.markus.dsh;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.KeyguardManager;
import android.content.Intent;
import android.content.pm.PackageManager;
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
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

/**
 * Tela de configuração montada a partir do SettingsCatalog. Cada módulo tem
 * um interruptor mestre e suas opções dependem dele.
 */
public class SetupActivity extends Activity {

    private static final int REQ_CREDENTIALS = 2001;
    private static final int REQ_NOTIF = 2002;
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

    private static final class RowHolder {
        final SettingsCatalog.Row row;
        final View view;
        final CheckBox toggle;
        final TextView summary;
        final Spinner spinner;

        RowHolder(SettingsCatalog.Row row, View view, CheckBox toggle,
                  TextView summary, Spinner spinner) {
            this.row = row;
            this.view = view;
            this.toggle = toggle;
            this.summary = summary;
            this.spinner = spinner;
        }
    }

    private LinearLayout container;
    private TextView notifyPermissionStatus;
    private Button btnNotifyPermission;
    private final List<RowHolder> rows = new ArrayList<>();
    private boolean binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeUtil.apply(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_setup);
        container = findViewById(R.id.settingsContainer);
        TextView versionInfo = findViewById(R.id.versionInfo);
        String version = "";
        try {
            version = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception ignored) {
            // sem versão: o texto fica só "Versão"
        }
        versionInfo.setText(getString(R.string.version_info, version));
        buildSettings();
    }

    private void buildSettings() {
        binding = true;
        rows.clear();
        container.removeAllViews();
        notifyPermissionStatus = null;
        btnNotifyPermission = null;
        LayoutInflater inflater = LayoutInflater.from(this);
        for (SettingsCatalog.Row row : SettingsCatalog.rows()) {
            switch (row.type) {
                case SECTION:
                    addSection(inflater, row);
                    break;
                case MODULE_TOGGLE:
                    addToggle(inflater, row);
                    break;
                case CHOICE:
                    addChoice(inflater, row);
                    break;
                case ACTION:
                    addAction(inflater, row);
                    break;
                case PERMISSION:
                    addPermission(inflater);
                    break;
                case RESET:
                    addReset(inflater);
                    break;
                default:
                    break;
            }
        }
        binding = false;
        refreshRows();
        updateNotifyUi();
    }

    private void addSection(LayoutInflater inflater, SettingsCatalog.Row row) {
        View view = inflater.inflate(R.layout.item_setting_section, container, false);
        ((TextView) view.findViewById(R.id.sectionTitle)).setText(row.titleRes);
        container.addView(view);
    }

    private void addToggle(LayoutInflater inflater, SettingsCatalog.Row row) {
        View view = inflater.inflate(R.layout.item_setting_toggle, container, false);
        CheckBox toggle = view.findViewById(R.id.settingToggle);
        TextView summary = view.findViewById(R.id.settingSummary);
        view.setSaveFromParentEnabled(false);
        toggle.setSaveEnabled(false);
        RowHolder holder = new RowHolder(row, view, toggle, summary, null);
        toggle.setChecked(AppModules.rawEnabled(this, row.module));
        toggle.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (binding) {
                return;
            }
            AppModules.setEnabled(SetupActivity.this, row.module, isChecked);
            onModuleChanged(row.module);
            refreshRows();
            updateNotifyUi();
        });
        container.addView(view);
        rows.add(holder);
    }

    private void addChoice(LayoutInflater inflater, SettingsCatalog.Row row) {
        View view = inflater.inflate(R.layout.item_setting_choice, container, false);
        TextView label = view.findViewById(R.id.settingLabel);
        Spinner spinner = view.findViewById(R.id.settingSpinner);
        view.setSaveFromParentEnabled(false);
        spinner.setSaveEnabled(false);
        label.setText(row.titleRes);
        container.addView(view);
        rows.add(new RowHolder(row, view, null, null, spinner));
        bindChoice(row.id, spinner);
    }

    private void addAction(LayoutInflater inflater, SettingsCatalog.Row row) {
        View view = inflater.inflate(R.layout.item_setting_action, container, false);
        Button button = view.findViewById(R.id.settingAction);
        button.setText(row.titleRes);
        button.setOnClickListener(v -> handleAction(row.id));
        container.addView(view);
    }

    private void addPermission(LayoutInflater inflater) {
        View view = inflater.inflate(R.layout.item_setting_permission, container, false);
        notifyPermissionStatus = view.findViewById(R.id.notifyPermissionStatus);
        btnNotifyPermission = view.findViewById(R.id.btnNotifyPermission);
        btnNotifyPermission.setOnClickListener(v -> requestNotifyPermission());
        container.addView(view);
    }

    private void addReset(LayoutInflater inflater) {
        View view = inflater.inflate(R.layout.item_setting_reset, container, false);
        ((Button) view.findViewById(R.id.btnResetDefaults))
                .setOnClickListener(v -> confirmReset());
        container.addView(view);
    }

    private void bindChoice(String id, Spinner spinner) {
        if (SettingsCatalog.CHOICE_THEME.equals(id)) {
            bindSpinner(spinner, R.array.theme_modes,
                    AppConfig.themeMode(this), index -> AppConfig.setThemeMode(this, index));
        } else if (SettingsCatalog.CHOICE_BAR_POSITION.equals(id)) {
            int selected = AppConfig.barPosition(this) == AppConfig.POSITION_LEFT ? 0 : 1;
            bindSpinner(spinner, R.array.bar_positions, selected,
                    index -> AppConfig.setBarPosition(this,
                            index == 0 ? AppConfig.POSITION_LEFT : AppConfig.POSITION_RIGHT));
        } else if (SettingsCatalog.CHOICE_BAR_SLOTS.equals(id)) {
            bindSpinner(spinner, R.array.bar_slots,
                    slotsIndex(AppConfig.barSlots(this)),
                    index -> AppConfig.setBarSlots(this, slotsFor(index)));
        } else if (SettingsCatalog.CHOICE_ANIMATION.equals(id)) {
            int current = AppConfig.animationDuration(this);
            int selected = current <= 150 ? 0 : current >= 300 ? 2 : 1;
            bindSpinner(spinner, R.array.animation_speeds, selected,
                    index -> AppConfig.setAnimationDuration(this, durationFor(index)));
        } else if (SettingsCatalog.CHOICE_TEXT_SIZE.equals(id)) {
            bindSpinner(spinner, R.array.text_sizes, AppConfig.textSize(this),
                    index -> AppConfig.setTextSize(this, index));
        } else if (SettingsCatalog.CHOICE_LOCK_TIMEOUT.equals(id)) {
            bindSpinner(spinner, R.array.lock_timeout_options,
                    lockTimeoutIndex(AppConfig.lockTimeout(this)),
                    index -> AppConfig.setLockTimeout(this,
                            index >= 0 && index < LOCK_TIMEOUT_VALUES.length
                                    ? LOCK_TIMEOUT_VALUES[index]
                                    : LockRules.LOCK_ONE_MINUTE));
        }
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

    private void refreshRows() {
        for (RowHolder holder : rows) {
            SettingsCatalog.Row row = holder.row;
            if (row.type == SettingsCatalog.Type.MODULE_TOGGLE) {
                boolean parentOn = row.parent == null
                        || AppModules.isEnabled(this, row.parent);
                boolean secure = row.module != ModuleId.APP_LOCK || isDeviceSecure();
                holder.toggle.setEnabled(parentOn && secure);
                if (row.module == ModuleId.APP_LOCK) {
                    holder.toggle.setText(secure
                            ? R.string.label_app_lock
                            : R.string.label_app_lock_unavailable);
                    if (row.summaryRes != 0) {
                        holder.summary.setText(row.summaryRes);
                        holder.summary.setVisibility(secure ? View.VISIBLE : View.GONE);
                    }
                } else {
                    holder.toggle.setText(row.titleRes);
                    if (!parentOn) {
                        holder.summary.setText(R.string.option_requires_parent);
                        holder.summary.setVisibility(View.VISIBLE);
                    } else if (row.summaryRes != 0) {
                        holder.summary.setText(row.summaryRes);
                        holder.summary.setVisibility(View.VISIBLE);
                    } else {
                        holder.summary.setVisibility(View.GONE);
                    }
                }
            } else if (row.type == SettingsCatalog.Type.CHOICE) {
                boolean visible;
                if (row.parent == null) {
                    visible = true;
                } else if (row.parent == ModuleId.APP_LOCK && !isDeviceSecure()) {
                    visible = false;
                } else {
                    visible = AppModules.isEnabled(this, row.parent);
                }
                holder.view.setVisibility(visible ? View.VISIBLE : View.GONE);
            }
        }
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
    }

    private boolean isDeviceSecure() {
        KeyguardManager manager = (KeyguardManager) getSystemService(KEYGUARD_SERVICE);
        return manager != null && manager.isDeviceSecure();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshRows();
        updateNotifyUi();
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
        } else if (SettingsCatalog.ACTION_CHANGELOG.equals(id)) {
            startActivity(new Intent(SetupActivity.this, ChangelogActivity.class));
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
        AppShareTarget.sync(this);
        AppShortcuts.sync(this);
        NotifyService.refresh(this);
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
        if (requestCode == REQ_CREDENTIALS) {
            if (resultCode == RESULT_OK) {
                finishWithAction("credentials");
            }
            return;
        }
        super.onActivityResult(requestCode, resultCode, data);
    }
}
