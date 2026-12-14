package dev.markus.dsh;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.Spinner;
import android.widget.TextView;

/**
 * Tela de configuração: tema, barra, animação, tela ligada, silêncio e atalhos.
 */
public class SetupActivity extends Activity {

    private static final int REQ_CREDENTIALS = 2001;
    private Spinner themeSpinner;
    private Spinner positionSpinner;
    private Spinner barSlotsSpinner;
    private Spinner animationSpinner;
    private CheckBox checkKeepScreen;
    private CheckBox checkMuted;
    private CheckBox checkShowMute;
    private CheckBox checkShowReload;
    private CheckBox checkPullRefresh;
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
        checkKeepScreen = findViewById(R.id.checkKeepScreen);
        checkMuted = findViewById(R.id.checkMuted);
        checkShowMute = findViewById(R.id.checkShowMute);
        checkShowReload = findViewById(R.id.checkShowReload);
        checkPullRefresh = findViewById(R.id.checkPullRefresh);

        setupThemeSpinner();
        setupPositionSpinner();
        setupBarSlotsSpinner();
        setupAnimationSpinner();
        checkKeepScreen.setChecked(AppConfig.isKeepScreenOn(this));
        checkMuted.setChecked(AppConfig.isMuted(this));
        checkShowMute.setChecked(AppConfig.isShowMute(this));
        checkShowReload.setChecked(AppConfig.isShowReload(this));
        checkPullRefresh.setChecked(AppConfig.isPullRefresh(this));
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
