package dev.markus.dsh.updates;



public final class UpdateAsset {

    final String name;
    final String url;
    final long size;
    final String sha256;

    UpdateAsset(String name, String url, long size, String sha256) {
        this.name = name;
        this.url = url;
        this.size = size;
        this.sha256 = sha256;
    }
}
