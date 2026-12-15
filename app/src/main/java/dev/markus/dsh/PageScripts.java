package dev.markus.dsh;

import android.content.Context;
import android.webkit.ValueCallback;
import android.webkit.WebView;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * Scripts e estilos injetados no WebView do DSH.
 */
final class PageScripts {

    private final Context context;
    private final WebView web;

    PageScripts(Context context, WebView web) {
        this.context = context;
        this.web = web;
    }

    void applyMute(boolean muted) {
        web.evaluateJavascript(muteScript(muted), null);
    }

    private String muteScript(boolean muted) {
        return readRaw(R.raw.mute).replace("__MUTED__", muted ? "true" : "false");
    }

    void applyNotify() {
        web.evaluateJavascript(readRaw(R.raw.notify), null);
    }

    void applyPanelState() {
        web.evaluateJavascript(readRaw(R.raw.panel_state), null);
    }

    void applyTouchCss(boolean enabled) {
        String css = enabled ? readRaw(R.raw.touch) : "";
        String js = "(function(){"
                + "var id='dsh-touch-style';"
                + "var old=document.getElementById(id);if(old)old.remove();"
                + (css.isEmpty() ? "" : "var s=document.createElement('style');s.id=id;"
                        + "s.textContent=" + JSONObject.quote(css) + ";document.head.appendChild(s);")
                + "})();";
        web.evaluateJavascript(js, null);
    }

    void applyTextSize(boolean touchEnabled, int textSize) {
        String css = touchEnabled ? TouchStyle.fontCss(textSize) : "";
        String js = "(function(){"
                + "var id='dsh-font-style';"
                + "var old=document.getElementById(id);if(old)old.remove();"
                + "var s=document.createElement('style');s.id=id;"
                + "s.textContent=" + JSONObject.quote(css) + ";document.head.appendChild(s);"
                + "})();";
        web.evaluateJavascript(js, null);
    }

    void insertShareText(String text, ValueCallback<String> callback) {
        String script = "(function(){var el=document.querySelector('[data-composer-input]');"
                + "if(!el)return 'missing';try{el.focus();var sel=window.getSelection();"
                + "var range=document.createRange();range.selectNodeContents(el);"
                + "range.collapse(false);sel.removeAllRanges();sel.addRange(range);"
                + "var ok=document.execCommand('insertText',false," + JSONObject.quote(text) + ");"
                + "if(!ok && !el.textContent)return 'missing';return 'ok';}catch(e){return 'error';}})()";
        web.evaluateJavascript(script, callback);
    }

    void clickApprovalButton(String id, int buttonIndex, ValueCallback<String> callback) {
        String script = "(function(){var id=" + JSONObject.quote(id)
                + ";var cards=document.querySelectorAll('[data-approval-key]');"
                + "var card=null;for(var i=0;i<cards.length;i++){"
                + "if(cards[i].getAttribute('data-approval-key')===id){card=cards[i];break;}}"
                + "if(!card)return 'missing';var buttons=card.querySelectorAll('button');"
                + "if(buttons.length<2)return 'missing';var button=buttons[" + buttonIndex + "];"
                + "if(button.disabled)return 'disabled';button.click();return 'ok';})()";
        web.evaluateJavascript(script, callback);
    }

    void openPanel(EdgeSwipeRules.Side side) {
        clickFirstUsable(side == EdgeSwipeRules.Side.LEFT
                ? "[data-sidebar-opener]" : "[data-sidebar-right-expand]");
    }

    void closePanel(EdgeSwipeRules.Side side) {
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
