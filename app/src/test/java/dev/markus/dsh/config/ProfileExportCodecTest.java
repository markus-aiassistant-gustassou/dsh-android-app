package dev.markus.dsh.config;

import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class ProfileExportCodecTest {

    private static final String PAYLOAD =
            "version=2\ncount=1\nprofile.0=version%3D1%0Aname%3DNoite\n";

    @Test
    public void roundTripWithCorrectPassword() {
        String envelope = ProfileExportCodec.encrypt(PAYLOAD, "senha-teste".toCharArray());
        assertTrue(ProfileExportCodec.isEncrypted(envelope));
        assertFalse(envelope.contains("Noite"));
        assertEquals(PAYLOAD,
                ProfileExportCodec.decrypt(envelope, "senha-teste".toCharArray()));
    }

    @Test
    public void wrongPasswordAndTamperingReturnNull() {
        String envelope = ProfileExportCodec.encrypt(PAYLOAD, "certa".toCharArray());
        assertNull(ProfileExportCodec.decrypt(envelope, "errada".toCharArray()));
        int at = envelope.indexOf("payload=");
        assertTrue(at >= 0);
        String tampered = envelope.substring(0, at + 8) + "A"
                + envelope.substring(at + 9);
        assertNull(ProfileExportCodec.decrypt(tampered, "certa".toCharArray()));
        assertNull(ProfileExportCodec.decrypt("lixo", "certa".toCharArray()));
        assertNull(ProfileExportCodec.decrypt(envelope, "ab".toCharArray()));
    }

    @Test
    public void shortPasswordIsRejectedOnEncryptAndLegacyIsDetected() {
        try {
            ProfileExportCodec.encrypt(PAYLOAD, "ab".toCharArray());
            org.junit.Assert.fail("senha curta deveria ser recusada");
        } catch (IllegalArgumentException expected) {
            // recusada
        }
        assertFalse(ProfileExportCodec.isEncrypted("version=1\ncount=0\n"));
        assertFalse(ProfileExportCodec.isEncrypted(null));
        assertFalse(ProfileExportCodec.isEncrypted("lixo"));
        assertNotNull(ProfileExportCodec.encrypt(PAYLOAD, "abcd".toCharArray()));
    }
}
