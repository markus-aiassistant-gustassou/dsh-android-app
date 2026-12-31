package dev.markus.dsh.settings;

import java.io.IOException;
import java.io.StringReader;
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
import org.xml.sax.InputSource;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class SettingsSwipeDismissGuardTest {

    private static String read(String relative) throws IOException {
        Path path = Paths.get("src/main/" + relative);
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/" + relative);
        }
        assertTrue("arquivo ausente: " + relative, Files.exists(path));
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    private static String activityTheme(String manifest, String activity) {
        int name = manifest.indexOf("android:name=\"" + activity + "\"");
        assertTrue("atividade ausente: " + activity, name >= 0);
        int end = manifest.indexOf("/>", name);
        assertTrue("fim da atividade ausente: " + activity, end > name);
        int theme = manifest.indexOf("android:theme=\"", name);
        assertTrue("tema ausente: " + activity, theme >= 0 && theme < end);
        int value = theme + "android:theme=\"".length();
        return manifest.substring(value, manifest.indexOf('"', value));
    }

    private static String style(String themes, String name) {
        int start = themes.indexOf("<style name=\"" + name + "\"");
        assertTrue("estilo ausente: " + name, start >= 0);
        int end = themes.indexOf("</style>", start);
        assertTrue("fim do estilo ausente: " + name, end > start);
        return themes.substring(start, end);
    }

    @Test
    public void settingsLayoutsWrapTheScrollViewInTheSwipeContainer() throws Exception {
        assertRootLayout("res/layout/activity_setup.xml", "@+id/setupScroll");
        assertRootLayout("res/layout/activity_settings_detail.xml", "@+id/detailScroll");
    }

    private static void assertRootLayout(String relative, String expectedScrollId)
            throws Exception {
        String xml = read(relative);
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        Document document = factory.newDocumentBuilder().parse(
                new InputSource(new StringReader(xml)));
        Element root = document.getDocumentElement();
        assertEquals("dev.markus.dsh.ui.SwipeDismissLayout", root.getTagName());
        assertEquals("@+id/settingsSwipe", root.getAttribute("android:id"));
        Element scroll = null;
        NodeList children = root.getChildNodes();
        for (int index = 0; index < children.getLength(); index++) {
            Node node = children.item(index);
            if (node.getNodeType() == Node.ELEMENT_NODE) {
                assertTrue("mais de um filho direto em " + relative, scroll == null);
                scroll = (Element) node;
            }
        }
        assertNotNull("ScrollView ausente em " + relative, scroll);
        assertEquals("ScrollView", scroll.getTagName());
        assertEquals(expectedScrollId, scroll.getAttribute("android:id"));
        assertEquals("?android:attr/colorBackground",
                scroll.getAttribute("android:background"));
    }

    @Test
    public void onlySetupAndDetailStartWithTheTranslucentSwipeTheme() throws IOException {
        String manifest = read("AndroidManifest.xml");
        assertEquals("@style/AppTheme.Settings.Swipe",
                activityTheme(manifest, ".settings.SetupActivity"));
        assertEquals("@style/AppTheme.Settings.Swipe",
                activityTheme(manifest, ".settings.SettingsDetailActivity"));
        assertEquals("@style/AppTheme.Settings",
                activityTheme(manifest, ".credentials.CredentialsActivity"));
        assertEquals("@style/AppTheme.Settings",
                activityTheme(manifest, ".diagnostics.DiagnosticsActivity"));

        String themes = read("res/values/themes.xml");
        String light = style(themes, "AppTheme.Settings.Swipe");
        assertTrue(light.contains("parent=\"AppTheme.Settings\""));
        assertTrue(light.contains("android:windowIsTranslucent\">true"));
        assertTrue(light.contains(
                "android:windowBackground\">@android:color/transparent"));
        String dark = style(themes, "AppTheme.Settings.Swipe.Dark");
        assertTrue(dark.contains("parent=\"AppTheme.Settings.Dark\""));
        assertTrue(dark.contains("android:windowIsTranslucent\">true"));
        assertTrue(dark.contains(
                "android:windowBackground\">@android:color/transparent"));
    }

    @Test
    public void activitiesWireSwipeAndDisableTheDuplicateCloseAnimation() throws IOException {
        for (String file : new String[]{
                "java/dev/markus/dsh/settings/SetupActivity.java",
                "java/dev/markus/dsh/settings/SettingsDetailActivity.java"}) {
            String source = read(file);
            assertTrue(file, source.contains("ThemeUtil.applySwipeSettings(this)"));
            assertTrue(file, source.contains("ThemeUtil.applySwipeSystemBars(this)"));
            assertTrue(file, source.contains("findViewById(R.id.settingsSwipe)"));
            assertTrue(file, source.contains("setOnDismissListener(this::finishFromSwipe)"));
            assertTrue(file, source.contains(
                    "Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE"));
            String pause = region(source, "protected void onPause()",
                    "protected void onResume()");
            assertTrue(file, pause.contains("swipeDismiss.cancelInteraction()"));
            String finish = region(source, "private void finishFromSwipe()",
                    "protected void onSaveInstanceState(");
            assertTrue(file, finish.contains("finish();"));
            assertTrue(file, finish.contains(
                    "overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, 0, 0)"));
            assertTrue(file, finish.contains("overridePendingTransition(0, 0)"));
            assertFalse(file, source.contains("ThemeUtil.applySettings(this)"));
            assertFalse(file, source.contains("ThemeUtil.applySystemBars(this)"));
        }
    }

    @Test
    public void swipeContainerLeavesInteractiveControlsToTheirOwnGestures()
            throws IOException {
        String view = read("java/dev/markus/dsh/ui/SwipeDismissLayout.java");
        assertTrue(view.contains("view instanceof EditText"));
        assertTrue(view.contains("view instanceof TextInputLayout"));
        assertTrue(view.contains("view instanceof CompoundButton"));
        assertTrue(view.contains("view instanceof AbsSeekBar"));
        assertTrue(view.contains("view instanceof Slider"));
        assertTrue(view.contains("view instanceof RangeSlider"));
        assertTrue(view.contains("view.canScrollHorizontally(-1)"));
        assertTrue(view.contains("view.canScrollHorizontally(1)"));
        assertTrue(view.contains("manager.isTouchExplorationEnabled()"));
        assertTrue(view.contains(
                "excludedDown = touchExplorationEnabled()"));
        assertTrue(view.contains("excludedTarget(event.getX(), event.getY())"));
        String canStart = region(view, "private boolean canStart(",
                "private void beginDrag()");
        assertTrue("o bloqueio do controle precisa participar do início do gesto",
                canStart.contains("!excludedDown"));
        assertTrue(view.contains("VelocityTracker"));
        assertTrue(view.contains("computeCurrentVelocity(1000)"));
        assertTrue(view.contains("SwipeDismissRules.shouldDismiss("));
        assertTrue(view.contains("SwipeDismissRules.scrimAlpha("));
        assertTrue(view.contains("ValueAnimator"));
        assertTrue(view.contains("DecelerateInterpolator"));
        assertTrue(view.contains("dispatchDraw(Canvas canvas)"));
        assertTrue(view.contains("public void cancelInteraction()"));
        assertTrue(view.contains("private boolean swipeEnabled = true;"));
        assertTrue(view.contains("public void setSwipeEnabled(boolean enabled)"));
        assertTrue(view.contains("if (!enabled)"));
        assertTrue("o interruptor precisa participar do início do gesto",
                canStart.contains("&& swipeEnabled"));
    }

    @Test
    public void settingsSwipeUsesItsOwnModuleInBothScreens() throws IOException {
        String setup = read("java/dev/markus/dsh/settings/SetupActivity.java");
        String detail = read("java/dev/markus/dsh/settings/SettingsDetailActivity.java");
        for (String source : new String[]{setup, detail}) {
            assertTrue(source.contains("ModuleId.SETTINGS_SWIPE"));
            assertTrue(source.contains("swipeDismiss.setSwipeEnabled("));
            assertTrue(source.contains("private void applySettingsSwipe()"));
            String resume = region(source, "protected void onResume()",
                    "private void finishFromSwipe()");
            assertTrue(resume.contains("applySettingsSwipe()"));
        }
        String setupContent = region(setup, "private void buildContent(",
                "private void rebuildUi()");
        assertTrue(setupContent.contains("applySettingsSwipe()"));
        String setupChanged = region(setup, "private void onModuleChanged(ModuleId id)",
                "static void applyModuleSideEffects(");
        assertTrue(setupChanged.contains("applySettingsSwipe()"));
        String detailChanged = region(detail, "public void onModuleChanged(ModuleId id)",
                "public void onOptionChanged()");
        assertTrue(detailChanged.contains("applySettingsSwipe()"));
    }

    @Test
    public void barBackgroundCanLeaveTheCenterTransparentWithoutChangingOtherScreens()
            throws IOException {
        String theme = read("java/dev/markus/dsh/ui/ThemeUtil.java");
        String normal = region(theme, "public static void applySystemBars(Activity activity)",
                "public static void applySwipeSystemBars(Activity activity)");
        assertTrue(normal.contains("applySystemBars(activity, true)"));
        String swipe = region(theme, "public static void applySwipeSystemBars(Activity activity)",
                "private static void applySystemBars(Activity activity, boolean fillCenter)");
        assertTrue(swipe.contains("applySystemBars(activity, false)"));
        assertTrue(theme.contains(
                "obtainScrim(content, backgroundColor, barColor, fillCenter)"));
        String scrim = read("java/dev/markus/dsh/ui/SystemBarScrimDrawable.java");
        assertTrue(scrim.contains("private boolean fillCenter = true;"));
        assertTrue(scrim.contains("public void setFillCenter(boolean fillCenter)"));
        assertTrue(scrim.contains("if (fillCenter)"));
        String fullscreen = read("java/dev/markus/dsh/ui/FullscreenController.java");
        assertTrue(fullscreen.contains(
                "ThemeUtil.obtainScrim(content, backgroundColor, barColor)"));
        for (String file : new String[]{
                "java/dev/markus/dsh/main/MainActivity.java",
                "java/dev/markus/dsh/credentials/CredentialsActivity.java",
                "java/dev/markus/dsh/credentials/AccessProfilesActivity.java",
                "java/dev/markus/dsh/credentials/AccessProfileEditorActivity.java",
                "java/dev/markus/dsh/diagnostics/DiagnosticsActivity.java",
                "java/dev/markus/dsh/ui/ChangelogActivity.java"}) {
            String source = read(file);
            assertTrue(file, source.contains("ThemeUtil.applySystemBars(this)"));
            assertFalse(file, source.contains("ThemeUtil.applySwipeSystemBars"));
        }
    }

    @Test
    public void swipeSettingsKeepAccentAndDynamicColors() throws IOException {
        String theme = read("java/dev/markus/dsh/ui/ThemeUtil.java");
        String swipe = region(theme, "public static void applySwipeSettings(Activity activity)",
                "public static Context settingsContext(Activity activity)");
        assertTrue(swipe.contains("R.style.AppTheme_Settings_Swipe"));
        assertTrue(swipe.contains("R.style.AppTheme_Settings_Swipe_Dark"));
        assertTrue(swipe.contains("SettingOptions.ACCENT_DYNAMIC"));
        assertTrue(swipe.contains("DynamicColors.applyToActivityIfAvailable(activity)"));
        assertTrue(swipe.contains("applyAccent(activity, dark, accent)"));
    }

    private static String region(String source, String start, String end) {
        int from = source.indexOf(start);
        assertTrue("trecho ausente: " + start, from >= 0);
        int to = source.indexOf(end, from + start.length());
        assertTrue("fim ausente: " + end, to > from);
        return source.substring(from, to);
    }
}
