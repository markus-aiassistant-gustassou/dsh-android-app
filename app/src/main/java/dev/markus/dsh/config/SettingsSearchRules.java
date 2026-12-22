package dev.markus.dsh.config;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;



/**
 * Regra pura da busca em Configurar: normalização sem acentos e
 * correspondência por palavras entre título, resumo e cartão.
 */
public final class SettingsSearchRules {

    private SettingsSearchRules() {
    }

    public static String normalize(String text) {
        if (text == null) {
            return "";
        }
        String decomposed = Normalizer.normalize(text, Normalizer.Form.NFD);
        StringBuilder builder = new StringBuilder(decomposed.length());
        for (int index = 0; index < decomposed.length(); index++) {
            char current = decomposed.charAt(index);
            int type = Character.getType(current);
            if (type == Character.NON_SPACING_MARK
                    || type == Character.COMBINING_SPACING_MARK
                    || type == Character.ENCLOSING_MARK) {
                continue;
            }
            builder.append(current);
        }
        return builder.toString()
                .toLowerCase(Locale.ROOT)
                .trim()
                .replaceAll("\\s+", " ");
    }

    public static String joinFields(String... fields) {
        StringBuilder builder = new StringBuilder();
        if (fields != null) {
            for (String field : fields) {
                if (field == null || field.trim().isEmpty()) {
                    continue;
                }
                if (builder.length() > 0) {
                    builder.append(' ');
                }
                builder.append(field.trim());
            }
        }
        return builder.toString();
    }

    public static boolean matches(String query, String... fields) {
        String normalizedQuery = normalize(query);
        if (normalizedQuery.isEmpty()) {
            return true;
        }
        List<String> haystacks = new ArrayList<>();
        if (fields != null) {
            for (String field : fields) {
                haystacks.add(normalize(field));
            }
        }
        for (String word : normalizedQuery.split(" ")) {
            boolean found = false;
            for (String haystack : haystacks) {
                if (haystack.contains(word)) {
                    found = true;
                    break;
                }
            }
            if (!found) {
                return false;
            }
        }
        return true;
    }
}
