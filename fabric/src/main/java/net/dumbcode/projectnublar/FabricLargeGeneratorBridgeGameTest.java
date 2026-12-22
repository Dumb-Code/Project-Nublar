package net.dumbcode.projectnublar;

import java.util.List;
import net.dumbcode.projectnublar.energy.TeamRebornEnergySwitch;
import net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests;
import net.dumbcode.projectnublar.gametest.power.LargeGeneratorFixtures;
import net.fabricmc.fabric.api.lookup.v1.block.BlockApiLookup;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import team.reborn.energy.api.EnergyStorage;

/** Checks the disabled bridge in a private lookup while the game's bridge stays enabled. */
final class FabricLargeGeneratorBridgeGameTest {
    private static final BlockApiLookup<EnergyStorage, Direction> disabled = disabledLookup();

    private FabricLargeGeneratorBridgeGameTest() {
        throw new AssertionError();
    }

    private static BlockApiLookup<EnergyStorage, Direction> disabledLookup() {
        var lookup =
                BlockApiLookup.get(
                        Constants.modLoc("gametest_disabled_energy"),
                        EnergyStorage.class,
                        Direction.class);
        TeamRebornEnergySwitch.registerProviders(lookup, false);
        return lookup;
    }

    static void largeGeneratorHidesFromADisabledBridgeLookup(GameTestHelper helper) {
        var core = new BlockPos(4, 1, 5);
        var player = MachineFrameworkGameTests.makeMenuPlayer(helper, core);
        var placed = LargeGeneratorFixtures.place(helper, player, core, Direction.NORTH);
        placed.fill();
        for (var cell : List.of(core, core.east().north(3).above())) {
            placed.checkFuelTransfer(cell, FabricItemPipe::move);
            var storage =
                    disabled.find(helper.getLevel(), helper.absolutePos(cell), Direction.NORTH);
            helper.assertTrue(storage == EnergyStorage.EMPTY, "missing EMPTY provider at " + cell);
        }
        helper.succeed();
    }
}
