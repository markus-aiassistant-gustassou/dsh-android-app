package dev.markus.dsh.downloads;

import org.junit.Test;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ActiveTempRegistryTest {

    @Test
    public void registerMakesTempActiveAndClearDeactivatesIt() {
        String path = "/cache/downloads/registry-a.tmp";
        assertFalse(ActiveTempRegistry.isActive(path));
        ActiveTempRegistry.register(path);
        try {
            assertTrue(ActiveTempRegistry.isActive(path));
        } finally {
            ActiveTempRegistry.clear(path);
        }
        assertFalse(ActiveTempRegistry.isActive(path));
    }

    @Test
    public void registeringTwiceStaysActiveUntilCleared() {
        String path = "/cache/downloads/registry-b.tmp";
        ActiveTempRegistry.register(path);
        ActiveTempRegistry.register(path);
        try {
            assertTrue(ActiveTempRegistry.isActive(path));
        } finally {
            ActiveTempRegistry.clear(path);
        }
        assertFalse(ActiveTempRegistry.isActive(path));
    }

    @Test
    public void nullAndEmptyPathsAreIgnored() {
        assertFalse(ActiveTempRegistry.isActive(null));
        assertFalse(ActiveTempRegistry.isActive(""));
        ActiveTempRegistry.register(null);
        ActiveTempRegistry.register("");
        ActiveTempRegistry.clear(null);
        ActiveTempRegistry.clear("");
        assertFalse(ActiveTempRegistry.isActive(null));
        assertFalse(ActiveTempRegistry.isActive(""));
    }

    @Test
    public void clearingUnknownPathIsHarmless() {
        String path = "/cache/downloads/registry-never-registered.tmp";
        ActiveTempRegistry.clear(path);
        assertFalse(ActiveTempRegistry.isActive(path));
    }
}
