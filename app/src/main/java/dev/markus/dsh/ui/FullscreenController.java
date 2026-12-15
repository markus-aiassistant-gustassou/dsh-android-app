package dev.markus.dsh.ui;

import android.app.Activity;
import android.os.Build;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

/**
 * Oculta ou restaura as barras de status e navegação na tela principal.
 *
 * Com a tela cheia ligada, o conteúdo passa a ocupar também a área do recorte
 * da câmera e das barras escondidas, evitando a borda preta no topo. Como o
 * modo edge-to-edge deixa de redimensionar a janela sozinho para o teclado, a
 * altura do teclado é aplicada como preenchimento inferior da área de conteúdo
 * para o WebView continuar subindo acima do teclado.
 */
public final class FullscreenController {

    private FullscreenController() {
    }

    public static void apply(Activity activity, boolean enabled) {
        Window window = activity.getWindow();
        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(window, window.getDecorView());
        WindowCompat.setDecorFitsSystemWindows(window, !enabled);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            WindowManager.LayoutParams attrs = window.getAttributes();
            attrs.layoutInDisplayCutoutMode = enabled
                    ? WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                    : WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_DEFAULT;
            window.setAttributes(attrs);
        }
        View content = activity.findViewById(android.R.id.content);
        if (enabled) {
            ViewCompat.setOnApplyWindowInsetsListener(content, (view, insets) -> {
                Insets ime = insets.getInsets(WindowInsetsCompat.Type.ime());
                view.setPadding(0, 0, 0, ime.bottom);
                return insets;
            });
            ViewCompat.requestApplyInsets(content);
            controller.setSystemBarsBehavior(
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            controller.hide(WindowInsetsCompat.Type.systemBars());
        } else {
            ViewCompat.setOnApplyWindowInsetsListener(content, null);
            content.setPadding(0, 0, 0, 0);
            ViewCompat.requestApplyInsets(content);
            controller.show(WindowInsetsCompat.Type.systemBars());
        }
    }
}
