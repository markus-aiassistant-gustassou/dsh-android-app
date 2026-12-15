package dev.markus.dsh.config;

import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;



/**
 * Texto versionado de um perfil. Usa Properties para escapar acentos e
 * caracteres especiais sem acrescentar dependências.
 */
public final class CustomProfileCodec {

    private static final String VERSION = "1";
    private static final String KEY_VERSION = "version";
    private static final String KEY_NAME = "name";
    private static final String SETTING_PREFIX = "setting.";

    private CustomProfileCodec() {
    }

    static String encode(CustomProfile profile) {
        Properties properties = new Properties();
        properties.setProperty(KEY_VERSION, VERSION);
        properties.setProperty(KEY_NAME, profile.name());
        for (Map.Entry<String, String> entry : profile.settings().values().entrySet()) {
            properties.setProperty(SETTING_PREFIX + entry.getKey(), entry.getValue());
        }
        StringWriter writer = new StringWriter();
        try {
            properties.store(writer, null);
        } catch (IOException impossible) {
            throw new IllegalStateException(impossible);
        }
        return writer.toString();
    }

    static CustomProfile decode(long id, String encoded) {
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
        String name = CustomProfileRules.normalizeName(properties.getProperty(KEY_NAME));
        if (name.isEmpty() || name.length() > CustomProfileRules.MAX_NAME_LENGTH) {
            return null;
        }
        Map<String, String> rawValues = new LinkedHashMap<>();
        for (String key : properties.stringPropertyNames()) {
            if (!key.startsWith(SETTING_PREFIX)) {
                continue;
            }
            rawValues.put(key.substring(SETTING_PREFIX.length()),
                    properties.getProperty(key));
        }
        ProfileSettings settings = ProfileSettings.from(rawValues);
        if (settings.isEmpty()) {
            return null;
        }
        return new CustomProfile(id, name, settings);
    }
}
