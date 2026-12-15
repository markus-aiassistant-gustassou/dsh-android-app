package dev.markus.dsh;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.junit.Test;

public class ShortcutCatalogTest {

    @Test
    public void settingsShortcutIsAlwaysPresent() {
        List<String> shortcuts = ShortcutCatalog.active(false);
        assertEquals(1, shortcuts.size());
        assertTrue(shortcuts.contains(ShortcutCatalog.ID_SETTINGS));
        assertFalse(shortcuts.contains(ShortcutCatalog.ID_RELOAD));
    }

    @Test
    public void reloadShortcutAppearsWhenEnabled() {
        List<String> shortcuts = ShortcutCatalog.active(true);
        assertTrue(shortcuts.contains(ShortcutCatalog.ID_SETTINGS));
        assertTrue(shortcuts.contains(ShortcutCatalog.ID_RELOAD));
    }
}
