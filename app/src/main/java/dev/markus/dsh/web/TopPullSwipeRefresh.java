package dev.markus.dsh.web;

import android.content.Context;
import android.util.AttributeSet;
import android.view.MotionEvent;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;




/**
 * Puxar para atualizar só na faixa superior da tela. Fora dela, o gesto fica
 * com o WebView, para não impedir a rolagem do chat.
 */
public class TopPullSwipeRefresh extends SwipeRefreshLayout {

    private static final int TOP_LIMIT_DP = 82;
    private final int topLimitPx;
    private boolean allowGesture;

    public TopPullSwipeRefresh(Context context, AttributeSet attrs) {
        super(context, attrs);
        topLimitPx = Math.round(TOP_LIMIT_DP
                * context.getResources().getDisplayMetrics().density);
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent event) {
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
            allowGesture = event.getY() <= topLimitPx;
        }
        if (!allowGesture) {
            return false;
        }
        return super.onInterceptTouchEvent(event);
    }
}
