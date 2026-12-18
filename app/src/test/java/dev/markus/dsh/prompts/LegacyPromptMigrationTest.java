package dev.markus.dsh.prompts;

import android.content.SharedPreferences;
import java.io.IOException;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class LegacyPromptMigrationTest {

    private static String encoded(String name, String text) {
        Properties properties = new Properties();
        properties.setProperty("version", "1");
        properties.setProperty("name", name);
        properties.setProperty("text", text);
        StringWriter writer = new StringWriter();
        try {
            properties.store(writer, null);
        } catch (IOException impossible) {
            throw new IllegalStateException(impossible);
        }
        return writer.toString();
    }

    @Test
    public void returnsOnlyCustomPromptsInCreationOrder() {
        FakePreferences prefs = new FakePreferences();
        prefs.put("initialized", true);
        prefs.put("prompt.1", encoded("Prompt 1", "padrão"));
        prefs.put("prompt.2", encoded("Prompt 2", "padrão"));
        prefs.put("prompt.3", encoded("Prompt 3", "padrão"));
        prefs.put("prompt.5", encoded("  Segundo  ", "  linha 1\nlinha 2  "));
        prefs.put("prompt.4", encoded("Primeiro", "texto"));

        List<LegacyPromptMigration.Entry> pending = LegacyPromptMigration.pending(prefs);
        assertEquals(2, pending.size());
        assertEquals("Primeiro", pending.get(0).name());
        assertEquals("texto", pending.get(0).text());
        assertEquals("Segundo", pending.get(1).name());
        assertEquals("linha 1\nlinha 2", pending.get(1).text());
    }

    @Test
    public void skipsInvalidEntriesAndNonPromptKeys() {
        FakePreferences prefs = new FakePreferences();
        prefs.put("prompt.4", "conteúdo inválido");
        prefs.put("prompt.x", encoded("Ignorado", "texto"));
        prefs.put("prompt.5", encoded("", "sem nome"));
        prefs.put("prompt.6", encoded("Válido", "texto"));
        prefs.put("outro", "valor");

        List<LegacyPromptMigration.Entry> pending = LegacyPromptMigration.pending(prefs);
        assertEquals(1, pending.size());
        assertEquals("Válido", pending.get(0).name());
    }

    @Test
    public void readingDoesNotMarkDoneAndMarkingStopsFutureImports() {
        FakePreferences prefs = new FakePreferences();
        prefs.put("prompt.4", encoded("Meu prompt", "texto"));
        assertFalse(LegacyPromptMigration.pending(prefs).isEmpty());
        assertFalse(prefs.getBoolean("migratedToHub", false));

        LegacyPromptMigration.markDone(prefs);
        assertTrue(prefs.getBoolean("migratedToHub", false));
        assertTrue(LegacyPromptMigration.pending(prefs).isEmpty());
    }

    private static final class FakePreferences implements SharedPreferences {
        private final Map<String, Object> values = new HashMap<>();

        void put(String key, Object value) {
            values.put(key, value);
        }

        @Override
        public Map<String, ?> getAll() {
            return new HashMap<>(values);
        }

        @Override
        public String getString(String key, String defValue) {
            Object value = values.get(key);
            return value instanceof String ? (String) value : defValue;
        }

        @Override
        @SuppressWarnings("unchecked")
        public Set<String> getStringSet(String key, Set<String> defValues) {
            Object value = values.get(key);
            return value instanceof Set ? new HashSet<>((Set<String>) value) : defValues;
        }

        @Override
        public int getInt(String key, int defValue) {
            Object value = values.get(key);
            return value instanceof Integer ? (Integer) value : defValue;
        }

        @Override
        public long getLong(String key, long defValue) {
            Object value = values.get(key);
            return value instanceof Long ? (Long) value : defValue;
        }

        @Override
        public float getFloat(String key, float defValue) {
            Object value = values.get(key);
            return value instanceof Float ? (Float) value : defValue;
        }

        @Override
        public boolean getBoolean(String key, boolean defValue) {
            Object value = values.get(key);
            return value instanceof Boolean ? (Boolean) value : defValue;
        }

        @Override
        public boolean contains(String key) {
            return values.containsKey(key);
        }

        @Override
        public Editor edit() {
            return new FakeEditor(values);
        }

        @Override
        public void registerOnSharedPreferenceChangeListener(
                OnSharedPreferenceChangeListener listener) {
        }

        @Override
        public void unregisterOnSharedPreferenceChangeListener(
                OnSharedPreferenceChangeListener listener) {
        }
    }

    private static final class FakeEditor implements SharedPreferences.Editor {
        private final Map<String, Object> target;
        private final Map<String, Object> pending = new HashMap<>();
        private final List<String> removed = new ArrayList<>();
        private boolean clear;

        FakeEditor(Map<String, Object> target) {
            this.target = target;
        }

        @Override
        public SharedPreferences.Editor putString(String key, String value) {
            pending.put(key, value);
            return this;
        }

        @Override
        public SharedPreferences.Editor putStringSet(String key, Set<String> values) {
            pending.put(key, values == null ? null : new HashSet<>(values));
            return this;
        }

        @Override
        public SharedPreferences.Editor putInt(String key, int value) {
            pending.put(key, value);
            return this;
        }

        @Override
        public SharedPreferences.Editor putLong(String key, long value) {
            pending.put(key, value);
            return this;
        }

        @Override
        public SharedPreferences.Editor putFloat(String key, float value) {
            pending.put(key, value);
            return this;
        }

        @Override
        public SharedPreferences.Editor putBoolean(String key, boolean value) {
            pending.put(key, value);
            return this;
        }

        @Override
        public SharedPreferences.Editor remove(String key) {
            removed.add(key);
            return this;
        }

        @Override
        public SharedPreferences.Editor clear() {
            clear = true;
            return this;
        }

        @Override
        public boolean commit() {
            apply();
            return true;
        }

        @Override
        public void apply() {
            if (clear) {
                target.clear();
            }
            for (String key : removed) {
                target.remove(key);
            }
            target.putAll(pending);
        }
    }
}
