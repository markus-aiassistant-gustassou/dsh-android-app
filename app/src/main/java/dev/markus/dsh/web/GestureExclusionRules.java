package dev.markus.dsh.web;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Calcula as faixas de exclusão de gesto do sistema junto às bordas laterais.
 * O Android aceita no máximo 200 dp de exclusão por borda vertical; cada faixa
 * fica centralizada na altura disponível.
 */
public final class GestureExclusionRules {

    static final int MAX_HEIGHT_DP = 200;
    static final int EDGE_WIDTH_DP = 48;

    public static final class ExclusionRect {
        public final int left;
        public final int top;
        public final int right;
        public final int bottom;

        ExclusionRect(int left, int top, int right, int bottom) {
            this.left = left;
            this.top = top;
            this.right = right;
            this.bottom = bottom;
        }
    }

    private GestureExclusionRules() {
    }

    public static List<ExclusionRect> compute(int widthPx, int heightPx, float density,
                                              boolean leftEnabled, boolean rightEnabled) {
        if (widthPx <= 0 || heightPx <= 0 || density <= 0f
                || (!leftEnabled && !rightEnabled)) {
            return Collections.emptyList();
        }
        int bandWidth = Math.min(widthPx, Math.max(1, Math.round(EDGE_WIDTH_DP * density)));
        int bandHeight = Math.min(heightPx, Math.max(1, Math.round(MAX_HEIGHT_DP * density)));
        int top = Math.max(0, (heightPx - bandHeight) / 2);
        int bottom = Math.min(heightPx, top + bandHeight);
        List<ExclusionRect> rects = new ArrayList<>();
        if (leftEnabled) {
            rects.add(new ExclusionRect(0, top, bandWidth, bottom));
        }
        if (rightEnabled) {
            rects.add(new ExclusionRect(widthPx - bandWidth, top, widthPx, bottom));
        }
        return rects;
    }
}
