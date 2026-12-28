package net.dumbcode.projectnublar.machine.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.block.AdvancedGeneratorParts;
import net.dumbcode.projectnublar.block.entity.EggPrinterMachine;
import net.dumbcode.projectnublar.block.entity.IncubatorMachine;
import net.dumbcode.projectnublar.block.entity.ProcessorMachine;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.machine.MachineDefinition;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The order in which a player places the parts of a machine. */
class MachineAssemblyTest {
    private static final int BASE_ONLY = 0b0001;
    private static final int NEEDS_BASE = 0b0001;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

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
    void theArmOnABaseNamesTheNest() {
        int[] needs = IncubatorMachine.DEFINITION.requiresMasks();
        assertEquals(
                IncubatorMachine.NEST,
                MachineAssembly.nextToward(BASE_ONLY, IncubatorMachine.ARM, needs));
    }

    /** The Door could go on first too, but it does not help the Monitor. */
    @Test
    void theMonitorOnABaseNamesTheComputer() {
        int[] needs = SequencerMachine.DEFINITION.requiresMasks();
        assertEquals(
                SequencerMachine.COMPUTER,
                MachineAssembly.nextToward(BASE_ONLY, SequencerMachine.MONITOR, needs));
        assertEquals(
                SequencerMachine.COMPUTER,
                MachineAssembly.nextToward(
                        BASE_ONLY | 1 << SequencerMachine.DOOR, SequencerMachine.MONITOR, needs));
    }

    @Test
    void afterTheHousingThreePartsFit() {
        int placed = 1 << AdvancedGeneratorParts.CHASSIS | 1 << AdvancedGeneratorParts.HOUSING;
        assertEquals(
                AdvancedGeneratorParts.FULL_MASK & ~placed,
                MachineAssembly.placeableMask(placed, AdvancedGeneratorParts.requiresMasks()));
    }

    @Test
    void aPlacedPartHasNoNextPart() {
        int[] needs = IncubatorMachine.DEFINITION.requiresMasks();
        assertEquals(MachineAssembly.NO_PART, MachineAssembly.nextToward(BASE_ONLY, 0, needs));
        assertThrows(
                IndexOutOfBoundsException.class,
                () -> MachineAssembly.nextToward(BASE_ONLY, needs.length, needs));
    }

    /** From each set of parts that a player can build, toward each part that is not on yet. */
    @Test
    void theNextPartAlwaysFitsAndLeadsToTheHeldPart() {
        for (Map.Entry<String, int[]> build : builds().entrySet()) {
            int[] needs = build.getValue();
            for (int placed : reachable(needs)) {
                for (int held = 0; held < needs.length; held++) {
                    if ((placed & (1 << held)) == 0) {
                        assertLeadsTo(build.getKey(), placed, held, needs);
                    }
                }
            }
        }
    }

    private static void assertLeadsTo(String build, int placed, int held, int[] needs) {
        String from = build + ", part " + held + " on mask " + Integer.toBinaryString(placed);
        int mask = placed;
        int next;
        do {
            next = MachineAssembly.nextToward(mask, held, needs);
            assertTrue(
                    (MachineAssembly.placeableMask(mask, needs) & (1 << next)) != 0,
                    from + ": part " + next + " does not fit");
            mask |= 1 << next;
        } while (next != held);
    }

    /** The hint has words for one, two and three parts. */
    @Test
    void atMostThreePartsFitAtOnce() {
        for (Map.Entry<String, int[]> build : builds().entrySet()) {
            for (int placed : reachable(build.getValue())) {
                int fit = Integer.bitCount(MachineAssembly.placeableMask(placed, build.getValue()));
                assertTrue(
                        fit <= 3,
                        build.getKey()
                                + ": "
                                + fit
                                + " parts fit on mask "
                                + Integer.toBinaryString(placed));
            }
        }
    }

    /** The needs of the parts of each build that a player puts together from parts. */
    private static Map<String, int[]> builds() {
        Map<String, int[]> builds = new HashMap<>();
        for (MachineDefinition machine :
                List.of(
                        ProcessorMachine.DEFINITION,
                        SequencerMachine.DEFINITION,
                        EggPrinterMachine.DEFINITION,
                        IncubatorMachine.DEFINITION)) {
            builds.put(machine.name(), machine.requiresMasks());
        }
        builds.put("advanced_generator", AdvancedGeneratorParts.requiresMasks());
        return builds;
    }

    /** Returns every set of parts that placing one part after the other can give, from none. */
    private static Set<Integer> reachable(int[] needs) {
        Set<Integer> reached = new HashSet<>(Set.of(0));
        // A placed part makes the mask larger, so one pass upward meets each set.
        for (int mask = 0; mask < 1 << needs.length; mask++) {
            if (reached.contains(mask)) {
                for (int part = 0; part < needs.length; part++) {
                    if (MachineAssembly.canPlace(mask, part, needs[part])) {
                        reached.add(mask | (1 << part));
                    }
                }
            }
        }
        return reached;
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
