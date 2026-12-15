package dev.markus.dsh.sidebar;

import java.util.Arrays;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.assertEquals;





public class SideBarOrderTest {

    @Test
    public void usaPadraoQuandoVazio() {
        List<String> order = SideBarOrder.parse("");
        assertEquals(Arrays.asList("reload", "mute", "gear", "empty"),
                SideBarOrder.visibleSlots(order, 4));
    }

    @Test
    public void preservaVazioNaOrdem() {
        List<String> order = SideBarOrder.parse("reload,mute,empty,gear");
        assertEquals(Arrays.asList("reload", "mute", "empty", "gear"),
                SideBarOrder.visibleSlots(order, 4));
    }

    @Test
    public void completaChavesFaltantes() {
        List<String> order = SideBarOrder.parse("mute");
        assertEquals(Arrays.asList("mute", "reload", "gear", "empty"),
                SideBarOrder.visibleSlots(order, 4));
    }

    @Test
    public void filtraBotoesEscondidos() {
        List<String> slots = SideBarOrder.visibleSlots(
                SideBarOrder.parse("reload,mute,empty,gear"), 4);
        assertEquals(2, SideBarOrder.visibleButtonCount(slots, false, true));
    }

    @Test
    public void divideMetadesPeloNumeroDeBotoes() {
        assertEquals(2, SideBarOrder.aboveCount(3));
        assertEquals(1, SideBarOrder.aboveCount(2));
        assertEquals(1, SideBarOrder.aboveCount(1));
    }

    @Test
    public void trocaBotaoComVazio() {
        String order = SideBarOrder.swap(
                "reload,mute,gear,empty,empty,empty,empty,empty", 2, 3);
        assertEquals(Arrays.asList("reload", "mute", "empty", "gear"),
                SideBarOrder.visibleSlots(SideBarOrder.parse(order), 4));
    }

    @Test
    public void trocaDoisBotoes() {
        String order = SideBarOrder.swap(
                "reload,mute,gear,empty,empty,empty,empty,empty", 0, 2);
        assertEquals(Arrays.asList("gear", "mute", "reload", "empty"),
                SideBarOrder.visibleSlots(SideBarOrder.parse(order), 4));
    }

    @Test
    public void mantemTamanhoMaximo() {
        assertEquals(SideBarOrder.MAX_SLOTS,
                SideBarOrder.parse("reload,mute,gear").size());
        assertEquals(SideBarOrder.MAX_SLOTS,
                SideBarOrder.parse("reload,mute,gear,empty,empty,empty,empty,empty,extra").size());
    }

    @Test
    public void encaixaDoisSlotsSemSumirComEngrenagem() {
        String fitted = SideBarOrder.fitOrder("reload,mute,empty,gear", 2, true, true);
        assertEquals(Arrays.asList("reload", "gear"),
                SideBarOrder.visibleSlots(SideBarOrder.split(fitted), 2));
    }

    @Test
    public void preservaVazioQuandoTodosCabem() {
        String fitted = SideBarOrder.fitOrder("reload,mute,empty,gear", 4, true, true);
        assertEquals(Arrays.asList("reload", "mute", "empty", "gear"),
                SideBarOrder.visibleSlots(SideBarOrder.split(fitted), 4));
    }

    @Test
    public void encaixaDoisSlotsComBotaoEscondido() {
        String fitted = SideBarOrder.fitOrder("reload,gear,mute,empty", 2, true, false);
        assertEquals(Arrays.asList("gear", "mute"),
                SideBarOrder.visibleSlots(SideBarOrder.split(fitted), 2));
    }

    @Test
    public void mantemEngrenagemComOsOutrosBotoesEscondidos() {
        String fitted = SideBarOrder.fitOrder("reload,mute,empty,gear", 2, false, false);
        List<String> slots = SideBarOrder.visibleSlots(SideBarOrder.split(fitted), 2);
        assertEquals(Arrays.asList("empty", "gear"), slots);
    }
}
