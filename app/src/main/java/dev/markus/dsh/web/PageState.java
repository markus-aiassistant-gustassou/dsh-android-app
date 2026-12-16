package dev.markus.dsh.web;

import android.content.Context;

import dev.markus.dsh.config.AppConfig;
import dev.markus.dsh.config.AppModules;
import dev.markus.dsh.config.ModuleId;

/**
 * Fotografia imutável dos módulos que mudam algo na página do DSH.
 */
public final class PageState {
    public final boolean muted;
    public final boolean touchMode;
    public final int textSize;
    public final boolean compat;
    public final boolean mobileShell;
    public final boolean enterNewline;
    public final boolean voice;
    public final boolean nativeDownload;
    public final boolean haptic;
    public final boolean sidebarDrag;
    public final boolean keyboardOpen;

    private PageState(boolean muted, boolean touchMode, int textSize, boolean compat,
                      boolean mobileShell, boolean enterNewline, boolean voice,
                      boolean nativeDownload, boolean haptic, boolean keyboardOpen,
                      boolean sidebarDrag) {
        this.muted = muted;
        this.touchMode = touchMode;
        this.textSize = textSize;
        this.compat = compat;
        this.mobileShell = mobileShell;
        this.enterNewline = enterNewline;
        this.voice = voice;
        this.nativeDownload = nativeDownload;
        this.haptic = haptic;
        this.keyboardOpen = keyboardOpen;
        this.sidebarDrag = sidebarDrag;
    }

    public static PageState read(Context context, boolean keyboardOpen) {
        return new PageState(
                AppModules.isEnabled(context, ModuleId.MUTE_START),
                AppModules.isEnabled(context, ModuleId.TOUCH),
                AppConfig.textSize(context),
                AppModules.isEnabled(context, ModuleId.WEB_COMPAT),
                AppModules.isEnabled(context, ModuleId.MOBILE_SHELL),
                AppModules.isEnabled(context, ModuleId.ENTER_NEWLINE),
                AppModules.isEnabled(context, ModuleId.VOICE_INPUT),
                AppModules.isEnabled(context, ModuleId.NATIVE_DOWNLOAD),
                AppModules.isEnabled(context, ModuleId.HAPTIC_FEEDBACK),
                keyboardOpen,
                AppModules.isEnabled(context, ModuleId.SIDEBAR_BAR_DRAG));
    }
}
