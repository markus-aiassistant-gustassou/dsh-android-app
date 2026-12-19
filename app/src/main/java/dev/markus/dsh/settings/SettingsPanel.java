package dev.markus.dsh.settings;

import dev.markus.dsh.R;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.KeyguardManager;
import android.content.Context;
import android.animation.ValueAnimator;
import android.transition.AutoTransition;
import android.transition.TransitionManager;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;
import dev.markus.dsh.config.AppConfig;
import dev.markus.dsh.config.AppModules;
import dev.markus.dsh.config.ModuleId;
import dev.markus.dsh.config.SettingOptions;
import dev.markus.dsh.config.SettingsCatalog;
import dev.markus.dsh.config.SettingsSearchRules;
import dev.markus.dsh.notifications.NotificationCenter;




/**
 * Cartões, linhas, resumos e opções da tela Configurar.
 */
@SuppressLint("UseSwitchCompatOrMaterialCode")
public final class SettingsPanel {

    interface Listener {
        void onModuleChanged(ModuleId id);
        void onOptionChanged();
        void onThemeChanged();
        void onAction(String actionId);
        void onPermissionButton();
    }

    private interface ChoiceHandler {
        void onSelected(int index);
    }

    private static final class RowHolder {
        final SettingsCatalog.Row row;
        final View view;
        final Switch toggle;
        final TextView summary;
        final Spinner spinner;
        final TextView label;
        final String cardId;
        final String titleText;
        final String summaryText;

        RowHolder(SettingsCatalog.Row row, View view, Switch toggle,
                  TextView summary, Spinner spinner, TextView label,
                  String cardId, String titleText, String summaryText) {
            this.row = row;
            this.view = view;
            this.toggle = toggle;
            this.summary = summary;
            this.spinner = spinner;
            this.label = label;
            this.cardId = cardId;
            this.titleText = titleText;
            this.summaryText = summaryText;
        }
    }

    private static final class CardHolder {
        final SettingsCatalog.Card card;
        final View root;
        final TextView summary;
        final Switch toggle;
        final LinearLayout detail;
        final ImageView chevron;
        final String titleText;
        TextView disabledNote;

        CardHolder(SettingsCatalog.Card card, View root, TextView summary,
                   Switch toggle, LinearLayout detail, ImageView chevron, String titleText) {
            this.card = card;
            this.root = root;
            this.summary = summary;
            this.toggle = toggle;
            this.detail = detail;
            this.chevron = chevron;
            this.titleText = titleText;
        }
    }

    private final Activity activity;
    private final LinearLayout container;
    private final Listener listener;
    private final List<RowHolder> rows = new ArrayList<>();
    private final List<CardHolder> cards = new ArrayList<>();
    private boolean binding;
    private String expandedCardId;
    private String filterQuery = "";
    private TextView notifyPermissionStatus;
    private Button btnNotifyPermission;

    SettingsPanel(Activity activity, LinearLayout container, Listener listener) {
        this.activity = activity;
        this.container = container;
        this.listener = listener;
    }

    String expandedCardId() {
        return expandedCardId;
    }

    void setExpandedCardId(String id) {
        expandedCardId = id;
    }

    boolean isFiltering() {
        return !SettingsSearchRules.normalize(filterQuery).isEmpty();
    }

    int setFilterQuery(String query) {
        filterQuery = query == null ? "" : query;
        return applyFilter();
    }

    private int applyFilter() {
        if (!isFiltering()) {
            for (CardHolder holder : cards) {
                boolean open = holder.card.id.equals(expandedCardId);
                holder.root.setVisibility(View.VISIBLE);
                holder.detail.setVisibility(open ? View.VISIBLE : View.GONE);
                holder.chevron.setRotation(open ? 180f : 0f);
            }
            for (RowHolder holder : rows) {
                holder.view.setVisibility(View.VISIBLE);
            }
            return cards.size();
        }
        int visibleCards = 0;
        for (CardHolder holder : cards) {
            boolean cardMatches = SettingsSearchRules.matches(filterQuery, holder.titleText);
            boolean anyRow = false;
            for (RowHolder row : rows) {
                if (!holder.card.id.equals(row.cardId)) {
                    continue;
                }
                boolean rowMatches = cardMatches || SettingsSearchRules.matches(
                        filterQuery, row.titleText, row.summaryText);
                row.view.setVisibility(rowMatches ? View.VISIBLE : View.GONE);
                if (rowMatches) {
                    anyRow = true;
                }
            }
            boolean show = cardMatches || anyRow;
            holder.root.setVisibility(show ? View.VISIBLE : View.GONE);
            holder.detail.setVisibility(show ? View.VISIBLE : View.GONE);
            holder.chevron.setRotation(show ? 180f : 0f);
            if (show) {
                visibleCards++;
            }
        }
        return visibleCards;
    }

    void rebuild() {
        binding = true;
        rows.clear();
        cards.clear();
        container.removeAllViews();
        notifyPermissionStatus = null;
        btnNotifyPermission = null;
        LayoutInflater inflater = LayoutInflater.from(activity);
        for (SettingsCatalog.Card card : SettingsCatalog.cards()) {
            addCard(inflater, card);
        }
        binding = false;
        refreshRows();
        refreshCardState();
        applyFilter();
    }

    private void addCard(LayoutInflater inflater, SettingsCatalog.Card card) {
        View view = inflater.inflate(R.layout.item_setting_card, container, false);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = activity.getResources()
                .getDimensionPixelSize(R.dimen.settings_card_gap);
        view.setLayoutParams(params);
        TextView title = view.findViewById(R.id.cardTitle);
        TextView summary = view.findViewById(R.id.cardSummary);
        Switch toggle = view.findViewById(R.id.cardSwitch);
        ImageView chevron = view.findViewById(R.id.cardChevron);
        LinearLayout detail = view.findViewById(R.id.cardDetail);
        View header = view.findViewById(R.id.cardHeader);
        title.setText(card.titleRes);
        CardHolder holder = new CardHolder(card, view, summary, toggle, detail, chevron,
                activity.getString(card.titleRes));
        if (card.master != null) {
            toggle.setVisibility(View.VISIBLE);
            toggle.setSaveEnabled(false);
            toggle.setContentDescription(activity.getString(R.string.card_switch_desc,
                    activity.getString(card.titleRes)));
            toggle.setChecked(AppModules.rawEnabled(activity, card.master));
            toggle.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (binding) {
                    return;
                }
                AppModules.setEnabled(activity, card.master, isChecked);
                listener.onModuleChanged(card.master);
            });
            TextView note = (TextView) inflater.inflate(
                    R.layout.item_setting_note, detail, false);
            detail.addView(note);
            holder.disabledNote = note;
        }
        header.setOnClickListener(v -> toggleCard(card.id));
        for (SettingsCatalog.Row row : card.rows) {
            addRow(inflater, detail, card, row);
        }
        boolean open = card.id.equals(expandedCardId);
        detail.setVisibility(open ? View.VISIBLE : View.GONE);
        chevron.setRotation(open ? 180f : 0f);
        container.addView(view);
        cards.add(holder);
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
        Switch toggle = view.findViewById(R.id.settingToggle);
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
            AppModules.setEnabled(activity, row.module, isChecked);
            listener.onModuleChanged(row.module);
        });
        parent.addView(view);
        rows.add(new RowHolder(row, view, toggle, summary, null, null, card.id,
                textOf(row.titleRes), textOf(row.summaryRes)));
    }

    private void addChoice(LayoutInflater inflater, LinearLayout parent,
                           SettingsCatalog.Card card, SettingsCatalog.Row row) {
        View view = inflater.inflate(R.layout.item_setting_choice, parent, false);
        TextView label = view.findViewById(R.id.settingLabel);
        Spinner spinner = view.findViewById(R.id.settingSpinner);
        view.setSaveFromParentEnabled(false);
        spinner.setSaveEnabled(false);
        label.setText(row.titleRes);
        parent.addView(view);
        rows.add(new RowHolder(row, view, null, null, spinner, label, card.id,
                textOf(row.titleRes), ""));
        bindChoice(row.id, spinner);
    }

    private void addAction(LayoutInflater inflater, LinearLayout parent,
                           SettingsCatalog.Card card, SettingsCatalog.Row row) {
        View view = inflater.inflate(R.layout.item_setting_action, parent, false);
        Button button = view.findViewById(R.id.settingAction);
        button.setText(row.titleRes);
        button.setOnClickListener(v -> listener.onAction(row.id));
        parent.addView(view);
        rows.add(new RowHolder(row, view, null, null, null, null, card.id,
                textOf(row.titleRes), textOf(row.summaryRes)));
    }

    private void addPermission(LayoutInflater inflater, LinearLayout parent,
                               SettingsCatalog.Card card, SettingsCatalog.Row row) {
        View view = inflater.inflate(R.layout.item_setting_permission, parent, false);
        notifyPermissionStatus = view.findViewById(R.id.notifyPermissionStatus);
        btnNotifyPermission = view.findViewById(R.id.btnNotifyPermission);
        btnNotifyPermission.setOnClickListener(v -> listener.onPermissionButton());
        parent.addView(view);
        String title = activity.getString(R.string.btn_notify_permission) + " "
                + activity.getString(R.string.btn_notify_settings) + " "
                + activity.getString(R.string.notify_permission_missing) + " "
                + activity.getString(R.string.notify_permission_ok);
        rows.add(new RowHolder(row, view, null, null, null, null, card.id,
                title, ""));
    }

    private void addReset(LayoutInflater inflater, LinearLayout parent,
                          SettingsCatalog.Card card, SettingsCatalog.Row row) {
        View view = inflater.inflate(R.layout.item_setting_reset, parent, false);
        ((Button) view.findViewById(R.id.btnResetDefaults))
                .setOnClickListener(v -> listener.onAction(SettingsCatalog.ACTION_RESET));
        parent.addView(view);
        rows.add(new RowHolder(row, view, null, null, null, null, card.id,
                textOf(row.titleRes), ""));
    }

    private String textOf(int resId) {
        return resId == 0 ? "" : activity.getString(resId);
    }

    private void toggleCard(String cardId) {
        if (isFiltering()) {
            return;
        }
        expandedCardId = cardId.equals(expandedCardId) ? null : cardId;
        boolean animate = container.isLaidOut() && ValueAnimator.areAnimatorsEnabled();
        if (animate) {
            AutoTransition transition = new AutoTransition();
            transition.setDuration(180L);
            TransitionManager.beginDelayedTransition(container, transition);
        }
        for (CardHolder holder : cards) {
            boolean open = holder.card.id.equals(expandedCardId);
            holder.detail.setVisibility(open ? View.VISIBLE : View.GONE);
            holder.chevron.animate().cancel();
            if (animate) {
                holder.chevron.animate()
                        .rotation(open ? 180f : 0f)
                        .setDuration(180L)
                        .start();
            } else {
                holder.chevron.setRotation(open ? 180f : 0f);
            }
        }
    }

    void refreshRows() {
        for (RowHolder holder : rows) {
            SettingsCatalog.Row row = holder.row;
            if (row.type == SettingsCatalog.Type.MODULE_TOGGLE) {
                boolean parentOn = row.parent == null
                        || AppModules.isEnabled(activity, row.parent);
                holder.toggle.setEnabled(parentOn);
                if (!parentOn) {
                    holder.summary.setText(R.string.option_requires_parent);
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
                holder.spinner.setEnabled(parentOn);
                float alpha = parentOn ? 1f : 0.5f;
                holder.spinner.setAlpha(alpha);
                holder.label.setAlpha(alpha);
            }
        }
    }

    void refreshCardState() {
        for (CardHolder holder : cards) {
            holder.summary.setText(summaryFor(holder.card.id));
            if (holder.card.master == null) {
                continue;
            }
            if (holder.card.master == ModuleId.APP_LOCK) {
                boolean secure = isDeviceSecure();
                boolean on = secure && AppModules.isEnabled(activity, ModuleId.APP_LOCK);
                holder.toggle.setEnabled(secure);
                if (holder.disabledNote != null) {
                    holder.disabledNote.setText(secure
                            ? R.string.option_requires_parent
                            : R.string.label_app_lock_unavailable);
                    holder.disabledNote.setVisibility(
                            secure && on ? View.GONE : View.VISIBLE);
                }
            } else {
                boolean on = AppModules.isEnabled(activity, holder.card.master);
                if (holder.disabledNote != null) {
                    holder.disabledNote.setText(R.string.option_requires_parent);
                    holder.disabledNote.setVisibility(on ? View.GONE : View.VISIBLE);
                }
            }
        }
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

    private static String valueAt(String[] values, int index) {
        if (values.length == 0) {
            return "";
        }
        int safe = Math.max(0, Math.min(index, values.length - 1));
        return values[safe];
    }

    private void bindChoice(String id, Spinner spinner) {
        if (SettingsCatalog.CHOICE_THEME.equals(id)) {
            bindSpinner(spinner, R.array.theme_modes,
                    AppConfig.themeMode(activity), index -> {
                        AppConfig.setThemeMode(activity, index);
                        listener.onThemeChanged();
                    });
        } else if (SettingsCatalog.CHOICE_BAR_POSITION.equals(id)) {
            int selected = SettingOptions.barPositionIndex(
                    AppConfig.barPosition(activity));
            bindSpinner(spinner, R.array.bar_positions, selected,
                    index -> {
                        AppConfig.setBarPosition(activity,
                                SettingOptions.barPositionFor(index));
                        listener.onOptionChanged();
                    });
        } else if (SettingsCatalog.CHOICE_BAR_SLOTS.equals(id)) {
            bindSpinner(spinner, R.array.bar_slots,
                    SettingOptions.slotsIndex(AppConfig.barSlots(activity)),
                    index -> {
                        AppConfig.setBarSlots(activity, SettingOptions.slotsFor(index));
                        listener.onOptionChanged();
                    });
        } else if (SettingsCatalog.CHOICE_ANIMATION.equals(id)) {
            int selected = SettingOptions.animationIndex(
                    AppConfig.animationDuration(activity));
            bindSpinner(spinner, R.array.animation_speeds, selected,
                    index -> {
                        AppConfig.setAnimationDuration(activity,
                                SettingOptions.durationFor(index));
                        listener.onOptionChanged();
                    });
        } else if (SettingsCatalog.CHOICE_TEXT_SIZE.equals(id)) {
            bindSpinner(spinner, R.array.text_sizes, AppConfig.textSize(activity),
                    index -> {
                        AppConfig.setTextSize(activity, index);
                        listener.onOptionChanged();
                    });
        } else if (SettingsCatalog.CHOICE_LOCK_TIMEOUT.equals(id)) {
            bindSpinner(spinner, R.array.lock_timeout_options,
                    SettingOptions.lockTimeoutIndex(AppConfig.lockTimeout(activity)),
                    index -> {
                        AppConfig.setLockTimeout(activity,
                                SettingOptions.lockTimeoutFor(index));
                        listener.onOptionChanged();
                    });
        }
    }

    private void bindSpinner(Spinner spinner, int arrayRes, int selected,
                             ChoiceHandler handler) {
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                activity, arrayRes, android.R.layout.simple_spinner_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
        int safe = Math.max(0, Math.min(selected, adapter.getCount() - 1));
        spinner.setSelection(safe, false);
        final int[] current = { safe };
        spinner.post(() -> spinner.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {
                    @Override
                    public void onItemSelected(AdapterView<?> parent, View view,
                                               int position, long id) {
                        if (binding || position == current[0]) {
                            return;
                        }
                        current[0] = position;
                        handler.onSelected(position);
                    }

                    @Override
                    public void onNothingSelected(AdapterView<?> parent) {
                    }
                }));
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

}
