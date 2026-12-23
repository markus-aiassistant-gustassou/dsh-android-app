package dev.markus.dsh.credentials;

import dev.markus.dsh.R;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.webkit.CookieManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import dev.markus.dsh.config.AppConfig;
import dev.markus.dsh.config.AppModules;
import dev.markus.dsh.config.ModuleId;
import dev.markus.dsh.connection.ConnectionMessages;
import dev.markus.dsh.connection.CredentialsProbe;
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
public class CredentialsActivity extends Activity {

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
    private AppLockGuard lockGuard;
    private boolean contentReady;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeUtil.apply(this);
        super.onCreate(savedInstanceState);
        ThemeUtil.applySystemBars(this);
        SecureScreen.apply(this);
        lockGuard = new AppLockGuard(this);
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
        String httpWarning = httpWarning(AppConfig.url(this));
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

    private void test() {
        String url = AppConfig.normalize(urlField.getText().toString());
        UrlRules.Error error = AppConfig.validate(url);
        if (error != null) {
            status.setText(errorMessage(error));
            return;
        }
        final String httpWarning = httpWarning(url);
        final String user = userField.getText().toString().trim();
        final String pass = passField.getText().toString();
        status.setText(R.string.test_connecting);
        testButton.setEnabled(false);
        final String cookie = CookieManager.getInstance().getCookie(url);
        final String userAgent = UserAgent.defaultUserAgent(this);

        if (testTask != null) {
            testTask.cancel(true);
        }
        testTask = worker.submit(() -> {
            CredentialsProbe.Result result = CredentialsProbe.test(
                    url, ServerRules.optionalAuthorization(user, pass), cookie, userAgent);
            main.post(() -> {
                if (isFinishing() || isDestroyed()) {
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
        worker.shutdownNow();
        main.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    private void save() {
        String url = AppConfig.normalize(urlField.getText().toString());
        UrlRules.Error error = AppConfig.validate(url);
        if (error != null) {
            status.setText(errorMessage(error));
            return;
        }
        String warning = httpWarning(url);
        if (warning != null) {
            Toast.makeText(this, warning, Toast.LENGTH_LONG).show();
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

    private String httpWarning(String url) {
        if (url == null || !url.toLowerCase(Locale.ROOT).startsWith("http://")) {
            return null;
        }
        return UrlRules.isPrivateOrLocalHost(url)
                ? null : getString(R.string.credentials_http_warning);
    }

    private int errorMessage(UrlRules.Error error) {
        switch (error) {
            case EMPTY:
                return R.string.address_error_empty;
            case INVALID:
                return R.string.address_error_invalid;
            case SCHEME:
                return R.string.address_error_scheme;
            case HOST:
            default:
                return R.string.address_error_host;
        }
    }

}
