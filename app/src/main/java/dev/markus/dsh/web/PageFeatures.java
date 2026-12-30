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
        scripts.applyPluginBackCss();
        scripts.applyPanelScrollCss();
        scripts.applyPlanSelectionCss();
        scripts.applyTouchCss(state.touchMode);
        scripts.applyComposerRowCss();
        scripts.applyTextSize(state.touchMode, state.textSize);
        scripts.setCompatEnabled(state.compat);
        scripts.applyMobileShell(state.mobileShell, state.enterNewline, state.keyboardOpen);
        scripts.applyVoice(state.voice);
        if (state.compat) {
            scripts.applyCompatNow();
        }
        scripts.applyDownloadHook(state.nativeDownload);
        scripts.applyTableFullscreen(state.tableFullscreen);
        scripts.applyBrowserDelegate(state.inAppBrowser);
        last = state;
        return state;
    }

    public PageState applyLive(boolean pageLoaded, boolean keyboardOpen) {
        PageState state = PageState.read(context, keyboardOpen);
        scripts.setCompatEnabled(state.compat);
        if (!pageLoaded) {
            return state;
        }
        // Diff completo contra a última aplicação: cada campo que não mudou
        // não recria tag de estilo nem reexecuta script no onResume.
        boolean mutedChanged = last == null || state.muted != last.muted;
        boolean hapticChanged = last == null || state.haptic != last.haptic;
        boolean touchModeChanged = last == null || state.touchMode != last.touchMode;
        boolean textSizeChanged = last == null || state.textSize != last.textSize;
        boolean mobileShellChanged = last == null
                || state.mobileShell != last.mobileShell
                || state.enterNewline != last.enterNewline
                || state.keyboardOpen != last.keyboardOpen;
        boolean voiceChanged = last == null || state.voice != last.voice;
        boolean compatChanged = last == null || state.compat != last.compat;
        boolean nativeDownloadChanged = last == null
                || state.nativeDownload != last.nativeDownload;
        boolean tableFullscreenChanged = last == null
                || state.tableFullscreen != last.tableFullscreen;
        boolean inAppBrowserChanged = last == null
                || state.inAppBrowser != last.inAppBrowser;
        if (mutedChanged) {
            scripts.applyMute(state.muted);
        }
        if (hapticChanged) {
            scripts.applyNotify(state.haptic);
        }
        if (touchModeChanged) {
            scripts.applyTouchCss(state.touchMode);
        }
        if (touchModeChanged || textSizeChanged) {
            scripts.applyTextSize(state.touchMode, state.textSize);
        }
        if (mobileShellChanged) {
            scripts.applyMobileShell(state.mobileShell, state.enterNewline,
                    state.keyboardOpen);
        }
        if (voiceChanged) {
            scripts.applyVoice(state.voice);
        }
        if (compatChanged && state.compat) {
            scripts.applyCompatNow();
        }
        if (nativeDownloadChanged) {
            scripts.applyDownloadHook(state.nativeDownload);
        }
        if (tableFullscreenChanged) {
            scripts.applyTableFullscreen(state.tableFullscreen);
        }
        if (inAppBrowserChanged) {
            scripts.applyBrowserDelegate(state.inAppBrowser);
        }
        last = state;
        return state;
    }
}
