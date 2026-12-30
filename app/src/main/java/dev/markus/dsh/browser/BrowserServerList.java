package dev.markus.dsh.browser;

import android.content.Context;
import dev.markus.dsh.config.AccessProfile;
import dev.markus.dsh.config.AccessProfileStore;
import dev.markus.dsh.config.AppConfig;
import java.util.ArrayList;
import java.util.List;

/**
 * Servidores DSH configurados para o navegador nativo nunca abrir nenhum
 * deles: o ativo com os alternativos e todos os perfis de acesso salvos.
 */
public final class BrowserServerList {

    private BrowserServerList() {
    }

    public static List<String> configuredServerUrls(Context context) {
        List<String> urls = new ArrayList<>();
        addServerUrl(urls, AppConfig.url(context));
        urls.addAll(AppConfig.alternativeUrls(context));
        for (AccessProfile profile : AccessProfileStore.loadAll(context)) {
            addServerUrl(urls, profile.url());
            urls.addAll(profile.alternativeUrls());
        }
        return urls;
    }

    private static void addServerUrl(List<String> urls, String url) {
        if (url != null && !url.trim().isEmpty() && !urls.contains(url)) {
            urls.add(url);
        }
    }
}
