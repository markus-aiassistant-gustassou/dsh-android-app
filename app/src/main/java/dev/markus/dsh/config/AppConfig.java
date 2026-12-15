package dev.markus.dsh.config;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.List;
import dev.markus.dsh.connection.ServerAddresses;
import dev.markus.dsh.connection.UrlRules;
import dev.markus.dsh.lock.LockRules;
import dev.markus.dsh.sidebar.SideBarOrder;
import dev.markus.dsh.web.TouchStyle;




/**
 * Guarda e valida a configuração do app.
 *
 * As preferências ficam no armazenamento privado do aplicativo (sandbox do
 * Android). O backup do app está desligado no manifesto para que a senha não
 * saia do aparelho em rotinas de backup.
 */
public final class AppConfig {

    private static final String FILE = "dsh";
    private static final String KEY_URL = "url";
    private static final String KEY_ALT_URLS = "altUrls";
    private static final String KEY_USER = "user";
    private static final String KEY_PASS = "pass";
    private static final String KEY_THEME = "theme";
    private static final String KEY_BAR_HIDDEN = "barHidden";
    private static final String KEY_ANIMATION = "animDuration";
    private static final String KEY_BAR_POSITION = "barPosition";
    private static final String KEY_MUTED = "muted";
    private static final String KEY_SHOW_MUTE = "showMute";
    private static final String KEY_KEEP_SCREEN = "keepScreen";
    private static final String KEY_SHOW_RELOAD = "showReload";
    private static final String KEY_PULL_REFRESH = "pullRefresh";
    private static final String KEY_BAR_SLOTS = "barSlots";
    private static final String KEY_SIDE_ORDER = "sideOrder";
    private static final String KEY_NOTIFY_ATTENTION = "notifyAttention";
    private static final String KEY_NOTIFY_TURN = "notifyTurn";
    private static final String KEY_NOTIFY_BACKGROUND = "notifyBackground";
    private static final String KEY_NOTIFY_SCREEN_OFF = "notifyScreenOff";
    private static final String KEY_NOTIFY_ASKED = "notifyAsked";
    private static final String KEY_NOTIFY_PRIVATE = "notifyPrivate";
    private static final String KEY_APP_LOCK = "appLock";
    private static final String KEY_LOCK_TIMEOUT = "lockTimeout";
    private static final String KEY_TOUCH_MODE = "touchMode";
    private static final String KEY_TEXT_SIZE = "textSize";

    public static final int THEME_SYSTEM = 0;
    static final int THEME_LIGHT = 1;
    public static final int THEME_DARK = 2;
    static final int ANIMATION_DEFAULT = 200;
    public static final int POSITION_LEFT = 1;
    public static final int POSITION_RIGHT = 2;
    static final int DEFAULT_THEME = THEME_SYSTEM;
    static final int DEFAULT_BAR_POSITION = POSITION_RIGHT;
    static final int DEFAULT_BAR_SLOTS = 6;

    private AppConfig() {
    }

    static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    public static String url(Context context) {
        return prefs(context).getString(KEY_URL, "");
    }

    public static String user(Context context) {
        return prefs(context).getString(KEY_USER, "");
    }

    public static String pass(Context context) {
        return prefs(context).getString(KEY_PASS, "");
    }

    public static boolean isConfigured(Context context) {
        return !url(context).isEmpty();
    }

    public static int themeMode(Context context) {
        return prefs(context).getInt(KEY_THEME, DEFAULT_THEME);
    }

    public static void setThemeMode(Context context, int mode) {
        prefs(context).edit().putInt(KEY_THEME, mode).apply();
    }

    public static boolean isBarHidden(Context context) {
        return prefs(context).getBoolean(KEY_BAR_HIDDEN, false);
    }

    public static void setBarHidden(Context context, boolean hidden) {
        prefs(context).edit().putBoolean(KEY_BAR_HIDDEN, hidden).apply();
    }

    public static int animationDuration(Context context) {
        return prefs(context).getInt(KEY_ANIMATION, ANIMATION_DEFAULT);
    }

    public static void setAnimationDuration(Context context, int durationMs) {
        prefs(context).edit().putInt(KEY_ANIMATION, durationMs).apply();
    }

    public static int barPosition(Context context) {
        int saved = prefs(context).getInt(KEY_BAR_POSITION, DEFAULT_BAR_POSITION);
        // A barra no topo foi removida; valores antigos caem na direita.
        return saved == POSITION_LEFT ? POSITION_LEFT : POSITION_RIGHT;
    }

    public static void setBarPosition(Context context, int position) {
        int safe = position == POSITION_LEFT ? POSITION_LEFT : POSITION_RIGHT;
        prefs(context).edit().putInt(KEY_BAR_POSITION, safe).apply();
    }

    static boolean isMuted(Context context) {
        return prefs(context).getBoolean(KEY_MUTED, true);
    }

    public static void setMuted(Context context, boolean muted) {
        prefs(context).edit().putBoolean(KEY_MUTED, muted).apply();
    }

    static boolean isShowMute(Context context) {
        return prefs(context).getBoolean(KEY_SHOW_MUTE, true);
    }

    static void setShowMute(Context context, boolean show) {
        prefs(context).edit().putBoolean(KEY_SHOW_MUTE, show).apply();
    }

    static boolean isKeepScreenOn(Context context) {
        return prefs(context).getBoolean(KEY_KEEP_SCREEN, false);
    }

    static void setKeepScreenOn(Context context, boolean on) {
        prefs(context).edit().putBoolean(KEY_KEEP_SCREEN, on).apply();
    }

    static boolean isShowReload(Context context) {
        return prefs(context).getBoolean(KEY_SHOW_RELOAD, true);
    }

    static void setShowReload(Context context, boolean show) {
        prefs(context).edit().putBoolean(KEY_SHOW_RELOAD, show).apply();
    }

    static boolean isPullRefresh(Context context) {
        return prefs(context).getBoolean(KEY_PULL_REFRESH, true);
    }

    static void setPullRefresh(Context context, boolean on) {
        prefs(context).edit().putBoolean(KEY_PULL_REFRESH, on).apply();
    }

    public static int barSlots(Context context) {
        int slots = prefs(context).getInt(KEY_BAR_SLOTS, DEFAULT_BAR_SLOTS);
        return slots == 2 || slots == 4 || slots == 6 || slots == 8
                ? slots : DEFAULT_BAR_SLOTS;
    }

    public static void setBarSlots(Context context, int slots) {
        int safe = slots == 2 || slots == 4 || slots == 6 || slots == 8
                ? slots : DEFAULT_BAR_SLOTS;
        prefs(context).edit().putInt(KEY_BAR_SLOTS, safe).apply();
    }

    public static String sideOrder(Context context) {
        return prefs(context).getString(KEY_SIDE_ORDER, SideBarOrder.DEFAULT_ORDER);
    }

    public static void setSideOrder(Context context, String order) {
        prefs(context).edit().putString(KEY_SIDE_ORDER, order).apply();
    }

    static boolean isNotifyAttention(Context context) {
        return prefs(context).getBoolean(KEY_NOTIFY_ATTENTION, true);
    }

    static void setNotifyAttention(Context context, boolean on) {
        prefs(context).edit().putBoolean(KEY_NOTIFY_ATTENTION, on).apply();
    }

    static boolean isNotifyTurn(Context context) {
        return prefs(context).getBoolean(KEY_NOTIFY_TURN, true);
    }

    static void setNotifyTurn(Context context, boolean on) {
        prefs(context).edit().putBoolean(KEY_NOTIFY_TURN, on).apply();
    }

    static boolean isNotifyBackground(Context context) {
        return prefs(context).getBoolean(KEY_NOTIFY_BACKGROUND, true);
    }

    static void setNotifyBackground(Context context, boolean on) {
        prefs(context).edit().putBoolean(KEY_NOTIFY_BACKGROUND, on).apply();
    }

    static boolean isNotifyScreenOff(Context context) {
        return prefs(context).getBoolean(KEY_NOTIFY_SCREEN_OFF, false);
    }

    static void setNotifyScreenOff(Context context, boolean on) {
        prefs(context).edit().putBoolean(KEY_NOTIFY_SCREEN_OFF, on).apply();
    }

    public static boolean isNotifyAsked(Context context) {
        return prefs(context).getBoolean(KEY_NOTIFY_ASKED, false);
    }

    public static void setNotifyAsked(Context context, boolean asked) {
        prefs(context).edit().putBoolean(KEY_NOTIFY_ASKED, asked).apply();
    }

    static boolean isNotifyPrivate(Context context) {
        return prefs(context).getBoolean(KEY_NOTIFY_PRIVATE, false);
    }

    static void setNotifyPrivate(Context context, boolean on) {
        prefs(context).edit().putBoolean(KEY_NOTIFY_PRIVATE, on).apply();
    }

    static boolean isAppLock(Context context) {
        return prefs(context).getBoolean(KEY_APP_LOCK, false);
    }

    static void setAppLock(Context context, boolean on) {
        prefs(context).edit().putBoolean(KEY_APP_LOCK, on).apply();
    }

    public static int lockTimeout(Context context) {
        return LockRules.normalizeTimeout(
                prefs(context).getInt(KEY_LOCK_TIMEOUT, LockRules.LOCK_ONE_MINUTE));
    }

    public static void setLockTimeout(Context context, int timeoutMs) {
        prefs(context).edit()
                .putInt(KEY_LOCK_TIMEOUT, LockRules.normalizeTimeout(timeoutMs))
                .apply();
    }

    static boolean isTouchMode(Context context) {
        return prefs(context).getBoolean(KEY_TOUCH_MODE, true);
    }

    static void setTouchMode(Context context, boolean on) {
        prefs(context).edit().putBoolean(KEY_TOUCH_MODE, on).apply();
    }

    public static int textSize(Context context) {
        return TouchStyle.clampTextSize(prefs(context).getInt(KEY_TEXT_SIZE, TouchStyle.TEXT_NORMAL));
    }

    public static void setTextSize(Context context, int mode) {
        prefs(context).edit().putInt(KEY_TEXT_SIZE, TouchStyle.clampTextSize(mode)).apply();
    }

    public static List<String> alternativeUrls(Context context) {
        return ServerAddresses.parseStored(prefs(context).getString(KEY_ALT_URLS, ""));
    }

    public static void setAlternativeUrls(Context context, List<String> urls) {
        prefs(context).edit()
                .putString(KEY_ALT_URLS, ServerAddresses.join(urls))
                .apply();
    }

    public static void save(Context context, String url, String user, String pass) {
        prefs(context).edit()
                .putString(KEY_URL, normalize(url))
                .putString(KEY_USER, user)
                .putString(KEY_PASS, pass)
                .apply();
    }

    /**
     * Restaura os padrões sem tocar nas credenciais nem na sessão do DSH.
     */
    public static void resetDefaults(Context context) {
        SharedPreferences prefs = prefs(context);
        String url = prefs.getString(KEY_URL, "");
        String alternativeUrls = prefs.getString(KEY_ALT_URLS, "");
        String user = prefs.getString(KEY_USER, "");
        String pass = prefs.getString(KEY_PASS, "");
        boolean asked = prefs.getBoolean(KEY_NOTIFY_ASKED, false);
        prefs.edit()
                .clear()
                .putString(KEY_URL, url)
                .putString(KEY_ALT_URLS, alternativeUrls)
                .putString(KEY_USER, user)
                .putString(KEY_PASS, pass)
                .putBoolean(KEY_NOTIFY_ASKED, asked)
                .apply();
    }

    public static String normalize(String raw) {
        return UrlRules.normalize(raw);
    }

    /**
     * Devolve a mensagem de erro, ou null quando o endereço serve.
     */
    public static String validate(String raw) {
        return UrlRules.validate(raw);
    }
}
