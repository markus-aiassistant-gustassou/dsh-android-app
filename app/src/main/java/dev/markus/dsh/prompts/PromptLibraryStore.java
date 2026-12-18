package dev.markus.dsh.prompts;

import android.content.Context;
import android.content.SharedPreferences;
import dev.markus.dsh.R;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Armazena os prompts num arquivo de preferências separado. Na primeira
 * abertura grava os três prompts iniciais uma única vez; a partir daí todos
 * são dados comuns do usuário e nunca voltam sozinhos. "Restaurar padrões"
 * não apaga este arquivo.
 */
public final class PromptLibraryStore {

    private static final String FILE = "dsh_prompts";
    private static final String KEY_INITIALIZED = "initialized";
    private static final String KEY_NEXT_ID = "nextId";
    private static final String PROMPT_PREFIX = "prompt.";

    private PromptLibraryStore() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    public static synchronized List<PromptItem> loadAll(Context context) {
        SharedPreferences preferences = prefs(context);
        ensureInitialized(preferences, initialPrompts(context));
        return readAll(preferences);
    }

    public static synchronized PromptLibraryRules.AddError add(
            Context context, String rawName, String rawText) {
        SharedPreferences preferences = prefs(context);
        return add(preferences, initialPrompts(context), rawName, rawText);
    }

    static PromptLibraryRules.AddError add(SharedPreferences preferences,
                                           List<PromptItem> initial,
                                           String rawName, String rawText) {
        ensureInitialized(preferences, initial);
        List<PromptItem> existing = readAll(preferences);
        PromptLibraryRules.AddError error = PromptLibraryRules.addError(
                rawName, rawText, existing);
        if (error != null) {
            return error;
        }
        long id = preferences.getLong(KEY_NEXT_ID, 1L);
        if (id <= 0) {
            id = 1L;
        }
        for (PromptItem prompt : existing) {
            if (prompt.id() >= id) {
                id = prompt.id() + 1L;
            }
        }
        PromptItem prompt = new PromptItem(id,
                PromptLibraryRules.normalizeName(rawName),
                PromptLibraryRules.normalizeText(rawText));
        preferences.edit()
                .putString(PROMPT_PREFIX + id,
                        PromptLibraryCodec.encode(prompt.name(), prompt.text()))
                .putLong(KEY_NEXT_ID, id + 1L)
                .putBoolean(KEY_INITIALIZED, true)
                .apply();
        return null;
    }

    public static synchronized boolean delete(Context context, long id) {
        return delete(prefs(context), id);
    }

    static boolean delete(SharedPreferences preferences, long id) {
        if (id <= 0) {
            return false;
        }
        if (!preferences.contains(PROMPT_PREFIX + id)) {
            return false;
        }
        preferences.edit().remove(PROMPT_PREFIX + id).apply();
        return true;
    }

    public static synchronized PromptItem find(Context context, long id) {
        if (id <= 0) {
            return null;
        }
        for (PromptItem prompt : loadAll(context)) {
            if (prompt.id() == id) {
                return prompt;
            }
        }
        return null;
    }

    static List<PromptItem> loadAll(SharedPreferences preferences,
                                    List<PromptItem> initial) {
        ensureInitialized(preferences, initial);
        return readAll(preferences);
    }

    private static void ensureInitialized(SharedPreferences preferences,
                                          List<PromptItem> initial) {
        if (preferences.getBoolean(KEY_INITIALIZED, false)) {
            return;
        }
        seedInitial(preferences, initial);
    }

    private static List<PromptItem> initialPrompts(Context context) {
        List<PromptItem> initial = new ArrayList<>();
        initial.add(new PromptItem(1L, context.getString(R.string.prompt_default_1),
                context.getString(R.string.prompt_run_tests)));
        initial.add(new PromptItem(2L, context.getString(R.string.prompt_default_2),
                context.getString(R.string.prompt_summarize_diff)));
        initial.add(new PromptItem(3L, context.getString(R.string.prompt_default_3),
                context.getString(R.string.prompt_explain_before)));
        return initial;
    }

    private static void seedInitial(SharedPreferences preferences,
                                    List<PromptItem> initial) {
        List<PromptItem> seeds = initial == null
                ? Collections.<PromptItem>emptyList() : initial;
        SharedPreferences.Editor editor = preferences.edit();
        long next = 1L;
        for (PromptItem prompt : seeds) {
            if (prompt.id() >= next) {
                next = prompt.id() + 1L;
            }
        }
        for (Map.Entry<String, ?> entry : preferences.getAll().entrySet()) {
            if (!entry.getKey().startsWith(PROMPT_PREFIX)) {
                continue;
            }
            try {
                long existing = Long.parseLong(
                        entry.getKey().substring(PROMPT_PREFIX.length()));
                if (existing >= next) {
                    next = existing + 1L;
                }
            } catch (NumberFormatException ignored) {
                // Chave estranha: não interfere na numeração dos prompts.
            }
        }
        for (PromptItem prompt : seeds) {
            editor.putString(PROMPT_PREFIX + prompt.id(),
                    PromptLibraryCodec.encode(prompt.name(), prompt.text()));
        }
        editor.putLong(KEY_NEXT_ID, next)
                .putBoolean(KEY_INITIALIZED, true)
                .apply();
    }

    private static List<PromptItem> readAll(SharedPreferences preferences) {
        List<PromptItem> prompts = new ArrayList<>();
        for (Map.Entry<String, ?> entry : preferences.getAll().entrySet()) {
            String key = entry.getKey();
            if (!key.startsWith(PROMPT_PREFIX) || !(entry.getValue() instanceof String)) {
                continue;
            }
            long id = parseId(key.substring(PROMPT_PREFIX.length()));
            PromptItem prompt = PromptLibraryCodec.decode(id, (String) entry.getValue());
            if (prompt != null) {
                prompts.add(prompt);
            }
        }
        Collections.sort(prompts, new Comparator<PromptItem>() {
            @Override
            public int compare(PromptItem left, PromptItem right) {
                return Long.compare(left.id(), right.id());
            }
        });
        return prompts;
    }

    private static long parseId(String raw) {
        try {
            return Long.parseLong(raw);
        } catch (NumberFormatException invalid) {
            return -1L;
        }
    }
}
