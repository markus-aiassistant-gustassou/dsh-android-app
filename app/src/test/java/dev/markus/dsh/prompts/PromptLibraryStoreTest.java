package dev.markus.dsh.prompts;

import android.content.SharedPreferences;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class PromptLibraryStoreTest {

    private static List<PromptItem> initial() {
        return Arrays.asList(
                new PromptItem(1L, "Prompt 1", "Rode os testes e corrija"),
                new PromptItem(2L, "Prompt 2", "Resuma o diff"),
                new PromptItem(3L, "Prompt 3", "Explique antes de alterar"));
    }

    @Test
    public void seedsThreePromptsOnlyOnceAndNeverAfterDeletingThem() {
        FakePreferences prefs = new FakePreferences();
        List<PromptItem> seeded = PromptLibraryStore.loadAll(prefs, initial());
        assertEquals(initial(), seeded);

        assertTrue(PromptLibraryStore.delete(prefs, 1L));
        assertTrue(PromptLibraryStore.delete(prefs, 2L));
        assertTrue(PromptLibraryStore.delete(prefs, 3L));
        assertTrue(PromptLibraryStore.loadAll(prefs, initial()).isEmpty());
        assertTrue(PromptLibraryStore.loadAll(prefs, initial()).isEmpty());
        assertFalse(PromptLibraryStore.delete(prefs, 1L));
    }

    @Test
    public void addsPersistsAndKeepsCreationOrder() {
        FakePreferences prefs = new FakePreferences();
        assertNull(PromptLibraryStore.add(prefs, initial(),
                "  Revisar  ", "  primeira linha\nsegunda linha  "));
        List<PromptItem> prompts = PromptLibraryStore.loadAll(prefs, initial());
        assertEquals(4, prompts.size());
        PromptItem added = prompts.get(3);
        assertEquals(4L, added.id());
        assertEquals("Revisar", added.name());
        assertEquals("primeira linha\nsegunda linha", added.text());

        assertEquals(PromptLibraryRules.AddError.DUPLICATE,
                PromptLibraryStore.add(prefs, initial(), "revisar", "outro"));
        assertTrue(PromptLibraryStore.delete(prefs, 4L));
        assertNull(PromptLibraryStore.add(prefs, initial(), "Novo", "texto"));
        assertEquals(5L, PromptLibraryStore.loadAll(prefs, initial())
                .get(3).id());
    }

    @Test
    public void invalidStoredPromptIsIgnoredWithoutRestoringDefaults() {
        FakePreferences prefs = new FakePreferences();
        PromptLibraryStore.loadAll(prefs, initial());
        prefs.rawPut("prompt.2", "versao quebrada");
        List<PromptItem> prompts = PromptLibraryStore.loadAll(prefs, initial());
        assertEquals(Arrays.asList(1L, 3L),
                Arrays.asList(prompts.get(0).id(), prompts.get(1).id()));
        assertFalse(prompts.contains(new PromptItem(2L, "Prompt 2", "Resuma o diff")));
    }

    private static final class FakePreferences implements SharedPreferences {
        private final Map<String, Object> values = new HashMap<>();

        void rawPut(String key, Object value) {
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
