package dev.markus.dsh.web;

import org.junit.Test;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ExternalLinkRulesTest {

    @Test
    public void acceptsWebMailAndTelephoneSchemes() {
        assertTrue(ExternalLinkRules.isAllowedScheme("http"));
        assertTrue(ExternalLinkRules.isAllowedScheme("https"));
        assertTrue(ExternalLinkRules.isAllowedScheme("mailto"));
        assertTrue(ExternalLinkRules.isAllowedScheme("tel"));
        assertTrue(ExternalLinkRules.isAllowedScheme("HTTPS"));
        assertTrue(ExternalLinkRules.isAllowedScheme("MailTo"));
    }

    @Test
    public void rejectsDangerousOrUnsupportedSchemes() {
        assertFalse(ExternalLinkRules.isAllowedScheme(null));
        assertFalse(ExternalLinkRules.isAllowedScheme(""));
        assertFalse(ExternalLinkRules.isAllowedScheme("javascript"));
        assertFalse(ExternalLinkRules.isAllowedScheme("file"));
        assertFalse(ExternalLinkRules.isAllowedScheme("content"));
        assertFalse(ExternalLinkRules.isAllowedScheme("intent"));
        assertFalse(ExternalLinkRules.isAllowedScheme("data"));
        assertFalse(ExternalLinkRules.isAllowedScheme("blob"));
        assertFalse(ExternalLinkRules.isAllowedScheme("ftp"));
    }
}
