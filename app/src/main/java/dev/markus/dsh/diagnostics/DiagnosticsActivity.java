package dev.markus.dsh.diagnostics;

import dev.markus.dsh.R;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.webkit.CookieManager;
import android.webkit.WebSettings;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import java.util.List;
import org.json.JSONObject;
import dev.markus.dsh.config.AppConfig;
import dev.markus.dsh.config.AppModules;
import dev.markus.dsh.config.ModuleId;
import dev.markus.dsh.connection.CredentialsProbe;
import dev.markus.dsh.connection.ServerRules;
import dev.markus.dsh.main.MainActivity;
import dev.markus.dsh.notifications.NotificationCenter;
import dev.markus.dsh.ui.ThemeUtil;





/**
 * Relatório local de versão, rede e conexão com o DSH, sem incluir segredos.
 */
public class DiagnosticsActivity extends Activity {

    private TextView text;
    private Button testButton;
    private final Handler main = new Handler(Looper.getMainLooper());
    private String report;
    private String testLine = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeUtil.apply(this);
        super.onCreate(savedInstanceState);
        ThemeUtil.applySystemBars(this);
        setContentView(R.layout.activity_diagnostics);
        text = findViewById(R.id.diagnosticsText);
        testButton = findViewById(R.id.btnDiagnosticsTest);
        testButton.setOnClickListener(v -> testConnection());
        findViewById(R.id.btnDiagnosticsCopy).setOnClickListener(v -> copyReport());
        report = buildReport();
        render();
    }

    @Override
    protected void onResume() {
        super.onResume();
        ThemeUtil.applySystemBars(this);
    }

    private void render() {
        String combined = report;
        if (!testLine.isEmpty()) {
            combined = combined + "\n\n" + testLine;
        }
        text.setText(combined);
    }

    private String buildReport() {
        StringBuilder builder = new StringBuilder();
        builder.append("DSH Android: ").append(versionName()).append('\n');
        builder.append("Android: ").append(Build.VERSION.RELEASE)
                .append(" (SDK ").append(Build.VERSION.SDK_INT).append(")\n");

        String userAgent = userAgent();
        String chrome = DiagnosticsRules.chromeVersion(userAgent);
        int major = DiagnosticsRules.major(chrome);
        builder.append("WebView: ")
                .append(chrome.isEmpty() ? "desconhecida" : "Chrome " + chrome)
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
        builder.append("Endereço primário: ").append(primary).append('\n');
        builder.append("Endereços alternativos: ")
                .append(alternatives.isEmpty() ? "nenhum" : String.join(", ", alternatives))
                .append('\n');
        MainActivity current = MainActivity.currentActivity();
        String active = current == null ? primary : current.activeBaseUrl();
        if (active == null || active.isEmpty()) {
            active = primary;
        }
        builder.append(active.equals(primary)
                ? getString(R.string.diagnostics_active_primary, active)
                : getString(R.string.diagnostics_active_alternative, active));
        builder.append('\n');

        builder.append("Troca de endereço: ")
                .append(onOff(AppModules.isEnabled(this, ModuleId.SERVER_FAILOVER)))
                .append('\n');
        builder.append("Compatibilidade do WebView: ")
                .append(onOff(AppModules.isEnabled(this, ModuleId.WEB_COMPAT)))
                .append('\n');
        builder.append("Download nativo: ")
                .append(onOff(AppModules.isEnabled(this, ModuleId.NATIVE_DOWNLOAD)))
                .append('\n');
        builder.append(isNetworkConnected()
                ? getString(R.string.diagnostics_network_on)
                : getString(R.string.diagnostics_network_off)).append('\n');
        builder.append(NotificationCenter.canPost(this)
                ? getString(R.string.diagnostics_notifications_on)
                : getString(R.string.diagnostics_notifications_off)).append('\n');
        return builder.toString();
    }

    private void testConnection() {
        if (!testButton.isEnabled()) {
            return;
        }
        MainActivity current = MainActivity.currentActivity();
        String active = current == null ? null : current.activeBaseUrl();
        final String url = active == null || active.isEmpty()
                ? AppConfig.url(this) : active;
        final String authorization = ServerRules.authorization(
                AppConfig.user(this), AppConfig.pass(this));
        final String cookie = CookieManager.getInstance().getCookie(url);
        final String userAgent = userAgent();
        testButton.setEnabled(false);
        testLine = getString(R.string.diagnostics_testing);
        render();
        new Thread(() -> {
            CredentialsProbe.Result result = CredentialsProbe.test(
                    url, authorization, cookie, userAgent);
            String message;
            if (result.outcome == CredentialsProbe.Outcome.STATUS_OK) {
                String version = "";
                try {
                    version = new JSONObject(result.body).optString("dsh", "");
                } catch (Exception ignored) {
                    // resposta sem JSON
                }
                message = getString(R.string.diagnostics_connect_ok,
                        version.isEmpty() ? "?" : version);
            } else if (result.outcome == CredentialsProbe.Outcome.ROOT_OK) {
                message = getString(R.string.diagnostics_connect_ok_unknown);
            } else if (result.outcome == CredentialsProbe.Outcome.UNAUTHORIZED) {
                message = getString(R.string.diagnostics_connect_unauthorized);
            } else if (result.outcome == CredentialsProbe.Outcome.HTTP_ERROR) {
                message = getString(R.string.diagnostics_connect_http, result.code);
            } else {
                message = getString(R.string.diagnostics_connect_unreachable);
            }
            final String finalMessage = message;
            main.post(() -> {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                testLine = finalMessage;
                testButton.setEnabled(true);
                render();
            });
        }, "dsh-diagnostics").start();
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

    private String userAgent() {
        try {
            return WebSettings.getDefaultUserAgent(this);
        } catch (Exception error) {
            return System.getProperty("http.agent", "");
        }
    }

    private boolean isNetworkConnected() {
        ConnectivityManager manager =
                (ConnectivityManager) getSystemService(CONNECTIVITY_SERVICE);
        if (manager == null) {
            return false;
        }
        Network network = manager.getActiveNetwork();
        if (network == null) {
            return false;
        }
        NetworkCapabilities capabilities = manager.getNetworkCapabilities(network);
        return capabilities != null
                && capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
    }

    private String onOff(boolean value) {
        return getString(value ? R.string.state_yes : R.string.state_no);
    }
}
