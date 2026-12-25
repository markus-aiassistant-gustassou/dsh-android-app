package dev.markus.dsh.ui;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;
import javax.xml.parsers.DocumentBuilderFactory;
import org.junit.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import static org.junit.Assert.assertTrue;

/**
 * Paleta dos menus de Configurar: cinco cores de destaque nos modos claro e
 * escuro, com contraste suficiente para texto e controles.
 */
public class AccentPaletteTest {

    private static final String[] ACCENTS = {
            "indigo", "emerald", "amber", "rose", "blue"
    };
    private static final String[] MODES = {"light", "dark"};

    private static Path resource(String name) {
        Path path = Paths.get("src/main/res/values/" + name);
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/res/values/" + name);
        }
        return path;
    }

    private static Map<String, String> readColors() throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        Document document = factory.newDocumentBuilder().parse(resource("colors.xml").toFile());
        Map<String, String> colors = new HashMap<>();
        NodeList nodes = document.getElementsByTagName("color");
        for (int index = 0; index < nodes.getLength(); index++) {
            Element element = (Element) nodes.item(index);
            colors.put(element.getAttribute("name"),
                    element.getTextContent().trim().toUpperCase());
        }
        return colors;
    }

    private static double luminance(String hex) {
        int color = Integer.parseInt(hex.substring(1), 16);
        double[] channels = {
                ((color >> 16) & 0xFF) / 255.0,
                ((color >> 8) & 0xFF) / 255.0,
                (color & 0xFF) / 255.0
        };
        for (int i = 0; i < channels.length; i++) {
            channels[i] = channels[i] <= 0.03928
                    ? channels[i] / 12.92
                    : Math.pow((channels[i] + 0.055) / 1.055, 2.4);
        }
        return 0.2126 * channels[0] + 0.7152 * channels[1] + 0.0722 * channels[2];
    }

    private static double contrast(String first, String second) {
        double a = luminance(first);
        double b = luminance(second);
        return (Math.max(a, b) + 0.05) / (Math.min(a, b) + 0.05);
    }

    private static void requireColor(Map<String, String> colors, String name) {
        assertTrue("cor ausente: " + name, colors.containsKey(name));
    }

    @Test
    public void accentPalettesHaveReadableTextInLightAndDark() throws Exception {
        Map<String, String> colors = readColors();
        for (String mode : MODES) {
            requireColor(colors, "menu_background_" + mode);
            requireColor(colors, "menu_surface_" + mode);
            for (String accent : ACCENTS) {
                String prefix = "menu_" + accent + "_" + mode + "_";
                String primary = colors.get(prefix + "primary");
                String onPrimary = colors.get(prefix + "on_primary");
                String container = colors.get(prefix + "primary_container");
                String onContainer = colors.get(prefix + "on_primary_container");
                assertTrue("paleta incompleta: " + prefix, primary != null
                        && onPrimary != null && container != null && onContainer != null);
                assertTrue(prefix + " primary/onPrimary",
                        contrast(primary, onPrimary) >= 4.5);
                assertTrue(prefix + " container/onContainer",
                        contrast(container, onContainer) >= 4.5);
                assertTrue(prefix + " primary/surface",
                        contrast(primary, colors.get("menu_surface_" + mode)) >= 4.5);
            }
        }
    }

    @Test
    public void baseMenuColorsKeepReadableTextInLightAndDark() throws Exception {
        Map<String, String> colors = readColors();
        for (String mode : MODES) {
            String background = colors.get("menu_background_" + mode);
            String surface = colors.get("menu_surface_" + mode);
            String text = colors.get("menu_on_surface_" + mode);
            String muted = colors.get("menu_on_surface_variant_" + mode);
            assertTrue("base incompleta: " + mode, background != null && surface != null
                    && text != null && muted != null);
            assertTrue("texto sobre fundo " + mode, contrast(text, background) >= 4.5);
            assertTrue("texto sobre superfície " + mode, contrast(text, surface) >= 4.5);
            assertTrue("texto secundário " + mode, contrast(muted, background) >= 4.5);
            assertTrue("texto secundário na superfície " + mode,
                    contrast(muted, surface) >= 4.5);
        }
    }

    @Test
    public void everyAccentHasLightAndDarkThemeOverlay() throws Exception {
        String themes = new String(Files.readAllBytes(resource("themes.xml")),
                StandardCharsets.UTF_8);
        for (String accent : ACCENTS) {
            String cap = Character.toUpperCase(accent.charAt(0)) + accent.substring(1);
            assertTrue("estilo claro ausente: " + accent,
                    themes.contains("name=\"ThemeOverlay.Dsh.Menu." + cap + "\""));
            assertTrue("estilo escuro ausente: " + accent,
                    themes.contains("name=\"ThemeOverlay.Dsh.Menu." + cap + ".Dark\""));
        }
    }
}
