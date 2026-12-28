package dev.markus.dsh.main;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.Test;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Guardas do Lote 3: bottom sheets, progresso e painel de erro da tela
 * principal inflados com o tema Material 3 sem trocar o tema da Activity.
 */
public class MainMaterial3GuardTest {

    private static String read(String relative) throws IOException {
        Path path = Paths.get("src/main/" + relative);
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/" + relative);
        }
        if (!Files.exists(path)) {
            path = Paths.get(relative);
        }
        if (!Files.exists(path)) {
            path = Paths.get("../" + relative);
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
    public void pickerUsesBottomSheetWithThemeContextAndActiveHighlight() throws IOException {
        String picker = read("java/dev/markus/dsh/main/MainPickerDialogs.java");
        assertTrue(picker.contains("import com.google.android.material.bottomsheet.BottomSheetDialog;"));
        assertFalse(picker.contains("android.app.Dialog"));
        assertFalse(picker.contains("AlertDialog"));
        assertFalse(picker.contains("stylePopupButton("));
        assertFalse(picker.contains("showPopupDialog("));
        String access = region(picker, "void showAccessProfileSelector()",
                "void showServerSelector()");
        assertTrue(access.contains("ThemeUtil.settingsContext(activity)"));
        assertTrue(access.contains("new BottomSheetDialog(context)"));
        assertTrue(access.contains("dialog.setContentView(R.layout.dialog_access_profiles)"));
        assertTrue(access.contains("dialog.getBehavior().setSkipCollapsed(true)"));
        assertTrue(access.contains("btnAccessProfilePickerManage"));
        assertTrue(access.contains("host.configuredServers().size() > 1"));
        String server = region(picker, "void showServerSelector()",
                "private int pickerIconFor(");
        assertTrue(server.contains("new BottomSheetDialog(context)"));
        assertTrue(server.contains("dialog.setContentView(R.layout.dialog_server_selector)"));
        assertTrue(server.contains("dialog.getBehavior().setSkipCollapsed(true)"));
        assertTrue(picker.contains("colorSecondaryContainer"));
        assertTrue(picker.contains("setCardBackgroundColor("));
        assertTrue(picker.contains("accessProfilePickerCheck"));
    }

    @Test
    public void pickerLayoutsCarryDragHandleAndMaterialButtons() throws IOException {
        for (String file : new String[]{
                "res/layout/dialog_access_profiles.xml",
                "res/layout/dialog_server_selector.xml"}) {
            String layout = read(file);
            assertTrue(file + " sem drag handle", layout.contains(
                    "com.google.android.material.bottomsheet.BottomSheetDragHandleView"));
            assertTrue(file + " sem MaterialButton", layout.contains(
                    "com.google.android.material.button.MaterialButton"));
            assertTrue(file + " sem NestedScrollView", layout.contains(
                    "androidx.core.widget.NestedScrollView"));
            assertFalse(file + " ainda usa Button legado", layout.contains("<Button"));
        }
        String row = read("res/layout/item_access_profile_picker.xml");
        assertTrue(row.contains("com.google.android.material.card.MaterialCardView"));
        assertTrue(row.contains("@+id/accessProfilePickerRow"));
        assertTrue(row.contains("android:minHeight=\"64dp\""));
        assertTrue(row.contains("android:saveEnabled=\"false\""));
        assertTrue(row.contains("@drawable/ic_account"));
        assertFalse(row.contains("@drawable/ic_servers"));
    }

    @Test
    public void contextMenuUsesBottomSheetWithTitleAndDragHandle() throws IOException {
        String menu = read("java/dev/markus/dsh/main/WebContextMenuController.java");
        assertTrue(menu.contains("import com.google.android.material.bottomsheet.BottomSheetDialog;"));
        assertFalse(menu.contains("android.app.AlertDialog"));
        assertTrue(menu.contains("ThemeUtil.settingsContext(activity)"));
        assertTrue(menu.contains("sheet.setContentView(R.layout.bottom_sheet_context_menu)"));
        assertTrue(menu.contains("sheet.getBehavior().setSkipCollapsed(true)"));
        assertTrue(menu.contains("R.id.contextMenuTitle"));
        assertTrue(menu.contains("R.layout.item_context_menu_action"));
        assertTrue(menu.contains("R.string.context_menu_title_link"));
        assertTrue(menu.contains("R.string.context_menu_title_image"));
        assertTrue(menu.contains("R.string.context_menu_title_image_link"));
        assertTrue(menu.contains("sheet.dismiss()"));
        assertTrue(menu.contains("clearHrefRequest()"));
        String layout = read("res/layout/bottom_sheet_context_menu.xml");
        assertTrue(layout.contains(
                "com.google.android.material.bottomsheet.BottomSheetDragHandleView"));
        assertTrue(layout.contains("@+id/contextMenuTitle"));
        assertTrue(layout.contains("@+id/contextMenuList"));
        String action = read("res/layout/item_context_menu_action.xml");
        assertTrue(action.contains("com.google.android.material.button.MaterialButton"));
        assertTrue(action.contains("android:minHeight=\"48dp\""));
        assertTrue(action.contains("android:textAllCaps=\"false\""));
        assertFalse(action.contains("android:text=\"@string/"));
    }

    @Test
    public void mainLayoutUsesHostsAndMainViewsInflatesMaterialComponents() throws IOException {
        String main = read("res/layout/activity_main.xml");
        assertFalse(main.contains("<ProgressBar"));
        assertFalse(main.contains("<Button"));
        assertTrue(main.contains("@+id/progressHost"));
        assertTrue(main.contains("@+id/errorPanel"));
        String progress = read("res/layout/view_main_progress.xml");
        assertTrue(progress.contains(
                "com.google.android.material.progressindicator.LinearProgressIndicator"));
        assertTrue(progress.contains("@+id/progress"));
        assertTrue(progress.contains("app:trackThickness=\"3dp\""));
        assertFalse(progress.contains("layout_margin"));
        String panel = read("res/layout/view_main_error_panel.xml");
        for (String id : new String[]{"errorStatusIcon", "errorText", "btnRetry",
                "btnTailscale", "btnRecovery", "btnCredentials"}) {
            assertTrue("id ausente: " + id, panel.contains("@+id/" + id));
        }
        assertTrue(panel.contains("ic_error_outline"));
        assertTrue(panel.contains("com.google.android.material.button.MaterialButton"));
        assertFalse(panel.contains("<Button"));
        assertTrue(panel.contains("android:text=\"@string/btn_retry\""));
        assertTrue(panel.contains("android:text=\"@string/btn_credentials\""));
        String connecting = read("res/layout/view_main_connecting.xml");
        assertTrue(connecting.contains(
                "com.google.android.material.progressindicator.CircularProgressIndicator"));
        assertTrue(connecting.contains("@+id/connectingProgress"));
        assertTrue(connecting.contains("android:text=\"@string/connecting_title\""));
        assertTrue(connecting.contains("android:text=\"@string/connecting_text\""));
        String views = read("java/dev/markus/dsh/main/MainViews.java");
        assertTrue(views.contains("import com.google.android.material.progressindicator.LinearProgressIndicator;"));
        assertTrue(views.contains("ThemeUtil.settingsContext(activity)"));
        assertTrue(views.contains("R.layout.view_main_progress"));
        assertTrue(views.contains("R.layout.view_main_error_panel"));
        assertTrue(views.contains("R.layout.view_main_connecting"));
        assertTrue(views.contains("void showConnecting()"));
        assertTrue(views.contains("void hideSupport()"));
        assertTrue(views.contains("R.id.progressHost"));
        assertTrue(views.contains("ThemeUtil.accentColor(activity)"));
        assertTrue(views.contains("setIndicatorColor(accent)"));
        assertTrue(views.contains("setBackgroundTintList("));
        assertTrue(views.contains("void showTroubleshooting("));
        assertTrue(views.contains("btnTailscale.setVisibility(offerTailscale ? View.VISIBLE : View.GONE)"));
        String notice = read("THIRD_PARTY_NOTICES.md");
        assertTrue(notice.contains("ic_error_outline"));
    }
}
