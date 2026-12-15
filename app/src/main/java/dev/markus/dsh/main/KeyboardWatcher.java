package dev.markus.dsh.main;

import android.view.View;
import android.view.ViewTreeObserver;

/**
 * Observa a altura da área de conteúdo para saber quando o teclado está aberto.
 * O Android não avisa de forma confiável pelos insets neste WebView, então a
 * diferença entre a maior altura já vista e a altura atual é o sinal usado.
 */
final class KeyboardWatcher {

    interface Listener {
        void onKeyboardChanged(boolean open);

        void onContentHeightChanged();
    }

    private static final int KEYBOARD_GAP_DP = 150;

    private final View content;
    private final int keyboardGapPx;
    private final Listener listener;
    private ViewTreeObserver.OnGlobalLayoutListener layoutListener;
    private int lastContentHeight;
    private int maxContentHeight;
    private boolean keyboardOpen;

    KeyboardWatcher(View content, float density, Listener listener) {
        this.content = content;
        this.keyboardGapPx = Math.round(KEYBOARD_GAP_DP * density);
        this.listener = listener;
    }

    void install() {
        layoutListener = new ViewTreeObserver.OnGlobalLayoutListener() {
            @Override
            public void onGlobalLayout() {
                int height = content.getHeight();
                if (height <= 0) {
                    return;
                }
                if (height > maxContentHeight) {
                    maxContentHeight = height;
                }
                boolean newKeyboardOpen = maxContentHeight - height > keyboardGapPx;
                if (newKeyboardOpen != keyboardOpen) {
                    keyboardOpen = newKeyboardOpen;
                    listener.onKeyboardChanged(keyboardOpen);
                }
                if (height == lastContentHeight) {
                    return;
                }
                lastContentHeight = height;
                listener.onContentHeightChanged();
            }
        };
        content.getViewTreeObserver().addOnGlobalLayoutListener(layoutListener);
    }

    void reset() {
        maxContentHeight = 0;
        lastContentHeight = 0;
    }

    boolean isOpen() {
        return keyboardOpen;
    }

    void destroy() {
        if (layoutListener == null) {
            return;
        }
        ViewTreeObserver observer = content.getViewTreeObserver();
        if (observer.isAlive()) {
            observer.removeOnGlobalLayoutListener(layoutListener);
        }
        layoutListener = null;
    }
}
