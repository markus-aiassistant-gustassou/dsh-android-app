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
 * Guardas da última leva da revisão: ciclo de vida de configurações, perfis,
 * credenciais, notificações e atualizações.
 */
public class SettingsFinalReviewGuardTest {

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
    public void stepUpPromptCanceledWhenSettingsScreensDestroy() throws IOException {
        String panel = read("java/dev/markus/dsh/settings/SettingsPanel.java");
        String confirm = region(panel, "private void confirmDisable(",
                "private void applyModuleChange(");
        assertTrue(confirm.contains("pendingStepUp = new StepUpPrompt("));
        assertTrue(confirm.contains("pendingStepUp.start();"));
        assertTrue(region(panel, "void shutdown()", "private void applyModuleChange(")
                .contains("pendingStepUp.cancel()"));
        for (String screen : new String[]{"SetupActivity.java", "SettingsDetailActivity.java"}) {
            String source = read("java/dev/markus/dsh/settings/" + screen);
            assertTrue(screen, region(source, "protected void onDestroy()",
                    "protected void onActivityResult(").contains("settingsPanel.shutdown()"));
        }
    }

    @Test
    public void profileImportValidatesThemeAndAnimationRange() throws IOException {
        String profiles = read("java/dev/markus/dsh/config/AppProfiles.java");
        String apply = region(profiles, "private static void applyOption(",
                "private static Boolean parseBoolean(");
        assertTrue(apply.contains("AppConfig.THEME_SYSTEM"));
        assertTrue(apply.contains("AppConfig.THEME_DARK"));
        assertTrue(apply.contains("SettingOptions.durationFor("));
    }

    @Test
    public void credentialMigrationUsesCommitBeforeMarkingDone() throws IOException {
        String config = read("java/dev/markus/dsh/config/AppConfig.java");
        String migration = region(config, "private static void ensureCredentialsMigrated(",
                "private static String credString(");
        assertTrue(migration.contains("remove.commit()"));
        assertFalse(migration.contains("remove.apply()"));
    }

    @Test
    public void diagnosticsReportHidesUserInfo() throws IOException {
        String diagnostics = read("java/dev/markus/dsh/diagnostics/DiagnosticsActivity.java");
        String report = region(diagnostics, "String primary = AppConfig.url(this);",
                "builder.append(getString(R.string.diagnostics_report_password_storage,");
        assertTrue(report.contains("UrlRules.redactUserInfo("));
    }

    @Test
    public void detailScreenRecreatesWhenDarkModeChanged() throws IOException {
        String detail = read("java/dev/markus/dsh/settings/SettingsDetailActivity.java");
        String resume = region(detail, "protected void onResume()", "protected void onSaveInstanceState(");
        assertTrue(resume.contains("ThemeUtil.isDark(this) != appliedDark"));
        assertTrue(resume.contains("DshApp.recreate(this)"));
    }

    @Test
    public void rootActionSearchFiltersEachButton() throws IOException {
        String setup = read("java/dev/markus/dsh/settings/SetupActivity.java");
        String search = region(setup, "private void applySettingsSearch(",
                "private int topInScroll(");
        assertTrue(search.contains("btnRootCheckUpdate"));
        assertTrue(search.contains("btnRootChangelog"));
        assertTrue(search.contains("btnRootResetDefaults"));
        assertTrue(search.contains("SettingsSearchRules.matches("));
    }

    @Test
    public void profilePopupDismissedAndExportSnapshotTakenOnUiThread() throws IOException {
        String section = read("java/dev/markus/dsh/settings/ProfileSection.java");
        assertTrue(section.contains("private PopupMenu activePopup;"));
        assertTrue(region(section, "void shutdown()", "void showSaveDialog()")
                .contains("activePopup.dismiss()"));
        String export = region(section, "private void exportTo(Uri uri, char[] password, boolean includePasswords)", "private void importFrom(Uri uri)");
        assertTrue(export.indexOf("CustomProfileStore.loadAll(activity)")
                < export.indexOf("ioExecutor.execute("));
        assertTrue(export.contains("ProfileCredentialTransfer.toPortableSettings("));
        assertTrue(export.contains("includePasswords"));
        assertTrue(export.contains("profile.settings(), includePasswords"));
        assertTrue(export.contains("ProfileExportCodec.encrypt("));
    }

    @Test
    public void profileOptionsPopupUsesMenuPopupStyle() throws IOException {
        String section = read("java/dev/markus/dsh/settings/ProfileSection.java");
        String options = region(section, "private void showProfileOptions(",
                "private void confirmUpdateProfile(");
        assertTrue(options.contains("new ContextThemeWrapper(activity"));
        assertTrue(options.contains("R.style.ThemeOverlay_Dsh_ProfilePopupMenu"));
        assertTrue(options.contains("ForegroundColorSpan"));
        assertTrue(options.contains("PROFILE_MENU_DELETE"));
        String themes = read("res/values/themes.xml");
        assertTrue(themes.contains("ThemeOverlay.Dsh.ProfilePopupMenu"));
        assertTrue(themes.contains("Widget.Dsh.ProfilePopupMenu"));
        assertTrue(themes.contains("@drawable/bg_profile_options_popup"));
        String popup = read("res/drawable/bg_profile_options_popup.xml");
        assertTrue(popup.contains("?attr/colorSurface"));
        assertTrue(popup.contains("16dp"));
    }

    @Test
    public void cancelPendingCheckKeepsFailureBackoff() throws IOException {
        String manager = read("java/dev/markus/dsh/updates/UpdateNoticeManager.java");
        String cancel = region(manager, "public static void cancelPendingCheck()",
                "public static void cancelScheduledCheck()");
        assertFalse(cancel.contains("lastAttemptMs = 0L;"));
    }

    @Test
    public void manualCheckKeepsTimerAndPostsAndroidNotification() throws IOException {
        String flow = read("java/dev/markus/dsh/updates/UpdateFlow.java");
        String check = region(flow, "public void checkForUpdates()",
                "public void showAvailableUpdate(");
        assertFalse(check.contains("UpdateNoticeManager.cancelPendingCheck()"));
        assertTrue(check.contains("UpdateNoticeManager.cancelInFlightCheck()"));
        assertTrue(check.contains("UpdateNoticeManager.syncUpdateNotification(activity)"));
        String manager = read("java/dev/markus/dsh/updates/UpdateNoticeManager.java");
        assertTrue(region(manager, "public static void cancelInFlightCheck()",
                "public static void cancelScheduledCheck()")
                .contains("MAIN.removeCallbacks(PERIODIC_CHECK)") == false);
    }

    @Test
    public void visibilityAndActionModulesRefreshExistingAlerts() throws IOException {
        String setup = read("java/dev/markus/dsh/settings/SetupActivity.java");
        String effects = region(setup, "static void applyModuleSideEffects(", "private void onOptionChanged()");
        assertTrue(effects.contains("ModuleId.NOTIFY_PRIVATE"));
        assertTrue(effects.contains("ModuleId.LOCK_HIDE_NOTIFICATION_ACTIONS"));
        assertTrue(effects.contains("NotificationCenter.refreshVisibleAlerts(context)"));
        assertTrue(effects.indexOf("NotifyService.refresh(context);")
                < effects.indexOf("NotificationCenter.cancelAll(context);"));
    }

    @Test
    public void wifiLockFailureKeepsWakeLockAndIsIsolated() throws IOException {
        String service = read("java/dev/markus/dsh/notifications/NotifyService.java");
        String locks = region(service, "private void updateLocks()", "private void releaseLocks()");
        assertTrue(locks.contains("try {"));
        int tryAt = locks.indexOf("try {");
        String wifiCatch = locks.substring(locks.indexOf("catch (RuntimeException", tryAt));
        assertTrue(wifiCatch.contains("wifiLock = null;"));
        assertFalse(wifiCatch.contains("releaseLocks()"));
    }

    @Test
    public void tileListeningStateRequestedWhenSessionOrServiceChanges() throws IOException {
        String tile = read("java/dev/markus/dsh/integrations/DshTileService.java");
        assertTrue(tile.contains("requestListeningState("));
        String center = read("java/dev/markus/dsh/notifications/NotificationCenter.java");
        assertTrue(region(center, "public static void setSessionActive(",
                "public static boolean isSessionActive(").contains("DshTileService.refresh("));
    }

    @Test
    public void tappingCurrentProfileDoesNotReapplyIt() throws IOException {
        String section = read("java/dev/markus/dsh/settings/ProfileSection.java");
        String apply = region(section, "private void applyCustomProfile(long id)",
                "private void showRenameProfileDialog(");
        int current = apply.indexOf("currentMatched.id() == profile.id()");
        int back = apply.indexOf("return;", current);
        assertTrue("ramo do perfil atual ausente", current >= 0 && back > current);
        assertTrue("o rádio precisa ser remarcado antes de sair",
                apply.substring(current, back).contains("refresh();"));
    }

    @Test
    public void corruptLegacyImportShowsFailureInsteadOfZeroCounts() throws IOException {
        String section = read("java/dev/markus/dsh/settings/ProfileSection.java");
        String finish = region(section, "private void finishImport(CustomProfileBundleCodec.Decoded decoded)",
                "private void finishImport(List<CustomProfile> importedProfiles,");
        assertTrue(finish.contains("R.string.profile_import_failed"));
        assertFalse(finish.contains("new ArrayList<>()"));
    }

    @Test
    public void diagnosticsClearsStaleTestLineOnResumeAndGuardsCopy() throws IOException {
        String diag = read("java/dev/markus/dsh/diagnostics/DiagnosticsActivity.java");
        String resume = region(diag, "protected void onResume()",
                "protected void onActivityResult(");
        assertTrue(resume.contains("testLine = \"\""));
        String test = region(diag, "private void testConnection()",
                "protected void onDestroy()");
        assertTrue(test.contains("copyButton.setEnabled(false)"));
        assertTrue(test.contains("copyButton.setEnabled(true)"));
    }

    @Test
    public void unreadablePasswordWritesFlagOnlyWhenItChanges() throws IOException {
        String config = read("java/dev/markus/dsh/config/AppConfig.java");
        String pass = region(config, "public static String passUncached(Context context)",
                "public static boolean hasPasswordError(Context context)");
        assertTrue(pass.contains("if (!credBool(context, KEY_PASS_UNREADABLE, false))"));
    }

    @Test
    public void updateDownloaderCallbacksCheckCancellation() throws IOException {
        String downloader = read("java/dev/markus/dsh/updates/UpdateDownloader.java");
        assertTrue(downloader.contains("main.post(() -> {"));
        assertTrue(downloader.contains("if (task.isCancelled()) return;"));
    }

    @Test
    public void resetDefaultsAsksForSecurityConfirmationWhenGuardIsOn()
            throws IOException {
        String setup = read("java/dev/markus/dsh/settings/SetupActivity.java");
        String dialog = region(setup, "private void confirmReset()",
                "private void confirmResetSecurity()");
        assertFalse("o diálogo não pode resetar direto",
                dialog.contains("restoreDefaults()"));
        assertTrue(dialog.contains("confirmResetSecurity()"));
        String confirm = region(setup, "private void confirmResetSecurity()",
                "private void restoreDefaults()");
        assertTrue(confirm.contains("requiresResetSecurityConfirmation("));
        assertTrue(confirm.contains("new StepUpPrompt("));
        assertTrue(confirm.contains("restoreDefaults();"));
        String destroy = region(setup, "protected void onDestroy()",
                "private static void dismissDialog");
        assertTrue(destroy.contains("pendingResetStepUp.cancel()"));
    }

    @Test
    public void profileStatusUsesFactoryDefaultIncludingAccessProfiles()
            throws IOException {
        String section = read("java/dev/markus/dsh/settings/ProfileSection.java");
        String refresh = region(section, "void refresh()",
                "void saveImportState(");
        assertTrue(refresh.contains(
                "CustomProfileRules.isFactoryDefault(current)"));
        assertFalse(refresh.contains(
                "CustomProfileRules.matchesFactoryDefaults(current)"));
    }
}
