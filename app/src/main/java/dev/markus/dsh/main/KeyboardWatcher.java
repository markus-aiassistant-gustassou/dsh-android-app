package dev.markus.dsh.main;

import android.view.View;

/**
 * Observa a altura real da área de conteúdo para refazer o layout da barra
 * lateral quando o teclado ou a janela mudam o espaço disponível. O estado de
 * abertura do teclado vem dos insets de IME notificados pelo FullscreenController.
 */
final class KeyboardWatcher {

    interface Listener {
        void onContentHeightChanged();
    }

    private final View content;
    private final Listener listener;
    private View.OnLayoutChangeListener layoutListener;
    private boolean keyboardOpen;

    KeyboardWatcher(View content, Listener listener) {
        this.content = content;
        this.listener = listener;
    }

    void install() {
        layoutListener = new View.OnLayoutChangeListener() {
            @Override
            public void onLayoutChange(View view, int left, int top, int right, int bottom,
                                       int oldLeft, int oldTop, int oldRight, int oldBottom) {
                if ((bottom - top) != (oldBottom - oldTop)) {
                    listener.onContentHeightChanged();
                }
            }
        };
        content.addOnLayoutChangeListener(layoutListener);
    }

    boolean setKeyboardOpen(boolean open) {
        if (keyboardOpen == open) {
            return false;
        }
        keyboardOpen = open;
        return true;
    }

    boolean isOpen() {
        return keyboardOpen;
    }

    void destroy() {
        if (layoutListener == null) {
            return;
        }
        content.removeOnLayoutChangeListener(layoutListener);
        layoutListener = null;
    }
}
