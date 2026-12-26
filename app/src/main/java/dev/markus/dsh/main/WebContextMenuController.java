package dev.markus.dsh.main;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.webkit.WebView;
import android.view.LayoutInflater;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;

import java.util.List;

import dev.markus.dsh.R;
import dev.markus.dsh.config.AppModules;
import dev.markus.dsh.config.ModuleId;
import dev.markus.dsh.connection.UserAgent;
import dev.markus.dsh.downloads.DownloadRules;
import dev.markus.dsh.downloads.NativeDownload;
import dev.markus.dsh.web.ContextMenuRules;
import dev.markus.dsh.web.PageScripts;
import dev.markus.dsh.ui.ThemeUtil;

/**
 * Menu de contexto de toque longo do WebView (link, imagem e imagem que é
 * link) e o diálogo dele. Extraído da MainActivity na 0.49.0, sem mudança
 * de comportamento.
 */
final class WebContextMenuController {

    interface Host {
        void openExternal(Uri uri);

        void toast(String message);

        NativeDownload nativeDownload();

        PageScripts pageScripts();

        String username();

        String password();

        boolean isSameServer(Uri uri);
    }

    private final Activity activity;
    private final Host host;
    private WebView web;
    private BottomSheetDialog dialog;
    private Handler hrefHandler;
    private Message hrefMessage;
    private Runnable hrefFallback;

    private static final long HREF_FALLBACK_MS = 250L;

    WebContextMenuController(Activity activity, Host host) {
        this.activity = activity;
        this.host = host;
    }

    void install(WebView webView) {
        web = webView;
        web.setOnLongClickListener(v -> {
            WebView.HitTestResult result = web.getHitTestResult();
            if (result == null) {
                return false;
            }
            ContextMenuRules.Target target;
            int type = result.getType();
            if (type == WebView.HitTestResult.SRC_ANCHOR_TYPE) {
                target = ContextMenuRules.Target.LINK;
            } else if (type == WebView.HitTestResult.IMAGE_TYPE) {
                target = ContextMenuRules.Target.IMAGE;
            } else if (type == WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE) {
                requestImageLinkMenu(result);
                return true;
            } else {
                return false;
            }
            String url = result.getExtra();
            if (url == null || url.trim().isEmpty()) {
                return false;
            }
            if (target == ContextMenuRules.Target.LINK) {
                showMenu(target, url, null);
            } else {
                showMenu(target, null, url);
            }
            return true;
        });
    }

    void dismissDialog() {
        clearHrefRequest();
        if (dialog != null) {
            if (dialog.isShowing()) {
                dialog.dismiss();
            }
            dialog = null;
        }
    }

    private void clearHrefRequest() {
        if (hrefHandler != null) {
            if (hrefFallback != null) {
                hrefHandler.removeCallbacks(hrefFallback);
            }
            hrefHandler.removeCallbacksAndMessages(null);
        }
        hrefHandler = null;
        hrefMessage = null;
        hrefFallback = null;
    }

    private void requestImageLinkMenu(WebView.HitTestResult result) {
        final String fallbackImage = result.getExtra();
        hrefHandler = new Handler(Looper.getMainLooper(), message -> {
            clearHrefRequest();
            if (activity.isFinishing() || activity.isDestroyed()) {
                return true;
            }
            Bundle data = message.getData();
            String link = data.getString("url");
            String image = data.getString("src");
            if (image == null || image.trim().isEmpty()) {
                image = fallbackImage;
            }
            if ((link == null || link.trim().isEmpty())
                    && (image == null || image.trim().isEmpty())) {
                return true;
            }
            showMenu(ContextMenuRules.Target.IMAGE_LINK, link, image);
            return true;
        });
        hrefFallback = () -> {
            clearHrefRequest();
            if (activity.isFinishing() || activity.isDestroyed()) {
                return;
            }
            showMenu(ContextMenuRules.Target.IMAGE_LINK, null, fallbackImage);
        };
        if (web == null) {
            clearHrefRequest();
            showMenu(ContextMenuRules.Target.IMAGE_LINK, null, fallbackImage);
            return;
        }
        hrefMessage = Message.obtain(hrefHandler);
        web.requestFocusNodeHref(hrefMessage);
        hrefHandler.postDelayed(hrefFallback, HREF_FALLBACK_MS);
    }

    private void showMenu(ContextMenuRules.Target target, final String linkUrl,
                          final String imageUrl) {
        final List<ContextMenuRules.Action> actions = ContextMenuRules.actionsFor(target);
        if (actions.isEmpty()) {
            return;
        }
        if (dialog != null) {
            dialog.dismiss();
            dialog = null;
        }
        Context context = ThemeUtil.settingsContext(activity);
        final BottomSheetDialog sheet = new BottomSheetDialog(context);
        sheet.setContentView(R.layout.bottom_sheet_context_menu);
        sheet.getBehavior().setSkipCollapsed(true);
        TextView title = sheet.findViewById(R.id.contextMenuTitle);
        title.setText(contextMenuTitleRes(target));
        LinearLayout list = sheet.findViewById(R.id.contextMenuList);
        LayoutInflater inflater = LayoutInflater.from(sheet.getContext());
        for (ContextMenuRules.Action action : actions) {
            MaterialButton button = (MaterialButton) inflater.inflate(
                    R.layout.item_context_menu_action, list, false);
            button.setText(actionLabelRes(action));
            final String actionUrl = ContextMenuRules.urlFor(action, target, linkUrl, imageUrl);
            button.setOnClickListener(v -> {
                sheet.dismiss();
                runAction(action, actionUrl);
            });
            list.addView(button);
        }
        sheet.setOnDismissListener(dismissed -> {
            if (dialog == dismissed) {
                dialog = null;
            }
        });
        dialog = sheet;
        sheet.show();
    }

    private int contextMenuTitleRes(ContextMenuRules.Target target) {
        if (target == ContextMenuRules.Target.LINK) {
            return R.string.context_menu_title_link;
        }
        if (target == ContextMenuRules.Target.IMAGE) {
            return R.string.context_menu_title_image;
        }
        return R.string.context_menu_title_image_link;
    }

    private int actionLabelRes(ContextMenuRules.Action action) {
        if (action == ContextMenuRules.Action.COPY_LINK) {
            return R.string.context_menu_copy_link;
        } else if (action == ContextMenuRules.Action.OPEN_BROWSER) {
            return R.string.context_menu_open_browser;
        }
        return R.string.context_menu_download_image;
    }

    private void runAction(ContextMenuRules.Action action, String url) {
        if (action == ContextMenuRules.Action.COPY_LINK) {
            ClipboardManager clipboard = (ClipboardManager) activity.getSystemService(
                    Context.CLIPBOARD_SERVICE);
            if (clipboard != null) {
                clipboard.setPrimaryClip(ClipData.newPlainText("DSH", url));
                host.toast(activity.getString(R.string.toast_link_copied));
            }
        } else if (action == ContextMenuRules.Action.OPEN_BROWSER) {
            host.openExternal(Uri.parse(url));
        } else if (action == ContextMenuRules.Action.DOWNLOAD_IMAGE) {
            NativeDownload download = host.nativeDownload();
            if (!AppModules.isEnabled(activity, ModuleId.NATIVE_DOWNLOAD)
                    || download == null) {
                host.toast(activity.getString(R.string.download_failed));
                return;
            }
            DownloadRules.Scheme scheme = DownloadRules.schemeOf(url);
            if (scheme == DownloadRules.Scheme.HTTP) {
                Uri uri = Uri.parse(url);
                download.startHttp(url, UserAgent.defaultUserAgent(activity),
                        null, null, null, host.username(), host.password(),
                        host.isSameServer(uri));
            } else if (scheme == DownloadRules.Scheme.BLOB) {
                PageScripts scripts = host.pageScripts();
                if (scripts == null) {
                    host.toast(activity.getString(R.string.download_failed));
                    return;
                }
                scripts.startBlobDownload(url, DownloadRules.suggestBlobName(url));
            } else if (scheme == DownloadRules.Scheme.DATA) {
                PageScripts scripts = host.pageScripts();
                if (scripts == null) {
                    host.toast(activity.getString(R.string.download_failed));
                    return;
                }
                scripts.startBlobDownload(url,
                        DownloadRules.suggestName(url, null, null));
            } else {
                host.toast(activity.getString(R.string.download_failed));
            }
        }
    }
}
