package dev.markus.dsh.ui;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import org.junit.Test;

import static org.junit.Assert.assertTrue;

public class FullscreenInsetGuardTest {

    private static String javaSource(String name) throws IOException {
        Path path = Paths.get("src/main/java/dev/markus/dsh/ui/" + name);
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/java/dev/markus/dsh/ui/" + name);
        }
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    @Test
    public void fullscreenBranchDoesNotPadTopForCutout() throws IOException {
        String source = javaSource("FullscreenController.java");
        int enabledStart = source.indexOf("if (enabled) {");
        int elseStart = source.indexOf("} else {", enabledStart);
        assertTrue(enabledStart >= 0 && elseStart > enabledStart);
        String enabledBranch = source.substring(enabledStart, elseStart);
        assertTrue(enabledBranch.contains("top = 0;"));
        assertTrue(!enabledBranch.contains("top = cutout.top;"));
        assertTrue(enabledBranch.contains("cutout.left, 0, cutout.right, cutout.bottom"));
    }
}
