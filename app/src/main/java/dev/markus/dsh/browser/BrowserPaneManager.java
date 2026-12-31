package dev.markus.dsh.browser;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Dono dos painéis do navegador nativo dentro do corpo da aba Navegador do
 * DSH. Mantém uma sessão de WebView por aba do DSH, mostra só a aba ativa na
 * caixa que o script mede na página e descarta as sessões menos usadas
 * quando passa do limite.
 */
public final class BrowserPaneManager {

    private final Context context;
    private final FrameLayout host;
    private final View anchor;
    private final LinkedHashMap<String, BrowserTabSession> sessions =
            new LinkedHashMap<>(16, 0.75f, true);
    private final Map<String, BrowserPaneRules.Box> lastBoxes =
            new LinkedHashMap<>();
    private final Map<String, String> lastUrls = new HashMap<>();
    private String visibleKey;
    private boolean suspended;

    public BrowserPaneManager(Context context, FrameLayout parent, View anchor) {
        this.context = context;
        this.anchor = anchor;
        host = new FrameLayout(context);
        host.setClickable(false);
        host.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
        parent.addView(host);
    }

    public void dispatch(String action, String key, String url,
                         BrowserPaneRules.Frame frame) {
        if (action == null || key == null || key.trim().isEmpty()) {
            return;
        }
        switch (action) {
            case "attach":
                attach(key, url, frame);
                break;
            case "frame":
                applyFrame(key, frame);
                break;
            case "navigate":
                navigate(key, url);
                break;
            case "hide":
                hide(key);
                break;
            case "dispose":
                dispose(key);
                break;
            case "focus":
                focus(key);
                break;
            default:
                break;
        }
    }

    public boolean onBackPressed() {
        return goBack();
    }

    public boolean canGoBack() {
        BrowserTabSession session = visibleSession();
        return !suspended && session != null && session.canGoBack();
    }

    public boolean goBack() {
        if (!canGoBack()) {
            return false;
        }
        visibleSession().goBack();
        return true;
    }

    /**
     * Suspende a exibicao enquanto a tela cheia de tabela cobre a pagina. A
     * sessao continua viva e volta a aparecer quando a suspensao termina.
     */
    public void setSuspended(boolean nowSuspended) {
        if (suspended == nowSuspended) {
            return;
        }
        suspended = nowSuspended;
        BrowserTabSession session = visibleSession();
        if (suspended) {
            if (session != null) {
                session.pauseWeb();
                session.root().setVisibility(View.GONE);
            }
            return;
        }
        BrowserPaneRules.Box box = visibleKey == null ? null : lastBoxes.get(visibleKey);
        if (session != null && box != null) {
            showBox(visibleKey, session, box);
        }
    }

    public void onPause() {
        BrowserTabSession session = visibleSession();
        if (session != null) {
            session.pauseWeb();
        }
    }

    public void onResume() {
        if (suspended) {
            return;
        }
        BrowserTabSession session = visibleSession();
        if (session != null) {
            session.resumeWeb();
        }
    }

    public void destroyAll() {
        for (BrowserTabSession session : sessions.values()) {
            host.removeView(session.root());
            session.destroy();
        }
        sessions.clear();
        lastBoxes.clear();
        lastUrls.clear();
        visibleKey = null;
        suspended = false;
    }

    private void attach(String key, String url, BrowserPaneRules.Frame frame) {
        BrowserTabSession existing = sessions.get(key);
        BrowserTabSession session = ensureSession(key);
        if (session == null) {
            return;
        }
        if (existing == null) {
            String target = url;
            if (target == null || target.trim().isEmpty()) {
                target = lastUrls.get(key);
            }
            if (target != null) {
                String loaded = session.loadParsed(target);
                if (loaded != null) {
                    lastUrls.put(key, loaded);
                }
            }
        }
        show(key, session, frame);
    }

    private void navigate(String key, String url) {
        if (url == null || url.trim().isEmpty()) {
            return;
        }
        BrowserTabSession session = ensureSession(key);
        if (session != null) {
            String loaded = session.loadParsed(url);
            if (loaded != null) {
                lastUrls.put(key, loaded);
            }
        }
    }

    private void applyFrame(String key, BrowserPaneRules.Frame frame) {
        BrowserTabSession session = sessions.get(key);
        if (session == null || !key.equals(visibleKey)) {
            return;
        }
        BrowserPaneRules.Box box = toDeviceBox(frame);
        if (box == null) {
            hide(key);
            return;
        }
        lastBoxes.put(key, box);
        applyBox(session, box);
    }

    private void focus(String key) {
        if (suspended) {
            return;
        }
        BrowserTabSession session = sessions.get(key);
        BrowserPaneRules.Box box = lastBoxes.get(key);
        if (session != null && box != null) {
            showBox(key, session, box);
        }
    }

    private void show(String key, BrowserTabSession session,
                      BrowserPaneRules.Frame frame) {
        BrowserPaneRules.Box box = toDeviceBox(frame);
        if (box == null) {
            hide(key);
            return;
        }
        lastBoxes.put(key, box);
        showBox(key, session, box);
    }

    private void showBox(String key, BrowserTabSession session,
                         BrowserPaneRules.Box box) {
        BrowserTabSession current = visibleSession();
        if (current != null && current != session) {
            current.pauseWeb();
            current.root().setVisibility(View.GONE);
        }
        visibleKey = key;
        if (suspended) {
            session.pauseWeb();
            session.root().setVisibility(View.GONE);
            return;
        }
        if (session.root().getParent() == null) {
            host.addView(session.root());
        }
        applyBox(session, box);
        session.root().setVisibility(View.VISIBLE);
        session.resumeWeb();
    }

    private void applyBox(BrowserTabSession session, BrowserPaneRules.Box box) {
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                box.width, box.height, Gravity.TOP | Gravity.LEFT);
        params.setMargins(box.left, box.top, 0, 0);
        session.root().setLayoutParams(params);
    }

    private void hide(String key) {
        if (!key.equals(visibleKey)) {
            return;
        }
        BrowserTabSession session = sessions.get(key);
        if (session != null) {
            session.pauseWeb();
            session.root().setVisibility(View.GONE);
        }
        visibleKey = null;
    }

    private void dispose(String key) {
        BrowserTabSession session = sessions.remove(key);
        lastBoxes.remove(key);
        lastUrls.remove(key);
        if (session != null) {
            host.removeView(session.root());
            session.destroy();
        }
        if (key.equals(visibleKey)) {
            visibleKey = null;
        }
    }

    private BrowserTabSession ensureSession(String key) {
        BrowserTabSession session = sessions.get(key);
        if (session == null) {
            List<String> servers = BrowserServerList.configuredServerUrls(context);
            try {
                session = new BrowserTabSession(context, key, servers, host);
            } catch (RuntimeException error) {
                // Inflar o painel nunca derruba a tela principal.
                return null;
            }
            session.root().setVisibility(View.GONE);
            sessions.put(key, session);
            evictIfNeeded();
            if (!sessions.containsKey(key)) {
                return null;
            }
        } else {
            session.updateServers(
                    BrowserServerList.configuredServerUrls(context));
        }
        return session;
    }

    private void evictIfNeeded() {
        while (sessions.size() > BrowserPaneRules.MAX_SESSIONS) {
            String evictKey = null;
            for (Iterator<Map.Entry<String, BrowserTabSession>> it =
                 sessions.entrySet().iterator(); it.hasNext(); ) {
                Map.Entry<String, BrowserTabSession> entry = it.next();
                if (!entry.getKey().equals(visibleKey)) {
                    evictKey = entry.getKey();
                    break;
                }
            }
            if (evictKey == null) {
                return;
            }
            BrowserTabSession evicted = sessions.remove(evictKey);
            lastBoxes.remove(evictKey);
            if (evicted != null) {
                String currentUrl = evicted.currentUrl();
                if (currentUrl != null && !currentUrl.isEmpty()) {
                    lastUrls.put(evictKey, currentUrl);
                }
                host.removeView(evicted.root());
                evicted.destroy();
            }
        }
    }

    private BrowserPaneRules.Box toDeviceBox(BrowserPaneRules.Frame frame) {
        if (frame == null || anchor == null
                || host.getWidth() <= 0 || host.getHeight() <= 0) {
            return null;
        }
        int[] anchorLocation = new int[2];
        int[] hostLocation = new int[2];
        anchor.getLocationOnScreen(anchorLocation);
        host.getLocationOnScreen(hostLocation);
        double offsetX = anchorLocation[0] - hostLocation[0];
        double offsetY = anchorLocation[1] - hostLocation[1];
        return BrowserPaneRules.toBox(frame, offsetX, offsetY,
                host.getWidth(), host.getHeight());
    }

    private BrowserTabSession visibleSession() {
        return visibleKey == null ? null : sessions.get(visibleKey);
    }
}
