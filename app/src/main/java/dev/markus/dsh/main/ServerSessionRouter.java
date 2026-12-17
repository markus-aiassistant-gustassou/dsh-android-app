package dev.markus.dsh.main;

import android.content.Context;
import android.net.Uri;
import android.webkit.CookieManager;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import dev.markus.dsh.config.AppConfig;
import dev.markus.dsh.config.AppModules;
import dev.markus.dsh.config.ModuleId;
import dev.markus.dsh.connection.FailoverController;
import dev.markus.dsh.connection.ReconnectController;
import dev.markus.dsh.connection.ServerAddresses;
import dev.markus.dsh.connection.ServerRules;
import dev.markus.dsh.connection.UserAgent;

/**
 * Estado dos servidores configurados, endereço ativo, failover e reconexão
 * automática. A tela principal fornece o ciclo de vida e os callbacks de UI.
 */
final class ServerSessionRouter {

    interface Host {
        boolean canRetry();

        boolean isErrorVisible();

        void onReconnectDue();

        boolean canStartFailover();

        void onFailoverServerChosen();

        void onFailoverUnauthorized();
    }

    private final Context context;
    private final Host host;
    private String primaryUrl;
    private List<String> alternativeUrls = new ArrayList<>();
    private String baseUrl;
    private Uri baseUri;
    private final FailoverController failoverController = new FailoverController();
    private final ReconnectController reconnectController;

    ServerSessionRouter(Context context, Host host) {
        this.context = context.getApplicationContext();
        this.host = host;
        this.reconnectController = new ReconnectController(context,
                new ReconnectController.Host() {
                    @Override
                    public boolean canRetry() {
                        return ServerSessionRouter.this.host.canRetry();
                    }

                    @Override
                    public boolean isErrorVisible() {
                        return ServerSessionRouter.this.host.isErrorVisible();
                    }

                    @Override
                    public void onReconnectDue() {
                        ServerSessionRouter.this.host.onReconnectDue();
                    }
                });
    }

    void load(String savedBaseUrl) {
        primaryUrl = AppConfig.url(context);
        alternativeUrls = AppConfig.alternativeUrls(context);
        failoverController.cancel();
        baseUrl = primaryUrl;
        if (savedBaseUrl != null && !savedBaseUrl.isEmpty()) {
            try {
                if (isSameServer(Uri.parse(savedBaseUrl))) {
                    baseUrl = savedBaseUrl;
                }
            } catch (RuntimeException ignored) {
                // URL salva inválida: fica o primário.
            }
        }
        baseUri = baseUrl == null || baseUrl.isEmpty() ? null : Uri.parse(baseUrl);
    }

    void reloadPreferences() {
        primaryUrl = AppConfig.url(context);
        alternativeUrls = AppConfig.alternativeUrls(context);
    }

    boolean resetActiveUrlIfNeeded() {
        boolean failoverEnabled = AppModules.isEnabled(context, ModuleId.SERVER_FAILOVER);
        boolean resetActiveUrl = false;
        if (!failoverEnabled) {
            resetActiveUrl = primaryUrl != null && !primaryUrl.isEmpty()
                    && !primaryUrl.equals(baseUrl);
        } else if (baseUrl != null && !baseUrl.isEmpty()) {
            Uri active;
            try {
                active = Uri.parse(baseUrl);
            } catch (RuntimeException error) {
                active = null;
            }
            resetActiveUrl = active == null || !ServerAddresses.isConfiguredServer(
                    active.getScheme(), active.getHost(), active.getPort(),
                    configuredServers());
        }
        if (resetActiveUrl && primaryUrl != null && !primaryUrl.isEmpty()) {
            baseUrl = primaryUrl;
            baseUri = Uri.parse(baseUrl);
            failoverController.cancel();
            return true;
        }
        return false;
    }

    void resetToPrimary() {
        baseUrl = primaryUrl;
        baseUri = baseUrl == null || baseUrl.isEmpty() ? null : Uri.parse(baseUrl);
        failoverController.cancel();
    }

    List<String> configuredServers() {
        List<String> servers = new ArrayList<>();
        if (primaryUrl != null && !primaryUrl.isEmpty()) {
            servers.add(primaryUrl);
        }
        if (AppModules.isEnabled(context, ModuleId.SERVER_FAILOVER)) {
            servers.addAll(alternativeUrls);
        }
        return ServerAddresses.candidates("", servers);
    }

    boolean isSameServer(Uri uri) {
        if (uri == null) {
            return false;
        }
        return ServerAddresses.isConfiguredServer(
                uri.getScheme(), uri.getHost(), uri.getPort(), configuredServers());
    }

    boolean isAllowedAuthHost(String hostName) {
        return ServerAddresses.isConfiguredHost(hostName, configuredServers());
    }

    boolean startFailover() {
        if (!AppModules.isEnabled(context, ModuleId.SERVER_FAILOVER)
                || !host.canStartFailover()) {
            return false;
        }
        List<String> order = ServerAddresses.failoverOrder(
                primaryUrl, alternativeUrls, baseUrl);
        if (order.size() <= 1) {
            return false;
        }
        Map<String, String> cookies = new HashMap<>();
        for (String candidate : order) {
            cookies.put(candidate, CookieManager.getInstance().getCookie(candidate));
        }
        String authorization = ServerRules.optionalAuthorization(
                AppConfig.user(context), AppConfig.pass(context));
        String userAgent = UserAgent.defaultUserAgent(context);
        return failoverController.start(order, cookies, authorization, userAgent,
                new FailoverController.Listener() {
                    @Override
                    public void onServerChosen(String url) {
                        baseUrl = url;
                        baseUri = Uri.parse(url);
                        host.onFailoverServerChosen();
                    }

                    @Override
                    public void onUnauthorized() {
                        host.onFailoverUnauthorized();
                    }
                });
    }

    String baseUrl() {
        return baseUrl;
    }

    Uri baseUri() {
        return baseUri;
    }

    boolean selectServer(String url) {
        if (url == null || url.isEmpty()) {
            return false;
        }
        Uri uri;
        try {
            uri = Uri.parse(url);
        } catch (RuntimeException error) {
            return false;
        }
        if (!isSameServer(uri)) {
            return false;
        }
        baseUrl = url;
        baseUri = uri;
        failoverController.cancel();
        return true;
    }

    void cancelFailover() {
        failoverController.cancel();
    }

    void setResumed(boolean resumed) {
        reconnectController.setResumed(resumed);
    }

    void setReconnectEnabled(boolean enabled) {
        reconnectController.setEnabled(enabled);
    }

    void scheduleReconnect() {
        reconnectController.schedule();
    }

    void resetReconnectAttempt() {
        reconnectController.resetAttempt();
    }

    void cancelReconnect() {
        reconnectController.cancel();
    }

    void shutdown() {
        failoverController.shutdown();
        reconnectController.shutdown();
    }
}
