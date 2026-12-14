package dev.markus.dsh;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
import android.view.View;
import android.webkit.CookieManager;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * Tela de configuração: endereço do proxy, usuário e senha do Basic Auth.
 *
 * O botão de teste consulta /__dsh-status com as credenciais informadas, então
 * o usuário descobre na hora se o endereço e a senha estão certos.
 */
public class SetupActivity extends Activity {

    private EditText urlField;
    private EditText userField;
    private EditText passField;
    private TextView status;
    private Button testButton;
    private Spinner animationSpinner;
    private Spinner positionSpinner;
    private CheckBox checkMuted;
    private CheckBox checkShowMute;
    private CheckBox checkShowFullscreen;
    private final Handler main = new Handler(Looper.getMainLooper());
    private static final int[] ANIMATION_DURATIONS = {120, 200, 350};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeUtil.apply(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_setup);

        urlField = findViewById(R.id.fieldUrl);
        userField = findViewById(R.id.fieldUser);
        passField = findViewById(R.id.fieldPass);
        status = findViewById(R.id.status);
        testButton = findViewById(R.id.btnTest);
        animationSpinner = findViewById(R.id.spinAnimation);
        positionSpinner = findViewById(R.id.spinPosition);
        checkMuted = findViewById(R.id.checkMuted);
        checkShowMute = findViewById(R.id.checkShowMute);
        checkShowFullscreen = findViewById(R.id.checkShowFullscreen);

        urlField.setText(AppConfig.url(this));
        userField.setText(AppConfig.user(this));
        passField.setText(AppConfig.pass(this));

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
        testButton.setOnClickListener(v -> test());
        findViewById(R.id.btnSave).setOnClickListener(v -> save());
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

    private void test() {
        String url = AppConfig.normalize(urlField.getText().toString());
        String error = AppConfig.validate(url);
        if (error != null) {
            status.setText(error);
            return;
        }
        final String user = userField.getText().toString().trim();
        final String pass = passField.getText().toString();
        status.setText(R.string.test_connecting);
        testButton.setEnabled(false);

        new Thread(() -> {
            String message;
            try {
                URL target = new URL(url + "/__dsh-status");
                HttpURLConnection conn = (HttpURLConnection) target.openConnection();
                conn.setConnectTimeout(6000);
                conn.setReadTimeout(6000);
                conn.setRequestProperty("Authorization", basic(user, pass));
                int code = conn.getResponseCode();
                if (code == 200) {
                    String body = read(conn.getInputStream());
                    String version = "";
                    try {
                        version = new JSONObject(body).optString("dsh", "");
                    } catch (Exception ignored) {
                        // resposta sem JSON: mostra a versão desconhecida
                    }
                    message = getString(R.string.test_ok, version.isEmpty() ? "?" : version);
                } else if (code == 401) {
                    message = getString(R.string.test_unauthorized);
                } else {
                    message = getString(R.string.test_http, code);
                }
                conn.disconnect();
            } catch (Exception e) {
                message = getString(R.string.test_unreachable);
            }
            final String finalMessage = message;
            main.post(() -> {
                status.setText(finalMessage);
                testButton.setEnabled(true);
            });
        }).start();
    }

    private void save() {
        String url = AppConfig.normalize(urlField.getText().toString());
        String error = AppConfig.validate(url);
        if (error != null) {
            status.setText(error);
            return;
        }
        String previous = AppConfig.url(this);
        AppConfig.save(this, url, userField.getText().toString().trim(), passField.getText().toString());
        AppConfig.setAnimationDuration(this, durationFor(animationSpinner.getSelectedItemPosition()));
        AppConfig.setBarPosition(this, positionSpinner.getSelectedItemPosition());
        AppConfig.setMuted(this, checkMuted.isChecked());
        AppConfig.setShowMute(this, checkShowMute.isChecked());
        AppConfig.setShowFullscreen(this, checkShowFullscreen.isChecked());
        if (!url.equals(previous)) {
            // Troca de servidor: descarta cookies da sessão antiga.
            CookieManager.getInstance().removeAllCookies(null);
        }
        CookieManager.getInstance().flush();
        setResult(RESULT_OK, new Intent());
        finish();
    }

    private static String basic(String user, String pass) {
        String raw = user + ":" + pass;
        return "Basic " + Base64.encodeToString(raw.getBytes(StandardCharsets.UTF_8), Base64.NO_WRAP);
    }

    private static String read(InputStream in) throws Exception {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
        }
        return sb.toString();
    }
}
