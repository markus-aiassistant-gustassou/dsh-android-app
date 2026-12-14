package dev.markus.dsh;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Ordem dos atalhos da barra lateral. Classe pura, sem Android, para poder
 * ser testada na JVM e usada pela tela principal.
 */
final class SideBarOrder {

    static final String RELOAD = "reload";
    static final String MUTE = "mute";
    static final String GEAR = "gear";
    static final String DEFAULT_ORDER = RELOAD + "," + MUTE + "," + GEAR;

    private static final List<String> KEYS = Arrays.asList(RELOAD, MUTE, GEAR);

    private SideBarOrder() {
    }

    static List<String> parse(String raw) {
        List<String> order = new ArrayList<>();
        if (raw != null) {
            for (String part : raw.split(",")) {
                String key = part.trim();
                if (KEYS.contains(key) && !order.contains(key)) {
                    order.add(key);
                }
            }
        }
        for (String key : KEYS) {
            if (!order.contains(key)) {
                order.add(key);
            }
        }
        return order;
    }

    static String join(List<String> order) {
        return String.join(",", order);
    }

    static boolean isVisible(String key, boolean showMute, boolean showReload) {
        if (MUTE.equals(key)) {
            return showMute;
        }
        if (RELOAD.equals(key)) {
            return showReload;
        }
        return GEAR.equals(key);
    }

    static List<String> visible(List<String> order, boolean showMute, boolean showReload) {
        List<String> result = new ArrayList<>();
        for (String key : order) {
            if (isVisible(key, showMute, showReload)) {
                result.add(key);
            }
        }
        return result;
    }

    static int aboveCount(int visibleCount) {
        return (visibleCount + 1) / 2;
    }

    static List<String> above(List<String> visible) {
        int count = aboveCount(visible.size());
        return new ArrayList<>(visible.subList(0, count));
    }

    static List<String> below(List<String> visible) {
        int count = aboveCount(visible.size());
        return new ArrayList<>(visible.subList(count, visible.size()));
    }

    /**
     * Move uma chave para a posição de destino na lista visível. A posição de
     * destino é a contagem de botões visíveis acima do ponto de soltura, na
     * lista atual (antes de remover a chave).
     */
    static String move(String order, String key, int targetVisibleIndex,
                       boolean showMute, boolean showReload) {
        List<String> full = parse(order);
        List<String> visible = visible(full, showMute, showReload);
        int from = visible.indexOf(key);
        if (from < 0) {
            return join(full);
        }
        visible.remove(from);
        int target = targetVisibleIndex;
        if (from < target) {
            target--;
        }
        target = Math.max(0, Math.min(target, visible.size()));
        visible.add(target, key);

        List<String> result = new ArrayList<>(full);
        int visibleIndex = 0;
        for (int i = 0; i < result.size(); i++) {
            String current = result.get(i);
            if (isVisible(current, showMute, showReload)) {
                result.set(i, visible.get(visibleIndex));
                visibleIndex++;
            }
        }
        return join(result);
    }
}
