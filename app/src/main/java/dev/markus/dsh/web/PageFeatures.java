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
        scripts.applyPanelState();
        scripts.applyPanelScrollCss();
        scripts.applyPlanSelectionCss();
        scripts.applyTouchCss(state.touchMode);
        scripts.applyTextSize(state.touchMode, state.textSize);
        scripts.setCompatEnabled(state.compat);
        scripts.applyMobileShell(state.mobileShell, state.enterNewline, state.keyboardOpen);
        scripts.applyVoice(state.voice);
        scripts.applyPromptLibrary(state.prompts);
        if (state.compat) {
            scripts.applyCompatNow();
        }
        scripts.applyDownloadHook(state.nativeDownload);
        last = state;
        return state;
    }

    public PageState applyLive(boolean pageLoaded, boolean keyboardOpen) {
        PageState state = PageState.read(context, keyboardOpen);
        scripts.setCompatEnabled(state.compat);
        if (!pageLoaded) {
            return state;
        }
        scripts.applyMute(state.muted);
        if (last == null || state.haptic != last.haptic) {
            scripts.applyNotify(state.haptic);
        }
        if (last == null || state.touchMode != last.touchMode
                || state.textSize != last.textSize) {
            scripts.applyTouchCss(state.touchMode);
            scripts.applyTextSize(state.touchMode, state.textSize);
        }
        scripts.applyMobileShell(state.mobileShell, state.enterNewline, state.keyboardOpen);
        scripts.applyVoice(state.voice);
        scripts.applyPromptLibrary(state.prompts);
        if (state.compat) {
            scripts.applyCompatNow();
        }
        scripts.applyDownloadHook(state.nativeDownload);
        last = state;
        return state;
    }
}
