package dev.markus.dsh.config;

import dev.markus.dsh.R;

import java.util.ArrayList;
import java.util.List;



/**
 * Descreve a tela Configurar em seções e opções. O backend de módulos
 * continua sendo ModuleId, ModuleRegistry e AppModules.
 */
public final class SettingsCatalog {

    public enum Type {
        MODULE_TOGGLE,
        CHOICE,
        ACTION,
        PERMISSION,
        RESET
    }

    public static final String CARD_APPEARANCE = "appearance";
    public static final String CARD_SIDEBAR = "sidebar";
    public static final String CARD_NOTIFICATIONS = "notifications";
    public static final String CARD_SCREEN_GESTURES = "screenGestures";
    public static final String CARD_SECURITY = "security";
    public static final String CARD_INTEGRATIONS = "integrations";
    public static final String CARD_ACCOUNT = "account";

    public static final String CHOICE_THEME = "theme";
    public static final String CHOICE_ACCENT = "accentColor";
    public static final String CHOICE_BAR_POSITION = "barPosition";
    public static final String CHOICE_BAR_SLOTS = "barSlots";
    public static final String CHOICE_ANIMATION = "animation";
    public static final String CHOICE_TEXT_SIZE = "textSize";
    public static final String CHOICE_LOCK_TIMEOUT = "lockTimeout";

    public static final String ACTION_BATTERY = "battery";
    public static final String ACTION_CREDENTIALS = "credentials";
    public static final String ACTION_ACCESS_PROFILES = "accessProfiles";
    public static final String ACTION_RECOVERY = "recovery";
    public static final String ACTION_CHANGELOG = "changelog";
    public static final String ACTION_UPDATE = "update";
    public static final String ACTION_ADDRESSES = "addresses";
    public static final String ACTION_DIAGNOSTICS = "diagnostics";
    public static final String ACTION_RESET = "reset";
    public static final String ACTION_EXPORT_PROFILES = "exportProfiles";
    public static final String ACTION_IMPORT_PROFILES = "importProfiles";
    static final String PERMISSION = "permission";

    public static final class Row {
        public final Type type;
        public final int titleRes;
        public final int summaryRes;
        public final ModuleId module;
        public final String id;
        public final ModuleId parent;
        public final int groupTitleRes;

        private Row(Type type, int titleRes, int summaryRes,
                    ModuleId module, String id, ModuleId parent, int groupTitleRes) {
            this.type = type;
            this.titleRes = titleRes;
            this.summaryRes = summaryRes;
            this.module = module;
            this.id = id;
            this.parent = parent;
            this.groupTitleRes = groupTitleRes;
        }
    }

    public static final class Card {
        public final String id;
        public final int titleRes;
        public final ModuleId master;
        public final List<Row> rows;

        private Card(String id, int titleRes, ModuleId master, List<Row> rows) {
            this.id = id;
            this.titleRes = titleRes;
            this.master = master;
            this.rows = rows;
        }
    }

    private SettingsCatalog() {
    }

    public static Card cardById(String id) {
        if (id == null) {
            return null;
        }
        for (Card card : cards()) {
            if (id.equals(card.id)) {
                return card;
            }
        }
        return null;
    }

    public static List<Card> cards() {
        List<Card> cards = new ArrayList<>();

        List<Row> appearance = new ArrayList<>();
        appearance.add(grouped(choice(CHOICE_THEME, R.string.menu_theme, null),
                R.string.group_visual));
        appearance.add(grouped(choice(CHOICE_ACCENT, R.string.label_accent_color,
                R.string.summary_accent_color, null), R.string.group_visual));
        appearance.add(grouped(toggle(ModuleId.TOUCH, R.string.label_touch_mode,
                R.string.summary_touch), R.string.group_touch_reading));
        appearance.add(grouped(choice(CHOICE_TEXT_SIZE, R.string.label_text_size,
                ModuleId.TOUCH), R.string.group_touch_reading));
        appearance.add(grouped(toggle(ModuleId.HAPTIC_FEEDBACK,
                R.string.label_haptic_feedback, R.string.summary_haptic_feedback),
                R.string.group_touch_reading));
        appearance.add(grouped(toggle(ModuleId.MOBILE_SHELL,
                R.string.label_mobile_shell, R.string.summary_mobile_shell),
                R.string.group_phone_input));
        appearance.add(grouped(toggle(ModuleId.ENTER_NEWLINE,
                R.string.label_enter_newline, R.string.summary_enter_newline),
                R.string.group_phone_input));
        appearance.add(grouped(toggle(ModuleId.VOICE_INPUT,
                R.string.label_voice_input, R.string.summary_voice_input),
                R.string.group_phone_input));
        cards.add(card(CARD_APPEARANCE, R.string.section_appearance, null, appearance));

        List<Row> sidebar = new ArrayList<>();
        sidebar.add(grouped(choice(CHOICE_BAR_POSITION, R.string.label_bar_position,
                ModuleId.SIDEBAR), R.string.group_sidebar_position));
        sidebar.add(grouped(toggle(ModuleId.SIDEBAR_TOP_LANDSCAPE,
                R.string.label_sidebar_top_landscape,
                R.string.summary_sidebar_top_landscape),
                R.string.group_sidebar_position));
        sidebar.add(grouped(choice(CHOICE_BAR_SLOTS, R.string.label_bar_slots,
                ModuleId.SIDEBAR), R.string.group_sidebar_position));
        sidebar.add(grouped(choice(CHOICE_ANIMATION, R.string.label_animation,
                ModuleId.SIDEBAR), R.string.group_sidebar_position));
        sidebar.add(grouped(toggle(ModuleId.SIDEBAR_SHOW_RELOAD,
                R.string.label_show_reload, 0), R.string.group_sidebar_buttons));
        sidebar.add(grouped(toggle(ModuleId.SIDEBAR_SHOW_MUTE,
                R.string.label_show_mute, 0), R.string.group_sidebar_buttons));
        sidebar.add(grouped(toggle(ModuleId.SIDEBAR_SHOW_FULLSCREEN,
                R.string.label_show_fullscreen, 0), R.string.group_sidebar_buttons));
        sidebar.add(grouped(toggle(ModuleId.SIDEBAR_SHOW_SERVERS,
                R.string.label_show_servers, R.string.summary_show_servers),
                R.string.group_sidebar_buttons));
        sidebar.add(grouped(toggle(ModuleId.SIDEBAR_SHOW_PANELS,
                R.string.label_show_panels, R.string.summary_show_panels),
                R.string.group_sidebar_buttons));
        sidebar.add(grouped(toggle(ModuleId.SIDEBAR_TRANSPARENT_HANDLE,
                R.string.label_transparent_handle, R.string.summary_transparent_handle),
                R.string.group_sidebar_behavior));
        sidebar.add(grouped(toggle(ModuleId.SIDEBAR_BAR_DRAG,
                R.string.label_bar_drag, R.string.summary_bar_drag),
                R.string.group_sidebar_behavior));
        sidebar.add(grouped(toggle(ModuleId.SIDEBAR_FLOATING_MENU,
                R.string.label_floating_bar_menu, R.string.summary_floating_bar_menu),
                R.string.group_sidebar_behavior));
        cards.add(card(CARD_SIDEBAR, R.string.section_sidebar, ModuleId.SIDEBAR, sidebar));

        List<Row> notifications = new ArrayList<>();
        notifications.add(grouped(toggle(ModuleId.NOTIFY_APPROVAL,
                R.string.label_notify_approval, 0), R.string.group_notify_types));
        notifications.add(grouped(toggle(ModuleId.NOTIFY_QUESTION,
                R.string.label_notify_question, 0), R.string.group_notify_types));
        notifications.add(grouped(toggle(ModuleId.NOTIFY_PLAN,
                R.string.label_notify_plan, 0), R.string.group_notify_types));
        notifications.add(grouped(toggle(ModuleId.NOTIFY_TURN,
                R.string.label_notify_turn, 0), R.string.group_notify_types));
        notifications.add(grouped(toggle(ModuleId.NOTIFY_ACTIONS,
                R.string.label_notify_actions, R.string.summary_notify_actions),
                R.string.group_notify_types));
        notifications.add(grouped(toggle(ModuleId.NOTIFY_BACKGROUND,
                R.string.label_notify_background, 0), R.string.group_notify_background));
        notifications.add(grouped(toggle(ModuleId.NOTIFY_BACKGROUND_SMART,
                R.string.label_notify_background_smart,
                R.string.summary_notify_background_smart),
                R.string.group_notify_background));
        notifications.add(grouped(toggle(ModuleId.NOTIFY_SCREEN_OFF,
                R.string.label_notify_screen_off, 0), R.string.group_notify_background));
        notifications.add(grouped(permission(), R.string.group_notify_permission));
        notifications.add(grouped(action(ACTION_BATTERY, R.string.btn_battery_settings),
                R.string.group_notify_permission));
        cards.add(card(CARD_NOTIFICATIONS, R.string.notify_section,
                ModuleId.NOTIFICATIONS, notifications));

        List<Row> gestures = new ArrayList<>();
        gestures.add(grouped(toggle(ModuleId.PULL_REFRESH, R.string.label_pull_refresh,
                R.string.summary_pull), R.string.group_gestures));
        gestures.add(grouped(toggle(ModuleId.PANEL_SWIPE, R.string.label_panel_swipe,
                R.string.summary_panel_swipe), R.string.group_gestures));
        gestures.add(grouped(toggle(ModuleId.PLUGIN_SWIPE, R.string.label_plugin_swipe,
                R.string.summary_plugin_swipe), R.string.group_gestures));
        gestures.add(grouped(toggle(ModuleId.SETTINGS_SWIPE, R.string.label_settings_swipe,
                R.string.summary_settings_swipe), R.string.group_gestures));
        gestures.add(grouped(toggle(ModuleId.BACK_CLOSES_PANELS,
                R.string.label_back_closes_panels,
                R.string.summary_back_closes_panels), R.string.group_gestures));
        gestures.add(grouped(toggle(ModuleId.CONFIRM_EXIT,
                R.string.label_confirm_exit,
                R.string.summary_confirm_exit), R.string.group_gestures));
        gestures.add(grouped(toggle(ModuleId.MUTE_START, R.string.label_muted,
                R.string.summary_mute), R.string.group_gestures));
        gestures.add(grouped(toggle(ModuleId.KEEP_SCREEN, R.string.menu_keep_screen,
                R.string.summary_keep_screen), R.string.group_screen));
        gestures.add(grouped(toggle(ModuleId.FULLSCREEN, R.string.label_fullscreen,
                R.string.summary_fullscreen), R.string.group_screen));
        gestures.add(grouped(toggle(ModuleId.TABLE_FULLSCREEN,
                R.string.label_table_fullscreen, R.string.summary_table_fullscreen),
                R.string.group_screen));
        cards.add(card(CARD_SCREEN_GESTURES, R.string.section_screen_gestures,
                null, gestures));

        List<Row> security = new ArrayList<>();
        security.add(grouped(choice(CHOICE_LOCK_TIMEOUT, R.string.label_lock_timeout,
                ModuleId.APP_LOCK), R.string.group_lock));
        security.add(grouped(toggle(ModuleId.LOCK_CONFIRM_DISABLE,
                R.string.label_confirm_disable,
                R.string.summary_confirm_disable), R.string.group_lock));
        security.add(grouped(toggle(ModuleId.LOCK_HIDE_NOTIFICATION_ACTIONS,
                R.string.label_hide_actions_locked,
                R.string.summary_hide_actions_locked), R.string.group_lock));
        security.add(grouped(toggle(ModuleId.LOCK_SECURE_SCREEN,
                R.string.label_secure_screen, R.string.summary_secure_screen),
                R.string.group_lock));
        security.add(grouped(toggle(ModuleId.NOTIFY_PRIVATE,
                R.string.label_notify_private, 0), R.string.group_security_privacy));
        security.add(grouped(toggle(ModuleId.SECURITY_WARNINGS,
                R.string.label_security_warnings,
                R.string.summary_security_warnings), R.string.group_security_privacy));
        cards.add(card(CARD_SECURITY, R.string.section_security,
                ModuleId.APP_LOCK, security));

        List<Row> integrations = new ArrayList<>();
        integrations.add(grouped(toggle(ModuleId.SHARE_TARGET,
                R.string.label_share_module, R.string.summary_share),
                R.string.group_integrations_share));
        integrations.add(grouped(toggle(ModuleId.SHORTCUT_RELOAD,
                R.string.label_shortcut_reload_module,
                R.string.summary_shortcut_reload), R.string.group_integrations_share));
        integrations.add(grouped(toggle(ModuleId.SHORTCUT_VOICE,
                R.string.label_shortcut_voice_module,
                R.string.summary_shortcut_voice), R.string.group_integrations_share));
        integrations.add(grouped(toggle(ModuleId.SHORTCUT_NEW_CHAT,
                R.string.label_shortcut_new_chat_module,
                R.string.summary_shortcut_new_chat), R.string.group_integrations_share));
        integrations.add(grouped(toggle(ModuleId.NATIVE_DOWNLOAD,
                R.string.label_native_download,
                R.string.summary_native_download), R.string.group_integrations_downloads));
        integrations.add(grouped(toggle(ModuleId.IN_APP_BROWSER,
                R.string.label_in_app_browser_module,
                R.string.summary_in_app_browser), R.string.group_integrations_browser));
        cards.add(card(CARD_INTEGRATIONS, R.string.section_integrations,
                null, integrations));

        List<Row> account = new ArrayList<>();
        account.add(grouped(toggle(ModuleId.AUTO_RECONNECT,
                R.string.label_auto_reconnect, R.string.summary_auto_reconnect),
                R.string.group_account_connection));
        account.add(grouped(toggle(ModuleId.WEBVIEW_RECOVERY,
                R.string.label_webview_recovery, R.string.summary_webview_recovery),
                R.string.group_account_connection));
        account.add(grouped(toggle(ModuleId.SERVER_FAILOVER,
                R.string.label_server_failover, R.string.summary_server_failover),
                R.string.group_account_connection));
        account.add(grouped(action(ACTION_ACCESS_PROFILES, R.string.btn_access_profiles),
                R.string.group_account_connection));
        account.add(grouped(action(ACTION_ADDRESSES, R.string.btn_addresses),
                R.string.group_account_connection));
        account.add(grouped(toggle(ModuleId.WEB_COMPAT,
                R.string.label_web_compat, R.string.summary_web_compat),
                R.string.group_account_connection));
        account.add(grouped(action(ACTION_DIAGNOSTICS, R.string.btn_diagnostics),
                R.string.group_account_connection));
        account.add(grouped(action(ACTION_CREDENTIALS, R.string.btn_credentials),
                R.string.group_account_connection));
        account.add(grouped(action(ACTION_RECOVERY, R.string.btn_recovery),
                R.string.group_account_connection));
        account.add(grouped(toggle(ModuleId.EXPORT_PROFILE_PASSWORDS,
                R.string.label_export_profile_passwords,
                R.string.summary_export_profile_passwords), R.string.group_account_profiles));
        account.add(grouped(action(ACTION_EXPORT_PROFILES,
                R.string.btn_export_profiles), R.string.group_account_profiles));
        account.add(grouped(action(ACTION_IMPORT_PROFILES,
                R.string.btn_import_profiles), R.string.group_account_profiles));
        account.add(grouped(toggle(ModuleId.UPDATE_NOTIFY,
                R.string.label_update_notify, R.string.summary_update_notify),
                R.string.group_account_updates));
        account.add(grouped(toggle(ModuleId.UPDATE_BANNER,
                R.string.label_update_banner, R.string.summary_update_banner),
                R.string.group_account_updates));
        account.add(grouped(toggle(ModuleId.UPDATE_NOTIFY_ANDROID,
                R.string.label_update_notify_android,
                R.string.summary_update_notify_android), R.string.group_account_updates));
        cards.add(card(CARD_ACCOUNT, R.string.section_account, null, account));

        return cards;
    }

    private static Card card(String id, int titleRes, ModuleId master, List<Row> rows) {
        return new Card(id, titleRes, master, rows);
    }

    private static Row grouped(Row row, int groupTitleRes) {
        return new Row(row.type, row.titleRes, row.summaryRes,
                row.module, row.id, row.parent, groupTitleRes);
    }

    private static Row toggle(ModuleId module, int titleRes, int summaryRes) {
        return new Row(Type.MODULE_TOGGLE, titleRes, summaryRes,
                module, module.key(), module.parent(), 0);
    }

    private static Row choice(String id, int titleRes, ModuleId parent) {
        return choice(id, titleRes, 0, parent);
    }

    private static Row choice(String id, int titleRes, int summaryRes, ModuleId parent) {
        return new Row(Type.CHOICE, titleRes, summaryRes, null, id, parent, 0);
    }

    private static Row action(String id, int titleRes) {
        return new Row(Type.ACTION, titleRes, 0, null, id, null, 0);
    }

    private static Row permission() {
        return new Row(Type.PERMISSION, 0, 0, null, PERMISSION, null, 0);
    }
}
