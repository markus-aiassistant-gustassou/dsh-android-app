package dev.markus.dsh.ui;

import dev.markus.dsh.R;

import android.app.Activity;
import android.content.Context;
import android.content.res.Configuration;
import android.graphics.drawable.Drawable;
import android.graphics.Color;
import android.os.Build;
import android.util.TypedValue;
import android.view.View;
import android.view.ContextThemeWrapper;
import android.view.Window;
import android.view.WindowManager;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import com.google.android.material.color.DynamicColors;
import dev.markus.dsh.config.AppConfig;
import dev.markus.dsh.config.SettingOptions;
import dev.markus.dsh.main.MainActivity;




/**
 * Aplica o tema claro ou escuro antes de a tela ser montada.
 *
 * O modo "seguir o sistema" consulta a configuração atual de modo noturno. Os
 * modos "claro" e "escuro" forçam a escolha do usuário.
 */
public final class ThemeUtil {

    private ThemeUtil() {
    }

    public static void apply(Activity activity) {
        activity.setTheme(isDark(activity) ? R.style.AppTheme_Dark : R.style.AppTheme);
    }

    public static void applySettings(Activity activity) {
        boolean dark = isDark(activity);
        activity.setTheme(dark
                ? R.style.AppTheme_Settings_Dark : R.style.AppTheme_Settings);
        int accent = accentIndex(activity);
        if (SettingOptions.accentIndex(accent) == SettingOptions.ACCENT_DYNAMIC) {
            DynamicColors.applyToActivityIfAvailable(activity);
        } else {
            applyAccent(activity, dark, accent);
        }
    }

    public static void applySwipeSettings(Activity activity) {
        boolean dark = isDark(activity);
        activity.setTheme(dark
                ? R.style.AppTheme_Settings_Swipe_Dark
                : R.style.AppTheme_Settings_Swipe);
        int accent = accentIndex(activity);
        if (SettingOptions.accentIndex(accent) == SettingOptions.ACCENT_DYNAMIC) {
            DynamicColors.applyToActivityIfAvailable(activity);
        } else {
            applyAccent(activity, dark, accent);
        }
    }

    public static Context settingsContext(Activity activity) {
        boolean dark = isDark(activity);
        ContextThemeWrapper wrapper = new ContextThemeWrapper(activity,
                dark ? R.style.AppTheme_Settings_Dark : R.style.AppTheme_Settings);
        int accent = SettingOptions.accentIndex(accentIndex(activity));
        if (accent == SettingOptions.ACCENT_DYNAMIC) {
            return DynamicColors.wrapContextIfAvailable(wrapper);
        }
        wrapper.getTheme().applyStyle(accentStyle(dark, accent), true);
        return wrapper;
    }

    public static int accentIndex(android.content.Context context) {
        return AppConfig.accentColor(context);
    }

    private static void applyAccent(Activity activity, boolean dark, int accent) {
        activity.getTheme().applyStyle(accentStyle(dark, accent), true);
    }

    static int accentStyle(boolean dark, int accent) {
        switch (SettingOptions.accentIndex(accent)) {
            case 1:
                return dark ? R.style.ThemeOverlay_Dsh_Menu_Emerald_Dark
                        : R.style.ThemeOverlay_Dsh_Menu_Emerald;
            case 2:
                return dark ? R.style.ThemeOverlay_Dsh_Menu_Amber_Dark
                        : R.style.ThemeOverlay_Dsh_Menu_Amber;
            case 3:
                return dark ? R.style.ThemeOverlay_Dsh_Menu_Rose_Dark
                        : R.style.ThemeOverlay_Dsh_Menu_Rose;
            case 4:
                return dark ? R.style.ThemeOverlay_Dsh_Menu_Blue_Dark
                        : R.style.ThemeOverlay_Dsh_Menu_Blue;
            case 0:
            default:
                return dark ? R.style.ThemeOverlay_Dsh_Menu_Indigo_Dark
                        : R.style.ThemeOverlay_Dsh_Menu_Indigo;
        }
    }

    public static int accentColor(boolean dark, int accent) {
        switch (SettingOptions.accentIndex(accent)) {
            case 1:
                return dark ? R.color.menu_emerald_dark_primary
                        : R.color.menu_emerald_light_primary;
            case 2:
                return dark ? R.color.menu_amber_dark_primary
                        : R.color.menu_amber_light_primary;
            case 3:
                return dark ? R.color.menu_rose_dark_primary
                        : R.color.menu_rose_light_primary;
            case 4:
                return dark ? R.color.menu_blue_dark_primary
                        : R.color.menu_blue_light_primary;
            case 0:
            default:
                return dark ? R.color.menu_indigo_dark_primary
                        : R.color.menu_indigo_light_primary;
        }
    }

    public static int accentColor(Context context) {
        return accentColor(context, isDarkContext(context), accentIndex(context));
    }

    public static int accentColor(Context context, boolean dark, int accent) {
        int safe = SettingOptions.accentIndex(accent);
        if (safe == SettingOptions.ACCENT_DYNAMIC) {
            if (DynamicColors.isDynamicColorAvailable()) {
                return context.getColor(dark
                        ? android.R.color.system_accent1_200
                        : android.R.color.system_accent1_600);
            }
            safe = AppConfig.DEFAULT_ACCENT;
        }
        return context.getColor(accentColor(dark, safe));
    }

    public static int accentContainerColor(boolean dark, int accent) {
        switch (SettingOptions.accentIndex(accent)) {
            case 1:
                return dark ? R.color.menu_emerald_dark_primary_container
                        : R.color.menu_emerald_light_primary_container;
            case 2:
                return dark ? R.color.menu_amber_dark_primary_container
                        : R.color.menu_amber_light_primary_container;
            case 3:
                return dark ? R.color.menu_rose_dark_primary_container
                        : R.color.menu_rose_light_primary_container;
            case 4:
                return dark ? R.color.menu_blue_dark_primary_container
                        : R.color.menu_blue_light_primary_container;
            case 0:
            default:
                return dark ? R.color.menu_indigo_dark_primary_container
                        : R.color.menu_indigo_light_primary_container;
        }
    }

    public static int accentOnContainerColor(boolean dark, int accent) {
        switch (SettingOptions.accentIndex(accent)) {
            case 1:
                return dark ? R.color.menu_emerald_dark_on_primary_container
                        : R.color.menu_emerald_light_on_primary_container;
            case 2:
                return dark ? R.color.menu_amber_dark_on_primary_container
                        : R.color.menu_amber_light_on_primary_container;
            case 3:
                return dark ? R.color.menu_rose_dark_on_primary_container
                        : R.color.menu_rose_light_on_primary_container;
            case 4:
                return dark ? R.color.menu_blue_dark_on_primary_container
                        : R.color.menu_blue_light_on_primary_container;
            case 0:
            default:
                return dark ? R.color.menu_indigo_dark_on_primary_container
                        : R.color.menu_indigo_light_on_primary_container;
        }
    }

    public static boolean isDark(Activity activity) {
        return isDarkContext(activity);
    }

    private static boolean isDarkContext(Context context) {
        int mode = AppConfig.themeMode(context);
        boolean systemDark = (context.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        return mode == AppConfig.THEME_DARK
                || (mode == AppConfig.THEME_SYSTEM && systemDark);
    }

    static int barColor(Activity activity) {
        return isDark(activity) ? Color.BLACK : Color.WHITE;
    }

    static int backgroundColor(Activity activity) {
        TypedValue value = new TypedValue();
        if (activity.getTheme().resolveAttribute(
                android.R.attr.colorBackground, value, true)
                && value.type >= TypedValue.TYPE_FIRST_COLOR_INT
                && value.type <= TypedValue.TYPE_LAST_COLOR_INT) {
            return value.data;
        }
        return activity.getColor(isDark(activity)
                ? R.color.background_dark : R.color.background_light);
    }

    @SuppressWarnings("deprecation")
    private static void applyLegacySystemBarColors(Window window, int barColor) {
        window.setStatusBarColor(barColor);
        window.setNavigationBarColor(barColor);
        window.setStatusBarContrastEnforced(false);
    }

    /**
     * Aplica as cores das barras do sistema depois que a janela existe. É
     * necessário repetir em cada tela e no onResume porque alguns fabricantes,
     * como a Xiaomi, restauram a barra branca ao abrir ou ao voltar do fundo.
     */
    @SuppressWarnings("deprecation")
    public static void applySystemBars(Activity activity) {
        applySystemBars(activity, true);
    }

    public static void applySwipeSystemBars(Activity activity) {
        applySystemBars(activity, false);
    }

    @SuppressWarnings("deprecation")
    private static void applySystemBars(Activity activity, boolean fillCenter) {
        Window window = activity.getWindow();
        boolean dark = isDark(activity);
        int barColor = barColor(activity);
        int backgroundColor = backgroundColor(activity);
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            applyLegacySystemBarColors(window, barColor);
        }
        window.setNavigationBarContrastEnforced(false);
        WindowCompat.setDecorFitsSystemWindows(window, false);
        WindowManager.LayoutParams attrs = window.getAttributes();
        attrs.layoutInDisplayCutoutMode =
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM
                        ? WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                        : WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        window.setAttributes(attrs);
        if (!(activity instanceof MainActivity)) {
            View content = activity.findViewById(android.R.id.content);
            SystemBarScrimDrawable scrim =
                    obtainScrim(content, backgroundColor, barColor, fillCenter);
            ViewCompat.setOnApplyWindowInsetsListener(content, (view, insets) -> {
                Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                Insets cutout = insets.getInsets(WindowInsetsCompat.Type.displayCutout());
                Insets ime = insets.getInsets(WindowInsetsCompat.Type.ime());
                int left = Math.max(systemBars.left, cutout.left);
                int top = Math.max(systemBars.top, cutout.top);
                int right = Math.max(systemBars.right, cutout.right);
                int bandBottom = Math.max(systemBars.bottom, cutout.bottom);
                int paddingBottom = Math.max(Math.max(systemBars.bottom, cutout.bottom), ime.bottom);
                scrim.configure(backgroundColor, barColor,
                        left, top, right, bandBottom);
                view.setPadding(left, top, right, paddingBottom);
                return insets;
            });
            ViewCompat.requestApplyInsets(content);
        }
        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(window, window.getDecorView());
        controller.setAppearanceLightStatusBars(!dark);
        controller.setAppearanceLightNavigationBars(!dark);
    }

    static SystemBarScrimDrawable obtainScrim(View content, int backgroundColor,
                                             int barColor) {
        return obtainScrim(content, backgroundColor, barColor, true);
    }

    static SystemBarScrimDrawable obtainScrim(View content, int backgroundColor,
                                             int barColor, boolean fillCenter) {
        Drawable current = content.getBackground();
        SystemBarScrimDrawable scrim;
        if (current instanceof SystemBarScrimDrawable) {
            scrim = (SystemBarScrimDrawable) current;
        } else {
            scrim = new SystemBarScrimDrawable(backgroundColor, barColor);
            content.setBackground(scrim);
        }
        scrim.setColors(backgroundColor, barColor);
        scrim.setFillCenter(fillCenter);
        return scrim;
    }
}
