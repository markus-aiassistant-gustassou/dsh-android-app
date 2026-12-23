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
        return find(version, assets, true);
    }

    static UpdateAsset find(String version, List<UpdateAsset> assets,
                            boolean debugBuild) {
        if (assets == null) {
            return null;
        }
        String base = "dsh-android-" + version;
        String[] preferred = debugBuild
                ? new String[]{base + "-debug.apk", base + "-release.apk", base + ".apk"}
                : new String[]{base + "-release.apk", base + ".apk", base + "-debug.apk"};
        for (String name : preferred) {
            for (UpdateAsset asset : assets) {
                if (name.equals(asset.name) && isAllowedDownloadUrl(asset.url)) {
                    return asset;
                }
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

    static boolean isAllowedRedirectUrl(String url) {
        if (url == null) {
            return false;
        }
        try {
            URI uri = new URI(url);
            String host = uri.getHost();
            return "https".equalsIgnoreCase(uri.getScheme())
                    && host != null
                    && (OFFICIAL_HOST.equalsIgnoreCase(host)
                    || host.toLowerCase(Locale.ROOT).endsWith(".githubusercontent.com"));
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
        if (value.length() != 64) {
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
