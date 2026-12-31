package dev.markus.dsh.sidebar;

import org.junit.Test;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Regra pura do toque duplo: cada botão da barra lateral aceita um toque por
 * janela e ignora repetições dentro dela.
 */
public class SideBarTapGateTest {

    @Test
    public void firstTapIsAllowed() {
        SideBarTapGate gate = new SideBarTapGate();
        assertTrue(gate.allow(1000L));
    }

    @Test
    public void repeatBeforeWindowIsBlocked() {
        SideBarTapGate gate = new SideBarTapGate();
        assertTrue(gate.allow(1000L));
        assertFalse(gate.allow(1499L));
    }

    @Test
    public void tapAtWindowBoundaryIsAllowed() {
        SideBarTapGate gate = new SideBarTapGate();
        assertTrue(gate.allow(1000L));
        assertTrue(gate.allow(1000L + SideBarTapGate.REPEAT_WINDOW_MS));
    }

    @Test
    public void blockedTapDoesNotExtendWindow() {
        SideBarTapGate gate = new SideBarTapGate();
        assertTrue(gate.allow(1000L));
        assertFalse(gate.allow(1400L));
        assertTrue(gate.allow(1500L));
    }

    @Test
    public void gatesAreIndependentPerButton() {
        SideBarTapGate first = new SideBarTapGate();
        SideBarTapGate second = new SideBarTapGate();
        assertTrue(first.allow(1000L));
        assertTrue(second.allow(1050L));
        assertFalse(first.allow(1100L));
        assertFalse(second.allow(1150L));
    }
}
