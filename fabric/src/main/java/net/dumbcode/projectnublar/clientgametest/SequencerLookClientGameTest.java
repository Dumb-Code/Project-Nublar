package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import com.geckolib.constant.dataticket.DataTicket;
import java.util.List;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.client.machine.ScreenState;
import net.dumbcode.projectnublar.client.sequencer.SequencerScreenState;
import net.dumbcode.projectnublar.clientgametest.ClientGameTestScreenshots.Region;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.MachineScreenClientGameTest.GuiProbe;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.machine.MachineBlock;
import net.dumbcode.projectnublar.machine.rule.DoorSwing;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * F1.4 Task 7. The Sequencer's three looks, each at noon and at midnight, seen from the front.
 *
 * <p>{@code f14_t7_idle_unpowered_noon}, {@code _midnight}: an idle Sequencer with an empty buffer
 * and no generator, drawn by the unlit idle block model (the dark texture, no glow): the housing is
 * only a little darker than with power, and the lamps and the screens are off (D540). {@code
 * f14_t7_idle_powered_noon}, {@code _midnight}: the same Sequencer with a full buffer, drawn by the
 * lit idle block model (the texture and its glow faces). {@code f14_t7_working_noon}, {@code
 * _midnight}: the same Sequencer rigged and working beside a Creative Generator, drawn by the
 * renderer with its glow mask. The status panel shows above it in each picture.
 *
 * <p>{@code f14b_p04_sequencer_slot_glow}: the empty drive slot has a compact glow and the chip
 * asks for a drive. {@code f14b_p04_sequencer_dark}: the work has lost power, the lights and
 * screens are off, and the housing is only a little darker. The whole machine and the status panel
 * above it are in frame. {@code f14b_p12_door_tick_3} and {@code f14b_p12_door_tick_8}: the cabinet
 * door has swung partly open at tick 3 and is almost fully open at tick 8.
 */
public final class SequencerLookClientGameTest implements FabricClientGameTest {
    /** The master cell; the cells reach west, south and up, so the front faces north. */
    private static final BlockPos MASTER = new BlockPos(4, -60, 0);

    /** The camera command: in front of the Sequencer, looking at its middle. */
    private static final String FRONT_VIEW =
            "execute anchored eyes run tp @p 4.0 -60 -3.2 facing 4.0 -59.2 1.0";

    private static final String FRONT_VIEW_WITH_PANEL =
            "execute anchored eyes run tp @p 4.0 -60 -4.2 facing 4.0 -58.4 1.0";

    private static final int SLOT_GLOW_PIXELS = 37;
    private static final float ANGLE_TOLERANCE = 0.01F;
    private static final float FROZEN_PARTIAL_TICK = 1.0F;
    private static final DataTicket<ScreenState> SCREEN_STATE =
            DataTicket.create("projectnublar_machine_screen_state", ScreenState.class);

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = Fixture.createWorld(context)) {
            Fixture fixture = new Fixture(context, world);
            world.getServer()
                    .runOnServer(server -> {
                        MachineChainClientGameTest.placeSequencer(server.overworld(), MASTER);
                        // No generator and no charge: the idle Sequencer has no power.
                        server.overworld()
                                .setBlockAndUpdate(MASTER.east(), Blocks.AIR.defaultBlockState());
                        sequencer(server.overworld()).getEnergyStorage().setEnergy(0);
                    });
            Fixture.waitForMachine(context, MASTER, BlockInit.SEQUENCER.block().get());
            waitForIdleLook(fixture, false);
            captureNoonAndMidnight(fixture, "f14_t7_idle_unpowered");

            world.getServer()
                    .runOnServer(server -> {
                        SequencerBlockEntity sequencer = sequencer(server.overworld());
                        sequencer
                                .getEnergyStorage()
                                .setEnergy(sequencer.getEnergyStorage().getCapacity());
                    });
            waitForIdleLook(fixture, true);
            captureNoonAndMidnight(fixture, "f14_t7_idle_powered");
            checkGlowAndDoor(fixture);

            world.getServer()
                    .runOnServer(server -> {
                        server.overworld()
                                .setBlockAndUpdate(
                                        MASTER.east(),
                                        BlockInit.CREATIVE_GENERATOR.get().defaultBlockState());
                        SequencerBlockEntity sequencer = sequencer(server.overworld());
                        SequencerMachine.DEFINITION.rig().accept(sequencer);
                        sequencer.toggleSynth();
                    });
            Fixture.waitForMachine(context, MASTER.east(), BlockInit.CREATIVE_GENERATOR.get());
            context.waitFor(client -> {
                if (!(client.level.getBlockEntity(MASTER)
                        instanceof SequencerBlockEntity sequencer)) {
                    return false;
                }
                float doorAngle =
                        DoorSwing.angle(
                                sequencer.screenOpen(),
                                sequencer.screenFlipGameTime(),
                                sequencer.doorAngleAtFlip(),
                                client.level.getGameTime(),
                                0.0F);
                return !sequencer.screenOpen()
                        && doorAngle == DoorSwing.CLOSED_ANGLE
                        && sequencer.isActive()
                        && sequencer.isPowered()
                        && !sequencer.isDark()
                        && sequencer.getBlockState().getValue(MachineBlock.ANIMATED);
            });
            captureNoonAndMidnight(fixture, "f14_t7_working");
            checkPowerLoss(fixture);
        }
    }

    private static void checkGlowAndDoor(Fixture fixture) {
        ProcessorScene scene = new ProcessorScene(fixture.context, fixture.world);
        fixture.view(4.5, -60, -3.5, 0.7);
        SequencerFaultChipClientGameTest.open(fixture);
        long flip =
                fixture.world
                        .getServer()
                        .computeOnServer(server -> {
                            SequencerBlockEntity machine = sequencer(server.overworld());
                            require(
                                    machine.screenOpen()
                                            && machine.doorAngleAtFlip() == DoorSwing.CLOSED_ANGLE,
                                    "The first screen open must flip a fully closed Sequencer"
                                            + " door");
                            return machine.screenFlipGameTime();
                        });
        fixture.context.waitFor(
                client ->
                        client.level.getBlockEntity(MASTER) instanceof SequencerBlockEntity machine
                                && machine.screenOpen()
                                && machine.screenFlipGameTime() == flip
                                && machine.getBlockState().getValue(MachineBlock.ANIMATED),
                80);
        try (Restore _ = scene.reducedMotion()) {
            fixture.context.runOnClient(SequencerLookClientGameTest::checkGlow);
            ClientGameTestScreenshots.captureAndCompare(
                    fixture.context,
                    "f14b_p04_sequencer_slot_glow",
                    new Region(80, 108, 68, 84),
                    List.of());
        }
        captureOpeningDoor(fixture, scene, flip);
    }

    private static void checkGlow(Minecraft client) {
        var screen = SequencerFaultChipClientGameTest.screen(client);
        require(
                screen.getMenu().storageSlot.getItem().isEmpty(),
                "The Sequencer must be waiting for a drive");
        var state = GuiProbe.screen(client, screen, 2, 2);
        require(
                GuiProbe.text(state).stream()
                        .anyMatch(line -> line.value().equals("Insert a drive")),
                "The empty drive slot must be the next input");
        var glows = GuiProbe.blits(client, state, Constants.modLoc("sequencer/glow_slot"));
        require(glows.size() == 1, "Expected one drive glow, found " + glows.size());
        var glow = glows.getFirst();
        require(
                glow.x1() - glow.x0() == SLOT_GLOW_PIXELS
                        && glow.y1() - glow.y0() == SLOT_GLOW_PIXELS
                        && (glow.color() >>> 24) > 0,
                "The Sequencer drive glow must measure 37 by 37 GUI pixels");
    }

    private static void captureOpeningDoor(Fixture fixture, ProcessorScene scene, long flip) {
        var openScreen = fixture.context.computeOnClient(SequencerFaultChipClientGameTest::screen);
        try (Restore _ = scene.frozenTicks()) {
            fixture.world.getConnection().waitForClientboundPackets();
            fixture.context.waitFor(client ->
                    client.level.tickRateManager().isFrozen()
                            && client.getDeltaTracker().getGameTimeDeltaPartialTick(false)
                                    == FROZEN_PARTIAL_TICK);
            long time = fixture.context.computeOnClient(client -> client.level.getGameTime());
            // Hide the screen locally without closing the live menu that opened the door.
            fixture.context.runOnClient(client -> client.gui.setScreen(null));
            try {
                checkDoorAt(fixture, flip, 3, 45.9F);
                checkDoorAt(fixture, flip, 8, 86.4F);
            } finally {
                fixture.context.runOnClient(client -> {
                    client.level.setTimeFromServer(time);
                    openScreen.onClose();
                });
                fixture.sync();
            }
        }
    }

    private static void checkDoorAt(Fixture fixture, long flip, int age, float quadraticAngle) {
        // A frozen frame draws the end of its tick, which is the requested whole-tick age.
        long frameTime = flip + age - 1;
        fixture.context.runOnClient(client -> {
            var machine = sequencer(client.level);
            require(
                    machine.screenOpen()
                            && machine.screenFlipGameTime() == flip
                            && machine.doorAngleAtFlip() == DoorSwing.CLOSED_ANGLE,
                    "The opening flip did not reach the world view");
            client.level.setTimeFromServer(frameTime);
            GeneratorLookClientGameTest.requireInView(client, MASTER);
            var state =
                    client.getBlockEntityRenderDispatcher()
                            .tryExtractRenderState(machine, FROZEN_PARTIAL_TICK, null, true);
            ScreenState screens = state == null ? null : state.getGeckolibData(SCREEN_STATE);
            if (!(screens instanceof SequencerScreenState sequencerScreens)) {
                throw new IllegalStateException("Missing Sequencer screen state at tick " + age);
            }
            float actual = sequencerScreens.doorAngle();
            float rule =
                    DoorSwing.angle(
                            true, flip, machine.doorAngleAtFlip(), frameTime, FROZEN_PARTIAL_TICK);
            require(
                    Math.abs(actual - rule) <= ANGLE_TOLERANCE
                            && Math.abs(actual - quadraticAngle) <= ANGLE_TOLERANCE,
                    "Expected " + quadraticAngle + " degrees at tick " + age + ", found " + actual);
        });
        ClientGameTestScreenshots.captureAndCompare(
                fixture.context,
                "f14b_p12_door_tick_" + age,
                new Region(461, 148, 156, 96),
                List.of());
        // No clock check after the picture: the server's time packet, which it sends every 20
        // ticks also while frozen, may set the clock back while the picture is read back.
    }

    private static void checkPowerLoss(Fixture fixture) {
        fixture.world
                .getServer()
                .runOnServer(server -> {
                    var level = server.overworld();
                    var machine = sequencer(level);
                    require(
                            machine.isActive(),
                            "The Sequencer must be working before the power loss");
                    level.setBlockAndUpdate(MASTER.east(), Blocks.AIR.defaultBlockState());
                    machine.getEnergyStorage().setEnergy(0);
                });
        fixture.context.waitFor(
                client ->
                        client.level.getBlockEntity(MASTER) instanceof SequencerBlockEntity machine
                                && machine.isDark()
                                && !machine.isPowered()
                                && !machine.isActive(),
                80);
        captureAt(fixture, "noon", FRONT_VIEW_WITH_PANEL, "f14b_p04_sequencer_dark");
    }

    /**
     * Waits until the server and the client show the idle Sequencer drawn by its block model with
     * the given power look, and the changed chunk is drawn again.
     */
    private static void waitForIdleLook(Fixture fixture, boolean powered) {
        fixture.world.getServer().waitFor(server -> showsIdleLook(server.overworld(), powered));
        fixture.context.waitFor(client -> showsIdleLook(client.level, powered));
        fixture.world.getConnection().waitForChunksRender();
    }

    private static boolean showsIdleLook(BlockGetter level, boolean powered) {
        return level.getBlockEntity(MASTER) instanceof SequencerBlockEntity sequencer
                && !sequencer.getBlockState().getValue(MachineBlock.ANIMATED)
                && sequencer.getBlockState().getValue(MachineBlock.POWERED) == powered
                && sequencer.isPowered() == powered
                && !sequencer.isDark();
    }

    /** Takes one picture at noon and one at midnight from the front. */
    private static void captureNoonAndMidnight(Fixture fixture, String name) {
        captureAt(fixture, "noon", FRONT_VIEW, name + "_noon");
        captureAt(fixture, "midnight", FRONT_VIEW, name + "_midnight");
    }

    private static void captureAt(Fixture fixture, String time, String view, String screenshot) {
        fixture.command("time set " + time);
        fixture.command(view);
        fixture.world.getConnection().waitForClientboundPackets();
        fixture.world.getConnection().waitForChunksRender();
        fixture.context.waitTicks(2);
        fixture.context.runOnClient(
                client -> GeneratorLookClientGameTest.requireInView(client, MASTER));
        ClientGameTestScreenshots.capture(fixture.context, screenshot);
    }

    private static SequencerBlockEntity sequencer(BlockGetter level) {
        BlockEntity blockEntity = level.getBlockEntity(MASTER);
        require(blockEntity instanceof SequencerBlockEntity, "Missing the Sequencer at " + MASTER);
        return (SequencerBlockEntity) blockEntity;
    }
}
