package dev.markus.dsh.main;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import dev.markus.dsh.R;
import dev.markus.dsh.connection.ConnectivityRules;
import dev.markus.dsh.ui.ThemeUtil;

/**
 * Views da tela principal que não são exclusivas da barra lateral nem do
 * WebView: progresso, painel de erro, área de conteúdo e cores do tema.
 */
final class MainViews {

    private final Activity activity;
    private final ProgressBar progress;
    private final View errorPanel;
    private final TextView errorText;
    private final View content;

    MainViews(Activity activity) {
        this.activity = activity;
        progress = activity.findViewById(R.id.progress);
        errorPanel = activity.findViewById(R.id.errorPanel);
        errorText = activity.findViewById(R.id.errorText);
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
        activity.findViewById(R.id.btnTailscale).setVisibility(offline ? View.VISIBLE : View.GONE);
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
        ColorStateList tint = ColorStateList.valueOf(dark ? Color.WHITE : Color.BLACK);
        errorPanel.setBackgroundColor(dark ? Color.BLACK : Color.WHITE);
        errorText.setTextColor(tint);
        setTextColor(R.id.btnRetry, tint);
        setTextColor(R.id.btnTailscale, tint);
        setTextColor(R.id.btnRecovery, tint);
        setTextColor(R.id.btnCredentials, tint);
    }

    private void setTextColor(int id, ColorStateList color) {
        View view = activity.findViewById(id);
        if (view instanceof TextView) {
            ((TextView) view).setTextColor(color);
        }
    }
}
