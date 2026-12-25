package dev.markus.dsh.config;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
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

    private static final List<Field> FIELDS = buildFields();
    private static final Map<String, Field> BY_KEY = indexFields(FIELDS);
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

    public static ProfileSettings defaults() {
        return DEFAULTS;
    }

    Map<String, String> values() {
        return values;
    }

    String get(String key) {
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
            if (isSecurityOnly(module)) {
                continue;
            }
            fields.add(new Field(module.key(), Kind.BOOLEAN, module));
        }
        fields.add(new Field(KEY_THEME, Kind.INT, null));
        fields.add(new Field(KEY_ACCENT, Kind.INT, null));
        fields.add(new Field(KEY_BAR_POSITION, Kind.INT, null));
        fields.add(new Field(KEY_BAR_SLOTS, Kind.INT, null));
        fields.add(new Field(KEY_ANIMATION, Kind.INT, null));
        fields.add(new Field(KEY_TEXT_SIZE, Kind.INT, null));
        fields.add(new Field(KEY_SIDE_ORDER, Kind.STRING, null));
        return Collections.unmodifiableList(fields);
    }

    private static boolean isSecurityOnly(ModuleId module) {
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
            }
        }
        return new ProfileSettings(values);
    }
}
