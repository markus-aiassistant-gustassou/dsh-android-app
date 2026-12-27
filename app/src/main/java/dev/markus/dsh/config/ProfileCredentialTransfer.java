package dev.markus.dsh.config;

import android.content.Context;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Converte as senhas dos perfis de acesso entre o formato guardado no
 * aparelho (cifrado com a chave do aparelho) e o formato portátil (legível,
 * só dentro do payload cifrado da exportação). Quando o usuário escolhe
 * não incluir as senhas na exportação, elas vão em branco no pacote
 * portátil.
 */
public final class ProfileCredentialTransfer {

    public static final class Conversion {
        public final AccessProfile profile;
        public final boolean plaintextFallback;

        Conversion(AccessProfile profile, boolean plaintextFallback) {
            this.profile = profile;
            this.plaintextFallback = plaintextFallback;
        }
    }

    public static final class SnapshotConversion {
        public final AccessProfileSnapshot snapshot;
        public final boolean plaintextFallback;

        SnapshotConversion(AccessProfileSnapshot snapshot, boolean plaintextFallback) {
            this.snapshot = snapshot;
            this.plaintextFallback = plaintextFallback;
        }
    }

    public static final class SettingsConversion {
        public final ProfileSettings settings;
        public final boolean valid;
        public final boolean plaintextFallback;

        SettingsConversion(ProfileSettings settings, boolean valid,
                           boolean plaintextFallback) {
            this.settings = settings;
            this.valid = valid;
            this.plaintextFallback = plaintextFallback;
        }
    }

    private ProfileCredentialTransfer() {
    }

    public static AccessProfile toPortable(Context context, AccessProfile profile) {
        String stored = profile.storedPassword();
        if (stored == null || stored.isEmpty()) {
            return profile;
        }
        if (CredentialFormat.decode(stored) != null) {
            String plain = CredentialCipher.decrypt(context, stored);
            if (plain == null) {
                return profile.withDetails(profile.name(), profile.url(),
                        profile.alternativeUrls(), profile.username(), "", true);
            }
            return profile.withDetails(profile.name(), profile.url(),
                    profile.alternativeUrls(), profile.username(), plain, false);
        }
        // Fallback antigo em texto: já está legível.
        return profile.withDetails(profile.name(), profile.url(),
                profile.alternativeUrls(), profile.username(), stored, false);
    }

    public static Conversion toStored(Context context, AccessProfile profile) {
        if (profile.passwordUnreadable()) {
            return new Conversion(profile.withDetails(profile.name(), profile.url(),
                    profile.alternativeUrls(), profile.username(), "", true), false);
        }
        String plain = profile.storedPassword();
        if (plain == null || plain.isEmpty()) {
            return new Conversion(profile.withDetails(profile.name(), profile.url(),
                    profile.alternativeUrls(), profile.username(), "", false), false);
        }
        CredentialCipher.EncryptResult encrypted =
                CredentialCipher.encryptWithStatus(context, plain);
        return new Conversion(profile.withDetails(profile.name(), profile.url(),
                profile.alternativeUrls(), profile.username(),
                encrypted.stored, false), encrypted.plaintextFallback);
    }

    public static AccessProfileSnapshot toPortableSnapshot(Context context,
                                                            AccessProfileSnapshot snapshot) {
        if (snapshot == null) {
            return null;
        }
        List<AccessProfile> converted = new ArrayList<>();
        for (AccessProfile profile : snapshot.profiles()) {
            converted.add(toPortable(context, profile));
        }
        return new AccessProfileSnapshot(converted, snapshot.activeId());
    }

    public static SnapshotConversion toStoredSnapshot(Context context,
                                                       AccessProfileSnapshot snapshot) {
        List<AccessProfile> converted = new ArrayList<>();
        boolean fallback = false;
        for (AccessProfile profile : snapshot.profiles()) {
            Conversion conversion = toStored(context, profile);
            converted.add(conversion.profile);
            fallback |= conversion.plaintextFallback;
        }
        return new SnapshotConversion(
                new AccessProfileSnapshot(converted, snapshot.activeId()), fallback);
    }

    public static ProfileSettings toPortableSettings(Context context,
                                                      ProfileSettings settings) {
        return toPortableSettings(context, settings, true);
    }

    public static ProfileSettings toPortableSettings(Context context,
                                                      ProfileSettings settings,
                                                      boolean includePasswords) {
        String rawAccess = settings.get(ProfileSettings.KEY_ACCESS_PROFILES);
        if (rawAccess == null) {
            return settings;
        }
        AccessProfileSnapshot stored = AccessProfileSnapshotCodec.decodeStored(rawAccess);
        if (stored == null) {
            return settings;
        }
        AccessProfileSnapshot portable = includePasswords
                ? toPortableSnapshot(context, stored)
                : withoutPasswords(stored);
        Map<String, String> values = new LinkedHashMap<>(settings.values());
        values.put(ProfileSettings.KEY_ACCESS_PROFILES,
                AccessProfileSnapshotCodec.encodePortable(portable));
        return ProfileSettings.from(values);
    }

    /**
     * Mesmo conjunto de perfis de acesso, com as senhas em branco e sem a
     * marca de ilegível: é a forma que o arquivo exportado leva quando o
     * usuário não escolheu incluir as senhas. A pessoa digita a senha de
     * novo depois de importar.
     */
    public static AccessProfileSnapshot withoutPasswords(AccessProfileSnapshot snapshot) {
        if (snapshot == null) {
            return null;
        }
        List<AccessProfile> stripped = new ArrayList<>();
        for (AccessProfile profile : snapshot.profiles()) {
            stripped.add(profile.withDetails(profile.name(), profile.url(),
                    profile.alternativeUrls(), profile.username(), "", false));
        }
        return new AccessProfileSnapshot(stripped, snapshot.activeId());
    }

    public static SettingsConversion toStoredSettings(Context context,
                                                      ProfileSettings settings) {
        String rawAccess = settings.get(ProfileSettings.KEY_ACCESS_PROFILES);
        if (rawAccess == null) {
            return new SettingsConversion(settings, true, false);
        }
        AccessProfileSnapshot portable =
                AccessProfileSnapshotCodec.decodePortable(rawAccess);
        if (portable == null) {
            return new SettingsConversion(settings, false, false);
        }
        SnapshotConversion converted = toStoredSnapshot(context, portable);
        Map<String, String> values = new LinkedHashMap<>(settings.values());
        values.put(ProfileSettings.KEY_ACCESS_PROFILES,
                AccessProfileSnapshotCodec.encodeStored(converted.snapshot));
        return new SettingsConversion(ProfileSettings.from(values), true,
                converted.plaintextFallback);
    }
}
