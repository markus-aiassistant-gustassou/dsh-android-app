package dev.markus.dsh.ui;

import android.app.Activity;
import android.view.Window;

import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

/**
 * Oculta ou restaura as barras de status e navegação na tela principal.
 * O conteúdo continua sendo ajustado pelo modo adjustResize, então o teclado
 * virtual e o redimensionamento do WebView seguem iguais.
 */
public final class FullscreenController {

    private FullscreenController() {
    }

    public static void apply(Activity activity, boolean enabled) {
        Window window = activity.getWindow();
        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(window, window.getDecorView());
        if (enabled) {
            controller.setSystemBarsBehavior(
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            controller.hide(WindowInsetsCompat.Type.systemBars());
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars());
        }
    }
}
