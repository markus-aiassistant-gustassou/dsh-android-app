package dev.markus.dsh.web;



/**
 * Decide se um movimento começado numa borda é um arrasto para abrir o painel
 * do DSH daquele lado. Classe pura para testar na JVM.
 */
public final class EdgeSwipeRules {

    public enum Side {
        LEFT,
        RIGHT
    }

    public enum CloseTarget {
        LEFT_PANEL,
        RIGHT_PANEL,
        PLUGIN_PAGE
    }

    private static final float HORIZONTAL_RATIO = 1.5f;

    private EdgeSwipeRules() {
    }

    static Side decide(float width, float edgeWidth, float distance,
                       float startX, float startY, float x, float y) {
        if (width <= 0f || edgeWidth <= 0f || distance <= 0f) {
            return null;
        }
        float dx = x - startX;
        float dy = y - startY;
        if (startX <= edgeWidth && isInward(Side.LEFT, dx, dy, distance)) {
            return Side.LEFT;
        }
        if (startX >= width - edgeWidth && isInward(Side.RIGHT, dx, dy, distance)) {
            return Side.RIGHT;
        }
        return null;
    }

    /**
     * Decide se o arrasto iniciado na borda esquerda abre o painel esquerdo
     * quando a página de plugin está fechável. Nesse modo o fechamento da
     * página só olha o movimento para a esquerda, então o movimento para a
     * direita precisa de uma regra própria para não ser engolido.
     */
    static Side pluginOpeningSide(boolean leftOpen, boolean rightOpen,
                                  boolean panelSwipeEnabled,
                                  float edgeWidth, float distance,
                                  float startX, float startY, float x, float y) {
        if (!panelSwipeEnabled || leftOpen || rightOpen) {
            return null;
        }
        if (edgeWidth <= 0f || distance <= 0f || startX > edgeWidth) {
            return null;
        }
        if (!isInward(Side.LEFT, x - startX, y - startY, distance)) {
            return null;
        }
        return Side.LEFT;
    }

    public static boolean isInward(Side side, float dx, float dy, float distance) {
        float inward = side == Side.LEFT ? dx : -dx;
        return inward >= distance
                && inward >= Math.abs(dy) * HORIZONTAL_RATIO;
    }

    static Side closingSide(boolean leftOpen, boolean rightOpen,
                            float dx, float dy, float distance) {
        return closingSide(leftOpen, rightOpen, false, dx, dy, distance);
    }

    static Side closingSide(boolean leftOpen, boolean rightOpen,
                            boolean handleDragBlocked,
                            float dx, float dy, float distance) {
        if (leftOpen && isOutward(Side.LEFT, dx, dy, distance)) {
            return Side.LEFT;
        }
        if (rightOpen && !handleDragBlocked && isOutward(Side.RIGHT, dx, dy, distance)) {
            return Side.RIGHT;
        }
        return null;
    }

    static CloseTarget closingTarget(boolean leftOpen, boolean rightOpen,
                                     boolean pluginDismissible,
                                     boolean handleDragBlocked,
                                     float dx, float dy, float distance) {
        return closingTarget(leftOpen, rightOpen, pluginDismissible,
                true, true, handleDragBlocked, dx, dy, distance);
    }

    static CloseTarget closingTarget(boolean leftOpen, boolean rightOpen,
                                     boolean pluginDismissible,
                                     boolean panelSwipeEnabled,
                                     boolean pluginSwipeEnabled,
                                     boolean handleDragBlocked,
                                     float dx, float dy, float distance) {
        return closingTarget(leftOpen, rightOpen, pluginDismissible,
                panelSwipeEnabled, pluginSwipeEnabled, handleDragBlocked,
                dx, dy, distance, distance);
    }

    static CloseTarget closingTarget(boolean leftOpen, boolean rightOpen,
                                     boolean pluginDismissible,
                                     boolean panelSwipeEnabled,
                                     boolean pluginSwipeEnabled,
                                     boolean handleDragBlocked,
                                     float dx, float dy,
                                     float panelDistance, float pluginDistance) {
        if (panelSwipeEnabled && leftOpen
                && isOutward(Side.LEFT, dx, dy, panelDistance)) {
            return CloseTarget.LEFT_PANEL;
        }
        if (panelSwipeEnabled && rightOpen && !handleDragBlocked
                && isOutward(Side.RIGHT, dx, dy, panelDistance)) {
            return CloseTarget.RIGHT_PANEL;
        }
        if (pluginSwipeEnabled && !leftOpen && !rightOpen
                && pluginDismissible
                && isOutward(Side.LEFT, dx, dy, pluginDistance)) {
            return CloseTarget.PLUGIN_PAGE;
        }
        return null;
    }

    private static boolean isOutward(Side side, float dx, float dy, float distance) {
        float outward = side == Side.LEFT ? -dx : dx;
        return outward >= distance
                && outward >= Math.abs(dy) * HORIZONTAL_RATIO;
    }
}
