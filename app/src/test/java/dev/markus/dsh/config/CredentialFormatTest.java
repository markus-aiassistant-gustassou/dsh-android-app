package dev.markus.dsh.config;

import org.junit.Test;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class CredentialFormatTest {

    @Test
    public void wrapsVersionIvAndCiphertextInBase64() {
        byte[] iv = new byte[]{1, 2, 3, 4};
        byte[] ciphertext = new byte[]{9, 8, 7, 6, 5};
        String encoded = CredentialFormat.encode(iv, ciphertext);

        assertTrue(encoded.startsWith("v1:"));
        assertTrue(CredentialFormat.isEnvelope(encoded));
        assertFalse(CredentialFormat.isEnvelope("senha-legada"));
        CredentialFormat.Parsed parsed = CredentialFormat.decode(encoded);
        assertNotNull(parsed);
        assertArrayEquals(iv, parsed.iv);
        assertArrayEquals(ciphertext, parsed.ciphertext);
    }

    @Test
    public void rejectsMissingPrefixOrMalformedPayload() {
        assertFalse(CredentialFormat.isEnvelope(null));
        assertFalse(CredentialFormat.isEnvelope(""));
        assertNull(CredentialFormat.decode("senha-legada"));
        assertNull(CredentialFormat.decode("v1:"));
        assertNull(CredentialFormat.decode("v1:aaaa"));
        assertNull(CredentialFormat.decode("v1:!!!:???"));
    }
}
