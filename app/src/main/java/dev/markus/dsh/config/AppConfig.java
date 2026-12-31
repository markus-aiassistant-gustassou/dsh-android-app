package dev.markus.dsh.config;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.List;
import dev.markus.dsh.R;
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
    private static final String CREDENTIALS_FILE = "dsh_credentials";
    private static final String KEY_URL = "url";
    private static final String KEY_ALT_URLS = "altUrls";
    private static final String KEY_USER = "user";
    private static final String KEY_PASS = "pass";
    private static final String KEY_PASS_UNREADABLE = "passUnreadable";
    private static final String KEY_THEME = "theme";
    private static final String KEY_ACCENT = "accentColor";
    private static final String KEY_BAR_HIDDEN = "barHidden";
    private static final String KEY_ANIMATION = "animDuration";
    private static final String KEY_BAR_POSITION = "barPosition";
    private static final String KEY_BAR_SLOTS = "barSlots";
    private static final String KEY_SIDE_ORDER = "sideOrder";
    private static final String KEY_FLOATING_BAR_X = "floatingBarXRatio";
    private static final String KEY_FLOATING_BAR_Y = "floatingBarYRatio";
    private static final String KEY_NOTIFY_ASKED = "notifyAsked";
    private static final String KEY_LOCK_TIMEOUT = "lockTimeout";
    private static final String KEY_TEXT_SIZE = "textSize";

    public static final int THEME_SYSTEM = 0;
    static final int THEME_LIGHT = 1;
    public static final int THEME_DARK = 2;
    public static final int DEFAULT_ACCENT = 0;
    static final int ANIMATION_DEFAULT = 200;
    public static final int POSITION_LEFT = 1;
    public static final int POSITION_RIGHT = 2;
    static final int DEFAULT_THEME = THEME_SYSTEM;
    static final int DEFAULT_BAR_POSITION = POSITION_RIGHT;
    static final int DEFAULT_BAR_SLOTS = 6;

    public enum PasswordStorage {
        EMPTY,
        ENCRYPTED,
        PLAINTEXT,
        UNREADABLE
    }

    private static volatile String cachedPass;
    private static volatile boolean credentialsMigrated;

    private AppConfig() {
    }

    static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    static SharedPreferences credentialPrefs(Context context) {
        return context.getSharedPreferences(CREDENTIALS_FILE, Context.MODE_PRIVATE);
    }

    private static void ensureCredentialsMigrated(Context context) {
        if (credentialsMigrated) {
            return;
        }
        synchronized (AppConfig.class) {
            if (credentialsMigrated) {
                return;
            }
            SharedPreferences legacy = prefs(context);
            SharedPreferences current = credentialPrefs(context);
            boolean currentEmpty = !current.contains(KEY_URL)
                    && !current.contains(KEY_ALT_URLS)
                    && !current.contains(KEY_USER)
                    && !current.contains(KEY_PASS);
            boolean legacyHas = legacy.contains(KEY_URL)
                    || legacy.contains(KEY_ALT_URLS)
                    || legacy.contains(KEY_USER)
                    || legacy.contains(KEY_PASS);
            if (currentEmpty && legacyHas) {
                SharedPreferences.Editor copy = current.edit();
                SharedPreferences.Editor remove = legacy.edit();
                String[] stringKeys = {KEY_URL, KEY_ALT_URLS, KEY_USER, KEY_PASS};
                for (String key : stringKeys) {
                    if (legacy.contains(key)) {
                        copy.putString(key, legacy.getString(key, ""));
                        remove.remove(key);
                    }
                }
                if (legacy.contains(KEY_PASS_UNREADABLE)) {
                    copy.putBoolean(KEY_PASS_UNREADABLE,
                            legacy.getBoolean(KEY_PASS_UNREADABLE, false));
                    remove.remove(KEY_PASS_UNREADABLE);
                }
                credentialsMigrated = copy.commit() && remove.commit();
            } else {
                // Sem migração pendente: marca já para as próximas leituras
                // não repetirem a varredura das preferências.
                credentialsMigrated = true;
            }
        }
    }

    private static String credString(Context context, String key) {
        AccessProfileStore.ensureMigrated(context);
        return readMirrorString(context, key);
    }

    private static boolean credBool(Context context, String key, boolean def) {
        AccessProfileStore.ensureMigrated(context);
        return readMirrorBoolean(context, key, def);
    }

    static void ensureCredentialsMigratedForStore(Context context) {
        ensureCredentialsMigrated(context);
    }

    private static String readMirrorString(Context context, String key) {
        ensureCredentialsMigrated(context);
        SharedPreferences current = credentialPrefs(context);
        if (current.contains(key)) {
            return current.getString(key, "");
        }
        return prefs(context).getString(key, "");
    }

    private static boolean readMirrorBoolean(Context context, String key, boolean def) {
        ensureCredentialsMigrated(context);
        SharedPreferences current = credentialPrefs(context);
        if (current.contains(key)) {
            return current.getBoolean(key, def);
        }
        return prefs(context).getBoolean(key, def);
    }

    static String rawStoredUrl(Context context) {
        return readMirrorString(context, KEY_URL);
    }

    static String rawStoredAlternativeUrls(Context context) {
        return readMirrorString(context, KEY_ALT_URLS);
    }

    static String rawStoredUser(Context context) {
        return readMirrorString(context, KEY_USER);
    }

    static String rawStoredPassword(Context context) {
        return readMirrorString(context, KEY_PASS);
    }

    static boolean rawStoredPasswordUnreadable(Context context) {
        return readMirrorBoolean(context, KEY_PASS_UNREADABLE, false);
    }

    static void writeMirrorCredentials(Context context, String url, String alternativeUrls,
                                       String user, String storedPassword,
                                       boolean passUnreadable) {
        ensureCredentialsMigrated(context);
        credentialPrefs(context).edit()
                .putString(KEY_URL, url == null ? "" : url)
                .putString(KEY_ALT_URLS, alternativeUrls == null ? "" : alternativeUrls)
                .putString(KEY_USER, user == null ? "" : user)
                .putString(KEY_PASS, storedPassword == null ? "" : storedPassword)
                .putBoolean(KEY_PASS_UNREADABLE, passUnreadable)
                .apply();
        prefs(context).edit()
                .remove(KEY_URL)
                .remove(KEY_ALT_URLS)
                .remove(KEY_USER)
                .remove(KEY_PASS)
                .remove(KEY_PASS_UNREADABLE)
                .apply();
        clearPassCache();
    }

    public static String url(Context context) {
        return credString(context, KEY_URL);
    }

    public static String user(Context context) {
        return credString(context, KEY_USER);
    }

    public static String pass(Context context) {
        String cached = cachedPass;
        if (cached != null) {
            return cached;
        }
        String plain = passUncached(context);
        if (!hasPasswordError(context)) {
            cachedPass = plain;
        }
        return plain;
    }

    public static void clearPassCache() {
        cachedPass = null;
    }

    /** Leitura direta, sem cache de sessão, para fluxos em segundo plano. */
    public static String passUncached(Context context) {
        String stored = credString(context, KEY_PASS);
        if (stored == null || stored.isEmpty()) {
            return "";
        }
        SharedPreferences credentials = credentialPrefs(context);
        if (CredentialFormat.decode(stored) != null) {
            String plain = CredentialCipher.decrypt(context, stored);
            if (plain != null) {
                if (credBool(context, KEY_PASS_UNREADABLE, false)) {
                    credentials.edit().putBoolean(KEY_PASS_UNREADABLE, false).apply();
                    AccessProfileStore.onActiveMirrorChanged(context);
                }
                return plain;
            }
            // Envelope válido sem chave/referência para decifrar: não devolve
            // vazio como se fosse uma senha legítima; sinaliza para reconfigurar.
            // A marca só é regravada na transição: com ela já ligada, cada
            // pedido de autenticação repetiria duas escritas sem mudar nada.
            if (!credBool(context, KEY_PASS_UNREADABLE, false)) {
                credentials.edit().putBoolean(KEY_PASS_UNREADABLE, true).apply();
                AccessProfileStore.onActiveMirrorChanged(context);
            }
            return "";
        }
        // Senha legada sem envelope válido (inclusive um texto que só começa
        // com "v1:"): continua valendo e é migrada na primeira leitura.
        String encrypted = CredentialCipher.encrypt(context, stored);
        if (CredentialFormat.decode(encrypted) != null && !encrypted.equals(stored)) {
            credentials.edit()
                    .putString(KEY_PASS, encrypted)
                    .putBoolean(KEY_PASS_UNREADABLE, false)
                    .apply();
            AccessProfileStore.onActiveMirrorChanged(context);
        } else if (credBool(context, KEY_PASS_UNREADABLE, false)) {
            credentials.edit().putBoolean(KEY_PASS_UNREADABLE, false).apply();
            AccessProfileStore.onActiveMirrorChanged(context);
        }
        return stored;
    }

    public static boolean hasPasswordError(Context context) {
        return credBool(context, KEY_PASS_UNREADABLE, false);
    }

    public static PasswordStorage passwordStorage(Context context) {
        return classifyPassword(credString(context, KEY_PASS),
                credBool(context, KEY_PASS_UNREADABLE, false));
    }

    static PasswordStorage classifyPassword(String stored, boolean unreadable) {
        if (unreadable) {
            return PasswordStorage.UNREADABLE;
        }
        if (stored == null || stored.isEmpty()) {
            return PasswordStorage.EMPTY;
        }
        return CredentialFormat.decode(stored) != null
                ? PasswordStorage.ENCRYPTED : PasswordStorage.PLAINTEXT;
    }

    public static String passwordStateText(Context context) {
        switch (passwordStorage(context)) {
            case ENCRYPTED:
                return context.getString(R.string.credentials_password_encrypted);
            case PLAINTEXT:
                return context.getString(R.string.credentials_password_plaintext);
            case UNREADABLE:
                return context.getString(R.string.credentials_password_unreadable);
            case EMPTY:
            default:
                return context.getString(R.string.credentials_password_empty);
        }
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

    public static int accentColor(Context context) {
        return SettingOptions.accentIndex(
                prefs(context).getInt(KEY_ACCENT, DEFAULT_ACCENT));
    }

    public static void setAccentColor(Context context, int accent) {
        prefs(context).edit()
                .putInt(KEY_ACCENT, SettingOptions.accentIndex(accent))
                .apply();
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

    public static float floatingBarCenterXRatio(Context context) {
        return prefs(context).getFloat(KEY_FLOATING_BAR_X, -1f);
    }

    public static float floatingBarCenterYRatio(Context context) {
        return prefs(context).getFloat(KEY_FLOATING_BAR_Y, -1f);
    }

    public static void setFloatingBarCenterRatios(Context context, float xRatio, float yRatio) {
        prefs(context).edit()
                .putFloat(KEY_FLOATING_BAR_X, xRatio)
                .putFloat(KEY_FLOATING_BAR_Y, yRatio)
                .apply();
    }

    public static boolean isNotifyAsked(Context context) {
        return prefs(context).getBoolean(KEY_NOTIFY_ASKED, false);
    }

    public static void setNotifyAsked(Context context, boolean asked) {
        prefs(context).edit().putBoolean(KEY_NOTIFY_ASKED, asked).apply();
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

    public static int textSize(Context context) {
        return TouchStyle.clampTextSize(prefs(context).getInt(KEY_TEXT_SIZE, TouchStyle.TEXT_NORMAL));
    }

    public static void setTextSize(Context context, int mode) {
        prefs(context).edit().putInt(KEY_TEXT_SIZE, TouchStyle.clampTextSize(mode)).apply();
    }

    public static List<String> alternativeUrls(Context context) {
        return ServerAddresses.parseStored(credString(context, KEY_ALT_URLS));
    }

    public static void setAlternativeUrls(Context context, List<String> urls) {
        ensureCredentialsMigrated(context);
        credentialPrefs(context).edit()
                .putString(KEY_ALT_URLS, ServerAddresses.join(urls))
                .apply();
        AccessProfileStore.onActiveMirrorChanged(context);
    }

    public static boolean save(Context context, String url, String user, String pass) {
        ensureCredentialsMigrated(context);
        CredentialCipher.EncryptResult encrypted = CredentialCipher.encryptWithStatus(
                context, pass == null ? "" : pass);
        credentialPrefs(context).edit()
                .putString(KEY_URL, normalize(url))
                .putString(KEY_USER, user)
                .putString(KEY_PASS, encrypted.stored)
                .putBoolean(KEY_PASS_UNREADABLE, false)
                .apply();
        prefs(context).edit()
                .remove(KEY_URL)
                .remove(KEY_ALT_URLS)
                .remove(KEY_USER)
                .remove(KEY_PASS)
                .remove(KEY_PASS_UNREADABLE)
                .apply();
        clearPassCache();
        AccessProfileStore.onActiveMirrorChanged(context);
        return !encrypted.plaintextFallback;
    }

    /**
     * Restaura os padrões sem tocar nas credenciais nem na sessão do DSH.
     */
    public static void resetDefaults(Context context) {
        ensureCredentialsMigrated(context);
        SharedPreferences prefs = prefs(context);
        boolean asked = prefs.getBoolean(KEY_NOTIFY_ASKED, false);
        prefs.edit()
                .clear()
                .putBoolean(KEY_NOTIFY_ASKED, asked)
                .apply();
        clearPassCache();
    }

    public static String normalize(String raw) {
        return UrlRules.normalize(raw);
    }

    /**
     * Devolve o erro, ou null quando o endereço serve.
     */
    public static UrlRules.Error validate(String raw) {
        return UrlRules.validate(raw);
    }
}
