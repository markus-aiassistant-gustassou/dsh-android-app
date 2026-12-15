package dev.markus.dsh;

import java.util.ArrayList;
import java.util.List;

/**
 * Descreve a tela Configurar. A ordem e os agrupamentos ficam aqui; o
 * SetupActivity apenas infla as linhas e liga os controles.
 */
final class SettingsCatalog {

    enum Type {
        SECTION,
        MODULE_TOGGLE,
        CHOICE,
        ACTION,
        PERMISSION,
        RESET
    }

    static final String CHOICE_THEME = "theme";
    static final String CHOICE_BAR_POSITION = "barPosition";
    static final String CHOICE_BAR_SLOTS = "barSlots";
    static final String CHOICE_ANIMATION = "animation";
    static final String CHOICE_TEXT_SIZE = "textSize";
    static final String CHOICE_LOCK_TIMEOUT = "lockTimeout";

    static final String ACTION_BATTERY = "battery";
    static final String ACTION_CREDENTIALS = "credentials";
    static final String ACTION_RECOVERY = "recovery";
    static final String ACTION_CHANGELOG = "changelog";

    static final class Row {
        final Type type;
        final int titleRes;
        final int summaryRes;
        final ModuleId module;
        final String id;
        final ModuleId parent;

        private Row(Type type, int titleRes, int summaryRes,
                    ModuleId module, String id, ModuleId parent) {
            this.type = type;
            this.titleRes = titleRes;
            this.summaryRes = summaryRes;
            this.module = module;
            this.id = id;
            this.parent = parent;
        }
    }

    private SettingsCatalog() {
    }

    static List<Row> rows() {
        List<Row> rows = new ArrayList<>();
        rows.add(section(R.string.section_appearance));
        rows.add(choice(CHOICE_THEME, R.string.menu_theme, null));

        rows.add(section(R.string.section_sidebar));
        rows.add(toggle(ModuleId.SIDEBAR, R.string.label_sidebar_module,
                R.string.summary_sidebar));
        rows.add(choice(CHOICE_BAR_POSITION, R.string.label_bar_position, ModuleId.SIDEBAR));
        rows.add(choice(CHOICE_BAR_SLOTS, R.string.label_bar_slots, ModuleId.SIDEBAR));
        rows.add(choice(CHOICE_ANIMATION, R.string.label_animation, ModuleId.SIDEBAR));
        rows.add(toggle(ModuleId.SIDEBAR_SHOW_RELOAD, R.string.label_show_reload, 0));
        rows.add(toggle(ModuleId.SIDEBAR_SHOW_MUTE, R.string.label_show_mute, 0));

        rows.add(section(R.string.touch_section));
        rows.add(toggle(ModuleId.TOUCH, R.string.label_touch_mode,
                R.string.summary_touch));
        rows.add(choice(CHOICE_TEXT_SIZE, R.string.label_text_size, ModuleId.TOUCH));

        rows.add(section(R.string.section_screen_gestures));
        rows.add(toggle(ModuleId.PULL_REFRESH, R.string.label_pull_refresh,
                R.string.summary_pull));
        rows.add(toggle(ModuleId.MUTE_START, R.string.label_muted,
                R.string.summary_mute));
        rows.add(toggle(ModuleId.KEEP_SCREEN, R.string.menu_keep_screen,
                R.string.summary_keep_screen));

        rows.add(section(R.string.notify_section));
        rows.add(toggle(ModuleId.NOTIFICATIONS, R.string.label_notifications_module,
                R.string.summary_notifications));
        rows.add(toggle(ModuleId.NOTIFY_APPROVAL, R.string.label_notify_approval, 0));
        rows.add(toggle(ModuleId.NOTIFY_QUESTION, R.string.label_notify_question, 0));
        rows.add(toggle(ModuleId.NOTIFY_PLAN, R.string.label_notify_plan, 0));
        rows.add(toggle(ModuleId.NOTIFY_TURN, R.string.label_notify_turn, 0));
        rows.add(toggle(ModuleId.NOTIFY_ACTIONS, R.string.label_notify_actions, 0));
        rows.add(toggle(ModuleId.NOTIFY_PRIVATE, R.string.label_notify_private, 0));
        rows.add(toggle(ModuleId.NOTIFY_BACKGROUND, R.string.label_notify_background, 0));
        rows.add(toggle(ModuleId.NOTIFY_SCREEN_OFF, R.string.label_notify_screen_off, 0));
        rows.add(permission());
        rows.add(action(ACTION_BATTERY, R.string.btn_battery_settings));

        rows.add(section(R.string.section_security));
        rows.add(toggle(ModuleId.APP_LOCK, R.string.label_app_lock,
                R.string.summary_app_lock));
        rows.add(choice(CHOICE_LOCK_TIMEOUT, R.string.label_lock_timeout, ModuleId.APP_LOCK));

        rows.add(section(R.string.section_integrations));
        rows.add(toggle(ModuleId.SHARE_TARGET, R.string.label_share_module,
                R.string.summary_share));
        rows.add(toggle(ModuleId.SHORTCUT_RELOAD, R.string.label_shortcut_reload_module,
                R.string.summary_shortcut_reload));

        rows.add(section(R.string.section_account));
        rows.add(action(ACTION_CREDENTIALS, R.string.btn_credentials));
        rows.add(action(ACTION_RECOVERY, R.string.btn_recovery));
        rows.add(action(ACTION_CHANGELOG, R.string.btn_changelog));

        rows.add(reset());
        return rows;
    }

    private static Row section(int titleRes) {
        return new Row(Type.SECTION, titleRes, 0, null, null, null);
    }

    private static Row toggle(ModuleId module, int titleRes, int summaryRes) {
        return new Row(Type.MODULE_TOGGLE, titleRes, summaryRes,
                module, module.key(), module.parent());
    }

    private static Row choice(String id, int titleRes, ModuleId parent) {
        return new Row(Type.CHOICE, titleRes, 0, null, id, parent);
    }

    private static Row action(String id, int titleRes) {
        return new Row(Type.ACTION, titleRes, 0, null, id, null);
    }

    private static Row permission() {
        return new Row(Type.PERMISSION, 0, 0, null, "permission", null);
    }

    private static Row reset() {
        return new Row(Type.RESET, R.string.btn_reset_defaults, 0, null, "reset", null);
    }
}
