package dev.markus.dsh.config;

import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Properties;

/**
 * Formato versionado para exportar e importar uma lista de perfis em texto.
 * Usa Properties e reaproveita o codec de um perfil, sem incluir credenciais,
 * endereços ou senhas.
 */
public final class CustomProfileBundleCodec {

    public static final int MAX_BUNDLE_CHARS = 512 * 1024;
    private static final String VERSION = "1";
    private static final String KEY_VERSION = "version";
    private static final String KEY_COUNT = "count";
    private static final String PROFILE_PREFIX = "profile.";

    public static final class Decoded {
        public final List<CustomProfile> profiles;
        public final int ignored;

        Decoded(List<CustomProfile> profiles, int ignored) {
            this.profiles = Collections.unmodifiableList(profiles);
            this.ignored = ignored;
        }
    }

    private CustomProfileBundleCodec() {
    }

    public static String encode(List<CustomProfile> profiles) {
        List<CustomProfile> source = profiles == null
                ? Collections.emptyList() : profiles;
        Properties bundle = new Properties();
        bundle.setProperty(KEY_VERSION, VERSION);
        bundle.setProperty(KEY_COUNT, String.valueOf(source.size()));
        for (int index = 0; index < source.size(); index++) {
            bundle.setProperty(PROFILE_PREFIX + index,
                    CustomProfileCodec.encode(source.get(index)));
        }
        StringWriter writer = new StringWriter();
        try {
            bundle.store(writer, null);
        } catch (IOException impossible) {
            throw new IllegalStateException(impossible);
        }
        return writer.toString();
    }

    public static Decoded decode(String raw) {
        if (raw == null || raw.isEmpty() || raw.length() > MAX_BUNDLE_CHARS) {
            return null;
        }
        Properties bundle = new Properties();
        try {
            bundle.load(new StringReader(raw));
        } catch (IOException | IllegalArgumentException invalid) {
            return null;
        }
        if (!VERSION.equals(bundle.getProperty(KEY_VERSION))) {
            return null;
        }
        int count;
        try {
            count = Integer.parseInt(bundle.getProperty(KEY_COUNT, "").trim());
        } catch (NumberFormatException invalid) {
            return null;
        }
        if (count < 0 || count > CustomProfileRules.MAX_PROFILES) {
            return null;
        }
        List<CustomProfile> profiles = new ArrayList<>();
        int ignored = 0;
        for (int index = 0; index < count; index++) {
            String encoded = bundle.getProperty(PROFILE_PREFIX + index);
            CustomProfile profile = encoded == null
                    ? null : CustomProfileCodec.decode(index + 1L, encoded);
            if (profile == null) {
                ignored++;
            } else {
                profiles.add(profile);
            }
        }
        return new Decoded(profiles, ignored);
    }
}
