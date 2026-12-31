package dev.markus.dsh.config;

import java.util.Arrays;
import java.util.Collections;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class AccessProfileSnapshotCodecTest {

    private static AccessProfileSnapshot snapshot() {
        AccessProfile pc = new AccessProfile(1L, "PC", "http://192.0.2.10:3080",
                Collections.singletonList("http://192.0.2.11:3080"),
                "usuario", "v1:abc:def", false);
        AccessProfile tel = new AccessProfile(2L, "Celular",
                "http://192.0.2.20:3080", Collections.emptyList(), "", "", false);
        return new AccessProfileSnapshot(Arrays.asList(pc, tel), 2L);
    }

    @Test
    public void storedRoundTripPreservesProfilesAndActive() {
        AccessProfileSnapshot original = snapshot();
        AccessProfileSnapshot decoded = AccessProfileSnapshotCodec.decodeStored(
                AccessProfileSnapshotCodec.encodeStored(original));
        assertNotNull(decoded);
        assertEquals(original, decoded);
        assertEquals(2L, decoded.activeId());
        assertEquals("Celular", decoded.active().name());
    }

    @Test
    public void portableRoundTripAndModeMismatchRejected() {
        AccessProfileSnapshot original = snapshot();
        String portable = AccessProfileSnapshotCodec.encodePortable(original);
        assertNotNull(AccessProfileSnapshotCodec.decodePortable(portable));
        assertNull(AccessProfileSnapshotCodec.decodeStored(portable));
        String stored = AccessProfileSnapshotCodec.encodeStored(original);
        assertNull(AccessProfileSnapshotCodec.decodePortable(stored));
    }

    @Test
    public void sameSnapshotEncodesIdenticallyAfterTheClockMoves() throws Exception {
        String first = AccessProfileSnapshotCodec.encodeStored(snapshot());
        Thread.sleep(1100L);
        String second = AccessProfileSnapshotCodec.encodeStored(snapshot());
        assertEquals(first, second);
        assertFalse(first.startsWith("#"));
        assertNotNull(AccessProfileSnapshotCodec.decodeStored(second));
    }

    @Test
    public void rejectsInvalidSnapshots() {
        assertNull(AccessProfileSnapshotCodec.decodeStored(null));
        assertNull(AccessProfileSnapshotCodec.decodeStored(""));
        String encoded = AccessProfileSnapshotCodec.encodeStored(snapshot());
        assertNull(AccessProfileSnapshotCodec.decodeStored(
                encoded.replace("mode=stored", "mode=outro")));
        assertNull(AccessProfileSnapshotCodec.decodeStored(
                encoded.replace("activeId=2", "activeId=9")));
        assertNull(AccessProfileSnapshotCodec.decodeStored(
                encoded.replace("version=1", "version=2")));
        AccessProfileSnapshot vazio = new AccessProfileSnapshot(
                Collections.emptyList(), 0L);
        assertNull(AccessProfileSnapshotCodec.decodeStored(
                AccessProfileSnapshotCodec.encodeStored(vazio)));
        StringBuilder huge = new StringBuilder();
        for (int i = 0; i < AccessProfileSnapshotCodec.MAX_CHARS + 1; i++) {
            huge.append('x');
        }
        assertNull(AccessProfileSnapshotCodec.decodeStored(huge.toString()));
        assertTrue(AccessProfileSnapshotCodec.isValid(snapshot()));
        assertFalse(AccessProfileSnapshotCodec.isValid(vazio));
    }
}
