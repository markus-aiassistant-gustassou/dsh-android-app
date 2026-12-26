package dev.markus.dsh.main;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.Dialog;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.List;
import dev.markus.dsh.R;
import dev.markus.dsh.config.AccessProfile;
import dev.markus.dsh.config.AccessProfileIconRules;
import dev.markus.dsh.config.AccessProfileStore;
import dev.markus.dsh.connection.UrlRules;
import dev.markus.dsh.ui.ThemeUtil;

/**
 * Popups de seleção da tela principal: trocar perfil de acesso e trocar
 * servidor. Extraídos da MainActivity no Lote 4; o estado da sessão e as
 * ações de troca continuam na Activity, via Host.
 */
public final class MainPickerDialogs {

    public interface Host {
        boolean hasSessionRouter();

        List<String> configuredServers();

        String activeServerUrl();

        void onAccessProfileChosen(long profileId);

        void onServerChosen(String url);

        void openAccessProfiles();
    }

    private final Activity activity;
    private final Host host;
    private Dialog serverSelectorDialog;
    private Dialog accessProfileDialog;

    public MainPickerDialogs(Activity activity, Host host) {
        this.activity = activity;
        this.host = host;
    }

    public void dismissAll() {
        if (serverSelectorDialog != null) {
            if (serverSelectorDialog.isShowing()) {
                serverSelectorDialog.dismiss();
            }
            serverSelectorDialog = null;
        }
        if (accessProfileDialog != null) {
            if (accessProfileDialog.isShowing()) {
                accessProfileDialog.dismiss();
            }
            accessProfileDialog = null;
        }
    }

    @SuppressLint("InflateParams")
    void showAccessProfileSelector() {
        if (!host.hasSessionRouter()) {
            return;
        }
        final List<AccessProfile> profiles = AccessProfileStore.loadAll(activity);
        if (profiles.isEmpty()) {
            return;
        }
        long activeId = AccessProfileStore.activeId(activity);
        if (accessProfileDialog != null) {
            if (accessProfileDialog.isShowing()) {
                accessProfileDialog.dismiss();
            }
            accessProfileDialog = null;
        }
        LayoutInflater inflater = activity.getLayoutInflater();
        View content = inflater.inflate(R.layout.dialog_access_profiles, null);
        final Dialog dialog = new Dialog(activity);
        stylePopupHeaderIcon(content.findViewById(R.id.accessProfilePickerHeaderIcon));
        LinearLayout list = content.findViewById(R.id.accessProfilePickerList);
        for (AccessProfile profile : profiles) {
            final AccessProfile clicked = profile;
            boolean active = profile.id() == activeId;
            View row = inflatePickerRow(inflater, list, profile.name(),
                    UrlRules.redactUserInfo(profile.url()), active,
                    pickerIconFor(profile),
                    active ? activity.getString(R.string.access_profile_active, profile.name())
                            : profile.name());
            row.setOnClickListener(v -> {
                dialog.dismiss();
                host.onAccessProfileChosen(clicked.id());
            });
            list.addView(row);
        }
        dialog.setOnDismissListener(dismissed -> {
            if (accessProfileDialog == dismissed) {
                accessProfileDialog = null;
            }
        });
        Button cancel = content.findViewById(R.id.btnAccessProfilePickerCancel);
        stylePopupButton(cancel, Color.TRANSPARENT, popupOnSurfaceColor(), false);
        cancel.setOnClickListener(v -> dialog.dismiss());
        Button servers = content.findViewById(R.id.btnAccessProfilePickerServers);
        if (host.configuredServers().size() > 1) {
            servers.setVisibility(View.VISIBLE);
            stylePopupButton(servers, popupAccentContainerColor(),
                    popupAccentOnContainerColor(), false);
            servers.setOnClickListener(v -> {
                dialog.dismiss();
                showServerSelector();
            });
        } else {
            servers.setVisibility(View.GONE);
        }
        Button manage = content.findViewById(R.id.btnAccessProfilePickerManage);
        stylePopupButton(manage, popupAccentColor(), popupOnAccentColor(), false);
        manage.setOnClickListener(v -> {
            dialog.dismiss();
            host.openAccessProfiles();
        });
        accessProfileDialog = dialog;
        showPopupDialog(dialog, content,
                content.findViewById(R.id.accessProfilePickerScroll));
    }

    @SuppressLint("InflateParams")
    void showServerSelector() {
        if (!host.hasSessionRouter()) {
            return;
        }
        final List<String> servers = host.configuredServers();
        if (servers.isEmpty()) {
            return;
        }
        String active = host.activeServerUrl();
        if (serverSelectorDialog != null) {
            serverSelectorDialog.dismiss();
        }
        LayoutInflater inflater = activity.getLayoutInflater();
        View content = inflater.inflate(R.layout.dialog_server_selector, null);
        final Dialog dialog = new Dialog(activity);
        stylePopupHeaderIcon(content.findViewById(R.id.serverSelectorHeaderIcon));
        LinearLayout list = content.findViewById(R.id.serverSelectorList);
        for (String server : servers) {
            final String clickedServer = server;
            boolean isActive = server.equals(active);
            String display = UrlRules.redactUserInfo(server);
            View row = inflatePickerRow(inflater, list, display, null, isActive,
                    R.drawable.ic_servers,
                    isActive ? activity.getString(R.string.toast_server_selected, display)
                            : display);
            row.setOnClickListener(v -> {
                dialog.dismiss();
                host.onServerChosen(clickedServer);
            });
            list.addView(row);
        }
        dialog.setOnDismissListener(dismissed -> {
            if (serverSelectorDialog == dismissed) {
                serverSelectorDialog = null;
            }
        });
        Button cancel = content.findViewById(R.id.btnServerSelectorCancel);
        stylePopupButton(cancel, Color.TRANSPARENT, popupOnSurfaceColor(), false);
        cancel.setOnClickListener(v -> dialog.dismiss());
        serverSelectorDialog = dialog;
        showPopupDialog(dialog, content, content.findViewById(R.id.serverSelectorScroll));
    }

    private int pickerIconFor(AccessProfile profile) {
        switch (AccessProfileIconRules.kindForName(profile.name())) {
            case COMPUTER:
                return R.drawable.ic_device_monitor;
            case PHONE:
                return R.drawable.ic_device_phone;
            case HOME:
                return R.drawable.ic_home;
            case WORK:
                return R.drawable.ic_work;
            case ACCOUNT:
            default:
                return R.drawable.ic_account;
        }
    }

    private View inflatePickerRow(LayoutInflater inflater, LinearLayout parent,
                                  String title, String subtitle, boolean active,
                                  int iconRes, String description) {
        View row = inflater.inflate(R.layout.item_access_profile_picker, parent, false);
        row.setSaveFromParentEnabled(false);
        ImageView icon = row.findViewById(R.id.accessProfilePickerIcon);
        icon.setImageResource(iconRes);
        icon.setBackground(popupTileBackground());
        icon.setImageTintList(ColorStateList.valueOf(popupAccentColor()));
        TextView name = row.findViewById(R.id.accessProfilePickerName);
        name.setText(title);
        TextView url = row.findViewById(R.id.accessProfilePickerUrl);
        if (subtitle == null || subtitle.isEmpty()) {
            url.setVisibility(View.GONE);
        } else {
            url.setVisibility(View.VISIBLE);
            url.setText(subtitle);
        }
        ImageView check = row.findViewById(R.id.accessProfilePickerCheck);
        check.setVisibility(active ? View.VISIBLE : View.GONE);
        if (active) {
            check.setImageTintList(ColorStateList.valueOf(popupAccentColor()));
        }
        row.setContentDescription(description);
        return row;
    }

    private void stylePopupHeaderIcon(ImageView icon) {
        if (icon == null) {
            return;
        }
        icon.setBackground(popupTileBackground());
        icon.setImageTintList(ColorStateList.valueOf(popupAccentColor()));
    }

    private void stylePopupButton(Button button, int backgroundColor, int textColor,
                                  boolean stroke) {
        if (button == null) {
            return;
        }
        button.setSaveEnabled(false);
        button.setElevation(0f);
        GradientDrawable background = new GradientDrawable();
        background.setColor(backgroundColor);
        background.setCornerRadius(dpFloat(24));
        if (stroke) {
            background.setStroke(Math.max(1, Math.round(dpFloat(1))),
                    popupOutlineColor());
        }
        button.setBackground(background);
        button.setTextColor(textColor);
    }

    private GradientDrawable popupTileBackground() {
        GradientDrawable tile = new GradientDrawable();
        tile.setColor(popupAccentContainerColor());
        tile.setCornerRadius(dpFloat(12));
        return tile;
    }

    private GradientDrawable popupWindowBackground() {
        GradientDrawable background = new GradientDrawable();
        background.setColor(popupSurfaceColor());
        background.setStroke(Math.max(1, Math.round(dpFloat(1))), popupOutlineColor());
        background.setCornerRadius(dpFloat(24));
        return background;
    }

    private void showPopupDialog(Dialog dialog, View content, ScrollView scroll) {
        dialog.setContentView(content);
        dialog.setCanceledOnTouchOutside(true);
        Window window = dialog.getWindow();
        if (window == null) {
            dialog.show();
            return;
        }
        window.setBackgroundDrawable(popupWindowBackground());
        DisplayMetrics metrics = activity.getResources().getDisplayMetrics();
        WindowManager.LayoutParams params = window.getAttributes();
        int sideMargins = Math.round(dpFloat(24) * 2f);
        params.width = Math.max(0, metrics.widthPixels - sideMargins);
        params.height = WindowManager.LayoutParams.WRAP_CONTENT;
        params.gravity = Gravity.CENTER;
        if (scroll != null) {
            int widthSpec = android.view.View.MeasureSpec.makeMeasureSpec(
                    params.width, android.view.View.MeasureSpec.AT_MOST);
            int heightSpec = android.view.View.MeasureSpec.makeMeasureSpec(
                    0, android.view.View.MeasureSpec.UNSPECIFIED);
            content.measure(widthSpec, heightSpec);
            int maxHeight = Math.round(metrics.heightPixels * 0.7f);
            int excess = content.getMeasuredHeight() - maxHeight;
            if (excess > 0) {
                int newHeight = Math.max(0, scroll.getMeasuredHeight() - excess);
                scroll.getLayoutParams().height = newHeight;
            }
        }
        window.setAttributes(params);
        dialog.show();
    }

    private float dpFloat(float value) {
        return value * activity.getResources().getDisplayMetrics().density;
    }

    private boolean popupDark() {
        return ThemeUtil.isDark(activity);
    }

    private int popupSurfaceColor() {
        return activity.getColor(popupDark()
                ? R.color.menu_surface_dark : R.color.menu_surface_light);
    }

    private int popupOutlineColor() {
        return activity.getColor(popupDark()
                ? R.color.menu_outline_dark : R.color.menu_outline_light);
    }

    private int popupOnSurfaceColor() {
        return activity.getColor(popupDark() ? R.color.menu_on_surface_dark
                : R.color.menu_on_surface_light);
    }

    private int popupAccentColor() {
        return activity.getColor(ThemeUtil.accentColor(popupDark(),
                ThemeUtil.accentIndex(activity)));
    }

    private int popupOnAccentColor() {
        return activity.getColor(popupDark()
                ? R.color.menu_background_dark : R.color.menu_surface_light);
    }

    private int popupAccentContainerColor() {
        return activity.getColor(ThemeUtil.accentContainerColor(popupDark(),
                ThemeUtil.accentIndex(activity)));
    }

    private int popupAccentOnContainerColor() {
        return activity.getColor(ThemeUtil.accentOnContainerColor(popupDark(),
                ThemeUtil.accentIndex(activity)));
    }
}
