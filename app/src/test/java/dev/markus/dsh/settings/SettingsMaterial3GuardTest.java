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
 * Guardas do Lote 1 da modernizacao visual: interruptores Material, escolhas
 * em dialogo, formularios com TextInputLayout e progresso Material.
 */
public class SettingsMaterial3GuardTest {

    private static String read(String relative) throws IOException {
        Path path = Paths.get("src/main/" + relative);
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/" + relative);
        }
        assertTrue("arquivo ausente: " + relative, Files.exists(path));
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    private static String region(String source, String start, String end) {
        int from = source.indexOf(start);
        assertTrue("marcador ausente: " + start, from >= 0);
        int to = source.indexOf(end, from + start.length());
        assertTrue("fim ausente: " + end, to > from);
        return source.substring(from, to);
    }

    @Test
    public void materialSwitchesReplaceFrameworkSwitchInSettings() throws IOException {
        String toggle = read("res/layout/item_setting_toggle.xml");
        String section = read("res/layout/item_setting_section.xml");
        String header = read("res/layout/item_setting_page_header.xml");
        for (String layout : new String[]{toggle, section, header}) {
            assertTrue(layout.contains(
                    "com.google.android.material.materialswitch.MaterialSwitch"));
            assertFalse(layout.contains("<Switch"));
            assertFalse(layout.contains("UseSwitchCompatOrMaterialXml"));
        }
        String panel = read("java/dev/markus/dsh/settings/SettingsPanel.java");
        assertTrue(panel.contains("import com.google.android.material.materialswitch.MaterialSwitch;"));
        assertFalse(panel.contains("import android.widget.Switch;"));
        assertFalse(panel.contains("UseSwitchCompatOrMaterialCode"));
        assertTrue(panel.contains("setSaveEnabled(false)"));
        assertTrue(panel.contains("setLabelFor("));
        assertTrue(panel.contains("pendingStepUp = new StepUpPrompt("));
        assertTrue(panel.contains("private void confirmDisable(final MaterialSwitch"));
    }

    @Test
    public void choicesUseClickableRowAndMaterialDialog() throws IOException {
        String choice = read("res/layout/item_setting_choice.xml");
        assertTrue(choice.contains("@+id/settingChoiceRow"));
        assertTrue(choice.contains("@+id/settingChoiceValue"));
        assertTrue(choice.contains("?attr/selectableItemBackground"));
        assertFalse(choice.contains("Spinner"));
        assertFalse(choice.contains("settingSpinner"));
        String panel = read("java/dev/markus/dsh/settings/SettingsPanel.java");
        assertFalse(panel.contains("import android.widget.Spinner;"));
        assertFalse(panel.contains("spinner.post("));
        assertTrue(panel.contains("private AlertDialog activeChoiceDialog;"));
        assertTrue(panel.contains("dismissChoiceDialog()"));
        assertTrue(panel.contains("new MaterialAlertDialogBuilder(activity)"));
        assertTrue(panel.contains(".setSingleChoiceItems("));
        String apply = region(panel, "private void applyChoice(",
                "void updateNotifyUi()");
        assertTrue(apply.contains("SettingsCatalog.CHOICE_ACCENT"));
        assertTrue(apply.contains("AppConfig.setAccentColor("));
        assertTrue(apply.contains("listener.onAccentChanged()"));
        String refresh = region(panel, "void refreshRows()",
                "void refreshCardState()");
        assertTrue(refresh.contains("holder.choiceRow.setEnabled(parentOn)"));
        assertTrue(refresh.contains("holder.choiceRow.setAlpha("));
        assertTrue(refresh.contains("refreshChoiceValue(holder)"));
        String shutdown = region(panel, "void shutdown()", "private void applyModuleChange(");
        assertTrue(shutdown.contains("dismissChoiceDialog()"));
    }

    @Test
    public void formsUseMaterialInputsAndButtons() throws IOException {
        for (String file : new String[]{
                "res/layout/activity_credentials.xml",
                "res/layout/activity_access_profile_editor.xml"}) {
            String layout = read(file);
            assertTrue(file + " sem TextInputLayout", layout.contains("TextInputLayout"));
            assertTrue(file + " sem TextInputEditText", layout.contains("TextInputEditText"));
            assertTrue(file + " sem password_toggle", layout.contains("password_toggle"));
            assertFalse(file + " ainda usa EditText legado", layout.contains("<EditText"));
            assertFalse(file + " ainda usa Button legado", layout.contains("<Button"));
            assertTrue(file + " sem MaterialButton", layout.contains(
                    "com.google.android.material.button.MaterialButton"));
        }
        String credentials = read("res/layout/activity_credentials.xml");
        for (String id : new String[]{"fieldUrl", "fieldUser", "fieldPass", "btnTest", "btnSave"}) {
            assertTrue("id ausente: " + id, credentials.contains("android:id=\"@+id/" + id + "\""));
        }
        assertTrue(credentials.contains("placeholderText=\"@string/hint_url\""));
        assertTrue(credentials.contains("Widget.Material3.Button.OutlinedButton"));
        assertTrue(credentials.contains("Widget.Material3.Button\""));
        String editor = read("res/layout/activity_access_profile_editor.xml");
        for (String id : new String[]{"fieldProfileName", "fieldUrl", "fieldAlternatives",
                "fieldUser", "fieldPass", "btnTest", "btnSave"}) {
            assertTrue("id ausente: " + id, editor.contains("android:id=\"@+id/" + id + "\""));
        }
        assertTrue(editor.contains("helperText=\"@string/addresses_help\""));
        String profiles = read("res/layout/activity_access_profiles.xml");
        assertTrue(profiles.contains("@+id/btnAddAccessProfile"));
        assertTrue(profiles.contains("MaterialButton"));
        String row = read("res/layout/item_access_profile.xml");
        assertTrue(row.contains("@+id/accessProfileOptions"));
        assertTrue(row.contains("com.google.android.material.button.MaterialButton"));
        assertFalse(row.contains("<Button"));
        String diagnostics = read("res/layout/activity_diagnostics.xml");
        assertTrue(diagnostics.contains("@+id/btnDiagnosticsTest"));
        assertTrue(diagnostics.contains("@+id/btnDiagnosticsCopy"));
        assertTrue(diagnostics.contains("MaterialButton"));
        assertFalse(diagnostics.contains("<Button"));
        for (String file : new String[]{
                "res/layout/dialog_access_profile_name.xml",
                "res/layout/dialog_profile_name.xml",
                "res/layout/dialog_addresses.xml"}) {
            String layout = read(file);
            assertTrue(file + " sem TextInputLayout", layout.contains("TextInputLayout"));
            assertFalse(file + " ainda usa EditText legado", layout.contains("<EditText"));
        }
        String proof = read("res/layout/dialog_update_progress.xml");
        assertTrue(proof.contains(
                "com.google.android.material.progressindicator.LinearProgressIndicator"));
        assertTrue(proof.contains("@+id/updateProgressBar"));
        assertTrue(proof.contains("app:trackThickness="));
        assertFalse(proof.contains("<ProgressBar"));
        String flow = read("java/dev/markus/dsh/updates/UpdateFlow.java");
        assertTrue(flow.contains("import com.google.android.material.progressindicator.LinearProgressIndicator;"));
        assertTrue(flow.contains("private LinearProgressIndicator updateProgressBar;"));
        assertFalse(flow.contains("android.widget.ProgressBar"));
        assertTrue(flow.contains("setIndeterminate("));
        assertTrue(flow.contains("setProgress("));
    }
}
