package dev.markus.dsh.updates;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;





public class UpdateAssetSelectorTest {

    private static final String VALID_URL =
            "https://github.com/markus-aiassistant-gustassou/dsh-android-app/"
                    + "releases/download/v0.21.0/dsh-android-0.21.0-debug.apk";
    private static final String SHA256 =
            "0123456789abcdef0123456789abcdef"
                    + "0123456789abcdef0123456789abcdef";

    private static UpdateAsset asset(String name) {
        String url = "https://github.com/markus-aiassistant-gustassou/dsh-android-app/"
                + "releases/download/v0.21.0/" + name;
        return new UpdateAsset(name, url, 100, null);
    }

    @Test
    public void choosesTheExpectedApk() {
        List<UpdateAsset> assets = Arrays.asList(
                new UpdateAsset("dsh-android-0.21.0-debug.apk", VALID_URL, 100, null),
                new UpdateAsset("readme.txt", VALID_URL, 10, null));
        UpdateAsset selected = UpdateAssetSelector.find("0.21.0", assets);
        assertEquals("dsh-android-0.21.0-debug.apk", selected.name);
    }

    @Test
    public void rejectsMissingOrWrongAssets() {
        assertNull(UpdateAssetSelector.find("0.21.0", Collections.emptyList()));
        assertNull(UpdateAssetSelector.find("0.21.0", Collections.singletonList(
                new UpdateAsset("dsh-android-0.20.0-debug.apk", VALID_URL, 100, null))));
    }

    @Test
    public void rejectsUrlOutsideTheOfficialRepository() {
        List<UpdateAsset> assets = Collections.singletonList(
                new UpdateAsset("dsh-android-0.21.0-debug.apk",
                        "https://example.com/dsh-android-0.21.0-debug.apk", 100, null));
        assertNull(UpdateAssetSelector.find("0.21.0", assets));
    }

    @Test
    public void normalizesSha256Digest() {
        assertEquals(SHA256,
                UpdateAssetSelector.normalizeDigest(
                        "sha256:" + SHA256.toUpperCase(Locale.ROOT)));
        assertNull(UpdateAssetSelector.normalizeDigest("sha256:" + SHA256.substring(1)));
        assertNull(UpdateAssetSelector.normalizeDigest("sha256:" + SHA256 + "0"));
        assertNull(UpdateAssetSelector.normalizeDigest("sha256:ABCDEF"));
        assertNull(UpdateAssetSelector.normalizeDigest(""));
        assertNull(UpdateAssetSelector.normalizeDigest("md5:1234"));
    }

    @Test
    public void choosesTheApkForTheCurrentBuildType() {
        List<UpdateAsset> assets = Arrays.asList(
                asset("dsh-android-0.21.0-release.apk"),
                asset("dsh-android-0.21.0-debug.apk"),
                asset("dsh-android-0.21.0.apk"));
        assertEquals("dsh-android-0.21.0-debug.apk",
                UpdateAssetSelector.find("0.21.0", assets, true).name);
        assertEquals("dsh-android-0.21.0-release.apk",
                UpdateAssetSelector.find("0.21.0", assets, false).name);
    }

    @Test
    public void releaseFallsBackToPlainButNeverDebug() {
        assertEquals("dsh-android-0.21.0.apk",
                UpdateAssetSelector.find("0.21.0",
                        Arrays.asList(asset("dsh-android-0.21.0.apk"),
                                asset("dsh-android-0.21.0-debug.apk")),
                        false).name);
        assertNull("build release nunca instala APK debug",
                UpdateAssetSelector.find("0.21.0",
                        Collections.singletonList(
                                asset("dsh-android-0.21.0-debug.apk")),
                        false));
    }

    @Test
    public void acceptsTheOfficialReleaseUrl() {
        assertTrue(UpdateAssetSelector.isAllowedDownloadUrl(VALID_URL));
    }

    @Test
    public void acceptsGithubRedirectHostsOnly() {
        assertTrue(UpdateAssetSelector.isAllowedRedirectUrl(
                "https://objects.githubusercontent.com/github-production-release-asset-2e65be/1"));
        assertTrue(UpdateAssetSelector.isAllowedRedirectUrl(VALID_URL));
        assertFalse(UpdateAssetSelector.isAllowedRedirectUrl(
                "https://example.com/dsh-android-0.21.0-debug.apk"));
        assertFalse(UpdateAssetSelector.isAllowedRedirectUrl(
                "http://objects.githubusercontent.com/asset"));
        assertFalse(UpdateAssetSelector.isAllowedRedirectUrl(null));
    }
}
