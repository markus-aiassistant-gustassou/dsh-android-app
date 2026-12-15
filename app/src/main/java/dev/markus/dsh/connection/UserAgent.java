package dev.markus.dsh.connection;

import android.content.Context;
import android.webkit.WebSettings;

/**
 * User-Agent do WebView usado no teste de conexão, no failover e nos downloads.
 */
public final class UserAgent {

    private UserAgent() {
    }

    public static String defaultUserAgent(Context context) {
        try {
            return WebSettings.getDefaultUserAgent(context);
        } catch (Exception unavailable) {
            return System.getProperty("http.agent", "");
        }
    }
}
