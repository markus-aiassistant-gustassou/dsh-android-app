package dev.markus.dsh.sidebar;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;



/**
 * Ordem dos atalhos da barra lateral. Classe pura, sem Android, para poder
 * ser testada na JVM e usada pela tela principal.
 */
public final class SideBarOrder {

    static final String RELOAD = "reload";
    static final String MUTE = "mute";
    static final String FULLSCREEN = "fullscreen";
    static final String SERVERS = "servers";
    static final String PANEL_LEFT = "panelLeft";
    static final String PANEL_RIGHT = "panelRight";
    static final String GEAR = "gear";
    static final String EMPTY = "empty";
    static final int MAX_SLOTS = 8;
    public static final String DEFAULT_ORDER = RELOAD + "," + MUTE + "," + GEAR
            + "," + EMPTY + "," + EMPTY + "," + EMPTY + "," + EMPTY + "," + EMPTY;

    private static final List<String> KEYS = Arrays.asList(
            RELOAD, MUTE, GEAR, FULLSCREEN, SERVERS, PANEL_LEFT, PANEL_RIGHT);
    private static final List<String> LEGACY_KEYS = Arrays.asList(RELOAD, MUTE, GEAR);

    private SideBarOrder() {
    }

    public static List<String> parse(String raw) {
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
        for (String key : LEGACY_KEYS) {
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

    public static String join(List<String> order) {
        return String.join(",", order);
    }

    static List<String> split(String raw) {
        List<String> slots = new ArrayList<>();
        if (raw != null) {
            for (String part : raw.split(",", -1)) {
                String key = part.trim();
                if (EMPTY.equals(key) || KEYS.contains(key)) {
                    slots.add(key);
                }
            }
        }
        return slots;
    }

    static boolean isVisible(String key, boolean showMute, boolean showReload,
                             boolean showFullscreen) {
        return isVisible(key, showMute, showReload, showFullscreen, false);
    }

    static boolean isVisible(String key, boolean showMute, boolean showReload,
                             boolean showFullscreen, boolean showServers) {
        return isVisible(key, showMute, showReload, showFullscreen, showServers, false);
    }

    static boolean isVisible(String key, boolean showMute, boolean showReload,
                             boolean showFullscreen, boolean showServers,
                             boolean showPanels) {
        if (MUTE.equals(key)) {
            return showMute;
        }
        if (RELOAD.equals(key)) {
            return showReload;
        }
        if (FULLSCREEN.equals(key)) {
            return showFullscreen;
        }
        if (SERVERS.equals(key)) {
            return showServers;
        }
        if (PANEL_LEFT.equals(key) || PANEL_RIGHT.equals(key)) {
            return showPanels;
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

    static int visibleButtonCount(List<String> slots, boolean showMute, boolean showReload,
                                  boolean showFullscreen) {
        return visibleButtonCount(slots, showMute, showReload, showFullscreen, false);
    }

    static int visibleButtonCount(List<String> slots, boolean showMute, boolean showReload,
                                  boolean showFullscreen, boolean showServers) {
        return visibleButtonCount(slots, showMute, showReload, showFullscreen,
                showServers, false);
    }

    static int visibleButtonCount(List<String> slots, boolean showMute, boolean showReload,
                                  boolean showFullscreen, boolean showServers,
                                  boolean showPanels) {
        int count = 0;
        for (String key : slots) {
            if (isVisible(key, showMute, showReload, showFullscreen, showServers,
                    showPanels)) {
                count++;
            }
        }
        return count;
    }

    static int aboveCount(int visibleButtons) {
        return (visibleButtons + 1) / 2;
    }

    /**
     * Remove os botões escondidos da ordem. O slot do botão escondido deixa
     * de existir, então os outros botões se aproximam, como no comportamento
     * antigo. Os espaços vazios escolhidos pelo usuário continuam na lista.
     */
    static List<String> filterHidden(List<String> order, boolean showMute,
                                     boolean showReload, boolean showFullscreen) {
        return filterHidden(order, showMute, showReload, showFullscreen, false);
    }

    static List<String> filterHidden(List<String> order, boolean showMute,
                                     boolean showReload, boolean showFullscreen,
                                     boolean showServers) {
        return filterHidden(order, showMute, showReload, showFullscreen, showServers,
                false);
    }

    static List<String> filterHidden(List<String> order, boolean showMute,
                                     boolean showReload, boolean showFullscreen,
                                     boolean showServers, boolean showPanels) {
        List<String> result = new ArrayList<>();
        for (String key : order) {
            if (EMPTY.equals(key)
                    || isVisible(key, showMute, showReload, showFullscreen, showServers,
                        showPanels)) {
                result.add(key);
            }
        }
        if (!result.contains(GEAR)) {
            int empty = result.indexOf(EMPTY);
            if (empty >= 0) {
                result.set(empty, GEAR);
            } else {
                result.add(0, GEAR);
            }
        }
        if (showFullscreen && !result.contains(FULLSCREEN)) {
            int empty = result.indexOf(EMPTY);
            if (empty >= 0) {
                result.set(empty, FULLSCREEN);
            }
        }
        if (showServers && !result.contains(SERVERS)) {
            int empty = result.indexOf(EMPTY);
            if (empty >= 0) {
                result.set(empty, SERVERS);
            }
        }
        if (showPanels && !result.contains(PANEL_LEFT)) {
            int empty = result.indexOf(EMPTY);
            if (empty >= 0) {
                result.set(empty, PANEL_LEFT);
            }
        }
        if (showPanels && !result.contains(PANEL_RIGHT)) {
            int empty = result.indexOf(EMPTY);
            if (empty >= 0) {
                result.set(empty, PANEL_RIGHT);
            }
        }
        while (result.size() < MAX_SLOTS) {
            result.add(EMPTY);
        }
        if (result.size() > MAX_SLOTS) {
            result.subList(MAX_SLOTS, result.size()).clear();
        }
        return result;
    }

    /**
     * Ajusta a ordem ao número de slots da barra. Quando todos os botões
     * cabem, os espaços vazios escolhidos pelo usuário são preservados. Quando
     * não cabem, os botões visíveis são compactados e a engrenagem é mantida
     * no último slot visível para não sumir da barra.
     */
    static String fitOrder(String raw, int slots, boolean showMute,
                           boolean showReload, boolean showFullscreen) {
        return fitOrder(raw, slots, showMute, showReload, showFullscreen, false);
    }

    static String fitOrder(String raw, int slots, boolean showMute,
                           boolean showReload, boolean showFullscreen,
                           boolean showServers) {
        return fitOrder(raw, slots, showMute, showReload, showFullscreen, showServers,
                false);
    }

    static String fitOrder(String raw, int slots, boolean showMute,
                           boolean showReload, boolean showFullscreen,
                           boolean showServers, boolean showPanels) {
        List<String> order = filterHidden(parse(raw), showMute, showReload,
                showFullscreen, showServers, showPanels);
        int safeSlots = Math.max(1, Math.min(slots, MAX_SLOTS));
        List<String> rawSlots = visibleSlots(order, safeSlots);
        if (rawSlots.contains(GEAR)) {
            return join(order);
        }

        List<String> visible = new ArrayList<>();
        for (String key : order) {
            if (isVisible(key, showMute, showReload, showFullscreen, showServers,
                    showPanels)) {
                visible.add(key);
            }
        }

        List<String> result = new ArrayList<>();
        for (String key : visible) {
            if (result.size() >= safeSlots) {
                break;
            }
            result.add(key);
        }
        if (!result.contains(GEAR)) {
            if (result.size() >= safeSlots) {
                result.set(safeSlots - 1, GEAR);
            } else {
                result.add(GEAR);
            }
        }
        for (String key : visible) {
            if (!result.contains(key)) {
                result.add(key);
            }
        }
        for (String key : LEGACY_KEYS) {
            if (!result.contains(key)) {
                result.add(key);
            }
        }
        if (showFullscreen && !result.contains(FULLSCREEN)) {
            result.add(FULLSCREEN);
        }
        if (showServers && !result.contains(SERVERS)) {
            result.add(SERVERS);
        }
        if (showPanels && !result.contains(PANEL_LEFT)) {
            result.add(PANEL_LEFT);
        }
        if (showPanels && !result.contains(PANEL_RIGHT)) {
            result.add(PANEL_RIGHT);
        }
        while (result.size() < MAX_SLOTS) {
            result.add(EMPTY);
        }
        if (result.size() > MAX_SLOTS) {
            result.subList(MAX_SLOTS, result.size()).clear();
        }
        return join(result);
    }

    /**
     * Troca o conteúdo de dois slots. O slot vazio também participa, então
     * arrastar um botão para um espaço livre deixa o espaço na posição antiga.
     */
    static String swap(String order, int fromSlot, int toSlot) {
        List<String> slots = split(order);
        while (slots.size() < MAX_SLOTS) {
            slots.add(EMPTY);
        }
        if (slots.size() > MAX_SLOTS) {
            slots.subList(MAX_SLOTS, slots.size()).clear();
        }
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

    /**
     * Troca duas posições da barra exibida sem descartar os botões
     * temporariamente ocultos. Eles continuam guardados nas posições
     * originais da ordem completa; só espaços vazios são reduzidos para
     * acomodar a troca.
     */
    static String swapVisible(String raw, int slots, int fromVisible, int toVisible,
                              boolean showMute, boolean showReload,
                              boolean showFullscreen, boolean showServers) {
        return swapVisible(raw, slots, fromVisible, toVisible, showMute, showReload,
                showFullscreen, showServers, false);
    }

    static String swapVisible(String raw, int slots, int fromVisible, int toVisible,
                              boolean showMute, boolean showReload,
                              boolean showFullscreen, boolean showServers,
                              boolean showPanels) {
        List<String> original = parse(raw);
        List<String> fitted = split(fitOrder(raw, slots, showMute, showReload,
                showFullscreen, showServers, showPanels));
        List<String> swapped = split(swap(join(fitted), fromVisible, toVisible));
        int visibleOriginalCount = 0;
        for (String key : original) {
            if (!isHidden(key, showMute, showReload, showFullscreen, showServers,
                    showPanels)) {
                visibleOriginalCount++;
            }
        }
        // fitOrder pode reinserir chaves legadas mesmo desligadas: elas não
        // podem ser gravadas nas posições visíveis nem duplicar a ordem salva.
        List<String> visible = new ArrayList<>();
        for (String key : swapped) {
            if (!isHidden(key, showMute, showReload, showFullscreen, showServers,
                    showPanels)) {
                visible.add(key);
            }
        }
        int toRemove = visible.size() - visibleOriginalCount;
        for (int index = visible.size() - 1; index >= 0 && toRemove > 0; index--) {
            if (EMPTY.equals(visible.get(index))) {
                visible.remove(index);
                toRemove--;
            }
        }
        List<String> result = new ArrayList<>(original);
        int cursor = 0;
        for (int index = 0; index < result.size(); index++) {
            if (isHidden(original.get(index), showMute, showReload,
                    showFullscreen, showServers, showPanels)) {
                continue;
            }
            if (cursor < visible.size()) {
                result.set(index, visible.get(cursor++));
            }
        }
        return join(result);
    }

    private static boolean isHidden(String key, boolean showMute, boolean showReload,
                                    boolean showFullscreen, boolean showServers) {
        return !EMPTY.equals(key)
                && !isVisible(key, showMute, showReload, showFullscreen, showServers);
    }

    private static boolean isHidden(String key, boolean showMute, boolean showReload,
                                    boolean showFullscreen, boolean showServers,
                                    boolean showPanels) {
        return !EMPTY.equals(key)
                && !isVisible(key, showMute, showReload, showFullscreen, showServers,
                    showPanels);
    }
}
