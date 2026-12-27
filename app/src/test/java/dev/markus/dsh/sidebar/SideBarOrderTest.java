package dev.markus.dsh.sidebar;

import java.util.Arrays;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;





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
        assertEquals(2, SideBarOrder.visibleButtonCount(slots, false, true, false));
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
        String fitted = SideBarOrder.fitOrder("reload,mute,empty,gear", 2, true, true, false);
        assertEquals(Arrays.asList("reload", "gear"),
                SideBarOrder.visibleSlots(SideBarOrder.split(fitted), 2));
    }

    @Test
    public void preservaVazioQuandoTodosCabem() {
        String fitted = SideBarOrder.fitOrder("reload,mute,empty,gear", 4, true, true, false);
        assertEquals(Arrays.asList("reload", "mute", "empty", "gear"),
                SideBarOrder.visibleSlots(SideBarOrder.split(fitted), 4));
    }

    @Test
    public void encaixaDoisSlotsComBotaoEscondido() {
        String fitted = SideBarOrder.fitOrder("reload,gear,mute,empty", 2, true, false, false);
        assertEquals(Arrays.asList("gear", "mute"),
                SideBarOrder.visibleSlots(SideBarOrder.split(fitted), 2));
    }

    @Test
    public void botaoDeTelaCheiaSoApareceQuandoLigado() {
        String raw = "reload,mute,gear,empty,empty,empty,empty,empty";
        String hidden = SideBarOrder.fitOrder(raw, 4, true, true, false);
        assertEquals(Arrays.asList("reload", "mute", "gear", "empty"),
                SideBarOrder.visibleSlots(SideBarOrder.split(hidden), 4));
        String shown = SideBarOrder.fitOrder(raw, 4, true, true, true);
        assertEquals(Arrays.asList("reload", "mute", "gear", "fullscreen"),
                SideBarOrder.visibleSlots(SideBarOrder.split(shown), 4));
        List<String> slots = SideBarOrder.visibleSlots(
                SideBarOrder.parse("reload,mute,gear,fullscreen"), 4);
        assertEquals(3, SideBarOrder.visibleButtonCount(slots, true, true, false));
        assertEquals(4, SideBarOrder.visibleButtonCount(slots, true, true, true));
    }

    @Test
    public void mantemEngrenagemComOsOutrosBotoesEscondidos() {
        String fitted = SideBarOrder.fitOrder("reload,mute,empty,gear", 2, false, false, false);
        List<String> slots = SideBarOrder.visibleSlots(SideBarOrder.split(fitted), 2);
        assertEquals(Arrays.asList("empty", "gear"), slots);
    }

    @Test
    public void ordemAntigaSemServidoresFicaIgualComModuloDesligado() {
        String raw = "reload,mute,gear,empty,empty,empty,empty,empty";
        assertEquals(raw, SideBarOrder.fitOrder(raw, 4, true, true, false, false));
    }

    @Test
    public void servidoresEntraEmEspacoVazioQuandoLigado() {
        String raw = "reload,mute,gear,empty,empty,empty,empty,empty";
        String fitted = SideBarOrder.fitOrder(raw, 4, true, true, false, true);
        assertEquals(Arrays.asList("reload", "mute", "gear", "servers"),
                SideBarOrder.visibleSlots(SideBarOrder.split(fitted), 4));
    }

    @Test
    public void servidoresSomemQuandoModuloDesligadoSemAlterarOrdemSalva() {
        String raw = "reload,mute,servers,gear,empty,empty,empty,empty";
        String fitted = SideBarOrder.fitOrder(raw, 4, true, true, false, false);
        assertEquals(Arrays.asList("reload", "mute", "gear", "empty"),
                SideBarOrder.visibleSlots(SideBarOrder.split(fitted), 4));
        assertEquals(raw, SideBarOrder.fitOrder(raw, 4, true, true, false, true));
    }

    @Test
    public void paineisEntramEmEspacosVaziosQuandoLigados() {
        String raw = "reload,mute,gear,empty,empty,empty,empty,empty";
        String fitted = SideBarOrder.fitOrder(raw, 8, true, true, false, false, true);
        assertEquals(Arrays.asList("reload", "mute", "gear", "panelLeft",
                        "panelRight", "empty", "empty", "empty"),
                SideBarOrder.visibleSlots(SideBarOrder.split(fitted), 8));
        String fittedTwo = SideBarOrder.fitOrder(raw, 2, true, true, false, false, true);
        assertEquals(Arrays.asList("reload", "gear"),
                SideBarOrder.visibleSlots(SideBarOrder.split(fittedTwo), 2));
        assertEquals(raw, SideBarOrder.fitOrder(raw, 8, true, true, false, false, false));
    }

    @Test
    public void paineisSomemQuandoDesligadosSemAlterarOrdemSalva() {
        String raw = "reload,mute,panelLeft,panelRight,gear,empty,empty,empty";
        String fitted = SideBarOrder.fitOrder(raw, 8, true, true, false, false, false);
        assertEquals(Arrays.asList("reload", "mute", "gear", "empty", "empty",
                        "empty", "empty", "empty"),
                SideBarOrder.visibleSlots(SideBarOrder.split(fitted), 8));
        assertEquals(raw, SideBarOrder.fitOrder(raw, 8, true, true, false, false, true));
    }

    @Test
    public void arrastarVisivelPreservaPosicaoDoBotaoOculto() {
        String raw = "reload,mute,gear,empty,empty,empty,empty,empty";
        String result = SideBarOrder.swapVisible(
                raw, 4, 0, 2, false, true, false, false);
        assertEquals("mute", SideBarOrder.parse(result).get(1));
        assertEquals(Arrays.asList("empty", "gear", "reload", "empty"),
                SideBarOrder.visibleSlots(
                        SideBarOrder.split(SideBarOrder.fitOrder(
                                result, 4, false, true, false, false)), 4));
        assertEquals(Arrays.asList("empty", "mute", "gear", "reload"),
                SideBarOrder.visibleSlots(
                        SideBarOrder.split(SideBarOrder.fitOrder(
                                result, 4, true, true, false, false)), 4));
    }

    @Test
    public void arrastarParaUltimoSlotNaoPerdeBotaoComOutroOculto() {
        String raw = "reload,mute,gear,empty,empty,empty,empty,empty";
        String result = SideBarOrder.swapVisible(
                raw, 8, 1, 7, false, true, false, false);
        List<String> slots = SideBarOrder.parse(result);
        assertEquals("mute", slots.get(1));
        assertTrue(slots.contains("reload"));
        assertTrue(slots.contains("gear"));
    }

    @Test
    public void semBotoesOcultosSwapVisibleEquivaleAoSwap() {
        String raw = "reload,mute,gear,empty,empty,empty,empty,empty";
        assertEquals(SideBarOrder.swap(raw, 2, 3),
                SideBarOrder.swapVisible(raw, 4, 2, 3,
                        true, true, false, false));
    }

    @Test
    public void arrastarNoRamoCompactoPreservaPosicoesEVazios() {
        String raw = "reload,empty,mute,empty,gear,empty,empty,empty";
        String result = SideBarOrder.swapVisible(
                raw, 4, 2, 0, true, true, false, false, false);
        assertEquals("gear,empty,mute,empty,reload,empty,empty,empty", result);
    }

    @Test
    public void swapVisibleNaoDuplicaChaveOcultaReinseridaPorFitOrder() {
        String raw = "servers,panelLeft,panelRight,mute,reload,gear,fullscreen,empty";
        String result = SideBarOrder.swapVisible(
                raw, 4, 0, 0, true, false, false, true, true);
        List<String> slots = Arrays.asList(result.split(","));
        int reloadCount = 0;
        int gearCount = 0;
        for (String key : slots) {
            if ("reload".equals(key)) {
                reloadCount++;
            }
            if ("gear".equals(key)) {
                gearCount++;
            }
        }
        assertEquals("ordem persistida não pode repetir um botão", 1, reloadCount);
        assertEquals("a engrenagem não pode desaparecer da ordem", 1, gearCount);
    }
}
