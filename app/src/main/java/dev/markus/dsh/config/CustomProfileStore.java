package dev.markus.dsh.config;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;




/**
 * Armazena os perfis personalizados num arquivo de preferências separado.
 * Assim "Restaurar padrões" não apaga os perfis salvos pelo usuário.
 */
public final class CustomProfileStore {

    private static final String FILE = "dsh_profiles";
    private static final String KEY_NEXT_ID = "nextId";
    private static final String PROFILE_PREFIX = "profile.";

    private CustomProfileStore() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    public static List<CustomProfile> loadAll(Context context) {
        SharedPreferences preferences = prefs(context);
        List<CustomProfile> profiles = new ArrayList<>();
        for (Map.Entry<String, ?> entry : preferences.getAll().entrySet()) {
            String key = entry.getKey();
            if (!key.startsWith(PROFILE_PREFIX) || !(entry.getValue() instanceof String)) {
                continue;
            }
            long id = parseId(key.substring(PROFILE_PREFIX.length()));
            if (id <= 0) {
                continue;
            }
            CustomProfile profile = CustomProfileCodec.decode(id, (String) entry.getValue());
            if (profile != null) {
                profiles.add(profile);
            }
        }
        Collections.sort(profiles, new Comparator<CustomProfile>() {
            @Override
            public int compare(CustomProfile left, CustomProfile right) {
                return Long.compare(left.id(), right.id());
            }
        });
        return profiles;
    }

    public static CustomProfile create(Context context, String name, ProfileSettings settings) {
        SharedPreferences preferences = prefs(context);
        long id = preferences.getLong(KEY_NEXT_ID, 1L);
        if (id <= 0) {
            id = 1L;
        }
        for (String key : preferences.getAll().keySet()) {
            if (key.startsWith(PROFILE_PREFIX)) {
                long existing = parseId(key.substring(PROFILE_PREFIX.length()));
                if (existing >= id) {
                    id = existing + 1L;
                }
            }
        }
        CustomProfile profile = new CustomProfile(id, name, settings);
        preferences.edit()
                .putString(PROFILE_PREFIX + id, CustomProfileCodec.encode(profile))
                .putLong(KEY_NEXT_ID, id + 1L)
                .apply();
        return profile;
    }

    public static boolean rename(Context context, long id, String name) {
        CustomProfile profile = load(context, id);
        if (profile == null) {
            return false;
        }
        prefs(context).edit()
                .putString(PROFILE_PREFIX + id,
                        CustomProfileCodec.encode(profile.withName(name)))
                .apply();
        return true;
    }

    public static boolean update(Context context, long id, ProfileSettings settings) {
        CustomProfile profile = load(context, id);
        if (profile == null) {
            return false;
        }
        prefs(context).edit()
                .putString(PROFILE_PREFIX + id,
                        CustomProfileCodec.encode(profile.withSettings(settings)))
                .apply();
        return true;
    }

    public static boolean delete(Context context, long id) {
        SharedPreferences preferences = prefs(context);
        if (!preferences.contains(PROFILE_PREFIX + id)) {
            return false;
        }
        preferences.edit().remove(PROFILE_PREFIX + id).apply();
        return true;
    }

    private static CustomProfile load(Context context, long id) {
        Object encoded = prefs(context).getAll().get(PROFILE_PREFIX + id);
        return encoded instanceof String
                ? CustomProfileCodec.decode(id, (String) encoded) : null;
    }

    private static long parseId(String raw) {
        try {
            return Long.parseLong(raw);
        } catch (NumberFormatException ignored) {
            return -1L;
        }
    }
}
