package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import com.geckolib.constant.dataticket.DataTicket;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.client.machine.ScreenState;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.machine.MachineBlock;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.machine.rule.RunClock;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.sequencer.rule.ScreenTimes;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Frames of one machine's screens at set game times, for the F1.2 screen playtests (P5, P6, P8,
 * P9). GameTest thread only: each method schedules its own work on the client or the server.
 *
 * <p>A frozen world draws every frame at the partial tick 1.0, so a frame at the client game time
 * {@code t} shows the end of tick {@code t + 1}. {@link #frame} sets the client clock and reads the
 * machine's {@link ScreenState} through the same render-state extraction that the frame uses; the
 * picture that follows draws the same moment. The picture ages below are the D518 times of {@code
 * ScreenSqueeze} and {@link ScreenTimes}, in ticks after the power flip.
 */
final class ScreenFrames {
    /** The partial tick of every frame of a frozen world. */
    static final float FROZEN_PARTIAL_TICK = 1.0F;

    /** D518 {@code CLOSE}, 0.35 s: the picture has closed to a line. */
    static final int LINE_AGE = 7;

    /** D518 {@code NARROW_AT} + {@code NARROW}, 0.6 s: the line has closed to a dot. */
    static final int DOT_AGE = 12;

    /** D518 turn-off, 0.7 s: the dot has faded and the glass is black. */
    static final int BLACK_AGE = ScreenTimes.TURN_OFF;

    /** 0.1 s, inside D518 {@code WIDEN} (0.35 s) and before {@code OPEN_AT} (0.25 s). */
    static final int OPENING_AGE = 2;

    /** D518 power-up, 0.75 s: the whole picture is open and the meters start to load. */
    static final int OPEN_AGE = ScreenTimes.POWER_UP;

    /** A quarter of the D518 meter load (1.2 s) after the picture opened: about 61 % loaded. */
    static final int LOADING_AGE = ScreenTimes.POWER_UP + ScreenTimes.METER_LOAD / 4;

    /** The end of the D518 meter load: each meter shows its value. */
    static final int LOADED_AGE = ScreenTimes.POWER_UP + ScreenTimes.METER_LOAD;

    /** The share of a run, in percent, at the first picture of work. */
    static final int FIRST_WORK_PERCENT = 40;

    /**
     * The share of a run, in percent, at the second picture of work: 30 points later, about 4 of
     * the Sequencer bar's 13 pixels and 2 of the Processor meter's 8.
     */
    static final int SECOND_WORK_PERCENT = 70;

    /**
     * The frames drawn tick by tick before a picture of work, as a running game draws them: they
     * cover the 0.5 s ease of a level meter (the Processor's columns step every 10 ticks).
     */
    static final int LEAD_IN_TICKS = 20;

    /** The largest difference of a share (0 to 1) from its expected value. */
    static final double TOLERANCE = 1.0E-3;

    /** The two times of day of every still picture. */
    static final List<String> DAYLIGHTS = List.of("noon", "midnight");

    private static final DataTicket<ScreenState> SCREEN_STATE =
            DataTicket.create("projectnublar_machine_screen_state", ScreenState.class);
    private static final int SYNC_TIMEOUT_TICKS = 80;
    private static final int STEP_TIMEOUT_TICKS = 80;
    private static final int SETTLE_TICKS = 2;

    final ProcessorScene scene;
    final BlockPos master;

    /** Requires the machine's screens in the camera's view. Client thread. */
    private final Consumer<Minecraft> requireInView;

    ScreenFrames(ProcessorScene scene, BlockPos master, Consumer<Minecraft> requireInView) {
        this.scene = scene;
        this.master = master;
        this.requireInView = requireInView;
    }

    /**
     * Puts the camera at a place, looking at a point, and narrows the field of view until the
     * restore, so that the screens fill the picture. The game's field of view is 30 to 110 degrees.
     */
    Restore closeUp(Vec3 eye, Vec3 target, int fovDegrees) {
        int before = this.scene.context.computeOnClient(client -> client.options.fov().get());
        this.scene.context.runOnClient(client -> client.options.fov().set(fovDegrees));
        this.scene.scene.view(eye.x, eye.y, eye.z, target.x, target.y, target.z);
        this.scene.context.waitTicks(SETTLE_TICKS);
        this.scene.context.runOnClient(client ->
                require(
                        client.options.fov().get() == fovDegrees,
                        "The field of view is "
                                + client.options.fov().get()
                                + ", not "
                                + fovDegrees));
        return () -> this.scene.context.runOnClient(client -> client.options.fov().set(before));
    }

    /**
     * Stops the world's ticks until the restore. The restore first puts the client clock back on
     * the server's, then lets the world tick again.
     */
    Restore freeze() {
        Restore ticks = this.scene.frozenTicks();
        this.scene.world.getConnection().waitForClientboundPackets();
        this.scene.context.waitFor(client ->
                client.level.tickRateManager().isFrozen()
                        && client.getDeltaTracker().getGameTimeDeltaPartialTick(false)
                                == FROZEN_PARTIAL_TICK);
        return () -> {
            restoreClock();
            ticks.close();
        };
    }

    /** Puts the client clock back on the server's, after frames at set times. */
    void restoreClock() {
        long now = gameTime();
        this.scene.context.runOnClient(client -> client.level.setTimeFromServer(now));
    }

    /** Returns the server's game time. */
    long gameTime() {
        return this.scene
                .world
                .getServer()
                .computeOnServer(server -> server.overworld().getGameTime());
    }

    /** Runs whole ticks of the frozen world and waits for their packets. */
    void step(int ticks) {
        long before = gameTime();
        this.scene.command("tick step " + ticks);
        this.scene
                .world
                .getServer()
                .waitFor(
                        server -> server.overworld().getGameTime() >= before + ticks,
                        ticks + STEP_TIMEOUT_TICKS);
        long after = gameTime();
        require(
                after == before + ticks,
                "The server ran " + (after - before) + " ticks instead of " + ticks);
        this.scene.world.getConnection().waitForClientboundPackets();
    }

    /**
     * Runs the frozen world one tick at a time until the server's machine passes the check, and
     * returns the game time of that tick.
     *
     * @throws IllegalStateException when the check does not pass within {@code maxTicks}
     */
    long stepUntil(Predicate<MachineBlockEntity> done, int maxTicks, String what) {
        for (int tick = 0; tick < maxTicks; tick++) {
            step(1);
            boolean passed =
                    this.scene
                            .world
                            .getServer()
                            .computeOnServer(server -> done.test(machine(server)));
            if (passed) {
                return gameTime();
            }
        }
        throw new IllegalStateException(what + " did not happen within " + maxTicks + " ticks");
    }

    /** Returns the server's machine at the master cell. Server thread only. */
    MachineBlockEntity machine(MinecraftServer server) {
        return machine(server.overworld(), this.master);
    }

    static MachineBlockEntity machine(BlockGetter level, BlockPos master) {
        require(
                level.getBlockEntity(master) instanceof MachineBlockEntity,
                "Missing the machine at " + master);
        return (MachineBlockEntity) level.getBlockEntity(master);
    }

    /**
     * Takes the supply away on the server: no Creative Generator east of the master and an empty
     * buffer. Run {@link #stepUntil} next.
     */
    void cutPower() {
        this.scene
                .world
                .getServer()
                .runOnServer(server -> {
                    server.overworld()
                            .setBlockAndUpdate(this.master.east(), Blocks.AIR.defaultBlockState());
                    machine(server).getEnergyStorage().setEnergy(0);
                });
    }

    /** Gives the supply back on the server: the Creative Generator and a full buffer. */
    void returnPower() {
        this.scene
                .world
                .getServer()
                .runOnServer(server -> {
                    server.overworld()
                            .setBlockAndUpdate(
                                    this.master.east(),
                                    BlockInit.CREATIVE_GENERATOR.get().defaultBlockState());
                    ProcessorScene.charge(machine(server));
                });
    }

    /**
     * Waits in a ticking world until the client's machine is past the power-up meter load of its
     * last flip ({@link #LOADED_AGE}), so a meter shows its whole value. A machine with no flip has
     * no load.
     */
    void awaitMetersLoaded() {
        this.scene.context.waitFor(
                client -> {
                    MachineBlockEntity machine = machine(client.level, this.master);
                    long flip = machine.powerFlipGameTime();
                    return flip < 0 || client.level.getGameTime() - flip > LOADED_AGE;
                },
                LOADED_AGE + SYNC_TIMEOUT_TICKS);
    }

    /** Waits until the client's machine has the server's powered flag, flip time and renderer. */
    void awaitFlip(boolean powered, long flip) {
        this.scene.context.waitFor(
                client ->
                        client.level.getBlockEntity(this.master) instanceof MachineBlockEntity m
                                && m.isPowered() == powered
                                && m.powerFlipGameTime() == flip
                                && m.getBlockState().getValue(MachineBlock.ANIMATED),
                SYNC_TIMEOUT_TICKS);
    }

    /** Returns the game time at which a run of this clock reaches a share, in percent. */
    static long runTime(RunClock clock, int percent) {
        long start = clock.edgeGameTime() - clock.ticksAtEdge();
        return start + (long) clock.runTimeTicks() * percent / 100;
    }

    /**
     * Requires that the frozen client clock is far enough before a picture time for its lead-in.
     */
    void requireBefore(long gameTime, String picture) {
        long now = this.scene.context.computeOnClient(client -> client.level.getGameTime());
        require(
                now + LEAD_IN_TICKS <= gameTime,
                "The clock is at "
                        + now
                        + ", too late for the lead-in of "
                        + picture
                        + " at "
                        + gameTime);
    }

    /** Returns the client game time of the frozen frame that shows this age after a flip. */
    static long frameTime(long flip, int ageTicks) {
        return flip + ageTicks - 1;
    }

    /**
     * Sets the client clock of the frozen world and reads the frame that it draws.
     *
     * @throws IllegalStateException when the renderer does not draw the machine
     */
    <T> T frame(long gameTime, BiFunction<MachineBlockEntity, ScreenState, T> reading) {
        return this.scene.context.computeOnClient(client -> {
            client.level.setTimeFromServer(gameTime);
            return read(client, FROZEN_PARTIAL_TICK, reading);
        });
    }

    /**
     * Reads the frozen frames of the {@link #LEAD_IN_TICKS} client game times before {@code to},
     * one tick apart, as a running game draws them, and returns the readings in order. The clock
     * must not be past the first of them.
     */
    <T> List<T> leadIn(long to, BiFunction<MachineBlockEntity, ScreenState, T> reading) {
        return frames(to - LEAD_IN_TICKS, to, reading);
    }

    /** Reads the frozen frames from {@code from} up to {@code to}, one tick apart, in order. */
    <T> List<T> frames(long from, long to, BiFunction<MachineBlockEntity, ScreenState, T> reading) {
        List<T> readings = new ArrayList<>();
        for (long time = from; time < to; time++) {
            readings.add(frame(time, reading));
        }
        return readings;
    }

    /** Reads the frame of a ticking world at the clock and the partial tick that it has now. */
    <T> T live(BiFunction<MachineBlockEntity, ScreenState, T> reading) {
        return this.scene.context.computeOnClient(client ->
                read(client, client.getDeltaTracker().getGameTimeDeltaPartialTick(false), reading));
    }

    private <T> T read(
            Minecraft client,
            float partialTick,
            BiFunction<MachineBlockEntity, ScreenState, T> reading) {
        MachineBlockEntity machine = machine(client.level, this.master);
        require(
                machine.getBlockState().getValue(MachineBlock.ANIMATED),
                "The renderer does not draw the machine at " + this.master);
        var state =
                client.getBlockEntityRenderDispatcher()
                        .tryExtractRenderState(machine, partialTick, null, true);
        ScreenState screens = state == null ? null : state.getGeckolibData(SCREEN_STATE);
        require(screens != null, "The renderer gave no screen state at " + this.master);
        return reading.apply(machine, screens);
    }

    /** Saves the picture of the frozen frame at this client game time. */
    void capture(String name, long gameTime) {
        this.scene.context.runOnClient(client -> {
            require(
                    client.level.getGameTime() == gameTime,
                    "The client clock is at "
                            + client.level.getGameTime()
                            + ", not "
                            + gameTime
                            + ", for "
                            + name);
            requireView(client, name);
        });
        this.scene.capture(name);
        // No clock check after the picture: the server's time packet, which it sends every 20
        // ticks also while frozen, may set the clock back while the picture is read back.
        this.scene.context.runOnClient(client -> requireView(client, name));
    }

    private void requireView(Minecraft client, String name) {
        require(client.gui.screen() == null, "A screen covers " + name);
        this.requireInView.accept(client);
    }

    /** Sets the time of day in a ticking world and waits until the server's sky has it. */
    void daylight(String time) {
        this.scene.command("time set " + time);
        boolean night = "midnight".equals(time);
        this.scene.world.getServer().waitFor(server -> server.overworld().isDarkOutside() == night);
        this.scene.world.getConnection().waitForClientboundPackets();
        this.scene.world.getConnection().waitForChunksRender();
        this.scene.context.waitTicks(SETTLE_TICKS);
    }

    /**
     * Saves one picture of a still state of a ticking world at noon and one at midnight, named
     * {@code <name>_noon} and {@code <name>_midnight}.
     */
    void captureStill(String name) {
        for (String time : DAYLIGHTS) {
            daylight(time);
            this.scene.context.runOnClient(client -> requireView(client, name));
            this.scene.capture(name + "_" + time);
        }
    }

    /**
     * Saves the three pictures of a power cut at {@link #LINE_AGE}, {@link #DOT_AGE} and {@link
     * #BLACK_AGE}, named {@code <prefix>_line}, {@code _dot} and {@code _black}, after a check of
     * each frame's screen state.
     */
    void captureTurnOff(String prefix, long flip) {
        long line = frameTime(flip, LINE_AGE);
        frame(
                line,
                (machine, screens) -> {
                    require(
                            !machine.isPowered()
                                    && screens.height() < TOLERANCE
                                    && screens.width() > TOLERANCE
                                    && screens.width() < 1 - TOLERANCE
                                    && screens.pictureLight() > TOLERANCE,
                            prefix
                                    + ": expected a lit line at tick "
                                    + LINE_AGE
                                    + ", found "
                                    + describe(screens));
                    return null;
                });
        capture(prefix + "_line", line);

        long dot = frameTime(flip, DOT_AGE);
        frame(
                dot,
                (machine, screens) -> {
                    require(
                            screens.height() < TOLERANCE
                                    && screens.width() < TOLERANCE
                                    && screens.pictureLight() > TOLERANCE,
                            prefix
                                    + ": expected a lit dot at tick "
                                    + DOT_AGE
                                    + ", found "
                                    + describe(screens));
                    return null;
                });
        capture(prefix + "_dot", dot);

        long black = frameTime(flip, BLACK_AGE);
        frame(
                black,
                (machine, screens) -> {
                    require(
                            screens.pictureLight() < TOLERANCE
                                    && screens.housingLight() < TOLERANCE,
                            prefix
                                    + ": expected black glass and a dark housing at tick "
                                    + BLACK_AGE
                                    + ", found "
                                    + describe(screens));
                    return null;
                });
        capture(prefix + "_black", black);
    }

    /**
     * Saves the pictures of a power-up: {@code <prefix>_opening} at {@link #OPENING_AGE}, {@code
     * _open} at {@link #OPEN_AGE} with every meter empty, and, when a meter has a value to load,
     * {@code _loading} at {@link #LOADING_AGE} and {@code _loaded} at {@link #LOADED_AGE}.
     *
     * @param meters the meters of the machine's screen state and the value each one loads to
     * @param loads whether the meters have a value to load; then at least one must
     */
    void captureTurnOn(String prefix, long flip, List<Meter> meters, boolean loads) {
        long opening = frameTime(flip, OPENING_AGE);
        frame(
                opening,
                (machine, screens) -> {
                    require(
                            machine.isPowered()
                                    && screens.height() < TOLERANCE
                                    && screens.width() > TOLERANCE
                                    && screens.width() < 1 - TOLERANCE
                                    && screens.pictureLight() > TOLERANCE,
                            prefix
                                    + ": expected a dot that opens at tick "
                                    + OPENING_AGE
                                    + ", found "
                                    + describe(screens));
                    return null;
                });
        capture(prefix + "_opening", opening);

        long open = frameTime(flip, OPEN_AGE);
        frame(
                open,
                (machine, screens) -> {
                    require(
                            screens.height() > 1 - TOLERANCE && screens.width() > 1 - TOLERANCE,
                            prefix
                                    + ": expected the whole picture at tick "
                                    + OPEN_AGE
                                    + ", found "
                                    + describe(screens));
                    for (Meter meter : meters) {
                        require(
                                screens.fill(meter.index()) < TOLERANCE,
                                prefix
                                        + ": the "
                                        + meter.name()
                                        + " meter is not empty at tick "
                                        + OPEN_AGE
                                        + ": "
                                        + screens.fill(meter.index()));
                    }
                    return null;
                });
        capture(prefix + "_open", open);
        if (!loads) {
            return;
        }

        long loading = frameTime(flip, LOADING_AGE);
        frame(
                loading,
                (machine, screens) -> {
                    int partly = 0;
                    for (Meter meter : meters) {
                        double target = meter.target().at(machine, loading);
                        double fill = screens.fill(meter.index());
                        require(
                                fill <= target + TOLERANCE,
                                prefix
                                        + ": the "
                                        + meter.name()
                                        + " meter passed its value "
                                        + target);
                        if (target > TOLERANCE && fill > TOLERANCE && fill < target - TOLERANCE) {
                            partly++;
                        }
                    }
                    require(
                            partly > 0,
                            prefix + ": no meter is part loaded at tick " + LOADING_AGE);
                    return null;
                });
        capture(prefix + "_loading", loading);

        long loaded = frameTime(flip, LOADED_AGE);
        frame(
                loaded,
                (machine, screens) -> {
                    for (Meter meter : meters) {
                        double target = meter.target().at(machine, loaded);
                        double fill = screens.fill(meter.index());
                        require(
                                Math.abs(fill - target) < TOLERANCE,
                                prefix
                                        + ": the "
                                        + meter.name()
                                        + " meter shows "
                                        + fill
                                        + ", not "
                                        + target
                                        + " at tick "
                                        + LOADED_AGE);
                    }
                    return null;
                });
        capture(prefix + "_loaded", loaded);
    }

    static String describe(ScreenState screens) {
        return "height "
                + screens.height()
                + ", width "
                + screens.width()
                + ", light "
                + screens.pictureLight()
                + ", housing "
                + screens.housingLight();
    }

    /** The value that a meter shows at a game time of the client's machine. */
    @FunctionalInterface
    interface Target {
        double at(MachineBlockEntity machine, long gameTime);
    }

    /**
     * A meter of a machine's screen state.
     *
     * @param name the meter's name in a failure
     * @param index the meter's index in the machine's screen state
     * @param target the value that it shows once loaded
     */
    record Meter(String name, int index, Target target) {}
}
