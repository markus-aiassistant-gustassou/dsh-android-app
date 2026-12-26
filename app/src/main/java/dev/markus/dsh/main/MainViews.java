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
import com.google.android.material.progressindicator.LinearProgressIndicator;

import dev.markus.dsh.R;
import dev.markus.dsh.connection.ConnectivityRules;
import dev.markus.dsh.ui.ThemeUtil;

/**
 * Views da tela principal que não são exclusivas da barra lateral nem do
 * WebView: progresso, painel de erro, área de conteúdo e cores do tema.
 */
final class MainViews {

    private final Activity activity;
    private final LinearProgressIndicator progress;
    private final View errorPanel;
    private final ImageView errorStatusIcon;
    private final TextView errorText;
    private final MaterialButton btnRetry;
    private final MaterialButton btnTailscale;
    private final MaterialButton btnRecovery;
    private final MaterialButton btnCredentials;
    private final View content;

    MainViews(Activity activity) {
        this.activity = activity;
        Context themed = ThemeUtil.settingsContext(activity);
        LayoutInflater inflater = LayoutInflater.from(themed);
        ViewGroup progressHost = activity.findViewById(R.id.progressHost);
        View progressView = inflater.inflate(R.layout.view_main_progress, progressHost, false);
        progressHost.addView(progressView);
        progress = progressView.findViewById(R.id.progress);
        errorPanel = activity.findViewById(R.id.errorPanel);
        View errorContent = inflater.inflate(R.layout.view_main_error_panel,
                (ViewGroup) errorPanel, false);
        ((ViewGroup) errorPanel).addView(errorContent);
        errorStatusIcon = errorContent.findViewById(R.id.errorStatusIcon);
        errorText = errorContent.findViewById(R.id.errorText);
        btnRetry = errorContent.findViewById(R.id.btnRetry);
        btnTailscale = errorContent.findViewById(R.id.btnTailscale);
        btnRecovery = errorContent.findViewById(R.id.btnRecovery);
        btnCredentials = errorContent.findViewById(R.id.btnCredentials);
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

    void showError(String message, boolean offline) {
        progress.setVisibility(View.GONE);
        errorText.setText(message);
        btnTailscale.setVisibility(offline ? View.VISIBLE : View.GONE);
        errorPanel.setVisibility(View.VISIBLE);
    }

    void showOfflineError(ConnectivityRules.State state) {
        int messageRes;
        if (state == ConnectivityRules.State.OFFLINE) {
            messageRes = R.string.error_no_internet;
        } else if (state == ConnectivityRules.State.ONLINE_NO_VPN) {
            messageRes = R.string.error_offline_no_vpn;
        } else {
            messageRes = R.string.error_offline;
        }
        showError(activity.getString(messageRes),
                ConnectivityRules.shouldOfferTailscale(state));
    }

    void hideError() {
        errorPanel.setVisibility(View.GONE);
    }

    boolean isErrorVisible() {
        return errorPanel.getVisibility() == View.VISIBLE;
    }

    void applyThemeColors() {
        boolean dark = ThemeUtil.isDark(activity);
        ColorStateList textTint = ColorStateList.valueOf(dark ? Color.WHITE : Color.BLACK);
        errorPanel.setBackgroundColor(dark ? Color.BLACK : Color.WHITE);
        errorText.setTextColor(textTint);
        int accent = ThemeUtil.accentColor(activity);
        btnRetry.setBackgroundTintList(ColorStateList.valueOf(accent));
        btnRetry.setTextColor(ColorStateList.valueOf(dark ? Color.BLACK : Color.WHITE));
        int secondaryText = activity.getColor(dark
                ? R.color.menu_on_surface_dark : R.color.menu_on_surface_light);
        int outline = activity.getColor(dark
                ? R.color.menu_outline_dark : R.color.menu_outline_light);
        styleOutlined(btnTailscale, secondaryText, outline);
        styleOutlined(btnRecovery, secondaryText, outline);
        styleOutlined(btnCredentials, secondaryText, outline);
        errorStatusIcon.setImageTintList(ColorStateList.valueOf(activity.getColor(dark
                ? R.color.menu_error_dark : R.color.menu_error_light)));
        progress.setIndicatorColor(accent);
    }

    private static void styleOutlined(MaterialButton button, int textColor, int strokeColor) {
        button.setTextColor(ColorStateList.valueOf(textColor));
        button.setStrokeColor(ColorStateList.valueOf(strokeColor));
    }
}
