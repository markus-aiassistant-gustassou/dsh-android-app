package dev.markus.dsh.diagnostics;

import dev.markus.dsh.R;

import androidx.appcompat.app.AppCompatActivity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.webkit.CookieManager;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import dev.markus.dsh.config.AppConfig;
import dev.markus.dsh.config.AppModules;
import dev.markus.dsh.config.ModuleId;
import dev.markus.dsh.connection.CredentialsProbe;
import dev.markus.dsh.connection.ProbeConnectionTracker;
import dev.markus.dsh.connection.ConnectivityInspector;
import dev.markus.dsh.connection.ConnectivityRules;
import dev.markus.dsh.connection.ConnectionMessages;
import dev.markus.dsh.connection.ServerRules;
import dev.markus.dsh.connection.UserAgent;
import dev.markus.dsh.connection.UrlRules;
import dev.markus.dsh.lock.AppLockGuard;
import dev.markus.dsh.lock.SecureScreen;
import dev.markus.dsh.main.MainActivity;
import dev.markus.dsh.main.MainActivityRef;
import dev.markus.dsh.notifications.NotificationCenter;
import dev.markus.dsh.ui.ThemeUtil;





/**
 * Relatório local de versão, rede e conexão com o DSH, sem incluir segredos.
 */
public class DiagnosticsActivity extends AppCompatActivity {

    private TextView text;
    private Button testButton;
    private Button copyButton;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService worker = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "dsh-diagnostics");
        thread.setDaemon(true);
        return thread;
    });
    private Future<?> testTask;
    private volatile ProbeConnectionTracker probeConnection;
    private int testGeneration;
    private String report;
    private String testLine = "";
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
        if (lockGuard.blocksOnCreate()) {
            return;
        }
        buildContent();
    }

    private void buildContent() {
        setContentView(R.layout.activity_diagnostics);
        SecureScreen.apply(this);
        text = findViewById(R.id.diagnosticsText);
        testButton = findViewById(R.id.btnDiagnosticsTest);
        testButton.setOnClickListener(v -> testConnection());
        copyButton = findViewById(R.id.btnDiagnosticsCopy);
        copyButton.setOnClickListener(v -> copyReport());
        report = buildReport();
        render();
        contentReady = true;
    }

    @Override
    protected void onResume() {
        super.onResume();
        ThemeUtil.applySystemBars(this);
        SecureScreen.apply(this);
        if (!contentReady || lockGuard.blocksWithCover()) {
            return;
        }
        testLine = "";
        report = buildReport();
        render();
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

    private void render() {
        String combined = report;
        if (!testLine.isEmpty()) {
            combined = combined + "\n\n" + testLine;
        }
        text.setText(combined);
    }

    private static List<String> redactAll(List<String> urls) {
        List<String> result = new ArrayList<>(urls.size());
        for (String url : urls) {
            result.add(UrlRules.redactUserInfo(url));
        }
        return result;
    }

    private String buildReport() {
        StringBuilder builder = new StringBuilder();
        builder.append(getString(R.string.diagnostics_report_app, versionName())).append('\n');
        builder.append(getString(R.string.diagnostics_report_android,
                Build.VERSION.RELEASE, Build.VERSION.SDK_INT)).append('\n');

        String userAgent = UserAgent.defaultUserAgent(this);
        String chrome = DiagnosticsRules.chromeVersion(userAgent);
        int major = DiagnosticsRules.major(chrome);
        builder.append(chrome.isEmpty()
                ? getString(R.string.diagnostics_report_webview_unknown)
                : getString(R.string.diagnostics_report_webview_chrome, chrome))
                .append('\n');
        if (major == 0) {
            builder.append(getString(R.string.diagnostics_webview_unknown));
        } else if (DiagnosticsRules.compatRecommended(major)) {
            builder.append(getString(R.string.diagnostics_webview_old));
        } else {
            builder.append(getString(R.string.diagnostics_webview_ok));
        }
        builder.append('\n');

        String primary = AppConfig.url(this);
        List<String> alternatives = AppConfig.alternativeUrls(this);
        String safePrimary = UrlRules.redactUserInfo(primary);
        builder.append(getString(R.string.diagnostics_report_primary, safePrimary)).append('\n');
        String alternateList = alternatives.isEmpty()
                ? getString(R.string.diagnostics_report_none)
                : String.join(", ", redactAll(alternatives));
        builder.append(getString(R.string.diagnostics_report_alternatives, alternateList))
                .append('\n');
        MainActivity current = MainActivityRef.current();
        String active = current == null ? safePrimary : current.activeBaseUrl();
        if (active == null || active.isEmpty()) {
            active = safePrimary;
        }
        active = UrlRules.redactUserInfo(active);
        builder.append(active.equals(safePrimary)
                ? getString(R.string.diagnostics_active_primary, active)
                : getString(R.string.diagnostics_active_alternative, active));
        builder.append('\n');
        builder.append(getString(R.string.diagnostics_report_password_storage,
                passwordStorageLabel(AppConfig.passwordStorage(this)))).append('\n');

        builder.append(getString(R.string.diagnostics_report_failover,
                onOff(AppModules.isEnabled(this, ModuleId.SERVER_FAILOVER)))).append('\n');
        builder.append(getString(R.string.diagnostics_report_compat,
                onOff(AppModules.isEnabled(this, ModuleId.WEB_COMPAT)))).append('\n');
        builder.append(getString(R.string.diagnostics_report_native_download,
                onOff(AppModules.isEnabled(this, ModuleId.NATIVE_DOWNLOAD)))).append('\n');
        ConnectivityRules.State connectivity = ConnectivityInspector.read(this);
        builder.append(connectivity != ConnectivityRules.State.OFFLINE
                ? getString(R.string.diagnostics_network_on)
                : getString(R.string.diagnostics_network_off)).append('\n');
        if (connectivity == ConnectivityRules.State.VPN_ACTIVE) {
            builder.append(getString(R.string.diagnostics_vpn_active));
        } else if (connectivity == ConnectivityRules.State.ONLINE_NO_VPN) {
            builder.append(getString(R.string.diagnostics_vpn_inactive));
        } else {
            builder.append(getString(R.string.diagnostics_vpn_no_internet));
        }
        builder.append('\n');
        builder.append(NotificationCenter.canPost(this)
                ? getString(R.string.diagnostics_notifications_on)
                : getString(R.string.diagnostics_notifications_off)).append('\n');
        PowerManager powerManager = (PowerManager) getSystemService(POWER_SERVICE);
        boolean ignoringBattery = powerManager != null
                && powerManager.isIgnoringBatteryOptimizations(getPackageName());
        builder.append(getString(ignoringBattery
                        ? R.string.diagnostics_battery_allowed
                        : R.string.diagnostics_battery_restricted))
                .append('\n');
        return builder.toString();
    }

    private void testConnection() {
        if (!testButton.isEnabled()) {
            return;
        }
        MainActivity current = MainActivityRef.current();
        String active = current == null ? null : current.activeBaseUrl();
        final String url = active == null || active.isEmpty()
                ? AppConfig.url(this) : active;
        final String cookie = CookieManager.getInstance().getCookie(url);
        final String userAgent = UserAgent.defaultUserAgent(this);
        testButton.setEnabled(false);
        if (copyButton != null) {
            copyButton.setEnabled(false);
        }
        testLine = getString(R.string.diagnostics_testing);
        render();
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
            String authorization = ServerRules.optionalAuthorization(
                    AppConfig.user(this), AppConfig.passUncached(this));
            CredentialsProbe.Result result = CredentialsProbe.test(
                    url, authorization, cookie, userAgent, tracker);
            String message = ConnectionMessages.diagnosticsMessage(this, result);
            main.post(() -> {
                if (isFinishing() || isDestroyed() || generation != testGeneration) {
                    return;
                }
                testLine = message;
                testButton.setEnabled(true);
                if (copyButton != null) {
                    copyButton.setEnabled(true);
                }
                render();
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

    private void copyReport() {
        String combined = report;
        if (!testLine.isEmpty()) {
            combined = combined + "\n\n" + testLine;
        }
        ClipboardManager clipboard =
                (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard != null) {
            clipboard.setPrimaryClip(ClipData.newPlainText("DSH", combined));
            Toast.makeText(this, R.string.diagnostics_copied, Toast.LENGTH_SHORT).show();
        }
    }

    private String versionName() {
        try {
            String version = getPackageManager()
                    .getPackageInfo(getPackageName(), 0).versionName;
            return version == null ? "?" : version;
        } catch (Exception error) {
            return "?";
        }
    }

    private String onOff(boolean value) {
        return getString(value ? R.string.state_yes : R.string.state_no);
    }

    private String passwordStorageLabel(AppConfig.PasswordStorage storage) {
        if (storage == AppConfig.PasswordStorage.EMPTY) {
            return getString(R.string.diagnostics_password_empty);
        }
        if (storage == AppConfig.PasswordStorage.ENCRYPTED) {
            return getString(R.string.diagnostics_password_encrypted);
        }
        if (storage == AppConfig.PasswordStorage.PLAINTEXT) {
            return getString(R.string.diagnostics_password_plaintext);
        }
        return getString(R.string.diagnostics_password_unreadable);
    }
}
