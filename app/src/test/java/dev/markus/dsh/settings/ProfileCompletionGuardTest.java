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
 * Guardas dos perfis completos: captura e aplicação de todos os campos,
 * confirmações antes de aplicar, exportação cifrada com senha e barra
 * lateral acompanhando barHidden e a posição flutuante.
 */
public class ProfileCompletionGuardTest {

    private static String read(String relative) throws IOException {
        Path path = Paths.get("src/main/" + relative);
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/" + relative);
        }
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    private static String region(String source, String start, String end) {
        int from = source.indexOf(start);
        int to = source.indexOf(end, from);
        assertTrue("marcador ausente: " + start, from >= 0);
        assertTrue("fim ausente: " + end, to > from);
        return source.substring(from, to);
    }

    @Test
    public void captureAndApplyCoverEveryNewField() throws IOException {
        String profiles = read("java/dev/markus/dsh/config/AppProfiles.java");
        String capture = region(profiles, "public static ProfileSettings capture(",
                "public static ApplyResult apply(");
        for (String key : new String[]{"KEY_LOCK_TIMEOUT", "KEY_BAR_HIDDEN",
                "KEY_FLOATING_BAR_X", "KEY_FLOATING_BAR_Y", "KEY_ACCESS_PROFILES"}) {
            assertTrue("capture sem " + key, capture.contains(key));
        }
        assertTrue(capture.contains("AccessProfileStore.snapshot(context)"));
        String apply = region(profiles, "public static ApplyResult apply(",
                "static boolean isValid(");
        assertTrue(apply.contains("AccessProfileStore.replaceAll(context, novo)"));
        assertTrue(apply.contains("AccessProfileRules.connectionChanged("));
        assertTrue(profiles.contains("AppConfig.setLockTimeout(context, number)"));
        assertTrue(profiles.contains("AppConfig.setBarHidden(context, hidden)"));
        assertTrue(profiles.contains("AppConfig.setFloatingBarCenterRatios(context,"));
    }

    @Test
    public void setupConfirmsReplaceAndSecurityBeforeApplying() throws IOException {
        String setup = read("java/dev/markus/dsh/settings/SetupActivity.java");
        String apply = region(setup, "private void applySettingsProfile(",
                "private void onModuleChanged(");
        assertTrue(apply.contains("ProfileApplyRules.replacesExistingAccessProfiles("));
        assertTrue(apply.contains("ProfileApplyRules.requiresSecurityConfirmation("));
        assertTrue(apply.contains("new StepUpPrompt(this,"));
        assertTrue(region(setup, "protected void onDestroy()",
                "private static void dismissDialog(")
                .contains("pendingProfileStepUp.cancel();"));
        assertTrue(apply.contains("MainActivityRef.reloadActiveAccess(result.clearCookies)"));
        assertTrue(apply.contains("applyModuleSideEffects(this, module,"));
        assertTrue(apply.contains("AppProfiles.ApplyResult result = AppProfiles.apply("));
    }

    @Test
    public void exportImportUsePasswordAndNeverLogSecrets() throws IOException {
        String section = read("java/dev/markus/dsh/settings/ProfileSection.java");
        assertTrue(section.contains("showExportPasswordDialog(data.getData())"));
        assertTrue(section.contains("ProfileExportCodec.encrypt(plain, password)"));
        assertTrue(section.contains("ProfileExportCodec.isEncrypted(raw)"));
        assertTrue(section.contains("ProfileExportCodec.decrypt(raw, password)"));
        assertTrue(section.contains("CustomProfileBundleCodec.decodePortable(plain)"));
        assertTrue(section.contains("ProfileCredentialTransfer.toStoredSettings("));
        assertTrue(section.contains("AppModules.isEnabled(activity,"));
        assertTrue(section.contains("ModuleId.EXPORT_PROFILE_PASSWORDS"));
        assertTrue(section.contains("profile_export_password_message_without_passwords"));
        assertTrue(section.contains("? R.string.profile_export_password_message\n"));
        assertTrue(section.contains(
                ": R.string.profile_export_password_message_without_passwords"));
        String export = region(section,
                "private void exportTo(Uri uri, char[] password, boolean includePasswords)",
                "private void importFrom(Uri uri)");
        assertTrue(export.indexOf("CustomProfileStore.loadAll(activity)")
                < export.indexOf("ioExecutor.execute("));
        assertTrue(export.contains("toPortableSettings("));
        assertTrue(export.contains("includePasswords"));
        assertTrue(export.contains("profile.settings(), includePasswords"));
        assertTrue(section.contains("Arrays.fill(password,"));
        assertTrue(section.contains("importGeneration++"));
        for (String line : section.split("\n")) {
            if (line.contains("Log.")) {
                String lower = line.toLowerCase();
                assertFalse("log com segredo: " + line,
                        lower.contains("password") || lower.contains("senha")
                                || lower.contains("storedpassword"));
            }
        }
        String transfer = read("java/dev/markus/dsh/config/ProfileCredentialTransfer.java");
        assertTrue(transfer.contains("CredentialCipher.decrypt(context, stored)"));
        assertTrue(transfer.contains("CredentialCipher.encryptWithStatus(context, plain)"));
        assertFalse(transfer.contains("Log."));
    }

    @Test
    public void sidebarRefreshFollowsBarHiddenAndFloatingRatios() throws IOException {
        String sidebar = read("java/dev/markus/dsh/sidebar/SideBarController.java");
        String refresh = region(sidebar, "public void refresh()",
                "public void relayout()");
        assertTrue(refresh.contains("AppConfig.isBarHidden(activity)"));
        assertTrue(refresh.contains("floatingRatioChanged"));
        assertTrue(refresh.contains("appliedFloatingXRatio = AppConfig.floatingBarCenterXRatio(activity)"));
        assertTrue(refresh.contains("floatingCollapsed = newBarHidden"));
    }

    @Test
    public void mainRefReloadsActiveAccessOnUiThread() throws IOException {
        String ref = read("java/dev/markus/dsh/main/MainActivityRef.java");
        assertTrue(ref.contains("public static void reloadActiveAccess(boolean clearCookies)"));
        assertTrue(ref.contains("activity.reloadActiveAccessFromSettings(clearCookies)"));
        String main = read("java/dev/markus/dsh/main/MainActivity.java");
        assertTrue(main.contains("void reloadActiveAccessFromSettings(boolean clearCookies)"));
        assertTrue(main.contains("AccessProfileRules.connectionChanged(current, target)"));
    }
}
