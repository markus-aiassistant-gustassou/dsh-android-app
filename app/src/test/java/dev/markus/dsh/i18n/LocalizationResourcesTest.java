package dev.markus.dsh.i18n;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import org.junit.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class LocalizationResourcesTest {

    private static final String[] LOCALES = {
        "values", "values-pt-rBR", "values-es", "values-zh-rCN"
    };
    private static final Pattern PLACEHOLDER =
            Pattern.compile("%(?:\\d+\\$)?[sd]");

    private static Path resRoot() {
        Path path = Paths.get("src/main/res");
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/res");
        }
        return path;
    }

    private static Element parse(Path file) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        DocumentBuilder builder = factory.newDocumentBuilder();
        Document document = builder.parse(file.toFile());
        return document.getDocumentElement();
    }

    private static List<Element> elements(Element parent, String tag) {
        List<Element> result = new ArrayList<>();
        NodeList nodes = parent.getElementsByTagName(tag);
        for (int index = 0; index < nodes.getLength(); index++) {
            Node node = nodes.item(index);
            if (node instanceof Element) {
                result.add((Element) node);
            }
        }
        return result;
    }

    private static Set<String> placeholders(String text) {
        Set<String> result = new HashSet<>();
        Matcher matcher = PLACEHOLDER.matcher(text);
        while (matcher.find()) {
            result.add(matcher.group());
        }
        return result;
    }

    private static final class Resources {
        final Map<String, String> strings = new HashMap<>();
        final Map<String, List<String>> arrays = new HashMap<>();
        final Map<String, Map<String, String>> plurals = new HashMap<>();
    }

    private static Resources readStrings(Path file) throws Exception {
        Element root = parse(file);
        Resources resources = new Resources();
        for (Element element : elements(root, "string")) {
            if ("false".equals(element.getAttribute("translatable"))) {
                continue;
            }
            resources.strings.put(element.getAttribute("name"), element.getTextContent());
        }
        for (Element element : elements(root, "string-array")) {
            List<String> items = new ArrayList<>();
            for (Element item : elements(element, "item")) {
                items.add(item.getTextContent());
            }
            resources.arrays.put(element.getAttribute("name"), items);
        }
        for (Element element : elements(root, "plurals")) {
            Map<String, String> quantities = new HashMap<>();
            for (Element item : elements(element, "item")) {
                quantities.put(item.getAttribute("quantity"), item.getTextContent());
            }
            resources.plurals.put(element.getAttribute("name"), quantities);
        }
        return resources;
    }

    @Test
    public void everyLocaleKeepsKeysPlaceholdersAndArrayShape() throws Exception {
        Path res = resRoot();
        Resources base = readStrings(res.resolve(LOCALES[0]).resolve("strings.xml"));
        for (int index = 1; index < LOCALES.length; index++) {
            String locale = LOCALES[index];
            Path file = res.resolve(locale).resolve("strings.xml");
            assertTrue("falta " + file, Files.exists(file));
            Resources current = readStrings(file);

            assertEquals(locale + ": chaves de string", base.strings.keySet(),
                    current.strings.keySet());
            for (Map.Entry<String, String> entry : base.strings.entrySet()) {
                String key = entry.getKey();
                String translated = current.strings.get(key);
                assertFalse(locale + ": string vazia " + key,
                        translated == null || translated.trim().isEmpty());
                assertEquals(locale + ": marcadores em " + key,
                        placeholders(entry.getValue()), placeholders(translated));
            }

            assertEquals(locale + ": arrays", base.arrays.keySet(),
                    current.arrays.keySet());
            for (String key : base.arrays.keySet()) {
                List<String> expected = base.arrays.get(key);
                List<String> actual = current.arrays.get(key);
                assertEquals(locale + ": quantidade em " + key,
                        expected.size(), actual.size());
                for (int item = 0; item < expected.size(); item++) {
                    String source = expected.get(item);
                    String translated = actual.get(item);
                    if (source.startsWith("@")) {
                        assertEquals(locale + ": referência em " + key,
                                source, translated);
                    } else {
                        assertEquals(locale + ": marcadores em " + key,
                                placeholders(source), placeholders(translated));
                    }
                }
            }

            assertEquals(locale + ": plurais", base.plurals.keySet(),
                    current.plurals.keySet());
            for (String key : base.plurals.keySet()) {
                Map<String, String> expected = base.plurals.get(key);
                Map<String, String> actual = current.plurals.get(key);
                Set<String> expectedMarkers = new HashSet<>();
                for (String value : expected.values()) {
                    expectedMarkers.addAll(placeholders(value));
                }
                Set<String> actualMarkers = new HashSet<>();
                for (String value : actual.values()) {
                    actualMarkers.addAll(placeholders(value));
                }
                assertEquals(locale + ": marcadores no plural " + key,
                        expectedMarkers, actualMarkers);
                if (locale.equals("values-zh-rCN")) {
                    assertEquals("plural " + key, 1, actual.size());
                    assertTrue(actual.containsKey("other"));
                } else {
                    assertTrue(locale + ": plural " + key + " sem other",
                            actual.containsKey("other"));
                    assertTrue(locale + ": plural " + key + " sem one",
                            actual.containsKey("one"));
                }
            }
        }
    }

    @Test
    public void reviewedLabelsKeepCorrectedTranslations() throws Exception {
        Path res = resRoot();
        Resources en = readStrings(res.resolve("values").resolve("strings.xml"));
        assertEquals("Light", en.strings.get("theme_light"));
        assertEquals("Update", en.strings.get("profile_btn_update"));
        assertEquals("Update", en.strings.get("update_banner_action"));
        assertEquals("Reply", en.strings.get("notify_action_reply"));
        assertEquals("Reload", en.strings.get("shortcut_reload_short"));
        assertEquals("No", en.strings.get("state_no"));
        assertEquals("DSH locked", en.strings.get("lock_title"));
        assertEquals("Include access profile passwords when exporting",
                en.strings.get("label_export_profile_passwords"));

        Resources pt = readStrings(res.resolve("values-pt-rBR").resolve("strings.xml"));
        assertEquals("Incluir senhas dos perfis de acesso ao exportar",
                pt.strings.get("label_export_profile_passwords"));

        Resources es = readStrings(res.resolve("values-es").resolve("strings.xml"));
        assertEquals("Claro", es.strings.get("theme_light"));
        assertEquals("Derecha", es.arrays.get("bar_positions").get(1));
        assertEquals("Abrir Tailscale", es.strings.get("btn_open_tailscale"));
        assertEquals("Desbloquear", es.strings.get("lock_button"));
        assertEquals("Credenciales", es.strings.get("credentials_title"));
        assertEquals("Responder", es.strings.get("notify_action_reply"));

        Resources zh = readStrings(res.resolve("values-zh-rCN").resolve("strings.xml"));
        assertEquals("浅色", zh.strings.get("theme_light"));
        assertEquals("右侧", zh.arrays.get("bar_positions").get(1));
        assertEquals("打开 Tailscale", zh.strings.get("btn_open_tailscale"));
        assertEquals("重新加载", zh.strings.get("shortcut_reload_short"));
        assertEquals("关闭", zh.strings.get("summary_card_sidebar_off"));
        assertEquals("凭据", zh.strings.get("credentials_title"));

        String zhChangelog = new String(Files.readAllBytes(
                res.resolve("raw-zh-rCN").resolve("changelog.html")),
                StandardCharsets.UTF_8);
        assertFalse(zhChangelog.contains("ç½®"));
        assertFalse(zhChangelog.contains("è‡³"));
        assertFalse(zhChangelog.contains("团点"));
    }

    @Test
    public void accentColorChoicesAndGroupTitlesExistInEveryLocale() throws Exception {
        Path res = resRoot();
        Resources base = readStrings(res.resolve("values").resolve("strings.xml"));
        for (String key : new String[]{
                "label_accent_color", "summary_accent_color",
                "group_visual", "group_touch_reading", "group_phone_input",
                "group_sidebar_position", "group_sidebar_buttons",
                "group_sidebar_behavior", "group_notify_types",
                "group_notify_background", "group_notify_permission",
                "group_gestures", "group_screen", "group_lock",
                "group_security_privacy", "group_integrations_share",
                "group_integrations_downloads", "group_account_connection",
                "group_account_profiles", "group_account_updates",
                "group_maintenance"}) {
            assertTrue("string ausente: " + key, base.strings.containsKey(key));
        }
        assertTrue("array ausente: accent_colors", base.arrays.containsKey("accent_colors"));
        assertEquals(6, base.arrays.get("accent_colors").size());
        assertEquals("Indigo", base.arrays.get("accent_colors").get(0));
        assertEquals("Blue", base.arrays.get("accent_colors").get(4));
        assertEquals("Dynamic (system)", base.arrays.get("accent_colors").get(5));
        Resources pt = readStrings(res.resolve("values-pt-rBR").resolve("strings.xml"));
        assertEquals("Índigo", pt.arrays.get("accent_colors").get(0));
        assertEquals("Azul", pt.arrays.get("accent_colors").get(4));
        assertEquals("Dinâmica (sistema)", pt.arrays.get("accent_colors").get(5));
        Resources es = readStrings(res.resolve("values-es").resolve("strings.xml"));
        assertEquals("Índigo", es.arrays.get("accent_colors").get(0));
        assertEquals("Azul", es.arrays.get("accent_colors").get(4));
        assertEquals("Dinámica (sistema)", es.arrays.get("accent_colors").get(5));
        Resources zh = readStrings(res.resolve("values-zh-rCN").resolve("strings.xml"));
        assertEquals(6, zh.arrays.get("accent_colors").size());
        assertEquals("靛蓝", zh.arrays.get("accent_colors").get(0));
        assertEquals("蓝色", zh.arrays.get("accent_colors").get(4));
        assertEquals("动态（系统）", zh.arrays.get("accent_colors").get(5));
    }

    @Test
    public void changelogAndLocaleConfigCoverAllLocales() throws Exception {
        Path res = resRoot();
        String[] rawDirs = {"raw", "raw-pt-rBR", "raw-es", "raw-zh-rCN"};
        for (String dir : rawDirs) {
            Path file = res.resolve(dir).resolve("changelog.html");
            assertTrue("falta " + file, Files.exists(file));
            assertTrue("changelog vazio " + file,
                    Files.readAllBytes(file).length > 100);
        }
        Path config = res.resolve("xml").resolve("locales_config.xml");
        assertTrue("falta locales_config.xml", Files.exists(config));
        String configText = new String(Files.readAllBytes(config), StandardCharsets.UTF_8);
        for (String locale : new String[]{"en", "pt-BR", "es", "zh-CN"}) {
            assertTrue("locale ausente no config " + locale,
                    configText.contains("android:name=\"" + locale + "\""));
        }
        Path manifest = res.getParent().resolve("AndroidManifest.xml");
        String manifestText = new String(Files.readAllBytes(manifest), StandardCharsets.UTF_8);
        assertTrue(manifestText.contains("android:localeConfig=\"@xml/locales_config\""));
    }

    @Test
    public void layoutsDoNotHardcodeVisibleText() throws Exception {
        Path layoutDir = resRoot().resolve("layout");
        Pattern hardcoded = Pattern.compile(
                "android:(?:text|hint|contentDescription)=\"([^\"]*)\"");
        if (!Files.isDirectory(layoutDir)) {
            return;
        }
        for (Path layout : Files.newDirectoryStream(layoutDir, "*.xml")) {
            String text = new String(Files.readAllBytes(layout), StandardCharsets.UTF_8);
            Matcher matcher = hardcoded.matcher(text);
            while (matcher.find()) {
                String value = matcher.group(1).trim();
                if (value.isEmpty() || value.startsWith("@") || value.startsWith("?")) {
                    continue;
                }
                throw new AssertionError("texto fixo em " + layout.getFileName()
                        + ": " + value);
            }
        }
    }

    @Test
    public void urlHintExampleIsTheSameInEveryLocale() throws Exception {
        Path res = resRoot();
        String expected = null;
        for (String locale : LOCALES) {
            Resources resources = readStrings(res.resolve(locale).resolve("strings.xml"));
            String hint = resources.strings.get("hint_url");
            assertTrue(locale + ": exemplo de endereço vira IP com letras",
                    hint != null && hint.matches("^\\d+\\.x\\.y\\.z:\\d+$"));
            if (expected == null) {
                expected = hint;
            }
            assertEquals(locale + ": hint_url divergente", expected, hint);
        }
    }

    @Test
    public void releaseStringsExistInEveryLocale() throws Exception {
        Path res = resRoot();
        for (String locale : LOCALES) {
            Resources resources = readStrings(res.resolve(locale).resolve("strings.xml"));
            for (String key : new String[]{
                    "lock_error", "error_ssl", "option_requires_feature",
                    "credentials_saved_unencrypted", "notify_action_failed_body"}) {
                assertTrue(locale + " sem " + key, resources.strings.containsKey(key));
                String value = resources.strings.get(key);
                assertFalse(locale + ": valor vazio " + key,
                        value == null || value.trim().isEmpty());
            }
            String failedBody = resources.strings.get("notify_action_failed_body")
                    .toLowerCase();
            assertTrue(locale + ": ação falha sem desbloqueio",
                    failedBody.contains("unlock")
                            || failedBody.contains("desbloque")
                            || failedBody.contains("bloque")
                            || failedBody.contains("解锁"));
        }
    }
}
