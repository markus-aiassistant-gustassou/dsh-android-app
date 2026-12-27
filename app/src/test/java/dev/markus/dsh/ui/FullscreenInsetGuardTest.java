package dev.markus.dsh.ui;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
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
    public void fullscreenBranchDoesNotPadAnyEdgeForCutoutExceptBottom() throws IOException {
        String source = javaSource("FullscreenController.java");
        int enabledStart = source.indexOf("if (enabled) {");
        int elseStart = source.indexOf("} else {", enabledStart);
        assertTrue(enabledStart >= 0 && elseStart > enabledStart);
        String enabledBranch = source.substring(enabledStart, elseStart);
        // Em paisagem o furo da câmera fica numa lateral; padding lateral
        // vira uma faixa vazia de ponta a ponta (relato do Xiaomi 14T).
        assertTrue(enabledBranch.contains("left = 0;"));
        assertTrue(enabledBranch.contains("top = 0;"));
        assertTrue(enabledBranch.contains("right = 0;"));
        assertFalse(enabledBranch.contains("cutout.left"));
        assertFalse(enabledBranch.contains("cutout.top"));
        assertFalse(enabledBranch.contains("cutout.right"));
        assertTrue(enabledBranch.contains("bottom = Math.max(cutout.bottom, ime.bottom);"));
        assertTrue(enabledBranch.contains("0, 0, 0, cutout.bottom"));
    }

    @Test
    public void nonFullscreenBottomIncludesCutoutAndIme() throws IOException {
        String source = javaSource("FullscreenController.java");
        int enabledStart = source.indexOf("if (enabled) {");
        int elseStart = source.indexOf("} else {", enabledStart);
        int branchEnd = source.indexOf("view.setPadding", elseStart);
        assertTrue(enabledStart >= 0 && elseStart > enabledStart && branchEnd > elseStart);
        String normalBranch = source.substring(elseStart, branchEnd);
        assertTrue(normalBranch.contains(
                "bottom = Math.max(Math.max(systemBars.bottom, cutout.bottom), ime.bottom);"));
        assertTrue(source.contains("Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM"));
        assertTrue(source.contains("WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS"));
    }

    @Test
    public void themeSystemBarsUsesCutoutBottomAndAlwaysModeOnApi35Plus() throws IOException {
        String source = javaSource("ThemeUtil.java");
        assertTrue(source.contains(
                "int paddingBottom = Math.max(Math.max(systemBars.bottom, cutout.bottom), ime.bottom);"));
        assertTrue(source.contains("Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM"));
        assertTrue(source.contains("WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS"));
        assertFalse(source.contains("int paddingBottom = Math.max(systemBars.bottom, ime.bottom);"));
    }
}
