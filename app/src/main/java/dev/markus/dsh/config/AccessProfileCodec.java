package dev.markus.dsh.config;

import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.util.Properties;
import dev.markus.dsh.connection.ServerAddresses;
import dev.markus.dsh.connection.UrlRules;

/**
 * Texto versionado de um perfil de acesso, no mesmo padrão do codec dos
 * perfis de aparência. A senha já vai cifrada; este codec nunca a decifra.
 */
public final class AccessProfileCodec {

    private static final String VERSION = "1";
    private static final String KEY_VERSION = "version";
    private static final String KEY_NAME = "name";
    private static final String KEY_URL = "url";
    private static final String KEY_ALTERNATIVES = "alternatives";
    private static final String KEY_USER = "user";
    private static final String KEY_PASS = "pass";
    private static final String KEY_PASS_UNREADABLE = "passUnreadable";

    private AccessProfileCodec() {
    }

    static String encode(AccessProfile profile) {
        Properties properties = new Properties();
        properties.setProperty(KEY_VERSION, VERSION);
        properties.setProperty(KEY_NAME, AccessProfileRules.normalizeName(profile.name()));
        properties.setProperty(KEY_URL, UrlRules.normalize(profile.url()));
        properties.setProperty(KEY_ALTERNATIVES,
                ServerAddresses.join(profile.alternativeUrls()));
        properties.setProperty(KEY_USER, profile.username());
        properties.setProperty(KEY_PASS, profile.storedPassword());
        properties.setProperty(KEY_PASS_UNREADABLE,
                Boolean.toString(profile.passwordUnreadable()));
        StringWriter writer = new StringWriter();
        try {
            properties.store(writer, null);
        } catch (IOException impossible) {
            throw new IllegalStateException(impossible);
        }
        return writer.toString();
    }

    static AccessProfile decode(long id, String encoded) {
        if (id <= 0 || encoded == null || encoded.isEmpty()) {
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
        String name = AccessProfileRules.normalizeName(properties.getProperty(KEY_NAME));
        if (name.isEmpty() || name.length() > AccessProfileRules.MAX_NAME_LENGTH) {
            return null;
        }
        String url = UrlRules.normalize(properties.getProperty(KEY_URL));
        if (UrlRules.validate(url) != null) {
            return null;
        }
        String alternatives = properties.getProperty(KEY_ALTERNATIVES);
        String user = properties.getProperty(KEY_USER, "");
        String pass = properties.getProperty(KEY_PASS, "");
        boolean unreadable = Boolean.parseBoolean(
                properties.getProperty(KEY_PASS_UNREADABLE, "false"));
        return new AccessProfile(id, name, url,
                ServerAddresses.parseStored(alternatives), user, pass, unreadable);
    }
}
