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
     * temporariamente ocultos. Só as duas posições exibidas trocam na
     * ordem completa; todas as demais posições, inclusive espaços vazios
     * e botões ocultos, ficam onde estavam.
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
        if (fitted.isEmpty()) {
            return join(original);
        }
        int fromPos = Math.max(0, Math.min(fromVisible, fitted.size() - 1));
        int toPos = Math.max(0, Math.min(toVisible, fitted.size() - 1));
        if (fromPos == toPos) {
            return join(original);
        }
        String fromKey = fitted.get(fromPos);
        String toKey = fitted.get(toPos);
        // fitOrder pode reinserir chaves legadas mesmo desligadas: uma chave
        // oculta nunca é gravada numa posição visível nem duplicada.
        if (isHidden(fromKey, showMute, showReload, showFullscreen, showServers,
                showPanels)
                || isHidden(toKey, showMute, showReload, showFullscreen, showServers,
                        showPanels)) {
            return join(original);
        }
        int fromOrig = visiblePositionToOriginal(fitted, original, fromPos,
                showMute, showReload, showFullscreen, showServers, showPanels);
        int toOrig = visiblePositionToOriginal(fitted, original, toPos,
                showMute, showReload, showFullscreen, showServers, showPanels);
        if (fromOrig < 0) {
            fromOrig = fallbackOriginalPosition(original, toOrig, showMute, showReload,
                    showFullscreen, showServers, showPanels);
        }
        if (toOrig < 0) {
            toOrig = fallbackOriginalPosition(original, fromOrig, showMute, showReload,
                    showFullscreen, showServers, showPanels);
        }
        if (fromOrig < 0 || toOrig < 0 || fromOrig == toOrig) {
            return join(original);
        }
        List<String> result = new ArrayList<>(original);
        result.set(fromOrig, toKey);
        result.set(toOrig, fromKey);
        return join(result);
    }

    /**
     * Mapeia uma posição da lista exibida (já ajustada por fitOrder) para a
     * posição correspondente na ordem salva. Botões são únicos, então a
     * chave localiza a posição; espaços vazios e chaves visíveis inseridas
     * por fitOrder são casados na ordem em que aparecem. Espaço criado só
     * para completar a lista exibida não tem posição salva e devolve -1.
     */
    private static int visiblePositionToOriginal(List<String> fitted,
                                                 List<String> original, int pos,
                                                 boolean showMute, boolean showReload,
                                                 boolean showFullscreen,
                                                 boolean showServers,
                                                 boolean showPanels) {
        String key = fitted.get(pos);
        if (!EMPTY.equals(key)) {
            int index = original.indexOf(key);
            if (index >= 0) {
                return index;
            }
            int inserted = 0;
            for (int i = 0; i <= pos; i++) {
                String shown = fitted.get(i);
                if (!EMPTY.equals(shown) && !original.contains(shown)
                        && isVisible(shown, showMute, showReload, showFullscreen,
                                showServers, showPanels)) {
                    inserted++;
                }
            }
            return nthEmpty(original, inserted);
        }
        int empties = 0;
        int inserted = 0;
        for (int i = 0; i <= pos; i++) {
            String shown = fitted.get(i);
            if (EMPTY.equals(shown)) {
                empties++;
            } else if (!original.contains(shown)
                    && isVisible(shown, showMute, showReload, showFullscreen,
                            showServers, showPanels)) {
                inserted++;
            }
        }
        return nthEmpty(original, empties + inserted);
    }

    private static int nthEmpty(List<String> original, int nth) {
        int seen = 0;
        for (int index = 0; index < original.size(); index++) {
            if (EMPTY.equals(original.get(index))) {
                seen++;
                if (seen == nth) {
                    return index;
                }
            }
        }
        return -1;
    }

    private static int fallbackOriginalPosition(List<String> original, int exclude,
                                                boolean showMute, boolean showReload,
                                                boolean showFullscreen,
                                                boolean showServers,
                                                boolean showPanels) {
        for (int index = original.size() - 1; index >= 0; index--) {
            if (index != exclude && EMPTY.equals(original.get(index))) {
                return index;
            }
        }
        for (int index = original.size() - 1; index >= 0; index--) {
            if (index != exclude && !isHidden(original.get(index), showMute, showReload,
                    showFullscreen, showServers, showPanels)) {
                return index;
            }
        }
        return -1;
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
