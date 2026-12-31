package dev.markus.dsh.config;



/**
 * Identidade, chave de preferência e dependência de cada módulo do app.
 * Classe pura para permitir testes na JVM.
 */
public enum ModuleId {
    SIDEBAR("moduleSidebar", true, null),
    SIDEBAR_SHOW_RELOAD("showReload", true, SIDEBAR),
    SIDEBAR_SHOW_MUTE("showMute", true, SIDEBAR),
    SIDEBAR_SHOW_FULLSCREEN("showFullscreen", false, SIDEBAR),
    SIDEBAR_SHOW_SERVERS("showServers", true, SIDEBAR),
    SIDEBAR_TRANSPARENT_HANDLE("transparentHandle", true, SIDEBAR),
    SIDEBAR_BAR_DRAG("sidebarBarDrag", false, SIDEBAR),
    SIDEBAR_TOP_LANDSCAPE("sidebarTopLandscape", true, SIDEBAR),
    SIDEBAR_FLOATING_MENU("sidebarFloatingMenu", false, SIDEBAR),
    SIDEBAR_SHOW_PANELS("showPanels", false, SIDEBAR),
    TOUCH("touchMode", true, null),
    PULL_REFRESH("pullRefresh", true, null),
    PANEL_SWIPE("panelSwipe", true, null),
    PLUGIN_SWIPE("pluginSwipe", true, null),
    SETTINGS_SWIPE("settingsSwipe", true, null),
    MUTE_START("muted", true, null),
    KEEP_SCREEN("keepScreen", false, null),
    HAPTIC_FEEDBACK("hapticFeedback", true, null),
    FULLSCREEN("fullscreen", false, null),
    TABLE_FULLSCREEN("tableFullscreen", true, null),
    NOTIFICATIONS("moduleNotifications", true, null),
    NOTIFY_APPROVAL("notifyApproval", true, NOTIFICATIONS),
    NOTIFY_QUESTION("notifyQuestion", true, NOTIFICATIONS),
    NOTIFY_PLAN("notifyPlan", true, NOTIFICATIONS),
    NOTIFY_TURN("notifyTurn", true, NOTIFICATIONS),
    NOTIFY_ACTIONS("notifyActions", true, NOTIFICATIONS),
    NOTIFY_PRIVATE("notifyPrivate", false, NOTIFICATIONS),
    NOTIFY_BACKGROUND("notifyBackground", true, NOTIFICATIONS),
    NOTIFY_BACKGROUND_SMART("notifyBackgroundSmart", false, NOTIFY_BACKGROUND),
    NOTIFY_SCREEN_OFF("notifyScreenOff", false, NOTIFY_BACKGROUND),
    APP_LOCK("appLock", false, null),
    LOCK_CONFIRM_DISABLE("confirmDisableLock", false, APP_LOCK),
    LOCK_HIDE_NOTIFICATION_ACTIONS("hideActionsWhenLocked", false, APP_LOCK),
    LOCK_SECURE_SCREEN("secureScreen", false, APP_LOCK),
    SECURITY_WARNINGS("securityWarnings", false, null),
    SHARE_TARGET("moduleShare", true, null),
    SHORTCUT_RELOAD("moduleShortcutReload", true, null),
    SHORTCUT_VOICE("moduleShortcutVoice", false, null),
    SHORTCUT_NEW_CHAT("moduleShortcutNewChat", false, null),
    BACK_CLOSES_PANELS("backClosesPanels", false, null),
    CONFIRM_EXIT("confirmExit", true, null),
    AUTO_RECONNECT("autoReconnect", false, null),
    WEBVIEW_RECOVERY("webViewRecovery", false, null),
    MOBILE_SHELL("mobileShell", false, null),
    ENTER_NEWLINE("enterNewline", true, null),
    VOICE_INPUT("voiceInput", false, null),
    WEB_COMPAT("webCompat", true, null),
    NATIVE_DOWNLOAD("nativeDownload", true, null),
    IN_APP_BROWSER("inAppBrowser", true, null),
    SERVER_FAILOVER("serverFailover", false, null),
    UPDATE_NOTIFY("updateNotify", true, null),
    UPDATE_BANNER("updateBanner", true, UPDATE_NOTIFY),
    UPDATE_NOTIFY_ANDROID("updateNotifyAndroid", true, UPDATE_NOTIFY),
    EXPORT_PROFILE_PASSWORDS("exportProfilePasswords", false, null);

    private final String key;
    private final boolean defaultEnabled;
    private final ModuleId parent;

    ModuleId(String key, boolean defaultEnabled, ModuleId parent) {
        this.key = key;
        this.defaultEnabled = defaultEnabled;
        this.parent = parent;
    }

    String key() {
        return key;
    }

    boolean defaultEnabled() {
        return defaultEnabled;
    }

    ModuleId parent() {
        return parent;
    }
}
