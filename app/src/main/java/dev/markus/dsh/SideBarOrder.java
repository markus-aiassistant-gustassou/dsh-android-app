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
    static final String EMPTY = "empty";
    static final int MAX_SLOTS = 8;
    static final String DEFAULT_ORDER = RELOAD + "," + MUTE + "," + GEAR
            + "," + EMPTY + "," + EMPTY + "," + EMPTY + "," + EMPTY + "," + EMPTY;

    private static final List<String> KEYS = Arrays.asList(RELOAD, MUTE, GEAR);

    private SideBarOrder() {
    }

    static List<String> parse(String raw) {
        List<String> order = new ArrayList<>();
        if (raw != null) {
            for (String part : raw.split(",", -1)) {
                String key = part.trim();
                if (EMPTY.equals(key)) {
                    order.add(EMPTY);
                } else if (KEYS.contains(key) && !order.contains(key)) {
                    order.add(key);
                }
            }
        }
        for (String key : KEYS) {
            if (!order.contains(key)) {
                int empty = order.indexOf(EMPTY);
                if (empty >= 0) {
                    order.set(empty, key);
                } else {
                    order.add(key);
                }
            }
        }
        while (order.size() < MAX_SLOTS) {
            order.add(EMPTY);
        }
        if (order.size() > MAX_SLOTS) {
            order.subList(MAX_SLOTS, order.size()).clear();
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

    static List<String> visibleSlots(List<String> order, int slots) {
        List<String> result = new ArrayList<>();
        int count = Math.max(0, Math.min(slots, order.size()));
        for (int index = 0; index < count; index++) {
            result.add(order.get(index));
        }
        return result;
    }

    static int visibleButtonCount(List<String> slots, boolean showMute, boolean showReload) {
        int count = 0;
        for (String key : slots) {
            if (isVisible(key, showMute, showReload)) {
                count++;
            }
        }
        return count;
    }

    static int aboveCount(int visibleButtons) {
        return (visibleButtons + 1) / 2;
    }

    /**
     * Troca o conteúdo de dois slots. O slot vazio também participa, então
     * arrastar um botão para um espaço livre deixa o espaço na posição antiga.
     */
    static String swap(String order, int fromSlot, int toSlot) {
        List<String> slots = parse(order);
        int from = Math.max(0, Math.min(fromSlot, MAX_SLOTS - 1));
        int to = Math.max(0, Math.min(toSlot, MAX_SLOTS - 1));
        if (from == to) {
            return join(slots);
        }
        String moved = slots.get(from);
        slots.set(from, slots.get(to));
        slots.set(to, moved);
        return join(slots);
    }
}
