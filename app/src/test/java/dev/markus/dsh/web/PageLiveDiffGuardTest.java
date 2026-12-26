package dev.markus.dsh.web;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.Test;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Guarda do diff completo da aplicação ao vivo do Lote 2.
 */
public class PageLiveDiffGuardTest {

    private static String javaSource(String name) throws IOException {
        Path path = Paths.get("src/main/java/dev/markus/dsh/web/" + name);
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/java/dev/markus/dsh/web/" + name);
        }
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    private static int count(String source, String needle) {
        int total = 0;
        int from = 0;
        while (true) {
            int at = source.indexOf(needle, from);
            if (at < 0) {
                return total;
            }
            total++;
            from = at + needle.length();
        }
    }

    @Test
    public void applyLiveComparesEveryPageStateField() throws IOException {
        String features = javaSource("PageFeatures.java");
        int from = features.indexOf("public PageState applyLive");
        assertTrue(from >= 0);
        String live = features.substring(from);
        String[] fields = {"muted", "haptic", "touchMode", "textSize", "mobileShell",
                "enterNewline", "keyboardOpen", "voice", "compat", "nativeDownload"};
        for (String field : fields) {
            assertTrue(field + " sem comparação no diff",
                    live.contains("state." + field + " != last." + field));
        }
        assertTrue(live.contains("last == null"));
    }

    @Test
    public void styleHelpersFallBackWhenHeadIsMissing() throws IOException {
        String scripts = javaSource("PageScripts.java");
        int fallbacks = count(scripts,
                "(document.head||document.documentElement).appendChild(s)");
        assertTrue("helpers com fallback: " + fallbacks, fallbacks >= 5);
        assertFalse(scripts.contains("document.head.appendChild(s)"));
    }

    @Test
    public void textSizeSkipsEmptyStyleTag() throws IOException {
        String scripts = javaSource("PageScripts.java");
        int from = scripts.indexOf("public void applyTextSize");
        assertTrue(from >= 0);
        String body = scripts.substring(from, scripts.indexOf("insertShareText", from));
        assertTrue(body.contains("css.isEmpty()"));
        assertTrue(body.indexOf("css.isEmpty()")
                < body.indexOf("createElement('style')"));
    }
}
