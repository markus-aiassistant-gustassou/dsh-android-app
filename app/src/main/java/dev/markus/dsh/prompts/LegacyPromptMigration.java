package dev.markus.dsh.prompts;

import android.content.Context;
import android.content.SharedPreferences;
import java.io.IOException;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/**
 * Lê uma única vez os prompts criados no menu antigo do app para enviá-los ao
 * plugin Central de Skills. Os três prompts iniciais (ids 1 a 3) não são
 * migrados, e uma marca no mesmo arquivo impede que um prompt apagado no
 * plugin seja importado de novo.
 */
public final class LegacyPromptMigration {

    static final String FILE = "dsh_prompts";
    private static final String KEY_MIGRATED = "migratedToHub";
    private static final String PROMPT_PREFIX = "prompt.";
    private static final String KEY_VERSION = "version";
    private static final String KEY_NAME = "name";
    private static final String KEY_TEXT = "text";
    private static final String VERSION = "1";
    private static final int MAX_NAME_LENGTH = 60;
    private static final int MAX_TEXT_LENGTH = 10000;
    private static final long FIRST_CUSTOM_ID = 4L;

    /** Nome e texto de um prompt criado no app antigo. */
    public static final class Entry {
        private final String name;
        private final String text;

        Entry(String name, String text) {
            this.name = name;
            this.text = text;
        }

        public String name() {
            return name;
        }

        public String text() {
            return text;
        }
    }

    private static final class Decoded {
        final long id;
        final String name;
        final String text;

        Decoded(long id, String name, String text) {
            this.id = id;
            this.name = name;
            this.text = text;
        }
    }

    private LegacyPromptMigration() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    public static List<Entry> pending(Context context) {
        return pending(prefs(context));
    }

    static List<Entry> pending(SharedPreferences preferences) {
        if (preferences.getBoolean(KEY_MIGRATED, false)) {
            return Collections.emptyList();
        }
        List<Decoded> decoded = new ArrayList<>();
        for (Map.Entry<String, ?> raw : preferences.getAll().entrySet()) {
            String key = raw.getKey();
            if (key == null || !key.startsWith(PROMPT_PREFIX)
                    || !(raw.getValue() instanceof String)) {
                continue;
            }
            long id = parseId(key.substring(PROMPT_PREFIX.length()));
            if (id < FIRST_CUSTOM_ID) {
                continue;
            }
            Decoded entry = decode(id, (String) raw.getValue());
            if (entry != null) {
                decoded.add(entry);
            }
        }
        Collections.sort(decoded, new Comparator<Decoded>() {
            @Override
            public int compare(Decoded left, Decoded right) {
                return Long.compare(left.id, right.id);
            }
        });
        List<Entry> result = new ArrayList<>();
        for (Decoded entry : decoded) {
            result.add(new Entry(entry.name, entry.text));
        }
        return result;
    }

    public static void markDone(Context context) {
        markDone(prefs(context));
    }

    static void markDone(SharedPreferences preferences) {
        preferences.edit().putBoolean(KEY_MIGRATED, true).apply();
    }

    private static Decoded decode(long id, String encoded) {
        if (encoded == null || encoded.isEmpty()) {
            return null;
        }
        Properties properties = new Properties();
        try {
            properties.load(new StringReader(encoded));
        } catch (IOException | IllegalArgumentException invalid) {
            return null;
        }
        if (!VERSION.equals(properties.getProperty(KEY_VERSION))) {
            return null;
        }
        String name = normalize(properties.getProperty(KEY_NAME));
        String text = normalize(properties.getProperty(KEY_TEXT));
        if (name.isEmpty() || name.length() > MAX_NAME_LENGTH
                || text.isEmpty() || text.length() > MAX_TEXT_LENGTH) {
            return null;
        }
        return new Decoded(id, name, text);
    }

    private static String normalize(String raw) {
        return raw == null ? "" : raw.trim();
    }

    private static long parseId(String raw) {
        try {
            return Long.parseLong(raw);
        } catch (NumberFormatException invalid) {
            return -1L;
        }
    }
}
