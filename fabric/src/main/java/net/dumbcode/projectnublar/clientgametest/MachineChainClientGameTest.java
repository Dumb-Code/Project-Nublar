package net.dumbcode.projectnublar.clientgametest;

import com.mojang.blaze3d.platform.Window;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.fossil.FossilPiece;
import net.dumbcode.projectnublar.api.fossil.Quality;
import net.dumbcode.projectnublar.block.api.multiblock.MultiBlock;
import net.dumbcode.projectnublar.block.api.multiblock.MultiEntityBlock;
import net.dumbcode.projectnublar.block.entity.EggPrinterBlockEntity;
import net.dumbcode.projectnublar.block.entity.EggPrinterMachine;
import net.dumbcode.projectnublar.gametest.machine.EggPrinterFixtures;
import net.dumbcode.projectnublar.block.entity.IncubatorBlockEntity;
import net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity;
import net.dumbcode.projectnublar.block.entity.ProcessorMenu;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.block.entity.SequencerMenu;
import net.dumbcode.projectnublar.client.processor.ProcessorScreen;
import net.dumbcode.projectnublar.client.printer.EggPrinterScreen;
import net.dumbcode.projectnublar.client.screen.IncubatorScreen;
import net.dumbcode.projectnublar.client.sequencer.screen.SequencerScreen;
import net.dumbcode.projectnublar.clientgametest.ClientGameTestScreenshots.Part;
import net.dumbcode.projectnublar.clientgametest.ClientGameTestScreenshots.Region;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.entity.dinosaur.PlacedEggEntity.HatchResult;
import net.dumbcode.projectnublar.entity.dinosaur.carnivore.TyrannosaurusRexEntity;
import net.dumbcode.projectnublar.gametest.EggTestSupport;
import net.dumbcode.projectnublar.gametest.machine.ProcessorFixtures;
import net.dumbcode.projectnublar.item.api.DNADataItem;
import net.dumbcode.projectnublar.machine.MachineTurbo;
import net.dumbcode.projectnublar.block.entity.EggPrinterMenu;
import net.dumbcode.projectnublar.machine.MachineMenu;
import net.dumbcode.projectnublar.printer.rule.PrintState;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.jetbrains.annotations.Nullable;

/**
 * A creative flat-world lab that turns three pristine T. rex skull fossils into a living T. rex.
 * The client opens each machine, submits the genome edit and Begin through the Sequencer
 * menu, and uses the incubated egg through block interaction.
 *
 * <p><b>Not played by this test:</b> slot inserts and transfers (also the synthesized syringe into
 * the Egg Printer and its egg into the Incubator), using a syringe on an animal, placing the egg on
 * the Incubator bed and fitting machine parts. The test stages those steps on the server thread.
 * The egg has no crafting step: the Egg Printer prints it from the dinosaur-embryo syringe.
 *
 * <ul>
 * <li>{@code m0_lab_processor.png} shows the slate Processor panel at the bottom, with no
 * title. The filter, the empty bucket, three fossils and three test tubes are in their slots.
 * At bottom right the tank slot is empty, with a light blue Diamond chip in the slot below it.
 * At the top right, the dark cyan status chip shows a cyan ring and the white
 * text "Processing · 0m 55s". The central arrow has a soft cyan glow and its first light rows.
 * The blue water gauge on the left has a light surface row, a light grey notch near the bottom
 * and pale flecks. No slot has an amber glow or label. The ring, the glow and the flecks stand
 * still (reduced motion).</li>
 * <li>{@code m0_lab_sequencer.png} shows the Sequencer's Sequence tab centred on screen, with
 * the selected Tyrannosaurus row at 100% and its green bar in the list on the left, its card with
 * the still animal on the right, and the full helix under them. The frame shows the brighter
 * Sequence tab with its bold name and the cyan line under it, and the still rings (reduced
 * motion). The "Done" chip, the first row of the list, and the row of the input slot with its glow,
 * the helix and the leftover slot are also compared on their own.</li>
 * <li>{@code m0_lab_sequencer_synthesis.png} shows the Sequencer's Synthesis tab with the
 * finished dinosaur-embryo syringe (pale yellow fill, the Tyrannosaurus icon at its bottom left)
 * in the output slot right of the arrow at the bottom of the panel, and the brighter Synthesis tab
 * with its bold name and the cyan line under it.</li>
 * <li>{@code m0_lab_egg_printer.png} shows the Egg Printer panel at the bottom, with the cyan
 * chip "Printing" at the top right, the dinosaur-embryo syringe in its slot and the bone meal gauge
 * above it, four fifths full. The egg in the middle is filled to a fifth, with two lines at its
 * edge. Under it stand the dev chip and the leveling sensor side by side, each in its own
 * frame.</li>
 * <li>{@code m0_lab_egg_printer_done.png} shows the green chip "Done", the whole egg in the middle,
 * the printed unincubated egg with a green glow in the upper output slot on the right and the
 * returned empty syringe in the slot below. These two pictures have no template: F1.7 made the
 * screen new, and {@link EggPrinterScreenClientGameTest} checks its parts.</li>
 * <li>{@code m0_lab_incubator.png} shows one egg near the centre of the Incubator's bed in the
 * upper half of the panel, with the green plant-matter bar below it. The screen's only bar
 * measures plant matter. The code check proves incubation progress.</li>
 * <li>{@code m0_lab_hatched_t_rex.png} shows a fully textured baby T. rex side-on, from
 * snout to tail, standing on the white hatching pad.</li>
 * </ul>
 *
 * <p>The Processor preview shows the diamond chip. Turbo finishes the
 * fossils, then switches off. The dev chip handles synthesis and printing. The ordinary SSD
 * sequences each vial in 200 ticks. The development bulb advances incubation every two ticks.
 */
public final class MachineChainClientGameTest implements FabricClientGameTest {
    private static final Region INCUBATOR_PANEL = new Region(252, 20, 346, 436);
    // The Processor starts at GUI y = 18 in the 427 x 240 window, drawn at double size.
    private static final Region PROCESSOR_PANEL = new Region(252, 38, 346, 436);
    private static final Region SEQUENCER_PANEL = new Region(78, 42, 698, 394);
    private static final List<Part> PROCESSOR_PARTS = List.of(
            new Part("chip", new Region(356, 42, 236, 22)),
            new Part("arrow", new Region(408, 110, 34, 50)),
            new Part("input", new Region(407, 71, 37, 36)),
            new Part("water", new Region(294, 162, 32, 84)));
    /**
     * The whole panel hides a part that is missing: the Sequence tab of before Task 16 has no chip
     * and no glow. Against it the chip, the list and the bottom row differ by 0.06 or more.
     */
    private static final float SEQUENCE_PART_TOLERANCE = 0.002F;
    private static final List<Part> SEQUENCE_PARTS = List.of(
            new Part("title_row", new Region(150, 128, 296, 22)),
            new Part("chip", new Region(660, 80, 100, 26), SEQUENCE_PART_TOLERANCE),
            new Part("list", new Region(148, 124, 300, 40), SEQUENCE_PART_TOLERANCE),
            new Part("bottom_row", new Region(122, 338, 612, 70), SEQUENCE_PART_TOLERANCE));
    private static final Part SYNTHESIS_OUTPUT = new Part("output", new Region(484, 376, 36, 36));
    private static final List<Part> INCUBATOR_PARTS = List.of(
            new Part("egg", new Region(404, 116, 28, 32)),
            new Part("plant_bar", new Region(304, 258, 130, 12)));
    private static final BlockPos PROCESSOR = new BlockPos(4, -60, 0);
    private static final BlockPos SEQUENCER = new BlockPos(12, -60, 0);
    private static final BlockPos PRINTER = new BlockPos(20, -60, 0);
    private static final BlockPos INCUBATOR = new BlockPos(28, -60, 0);
    private static final BlockPos HATCH_PAD = new BlockPos(36, -61, 0);
    // The diamond filter boosts two pristine skulls past a full genome. The third vial is spare.
    private static final int FOSSIL_COUNT = 3;
    private static final int MATTER_COUNT = 16;
    private static final int EGG_SLOT = 0;
    private static final int READOUT_TIMEOUT_TICKS = 120;
    // The golden progress steps. Both machines advance one step per tick.
    private static final int PROCESSOR_PREVIEW_PROGRESS = 100;
    private static final int PRINTER_PREVIEW_PER_MILLE = 200;
    private static final int HATCH_GROWTH_STAGE = 1;
    private static final String HATCH_PICTURE = "m0_lab_hatched_t_rex";
    private static final float SIDE_ANGLE = 90.0F;
    private static final float SIDE_ANGLE_TOLERANCE = 1.0F;
    // A point on the Synthesis tab of SequencerScreen, relative to the 351 x 199 panel.
    private static final int SEQUENCER_PANEL_WIDTH = 351;
    private static final int SYNTHESIS_TAB_X = 305;
    private static final int SYNTHESIS_TAB_Y = 10;
    private static final int LEFT_MOUSE_BUTTON = 0;
    private static final double FULL_GENOME_PERCENT = 100D;
    /** The yaw of a player who looks south; a machine that it places faces north. */
    private static final float SOUTH_YAW = 0.0F;

    /** Runs the lab machine chain and checks its in-game readouts. */
    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(MachineChainClientGameTest.class)) {
            return;
        }
        try (TestSingleplayerContext world = context.worldBuilder()
                .setUseConsistentSettings(true)
                .adjustSettings(ClientGameTestScreenshots::configureWorld)
                .create()) {
            world.getServer().runCommand("tp @p 4.5 -60 -3.5");
            world.getConnection().waitForChunksDownload();
            world.getServer().runCommand("time set noon");
            world.getServer().runCommand("fill 35 -61 -1 37 -61 1 white_concrete");
            Machines machines = world.getServer().computeOnServer(
                    server -> buildLab(server.overworld()));
            Fixture.waitForMachine(context, PROCESSOR, BlockInit.PROCESSOR_MACHINE.block().get());
            Fixture.waitForMachine(context, SEQUENCER, BlockInit.SEQUENCER.block().get());
            Fixture.waitForMachine(context, PRINTER, BlockInit.EGG_PRINTER.block().get());
            Fixture.waitForMachine(context, INCUBATOR, BlockInit.INCUBATOR.get());

            DNAData fossil = pristineFossil();
            processFossils(context, world, machines.processor(), fossil);
            // The Sequencer's rings turn by frame time; with reduced motion they stand still and
            // the tab motion ends at once, so its golden pictures do not depend on the frame rate.
            ModConfigSpec.BooleanValue reducedMotion = context.computeOnClient(
                    client -> MachineHoverBoxClientGameTest.configValue("screen",
                            "reduced_motion"));
            boolean before = context.computeOnClient(client -> reducedMotion.get());
            try {
                context.runOnClient(client -> reducedMotion.set(true));
                sequenceAndSynthesize(context, world, machines, fossil.getStorageName());
            } finally {
                context.runOnClient(client -> reducedMotion.set(before));
            }
            printEgg(context, world, machines);
            incubateEgg(context, world, machines);
            hatchEgg(context, world, machines.incubator());
        }
    }

    private static Machines buildLab(ServerLevel level) {
        ProcessorBlockEntity processor = ProcessorFixtures.place(level, PROCESSOR);
        level.setBlockAndUpdate(PROCESSOR.east(),
                BlockInit.CREATIVE_GENERATOR.get().defaultBlockState());
        SequencerBlockEntity sequencer = placeSequencer(level, SEQUENCER);
        EggPrinterBlockEntity printer = EggPrinterFixtures.place(level, PRINTER);
        IncubatorBlockEntity incubator = placeMachine(
                level, BlockInit.INCUBATOR.get(), INCUBATOR, IncubatorBlockEntity.class);
        incubator.setNestStack(new ItemStack(ItemInit.INCUBATOR_NEST.get()));
        incubator.setLidStack(new ItemStack(ItemInit.INCUBATOR_LID.get()));
        incubator.setBaseStack(new ItemStack(ItemInit.INCUBATOR_ARM_BASE.get()));
        incubator.setArmStack(new ItemStack(ItemInit.INCUBATOR_ARM.get()));
        return new Machines(processor, sequencer, printer, incubator);
    }

    private static <T extends BlockEntity> T placeMachine(ServerLevel level, Block block,
                                                         BlockPos core, Class<T> type) {
        MultiEntityBlock machine = (MultiEntityBlock) block;
        Direction front = Direction.NORTH;
        BlockState state = machine.defaultBlockState().setValue(MultiBlock.FACING, front);
        AABB footprint = machine.getFootprint(core, state);
        for (int row = 0; row < footprint.getYsize(); row++) {
            for (int column = 0; column < footprint.getXsize(); column++) {
                for (int depth = 0; depth < footprint.getZsize(); depth++) {
                    BlockPos pos = core.above(row).relative(Direction.WEST, column)
                            .relative(Direction.SOUTH, depth);
                    BlockState part = state.setValue(MultiBlock.ROWS, row)
                            .setValue(MultiBlock.COLUMNS, column)
                            .setValue(MultiBlock.DEPTH, depth);
                    level.setBlockAndUpdate(pos, part);
                }
            }
        }
        BlockState generator = BlockInit.CREATIVE_GENERATOR.get().defaultBlockState();
        level.setBlockAndUpdate(core.east(), generator);
        BlockEntity placed = level.getBlockEntity(core);
        require(type.isInstance(placed), "Missing " + type.getSimpleName() + " at " + core);
        return type.cast(placed);
    }

    /**
     * Places a finished Sequencer with its master at {@code master}, facing north, as a creative
     * player places its assembled item on the block below: every part and a full buffer. The
     * world's player looks south for the use, so the cells reach west, south and up, as the
     * Sequencer of before the framework did. A Creative Generator goes east of the master.
     * Server thread only.
     *
     * @param level  the server level
     * @param master the master cell
     * @return the Sequencer's master block entity
     */
    static SequencerBlockEntity placeSequencer(ServerLevel level, BlockPos master) {
        ServerPlayer player = level.getServer().getPlayerList().getPlayers().getFirst();
        float yaw = player.getYRot();
        ItemStack held = player.getMainHandItem();
        player.setYRot(SOUTH_YAW);
        player.setItemInHand(InteractionHand.MAIN_HAND,
                new ItemStack(BlockInit.SEQUENCER.assembledItem().get()));
        BlockHitResult top = new BlockHitResult(Vec3.atCenterOf(master), Direction.UP,
                master.below(), false);
        player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, top));
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        player.setYRot(yaw);
        require(level.getBlockEntity(master) instanceof SequencerBlockEntity,
                "Missing the Sequencer at " + master);
        level.setBlockAndUpdate(master.east(), BlockInit.CREATIVE_GENERATOR.get().defaultBlockState());
        return (SequencerBlockEntity) level.getBlockEntity(master);
    }

    private static DNAData pristineFossil() {
        DNAData fossil = new DNAData();
        fossil.setEntityType(EntityInit.TYRANNOSAURUS_REX.get());
        fossil.setQuality(Quality.PRISTINE);
        fossil.setFossilPiece(FossilPiece.TYRANNOSAURUS_SKULL);
        return fossil;
    }

    private static void processFossils(ClientGameTestContext context, TestSingleplayerContext world,
                                       ProcessorBlockEntity processor, DNAData fossil) {
        openMachine(context, world, PROCESSOR);
        world.getServer().runOnServer(server -> loadProcessor(processor, fossil));
        // The chip's ring, the arrow glow and the water flecks move by frame time, also while the
        // server ticks are frozen; with reduced motion they stand still.
        ModConfigSpec.BooleanValue reducedMotion = context.computeOnClient(
                client -> MachineHoverBoxClientGameTest.configValue("screen", "reduced_motion"));
        boolean before = context.computeOnClient(client -> reducedMotion.get());
        try {
            context.runOnClient(client -> reducedMotion.set(true));
            captureFrozenReadout(context, world, MachineChainClientGameTest::isProcessorPreview,
                    new MachineView("m0_lab_processor", PROCESSOR_PANEL, PROCESSOR_PARTS,
                            screen -> screen instanceof ProcessorScreen processorScreen
                                    && isProcessorPreview(processorScreen.getMenu())));
        } finally {
            context.runOnClient(client -> reducedMotion.set(before));
        }
        closeMachine(context, world);
        world.getServer().runOnServer(server -> ProcessorFixtures.turbo(true));
        try {
            world.getServer().waitFor(
                    server -> processor.getItem(ProcessorBlockEntity.SLOT_INPUT).isEmpty(),
                    (FOSSIL_COUNT + 1) * MachineTurbo.RUN_TIME_TICKS);
        } finally {
            world.getServer().runOnServer(server -> ProcessorFixtures.turbo(false));
        }
        world.getServer().runOnServer(server -> checkVials(processor, FOSSIL_COUNT));
    }

    private static void loadProcessor(ProcessorBlockEntity processor, DNAData fossil) {
        processor.setItem(ProcessorBlockEntity.SLOT_FILTER,
                new ItemStack(ItemInit.DIAMOND_FILTER.get()));
        processor.setItem(ProcessorBlockEntity.SLOT_CHIP_UPGRADE,
                new ItemStack(ItemInit.DIAMOND_COMPUTER_CHIP.get()));
        // Prime the tank with one bucket. The next server tick takes the second from its slot.
        processor.getFluidTank().fill(0, Fluids.WATER, 1000, false);
        processor.setItem(ProcessorBlockEntity.SLOT_WATER, new ItemStack(Items.WATER_BUCKET));
        processor.setItem(ProcessorBlockEntity.SLOT_TEST_TUBE,
                new ItemStack(ItemInit.TEST_TUBE_ITEM.get(), FOSSIL_COUNT));
        ItemStack skulls = new ItemStack(ItemInit.FOSSIL_ITEM.get(), FOSSIL_COUNT);
        fossil.saveTo(skulls);
        processor.setItem(ProcessorBlockEntity.SLOT_INPUT, skulls);
    }

    private static void checkVials(ProcessorBlockEntity processor, int expected) {
        int count = 0;
        int end = ProcessorBlockEntity.OUTPUT_SLOT_START + ProcessorBlockEntity.OUTPUT_SLOT_COUNT;
        for (int slot = ProcessorBlockEntity.OUTPUT_SLOT_START; slot < end; slot++) {
            ItemStack stack = processor.getItem(slot);
            if (stack.is(ItemInit.TEST_TUBE_ITEM.get())) {
                DNAData data = stack.get(DataComponentInit.DNA_DATA.get());
                require(data != null && data.getEntityType() == EntityInit.TYRANNOSAURUS_REX.get()
                                && data.getDnaPercentage() > 0D,
                        "Processor output slot " + slot + " lacked a T. rex DNA sample");
                count += stack.getCount();
            }
        }
        require(count == expected, "Expected " + expected + " fossil DNA vials, found "
                + count);
    }

    private static void sequenceAndSynthesize(ClientGameTestContext context,
                                              TestSingleplayerContext world, Machines machines,
                                              String storageName) {
        SequencerBlockEntity sequencer = machines.sequencer();
        sequenceVials(world, machines, storageName);
        openMachine(context, world, SEQUENCER);
        captureReadout(context, new MachineView("m0_lab_sequencer", SEQUENCER_PANEL,
                SEQUENCE_PARTS,
                screen -> screen instanceof SequencerScreen sequencerScreen
                        && hasFullGenome(sequencerScreen.getMenu().storageSlot.getItem(),
                                storageName)));
        beginSynthesis(context, world, sequencer, storageName);
        closeMachine(context, world);
        world.getServer().waitFor(server -> !sequencer.getItem(
                SequencerMachine.SLOT_SYNTHESIS_OUTPUT).isEmpty(), 25);
        world.getServer().runOnServer(server -> {
            ItemStack syringe = sequencer.getItem(SequencerMachine.SLOT_SYNTHESIS_OUTPUT);
            require(DNADataItem.isDinoEmbryo(syringe),
                    "The Sequencer did not make a dinosaur-embryo syringe: " + syringe);
            requireRexData(syringe, "Sequencer synthesis output");
        });
        captureSynthesizedTube(context, world);
    }

    private static void captureSynthesizedTube(ClientGameTestContext context,
                                               TestSingleplayerContext world) {
        openMachine(context, world, SEQUENCER);
        ScreenPoint cursor = context.computeOnClient(
                client -> synthesisTabCursor(client.gui.screen(), client.getWindow()));
        context.getInput().setCursorPos(cursor.x(), cursor.y());
        context.getInput().pressMouse(LEFT_MOUSE_BUTTON);
        world.getConnection().waitForServerboundPackets();
        world.getConnection().waitForClientboundPackets();
        context.waitTicks(2);
        captureReadout(context, new MachineView("m0_lab_sequencer_synthesis", SEQUENCER_PANEL,
                List.of(SYNTHESIS_OUTPUT),
                screen -> screen instanceof SequencerScreen sequencerScreen
                        && showsRexTube(sequencerScreen.getMenu())));
        closeMachine(context, world);
    }

    private static ScreenPoint synthesisTabCursor(Screen screen, Window window) {
        require(screen instanceof SequencerScreen, "Expected the Sequencer screen for synthesis");
        int guiX = (screen.width - SEQUENCER_PANEL_WIDTH) / 2 + SYNTHESIS_TAB_X;
        int guiY = ((SequencerScreen) screen).topPos() + SYNTHESIS_TAB_Y;
        return new ScreenPoint(
                (double) guiX * window.getScreenWidth() / window.getGuiScaledWidth(),
                (double) guiY * window.getScreenHeight() / window.getGuiScaledHeight());
    }

    private static boolean showsRexTube(SequencerMenu menu) {
        ItemStack stack = menu.synthesisOutputDisplaySlot.getItem();
        return menu.synthesisOutputDisplaySlot.isActive()
                && DNADataItem.isDinoEmbryo(stack) && hasRexData(stack);
    }

    private static void sequenceVials(TestSingleplayerContext world, Machines machines,
                                      String storageName) {
        SequencerBlockEntity sequencer = machines.sequencer();
        world.getServer().runOnServer(server -> loadSequencer(sequencer));
        int sequencedVials = 0;
        do {
            world.getServer().runOnServer(server -> transferVial(machines));
            int expected = ++sequencedVials;
            world.getServer().waitFor(server -> sequencer.getItem(
                    SequencerMachine.SLOT_EMPTY_VIAL_OUTPUT).getCount() >= expected, 210);
            world.getServer().runOnServer(
                    server -> checkSequencedVials(sequencer, expected, storageName));
        } while (!world.getServer().computeOnServer(server -> hasFullGenome(
                sequencer.getItem(SequencerMachine.SLOT_STORAGE), storageName)));
        int spare = FOSSIL_COUNT - sequencedVials;
        require(spare == 1, "Expected one spare vial after filling the drive");
        world.getServer().runOnServer(server -> checkVials(machines.processor(), spare));
    }

    private static void checkSequencedVials(SequencerBlockEntity sequencer, int expectedVials,
                                            String storageName) {
        int output = sequencer.getItem(SequencerMachine.SLOT_EMPTY_VIAL_OUTPUT).getCount();
        if (output != expectedVials || !sequencer.getItem(SequencerMachine.SLOT_DNA_INPUT)
                .isEmpty()) {
            var drive = sequencer.getItem(SequencerMachine.SLOT_STORAGE);
            double percent = DriveData.fromStack(drive).percent(storageName);
            throw new IllegalStateException("Sequencer did not finish " + expectedVials
                    + " DNA vials. Empty vials: " + output + ". Stored DNA: " + percent + "%");
        }
    }

    private static void loadSequencer(SequencerBlockEntity sequencer) {
        sequencer.setItem(SequencerMachine.SLOT_STORAGE, new ItemStack(ItemInit.SSD.get()));
        sequencer.setItem(SequencerMachine.SLOT_CHIP,
                new ItemStack(ItemInit.DEV_COMPUTER_CHIP.get()));
        sequencer.setItem(SequencerMachine.SLOT_WATER, new ItemStack(Items.WATER_BUCKET));
        sequencer.setItem(SequencerMachine.SLOT_BONE_MATTER,
                new ItemStack(Items.BONE_MEAL, MATTER_COUNT));
        sequencer.setItem(SequencerMachine.SLOT_SUGAR,
                new ItemStack(Items.SUGAR, MATTER_COUNT));
        sequencer.setItem(SequencerMachine.SLOT_PLANT_MATTER,
                new ItemStack(Items.OAK_LEAVES, MATTER_COUNT));
        sequencer.setItem(SequencerMachine.SLOT_EMBRYO_INPUT, SequencerPlayer.birdEmbryo());
    }

    private static void transferVial(Machines machines) {
        SequencerBlockEntity sequencer = machines.sequencer();
        require(sequencer.getItem(SequencerMachine.SLOT_DNA_INPUT).isEmpty(),
                "The Sequencer still has the previous vial in its DNA input");
        ProcessorBlockEntity processor = machines.processor();
        int end = ProcessorBlockEntity.OUTPUT_SLOT_START + ProcessorBlockEntity.OUTPUT_SLOT_COUNT;
        for (int slot = ProcessorBlockEntity.OUTPUT_SLOT_START; slot < end; slot++) {
            ItemStack stack = processor.getItem(slot);
            if (stack.is(ItemInit.TEST_TUBE_ITEM.get())
                    && stack.has(DataComponentInit.DNA_DATA.get())) {
                ItemStack vial = processor.removeItem(slot, 1);
                sequencer.setItem(SequencerMachine.SLOT_DNA_INPUT, vial);
                return;
            }
        }
        throw new IllegalStateException("No fossil DNA vial left to transfer from the Processor");
    }

    private static boolean hasFullGenome(ItemStack drive, String storageName) {
        DriveData.Entry entry = DriveData.fromStack(drive).entry(storageName);
        return entry != null && entry.entityType() == EntityInit.TYRANNOSAURUS_REX.get()
                && entry.percentHundredths() >= DriveData.FULL_HUNDREDTHS;
    }

    /**
     * The wish of a T. rex at a 100 % share with no donor, in the form that the server's edit check
     * takes (F1.5 decision 8): the base share in the base percentage, only donors in the entity
     * list.
     */
    private static DinoData chooseSpecies(SequencerBlockEntity sequencer, String storageName) {
        ItemStack drive = sequencer.getItem(SequencerMachine.SLOT_STORAGE);
        require(hasFullGenome(drive, storageName), "Sequencer drive never reached 100% T. rex DNA");
        DriveData.Entry genome = DriveData.fromStack(drive).entry(storageName);
        DinoData selection = new DinoData();
        selection.setBaseDino(genome.entityType());
        selection.setBasePercentage(FULL_GENOME_PERCENT);
        return selection;
    }

    private static void beginSynthesis(ClientGameTestContext context, TestSingleplayerContext world,
                                      SequencerBlockEntity sequencer, String storageName) {
        DinoData selection = world.getServer().computeOnServer(
                server -> chooseSpecies(sequencer, storageName));
        context.runOnClient(client -> ((SequencerScreen) client.gui.screen())
                .sendUpdate(selection));
        world.getConnection().waitForServerboundPackets();
        world.getServer().runOnServer(server -> require(
                sequencer.getDinoData().getBaseDino() == EntityInit.TYRANNOSAURUS_REX.get()
                        && sequencer.getDinoData().getBasePercentage() == FULL_GENOME_PERCENT
                        && sequencer.getDinoData().getEntityPercentages().isEmpty(),
                "The Sequencer did not accept the T. rex genome edit packet"));
        SequencerPlayer player = new SequencerPlayer(new PlayerInput(context, world));
        player.tab(SequencerPlayer.SYNTHESIS_TAB_X);
        player.begin();
        world.getServer().runOnServer(server -> require(sequencer.isSynthesizing(),
                "Sequencer Begin did not start T. rex synthesis"));
    }

    private static void printEgg(ClientGameTestContext context, TestSingleplayerContext world,
                                 Machines machines) {
        EggPrinterBlockEntity printer = machines.printer();
        openMachine(context, world, PRINTER);
        world.getServer().runOnServer(server -> loadPrinter(printer, machines.sequencer()));
        captureFrozenReadout(context, world, MachineChainClientGameTest::isPrinterPreview,
                MachineView.untemplated("m0_lab_egg_printer",
                        screen -> screen instanceof EggPrinterScreen printerScreen
                                && isPrinterPreview(printerScreen.getMenu())));
        closeMachine(context, world);
        world.getServer().waitFor(server -> !printer.getItem(
                EggPrinterMachine.SLOT_EGG_OUTPUT).isEmpty(), 20);
        world.getServer().runOnServer(server -> {
            require(printer.getItem(EggPrinterMachine.SLOT_EGG_OUTPUT)
                            .is(ItemInit.UNINCUBATED_EGG.get())
                            && printer.getItem(EggPrinterMachine.SLOT_SYRINGE_OUTPUT)
                                    .is(ItemInit.SYRINGE.get())
                            && printer.getItem(EggPrinterMachine.SLOT_SYRINGE).isEmpty(),
                    "Egg Printer did not print an unincubated egg and return an empty syringe");
            requireRexData(printer.getItem(EggPrinterMachine.SLOT_EGG_OUTPUT), "Printed egg");
        });
        captureMachine(context, world, PRINTER, MachineView.untemplated("m0_lab_egg_printer_done",
                screen -> screen instanceof EggPrinterScreen printerScreen
                        && showsPrintedEgg(printerScreen)));
    }

    private static boolean showsPrintedEgg(EggPrinterScreen screen) {
        return screen.getMenu().printState() == PrintState.DONE
                && screen.getMenu().getSlot(EggPrinterMachine.SLOT_EGG_OUTPUT)
                        .getItem().is(ItemInit.UNINCUBATED_EGG.get())
                && screen.getMenu().getSlot(EggPrinterMachine.SLOT_SYRINGE_OUTPUT)
                        .getItem().is(ItemInit.SYRINGE.get());
    }

    /** Moves the synthesized syringe from the Sequencer into the printer, as a player does. */
    private static void loadPrinter(EggPrinterBlockEntity printer,
                                    SequencerBlockEntity sequencer) {
        printer.getEnergyStorage().setEnergy(printer.getEnergyStorage().getCapacity());
        printer.setItem(EggPrinterMachine.SLOT_CHIP, new ItemStack(ItemInit.DEV_COMPUTER_CHIP.get()));
        printer.setItem(EggPrinterMachine.SLOT_SENSOR, new ItemStack(ItemInit.LEVELING_SENSOR.get()));
        ItemStack syringe = sequencer.removeItem(SequencerMachine.SLOT_SYNTHESIS_OUTPUT, 1);
        require(printer.canPlaceItem(EggPrinterMachine.SLOT_SYRINGE, syringe),
                "The Egg Printer refuses the synthesized syringe " + syringe);
        printer.setItem(EggPrinterMachine.SLOT_SYRINGE, syringe);
        printer.setItem(EggPrinterMachine.SLOT_BONE_MEAL,
                new ItemStack(Items.BONE_MEAL, MATTER_COUNT + 8));
    }

    private static void incubateEgg(ClientGameTestContext context, TestSingleplayerContext world,
                                    Machines machines) {
        IncubatorBlockEntity incubator = machines.incubator();
        world.getServer().runOnServer(server -> loadIncubator(machines));
        world.getServer().waitFor(server -> {
            var data = DinoData.fromStack(incubator.getItem(EGG_SLOT));
            return data != null && data.getIncubationProgress() >= 0.25;
        }, 60);
        world.getServer().runOnServer(server -> requireIncubating(incubator));
        captureMachine(context, world, INCUBATOR, new MachineView("m0_lab_incubator",
                INCUBATOR_PANEL, INCUBATOR_PARTS,
                screen -> screen instanceof IncubatorScreen incubatorScreen
                        && incubatorScreen.getMenu().getSlot(1).getItem()
                                .is(ItemInit.UNINCUBATED_EGG.get())));
        world.getServer().waitFor(server ->
                incubator.getItem(EGG_SLOT).is(ItemInit.INCUBATED_EGG.get()), 160);
    }

    /** Moves the printed egg straight into the Incubator: the egg has no crafting step. */
    private static void loadIncubator(Machines machines) {
        ItemStack unincubated =
                machines.printer().removeItem(EggPrinterMachine.SLOT_EGG_OUTPUT, 1);
        require(unincubated.is(ItemInit.UNINCUBATED_EGG.get()), "The printer made " + unincubated);
        requireRexData(unincubated, "Printed egg");
        IncubatorBlockEntity incubator = machines.incubator();
        incubator.setBulbStack(new ItemStack(ItemInit.DEV_BULB.get()));
        incubator.setItem(IncubatorBlockEntity.SLOT_PLANT_MATTER,
                new ItemStack(Items.OAK_LEAVES, MATTER_COUNT));
        incubator.setItem(EGG_SLOT, unincubated);
        incubator.updateSlot(EGG_SLOT + 1, 76, 49);
    }

    private static void requireIncubating(IncubatorBlockEntity incubator) {
        ItemStack egg = incubator.getItem(EGG_SLOT);
        require(egg.is(ItemInit.UNINCUBATED_EGG.get()), "Incubator lost the unincubated egg");
        requireRexData(egg, "Incubating egg");
        require(DinoData.fromStack(egg).getIncubationProgress() > 0D,
                "Incubator did not begin incubating the T. rex egg");
    }

    private static void hatchEgg(ClientGameTestContext context, TestSingleplayerContext world,
                                 IncubatorBlockEntity incubator) {
        TestServerConnection connection = world.getConnection();
        world.getServer().runOnServer(server -> {
            require(server.overworld().getEntities(EntityInit.TYRANNOSAURUS_REX.get(),
                    Entity::isAlive).isEmpty(), "A T. rex already existed before using the egg");
            ItemStack egg = incubator.removeItem(EGG_SLOT, 1);
            require(egg.is(ItemInit.INCUBATED_EGG.get()),
                    "Incubator did not finish the T. rex egg");
            requireRexData(egg, "Incubated egg");
            connection.getServerPlayer().setItemInHand(InteractionHand.MAIN_HAND, egg);
        });
        world.getServer().runCommand("tp @p 36.5 -60 -3.5 facing 36.5 -60 0.5");
        useBlock(context, world, new BlockHitResult(Vec3.atBottomCenterOf(HATCH_PAD.above()),
                Direction.UP, HATCH_PAD, false));
        UUID baby = world.getServer().computeOnServer(
                server -> checkHatchedRex(server.overworld()));
        captureHatchedRex(context, world, baby);
    }

    private static UUID checkHatchedRex(ServerLevel level) {
        var placed = level.getEntities(EntityInit.PLACED_EGG.get(),
                new AABB(HATCH_PAD.above()).inflate(1), Entity::isAlive);
        require(placed.size() == 1, "Expected one placed egg at " + HATCH_PAD);
        var ready = EggTestSupport.sureEgg(placed.getFirst());
        require(ready.completeHatchNow() == HatchResult.HATCHED, "The T. rex egg did not hatch");
        List<? extends TyrannosaurusRexEntity> hatchlings = level.getEntities(
                EntityInit.TYRANNOSAURUS_REX.get(),
                rex -> rex.isAlive()
                        && rex.getDinoData().getBaseDino() == EntityInit.TYRANNOSAURUS_REX.get());
        require(hatchlings.size() == 1 && hatchlings.getFirst().position()
                        .distanceTo(Vec3.atBottomCenterOf(HATCH_PAD.above())) < 5D,
                "Using the incubated egg did not hatch one live T. rex beside " + HATCH_PAD);
        TyrannosaurusRexEntity baby = hatchlings.getFirst();
        int stage = baby.getGrowthStage();
        require(stage == HATCH_GROWTH_STAGE, "Expected a baby T. rex, growth stage "
                + HATCH_GROWTH_STAGE + ", found " + stage);
        // Keep the verified hatchling on the pad while it climbs out and the shell clears.
        baby.setNoAi(true);
        baby.setDeltaMovement(Vec3.ZERO);
        return baby.getUUID();
    }

    private static void captureHatchedRex(ClientGameTestContext context,
                                          TestSingleplayerContext world, UUID baby) {
        world.getServer().runCommand("item replace entity @p weapon.mainhand with minecraft:air");
        world.getServer().waitFor(server -> server.overworld()
                .getEntities(EntityInit.EGG_SHELL.get(), Entity::isAlive).isEmpty());
        world.getConnection().waitForClientboundEntityUpdates(EntityInit.TYRANNOSAURUS_REX.get());
        float yaw = context.computeOnClient(client ->
                hatchlingYaw(client.level.entitiesForRendering(), baby));
        // Two blocks to the animal's left, looking down from eye height at its midsection.
        world.getServer().runCommand(String.format(Locale.ROOT,
                "execute at %s rotated %.3f 0 run tp @p ^2 ^ ^ %.3f 29",
                baby, yaw, yaw + SIDE_ANGLE));
        waitForCamera(context, world);
        float angle = context.computeOnClient(client -> Mth.degreesDifferenceAbs(
                client.player.getYRot(), hatchlingYaw(client.level.entitiesForRendering(), baby)));
        require(Math.abs(angle - SIDE_ANGLE) <= SIDE_ANGLE_TOLERANCE,
                "The hatched T. rex is " + angle + " degrees from the camera heading");
        require(context.computeOnClient(client -> client.player.getMainHandItem().isEmpty()),
                "The player's hand must be empty for the T. rex picture");
        ClientGameTestScreenshots.requireEntityInView(context, baby, HATCH_PICTURE);
        ClientGameTestScreenshots.capture(context, HATCH_PICTURE);
    }

    private static float hatchlingYaw(Iterable<Entity> entities, UUID baby) {
        for (Entity entity : entities) {
            if (entity instanceof TyrannosaurusRexEntity rex && rex.getUUID().equals(baby)
                    && rex.getType() == EntityInit.TYRANNOSAURUS_REX.get() && rex.isAlive()) {
                require(rex.getGrowthStage() == HATCH_GROWTH_STAGE && rex.eggClimbPose(0F) == null,
                        "Expected a standing baby T. rex for " + HATCH_PICTURE);
                return rex.yBodyRot;
            }
        }
        throw new IllegalStateException("The client did not track the live T. rex " + baby);
    }

    private static void requireRexData(ItemStack stack, String stage) {
        require(hasRexData(stack), stage + " lacked T. rex data (found " + stack + ")");
    }

    private static boolean hasRexData(ItemStack stack) {
        DinoData data = DinoData.fromStack(stack);
        return data != null && data.getBaseDino() == EntityInit.TYRANNOSAURUS_REX.get();
    }

    private static void captureMachine(ClientGameTestContext context, TestSingleplayerContext world,
                                       BlockPos core, MachineView view) {
        openMachine(context, world, core);
        captureReadout(context, view);
        closeMachine(context, world);
    }

    private static void openMachine(ClientGameTestContext context, TestSingleplayerContext world,
                                    BlockPos core) {
        double x = core.getX() + 0.5D;
        world.getServer().runCommand("execute anchored eyes run tp @p " + x
                + " -60 -2.5 facing " + x + " -59.5 0.0");
        waitForCamera(context, world);
        Vec3 front = Vec3.atBottomCenterOf(core).add(0D, 0.5D, -0.5D);
        useBlock(context, world, new BlockHitResult(front, Direction.NORTH, core, false));
    }

    private static void captureReadout(ClientGameTestContext context, MachineView view) {
        context.getInput().setCursorPos(2D, 2D);
        context.waitFor(client -> view.readout().test(client.gui.screen()), READOUT_TIMEOUT_TICKS);
        if (view.region() == null) {
            ClientGameTestScreenshots.capture(context, view.screenshot());
            return;
        }
        ClientGameTestScreenshots.captureAndCompare(context, view.screenshot(), view.region(),
                view.parts());
    }

    /**
     * Captures a running machine at one exact progress step. Every compared region takes a new
     * frame some ticks after the last, so block entities stay frozen until all are compared.
     */
    private static void captureFrozenReadout(ClientGameTestContext context,
                                             TestSingleplayerContext world,
                                             Predicate<AbstractContainerMenu> preview,
                                             MachineView view) {
        TestServerConnection connection = world.getConnection();
        world.getServer().waitFor(
                server -> preview.test(connection.getServerPlayer().containerMenu),
                READOUT_TIMEOUT_TICKS);
        world.getServer().runCommand("tick freeze");
        captureReadout(context, view);
        world.getServer().runCommand("tick unfreeze");
    }

    private static boolean isProcessorPreview(AbstractContainerMenu menu) {
        return menu instanceof ProcessorMenu processor && processor.ticksLeft()
                == NublarConfig.processorRunTimeTicks(3) - PROCESSOR_PREVIEW_PROGRESS;
    }

    private static boolean isPrinterPreview(AbstractContainerMenu menu) {
        return menu instanceof EggPrinterMenu printer && printer.data(
                MachineMenu.DATA_FIRST_TASK) == PRINTER_PREVIEW_PER_MILLE;
    }

    private static void closeMachine(ClientGameTestContext context, TestSingleplayerContext world) {
        context.runOnClient(client -> client.gui.screen().onClose());
        world.getConnection().waitForServerboundPackets();
    }

    private static void waitForCamera(ClientGameTestContext context,
                                      TestSingleplayerContext world) {
        world.getConnection().waitForClientboundPackets();
        world.getConnection().waitForChunksRender();
        context.waitTicks(2);
    }

    private static void useBlock(ClientGameTestContext context, TestSingleplayerContext world,
                                 BlockHitResult hit) {
        world.getConnection().waitForClientboundPackets();
        context.runOnClient(client -> client.gameMode.useItemOn(
                client.player, InteractionHand.MAIN_HAND, hit));
        world.getConnection().waitForServerboundPackets();
        world.getConnection().waitForClientboundPackets();
        context.waitTicks(2);
    }

    private static void require(boolean passed, String message) {
        if (!passed) {
            throw new IllegalStateException(message);
        }
    }

    /** A machine screen's picture; the region is null for a picture with no template. */
    private record MachineView(String screenshot, @Nullable Region region, List<Part> parts,
                               Predicate<Screen> readout) {
        static MachineView untemplated(String screenshot, Predicate<Screen> readout) {
            return new MachineView(screenshot, null, List.of(), readout);
        }
    }

    private record ScreenPoint(double x, double y) {
    }

    private record Machines(ProcessorBlockEntity processor, SequencerBlockEntity sequencer,
                            EggPrinterBlockEntity printer, IncubatorBlockEntity incubator) {
    }
}
