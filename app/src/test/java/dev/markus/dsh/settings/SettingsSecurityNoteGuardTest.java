package dev.markus.dsh.settings;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * O aviso de desabilitado da página Segurança não pode sugerir que
 * NOTIFY_PRIVATE e SECURITY_WARNINGS dependem de APP_LOCK; cada linha
 * desabilitada nomeia o recurso pai que falta.
 */
public class SettingsSecurityNoteGuardTest {

    private static String readPanel() throws IOException {
        Path path = Paths.get("src/main/java/dev/markus/dsh/settings/SettingsPanel.java");
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/java/dev/markus/dsh/settings/SettingsPanel.java");
        }
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    private static String region(String source, String start, String end) {
        int from = source.indexOf(start);
        int to = source.indexOf(end, from + start.length());
        assertTrue("trecho ausente: " + start, from >= 0);
        assertTrue("fim ausente: " + end, to > from);
        return source.substring(from, to);
    }

    @Test
    public void disabledRowsNameTheMissingParentFeature() throws IOException {
        String panel = readPanel();
        assertTrue(panel.contains("R.string.option_requires_feature"));
        assertTrue(panel.contains("requiresParentText("));
        String rows = region(panel, "void refreshRows()", "void refreshCardState()");
        int first = rows.indexOf("disabledParentText(row.parent)");
        int second = rows.indexOf("disabledParentText(row.parent)", first + 1);
        assertTrue("toggle e escolha usam texto do pai", first >= 0 && second > first);
        assertFalse(rows.contains("holder.summary.setText(R.string.option_requires_parent)"));
        String disabled = region(panel, "private String disabledParentText(",
                "private String requiresParentText(");
        assertTrue(disabled.contains("parent == ModuleId.APP_LOCK && !isDeviceSecure()"));
        assertTrue(disabled.contains("R.string.label_app_lock_unavailable"));
        assertTrue(disabled.contains("return requiresParentText(parent);"));
        String mapping = region(panel, "private int requiredFeatureRes(ModuleId parent)",
                "private String requiresParentText(");
        assertTrue(mapping.contains("ModuleId.APP_LOCK"));
        assertTrue(mapping.contains("R.string.group_lock"));
        assertTrue(mapping.contains("ModuleId.NOTIFICATIONS"));
        assertTrue(mapping.contains("R.string.notify_section"));
        assertTrue(mapping.contains("ModuleId.NOTIFY_BACKGROUND"));
        assertTrue(mapping.contains("R.string.label_notify_background"));
    }

    @Test
    public void securityDisabledNoteOnlyExplainsMissingDeviceCredential() throws IOException {
        String panel = readPanel();
        String state = region(panel, "void refreshCardState()",
                "private void syncMasterToggle(");
        int security = state.indexOf("holder.card.master == ModuleId.APP_LOCK");
        int generic = state.indexOf("} else {", security);
        assertTrue(security >= 0 && generic > security);
        String block = state.substring(security, generic);
        assertTrue(block.contains("if (!secure)"));
        assertTrue(block.contains("R.string.label_app_lock_unavailable"));
        assertFalse("nota global não pode dizer que todo filho exige APP_LOCK",
                block.contains("option_requires_parent"));
        for (String locale : new String[]{
                "values", "values-pt-rBR", "values-es", "values-zh-rCN"}) {
            Path path = Paths.get("src/main/res/" + locale + "/strings.xml");
            if (!Files.exists(path)) {
                path = Paths.get("app/src/main/res/" + locale + "/strings.xml");
            }
            String strings = new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
            assertTrue(locale + " sem option_requires_feature",
                    strings.contains("name=\"option_requires_feature\""));
        }
    }
}
