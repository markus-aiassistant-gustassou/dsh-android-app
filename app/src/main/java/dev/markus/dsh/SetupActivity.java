package dev.markus.dsh;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.Spinner;

/**
 * Tela de configuração: tema, barra, animação, tela ligada, silêncio e atalhos.
 */
public class SetupActivity extends Activity {

    private static final int REQ_CREDENTIALS = 2001;
    private Spinner themeSpinner;
    private Spinner positionSpinner;
    private Spinner animationSpinner;
    private CheckBox checkKeepScreen;
    private CheckBox checkMuted;
    private CheckBox checkShowMute;
    private static final int[] ANIMATION_DURATIONS = {120, 200, 350};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeUtil.apply(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_setup);

        themeSpinner = findViewById(R.id.spinTheme);
        positionSpinner = findViewById(R.id.spinPosition);
        animationSpinner = findViewById(R.id.spinAnimation);
        checkKeepScreen = findViewById(R.id.checkKeepScreen);
        checkMuted = findViewById(R.id.checkMuted);
        checkShowMute = findViewById(R.id.checkShowMute);

        setupThemeSpinner();
        setupPositionSpinner();
        setupAnimationSpinner();
        checkKeepScreen.setChecked(AppConfig.isKeepScreenOn(this));
        checkMuted.setChecked(AppConfig.isMuted(this));
        checkShowMute.setChecked(AppConfig.isShowMute(this));
        checkKeepScreen.setOnCheckedChangeListener((buttonView, isChecked) ->
                AppConfig.setKeepScreenOn(SetupActivity.this, isChecked));
        checkMuted.setOnCheckedChangeListener((buttonView, isChecked) ->
                AppConfig.setMuted(SetupActivity.this, isChecked));
        checkShowMute.setOnCheckedChangeListener((buttonView, isChecked) ->
                AppConfig.setShowMute(SetupActivity.this, isChecked));

        findViewById(R.id.btnCredentials).setOnClickListener(v -> startActivityForResult(
                new Intent(SetupActivity.this, CredentialsActivity.class), REQ_CREDENTIALS));
        findViewById(R.id.btnRecovery).setOnClickListener(v -> finishWithAction("recovery"));
        findViewById(R.id.btnReload).setOnClickListener(v -> finishWithAction("reload"));
        findViewById(R.id.btnSaveSettings).setOnClickListener(v -> save());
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
        positionSpinner.setSelection(AppConfig.barPosition(this));
        positionSpinner.post(() -> positionSpinner.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {
                    @Override
                    public void onItemSelected(AdapterView<?> parent, View view, int selected, long id) {
                        AppConfig.setBarPosition(SetupActivity.this, selected);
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

    private static int durationFor(int position) {
        if (position < 0 || position >= ANIMATION_DURATIONS.length) {
            return AppConfig.ANIMATION_DEFAULT;
        }
        return ANIMATION_DURATIONS[position];
    }

    private void save() {
        AppConfig.setThemeMode(this, themeSpinner.getSelectedItemPosition());
        AppConfig.setBarPosition(this, positionSpinner.getSelectedItemPosition());
        AppConfig.setAnimationDuration(this, durationFor(animationSpinner.getSelectedItemPosition()));
        AppConfig.setKeepScreenOn(this, checkKeepScreen.isChecked());
        AppConfig.setMuted(this, checkMuted.isChecked());
        AppConfig.setShowMute(this, checkShowMute.isChecked());
        setResult(RESULT_OK, new Intent());
        finish();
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
