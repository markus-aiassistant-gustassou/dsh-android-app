package dev.markus.dsh.main;

import android.content.Context;
import android.net.Uri;
import android.webkit.CookieManager;
import java.util.ArrayList;
import java.util.Collections;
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

    private static final class Snapshot {
        final String primaryUrl;
        final List<String> alternativeUrls;
        final String baseUrl;
        final Uri baseUri;
        final List<String> primaryServers;
        final List<String> failoverServers;

        Snapshot(String primaryUrl, List<String> alternativeUrls,
                 String baseUrl, Uri baseUri) {
            this.primaryUrl = primaryUrl;
            this.alternativeUrls = Collections.unmodifiableList(
                    new ArrayList<>(alternativeUrls));
            this.baseUrl = baseUrl;
            this.baseUri = baseUri;
            this.primaryServers = Collections.unmodifiableList(
                    ServerAddresses.candidates(primaryUrl, Collections.emptyList()));
            this.failoverServers = Collections.unmodifiableList(
                    ServerAddresses.candidates(primaryUrl, this.alternativeUrls));
        }
    }

    interface Host {
        boolean canRetry();

        boolean isErrorVisible();

        void onReconnectDue();

        boolean canStartFailover();

        void onFailoverServerChosen();

        void onFailoverUnauthorized();

        void onFailoverAllFailed();
    }

    private final Context context;
    private final Host host;
    private volatile Snapshot snapshot = new Snapshot(
            null, Collections.emptyList(), null, null);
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
        String nextPrimary = AppConfig.url(context);
        List<String> nextAlternatives = AppConfig.alternativeUrls(context);
        failoverController.cancel();
        String nextBase = nextPrimary;
        Uri nextUri = parseUri(nextBase);
        Snapshot loaded = new Snapshot(nextPrimary, nextAlternatives, nextBase, nextUri);
        if (savedBaseUrl != null && !savedBaseUrl.isEmpty()) {
            try {
                Uri saved = Uri.parse(savedBaseUrl);
                if (isSameServer(saved, loaded)) {
                    nextBase = savedBaseUrl;
                    nextUri = saved;
                }
            } catch (RuntimeException ignored) {
                // URL salva inválida: fica o primário.
            }
        }
        snapshot = new Snapshot(nextPrimary, nextAlternatives, nextBase, nextUri);
    }

    void reloadPreferences() {
        Snapshot current = snapshot;
        snapshot = new Snapshot(AppConfig.url(context),
                AppConfig.alternativeUrls(context), current.baseUrl, current.baseUri);
    }

    boolean resetActiveUrlIfNeeded() {
        Snapshot current = snapshot;
        boolean failoverEnabled = AppModules.isEnabled(context, ModuleId.SERVER_FAILOVER);
        boolean resetActiveUrl = false;
        if (!failoverEnabled) {
            resetActiveUrl = current.primaryUrl != null && !current.primaryUrl.isEmpty()
                    && !current.primaryUrl.equals(current.baseUrl);
        } else if (current.baseUrl != null && !current.baseUrl.isEmpty()) {
            Uri active;
            try {
                active = Uri.parse(current.baseUrl);
            } catch (RuntimeException error) {
                active = null;
            }
            resetActiveUrl = active == null || !ServerAddresses.isConfiguredServer(
                    active.getScheme(), active.getHost(), active.getPort(),
                    current.failoverServers);
        }
        if (resetActiveUrl && current.primaryUrl != null && !current.primaryUrl.isEmpty()) {
            snapshot = new Snapshot(current.primaryUrl, current.alternativeUrls,
                    current.primaryUrl, parseUri(current.primaryUrl));
            failoverController.cancel();
            return true;
        }
        return false;
    }

    void resetToPrimary() {
        Snapshot current = snapshot;
        snapshot = new Snapshot(current.primaryUrl, current.alternativeUrls,
                current.primaryUrl, parseUri(current.primaryUrl));
        failoverController.cancel();
    }

    List<String> configuredServers() {
        return serversFor(snapshot);
    }

    boolean isSameServer(Uri uri) {
        return isSameServer(uri, snapshot);
    }

    private boolean isSameServer(Uri uri, Snapshot current) {
        if (uri == null) {
            return false;
        }
        return ServerAddresses.isConfiguredServer(
                uri.getScheme(), uri.getHost(), uri.getPort(), serversFor(current));
    }

    boolean isAllowedAuthHost(String hostName) {
        Snapshot current = snapshot;
        return ServerAddresses.isActiveHost(hostName, current.baseUrl);
    }

    private List<String> serversFor(Snapshot current) {
        return AppModules.isEnabled(context, ModuleId.SERVER_FAILOVER)
                ? current.failoverServers : current.primaryServers;
    }

    private static Uri parseUri(String url) {
        return url == null || url.isEmpty() ? null : Uri.parse(url);
    }

    boolean startFailover() {
        if (!AppModules.isEnabled(context, ModuleId.SERVER_FAILOVER)
                || !host.canStartFailover()) {
            return false;
        }
        Snapshot current = snapshot;
        List<String> order = ServerAddresses.failoverOrder(
                current.primaryUrl, current.alternativeUrls, current.baseUrl);
        if (order.size() <= 1) {
            return false;
        }
        Map<String, String> cookies = new HashMap<>();
        for (String candidate : order) {
            cookies.put(candidate, CookieManager.getInstance().getCookie(candidate));
        }
        String userAgent = UserAgent.defaultUserAgent(context);
        return failoverController.start(order, cookies,
                () -> ServerRules.optionalAuthorization(
                        AppConfig.user(context), AppConfig.passUncached(context)),
                userAgent,
                new FailoverController.Listener() {
                    @Override
                    public void onServerChosen(String url) {
                        Snapshot latest = snapshot;
                        snapshot = new Snapshot(latest.primaryUrl,
                                latest.alternativeUrls, url, Uri.parse(url));
                        host.onFailoverServerChosen();
                    }

                    @Override
                    public void onUnauthorized() {
                        host.onFailoverUnauthorized();
                    }

                    @Override
                    public void onAllFailed() {
                        host.onFailoverAllFailed();
                    }
                });
    }

    String baseUrl() {
        return snapshot.baseUrl;
    }

    Uri baseUri() {
        return snapshot.baseUri;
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
        Snapshot current = snapshot;
        snapshot = new Snapshot(current.primaryUrl, current.alternativeUrls, url, uri);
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
