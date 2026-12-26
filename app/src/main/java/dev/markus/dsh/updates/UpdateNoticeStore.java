package dev.markus.dsh.updates;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Armazena o estado leve do aviso de atualizacao em um arquivo proprio, fora
 * das preferencias de configuracao limpas por Restaurar padroes.
 */
final class UpdateNoticeStore {

    private static final String FILE = "dsh_update_notice";
    private static final String KEY_LAST_CHECK = "lastUpdateCheckMs";
    private static final String KEY_AVAILABLE = "availableUpdateVersion";
    private static final String KEY_DISMISSED = "dismissedBannerVersion";
    private static final String KEY_LAST_NOTIFIED = "lastNotifiedVersion";
    private static final String KEY_ETAG = "releaseEtag";

    private UpdateNoticeStore() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext()
                .getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    static long lastCheckMs(Context context) {
        return prefs(context).getLong(KEY_LAST_CHECK, 0L);
    }

    static void setLastCheckMs(Context context, long value) {
        prefs(context).edit().putLong(KEY_LAST_CHECK, value).apply();
    }

    static String availableVersion(Context context) {
        String value = prefs(context).getString(KEY_AVAILABLE, "");
        return value == null ? "" : value;
    }

    static void setAvailableVersion(Context context, String version) {
        SharedPreferences.Editor editor = prefs(context).edit();
        if (version == null || version.isEmpty()) {
            editor.remove(KEY_AVAILABLE);
        } else {
            editor.putString(KEY_AVAILABLE, version);
        }
        editor.apply();
    }

    static void clearAvailableVersion(Context context) {
        prefs(context).edit().remove(KEY_AVAILABLE).apply();
    }

    static String dismissedVersion(Context context) {
        String value = prefs(context).getString(KEY_DISMISSED, "");
        return value == null ? "" : value;
    }

    static void setDismissedVersion(Context context, String version) {
        SharedPreferences.Editor editor = prefs(context).edit();
        if (version == null || version.isEmpty()) {
            editor.remove(KEY_DISMISSED);
        } else {
            editor.putString(KEY_DISMISSED, version);
        }
        editor.apply();
    }

    static String lastNotifiedVersion(Context context) {
        String value = prefs(context).getString(KEY_LAST_NOTIFIED, "");
        return value == null ? "" : value;
    }

    static void setLastNotifiedVersion(Context context, String version) {
        SharedPreferences.Editor editor = prefs(context).edit();
        if (version == null || version.isEmpty()) {
            editor.remove(KEY_LAST_NOTIFIED);
        } else {
            editor.putString(KEY_LAST_NOTIFIED, version);
        }
        editor.apply();
    }

    static void clearLastNotifiedVersion(Context context) {
        prefs(context).edit().remove(KEY_LAST_NOTIFIED).apply();
    }

    static String etag(Context context) {
        String value = prefs(context).getString(KEY_ETAG, "");
        return value == null ? "" : value;
    }

    static void setEtag(Context context, String value) {
        SharedPreferences.Editor editor = prefs(context).edit();
        if (value == null || value.isEmpty()) {
            editor.remove(KEY_ETAG);
        } else {
            editor.putString(KEY_ETAG, value);
        }
        editor.apply();
    }
}
