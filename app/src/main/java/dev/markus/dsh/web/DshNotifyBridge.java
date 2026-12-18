package dev.markus.dsh.web;

import android.app.Activity;
import android.net.Uri;
import android.webkit.WebView;
import androidx.webkit.JavaScriptReplyProxy;
import androidx.webkit.WebMessageCompat;
import androidx.webkit.WebViewCompat;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * Ponte DSHNotify usada pelos scripts injetados na página.
 *
 * As mensagens chegam por WebMessageListener já validadas pela origem do frame
 * principal. Eventos sem resposta seguem direto para o MainNotifyListener e os
 * comandos de download rodam em um executor próprio, respondendo por reqId.
 */
public final class DshNotifyBridge implements WebViewCompat.WebMessageListener {

    public interface Listener {
        void onPost(String kind, String id, String title, String body);
        void onDismiss(String kind);
        void onPanelState(boolean leftOpen, boolean rightOpen);
        void onPageBackAvailable(boolean available);
        void onSidebarChatOpen(boolean open);
        void onSessionState(boolean active);
        void onStartVoice();
        void onOpenPromptLibrary();
        void onPromptLibrarySelect(String token, String id);
        void onPromptLibraryAction(String token, String action, String id);
        void onPromptLibraryDismissed(String token);
        boolean onDownloadStart(String token, String name, String mime, long size);
        boolean onDownloadChunk(String token, String base64);
        boolean onDownloadFinish(String token);
        void onDownloadCancel(String token);
        void onDownloadFailed(String token, String reason);
        void onDownloadName(String name);
        void onHorizontalScroll(boolean horizontal);
        void onHaptic(int kind);
    }

    public interface Host {
        boolean isSameServer(Uri uri);
    }

    private final Activity activity;
    private final Listener listener;
    private final Host host;
    private volatile boolean destroyed;
    private final ExecutorService downloadExecutor = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "dsh-notify-download");
        thread.setDaemon(true);
        return thread;
    });

    public DshNotifyBridge(Activity activity, Listener listener, Host host) {
        this.activity = activity;
        this.listener = listener;
        this.host = host;
    }

    @Override
    public void onPostMessage(WebView view, WebMessageCompat message, Uri sourceOrigin,
                              boolean isMainFrame, JavaScriptReplyProxy replyProxy) {
        if (destroyed || !isMainFrame || !isSameServer(sourceOrigin)) {
            return;
        }
        if (message == null || message.getType() != WebMessageCompat.TYPE_STRING) {
            return;
        }
        String data = message.getData();
        if (data == null || data.isEmpty()) {
            return;
        }
        JSONObject json;
        try {
            json = new JSONObject(data);
        } catch (JSONException error) {
            return;
        }
        String type = string(json, "type");
        if (isDownloadType(type)) {
            submitDownload(type, json, string(json, "reqId"), replyProxy);
            return;
        }
        dispatch(type, json);
    }

    public void shutdown() {
        destroyed = true;
        downloadExecutor.shutdownNow();
    }

    private boolean isSameServer(Uri origin) {
        return host != null && host.isSameServer(origin);
    }

    private void dispatch(String type, JSONObject json) {
        if ("post".equals(type)) {
            listener.onPost(string(json, "kind"), string(json, "id"),
                    string(json, "title"), string(json, "body"));
        } else if ("dismiss".equals(type)) {
            listener.onDismiss(string(json, "kind"));
        } else if ("panelState".equals(type)) {
            listener.onPanelState(json.optBoolean("leftOpen"),
                    json.optBoolean("rightOpen"));
        } else if ("pageBackAvailable".equals(type)) {
            listener.onPageBackAvailable(json.optBoolean("available"));
        } else if ("sidebarChatOpen".equals(type)) {
            listener.onSidebarChatOpen(json.optBoolean("open"));
        } else if ("sessionState".equals(type)) {
            listener.onSessionState(json.optBoolean("active"));
        } else if ("startVoice".equals(type)) {
            listener.onStartVoice();
        } else if ("openPromptLibrary".equals(type)) {
            listener.onOpenPromptLibrary();
        } else if ("promptLibrarySelect".equals(type)) {
            listener.onPromptLibrarySelect(string(json, "token"), string(json, "id"));
        } else if ("promptLibraryAction".equals(type)) {
            listener.onPromptLibraryAction(string(json, "token"),
                    string(json, "action"), string(json, "id"));
        } else if ("promptLibraryDismissed".equals(type)) {
            listener.onPromptLibraryDismissed(string(json, "token"));
        } else if ("downloadName".equals(type)) {
            listener.onDownloadName(string(json, "name"));
        } else if ("horizontalScroll".equals(type)) {
            listener.onHorizontalScroll(json.optBoolean("horizontal"));
        } else if ("haptic".equals(type)) {
            listener.onHaptic(json.optInt("kind", 0));
        }
    }

    private static boolean isDownloadType(String type) {
        return "downloadStart".equals(type) || "downloadChunk".equals(type)
                || "downloadFinish".equals(type) || "downloadCancel".equals(type)
                || "downloadFailed".equals(type);
    }

    private static boolean needsReply(String type) {
        return "downloadStart".equals(type) || "downloadChunk".equals(type)
                || "downloadFinish".equals(type);
    }

    private void submitDownload(final String type, final JSONObject json,
                                final String reqId, final JavaScriptReplyProxy replyProxy) {
        try {
            downloadExecutor.execute(() -> {
                if (destroyed) {
                    return;
                }
                boolean ok = false;
                try {
                    if ("downloadStart".equals(type)) {
                        ok = listener.onDownloadStart(
                                string(json, "token"),
                                string(json, "name"),
                                string(json, "mime"),
                                (long) json.optDouble("size", -1));
                    } else if ("downloadChunk".equals(type)) {
                        ok = listener.onDownloadChunk(
                                string(json, "token"),
                                string(json, "base64"));
                    } else if ("downloadFinish".equals(type)) {
                        ok = listener.onDownloadFinish(string(json, "token"));
                    } else if ("downloadCancel".equals(type)) {
                        listener.onDownloadCancel(string(json, "token"));
                    } else if ("downloadFailed".equals(type)) {
                        listener.onDownloadFailed(string(json, "token"),
                                string(json, "reason"));
                    }
                } catch (RuntimeException error) {
                    ok = false;
                }
                if (needsReply(type)) {
                    replyDownload(replyProxy, reqId, ok);
                }
            });
        } catch (RejectedExecutionException error) {
            if (needsReply(type)) {
                replyDownload(replyProxy, reqId, false);
            }
        }
    }

    private void replyDownload(final JavaScriptReplyProxy replyProxy,
                               final String reqId, final boolean ok) {
        if (replyProxy == null || destroyed) {
            return;
        }
        final String payload;
        try {
            JSONObject reply = new JSONObject();
            reply.put("reqId", reqId);
            reply.put("ok", ok);
            payload = reply.toString();
        } catch (JSONException error) {
            return;
        }
        activity.runOnUiThread(() -> {
            if (destroyed || activity.isDestroyed()) {
                return;
            }
            try {
                replyProxy.postMessage(payload);
            } catch (RuntimeException ignored) {
                // A página pode ter saído enquanto a resposta era enviada.
            }
        });
    }

    private static String string(JSONObject json, String key) {
        if (json == null || json.isNull(key)) {
            return "";
        }
        return json.optString(key, "");
    }
}
