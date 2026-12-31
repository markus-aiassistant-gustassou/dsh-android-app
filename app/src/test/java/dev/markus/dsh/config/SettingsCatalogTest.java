package dev.markus.dsh.config;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.junit.Test;
import dev.markus.dsh.R;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;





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
    public void cardByIdFindsEverySectionInOrder() {
        String[] expected = {
                SettingsCatalog.CARD_APPEARANCE,
                SettingsCatalog.CARD_SIDEBAR,
                SettingsCatalog.CARD_NOTIFICATIONS,
                SettingsCatalog.CARD_SCREEN_GESTURES,
                SettingsCatalog.CARD_SECURITY,
                SettingsCatalog.CARD_INTEGRATIONS,
                SettingsCatalog.CARD_ACCOUNT
        };
        List<SettingsCatalog.Card> cards = SettingsCatalog.cards();
        assertEquals(expected.length, cards.size());
        for (int i = 0; i < expected.length; i++) {
            assertEquals(expected[i], cards.get(i).id);
            SettingsCatalog.Card found = SettingsCatalog.cardById(expected[i]);
            assertNotNull("cartão ausente: " + expected[i], found);
            assertEquals(expected[i], found.id);
        }
    }

    @Test
    public void cardByIdReturnsNullForUnknownOrNull() {
        assertEquals(null, SettingsCatalog.cardById(null));
        assertEquals(null, SettingsCatalog.cardById(""));
        assertEquals(null, SettingsCatalog.cardById("desconhecido"));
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
    public void pluginAndSettingsSwipeHaveTheirOwnToggles() {
        assertEquals(true, hasRow(SettingsCatalog.CARD_SCREEN_GESTURES,
                ModuleId.PLUGIN_SWIPE));
        assertEquals(true, hasRow(SettingsCatalog.CARD_SCREEN_GESTURES,
                ModuleId.SETTINGS_SWIPE));
        for (SettingsCatalog.Card card : SettingsCatalog.cards()) {
            if (!SettingsCatalog.CARD_SCREEN_GESTURES.equals(card.id)) {
                continue;
            }
            for (SettingsCatalog.Row row : card.rows) {
                if (row.module == ModuleId.PLUGIN_SWIPE
                        || row.module == ModuleId.SETTINGS_SWIPE) {
                    assertEquals(SettingsCatalog.Type.MODULE_TOGGLE, row.type);
                    assertTrue(row.titleRes != 0);
                    assertTrue(row.summaryRes != 0);
                }
            }
        }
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
    public void confirmExitIsInTheScreenAndGesturesCard() {
        boolean found = false;
        for (SettingsCatalog.Card card : SettingsCatalog.cards()) {
            if (!SettingsCatalog.CARD_SCREEN_GESTURES.equals(card.id)) {
                continue;
            }
            for (SettingsCatalog.Row row : card.rows) {
                if (row.module == ModuleId.CONFIRM_EXIT) {
                    found = true;
                    assertEquals(SettingsCatalog.Type.MODULE_TOGGLE, row.type);
                    assertEquals(true, row.titleRes != 0);
                    assertEquals(true, row.summaryRes != 0);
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

    @Test
    public void phaseTwoRowsAreInTheExpectedCards() {
        assertEquals(true, hasRow(SettingsCatalog.CARD_APPEARANCE, ModuleId.MOBILE_SHELL));
        assertEquals(true, hasRow(SettingsCatalog.CARD_APPEARANCE, ModuleId.ENTER_NEWLINE));
        assertEquals(true, hasRow(SettingsCatalog.CARD_APPEARANCE, ModuleId.VOICE_INPUT));
        assertEquals(true, hasRow(SettingsCatalog.CARD_INTEGRATIONS, ModuleId.NATIVE_DOWNLOAD));
        assertEquals(true, hasRow(SettingsCatalog.CARD_ACCOUNT, ModuleId.SERVER_FAILOVER));
        assertEquals(true, hasRow(SettingsCatalog.CARD_ACCOUNT, ModuleId.WEB_COMPAT));
        assertEquals(true, hasRow(SettingsCatalog.CARD_SCREEN_GESTURES,
                ModuleId.TABLE_FULLSCREEN));
    }

    @Test
    public void transparentHandleIsInTheSidebarCard() {
        for (SettingsCatalog.Card card : SettingsCatalog.cards()) {
            if (!SettingsCatalog.CARD_SIDEBAR.equals(card.id)) {
                continue;
            }
            for (SettingsCatalog.Row row : card.rows) {
                if (row.module == ModuleId.SIDEBAR_TRANSPARENT_HANDLE) {
                    assertEquals(SettingsCatalog.Type.MODULE_TOGGLE, row.type);
                    assertEquals(ModuleId.SIDEBAR, row.parent);
                    assertEquals(true, row.titleRes != 0);
                    assertEquals(true, row.summaryRes != 0);
                }
            }
        }
        assertEquals(true, hasRow(SettingsCatalog.CARD_SIDEBAR,
                ModuleId.SIDEBAR_TRANSPARENT_HANDLE));
    }

    @Test
    public void topLandscapeIsInTheSidebarCard() {
        boolean found = false;
        for (SettingsCatalog.Card card : SettingsCatalog.cards()) {
            if (!SettingsCatalog.CARD_SIDEBAR.equals(card.id)) {
                continue;
            }
            for (SettingsCatalog.Row row : card.rows) {
                if (row.module == ModuleId.SIDEBAR_TOP_LANDSCAPE) {
                    found = true;
                    assertEquals(SettingsCatalog.Type.MODULE_TOGGLE, row.type);
                    assertEquals(ModuleId.SIDEBAR, row.parent);
                    assertEquals(true, row.titleRes != 0);
                    assertEquals(true, row.summaryRes != 0);
                }
            }
        }
        assertEquals(true, found);
    }

    @Test
    public void sidebarBarDragIsInTheSidebarCard() {
        boolean found = false;
        for (SettingsCatalog.Card card : SettingsCatalog.cards()) {
            if (!SettingsCatalog.CARD_SIDEBAR.equals(card.id)) {
                continue;
            }
            for (SettingsCatalog.Row row : card.rows) {
                if (row.module == ModuleId.SIDEBAR_BAR_DRAG) {
                    found = true;
                    assertEquals(SettingsCatalog.Type.MODULE_TOGGLE, row.type);
                    assertEquals(ModuleId.SIDEBAR, row.parent);
                    assertEquals(true, row.titleRes != 0);
                    assertEquals(true, row.summaryRes != 0);
                }
            }
        }
        assertEquals(true, found);
    }

    @Test
    public void enterNewLineIsIndependentFromMobileShell() {
        for (SettingsCatalog.Card card : SettingsCatalog.cards()) {
            for (SettingsCatalog.Row row : card.rows) {
                if (row.module == ModuleId.ENTER_NEWLINE) {
                    assertEquals(null, row.parent);
                }
            }
        }
    }

    @Test
    public void addressesAndDiagnosticsAreActionsInTheAccountCard() {
        boolean addresses = false;
        boolean diagnostics = false;
        for (SettingsCatalog.Card card : SettingsCatalog.cards()) {
            if (!SettingsCatalog.CARD_ACCOUNT.equals(card.id)) {
                continue;
            }
            for (SettingsCatalog.Row row : card.rows) {
                if (SettingsCatalog.ACTION_ADDRESSES.equals(row.id)) {
                    addresses = row.type == SettingsCatalog.Type.ACTION;
                }
                if (SettingsCatalog.ACTION_DIAGNOSTICS.equals(row.id)) {
                    diagnostics = row.type == SettingsCatalog.Type.ACTION;
                }
            }
        }
        assertEquals(true, addresses);
        assertEquals(true, diagnostics);
    }

    @Test
    public void accessProfilesIsAnActionInTheAccountCardBeforeAddresses() {
        int accessProfilesIndex = -1;
        int addressesIndex = -1;
        for (SettingsCatalog.Card card : SettingsCatalog.cards()) {
            if (!SettingsCatalog.CARD_ACCOUNT.equals(card.id)) {
                continue;
            }
            for (int index = 0; index < card.rows.size(); index++) {
                SettingsCatalog.Row row = card.rows.get(index);
                if (SettingsCatalog.ACTION_ACCESS_PROFILES.equals(row.id)) {
                    assertEquals(SettingsCatalog.Type.ACTION, row.type);
                    accessProfilesIndex = index;
                }
                if (SettingsCatalog.ACTION_ADDRESSES.equals(row.id)) {
                    addressesIndex = index;
                }
            }
        }
        assertEquals(true, accessProfilesIndex >= 0);
        assertEquals(true, addressesIndex > accessProfilesIndex);
    }

    @Test
    public void updateTogglesAreInTheAccountCard() {
        int notifyIndex = -1;
        int bannerIndex = -1;
        int androidIndex = -1;
        for (SettingsCatalog.Card card : SettingsCatalog.cards()) {
            if (!SettingsCatalog.CARD_ACCOUNT.equals(card.id)) {
                continue;
            }
            for (int index = 0; index < card.rows.size(); index++) {
                SettingsCatalog.Row row = card.rows.get(index);
                if (row.module == ModuleId.UPDATE_NOTIFY) {
                    notifyIndex = index;
                    assertEquals(SettingsCatalog.Type.MODULE_TOGGLE, row.type);
                } else if (row.module == ModuleId.UPDATE_BANNER) {
                    bannerIndex = index;
                    assertEquals(SettingsCatalog.Type.MODULE_TOGGLE, row.type);
                    assertEquals(ModuleId.UPDATE_NOTIFY, row.parent);
                } else if (row.module == ModuleId.UPDATE_NOTIFY_ANDROID) {
                    androidIndex = index;
                    assertEquals(SettingsCatalog.Type.MODULE_TOGGLE, row.type);
                    assertEquals(ModuleId.UPDATE_NOTIFY, row.parent);
                }
            }
        }
        assertEquals(true, notifyIndex >= 0);
        assertEquals(true, bannerIndex > notifyIndex);
        assertEquals(true, androidIndex > bannerIndex);
    }

    @Test
    public void checkUpdateChangelogAndResetAreNotInTheAccountCard() {
        for (SettingsCatalog.Card card : SettingsCatalog.cards()) {
            if (!SettingsCatalog.CARD_ACCOUNT.equals(card.id)) {
                continue;
            }
            for (SettingsCatalog.Row row : card.rows) {
                assertEquals(false, SettingsCatalog.ACTION_UPDATE.equals(row.id));
                assertEquals(false, SettingsCatalog.ACTION_CHANGELOG.equals(row.id));
                assertEquals(false, SettingsCatalog.ACTION_RESET.equals(row.id));
            }
        }
    }

    @Test
    public void exportAndImportAreActionsInTheAccountCard() {
        boolean exportProfiles = false;
        boolean importProfiles = false;
        for (SettingsCatalog.Card card : SettingsCatalog.cards()) {
            if (!SettingsCatalog.CARD_ACCOUNT.equals(card.id)) {
                continue;
            }
            for (SettingsCatalog.Row row : card.rows) {
                if (SettingsCatalog.ACTION_EXPORT_PROFILES.equals(row.id)) {
                    exportProfiles = row.type == SettingsCatalog.Type.ACTION;
                }
                if (SettingsCatalog.ACTION_IMPORT_PROFILES.equals(row.id)) {
                    importProfiles = row.type == SettingsCatalog.Type.ACTION;
                }
            }
        }
        assertEquals(true, exportProfiles);
        assertEquals(true, importProfiles);
    }

    @Test
    public void exportProfilePasswordsToggleIsInAccountProfilesGroupBeforeExport() {
        int toggleIndex = -1;
        int exportIndex = -1;
        for (SettingsCatalog.Card card : SettingsCatalog.cards()) {
            if (!SettingsCatalog.CARD_ACCOUNT.equals(card.id)) {
                continue;
            }
            for (int index = 0; index < card.rows.size(); index++) {
                SettingsCatalog.Row row = card.rows.get(index);
                if (row.module == ModuleId.EXPORT_PROFILE_PASSWORDS) {
                    toggleIndex = index;
                    assertEquals(SettingsCatalog.Type.MODULE_TOGGLE, row.type);
                    assertEquals(null, row.parent);
                    assertEquals(true, row.titleRes != 0);
                    assertEquals(true, row.summaryRes != 0);
                    assertEquals(R.string.group_account_profiles, row.groupTitleRes);
                }
                if (SettingsCatalog.ACTION_EXPORT_PROFILES.equals(row.id)) {
                    exportIndex = index;
                }
            }
        }
        assertEquals(true, toggleIndex >= 0);
        assertEquals(true, exportIndex > toggleIndex);
    }

    @Test
    public void notifyPrivateIsInTheSecurityCard() {
        assertEquals(true, hasRow(SettingsCatalog.CARD_SECURITY, ModuleId.NOTIFY_PRIVATE));
        assertEquals(false, hasRow(SettingsCatalog.CARD_NOTIFICATIONS, ModuleId.NOTIFY_PRIVATE));
        for (SettingsCatalog.Card card : SettingsCatalog.cards()) {
            for (SettingsCatalog.Row row : card.rows) {
                if (row.module == ModuleId.NOTIFY_PRIVATE) {
                    assertEquals(SettingsCatalog.Type.MODULE_TOGGLE, row.type);
                    assertEquals(ModuleId.NOTIFICATIONS, row.parent);
                }
            }
        }
    }

    @Test
    public void securityOptionsAreInTheSecurityCard() {
        assertEquals(true, hasRow(SettingsCatalog.CARD_SECURITY, ModuleId.LOCK_CONFIRM_DISABLE));
        assertEquals(true, hasRow(SettingsCatalog.CARD_SECURITY,
                ModuleId.LOCK_HIDE_NOTIFICATION_ACTIONS));
        assertEquals(true, hasRow(SettingsCatalog.CARD_SECURITY,
                ModuleId.LOCK_SECURE_SCREEN));
        assertEquals(true, hasRow(SettingsCatalog.CARD_SECURITY, ModuleId.SECURITY_WARNINGS));
        for (SettingsCatalog.Card card : SettingsCatalog.cards()) {
            for (SettingsCatalog.Row row : card.rows) {
                if (row.module == ModuleId.LOCK_CONFIRM_DISABLE
                        || row.module == ModuleId.LOCK_HIDE_NOTIFICATION_ACTIONS
                        || row.module == ModuleId.LOCK_SECURE_SCREEN) {
                    assertEquals(SettingsCatalog.Type.MODULE_TOGGLE, row.type);
                    assertEquals(ModuleId.APP_LOCK, row.parent);
                    assertEquals(true, row.titleRes != 0);
                    assertEquals(true, row.summaryRes != 0);
                }
                if (row.module == ModuleId.SECURITY_WARNINGS) {
                    assertEquals(SettingsCatalog.Type.MODULE_TOGGLE, row.type);
                    assertEquals(null, row.parent);
                    assertEquals(true, row.titleRes != 0);
                    assertEquals(true, row.summaryRes != 0);
                }
            }
        }
    }

    @Test
    public void accentColorIsRightAfterThemeInAppearance() {
        int themeIndex = -1;
        int accentIndex = -1;
        for (SettingsCatalog.Card card : SettingsCatalog.cards()) {
            if (!SettingsCatalog.CARD_APPEARANCE.equals(card.id)) {
                continue;
            }
            for (int index = 0; index < card.rows.size(); index++) {
                SettingsCatalog.Row row = card.rows.get(index);
                if (SettingsCatalog.CHOICE_THEME.equals(row.id)) {
                    themeIndex = index;
                } else if (SettingsCatalog.CHOICE_ACCENT.equals(row.id)) {
                    accentIndex = index;
                    assertEquals(SettingsCatalog.Type.CHOICE, row.type);
                    assertEquals(null, row.parent);
                    assertEquals(true, row.titleRes != 0);
                    assertEquals(true, row.summaryRes != 0);
                }
            }
        }
        assertEquals(true, themeIndex >= 0);
        assertEquals(themeIndex + 1, accentIndex);
    }

    @Test
    public void appearanceRowsHaveThreeContiguousGroupsAndKeepOrder() {
        java.util.List<String> ids = new java.util.ArrayList<>();
        java.util.List<Integer> groups = new java.util.ArrayList<>();
        for (SettingsCatalog.Card card : SettingsCatalog.cards()) {
            if (!SettingsCatalog.CARD_APPEARANCE.equals(card.id)) {
                continue;
            }
            for (SettingsCatalog.Row row : card.rows) {
                ids.add(row.id);
                assertEquals(true, row.groupTitleRes != 0);
                groups.add(row.groupTitleRes);
            }
        }
        assertEquals(java.util.Arrays.asList(
                SettingsCatalog.CHOICE_THEME,
                SettingsCatalog.CHOICE_ACCENT,
                ModuleId.TOUCH.key(),
                SettingsCatalog.CHOICE_TEXT_SIZE,
                ModuleId.HAPTIC_FEEDBACK.key(),
                ModuleId.MOBILE_SHELL.key(),
                ModuleId.ENTER_NEWLINE.key(),
                ModuleId.VOICE_INPUT.key()), ids);
        assertEquals(groups.get(0), groups.get(1));
        assertEquals(groups.get(2), groups.get(3));
        assertEquals(groups.get(3), groups.get(4));
        assertEquals(groups.get(5), groups.get(6));
        assertEquals(groups.get(6), groups.get(7));
        assertEquals(false, groups.get(0) == groups.get(2));
        assertEquals(false, groups.get(2) == groups.get(5));
    }

    @Test
    public void everyRowHasAGroupAndGroupsNeverInterleave() {
        for (SettingsCatalog.Card card : SettingsCatalog.cards()) {
            int lastGroup = 0;
            java.util.Set<Integer> closed = new java.util.HashSet<>();
            for (SettingsCatalog.Row row : card.rows) {
                assertEquals(true, row.groupTitleRes != 0);
                if (lastGroup != 0 && row.groupTitleRes != lastGroup) {
                    closed.add(lastGroup);
                    assertEquals(false, closed.contains(row.groupTitleRes));
                    lastGroup = row.groupTitleRes;
                } else if (lastGroup == 0) {
                    lastGroup = row.groupTitleRes;
                }
            }
        }
    }

    private static boolean hasRow(String cardId, ModuleId module) {
        for (SettingsCatalog.Card card : SettingsCatalog.cards()) {
            if (!cardId.equals(card.id)) {
                continue;
            }
            for (SettingsCatalog.Row row : card.rows) {
                if (row.module == module) {
                    return true;
                }
            }
        }
        return false;
    }
}
