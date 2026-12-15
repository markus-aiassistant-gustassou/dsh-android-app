package dev.markus.dsh.updates;



public final class UpdateRelease {

    final String version;
    final String tag;
    final String notes;
    final String releaseUrl;
    final UpdateAsset asset;

    UpdateRelease(String version, String tag, String notes,
                  String releaseUrl, UpdateAsset asset) {
        this.version = version;
        this.tag = tag;
        this.notes = notes;
        this.releaseUrl = releaseUrl;
        this.asset = asset;
    }
}
