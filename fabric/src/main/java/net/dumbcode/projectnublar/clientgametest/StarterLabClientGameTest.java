package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.GeneratorLookClientGameTest.generator;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import net.dumbcode.projectnublar.block.entity.GeneratorBlockEntity;
import net.dumbcode.projectnublar.clientgametest.ClientGameTestScreenshots.Region;
import net.dumbcode.projectnublar.clientgametest.GeneratorLookClientGameTest.Scene;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.MachineScreenClientGameTest.GuiProbe;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.gametest.machine.TestMachine;
import net.dumbcode.projectnublar.gametest.machine.TestMachineBlockEntity;
import net.dumbcode.projectnublar.gametest.machine.client.TestMachineScreen;
import net.dumbcode.projectnublar.gametest.power.PowerTestInit;
import net.dumbcode.projectnublar.gametest.power.TestConsumerBlockEntity;
import net.dumbcode.projectnublar.machine.MachineMenu;
import net.dumbcode.projectnublar.machine.rule.MachineIssue;
import net.dumbcode.projectnublar.power.rule.ConduitLoss;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;

/**
 * Startup, buffer priority and fuel exhaustion with the starter lab's real loads.
 *
 * <p>{@code f111_p07_powered_lab}: four assembled Test Machines have powered status dots. {@code
 * f111_p07_full_bar}: the near Test Machine screen has a full green energy bar. {@code
 * f111_p07_no_power}: the same lab shows dark machines and unpowered status dots.
 *
 * <p>Golden template: the full-bar picture compares the energy bar at the screen's left edge. The
 * work percentage and item counts beside it change with the run's timing and are left out. The two
 * lab pictures show live status panels and stay with the judges.
 */
public final class StarterLabClientGameTest implements FabricClientGameTest {
    private static final BlockPos FIRST = Fixture.MASTER;
    private static final BlockPos GENERATOR = FIRST.north().west();
    private static final BlockPos FIRST_CONDUIT = GENERATOR.east();
    // Three blocks apart, so that no status panel covers its neighbour in the pictures.
    private static final List<BlockPos> MACHINES =
            List.of(FIRST, FIRST.east(3), FIRST.east(6), FIRST.east(9));
    private static final int CONSUMERS = 10;
    private static final int START_TIMEOUT_TICKS = 40;
    // A final partial feed resets the unfed count, and the machine stops after its last paid tick.
    private static final int FUEL_OUT_TOLERANCE_TICKS = 5;
    private static final int FULL_ENERGY_PER_MILLE = 1_000;
    private static final int NO_POWER = 1 << MachineIssue.NO_POWER.bit();
    private static final Region ENERGY_BAR = new Region(232, 76, 22, 330);

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (var world = Fixture.createWorld(context)) {
            Scene scene = new Scene(context, world);
            int demand = prepareLab(scene);
            var server = world.getServer();
            // One coal fills the machine buffers. The second lets the generator fill as well.
            scene.fuel(GENERATOR, 2);
            AtomicBoolean storedTooEarly = new AtomicBoolean();
            server.waitFor(
                    s -> machineBuffersLead(s.overworld(), storedTooEarly), START_TIMEOUT_TICKS);
            require(
                    !storedTooEarly.get(),
                    "Generator stored FE before all four machine buffers rose");
            long deadline = waitForFullLab(scene, demand);
            showLab(scene, true);
            showFullBar(scene);
            try {
                server.waitFor(
                        s -> s.overworld().getGameTime() <= deadline && hasShutDown(s.overworld()),
                        Math.toIntExact(
                                deadline
                                        - server.computeOnServer(s -> s.overworld().getGameTime())
                                        + 1));
            } catch (AssertionError timeout) {
                throw new AssertionError("Starter lab exceeded its fuel-out deadline", timeout);
            }
            showLab(scene, false);
        }
    }

    private static int prepareLab(Scene scene) {
        scene.place(GENERATOR, BlockInit.BASIC_GENERATOR.get());
        scene.line(FIRST_CONDUIT, CONSUMERS);
        for (BlockPos pos : MACHINES) {
            scene.machines.assemble(pos);
        }
        for (int index = 0; index < CONSUMERS; index++) {
            scene.place(consumerPos(index), PowerTestInit.CONSUMER.get());
        }
        var server = scene.world.getServer();
        int machineDraw = NublarConfig.machineBaseDrawFePerTick();
        server.runOnServer(s -> {
            var level = s.overworld();
            require(stored(generator(level, GENERATOR)) == 0, "Generator buffer started charged");
            for (BlockPos pos : MACHINES) {
                var machine = Fixture.machine(level, pos);
                require(
                        machine.getEnergyStorage().getEnergy() == 0,
                        "Machine started charged at " + pos);
                ItemStack input = new ItemStack(Items.COBBLESTONE);
                input.setCount(input.getMaxStackSize());
                machine.setItem(TestMachine.SLOT_INPUT, input);
            }
        });
        server.waitFor(
                s ->
                        MACHINES.stream()
                                .allMatch(pos ->
                                        s.overworld().getBlockEntity(pos)
                                                        instanceof TestMachineBlockEntity machine
                                                && machine.ratedDrawFePerTick() == machineDraw),
                START_TIMEOUT_TICKS);
        int demand = sourceLoad(machineDraw);
        require(
                machineDraw > 0
                        && NublarConfig.basicBufferFe() > 0
                        && demand < NublarConfig.basicOutputFePerTick(),
                "Configured starter lab needs positive draw, a buffer and spare output");
        return demand;
    }

    // The upper cell is directly above its master. Each receiver touches just its own column.
    private static int sourceLoad(int machineDraw) {
        int copper = NublarConfig.copperConduitLoss();
        int cap = NublarConfig.conduitLossCap();
        long price = 0;
        for (int index = 0; index < CONSUMERS; index++) {
            int length = consumerPos(index).getX() - GENERATOR.getX();
            price +=
                    ConduitLoss.price(
                            TestConsumerBlockEntity.DRAW_FE_PER_TICK,
                            Math.min(cap, length * copper));
        }
        for (BlockPos machine : MACHINES) {
            int length = machine.getX() - GENERATOR.getX();
            price += ConduitLoss.price(machineDraw, Math.min(cap, length * copper));
        }
        return Math.toIntExact(ConduitLoss.wholeFe(price));
    }

    private static boolean machineBuffersLead(ServerLevel level, AtomicBoolean storedTooEarly) {
        if (!(level.getBlockEntity(GENERATOR) instanceof GeneratorBlockEntity generator)
                || generator.burnTicksLeft() == 0) {
            return false;
        }
        if (stored(generator) != 0) {
            storedTooEarly.set(true);
            return true;
        }
        return MACHINES.stream()
                .allMatch(pos ->
                        level.getBlockEntity(pos) instanceof TestMachineBlockEntity machine
                                && machine.getEnergyStorage().getEnergy() > 0);
    }

    private static long waitForFullLab(Scene scene, int demand) {
        var server = scene.world.getServer();
        long fuelEnd =
                server.computeOnServer(s -> {
                    var level = s.overworld();
                    var generator = generator(level, GENERATOR);
                    int remaining = generator.burnTicksLeft();
                    require(remaining > 0, "The lab did not light its coal");
                    return level.getGameTime()
                            + remaining
                            + (long) generator.litItemBurnTicks() * generator.getItem(0).getCount();
                });
        int availableTicks =
                Math.toIntExact(fuelEnd - server.computeOnServer(s -> s.overworld().getGameTime()));
        server.waitFor(s -> allWorkingAndFull(s.overworld(), demand), availableTicks);
        server.runOnServer(s -> {
            for (int index = 0; index < CONSUMERS; index++) {
                var load = consumer(s.overworld(), consumerPos(index));
                require(
                        load.isPowered() && load.drainedFe() > 0,
                        "Consumer " + index + " did not drain supplied power");
            }
        });
        long bufferTicks = Math.ceilDiv(NublarConfig.basicBufferFe(), demand);
        return fuelEnd + bufferTicks + NublarConfig.unpoweredRunTicks() + FUEL_OUT_TOLERANCE_TICKS;
    }

    private static boolean allWorkingAndFull(ServerLevel level, int demand) {
        return level.getBlockEntity(GENERATOR) instanceof GeneratorBlockEntity generator
                && generator.burnTicksLeft() > 0
                && !generator.isTripped()
                && stored(generator) >= NublarConfig.basicBufferFe() - demand
                && MACHINES.stream()
                        .allMatch(pos ->
                                level.getBlockEntity(pos) instanceof TestMachineBlockEntity machine
                                        && machine.isActive()
                                        && machine.isPowered()
                                        && machine.roomFe() == 0
                                        && machine.getItem(TestMachine.SLOT_OUTPUT)
                                                .is(Items.STONE));
    }

    private static boolean hasShutDown(ServerLevel level) {
        return level.getBlockEntity(GENERATOR) instanceof GeneratorBlockEntity generator
                && generator.burnTicksLeft() == 0
                && !generator.hasFuel()
                && stored(generator) == 0
                && MACHINES.stream()
                        .allMatch(pos ->
                                level.getBlockEntity(pos) instanceof TestMachineBlockEntity machine
                                        && (machine.issueMask() & NO_POWER) != 0
                                        && !machine.isPowered()
                                        && machine.getItem(TestMachine.SLOT_INPUT)
                                                .is(Items.COBBLESTONE));
    }

    private static void showLab(Scene scene, boolean powered) {
        scene.view(8.5, -59, 7.5, 8.5, -59, 0.5);
        scene.context.waitFor(client ->
                MACHINES.stream()
                        .allMatch(pos ->
                                client.level.getBlockEntity(pos)
                                                instanceof TestMachineBlockEntity machine
                                        && machine.isPowered() == powered
                                        && machine.isDark() != powered));
        // The status panel reads the synced fields once per game tick, at the first frame of the
        // tick. A screenshot renders before the client tick, at the game time of the last frame,
        // so the panel would still show the fields from before the sync. One tick lets it read
        // them again.
        scene.context.waitTick();
        scene.context.runOnClient(client -> {
            require(NublarConfig.statusDisplayEnabled(), "The lab status display must be enabled");
            require(
                    client.level.getBlockState(GENERATOR).is(BlockInit.BASIC_GENERATOR.get()),
                    "The lab generator is absent on the client");
            generator(client.level, GENERATOR);
            for (BlockPos pos : MACHINES) {
                var machine = Fixture.machine(client.level, pos);
                require(machine.isAssembled(), "Missing assembled Test Machine at " + pos);
                require(
                        machine.isPowered() == powered && machine.isDark() != powered,
                        "The power state changed again before the capture at " + pos);
                int range = NublarConfig.statusDisplayRange();
                require(
                        pos.distToCenterSqr(client.player.getEyePosition()) <= range * range,
                        "Status panel is outside the configured range at " + pos);
                GeneratorLookClientGameTest.requireInView(client, pos);
            }
        });
        scene.capture(powered ? "f111_p07_powered_lab" : "f111_p07_no_power");
    }

    private static void showFullBar(Scene scene) {
        scene.view(4.5, -60, 4.5, 4.5, -59.5, 1.5);
        scene.machines.use(FIRST, Direction.SOUTH);
        scene.context.waitForScreen(TestMachineScreen.class);
        scene.machines.pointAtGui(2, 2);
        scene.context.waitFor(client -> {
            if (!(client.gui.screen() instanceof TestMachineScreen screen)) {
                return false;
            }
            var state = GuiProbe.screen(client, screen, 0, 0);
            // The fill sprite tiles, so the bar draws it as a tiled blit, not a plain one.
            return screen.getMenu().data(MachineMenu.DATA_ENERGY_PER_MILLE) == FULL_ENERGY_PER_MILLE
                    && !MachineStatusBarClientGameTest.fillSpans(client, state).isEmpty();
        });
        scene.context.runOnClient(client ->
                require(
                        Fixture.screen(client).getMenu().machine().getBlockPos().equals(FIRST)
                                && Fixture.machine(client.level, FIRST).isPowered(),
                        "The full bar must be on the powered near machine's screen"));
        scene.world
                .getServer()
                .runOnServer(s ->
                        require(
                                Fixture.machine(s.overworld(), FIRST).roomFe() == 0
                                        && Fixture.machine(s.overworld(), FIRST).isActive(),
                                "The open Test Machine must have a full buffer and be working"));
        ClientGameTestScreenshots.captureAndCompare(
                scene.context, "f111_p07_full_bar", ENERGY_BAR, List.of());
        scene.machines.closeScreen();
    }

    static TestConsumerBlockEntity consumer(BlockGetter level, BlockPos pos) {
        require(
                level.getBlockEntity(pos) instanceof TestConsumerBlockEntity,
                "Missing consumer block entity at " + pos);
        return (TestConsumerBlockEntity) level.getBlockEntity(pos);
    }

    private static BlockPos consumerPos(int index) {
        return FIRST_CONDUIT.east(index).north();
    }

    private static int stored(GeneratorBlockEntity generator) {
        return generator.getEnergyStorage().getEnergy();
    }
}
