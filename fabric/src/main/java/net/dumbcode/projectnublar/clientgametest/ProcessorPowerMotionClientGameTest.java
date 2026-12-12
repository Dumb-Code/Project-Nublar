package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity.SLOT_FILTER;
import static net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity.SLOT_INPUT;
import static net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity.SLOT_TEST_TUBE;
import static net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity.WATER_STEPS;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;
import static net.dumbcode.projectnublar.clientgametest.ProcessorScene.MASTER;

import java.util.List;
import net.dumbcode.projectnublar.api.fossil.Quality;
import net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.ScreenFrames.Meter;
import net.dumbcode.projectnublar.machine.MachineBlock;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.world.item.ItemStack;

/**
 * F1.2 P9. The power fails and comes back on one Fossil Processor with half a tank of water, first
 * idle, then during a run held at 40 % of its time. The world is frozen; each picture is the frame
 * at a set tick after the power flip (the D518 times of {@link ScreenFrames}), at noon, from the
 * close view of P8 (field of view 30 degrees) with the hover box and the status panel hidden. The
 * Processor's renderer draws it at all times ({@code ANIMATED} stays true).
 *
 * <p>Code checks: the server's {@code powerFlipGameTime} is the tick of each flip, and the client
 * has the same value before any picture; each frame's screen state is the picture named below
 * (height, width, light, housing fade and the fills of the progress and water meters, see {@link
 * ScreenFrames}). After the cut the run is dark ({@code NO_POWER}) and its clock holds its
 * progress; after the return the run goes on at once.
 *
 * <p>Review note (Task 12): the closing line pops at alpha 0.1. The {@code _line} and {@code _dot}
 * pictures show the line and the dot on all three screens; the pop itself is motion and stays on
 * the lead's list.
 *
 * <ul>
 *   <li>{@code f12_p9_idle_cut_line}, {@code f12_p9_working_cut_line}: the left screen (with the
 *       fossil picture), the right screen (with its two thin columns) and the console screen are
 *       each a thin bright blue line across the middle of black glass.
 *   <li>{@code _cut_dot}: each of the three screens is a small dim dot at its centre (D518: the dot
 *       fades from 0.5 s and is about an eighth lit at 0.6 s) on black glass.
 *   <li>{@code _cut_black}: the three screens and the small glass are black, the drum meters are
 *       dark, nothing shines; the housing has its slightly darker unpowered look.
 *   <li>{@code f12_p9_idle_return_opening}, {@code f12_p9_working_return_opening}: each of the
 *       three screens is black glass with a short bright line at its centre that grows sideways.
 *   <li>{@code _return_open}: the three screens show their whole pictures again; both drum meters
 *       are empty (dark track only).
 *   <li>{@code _return_loading}: about 61 % of the way to each value: the water meter blue over
 *       about 2 or 3 of its 8 pixels, and in the working one the progress meter green over about 2.
 *   <li>{@code _return_loaded}: the water meter is blue up to half its height (the tank's fill); in
 *       the working one the progress meter is green over about 3 of its 8 pixels (the kept 40 %).
 * </ul>
 */
public final class ProcessorPowerMotionClientGameTest implements FabricClientGameTest {
    /** The ticks of a working Processor's power stall before its powered flag falls. */
    private static final int CUT_TIMEOUT_TICKS = MachineBlockEntity.POWER_STALL_GRACE_TICKS + 10;

    private static final int RETURN_TIMEOUT_TICKS = 10;

    /** The run is held at 2/5 of its time when the power fails. */
    private static final int KEPT_SHARE_NUMERATOR = 2;

    private static final int KEPT_SHARE_DENOMINATOR = 5;

    private static final int SYNC_TIMEOUT_TICKS = 80;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            ProcessorScene scene = new ProcessorScene(context, world);
            ScreenFrames frames = ProcessorScreensClientGameTest.frames(scene);
            scene.place(MASTER);
            scene.power(MASTER);
            scene.change(
                    machine -> ProcessorScreensClientGameTest.fillTank(machine, WATER_STEPS / 2));
            try (Restore _ = scene.hideReadouts();
                    Restore _ = ProcessorScreensClientGameTest.closeUp(frames)) {
                frames.daylight("noon");
                scene.context.waitFor(
                        client ->
                                client.level.getBlockEntity(MASTER)
                                                instanceof ProcessorBlockEntity m
                                        && m.isPowered()
                                        && m.waterLevel() == WATER_STEPS / 2
                                        && m.getBlockState().getValue(MachineBlock.ANIMATED),
                        SYNC_TIMEOUT_TICKS);
                cutAndReturn(frames, "f12_p9_idle", false);
                startRun(scene);
                cutAndReturn(frames, "f12_p9_working", true);
            }
        }
    }

    private static void startRun(ProcessorScene scene) {
        scene.change(machine -> {
            machine.setItem(SLOT_FILTER, new ItemStack(ItemInit.IRON_FILTER.get()));
            machine.setItem(SLOT_TEST_TUBE, new ItemStack(ItemInit.TEST_TUBE_ITEM.get()));
            machine.setItem(
                    SLOT_INPUT,
                    ProcessorScene.fossil(EntityInit.TYRANNOSAURUS_REX.getId(), Quality.COMMON));
        });
        scene.world
                .getServer()
                .waitFor(server -> {
                    var machine = ProcessorScene.machine(server.overworld(), MASTER);
                    return machine.isActive() && machine.tasks().getFirst().progressTicks() > 0;
                });
    }

    private static void cutAndReturn(ScreenFrames frames, String prefix, boolean working) {
        var server = frames.scene.world.getServer();
        try (Restore _ = frames.freeze()) {
            int kept = 0;
            if (working) {
                int run =
                        server.computeOnServer(game ->
                                ProcessorScene.machine(game.overworld(), MASTER)
                                        .tasks()
                                        .getFirst()
                                        .currentRunTimeTicks());
                kept = run * KEPT_SHARE_NUMERATOR / KEPT_SHARE_DENOMINATOR;
                frames.scene.advanceRunTo(kept);
            }
            frames.cutPower();
            long cut =
                    frames.stepUntil(
                            machine -> !machine.isPowered(),
                            working ? CUT_TIMEOUT_TICKS : RETURN_TIMEOUT_TICKS,
                            prefix + " power loss");
            int held = kept;
            server.runOnServer(game -> {
                var machine = frames.machine(game);
                require(
                        machine.powerFlipGameTime() == cut
                                && machine.isDark() == working
                                && !machine.clock(0).running()
                                && machine.clock(0).ticksAtEdge() == held,
                        prefix
                                + ": after the cut the flip is "
                                + machine.powerFlipGameTime()
                                + " (tick "
                                + cut
                                + ") and the clock "
                                + machine.clock(0));
            });
            frames.awaitFlip(false, cut);
            frames.captureTurnOff(prefix + "_cut", cut);
            frames.restoreClock();

            frames.returnPower();
            long back =
                    frames.stepUntil(
                            MachineBlockEntity::isPowered,
                            RETURN_TIMEOUT_TICKS,
                            prefix + " power return");
            server.runOnServer(game -> {
                var machine = frames.machine(game);
                require(
                        machine.powerFlipGameTime() == back
                                && machine.isActive() == working
                                && !machine.isDark()
                                && machine.clock(0).running() == working,
                        prefix
                                + ": after the return the flip is "
                                + machine.powerFlipGameTime()
                                + " (tick "
                                + back
                                + ") and the clock "
                                + machine.clock(0));
            });
            frames.awaitFlip(true, back);
            frames.scene.context.waitFor(
                    client ->
                            client.level.getBlockEntity(MASTER) instanceof ProcessorBlockEntity m
                                    && m.isActive() == working
                                    && m.waterLevel() == WATER_STEPS / 2,
                    SYNC_TIMEOUT_TICKS);
            frames.captureTurnOn(prefix + "_return", back, meters(), true);
            frames.restoreClock();
        }
    }

    /** The progress meter reads the run's clock; the water meter reads the synced tank level. */
    private static List<Meter> meters() {
        return List.of(
                new Meter(
                        "progress",
                        ProcessorScreensClientGameTest.PROGRESS,
                        (machine, gameTime) ->
                                machine.progressFraction(
                                        0, gameTime, ScreenFrames.FROZEN_PARTIAL_TICK)),
                new Meter(
                        "water",
                        ProcessorScreensClientGameTest.WATER,
                        (machine, gameTime) ->
                                (double) ((ProcessorBlockEntity) machine).waterLevel()
                                        / WATER_STEPS));
    }
}
