package dev.markus.dsh;

import android.Manifest;
import android.app.Activity;
import android.app.KeyguardManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Build;
import android.provider.Settings;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

/**
 * Tela de configuração: tema, barra, animação, tela ligada, silêncio e atalhos.
 */
public class SetupActivity extends Activity {

    private static final int REQ_CREDENTIALS = 2001;
    private static final int REQ_NOTIF = 2002;
    private Spinner themeSpinner;
    private Spinner positionSpinner;
    private Spinner barSlotsSpinner;
    private Spinner animationSpinner;
    private Spinner textSizeSpinner;
    private CheckBox checkKeepScreen;
    private CheckBox checkMuted;
    private CheckBox checkShowMute;
    private CheckBox checkShowReload;
    private CheckBox checkPullRefresh;
    private CheckBox checkTouchMode;
    private CheckBox checkNotifyAttention;
    private CheckBox checkNotifyTurn;
    private CheckBox checkNotifyBackground;
    private CheckBox checkNotifyScreenOff;
    private CheckBox checkNotifyPrivate;
    private CheckBox checkAppLock;
    private TextView notifyPermissionStatus;
    private Button btnNotifyPermission;
    private static final int[] ANIMATION_DURATIONS = {120, 200, 350};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeUtil.apply(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_setup);

        themeSpinner = findViewById(R.id.spinTheme);
        positionSpinner = findViewById(R.id.spinPosition);
        barSlotsSpinner = findViewById(R.id.spinBarSlots);
        animationSpinner = findViewById(R.id.spinAnimation);
        textSizeSpinner = findViewById(R.id.spinTextSize);
        checkKeepScreen = findViewById(R.id.checkKeepScreen);
        checkMuted = findViewById(R.id.checkMuted);
        checkShowMute = findViewById(R.id.checkShowMute);
        checkShowReload = findViewById(R.id.checkShowReload);
        checkPullRefresh = findViewById(R.id.checkPullRefresh);
        checkTouchMode = findViewById(R.id.checkTouchMode);
        checkNotifyAttention = findViewById(R.id.checkNotifyAttention);
        checkNotifyTurn = findViewById(R.id.checkNotifyTurn);
        checkNotifyBackground = findViewById(R.id.checkNotifyBackground);
        checkNotifyScreenOff = findViewById(R.id.checkNotifyScreenOff);
        checkNotifyPrivate = findViewById(R.id.checkNotifyPrivate);
        checkAppLock = findViewById(R.id.checkAppLock);
        notifyPermissionStatus = findViewById(R.id.notifyPermissionStatus);
        btnNotifyPermission = findViewById(R.id.btnNotifyPermission);

        setupThemeSpinner();
        setupPositionSpinner();
        setupBarSlotsSpinner();
        setupAnimationSpinner();
        setupTextSizeSpinner();
        checkKeepScreen.setChecked(AppConfig.isKeepScreenOn(this));
        checkMuted.setChecked(AppConfig.isMuted(this));
        checkShowMute.setChecked(AppConfig.isShowMute(this));
        checkShowReload.setChecked(AppConfig.isShowReload(this));
        checkPullRefresh.setChecked(AppConfig.isPullRefresh(this));
        checkTouchMode.setChecked(AppConfig.isTouchMode(this));
        checkNotifyAttention.setChecked(AppConfig.isNotifyAttention(this));
        checkNotifyTurn.setChecked(AppConfig.isNotifyTurn(this));
        checkNotifyBackground.setChecked(AppConfig.isNotifyBackground(this));
        checkNotifyScreenOff.setChecked(AppConfig.isNotifyScreenOff(this));
        checkNotifyPrivate.setChecked(AppConfig.isNotifyPrivate(this));
        setupAppLock();
        checkKeepScreen.setOnCheckedChangeListener((buttonView, isChecked) ->
                AppConfig.setKeepScreenOn(SetupActivity.this, isChecked));
        checkMuted.setOnCheckedChangeListener((buttonView, isChecked) ->
                AppConfig.setMuted(SetupActivity.this, isChecked));
        checkShowMute.setOnCheckedChangeListener((buttonView, isChecked) ->
                AppConfig.setShowMute(SetupActivity.this, isChecked));
        checkShowReload.setOnCheckedChangeListener((buttonView, isChecked) ->
                AppConfig.setShowReload(SetupActivity.this, isChecked));
        checkPullRefresh.setOnCheckedChangeListener((buttonView, isChecked) ->
                AppConfig.setPullRefresh(SetupActivity.this, isChecked));
        checkTouchMode.setOnCheckedChangeListener((buttonView, isChecked) ->
                AppConfig.setTouchMode(SetupActivity.this, isChecked));
        checkNotifyAttention.setOnCheckedChangeListener((buttonView, isChecked) ->
                AppConfig.setNotifyAttention(SetupActivity.this, isChecked));
        checkNotifyTurn.setOnCheckedChangeListener((buttonView, isChecked) ->
                AppConfig.setNotifyTurn(SetupActivity.this, isChecked));
        checkNotifyBackground.setOnCheckedChangeListener((buttonView, isChecked) -> {
            AppConfig.setNotifyBackground(SetupActivity.this, isChecked);
            if (!isChecked) {
                AppConfig.setNotifyScreenOff(SetupActivity.this, false);
                checkNotifyScreenOff.setChecked(false);
            }
            NotifyService.refresh(SetupActivity.this);
            updateNotifyUi();
        });
        checkNotifyScreenOff.setOnCheckedChangeListener((buttonView, isChecked) -> {
            AppConfig.setNotifyScreenOff(SetupActivity.this, isChecked);
            NotifyService.refresh(SetupActivity.this);
        });
        checkNotifyPrivate.setOnCheckedChangeListener((buttonView, isChecked) ->
                AppConfig.setNotifyPrivate(SetupActivity.this, isChecked));
        checkAppLock.setOnCheckedChangeListener((buttonView, isChecked) ->
                AppConfig.setAppLock(SetupActivity.this, isChecked));
        btnNotifyPermission.setOnClickListener(v -> requestNotifyPermission());
        findViewById(R.id.btnBatterySettings).setOnClickListener(v -> openBatterySettings());
        findViewById(R.id.btnChangelog).setOnClickListener(v ->
                startActivity(new Intent(SetupActivity.this, ChangelogActivity.class)));
        updateNotifyUi();

        TextView versionInfo = findViewById(R.id.versionInfo);
        String version = "";
        try {
            version = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception ignored) {
            // sem versão: o texto fica só "Versão"
        }
        versionInfo.setText(getString(R.string.version_info, version));

        findViewById(R.id.btnCredentials).setOnClickListener(v -> startActivityForResult(
                new Intent(SetupActivity.this, CredentialsActivity.class), REQ_CREDENTIALS));
        findViewById(R.id.btnRecovery).setOnClickListener(v -> finishWithAction("recovery"));
    }

    private void setupAppLock() {
        KeyguardManager manager = (KeyguardManager) getSystemService(KEYGUARD_SERVICE);
        boolean secure = manager != null && manager.isDeviceSecure();
        checkAppLock.setChecked(AppConfig.isAppLock(this));
        checkAppLock.setEnabled(secure);
        checkAppLock.setText(secure
                ? R.string.label_app_lock : R.string.label_app_lock_unavailable);
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateNotifyUi();
    }

    private void updateNotifyUi() {
        if (checkNotifyScreenOff != null) {
            checkNotifyScreenOff.setEnabled(AppConfig.isNotifyBackground(this));
        }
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

    private void setupThemeSpinner() {
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                this, R.array.theme_modes, android.R.layout.simple_spinner_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        themeSpinner.setAdapter(adapter);
        themeSpinner.setSelection(AppConfig.themeMode(this));
        themeSpinner.post(() -> themeSpinner.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {
                    @Override
                    public void onItemSelected(AdapterView<?> parent, View view, int selected, long id) {
                        AppConfig.setThemeMode(SetupActivity.this, selected);
                    }

                    @Override
                    public void onNothingSelected(AdapterView<?> parent) {
                    }
                }));
    }

    private void setupPositionSpinner() {
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                this, R.array.bar_positions, android.R.layout.simple_spinner_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        positionSpinner.setAdapter(adapter);
        positionSpinner.setSelection(
                AppConfig.barPosition(this) == AppConfig.POSITION_LEFT ? 0 : 1);
        positionSpinner.post(() -> positionSpinner.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {
                    @Override
                    public void onItemSelected(AdapterView<?> parent, View view, int selected, long id) {
                        AppConfig.setBarPosition(SetupActivity.this, selected == 0
                                ? AppConfig.POSITION_LEFT : AppConfig.POSITION_RIGHT);
                    }

                    @Override
                    public void onNothingSelected(AdapterView<?> parent) {
                    }
                }));
    }

    private void setupAnimationSpinner() {
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                this, R.array.animation_speeds, android.R.layout.simple_spinner_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        animationSpinner.setAdapter(adapter);
        int current = AppConfig.animationDuration(this);
        int position = current <= 150 ? 0 : current >= 300 ? 2 : 1;
        animationSpinner.setSelection(position);
        animationSpinner.post(() -> animationSpinner.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {
                    @Override
                    public void onItemSelected(AdapterView<?> parent, View view, int selected, long id) {
                        AppConfig.setAnimationDuration(SetupActivity.this, durationFor(selected));
                    }

                    @Override
                    public void onNothingSelected(AdapterView<?> parent) {
                    }
                }));
    }

    private void setupBarSlotsSpinner() {
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                this, R.array.bar_slots, android.R.layout.simple_spinner_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        barSlotsSpinner.setAdapter(adapter);
        barSlotsSpinner.setSelection(slotsIndex(AppConfig.barSlots(this)));
        barSlotsSpinner.post(() -> barSlotsSpinner.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {
                    @Override
                    public void onItemSelected(AdapterView<?> parent, View view, int selected, long id) {
                        AppConfig.setBarSlots(SetupActivity.this, slotsFor(selected));
                    }

                    @Override
                    public void onNothingSelected(AdapterView<?> parent) {
                    }
                }));
    }

    private void setupTextSizeSpinner() {
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                this, R.array.text_sizes, android.R.layout.simple_spinner_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        textSizeSpinner.setAdapter(adapter);
        textSizeSpinner.setSelection(AppConfig.textSize(this));
        textSizeSpinner.post(() -> textSizeSpinner.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {
                    @Override
                    public void onItemSelected(AdapterView<?> parent, View view, int selected, long id) {
                        AppConfig.setTextSize(SetupActivity.this, selected);
                    }

                    @Override
                    public void onNothingSelected(AdapterView<?> parent) {
                    }
                }));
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

    private void finishWithAction(String action) {
        Intent result = new Intent();
        result.putExtra("action", action);
        setResult(RESULT_OK, result);
        finish();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        if (requestCode == REQ_NOTIF) {
            boolean granted = grantResults.length > 0
                    && grantResults[0] == PackageManager.PERMISSION_GRANTED;
            if (granted) {
                NotifyService.refresh(this);
            }
            updateNotifyUi();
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
