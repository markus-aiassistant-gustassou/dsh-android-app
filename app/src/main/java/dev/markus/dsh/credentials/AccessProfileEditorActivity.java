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

import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import dev.markus.dsh.config.AccessProfile;
import dev.markus.dsh.config.AccessProfileRules;
import dev.markus.dsh.config.AccessProfileStore;
import dev.markus.dsh.config.AppConfig;
import dev.markus.dsh.config.CredentialCipher;
import dev.markus.dsh.config.CredentialFormat;
import dev.markus.dsh.connection.ConnectionMessages;
import dev.markus.dsh.connection.CredentialsProbe;
import dev.markus.dsh.connection.ServerAddresses;
import dev.markus.dsh.connection.ServerRules;
import dev.markus.dsh.connection.UrlRules;
import dev.markus.dsh.connection.UserAgent;
import dev.markus.dsh.lock.AppLockGuard;
import dev.markus.dsh.lock.SecureScreen;
import dev.markus.dsh.ui.ThemeUtil;

/**
 * Cadastro e edição de um perfil de acesso: endereço, alternativos e
 * credenciais próprios. Editar o perfil ativo atualiza o espelho ao salvar.
 */
public class AccessProfileEditorActivity extends Activity {

    public static final String EXTRA_PROFILE_ID = "profileId";
    public static final String EXTRA_ACTIVE_CHANGED = "activeChanged";

    private EditText nameField;
    private EditText urlField;
    private EditText alternativesField;
    private EditText userField;
    private EditText passField;
    private TextView title;
    private TextView status;
    private Button testButton;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService worker = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "dsh-access-profile-test");
        thread.setDaemon(true);
        return thread;
    });
    private Future<?> testTask;
    private AppLockGuard lockGuard;
    private boolean contentReady;
    private AccessProfile existing;
    private String originalPasswordPlain;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeUtil.apply(this);
        super.onCreate(savedInstanceState);
        ThemeUtil.applySystemBars(this);
        SecureScreen.apply(this);
        lockGuard = new AppLockGuard(this);
        if (lockGuard.blocksOnCreate()) {
            return;
        }
        buildContent();
    }

    private void buildContent() {
        setContentView(R.layout.activity_access_profile_editor);
        SecureScreen.apply(this);

        title = findViewById(R.id.editorTitle);
        nameField = findViewById(R.id.fieldProfileName);
        urlField = findViewById(R.id.fieldUrl);
        alternativesField = findViewById(R.id.fieldAlternatives);
        userField = findViewById(R.id.fieldUser);
        passField = findViewById(R.id.fieldPass);
        status = findViewById(R.id.status);
        testButton = findViewById(R.id.btnTest);

        long profileId = getIntent().getLongExtra(EXTRA_PROFILE_ID, 0L);
        if (profileId > 0) {
            existing = AccessProfileStore.load(this, profileId);
            if (existing == null) {
                finish();
                return;
            }
            title.setText(R.string.access_profile_editor_title_edit);
            fillExisting(existing);
        } else {
            title.setText(R.string.access_profile_editor_title_new);
        }

        testButton.setOnClickListener(v -> test());
        findViewById(R.id.btnSave).setOnClickListener(v -> save());
        contentReady = true;
    }

    private void fillExisting(AccessProfile profile) {
        nameField.setText(profile.name());
        urlField.setText(profile.url());
        alternativesField.setText(android.text.TextUtils.join("\n", profile.alternativeUrls()));
        userField.setText(profile.username());
        String stored = profile.storedPassword();
        String plain = null;
        if (stored != null && !stored.isEmpty()) {
            if (CredentialFormat.decode(stored) != null) {
                plain = CredentialCipher.decrypt(this, stored);
            } else {
                plain = stored;
            }
        } else {
            plain = "";
        }
        boolean unreadable = profile.passwordUnreadable() || (plain == null);
        if (unreadable) {
            originalPasswordPlain = null;
            passField.setText("");
        } else {
            originalPasswordPlain = plain;
            passField.setText(plain);
        }
        String initialStatus = unreadable
                ? getString(R.string.credentials_pass_unreadable) : null;
        String httpWarning = httpWarning(profile.url());
        if (httpWarning != null) {
            initialStatus = initialStatus == null
                    ? httpWarning : initialStatus + "\n" + httpWarning;
        }
        if (initialStatus != null) {
            status.setText(initialStatus);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        ThemeUtil.applySystemBars(this);
        SecureScreen.apply(this);
        if (!contentReady
                || lockGuard.blocksWithCover()) {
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
        String rawName = nameField.getText().toString();
        List<AccessProfile> all = AccessProfileStore.loadAll(this);
        Long ignoreId = existing == null ? null : existing.id();
        AccessProfileRules.NameError nameError =
                AccessProfileRules.nameError(rawName, all, ignoreId);
        if (nameError != null) {
            status.setText(nameErrorText(nameError, rawName));
            return;
        }
        String url = AppConfig.normalize(urlField.getText().toString());
        UrlRules.Error error = AppConfig.validate(url);
        if (error != null) {
            status.setText(errorMessage(error));
            return;
        }
        ServerAddresses.SaveResult alternatives = ServerAddresses.parseForSave(
                url, alternativesField.getText().toString());
        if (alternatives.error != ServerAddresses.Error.NONE) {
            status.setText(addressesError(alternatives));
            return;
        }
        String user = userField.getText().toString().trim();
        String plain = passField.getText().toString();

        if (existing == null) {
            if (!AccessProfileRules.canAdd(all.size())) {
                status.setText(R.string.access_profile_limit);
                return;
            }
            AccessProfile created = AccessProfileStore.create(this, rawName, url,
                    alternatives.urls, user, plain);
            if (created == null) {
                status.setText(R.string.access_profile_save_failed);
                return;
            }
            Toast.makeText(this, R.string.access_profile_saved, Toast.LENGTH_SHORT).show();
            Intent result = new Intent();
            result.putExtra(EXTRA_ACTIVE_CHANGED, all.isEmpty());
            setResult(RESULT_OK, result);
            finish();
            return;
        }

        boolean keepPassword = originalPasswordPlain == null && plain.isEmpty();
        boolean urlChanged = !existing.url().equals(url);
        boolean userChanged = !existing.username().equals(user);
        boolean alternativesChanged = !existing.alternativeUrls().equals(alternatives.urls);
        boolean passwordChanged = !keepPassword
                && (originalPasswordPlain == null || !originalPasswordPlain.equals(plain));
        boolean updated = AccessProfileStore.update(this, existing.id(), rawName, url,
                alternatives.urls, user, keepPassword ? null : plain);
        if (!updated) {
            status.setText(R.string.access_profile_save_failed);
            return;
        }
        boolean activeChanged = existing.id() == AccessProfileStore.activeId(this)
                && (urlChanged || userChanged || alternativesChanged || passwordChanged);
        Toast.makeText(this, R.string.access_profile_saved, Toast.LENGTH_SHORT).show();
        Intent result = new Intent();
        result.putExtra(EXTRA_ACTIVE_CHANGED, activeChanged);
        setResult(RESULT_OK, result);
        finish();
    }

    private String nameErrorText(AccessProfileRules.NameError error, String rawName) {
        switch (error) {
            case EMPTY:
                return getString(R.string.access_profile_name_empty);
            case TOO_LONG:
                return getString(R.string.access_profile_name_too_long);
            case DUPLICATE:
            default:
                return getString(R.string.access_profile_name_duplicate,
                        AccessProfileRules.normalizeName(rawName));
        }
    }

    private String addressesError(ServerAddresses.SaveResult result) {
        String message;
        switch (result.error) {
            case INVALID_FORMAT:
                message = getString(R.string.addresses_error_invalid);
                break;
            case DUPLICATE_PRIMARY:
                message = getString(R.string.addresses_error_duplicate_primary);
                break;
            case DUPLICATE:
                message = getString(R.string.addresses_error_duplicate);
                break;
            case TOO_MANY:
                message = getString(R.string.addresses_error_too_many);
                break;
            default:
                return "";
        }
        return getString(R.string.addresses_error_line, message, result.line);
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
