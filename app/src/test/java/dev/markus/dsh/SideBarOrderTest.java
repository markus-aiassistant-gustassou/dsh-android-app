package dev.markus.dsh;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;

public class SideBarOrderTest {

    @Test
    public void usaPadraoQuandoVazio() {
        assertEquals("reload,mute,gear", SideBarOrder.join(SideBarOrder.parse("")));
    }

    @Test
    public void ignoraChavesInvalidasERepetidas() {
        assertEquals("gear,reload,mute",
                SideBarOrder.join(SideBarOrder.parse("gear,foo,gear,reload")));
    }

    @Test
    public void completaChavesFaltantes() {
        assertEquals("mute,reload,gear", SideBarOrder.join(SideBarOrder.parse("mute")));
    }

    @Test
    public void filtraBotoesEscondidos() {
        List<String> order = SideBarOrder.parse("reload,mute,gear");
        assertEquals(Arrays.asList("reload", "gear"),
                SideBarOrder.visible(order, false, true));
    }

    @Test
    public void divideMetades() {
        List<String> visible = SideBarOrder.parse("reload,mute,gear");
        assertEquals(2, SideBarOrder.aboveCount(visible.size()));
        assertEquals(Arrays.asList("reload", "mute"), SideBarOrder.above(visible));
        assertEquals(Arrays.asList("gear"), SideBarOrder.below(visible));
    }

    @Test
    public void moveParaCima() {
        assertEquals("gear,reload,mute",
                SideBarOrder.move("reload,mute,gear", "gear", 0, true, true));
    }

    @Test
    public void moveParaBaixo() {
        assertEquals("mute,gear,reload",
                SideBarOrder.move("reload,mute,gear", "reload", 3, true, true));
    }

    @Test
    public void moveComBotaoEscondido() {
        assertEquals("gear,mute,reload",
                SideBarOrder.move("reload,mute,gear", "gear", 0, false, true));
    }
}
