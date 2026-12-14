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
 * Ajustes de exibição e comportamento: posição da barra, animação e botões.
 */
public class SetupActivity extends Activity {

    private Spinner animationSpinner;
    private Spinner positionSpinner;
    private CheckBox checkMuted;
    private CheckBox checkShowMute;
    private CheckBox checkShowFullscreen;
    private static final int[] ANIMATION_DURATIONS = {120, 200, 350};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeUtil.apply(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_setup);

        animationSpinner = findViewById(R.id.spinAnimation);
        positionSpinner = findViewById(R.id.spinPosition);
        checkMuted = findViewById(R.id.checkMuted);
        checkShowMute = findViewById(R.id.checkShowMute);
        checkShowFullscreen = findViewById(R.id.checkShowFullscreen);

        setupAnimationSpinner();
        setupPositionSpinner();
        checkMuted.setChecked(AppConfig.isMuted(this));
        checkShowMute.setChecked(AppConfig.isShowMute(this));
        checkShowFullscreen.setChecked(AppConfig.isShowFullscreen(this));
        checkMuted.setOnCheckedChangeListener((buttonView, isChecked) ->
                AppConfig.setMuted(SetupActivity.this, isChecked));
        checkShowMute.setOnCheckedChangeListener((buttonView, isChecked) ->
                AppConfig.setShowMute(SetupActivity.this, isChecked));
        checkShowFullscreen.setOnCheckedChangeListener((buttonView, isChecked) ->
                AppConfig.setShowFullscreen(SetupActivity.this, isChecked));
        findViewById(R.id.btnSaveSettings).setOnClickListener(v -> save());
    }

    private void setupAnimationSpinner() {
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                this, R.array.animation_speeds, android.R.layout.simple_spinner_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        animationSpinner.setAdapter(adapter);
        int current = AppConfig.animationDuration(this);
        int position = current <= 150 ? 0 : current >= 300 ? 2 : 1;
        animationSpinner.setSelection(position);
        // O listener entra depois da primeira montagem para o disparo inicial
        // do Spinner não sobrescrever a velocidade salva.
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

    private void setupPositionSpinner() {
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                this, R.array.bar_positions, android.R.layout.simple_spinner_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        positionSpinner.setAdapter(adapter);
        positionSpinner.setSelection(AppConfig.barPosition(this));
        // Mesmo cuidado do spinner de velocidade: o disparo inicial não pode
        // sobrescrever a posição salva.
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

    private void save() {
        AppConfig.setAnimationDuration(this, durationFor(animationSpinner.getSelectedItemPosition()));
        AppConfig.setBarPosition(this, positionSpinner.getSelectedItemPosition());
        AppConfig.setMuted(this, checkMuted.isChecked());
        AppConfig.setShowMute(this, checkShowMute.isChecked());
        AppConfig.setShowFullscreen(this, checkShowFullscreen.isChecked());
        setResult(RESULT_OK, new Intent());
        finish();
    }
}
