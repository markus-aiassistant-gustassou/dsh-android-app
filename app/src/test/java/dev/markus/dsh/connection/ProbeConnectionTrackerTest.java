package dev.markus.dsh.connection;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URL;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ProbeConnectionTrackerTest {

    private static final class DummyConnection extends HttpURLConnection {
        boolean disconnected;

        DummyConnection() throws IOException {
            super(new URL("http://192.0.2.1/"));
        }

        @Override
        public void disconnect() {
            disconnected = true;
        }

        @Override
        public boolean usingProxy() {
            return false;
        }

        @Override
        public void connect() {
        }
    }

    @Test
    public void disconnectsTheRegisteredConnectionAndClearsIt() throws IOException {
        ProbeConnectionTracker tracker = new ProbeConnectionTracker();
        DummyConnection first = new DummyConnection();
        tracker.accept(first);
        tracker.disconnect();
        assertTrue(first.disconnected);
        tracker.disconnect();
        assertTrue(first.disconnected);
        DummyConnection second = new DummyConnection();
        tracker.accept(second);
        tracker.accept(null);
        assertFalse(second.disconnected);
        tracker.disconnect();
        assertFalse(second.disconnected);
    }
}
