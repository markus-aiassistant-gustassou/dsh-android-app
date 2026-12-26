package dev.markus.dsh.config;

import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Properties;
import java.util.Set;

/**
 * Texto versionado do conjunto completo de perfis de acesso. Dois modos:
 * {@code stored} (senha no formato guardado no aparelho, cifrada quando o
 * keystore funciona) e {@code portable} (senha legível, só dentro do payload
 * cifrado da exportação). Os modos nunca se misturam na leitura.
 */
public final class AccessProfileSnapshotCodec {

    public static final int MAX_CHARS = 128 * 1024;

    private static final String VERSION = "1";
    private static final String MODE_STORED = "stored";
    private static final String MODE_PORTABLE = "portable";
    private static final String KEY_VERSION = "version";
    private static final String KEY_MODE = "mode";
    private static final String KEY_ACTIVE_ID = "activeId";
    private static final String KEY_COUNT = "count";
    private static final String PROFILE_PREFIX = "profile.";

    private AccessProfileSnapshotCodec() {
    }

    public static String encodeStored(AccessProfileSnapshot snapshot) {
        return encode(snapshot, MODE_STORED);
    }

    public static String encodePortable(AccessProfileSnapshot snapshot) {
        return encode(snapshot, MODE_PORTABLE);
    }

    public static AccessProfileSnapshot decodeStored(String raw) {
        return decode(raw, MODE_STORED);
    }

    public static AccessProfileSnapshot decodePortable(String raw) {
        return decode(raw, MODE_PORTABLE);
    }

    public static boolean isValid(AccessProfileSnapshot snapshot) {
        return decodeStored(encodeStored(snapshot)) != null;
    }

    private static String encode(AccessProfileSnapshot snapshot, String mode) {
        Properties properties = new Properties();
        properties.setProperty(KEY_VERSION, VERSION);
        properties.setProperty(KEY_MODE, mode);
        if (snapshot == null) {
            properties.setProperty(KEY_ACTIVE_ID, "0");
            properties.setProperty(KEY_COUNT, "0");
        } else {
            properties.setProperty(KEY_ACTIVE_ID, String.valueOf(snapshot.activeId()));
            properties.setProperty(KEY_COUNT, String.valueOf(snapshot.profiles().size()));
            for (AccessProfile profile : snapshot.profiles()) {
                properties.setProperty(PROFILE_PREFIX + profile.id(),
                        AccessProfileCodec.encode(profile));
            }
        }
        StringWriter writer = new StringWriter();
        try {
            properties.store(writer, null);
        } catch (IOException impossible) {
            throw new IllegalStateException(impossible);
        }
        return writer.toString();
    }

    private static AccessProfileSnapshot decode(String raw, String expectedMode) {
        if (raw == null || raw.isEmpty() || raw.length() > MAX_CHARS) {
            return null;
        }
        Properties properties = new Properties();
        try {
            properties.load(new StringReader(raw));
        } catch (IOException | IllegalArgumentException invalid) {
            return null;
        }
        if (!VERSION.equals(properties.getProperty(KEY_VERSION))
                || !expectedMode.equals(properties.getProperty(KEY_MODE))) {
            return null;
        }
        long activeId;
        int count;
        try {
            activeId = Long.parseLong(properties.getProperty(KEY_ACTIVE_ID, "").trim());
            count = Integer.parseInt(properties.getProperty(KEY_COUNT, "").trim());
        } catch (NumberFormatException invalid) {
            return null;
        }
        if (activeId <= 0 || count < 1 || count > AccessProfileRules.MAX_PROFILES) {
            return null;
        }
        List<AccessProfile> profiles = new ArrayList<>();
        Set<Long> ids = new HashSet<>();
        for (String key : properties.stringPropertyNames()) {
            if (!key.startsWith(PROFILE_PREFIX)) {
                continue;
            }
            long id;
            try {
                id = Long.parseLong(key.substring(PROFILE_PREFIX.length()));
            } catch (NumberFormatException invalid) {
                return null;
            }
            if (id <= 0 || !ids.add(id)) {
                return null;
            }
            AccessProfile profile = AccessProfileCodec.decode(id,
                    properties.getProperty(key));
            if (profile == null) {
                return null;
            }
            profiles.add(profile);
        }
        if (profiles.size() != count) {
            return null;
        }
        for (int i = 0; i < profiles.size(); i++) {
            for (int j = i + 1; j < profiles.size(); j++) {
                if (profiles.get(i).name().equalsIgnoreCase(profiles.get(j).name())) {
                    return null;
                }
            }
        }
        Collections.sort(profiles, new Comparator<AccessProfile>() {
            @Override
            public int compare(AccessProfile left, AccessProfile right) {
                return Long.compare(left.id(), right.id());
            }
        });
        AccessProfileSnapshot snapshot = new AccessProfileSnapshot(profiles, activeId);
        return snapshot.active() != null ? snapshot : null;
    }
}
