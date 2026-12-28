package net.dumbcode.projectnublar.machine;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.machine.layout.MachineLayout;
import net.dumbcode.projectnublar.machine.layout.SlotEntry;
import net.dumbcode.projectnublar.machine.layout.SlotRole;
import net.minecraft.core.Vec3i;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.shapes.Shapes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

/**
 * The rules of a machine definition: parts, footprint, upgrade slots, cell offsets and the task
 * count.
 */
class MachineDefinitionTest {
    private static final Predicate<ItemStack> ANY = stack -> true;
    private static final String NAME = "rule_machine";

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    private static MachinePart part(String name, int requiresMask) {
        return new MachinePart(name, name, requiresMask, Shapes.block(), false);
    }

    /** A builder with one base part and a layout of one input slot and four environment slots. */
    private static MachineDefinition.Builder baseBuilder() {
        MachineLayout.Builder layout = MachineLayout.builder(NAME)
                .slot(new SlotEntry("input", 0, 56, 35, SlotRole.INPUT, ANY, true, false,
                        SlotEntry.ALL_SIDES));
        for (int i = 1; i <= 4; i++) {
            layout.slot(new SlotEntry("upgrade_" + i, i, 8, i * 18, SlotRole.ENVIRONMENT,
                    ANY, false, false, 0));
        }
        return MachineDefinition.builder(NAME).part(part("base", 0)).layout(layout.build());
    }

    private static void assertRefusedNamingTheMachine(Executable build) {
        IllegalArgumentException thrown = assertThrows(IllegalArgumentException.class, build);
        assertTrue(thrown.getMessage().contains(NAME), thrown.getMessage());
    }

    @Test
    void aFourthUpgradeIsRefused() {
        MachineDefinition.Builder builder = baseBuilder()
                .upgrade(new UpgradeSlot("chip", 1, UpgradeKind.CHIP))
                .upgrade(new UpgradeSlot("tank", 2, UpgradeKind.TANK))
                .upgrade(new UpgradeSlot("second_tank", 3, UpgradeKind.TANK));
        assertDoesNotThrow(builder::build);

        builder.upgrade(new UpgradeSlot("third_tank", 4, UpgradeKind.TANK));

        assertRefusedNamingTheMachine(builder::build);
    }

    @Test
    void aSixthPartIsRefused() {
        MachineDefinition.Builder builder = baseBuilder();
        for (int i = 1; i < 5; i++) {
            builder.part(part("part_" + i, 0b1));
        }
        assertEquals(5, builder.build().parts().size());

        builder.part(part("part_5", 0b1));

        assertRefusedNamingTheMachine(builder::build);
    }

    @Test
    void aMachineNeedsAPart() {
        assertRefusedNamingTheMachine(() -> MachineDefinition.builder(NAME).build());
    }

    @Test
    void aPartCannotNeedALaterPart() {
        assertRefusedNamingTheMachine(() -> MachineDefinition.builder(NAME)
                .part(part("base", 0b10))
                .part(part("top", 0b01))
                .build());
        assertRefusedNamingTheMachine(() -> baseBuilder()
                .part(part("top", 0b100))
                .part(part("lid", 0b001))
                .build());
        assertRefusedNamingTheMachine(() -> baseBuilder().part(part("top", 0b10)).build());
        assertDoesNotThrow(() -> baseBuilder()
                .part(part("top", 0b01))
                .part(part("lid", 0b11))
                .build());
    }

    @Test
    void anUpgradeSlotMustBeAnEnvironmentSlot() {
        assertRefusedNamingTheMachine(() -> baseBuilder()
                .upgrade(new UpgradeSlot("chip", 0, UpgradeKind.CHIP))
                .build());
        assertRefusedNamingTheMachine(() -> baseBuilder()
                .upgrade(new UpgradeSlot("chip", 5, UpgradeKind.CHIP))
                .build());
        assertDoesNotThrow(() -> baseBuilder()
                .upgrade(new UpgradeSlot("chip", 1, UpgradeKind.CHIP))
                .build());
    }

    @Test
    void anUpgradeSlotTakesNoOutsideInsert() {
        MachineLayout hopperFedEnvironment = MachineLayout.builder(NAME)
                .slot(new SlotEntry("chip", 0, 8, 18, SlotRole.ENVIRONMENT, ANY, true, false,
                        SlotEntry.ALL_SIDES))
                .build();

        assertRefusedNamingTheMachine(() -> MachineDefinition.builder(NAME)
                .part(part("base", 0))
                .layout(hopperFedEnvironment)
                .upgrade(new UpgradeSlot("chip", 0, UpgradeKind.CHIP))
                .build());
    }

    @Test
    void aFootprintAboveTwelveCellsIsRefused() {
        assertDoesNotThrow(() -> baseBuilder().rows(2).columns(3).depth(2).build());
        assertRefusedNamingTheMachine(() -> baseBuilder().rows(13).build());
        assertRefusedNamingTheMachine(() -> baseBuilder().rows(0).build());
        assertRefusedNamingTheMachine(() -> baseBuilder().rows(-1).columns(-1).build());
    }

    @Test
    void onlyChipsRaiseTheRunCost() {
        assertTrue(UpgradeKind.CHIP.raisesRunCost());
        assertFalse(UpgradeKind.TANK.raisesRunCost());
    }

    @Test
    void mirroredCellIsItsOwnInverse() {
        MachineDefinition wide = baseBuilder().rows(2).columns(3).depth(2).build();
        assertEquals(4, wide.mirroredCell(0));
        assertEquals(9, wide.mirroredCell(9));
        assertEquals(7, wide.mirroredCell(11));
        for (int cell = 0; cell < 12; cell++) {
            assertEquals(cell, wide.mirroredCell(wide.mirroredCell(cell)));
        }
        assertEquals(0, baseBuilder().build().mirroredCell(0));
        assertThrows(IndexOutOfBoundsException.class, () -> wide.mirroredCell(12));
    }

    @Test
    void cellZeroIsTheMaster() {
        MachineDefinition single = baseBuilder().build();
        assertEquals(1, single.cellCount());
        assertEquals(Vec3i.ZERO, single.cellOffset(0));

        MachineDefinition twoHigh = baseBuilder().rows(2).build();
        assertEquals(2, twoHigh.cellCount());
        assertEquals(Vec3i.ZERO, twoHigh.cellOffset(0));
        assertEquals(new Vec3i(0, 1, 0), twoHigh.cellOffset(1));
    }

    @Test
    void cellsCountRowsThenColumnsThenDepth() {
        MachineDefinition wide = baseBuilder().rows(2).columns(3).depth(2).build();

        assertEquals(12, wide.cellCount());
        assertEquals(new Vec3i(0, 1, 0), wide.cellOffset(1));
        assertEquals(new Vec3i(1, 0, 0), wide.cellOffset(2));
        assertEquals(new Vec3i(0, 0, 1), wide.cellOffset(6));
        assertEquals(new Vec3i(2, 1, 1), wide.cellOffset((1 * 3 + 2) * 2 + 1));
        assertThrows(IndexOutOfBoundsException.class, () -> wide.cellOffset(12));
    }

    @Test
    void fullPartsMaskHasOneBitPerPart() {
        assertEquals(0b1, baseBuilder().build().fullPartsMask());
        assertEquals(0b11, baseBuilder().part(part("top", 0b1)).build().fullPartsMask());

        MachineDefinition.Builder five = baseBuilder();
        for (int i = 1; i < 5; i++) {
            five.part(part("part_" + i, 0b1));
        }
        assertEquals(0b11111, five.build().fullPartsMask());
    }

    @Test
    void aNegativeTaskCountIsRefused() {
        assertDoesNotThrow(() -> baseBuilder().tasks(0).build());
        assertRefusedNamingTheMachine(() -> baseBuilder().tasks(-1).build());
    }

    @Test
    void aMachineWithTasksNeedsAnEnergyBuffer() {
        assertRefusedNamingTheMachine(() -> baseBuilder().tasks(1).build());
        assertDoesNotThrow(() -> baseBuilder().tasks(1).energyCapacityFe(1).build());
        assertDoesNotThrow(() -> baseBuilder().tasks(0).build());
    }

    @Test
    void tasksThatDifferFromTheTaskCountAreRefused() {
        MachineDefinition oneTask = baseBuilder().tasks(1).energyCapacityFe(1).build();
        List<MachineTask> one = List.of(new IdleTask());
        assertSame(one, MachineBlockEntity.checkTaskCount(oneTask, one));

        IllegalStateException none = assertThrows(IllegalStateException.class,
                () -> MachineBlockEntity.checkTaskCount(oneTask, List.of()));
        assertTrue(none.getMessage().contains(NAME), none.getMessage());
        assertThrows(IllegalStateException.class, () -> MachineBlockEntity.checkTaskCount(oneTask,
                List.of(new IdleTask(), new IdleTask())));
    }

    @Test
    void bestUpgradesAreNoneOrOnePerUpgradeSlot() {
        MachineDefinition.Builder twoSlots = baseBuilder()
                .upgrade(new UpgradeSlot("chip", 1, UpgradeKind.CHIP))
                .upgrade(new UpgradeSlot("tank", 2, UpgradeKind.TANK));
        Supplier<Item> upgrade = () -> null;
        assertTrue(twoSlots.build().bestUpgrades().isEmpty());

        assertRefusedNamingTheMachine(() -> twoSlots.bestUpgrades(List.of(upgrade)).build());
        assertRefusedNamingTheMachine(
                () -> twoSlots.bestUpgrades(List.of(upgrade, upgrade, upgrade)).build());
        assertEquals(2, twoSlots.bestUpgrades(List.of(upgrade, upgrade)).build()
                .bestUpgrades().size());
    }

    /** A task that never runs; the count check only counts it. */
    private static final class IdleTask extends MachineTask {
        IdleTask() {
            super("task.projectnublar.rule_machine.idle");
        }

        @Override
        protected int baseRunTimeTicks() {
            return 1;
        }

        @Override
        protected int runTimeTicks() {
            return 1;
        }

        @Override
        protected boolean canRun() {
            return false;
        }

        @Override
        protected void finish() {
            // An idle task never finishes a run.
        }
    }
}
