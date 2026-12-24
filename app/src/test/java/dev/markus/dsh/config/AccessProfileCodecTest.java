package dev.markus.dsh.config;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class AccessProfileCodecTest {

    @Test
    public void roundTripPreservesAllFields() {
        List<String> alternatives = Arrays.asList(
                "http://192.0.2.11:3080", "http://192.0.2.12:3080");
        AccessProfile profile = new AccessProfile(2L, "Casa",
                "http://192.0.2.10:3080", alternatives, "usuario",
                "v1:abc:def", true);

        String encoded = AccessProfileCodec.encode(profile);
        AccessProfile decoded = AccessProfileCodec.decode(2L, encoded);

        assertNotNull(decoded);
        assertEquals(2L, decoded.id());
        assertEquals("Casa", decoded.name());
        assertEquals("http://192.0.2.10:3080", decoded.url());
        assertEquals(alternatives, decoded.alternativeUrls());
        assertEquals("usuario", decoded.username());
        assertEquals("v1:abc:def", decoded.storedPassword());
        assertTrue(decoded.passwordUnreadable());
    }

    @Test
    public void roundTripHandlesAccentsSpacesAndAlternatives() {
        AccessProfile profile = new AccessProfile(1L, "Meu PC",
                "http://192.0.2.10:3080", Arrays.asList(
                        "http://192.0.2.11:3080/path",
                        "http://192.0.2.12:3080"),
                "usuario com espaco", "senha=cx:yz", false);

        AccessProfile decoded = AccessProfileCodec.decode(1L,
                AccessProfileCodec.encode(profile));

        assertNotNull(decoded);
        assertEquals("Meu PC", decoded.name());
        assertEquals("usuario com espaco", decoded.username());
        assertEquals("senha=cx:yz", decoded.storedPassword());
        assertFalse(decoded.passwordUnreadable());
        assertEquals(profile.alternativeUrls(), decoded.alternativeUrls());
    }

    @Test
    public void decodeRejectsInvalidAndCorruptedRecords() {
        String valid = AccessProfileCodec.encode(new AccessProfile(1L, "PC",
                "http://192.0.2.10:3080", Collections.emptyList(),
                "", "", false));

        assertNull(AccessProfileCodec.decode(1L, null));
        assertNull(AccessProfileCodec.decode(1L, ""));
        assertNull(AccessProfileCodec.decode(0L, valid));
        assertNull(AccessProfileCodec.decode(1L, valid.replace("version=1", "version=2")));
        assertNull(AccessProfileCodec.decode(1L,
                "version=1\nname=PC\nurl=ftp\\://192.0.2.10\n"));
        assertNull(AccessProfileCodec.decode(1L,
                "version=1\nname=\nurl=http\\://192.0.2.10:3080\n"));
        assertNull(AccessProfileCodec.decode(1L,
                "version=1\nname=\\uZZZZ\nurl=http\\://192.0.2.10:3080\n"));
    }
}
