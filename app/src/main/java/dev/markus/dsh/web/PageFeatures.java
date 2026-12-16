package dev.markus.dsh.web;

import android.content.Context;

/**
 * Único lugar que lê os módulos ligados à página e aplica os scripts e CSS
 * correspondentes. Usado no fim da carga e quando a tela Configurar muda uma
 * opção com a página aberta. Os scripts injetados são idempotentes e os CSS
 * substituem a própria tag, então repetir a aplicação é seguro.
 */
public final class PageFeatures {

    private final Context context;
    private final PageScripts scripts;
    private PageState last;

    public PageFeatures(Context context, PageScripts scripts) {
        this.context = context.getApplicationContext();
        this.scripts = scripts;
    }

    public PageState applyAfterLoad(boolean keyboardOpen) {
        PageState state = PageState.read(context, keyboardOpen);
        scripts.applyMute(state.muted);
        scripts.applyNotify(state.haptic);
        scripts.applyPanelState(state.sidebarDrag);
        scripts.applyPanelScrollCss();
        scripts.applyTouchCss(state.touchMode);
        scripts.applyTextSize(state.touchMode, state.textSize);
        scripts.setCompatEnabled(state.compat);
        scripts.applyMobileShell(state.mobileShell, state.enterNewline, state.keyboardOpen);
        scripts.applyVoice(state.voice);
        if (state.compat) {
            scripts.applyCompatNow();
        }
        scripts.applyDownloadHook(state.nativeDownload);
        last = state;
        return state;
    }

    public PageState applyLive(boolean pageLoaded, boolean keyboardOpen) {
        PageState state = PageState.read(context, keyboardOpen);
        scripts.applyMute(state.muted);
        scripts.setCompatEnabled(state.compat);
        if (last == null || state.haptic != last.haptic) {
            scripts.applyNotify(state.haptic);
        }
        if (last == null || state.sidebarDrag != last.sidebarDrag) {
            scripts.applyPanelState(state.sidebarDrag);
        }
        if (last == null || state.touchMode != last.touchMode
                || state.textSize != last.textSize) {
            scripts.applyTouchCss(state.touchMode);
            scripts.applyTextSize(state.touchMode, state.textSize);
        }
        if (pageLoaded) {
            scripts.applyMobileShell(state.mobileShell, state.enterNewline, state.keyboardOpen);
            scripts.applyVoice(state.voice);
            if (state.compat) {
                scripts.applyCompatNow();
            }
            scripts.applyDownloadHook(state.nativeDownload);
        }
        last = state;
        return state;
    }
}
