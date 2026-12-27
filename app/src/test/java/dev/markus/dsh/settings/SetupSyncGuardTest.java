package dev.markus.dsh.settings;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.Test;

import static org.junit.Assert.assertTrue;

/**
 * Sincronização da tela Configurar: perfis/restaurar padrões atualizam os
 * avisos visíveis e ações de detalhe não abrem diálogo que morreria no
 * recreate de tema/accent.
 */
public class SetupSyncGuardTest {

    private static String readSetup() throws IOException {
        Path path = Paths.get("src/main/java/dev/markus/dsh/settings/SetupActivity.java");
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/java/dev/markus/dsh/settings/SetupActivity.java");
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
    public void syncAllModulesUpdatesAndroidNotificationAndVisibleAlerts()
            throws IOException {
        String setup = readSetup();
        String sync = region(setup, "private void syncAllModules()",
                "protected void onResume()");
        assertTrue(sync.contains("UpdateNoticeManager.syncUpdateNotification(this)"));
        assertTrue(sync.contains("NotificationCenter.refreshVisibleAlerts(this)"));
    }

    @Test
    public void detailActionSurvivesThemeRecreateBeforeDialog() throws IOException {
        String setup = readSetup();
        String result = region(setup, "if (requestCode == REQ_SETTINGS_DETAIL)",
                "if (requestCode == REQ_ACCESS_PROFILES)");
        int themeCheck = result.indexOf("ThemeUtil.isDark(this) != appliedDark");
        int recreate = result.indexOf("DshApp.recreate(this)");
        int handle = result.indexOf("handleAction(");
        assertTrue(themeCheck >= 0);
        assertTrue(result.contains("ThemeUtil.accentIndex(this) != appliedAccent"));
        assertTrue(recreate > themeCheck);
        assertTrue(handle > recreate);
        assertTrue(setup.contains("pendingDetailAction"));
        assertTrue(setup.contains("STATE_PENDING_ACTION"));
        String save = region(setup, "protected void onSaveInstanceState(",
                "protected void onDestroy()");
        assertTrue(save.contains("pendingDetailAction"));
        String build = region(setup, "private void buildContent(",
                "private void rebuildUi()");
        assertTrue(build.contains("pendingDetailAction"));
        assertTrue(build.contains("handleAction("));
    }

    @Test
    public void setupPersistsPendingUpdateFileAroundPermissionSettings() throws IOException {
        String setup = readSetup();
        String save = region(setup, "protected void onSaveInstanceState(",
                "protected void onDestroy()");
        assertTrue(save.contains("updateFlow.savePendingState(outState)"));
        String build = region(setup, "private void buildContent(",
                "private void rebuildUi()");
        assertTrue(build.contains("updateFlow.restorePendingState(savedInstanceState)"));
        Path flowPath = Paths.get("src/main/java/dev/markus/dsh/updates/UpdateFlow.java");
        if (!Files.exists(flowPath)) {
            flowPath = Paths.get("app/src/main/java/dev/markus/dsh/updates/UpdateFlow.java");
        }
        String flow = new String(Files.readAllBytes(flowPath), StandardCharsets.UTF_8);
        assertTrue(flow.contains("public void savePendingState(Bundle outState)"));
        assertTrue(flow.contains("public void restorePendingState(Bundle savedInstanceState)"));
        assertTrue(flow.contains("UpdateDownloader.resolveUpdateFile("));
    }

    @Test
    public void applyProfileNowAppliesSettingsLiveBeforeAccessReload() throws IOException {
        String setup = readSetup();
        String apply = region(setup, "private void applyProfileNow(",
                "private void onModuleChanged(");
        int live = apply.indexOf("MainActivityRef.applySettingsLive()");
        int reload = apply.indexOf("reloadActiveAccess(result.clearCookies)");
        assertTrue(live >= 0 && reload > live);
    }

    @Test
    public void dialogsAndImportSurviveRecreateViaBundle() throws IOException {
        String setup = readSetup();
        String save = region(setup, "protected void onSaveInstanceState(",
                "protected void onDestroy()");
        assertTrue(save.contains("profileSection.saveImportState(outState)"));
        assertTrue(save.contains("STATE_ADDRESSES_TEXT"));
        assertTrue(setup.contains("restoreImportState(savedInstanceState)"));
        assertTrue(setup.contains("addressesInput"));
        Path path = Paths.get("app/src/main/java/dev/markus/dsh/settings/ProfileSection.java");
        if (!Files.exists(path)) {
            path = Paths.get("src/main/java/dev/markus/dsh/settings/ProfileSection.java");
        }
        String section = new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
        assertTrue(section.contains("void saveImportState(Bundle"));
        assertTrue(section.contains("void restoreImportState(Bundle"));
    }

    @Test
    public void profileImportUsesBroadSafMimeSelector() throws IOException {
        Path path = Paths.get("src/main/java/dev/markus/dsh/settings/ProfileSection.java");
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/java/dev/markus/dsh/settings/ProfileSection.java");
        }
        String source = new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
        String importBlock = region(source, "void startImport()",
                "boolean onActivityResult(");
        assertTrue(importBlock.contains("setType(\"*/*\")"));
        assertTrue(importBlock.contains("Intent.EXTRA_MIME_TYPES"));
        assertTrue(importBlock.contains("\"text/plain\""));
        assertTrue(importBlock.contains("\"application/octet-stream\""));
    }
}
