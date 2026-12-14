package dev.markus.dsh;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;

/**
 * Guarda e valida a configuração do app.
 *
 * As preferências ficam no armazenamento privado do aplicativo (sandbox do
 * Android). O backup do app está desligado no manifesto para que a senha não
 * saia do aparelho em rotinas de backup.
 */
final class AppConfig {

    private static final String FILE = "dsh";
    private static final String KEY_URL = "url";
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

    static final int THEME_SYSTEM = 0;
    static final int THEME_LIGHT = 1;
    static final int THEME_DARK = 2;
    static final int ANIMATION_DEFAULT = 200;
    static final int POSITION_TOP = 0;
    static final int POSITION_LEFT = 1;
    static final int POSITION_RIGHT = 2;

    private AppConfig() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    static String url(Context context) {
        return prefs(context).getString(KEY_URL, "");
    }

    static String user(Context context) {
        return prefs(context).getString(KEY_USER, "");
    }

    static String pass(Context context) {
        return prefs(context).getString(KEY_PASS, "");
    }

    static boolean isConfigured(Context context) {
        return !url(context).isEmpty();
    }

    static int themeMode(Context context) {
        return prefs(context).getInt(KEY_THEME, THEME_SYSTEM);
    }

    static void setThemeMode(Context context, int mode) {
        prefs(context).edit().putInt(KEY_THEME, mode).apply();
    }

    static boolean isBarHidden(Context context) {
        return prefs(context).getBoolean(KEY_BAR_HIDDEN, false);
    }

    static void setBarHidden(Context context, boolean hidden) {
        prefs(context).edit().putBoolean(KEY_BAR_HIDDEN, hidden).apply();
    }

    static int animationDuration(Context context) {
        return prefs(context).getInt(KEY_ANIMATION, ANIMATION_DEFAULT);
    }

    static void setAnimationDuration(Context context, int durationMs) {
        prefs(context).edit().putInt(KEY_ANIMATION, durationMs).apply();
    }

    static int barPosition(Context context) {
        int saved = prefs(context).getInt(KEY_BAR_POSITION, POSITION_RIGHT);
        // A barra no topo foi removida; valores antigos caem na direita.
        return saved == POSITION_LEFT ? POSITION_LEFT : POSITION_RIGHT;
    }

    static void setBarPosition(Context context, int position) {
        prefs(context).edit().putInt(KEY_BAR_POSITION, position).apply();
    }

    static boolean isMuted(Context context) {
        return prefs(context).getBoolean(KEY_MUTED, true);
    }

    static void setMuted(Context context, boolean muted) {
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

    static void save(Context context, String url, String user, String pass) {
        prefs(context).edit()
                .putString(KEY_URL, normalize(url))
                .putString(KEY_USER, user)
                .putString(KEY_PASS, pass)
                .apply();
    }

    static String normalize(String raw) {
        String url = raw == null ? "" : raw.trim();
        if (!url.isEmpty() && !url.contains("://")) {
            // Aceita "100.x.y.z:3080" e também "meu-host" sem esquema.
            url = "http://" + url;
        }
        while (url.endsWith("/")) {
            url = url.substring(0, url.length() - 1);
        }
        return url;
    }

    /**
     * Devolve a mensagem de erro, ou null quando o endereço serve.
     */
    static String validate(String raw) {
        String url = normalize(raw);
        if (url.isEmpty()) {
            return "Informe o endereço do DSH.";
        }
        Uri uri = Uri.parse(url);
        String scheme = uri.getScheme();
        if (scheme == null || (!"http".equals(scheme) && !"https".equals(scheme))) {
            return "O endereço precisa começar com http:// ou https://.";
        }
        if (uri.getHost() == null || uri.getHost().isEmpty()) {
            return "Endereço sem host válido.";
        }
        return null;
    }
}
