package dev.markus.dsh.updates;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;





public class UpdateAssetSelectorTest {

    private static final String VALID_URL =
            "https://github.com/markus-aiassistant-gustassou/dsh-android-app/"
                    + "releases/download/v0.21.0/dsh-android-0.21.0-debug.apk";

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
        assertEquals("abcdef",
                UpdateAssetSelector.normalizeDigest("sha256:ABCDEF"));
        assertNull(UpdateAssetSelector.normalizeDigest(""));
        assertNull(UpdateAssetSelector.normalizeDigest("md5:1234"));
    }

    @Test
    public void acceptsTheOfficialReleaseUrl() {
        assertTrue(UpdateAssetSelector.isAllowedDownloadUrl(VALID_URL));
    }
}
