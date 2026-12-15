package dev.markus.dsh;

import android.app.Activity;
import android.content.res.Configuration;
import android.graphics.Color;
import android.os.Build;
import android.view.Window;
import android.view.WindowManager;

import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsControllerCompat;

/**
 * Aplica o tema claro ou escuro antes de a tela ser montada.
 *
 * O modo "seguir o sistema" consulta a configuração atual de modo noturno. Os
 * modos "claro" e "escuro" forçam a escolha do usuário.
 */
final class ThemeUtil {

    private ThemeUtil() {
    }

    static void apply(Activity activity) {
        activity.setTheme(isDark(activity) ? R.style.AppTheme_Dark : R.style.AppTheme);
    }

    static boolean isDark(Activity activity) {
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
    static void applySystemBars(Activity activity) {
        Window window = activity.getWindow();
        boolean dark = isDark(activity);
        int barColor = dark ? Color.BLACK : Color.WHITE;
        WindowCompat.setDecorFitsSystemWindows(window, true);
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        window.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS
                | WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION);
        window.setStatusBarColor(barColor);
        window.setNavigationBarColor(barColor);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.setNavigationBarContrastEnforced(false);
            window.setStatusBarContrastEnforced(false);
        }
        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(window, window.getDecorView());
        controller.setAppearanceLightStatusBars(!dark);
        controller.setAppearanceLightNavigationBars(!dark);
    }
}
