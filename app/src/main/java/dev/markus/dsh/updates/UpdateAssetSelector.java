package dev.markus.dsh.updates;

import java.net.URI;
import java.util.List;
import java.util.Locale;



/**
 * Escolhe o APK da release e recusa URLs que não sejam do repositório
 * oficial. Classe pura para poder ser testada na JVM.
 */
public final class UpdateAssetSelector {

    private static final String OFFICIAL_HOST = "github.com";
    private static final String OFFICIAL_PATH_PREFIX =
            "/markus-aiassistant-gustassou/dsh-android-app/releases/download/";

    private UpdateAssetSelector() {
    }

    static UpdateAsset find(String version, List<UpdateAsset> assets) {
        String expected = "dsh-android-" + version + "-debug.apk";
        for (UpdateAsset asset : assets) {
            if (expected.equals(asset.name) && isAllowedDownloadUrl(asset.url)) {
                return asset;
            }
        }
        return null;
    }

    static boolean isAllowedDownloadUrl(String url) {
        if (url == null) {
            return false;
        }
        try {
            URI uri = new URI(url);
            return "https".equalsIgnoreCase(uri.getScheme())
                    && OFFICIAL_HOST.equalsIgnoreCase(uri.getHost())
                    && uri.getPath() != null
                    && uri.getPath().startsWith(OFFICIAL_PATH_PREFIX);
        } catch (Exception ignored) {
            return false;
        }
    }

    static String normalizeDigest(String raw) {
        if (raw == null) {
            return null;
        }
        String value = raw.trim().toLowerCase(Locale.ROOT);
        if (value.startsWith("sha256:")) {
            value = value.substring("sha256:".length());
        } else {
            return null;
        }
        if (value.isEmpty()) {
            return null;
        }
        for (int index = 0; index < value.length(); index++) {
            char c = value.charAt(index);
            if (!((c >= '0' && c <= '9') || (c >= 'a' && c <= 'f'))) {
                return null;
            }
        }
        return value;
    }
}
