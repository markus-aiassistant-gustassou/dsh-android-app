package dev.markus.dsh;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.junit.Test;

public class SettingsCatalogTest {

    @Test
    public void everyModuleAppearsExactlyOnce() {
        Map<ModuleId, Integer> counts = new EnumMap<>(ModuleId.class);
        for (SettingsCatalog.Card card : SettingsCatalog.cards()) {
            if (card.master != null) {
                counts.merge(card.master, 1, Integer::sum);
            }
            for (SettingsCatalog.Row row : card.rows) {
                if (row.module != null) {
                    counts.merge(row.module, 1, Integer::sum);
                }
            }
        }
        for (ModuleId id : ModuleId.values()) {
            assertNotNull("módulo ausente: " + id, counts.get(id));
            assertEquals("módulo duplicado: " + id, Integer.valueOf(1), counts.get(id));
        }
    }

    @Test
    public void catalogHasSevenCards() {
        List<SettingsCatalog.Card> cards = SettingsCatalog.cards();
        assertEquals(7, cards.size());
    }

    @Test
    public void masterCardsAreTheExpectedOnes() {
        for (SettingsCatalog.Card card : SettingsCatalog.cards()) {
            if (SettingsCatalog.CARD_SIDEBAR.equals(card.id)) {
                assertEquals(ModuleId.SIDEBAR, card.master);
            } else if (SettingsCatalog.CARD_NOTIFICATIONS.equals(card.id)) {
                assertEquals(ModuleId.NOTIFICATIONS, card.master);
            } else if (SettingsCatalog.CARD_SECURITY.equals(card.id)) {
                assertEquals(ModuleId.APP_LOCK, card.master);
            }
        }
    }

    @Test
    public void panelSwipeIsInTheScreenAndGesturesCard() {
        boolean found = false;
        for (SettingsCatalog.Card card : SettingsCatalog.cards()) {
            if (!SettingsCatalog.CARD_SCREEN_GESTURES.equals(card.id)) {
                continue;
            }
            for (SettingsCatalog.Row row : card.rows) {
                if (row.module == ModuleId.PANEL_SWIPE) {
                    found = true;
                    assertEquals(SettingsCatalog.Type.MODULE_TOGGLE, row.type);
                }
            }
        }
        assertEquals(true, found);
    }

    @Test
    public void backClosesPanelsIsInTheScreenAndGesturesCard() {
        boolean found = false;
        for (SettingsCatalog.Card card : SettingsCatalog.cards()) {
            if (!SettingsCatalog.CARD_SCREEN_GESTURES.equals(card.id)) {
                continue;
            }
            for (SettingsCatalog.Row row : card.rows) {
                if (row.module == ModuleId.BACK_CLOSES_PANELS) {
                    found = true;
                    assertEquals(SettingsCatalog.Type.MODULE_TOGGLE, row.type);
                }
            }
        }
        assertEquals(true, found);
    }

    @Test
    public void autoReconnectIsInTheAccountCard() {
        boolean found = false;
        for (SettingsCatalog.Card card : SettingsCatalog.cards()) {
            if (!SettingsCatalog.CARD_ACCOUNT.equals(card.id)) {
                continue;
            }
            for (SettingsCatalog.Row row : card.rows) {
                if (row.module == ModuleId.AUTO_RECONNECT) {
                    found = true;
                    assertEquals(SettingsCatalog.Type.MODULE_TOGGLE, row.type);
                }
            }
        }
        assertEquals(true, found);
    }

    @Test
    public void webViewRecoveryIsInTheAccountCard() {
        boolean found = false;
        for (SettingsCatalog.Card card : SettingsCatalog.cards()) {
            if (!SettingsCatalog.CARD_ACCOUNT.equals(card.id)) {
                continue;
            }
            for (SettingsCatalog.Row row : card.rows) {
                if (row.module == ModuleId.WEBVIEW_RECOVERY) {
                    found = true;
                    assertEquals(SettingsCatalog.Type.MODULE_TOGGLE, row.type);
                }
            }
        }
        assertEquals(true, found);
    }

    @Test
    public void smartBackgroundIsInTheNotificationsCard() {
        boolean found = false;
        for (SettingsCatalog.Card card : SettingsCatalog.cards()) {
            if (!SettingsCatalog.CARD_NOTIFICATIONS.equals(card.id)) {
                continue;
            }
            for (SettingsCatalog.Row row : card.rows) {
                if (row.module == ModuleId.NOTIFY_BACKGROUND_SMART) {
                    found = true;
                    assertEquals(SettingsCatalog.Type.MODULE_TOGGLE, row.type);
                    assertEquals(ModuleId.NOTIFY_BACKGROUND, row.parent);
                }
            }
        }
        assertEquals(true, found);
    }
}
