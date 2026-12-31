package dev.markus.dsh.config;

import java.io.IOException;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Properties;

/**
 * Grava Properties sem a linha de data que muda a cada segundo e com as
 * chaves ordenadas. A leitura continua aceitando textos antigos com data.
 */
final class StableProperties {

    private StableProperties() {
    }

    static String store(Properties properties) {
        StringWriter writer = new StringWriter();
        try {
            properties.store(writer, null);
        } catch (IOException impossible) {
            throw new IllegalStateException(impossible);
        }
        String[] lines = writer.toString().split("\\r?\\n");
        List<String> entries = new ArrayList<>();
        for (int index = 1; index < lines.length; index++) {
            if (!lines[index].isEmpty()) {
                entries.add(lines[index]);
            }
        }
        Collections.sort(entries);
        StringBuilder stable = new StringBuilder();
        for (String line : entries) {
            stable.append(line).append('\n');
        }
        return stable.toString();
    }
}
