package dev.markus.dsh.config;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import javax.xml.parsers.DocumentBuilderFactory;
import org.junit.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class AccessProfileGuardTest {

    private static String read(String relative) throws Exception {
        Path path = Paths.get("src/main/" + relative);
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/" + relative);
        }
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    private static Path resourcePath(String relative) {
        Path path = Paths.get("src/main/res/" + relative);
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/res/" + relative);
        }
        return path;
    }

    private static Path manifestPath() {
        Path path = Paths.get("src/main/AndroidManifest.xml");
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/AndroidManifest.xml");
        }
        return path;
    }

    private static String methodBlock(String source, String signature) {
        int start = source.indexOf(signature);
        assertTrue("método ausente: " + signature, start >= 0);
        int next = source.indexOf("\n    private ", start + signature.length());
        int nextPublic = source.indexOf("\n    public ", start + signature.length());
        int nextPackage = source.indexOf("\n    void ", start + signature.length());
        int end = source.length();
        if (next >= 0 && next < end) {
            end = next;
        }
        if (nextPublic >= 0 && nextPublic < end) {
            end = nextPublic;
        }
        if (nextPackage >= 0 && nextPackage < end) {
            end = nextPackage;
        }
        return source.substring(start, end);
    }

    @Test
    public void backupRulesExcludeAccessProfiles() throws Exception {
        for (String file : new String[]{
                "xml/backup_rules.xml", "xml/data_extraction_rules.xml"}) {
            String content = new String(Files.readAllBytes(resourcePath(file)),
                    StandardCharsets.UTF_8);
            assertTrue(file + " precisa excluir dsh_access.xml",
                    content.contains("path=\"dsh_access.xml\""));
            assertTrue(file + " precisa excluir os cookies e o armazenamento do WebView",
                    content.contains("<exclude domain=\"root\" path=\"app_webview\" />"));
        }
    }

    @Test
    public void activeMirrorIsReconciledWhenItDiverges() throws Exception {
        String store = read("java/dev/markus/dsh/config/AccessProfileStore.java");
        String ensure = methodBlock(store,
                "static boolean ensureMigrated(Context context)");
        assertTrue("perfil ativo existente também precisa conferir o espelho",
                ensure.contains("AccessProfileRules.mirrorMatches("));
        assertTrue("espelho divergente volta a vir do perfil ativo",
                ensure.contains("writeActiveMirror(context, active)"));
    }

    @Test
    public void manifestDeclaresAccessActivitiesPrivate() throws Exception {
        Document document = DocumentBuilderFactory.newInstance()
                .newDocumentBuilder().parse(manifestPath().toFile());
        NodeList activities = document.getElementsByTagName("activity");
        String[] expected = {
                ".credentials.AccessProfilesActivity",
                ".credentials.AccessProfileEditorActivity"
        };
        for (String name : expected) {
            Element found = null;
            for (int index = 0; index < activities.getLength(); index++) {
                Node node = activities.item(index);
                if (node instanceof Element && name.equals(
                        ((Element) node).getAttribute("android:name"))) {
                    found = (Element) node;
                    break;
                }
            }
            assertNotNull("activity ausente no manifesto: " + name, found);
            assertTrue(name + " precisa ser exportada=false",
                    "false".equals(found.getAttribute("android:exported")));
        }
    }

    @Test
    public void switchPathReloadsNewServerAndBridge() throws Exception {
        String main = read("java/dev/markus/dsh/main/MainActivity.java");
        String reload = methodBlock(main, "private void reloadActiveAccess(");
        assertTrue(reload.contains("webClient.resetAuthFailures()"));
        assertTrue(reload.contains("CookieManager.getInstance().removeAllCookies"));
        assertTrue(reload.contains("sessionRouter.cancelReconnect()"));
        assertTrue(reload.contains("sessionRouter.cancelFailover()"));
        assertTrue(reload.contains("reloadServerPreferences()"));
        assertTrue(reload.contains("sessionRouter.resetToPrimary()"));
        assertTrue(reload.contains("web.clearHistory()"));
        assertTrue(reload.contains("loadPath(\"\")"));
        String switchBlock = methodBlock(main, "private void switchAccessProfile(");
        assertTrue(switchBlock.contains("AccessProfileStore.activate("));
        assertTrue(switchBlock.contains("reloadActiveAccess("));
    }

    @Test
    public void migrationDoesNotSeedProfiles() throws Exception {
        String store = read("java/dev/markus/dsh/config/AccessProfileStore.java");
        String rules = read("java/dev/markus/dsh/config/AccessProfileRules.java");
        assertFalse(store.contains("127.0.0.1"));
        assertFalse(store.contains("\"Celular\""));
        assertFalse(store.contains("\"PC\""));
        assertFalse(rules.contains("\"Celular\""));
        assertFalse(rules.contains("\"PC\""));
    }

    @Test
    public void accessProfileSelectorUsesCustomPopupKeepingSwitchAndManageActions()
            throws Exception {
        String picker = read("java/dev/markus/dsh/main/MainPickerDialogs.java");
        String selector = methodBlock(picker, "void showAccessProfileSelector()");
        assertTrue(selector.contains("R.layout.dialog_access_profiles"));
        assertTrue(picker.contains("R.layout.item_access_profile_picker"));
        assertTrue(selector.contains("new BottomSheetDialog("));
        assertTrue(selector.contains("ThemeUtil.settingsContext(activity)"));
        assertTrue(selector.contains("UrlRules.redactUserInfo(profile.url())"));
        assertTrue(picker.contains("AccessProfileIconRules.kindForName(profile.name())"));
        assertTrue(picker.contains("R.drawable.ic_device_monitor"));
        assertTrue(picker.contains("R.drawable.ic_device_phone"));
        assertTrue(picker.contains("R.drawable.ic_home"));
        assertTrue(picker.contains("R.drawable.ic_work"));
        assertTrue(picker.contains("R.drawable.ic_account"));
        assertTrue(selector.contains("host.onAccessProfileChosen(clicked.id())"));
        String main = read("java/dev/markus/dsh/main/MainActivity.java");
        assertTrue(main.contains("REQ_ACCESS_PROFILES"));
        assertTrue(main.contains("AccessProfilesActivity.class"));
        assertTrue(selector.contains("host.configuredServers().size() > 1"));
        assertTrue(selector.contains("showServerSelector()"));
        assertFalse(selector.contains("setSingleChoiceItems"));
        String dialogLayout = new String(Files.readAllBytes(
                resourcePath("layout/dialog_access_profiles.xml")),
                StandardCharsets.UTF_8);
        assertTrue(dialogLayout.contains("BottomSheetDragHandleView"));
    }

    @Test
    public void serverSelectorUsesCustomPopupKeepingManualSelect() throws Exception {
        String picker = read("java/dev/markus/dsh/main/MainPickerDialogs.java");
        String selector = methodBlock(picker, "void showServerSelector()");
        assertTrue(selector.contains("R.layout.dialog_server_selector"));
        assertTrue(picker.contains("R.layout.item_access_profile_picker"));
        assertTrue(selector.contains("UrlRules.redactUserInfo(server)"));
        assertTrue(selector.contains("host.onServerChosen(clickedServer)"));
        assertFalse(selector.contains("setSingleChoiceItems"));
    }

    @Test
    public void popupDialogFieldsAreDismissedOnDestroy() throws Exception {
        String main = read("java/dev/markus/dsh/main/MainActivity.java");
        String destroy = methodBlock(main, "protected void onDestroy()");
        assertTrue(destroy.contains("pickerDialogs.dismissAll()"));
        String picker = read("java/dev/markus/dsh/main/MainPickerDialogs.java");
        String dismiss = methodBlock(picker, "void dismissAll()");
        assertTrue(dismiss.contains("serverSelectorDialog.dismiss()"));
        assertTrue(dismiss.contains("accessProfileDialog.dismiss()"));
        assertTrue(picker.contains("private BottomSheetDialog serverSelectorDialog;"));
        assertTrue(picker.contains("private BottomSheetDialog accessProfileDialog;"));
    }

    @Test
    public void popupLayoutsHavePickerRowsAndTouchTargets() throws Exception {
        String dialog = new String(
                Files.readAllBytes(resourcePath("layout/dialog_access_profiles.xml")),
                StandardCharsets.UTF_8);
        assertTrue(dialog.contains("@+id/accessProfilePickerList"));
        assertTrue(dialog.contains("@+id/btnAccessProfilePickerCancel"));
        assertTrue(dialog.contains("@+id/btnAccessProfilePickerServers"));
        assertTrue(dialog.contains("@+id/btnAccessProfilePickerManage"));
        String row = new String(
                Files.readAllBytes(resourcePath("layout/item_access_profile_picker.xml")),
                StandardCharsets.UTF_8);
        assertTrue(row.contains("@+id/accessProfilePickerIcon"));
        assertTrue(row.contains("@+id/accessProfilePickerName"));
        assertTrue(row.contains("@+id/accessProfilePickerUrl"));
        assertTrue(row.contains("@+id/accessProfilePickerCheck"));
        assertTrue(row.contains("android:minHeight=\"64dp\""));
        assertTrue(row.contains("android:saveEnabled=\"false\""));
        assertTrue(row.contains("android:src=\"@drawable/ic_account\""));
        assertFalse(row.contains("@drawable/ic_servers"));
        String servers = new String(
                Files.readAllBytes(resourcePath("layout/dialog_server_selector.xml")),
                StandardCharsets.UTF_8);
        assertTrue(servers.contains("@+id/serverSelectorList"));
        assertTrue(servers.contains("@+id/btnServerSelectorCancel"));
    }

    @Test
    public void editorKeepsStoredPasswordWhenPasswordUnchanged() throws Exception {
        String editor = read("java/dev/markus/dsh/credentials/AccessProfileEditorActivity.java");
        assertTrue(editor.contains("passwordChanged ? plain : null"));
    }

    @Test
    public void themeUtilMapsAccentContainersForPopup() throws Exception {
        String theme = read("java/dev/markus/dsh/ui/ThemeUtil.java");
        assertTrue(theme.contains("accentContainerColor(boolean dark, int accent)"));
        assertTrue(theme.contains("accentOnContainerColor(boolean dark, int accent)"));
        for (String accent : new String[]{"indigo", "emerald", "amber", "rose", "blue"}) {
            assertTrue(theme.contains("menu_" + accent + "_light_primary_container"));
            assertTrue(theme.contains("menu_" + accent + "_dark_primary_container"));
            assertTrue(theme.contains("menu_" + accent + "_light_on_primary_container"));
            assertTrue(theme.contains("menu_" + accent + "_dark_on_primary_container"));
        }
    }
}
