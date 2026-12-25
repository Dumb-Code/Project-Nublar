package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity.SLOT_FILTER;
import static net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity.SLOT_INPUT;
import static net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity.SLOT_TEST_TUBE;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;
import static net.dumbcode.projectnublar.clientgametest.ProcessorScene.MASTER;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.ParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import jdk.jfr.Configuration;
import jdk.jfr.Recording;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.fossil.Quality;
import net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.client.machine.StatusDisplay;
import net.dumbcode.projectnublar.client.sequencer.screen.SequencerScreen;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.MachineScreenClientGameTest.GuiProbe;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.WindowSize;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.InactivityFpsLimit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * F1.4b Task 14: the frame-rate cost of a working Fossil Processor in view and of the Sequencer
 * screen, measured before any fix. The numbers are ratios for this PC only (D284).
 *
 * <p>Scene A, Processor: the camera 3 and 12 blocks in front of the machine's front face, looking
 * at the machine's centre (guess G6). Cases: no machine, a powered idle Processor, a working
 * Processor (turbo off, one run longer than the windows), and the working Processor at 3 blocks
 * with the status display off. A Creative Generator under the floor below the master gives the
 * power. It is there in every case, also with no machine.
 *
 * <p>Scene B, screens: a second camera place 64 blocks east with the same empty view, and a chest
 * and a working Sequencer behind the camera. Cases: the chest screen, the Sequencer screen on the
 * Sequence tab (a drive of 30 entries, a run in work), and the same with reduced motion on. No
 * machine is in view there, so the test checks that the frame draws none. Last, the working
 * Sequencer seen 3 blocks in front of its door with the crosshair on it, so the game draws its
 * block outline (F1.4b Task 16); its base case is the empty view of scene A at 3 blocks.
 *
 * <p>Scene C, dinosaurs: the two herds of {@link HerdCostCases}, 64 blocks west of scene A with no
 * machine in view. Cases: the herds with their base texture alone, and the herds as they are drawn
 * in play. The scene note of each case holds the passes and the vertices of a frame.
 *
 * <p>Each case settles for 5 s, then runs five windows of 20 s (the controller's method for the
 * gates of Tasks 15 and 16; Task 14 ran three, guess G6). A frame clock on the client times every
 * frame. A Java Flight Recorder recording with the JDK's "profile" settings covers the windows. A
 * gate line judges the added time per frame on the tester's frame of 85 fps, not this PC's percent.
 * The report {@code cost/frame-cost.txt} and the recordings {@code cost/<case>.jfr} go to the run
 * folder. The report is written again after each case, so its numbers survive a failed check. The
 * test checks the scene, never the frame rate: it reports the gate lines and does not fail on them,
 * because the windows of this PC spread too much for a hard limit (controller ruling, F1.4b).
 *
 * <p>Opt-in: the test runs only when {@code nublar.clientgametest.only} names it ({@code
 * NUBLAR_TESTS=MachineCostClientGameTest}, or {@code -PclientGameTests=MachineCostClientGameTest}),
 * so a run of every client GameTest skips its 23 minutes.
 */
public final class MachineCostClientGameTest implements FabricClientGameTest {
    private static final FrameClock CLOCK = new FrameClock();
    private static final MachineDraws DRAWN = new MachineDraws();

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRunOptIn(getClass())) {
            return;
        }
        context.runOnClient(client -> {
            CLOCK.registerOnce();
            DRAWN.registerOnce();
        });
        CostRun.setOptions(context);
        Path folder =
                context.computeOnClient(client ->
                        client.gameDirectory.toPath().toAbsolutePath().normalize().resolve("cost"));
        try (TestSingleplayerContext world = CostRun.createWorld(context)) {
            CostRun run = new CostRun(context, world, folder);
            try (Restore _ = run.scene.window(CostRun.WINDOW);
                    Restore _ = run.longRuns()) {
                run.lockWorld();
                run.measureProcessor();
                run.measureScreens();
                run.measureHerds();
            }
        }
    }

    /** One run of the cost cases, with the scene, the results and the report. */
    private static final class CostRun {
        static final WindowSize WINDOW = new WindowSize(1920, 1080, 4);

        private static final int WINDOW_TICKS = 400;
        private static final int WINDOWS = 5;
        private static final int SETTLE_TICKS = 100;
        private static final int WARM_UP_TICKS = 600;
        private static final int MOVE_WARM_UP_TICKS = 200;
        private static final int CHUNK_TIMEOUT_TICKS = 1200;
        private static final int NEAR_BLOCKS = 3;
        private static final int FAR_BLOCKS = 12;
        private static final int RENDER_DISTANCE_CHUNKS = 12;
        private static final int UNLIMITED_FRAME_RATE = 260;
        private static final int START_TIMEOUT_TICKS = 200;
        private static final int LONG_DRIVE_SECONDS = 3600;
        private static final String JFR_SETTINGS = "profile";
        private static final String FIRST_ROW = "Brachiosaurus";

        /** The Processor's centre: its cells reach one block west, two up and one south. */
        private static final Vec3 PROCESSOR_CENTRE =
                new Vec3(MASTER.getX(), MASTER.getY() + 1.5, MASTER.getZ() + 1.0);

        /** Scene B is this far east of scene A, out of scene A's view. */
        private static final int SCREEN_PLACE_EAST = 64;

        /** The ground below the camera of scene C, out of the view of the other scenes. */
        private static final Vec3 HERD_GROUND =
                new Vec3(MASTER.getX() - 64, MASTER.getY(), MASTER.getZ());

        private static final BlockPos SEQUENCER = new BlockPos(68, -60, -7);
        private static final BlockPos CHEST = new BlockPos(66, -60, -5);

        /**
         * The middle of the front of the Sequencer's door. The Sequencer faces north; its door
         * stands in the cell west of the master, a quarter block behind the cell's north face.
         */
        private static final Vec3 SEQUENCER_DOOR =
                new Vec3(
                        SEQUENCER.getX() - 0.5,
                        SEQUENCER.getY() + 0.84375,
                        SEQUENCER.getZ() + 0.25);

        final ProcessorScene scene;

        private final ClientGameTestContext context;
        private final TestSingleplayerContext world;
        private final Path folder;
        private final Map<String, CaseResult> results = new LinkedHashMap<>();
        private String settings = "";

        CostRun(ClientGameTestContext context, TestSingleplayerContext world, Path folder) {
            this.context = context;
            this.world = world;
            this.folder = folder;
            this.scene = new ProcessorScene(context, world);
        }

        /**
         * Sets the client options of {@code docs/performance-baseline.md} that a test can set,
         * except the distances: {@link #lockWorld} sets those once the world is in.
         */
        static void setOptions(ClientGameTestContext context) {
            context.runOnClient(client -> {
                var options = client.options;
                options.enableVsync().set(false);
                options.framerateLimit().set(UNLIMITED_FRAME_RATE);
                options.inactivityFpsLimit().set(InactivityFpsLimit.MINIMIZED);
            });
        }

        /** Creates the creative flat world with no time, weather or mob change. */
        static TestSingleplayerContext createWorld(ClientGameTestContext context) {
            return context.worldBuilder()
                    .setUseConsistentSettings(true)
                    .adjustSettings(settings -> {
                        ClientGameTestScreenshots.configureWorld(settings);
                        GameRules rules = settings.getGameRules();
                        rules.set(GameRules.SHOW_ADVANCEMENT_MESSAGES, false, null);
                        rules.set(GameRules.ADVANCE_TIME, false, null);
                        rules.set(GameRules.ADVANCE_WEATHER, false, null);
                        rules.set(GameRules.SPAWN_MOBS, false, null);
                    })
                    .create();
        }

        /**
         * Sets time 1000, clear weather and the distances of 12 chunks, and notes the settings that
         * the run has. The world starts at the client GameTest's 5 chunks, because Fabric's wait
         * for the chunk download asks for the whole square around the player, and from 7 chunks on
         * the server sends a round area only.
         */
        void lockWorld() {
            this.scene.command("time set 1000");
            this.scene.command("weather clear");
            this.scene.scene.machines.hold(ItemStack.EMPTY);
            this.context.runOnClient(client -> {
                client.options.renderDistance().set(RENDER_DISTANCE_CHUNKS);
                client.options.simulationDistance().set(RENDER_DISTANCE_CHUNKS);
            });
            this.settings = this.context.computeOnClient(CostRun::describeSettings);
        }

        /**
         * Puts the flying player's feet at a place in front of a target and turns the eyes to it,
         * then waits for the chunk sections in view to be built. No wait for the download of the
         * whole square: see {@link #lockWorld}.
         */
        private void view(double x, double z, Vec3 target) {
            this.world
                    .getServer()
                    .runOnServer(server -> {
                        var player = this.world.getConnection().getServerPlayer();
                        player.getAbilities().flying = true;
                        player.onUpdateAbilities();
                    });
            this.scene.command(
                    String.format(
                            Locale.ROOT,
                            "execute anchored eyes run tp @p %.2f %d %.2f facing %.2f %.2f %.2f",
                            x,
                            MASTER.getY(),
                            z,
                            target.x,
                            target.y,
                            target.z));
            this.world.getConnection().waitForClientboundPackets();
            this.world.getConnection().waitForChunksRender(false, CHUNK_TIMEOUT_TICKS);
            this.context.waitTick();
        }

        private static String describeSettings(Minecraft client) {
            var options = client.options;
            var window = client.getWindow();
            return String.format(
                    Locale.ROOT,
                    "Window %d x %d, GUI scale %d. Render distance %d, simulation distance %d."
                            + " V-Sync %s. Max frame rate %d (260 = unlimited)."
                            + " Inactivity limit %s. Graphics preset %s, as the client GameTest"
                            + " sets it (clouds %s, no chunk fade-in). No shader, no other mod.",
                    window.getWidth(),
                    window.getHeight(),
                    window.getGuiScale(),
                    options.renderDistance().get(),
                    options.simulationDistance().get(),
                    options.enableVsync().get() ? "on" : "off",
                    options.framerateLimit().get(),
                    options.inactivityFpsLimit().get().getSerializedName(),
                    options.graphicsPreset().get().getSerializedName(),
                    options.cloudStatus().get().getSerializedName());
        }

        /**
         * Makes each run of the Processor and of the Sequencer outlast its cases, until the
         * restore: the Processor's base run time and the Hard Drive's seconds.
         */
        Restore longRuns() {
            ModConfigSpec.IntValue runTicks =
                    NublarConfig.SERVER_SPEC.getValues().get("processor.base_run_time_ticks");
            ModConfigSpec.IntValue driveSeconds =
                    NublarConfig.COMMON_SPEC.getValues().get("sequencer.drive_seconds.hard_drive");
            require(runTicks != null && driveSeconds != null, "A run time key is missing");
            var server = this.world.getServer();
            int runTicksBefore = server.computeOnServer(s -> runTicks.getAsInt());
            int driveSecondsBefore = server.computeOnServer(s -> driveSeconds.getAsInt());
            server.runOnServer(s -> {
                runTicks.set((int) Short.MAX_VALUE);
                driveSeconds.set(LONG_DRIVE_SECONDS);
            });
            return () ->
                    server.runOnServer(s -> {
                        runTicks.set(runTicksBefore);
                        driveSeconds.set(driveSecondsBefore);
                    });
        }

        // --- Scene A, the Processor -------------------------------------------------------------

        void measureProcessor() {
            this.scene.scene.place(MASTER.below(), BlockInit.CREATIVE_GENERATOR.get());
            viewProcessor(NEAR_BLOCKS);
            this.context.waitTicks(WARM_UP_TICKS);
            measure("none_3", "No machine, 3 blocks", this::processorNotes);
            viewProcessor(FAR_BLOCKS);
            measure("none_12", "No machine, 12 blocks", this::processorNotes);

            this.scene.place(MASTER);
            this.context.waitFor(
                    client ->
                            client.level.getBlockEntity(MASTER)
                                            instanceof ProcessorBlockEntity machine
                                    && machine.isPowered(),
                    START_TIMEOUT_TICKS);
            viewProcessor(NEAR_BLOCKS);
            requireMachinesDrawn(1, "the Processor in view, 3 blocks");
            measure("idle_3", "Powered idle Processor, 3 blocks", this::processorNotes);
            viewProcessor(FAR_BLOCKS);
            measure("idle_12", "Powered idle Processor, 12 blocks", this::processorNotes);

            startProcessorRun();
            viewProcessor(NEAR_BLOCKS);
            measureWork("work_3", "Working Processor, 3 blocks");
            viewProcessor(FAR_BLOCKS);
            measureWork("work_12", "Working Processor, 12 blocks");
            viewProcessor(NEAR_BLOCKS);
            try (Restore _ = statusDisplayOff()) {
                measureWork("work_3_no_panel", "Working Processor, 3 blocks, status display off");
            }
        }

        private void viewProcessor(int blocks) {
            view(PROCESSOR_CENTRE.x, MASTER.getZ() - blocks, PROCESSOR_CENTRE);
            this.context.runOnClient(client -> {
                if (client.level.getBlockEntity(MASTER) instanceof ProcessorBlockEntity) {
                    ProcessorScene.requireInView(client, MASTER);
                }
            });
        }

        private void startProcessorRun() {
            this.scene.change(machine -> {
                machine.setItem(SLOT_FILTER, new ItemStack(ItemInit.IRON_FILTER.get()));
                machine.setItem(SLOT_TEST_TUBE, new ItemStack(ItemInit.TEST_TUBE_ITEM.get()));
                machine.setItem(
                        SLOT_INPUT,
                        ProcessorScene.fossil(
                                EntityInit.TYRANNOSAURUS_REX.getId(), Quality.COMMON));
                machine.getFluidTank().fill(0, Fluids.WATER, 1000, false);
            });
            this.context.waitFor(
                    client ->
                            client.level.getBlockEntity(MASTER)
                                            instanceof ProcessorBlockEntity machine
                                    && machine.isActive(),
                    START_TIMEOUT_TICKS);
        }

        private void measureWork(String id, String label) {
            requireProcessorWorks(id + " start");
            measure(id, label, this::processorNotes);
            requireProcessorWorks(id + " end");
        }

        private void requireProcessorWorks(String moment) {
            this.context.runOnClient(client ->
                    require(
                            ProcessorScene.machine(client.level, MASTER).isActive(),
                            "The Processor does not work at " + moment));
        }

        private Restore statusDisplayOff() {
            ModConfigSpec.BooleanValue setting =
                    this.context.computeOnClient(client ->
                            MachineHoverBoxClientGameTest.configValue("status_display", "enabled"));
            boolean before = this.context.computeOnClient(client -> setting.getAsBoolean());
            this.context.runOnClient(client -> setting.set(false));
            return () -> this.context.runOnClient(client -> setting.set(before));
        }

        private String processorNotes(Minecraft client) {
            Vec3 camera = client.gameRenderer.mainCamera().position();
            double distanceSqr = camera.distanceToSqr(Vec3.atCenterOf(MASTER));
            String target = crosshairBlock(client);
            String machine = "no Processor";
            if (client.level.getBlockEntity(MASTER) instanceof ProcessorBlockEntity processor) {
                boolean panel =
                        StatusDisplay.visible(
                                distanceSqr,
                                NublarConfig.statusDisplayRange(),
                                NublarConfig.statusDisplayEnabled(),
                                processor.isAssembled());
                machine =
                        String.format(
                                Locale.ROOT,
                                "Processor powered %s, working %s, panel %s",
                                processor.isPowered(),
                                processor.isActive(),
                                panel ? "shown" : "hidden");
            }
            return String.format(
                    Locale.ROOT,
                    "camera %.2f blocks from the master's centre; crosshair on %s; %s",
                    Math.sqrt(distanceSqr),
                    target,
                    machine);
        }

        /** Returns the id of the block under the crosshair, or "nothing". */
        private static String crosshairBlock(Minecraft client) {
            if (client.hitResult instanceof BlockHitResult hit
                    && hit.getType() == HitResult.Type.BLOCK) {
                return BuiltInRegistries.BLOCK
                        .getKey(client.level.getBlockState(hit.getBlockPos()).getBlock())
                        .toString();
            }
            return "nothing";
        }

        // --- Scene B, the screens and the Sequencer in view -------------------------------------

        void measureScreens() {
            this.world
                    .getServer()
                    .runOnServer(server -> {
                        ServerLevel level = server.overworld();
                        rigSequencer(MachineChainClientGameTest.placeSequencer(level, SEQUENCER));
                        level.setBlockAndUpdate(CHEST, Blocks.CHEST.defaultBlockState());
                    });
            Fixture.waitForMachine(this.context, SEQUENCER, BlockInit.SEQUENCER.block().get());
            this.context.waitFor(
                    client ->
                            client.level.getBlockEntity(SEQUENCER)
                                            instanceof SequencerBlockEntity machine
                                    && machine.isActive(),
                    START_TIMEOUT_TICKS);
            Vec3 target = PROCESSOR_CENTRE.add(SCREEN_PLACE_EAST, 0.0, 0.0);
            view(target.x, MASTER.getZ() - NEAR_BLOCKS, target);
            // The chunks of the new place arrive and build first.
            this.context.waitTicks(MOVE_WARM_UP_TICKS);

            open(CHEST, Direction.UP, ContainerScreen.class);
            requireMachinesDrawn(0, "scene B, every machine out of view");
            measure("chest", "Chest screen", CostRun::screenNotes);
            this.scene.close();
            openSequencer();
            measure("sequencer", "Sequencer screen, Sequence tab", CostRun::screenNotes);
            this.scene.close();
            try (Restore _ = this.scene.reducedMotion()) {
                openSequencer();
                measure(
                        "sequencer_reduced_motion",
                        "Sequencer screen, Sequence tab, reduced motion",
                        CostRun::screenNotes);
                // The card's animal stands still here, so the pictures of two runs compare.
                this.context.takeScreenshot("cost_sequencer_reduced_motion");
                this.scene.close();
            }

            view(SEQUENCER_DOOR.x, SEQUENCER.getZ() - NEAR_BLOCKS, SEQUENCER_DOOR);
            this.context.runOnClient(client ->
                    require(
                            onSequencer(client),
                            "The crosshair is not on the Sequencer: " + crosshairBlock(client)));
            measure(
                    "sequencer_3",
                    "Working Sequencer, 3 blocks, crosshair on it",
                    CostRun::sequencerNotes);
            this.context.takeScreenshot("cost_sequencer_outline");
        }

        /** Returns true when the crosshair is on one of the Sequencer's eight cells. */
        private static boolean onSequencer(Minecraft client) {
            if (!(client.hitResult instanceof BlockHitResult hit)
                    || hit.getType() != HitResult.Type.BLOCK) {
                return false;
            }
            BlockPos pos = hit.getBlockPos();
            return pos.getX() >= SEQUENCER.getX() - 1
                    && pos.getX() <= SEQUENCER.getX()
                    && pos.getY() >= SEQUENCER.getY()
                    && pos.getY() <= SEQUENCER.getY() + 1
                    && pos.getZ() >= SEQUENCER.getZ()
                    && pos.getZ() <= SEQUENCER.getZ() + 1;
        }

        private static String sequencerNotes(Minecraft client) {
            Vec3 camera = client.gameRenderer.mainCamera().position();
            boolean works =
                    client.level.getBlockEntity(SEQUENCER) instanceof SequencerBlockEntity machine
                            && machine.isActive();
            return String.format(
                    Locale.ROOT,
                    "camera %.2f blocks from the door's middle; crosshair on %s; Sequencer"
                            + " working %s",
                    camera.distanceTo(SEQUENCER_DOOR),
                    crosshairBlock(client),
                    works);
        }

        /** Gives the Sequencer a Hard Drive of 30 entries and a 4 % sample to sequence. */
        private static void rigSequencer(SequencerBlockEntity machine) {
            ItemStack drive = new ItemStack(ItemInit.HARD_DRIVE.get());
            thirtyEntries().saveTo(drive);
            machine.setItem(SequencerMachine.SLOT_STORAGE, drive);
            ItemStack tube = new ItemStack(ItemInit.TEST_TUBE_ITEM.get());
            sample(EntityInit.TYRANNOSAURUS_REX.get(), 0.04).saveTo(tube);
            machine.setItem(SequencerMachine.SLOT_DNA_INPUT, tube);
            machine.setItem(SequencerMachine.SLOT_WATER, new ItemStack(Items.WATER_BUCKET));
            machine.setItem(SequencerMachine.SLOT_BONE_MATTER, new ItemStack(Items.BONE_MEAL, 16));
            machine.setItem(SequencerMachine.SLOT_SUGAR, new ItemStack(Items.SUGAR, 16));
            machine.setItem(
                    SequencerMachine.SLOT_PLANT_MATTER, new ItemStack(Items.OAK_LEAVES, 16));
            machine.setItem(SequencerMachine.SLOT_EMBRYO_INPUT, SequencerPlayer.birdEmbryo());
        }

        /** Five dinosaurs and 25 animals; Brachiosaurus is first by name, so its card shows. */
        private static DriveData thirtyEntries() {
            List<EntityType<?>> types =
                    List.of(
                            EntityInit.BRACHIOSAURUS.get(),
                            EntityInit.GALLIMIMUS.get(),
                            EntityInit.TRICERATOPS.get(),
                            EntityInit.TYRANNOSAURUS_REX.get(),
                            EntityInit.VELOCIRAPTOR.get(),
                            EntityTypes.CAMEL,
                            EntityTypes.CHICKEN,
                            EntityTypes.COD,
                            EntityTypes.COW,
                            EntityTypes.DOLPHIN,
                            EntityTypes.DONKEY,
                            EntityTypes.FOX,
                            EntityTypes.FROG,
                            EntityTypes.GLOW_SQUID,
                            EntityTypes.GOAT,
                            EntityTypes.HOGLIN,
                            EntityTypes.HORSE,
                            EntityTypes.LLAMA,
                            EntityTypes.MOOSHROOM,
                            EntityTypes.OCELOT,
                            EntityTypes.PANDA,
                            EntityTypes.PIG,
                            EntityTypes.POLAR_BEAR,
                            EntityTypes.RABBIT,
                            EntityTypes.SALMON,
                            EntityTypes.SHEEP,
                            EntityTypes.SQUID,
                            EntityTypes.STRIDER,
                            EntityTypes.TURTLE,
                            EntityTypes.WOLF);
            DriveData data = DriveData.EMPTY;
            for (int i = 0; i < types.size(); i++) {
                data = data.withSample(sample(types.get(i), (i * 37 % 90 + 5) / 100.0));
            }
            return data;
        }

        private static DNAData sample(EntityType<?> type, double fraction) {
            DNAData sample = new DNAData();
            sample.setEntityType(type);
            sample.setDnaPercentage(fraction);
            return sample;
        }

        private void open(BlockPos pos, Direction face, Class<? extends Screen> screen) {
            this.scene.scene.machines.use(pos, face);
            this.context.waitForScreen(screen);
            this.scene.parkMouse();
        }

        private void openSequencer() {
            open(SEQUENCER, Direction.NORTH, SequencerScreen.class);
            this.context.waitFor(client -> {
                if (!(client.gui.screen() instanceof SequencerScreen screen)) {
                    return false;
                }
                List<GuiProbe.DrawnText> text =
                        GuiProbe.text(GuiProbe.screen(client, screen, 2, 2));
                return text.stream().anyMatch(line -> line.value().equals(FIRST_ROW))
                        && text.stream().anyMatch(line -> line.value().startsWith("Sequencing"));
            });
        }

        private static String screenNotes(Minecraft client) {
            Screen screen = client.gui.screen();
            require(screen != null, "No screen is open");
            boolean works =
                    client.level.getBlockEntity(SEQUENCER) instanceof SequencerBlockEntity machine
                            && machine.isActive();
            return String.format(
                    Locale.ROOT,
                    "%s open; Sequencer working %s; reduced motion %s; machines drawn %d",
                    screen.getClass().getSimpleName(),
                    works,
                    NublarConfig.screenReducedMotion(),
                    DRAWN.lastFrame());
        }

        /**
         * Requires that the last frame drew this many machines. In scene B every machine is out of
         * view (the Processor 64 blocks west, the Sequencer behind the camera), so none may draw
         * (F1.4b Task 15: before it, Fabric drew both). In scene A the Processor in view draws,
         * which shows that the count sees a machine.
         */
        private void requireMachinesDrawn(int expected, String where) {
            this.context.waitTicks(2);
            this.context.runOnClient(client -> {
                int drawn = DRAWN.lastFrame();
                require(
                        drawn == expected,
                        where + ": the frame draws " + drawn + " machines, not " + expected);
            });
        }

        // --- Scene C, the herds -----------------------------------------------------------------

        void measureHerds() {
            HerdCostCases herds = HerdCostCases.place(this.context, this.world, HERD_GROUND);
            // The chunks of the new place arrive and build first.
            this.context.waitTicks(MOVE_WARM_UP_TICKS);
            requireMachinesDrawn(0, "scene C, every machine out of view");
            try (Restore _ = herds.layersOff()) {
                for (HerdCostCases.Count count : herds.count()) {
                    require(count.mostPasses() == 1, "The layers are not off: " + count);
                }
                measure("herd_layers_off", "Herd, layers off", herds::describe);
            }
            measure("herd_as_drawn", "Herd, as drawn", herds::describe);
            this.context.takeScreenshot("cost_herd");
        }

        // --- Measurement and report -------------------------------------------------------------

        private void measure(String id, String label, Function<Minecraft, String> notes) {
            this.context.waitTicks(SETTLE_TICKS);
            String before = this.context.computeOnClient(notes::apply);
            List<FrameWindow> windows = new ArrayList<>(WINDOWS);
            try (Recording recording = startRecording(this.folder.resolve(id + ".jfr"))) {
                for (int window = 0; window < WINDOWS; window++) {
                    this.context.runOnClient(client -> CLOCK.start());
                    this.context.waitTicks(WINDOW_TICKS);
                    windows.add(this.context.computeOnClient(client -> CLOCK.stop()));
                }
                recording.stop();
            }
            CaseResult result = new CaseResult(id, label, before, windows);
            this.results.put(id, result);
            Constants.LOG.info("Frame cost {}: {}", id, result.summary());
            CostReport.write(this.folder.resolve("frame-cost.txt"), this.settings, this.results);
        }

        private static Recording startRecording(Path file) {
            Configuration configuration;
            try {
                Files.createDirectories(file.getParent());
                configuration = Configuration.getConfiguration(JFR_SETTINGS);
            } catch (IOException exception) {
                throw new UncheckedIOException("Cannot prepare the recording " + file, exception);
            } catch (ParseException exception) {
                throw new IllegalStateException(
                        "The JDK's '" + JFR_SETTINGS + "' settings do not parse", exception);
            }
            Recording recording = new Recording(configuration);
            try {
                recording.setName("nublar-" + file.getFileName());
                recording.setDestination(file);
            } catch (IOException exception) {
                recording.close();
                throw new UncheckedIOException("Cannot write the recording to " + file, exception);
            }
            recording.start();
            return recording;
        }
    }

    /** The report file: the settings, one block per case, then the result lines. */
    private static final class CostReport {
        /** D282: a lab machine in view keeps at least this percent. */
        private static final double LAB_GATE_PERCENT = 90.0;

        private static final double SCREEN_GATE_PERCENT = 95.0;
        private static final double SPREAD_LIMIT_PERCENT = 5.0;
        private static final double NO_GATE = 0.0;

        /** The tester's frame rate on a chest screen in the 0.0.31 playtest: the gates' frame. */
        private static final double TESTER_FPS = 85.0;

        private static final List<Ratio> RATIOS =
                List.of(
                        new Ratio(
                                "Working Processor, 3 blocks",
                                "work_3",
                                "none_3",
                                LAB_GATE_PERCENT,
                                "D282"),
                        new Ratio(
                                "Working Processor, 12 blocks",
                                "work_12",
                                "none_12",
                                LAB_GATE_PERCENT,
                                "D282"),
                        new Ratio(
                                "Working Processor, 3 blocks, status display off",
                                "work_3_no_panel",
                                "none_3",
                                LAB_GATE_PERCENT,
                                "D282"),
                        new Ratio(
                                "Idle Processor, 3 blocks",
                                "idle_3",
                                "none_3",
                                LAB_GATE_PERCENT,
                                "D282"),
                        new Ratio(
                                "Idle Processor, 12 blocks",
                                "idle_12",
                                "none_12",
                                LAB_GATE_PERCENT,
                                "D282"),
                        new Ratio(
                                "Working Sequencer, 3 blocks, crosshair on it",
                                "sequencer_3",
                                "none_3",
                                LAB_GATE_PERCENT,
                                "D282"),
                        new Ratio(
                                "Working against idle Processor, 3 blocks",
                                "work_3",
                                "idle_3",
                                NO_GATE,
                                ""),
                        new Ratio(
                                "Working against idle Processor, 12 blocks",
                                "work_12",
                                "idle_12",
                                NO_GATE,
                                ""),
                        new Ratio(
                                "Sequencer screen against a chest screen",
                                "sequencer",
                                "chest",
                                SCREEN_GATE_PERCENT,
                                "D311"),
                        new Ratio(
                                "Sequencer screen, reduced motion, against a chest screen",
                                "sequencer_reduced_motion",
                                "chest",
                                SCREEN_GATE_PERCENT,
                                "D311"),
                        new Ratio(
                                "Herd, as drawn, against the herd with layers off",
                                "herd_as_drawn",
                                "herd_layers_off",
                                NO_GATE,
                                ""));

        private CostReport() {
            throw new AssertionError("No instances");
        }

        static void write(Path file, String settings, Map<String, CaseResult> results) {
            StringBuilder text = new StringBuilder();
            text.append("Frame-rate cost (MachineCostClientGameTest, F1.4b Task 14)\n")
                    .append("The fps of this PC on the hidden desktop is a ratio only, never what")
                    .append(" a player gets (D284).\n")
                    .append(settings)
                    .append('\n')
                    .append("World: superflat, creative, time 1000 with no time or weather")
                    .append(" change, clear weather, no mob spawns.\n")
                    .append("Each case: 5 s to settle, then ")
                    .append(CostRun.WINDOWS)
                    .append(" windows of 20 s (400 ticks). A frame lasts from the end of one")
                    .append(" main level render to the end of the next. fps = timed frames /")
                    .append(" their total time.\n")
                    .append("Lockstep: in a client GameTest the client waits at each game tick")
                    .append(" for the server's tick and the test thread, so server time shows in")
                    .append(" the client's frame time here. In play the server runs beside it.\n")
                    .append("JFR: one recording per case (<case>.jfr, the JDK's 'profile'")
                    .append(" settings) over its windows.\n")
                    .append("Gate: the added time per frame against the base case, on the")
                    .append(" tester's frame of 85 fps (0.0.31 playtest): a gate of p % allows")
                    .append(" 1000 / (85 p) - 1000 / 85 ms (controller ruling, F1.4b Task 15).")
                    .append(" The gate lines are reported; the test does not fail on them.\n\n");
            for (CaseResult result : results.values()) {
                appendCase(text, result);
            }
            appendResults(text, results);
            try {
                Files.createDirectories(file.getParent());
                Files.writeString(file, text);
            } catch (IOException exception) {
                throw new UncheckedIOException("Cannot write the cost report " + file, exception);
            }
        }

        private static void appendCase(StringBuilder text, CaseResult result) {
            text.append(result.id())
                    .append(": ")
                    .append(result.label())
                    .append('\n')
                    .append("  scene: ")
                    .append(result.notes())
                    .append('\n')
                    .append("  windows:");
            for (FrameWindow window : result.windows()) {
                text.append(
                        String.format(
                                Locale.ROOT,
                                " %.1f fps (median frame %.3f ms, %d frames);",
                                window.fps(),
                                window.medianMillis(),
                                window.frames()));
            }
            text.append(
                    String.format(
                            Locale.ROOT,
                            "%n  median %.1f fps, spread %.1f %%%n%n",
                            result.medianFps(),
                            result.spreadPercent()));
        }

        private static void appendResults(StringBuilder text, Map<String, CaseResult> results) {
            text.append("Result lines\n");
            for (Ratio ratio : RATIOS) {
                CaseResult measured = results.get(ratio.caseId());
                CaseResult base = results.get(ratio.baseId());
                if (measured != null && base != null) {
                    text.append(ratio.line(measured.medianFps(), base.medianFps())).append('\n');
                }
            }
            List<String> unsteady = new ArrayList<>();
            for (CaseResult result : results.values()) {
                if (result.spreadPercent() > SPREAD_LIMIT_PERCENT) {
                    unsteady.add(result.id());
                }
            }
            text.append("Cases whose windows differ by more than 5 %: ")
                    .append(unsteady.isEmpty() ? "none" : String.join(", ", unsteady))
                    .append('\n');
        }

        /**
         * One result line: the fps of a case as a percent of the fps of its base case, and the time
         * that it adds to each frame. A gate allows the time that takes the tester's frame of
         * {@link #TESTER_FPS} down to the gate percent of it.
         *
         * @param label what the line compares
         * @param caseId the measured case
         * @param baseId the case it is compared with
         * @param gatePercent the least percent that the gate allows, or 0 with no gate
         * @param gate the decision that sets the gate, or empty
         */
        private record Ratio(
                String label, String caseId, String baseId, double gatePercent, String gate) {
            String line(double fps, double baseFps) {
                double percent = fps / baseFps * 100.0;
                double extraMillis = 1000.0 / fps - 1000.0 / baseFps;
                String line =
                        String.format(
                                Locale.ROOT,
                                "%s: %.1f of %.1f fps = %.1f %% (%+.3f ms per frame)",
                                this.label,
                                fps,
                                baseFps,
                                percent,
                                extraMillis);
                if (this.gatePercent == NO_GATE) {
                    return line;
                }
                double testerMillis = 1000.0 / TESTER_FPS;
                double allowedMillis = testerMillis / (this.gatePercent / 100.0) - testerMillis;
                return line
                        + String.format(
                                Locale.ROOT,
                                "; gate %.0f %% of the tester's %.0f fps (%s): at most %+.3f ms,"
                                        + " %s",
                                this.gatePercent,
                                TESTER_FPS,
                                this.gate,
                                allowedMillis,
                                extraMillis <= allowedMillis ? "met" : "below");
            }
        }
    }

    /**
     * Counts the machines that each frame draws: the machine block entity render states at the end
     * of the frame's extraction, before the level renderer submits them and clears the list. Client
     * thread only: the listener and every call run there.
     */
    private static final class MachineDraws {
        private boolean registered;
        private int lastFrame;

        void registerOnce() {
            if (!this.registered) {
                LevelExtractionEvents.END_EXTRACTION.register(this::count);
                this.registered = true;
            }
        }

        /** Returns the machines that the last extracted frame draws. */
        int lastFrame() {
            return this.lastFrame;
        }

        private void count(LevelExtractionContext context) {
            int drawn = 0;
            for (BlockEntityRenderState state : context.levelState().blockEntityRenderStates) {
                if (context.level().getBlockEntity(state.blockPos) instanceof MachineBlockEntity) {
                    drawn++;
                }
            }
            this.lastFrame = drawn;
        }
    }

    /**
     * Times each frame from the end of one main level render to the end of the next, while a window
     * runs. Client thread only: the listener and every call run there.
     */
    static final class FrameClock {
        /** Room for 20 s at 10,000 frames per second. */
        private static final int MAX_FRAMES = 200_000;

        private final long[] periodsNanos = new long[MAX_FRAMES];
        private boolean registered;
        private boolean running;
        private int frames;
        private long lastFrameNanos;

        void registerOnce() {
            if (!this.registered) {
                LevelRenderEvents.END_MAIN.register(context -> onFrame());
                this.registered = true;
            }
        }

        void start() {
            this.frames = 0;
            this.lastFrameNanos = 0L;
            this.running = true;
        }

        private void onFrame() {
            if (!this.running) {
                return;
            }
            long now = System.nanoTime();
            if (this.lastFrameNanos != 0L && this.frames < MAX_FRAMES) {
                this.periodsNanos[this.frames++] = now - this.lastFrameNanos;
            }
            this.lastFrameNanos = now;
        }

        FrameWindow stop() {
            this.running = false;
            require(
                    this.frames > 0 && this.frames < MAX_FRAMES,
                    "A window timed " + this.frames + " frames");
            long[] sorted = Arrays.copyOf(this.periodsNanos, this.frames);
            Arrays.sort(sorted);
            long total = 0L;
            for (long period : sorted) {
                total += period;
            }
            return new FrameWindow(this.frames, total, sorted[sorted.length / 2]);
        }
    }

    /**
     * The frames of one window.
     *
     * @param frames the timed frames
     * @param totalNanos the sum of their times
     * @param medianNanos the median frame time
     */
    record FrameWindow(int frames, long totalNanos, long medianNanos) {
        double fps() {
            return this.frames * 1.0e9 / this.totalNanos;
        }

        double medianMillis() {
            return this.medianNanos / 1.0e6;
        }
    }

    /**
     * The windows of one case.
     *
     * @param id the case's name in the report and of its recording
     * @param label what the case shows
     * @param notes the scene, read just before the first window
     * @param windows the windows, in order
     */
    record CaseResult(String id, String label, String notes, List<FrameWindow> windows) {
        CaseResult {
            windows = List.copyOf(windows);
        }

        double medianFps() {
            double[] fps = new double[this.windows.size()];
            for (int i = 0; i < fps.length; i++) {
                fps[i] = this.windows.get(i).fps();
            }
            Arrays.sort(fps);
            return fps[fps.length / 2];
        }

        /** Returns the highest minus the lowest window fps, in percent of the median. */
        double spreadPercent() {
            double low = Double.MAX_VALUE;
            double high = 0.0;
            for (FrameWindow window : this.windows) {
                low = Math.min(low, window.fps());
                high = Math.max(high, window.fps());
            }
            return (high - low) / medianFps() * 100.0;
        }

        String summary() {
            StringBuilder text = new StringBuilder();
            for (FrameWindow window : this.windows) {
                text.append(
                        String.format(
                                Locale.ROOT,
                                "%.1f fps (median %.3f ms, %d frames); ",
                                window.fps(),
                                window.medianMillis(),
                                window.frames()));
            }
            return text.append(
                            String.format(
                                    Locale.ROOT,
                                    "median %.1f fps, spread %.1f %%",
                                    medianFps(),
                                    spreadPercent()))
                    .toString();
        }
    }
}
