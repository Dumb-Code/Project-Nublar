package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.GeneratorLookClientGameTest.generator;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import net.dumbcode.projectnublar.block.entity.GeneratorBlockEntity;
import net.dumbcode.projectnublar.clientgametest.GeneratorLookClientGameTest.Scene;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.gametest.machine.TestMachine;
import net.dumbcode.projectnublar.gametest.machine.TestMachineBlockEntity;
import net.dumbcode.projectnublar.gametest.machine.TestMachineInit;
import net.dumbcode.projectnublar.machine.rule.MachineIssue;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

/**
 * Generator and Test Machine persistence across a singleplayer world reload.
 *
 * <p>{@code f111_p09_before_relog}: the paused Basic Generator's hover box shows its name, "Off",
 * the load, the held fuel time and nonzero stored FE. {@code f111_p09_after_relog}: the same
 * generator has the same lines and values after reopening the saved world. Both pictures show the
 * complete Test Machine panel in the background with its red "No input" line.
 */
public final class GeneratorRelogClientGameTest implements FabricClientGameTest {
    private static final BlockPos GENERATOR = Fixture.MASTER;
    private static final BlockPos MACHINE = GENERATOR.east(3).south(6);
    private static final int NO_INPUT = 1 << MachineIssue.NO_INPUT.bit();
    private static final String UNFED_TICKS = "unfed_ticks";

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        TestWorldSave save;
        Snapshot before;
        List<String> hoverBefore;
        try (var world = Fixture.createWorld(context)) {
            Scene scene = new Scene(context, world);
            prepare(scene);
            before = read(world);
            require(
                    before.generatorFe() > 0
                            && before.machineFe() > 0
                            && before.burnTicks() > 0
                            && before.unfedTicks() > 0,
                    "Relog must preserve four nonzero values, found " + before);
            hoverBefore = awaitHover(context, world);
            require(read(world).equals(before), "The pre-save energy and fuel are still changing");
            capture(context, world, "f111_p09_before_relog");
            save = world.getWorldSave();
        }
        try (var world = save.open()) {
            world.getConnection().waitForChunksRender();
            Snapshot after = read(world);
            require(after.equals(before), "Relog changed saved power: " + before + " -> " + after);
            var hoverAfter = awaitHover(context, world);
            require(
                    hoverAfter.equals(hoverBefore),
                    "Relog changed the hover lines: " + hoverBefore + " -> " + hoverAfter);
            capture(context, world, "f111_p09_after_relog");
        }
    }

    private static void prepare(Scene scene) {
        require(
                NublarConfig.unpoweredRunTicks() > 0 && NublarConfig.machineBaseDrawFePerTick() > 0,
                "Relog requires positive draw and an unfed-tick budget");
        scene.place(GENERATOR, BlockInit.BASIC_GENERATOR.get());
        scene.machines.assemble(MACHINE);
        scene.fuel(GENERATOR, 1);
        var server = scene.world.getServer();
        server.waitFor(s -> storedAndBurning(s.overworld()));
        server.runOnServer(s -> {
            var level = s.overworld();
            generator(level, GENERATOR).setSwitchedOn(false);
            var machine = Fixture.machine(level, MACHINE);
            machine.fill(TestMachine.ENERGY_CAPACITY_FE);
            machine.setItem(TestMachine.SLOT_INPUT, new ItemStack(Items.COBBLESTONE));
        });
        server.waitFor(s ->
                s.overworld().getBlockEntity(MACHINE) instanceof TestMachineBlockEntity machine
                        && unfedTicks(s.overworld(), machine) > 0);
        // With the input removed, the disconnected machine keeps both its charge and count.
        server.runOnServer(s ->
                Fixture.machine(s.overworld(), MACHINE)
                        .setItem(TestMachine.SLOT_INPUT, ItemStack.EMPTY));
    }

    private static boolean storedAndBurning(ServerLevel level) {
        return level.getBlockEntity(GENERATOR) instanceof GeneratorBlockEntity generator
                && generator.burnTicksLeft() > 0
                && generator.getEnergyStorage().getEnergy() > 0;
    }

    private static Snapshot read(TestSingleplayerContext world) {
        return world.getServer()
                .computeOnServer(server -> {
                    var level = server.overworld();
                    var generator = generator(level, GENERATOR);
                    var machine = Fixture.machine(level, MACHINE);
                    require(
                            level.getBlockState(GENERATOR).is(BlockInit.BASIC_GENERATOR.get())
                                    && !generator.isSwitchedOn()
                                    && machine.isAssembled(),
                            "The save must contain a paused Basic Generator and an assembled Test"
                                    + " Machine");
                    return new Snapshot(
                            generator.getEnergyStorage().getEnergy(),
                            machine.getEnergyStorage().getEnergy(),
                            generator.burnTicksLeft(),
                            unfedTicks(level, machine));
                });
    }

    private static int unfedTicks(ServerLevel level, TestMachineBlockEntity machine) {
        return machine.saveWithoutMetadata(level.registryAccess()).getIntOr(UNFED_TICKS, -1);
    }

    private static void capture(
            ClientGameTestContext context, TestSingleplayerContext world, String name) {
        var server = world.getServer();
        // Slot edits and world loads both schedule a rules check for the next server tick.
        long now = server.computeOnServer(s -> s.overworld().getGameTime());
        server.waitFor(s -> s.overworld().getGameTime() > now);
        server.runOnServer(s -> {
            var machine = Fixture.machine(s.overworld(), MACHINE);
            ItemStack input = machine.getItem(TestMachine.SLOT_INPUT);
            int issues = machine.issueMask();
            require(
                    input.isEmpty() && issues == NO_INPUT,
                    name
                            + " expected empty input and issue mask "
                            + NO_INPUT
                            + ", found "
                            + input
                            + " and "
                            + issues);
        });
        context.waitFor(client ->
                client.level.getBlockEntity(MACHINE) instanceof TestMachineBlockEntity machine
                        && machine.issueMask() == NO_INPUT);
        // StatusDisplay can already have drawn the previous mask at this client game time.
        context.waitTick();
        ClientGameTestScreenshots.capture(context, name);
    }

    private static List<String> awaitHover(
            ClientGameTestContext context, TestSingleplayerContext world) {
        world.getConnection().waitForClientboundPackets();
        Fixture.waitForMachine(context, GENERATOR, BlockInit.BASIC_GENERATOR.get());
        Fixture.waitForMachine(context, MACHINE, TestMachineInit.MACHINE.block().get());
        context.getInput().lookAt(GENERATOR);
        context.waitFor(client -> {
            if (!GeneratorLookClientGameTest.targets(client, GENERATOR)
                    || !(client.level.getBlockEntity(GENERATOR)
                            instanceof GeneratorBlockEntity generator)) {
                return false;
            }
            List<String> lines = GeneratorHoverClientGameTest.hudText(client);
            if (!lines.contains("Off") || !lines.contains("Load: 0 / 0 FE/t")) {
                return false;
            }
            var sync = generator.getUpdateTag(client.level.registryAccess());
            return sync.getIntOr("synced_load_supply", -1) == 0
                    && sync.getIntOr("synced_energy", 0) > 0
                    && sync.getLongOr(GeneratorHoverClientGameTest.FUEL_HELD, 0) > 0;
        });
        return context.computeOnClient(client -> {
            List<String> expected = GeneratorHoverClientGameTest.hoverLines(client, GENERATOR);
            require(expected.size() == 5, "Expected the five generator hover lines");
            GeneratorHoverClientGameTest.requireHover(
                    client, GENERATOR, expected.toArray(String[]::new));
            return expected;
        });
    }

    private record Snapshot(int generatorFe, int machineFe, int burnTicks, int unfedTicks) {}
}
