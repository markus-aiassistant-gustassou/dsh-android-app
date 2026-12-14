package dev.markus.dsh;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
import android.webkit.CookieManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * Tela de credenciais: endereço do proxy, usuário e senha do Basic Auth.
 *
 * O botão de teste consulta /__dsh-status com as credenciais informadas, então
 * o usuário descobre na hora se o endereço e a senha estão certos.
 */
public class CredentialsActivity extends Activity {

    private EditText urlField;
    private EditText userField;
    private EditText passField;
    private TextView status;
    private Button testButton;
    private final Handler main = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeUtil.apply(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_credentials);

        urlField = findViewById(R.id.fieldUrl);
        userField = findViewById(R.id.fieldUser);
        passField = findViewById(R.id.fieldPass);
        status = findViewById(R.id.status);
        testButton = findViewById(R.id.btnTest);

        urlField.setText(AppConfig.url(this));
        userField.setText(AppConfig.user(this));
        passField.setText(AppConfig.pass(this));

        testButton.setOnClickListener(v -> test());
        findViewById(R.id.btnSave).setOnClickListener(v -> save());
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
