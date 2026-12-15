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
        ThemeUtil.applySystemBars(this);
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

    @Override
    protected void onResume() {
        super.onResume();
        ThemeUtil.applySystemBars(this);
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
                String authorization = basic(user, pass);
                Probe status = probe(url + "/__dsh-status", authorization);
                int code = status.code;
                if (code == 200) {
                    String version = "";
                    try {
                        version = new JSONObject(status.body).optString("dsh", "");
                    } catch (Exception ignored) {
                        // resposta sem JSON: mostra a versão desconhecida
                    }
                    message = getString(R.string.test_ok, version.isEmpty() ? "?" : version);
                } else if (code == 401) {
                    message = getString(R.string.test_unauthorized);
                } else if (code == 404) {
                    // Servidores que não são o proxy do DSH não têm o
                    // diagnóstico /__dsh-status, mas ainda podem abrir o DSH
                    // na página principal.
                    Probe root = probe(url + "/", authorization);
                    if (root.code >= 200 && root.code < 400) {
                        message = getString(R.string.test_ok_unknown);
                    } else if (root.code == 401) {
                        message = getString(R.string.test_unauthorized);
                    } else {
                        message = getString(R.string.test_http, root.code);
                    }
                } else {
                    message = getString(R.string.test_http, code);
                }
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

    private static final class Probe {
        final int code;
        final String body;

        Probe(int code, String body) {
            this.code = code;
            this.body = body;
        }
    }

    private static Probe probe(String target, String authorization) throws Exception {
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(target).openConnection();
            conn.setConnectTimeout(6000);
            conn.setReadTimeout(6000);
            conn.setRequestProperty("Authorization", authorization);
            int code = conn.getResponseCode();
            String body = code == 200 ? read(conn.getInputStream()) : "";
            return new Probe(code, body);
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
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
