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
    public final boolean tableFullscreen;
    public final boolean inAppBrowser;
    public final boolean keyboardOpen;

    private PageState(boolean muted, boolean touchMode, int textSize, boolean compat,
                      boolean mobileShell, boolean enterNewline, boolean voice,
                      boolean nativeDownload, boolean haptic, boolean tableFullscreen,
                      boolean inAppBrowser, boolean keyboardOpen) {
        this.muted = muted;
        this.touchMode = touchMode;
        this.textSize = textSize;
        this.compat = compat;
        this.mobileShell = mobileShell;
        this.enterNewline = enterNewline;
        this.voice = voice;
        this.nativeDownload = nativeDownload;
        this.haptic = haptic;
        this.tableFullscreen = tableFullscreen;
        this.inAppBrowser = inAppBrowser;
        this.keyboardOpen = keyboardOpen;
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
                AppModules.isEnabled(context, ModuleId.TABLE_FULLSCREEN),
                AppModules.isEnabled(context, ModuleId.IN_APP_BROWSER),
                keyboardOpen);
    }
}
