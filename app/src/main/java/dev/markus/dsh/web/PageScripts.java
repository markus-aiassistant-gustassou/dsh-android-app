package dev.markus.dsh.web;

import dev.markus.dsh.R;

import android.content.Context;
import android.webkit.ValueCallback;
import android.webkit.WebView;
import androidx.webkit.ScriptHandler;
import androidx.webkit.WebViewCompat;
import androidx.webkit.WebViewFeature;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import org.json.JSONObject;






/**
 * Scripts e estilos injetados no WebView do DSH.
 */
public final class PageScripts {

    private final Context context;
    private final WebView web;
    private ScriptHandler compatHandler;
    private boolean compatRegistered;

    public PageScripts(Context context, WebView web) {
        this.context = context;
        this.web = web;
    }

    public void applyMute(boolean muted) {
        web.evaluateJavascript(muteScript(muted), null);
    }

    private String muteScript(boolean muted) {
        return readRaw(R.raw.mute).replace("__MUTED__", muted ? "true" : "false");
    }

    public void applyNotify() {
        web.evaluateJavascript(readRaw(R.raw.notify), null);
    }

    public void applyPanelState() {
        web.evaluateJavascript(readRaw(R.raw.panel_state), null);
    }

    public void applyPanelScrollCss() {
        String css = readRaw(R.raw.panel_scroll);
        String js = "(function(){"
                + "var id='dsh-panel-scroll-style';"
                + "var old=document.getElementById(id);if(old)old.remove();"
                + (css.isEmpty() ? "" : "var s=document.createElement('style');s.id=id;"
                        + "s.textContent=" + JSONObject.quote(css) + ";document.head.appendChild(s);")
                + "})();";
        web.evaluateJavascript(js, null);
    }

    public boolean compatDocumentStartSupported() {
        return WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT);
    }

    public void setCompatEnabled(boolean enabled) {
        if (enabled) {
            if (!compatRegistered && compatDocumentStartSupported()) {
                try {
                    compatHandler = WebViewCompat.addDocumentStartJavaScript(
                            web, readRaw(R.raw.compat), Collections.singleton("*"));
                    compatRegistered = true;
                } catch (RuntimeException error) {
                    compatHandler = null;
                    compatRegistered = false;
                }
            }
            return;
        }
        if (compatHandler != null && compatDocumentStartSupported()) {
            try {
                compatHandler.remove();
            } catch (RuntimeException ignored) {
                // O script pode já ter sido removido pela destruição da página.
            }
            compatHandler = null;
        }
        compatRegistered = false;
    }

    public void applyCompatNow() {
        String script = readRaw(R.raw.compat);
        if (!script.isEmpty()) {
            web.evaluateJavascript(script, null);
        }
    }

    public void applyMobileShell(boolean enabled, boolean enterNewline, boolean keyboardOpen) {
        String css = readRaw(R.raw.mobile_shell);
        String script = readRaw(R.raw.mobile_shell_script);
        StringBuilder js = new StringBuilder("(function(){");
        js.append("var id='dsh-mobile-shell-style';"
                + "var old=document.getElementById(id);if(old)old.remove();");
        if (enabled && !css.isEmpty()) {
            js.append("var s=document.createElement('style');s.id=id;")
                    .append("s.textContent=").append(JSONObject.quote(css))
                    .append(";document.head.appendChild(s);");
        }
        if ((enabled || enterNewline) && !script.isEmpty()) {
            js.append("if(!window.__dshMobileShell){").append(script).append("}");
        }
        js.append("if(window.__dshMobileShell){window.__dshMobileShell.set(")
                .append(enabled ? "true" : "false").append(",")
                .append(enterNewline ? "true" : "false").append(",")
                .append(keyboardOpen ? "true" : "false").append(");}");
        js.append("})();");
        web.evaluateJavascript(js.toString(), null);
    }

    public void setKeyboardOpen(boolean open) {
        String js = "(function(){if(window.__dshMobileShell){"
                + "window.__dshMobileShell.setKeyboardOpen("
                + (open ? "true" : "false") + ");}})();";
        web.evaluateJavascript(js, null);
    }

    public void applyVoice(boolean enabled) {
        String script = readRaw(R.raw.voice);
        StringBuilder js = new StringBuilder("(function(){");
        if (enabled && !script.isEmpty()) {
            js.append("if(!window.__dshVoice){").append(script).append("}");
        }
        js.append("if(window.__dshVoice){window.__dshVoice.setEnabled(")
                .append(enabled ? "true" : "false").append(");}})();");
        web.evaluateJavascript(js.toString(), null);
    }

    public void startBlobDownload(String url, String suggestedName) {
        String script = readRaw(R.raw.download);
        String js = "(function(){if(!window.__dshDownload){" + script + "}"
                + "if(window.__dshDownload){window.__dshDownload.start("
                + JSONObject.quote(url) + "," + JSONObject.quote(suggestedName)
                + ");}})()";
        web.evaluateJavascript(js, null);
    }

    public void applyDownloadHook(boolean enabled) {
        if (!enabled) {
            return;
        }
        String script = readRaw(R.raw.download);
        if (!script.isEmpty()) {
            web.evaluateJavascript(
                    "(function(){if(!window.__dshDownload){" + script + "}})();", null);
        }
    }

    public void applyTouchCss(boolean enabled) {
        String css = enabled ? readRaw(R.raw.touch) : "";
        String js = "(function(){"
                + "var id='dsh-touch-style';"
                + "var old=document.getElementById(id);if(old)old.remove();"
                + (css.isEmpty() ? "" : "var s=document.createElement('style');s.id=id;"
                        + "s.textContent=" + JSONObject.quote(css) + ";document.head.appendChild(s);")
                + "})();";
        web.evaluateJavascript(js, null);
    }

    public void applyTextSize(boolean touchEnabled, int textSize) {
        String css = touchEnabled ? TouchStyle.fontCss(textSize) : "";
        String js = "(function(){"
                + "var id='dsh-font-style';"
                + "var old=document.getElementById(id);if(old)old.remove();"
                + "var s=document.createElement('style');s.id=id;"
                + "s.textContent=" + JSONObject.quote(css) + ";document.head.appendChild(s);"
                + "})();";
        web.evaluateJavascript(js, null);
    }

    public void insertShareText(String text, ValueCallback<String> callback) {
        String script = "(function(){var el=document.querySelector('[data-composer-input]');"
                + "if(!el)return 'missing';try{el.focus();var sel=window.getSelection();"
                + "var range=document.createRange();range.selectNodeContents(el);"
                + "range.collapse(false);sel.removeAllRanges();sel.addRange(range);"
                + "var ok=document.execCommand('insertText',false," + JSONObject.quote(text) + ");"
                + "if(!ok && !el.textContent)return 'missing';return 'ok';}catch(e){return 'error';}})()";
        web.evaluateJavascript(script, callback);
    }

    public void clickApprovalButton(String id, int buttonIndex, ValueCallback<String> callback) {
        String script = "(function(){var id=" + JSONObject.quote(id)
                + ";var cards=document.querySelectorAll('[data-approval-key]');"
                + "var card=null;for(var i=0;i<cards.length;i++){"
                + "if(cards[i].getAttribute('data-approval-key')===id){card=cards[i];break;}}"
                + "if(!card)return 'missing';var buttons=card.querySelectorAll('button');"
                + "if(buttons.length<2)return 'missing';var button=buttons[" + buttonIndex + "];"
                + "if(button.disabled)return 'disabled';button.click();return 'ok';})()";
        web.evaluateJavascript(script, callback);
    }

    public void openPanel(EdgeSwipeRules.Side side) {
        clickFirstUsable(side == EdgeSwipeRules.Side.LEFT
                ? "[data-sidebar-opener]" : "[data-sidebar-right-expand]");
    }

    public void closePanel(EdgeSwipeRules.Side side) {
        clickFirstUsable(side == EdgeSwipeRules.Side.LEFT
                ? "[data-shortcut-modal='sidebar'][aria-modal='true'] [data-sidebar-toggle]"
                : "[data-sidebar-right-session][data-sidebar-right-open]"
                        + " [data-sidebar-right-toggle]");
    }

    private void clickFirstUsable(String selector) {
        String js = "(function(){"
                + "var nodes=document.querySelectorAll(" + JSONObject.quote(selector) + ");"
                + "for(var i=0;i<nodes.length;i++){"
                + "var b=nodes[i],r=b.getBoundingClientRect();"
                + "if(b.disabled||r.width<=0||r.height<=0)continue;"
                + "var s=window.getComputedStyle(b);"
                + "if(s.visibility==='hidden'||s.display==='none')continue;"
                + "var e=document.elementFromPoint("
                + "r.left+r.width/2,r.top+r.height/2);"
                + "if(!e||!(e===b||b.contains(e)))continue;"
                + "b.click();return;"
                + "}"
                + "})();";
        web.evaluateJavascript(js, null);
    }

    private String readRaw(int resId) {
        try (InputStream in = context.getResources().openRawResource(resId)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] chunk = new byte[4096];
            int read;
            while ((read = in.read(chunk)) > 0) {
                out.write(chunk, 0, read);
            }
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        } catch (Exception e) {
            return "";
        }
    }
}
