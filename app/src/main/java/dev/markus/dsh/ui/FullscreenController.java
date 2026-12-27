package dev.markus.dsh.ui;

import android.app.Activity;
import android.graphics.Color;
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
 * Controla as barras do sistema na tela principal e os insets do conteúdo.
 *
 * A janela usa edge-to-edge sempre. Na tela cheia as barras ficam ocultas e
 * os insets delas são ignorados no layout, então mostrá-las temporariamente
 * com o gesto da borda não encolhe nem desloca o WebView. O conteúdo se
 * estende até todas as bordas, inclusive atrás do recorte da câmera; só o
 * recorte inferior continua virando padding. O teclado continua sendo
 * respeitado por meio do inset de IME. Fora da tela cheia, os insets das
 * barras e do recorte da câmera viram padding do conteúdo.
 */
public final class FullscreenController {

    public interface InsetsListener {
        void onKeyboardChanged(boolean open);
    }

    private FullscreenController() {
    }

    public static void apply(Activity activity, boolean enabled) {
        apply(activity, enabled, null);
    }

    @SuppressWarnings("deprecation")
    public static void apply(Activity activity, boolean enabled, InsetsListener listener) {
        ThemeUtil.applySystemBars(activity);
        Window window = activity.getWindow();
        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(window, window.getDecorView());
        WindowCompat.setDecorFitsSystemWindows(window, false);
        WindowManager.LayoutParams attrs = window.getAttributes();
        attrs.layoutInDisplayCutoutMode =
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM
                        ? WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                        : WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        window.setAttributes(attrs);
        if (enabled && Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            applyLegacyTransparentBars(window);
        }
        int barColor = ThemeUtil.barColor(activity);
        int backgroundColor = ThemeUtil.backgroundColor(activity);
        View content = activity.findViewById(android.R.id.content);
        SystemBarScrimDrawable scrim =
                ThemeUtil.obtainScrim(content, backgroundColor, barColor);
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
                // gesto da borda; ignorá-las mantém o viewport estável. O
                // conteúdo se estende até todas as bordas sob as barras
                // ocultas, inclusive atrás do recorte da câmera: em
                // paisagem o furo fica numa lateral, e a margem de
                // segurança dele viraria uma faixa vazia de ponta a ponta.
                // Só o recorte inferior continua virando padding.
                left = 0;
                top = 0;
                right = 0;
                bottom = Math.max(cutout.bottom, ime.bottom);
                scrim.configure(backgroundColor, barColor,
                        0, 0, 0, cutout.bottom);
            } else {
                left = Math.max(systemBars.left, cutout.left);
                top = Math.max(systemBars.top, cutout.top);
                right = Math.max(systemBars.right, cutout.right);
                bottom = Math.max(Math.max(systemBars.bottom, cutout.bottom), ime.bottom);
                scrim.configure(backgroundColor, barColor,
                        Math.max(systemBars.left, cutout.left),
                        Math.max(systemBars.top, cutout.top),
                        Math.max(systemBars.right, cutout.right),
                        Math.max(systemBars.bottom, cutout.bottom));
            }
            view.setPadding(left, top, right, bottom);
            if (listener != null) {
                boolean open = insets.isVisible(WindowInsetsCompat.Type.ime())
                        || ime.bottom > 0;
                // O listener é recriado a cada onResume/configuração. Não
                // guarde o último estado aqui: um cache local com false
                // suprimia o aviso de fechamento e deixava o KeyboardWatcher
                // com o estado antigo. Quem deduplica é o próprio watcher.
                listener.onKeyboardChanged(open);
            }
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

    public static void hideSystemBars(Activity activity) {
        Window window = activity.getWindow();
        WindowCompat.getInsetsController(window, window.getDecorView())
                .hide(WindowInsetsCompat.Type.systemBars());
    }

    @SuppressWarnings("deprecation")
    private static void applyLegacyTransparentBars(Window window) {
        window.setStatusBarColor(Color.TRANSPARENT);
        window.setNavigationBarColor(Color.TRANSPARENT);
    }
}
