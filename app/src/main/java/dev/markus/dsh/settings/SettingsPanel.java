package dev.markus.dsh.settings;

import dev.markus.dsh.R;

import android.app.Activity;
import android.app.KeyguardManager;
import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.appcompat.app.AlertDialog;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;
import java.util.ArrayList;
import java.util.List;
import dev.markus.dsh.config.AppConfig;
import dev.markus.dsh.config.AppModules;
import dev.markus.dsh.config.ModuleId;
import dev.markus.dsh.config.SettingOptions;
import dev.markus.dsh.config.SettingsCatalog;
import dev.markus.dsh.config.SettingsSearchRules;
import dev.markus.dsh.lock.StepUpPrompt;
import dev.markus.dsh.notifications.NotificationCenter;
import dev.markus.dsh.ui.ThemeUtil;




/**
 * Cartões, linhas, resumos e opções da tela Configurar.
 */
public final class SettingsPanel {

    interface Listener {
        void onModuleChanged(ModuleId id);
        void onOptionChanged();
        void onThemeChanged();
        void onAccentChanged();
        void onAction(String actionId);
        void onPermissionButton();
        void onCardOpen(String cardId, String focusKey);
    }

    private static final class RowHolder {
        final SettingsCatalog.Row row;
        final View view;
        final MaterialSwitch toggle;
        final View choiceRow;
        final TextView choiceValue;
        final TextView summary;
        final TextView label;
        final View colorPreview;
        final String cardId;
        final String titleText;
        final String summaryText;
        final String focusKey;

        RowHolder(SettingsCatalog.Row row, View view, MaterialSwitch toggle,
                  View choiceRow, TextView choiceValue, TextView summary,
                  TextView label, View colorPreview,
                  String cardId, String titleText, String summaryText,
                  String focusKey) {
            this.row = row;
            this.view = view;
            this.toggle = toggle;
            this.choiceRow = choiceRow;
            this.choiceValue = choiceValue;
            this.summary = summary;
            this.label = label;
            this.colorPreview = colorPreview;
            this.cardId = cardId;
            this.titleText = titleText;
            this.summaryText = summaryText;
            this.focusKey = focusKey;
        }
    }

    private static final class SearchEntry {
        final String cardId;
        final String focusKey;
        final String titleText;
        final String summaryText;

        SearchEntry(String cardId, String focusKey, String titleText, String summaryText) {
            this.cardId = cardId;
            this.focusKey = focusKey;
            this.titleText = titleText;
            this.summaryText = summaryText;
        }
    }

    private static final class CardHolder {
        final SettingsCatalog.Card card;
        final View root;
        final TextView summary;
        final MaterialSwitch toggle;
        final String titleText;
        TextView disabledNote;
        TextView securityNote;
        String searchFocusKey;

        CardHolder(SettingsCatalog.Card card, View root, TextView summary,
                   MaterialSwitch toggle, String titleText) {
            this.card = card;
            this.root = root;
            this.summary = summary;
            this.toggle = toggle;
            this.titleText = titleText;
        }
    }

    private final Activity activity;
    private final LinearLayout container;
    private final Listener listener;
    private final List<RowHolder> rows = new ArrayList<>();
    private final List<CardHolder> cards = new ArrayList<>();
    private final List<SearchEntry> searchIndex = new ArrayList<>();
    private final List<SearchEntry> rootActionIndex = new ArrayList<>();
    private boolean binding;
    private boolean confirmingDisable;
    private StepUpPrompt pendingStepUp;
    private AlertDialog activeChoiceDialog;
    private boolean detailMode;
    private String filterQuery = "";
    private TextView notifyPermissionStatus;
    private Button btnNotifyPermission;

    SettingsPanel(Activity activity, LinearLayout container, Listener listener) {
        this.activity = activity;
        this.container = container;
        this.listener = listener;
    }

    boolean isFiltering() {
        return !SettingsSearchRules.normalize(filterQuery).isEmpty();
    }

    boolean queryMatchesRootAction() {
        if (!isFiltering()) {
            return false;
        }
        for (SearchEntry entry : rootActionIndex) {
            if (SettingsSearchRules.matches(filterQuery, entry.titleText, entry.summaryText)) {
                return true;
            }
        }
        return false;
    }

    int setFilterQuery(String query) {
        filterQuery = query == null ? "" : query;
        return applyFilter();
    }

    private int applyFilter() {
        if (!isFiltering()) {
            for (CardHolder holder : cards) {
                holder.root.setVisibility(View.VISIBLE);
                holder.searchFocusKey = null;
            }
            for (RowHolder holder : rows) {
                holder.view.setVisibility(View.VISIBLE);
            }
            return cards.size();
        }
        int visibleCards = 0;
        for (CardHolder holder : cards) {
            boolean cardMatches = SettingsSearchRules.matches(filterQuery, holder.titleText);
            boolean any = cardMatches;
            String focus = null;
            for (SearchEntry entry : searchIndex) {
                if (!holder.card.id.equals(entry.cardId)) {
                    continue;
                }
                boolean rowMatches = SettingsSearchRules.matches(
                        filterQuery, entry.titleText, entry.summaryText);
                if (rowMatches) {
                    any = true;
                    if (focus == null) {
                        focus = entry.focusKey;
                    }
                }
            }
            holder.searchFocusKey = cardMatches ? null : focus;
            holder.root.setVisibility(any ? View.VISIBLE : View.GONE);
            if (any) {
                visibleCards++;
            }
        }
        return visibleCards;
    }

    void rebuildRoot() {
        detailMode = false;
        rebuildAll(null);
    }

    void rebuildDetail(String cardId) {
        detailMode = true;
        rebuildAll(cardId);
    }

    private void rebuildAll(String onlyCardId) {
        binding = true;
        dismissChoiceDialog();
        rows.clear();
        cards.clear();
        searchIndex.clear();
        rootActionIndex.clear();
        container.removeAllViews();
        notifyPermissionStatus = null;
        btnNotifyPermission = null;
        LayoutInflater inflater = LayoutInflater.from(activity);
        for (SettingsCatalog.Card card : SettingsCatalog.cards()) {
            if (onlyCardId != null && !onlyCardId.equals(card.id)) {
                continue;
            }
            if (!detailMode) {
                buildSearchEntries(card);
            }
            if (detailMode) {
                addDetail(inflater, card);
            } else {
                addSection(inflater, card);
            }
        }
        if (!detailMode) {
            buildRootActionEntries();
        }
        binding = false;
        refreshRows();
        refreshCardState();
        applyFilter();
    }

    private void buildRootActionEntries() {
        rootActionIndex.add(new SearchEntry("", SettingsCatalog.ACTION_UPDATE,
                textOf(R.string.btn_check_update), ""));
        rootActionIndex.add(new SearchEntry("", SettingsCatalog.ACTION_CHANGELOG,
                textOf(R.string.btn_changelog), ""));
        rootActionIndex.add(new SearchEntry("", SettingsCatalog.ACTION_RESET,
                textOf(R.string.btn_reset_defaults), ""));
    }

    private void buildSearchEntries(SettingsCatalog.Card card) {
        for (SettingsCatalog.Row row : card.rows) {
            String title = row.type == SettingsCatalog.Type.PERMISSION
                    ? permissionTitleText() : textOf(row.titleRes);
            String summary = textOf(row.summaryRes);
            if (row.type == SettingsCatalog.Type.CHOICE) {
                summary = SettingsSearchRules.joinFields(summary, choiceLabelsText(row.id));
            }
            if (row.groupTitleRes != 0) {
                summary = SettingsSearchRules.joinFields(summary,
                        textOf(row.groupTitleRes));
            }
            searchIndex.add(new SearchEntry(card.id, focusKeyFor(row), title, summary));
        }
    }

    private String choiceLabelsText(String choiceId) {
        int arrayRes = arrayResForChoice(choiceId);
        if (arrayRes == 0) {
            return "";
        }
        return TextUtils.join(" ", activity.getResources().getStringArray(arrayRes));
    }

    private int arrayResForChoice(String choiceId) {
        if (SettingsCatalog.CHOICE_THEME.equals(choiceId)) {
            return R.array.theme_modes;
        }
        if (SettingsCatalog.CHOICE_ACCENT.equals(choiceId)) {
            return R.array.accent_colors;
        }
        if (SettingsCatalog.CHOICE_BAR_POSITION.equals(choiceId)) {
            return R.array.bar_positions;
        }
        if (SettingsCatalog.CHOICE_BAR_SLOTS.equals(choiceId)) {
            return R.array.bar_slots;
        }
        if (SettingsCatalog.CHOICE_ANIMATION.equals(choiceId)) {
            return R.array.animation_speeds;
        }
        if (SettingsCatalog.CHOICE_TEXT_SIZE.equals(choiceId)) {
            return R.array.text_sizes;
        }
        if (SettingsCatalog.CHOICE_LOCK_TIMEOUT.equals(choiceId)) {
            return R.array.lock_timeout_options;
        }
        return 0;
    }

    private String permissionTitleText() {
        return activity.getString(R.string.btn_notify_permission) + " "
                + activity.getString(R.string.btn_notify_settings) + " "
                + activity.getString(R.string.notify_permission_missing) + " "
                + activity.getString(R.string.notify_permission_ok);
    }

    private static String focusKeyFor(SettingsCatalog.Row row) {
        // O id da linha de interruptor já é a chave do módulo no catálogo.
        return row.id;
    }

    View rowViewForFocus(String focusKey) {
        if (focusKey == null) {
            return null;
        }
        for (RowHolder holder : rows) {
            if (focusKey.equals(holder.focusKey)) {
                return holder.view;
            }
        }
        return null;
    }

    private void addSection(LayoutInflater inflater, SettingsCatalog.Card card) {
        View view = inflater.inflate(R.layout.item_setting_section, container, false);
        ImageView icon = view.findViewById(R.id.cardIcon);
        TextView title = view.findViewById(R.id.cardTitle);
        TextView summary = view.findViewById(R.id.cardSummary);
        MaterialSwitch toggle = view.findViewById(R.id.cardSwitch);
        ImageView chevron = view.findViewById(R.id.cardChevron);
        icon.setImageResource(iconForCard(card.id));
        title.setText(card.titleRes);
        boolean rtl = activity.getResources().getConfiguration()
                .getLayoutDirection() == View.LAYOUT_DIRECTION_RTL;
        chevron.setImageResource(rtl
                ? R.drawable.ic_chevron_left : R.drawable.ic_chevron_right);
        CardHolder holder = new CardHolder(card, view, summary, toggle,
                activity.getString(card.titleRes));
        setupMasterToggle(card, holder);
        view.setContentDescription(activity.getString(
                R.string.settings_section_open, holder.titleText));
        view.setOnClickListener(v ->
                listener.onCardOpen(card.id, holder.searchFocusKey));
        container.addView(view);
        cards.add(holder);
    }

    private void addDetail(LayoutInflater inflater, SettingsCatalog.Card card) {
        View header = inflater.inflate(R.layout.item_setting_page_header, container, false);
        ImageView icon = header.findViewById(R.id.pageHeaderIcon);
        TextView title = header.findViewById(R.id.pageHeaderTitle);
        TextView summary = header.findViewById(R.id.pageHeaderSummary);
        MaterialSwitch toggle = header.findViewById(R.id.pageHeaderSwitch);
        icon.setImageResource(iconForCard(card.id));
        title.setText(card.titleRes);
        summary.setText(summaryFor(card.id));
        CardHolder holder = new CardHolder(card, header, summary, toggle,
                activity.getString(card.titleRes));
        setupMasterToggle(card, holder);
        container.addView(header);
        if (card.master != null) {
            TextView note = (TextView) inflater.inflate(
                    R.layout.item_setting_note, container, false);
            container.addView(note);
            holder.disabledNote = note;
        }
        if (SettingsCatalog.CARD_SECURITY.equals(card.id)) {
            TextView note = (TextView) inflater.inflate(
                    R.layout.item_setting_note, container, false);
            container.addView(note);
            holder.securityNote = note;
        }
        int lastGroup = 0;
        for (SettingsCatalog.Row row : card.rows) {
            if (row.groupTitleRes != 0 && row.groupTitleRes != lastGroup) {
                TextView group = (TextView) inflater.inflate(
                        R.layout.item_setting_group_header, container, false);
                group.setText(row.groupTitleRes);
                container.addView(group);
                lastGroup = row.groupTitleRes;
            }
            addRow(inflater, container, card, row);
        }
        cards.add(holder);
    }

    private void setupMasterToggle(SettingsCatalog.Card card, CardHolder holder) {
        MaterialSwitch toggle = holder.toggle;
        if (card.master == null) {
            toggle.setVisibility(View.GONE);
            return;
        }
        toggle.setVisibility(View.VISIBLE);
        toggle.setSaveEnabled(false);
        toggle.setContentDescription(activity.getString(R.string.card_switch_desc,
                activity.getString(card.titleRes)));
        toggle.setChecked(AppModules.rawEnabled(activity, card.master));
        toggle.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (binding) {
                return;
            }
            requestModuleChange(toggle, card.master, isChecked);
        });
    }

    private void addRow(LayoutInflater inflater, LinearLayout parent,
                        SettingsCatalog.Card card, SettingsCatalog.Row row) {
        switch (row.type) {
            case MODULE_TOGGLE:
                addToggle(inflater, parent, card, row);
                break;
            case CHOICE:
                addChoice(inflater, parent, card, row);
                break;
            case ACTION:
                addAction(inflater, parent, card, row);
                break;
            case PERMISSION:
                addPermission(inflater, parent, card, row);
                break;
            case RESET:
                addReset(inflater, parent, card, row);
                break;
            default:
                break;
        }
    }

    private void addToggle(LayoutInflater inflater, LinearLayout parent,
                           SettingsCatalog.Card card, SettingsCatalog.Row row) {
        View view = inflater.inflate(R.layout.item_setting_toggle, parent, false);
        MaterialSwitch toggle = view.findViewById(R.id.settingToggle);
        TextView label = view.findViewById(R.id.settingToggleLabel);
        TextView summary = view.findViewById(R.id.settingSummary);
        view.setSaveFromParentEnabled(false);
        toggle.setSaveEnabled(false);
        label.setText(row.titleRes);
        label.setLabelFor(toggle.getId());
        toggle.setChecked(AppModules.rawEnabled(activity, row.module));
        toggle.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (binding) {
                return;
            }
            requestModuleChange(toggle, row.module, isChecked);
        });
        parent.addView(view);
        rows.add(new RowHolder(row, view, toggle, null, null, summary, label, null, card.id,
                textOf(row.titleRes), textOf(row.summaryRes), focusKeyFor(row)));
    }

    private void addChoice(LayoutInflater inflater, LinearLayout parent,
                           SettingsCatalog.Card card, SettingsCatalog.Row row) {
        View view = inflater.inflate(R.layout.item_setting_choice, parent, false);
        View choiceRow = view.findViewById(R.id.settingChoiceRow);
        TextView label = view.findViewById(R.id.settingLabel);
        TextView value = view.findViewById(R.id.settingChoiceValue);
        TextView summary = view.findViewById(R.id.settingSummary);
        View preview = view.findViewById(R.id.settingColorPreview);
        view.setSaveFromParentEnabled(false);
        choiceRow.setSaveEnabled(false);
        value.setSaveEnabled(false);
        label.setText(row.titleRes);
        label.setLabelFor(choiceRow.getId());
        if (row.summaryRes != 0) {
            summary.setText(row.summaryRes);
            summary.setVisibility(View.VISIBLE);
        }
        if (SettingsCatalog.CHOICE_ACCENT.equals(row.id)) {
            preview.setVisibility(View.VISIBLE);
        }
        parent.addView(view);
        RowHolder holder = new RowHolder(row, view, null, choiceRow, value, summary,
                label, preview, card.id, textOf(row.titleRes), textOf(row.summaryRes),
                focusKeyFor(row));
        rows.add(holder);
        bindChoice(holder);
    }

    private void addAction(LayoutInflater inflater, LinearLayout parent,
                           SettingsCatalog.Card card, SettingsCatalog.Row row) {
        View view = inflater.inflate(R.layout.item_setting_action, parent, false);
        ImageView icon = view.findViewById(R.id.settingActionIcon);
        TextView label = view.findViewById(R.id.settingActionLabel);
        TextView summary = view.findViewById(R.id.settingActionSummary);
        ImageView chevron = view.findViewById(R.id.settingActionChevron);
        icon.setImageResource(iconForAction(row.id));
        label.setText(row.titleRes);
        if (row.summaryRes != 0) {
            summary.setText(row.summaryRes);
            summary.setVisibility(View.VISIBLE);
        }
        boolean rtl = activity.getResources().getConfiguration()
                .getLayoutDirection() == View.LAYOUT_DIRECTION_RTL;
        chevron.setImageResource(rtl
                ? R.drawable.ic_chevron_left : R.drawable.ic_chevron_right);
        view.setOnClickListener(v -> listener.onAction(row.id));
        parent.addView(view);
        rows.add(new RowHolder(row, view, null, null, null, summary, null, null, card.id,
                textOf(row.titleRes), textOf(row.summaryRes), focusKeyFor(row)));
    }

    private void addPermission(LayoutInflater inflater, LinearLayout parent,
                               SettingsCatalog.Card card, SettingsCatalog.Row row) {
        View view = inflater.inflate(R.layout.item_setting_permission, parent, false);
        notifyPermissionStatus = view.findViewById(R.id.notifyPermissionStatus);
        btnNotifyPermission = view.findViewById(R.id.btnNotifyPermission);
        btnNotifyPermission.setOnClickListener(v -> listener.onPermissionButton());
        parent.addView(view);
        String title = permissionTitleText();
        rows.add(new RowHolder(row, view, null, null, null, null, null, null, card.id,
                title, "", focusKeyFor(row)));
    }

    private void addReset(LayoutInflater inflater, LinearLayout parent,
                          SettingsCatalog.Card card, SettingsCatalog.Row row) {
        View view = inflater.inflate(R.layout.item_setting_reset, parent, false);
        ((Button) view.findViewById(R.id.btnResetDefaults))
                .setOnClickListener(v -> listener.onAction(SettingsCatalog.ACTION_RESET));
        parent.addView(view);
        rows.add(new RowHolder(row, view, null, null, null, null, null, null, card.id,
                textOf(row.titleRes), "", focusKeyFor(row)));
    }

    private String textOf(int resId) {
        return resId == 0 ? "" : activity.getString(resId);
    }

    void refreshRows() {
        for (RowHolder holder : rows) {
            SettingsCatalog.Row row = holder.row;
            if (row.type == SettingsCatalog.Type.MODULE_TOGGLE) {
                boolean parentOn;
                if (row.parent == ModuleId.APP_LOCK && !isDeviceSecure()) {
                    parentOn = false;
                } else {
                    parentOn = row.parent == null
                            || AppModules.isEnabled(activity, row.parent);
                }
                holder.toggle.setEnabled(parentOn);
                if (!parentOn) {
                    holder.summary.setText(disabledParentText(row.parent));
                    holder.summary.setVisibility(View.VISIBLE);
                } else if (row.summaryRes != 0) {
                    holder.summary.setText(row.summaryRes);
                    holder.summary.setVisibility(View.VISIBLE);
                } else {
                    holder.summary.setVisibility(View.GONE);
                }
            } else if (row.type == SettingsCatalog.Type.CHOICE) {
                boolean parentOn;
                if (row.parent == null) {
                    parentOn = true;
                } else if (row.parent == ModuleId.APP_LOCK && !isDeviceSecure()) {
                    parentOn = false;
                } else {
                    parentOn = AppModules.isEnabled(activity, row.parent);
                }
                holder.choiceRow.setEnabled(parentOn);
                holder.choiceRow.setAlpha(parentOn ? 1f : 0.5f);
                refreshChoiceValue(holder);
                if (holder.summary != null) {
                    if (!parentOn) {
                        holder.summary.setText(disabledParentText(row.parent));
                        holder.summary.setVisibility(View.VISIBLE);
                    } else if (row.summaryRes != 0) {
                        holder.summary.setText(row.summaryRes);
                        holder.summary.setVisibility(View.VISIBLE);
                    } else {
                        holder.summary.setVisibility(View.GONE);
                    }
                }
            }
        }
    }

    void refreshCardState() {
        for (CardHolder holder : cards) {
            holder.summary.setText(summaryFor(holder.card.id));
            if (holder.securityNote != null) {
                if (AppModules.isEnabled(activity, ModuleId.SECURITY_WARNINGS)) {
                    holder.securityNote.setText(securityStatusText());
                    holder.securityNote.setVisibility(View.VISIBLE);
                } else {
                    holder.securityNote.setVisibility(View.GONE);
                }
            }
            if (holder.card.master == null) {
                continue;
            }
            if (holder.card.master == ModuleId.APP_LOCK) {
                boolean secure = isDeviceSecure();
                boolean on = secure && AppModules.isEnabled(activity, ModuleId.APP_LOCK);
                holder.toggle.setEnabled(secure);
                syncMasterToggle(holder, on);
                if (holder.disabledNote != null) {
                    if (!secure) {
                        holder.disabledNote.setText(R.string.label_app_lock_unavailable);
                        holder.disabledNote.setVisibility(View.VISIBLE);
                    } else {
                        holder.disabledNote.setVisibility(View.GONE);
                    }
                }
            } else {
                boolean on = AppModules.isEnabled(activity, holder.card.master);
                syncMasterToggle(holder, on);
                if (holder.disabledNote != null) {
                    holder.disabledNote.setText(R.string.option_requires_parent);
                    holder.disabledNote.setVisibility(on ? View.GONE : View.VISIBLE);
                }
            }
        }
    }

    private void syncMasterToggle(CardHolder holder, boolean on) {
        boolean wasBinding = binding;
        binding = true;
        holder.toggle.setChecked(on);
        binding = wasBinding;
    }

    private void requestModuleChange(MaterialSwitch switchView, ModuleId module,
                                     boolean isChecked) {
        if (!isChecked && confirmingDisable) {
            setSwitchChecked(switchView, true);
            return;
        }
        if (!isChecked && needsDisableConfirmation(module)) {
            setSwitchChecked(switchView, true);
            confirmDisable(switchView, module);
            return;
        }
        applyModuleChange(switchView, module, isChecked);
    }

    private boolean needsDisableConfirmation(ModuleId module) {
        if (module != ModuleId.APP_LOCK && module != ModuleId.LOCK_CONFIRM_DISABLE) {
            return false;
        }
        if (!isDeviceSecure()) {
            return false;
        }
        return AppModules.isEnabled(activity, ModuleId.LOCK_CONFIRM_DISABLE);
    }

    private void confirmDisable(final MaterialSwitch switchView, final ModuleId module) {
        confirmingDisable = true;
        pendingStepUp = new StepUpPrompt(activity,
                R.string.security_confirm_disable_title,
                R.string.security_confirm_disable_subtitle,
                new StepUpPrompt.Callback() {
                    @Override
                    public void onSuccess() {
                        confirmingDisable = false;
                        pendingStepUp = null;
                        if (activity.isFinishing() || activity.isDestroyed()) {
                            return;
                        }
                        applyModuleChange(switchView, module, false);
                    }

                    @Override
                    public void onCancel() {
                        confirmingDisable = false;
                        pendingStepUp = null;
                        setSwitchChecked(switchView, true);
                        refreshRows();
                        refreshCardState();
                    }

                    @Override
                    public void onError(int errorCode) {
                        confirmingDisable = false;
                        pendingStepUp = null;
                        setSwitchChecked(switchView, true);
                        refreshRows();
                        refreshCardState();
                    }
                });
        pendingStepUp.start();
    }

    void shutdown() {
        dismissChoiceDialog();
        if (pendingStepUp != null) {
            pendingStepUp.cancel();
            pendingStepUp = null;
        }
        confirmingDisable = false;
    }

    private void applyModuleChange(MaterialSwitch switchView, ModuleId module,
                                   boolean enabled) {
        AppModules.setEnabled(activity, module, enabled);
        setSwitchChecked(switchView, enabled);
        listener.onModuleChanged(module);
    }

    private void setSwitchChecked(MaterialSwitch switchView, boolean checked) {
        boolean wasBinding = binding;
        binding = true;
        switchView.setChecked(checked);
        binding = wasBinding;
    }

    private String securityStatusText() {
        if (AppConfig.passwordStorage(activity) == AppConfig.PasswordStorage.EMPTY) {
            return activity.getString(R.string.security_backup_off);
        }
        return activity.getString(R.string.credentials_password_status,
                AppConfig.passwordStateText(activity))
                + " " + activity.getString(R.string.security_backup_off);
    }

    private String summaryFor(String cardId) {
        if (SettingsCatalog.CARD_APPEARANCE.equals(cardId)) {
            String[] themes = activity.getResources().getStringArray(R.array.theme_modes);
            String[] sizes = activity.getResources().getStringArray(R.array.text_sizes);
            return activity.getString(R.string.summary_card_appearance,
                    valueAt(themes, AppConfig.themeMode(activity)),
                    state(AppModules.isEnabled(activity, ModuleId.TOUCH)),
                    valueAt(sizes, AppConfig.textSize(activity)),
                    state(AppModules.isEnabled(activity, ModuleId.MOBILE_SHELL)));
        }
        if (SettingsCatalog.CARD_SIDEBAR.equals(cardId)) {
            if (!AppModules.isEnabled(activity, ModuleId.SIDEBAR)) {
                return activity.getString(R.string.summary_card_sidebar_off);
            }
            String[] positions = activity.getResources()
                    .getStringArray(R.array.bar_positions);
            int positionIndex = SettingOptions.barPositionIndex(
                    AppConfig.barPosition(activity));
            return activity.getString(R.string.summary_card_sidebar_on,
                    valueAt(positions, positionIndex), AppConfig.barSlots(activity));
        }
        if (SettingsCatalog.CARD_NOTIFICATIONS.equals(cardId)) {
            if (!AppModules.isEnabled(activity, ModuleId.NOTIFICATIONS)) {
                return activity.getString(R.string.summary_card_notifications_off);
            }
            int types = 0;
            if (AppModules.isEnabled(activity, ModuleId.NOTIFY_APPROVAL)) types++;
            if (AppModules.isEnabled(activity, ModuleId.NOTIFY_QUESTION)) types++;
            if (AppModules.isEnabled(activity, ModuleId.NOTIFY_PLAN)) types++;
            if (AppModules.isEnabled(activity, ModuleId.NOTIFY_TURN)) types++;
            return activity.getString(R.string.summary_card_notifications_on, types,
                    state(AppModules.isEnabled(activity, ModuleId.NOTIFY_BACKGROUND)));
        }
        if (SettingsCatalog.CARD_SCREEN_GESTURES.equals(cardId)) {
            return activity.getString(R.string.summary_card_gestures,
                    state(AppModules.isEnabled(activity, ModuleId.PULL_REFRESH)),
                    state(AppModules.isEnabled(activity, ModuleId.PANEL_SWIPE)),
                    state(AppModules.isEnabled(activity, ModuleId.MUTE_START)),
                    state(AppModules.isEnabled(activity, ModuleId.KEEP_SCREEN)));
        }
        if (SettingsCatalog.CARD_SECURITY.equals(cardId)) {
            if (!isDeviceSecure()
                    || !AppModules.isEnabled(activity, ModuleId.APP_LOCK)) {
                return activity.getString(R.string.summary_card_security_off);
            }
            String[] timeouts = activity.getResources()
                    .getStringArray(R.array.lock_timeout_options);
            return activity.getString(R.string.summary_card_security_on,
                    valueAt(timeouts, SettingOptions.lockTimeoutIndex(
                            AppConfig.lockTimeout(activity))));
        }
        if (SettingsCatalog.CARD_INTEGRATIONS.equals(cardId)) {
            return activity.getString(R.string.summary_card_integrations,
                    state(AppModules.isEnabled(activity, ModuleId.SHARE_TARGET)),
                    state(AppModules.isEnabled(activity, ModuleId.SHORTCUT_RELOAD)),
                    state(AppModules.isEnabled(activity, ModuleId.NATIVE_DOWNLOAD)),
                    state(AppModules.isEnabled(activity, ModuleId.SHORTCUT_VOICE)
                            || AppModules.isEnabled(activity, ModuleId.SHORTCUT_NEW_CHAT)));
        }
        if (SettingsCatalog.CARD_ACCOUNT.equals(cardId)) {
            return activity.getString(R.string.summary_card_account);
        }
        return "";
    }

    private String state(boolean on) {
        return activity.getString(on ? R.string.state_yes : R.string.state_no);
    }

    private int requiredFeatureRes(ModuleId parent) {
        if (parent == ModuleId.APP_LOCK) {
            return R.string.group_lock;
        }
        if (parent == ModuleId.NOTIFICATIONS) {
            return R.string.notify_section;
        }
        if (parent == ModuleId.SIDEBAR) {
            return R.string.section_sidebar;
        }
        if (parent == ModuleId.TOUCH) {
            return R.string.label_touch_mode;
        }
        if (parent == ModuleId.UPDATE_NOTIFY) {
            return R.string.label_update_notify;
        }
        if (parent == ModuleId.NOTIFY_BACKGROUND) {
            return R.string.label_notify_background;
        }
        return 0;
    }

    private String disabledParentText(ModuleId parent) {
        if (parent == ModuleId.APP_LOCK && !isDeviceSecure()) {
            return activity.getString(R.string.label_app_lock_unavailable);
        }
        return requiresParentText(parent);
    }

    private String requiresParentText(ModuleId parent) {
        int titleRes = requiredFeatureRes(parent);
        if (titleRes != 0) {
            return activity.getString(R.string.option_requires_feature,
                    activity.getString(titleRes));
        }
        return activity.getString(R.string.option_requires_parent);
    }

    private static String valueAt(String[] values, int index) {
        if (values.length == 0) {
            return "";
        }
        int safe = Math.max(0, Math.min(index, values.length - 1));
        return values[safe];
    }

    private void bindChoice(final RowHolder holder) {
        holder.choiceRow.setOnClickListener(v -> showChoiceDialog(holder));
        refreshChoiceValue(holder);
    }

    private void refreshChoiceValue(RowHolder holder) {
        int arrayRes = arrayResForChoice(holder.row.id);
        if (arrayRes == 0 || holder.choiceValue == null) {
            return;
        }
        String[] labels = activity.getResources().getStringArray(arrayRes);
        if (labels.length == 0) {
            return;
        }
        int selected = Math.max(0, Math.min(
                selectedChoiceIndex(holder.row.id), labels.length - 1));
        holder.choiceValue.setText(labels[selected]);
        if (holder.colorPreview != null
                && holder.colorPreview.getVisibility() == View.VISIBLE) {
            setColorPreview(holder.colorPreview, selected);
        }
    }

    private int selectedChoiceIndex(String id) {
        if (SettingsCatalog.CHOICE_THEME.equals(id)) {
            return AppConfig.themeMode(activity);
        }
        if (SettingsCatalog.CHOICE_ACCENT.equals(id)) {
            return AppConfig.accentColor(activity);
        }
        if (SettingsCatalog.CHOICE_BAR_POSITION.equals(id)) {
            return SettingOptions.barPositionIndex(AppConfig.barPosition(activity));
        }
        if (SettingsCatalog.CHOICE_BAR_SLOTS.equals(id)) {
            return SettingOptions.slotsIndex(AppConfig.barSlots(activity));
        }
        if (SettingsCatalog.CHOICE_ANIMATION.equals(id)) {
            return SettingOptions.animationIndex(AppConfig.animationDuration(activity));
        }
        if (SettingsCatalog.CHOICE_TEXT_SIZE.equals(id)) {
            return AppConfig.textSize(activity);
        }
        if (SettingsCatalog.CHOICE_LOCK_TIMEOUT.equals(id)) {
            return SettingOptions.lockTimeoutIndex(AppConfig.lockTimeout(activity));
        }
        return 0;
    }

    private void showChoiceDialog(final RowHolder holder) {
        if (!holder.choiceRow.isEnabled()) {
            return;
        }
        int arrayRes = arrayResForChoice(holder.row.id);
        if (arrayRes == 0) {
            return;
        }
        final CharSequence[] items = activity.getResources().getStringArray(arrayRes);
        if (items.length == 0) {
            return;
        }
        final int selected = Math.max(0, Math.min(
                selectedChoiceIndex(holder.row.id), items.length - 1));
        dismissChoiceDialog();
        AlertDialog dialog = new MaterialAlertDialogBuilder(activity)
                .setTitle(holder.row.titleRes)
                .setSingleChoiceItems(items, selected, (choiceDialog, which) -> {
                    choiceDialog.dismiss();
                    if (which == selected || which < 0 || which >= items.length) {
                        return;
                    }
                    holder.choiceValue.setText(items[which]);
                    if (holder.colorPreview != null
                            && holder.colorPreview.getVisibility() == View.VISIBLE) {
                        setColorPreview(holder.colorPreview, which);
                    }
                    applyChoice(holder.row.id, which);
                })
                .create();
        activeChoiceDialog = dialog;
        dialog.setOnDismissListener(dismissed -> {
            if (activeChoiceDialog == dismissed) {
                activeChoiceDialog = null;
            }
        });
        dialog.show();
    }

    private void dismissChoiceDialog() {
        if (activeChoiceDialog != null) {
            if (activeChoiceDialog.isShowing()) {
                activeChoiceDialog.dismiss();
            }
            activeChoiceDialog = null;
        }
    }

    private void applyChoice(String id, int index) {
        if (SettingsCatalog.CHOICE_THEME.equals(id)) {
            AppConfig.setThemeMode(activity, index);
            listener.onThemeChanged();
        } else if (SettingsCatalog.CHOICE_ACCENT.equals(id)) {
            AppConfig.setAccentColor(activity, index);
            listener.onAccentChanged();
        } else if (SettingsCatalog.CHOICE_BAR_POSITION.equals(id)) {
            AppConfig.setBarPosition(activity, SettingOptions.barPositionFor(index));
            listener.onOptionChanged();
        } else if (SettingsCatalog.CHOICE_BAR_SLOTS.equals(id)) {
            AppConfig.setBarSlots(activity, SettingOptions.slotsFor(index));
            listener.onOptionChanged();
        } else if (SettingsCatalog.CHOICE_ANIMATION.equals(id)) {
            AppConfig.setAnimationDuration(activity, SettingOptions.durationFor(index));
            listener.onOptionChanged();
        } else if (SettingsCatalog.CHOICE_TEXT_SIZE.equals(id)) {
            AppConfig.setTextSize(activity, index);
            listener.onOptionChanged();
        } else if (SettingsCatalog.CHOICE_LOCK_TIMEOUT.equals(id)) {
            AppConfig.setLockTimeout(activity, SettingOptions.lockTimeoutFor(index));
            listener.onOptionChanged();
        }
    }

    void updateNotifyUi() {
        if (notifyPermissionStatus == null || btnNotifyPermission == null) {
            return;
        }
        boolean granted = NotificationCenter.canPost(activity);
        notifyPermissionStatus.setText(granted
                ? R.string.notify_permission_ok : R.string.notify_permission_missing);
        btnNotifyPermission.setVisibility(granted ? View.GONE : View.VISIBLE);
        btnNotifyPermission.setText(AppConfig.isNotifyAsked(activity)
                ? R.string.btn_notify_settings : R.string.btn_notify_permission);
    }

    private boolean isDeviceSecure() {
        KeyguardManager manager = (KeyguardManager) activity.getSystemService(
                Context.KEYGUARD_SERVICE);
        return manager != null && manager.isDeviceSecure();
    }

    private int iconForCard(String cardId) {
        if (SettingsCatalog.CARD_APPEARANCE.equals(cardId)) {
            return R.drawable.ic_palette;
        }
        if (SettingsCatalog.CARD_SIDEBAR.equals(cardId)) {
            return R.drawable.ic_panel_right;
        }
        if (SettingsCatalog.CARD_NOTIFICATIONS.equals(cardId)) {
            return R.drawable.ic_notification;
        }
        if (SettingsCatalog.CARD_SCREEN_GESTURES.equals(cardId)) {
            return R.drawable.ic_gesture;
        }
        if (SettingsCatalog.CARD_SECURITY.equals(cardId)) {
            return R.drawable.ic_lock;
        }
        if (SettingsCatalog.CARD_INTEGRATIONS.equals(cardId)) {
            return R.drawable.ic_extension;
        }
        if (SettingsCatalog.CARD_ACCOUNT.equals(cardId)) {
            return R.drawable.ic_account;
        }
        return R.drawable.ic_gear;
    }

    private int iconForAction(String actionId) {
        if (SettingsCatalog.ACTION_BATTERY.equals(actionId)) {
            return R.drawable.ic_battery;
        }
        if (SettingsCatalog.ACTION_CREDENTIALS.equals(actionId)) {
            return R.drawable.ic_key;
        }
        if (SettingsCatalog.ACTION_ACCESS_PROFILES.equals(actionId)
                || SettingsCatalog.ACTION_ADDRESSES.equals(actionId)) {
            return R.drawable.ic_servers;
        }
        if (SettingsCatalog.ACTION_RECOVERY.equals(actionId)) {
            return R.drawable.ic_refresh;
        }
        if (SettingsCatalog.ACTION_DIAGNOSTICS.equals(actionId)) {
            return R.drawable.ic_info;
        }
        if (SettingsCatalog.ACTION_EXPORT_PROFILES.equals(actionId)) {
            return R.drawable.ic_export;
        }
        if (SettingsCatalog.ACTION_IMPORT_PROFILES.equals(actionId)) {
            return R.drawable.ic_import;
        }
        return R.drawable.ic_extension;
    }

    private void setColorPreview(View preview, int accent) {
        GradientDrawable dot = new GradientDrawable();
        dot.setShape(GradientDrawable.OVAL);
        dot.setColor(ThemeUtil.accentColor(
                activity, ThemeUtil.isDark(activity), accent));
        preview.setBackground(dot);
    }

}
