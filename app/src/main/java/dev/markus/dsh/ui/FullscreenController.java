package dev.markus.dsh.ui;

import android.app.Activity;
import android.graphics.Color;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

/**
 * Controla as barras do sistema na tela principal e os insets do conteúdo.
 *
 * A janela usa edge-to-edge sempre. Na tela cheia as barras ficam ocultas e
 * os insets delas são ignorados no layout, então mostrá-las temporariamente
 * com o gesto da borda não encolhe nem desloca o WebView. O teclado continua
 * sendo respeitado por meio do inset de IME e o recorte da câmera continua
 * virando padding para não esconder controles atrás dele. Fora da tela cheia,
 * os insets das barras e do recorte da câmera viram padding do conteúdo.
 */
public final class FullscreenController {

    private FullscreenController() {
    }

    public static void apply(Activity activity, boolean enabled) {
        ThemeUtil.applySystemBars(activity);
        Window window = activity.getWindow();
        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(window, window.getDecorView());
        WindowCompat.setDecorFitsSystemWindows(window, false);
        WindowManager.LayoutParams attrs = window.getAttributes();
        attrs.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        window.setAttributes(attrs);
        if (enabled) {
            window.setStatusBarColor(Color.TRANSPARENT);
            window.setNavigationBarColor(Color.TRANSPARENT);
        }
        View content = activity.findViewById(android.R.id.content);
        ViewCompat.setOnApplyWindowInsetsListener(content, (view, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            Insets cutout = insets.getInsets(WindowInsetsCompat.Type.displayCutout());
            Insets ime = insets.getInsets(WindowInsetsCompat.Type.ime());
            int left = 0;
            int top = 0;
            int right = 0;
            int bottom;
            if (enabled) {
                // As barras do sistema podem aparecer por um instante no
                // gesto da borda; ignorá-las mantém o viewport estável, mas o
                // recorte da câmera não pode cobrir os controles do topo.
                left = cutout.left;
                top = cutout.top;
                right = cutout.right;
                bottom = Math.max(cutout.bottom, ime.bottom);
            } else {
                left = Math.max(systemBars.left, cutout.left);
                top = Math.max(systemBars.top, cutout.top);
                right = Math.max(systemBars.right, cutout.right);
                bottom = Math.max(systemBars.bottom, ime.bottom);
            }
            view.setPadding(left, top, right, bottom);
            return insets;
        });
        ViewCompat.requestApplyInsets(content);
        controller.setSystemBarsBehavior(
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
        if (enabled) {
            controller.hide(WindowInsetsCompat.Type.systemBars());
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars());
        }
    }
}
