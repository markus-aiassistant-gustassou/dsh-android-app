package dev.markus.dsh.web;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.Test;
import static org.junit.Assert.assertTrue;





public class CompatScriptTest {

    private static String script() throws IOException {
        Path path = Paths.get("src/main/res/raw/compat.js");
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/res/raw/compat.js");
        }
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    @Test
    public void definesOnlyMissingFunctions() throws IOException {
        String script = script();
        assertTrue(script.contains("typeof crypto.randomUUID !== 'function'"));
        assertTrue(script.contains("typeof AbortSignal.any !== 'function'"));
        assertTrue(script.contains("__dshCompatInstalled"));
        assertTrue(script.contains("getRandomValues"));
    }
}
