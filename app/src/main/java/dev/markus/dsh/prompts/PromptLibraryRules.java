package dev.markus.dsh.prompts;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;

/**
 * Regras puras da biblioteca de prompts.
 */
public final class PromptLibraryRules {

    public static final int MAX_PROMPTS = 50;
    public static final int MAX_NAME_LENGTH = 60;
    public static final int MAX_TEXT_LENGTH = 10_000;

    public enum AddError {
        NAME_EMPTY,
        NAME_TOO_LONG,
        TEXT_EMPTY,
        TEXT_TOO_LONG,
        DUPLICATE,
        LIMIT
    }

    private PromptLibraryRules() {
    }

    public static String normalizeName(String raw) {
        return raw == null ? "" : raw.trim();
    }

    public static String normalizeText(String raw) {
        return raw == null ? "" : raw.trim();
    }

    public static AddError addError(String rawName, String rawText,
                                    List<PromptItem> existing) {
        String name = normalizeName(rawName);
        String text = normalizeText(rawText);
        if (name.isEmpty()) {
            return AddError.NAME_EMPTY;
        }
        if (name.length() > MAX_NAME_LENGTH) {
            return AddError.NAME_TOO_LONG;
        }
        if (text.isEmpty()) {
            return AddError.TEXT_EMPTY;
        }
        if (text.length() > MAX_TEXT_LENGTH) {
            return AddError.TEXT_TOO_LONG;
        }
        if (hasName(existing, name)) {
            return AddError.DUPLICATE;
        }
        if (existing != null && existing.size() >= MAX_PROMPTS) {
            return AddError.LIMIT;
        }
        return null;
    }

    public static boolean hasName(List<PromptItem> existing, String rawName) {
        if (existing == null) {
            return false;
        }
        String wanted = nameKey(rawName);
        if (wanted.isEmpty()) {
            return false;
        }
        for (PromptItem prompt : existing) {
            if (prompt != null && wanted.equals(nameKey(prompt.name()))) {
                return true;
            }
        }
        return false;
    }

    private static String nameKey(String raw) {
        String normalized = normalizeName(raw);
        if (normalized.isEmpty()) {
            return "";
        }
        String decomposed = Normalizer.normalize(normalized, Normalizer.Form.NFD);
        String stripped = decomposed.replaceAll("\\p{M}+", "");
        return stripped.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
    }
}
