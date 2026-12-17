package net.dumbcode.projectnublar.gametest;

import static net.dumbcode.projectnublar.gametest.SequencingFixtures.FORTY_PERCENT;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.FORTY_PERCENT_HUNDREDTHS;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.FULL_PER_MILLE;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.HARD_DRIVE_KEY;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.MASTER;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.MID_RUN_TICKS;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.RULES_TICKS;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.SECOND_MASTER;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.SMALL_STACK;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.SSD_KEY;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.assertDna;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.assertForty;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.assertIssue;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.assertPlainStack;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.assertPlainTubes;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.configRunTicks;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.dna;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.drive;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.fossilDna;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.hasIssue;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.leftover;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.parrot;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.placeGenerator;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.placeHopper;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.placePowered;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.placeWithSsd;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.progress;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.rexTube;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.sample;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.samples;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.secondsLeft;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.storageName;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.tube;

import java.util.Map;
import java.util.Set;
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
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.dumbcode.projectnublar.sequencer.rule.SequenceRun;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.parrot.Parrot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.phys.Vec3;

/**
 * GameTests of the Sequencer's sequencing run (F1.4 Task 4): a sample adds its DNA to the drive
 * entry of its species and variant and its empty tube or syringe comes back; the drive sets the run
 * time and the draw; a run with no power pauses; a swapped drive or sample starts the run again; a
 * missing input raises {@code NO_INPUT}; and the drive slot holds one drive. The runs that hold at
 * their end, and the save, are in {@link SequencingHoldGameTests}.
 *
 * <p>The samples and the drive data are made and read here with {@code DNAData} and {@code
 * DriveData}, so the class lives in {@code gametest}, whose dependency on {@code api.dinosaur}
 * closes no new package cycle ({@code ArchitectureTest}); {@code gametest.machine} may not name
 * those types. For the same reason it names no class of the {@code machine} package: it reads the
 * progress through {@link SequencerBlockEntity#sequencerData()} and the issues through {@code
 * issueMask()}. The places and checks that both classes use are in {@link SequencingFixtures}.
 *
 * <p>Every test uses the herd arena template and {@code minecraft:default}. {@code GameTestInit}
 * registers the bodies, and {@code ModGameTestProvider} writes their test instances.
 */
public final class SequencingGameTests {
    /** The dev SSD's own run time in ticks, which no config key sets (decision 6). */
    private static final int DEV_SSD_TICKS = 10;

    /** The ticks over which a power test measures the buffer. */
    private static final int MEASURE_TICKS = 5;

    /** The ticks before or after a run's end at which a timing test reads the drive. */
    private static final int TIMING_MARGIN_TICKS = 5;

    /**
     * The ticks with no power after which a test reads the paused run: more than the framework's
     * power stall grace of 20 ticks.
     */
    private static final int STALL_TICKS = 30;

    /** The ticks after the power comes back at which the run has gone on from where it was. */
    private static final int RESUME_TICKS = 10;

    /** The ticks in which a hopper moves several items: one item each 8 ticks. */
    private static final int HOPPER_TICKS = 50;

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

    /** Draw outside the Sequencer's footprint so the animal cannot block placement. */
    private static final BlockPos DRAW_POS = new BlockPos(3, 2, 3);

    private SequencingGameTests() {
        throw new AssertionError("No instances");
    }

    /**
     * A tube of 40 % Tyrannosaurus DNA, sequenced on an SSD, adds 40 % to the drive entry, and the
     * leftover slot gets one plain test tube with no data component.
     */
    public static void aTubeAddsItsPercentAndTheEmptyTubeComesBack(GameTestHelper helper) {
        ItemStack tube = rexTube();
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
        SequencerBlockEntity sequencer = placeWithSsd(helper, MASTER);
        sequencer.setItem(SequencerMachine.SLOT_DNA_INPUT, sample);
        helper.succeedWhen(() -> {
            assertDna(helper, sequencer, id, hundredths, "after the run");
            helper.assertTrue(
                    sequencer.getItem(SequencerMachine.SLOT_DNA_INPUT).isEmpty(),
                    "the sample is still in the input slot");
            assertPlainStack(helper, leftover(sequencer), empty, 1, "the leftover slot");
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
                        assertDna(
                                helper,
                                sequencer,
                                id,
                                HALF_HUNDREDTHS + THIRTY_PERCENT_HUNDREDTHS,
                                "after the first tube"))
                .thenWaitUntil(() ->
                        assertDna(
                                helper,
                                sequencer,
                                id,
                                DriveData.FULL_HUNDREDTHS,
                                "after the second tube"))
                .thenExecute(
                        () -> assertPlainTubes(helper, leftover(sequencer), 2, "the leftover slot"))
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
        SequencerBlockEntity sequencer = placeWithSsd(helper, MASTER);
        sequencer.setItem(SequencerMachine.SLOT_DNA_INPUT, red);

        helper.startSequence()
                .thenWaitUntil(() -> assertForty(helper, sequencer, redId, "after the red parrot"))
                .thenExecute(() -> sequencer.setItem(SequencerMachine.SLOT_DNA_INPUT, green))
                .thenWaitUntil(() ->
                        assertDna(
                                helper,
                                sequencer,
                                greenId,
                                SIXTY_PERCENT_HUNDREDTHS,
                                "after the green"))
                .thenExecute(() -> {
                    assertForty(helper, sequencer, redId, "after the green parrot");
                    helper.assertValueEqual(drive(sequencer).ids().size(), 2, "drive entries");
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
        SequencerBlockEntity sequencer = placeWithSsd(helper, MASTER);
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
     * The same sample runs on a Hard Drive and on an SSD: the run times are the config times (20 s
     * and 10 s by default, D544), which the screen shows as the time left at the start. The SSD's
     * drive holds no DNA a little before its time and holds it a little after; the Hard Drive's
     * holds none then and holds it a little after its own time.
     */
    public static void aHardDriveTakesTwentySecondsAndAnSsdTen(GameTestHelper helper) {
        int hardDriveTicks = configRunTicks(HARD_DRIVE_KEY);
        int ssdTicks = configRunTicks(SSD_KEY);
        SequencerBlockEntity hardDrive =
                placePowered(helper, MASTER, new ItemStack(ItemInit.HARD_DRIVE.get()));
        SequencerBlockEntity ssd = placeWithSsd(helper, SECOND_MASTER);
        ItemStack tube = rexTube();
        String id = storageName(tube);
        hardDrive.setItem(SequencerMachine.SLOT_DNA_INPUT, tube.copy());
        ssd.setItem(SequencerMachine.SLOT_DNA_INPUT, tube.copy());

        helper.startSequence()
                .thenExecuteAfter(
                        RULES_TICKS,
                        () -> {
                            helper.assertValueEqual(
                                    secondsLeft(hardDrive),
                                    NublarConfig.sequencerDriveSeconds(HARD_DRIVE_KEY),
                                    "seconds left on the Hard Drive at the start");
                            helper.assertValueEqual(
                                    secondsLeft(ssd),
                                    NublarConfig.sequencerDriveSeconds(SSD_KEY),
                                    "seconds left on the SSD at the start");
                        })
                .thenExecuteAfter(
                        ssdTicks - TIMING_MARGIN_TICKS - RULES_TICKS,
                        () -> assertDna(helper, ssd, id, 0, "on the SSD before its time"))
                .thenExecuteAfter(
                        2 * TIMING_MARGIN_TICKS,
                        () -> {
                            assertForty(helper, ssd, id, "on the SSD");
                            assertDna(helper, hardDrive, id, 0, "on the Hard Drive at that time");
                        })
                .thenExecuteAfter(
                        hardDriveTicks - ssdTicks,
                        () -> assertForty(helper, hardDrive, id, "on the Hard Drive"))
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
                            ItemStack tube = rexTube();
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
        ItemStack tube = rexTube();
        String id = storageName(tube);
        sequencer.setItem(SequencerMachine.SLOT_DNA_INPUT, tube.copyWithCount(2));

        helper.startSequence()
                .thenExecuteAfter(
                        RULES_TICKS,
                        () -> {
                            helper.assertValueEqual(sequencer.powerDraw(), ssdDraw(), "draw");
                            assertDna(helper, sequencer, id, 0, "before the dev SSD's time");
                            helper.assertTrue(
                                    progress(sequencer) > 0
                                            && progress(sequencer)
                                                            % (FULL_PER_MILLE / DEV_SSD_TICKS)
                                                    == 0,
                                    "a tick is not a tenth of the run: " + progress(sequencer));
                        })
                .thenExecuteAfter(
                        DEV_SSD_TICKS,
                        () -> assertForty(helper, sequencer, id, "after one dev SSD run"))
                .thenSucceed();
    }

    /**
     * A run on an SSD that loses its power in the middle pauses: the issue mask has {@code
     * NO_POWER}, the progress stays, the drive gets nothing and the sample stays. With the power
     * back, the run goes on from where it was and ends.
     */
    public static void withNoPowerTheSamplePausesAndKeepsItsProgress(GameTestHelper helper) {
        SequencerBlockEntity sequencer = placeWithSsd(helper, MASTER);
        ItemStack tube = rexTube();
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
                            assertIssue(helper, sequencer, MachineIssue.NO_POWER);
                            helper.assertValueEqual(
                                    progress(sequencer), paused[0], "progress with no power");
                            assertDna(helper, sequencer, id, 0, "with no power");
                            helper.assertValueEqual(samples(sequencer), 1, "samples with no power");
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
                .thenWaitUntil(() -> assertForty(helper, sequencer, id, "at end"))
                .thenSucceed();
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
                        () -> assertPutBackKeepsProgress(helper, sequencer, rexTube))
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
                        assertForty(
                                helper, sequencer, storageName(raptorTube), "on the second drive"))
                .thenExecute(() -> {
                    assertDna(helper, sequencer, storageName(rexTube), 0, "second drive");
                    helper.assertTrue(
                            DriveData.fromStack(firstDrive).ids().isEmpty(),
                            "the first drive got " + DriveData.fromStack(firstDrive));
                })
                .thenSucceed();
    }

    /**
     * Takes the sample out, puts {@code sample} back, and checks that the progress, above 0, stays
     * as it was.
     */
    private static void assertPutBackKeepsProgress(
            GameTestHelper helper, SequencerBlockEntity sequencer, ItemStack sample) {
        int before = progress(sequencer);
        sequencer.setItem(SequencerMachine.SLOT_DNA_INPUT, ItemStack.EMPTY);
        sequencer.setItem(SequencerMachine.SLOT_DNA_INPUT, sample.copy());
        helper.assertTrue(
                before > 0 && progress(sequencer) == before,
                "the same sample put back set the run from "
                        + before
                        + " to "
                        + progress(sequencer));
    }

    /**
     * A swap after the last tick but one of a run, so that the run would end at the next tick: the
     * second drive gets no Tyrannosaurus DNA, and the Velociraptor tube gives none under either
     * species. Both runs start again and give their own DNA after a whole run.
     */
    public static void aSwapInTheLastTickNeverGetsTheOtherDna(GameTestHelper helper) {
        int ssdTicks = configRunTicks(SSD_KEY);
        int beforeLastTick = (ssdTicks - 1) * FULL_PER_MILLE / ssdTicks;
        ItemStack secondDrive = new ItemStack(ItemInit.SSD.get());
        DriveData.EMPTY.withSample(dna(EntityTypes.COW, HALF)).saveTo(secondDrive);
        ItemStack rexTube = rexTube();
        ItemStack raptorTube = tube(EntityInit.VELOCIRAPTOR.get(), FORTY_PERCENT);
        String rexId = storageName(rexTube);
        String raptorId = storageName(raptorTube);
        SequencerBlockEntity otherDrive = placeWithSsd(helper, MASTER);
        SequencerBlockEntity otherSample = placeWithSsd(helper, SECOND_MASTER);
        otherDrive.setItem(SequencerMachine.SLOT_DNA_INPUT, rexTube.copy());
        otherSample.setItem(SequencerMachine.SLOT_DNA_INPUT, rexTube.copy());

        helper.startSequence()
                .thenWaitUntil(() -> {
                    helper.assertValueEqual(progress(otherDrive), beforeLastTick, "progress");
                    helper.assertValueEqual(progress(otherSample), beforeLastTick, "progress");
                })
                .thenExecute(() -> {
                    otherDrive.setItem(SequencerMachine.SLOT_STORAGE, secondDrive);
                    otherSample.setItem(SequencerMachine.SLOT_DNA_INPUT, raptorTube);
                })
                .thenExecuteAfter(
                        RULES_TICKS,
                        () -> {
                            assertDna(helper, otherDrive, rexId, 0, "on the second drive");
                            helper.assertValueEqual(samples(otherDrive), 1, "samples left");
                            assertDna(helper, otherSample, rexId, 0, "from the second sample");
                            assertDna(helper, otherSample, raptorId, 0, "of no whole run");
                        })
                .thenWaitUntil(() -> {
                    assertForty(helper, otherDrive, rexId, "after a whole run");
                    assertForty(helper, otherSample, raptorId, "after a whole run");
                })
                .thenExecute(
                        () -> assertDna(helper, otherSample, rexId, 0, "from the second sample"))
                .thenSucceed();
    }

    /**
     * Raises {@code NO_INPUT} only for a sample waiting for a drive. A drive can stay in the
     * Sequencer between samples without raising an issue.
     */
    public static void noDriveOrNoSampleRaisesNoInput(GameTestHelper helper) {
        SequencerBlockEntity sequencer = SequencerGameTests.placeAssembled(helper, MASTER);
        ItemStack tube = rexTube();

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
                            helper.assertValueEqual(sequencer.issueMask(), 0, "drive alone");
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

    /** Runs synthesis with a drive and no sequencing sample without raising an input fault. */
    public static void synthesisWithADriveNeedsNoSample(GameTestHelper helper) {
        ItemStack ssd = new ItemStack(ItemInit.SSD.get());
        DriveData.EMPTY.withSample(dna(EntityInit.TYRANNOSAURUS_REX.get(), 1)).saveTo(ssd);
        var sequencer = placePowered(helper, MASTER, ssd);
        int count = SequencerMachine.RIG_INGREDIENT_COUNT;
        sequencer.setItem(SequencerMachine.SLOT_WATER, new ItemStack(Items.WATER_BUCKET));
        sequencer.setItem(SequencerMachine.SLOT_BONE_MATTER, new ItemStack(Items.BONE_MEAL, count));
        sequencer.setItem(SequencerMachine.SLOT_SUGAR, new ItemStack(Items.SUGAR, count));
        sequencer.setItem(
                SequencerMachine.SLOT_PLANT_MATTER, new ItemStack(Items.OAK_LEAVES, count));
        sequencer.setItem(
                SequencerMachine.SLOT_EMPTY_TUBE_INPUT,
                new ItemStack(ItemInit.TEST_TUBE_ITEM.get()));
        sequencer.toggleSynth();

        helper.runAfterDelay(
                RULES_TICKS,
                () -> {
                    helper.assertTrue(
                            sequencer.sequencerData().get(SequencerBlockEntity.DATA_SYNTH_TIME) > 0,
                            "synthesis never started");
                    assertNoInput(helper, sequencer, false, "synthesis and no sample");
                    helper.succeed();
                });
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

    private static boolean near(Double value, double expected) {
        return value != null && Math.abs(value - expected) < SHARE_TOLERANCE;
    }

    /** Returns the SSD's draw by the run-cost rule (D141, decision 6): tier 1 at the SSD's time. */
    private static int ssdDraw() {
        return SequenceRun.drawFePerTick(
                NublarConfig.sequencerSequenceDrawFePerTick(),
                configRunTicks(HARD_DRIVE_KEY),
                configRunTicks(SSD_KEY),
                NublarConfig.runCostFactor(1));
    }

    /** A syringe drawn from a live cow writes its rolled yield and returns empty. */
    public static void aSyringeDrawnFromACowAddsItsDnaAndComesBackEmpty(GameTestHelper helper) {
        ItemStack syringe = drawSyringe(helper, helper.spawn(EntityTypes.COW, DRAW_POS));
        int hundredths =
                (int)
                        Math.round(
                                DNAData.fromStack(syringe).getDnaPercentage()
                                        * DriveData.FULL_HUNDREDTHS);
        SequencerBlockEntity sequencer = placeWithSsd(helper, MASTER);
        insertDrawnSyringe(helper, sequencer, syringe);
        helper.succeedWhen(() -> {
            assertReturnedSyringe(helper, sequencer);
            String cow = "minecraft:cow_minecraft:temperate";
            helper.assertValueEqual(drive(sequencer).ids(), Set.of(cow), "cow entry");
            assertDna(helper, sequencer, cow, hundredths, "after the draw");
        });
    }

    /** Sequencing a syringe drawn from a tropical fish records both colours on the drive. */
    public static void aDrawnTropicalFishSyringeRecordsItsColours(GameTestHelper helper) {
        var fish = helper.spawn(EntityTypes.TROPICAL_FISH, DRAW_POS);
        fish.setComponent(DataComponents.TROPICAL_FISH_PATTERN_COLOR, DyeColor.ORANGE);
        fish.setComponent(DataComponents.TROPICAL_FISH_BASE_COLOR, DyeColor.WHITE);
        ItemStack syringe = drawSyringe(helper, fish);
        SequencerBlockEntity sequencer = placeWithSsd(helper, MASTER);
        insertDrawnSyringe(helper, sequencer, syringe);
        helper.succeedWhen(() -> {
            assertReturnedSyringe(helper, sequencer);
            helper.assertValueEqual(
                    drive(sequencer).fishColours(),
                    Set.of(DyeColor.ORANGE, DyeColor.WHITE),
                    "sequenced fish colours");
        });
    }

    /** A full fish entry still accepts a missing colour, but never repeats or black (D562). */
    public static void aFullFishEntryTakesOnlyNewColours(GameTestHelper helper) {
        var fish = helper.spawn(EntityTypes.TROPICAL_FISH, DRAW_POS);
        fish.setComponent(DataComponents.TROPICAL_FISH_PATTERN_COLOR, DyeColor.ORANGE);
        fish.setComponent(DataComponents.TROPICAL_FISH_BASE_COLOR, DyeColor.BLACK);
        DNAData full = dna(EntityTypes.TROPICAL_FISH, 1);
        full.addTFish(fish);
        ItemStack ssd = new ItemStack(ItemInit.SSD.get());
        DriveData.EMPTY.withSample(full).saveTo(ssd);
        var machine = placePowered(helper, MASTER, ssd);
        fish.setComponent(DataComponents.TROPICAL_FISH_BASE_COLOR, DyeColor.WHITE);
        ItemStack syringe = drawSyringe(helper, fish);
        insertDrawnSyringe(helper, machine, syringe.copy());
        helper.startSequence()
                .thenExecuteAfter(
                        configRunTicks(SSD_KEY) + RULES_TICKS,
                        () -> {
                            assertReturnedSyringe(helper, machine);
                            assertDna(
                                    helper,
                                    machine,
                                    full.getStorageName(),
                                    DriveData.FULL_HUNDREDTHS,
                                    "after the new colour");
                            helper.assertValueEqual(
                                    drive(machine).fishColours(),
                                    Set.of(DyeColor.ORANGE, DyeColor.WHITE),
                                    "fish colours");
                            insertDrawnSyringe(helper, machine, syringe);
                        })
                .thenExecuteAfter(
                        RULES_TICKS,
                        () -> {
                            assertFullFishRefused(helper, machine);
                            insertDrawnSyringe(
                                    helper, machine, sample(ItemInit.SYRINGE.get(), full));
                        })
                .thenExecuteAfter(RULES_TICKS, () -> assertFullFishRefused(helper, machine))
                .thenSucceed();
    }

    private static void assertFullFishRefused(GameTestHelper helper, SequencerBlockEntity machine) {
        helper.assertValueEqual(samples(machine), 1, "known fish sample");
        helper.assertTrue(machine.isIdle(), "started a run without a new colour");
        helper.assertValueEqual(
                machine.sequencerData().get(SequencerBlockEntity.DATA_SAMPLE_FULL),
                1,
                "full sample in the menu");
    }

    private static ItemStack drawSyringe(GameTestHelper helper, Entity target) {
        Player player = MachineFrameworkGameTests.makeMenuPlayer(helper, DRAW_POS);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ItemInit.SYRINGE.get()));
        player.interactOn(target, InteractionHand.MAIN_HAND, Vec3.ZERO);
        return player.getItemInHand(InteractionHand.MAIN_HAND).split(1);
    }

    private static void insertDrawnSyringe(
            GameTestHelper helper, SequencerBlockEntity sequencer, ItemStack syringe) {
        int input = SequencerMachine.SLOT_DNA_INPUT;
        helper.assertTrue(
                sequencer.canPlaceItem(input, syringe), "input refused the drawn syringe");
        sequencer.setItem(input, syringe);
    }

    private static void assertReturnedSyringe(
            GameTestHelper helper, SequencerBlockEntity sequencer) {
        helper.assertValueEqual(samples(sequencer), 0, "syringes left in the input");
        assertPlainStack(
                helper, leftover(sequencer), ItemInit.SYRINGE.get(), 1, "the leftover slot");
    }
}
