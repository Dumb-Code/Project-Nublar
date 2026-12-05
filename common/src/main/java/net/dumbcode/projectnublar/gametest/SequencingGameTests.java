package net.dumbcode.projectnublar.gametest;

import java.util.Map;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DnaSource;
import net.dumbcode.projectnublar.api.dinosaur.DnaState;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.block.entity.SequencerMenu;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests;
import net.dumbcode.projectnublar.gametest.machine.SequencerGameTests;
import net.dumbcode.projectnublar.machine.rule.MachineIssue;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.dumbcode.projectnublar.sequencer.rule.SequenceRun;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.parrot.Parrot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;

/**
 * GameTests of the Sequencer's sequencing run (F1.4 Task 4): a sample adds its DNA to the drive
 * entry of its species and variant and its empty tube or syringe comes back; the drive sets the run
 * time and the draw; a run with no power pauses; a run with no room in the leftover slot holds at
 * its end; a run survives a save; a swapped drive or sample starts the run again; a missing input
 * raises {@code NO_INPUT}; and the drive slot holds one drive.
 *
 * <p>The samples and the drive data are made and read here with {@code DNAData} and {@code
 * DriveData}, so the class lives in {@code gametest}, whose dependency on {@code api.dinosaur}
 * closes no new package cycle ({@code ArchitectureTest}); {@code gametest.machine} may not name
 * those types. For the same reason it names no class of the {@code machine} package: it reads the
 * progress through {@link SequencerBlockEntity#sequencerData()} and the issues through {@code
 * issueMask()}.
 *
 * <p>Every test uses the herd arena template and {@code minecraft:default}. {@code GameTestInit}
 * registers the bodies, and {@code ModGameTestProvider} writes their test instances.
 */
public final class SequencingGameTests {
    /** The arena's floor top, where a machine's lowest cells stand. */
    private static final int FLOOR_Y = 1;

    /** The config key of the Hard Drive's run time ({@code sequencer.drive_seconds}). */
    private static final String HARD_DRIVE_KEY = "hard_drive";

    /** The config key of the SSD's run time. */
    private static final String SSD_KEY = "ssd";

    /** The dev SSD's own run time in ticks, which no config key sets (decision 6). */
    private static final int DEV_SSD_TICKS = 10;

    /** The master cell of the Sequencer in most tests. */
    private static final BlockPos MASTER = new BlockPos(6, FLOOR_Y, 6);

    /** The master cell of the second Sequencer of a test. */
    private static final BlockPos SECOND_MASTER = new BlockPos(12, FLOOR_Y, 6);

    /** The ticks after a slot change by which the rules have run. */
    private static final int RULES_TICKS = 3;

    /** The ticks over which a power test measures the buffer. */
    private static final int MEASURE_TICKS = 5;

    /** The ticks before or after a run's end at which a timing test reads the drive. */
    private static final int TIMING_MARGIN_TICKS = 5;

    /** The ticks past a run's end by which a run with no room holds. */
    private static final int HOLD_TICKS = 10;

    /** The ticks after the leftover slot gets room by which a held run has ended. */
    private static final int HELD_END_TICKS = 2;

    /** The ticks after which a test changes something in the middle of an SSD run. */
    private static final int MID_RUN_TICKS = 40;

    /**
     * The ticks with no power after which a test reads the paused run: more than the framework's
     * power stall grace of 20 ticks.
     */
    private static final int STALL_TICKS = 30;

    /** The ticks after the power comes back at which the run has gone on from where it was. */
    private static final int RESUME_TICKS = 10;

    /** The ticks in which a hopper moves several items: one item each 8 ticks. */
    private static final int HOPPER_TICKS = 50;

    /** The items of a stack that a player or a hopper puts in. */
    private static final int SMALL_STACK = 5;

    /** The DNA of most samples: 40 % of a genome, as a fraction. */
    private static final double FORTY_PERCENT = 0.4;

    private static final int FORTY_PERCENT_HUNDREDTHS = 4_000;

    /** The DNA that a drive holds before some tests: half a genome. */
    private static final double HALF = 0.5;

    private static final int HALF_HUNDREDTHS = 5_000;

    /** The DNA of a second sample: 30 % of a genome. */
    private static final double THIRTY_PERCENT = 0.3;

    private static final int THIRTY_PERCENT_HUNDREDTHS = 3_000;

    /** The DNA of the second parrot colour: 60 % of a genome. */
    private static final double SIXTY_PERCENT = 0.6;

    private static final int SIXTY_PERCENT_HUNDREDTHS = 6_000;

    /** The tolerance of a biome share. */
    private static final double SHARE_TOLERANCE = 1.0E-9;

    /** The inventory index of the player's first hotbar slot. */
    private static final int HOTBAR_FIRST = 0;

    private SequencingGameTests() {
        throw new AssertionError("No instances");
    }

    /**
     * A tube of 40 % Tyrannosaurus DNA, sequenced on an SSD, adds 40 % to the drive entry, and the
     * leftover slot gets one plain test tube with no data component.
     */
    public static void aTubeAddsItsPercentAndTheEmptyTubeComesBack(GameTestHelper helper) {
        ItemStack tube = tube(EntityInit.TYRANNOSAURUS_REX.get(), FORTY_PERCENT);
        assertOneRun(helper, tube, FORTY_PERCENT_HUNDREDTHS, ItemInit.TEST_TUBE_ITEM.get());
    }

    /**
     * A syringe of 40 % cow DNA adds 40 % to the cow entry, and the leftover slot gets one plain
     * syringe with no data component.
     */
    public static void aSyringeAddsItsPercentAndTheEmptySyringeComesBack(GameTestHelper helper) {
        DNAData cow = dna(EntityTypes.COW, FORTY_PERCENT);
        cow.setSource(DnaSource.SYRINGE);
        ItemStack syringe = sample(ItemInit.SYRINGE.get(), cow);
        assertOneRun(helper, syringe, FORTY_PERCENT_HUNDREDTHS, ItemInit.SYRINGE.get());
    }

    /** Runs one sample on an SSD and checks the drive entry, the input and the leftover. */
    private static void assertOneRun(
            GameTestHelper helper, ItemStack sample, int hundredths, Item empty) {
        String id = storageName(sample);
        SequencerBlockEntity sequencer =
                placePowered(helper, MASTER, new ItemStack(ItemInit.SSD.get()));
        sequencer.setItem(SequencerMachine.SLOT_DNA_INPUT, sample);
        helper.succeedWhen(() -> {
            helper.assertValueEqual(
                    drive(sequencer).percentHundredths(id), hundredths, "DNA of " + id);
            helper.assertTrue(
                    sequencer.getItem(SequencerMachine.SLOT_DNA_INPUT).isEmpty(),
                    "the sample is still in the input slot");
            assertPlainStack(
                    helper,
                    sequencer.getItem(SequencerMachine.SLOT_EMPTY_VIAL_OUTPUT),
                    empty,
                    1,
                    "the leftover slot");
        });
    }

    /**
     * A drive with 50 % Tyrannosaurus DNA and a 30 % tube: a second tube of the same species put in
     * the middle of the run does not set the run back; the first run gives 80 % and the second
     * stops at 100 %. Two plain tubes come back.
     */
    public static void aSecondTubeAddsAndNeverResets(GameTestHelper helper) {
        EntityType<?> rex = EntityInit.TYRANNOSAURUS_REX.get();
        ItemStack drive = new ItemStack(ItemInit.SSD.get());
        DriveData.EMPTY.withSample(dna(rex, HALF)).saveTo(drive);
        SequencerBlockEntity sequencer = placePowered(helper, MASTER, drive);
        ItemStack tube = tube(rex, THIRTY_PERCENT);
        String id = storageName(tube);
        sequencer.setItem(SequencerMachine.SLOT_DNA_INPUT, tube.copy());
        int[] before = new int[1];

        helper.startSequence()
                .thenExecuteAfter(
                        MID_RUN_TICKS,
                        () -> {
                            before[0] = progress(sequencer);
                            sequencer.setItem(
                                    SequencerMachine.SLOT_DNA_INPUT, tube.copyWithCount(2));
                            helper.assertTrue(
                                    before[0] > 0 && progress(sequencer) == before[0],
                                    "a second tube set the run from "
                                            + before[0]
                                            + " to "
                                            + progress(sequencer));
                        })
                .thenWaitUntil(() ->
                        helper.assertValueEqual(
                                drive(sequencer).percentHundredths(id),
                                HALF_HUNDREDTHS + THIRTY_PERCENT_HUNDREDTHS,
                                "DNA after the first tube"))
                .thenWaitUntil(() ->
                        helper.assertValueEqual(
                                drive(sequencer).percentHundredths(id),
                                DriveData.FULL_HUNDREDTHS,
                                "DNA after the second tube"))
                .thenExecute(() ->
                        assertPlainStack(
                                helper,
                                sequencer.getItem(SequencerMachine.SLOT_EMPTY_VIAL_OUTPUT),
                                ItemInit.TEST_TUBE_ITEM.get(),
                                2,
                                "the leftover slot"))
                .thenSucceed();
    }

    /**
     * A red-blue parrot syringe (40 %) and then a green one (60 %) give two drive entries, one per
     * colour, each with its own percent.
     */
    public static void twoParrotColoursGiveTwoEntries(GameTestHelper helper) {
        ItemStack red = parrot(Parrot.Variant.RED_BLUE, FORTY_PERCENT);
        ItemStack green = parrot(Parrot.Variant.GREEN, SIXTY_PERCENT);
        String redId = storageName(red);
        String greenId = storageName(green);
        SequencerBlockEntity sequencer =
                placePowered(helper, MASTER, new ItemStack(ItemInit.SSD.get()));
        sequencer.setItem(SequencerMachine.SLOT_DNA_INPUT, red);

        helper.startSequence()
                .thenWaitUntil(() ->
                        helper.assertValueEqual(
                                drive(sequencer).percentHundredths(redId),
                                FORTY_PERCENT_HUNDREDTHS,
                                "DNA of " + redId))
                .thenExecute(() -> sequencer.setItem(SequencerMachine.SLOT_DNA_INPUT, green))
                .thenWaitUntil(() ->
                        helper.assertValueEqual(
                                drive(sequencer).percentHundredths(greenId),
                                SIXTY_PERCENT_HUNDREDTHS,
                                "DNA of " + greenId))
                .thenExecute(() -> {
                    DriveData data = drive(sequencer);
                    helper.assertValueEqual(
                            data.percentHundredths(redId),
                            FORTY_PERCENT_HUNDREDTHS,
                            "DNA of " + redId + " after the green parrot");
                    helper.assertValueEqual(data.ids().size(), 2, "drive entries");
                })
                .thenSucceed();
    }

    /**
     * A drive with 50 % Tyrannosaurus DNA from forest fossils and a 30 % tube from a desert fossil:
     * the biome share goes from all forest to 50/80 forest and 30/80 desert.
     */
    public static void aDesertFossilTubeChangesTheBiomeShare(GameTestHelper helper) {
        EntityType<?> rex = EntityInit.TYRANNOSAURUS_REX.get();
        ItemStack drive = new ItemStack(ItemInit.SSD.get());
        DriveData.EMPTY.withSample(fossilDna(rex, HALF, BiomeGroup.FOREST)).saveTo(drive);
        SequencerBlockEntity sequencer = placePowered(helper, MASTER, drive);
        helper.assertValueEqual(
                drive(sequencer).biomeShare(rex), Map.of(BiomeGroup.FOREST, 1.0), "share before");
        ItemStack desert =
                sample(
                        ItemInit.TEST_TUBE_ITEM.get(),
                        fossilDna(rex, THIRTY_PERCENT, BiomeGroup.DESERT));
        sequencer.setItem(SequencerMachine.SLOT_DNA_INPUT, desert);
        double total = HALF_HUNDREDTHS + THIRTY_PERCENT_HUNDREDTHS;

        helper.succeedWhen(() -> {
            Map<BiomeGroup, Double> share = drive(sequencer).biomeShare(rex);
            helper.assertTrue(
                    share.size() == 2
                            && near(share.get(BiomeGroup.FOREST), HALF_HUNDREDTHS / total)
                            && near(
                                    share.get(BiomeGroup.DESERT),
                                    THIRTY_PERCENT_HUNDREDTHS / total),
                    "biome share " + share);
        });
    }

    /**
     * An Unidentified amber tube whose hidden species is the Velociraptor adds its 40 % to the
     * Velociraptor entry, and the entry names the Velociraptor.
     */
    public static void anAmberTubeAddsToItsSpeciesAndTheEntryNamesIt(GameTestHelper helper) {
        EntityType<?> raptor = EntityInit.VELOCIRAPTOR.get();
        DNAData amber = dna(raptor, FORTY_PERCENT);
        amber.setSource(DnaSource.AMBER);
        amber.setState(DnaState.UNIDENTIFIED);
        ItemStack tube = sample(ItemInit.TEST_TUBE_ITEM.get(), amber);
        String id = storageName(tube);
        SequencerBlockEntity sequencer =
                placePowered(helper, MASTER, new ItemStack(ItemInit.SSD.get()));
        sequencer.setItem(SequencerMachine.SLOT_DNA_INPUT, tube);

        helper.succeedWhen(() -> {
            DriveData.Entry entry = drive(sequencer).entry(id);
            helper.assertTrue(
                    entry != null
                            && entry.entityType() == raptor
                            && entry.percentHundredths() == FORTY_PERCENT_HUNDREDTHS,
                    "the drive entry " + id + " is " + entry);
        });
    }

    /**
     * The same sample runs on a Hard Drive and on an SSD: the run times are the config times (10 s
     * and 5 s by default). The SSD's drive holds no DNA a little before its time and holds it a
     * little after; the Hard Drive's holds none then and holds it a little after its own time.
     */
    public static void aHardDriveTakesTenSecondsAndAnSsdFive(GameTestHelper helper) {
        int hardDriveTicks = configRunTicks(HARD_DRIVE_KEY);
        int ssdTicks = configRunTicks(SSD_KEY);
        SequencerBlockEntity hardDrive =
                placePowered(helper, MASTER, new ItemStack(ItemInit.HARD_DRIVE.get()));
        SequencerBlockEntity ssd =
                placePowered(helper, SECOND_MASTER, new ItemStack(ItemInit.SSD.get()));
        ItemStack tube = tube(EntityInit.TYRANNOSAURUS_REX.get(), FORTY_PERCENT);
        String id = storageName(tube);
        hardDrive.setItem(SequencerMachine.SLOT_DNA_INPUT, tube.copy());
        ssd.setItem(SequencerMachine.SLOT_DNA_INPUT, tube.copy());
        helper.assertValueEqual(runTime(hardDrive), hardDriveTicks, "Hard Drive run time");
        helper.assertValueEqual(runTime(ssd), ssdTicks, "SSD run time");

        helper.startSequence()
                .thenExecuteAfter(
                        ssdTicks - TIMING_MARGIN_TICKS,
                        () -> assertDna(helper, ssd, id, 0, "on the SSD before its time"))
                .thenExecuteAfter(
                        2 * TIMING_MARGIN_TICKS,
                        () -> {
                            assertDna(helper, ssd, id, FORTY_PERCENT_HUNDREDTHS, "on the SSD");
                            assertDna(helper, hardDrive, id, 0, "on the Hard Drive at that time");
                        })
                .thenExecuteAfter(
                        hardDriveTicks - ssdTicks,
                        () ->
                                assertDna(
                                        helper,
                                        hardDrive,
                                        id,
                                        FORTY_PERCENT_HUNDREDTHS,
                                        "on the Hard Drive"))
                .thenSucceed();
    }

    /**
     * Two Sequencers with full buffers and no generator, one with a Hard Drive and one with an SSD:
     * with no sample, the draw is 0 and the buffers stay full; with a sample, each buffer falls by
     * its draw on each tick: 20 FE with the Hard Drive and 42 with the SSD by default.
     */
    public static void theMeterFallsOnlyWhileASampleRuns(GameTestHelper helper) {
        SequencerBlockEntity hardDrive = SequencerGameTests.placeAssembled(helper, MASTER);
        SequencerBlockEntity ssd = SequencerGameTests.placeAssembled(helper, SECOND_MASTER);
        hardDrive.setItem(SequencerMachine.SLOT_STORAGE, new ItemStack(ItemInit.HARD_DRIVE.get()));
        ssd.setItem(SequencerMachine.SLOT_STORAGE, new ItemStack(ItemInit.SSD.get()));
        int full = SequencerMachine.ENERGY_CAPACITY_FE;
        int hardDriveDraw = NublarConfig.sequencerSequenceDrawFePerTick();
        int ssdDraw = ssdDraw();
        int[] before = new int[2];

        helper.startSequence()
                .thenExecuteAfter(
                        RULES_TICKS + MEASURE_TICKS,
                        () -> {
                            for (SequencerBlockEntity idle :
                                    new SequencerBlockEntity[] {hardDrive, ssd}) {
                                helper.assertValueEqual(idle.powerDraw(), 0, "idle draw");
                                helper.assertValueEqual(
                                        idle.getEnergyStorage().getEnergy(), full, "idle buffer");
                            }
                            ItemStack tube =
                                    tube(EntityInit.TYRANNOSAURUS_REX.get(), FORTY_PERCENT);
                            hardDrive.setItem(SequencerMachine.SLOT_DNA_INPUT, tube.copy());
                            ssd.setItem(SequencerMachine.SLOT_DNA_INPUT, tube.copy());
                        })
                .thenExecuteAfter(
                        RULES_TICKS,
                        () -> {
                            helper.assertValueEqual(
                                    hardDrive.powerDraw(), hardDriveDraw, "Hard Drive draw");
                            helper.assertValueEqual(ssd.powerDraw(), ssdDraw, "SSD draw");
                            before[0] = hardDrive.getEnergyStorage().getEnergy();
                            before[1] = ssd.getEnergyStorage().getEnergy();
                        })
                .thenExecuteAfter(
                        MEASURE_TICKS,
                        () -> {
                            helper.assertValueEqual(
                                    before[0] - hardDrive.getEnergyStorage().getEnergy(),
                                    hardDriveDraw * MEASURE_TICKS,
                                    "FE that the Hard Drive run took");
                            helper.assertValueEqual(
                                    before[1] - ssd.getEnergyStorage().getEnergy(),
                                    ssdDraw * MEASURE_TICKS,
                                    "FE that the SSD run took");
                        })
                .thenSucceed();
    }

    /**
     * The dev SSD keeps its own run time of 10 ticks and draws what an SSD draws (42 FE per tick by
     * default).
     */
    public static void theDevSsdDrawsLikeAnSsdAndTakesTenTicks(GameTestHelper helper) {
        SequencerBlockEntity sequencer =
                placePowered(helper, MASTER, new ItemStack(ItemInit.DEV_SSD.get()));
        ItemStack tube = tube(EntityInit.TYRANNOSAURUS_REX.get(), FORTY_PERCENT);
        String id = storageName(tube);
        sequencer.setItem(SequencerMachine.SLOT_DNA_INPUT, tube.copyWithCount(2));
        helper.assertValueEqual(runTime(sequencer), DEV_SSD_TICKS, "dev SSD run time");

        helper.startSequence()
                .thenExecuteAfter(
                        RULES_TICKS,
                        () -> {
                            helper.assertValueEqual(sequencer.powerDraw(), ssdDraw(), "draw");
                            assertDna(helper, sequencer, id, 0, "before the dev SSD's time");
                        })
                .thenExecuteAfter(
                        DEV_SSD_TICKS,
                        () ->
                                assertDna(
                                        helper,
                                        sequencer,
                                        id,
                                        FORTY_PERCENT_HUNDREDTHS,
                                        "after one dev SSD run"))
                .thenSucceed();
    }

    /**
     * A run on an SSD that loses its power in the middle pauses: the issue mask has {@code
     * NO_POWER}, the progress stays, the drive gets nothing and the sample stays. With the power
     * back, the run goes on from where it was and ends.
     */
    public static void withNoPowerTheSamplePausesAndKeepsItsProgress(GameTestHelper helper) {
        SequencerBlockEntity sequencer =
                placePowered(helper, MASTER, new ItemStack(ItemInit.SSD.get()));
        ItemStack tube = tube(EntityInit.TYRANNOSAURUS_REX.get(), FORTY_PERCENT);
        String id = storageName(tube);
        sequencer.setItem(SequencerMachine.SLOT_DNA_INPUT, tube);
        int[] paused = new int[1];

        helper.startSequence()
                .thenExecuteAfter(
                        MID_RUN_TICKS,
                        () -> {
                            helper.setBlock(MASTER.east(), Blocks.AIR.defaultBlockState());
                            sequencer.getEnergyStorage().setEnergy(0);
                            paused[0] = progress(sequencer);
                        })
                .thenExecuteAfter(
                        STALL_TICKS,
                        () -> {
                            helper.assertTrue(
                                    hasIssue(sequencer, MachineIssue.NO_POWER),
                                    "no NO_POWER in the issue mask " + sequencer.issueMask());
                            helper.assertValueEqual(
                                    progress(sequencer), paused[0], "progress with no power");
                            assertDna(helper, sequencer, id, 0, "with no power");
                            helper.assertValueEqual(
                                    sequencer.getItem(SequencerMachine.SLOT_DNA_INPUT).getCount(),
                                    1,
                                    "samples with no power");
                            placeGenerator(helper, MASTER);
                        })
                .thenExecuteAfter(
                        RESUME_TICKS,
                        () ->
                                helper.assertTrue(
                                        progress(sequencer) > paused[0],
                                        "the run went from "
                                                + paused[0]
                                                + " to "
                                                + progress(sequencer)
                                                + " after the power came back"))
                .thenWaitUntil(
                        () -> assertDna(helper, sequencer, id, FORTY_PERCENT_HUNDREDTHS, "at end"))
                .thenSucceed();
    }

    /**
     * A full leftover slot (64 plain tubes) holds the run at its end: no item is replaced, no
     * sample is used, the drive gets nothing, {@code OUTPUT_FULL} is set and the screen shows a
     * whole run. When a tube leaves the slot, the run ends within {@link #HELD_END_TICKS} ticks,
     * not a whole run later.
     */
    public static void aFullLeftoverSlotHoldsTheRunAtItsEnd(GameTestHelper helper) {
        ItemStack fullSlot = new ItemStack(ItemInit.TEST_TUBE_ITEM.get());
        fullSlot.setCount(fullSlot.getMaxStackSize());
        assertHeldUntilRoom(helper, fullSlot, fullSlot.copyWithCount(fullSlot.getCount() - 1));
    }

    /**
     * A syringe in the leftover slot, with a tube sample, holds the run at its end in the same way:
     * the syringe is neither replaced nor grown. When the syringe leaves the slot, the run ends
     * within {@link #HELD_END_TICKS} ticks.
     */
    public static void anotherItemInTheLeftoverSlotHoldsTheRun(GameTestHelper helper) {
        assertHeldUntilRoom(helper, new ItemStack(ItemInit.SYRINGE.get()), ItemStack.EMPTY);
    }

    /**
     * Runs a tube sample on an SSD with {@code blocking} in the leftover slot, checks the hold,
     * then puts {@code withRoom} in the leftover slot and checks that the run ends at once.
     */
    private static void assertHeldUntilRoom(
            GameTestHelper helper, ItemStack blocking, ItemStack withRoom) {
        SequencerBlockEntity sequencer =
                placePowered(helper, MASTER, new ItemStack(ItemInit.SSD.get()));
        ItemStack tube = tube(EntityInit.TYRANNOSAURUS_REX.get(), FORTY_PERCENT);
        String id = storageName(tube);
        sequencer.setItem(SequencerMachine.SLOT_EMPTY_VIAL_OUTPUT, blocking.copy());
        sequencer.setItem(SequencerMachine.SLOT_DNA_INPUT, tube);

        helper.startSequence()
                .thenExecuteAfter(
                        configRunTicks(SSD_KEY) + HOLD_TICKS,
                        () -> {
                            assertHeld(helper, sequencer, id, blocking);
                            sequencer.setItem(SequencerMachine.SLOT_EMPTY_VIAL_OUTPUT, withRoom);
                        })
                .thenExecuteAfter(
                        HELD_END_TICKS,
                        () -> {
                            assertDna(helper, sequencer, id, FORTY_PERCENT_HUNDREDTHS, "at room");
                            helper.assertTrue(
                                    sequencer.getItem(SequencerMachine.SLOT_DNA_INPUT).isEmpty(),
                                    "the sample is still in the input slot");
                        })
                .thenSucceed();
    }

    /**
     * Checks a run that holds at its end: the drive has no DNA of {@code id}, the one sample is
     * still there, the leftover slot holds {@code blocking}, {@code OUTPUT_FULL} is set and the
     * screen shows a whole run.
     */
    private static void assertHeld(
            GameTestHelper helper, SequencerBlockEntity sequencer, String id, ItemStack blocking) {
        assertDna(helper, sequencer, id, 0, "while the run holds");
        helper.assertValueEqual(
                sequencer.getItem(SequencerMachine.SLOT_DNA_INPUT).getCount(),
                1,
                "samples while the run holds");
        ItemStack leftover = sequencer.getItem(SequencerMachine.SLOT_EMPTY_VIAL_OUTPUT);
        helper.assertTrue(
                ItemStack.matches(leftover, blocking),
                "the leftover slot holds " + leftover + ", not " + blocking);
        helper.assertTrue(
                hasIssue(sequencer, MachineIssue.OUTPUT_FULL),
                "no OUTPUT_FULL in the issue mask " + sequencer.issueMask());
        helper.assertValueEqual(
                progress(sequencer), runTime(sequencer), "shown progress of a held run");
    }

    /**
     * A run held by a full leftover slot ends once a hopper under the master takes a tube out: the
     * drive gets the DNA, the sample is used, and the hopper and the leftover slot hold every tube.
     */
    public static void aHopperThatTakesTheLeftoverLetsTheRunEnd(GameTestHelper helper) {
        SequencerBlockEntity sequencer =
                placePowered(helper, MASTER, new ItemStack(ItemInit.SSD.get()));
        ItemStack tube = tube(EntityInit.TYRANNOSAURUS_REX.get(), FORTY_PERCENT);
        String id = storageName(tube);
        ItemStack fullSlot = new ItemStack(ItemInit.TEST_TUBE_ITEM.get());
        fullSlot.setCount(fullSlot.getMaxStackSize());
        sequencer.setItem(SequencerMachine.SLOT_EMPTY_VIAL_OUTPUT, fullSlot.copy());
        sequencer.setItem(SequencerMachine.SLOT_DNA_INPUT, tube);
        // Placed once the run holds; in the floor layer, pointing at a floor block, it keeps what
        // it pulls.
        BlockPos taker = MASTER.below();

        helper.startSequence()
                .thenExecuteAfter(
                        configRunTicks(SSD_KEY) + HOLD_TICKS,
                        () -> {
                            placeHopper(helper, taker, Direction.WEST);
                            assertHeld(helper, sequencer, id, fullSlot);
                        })
                .thenWaitUntil(
                        () -> assertDna(helper, sequencer, id, FORTY_PERCENT_HUNDREDTHS, "at end"))
                .thenExecute(() -> {
                    int inSlot =
                            sequencer.getItem(SequencerMachine.SLOT_EMPTY_VIAL_OUTPUT).getCount();
                    int inHopper =
                            helper.getBlockEntity(taker, HopperBlockEntity.class)
                                    .countItem(ItemInit.TEST_TUBE_ITEM.get());
                    helper.assertValueEqual(
                            inSlot + inHopper,
                            fullSlot.getCount() + 1,
                            "tubes in the leftover slot and the hopper");
                    helper.assertTrue(
                            sequencer.getItem(SequencerMachine.SLOT_DNA_INPUT).isEmpty(),
                            "the sample is still in the input slot");
                })
                .thenSucceed();
    }

    /**
     * A hopper above the Sequencer that pushes plain tubes, the leftover item, never puts one into
     * the leftover slot, and no tube is lost: with 63 tubes in the leftover slot and two samples,
     * the first run ends (64 tubes) and the second holds at its end. The hopper's tubes are in the
     * empty tube slot of synthesis, and every tube is in a slot or in the hopper.
     */
    public static void aHopperThatRefillsTheLeftoverSlotNeverLosesAnItem(GameTestHelper helper) {
        SequencerBlockEntity sequencer =
                placePowered(helper, MASTER, new ItemStack(ItemInit.SSD.get()));
        ItemStack tube = tube(EntityInit.TYRANNOSAURUS_REX.get(), FORTY_PERCENT);
        String id = storageName(tube);
        ItemStack almostFull = new ItemStack(ItemInit.TEST_TUBE_ITEM.get());
        int stackLimit = almostFull.getMaxStackSize();
        almostFull.setCount(stackLimit - 1);
        sequencer.setItem(SequencerMachine.SLOT_EMPTY_VIAL_OUTPUT, almostFull);
        sequencer.setItem(SequencerMachine.SLOT_DNA_INPUT, tube.copyWithCount(2));
        HopperBlockEntity feeder = placeHopper(helper, MASTER.above(2), Direction.DOWN);
        feeder.setItem(0, new ItemStack(ItemInit.TEST_TUBE_ITEM.get(), SMALL_STACK));

        helper.startSequence()
                .thenExecuteAfter(
                        2 * configRunTicks(SSD_KEY) + HOLD_TICKS,
                        () -> {
                            ItemStack leftover =
                                    sequencer.getItem(SequencerMachine.SLOT_EMPTY_VIAL_OUTPUT);
                            assertPlainStack(
                                    helper,
                                    leftover,
                                    ItemInit.TEST_TUBE_ITEM.get(),
                                    stackLimit,
                                    "the leftover slot");
                            int emptyTubes =
                                    sequencer
                                            .getItem(SequencerMachine.SLOT_EMPTY_TUBE_INPUT)
                                            .getCount();
                            int inHopper = feeder.countItem(ItemInit.TEST_TUBE_ITEM.get());
                            helper.assertValueEqual(
                                    leftover.getCount() + emptyTubes + inHopper,
                                    stackLimit - 1 + SMALL_STACK + 1,
                                    "tubes in the slots and the hopper");
                            assertDna(helper, sequencer, id, FORTY_PERCENT_HUNDREDTHS, "one run");
                            helper.assertValueEqual(
                                    sequencer.getItem(SequencerMachine.SLOT_DNA_INPUT).getCount(),
                                    1,
                                    "samples left");
                            helper.assertTrue(
                                    hasIssue(sequencer, MachineIssue.OUTPUT_FULL),
                                    "no OUTPUT_FULL in the issue mask " + sequencer.issueMask());
                        })
                .thenSucceed();
    }

    /**
     * Two runs survive a save and a load into a fresh block entity. One is saved in the middle: the
     * fresh one has the same progress, goes on from there and ends. One is saved while it holds at
     * its end (a full leftover slot): the fresh one still holds with {@code OUTPUT_FULL}, and once
     * the leftover slot has room it ends within {@link #HELD_END_TICKS} ticks.
     */
    public static void theRunSurvivesASaveAndLoad(GameTestHelper helper) {
        int ssdTicks = configRunTicks(SSD_KEY);
        ItemStack tube = tube(EntityInit.TYRANNOSAURUS_REX.get(), FORTY_PERCENT);
        String id = storageName(tube);
        SequencerBlockEntity running =
                placePowered(helper, MASTER, new ItemStack(ItemInit.SSD.get()));
        running.setItem(SequencerMachine.SLOT_DNA_INPUT, tube.copy());
        SequencerBlockEntity held =
                placePowered(helper, SECOND_MASTER, new ItemStack(ItemInit.SSD.get()));
        ItemStack fullSlot = new ItemStack(ItemInit.TEST_TUBE_ITEM.get());
        fullSlot.setCount(fullSlot.getMaxStackSize());
        held.setItem(SequencerMachine.SLOT_EMPTY_VIAL_OUTPUT, fullSlot.copy());
        held.setItem(SequencerMachine.SLOT_DNA_INPUT, tube.copy());
        // The originals until the loads replace them: a step after a failed one still runs.
        SequencerBlockEntity[] loaded = {running, held};

        helper.startSequence()
                .thenExecuteAfter(
                        MID_RUN_TICKS,
                        () -> {
                            loaded[0] = savedAndLoaded(helper, running);
                            assertSameProgress(helper, running, loaded[0], "in the middle");
                        })
                .thenExecuteAfter(
                        ssdTicks - MID_RUN_TICKS + HOLD_TICKS,
                        () -> {
                            loaded[1] = savedAndLoaded(helper, held);
                            assertDna(helper, loaded[0], id, FORTY_PERCENT_HUNDREDTHS, "loaded");
                            assertHeld(helper, held, id, fullSlot);
                            assertSameProgress(helper, held, loaded[1], "at a held end");
                        })
                .thenExecuteAfter(
                        RULES_TICKS,
                        () -> {
                            assertHeld(helper, loaded[1], id, fullSlot);
                            loaded[1].setItem(
                                    SequencerMachine.SLOT_EMPTY_VIAL_OUTPUT,
                                    fullSlot.copyWithCount(fullSlot.getCount() - 1));
                        })
                .thenExecuteAfter(
                        HELD_END_TICKS,
                        () ->
                                assertDna(
                                        helper,
                                        loaded[1],
                                        id,
                                        FORTY_PERCENT_HUNDREDTHS,
                                        "after the loaded hold got room"))
                .thenSucceed();
    }

    /**
     * Saves the Sequencer, loads the save into a fresh block entity, as a chunk does, and puts the
     * fresh one in the old one's place.
     */
    private static SequencerBlockEntity savedAndLoaded(
            GameTestHelper helper, SequencerBlockEntity sequencer) {
        ServerLevel level = helper.getLevel();
        BlockEntity loaded =
                BlockEntity.loadStatic(
                        sequencer.getBlockPos(),
                        sequencer.getBlockState(),
                        sequencer.saveWithFullMetadata(level.registryAccess()),
                        level.registryAccess());
        if (!(loaded instanceof SequencerBlockEntity fresh)) {
            throw helper.assertionException(Component.literal("the save loaded as " + loaded));
        }
        level.setBlockEntity(fresh);
        return fresh;
    }

    /** Checks that a loaded Sequencer shows the progress of the one that was saved, above 0. */
    private static void assertSameProgress(
            GameTestHelper helper,
            SequencerBlockEntity saved,
            SequencerBlockEntity loaded,
            String when) {
        helper.assertTrue(
                progress(saved) > 0 && progress(loaded) == progress(saved),
                "progress " + when + ": saved " + progress(saved) + ", loaded " + progress(loaded));
    }

    /**
     * A swapped drive or sample starts the run again from 0, and the same sample put back keeps the
     * progress: an SSD run of a Tyrannosaurus tube; in the middle the drive is swapped for another
     * SSD (progress 0); then the tube is taken out and put back (progress kept); then a
     * Velociraptor tube goes in (progress 0); then the drive is taken out and put back (progress
     * 0). The first drive keeps its data, and the second gets the Velociraptor DNA after a whole
     * run and no Tyrannosaurus DNA.
     */
    public static void aSwappedDriveStartsTheRunAgain(GameTestHelper helper) {
        EntityType<?> rex = EntityInit.TYRANNOSAURUS_REX.get();
        EntityType<?> raptor = EntityInit.VELOCIRAPTOR.get();
        ItemStack firstDrive = new ItemStack(ItemInit.SSD.get());
        ItemStack secondDrive = new ItemStack(ItemInit.SSD.get());
        DriveData.EMPTY.withSample(dna(EntityTypes.COW, HALF)).saveTo(secondDrive);
        SequencerBlockEntity sequencer = placePowered(helper, MASTER, firstDrive);
        ItemStack rexTube = tube(rex, FORTY_PERCENT);
        ItemStack raptorTube = tube(raptor, FORTY_PERCENT);
        sequencer.setItem(SequencerMachine.SLOT_DNA_INPUT, rexTube.copy());
        int[] before = new int[1];

        helper.startSequence()
                .thenExecuteAfter(
                        MID_RUN_TICKS,
                        () -> {
                            helper.assertTrue(progress(sequencer) > 0, "the run did not start");
                            sequencer.setItem(SequencerMachine.SLOT_STORAGE, secondDrive.copy());
                            helper.assertValueEqual(progress(sequencer), 0, "after a drive swap");
                        })
                .thenExecuteAfter(
                        MID_RUN_TICKS / 2,
                        () -> {
                            before[0] = progress(sequencer);
                            sequencer.setItem(SequencerMachine.SLOT_DNA_INPUT, ItemStack.EMPTY);
                            sequencer.setItem(SequencerMachine.SLOT_DNA_INPUT, rexTube.copy());
                            helper.assertTrue(
                                    before[0] > 0 && progress(sequencer) == before[0],
                                    "the same tube put back set the run from "
                                            + before[0]
                                            + " to "
                                            + progress(sequencer));
                        })
                .thenExecuteAfter(
                        MID_RUN_TICKS / 2,
                        () -> {
                            sequencer.setItem(SequencerMachine.SLOT_DNA_INPUT, raptorTube.copy());
                            helper.assertValueEqual(progress(sequencer), 0, "after a new species");
                        })
                .thenExecuteAfter(
                        MID_RUN_TICKS / 2,
                        () -> {
                            ItemStack drive =
                                    sequencer.removeItem(SequencerMachine.SLOT_STORAGE, 1);
                            helper.assertValueEqual(progress(sequencer), 0, "with no drive");
                            sequencer.setItem(SequencerMachine.SLOT_STORAGE, drive);
                            helper.assertValueEqual(progress(sequencer), 0, "drive put back");
                        })
                .thenWaitUntil(() ->
                        assertDna(
                                helper,
                                sequencer,
                                storageName(raptorTube),
                                FORTY_PERCENT_HUNDREDTHS,
                                "on the second drive"))
                .thenExecute(() -> {
                    assertDna(helper, sequencer, storageName(rexTube), 0, "second drive");
                    helper.assertTrue(
                            DriveData.fromStack(firstDrive).ids().isEmpty(),
                            "the first drive got " + DriveData.fromStack(firstDrive));
                })
                .thenSucceed();
    }

    /**
     * {@code NO_INPUT} is set with a drive and no sample, and with a sample and no drive; an empty
     * Sequencer raises nothing and draws 0, and one with both inputs raises no {@code NO_INPUT} and
     * works.
     */
    public static void noDriveOrNoSampleRaisesNoInput(GameTestHelper helper) {
        SequencerBlockEntity sequencer = SequencerGameTests.placeAssembled(helper, MASTER);
        ItemStack tube = tube(EntityInit.TYRANNOSAURUS_REX.get(), FORTY_PERCENT);

        helper.startSequence()
                .thenExecuteAfter(
                        RULES_TICKS,
                        () -> {
                            helper.assertValueEqual(sequencer.issueMask(), 0, "empty issues");
                            helper.assertValueEqual(sequencer.powerDraw(), 0, "empty draw");
                            sequencer.setItem(
                                    SequencerMachine.SLOT_STORAGE,
                                    new ItemStack(ItemInit.HARD_DRIVE.get()));
                        })
                .thenExecuteAfter(
                        RULES_TICKS,
                        () -> {
                            assertNoInput(helper, sequencer, true, "a drive and no sample");
                            sequencer.setItem(SequencerMachine.SLOT_STORAGE, ItemStack.EMPTY);
                            sequencer.setItem(SequencerMachine.SLOT_DNA_INPUT, tube);
                        })
                .thenExecuteAfter(
                        RULES_TICKS,
                        () -> {
                            assertNoInput(helper, sequencer, true, "a sample and no drive");
                            sequencer.setItem(
                                    SequencerMachine.SLOT_STORAGE,
                                    new ItemStack(ItemInit.HARD_DRIVE.get()));
                        })
                .thenExecuteAfter(
                        RULES_TICKS,
                        () -> {
                            assertNoInput(helper, sequencer, false, "a drive and a sample");
                            helper.assertTrue(sequencer.isActive(), "both inputs: not working");
                        })
                .thenSucceed();
    }

    /**
     * The DNA input takes only a tube or a syringe with DNA data: a DNA tube and a DNA syringe go
     * in; a tube with synthesis data (the Edit tab's result) and an embryo syringe do not.
     */
    public static void onlyATubeOrSyringeWithDnaIsASample(GameTestHelper helper) {
        SequencerBlockEntity sequencer = SequencerGameTests.placeAssembled(helper, MASTER);
        ItemStack dnaSyringe = sample(ItemInit.SYRINGE.get(), dna(EntityTypes.COW, HALF));
        ItemStack synthesized = new ItemStack(ItemInit.TEST_TUBE_ITEM.get());
        new DinoData().saveTo(synthesized);
        ItemStack embryo = new ItemStack(ItemInit.SYRINGE.get());
        embryo.set(DataComponentInit.EMBRYO.get(), true);
        int input = SequencerMachine.SLOT_DNA_INPUT;
        helper.assertTrue(
                sequencer.canPlaceItem(input, tube(EntityInit.TYRANNOSAURUS_REX.get(), HALF))
                        && sequencer.canPlaceItem(input, dnaSyringe),
                "the DNA input refuses a DNA tube or a DNA syringe");
        helper.assertTrue(
                !sequencer.canPlaceItem(input, synthesized),
                "the DNA input takes a tube with synthesis data");
        helper.assertTrue(
                !sequencer.canPlaceItem(input, embryo), "the DNA input takes an embryo syringe");
        helper.succeed();
    }

    private static void assertNoInput(
            GameTestHelper helper, SequencerBlockEntity sequencer, boolean expected, String with) {
        helper.assertTrue(
                hasIssue(sequencer, MachineIssue.NO_INPUT) == expected,
                "NO_INPUT is " + !expected + " with " + with + ": mask " + sequencer.issueMask());
    }

    /**
     * The drive slot holds one drive, so a run writes exactly one: a shift-click of 5 Hard Drives
     * puts 1 in and a second shift-click none; a click with 3 Hard Drives on an empty drive slot
     * puts 1 in; a hopper with 5 Hard Drives puts 1 in and keeps 4.
     */
    public static void theDriveSlotHoldsOneDrive(GameTestHelper helper) {
        SequencerBlockEntity shiftClicked = SequencerGameTests.placeAssembled(helper, MASTER);
        ServerPlayer player = MachineFrameworkGameTests.makeMenuPlayer(helper, MASTER);
        player.getInventory()
                .setItem(HOTBAR_FIRST, new ItemStack(ItemInit.HARD_DRIVE.get(), SMALL_STACK));
        SequencerMenu menu = new SequencerMenu(1, player.getInventory(), shiftClicked);
        int hotbar = hotbarMenuIndex(menu, player);
        menu.quickMoveStack(player, hotbar);
        menu.quickMoveStack(player, hotbar);
        assertOneDrive(helper, shiftClicked, "after two shift-clicks");
        helper.assertValueEqual(
                player.getInventory().getItem(HOTBAR_FIRST).getCount(),
                SMALL_STACK - 1,
                "Hard Drives left in the hotbar");

        SequencerBlockEntity clicked = SequencerGameTests.placeAssembled(helper, SECOND_MASTER);
        SequencerMenu clickedMenu = new SequencerMenu(2, player.getInventory(), clicked);
        ItemStack rest =
                clickedMenu.storageSlot.safeInsert(new ItemStack(ItemInit.HARD_DRIVE.get(), 3));
        assertOneDrive(helper, clicked, "after a click with 3");
        helper.assertValueEqual(rest.getCount(), 2, "Hard Drives left on the cursor");

        shiftClicked.setItem(SequencerMachine.SLOT_STORAGE, ItemStack.EMPTY);
        HopperBlockEntity feeder = placeHopper(helper, MASTER.above(2), Direction.DOWN);
        feeder.setItem(0, new ItemStack(ItemInit.HARD_DRIVE.get(), SMALL_STACK));
        helper.runAfterDelay(
                HOPPER_TICKS,
                () -> {
                    assertOneDrive(helper, shiftClicked, "after a hopper with 5");
                    helper.assertValueEqual(
                            feeder.countItem(ItemInit.HARD_DRIVE.get()),
                            SMALL_STACK - 1,
                            "Hard Drives left in the hopper");
                    helper.succeed();
                });
    }

    private static void assertOneDrive(
            GameTestHelper helper, SequencerBlockEntity sequencer, String when) {
        ItemStack drive = sequencer.getItem(SequencerMachine.SLOT_STORAGE);
        helper.assertTrue(
                drive.is(ItemInit.HARD_DRIVE.get()) && drive.getCount() == 1,
                "the drive slot holds " + drive + " " + when);
    }

    /** Returns the menu index of the player's first hotbar slot. */
    private static int hotbarMenuIndex(SequencerMenu menu, Player player) {
        for (Slot slot : menu.slots) {
            if (slot.container == player.getInventory()
                    && slot.getContainerSlot() == HOTBAR_FIRST) {
                return slot.index;
            }
        }
        throw new IllegalStateException("the Sequencer menu has no hotbar slot");
    }

    /**
     * Places a finished Sequencer with a full buffer and a Creative Generator east of the master,
     * and puts {@code drive} in the drive slot.
     */
    private static SequencerBlockEntity placePowered(
            GameTestHelper helper, BlockPos master, ItemStack drive) {
        SequencerBlockEntity sequencer = SequencerGameTests.placeAssembled(helper, master);
        placeGenerator(helper, master);
        sequencer.setItem(SequencerMachine.SLOT_STORAGE, drive);
        return sequencer;
    }

    private static void placeGenerator(GameTestHelper helper, BlockPos master) {
        helper.setBlock(master.east(), BlockInit.CREATIVE_GENERATOR.get().defaultBlockState());
    }

    private static HopperBlockEntity placeHopper(
            GameTestHelper helper, BlockPos pos, Direction facing) {
        helper.setBlock(
                pos, Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, facing));
        return helper.getBlockEntity(pos, HopperBlockEntity.class);
    }

    private static DNAData dna(EntityType<?> species, double fraction) {
        DNAData dna = new DNAData();
        dna.setEntityType(species);
        dna.setDnaPercentage(fraction);
        return dna;
    }

    private static DNAData fossilDna(EntityType<?> species, double fraction, BiomeGroup group) {
        DNAData dna = dna(species, fraction);
        dna.setSource(DnaSource.FOSSIL);
        dna.setBiomeGroup(group);
        return dna;
    }

    private static ItemStack sample(Item item, DNAData dna) {
        ItemStack stack = new ItemStack(item);
        dna.saveTo(stack);
        return stack;
    }

    private static ItemStack tube(EntityType<?> species, double fraction) {
        return sample(ItemInit.TEST_TUBE_ITEM.get(), dna(species, fraction));
    }

    /** Returns a parrot syringe of one colour, as {@code SyringeItem} makes it. */
    private static ItemStack parrot(Parrot.Variant colour, double fraction) {
        DNAData dna = dna(EntityTypes.PARROT, fraction);
        dna.setSource(DnaSource.SYRINGE);
        dna.setVariant(colour.getSerializedName());
        return sample(ItemInit.SYRINGE.get(), dna);
    }

    private static String storageName(ItemStack sample) {
        return DNAData.fromStack(sample).getStorageName();
    }

    private static DriveData drive(SequencerBlockEntity sequencer) {
        return DriveData.fromStack(sequencer.getItem(SequencerMachine.SLOT_STORAGE));
    }

    private static void assertDna(
            GameTestHelper helper,
            SequencerBlockEntity sequencer,
            String id,
            int hundredths,
            String when) {
        helper.assertValueEqual(
                drive(sequencer).percentHundredths(id), hundredths, "DNA of " + id + " " + when);
    }

    private static void assertPlainStack(
            GameTestHelper helper, ItemStack stack, Item item, int count, String where) {
        helper.assertTrue(
                ItemStack.isSameItemSameComponents(stack, new ItemStack(item))
                        && stack.getCount() == count,
                where + " holds " + stack + ", not " + count + " plain " + item);
    }

    /** Returns the progress that the screen shows, in ticks. */
    private static int progress(SequencerBlockEntity sequencer) {
        return sequencer.sequencerData().get(SequencerBlockEntity.DATA_SEQUENCING_TIME);
    }

    /** Returns the run time of the drive in the slot, in ticks. */
    private static int runTime(SequencerBlockEntity sequencer) {
        return sequencer.sequencerData().get(SequencerBlockEntity.DATA_TOTAL_SEQUENCING_TIME);
    }

    private static boolean hasIssue(SequencerBlockEntity sequencer, MachineIssue issue) {
        return (sequencer.issueMask() & (1 << issue.bit())) != 0;
    }

    private static boolean near(Double value, double expected) {
        return value != null && Math.abs(value - expected) < SHARE_TOLERANCE;
    }

    /** Returns a drive's config run time in ticks ({@code sequencer.drive_seconds.<drive>}). */
    private static int configRunTicks(String drive) {
        return SequenceRun.runTicks(NublarConfig.sequencerDriveSeconds(drive));
    }

    /** Returns the SSD's draw by the run-cost rule (D141, decision 6): tier 1 at the SSD's time. */
    private static int ssdDraw() {
        return SequenceRun.drawFePerTick(
                NublarConfig.sequencerSequenceDrawFePerTick(),
                configRunTicks(HARD_DRIVE_KEY),
                configRunTicks(SSD_KEY),
                NublarConfig.runCostFactor(1));
    }
}
