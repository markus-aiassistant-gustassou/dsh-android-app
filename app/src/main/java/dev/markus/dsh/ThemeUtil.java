package dev.markus.dsh;

import android.app.Activity;
import android.content.res.Configuration;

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
        int mode = AppConfig.themeMode(activity);
        boolean systemDark = (activity.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        boolean dark = mode == AppConfig.THEME_DARK
                || (mode == AppConfig.THEME_SYSTEM && systemDark);
        activity.setTheme(dark ? R.style.AppTheme_Dark : R.style.AppTheme);
    }
}
