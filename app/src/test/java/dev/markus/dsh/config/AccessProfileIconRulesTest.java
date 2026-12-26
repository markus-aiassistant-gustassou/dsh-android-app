package dev.markus.dsh.config;

import org.junit.Test;
import static org.junit.Assert.assertEquals;

public class AccessProfileIconRulesTest {

    @Test
    public void recognizesComputerPhoneHomeAndWorkNames() {
        assertEquals(AccessProfileIconRules.Kind.COMPUTER,
                AccessProfileIconRules.kindForName("Computador"));
        assertEquals(AccessProfileIconRules.Kind.COMPUTER,
                AccessProfileIconRules.kindForName("PC da sala"));
        assertEquals(AccessProfileIconRules.Kind.PHONE,
                AccessProfileIconRules.kindForName("Celular"));
        assertEquals(AccessProfileIconRules.Kind.PHONE,
                AccessProfileIconRules.kindForName("Moto G52"));
        assertEquals(AccessProfileIconRules.Kind.HOME,
                AccessProfileIconRules.kindForName("Casa"));
        assertEquals(AccessProfileIconRules.Kind.WORK,
                AccessProfileIconRules.kindForName("Trabalho"));
    }

    @Test
    public void ignoresCaseAndAccents() {
        assertEquals(AccessProfileIconRules.Kind.WORK,
                AccessProfileIconRules.kindForName("ESCRITÓRIO"));
        assertEquals(AccessProfileIconRules.Kind.COMPUTER,
                AccessProfileIconRules.kindForName("NOTEBOOK"));
    }

    @Test
    public void firstRecognizedWordDecidesTheIcon() {
        assertEquals(AccessProfileIconRules.Kind.PHONE,
                AccessProfileIconRules.kindForName("Celular do trabalho"));
        assertEquals(AccessProfileIconRules.Kind.COMPUTER,
                AccessProfileIconRules.kindForName("Computador do escritorio"));
        assertEquals(AccessProfileIconRules.Kind.HOME,
                AccessProfileIconRules.kindForName("Casa e trabalho"));
    }

    @Test
    public void unknownEmptyAndNullNamesFallBackToAccount() {
        assertEquals(AccessProfileIconRules.Kind.ACCOUNT,
                AccessProfileIconRules.kindForName("Princesa"));
        assertEquals(AccessProfileIconRules.Kind.ACCOUNT,
                AccessProfileIconRules.kindForName(""));
        assertEquals(AccessProfileIconRules.Kind.ACCOUNT,
                AccessProfileIconRules.kindForName(null));
    }
}
