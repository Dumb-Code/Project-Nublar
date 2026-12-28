package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.HatchLedger;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.block.entity.SequencerMenu;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.gametest.machine.MachineAwayGameTests;
import net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests;
import net.dumbcode.projectnublar.gametest.machine.SequencerGameTests;
import net.dumbcode.projectnublar.platform.Services;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * GameTests of the hatch ledger (F1.5 Task 9, D577): a hatch waits in the ledger for the drive that
 * its genome names, and the drive takes it the next time it is in a Sequencer. A drive gets its id
 * when a player opens the Sequencer's screen. Run a test with {@code /test run
 * projectnublar:<name>}, where the name is the method name in lower case:
 *
 * <ul>
 *   <li>{@code ahatchreachesitsdrivethenexttimeitisinasequencer}
 *   <li>{@code adriveintheslotgetsanidonce}
 *   <li>{@code agenomewithnodrivecountsnowhere}
 *   <li>{@code arunkeepsitsprogresswhenthedrivetakesitshatches}
 *   <li>{@code areplaytakesnohatchnews}
 * </ul>
 *
 * The two that hatch a Velociraptor run alone, each in an empty environment of its own ({@code
 * ModGameTestProvider}, a species test). Each test uses drive ids of its own, so the ledger of the
 * GameTest server, which every test shares, holds nothing that another test reads.
 */
public final class HatchLedgerGameTests {
    private HatchLedgerGameTests() {
        throw new AssertionError("No HatchLedgerGameTests instances");
    }

    /**
     * An egg whose genome names a drive hatches while the drive is in no Sequencer: the drive does
     * not change. When the drive goes into a Sequencer's drive slot, it takes the hatch: one
     * Velociraptor hatch, of the animal's own set, so its clone count is 1. A second insertion adds
     * nothing.
     */
    public static void aHatchReachesItsDriveTheNextTimeItIsInASequencer(GameTestHelper helper) {
        SequencerBlockEntity sequencer =
                SequencerGameTests.placeAssembled(helper, SequencingFixtures.MASTER);
        EntityType<?> raptor = EntityInit.VELOCIRAPTOR.get();
        UUID id = UUID.randomUUID();
        ItemStack drive = namedDrive(id);

        Dinosaur hatched = hatchEgg(helper, genome(raptor).withSourceDrive(id));
        helper.assertValueEqual(
                DriveData.fromStack(drive).hatched(raptor),
                0,
                "hatches on the drive out of a slot");

        sequencer.setItem(SequencerMachine.SLOT_STORAGE, drive);
        DriveData taken = SequencingFixtures.drive(sequencer);
        helper.assertValueEqual(taken.hatched(raptor), 1, "hatches once the drive is in the slot");
        helper.assertValueEqual(
                taken.hatched(raptor, VariantLayer.OWN_SET), 1, "hatches of the own set");
        helper.assertValueEqual(taken.cloneCount(raptor), 1, "the clone count");
        helper.assertValueEqual(taken.id(), Optional.of(id), "the drive's id");

        ItemStack out = sequencer.removeItem(SequencerMachine.SLOT_STORAGE, 1);
        sequencer.setItem(SequencerMachine.SLOT_STORAGE, out);
        helper.assertValueEqual(
                SequencingFixtures.drive(sequencer).hatched(raptor),
                1,
                "hatches after a second insertion");
        hatched.discard();
        helper.succeed();
    }

    /**
     * A drive that goes into the slot stays the stack it was, so automation that matches it still
     * finds it. The first player who opens the screen gives it an id; a second opening keeps it.
     */
    public static void aDriveInTheSlotGetsAnIdOnce(GameTestHelper helper) {
        SequencerBlockEntity sequencer =
                SequencerGameTests.placeAssembled(helper, SequencingFixtures.MASTER);
        ItemStack plain = new ItemStack(ItemInit.HARD_DRIVE.get());
        sequencer.setItem(SequencerMachine.SLOT_STORAGE, plain.copy());
        helper.assertTrue(
                ItemStack.matches(sequencer.getItem(SequencerMachine.SLOT_STORAGE), plain),
                "the drive changed when it went in: "
                        + sequencer.getItem(SequencerMachine.SLOT_STORAGE));

        openScreen(helper, sequencer);
        Optional<UUID> first = SequencingFixtures.drive(sequencer).id();
        helper.assertTrue(
                first.isPresent(), "the drive has no id after a player opened the screen");

        openScreen(helper, sequencer);
        helper.assertValueEqual(
                SequencingFixtures.drive(sequencer).id(), first, "the id after a second opening");
        helper.succeed();
    }

    /**
     * Decision 18: an egg whose genome names no drive (an old save, the tester's rig) records
     * nothing in the ledger, and an egg whose genome names a drive records one waiting drive. Both
     * eggs hatch in one step of the test, so no other test changes the ledger in between.
     */
    public static void aGenomeWithNoDriveCountsNowhere(GameTestHelper helper) {
        HatchLedger ledger = HatchLedger.of(helper.getLevel());
        EntityType<?> raptor = EntityInit.VELOCIRAPTOR.get();
        int before = ledger.waitingDrives();

        Dinosaur unnamed = hatchEgg(helper, genome(raptor));
        helper.assertValueEqual(
                ledger.waitingDrives(), before, "waiting drives after an egg that names none");
        helper.assertTrue(
                unnamed.getDinoData().sourceDrive().isEmpty(), "the animal names a drive");

        UUID id = UUID.randomUUID();
        Dinosaur named = hatchEgg(helper, genome(raptor).withSourceDrive(id));
        helper.assertValueEqual(
                ledger.waitingDrives(), before + 1, "waiting drives after an egg that names one");

        ledger.collect(DriveData.EMPTY.withId(id));
        unnamed.discard();
        named.discard();
        helper.succeed();
    }

    /**
     * A sequencing run keeps its progress when the Sequencer writes its drive itself: in the middle
     * of an SSD run a hatch waits for the drive, a player opens the screen and the drive takes the
     * hatch, and then bone meal goes into its slot. The progress stays as it was at both steps, and
     * the run goes on.
     */
    public static void aRunKeepsItsProgressWhenTheDriveTakesItsHatches(GameTestHelper helper) {
        UUID id = UUID.randomUUID();
        ItemStack ssd = new ItemStack(ItemInit.SSD.get());
        DriveData.EMPTY.withId(id).saveTo(ssd);
        SequencerBlockEntity sequencer =
                SequencingFixtures.placePowered(helper, SequencingFixtures.MASTER, ssd);
        sequencer.setItem(SequencerMachine.SLOT_DNA_INPUT, SequencingFixtures.rexTube());
        int[] before = new int[1];

        helper.startSequence()
                .thenExecuteAfter(
                        SequencingFixtures.MID_RUN_TICKS,
                        () -> {
                            before[0] = takeAHatchMidRun(helper, sequencer, id);
                        })
                .thenExecuteAfter(
                        SequencingFixtures.RULES_TICKS,
                        () ->
                                helper.assertTrue(
                                        SequencingFixtures.progress(sequencer) > before[0],
                                        "the run did not go on from " + before[0]))
                .thenSucceed();
    }

    /**
     * In the middle of a run: a Tyrannosaurus hatch waits for the drive named {@code id}, a player
     * opens the screen and the drive takes the hatch, then bone meal goes into its slot. The run's
     * progress stays as it was at both steps.
     *
     * @return the run's progress before the drive took the hatch
     */
    private static int takeAHatchMidRun(
            GameTestHelper helper, SequencerBlockEntity sequencer, UUID id) {
        EntityType<?> rex = EntityInit.TYRANNOSAURUS_REX.get();
        int before = SequencingFixtures.progress(sequencer);
        helper.assertTrue(before > 0, "the run did not start");

        HatchLedger.recordHatch(helper.getLevel(), genome(rex).withSourceDrive(id));
        openScreen(helper, sequencer);
        helper.assertValueEqual(
                SequencingFixtures.drive(sequencer).hatched(rex),
                1,
                "hatches on the drive after the screen opened");
        assertProgress(helper, sequencer, before, "after the drive took it");

        sequencer.setItem(SequencerMachine.SLOT_BONE_MATTER, new ItemStack(Items.BONE_MEAL));
        assertProgress(helper, sequencer, before, "after the bone meal");
        return before;
    }

    private static void assertProgress(
            GameTestHelper helper, SequencerBlockEntity sequencer, int expected, String when) {
        helper.assertValueEqual(
                SequencingFixtures.progress(sequencer), expected, "the run's progress " + when);
    }

    /** A Hard Drive with no DNA that names {@code id}. */
    private static ItemStack namedDrive(UUID id) {
        ItemStack drive = new ItemStack(ItemInit.HARD_DRIVE.get());
        DriveData.EMPTY.withId(id).saveTo(drive);
        return drive;
    }

    /** A genome of {@code species} at 100 % DNA that names no drive. */
    private static DinoData genome(EntityType<?> species) {
        DinoData genome = new DinoData();
        genome.setBaseDino(species);
        genome.setBasePercentage(GenomeGameTests.FULL_BAR);
        return genome;
    }

    /** A player opens the Sequencer's screen on the server, as a use on the machine does. */
    private static void openScreen(GameTestHelper helper, SequencerBlockEntity sequencer) {
        ServerPlayer player =
                MachineFrameworkGameTests.makeMenuPlayer(helper, SequencingFixtures.MASTER);
        Services.PLATFORM.openMenu(player, sequencer, sequencer.getBlockPos());
        helper.assertTrue(
                player.containerMenu instanceof SequencerMenu,
                "the screen did not open: " + player.containerMenu);
    }

    /**
     * A hatch waits for the drive of a Sequencer that comes back with its chunk. The runs of the
     * past do not know of it: the drive takes it after them, once.
     */
    public static void aReplayTakesNoHatchNews(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        UUID id = UUID.randomUUID();
        ItemStack drive = new ItemStack(ItemInit.HARD_DRIVE.get());
        DriveData.EMPTY.withId(id).saveTo(drive);
        SequencerBlockEntity sequencer =
                SequencerGameTests.placeAssembled(helper, SequencingFixtures.MASTER);
        sequencer.setItem(SequencerMachine.SLOT_STORAGE, drive);
        sequencer.setItem(SequencerMachine.SLOT_DNA_INPUT, SequencerMachine.rigOtherSample());
        helper.startSequence()
                .thenExecuteAfter(
                        2,
                        () -> {
                            MachineAwayGameTests.read(
                                    helper,
                                    sequencer,
                                    MachineAwayGameTests.save(helper, sequencer));
                            sequencer.setHeldForTests(true);
                            HatchLedger.recordHatch(
                                    level,
                                    DefaultBase.cleanGenome(EntityInit.TYRANNOSAURUS_REX.get())
                                            .withSourceDrive(id));
                            HatchLedger ledger = HatchLedger.of(level);
                            int waiting = ledger.waitingDrives();
                            helper.assertValueEqual(
                                    sequencer.finishRunsNow(), 1, "runs at their last tick");
                            // The skip gives up the time that the machine owes.
                            sequencer.setAwayClockForTests(level.getGameTime() - 5);

                            MachineAwayGameTests.assertReady(helper, sequencer);
                            assertHatches(helper, sequencer, 0, "of prepareReplay");
                            sequencer.beginReplay();
                            MachineAwayGameTests.replayTicks(sequencer, 5);
                            helper.assertTrue(
                                    sequencer.getItem(SequencerMachine.SLOT_DNA_INPUT).isEmpty(),
                                    "the run did not end");
                            assertHatches(helper, sequencer, 0, "of a replayed run end");
                            helper.assertValueEqual(
                                    ledger.waitingDrives(), waiting, "drives in the ledger");
                            sequencer.endReplay();
                            assertHatches(helper, sequencer, 1, "of endReplay");
                            helper.assertValueEqual(
                                    ledger.waitingDrives(), waiting - 1, "drives in the ledger");
                            sequencer.setHeldForTests(false);
                        })
                .thenExecuteAfter(
                        5, () -> assertHatches(helper, sequencer, 1, "of the ticks after it"))
                .thenSucceed();
    }

    private static void assertHatches(
            GameTestHelper helper, SequencerBlockEntity sequencer, int hatches, String when) {
        ItemStack drive = sequencer.getItem(SequencerMachine.SLOT_STORAGE);
        helper.assertValueEqual(
                DriveData.fromStack(drive).hatched(EntityInit.TYRANNOSAURUS_REX.get()),
                hatches,
                "hatches on the drive at the end " + when);
    }

    /**
     * Uses an incubated egg of {@code genome} on the floor below {@link GenomeGameTests#ANIMAL_POS}
     * as a player does ({@code IncubatedEggItem.useOn}), and returns the Velociraptor that hatched.
     */
    private static Dinosaur hatchEgg(GameTestHelper helper, DinoData genome) {
        ItemStack egg = new ItemStack(ItemInit.INCUBATED_EGG.get());
        genome.saveTo(egg);
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        Set<Dinosaur> before = Set.copyOf(helper.getEntities(type));
        EggTestSupport.hatchEgg(helper, egg);
        List<Dinosaur> hatched = new ArrayList<>(helper.getEntities(type));
        hatched.removeAll(before);
        helper.assertValueEqual(hatched.size(), 1, "the animals that one egg hatched");
        return hatched.get(0);
    }
}
