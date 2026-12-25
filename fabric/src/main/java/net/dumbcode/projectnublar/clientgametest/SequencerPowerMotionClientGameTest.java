package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.block.entity.SequencerMachine.SEQUENCE_TASK;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.client.machine.ScreenState;
import net.dumbcode.projectnublar.client.sequencer.screens.ScreenSqueeze;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.ScreenFrames.Meter;
import net.dumbcode.projectnublar.machine.MachineBlock;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.sequencer.rule.ScreenTimes;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;

/**
 * F1.2 P6. The power fails and comes back on one Sequencer, first idle, then while it sequences.
 * The world is frozen; each picture is the frame at a set tick after the power flip (the D518 times
 * of {@link ScreenFrames}), at noon, from the close view of P5 (field of view 35 degrees) with the
 * hover box and the status panel hidden.
 *
 * <p>Code checks: the server's {@code powerFlipGameTime} is the tick of each flip, and the client
 * has the same value before any picture; each frame's screen state is the picture named below
 * (height, width, light, housing fade and meter fills, see {@link ScreenFrames}); {@code ANIMATED}
 * during and after each window, tick by tick on the server: an idle Sequencer keeps the renderer
 * for {@link ScreenTimes#TURN_OFF} ticks after the cut and {@link ScreenTimes#POWER_UP} ticks after
 * the return, then its block model draws it (unlit, then lit); a working one stays {@code ANIMATED}
 * through both windows (dark, then working). After the cut the working job is dark ({@code
 * NO_POWER}) and its clock holds its progress; after the return the job runs again.
 *
 * <p>Review note (Task 12): the closing line pops at alpha 0.1. The {@code _line} and {@code _dot}
 * pictures show the line and the dot; the pop itself is motion and stays on the lead's list.
 *
 * <ul>
 *   <li>{@code f12_p6_idle_cut_line}, {@code f12_p6_working_cut_line}: each screen is a thin bright
 *       horizontal line across its middle on black glass; the line does not reach the screen's
 *       edges.
 *   <li>{@code _cut_dot}: each screen is a small dim dot at its centre (D518: the dot fades from
 *       0.5 s and is about an eighth lit at 0.6 s) on black glass.
 *   <li>{@code _cut_black}: both screens are black glass with no dot; the lamps are off and the
 *       housing has its slightly darker unpowered look.
 *   <li>{@code f12_p6_idle_return_opening}, {@code f12_p6_working_return_opening}: each screen is
 *       black glass with a short bright line at its centre that grows sideways from a dot.
 *   <li>{@code _return_open}: both screens show their whole picture again (readout rows, the marks
 *       or the ring) with all three meters empty; the lamps are lit.
 *   <li>{@code f12_p6_working_return_loading}: as {@code _open}, with the monitor bar green over
 *       about 2 of its 13 pixels (about 61 % of the way to its value) and the left column just
 *       starting to fill; both less than in {@code _loaded}.
 *   <li>{@code f12_p6_working_return_loaded}: the monitor bar is green over about 4 or 5 of its 13
 *       pixels and the left column over about 1 of 3: the kept quarter of the run plus the 2 s of
 *       work since the return, about 35 %.
 *   <li>{@code f114_short_cut_closing}: the third cut, 5 ticks old: each screen is a low bright
 *       band across its whole width. {@code f114_short_cut_back}: the first frame after the power
 *       is back: a bright band again, about three quarters as wide, no black glass and no dot.
 *       {@code f114_short_cut_open}: the whole picture, with the bars at least as full as before
 *       the cut (P28).
 * </ul>
 */
public final class SequencerPowerMotionClientGameTest implements FabricClientGameTest {
    private static final BlockPos MASTER = Fixture.MASTER;

    /** The meter indexes of {@code SequencerScreenState}: left, right column and monitor bar. */
    private static final int LEFT = 0;

    private static final int RIGHT = 1;
    private static final int MONITOR = 2;

    /** The ticks of a working Sequencer's power stall before its powered flag falls. */
    private static final int CUT_TIMEOUT_TICKS = MachineBlockEntity.POWER_STALL_GRACE_TICKS + 10;

    private static final int RETURN_TIMEOUT_TICKS = 10;

    /** The working job is cut at a quarter of its run, so the kept progress shows on the bar. */
    private static final int KEPT_SHARE_DENOMINATOR = 4;

    private static final int SYNC_TIMEOUT_TICKS = 80;

    /** The age of the short cut when the power is back: the picture still closes. */
    private static final int SHORT_CUT_TICKS = 5;

    /** Darker than any lit picture: the pulse of work goes down to 0.6. */
    private static final double DARK_LIGHT = 0.5;

    /** The width of a picture that closes for 7 ticks; a new picture starts at 0. */
    private static final double SHORT_CUT_WIDTH =
            ScreenSqueeze.width(false, ScreenFrames.LINE_AGE / 20.0);

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            ProcessorScene scene = new ProcessorScene(context, world);
            ScreenFrames frames = SequencerScreensClientGameTest.frames(scene);
            world.getServer()
                    .runOnServer(server ->
                            MachineChainClientGameTest.placeSequencer(server.overworld(), MASTER));
            Fixture.waitForMachine(context, MASTER, BlockInit.SEQUENCER.block().get());
            try (Restore _ = scene.hideReadouts();
                    Restore _ = SequencerScreensClientGameTest.closeUp(frames)) {
                frames.daylight("noon");
                SequencerScreensClientGameTest.waitForIdleModel(frames, true);
                idleCutAndReturn(frames);
                workingCutAndReturn(scene, frames);
            }
        }
    }

    private static void idleCutAndReturn(ScreenFrames frames) {
        try (Restore _ = frames.freeze()) {
            frames.cutPower();
            long cut =
                    frames.stepUntil(
                            machine -> !machine.isPowered(),
                            RETURN_TIMEOUT_TICKS,
                            "The idle power loss");
            requireFlip(frames, cut, false);
            frames.captureTurnOff("f12_p6_idle_cut", cut);
            frames.restoreClock();
            requireWindow(frames, cut, ScreenTimes.TURN_OFF, false);
            SequencerScreensClientGameTest.waitForIdleModel(frames, false);

            frames.returnPower();
            long back =
                    frames.stepUntil(
                            MachineBlockEntity::isPowered,
                            RETURN_TIMEOUT_TICKS,
                            "The idle power return");
            requireFlip(frames, back, true);
            frames.captureTurnOn("f12_p6_idle_return", back, meters(), false);
            frames.restoreClock();
            requireWindow(frames, back, ScreenTimes.POWER_UP, false);
            SequencerScreensClientGameTest.waitForIdleModel(frames, true);
        }
    }

    private static void workingCutAndReturn(ProcessorScene scene, ScreenFrames frames) {
        var server = scene.world.getServer();
        server.runOnServer(game ->
                SequencerMachine.DEFINITION
                        .rig()
                        .accept(SequencerScreensClientGameTest.sequencer(game.overworld())));
        server.waitFor(
                game -> {
                    var machine = SequencerScreensClientGameTest.sequencer(game.overworld());
                    var task = machine.tasks().get(SEQUENCE_TASK);
                    return machine.isActive()
                            && task.progressTicks()
                                    >= task.currentRunTimeTicks() / KEPT_SHARE_DENOMINATOR;
                },
                SYNC_TIMEOUT_TICKS * KEPT_SHARE_DENOMINATOR * 2);
        try (Restore _ = frames.freeze()) {
            frames.cutPower();
            long cut =
                    frames.stepUntil(
                            machine -> !machine.isPowered(),
                            CUT_TIMEOUT_TICKS,
                            "The working power loss");
            requireFlip(frames, cut, false);
            int kept =
                    server.computeOnServer(game -> {
                        var machine = SequencerScreensClientGameTest.sequencer(game.overworld());
                        var clock = machine.clock(SEQUENCE_TASK);
                        require(
                                machine.isDark()
                                        && !machine.isActive()
                                        && !clock.running()
                                        && clock.ticksAtEdge() > 0,
                                "The cut job must be dark with a stopped clock, found " + clock);
                        return clock.ticksAtEdge();
                    });
            frames.captureTurnOff("f12_p6_working_cut", cut);
            frames.restoreClock();
            requireWindow(frames, cut, ScreenTimes.TURN_OFF, true);

            frames.returnPower();
            long back =
                    frames.stepUntil(
                            MachineBlockEntity::isPowered,
                            RETURN_TIMEOUT_TICKS,
                            "The working power return");
            requireFlip(frames, back, true);
            server.runOnServer(game -> {
                var machine = SequencerScreensClientGameTest.sequencer(game.overworld());
                require(
                        machine.isActive()
                                && !machine.isDark()
                                && machine.clock(SEQUENCE_TASK).running()
                                && machine.tasks().get(SEQUENCE_TASK).progressTicks() >= kept,
                        "The job did not go on at once when the power came back");
            });
            scene.context.waitFor(
                    client -> SequencerScreensClientGameTest.sequencer(client.level).isActive(),
                    SYNC_TIMEOUT_TICKS);
            frames.captureTurnOn("f12_p6_working_return", back, meters(), true);
            frames.restoreClock();
            requireWindow(frames, back, ScreenTimes.POWER_UP + ScreenTimes.METER_LOAD, true);
            shortCut(frames);
        }
    }

    /**
     * The part of the run that a return can take back: the client's clock may run this far ahead of
     * the paid progress before the server corrects it.
     */
    private static double clockLead(ScreenFrames frames) {
        int runTime =
                frames.scene.context.computeOnClient(client ->
                        SequencerScreensClientGameTest.sequencer(client.level)
                                .clock(SEQUENCE_TASK)
                                .runTimeTicks());
        require(runTime > 0, "The sequence has no run time");
        return (double) MachineBlockEntity.CLOCK_LEAD_LIMIT_TICKS / runTime;
    }

    /**
     * P28: the power of the working Sequencer goes and is back 5 ticks later. In no frame from the
     * cut to the open picture is a screen dark, the picture opens from the height that it had, and
     * the meters never fall below the value of the last frame before the return.
     */
    private static void shortCut(ScreenFrames frames) {
        frames.restoreClock();
        frames.cutPower();
        long cut =
                frames.stepUntil(
                        machine -> !machine.isPowered(), CUT_TIMEOUT_TICKS, "The short power loss");
        requireFlip(frames, cut, false);
        frames.step(SHORT_CUT_TICKS - 1);
        Look closing = null;
        for (int age = 1; age <= SHORT_CUT_TICKS; age++) {
            closing = frames.frame(ScreenFrames.frameTime(cut, age), Look::of);
            closing.requireLit("tick " + age + " of the short cut");
        }
        require(
                closing.height() < 1 && closing.left() > 0 && closing.monitor() > 0,
                "The short cut did not close a picture with full meters: " + closing);
        frames.capture("f114_short_cut_closing", ScreenFrames.frameTime(cut, SHORT_CUT_TICKS));

        frames.returnPower();
        long back =
                frames.stepUntil(
                        MachineBlockEntity::isPowered,
                        RETURN_TIMEOUT_TICKS,
                        "The return after the short cut");
        require(
                back - cut < ScreenFrames.LINE_AGE,
                "The power was away for " + (back - cut) + " ticks: the picture was closed");
        requireFlip(frames, back, true);
        double lead = clockLead(frames);
        List<Look> opening = new ArrayList<>();
        for (int age = 1; age <= ScreenFrames.OPEN_AGE; age++) {
            Look look = frames.frame(ScreenFrames.frameTime(back, age), Look::of);
            String when = "tick " + age + " after the return";
            look.requireLit(when);
            require(
                    look.left() >= closing.left() - lead
                            && look.monitor() >= closing.monitor() - lead,
                    "The meters fell at " + when + " from " + closing + " to " + look);
            require(
                    opening.isEmpty()
                            || look.height() >= opening.getLast().height() - ScreenFrames.TOLERANCE,
                    "The picture closed again at " + when + ": " + look);
            require(
                    opening.isEmpty()
                            || look.width() >= opening.getLast().width() - ScreenFrames.TOLERANCE,
                    "The picture got narrower at " + when + ": " + look);
            opening.add(look);
            if (age == 1) {
                frames.capture("f114_short_cut_back", ScreenFrames.frameTime(back, age));
            }
        }
        require(
                opening.getLast().height() > 1 - ScreenFrames.TOLERANCE,
                "The picture is not open: " + opening.getLast());
        frames.capture("f114_short_cut_open", ScreenFrames.frameTime(back, ScreenFrames.OPEN_AGE));
        frames.restoreClock();
    }

    /** The three meters: the two columns and the monitor bar, which shows the sequencing job. */
    private static List<Meter> meters() {
        return List.of(
                new Meter("left", LEFT, SequencerPowerMotionClientGameTest::sequencing),
                new Meter("right", RIGHT, (machine, gameTime) -> 0.0),
                new Meter("monitor", MONITOR, SequencerPowerMotionClientGameTest::sequencing));
    }

    private static double sequencing(MachineBlockEntity machine, long gameTime) {
        return machine.progressFraction(SEQUENCE_TASK, gameTime, ScreenFrames.FROZEN_PARTIAL_TICK);
    }

    /**
     * What the screens show in one frame.
     *
     * @param height the height share of the picture
     * @param width the width share of the picture
     * @param light the brightness of the picture
     * @param left the fill of the left column
     * @param monitor the fill of the monitor's bar
     */
    private record Look(double height, double width, double light, double left, double monitor) {
        static Look of(MachineBlockEntity machine, ScreenState screens) {
            return new Look(
                    screens.height(),
                    screens.width(),
                    screens.pictureLight(),
                    screens.fill(LEFT),
                    screens.fill(MONITOR));
        }

        void requireLit(String when) {
            require(
                    this.light > DARK_LIGHT && this.width > SHORT_CUT_WIDTH && this.height > 0,
                    "A dark screen at " + when + ": " + this);
        }
    }

    /** Requires the server's flip at this tick and waits until the client has it. */
    private static void requireFlip(ScreenFrames frames, long flip, boolean powered) {
        frames.scene
                .world
                .getServer()
                .runOnServer(server -> {
                    var machine = frames.machine(server);
                    require(
                            machine.powerFlipGameTime() == flip && machine.isPowered() == powered,
                            "The server's flip is at "
                                    + machine.powerFlipGameTime()
                                    + ", not "
                                    + flip);
                    require(
                            machine.getBlockState().getValue(MachineBlock.ANIMATED),
                            "The renderer must draw the flip at tick " + flip);
                });
        frames.awaitFlip(powered, flip);
    }

    /**
     * Runs the frozen server through a power window and requires {@code ANIMATED} at each tick of
     * it; at its end only a Sequencer that works or is dark keeps it.
     */
    private static void requireWindow(ScreenFrames frames, long flip, int window, boolean busy) {
        for (int age = 1; age <= window; age++) {
            frames.step(1);
            int tick = age;
            boolean expected = busy || age < window;
            frames.scene
                    .world
                    .getServer()
                    .runOnServer(server -> {
                        var machine = frames.machine(server);
                        require(
                                server.overworld().getGameTime() - flip == tick,
                                "The window lost its count at tick " + tick);
                        require(
                                machine.getBlockState().getValue(MachineBlock.ANIMATED) == expected,
                                "ANIMATED is " + !expected + " at tick " + tick + " of " + window);
                    });
        }
        boolean animated = busy;
        frames.scene.context.waitFor(
                client ->
                        client.level.getBlockEntity(MASTER) instanceof SequencerBlockEntity m
                                && m.getBlockState().getValue(MachineBlock.ANIMATED) == animated,
                SYNC_TIMEOUT_TICKS);
    }
}
