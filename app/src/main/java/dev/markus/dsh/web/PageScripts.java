package dev.markus.dsh.web;

import dev.markus.dsh.R;

import android.content.Context;
import android.util.SparseArray;
import android.webkit.ValueCallback;
import android.webkit.WebView;
import androidx.webkit.ScriptHandler;
import androidx.webkit.WebViewCompat;
import androidx.webkit.WebViewFeature;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import dev.markus.dsh.config.AppConfig;
import dev.markus.dsh.connection.ServerAddresses;
import dev.markus.dsh.prompts.LegacyPromptMigration;






/**
 * Scripts e estilos injetados no WebView do DSH.
 */
public final class PageScripts {

    private static final SparseArray<String> RAW_CACHE = new SparseArray<>();
    private final Context context;
    private final WebView web;
    private ScriptHandler compatHandler;
    private Set<String> compatOrigins = Collections.emptySet();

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

    public void applyNotify(boolean hapticEnabled) {
        String script = readRaw(R.raw.notify);
        String js = "(function(){window.__dshHapticEnabled="
                + (hapticEnabled ? "true" : "false")
                + ";if(!window.__dshNotifyHooks){" + script + "}})();";
        web.evaluateJavascript(js, null);
    }

    /**
     * Reenvia cartoes abertos depois que a tela sai da frente. O chamador
     * precisa ja ter marcado o app como nao visivel para o aviso nativo.
     */
    public void rescanNotifyForBackground() {
        String js = "(function(){if(window.__dshNotifyRescan){"
                + "window.__dshNotifyRescan();}})();";
        web.evaluateJavascript(js, null);
    }

    public void applyPanelState() {
        web.evaluateJavascript(readRaw(R.raw.panel_state), null);
    }

    public void clickPageBack() {
        String js = "(function(){return window.__dshBack"
                + "&&window.__dshBack()===true;})()";
        web.evaluateJavascript(js, null);
    }

    public void returnToSession(ValueCallback<String> callback) {
        String js = "(function(){return window.__dshReturnToSession"
                + "&&window.__dshReturnToSession()===true?'true':'false';})()";
        web.evaluateJavascript(js, callback);
    }

    public void dragPluginPage(float progress) {
        String js = "(function(){if(window.__dshPluginDrag){"
                + "window.__dshPluginDrag(" + Float.toString(progress) + ");}})();";
        web.evaluateJavascript(js, null);
    }

    public void endPluginPageDrag(boolean commit) {
        String js = "(function(){if(window.__dshPluginDragEnd){"
                + "window.__dshPluginDragEnd(" + (commit ? "true" : "false") + ");}})();";
        web.evaluateJavascript(js, null);
    }

    public void applyPluginBackCss() {
        String css = readRaw(R.raw.plugin_back);
        String js = "(function(){"
                + "var id='dsh-plugin-back-style';"
                + "var old=document.getElementById(id);if(old)old.remove();"
                + (css.isEmpty() ? "" : "var s=document.createElement('style');s.id=id;"
                        + "s.textContent=" + JSONObject.quote(css) + ";(document.head||document.documentElement).appendChild(s);")
                + "})();";
        web.evaluateJavascript(js, null);
    }

    public void applyPanelScrollCss() {
        String css = readRaw(R.raw.panel_scroll);
        String js = "(function(){"
                + "var id='dsh-panel-scroll-style';"
                + "var old=document.getElementById(id);if(old)old.remove();"
                + (css.isEmpty() ? "" : "var s=document.createElement('style');s.id=id;"
                        + "s.textContent=" + JSONObject.quote(css) + ";(document.head||document.documentElement).appendChild(s);")
                + "})();";
        web.evaluateJavascript(js, null);
    }

    public void applyPlanSelectionCss() {
        String css = readRaw(R.raw.plan_selection);
        String js = "(function(){"
                + "var id='dsh-plan-selection-style';"
                + "var old=document.getElementById(id);if(old)old.remove();"
                + (css.isEmpty() ? "" : "var s=document.createElement('style');s.id=id;"
                        + "s.textContent=" + JSONObject.quote(css) + ";(document.head||document.documentElement).appendChild(s);")
                + "})();";
        web.evaluateJavascript(js, null);
    }

    public void applyComposerRowCss() {
        String css = readRaw(R.raw.composer_row);
        String js = "(function(){"
                + "var id='dsh-composer-row-style';"
                + "var old=document.getElementById(id);if(old)old.remove();"
                + (css.isEmpty() ? "" : "var s=document.createElement('style');s.id=id;"
                        + "s.textContent=" + JSONObject.quote(css) + ";(document.head||document.documentElement).appendChild(s);")
                + "})();";
        web.evaluateJavascript(js, null);
    }

    public boolean compatDocumentStartSupported() {
        return WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT);
    }

    public void setCompatEnabled(boolean enabled) {
        Set<String> desired = enabled
                ? ServerAddresses.originRules(AppConfig.url(context),
                        AppConfig.alternativeUrls(context))
                : Collections.emptySet();
        if (desired.equals(compatOrigins)) {
            return;
        }
        if (compatHandler != null) {
            try {
                compatHandler.remove();
            } catch (RuntimeException ignored) {
                // O script pode já ter sido removido pela destruição da página.
            }
            compatHandler = null;
        }
        compatOrigins = Collections.emptySet();
        if (desired.isEmpty() || !compatDocumentStartSupported()) {
            return;
        }
        try {
            compatHandler = WebViewCompat.addDocumentStartJavaScript(
                    web, readRaw(R.raw.compat), desired);
            compatOrigins = Collections.unmodifiableSet(new LinkedHashSet<>(desired));
        } catch (RuntimeException error) {
            compatHandler = null;
            compatOrigins = Collections.emptySet();
        }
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
                    .append(";(document.head||document.documentElement).appendChild(s);");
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
        String label = context.getString(R.string.voice_button_label);
        StringBuilder js = new StringBuilder("(function(){");
        if (enabled && !script.isEmpty()) {
            js.append("if(!window.__dshVoice){").append(script).append("}");
        }
        js.append("if(window.__dshVoice){window.__dshVoice.setEnabled(")
                .append(enabled ? "true" : "false").append(",")
                .append(JSONObject.quote(label)).append(");}})();");
        web.evaluateJavascript(js.toString(), null);
    }

    public void migrateLegacyPrompts(List<LegacyPromptMigration.Entry> prompts) {
        if (prompts == null || prompts.isEmpty()) {
            return;
        }
        String payload;
        try {
            JSONArray items = new JSONArray();
            for (LegacyPromptMigration.Entry prompt : prompts) {
                JSONObject item = new JSONObject();
                item.put("name", prompt.name());
                item.put("text", prompt.text());
                items.put(item);
            }
            JSONObject body = new JSONObject();
            body.put("op", "import");
            body.put("prompts", items);
            payload = body.toString();
        } catch (JSONException impossible) {
            return;
        }
        String js = "(function(){"
                + "var body=JSON.parse(" + JSONObject.quote(payload) + ");"
                + "var url=new URL('skill-hub/prompt-library',document.baseURI).toString();"
                + "fetch(url,{method:'POST',headers:{accept:'application/json',"
                + "'content-type':'application/json'},credentials:'same-origin',"
                + "body:JSON.stringify(body)})"
                + ".then(function(r){if(!r.ok)throw new Error('http');return r.json();})"
                + ".then(function(d){if(d&&d.version===1&&Array.isArray(d.prompts)"
                + "&&window.DSHNotify&&typeof window.DSHNotify.postMessage==='function'){"
                + "window.DSHNotify.postMessage(JSON.stringify("
                + "{type:'legacyPromptImport',ok:true}));}})"
                + ".catch(function(){});"
                + "})();";
        web.evaluateJavascript(js, null);
    }

    public void startBlobDownload(String url, String suggestedName) {
        String script = readRaw(R.raw.download);
        String js = "(function(){if(!window.__dshDownload){" + script + "}"
                + "if(window.__dshDownload){window.__dshDownload.start("
                + JSONObject.quote(url) + "," + JSONObject.quote(suggestedName)
                + ");}})()";
        web.evaluateJavascript(js, null);
    }

    public void applyTableFullscreen(boolean enabled) {
        String script = readRaw(R.raw.table_fullscreen);
        String css = enabled ? readRaw(R.raw.table_fullscreen_css) : "";
        String openLabel = context.getString(R.string.table_fullscreen_open);
        String closeLabel = context.getString(R.string.table_fullscreen_close);
        StringBuilder js = new StringBuilder("(function(){");
        js.append("var id='dsh-table-fs-style';");
        js.append("var old=document.getElementById(id);if(old)old.remove();");
        if (!css.isEmpty()) {
            js.append("var s=document.createElement('style');s.id=id;");
            js.append("s.textContent=").append(JSONObject.quote(css)).append(";");
            js.append("(document.head||document.documentElement).appendChild(s);");
        }
        if (enabled && !script.isEmpty()) {
            js.append("if(!window.__dshTableFullscreen){").append(script).append("}");
        }
        js.append("if(window.__dshTableFullscreen){window.__dshTableFullscreen.setEnabled(")
                .append(enabled ? "true" : "false").append(",")
                .append(JSONObject.quote(openLabel)).append(",")
                .append(JSONObject.quote(closeLabel)).append(");}");
        js.append("})();");
        web.evaluateJavascript(js.toString(), null);
    }

    public void closeTableFullscreen() {
        String js = "(function(){if(window.__dshTableFullscreen){"
                + "window.__dshTableFullscreen.close(false);}})();";
        web.evaluateJavascript(js, null);
    }

    public void applyBrowserDelegate(boolean enabled) {
        String script = readRaw(R.raw.browser_delegate);
        String js = "(function(){window.__dshInAppBrowserEnabled="
                + (enabled ? "true" : "false") + ";"
                + "if(!window.__dshBrowserDelegate){" + script + "}"
                + "if(window.__dshBrowserDelegate"
                + "&&window.__dshBrowserDelegate.sync)"
                + "{window.__dshBrowserDelegate.sync();}})();";
        web.evaluateJavascript(js, null);
    }

    public void applyDownloadHook(boolean enabled) {
        String script = readRaw(R.raw.download);
        StringBuilder js = new StringBuilder("(function(){window.__dshDownloadEnabled=");
        js.append(enabled ? "true" : "false").append(";");
        if (enabled && !script.isEmpty()) {
            js.append("if(!window.__dshDownload){").append(script).append("}");
        }
        js.append("})();");
        web.evaluateJavascript(js.toString(), null);
    }

    public void applyTouchCss(boolean enabled) {
        String css = enabled ? readRaw(R.raw.touch) : "";
        String js = "(function(){"
                + "var id='dsh-touch-style';"
                + "var old=document.getElementById(id);if(old)old.remove();"
                + (css.isEmpty() ? "" : "var s=document.createElement('style');s.id=id;"
                        + "s.textContent=" + JSONObject.quote(css) + ";(document.head||document.documentElement).appendChild(s);")
                + "})();";
        web.evaluateJavascript(js, null);
    }

    public void applyTextSize(boolean touchEnabled, int textSize) {
        String css = touchEnabled ? TouchStyle.fontCss(textSize) : "";
        String js = "(function(){"
                + "var id='dsh-font-style';"
                + "var old=document.getElementById(id);if(old)old.remove();"
                + (css.isEmpty() ? "" : "var s=document.createElement('style');s.id=id;"
                        + "s.textContent=" + JSONObject.quote(css)
                        + ";(document.head||document.documentElement).appendChild(s);")
                + "})();";
        web.evaluateJavascript(js, null);
    }

    public void insertShareText(String text, ValueCallback<String> callback) {
        String script = "(function(){var text=" + JSONObject.quote(text) + ";"
                + "var el=document.querySelector('[data-composer-input]');"
                + "if(!el)return 'missing';try{el.focus();"
                + "if(el.tagName==='TEXTAREA'||el.tagName==='INPUT'){"
                + "var start=el.value.length;try{el.setSelectionRange(start,start);}catch(e){}"
                + "var old=el.value||'';var ok=document.execCommand('insertText',false,text);"
                + "if(!ok||(el.value||'')===old){el.value=old+text;"
                + "el.dispatchEvent(new Event('input',{bubbles:true}));}return 'ok';}"
                + "var before=el.textContent||'';var sel=window.getSelection();"
                + "var range=document.createRange();range.selectNodeContents(el);"
                + "range.collapse(false);sel.removeAllRanges();sel.addRange(range);"
                + "var lines=text.split(/\\r\\n|\\r|\\n/);var ok=false;"
                + "for(var i=0;i<lines.length;i++){"
                + "if(i>0){var synthetic=new KeyboardEvent('keydown',{"
                + "key:'Enter',code:'Enter',keyCode:13,which:13,shiftKey:true,"
                + "bubbles:true,cancelable:true});el.dispatchEvent(synthetic);}"
                + "if(lines[i].length>0){var partOk=document.execCommand("
                + "'insertText',false,lines[i]);ok=ok||partOk;}}"
                + "var after=el.textContent||'';"
                + "if(!ok && after===before)return 'missing';return 'ok';"
                + "}catch(e){return 'error';}})()";
        web.evaluateJavascript(script, callback);
    }

    public void insertReplyAndSend(String text, String attemptId,
                                   ValueCallback<String> callback) {
        String script = "(function(){var text=" + JSONObject.quote(text) + ";"
                + "var attemptId=" + JSONObject.quote(attemptId == null ? "" : attemptId) + ";"
                + "var norm=function(v){return String(v||'').replace(/\\s+/g,' ').trim();};"
                + "var wanted=norm(text);"
                + "var state=window.__dshReplyInsert;"
                + "if(!state||state.attemptId!==attemptId||state.text!==text){"
                + "state={attemptId:attemptId,text:text,inserted:false,session:''};"
                + "window.__dshReplyInsert=state;}"
                + "var sesEl=document.querySelector('[data-conversation-session]');"
                + "var ses=sesEl?String(sesEl.getAttribute('data-conversation-session')||''):'';"
                + "if(ses){if(!state.session){state.session=ses;}"
                + "else if(state.session!==ses)return 'missing';}"
                + "var el=document.querySelector('[data-composer-input]');"
                + "if(!el)return 'missing';"
                + "if(el.getAttribute('contenteditable')==='false'"
                + "||el.getAttribute('aria-disabled')==='true')return 'disabled';"
                + "var isField=el.tagName==='TEXTAREA'||el.tagName==='INPUT';"
                + "var current=isField?(el.value||''):(el.textContent||'');"
                + "if(!state.inserted){"
                + "if(norm(current).indexOf(wanted)>=0){state.inserted=true;}"
                + "else{try{el.focus();"
                + "if(isField){var old=el.value||'';var start=old.length;"
                + "try{el.setSelectionRange(start,start);}catch(e){}"
                + "var ok=document.execCommand('insertText',false,text);"
                + "if(!ok||el.value===old){el.value=old+text;"
                + "el.dispatchEvent(new Event('input',{bubbles:true}));}"
                + "if(norm(el.value).indexOf(wanted)<0)return 'missing';"
                + "}else{var sel=window.getSelection();"
                + "var range=document.createRange();range.selectNodeContents(el);"
                + "range.collapse(false);sel.removeAllRanges();sel.addRange(range);"
                + "var lines=text.split(/\\r\\n|\\r|\\n/);var ok=false;"
                + "for(var li=0;li<lines.length;li++){"
                + "if(li>0){var synthetic=new KeyboardEvent('keydown',{"
                + "key:'Enter',code:'Enter',keyCode:13,which:13,shiftKey:true,"
                + "bubbles:true,cancelable:true});el.dispatchEvent(synthetic);}"
                + "if(lines[li].length>0){var partOk=document.execCommand("
                + "'insertText',false,lines[li]);ok=ok||partOk;}}"
                + "var after=el.textContent||'';"
                + "if(norm(after).indexOf(wanted)<0)return 'missing';}"
                + "state.inserted=true;"
                + "}catch(e){return 'error';}}}"
                + "var card=el.closest('[data-composer-card]')"
                + "||document.querySelector('[data-composer-card]');"
                + "if(!card)return 'pending';"
                + "var buttons=card.querySelectorAll('button[aria-busy]');"
                + "var send=null;"
                + "for(var i=0;i<buttons.length;i++){var b=buttons[i];"
                + "if(b.closest('[data-composer-overlay]'))continue;"
                + "var r=b.getBoundingClientRect();if(r.width<=0||r.height<=0)continue;"
                + "var s=window.getComputedStyle(b);"
                + "if(s.visibility==='hidden'||s.display==='none')continue;"
                + "send=b;}"
                + "if(!send)return 'missing';"
                + "if(send.disabled)return 'pending';send.click();"
                + "window.__dshReplyInsert=null;return 'ok';})()";
        web.evaluateJavascript(script, callback);
    }

    public void clearReplyInsertState(String attemptId) {
        if (attemptId == null || attemptId.isEmpty()) {
            return;
        }
        String js = "(function(){var state=window.__dshReplyInsert;"
                + "if(state&&state.attemptId===" + JSONObject.quote(attemptId) + "){"
                + "window.__dshReplyInsert=null;}})();";
        web.evaluateJavascript(js, null);
    }

    public void beginShareSession(String session) {
        String js = "(function(){window.__dshShareFiles={session:"
                + JSONObject.quote(session) + ",files:{}};})();";
        web.evaluateJavascript(js, null);
    }

    public void beginShareFile(String token, String name, String mime, long size) {
        String js = "(function(){var s=window.__dshShareFiles;"
                + "if(!s)s={files:{}};"
                + "s.files[" + JSONObject.quote(token) + "]={name:"
                + JSONObject.quote(name) + ",mime:" + JSONObject.quote(mime)
                + ",size:" + size + ",parts:[],received:0};"
                + "window.__dshShareFiles=s;})();";
        web.evaluateJavascript(js, null);
    }

    public void appendShareFileChunk(String token, String base64,
                                     ValueCallback<String> callback) {
        String js = "(function(){var s=window.__dshShareFiles;"
                + "var f=s&&s.files&&s.files[" + JSONObject.quote(token) + "];"
                + "if(!f)return 'error';try{var bin=atob("
                + JSONObject.quote(base64) + ");"
                + "var bytes=new Uint8Array(bin.length);"
                + "for(var i=0;i<bin.length;i++)bytes[i]=bin.charCodeAt(i);"
                + "if(f.received+bytes.length>f.size)return 'error';"
                + "f.parts.push(bytes);f.received+=bytes.length;return 'ok';"
                + "}catch(e){return 'error';}})()";
        web.evaluateJavascript(js, callback);
    }

    public void attachSharedFiles(ValueCallback<String> callback) {
        String js = "(function(){var s=window.__dshShareFiles;"
                + "if(!s||!s.files)return 'error';"
                + "var files=[];try{for(var key in s.files){"
                + "if(!Object.prototype.hasOwnProperty.call(s.files,key))continue;"
                + "var f=s.files[key];var parts=f.parts||[];"
                + "files.push(new File(parts,f.name,{type:f.mime}));}"
                + "if(typeof DataTransfer==='undefined'){"
                + "window.__dshShareFiles=null;return 'fallback';}"
                + "var input=document.querySelector("
                + "'[data-composer-card] input[type=file]')"
                + "||document.querySelector('input[type=file]');"
                + "if(!input||input.disabled||(files.length>1&&!input.multiple)){"
                + "window.__dshShareFiles=null;return 'fallback';}"
                + "var dt=new DataTransfer();for(var i=0;i<files.length;i++){"
                + "dt.items.add(files[i]);}"
                + "input.files=dt.files;"
                + "input.dispatchEvent(new Event('input',{bubbles:true}));"
                + "input.dispatchEvent(new Event('change',{bubbles:true}));"
                + "window.__dshShareFiles=null;return 'ok';"
                + "}catch(e){window.__dshShareFiles=null;return 'fallback';}})()";
        web.evaluateJavascript(js, callback);
    }

    public void openFileInput(ValueCallback<String> callback) {
        String js = "(function(){var input=document.querySelector("
                + "'[data-composer-card] input[type=file]')"
                + "||document.querySelector('input[type=file]');"
                + "if(!input)return 'missing';if(input.disabled)return 'disabled';"
                + "input.click();return 'ok';})()";
        web.evaluateJavascript(js, callback);
    }

    public void clickApprovalButton(String id, int buttonIndex, ValueCallback<String> callback) {
        String script = "(function(){var id=" + JSONObject.quote(id)
                + ";var cards=document.querySelectorAll('[data-approval-key]');"
                + "var card=null;for(var i=0;i<cards.length;i++){"
                + "if(cards[i].getAttribute('data-approval-key')===id){card=cards[i];break;}}"
                + "if(!card)return 'missing';var buttons=card.querySelectorAll('button');"
                + "if(buttons.length<2)return 'missing';"
                + "var index=buttons.length-2+" + buttonIndex + ";"
                + "if(index<0||index>=buttons.length)return 'missing';"
                + "var button=buttons[index];"
                + "if(button.disabled)return 'disabled';button.click();return 'ok';})()";
        web.evaluateJavascript(script, callback);
    }

    public void openPanel(EdgeSwipeRules.Side side) {
        if (side == EdgeSwipeRules.Side.LEFT) {
            clickFirstUsable("[data-sidebar-opener]", "[data-sidebar-toggle]");
        } else {
            clickFirstUsable("[data-sidebar-right-expand]");
        }
    }

    public void clickNewChat(ValueCallback<String> callback) {
        String js = "(function(){var button=document.querySelector("
                + JSONObject.quote("[data-slot=\"sidebar.session.action\"] button") + ");"
                + "var usable=function(el){if(!el||el.disabled)return false;"
                + "var r=el.getBoundingClientRect();if(r.width<=0||r.height<=0)return false;"
                + "var s=window.getComputedStyle(el);"
                + "return s.visibility!=='hidden'&&s.display!=='none';};"
                + "if(!usable(button)){var opener=document.querySelector("
                + "'[data-sidebar-opener]');if(usable(opener))opener.click();"
                + "return 'missing';}"
                + "button.click();return 'ok';})()";
        web.evaluateJavascript(js, callback);
    }

    public void closePanel(EdgeSwipeRules.Side side) {
        clickFirstUsable(side == EdgeSwipeRules.Side.LEFT
                ? "[data-shortcut-modal='sidebar'][aria-modal='true'] [data-sidebar-toggle]"
                : "[data-sidebar-right-session][data-sidebar-right-open]"
                        + " [data-sidebar-right-toggle]");
    }

    private void clickFirstUsable(String... selectors) {
        StringBuilder js = new StringBuilder("(function(){var groups=[");
        for (int i = 0; i < selectors.length; i++) {
            if (i > 0) {
                js.append(',');
            }
            js.append(JSONObject.quote(selectors[i]));
        }
        js.append("];")
                .append("for(var g=0;g<groups.length;g++){")
                .append("var nodes=document.querySelectorAll(groups[g]);")
                .append("for(var i=0;i<nodes.length;i++){")
                .append("var b=nodes[i],r=b.getBoundingClientRect();")
                .append("if(b.disabled||r.width<=0||r.height<=0)continue;")
                .append("var s=window.getComputedStyle(b);")
                .append("if(s.visibility==='hidden'||s.display==='none')continue;")
                .append("var e=document.elementFromPoint(")
                .append("r.left+r.width/2,r.top+r.height/2);")
                .append("if(!e||!(e===b||b.contains(e)))continue;")
                .append("b.click();return;")
                .append("}")
                .append("}")
                .append("})();");
        web.evaluateJavascript(js.toString(), null);
    }

    private String readRaw(int resId) {
        synchronized (RAW_CACHE) {
            String cached = RAW_CACHE.get(resId);
            if (cached != null) {
                return cached;
            }
        }
        try (InputStream in = context.getResources().openRawResource(resId)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] chunk = new byte[4096];
            int read;
            while ((read = in.read(chunk)) > 0) {
                out.write(chunk, 0, read);
            }
            String value = new String(out.toByteArray(), StandardCharsets.UTF_8);
            synchronized (RAW_CACHE) {
                RAW_CACHE.put(resId, value);
            }
            return value;
        } catch (Exception e) {
            return "";
        }
    }
}
