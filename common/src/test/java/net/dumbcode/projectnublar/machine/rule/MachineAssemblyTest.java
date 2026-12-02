package net.dumbcode.projectnublar.machine.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The order in which a player places the parts of a machine. */
class MachineAssemblyTest {
    private static final int BASE_ONLY = 0b0001;
    private static final int NEEDS_BASE = 0b0001;

    @Test
    void thePartNeedsItsRequirement() {
        assertTrue(MachineAssembly.canPlace(0b01, 1, 0b01));
        assertFalse(MachineAssembly.canPlace(0b00, 1, 0b01));
    }

    @Test
    void aPlacedPartCannotGoAgain() {
        assertFalse(MachineAssembly.canPlace(0b11, 1, 0b01));
        assertFalse(MachineAssembly.canPlace(0b01, 0, 0));
    }

    /** Base 0; parts 1, 2 and 3 each need only the base, so all six orders work. */
    @Test
    void partsWithOneRequirementGoInAnyOrder() {
        int[][] orders = {{1, 2, 3}, {1, 3, 2}, {2, 1, 3}, {2, 3, 1}, {3, 1, 2}, {3, 2, 1}};
        for (int[] order : orders) {
            int placed = BASE_ONLY;
            for (int part : order) {
                int before = placed;
                assertTrue(MachineAssembly.canPlace(before, part, NEEDS_BASE),
                        () -> "part " + part + " on mask " + Integer.toBinaryString(before));
                placed |= 1 << part;
            }
            assertEquals(0b1111, placed);
            assertTrue(MachineAssembly.isComplete(placed, 4));
        }
    }

    @Test
    void firstMissingNamesTheLowestIndex() {
        assertEquals(1, MachineAssembly.firstMissing(0b0001, 0b0110));
        assertEquals(2, MachineAssembly.firstMissing(0b0011, 0b0110));
        assertEquals(0, MachineAssembly.firstMissing(0b0000, 0b1111));
        assertEquals(3, MachineAssembly.firstMissing(0b0111, 0b1111));
        assertEquals(-1, MachineAssembly.firstMissing(0b0111, 0b0110));
        assertEquals(-1, MachineAssembly.firstMissing(0b0000, 0));
    }

    @Test
    void completeNeedsEveryBit() {
        assertFalse(MachineAssembly.isComplete(0b0111, 4));
        assertFalse(MachineAssembly.isComplete(0b1011, 4));
        assertFalse(MachineAssembly.isComplete(0, 1));
        assertTrue(MachineAssembly.isComplete(0b1111, 4));
        assertTrue(MachineAssembly.isComplete(0b1, 1));
    }

    /** A command can set a parts value with bits for parts that the machine does not have. */
    @Test
    void bitsAboveThePartCountDoNotCount() {
        assertTrue(MachineAssembly.isComplete(0b11111, 2));
        assertFalse(MachineAssembly.isComplete(0b11101, 2));
    }

    @Test
    void aPartOutsideTheMaskIsRefused() {
        assertThrows(IndexOutOfBoundsException.class, () -> MachineAssembly.canPlace(0, -1, 0));
        assertThrows(IndexOutOfBoundsException.class, () -> MachineAssembly.canPlace(0, 31, 0));
        assertThrows(IllegalArgumentException.class, () -> MachineAssembly.isComplete(0, 0));
        assertThrows(IllegalArgumentException.class, () -> MachineAssembly.isComplete(0, 32));
    }
}
