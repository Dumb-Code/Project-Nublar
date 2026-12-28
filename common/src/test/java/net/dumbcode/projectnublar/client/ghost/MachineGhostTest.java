package net.dumbcode.projectnublar.client.ghost;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.fail;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.block.AdvancedGeneratorCells;
import net.dumbcode.projectnublar.block.AdvancedGeneratorParts;
import net.dumbcode.projectnublar.block.entity.EggPrinterMachine;
import net.dumbcode.projectnublar.block.entity.IncubatorMachine;
import net.dumbcode.projectnublar.block.entity.ProcessorMachine;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.client.ghost.MachineGhost.Shown;
import net.dumbcode.projectnublar.machine.MachineDefinition;
import net.dumbcode.projectnublar.machine.rule.MachineAssembly;
import net.dumbcode.projectnublar.machine.rule.PlacementCells;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Which part of a machine or generator a player sees see-through, and when it is red. */
class MachineGhostTest {
    private static final BlockPos MASTER = new BlockPos(4, 64, -7);
    private static final Direction FACING = Direction.EAST;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    /** From each set of parts that a player can build, with each part in the hand. */
    @Test
    void theGhostIsThePartThatTheClickWouldPlace() {
        for (Map.Entry<String, int[]> build : builds().entrySet()) {
            int[] needs = build.getValue();
            for (int placed : reachable(needs)) {
                for (int held = 1; held < needs.length; held++) {
                    // The rule of the click on a machine (MachinePartItem.addPart).
                    boolean goesOn = MachineAssembly.nextToward(placed, held, needs) == held;
                    assertEquals(
                            goesOn ? new Shown(MASTER, FACING, held, false) : null,
                            later(placed, held, needs, true),
                            build.getKey() + ", part " + held + " on " + placed);
                }
            }
        }
    }

    @Test
    void noGhostForAPartThatNeedsAnother() {
        int[] needs = IncubatorMachine.DEFINITION.requiresMasks();
        int base = 1 << IncubatorMachine.BASE;
        assertNull(
                MachineGhost.laterPart(
                        MASTER,
                        FACING,
                        base,
                        IncubatorMachine.LID,
                        needs[IncubatorMachine.LID],
                        () -> fail("asked for the room of a part that cannot go on")));
        assertNull(later(base | 1 << IncubatorMachine.NEST, IncubatorMachine.NEST, needs, true));
    }

    @Test
    void theOffHandCountsWhenTheMainHandHoldsNoPart() {
        assertEquals(
                InteractionHand.OFF_HAND, MachineGhost.handThatPlaces(MachineAssembly.NO_PART));
        assertEquals(InteractionHand.MAIN_HAND, MachineGhost.handThatPlaces(0));
        assertEquals(InteractionHand.MAIN_HAND, MachineGhost.handThatPlaces(IncubatorMachine.ARM));
    }

    @Test
    void theFirstPieceShowsOnAFreeTopFace() {
        for (int cells : footprints()) {
            assertEquals(
                    new Shown(MASTER, FACING, 0, false),
                    MachineGhost.firstPiece(Direction.UP, MASTER, FACING, fits(cells, -1)));
        }
        for (Direction side : Direction.values()) {
            if (side != Direction.UP) {
                assertNull(MachineGhost.firstPiece(side, MASTER, FACING, true), side.getName());
            }
        }
    }

    @Test
    void theFirstPieceIsBlockedWhereACellIsTaken() {
        for (int cells : footprints()) {
            for (int taken = 0; taken < cells; taken++) {
                assertEquals(
                        new Shown(MASTER, FACING, 0, true),
                        MachineGhost.firstPiece(Direction.UP, MASTER, FACING, fits(cells, taken)));
            }
        }
    }

    @Test
    void aLaterPartWithNoRoomIsBlocked() {
        int[] needs = AdvancedGeneratorParts.requiresMasks();
        int chassis = 1 << AdvancedGeneratorParts.CHASSIS;
        assertEquals(
                new Shown(MASTER, FACING, AdvancedGeneratorParts.HOUSING, true),
                later(chassis, AdvancedGeneratorParts.HOUSING, needs, false));
    }

    private static @Nullable Shown later(int placed, int part, int[] needs, boolean room) {
        return MachineGhost.laterPart(MASTER, FACING, placed, part, needs[part], () -> room);
    }

    /** Asks the click's own cell check with one cell taken, or with none for -1. */
    private static boolean fits(int cells, int taken) {
        return PlacementCells.canPlace(
                PlacementCells.check(cells, MASTER::above, (cell, _) -> cell != taken));
    }

    private static List<MachineDefinition> machines() {
        return List.of(
                ProcessorMachine.DEFINITION,
                SequencerMachine.DEFINITION,
                EggPrinterMachine.DEFINITION,
                IncubatorMachine.DEFINITION);
    }

    /** The needs of the parts of the five builds. */
    private static Map<String, int[]> builds() {
        Map<String, int[]> builds = new HashMap<>();
        for (MachineDefinition machine : machines()) {
            builds.put(machine.name(), machine.requiresMasks());
        }
        builds.put("advanced_generator", AdvancedGeneratorParts.requiresMasks());
        return builds;
    }

    private static List<Integer> footprints() {
        List<Integer> cells =
                new ArrayList<>(machines().stream().map(MachineDefinition::cellCount).toList());
        cells.add(AdvancedGeneratorCells.CELLS);
        return cells;
    }

    /** Returns every set of parts of a build that stands, from its first part on. */
    private static Set<Integer> reachable(int[] needs) {
        Set<Integer> reached = new HashSet<>(Set.of(1));
        // A placed part makes the mask larger, so one pass upward meets each set.
        for (int mask = 1; mask < 1 << needs.length; mask++) {
            if (reached.contains(mask)) {
                for (int part = 0; part < needs.length; part++) {
                    if (MachineAssembly.canPlace(mask, part, needs[part])) {
                        reached.add(mask | 1 << part);
                    }
                }
            }
        }
        return reached;
    }
}
