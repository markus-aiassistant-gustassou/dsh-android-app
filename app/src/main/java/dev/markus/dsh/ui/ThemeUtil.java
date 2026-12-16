package dev.markus.dsh.ui;

import dev.markus.dsh.R;

import android.app.Activity;
import android.content.res.Configuration;
import android.graphics.Color;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import dev.markus.dsh.config.AppConfig;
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
        activity.setTheme(isDark(activity)
                ? R.style.AppTheme_Settings_Dark : R.style.AppTheme_Settings);
    }

    public static boolean isDark(Activity activity) {
        int mode = AppConfig.themeMode(activity);
        boolean systemDark = (activity.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        return mode == AppConfig.THEME_DARK
                || (mode == AppConfig.THEME_SYSTEM && systemDark);
    }

    /**
     * Aplica as cores das barras do sistema depois que a janela existe. É
     * necessário repetir em cada tela e no onResume porque alguns fabricantes,
     * como a Xiaomi, restauram a barra branca ao abrir ou ao voltar do fundo.
     */
    public static void applySystemBars(Activity activity) {
        Window window = activity.getWindow();
        boolean dark = isDark(activity);
        int barColor = dark ? Color.BLACK : Color.WHITE;
        window.setStatusBarColor(barColor);
        window.setNavigationBarColor(barColor);
        window.setNavigationBarContrastEnforced(false);
        window.setStatusBarContrastEnforced(false);
        WindowCompat.setDecorFitsSystemWindows(window, false);
        WindowManager.LayoutParams attrs = window.getAttributes();
        attrs.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        window.setAttributes(attrs);
        if (!(activity instanceof MainActivity)) {
            View content = activity.findViewById(android.R.id.content);
            ViewCompat.setOnApplyWindowInsetsListener(content, (view, insets) -> {
                Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                Insets cutout = insets.getInsets(WindowInsetsCompat.Type.displayCutout());
                Insets ime = insets.getInsets(WindowInsetsCompat.Type.ime());
                int left = Math.max(systemBars.left, cutout.left);
                int top = Math.max(systemBars.top, cutout.top);
                int right = Math.max(systemBars.right, cutout.right);
                int bottom = Math.max(systemBars.bottom, ime.bottom);
                view.setPadding(left, top, right, bottom);
                return insets;
            });
            ViewCompat.requestApplyInsets(content);
        }
        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(window, window.getDecorView());
        controller.setAppearanceLightStatusBars(!dark);
        controller.setAppearanceLightNavigationBars(!dark);
    }
}
