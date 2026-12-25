package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.block.entity.SequencerMachine.SEQUENCE_TASK;
import static net.dumbcode.projectnublar.block.entity.SequencerMachine.SLOT_DNA_INPUT;
import static net.dumbcode.projectnublar.block.entity.SequencerMachine.SYNTHESIS_TASK;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;
import static net.dumbcode.projectnublar.clientgametest.ScreenFrames.TOLERANCE;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.client.machine.ScreenState;
import net.dumbcode.projectnublar.client.sequencer.screens.MeterLook;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.MachineScreenClientGameTest.GuiProbe;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.machine.MachineBlock;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.machine.rule.RunClock;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * F1.2 P5. The two screens of one Sequencer (the monitor on top and the small screen below it) in
 * each state, seen close from the front at noon and at midnight, with the hover box and the status
 * panel hidden. A Creative Generator stands east of the machine while it has power.
 *
 * <p>Code checks per state, on the server and the client: the powered, working and dark flags, both
 * run clocks and the master's {@code ANIMATED}; where the renderer draws, its screen state (picture
 * height and width, pulse, meter fills). The meter order of {@code SequencerScreenState} is left
 * column (sequencing), right column (synthesis), monitor bar. Synthesis stays off, so the right
 * column stays empty in every state.
 *
 * <ul>
 *   <li>Idle with power: lit and still, drawn by the idle block model ({@code ANIMATED} false,
 *       {@code POWERED} true), no clock runs and no progress is held.
 *   <li>Idle, renderer: the screen of the machine is open (hidden on this client only), so the
 *       renderer draws it: whole picture, full still glow, all three meters empty.
 *   <li>Working, at two set times of one run: at 40 % and at 70 % of the run's time ({@link
 *       ScreenFrames#FIRST_WORK_PERCENT}, {@link ScreenFrames#SECOND_WORK_PERCENT}), in a frozen
 *       world, each after the frames of the {@link ScreenFrames#LEAD_IN_TICKS} ticks before it. The
 *       left meter equals the sequencing clock's progress; the monitor bar is within 2 points of
 *       the hover box's "Working NN %"; the second bar covers more whole pixels of the 13.
 *   <li>Stopped partway: the sample was taken out at half the run with power. The clock is stopped
 *       with its progress; the left meter and the monitor bar show that progress, and the glow is
 *       still. {@code ANIMATED} stays true.
 *   <li>No power: no generator and an empty buffer. Not dark (no job asks for power), not {@code
 *       ANIMATED}, {@code POWERED} false: the unlit idle block model draws it.
 * </ul>
 *
 * <p>Pictures ({@code _noon} and {@code _midnight} of each, also used by the art check P7). A close
 * view at a field of view of 35 degrees: the monitor (13 x 8 texture pixels of glass) above the
 * small screen (7 x 3) fill most of the picture's height; the camera does not move between
 * pictures. The monitor's bottom row is its bar (D518, {@code MeterLook}): from the left a green
 * fill of the run's share (the first two pixels a darker green), a one-pixel gap, the grey track,
 * and at the right end a one-pixel green stop mark that shows in every state with power:
 *
 * <ul>
 *   <li>{@code f12_p5_idle}: the monitor shows its first rows of blue readout on dark paper and an
 *       empty bar (grey track and the green stop mark only); the small screen shows the blue marks
 *       at its left and two empty grey columns. The lamps and screens shine at night.
 *   <li>{@code f12_p5_idle_renderer}: the cabinet door at the front stands open (the screen is
 *       open). Both screens look exactly as in {@code f12_p5_idle} of the same time of day: the
 *       same readout rows, empty meters and blue marks.
 *   <li>{@code f12_p5_working_t1}: the monitor's readout rows differ from the idle ones; its bar is
 *       green from the left over about 5 of its 13 pixels, then the gap, the track and the stop
 *       mark; the small screen shows a ring of light in place of the marks and its left column is
 *       green over about 1 of its 3 pixels.
 *   <li>{@code f12_p5_working_t2}: as t1, with other readout rows, the bar green over about 9 of 13
 *       pixels and the left column over about 2 of 3.
 *   <li>{@code f12_p5_working_darkness_noon}: the working Sequencer at noon while the player has
 *       the Darkness effect (Task 12 review note: paper and bar dim under Darkness as vanilla sign
 *       text does). The world is dark; the readout, bar and ring still show.
 *   <li>{@code f12_p5_stopped}: no ring (the blue marks are back), the readout still; the bar is
 *       green over about 6 or 7 of 13 pixels and the left column over about half of its 3.
 *   <li>{@code f12_p5_no_power}: both screens are black glass; no lamp shines; the housing is only
 *       a little darker than with power.
 *   <li>{@code f114_helix_no_sample}: the open screen of the stopped machine on its Sequence tab.
 *       The machine keeps half a run, but the sample slot is empty, so the DNA helix at the bottom
 *       is dark along its whole length, with no light, glow or read head (P20).
 *   <li>{@code f114_helix_sample}: the same with the sample back in its slot: the left half of the
 *       helix or a little more is lit.
 * </ul>
 */
public final class SequencerScreensClientGameTest implements FabricClientGameTest {
    private static final BlockPos MASTER = Fixture.MASTER;

    /** The meter indexes of {@code SequencerScreenState}: left, right column and monitor bar. */
    private static final int LEFT = 0;

    private static final int RIGHT = 1;
    private static final int MONITOR = 2;

    private static final double PERCENT = 100.0;

    /** The hover box rounds down at the tick, the meter reads the frame's end: within 2 points. */
    private static final double HOVER_POINTS = 2.0;

    /** Ticks for the pulse (0.3 s), the meters (0.5 s) and a door swing (10 ticks) to settle. */
    private static final int SETTLE_TICKS = 20;

    /** The Darkness effect takes about a second to darken the view. */
    private static final int DARKNESS_TICKS = 40;

    private static final int SYNC_TIMEOUT_TICKS = 80;

    /** The lit part of the helix on the Sequence tab: the page draws the dark one. */
    private static final Identifier HELIX = Constants.modLoc("textures/gui/dna_spiral.png");

    /** The field of view of the close pictures: about 2.2 times larger than the default 70. */
    private static final int CLOSE_UP_FOV = 35;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            ProcessorScene scene = new ProcessorScene(context, world);
            ScreenFrames frames = frames(scene);
            world.getServer()
                    .runOnServer(server ->
                            MachineChainClientGameTest.placeSequencer(server.overworld(), MASTER));
            Fixture.waitForMachine(context, MASTER, BlockInit.SEQUENCER.block().get());
            try (Restore _ = scene.hideReadouts();
                    Restore _ = closeUp(frames)) {
                waitForIdleModel(frames, true);
                frames.captureStill("f12_p5_idle");
                showIdleRenderer(scene, frames);
                showWork(scene, frames);
                showStopped(scene, frames);
                showHelix(scene);
                showNoPower(frames);
            }
        }
    }

    /**
     * Returns the frames of the Sequencer at {@link #MASTER}. Its screens are in the cell south of
     * the master, which every picture has in view.
     */
    static ScreenFrames frames(ProcessorScene scene) {
        return new ScreenFrames(
                scene,
                MASTER,
                client -> GeneratorLookClientGameTest.requireInView(client, MASTER.south()));
    }

    /**
     * Looks at the middle of the two screens (the monitor above the small screen, both east of the
     * door) from 3 blocks in front, with a field of view of {@value #CLOSE_UP_FOV} degrees, so the
     * two screens fill most of the picture's height.
     */
    static Restore closeUp(ScreenFrames frames) {
        return frames.closeUp(new Vec3(4.0, -59.2, -1.8), new Vec3(4.55, -59.4, 1.2), CLOSE_UP_FOV);
    }

    /**
     * Waits until the server and the client show the idle Sequencer drawn by its block model with
     * this power look, no clock runs and no progress is held.
     */
    static void waitForIdleModel(ScreenFrames frames, boolean powered) {
        frames.scene.world.getServer().waitFor(server -> isIdleModel(server.overworld(), powered));
        frames.scene.context.waitFor(
                client -> isIdleModel(client.level, powered), SYNC_TIMEOUT_TICKS);
        frames.scene.world.getConnection().waitForChunksRender();
    }

    private static boolean isIdleModel(BlockGetter level, boolean powered) {
        return level.getBlockEntity(MASTER) instanceof SequencerBlockEntity machine
                && !machine.getBlockState().getValue(MachineBlock.ANIMATED)
                && machine.getBlockState().getValue(MachineBlock.POWERED) == powered
                && machine.isPowered() == powered
                && !machine.isActive()
                && !machine.isDark()
                && !machine.clock(SEQUENCE_TASK).running()
                && !machine.clock(SYNTHESIS_TASK).running();
    }

    private static void showIdleRenderer(ProcessorScene scene, ScreenFrames frames) {
        Fixture fixture = scene.scene.machines;
        SequencerFaultChipClientGameTest.open(fixture);
        Screen open = scene.context.computeOnClient(SequencerFaultChipClientGameTest::screen);
        // Hide the screen on this client only: the open menu keeps the renderer drawing.
        scene.context.runOnClient(client -> client.gui.setScreen(null));
        try {
            scene.context.waitFor(
                    client ->
                            client.level.getBlockEntity(MASTER) instanceof SequencerBlockEntity m
                                    && m.screenOpen()
                                    && m.getBlockState().getValue(MachineBlock.ANIMATED),
                    SYNC_TIMEOUT_TICKS);
            scene.context.waitTicks(SETTLE_TICKS);
            frames.live((machine, screens) -> {
                require(
                        machine.isPowered() && !machine.isActive() && !machine.isDark(),
                        "The open Sequencer must be idle with power");
                requireOpenPicture(screens, "the idle renderer");
                require(
                        screens.glowBrightness() == 1 && screens.housingLight() == 1,
                        "The idle renderer's glow is not full and still: "
                                + screens.glowBrightness());
                for (int meter = LEFT; meter <= MONITOR; meter++) {
                    require(
                            screens.fill(meter) == 0,
                            "Meter "
                                    + meter
                                    + " of the idle renderer shows "
                                    + screens.fill(meter));
                }
                return null;
            });
            frames.captureStill("f12_p5_idle_renderer");
        } finally {
            scene.context.runOnClient(client -> open.onClose());
            fixture.sync();
        }
        scene.context.waitFor(
                client ->
                        client.level.getBlockEntity(MASTER) instanceof SequencerBlockEntity m
                                && !m.screenOpen(),
                SYNC_TIMEOUT_TICKS);
    }

    private static void showWork(ProcessorScene scene, ScreenFrames frames) {
        world(scene)
                .runOnServer(server ->
                        SequencerMachine.DEFINITION.rig().accept(sequencer(server.overworld())));
        scene.context.waitFor(
                client ->
                        client.level.getBlockEntity(MASTER) instanceof SequencerBlockEntity m
                                && m.isActive()
                                && m.clock(SEQUENCE_TASK).running()
                                && m.getBlockState().getValue(MachineBlock.ANIMATED),
                SYNC_TIMEOUT_TICKS);
        RunClock clock =
                scene.context.computeOnClient(
                        client -> sequencer(client.level).clock(SEQUENCE_TASK));
        long first = ScreenFrames.runTime(clock, ScreenFrames.FIRST_WORK_PERCENT);
        long second = ScreenFrames.runTime(clock, ScreenFrames.SECOND_WORK_PERCENT);
        for (String time : ScreenFrames.DAYLIGHTS) {
            frames.daylight(time);
            try (Restore _ = frames.freeze()) {
                frames.requireBefore(first, "f12_p5_working_t1_" + time);
                double fill = captureWork(frames, first, "f12_p5_working_t1_" + time);
                double later = captureWork(frames, second, "f12_p5_working_t2_" + time);
                require(
                        (int) (later * MeterLook.MONITOR_PIXELS)
                                > (int) (fill * MeterLook.MONITOR_PIXELS),
                        "The bar did not grow by a pixel from " + fill + " to " + later);
            }
        }
        // After both pairs, so the run has not reached the first picture time before the freeze.
        frames.daylight("noon");
        showDarkness(scene);
    }

    /** Checks the working frame at a game time, saves its picture and returns the left fill. */
    private static double captureWork(ScreenFrames frames, long gameTime, String picture) {
        frames.leadIn(gameTime, (machine, screens) -> null);
        double fill =
                frames.frame(
                        gameTime,
                        (machine, screens) -> {
                            require(
                                    machine.isPowered() && machine.isActive() && !machine.isDark(),
                                    picture + ": the Sequencer must work with power");
                            requireOpenPicture(screens, picture);
                            double progress =
                                    machine.progressFraction(
                                            SEQUENCE_TASK,
                                            gameTime,
                                            ScreenFrames.FROZEN_PARTIAL_TICK);
                            require(
                                    Math.abs(screens.fill(LEFT) - progress) < TOLERANCE
                                            && progress > 0
                                            && progress < 1,
                                    picture
                                            + ": the left meter shows "
                                            + screens.fill(LEFT)
                                            + ", the run is at "
                                            + progress);
                            int working = workingPercent(machine, gameTime);
                            double bar = screens.fill(MONITOR) * PERCENT;
                            require(
                                    bar >= working - TOLERANCE && bar - working < HOVER_POINTS,
                                    picture
                                            + ": the monitor bar shows "
                                            + bar
                                            + " %, the hover box "
                                            + working
                                            + " %");
                            require(
                                    screens.fill(RIGHT) == 0,
                                    picture
                                            + ": synthesis is off, its column shows "
                                            + screens.fill(RIGHT));
                            return screens.fill(LEFT);
                        });
        frames.capture(picture, gameTime);
        return fill;
    }

    /** Returns the percent of the hover box's "Working NN %" line at a game time. */
    private static int workingPercent(MachineBlockEntity machine, long gameTime) {
        List<Component> lines = new ArrayList<>();
        machine.addHoverLines(lines::add, gameTime);
        for (Component line : lines) {
            if (line.getContents() instanceof TranslatableContents words
                    && MachineBlockEntity.WORKING_KEY.equals(words.getKey())
                    && words.getArgs().length == 1
                    && words.getArgs()[0] instanceof Integer percent) {
                return percent;
            }
        }
        throw new IllegalStateException("The hover box has no working line: " + lines);
    }

    private static void showDarkness(ProcessorScene scene) {
        scene.command("effect give @p minecraft:darkness 30 0 true");
        scene.context.waitFor(client -> client.player.hasEffect(MobEffects.DARKNESS));
        scene.context.waitTicks(DARKNESS_TICKS);
        scene.context.runOnClient(client -> {
            require(client.player.hasEffect(MobEffects.DARKNESS), "The Darkness effect ended");
            require(
                    sequencer(client.level).isActive()
                            && sequencer(client.level)
                                    .getBlockState()
                                    .getValue(MachineBlock.ANIMATED),
                    "The Sequencer must work under the Darkness picture");
            GeneratorLookClientGameTest.requireInView(client, MASTER.south());
        });
        scene.capture("f12_p5_working_darkness_noon");
        scene.command("effect clear @p minecraft:darkness");
        scene.context.waitFor(client -> !client.player.hasEffect(MobEffects.DARKNESS));
    }

    private static void showStopped(ProcessorScene scene, ScreenFrames frames) {
        int half =
                scene.context.computeOnClient(
                        client -> sequencer(client.level).clock(SEQUENCE_TASK).runTimeTicks() / 2);
        world(scene)
                .waitFor(
                        server ->
                                sequencer(server.overworld())
                                                .tasks()
                                                .get(SEQUENCE_TASK)
                                                .progressTicks()
                                        >= half,
                        half + SYNC_TIMEOUT_TICKS);
        int held =
                world(scene)
                        .computeOnServer(server -> {
                            SequencerBlockEntity machine = sequencer(server.overworld());
                            machine.setItem(SLOT_DNA_INPUT, ItemStack.EMPTY);
                            return machine.tasks().get(SEQUENCE_TASK).progressTicks();
                        });
        world(scene)
                .waitFor(server -> {
                    SequencerBlockEntity machine = sequencer(server.overworld());
                    return !machine.isActive()
                            && machine.isPowered()
                            && machine.tasks().get(SEQUENCE_TASK).progressTicks() >= held;
                });
        int kept =
                world(scene)
                        .computeOnServer(server ->
                                sequencer(server.overworld())
                                        .tasks()
                                        .get(SEQUENCE_TASK)
                                        .progressTicks());
        require(kept > 0, "The stopped job kept no progress");
        scene.context.waitFor(
                client -> {
                    if (!(client.level.getBlockEntity(MASTER) instanceof SequencerBlockEntity m)) {
                        return false;
                    }
                    RunClock clock = m.clock(SEQUENCE_TASK);
                    return !m.isActive()
                            && m.isPowered()
                            && !m.isDark()
                            && !clock.running()
                            && clock.ticksAtEdge() == kept
                            && m.getBlockState().getValue(MachineBlock.ANIMATED);
                },
                SYNC_TIMEOUT_TICKS);
        scene.context.waitTicks(SETTLE_TICKS);
        frames.live((machine, screens) -> {
            RunClock clock = machine.clock(SEQUENCE_TASK);
            double share = (double) kept / clock.runTimeTicks();
            requireOpenPicture(screens, "the stopped job");
            require(
                    Math.abs(screens.fill(LEFT) - share) < TOLERANCE
                            && Math.abs(screens.fill(MONITOR) - share) < TOLERANCE,
                    "The stopped job's meters show "
                            + screens.fill(LEFT)
                            + " and "
                            + screens.fill(MONITOR)
                            + ", not "
                            + share);
            require(screens.fill(RIGHT) == 0, "The synthesis column is not empty");
            require(screens.glowBrightness() == 1, "The stopped job's glow still pulses");
            return null;
        });
        world(scene)
                .runOnServer(server ->
                        require(
                                sequencer(server.overworld())
                                        .getBlockState()
                                        .getValue(MachineBlock.ANIMATED),
                                "A held job must keep the renderer"));
        frames.captureStill("f12_p5_stopped");
    }

    /**
     * P20: the helix of the Sequence tab without a sample and with it. The stopped machine holds
     * progress in both, so only the missing sample can make the helix dark.
     */
    private static void showHelix(ProcessorScene scene) {
        Fixture fixture = scene.scene.machines;
        SequencerFaultChipClientGameTest.open(fixture);
        scene.context.waitTicks(SETTLE_TICKS);
        scene.context.runOnClient(client -> {
            var menu = SequencerFaultChipClientGameTest.screen(client).getMenu();
            require(
                    menu.dnaInputDisplaySlot.isActive()
                            && menu.dnaInputSlot.getItem().isEmpty()
                            && sequencer(client.level).clock(SEQUENCE_TASK).ticksAtEdge() > 0,
                    "Expected the Sequence tab of a machine with progress and no sample");
            require(helix(client).isEmpty(), "The helix is lit with no sample");
            var state = SynthesisScene.frame(client);
            for (String light : List.of("helix_light", "helix_read_head")) {
                require(
                        !GuiProbe.hasSprite(
                                client, state, Constants.modLoc("sequencer/" + light)),
                        "The helix draws " + light + " with no sample");
            }
        });
        scene.capture("f114_helix_no_sample");
        world(scene)
                .runOnServer(server ->
                        sequencer(server.overworld())
                                .setItem(SLOT_DNA_INPUT, SequencerMachine.rigSample()));
        scene.context.waitFor(
                client ->
                        !SequencerFaultChipClientGameTest.screen(client)
                                        .getMenu()
                                        .dnaInputSlot
                                        .getItem()
                                        .isEmpty()
                                && !helix(client).isEmpty(),
                SYNC_TIMEOUT_TICKS);
        scene.capture("f114_helix_sample");
        world(scene)
                .runOnServer(server ->
                        sequencer(server.overworld()).setItem(SLOT_DNA_INPUT, ItemStack.EMPTY));
        scene.close();
    }

    /** Returns the lit part of the helix in a new frame of the open Sequencer screen. */
    private static List<BlitRenderState> helix(Minecraft client) {
        return SynthesisScene.textureBlits(client, SynthesisScene.frame(client), HELIX);
    }

    private static void showNoPower(ScreenFrames frames) {
        frames.scene
                .world
                .getServer()
                .runOnServer(server -> {
                    var level = server.overworld();
                    level.setBlockAndUpdate(MASTER.east(), Blocks.AIR.defaultBlockState());
                    sequencer(level).getEnergyStorage().setEnergy(0);
                });
        waitForNoPowerModel(frames);
        frames.captureStill("f12_p5_no_power");
    }

    private static void waitForNoPowerModel(ScreenFrames frames) {
        frames.scene.world.getServer().waitFor(server -> isUnlitModel(server.overworld()));
        frames.scene.context.waitFor(client -> isUnlitModel(client.level), SYNC_TIMEOUT_TICKS);
        frames.scene.world.getConnection().waitForChunksRender();
    }

    private static boolean isUnlitModel(BlockGetter level) {
        return level.getBlockEntity(MASTER) instanceof SequencerBlockEntity machine
                && !machine.getBlockState().getValue(MachineBlock.ANIMATED)
                && !machine.getBlockState().getValue(MachineBlock.POWERED)
                && !machine.isPowered()
                && !machine.isDark();
    }

    private static void requireOpenPicture(ScreenState screens, String what) {
        require(
                screens.height() > 1 - TOLERANCE && screens.width() > 1 - TOLERANCE,
                what + ": the picture is not whole: " + ScreenFrames.describe(screens));
    }

    private static TestServerContext world(ProcessorScene scene) {
        return scene.world.getServer();
    }

    static SequencerBlockEntity sequencer(BlockGetter level) {
        require(
                level.getBlockEntity(MASTER) instanceof SequencerBlockEntity,
                "Missing the Sequencer at " + MASTER);
        return (SequencerBlockEntity) level.getBlockEntity(MASTER);
    }
}
