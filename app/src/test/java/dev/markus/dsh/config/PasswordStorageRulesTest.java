package dev.markus.dsh.config;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class PasswordStorageRulesTest {

    @Test
    public void unreadableFlagWinsEvenWhenStoredValueIsEmpty() {
        assertEquals(AppConfig.PasswordStorage.UNREADABLE,
                AppConfig.classifyPassword("", true));
        assertEquals(AppConfig.PasswordStorage.UNREADABLE,
                AppConfig.classifyPassword(null, true));
    }

    @Test
    public void readableValuesStillClassifyByEnvelope() {
        assertEquals(AppConfig.PasswordStorage.EMPTY,
                AppConfig.classifyPassword("", false));
        assertEquals(AppConfig.PasswordStorage.EMPTY,
                AppConfig.classifyPassword(null, false));
        assertEquals(AppConfig.PasswordStorage.PLAINTEXT,
                AppConfig.classifyPassword("senha-antiga", false));
        String envelope = "v1:abcdefghijklmnop:abcdefghijklmnop";
        assertEquals(AppConfig.PasswordStorage.ENCRYPTED,
                AppConfig.classifyPassword(envelope, false));
    }
}
