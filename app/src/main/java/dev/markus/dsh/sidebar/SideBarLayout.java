package dev.markus.dsh.sidebar;

import java.util.List;

/**
 * Geometria pura da barra lateral: altura, altura de slot, centro de cada slot
 * e slot mais próximo de uma posição vertical. Não toca em views.
 */
final class SideBarLayout {

    static final int BAR_WIDTH_DP = 56;
    static final int DROP_LINE_DP = 44;
    private static final int BUTTON_DP = 56;
    private static final int ARROW_HEIGHT_DP = 48;
    private static final int PADDING_DP = 16;
    private static final int ARROW_HALF_DP = 24;
    private static final int SLOT_MIN_DP = 32;
    private static final int SLOT_MAX_DP = 56;

    private SideBarLayout() {
    }

    static int dp(float density, int value) {
        return Math.round(value * density);
    }

    static int barHeightPx(int slots, int availableHeight, float density) {
        int height = dp(density, slots * BUTTON_DP + ARROW_HEIGHT_DP + PADDING_DP);
        return availableHeight > 0 ? Math.min(height, availableHeight) : height;
    }

    /**
     * A barra fixa vai para a borda superior na paisagem quando a opção
     * está ligada; no modo flutuante a bolinha continua solta na borda.
     */
    static boolean topLandscape(boolean optionEnabled, boolean floatingEnabled,
                                boolean landscape) {
        return optionEnabled && !floatingEnabled && landscape;
    }

    static int barLengthPx(int slots, int availableWidth, float density) {
        return barHeightPx(slots, availableWidth, density);
    }

    static int slotHeight(int barHeight, int slots, float density) {
        int available = barHeight - dp(density, ARROW_HEIGHT_DP) - dp(density, PADDING_DP);
        int height = available / Math.max(slots, 1);
        return Math.max(dp(density, SLOT_MIN_DP), Math.min(dp(density, SLOT_MAX_DP), height));
    }

    static int slotCenter(int index, int barHeight, List<String> slots, int aboveCount,
                          float density) {
        int arrowHalf = dp(density, ARROW_HALF_DP);
        int slot = slotHeight(barHeight, slots.size(), density);
        int center = barHeight / 2;
        if (index < aboveCount) {
            int slotIndex = aboveCount - 1 - index;
            return center - arrowHalf - slot / 2 - slotIndex * slot;
        }
        int slotIndex = index - aboveCount;
        return center + arrowHalf + slot / 2 + slotIndex * slot;
    }

    static int slotCenterX(int index, int barLength, List<String> slots, int aboveCount,
                           float density) {
        return slotCenter(index, barLength, slots, aboveCount, density);
    }

    static int targetIndex(float y, int barHeight, List<String> slots, int aboveCount,
                           float density) {
        if (slots.isEmpty()) {
            return 0;
        }
        int best = 0;
        int bestDistance = Integer.MAX_VALUE;
        for (int i = 0; i < slots.size(); i++) {
            int distance = Math.abs(slotCenter(i, barHeight, slots, aboveCount, density)
                    - Math.round(y));
            if (distance < bestDistance) {
                bestDistance = distance;
                best = i;
            }
        }
        return best;
    }
}
