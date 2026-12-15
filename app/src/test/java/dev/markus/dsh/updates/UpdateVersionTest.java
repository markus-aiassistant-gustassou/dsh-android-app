package dev.markus.dsh.updates;

import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;




public class UpdateVersionTest {

    @Test
    public void comparesVersionPartsNumerically() {
        assertTrue(UpdateVersion.compare("0.20.1", "0.20.0") > 0);
        assertTrue(UpdateVersion.compare("v0.21.0", "0.20.9") > 0);
        assertTrue(UpdateVersion.compare("1.0", "0.99.99") > 0);
        assertEquals(0, UpdateVersion.compare("v1.2.0", "1.2.0"));
    }

    @Test
    public void shorterVersionsUseZeroForMissingParts() {
        assertEquals(0, UpdateVersion.compare("1.2", "1.2.0"));
        assertTrue(UpdateVersion.compare("1.2.1", "1.2") > 0);
    }

    @Test
    public void isNewerRequiresAStrictlyGreaterVersion() {
        assertTrue(UpdateVersion.isNewer("v0.21.0", "0.20.0"));
        assertFalse(UpdateVersion.isNewer("v0.20.0", "0.20.0"));
        assertFalse(UpdateVersion.isNewer("v0.19.9", "0.20.0"));
    }

    @Test
    public void normalizesTheTagPrefix() {
        assertEquals("0.21.0", UpdateVersion.normalize(" V0.21.0 "));
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsInvalidVersion() {
        UpdateVersion.normalize("release-0.21");
    }
}
