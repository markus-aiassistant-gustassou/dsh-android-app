package dev.markus.dsh.web;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class NotifyBridgeRulesTest {

    private static Set<String> origins(String... values) {
        return new LinkedHashSet<>(Arrays.asList(values));
    }

    @Test
    public void firstRegistrationDoesNotRemoveAnExistingListener() {
        Set<String> next = origins("http://192.0.2.1:3080");
        assertTrue(NotifyBridgeRules.needsRegistration(null, next));
        assertFalse(NotifyBridgeRules.needsRemoval(null));
    }

    @Test
    public void unchangedOriginsDoNotReregisterOnResume() {
        Set<String> current = origins("http://192.0.2.1:3080");
        Set<String> next = origins("http://192.0.2.1:3080");
        assertFalse(NotifyBridgeRules.needsRegistration(current, next));
        assertTrue(NotifyBridgeRules.needsRemoval(current));
    }

    @Test
    public void changedOriginsReregisterAndReloadLoadedPage() {
        Set<String> current = origins("http://192.0.2.1:3080");
        Set<String> next = origins("http://192.0.2.1:3080", "http://192.0.2.2:3080");
        assertTrue(NotifyBridgeRules.needsRegistration(current, next));
        assertTrue(NotifyBridgeRules.needsRemoval(current));
        assertTrue(NotifyBridgeRules.shouldReload(true));
        assertFalse(NotifyBridgeRules.shouldReload(false));
    }

    @Test
    public void firstRegistrationOnLoadedPageStillNeedsReload() {
        assertTrue(NotifyBridgeRules.shouldReload(false, true));
        assertFalse(NotifyBridgeRules.shouldReload(false, false));
        assertTrue(NotifyBridgeRules.shouldReload(true, true));
        assertTrue(NotifyBridgeRules.shouldReload(true, false));
    }

    @Test
    public void emptyOriginsStillDetectedAsChange() {
        Set<String> current = origins("http://192.0.2.1:3080");
        Set<String> next = Collections.emptySet();
        assertTrue(NotifyBridgeRules.needsRegistration(current, next));
    }
}
