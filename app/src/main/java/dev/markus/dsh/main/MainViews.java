package dev.markus.dsh.main;

import android.app.Activity;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.progressindicator.CircularProgressIndicator;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.util.ArrayList;
import java.util.List;

import dev.markus.dsh.R;
import dev.markus.dsh.connection.ConnectivityRules;
import dev.markus.dsh.ui.ThemeUtil;
import dev.markus.dsh.web.WebErrorRules;

/**
 * Views da tela principal que não são exclusivas da barra lateral nem do
 * WebView: progresso, painel de erro, área de conteúdo e cores do tema.
 * O painel de apoio cobre o WebView enquanto a página não carregou: no modo
 * Conectando durante a carga e, em caso de erro, com título, resumo, lista
 * do que conferir, resultado do teste de conexão e detalhes sem segredos.
 */
final class MainViews {

    private final Activity activity;
    private final LinearProgressIndicator progress;
    private final View errorPanel;
    private final ImageView errorStatusIcon;
    private final TextView errorTitle;
    private final TextView errorText;
    private final TextView errorChecklist;
    private final TextView errorDiagnosis;
    private final TextView errorDetails;
    private final MaterialButton btnRetry;
    private final MaterialButton btnTestConnection;
    private final MaterialButton btnTailscale;
    private final MaterialButton btnRecovery;
    private final MaterialButton btnCredentials;
    private final MaterialButton btnDiagnostics;
    private final View content;
    private final View errorContent;
    private final View connectingContent;
    private final TextView connectingTitle;
    private final TextView connectingText;
    private final CircularProgressIndicator connectingProgress;
    private boolean errorMode;

    MainViews(Activity activity) {
        this.activity = activity;
        Context themed = ThemeUtil.settingsContext(activity);
        LayoutInflater inflater = LayoutInflater.from(themed);
        ViewGroup progressHost = activity.findViewById(R.id.progressHost);
        View progressView = inflater.inflate(R.layout.view_main_progress, progressHost, false);
        progressHost.addView(progressView);
        progress = progressView.findViewById(R.id.progress);
        errorPanel = activity.findViewById(R.id.errorPanel);
        errorContent = inflater.inflate(R.layout.view_main_error_panel,
                (ViewGroup) errorPanel, false);
        ((ViewGroup) errorPanel).addView(errorContent);
        View connecting = inflater.inflate(R.layout.view_main_connecting,
                (ViewGroup) errorPanel, false);
        ((ViewGroup) errorPanel).addView(connecting);
        connectingContent = connecting;
        connectingTitle = connecting.findViewById(R.id.connectingTitle);
        connectingText = connecting.findViewById(R.id.connectingText);
        connectingProgress = connecting.findViewById(R.id.connectingProgress);
        errorStatusIcon = errorContent.findViewById(R.id.errorStatusIcon);
        errorTitle = errorContent.findViewById(R.id.errorTitle);
        errorText = errorContent.findViewById(R.id.errorText);
        errorChecklist = errorContent.findViewById(R.id.errorChecklist);
        errorDiagnosis = errorContent.findViewById(R.id.errorDiagnosis);
        errorDetails = errorContent.findViewById(R.id.errorDetails);
        btnRetry = errorContent.findViewById(R.id.btnRetry);
        btnTestConnection = errorContent.findViewById(R.id.btnTestConnection);
        btnTailscale = errorContent.findViewById(R.id.btnTailscale);
        btnRecovery = errorContent.findViewById(R.id.btnRecovery);
        btnCredentials = errorContent.findViewById(R.id.btnCredentials);
        btnDiagnostics = errorContent.findViewById(R.id.btnDiagnostics);
        content = activity.findViewById(android.R.id.content);
    }

    View content() {
        return content;
    }

    void showLoading() {
        progress.setVisibility(View.VISIBLE);
        progress.setProgress(0);
    }

    void hideProgress() {
        progress.setVisibility(View.GONE);
    }

    void setProgress(int value) {
        progress.setProgress(value);
        progress.setVisibility(value >= 100 ? View.GONE : View.VISIBLE);
    }

    void showConnecting() {
        errorMode = false;
        connectingContent.setVisibility(View.VISIBLE);
        errorContent.setVisibility(View.GONE);
        errorPanel.setVisibility(View.VISIBLE);
    }

    void showTroubleshooting(WebErrorRules.Kind kind, int httpStatus, int webErrorCode,
                             String redactedAddress, ConnectivityRules.State state) {
        errorMode = true;
        connectingContent.setVisibility(View.GONE);
        errorContent.setVisibility(View.VISIBLE);
        progress.setVisibility(View.GONE);
        errorTitle.setText(activity.getString(titleFor(kind)));
        errorText.setText(activity.getString(summaryFor(kind)));
        errorChecklist.setText(activity.getString(checklistFor(kind)));
        errorDiagnosis.setText(R.string.error_diagnosis_not_run);
        btnTestConnection.setEnabled(true);
        errorDetails.setText(buildDetails(httpStatus, webErrorCode, redactedAddress, state));

        boolean offerTailscale = ConnectivityRules.shouldOfferTailscale(state)
                && kind != WebErrorRules.Kind.AUTH
                && kind != WebErrorRules.Kind.PASSWORD_UNREADABLE
                && kind != WebErrorRules.Kind.SSL
                && kind != WebErrorRules.Kind.INTERFACE;
        btnTailscale.setVisibility(offerTailscale ? View.VISIBLE : View.GONE);
        btnTestConnection.setVisibility(shouldShowConnectionTest(kind)
                ? View.VISIBLE : View.GONE);
        btnRecovery.setVisibility(shouldShowRecovery(kind) ? View.VISIBLE : View.GONE);
        btnCredentials.setVisibility(shouldShowCredentials(kind)
                ? View.VISIBLE : View.GONE);
        btnDiagnostics.setVisibility(View.VISIBLE);
        errorPanel.setVisibility(View.VISIBLE);
    }

    private String buildDetails(int httpStatus, int webErrorCode, String redactedAddress,
                                ConnectivityRules.State state) {
        List<String> lines = new ArrayList<>();
        if (redactedAddress != null && !redactedAddress.isEmpty()) {
            lines.add(activity.getString(R.string.error_detail_address, redactedAddress));
        }
        lines.add(activity.getString(state == ConnectivityRules.State.OFFLINE
                ? R.string.diagnostics_network_off : R.string.diagnostics_network_on));
        if (state == ConnectivityRules.State.VPN_ACTIVE) {
            lines.add(activity.getString(R.string.diagnostics_vpn_active));
        } else if (state == ConnectivityRules.State.ONLINE_NO_VPN) {
            lines.add(activity.getString(R.string.diagnostics_vpn_inactive));
        } else {
            lines.add(activity.getString(R.string.diagnostics_vpn_no_internet));
        }
        if (httpStatus > 0) {
            lines.add(activity.getString(R.string.error_detail_http_code, httpStatus));
        } else if (webErrorCode != 0) {
            lines.add(activity.getString(R.string.error_detail_webview_code, webErrorCode));
        }
        return String.join("\n", lines);
    }

    private static boolean shouldShowConnectionTest(WebErrorRules.Kind kind) {
        return kind != WebErrorRules.Kind.SSL
                && kind != WebErrorRules.Kind.INTERFACE
                && kind != WebErrorRules.Kind.PASSWORD_UNREADABLE;
    }

    private static boolean shouldShowRecovery(WebErrorRules.Kind kind) {
        return kind == WebErrorRules.Kind.SERVER_UNREACHABLE
                || kind == WebErrorRules.Kind.SERVER_ERROR
                || kind == WebErrorRules.Kind.FAILOVER_ALL_FAILED;
    }

    private static boolean shouldShowCredentials(WebErrorRules.Kind kind) {
        return kind == WebErrorRules.Kind.AUTH
                || kind == WebErrorRules.Kind.PASSWORD_UNREADABLE
                || kind == WebErrorRules.Kind.SSL;
    }

    private static int titleFor(WebErrorRules.Kind kind) {
        switch (kind) {
            case NO_INTERNET:
                return R.string.error_title_no_internet;
            case NO_VPN:
                return R.string.error_title_no_vpn;
            case SERVER_UNREACHABLE:
                return R.string.error_title_server_unreachable;
            case SERVER_ERROR:
                return R.string.error_title_server_error;
            case AUTH:
                return R.string.error_title_auth;
            case PASSWORD_UNREADABLE:
                return R.string.error_title_password_unreadable;
            case SSL:
                return R.string.error_title_ssl;
            case INTERFACE:
                return R.string.error_title_interface;
            case FAILOVER_ALL_FAILED:
                return R.string.error_title_failover_all_failed;
            case GENERIC:
            default:
                return R.string.error_title_generic;
        }
    }

    private static int summaryFor(WebErrorRules.Kind kind) {
        switch (kind) {
            case NO_INTERNET:
                return R.string.error_no_internet;
            case NO_VPN:
                return R.string.error_offline_no_vpn;
            case SERVER_UNREACHABLE:
                return R.string.error_offline;
            case SERVER_ERROR:
                return R.string.error_server;
            case AUTH:
                return R.string.error_auth;
            case PASSWORD_UNREADABLE:
                return R.string.error_pass_unreadable;
            case SSL:
                return R.string.error_ssl;
            case INTERFACE:
                return R.string.error_interface;
            case FAILOVER_ALL_FAILED:
                return R.string.failover_all_failed;
            case GENERIC:
            default:
                return R.string.error_offline;
        }
    }

    private static int checklistFor(WebErrorRules.Kind kind) {
        switch (kind) {
            case NO_INTERNET:
                return R.string.error_checklist_no_internet;
            case NO_VPN:
                return R.string.error_checklist_no_vpn;
            case SERVER_UNREACHABLE:
                return R.string.error_checklist_server_unreachable;
            case SERVER_ERROR:
                return R.string.error_checklist_server_error;
            case AUTH:
                return R.string.error_checklist_auth;
            case PASSWORD_UNREADABLE:
                return R.string.error_checklist_password_unreadable;
            case SSL:
                return R.string.error_checklist_ssl;
            case INTERFACE:
                return R.string.error_checklist_interface;
            case FAILOVER_ALL_FAILED:
                return R.string.error_checklist_failover_all_failed;
            case GENERIC:
            default:
                return R.string.error_checklist_generic;
        }
    }

    void setDiagnosisText(String text) {
        errorDiagnosis.setText(text);
    }

    void setTestRunning(boolean running) {
        btnTestConnection.setEnabled(!running);
    }

    void setCredentialsVisible(boolean visible) {
        btnCredentials.setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    void hideSupport() {
        errorMode = false;
        errorPanel.setVisibility(View.GONE);
        connectingContent.setVisibility(View.GONE);
        errorContent.setVisibility(View.GONE);
    }

    boolean isErrorVisible() {
        return errorMode && errorPanel.getVisibility() == View.VISIBLE;
    }

    void applyThemeColors() {
        boolean dark = ThemeUtil.isDark(activity);
        ColorStateList textTint = ColorStateList.valueOf(dark ? Color.WHITE : Color.BLACK);
        errorPanel.setBackgroundColor(dark ? Color.BLACK : Color.WHITE);
        errorTitle.setTextColor(textTint);
        connectingTitle.setTextColor(textTint);
        connectingText.setTextColor(textTint);
        errorText.setTextColor(textTint);
        errorChecklist.setTextColor(textTint);
        errorDiagnosis.setTextColor(textTint);
        int accent = ThemeUtil.accentColor(activity);
        btnRetry.setBackgroundTintList(ColorStateList.valueOf(accent));
        btnRetry.setTextColor(ColorStateList.valueOf(dark ? Color.BLACK : Color.WHITE));
        int secondaryText = activity.getColor(dark
                ? R.color.menu_on_surface_dark : R.color.menu_on_surface_light);
        int outline = activity.getColor(dark
                ? R.color.menu_outline_dark : R.color.menu_outline_light);
        styleOutlined(btnTestConnection, secondaryText, outline);
        styleOutlined(btnTailscale, secondaryText, outline);
        styleOutlined(btnRecovery, secondaryText, outline);
        styleOutlined(btnCredentials, secondaryText, outline);
        styleOutlined(btnDiagnostics, secondaryText, outline);
        errorDetails.setTextColor(ColorStateList.valueOf(secondaryText));
        errorStatusIcon.setImageTintList(ColorStateList.valueOf(activity.getColor(dark
                ? R.color.menu_error_dark : R.color.menu_error_light)));
        progress.setIndicatorColor(accent);
        connectingProgress.setIndicatorColor(accent);
    }

    private static void styleOutlined(MaterialButton button, int textColor, int strokeColor) {
        button.setTextColor(ColorStateList.valueOf(textColor));
        button.setStrokeColor(ColorStateList.valueOf(strokeColor));
    }
}
