package net.dumbcode.projectnublar.menutypes;

import static net.dumbcode.projectnublar.menutypes.AdvancedGeneratorMenu.boltLook;
import static org.junit.jupiter.api.Assertions.assertEquals;

import net.dumbcode.projectnublar.menutypes.GeneratorMenu.BoltLook;
import net.dumbcode.projectnublar.power.rule.BreakerRule.State;
import org.junit.jupiter.api.Test;

/** The breaker and local fire decide whether a network overload colours this bolt. */
class AdvancedGeneratorMenuTest {
    @Test
    void theBoltIsGreyRedOrGreenByTheStateTable() {
        assertEquals(BoltLook.OFF, boltLook(State.OFF, false, false));
        assertEquals(BoltLook.OFF, boltLook(State.STARTING, false, false));
        assertEquals(BoltLook.OFF, boltLook(State.ON, false, false));
        assertEquals(BoltLook.OFF, boltLook(State.ON, false, true));
        assertEquals(BoltLook.LIT, boltLook(State.ON, true, false));
        assertEquals(BoltLook.OVERLOAD, boltLook(State.ON, true, true));
        assertEquals(BoltLook.OVERLOAD, boltLook(State.TRIPPED, false, false));

        // The old burn flag can survive until the next tick after a click or trip.
        assertEquals(BoltLook.OFF, boltLook(State.OFF, true, true));
        assertEquals(BoltLook.OFF, boltLook(State.STARTING, true, false));
        assertEquals(BoltLook.OVERLOAD, boltLook(State.TRIPPED, true, false));
    }
}
