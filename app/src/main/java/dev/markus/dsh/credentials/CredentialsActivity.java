package dev.markus.dsh.credentials;

import dev.markus.dsh.R;

import androidx.appcompat.app.AppCompatActivity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.webkit.CookieManager;
import android.webkit.WebStorage;
import android.webkit.WebViewDatabase;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import dev.markus.dsh.config.AppConfig;
import dev.markus.dsh.config.AppModules;
import dev.markus.dsh.config.ModuleId;
import dev.markus.dsh.connection.ConnectionMessages;
import dev.markus.dsh.connection.CredentialsProbe;
import dev.markus.dsh.connection.ProbeConnectionTracker;
import dev.markus.dsh.connection.ServerRules;
import dev.markus.dsh.connection.UserAgent;
import dev.markus.dsh.connection.UrlRules;
import dev.markus.dsh.lock.AppLockGuard;
import dev.markus.dsh.lock.SecureScreen;
import dev.markus.dsh.ui.ThemeUtil;




/**
 * Tela de credenciais: endereço do proxy, usuário e senha do Basic Auth.
 *
 * O botão de teste consulta /__dsh-status com as credenciais informadas, então
 * o usuário descobre na hora se o endereço e a senha estão certos.
 */
public class CredentialsActivity extends AppCompatActivity {

    private EditText urlField;
    private EditText userField;
    private EditText passField;
    private TextView status;
    private Button testButton;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService worker = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "dsh-credentials-test");
        thread.setDaemon(true);
        return thread;
    });
    private Future<?> testTask;
    private volatile ProbeConnectionTracker probeConnection;
    private int testGeneration;
    private AppLockGuard lockGuard;
    private boolean contentReady;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeUtil.applySettings(this);
        super.onCreate(savedInstanceState);
        ThemeUtil.applySystemBars(this);
        SecureScreen.apply(this);
        lockGuard = new AppLockGuard(this);
        lockGuard.restoreState(savedInstanceState);
        if (AppConfig.isConfigured(this) && lockGuard.blocksOnCreate()) {
            return;
        }
        buildContent();
    }

    private void buildContent() {
        setContentView(R.layout.activity_credentials);
        SecureScreen.apply(this);

        urlField = findViewById(R.id.fieldUrl);
        userField = findViewById(R.id.fieldUser);
        passField = findViewById(R.id.fieldPass);
        status = findViewById(R.id.status);
        testButton = findViewById(R.id.btnTest);

        urlField.setText(AppConfig.url(this));
        userField.setText(AppConfig.user(this));
        passField.setText(AppConfig.pass(this));
        String httpWarning = CredentialFormMessages.httpWarning(this, AppConfig.url(this));
        String initialStatus = null;
        if (AppConfig.hasPasswordError(this)) {
            initialStatus = getString(R.string.credentials_pass_unreadable);
        } else if (AppConfig.passwordStorage(this) == AppConfig.PasswordStorage.PLAINTEXT
                || (AppModules.isEnabled(this, ModuleId.SECURITY_WARNINGS)
                && AppConfig.passwordStorage(this) != AppConfig.PasswordStorage.EMPTY)) {
            initialStatus = getString(R.string.credentials_password_status,
                    AppConfig.passwordStateText(this));
        }
        if (httpWarning != null) {
            initialStatus = initialStatus == null
                    ? httpWarning : initialStatus + "\n" + httpWarning;
        }
        if (initialStatus != null) {
            status.setText(initialStatus);
        }

        testButton.setOnClickListener(v -> test());
        findViewById(R.id.btnSave).setOnClickListener(v -> save());
        contentReady = true;
    }

    @Override
    protected void onResume() {
        super.onResume();
        ThemeUtil.applySystemBars(this);
        SecureScreen.apply(this);
        if (!contentReady
                || (AppConfig.isConfigured(this) && lockGuard.blocksWithCover())) {
            return;
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (lockGuard.handleResult(requestCode, resultCode)) {
            if (resultCode == RESULT_OK && !isFinishing() && !contentReady) {
                buildContent();
            }
            return;
        }
        super.onActivityResult(requestCode, resultCode, data);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        if (lockGuard != null) {
            lockGuard.onSaveInstanceState(outState);
        }
        super.onSaveInstanceState(outState);
    }

    private void test() {
        String url = AppConfig.normalize(urlField.getText().toString());
        UrlRules.Error error = AppConfig.validate(url);
        if (error != null) {
            status.setText(CredentialFormMessages.errorMessage(error));
            return;
        }
        final String httpWarning = CredentialFormMessages.httpWarning(this, url);
        final String user = userField.getText().toString().trim();
        final String pass = passField.getText().toString();
        status.setText(R.string.test_connecting);
        testButton.setEnabled(false);
        final String cookie = CookieManager.getInstance().getCookie(url);
        final String userAgent = UserAgent.defaultUserAgent(this);

        if (probeConnection != null) {
            probeConnection.disconnect();
            probeConnection = null;
        }
        if (testTask != null) {
            testTask.cancel(true);
        }
        final ProbeConnectionTracker tracker = new ProbeConnectionTracker();
        probeConnection = tracker;
        final int generation = ++testGeneration;
        testTask = worker.submit(() -> {
            CredentialsProbe.Result result = CredentialsProbe.test(
                    url, ServerRules.optionalAuthorization(user, pass), cookie, userAgent,
                    tracker);
            main.post(() -> {
                if (isFinishing() || isDestroyed() || generation != testGeneration) {
                    return;
                }
                status.setText(ConnectionMessages.credentialsMessage(this, result));
                if (httpWarning != null) {
                    status.append("\n" + httpWarning);
                }
                testButton.setEnabled(true);
            });
        });
    }

    @Override
    protected void onDestroy() {
        if (testTask != null) {
            testTask.cancel(true);
            testTask = null;
        }
        if (probeConnection != null) {
            probeConnection.disconnect();
            probeConnection = null;
        }
        worker.shutdownNow();
        main.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    private void save() {
        String url = AppConfig.normalize(urlField.getText().toString());
        UrlRules.Error error = AppConfig.validate(url);
        if (error != null) {
            status.setText(CredentialFormMessages.errorMessage(error));
            return;
        }
        String warning = CredentialFormMessages.httpWarning(this, url);
        if (warning != null) {
            Toast.makeText(this, warning, Toast.LENGTH_LONG).show();
        }
        String previous = AppConfig.url(this);
        boolean encrypted = AppConfig.save(this, url,
                userField.getText().toString().trim(), passField.getText().toString());
        if (!url.equals(previous)) {
            // Troca de servidor: descarta cookies e os dados web da sessão
            // antiga (armazenamento local, cache e credenciais HTTP).
            CookieManager.getInstance().removeAllCookies(null);
            try {
                WebStorage.getInstance().deleteAllData();
                WebViewDatabase.getInstance(this).clearHttpAuthUsernamePassword();
            } catch (RuntimeException ignored) {
                // A limpeza é melhor esforço; o login novo continua valendo.
            }
        }
        CookieManager.getInstance().flush();
        if (!encrypted) {
            Toast.makeText(this, R.string.credentials_saved_unencrypted,
                    Toast.LENGTH_LONG).show();
        }
        setResult(RESULT_OK, new Intent());
        finish();
    }


}
