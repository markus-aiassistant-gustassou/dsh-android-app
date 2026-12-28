package dev.markus.dsh.config;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import dev.markus.dsh.lock.LockRules;
import dev.markus.dsh.sidebar.SideBarOrder;
import dev.markus.dsh.web.TouchStyle;



/**
 * Fotografia das configurações que podem entrar num perfil personalizado.
 * Guarda as chaves reais das preferências para que a gravação use os mesmos
 * setters do restante do app.
 */
public final class ProfileSettings {

    public enum Kind {
        BOOLEAN,
        INT,
        FLOAT,
        STRING
    }

    public static final class Field {
        public final String key;
        public final Kind kind;
        public final ModuleId module;

        private Field(String key, Kind kind, ModuleId module) {
            this.key = key;
            this.kind = kind;
            this.module = module;
        }
    }

    public static final String KEY_THEME = "theme";
    public static final String KEY_ACCENT = "accentColor";
    public static final String KEY_BAR_POSITION = "barPosition";
    public static final String KEY_BAR_SLOTS = "barSlots";
    public static final String KEY_ANIMATION = "animDuration";
    public static final String KEY_TEXT_SIZE = "textSize";
    public static final String KEY_SIDE_ORDER = "sideOrder";
    public static final String KEY_LOCK_TIMEOUT = "lockTimeout";
    public static final String KEY_BAR_HIDDEN = "barHidden";
    public static final String KEY_FLOATING_BAR_X = "floatingBarXRatio";
    public static final String KEY_FLOATING_BAR_Y = "floatingBarYRatio";
    public static final String KEY_ACCESS_PROFILES = "accessProfiles";

    // Módulos que existiam no formato v1 (0.56.0/1.0.0, commit 9868252).
    // Lista congelada: módulo criado depois não entra no arquivo antigo,
    // mesmo que passe a existir em ModuleId. Declarada antes de
    // LEGACY_KEYS porque buildLegacyKeys lê esta lista na inicialização.
    private static final ModuleId[] LEGACY_V1_MODULES = {
            ModuleId.SIDEBAR,
            ModuleId.SIDEBAR_SHOW_RELOAD,
            ModuleId.SIDEBAR_SHOW_MUTE,
            ModuleId.SIDEBAR_SHOW_FULLSCREEN,
            ModuleId.SIDEBAR_SHOW_SERVERS,
            ModuleId.SIDEBAR_TRANSPARENT_HANDLE,
            ModuleId.SIDEBAR_BAR_DRAG,
            ModuleId.SIDEBAR_FLOATING_MENU,
            ModuleId.SIDEBAR_SHOW_PANELS,
            ModuleId.TOUCH,
            ModuleId.PULL_REFRESH,
            ModuleId.PANEL_SWIPE,
            ModuleId.MUTE_START,
            ModuleId.KEEP_SCREEN,
            ModuleId.HAPTIC_FEEDBACK,
            ModuleId.FULLSCREEN,
            ModuleId.NOTIFICATIONS,
            ModuleId.NOTIFY_APPROVAL,
            ModuleId.NOTIFY_QUESTION,
            ModuleId.NOTIFY_PLAN,
            ModuleId.NOTIFY_TURN,
            ModuleId.NOTIFY_ACTIONS,
            ModuleId.NOTIFY_PRIVATE,
            ModuleId.NOTIFY_BACKGROUND,
            ModuleId.NOTIFY_BACKGROUND_SMART,
            ModuleId.NOTIFY_SCREEN_OFF,
            ModuleId.APP_LOCK,
            ModuleId.LOCK_CONFIRM_DISABLE,
            ModuleId.LOCK_HIDE_NOTIFICATION_ACTIONS,
            ModuleId.LOCK_SECURE_SCREEN,
            ModuleId.SECURITY_WARNINGS,
            ModuleId.SHARE_TARGET,
            ModuleId.SHORTCUT_RELOAD,
            ModuleId.SHORTCUT_VOICE,
            ModuleId.SHORTCUT_NEW_CHAT,
            ModuleId.BACK_CLOSES_PANELS,
            ModuleId.CONFIRM_EXIT,
            ModuleId.AUTO_RECONNECT,
            ModuleId.WEBVIEW_RECOVERY,
            ModuleId.MOBILE_SHELL,
            ModuleId.ENTER_NEWLINE,
            ModuleId.VOICE_INPUT,
            ModuleId.WEB_COMPAT,
            ModuleId.NATIVE_DOWNLOAD,
            ModuleId.SERVER_FAILOVER,
            ModuleId.UPDATE_NOTIFY,
            ModuleId.UPDATE_BANNER,
            ModuleId.UPDATE_NOTIFY_ANDROID,
    };

    private static final List<Field> FIELDS = buildFields();
    private static final Map<String, Field> BY_KEY = indexFields(FIELDS);
    private static final Set<String> LEGACY_KEYS = buildLegacyKeys();
    private static final ProfileSettings DEFAULTS = buildDefaults();

    private final Map<String, String> values;

    private ProfileSettings(Map<String, String> values) {
        this.values = Collections.unmodifiableMap(values);
    }

    static List<Field> fields() {
        return FIELDS;
    }

    static Field field(String key) {
        return BY_KEY.get(key);
    }

    static ProfileSettings from(Map<String, String> raw) {
        Map<String, String> kept = new LinkedHashMap<>();
        if (raw != null) {
            for (Field field : FIELDS) {
                String value = raw.get(field.key);
                if (value != null) {
                    kept.put(field.key, value);
                }
            }
        }
        return new ProfileSettings(kept);
    }

    /**
     * Leitura de arquivo exportado antigo (0.56.0/1.0.0): só entram as chaves
     * que existiam antes dos perfis completos. Um arquivo antigo não pode
     * injetar opções de Segurança, perfis de acesso nem a opção de incluir
     * senhas na exportação sem a senha do arquivo.
     */
    static ProfileSettings fromLegacy(Map<String, String> raw) {
        Map<String, String> kept = new LinkedHashMap<>();
        if (raw != null) {
            for (Field field : FIELDS) {
                if (!LEGACY_KEYS.contains(field.key)) {
                    continue;
                }
                String value = raw.get(field.key);
                if (value != null) {
                    kept.put(field.key, value);
                }
            }
        }
        return new ProfileSettings(kept);
    }

    public static ProfileSettings defaults() {
        return DEFAULTS;
    }

    Map<String, String> values() {
        return values;
    }

    public String get(String key) {
        return values.get(key);
    }

    boolean isEmpty() {
        return values.isEmpty();
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof ProfileSettings)) {
            return false;
        }
        return values.equals(((ProfileSettings) other).values);
    }

    @Override
    public int hashCode() {
        return values.hashCode();
    }

    private static List<Field> buildFields() {
        List<Field> fields = new ArrayList<>();
        for (ModuleId module : ModuleId.values()) {
            fields.add(new Field(module.key(), Kind.BOOLEAN, module));
        }
        fields.add(new Field(KEY_THEME, Kind.INT, null));
        fields.add(new Field(KEY_ACCENT, Kind.INT, null));
        fields.add(new Field(KEY_BAR_POSITION, Kind.INT, null));
        fields.add(new Field(KEY_BAR_SLOTS, Kind.INT, null));
        fields.add(new Field(KEY_ANIMATION, Kind.INT, null));
        fields.add(new Field(KEY_TEXT_SIZE, Kind.INT, null));
        fields.add(new Field(KEY_SIDE_ORDER, Kind.STRING, null));
        fields.add(new Field(KEY_LOCK_TIMEOUT, Kind.INT, null));
        fields.add(new Field(KEY_BAR_HIDDEN, Kind.BOOLEAN, null));
        fields.add(new Field(KEY_FLOATING_BAR_X, Kind.FLOAT, null));
        fields.add(new Field(KEY_FLOATING_BAR_Y, Kind.FLOAT, null));
        fields.add(new Field(KEY_ACCESS_PROFILES, Kind.STRING, null));
        return Collections.unmodifiableList(fields);
    }

    private static Set<String> buildLegacyKeys() {
        Set<String> keys = new HashSet<>();
        for (ModuleId module : LEGACY_V1_MODULES) {
            if (!isLegacySecurityOnly(module)
                    && module != ModuleId.EXPORT_PROFILE_PASSWORDS) {
                keys.add(module.key());
            }
        }
        keys.add(KEY_THEME);
        keys.add(KEY_ACCENT);
        keys.add(KEY_BAR_POSITION);
        keys.add(KEY_BAR_SLOTS);
        keys.add(KEY_ANIMATION);
        keys.add(KEY_TEXT_SIZE);
        keys.add(KEY_SIDE_ORDER);
        return Collections.unmodifiableSet(keys);
    }

    private static boolean isLegacySecurityOnly(ModuleId module) {
        ModuleId current = module;
        while (current != null) {
            if (current == ModuleId.APP_LOCK
                    || current == ModuleId.NOTIFY_PRIVATE
                    || current == ModuleId.SECURITY_WARNINGS) {
                return true;
            }
            current = current.parent();
        }
        return false;
    }

    private static Map<String, Field> indexFields(List<Field> fields) {
        Map<String, Field> index = new LinkedHashMap<>();
        for (Field field : fields) {
            index.put(field.key, field);
        }
        return Collections.unmodifiableMap(index);
    }

    private static ProfileSettings buildDefaults() {
        Map<String, String> values = new LinkedHashMap<>();
        for (Field field : FIELDS) {
            if (KEY_ACCESS_PROFILES.equals(field.key)) {
                // Perfis de acesso não têm valor de fábrica: ficam fora do
                // Padrão e são preservados por Restaurar padrões.
                continue;
            }
            if (field.module != null) {
                values.put(field.key, String.valueOf(field.module.defaultEnabled()));
            } else if (KEY_THEME.equals(field.key)) {
                values.put(field.key, String.valueOf(AppConfig.DEFAULT_THEME));
            } else if (KEY_BAR_POSITION.equals(field.key)) {
                values.put(field.key, String.valueOf(AppConfig.DEFAULT_BAR_POSITION));
            } else if (KEY_BAR_SLOTS.equals(field.key)) {
                values.put(field.key, String.valueOf(AppConfig.DEFAULT_BAR_SLOTS));
            } else if (KEY_ANIMATION.equals(field.key)) {
                values.put(field.key, String.valueOf(AppConfig.ANIMATION_DEFAULT));
            } else if (KEY_TEXT_SIZE.equals(field.key)) {
                values.put(field.key, String.valueOf(TouchStyle.TEXT_NORMAL));
            } else if (KEY_ACCENT.equals(field.key)) {
                values.put(field.key, String.valueOf(AppConfig.DEFAULT_ACCENT));
            } else if (KEY_SIDE_ORDER.equals(field.key)) {
                values.put(field.key, SideBarOrder.DEFAULT_ORDER);
            } else if (KEY_LOCK_TIMEOUT.equals(field.key)) {
                values.put(field.key, String.valueOf(LockRules.LOCK_ONE_MINUTE));
            } else if (KEY_BAR_HIDDEN.equals(field.key)) {
                values.put(field.key, "false");
            } else if (KEY_FLOATING_BAR_X.equals(field.key)
                    || KEY_FLOATING_BAR_Y.equals(field.key)) {
                values.put(field.key, "-1");
            }
        }
        return new ProfileSettings(values);
    }
}
