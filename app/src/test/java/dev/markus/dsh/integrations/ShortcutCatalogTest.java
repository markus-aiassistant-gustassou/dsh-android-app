package dev.markus.dsh.integrations;

import java.util.List;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;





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

    @Test
    public void voiceAndNewChatShortcutsAppearOnlyWhenEnabled() {
        List<String> shortcuts = ShortcutCatalog.active(false, true, true);
        assertTrue(shortcuts.contains(ShortcutCatalog.ID_VOICE));
        assertTrue(shortcuts.contains(ShortcutCatalog.ID_NEW_CHAT));
        assertTrue(shortcuts.contains(ShortcutCatalog.ID_SETTINGS));
        assertFalse(shortcuts.contains(ShortcutCatalog.ID_RELOAD));

        List<String> disabled = ShortcutCatalog.active(true, false, false);
        assertFalse(disabled.contains(ShortcutCatalog.ID_VOICE));
        assertFalse(disabled.contains(ShortcutCatalog.ID_NEW_CHAT));
        assertTrue(disabled.contains(ShortcutCatalog.ID_SETTINGS));
    }
}
