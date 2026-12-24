package net.dumbcode.projectnublar.block.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.blay09.mods.balm.platform.energy.DefaultEnergyStorage;
import net.blay09.mods.balm.platform.energy.EnergyStorage;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.Test;

final class SocketEnergyTest {
    private final EnergyStorage original = chargedBuffer();
    private @Nullable EnergyStorage connected = original;
    private final SocketEnergy view = new SocketEnergy(() -> connected);

    private static EnergyStorage chargedBuffer() {
        // This buffer accepts input so the test can detect a view that passes it through.
        var buffer = new DefaultEnergyStorage(1000, 500, 100);
        buffer.setEnergy(400);
        return buffer;
    }

    @Test
    void aViewOfAnUnfinishedGeneratorHoldsNothing() {
        assertEquals(400, view.getEnergy());
        connected = null;
        assertEmpty();
        assertEquals(400, original.getEnergy());
        connected = original;
        assertEquals(100, view.drain(100, false));
        assertEquals(300, original.getEnergy());
    }

    private void assertEmpty() {
        assertEquals(0, view.getEnergy());
        assertEquals(0, view.getCapacity());
        assertFalse(view.canDrain());
        assertEquals(0, view.drain(100, false));
        assertFalse(view.canFill());
        assertEquals(0, view.fill(100, false));
    }

    @Test
    void aViewGivesWhatTheBufferGives() {
        assertTrue(view.canDrain());
        assertEquals(1000, view.getCapacity());
        assertEquals(100, view.drain(200, true));
        assertEquals(400, original.getEnergy());
        assertEquals(100, view.drain(200, false));
        assertEquals(300, original.getEnergy());
        original.setEnergy(17);
        assertEquals(17, view.drain(100, false));
        assertEquals(0, original.getEnergy());
    }

    @Test
    void aViewRefusesAnInsertion() {
        assertEquals(50, original.fill(50, true));
        assertFalse(view.canFill());
        assertEquals(0, view.fill(50, true));
        assertEquals(0, view.fill(50, false));
        view.setEnergy(450);
        assertEquals(400, original.getEnergy());
    }

    @Test
    void aTransferThatIsTakenBackGoesToTheBufferThatGaveIt() {
        int snapshot = view.getEnergy();
        assertEquals(100, view.drain(100, false));
        assertEquals(300, original.getEnergy());
        connected = null;
        view.setEnergy(snapshot);
        assertEquals(400, original.getEnergy());
        assertEmpty();
    }

    @Test
    void aRollbackAfterANewCoreNeverFillsTheNewBuffer() {
        int snapshot = view.getEnergy();
        assertEquals(100, view.drain(100, false));
        var replacement = chargedBuffer();
        replacement.setEnergy(27);
        connected = replacement;
        assertEquals(27, view.getEnergy());
        assertEquals(27, view.drain(100, true));
        view.setEnergy(snapshot);
        assertEquals(400, original.getEnergy());
        assertEquals(27, replacement.getEnergy());
    }

    @Test
    void aViewFollowsARemovedAndAReplacedCore() {
        assertEquals(100, view.drain(100, false));
        connected = null;
        assertEmpty();
        var replacement = chargedBuffer();
        connected = replacement;
        assertEquals(400, view.getEnergy());
        // Balm restores the new snapshot even when a refused insertion changes nothing.
        assertEquals(0, view.fill(50, false));
        view.setEnergy(400);
        assertEquals(300, original.getEnergy());
        assertEquals(400, replacement.getEnergy());
        assertEquals(50, view.drain(50, false));
        assertEquals(350, replacement.getEnergy());
        assertEquals(300, original.getEnergy());
    }
}
