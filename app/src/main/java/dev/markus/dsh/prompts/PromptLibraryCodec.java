package dev.markus.dsh.prompts;

import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.util.Properties;

/**
 * Texto versionado de um prompt. Usa Properties para preservar acentos,
 * quebras de linha e espaços sem acrescentar dependências.
 */
public final class PromptLibraryCodec {

    private static final String VERSION = "1";
    private static final String KEY_VERSION = "version";
    private static final String KEY_NAME = "name";
    private static final String KEY_TEXT = "text";

    private PromptLibraryCodec() {
    }

    public static String encode(String name, String text) {
        Properties properties = new Properties();
        properties.setProperty(KEY_VERSION, VERSION);
        properties.setProperty(KEY_NAME, PromptLibraryRules.normalizeName(name));
        properties.setProperty(KEY_TEXT, PromptLibraryRules.normalizeText(text));
        StringWriter writer = new StringWriter();
        try {
            properties.store(writer, null);
        } catch (IOException impossible) {
            throw new IllegalStateException(impossible);
        }
        return writer.toString();
    }

    public static PromptItem decode(long id, String encoded) {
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
        String name = PromptLibraryRules.normalizeName(properties.getProperty(KEY_NAME));
        String text = PromptLibraryRules.normalizeText(properties.getProperty(KEY_TEXT));
        if (name.isEmpty() || name.length() > PromptLibraryRules.MAX_NAME_LENGTH
                || text.isEmpty() || text.length() > PromptLibraryRules.MAX_TEXT_LENGTH) {
            return null;
        }
        return new PromptItem(id, name, text);
    }
}
