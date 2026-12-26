package dev.markus.dsh.main;

import android.app.Activity;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.color.MaterialColors;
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
    private BottomSheetDialog serverSelectorDialog;
    private BottomSheetDialog accessProfileDialog;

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
            accessProfileDialog.dismiss();
            accessProfileDialog = null;
        }
        Context context = ThemeUtil.settingsContext(activity);
        final BottomSheetDialog dialog = new BottomSheetDialog(context);
        dialog.setContentView(R.layout.dialog_access_profiles);
        dialog.getBehavior().setSkipCollapsed(true);
        LayoutInflater inflater = LayoutInflater.from(dialog.getContext());
        LinearLayout list = dialog.findViewById(R.id.accessProfilePickerList);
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
        MaterialButton cancel = dialog.findViewById(R.id.btnAccessProfilePickerCancel);
        cancel.setOnClickListener(v -> dialog.dismiss());
        MaterialButton servers = dialog.findViewById(R.id.btnAccessProfilePickerServers);
        if (host.configuredServers().size() > 1) {
            servers.setVisibility(View.VISIBLE);
            servers.setOnClickListener(v -> {
                dialog.dismiss();
                showServerSelector();
            });
        } else {
            servers.setVisibility(View.GONE);
        }
        MaterialButton manage = dialog.findViewById(R.id.btnAccessProfilePickerManage);
        manage.setOnClickListener(v -> {
            dialog.dismiss();
            host.openAccessProfiles();
        });
        accessProfileDialog = dialog;
        dialog.show();
    }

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
            serverSelectorDialog = null;
        }
        Context context = ThemeUtil.settingsContext(activity);
        final BottomSheetDialog dialog = new BottomSheetDialog(context);
        dialog.setContentView(R.layout.dialog_server_selector);
        dialog.getBehavior().setSkipCollapsed(true);
        LayoutInflater inflater = LayoutInflater.from(dialog.getContext());
        LinearLayout list = dialog.findViewById(R.id.serverSelectorList);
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
        MaterialButton cancel = dialog.findViewById(R.id.btnServerSelectorCancel);
        cancel.setOnClickListener(v -> dialog.dismiss());
        serverSelectorDialog = dialog;
        dialog.show();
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
        MaterialCardView card = (MaterialCardView) row;
        card.setCardBackgroundColor(active
                ? MaterialColors.getColor(row,
                        com.google.android.material.R.attr.colorSecondaryContainer)
                : MaterialColors.getColor(row,
                        com.google.android.material.R.attr.colorSurface));
        ImageView icon = row.findViewById(R.id.accessProfilePickerIcon);
        icon.setImageResource(iconRes);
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
        row.setContentDescription(description);
        return row;
    }
}
