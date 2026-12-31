package dev.markus.dsh.config;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import dev.markus.dsh.R;
import dev.markus.dsh.connection.ServerAddresses;

/**
 * Armazena os perfis de acesso em arquivo separado do restante das
 * preferências. O perfil ativo é espelhado em dsh_credentials, que continua
 * sendo a fonte de leitura do restante do app.
 */
public final class AccessProfileStore {

    private static final String FILE = "dsh_access";
    private static final String KEY_NEXT_ID = "nextId";
    private static final String KEY_ACTIVE_ID = "activeId";
    private static final String PROFILE_PREFIX = "profile.";

    public enum DeleteResult {
        DELETED,
        DELETED_ACTIVE,
        LAST_PROFILE,
        NOT_FOUND
    }

    private static volatile boolean migrationChecked;

    private AccessProfileStore() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    private static String profileKey(long id) {
        return PROFILE_PREFIX + id;
    }

    static boolean ensureMigrated(Context context) {
        if (migrationChecked) {
            return true;
        }
        synchronized (AccessProfileStore.class) {
            if (migrationChecked) {
                return true;
            }
            AppConfig.ensureCredentialsMigratedForStore(context);
            List<AccessProfile> all = loadAllStored(context);
            SharedPreferences preferences = prefs(context);
            long activeId = preferences.getLong(KEY_ACTIVE_ID, 0L);
            if (!all.isEmpty()) {
                AccessProfile active = findById(all, activeId);
                if (active == null) {
                    AccessProfile chosen = findMatching(
                            all, AppConfig.rawStoredUrl(context));
                    if (chosen == null) {
                        chosen = all.get(0);
                    }
                    writeActiveMirror(context, chosen);
                    preferences.edit().putLong(KEY_ACTIVE_ID, chosen.id()).apply();
                } else if (!AccessProfileRules.mirrorMatches(active,
                        AppConfig.rawStoredUrl(context),
                        AppConfig.rawStoredAlternativeUrls(context),
                        AppConfig.rawStoredUser(context),
                        AppConfig.rawStoredPassword(context),
                        AppConfig.rawStoredPasswordUnreadable(context))) {
                    writeActiveMirror(context, active);
                }
                migrationChecked = true;
                return true;
            }
            String rawUrl = AppConfig.rawStoredUrl(context);
            if (rawUrl == null || rawUrl.isEmpty() || AppConfig.validate(rawUrl) != null) {
                return false;
            }
            String url = AppConfig.normalize(rawUrl);
            String fallback = context.getString(R.string.access_profile_default_name);
            String name = AccessProfileRules.uniqueName(
                    AccessProfileRules.defaultNameForUrl(url, fallback), all);
            if (name.isEmpty()) {
                name = AccessProfileRules.uniqueName(fallback, all);
            }
            long id = nextId(context, all);
            AccessProfile profile = new AccessProfile(id, name, url,
                    ServerAddresses.parseStored(
                            AppConfig.rawStoredAlternativeUrls(context)),
                    AppConfig.rawStoredUser(context),
                    AppConfig.rawStoredPassword(context),
                    AppConfig.rawStoredPasswordUnreadable(context));
            boolean committed = preferences.edit()
                    .putString(profileKey(id), AccessProfileCodec.encode(profile))
                    .putLong(KEY_NEXT_ID, id + 1L)
                    .putLong(KEY_ACTIVE_ID, id)
                    .commit();
            if (!committed) {
                return false;
            }
            migrationChecked = true;
            return true;
        }
    }

    public static List<AccessProfile> loadAll(Context context) {
        ensureMigrated(context);
        return loadAllStored(context);
    }

    public static AccessProfile load(Context context, long id) {
        ensureMigrated(context);
        return loadStored(context, id);
    }

    public static long activeId(Context context) {
        ensureMigrated(context);
        return prefs(context).getLong(KEY_ACTIVE_ID, 0L);
    }

    public static AccessProfile active(Context context) {
        long id = activeId(context);
        return id <= 0 ? null : loadStored(context, id);
    }

    public static AccessProfileSnapshot snapshot(Context context) {
        ensureMigrated(context);
        return new AccessProfileSnapshot(loadAllStored(context),
                prefs(context).getLong(KEY_ACTIVE_ID, 0L));
    }

    /**
     * Substitui todos os perfis de acesso e o ativo pelo conjunto dado, num
     * compromisso só. Em caso de falha nada muda.
     */
    public static boolean replaceAll(Context context, AccessProfileSnapshot snapshot) {
        if (snapshot == null
                || !AccessProfileSnapshotCodec.isValid(snapshot)) {
            return false;
        }
        synchronized (AccessProfileStore.class) {
            ensureMigrated(context);
            SharedPreferences preferences = prefs(context);
            SharedPreferences.Editor editor = preferences.edit();
            for (String key : preferences.getAll().keySet()) {
                if (key.startsWith(PROFILE_PREFIX)) {
                    editor.remove(key);
                }
            }
            long maxId = 0L;
            for (AccessProfile profile : snapshot.profiles()) {
                editor.putString(profileKey(profile.id()),
                        AccessProfileCodec.encode(profile));
                if (profile.id() > maxId) {
                    maxId = profile.id();
                }
            }
            long next = nextId(context, snapshot.profiles());
            editor.putLong(KEY_NEXT_ID, Math.max(next, maxId + 1L));
            editor.putLong(KEY_ACTIVE_ID, snapshot.activeId());
            if (!editor.commit()) {
                return false;
            }
        }
        writeActiveMirror(context, snapshot.active());
        return true;
    }

    public static AccessProfile create(Context context, String name, String url,
                                       List<String> alternatives, String user,
                                       String plainPassword) {
        ensureMigrated(context);
        List<AccessProfile> all = loadAllStored(context);
        if (!AccessProfileRules.canAdd(all.size())) {
            return null;
        }
        if (AccessProfileRules.nameError(name, all, null) != null) {
            return null;
        }
        String normalizedUrl = AppConfig.normalize(url);
        if (AppConfig.validate(normalizedUrl) != null) {
            return null;
        }
        long id = nextId(context, all);
        String storedPassword = CredentialCipher.encrypt(context,
                plainPassword == null ? "" : plainPassword);
        AccessProfile profile = new AccessProfile(id,
                AccessProfileRules.normalizeName(name), normalizedUrl,
                normalizeAlternatives(alternatives),
                user == null ? "" : user, storedPassword, false);
        boolean firstProfile = all.isEmpty();
        SharedPreferences.Editor editor = prefs(context).edit()
                .putString(profileKey(id), AccessProfileCodec.encode(profile))
                .putLong(KEY_NEXT_ID, id + 1L);
        if (firstProfile) {
            editor.putLong(KEY_ACTIVE_ID, id);
        }
        editor.apply();
        if (firstProfile) {
            writeActiveMirror(context, profile);
        }
        return profile;
    }

    public static boolean update(Context context, long id, String name, String url,
                                 List<String> alternatives, String user,
                                 String plainPassword) {
        ensureMigrated(context);
        List<AccessProfile> all = loadAllStored(context);
        AccessProfile existing = findById(all, id);
        if (existing == null) {
            return false;
        }
        if (AccessProfileRules.nameError(name, all, id) != null) {
            return false;
        }
        String normalizedUrl = AppConfig.normalize(url);
        if (AppConfig.validate(normalizedUrl) != null) {
            return false;
        }
        String storedPassword;
        boolean unreadable;
        if (plainPassword == null) {
            storedPassword = existing.storedPassword();
            unreadable = existing.passwordUnreadable();
        } else {
            storedPassword = CredentialCipher.encrypt(context, plainPassword);
            unreadable = false;
        }
        AccessProfile updated = existing.withDetails(
                AccessProfileRules.normalizeName(name), normalizedUrl,
                normalizeAlternatives(alternatives),
                user == null ? "" : user, storedPassword, unreadable);
        prefs(context).edit()
                .putString(profileKey(id), AccessProfileCodec.encode(updated))
                .apply();
        if (id == prefs(context).getLong(KEY_ACTIVE_ID, 0L)) {
            writeActiveMirror(context, updated);
        }
        return true;
    }

    public static boolean rename(Context context, long id, String name) {
        ensureMigrated(context);
        List<AccessProfile> all = loadAllStored(context);
        AccessProfile existing = findById(all, id);
        if (existing == null) {
            return false;
        }
        if (AccessProfileRules.nameError(name, all, id) != null) {
            return false;
        }
        AccessProfile renamed = existing.withName(AccessProfileRules.normalizeName(name));
        prefs(context).edit()
                .putString(profileKey(id), AccessProfileCodec.encode(renamed))
                .apply();
        return true;
    }

    public static DeleteResult delete(Context context, long id) {
        ensureMigrated(context);
        List<AccessProfile> all = loadAllStored(context);
        AccessProfile existing = findById(all, id);
        if (existing == null) {
            return DeleteResult.NOT_FOUND;
        }
        if (all.size() <= 1) {
            return DeleteResult.LAST_PROFILE;
        }
        SharedPreferences preferences = prefs(context);
        if (id == preferences.getLong(KEY_ACTIVE_ID, 0L)) {
            AccessProfile next = null;
            for (AccessProfile profile : all) {
                if (profile.id() != id) {
                    next = profile;
                    break;
                }
            }
            if (next == null) {
                return DeleteResult.LAST_PROFILE;
            }
            writeActiveMirror(context, next);
            preferences.edit()
                    .putLong(KEY_ACTIVE_ID, next.id())
                    .remove(profileKey(id))
                    .apply();
            return DeleteResult.DELETED_ACTIVE;
        }
        preferences.edit().remove(profileKey(id)).apply();
        return DeleteResult.DELETED;
    }

    public static boolean activate(Context context, long id) {
        ensureMigrated(context);
        AccessProfile profile = loadStored(context, id);
        if (profile == null) {
            return false;
        }
        writeActiveMirror(context, profile);
        prefs(context).edit().putLong(KEY_ACTIVE_ID, id).apply();
        return true;
    }

    static void onActiveMirrorChanged(Context context) {
        if (!ensureMigrated(context)) {
            return;
        }
        List<AccessProfile> all = loadAllStored(context);
        long activeId = prefs(context).getLong(KEY_ACTIVE_ID, 0L);
        AccessProfile active = findById(all, activeId);
        if (active == null) {
            active = findMatching(all, AppConfig.rawStoredUrl(context));
            if (active == null && !all.isEmpty()) {
                active = all.get(0);
            }
            if (active == null) {
                return;
            }
            prefs(context).edit().putLong(KEY_ACTIVE_ID, active.id()).apply();
        }
        String rawUrl = AppConfig.rawStoredUrl(context);
        if (AppConfig.validate(rawUrl) != null) {
            return;
        }
        AccessProfile updated = active.withDetails(active.name(),
                AppConfig.normalize(rawUrl),
                ServerAddresses.parseStored(
                        AppConfig.rawStoredAlternativeUrls(context)),
                AppConfig.rawStoredUser(context),
                AppConfig.rawStoredPassword(context),
                AppConfig.rawStoredPasswordUnreadable(context));
        prefs(context).edit()
                .putString(profileKey(active.id()), AccessProfileCodec.encode(updated))
                .apply();
    }

    private static void writeActiveMirror(Context context, AccessProfile profile) {
        AppConfig.writeMirrorCredentials(context, profile.url(),
                ServerAddresses.join(profile.alternativeUrls()),
                profile.username(), profile.storedPassword(),
                profile.passwordUnreadable());
    }

    private static List<String> normalizeAlternatives(List<String> alternatives) {
        return ServerAddresses.parseStored(ServerAddresses.join(alternatives));
    }

    private static List<AccessProfile> loadAllStored(Context context) {
        SharedPreferences preferences = prefs(context);
        List<AccessProfile> profiles = new ArrayList<>();
        for (Map.Entry<String, ?> entry : preferences.getAll().entrySet()) {
            String key = entry.getKey();
            if (!key.startsWith(PROFILE_PREFIX) || !(entry.getValue() instanceof String)) {
                continue;
            }
            long id = parseId(key.substring(PROFILE_PREFIX.length()));
            if (id <= 0) {
                continue;
            }
            AccessProfile profile = AccessProfileCodec.decode(id, (String) entry.getValue());
            if (profile != null) {
                profiles.add(profile);
            }
        }
        Collections.sort(profiles, new Comparator<AccessProfile>() {
            @Override
            public int compare(AccessProfile left, AccessProfile right) {
                return Long.compare(left.id(), right.id());
            }
        });
        return profiles;
    }

    private static AccessProfile loadStored(Context context, long id) {
        if (id <= 0) {
            return null;
        }
        String encoded = prefs(context).getString(profileKey(id), null);
        return encoded == null ? null : AccessProfileCodec.decode(id, encoded);
    }

    private static long nextId(Context context, List<AccessProfile> existing) {
        long next = prefs(context).getLong(KEY_NEXT_ID, 1L);
        if (next <= 0) {
            next = 1L;
        }
        for (AccessProfile profile : existing) {
            if (profile.id() >= next) {
                next = profile.id() + 1L;
            }
        }
        return next;
    }

    private static boolean containsId(List<AccessProfile> profiles, long id) {
        return findById(profiles, id) != null;
    }

    private static AccessProfile findById(List<AccessProfile> profiles, long id) {
        for (AccessProfile profile : profiles) {
            if (profile.id() == id) {
                return profile;
            }
        }
        return null;
    }

    private static AccessProfile findMatching(List<AccessProfile> profiles, String url) {
        String target = AppConfig.normalize(url);
        for (AccessProfile profile : profiles) {
            if (profile.url().equals(target)) {
                return profile;
            }
        }
        return null;
    }

    private static long parseId(String raw) {
        try {
            return Long.parseLong(raw);
        } catch (NumberFormatException ignored) {
            return -1L;
        }
    }
}
