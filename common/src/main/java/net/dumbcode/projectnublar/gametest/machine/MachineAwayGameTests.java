package net.dumbcode.projectnublar.gametest.machine;

import static net.dumbcode.projectnublar.gametest.machine.IncubatorArmGameTests.DUE;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorArmGameTests.FIRST_TURN;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorArmGameTests.assertNear;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorArmGameTests.assertRests;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorArmGameTests.now;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorArmGameTests.pose;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorArmGameTests.reach;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorArmGameTests.withEggs;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorArmGameTests.withRex;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.MASTER;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.MID_PY;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.RIGHT_PX;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.SECOND;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.halfTurnsInPlace;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.FLOOR_Y;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.assemble;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.assertEnergy;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.assertMachineGone;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.assertProgress;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.edgeMaster;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.fillInput;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.holdsKey;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.makeMenuPlayer;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.savedAndLoaded;
import static net.dumbcode.projectnublar.incubator.rule.ArmEvent.Kind.RETURN;
import static net.dumbcode.projectnublar.incubator.rule.ArmEvent.Kind.TURN;
import static net.dumbcode.projectnublar.power.api.AwayMember.NO_CLOCK;
import static net.minecraft.core.Direction.EAST;
import static net.minecraft.core.Direction.WEST;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;
import net.dumbcode.projectnublar.block.entity.EggPrinterBlockEntity;
import net.dumbcode.projectnublar.block.entity.EggPrinterMachine;
import net.dumbcode.projectnublar.block.entity.GeneratorBlockEntity;
import net.dumbcode.projectnublar.block.entity.IncubatorBlockEntity;
import net.dumbcode.projectnublar.block.entity.IncubatorMenu;
import net.dumbcode.projectnublar.block.entity.IncubatorSounds;
import net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.incubator.rule.ArmEvent;
import net.dumbcode.projectnublar.incubator.rule.ArmFrame;
import net.dumbcode.projectnublar.incubator.rule.ArmTimeline;
import net.dumbcode.projectnublar.incubator.rule.EggKind;
import net.dumbcode.projectnublar.incubator.rule.IncubatorState;
import net.dumbcode.projectnublar.incubator.rule.LidLift;
import net.dumbcode.projectnublar.machine.AwayCredit;
import net.dumbcode.projectnublar.machine.MachineBlock;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.machine.MachinePartBlock;
import net.dumbcode.projectnublar.machine.MachineRegistration;
import net.dumbcode.projectnublar.machine.rule.DoorSwing;
import net.dumbcode.projectnublar.platform.Services;
import net.dumbcode.projectnublar.power.api.AwayMember.Readiness;
import net.dumbcode.projectnublar.power.api.PowerLine;
import net.dumbcode.projectnublar.printer.rule.Blend;
import net.dumbcode.projectnublar.printer.rule.PrintState;
import net.dumbcode.projectnublar.printer.rule.PrinterPose;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.SectionPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;

/**
 * A machine of a lab whose line is not whole: it remembers its last tick, and while it waits it
 * stands still and keeps what it has. Then it does the ticks of the wait at once, in silence. A
 * test holds the machine as its line would ({@link MachineBlockEntity#setHeldForTests}).
 *
 * <p>The numbers are the default config's: a Test Machine draws 20 FE per tick and works for 100
 * ticks on its own charge.
 */
public final class MachineAwayGameTests {
    private static final BlockPos MACHINE = new BlockPos(3, FLOOR_Y, 3);

    /** A second machine, with room for a generator that touches both. */
    private static final BlockPos TWIN = MACHINE.east(2);

    private static final BlockPos SEQUENCER = new BlockPos(6, FLOOR_Y, 6);

    /** Changes a block and tells no neighbour, as a chunk that comes with a change of its own. */
    private static final int SILENT = Block.UPDATE_SKIP_ALL_SIDEEFFECTS;

    private static final String ADDED = "projectnublar";
    private static final String CLOCK = "away_clock";
    private static final String STALL = "stall";

    /** Half an hour, the trip that the package is made for. */
    private static final int TRIP = 36_000;

    private MachineAwayGameTests() {
        throw new AssertionError("No instances");
    }

    // What the tests share.

    public static CompoundTag save(GameTestHelper helper, BlockEntity machine) {
        return machine.saveWithFullMetadata(helper.getLevel().registryAccess());
    }

    /**
     * Takes the credit out of a save that a member writes right after a replay. The member keeps it
     * up to its next live tick, because it does not know whether more ticks of the past follow. A
     * member that lived the ticks has none.
     *
     * @param save the save, which changes
     * @return {@code save}
     */
    public static CompoundTag withoutCredit(GameTestHelper helper, CompoundTag save) {
        CompoundTag added = save.getCompoundOrEmpty(ADDED);
        helper.assertTrue(added.contains(AwayCredit.SAVE_KEY), "no credit in " + save);
        added.remove(AwayCredit.SAVE_KEY);
        if (added.isEmpty()) {
            save.remove(ADDED);
        }
        return save;
    }

    /** Reads a save into a block entity as a structure, a hand-over or a command does. */
    public static void read(GameTestHelper helper, BlockEntity target, CompoundTag save) {
        RegistryAccess registries = helper.getLevel().registryAccess();
        target.loadWithComponents(
                TagValueInput.create(ProblemReporter.DISCARDING, registries, save));
    }

    private static int unfedTicks(GameTestHelper helper, MachineBlockEntity machine) {
        return save(helper, machine).getIntOr("unfed_ticks", -1);
    }

    // The clock.

    /** Only a tick that ran says so. A clock that is set, forward or back, is no tick. */
    public static void didTickIsSetOnlyByATick(GameTestHelper helper) {
        TestMachineBlockEntity machine = assemble(helper, MACHINE);
        machine.raiseAwayClock(now(helper));
        helper.assertValueEqual(machine.awayClock(), NO_CLOCK, "the clock of a new machine");
        helper.startSequence()
                .thenExecuteAfter(
                        3,
                        () -> {
                            assertTicked(helper, machine);
                            helper.assertFalse(
                                    machine.didTick(now(helper) - 1), "two ticks at once");
                            machine.setHeldForTests(true);
                        })
                .thenExecuteAfter(
                        5,
                        () -> {
                            long now = now(helper);
                            helper.assertValueEqual(machine.awayClock(), now - 5, "the held clock");
                            helper.assertFalse(machine.didTick(now), "a held machine ticked");

                            machine.raiseAwayClock(now - 6);
                            helper.assertValueEqual(
                                    machine.awayClock(), now - 5, "raised to the past");
                            machine.raiseAwayClock(now + 7);
                            helper.assertValueEqual(
                                    machine.awayClock(), now + 7, "the raised clock");
                            machine.skipAway(now);
                            helper.assertValueEqual(machine.awayClock(), now, "the skipped clock");
                            helper.assertFalse(
                                    machine.didTick(now), "a clock that is set is no tick");
                            machine.setHeldForTests(false);
                        })
                .thenExecuteAfter(1, () -> assertTicked(helper, machine))
                .thenSucceed();
    }

    private static void assertTicked(GameTestHelper helper, MachineBlockEntity machine) {
        helper.assertTrue(machine.didTick(now(helper)), "the machine did not tick");
        helper.assertValueEqual(machine.awayClock(), now(helper), "the clock after a tick");
    }

    /**
     * A chunk load brings the clock of the save. A structure or a command that writes the same save
     * into a machine of the world brings none, so a copied lab owes no time.
     */
    public static void aSaveReadIntoAPlacedMachineBringsNoClock(GameTestHelper helper) {
        TestMachineBlockEntity machine = assemble(helper, MACHINE);
        TestMachineBlockEntity placed = assemble(helper, TWIN);
        helper.startSequence()
                .thenExecuteAfter(1, () -> placed.setHeldForTests(true))
                .thenExecuteAfter(
                        5,
                        () -> {
                            long now = now(helper);
                            machine.setAwayClockForTests(now - TRIP);
                            helper.assertValueEqual(
                                    savedAndLoaded(helper, machine).awayClock(),
                                    now - TRIP,
                                    "the clock after a chunk load");

                            helper.assertValueEqual(placed.awayClock(), now - 5, "the held clock");
                            read(helper, placed, save(helper, machine));
                            helper.assertValueEqual(placed.awayClock(), now, "the clock of a copy");
                        })
                .thenSucceed();
    }

    /** A machine that is saved before its first tick has no clock, and a load gives it none. */
    public static void aSaveWithNoClockStaysWithNoClock(GameTestHelper helper) {
        List<MachineRegistration<?>> machines =
                List.of(
                        BlockInit.PROCESSOR_MACHINE,
                        BlockInit.SEQUENCER,
                        BlockInit.EGG_PRINTER,
                        BlockInit.INCUBATOR,
                        TestMachineInit.MACHINE);
        for (MachineRegistration<?> registration : machines) {
            String name = registration.definition().name();
            CompoundTag first = save(helper, inNoLevel(helper, registration));
            helper.assertFalse(holdsKey(first, CLOCK), name + " saved a clock with no tick");

            MachineBlockEntity loaded = inNoLevel(helper, registration);
            read(helper, loaded, first);
            helper.assertValueEqual(loaded.awayClock(), NO_CLOCK, name + " after the load");
            helper.assertValueEqual(save(helper, loaded), first, name + " saved again");
        }
        helper.succeed();
    }

    private static MachineBlockEntity inNoLevel(
            GameTestHelper helper, MachineRegistration<?> registration) {
        return registration
                .masterType()
                .get()
                .create(
                        helper.absolutePos(MACHINE),
                        registration.block().get().defaultBlockState());
    }

    /** The clock is in the save and never goes to a client. */
    public static void theUpdateTagHoldsNoClock(GameTestHelper helper) {
        TestMachineBlockEntity machine = assemble(helper, MACHINE);
        helper.startSequence()
                .thenExecuteAfter(
                        2,
                        () -> {
                            CompoundTag added = save(helper, machine).getCompoundOrEmpty(ADDED);
                            helper.assertValueEqual(
                                    added.getLongOr(CLOCK, NO_CLOCK),
                                    now(helper),
                                    "the saved clock");
                            CompoundTag update =
                                    machine.getUpdateTag(helper.getLevel().registryAccess());
                            helper.assertFalse(holdsKey(update, CLOCK), "a clock in " + update);
                        })
                .thenSucceed();
    }

    // The wait.

    /**
     * A working machine that waits for its line stands still: its run, its 600 FE and its count of
     * ticks with no supply stay for 300 ticks, and it stays lit. Then it works on at once.
     */
    public static void aHeldMachineDoesNoWorkAndKeepsItsCharge(GameTestHelper helper) {
        TestMachineBlockEntity machine = assemble(helper, MACHINE);
        fillInput(machine, 1);
        machine.getEnergyStorage().setEnergy(700);
        helper.startSequence()
                .thenWaitUntil(() -> assertProgress(helper, machine, 5))
                .thenExecute(() -> {
                    assertStands(helper, machine, "before the wait");
                    machine.setHeldForTests(true);
                })
                .thenExecuteAfter(
                        300,
                        () -> {
                            assertStands(helper, machine, "after 300 ticks of waiting");
                            machine.setHeldForTests(false);
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            assertProgress(helper, machine, 6);
                            assertEnergy(helper, machine, 580, "after the first tick of work");
                        })
                .thenSucceed();
    }

    private static void assertStands(
            GameTestHelper helper, TestMachineBlockEntity machine, String when) {
        assertProgress(helper, machine, 5);
        assertEnergy(helper, machine, 600, when);
        helper.assertValueEqual(unfedTicks(helper, machine), 5, "unfed ticks " + when);
        helper.assertTrue(machine.isActive() && machine.isPowered(), "not lit " + when);
        helper.assertFalse(machine.isDark(), "No power " + when);
    }

    /** An egg with no power is on its way to die. While its Incubator waits, it does not count. */
    public static void aHeldIncubatorCountsNoStall(GameTestHelper helper) {
        IncubatorBlockEntity incubator = IncubatorFixtures.place(helper, MASTER);
        incubator.getEnergyStorage().setEnergy(0);
        IncubatorFixtures.putEgg(helper, incubator);
        helper.startSequence()
                .thenExecuteAfter(
                        5,
                        () -> {
                            int stall = IncubatorFixtures.count(helper, incubator, 0, STALL);
                            helper.assertTrue(
                                    stall >= 4, "the egg stalled for " + stall + " ticks");
                            IncubatorFixtures.setCount(helper, incubator, 0, STALL, 100);
                            incubator.setHeldForTests(true);
                        })
                .thenExecuteAfter(
                        300,
                        () -> {
                            assertStall(helper, incubator, 100);
                            incubator.setHeldForTests(false);
                        })
                .thenExecuteAfter(1, () -> assertStall(helper, incubator, 101))
                .thenSucceed();
    }

    private static void assertStall(
            GameTestHelper helper, IncubatorBlockEntity incubator, int ticks) {
        helper.assertValueEqual(
                IncubatorFixtures.count(helper, incubator, 0, STALL), ticks, "the stall");
    }

    /**
     * When an Incubator that waits gives up the time, its arm and its lid go on where they stood:
     * the clock takes the turn with it. The first one is raised by 5,000 ticks. The second one
     * waits for 100 ticks, gives them up and ends its turn after the ticks that were left.
     */
    public static void aClockThatIsRaisedMovesTheArmWithIt(GameTestHelper helper) {
        IncubatorBlockEntity raised = withRex(helper, MASTER);
        IncubatorBlockEntity skipped = withRex(helper, SECOND);
        long[] freeAt = new long[1];
        int[] ticksLeft = new int[1];
        helper.startSequence()
                .thenWaitUntil(() -> {
                    reach(helper, raised, TURN, 1, 10);
                    reach(helper, skipped, TURN, 1, 10);
                })
                .thenExecute(() -> {
                    long now = now(helper);
                    ticksLeft[0] = FIRST_TURN - (int) (now - skipped.armEvent().startGameTime());
                    skipped.setHeldForTests(true);
                    raised.setHeldForTests(true);
                    assertRaisedWithItsArm(helper, raised, now);
                })
                .thenExecuteAfter(
                        100,
                        () -> {
                            freeAt[0] = now(helper);
                            skipped.skipAway(freeAt[0]);
                            skipped.setHeldForTests(false);
                        })
                .thenWaitUntil(() -> reach(helper, skipped, RETURN, 1, 0))
                .thenExecute(() ->
                        helper.assertValueEqual(
                                now(helper) - freeAt[0],
                                (long) ticksLeft[0],
                                "the ticks from the end of the wait to the end of the turn"))
                .thenSucceed();
    }

    private static void assertRaisedWithItsArm(
            GameTestHelper helper, IncubatorBlockEntity incubator, long now) {
        ArmEvent turn = incubator.armEvent();
        LidLift lid = incubator.lid();
        helper.assertTrue(lid.moving(now), "the lid is up at tick 10 of the turn");

        incubator.raiseAwayClock(now + 5_000);

        ArmEvent later = incubator.armEvent();
        helper.assertValueEqual(
                later.startGameTime(), turn.startGameTime() + 5_000, "the start of the turn");
        ArmFrame before = pose(turn, now);
        ArmFrame after = pose(later, now + 5_000);
        assertNear(helper, after.x, before.x, "the hand's x");
        assertNear(helper, after.y, before.y, "the hand's y");
        assertNear(helper, after.z, before.z, "the hand's z");
        assertNear(
                helper,
                incubator.lid().heightPx(now + 5_000, 0),
                lid.heightPx(now, 0),
                "the height of the lid");
    }

    /**
     * A player takes the egg that the arm turns, or moves it, while the Incubator waits. The arm
     * goes back from where it stood. When the wait ends, 100 ticks later, the way back takes its 65
     * ticks, and the arm comes for the next egg 75 ticks after the end of the wait.
     */
    public static void anEggTakenInTheWaitSendsTheArmBackFromWhereItStood(GameTestHelper helper) {
        IncubatorBlockEntity taken = withEggs(helper, MASTER, DUE + 1, DUE);
        IncubatorBlockEntity moved = withEggs(helper, SECOND, DUE + 1, DUE);
        ServerPlayer player = makeMenuPlayer(helper, SECOND);
        long[] times = new long[2];
        helper.startSequence()
                .thenWaitUntil(() -> {
                    reach(helper, taken, TURN, 1, 120);
                    reach(helper, moved, TURN, 1, 120);
                })
                .thenExecute(() -> {
                    times[0] = now(helper);
                    taken.setHeldForTests(true);
                    moved.setHeldForTests(true);
                })
                .thenExecuteAfter(
                        100,
                        () -> {
                            ArmFrame stood = pose(taken.armEvent(), times[0]);
                            helper.assertFalse(taken.removeItem(0, 1).isEmpty(), "no egg");
                            assertGoesBack(helper, taken, times[0], stood);

                            stood = pose(moved.armEvent(), times[0]);
                            helper.assertTrue(
                                    moved.moveEgg(player, 0, RIGHT_PX, MID_PY), "no move");
                            assertGoesBack(helper, moved, times[0], stood);
                        })
                .thenExecuteAfter(
                        100,
                        () -> {
                            times[1] = now(helper);
                            for (IncubatorBlockEntity incubator : List.of(taken, moved)) {
                                incubator.skipAway(times[1]);
                                incubator.setHeldForTests(false);
                                helper.assertValueEqual(
                                        incubator.armEvent().startGameTime(),
                                        times[1],
                                        "the start of the way back after the wait");
                            }
                        })
                .thenExecuteAfter(
                        ArmTimeline.RETURN_TICKS - 1,
                        () -> {
                            helper.assertValueEqual(taken.armEvent().kind(), RETURN, "the arm");
                            helper.assertValueEqual(moved.armEvent().kind(), RETURN, "the arm");
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            assertRests(helper, taken);
                            assertRests(helper, moved);
                        })
                .thenExecuteAfter(
                        ArmTimeline.SEARCH_AFTER_RETURN_TICKS - ArmTimeline.RETURN_TICKS - 1,
                        () -> {
                            assertRests(helper, taken);
                            assertRests(helper, moved);
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            reach(helper, taken, TURN, 1, 0);
                            reach(helper, moved, TURN, 1, 0);
                        })
                .thenSucceed();
    }

    private static void assertGoesBack(
            GameTestHelper helper, IncubatorBlockEntity incubator, long heldAt, ArmFrame stood) {
        ArmEvent back = incubator.armEvent();
        helper.assertValueEqual(back.kind(), RETURN, "the arm");
        helper.assertValueEqual(back.startGameTime(), heldAt, "the start of the way back");
        assertNear(helper, back.from().x(), stood.x, "the hand's x");
        assertNear(helper, back.from().y(), stood.y, "the hand's y");
        assertNear(helper, back.from().z(), stood.z, "the hand's z");
    }

    /**
     * A machine that loses its power puffs three times in 20 ticks. When a wait comes after the
     * first puff and is given up, the other two do not come at once.
     */
    public static void aWaitDropsTheSmokeThatWasStillToCome(GameTestHelper helper) {
        TestMachineBlockEntity machine = assemble(helper, MACHINE);
        fillInput(machine, 1);
        machine.getEnergyStorage().setEnergy(0);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertValueEqual(machine.puffs(), 1, "puffs"))
                .thenExecute(() -> machine.setHeldForTests(true))
                .thenExecuteAfter(
                        50,
                        () -> {
                            machine.skipAway(now(helper));
                            machine.setHeldForTests(false);
                        })
                .thenExecuteAfter(
                        30,
                        () -> {
                            helper.assertTrue(machine.isDark(), "it has power");
                            helper.assertValueEqual(machine.puffs(), 1, "puffs after the wait");
                        })
                .thenSucceed();
    }

    /**
     * The update of the first tick of a wait stops the bar where the work stopped: a client that
     * has only this update still shows it 100 ticks later. The bar goes on with the machine.
     */
    public static void theWaitStopsTheBarOfTheClient(GameTestHelper helper) {
        TestMachineBlockEntity machine = assemble(helper, MACHINE);
        fillInput(machine, 1);
        machine.getEnergyStorage().setEnergy(700);
        TestMachineBlockEntity client =
                new TestMachineBlockEntity(machine.getBlockPos(), machine.getBlockState());
        int[] syncs = new int[1];
        helper.startSequence()
                .thenWaitUntil(() -> assertProgress(helper, machine, 20))
                .thenExecute(() -> {
                    syncs[0] = machine.syncsSent();
                    machine.setHeldForTests(true);
                })
                .thenExecuteAfter(
                        1,
                        () -> {
                            helper.assertValueEqual(
                                    machine.syncsSent(), syncs[0] + 1, "updates of the first tick");
                            read(helper, client, updateTag(helper, machine));
                            assertBar(helper, client);
                        })
                .thenExecuteAfter(
                        100,
                        () -> {
                            assertBar(helper, client);
                            helper.assertTrue(client.isActive(), "the machine is not lit");
                            helper.assertValueEqual(
                                    machine.syncsSent(), syncs[0] + 1, "updates of the wait");
                            machine.setHeldForTests(false);
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            helper.assertValueEqual(
                                    machine.syncsSent(), syncs[0] + 2, "updates after the wait");
                            read(helper, client, updateTag(helper, machine));
                            helper.assertTrue(client.clock(0).running(), "the bar still stands");
                        })
                .thenSucceed();
    }

    private static void assertBar(GameTestHelper helper, TestMachineBlockEntity client) {
        // 20 of 200 ticks.
        helper.assertValueEqual(
                client.progressFraction(0, now(helper), 0), 0.1F, "the bar of the client");
    }

    private static CompoundTag updateTag(GameTestHelper helper, MachineBlockEntity machine) {
        return machine.getUpdateTag(helper.getLevel().registryAccess());
    }

    /**
     * An egg that comes to the bed in the wait shows as always, with the share that it has done.
     */
    public static void aSlotChangeInTheWaitStillShows(GameTestHelper helper) {
        IncubatorBlockEntity incubator = IncubatorFixtures.place(helper, MASTER);
        incubator.setHeldForTests(true);
        int[] syncs = new int[1];
        helper.startSequence()
                .thenExecuteAfter(
                        5,
                        () -> {
                            syncs[0] = incubator.syncsSent();
                            incubator.setItem(0, IncubatorFixtures.rexEgg(helper, 0.4));
                        })
                .thenExecuteAfter(
                        MachineBlockEntity.SYNC_DELAY_TICKS,
                        () -> {
                            helper.assertValueEqual(
                                    incubator.syncsSent(), syncs[0] + 1, "updates for the egg");
                            IncubatorBlockEntity client =
                                    IncubatorFixtures.client(helper, incubator);
                            IncubatorFixtures.assertKind(helper, client, 0, EggKind.INCUBATING);
                            assertNear(
                                    helper,
                                    client.progressFraction(0, now(helper), 0),
                                    0.4,
                                    "the bar of the egg");
                        })
                .thenSucceed();
    }

    /**
     * An Incubator with an egg, an Egg Printer in the middle of a print and a Sequencer that can
     * start a synthesis are loaded, and wait before their first tick. The screens and the hover
     * boxes show what the machines did, and the wait takes no item, no energy and no time.
     */
    public static void aLoadedMachineShowsItsJobInTheWait(GameTestHelper helper) {
        EggPrinterBlockEntity printer = EggPrinterFixtures.ready(helper, SECOND, 1);
        // The chip of the fixture ends a print in some ticks.
        printer.setItem(EggPrinterMachine.SLOT_CHIP, ItemStack.EMPTY);
        SequencerBlockEntity sequencer =
                SequencerGameTests.placeAssembled(helper, new BlockPos(6, FLOOR_Y, 13));
        SequencerMachine.rigSynthesis(sequencer);
        List<MachineBlockEntity> before =
                List.of(IncubatorFixtures.ready(helper, MASTER), printer, sequencer);
        List<MachineBlockEntity> loaded = new ArrayList<>();
        helper.startSequence()
                .thenExecuteAfter(
                        10,
                        () -> {
                            helper.assertTrue(sequencer.canSynth(), "Begin is off before the load");
                            for (MachineBlockEntity machine : before) {
                                loaded.add(reloadHeld(helper, machine));
                            }
                        })
                .thenExecuteAfter(
                        2,
                        () -> {
                            var loadedIncubator = (IncubatorBlockEntity) loaded.get(0);
                            var loadedPrinter = (EggPrinterBlockEntity) loaded.get(1);
                            var loadedSequencer = (SequencerBlockEntity) loaded.get(2);
                            helper.assertValueEqual(
                                    loadedIncubator.state(),
                                    IncubatorState.INCUBATING,
                                    "the state on the screen of the Incubator");
                            helper.assertValueEqual(
                                    loadedPrinter.printState(),
                                    PrintState.PRINTING,
                                    "the state on the screen of the Egg Printer");
                            helper.assertTrue(loadedSequencer.canSynth(), "Begin is off");
                            assertHoverSaysWorking(helper, loadedIncubator);
                            assertHoverSaysWorking(helper, loadedPrinter);
                            for (int i = 0; i < loaded.size(); i++) {
                                assertHoldsTheSame(helper, before.get(i), loaded.get(i));
                            }
                        })
                .thenSucceed();
    }

    /**
     * Puts a machine that a chunk load makes from the save in the place of the old one, and holds
     * it before its first tick.
     */
    private static MachineBlockEntity reloadHeld(
            GameTestHelper helper, MachineBlockEntity machine) {
        ServerLevel level = helper.getLevel();
        var copy =
                (MachineBlockEntity)
                        BlockEntity.loadStatic(
                                machine.getBlockPos(),
                                machine.getBlockState(),
                                save(helper, machine),
                                level.registryAccess());
        helper.assertTrue(copy != null, "the machine did not reload");
        copy.setHeldForTests(true);
        level.setBlockEntity(copy);
        return copy;
    }

    /** Checks the state line that a client with the update tag of now shows. */
    private static void assertHoverSaysWorking(GameTestHelper helper, MachineBlockEntity machine) {
        var client =
                (MachineBlockEntity)
                        machine.getType().create(machine.getBlockPos(), machine.getBlockState());
        read(helper, client, updateTag(helper, machine));
        List<Component> lines = new ArrayList<>();
        client.addHoverLines(lines::add, now(helper));
        helper.assertTrue(
                lines.get(1).getContents() instanceof TranslatableContents state
                        && state.getKey().equals(MachineBlockEntity.WORKING_KEY),
                "the hover box says " + lines);
    }

    private static void assertHoldsTheSame(
            GameTestHelper helper, MachineBlockEntity before, MachineBlockEntity after) {
        String name = after.definition().name();
        helper.assertValueEqual(after.storedFe(), before.storedFe(), "FE in the " + name);
        helper.assertValueEqual(
                after.tasks().getFirst().progressTicks(),
                before.tasks().getFirst().progressTicks(),
                "ticks of the job of the " + name);
        for (int i = 0; i < after.getContainerSize(); i++) {
            helper.assertTrue(
                    ItemStack.matches(after.getItem(i), before.getItem(i)),
                    "slot " + i + " of the " + name + " holds " + after.getItem(i));
        }
    }

    /**
     * An Incubator that waits in the middle of a turn holds its arm and its lifted lid: a client
     * that has only the update of the first tick draws the same pose 100 ticks later.
     */
    public static void aHeldIncubatorHoldsItsArmAndLid(GameTestHelper helper) {
        IncubatorBlockEntity incubator = withRex(helper, MASTER);
        IncubatorBlockEntity client =
                new IncubatorBlockEntity(incubator.getBlockPos(), incubator.getBlockState());
        long[] heldAt = new long[1];
        helper.startSequence()
                .thenWaitUntil(() -> reach(helper, incubator, TURN, 1, 10))
                .thenExecute(() -> {
                    heldAt[0] = now(helper);
                    helper.assertTrue(incubator.lid().moving(heldAt[0]), "the lid is up already");
                    helper.assertValueEqual(incubator.poseHeldAt(), NO_CLOCK, "held at work");
                    incubator.setHeldForTests(true);
                })
                .thenExecuteAfter(
                        1,
                        () -> {
                            read(helper, client, updateTag(helper, incubator));
                            assertPoseOf(helper, client, incubator, heldAt[0]);
                        })
                .thenExecuteAfter(
                        100,
                        () -> {
                            assertPoseOf(helper, client, incubator, heldAt[0]);
                            incubator.skipAway(now(helper));
                            incubator.setHeldForTests(false);
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            read(helper, client, updateTag(helper, incubator));
                            helper.assertValueEqual(client.poseHeldAt(), NO_CLOCK, "held at work");
                            assertPoseOf(helper, client, incubator, now(helper));
                        })
                .thenSucceed();
    }

    /** Checks that a client draws the arm and the lid now as they are at a time of the server. */
    private static void assertPoseOf(
            GameTestHelper helper,
            IncubatorBlockEntity client,
            IncubatorBlockEntity server,
            long time) {
        long shown = client.poseTime(now(helper));
        ArmFrame drawn = pose(client.armEvent(), shown);
        ArmFrame stood = pose(server.armEvent(), time);
        assertNear(helper, drawn.x, stood.x, "the hand's x");
        assertNear(helper, drawn.y, stood.y, "the hand's y");
        assertNear(helper, drawn.z, stood.z, "the hand's z");
        assertNear(
                helper,
                client.lid().heightPx(client.lidTime(now(helper)), 0),
                server.lid().heightPx(time, 0),
                "the height of the lid");
    }

    /**
     * A player opens the screens of three machines that wait: the lids of the Incubator and of the
     * Egg Printer lift and the door of the Sequencer swings open, and all shut with the screens.
     * The save is the same after it, so it cost no work and no time.
     */
    public static void anOpenScreenMovesTheLidsAndTheDoorInTheWait(GameTestHelper helper) {
        BlockPos incubatorPos = new BlockPos(5, FLOOR_Y, 5);
        BlockPos printerPos = new BlockPos(12, FLOOR_Y, 5);
        BlockPos sequencerPos = new BlockPos(6, FLOOR_Y, 13);
        List<MachineBlockEntity> machines =
                List.of(
                        IncubatorFixtures.place(helper, incubatorPos),
                        EggPrinterFixtures.place(helper, printerPos),
                        SequencerGameTests.placeAssembled(helper, sequencerPos));
        List<ServerPlayer> players =
                List.of(
                        makeMenuPlayer(helper, incubatorPos),
                        makeMenuPlayer(helper, printerPos),
                        makeMenuPlayer(helper, sequencerPos));
        List<CompoundTag> saves = new ArrayList<>();
        helper.startSequence()
                .thenExecuteAfter(
                        100,
                        () -> {
                            for (MachineBlockEntity machine : machines) {
                                machine.setHeldForTests(true);
                                saves.add(save(helper, machine));
                            }
                        })
                .thenExecuteAfter(
                        5,
                        () -> {
                            assertOpened(helper, machines, 0);
                            for (int i = 0; i < machines.size(); i++) {
                                MachineBlockEntity machine = machines.get(i);
                                Services.PLATFORM.openMenu(
                                        players.get(i), machine, machine.getBlockPos());
                                helper.assertTrue(machine.screenOpen(), "no screen of " + machine);
                            }
                        })
                .thenExecuteAfter(
                        3,
                        () -> {
                            var client = clientOf(helper, (IncubatorBlockEntity) machines.get(0));
                            helper.assertTrue(
                                    client.lid().moving(client.lidTime(now(helper))),
                                    "the lid jumped");
                        })
                .thenExecuteAfter(
                        30,
                        () -> {
                            assertOpened(helper, machines, 1);
                            players.forEach(ServerPlayer::closeContainer);
                        })
                .thenExecuteAfter(
                        30,
                        () -> {
                            assertOpened(helper, machines, 0);
                            for (int i = 0; i < machines.size(); i++) {
                                helper.assertValueEqual(
                                        save(helper, machines.get(i)),
                                        saves.get(i),
                                        "the save after the wait");
                            }
                        })
                .thenSucceed();
    }

    private static IncubatorBlockEntity clientOf(
            GameTestHelper helper, IncubatorBlockEntity incubator) {
        var client = new IncubatorBlockEntity(incubator.getBlockPos(), incubator.getBlockState());
        read(helper, client, updateTag(helper, incubator));
        return client;
    }

    /**
     * Checks how far a client shows the lids of the Incubator and the Egg Printer and the door of
     * the Sequencer open, and that the renderer draws the last two exactly while they are.
     *
     * @param share 0 for shut, 1 for open
     */
    private static void assertOpened(
            GameTestHelper helper, List<MachineBlockEntity> machines, int share) {
        long now = now(helper);
        IncubatorBlockEntity incubator = clientOf(helper, (IncubatorBlockEntity) machines.get(0));
        assertNear(
                helper,
                incubator.lid().heightPx(incubator.lidTime(now), 0),
                share * LidLift.LIFT_PX,
                "the lid of the Incubator");

        MachineBlockEntity printer = machines.get(1);
        var printerClient =
                new EggPrinterBlockEntity(printer.getBlockPos(), printer.getBlockState());
        read(helper, printerClient, updateTag(helper, printer));
        Blend printerLid = printerClient.lidBlend();
        float target = printerLid.active() ? PrinterPose.LID_OPEN_DEGREES : 0;
        assertNear(
                helper,
                printerLid.value(target, now, 0),
                share * PrinterPose.LID_OPEN_DEGREES,
                "the lid of the Egg Printer");

        MachineBlockEntity sequencer = machines.get(2);
        var door = new SequencerBlockEntity(sequencer.getBlockPos(), sequencer.getBlockState());
        read(helper, door, updateTag(helper, sequencer));
        assertNear(
                helper,
                DoorSwing.angle(
                        door.screenOpen(),
                        door.screenFlipGameTime(),
                        door.doorAngleAtFlip(),
                        now,
                        0),
                share * DoorSwing.OPEN_ANGLE,
                "the door of the Sequencer");

        for (MachineBlockEntity machine : List.of(printer, sequencer)) {
            helper.assertValueEqual(
                    machine.getBlockState().getValue(MachineBlock.ANIMATED),
                    share == 1,
                    "the moving model of the " + machine.definition().name());
        }
    }

    // A save in the middle.

    /**
     * Two machines on one line lose their generator's power in the same tick. One is saved and
     * loaded right after the last fill, before a tick has seen that fill. Both work on for the same
     * ticks and go dark in the same tick.
     */
    public static void aSaveRightAfterAFillKeepsTheDarkCount(GameTestHelper helper) {
        TestMachineBlockEntity stays = assemble(helper, MACHINE);
        TestMachineBlockEntity loaded = assemble(helper, TWIN);
        fillInput(stays, 1);
        fillInput(loaded, 1);
        GeneratorBlockEntity generator = burning(helper, MACHINE.east(), 40);
        long[] lastFill = new long[1];
        helper.startSequence()
                .thenWaitUntil(
                        () -> helper.assertValueEqual(generator.burnTicksLeft(), 0, "burn ticks"))
                .thenExecute(() -> {
                    helper.assertValueEqual(generator.buffer().getEnergy(), 0, "FE left");
                    assertEnergy(helper, loaded, stays.storedFe(), "of the two machines");
                    lastFill[0] = now(helper);
                    reloadAfterAFill(helper, loaded);
                })
                .thenWaitUntil(() -> {
                    assertSameState(helper, stays, loaded);
                    helper.assertTrue(stays.isDark(), "still at work");
                })
                .thenExecute(() ->
                        helper.assertValueEqual(
                                // The tick that sees the fill, 100 more, and the one that stops.
                                now(helper) - lastFill[0],
                                102L,
                                "ticks from the last fill to the dark"))
                .thenExecuteAfter(100, () -> assertSameState(helper, stays, loaded))
                .thenSucceed();
    }

    /**
     * Two machines have a job and no energy. One is saved and loaded in the 20 ticks for which a
     * machine waits for power. Both stop with "No power" in the same tick.
     */
    public static void aSaveBeforeTheStopKeepsTheUnpaidTicks(GameTestHelper helper) {
        TestMachineBlockEntity stays = assemble(helper, MACHINE);
        TestMachineBlockEntity loaded = assemble(helper, TWIN);
        for (TestMachineBlockEntity machine : List.of(stays, loaded)) {
            fillInput(machine, 1);
            machine.getEnergyStorage().setEnergy(0);
        }
        helper.startSequence()
                .thenExecuteAfter(
                        10,
                        () -> {
                            helper.assertFalse(stays.isDark(), "it has stopped already");
                            read(helper, loaded, save(helper, loaded));
                        })
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                stays.isDark() || loaded.isDark(), "both still wait for power"))
                .thenExecute(() -> assertSameState(helper, stays, loaded))
                .thenSucceed();
    }

    private static GeneratorBlockEntity burning(GameTestHelper helper, BlockPos pos, int ticks) {
        helper.setBlock(pos, BlockInit.BASIC_GENERATOR.get());
        GeneratorBlockEntity generator = helper.getBlockEntity(pos, GeneratorBlockEntity.class);
        CompoundTag save = save(helper, generator);
        save.putInt("burn_ticks_left", ticks);
        save.putInt("lit_item_burn_ticks", 1600);
        save.putLong("last_burn_game_time", now(helper));
        read(helper, generator, save);
        return generator;
    }

    /** Checks that a chunk load gives the same save again, then loads the save into the machine. */
    private static void reloadAfterAFill(GameTestHelper helper, TestMachineBlockEntity machine) {
        CompoundTag save = save(helper, machine);
        CompoundTag added = save.getCompoundOrEmpty(ADDED);
        helper.assertTrue(added.getBooleanOr("network_filled", false), "no fill in " + save);
        helper.assertValueEqual(
                added.getIntOr("energy_at_last_tick", -1),
                machine.storedFe() - 100,
                "the energy at the last tick");
        helper.assertValueEqual(
                save(helper, savedAndLoaded(helper, machine)), save, "the save after a load");
        read(helper, machine, save);
    }

    private static void assertSameState(
            GameTestHelper helper, TestMachineBlockEntity stays, TestMachineBlockEntity loaded) {
        assertProgress(helper, loaded, stays.tasks().getFirst().progressTicks());
        assertEnergy(helper, loaded, stays.storedFe(), "of the loaded machine");
        helper.assertValueEqual(
                unfedTicks(helper, loaded), unfedTicks(helper, stays), "the unfed ticks");
        helper.assertValueEqual(loaded.isDark(), stays.isDark(), "No power");
        helper.assertValueEqual(loaded.takesPart(), stays.takesPart(), "the feed of the line");
    }

    // The replay.

    /** Two machines with one save: one lives on, the other waits and then does the same ticks. */
    private record Twins(MachineBlockEntity live, MachineBlockEntity away) {
        static Twins place(
                GameTestHelper helper,
                BlockPos master,
                BiFunction<GameTestHelper, BlockPos, MachineBlockEntity> placement) {
            return new Twins(
                    placement.apply(helper, master), placement.apply(helper, master.east(9)));
        }

        /** Loads the save of the first one into both, so that nothing else tells them apart. */
        void part(GameTestHelper helper) {
            CompoundTag save = save(helper, live);
            read(helper, live, save);
            read(helper, away, save);
            away.setHeldForTests(true);
        }

        /** Compares the saves in every key, after a live tick of both. */
        void assertAlike(GameTestHelper helper, String when) {
            assertSave(helper, away.saveCustomOnly(helper.getLevel().registryAccess()), when);
        }

        /** Compares the saves right after a replay of the one that waited. */
        void assertReplayed(GameTestHelper helper, String when) {
            CompoundTag save = away.saveCustomOnly(helper.getLevel().registryAccess());
            assertSave(helper, withoutCredit(helper, save), when);
        }

        private void assertSave(GameTestHelper helper, CompoundTag save, String when) {
            helper.assertValueEqual(
                    save,
                    live.saveCustomOnly(helper.getLevel().registryAccess()),
                    "the save of the " + live.definition().name() + " " + when);
        }
    }

    /** Does the ticks that a held machine owes, as its line does when it is whole again. */
    private static void replay(GameTestHelper helper, MachineBlockEntity machine, int ticks) {
        assertReady(helper, machine);
        machine.beginReplay();
        replayTicks(machine, ticks);
        machine.endReplay();
        helper.assertValueEqual(machine.awayClock(), now(helper), "the clock after the replay");
    }

    /** Replays the next {@code ticks} ticks after the machine's clock. */
    public static void replayTicks(MachineBlockEntity machine, int ticks) {
        for (int i = 0; i < ticks; i++) {
            machine.replayTick(machine.awayClock() + 1);
        }
    }

    /** Fails if the machine is not ready for a replay. */
    public static void assertReady(GameTestHelper helper, MachineBlockEntity machine) {
        helper.assertValueEqual(machine.prepareReplay(), Readiness.READY, "prepareReplay");
    }

    /**
     * Each machine has a full buffer and works on its own charge until it says "No power". The Test
     * Machine ends a run on the way, and the arm of the Incubator turns an egg. After 200 ticks one
     * twin has done them live and the other in a replay: their saves are equal, and 20 live ticks
     * later they still are.
     */
    public static void replayedTicksEqualLiveTicks(GameTestHelper helper) {
        Twins test = Twins.place(helper, new BlockPos(6, FLOOR_Y, 2), (h, pos) -> assemble(h, pos));
        Twins processors =
                Twins.place(helper, new BlockPos(6, FLOOR_Y, 6), ProcessorFixtures::place);
        Twins sequencers =
                Twins.place(
                        helper, new BlockPos(6, FLOOR_Y, 10), SequencerGameTests::placeAssembled);
        Twins printers =
                Twins.place(helper, new BlockPos(6, FLOOR_Y, 14), EggPrinterFixtures::place);
        Twins incubators =
                Twins.place(helper, new BlockPos(6, FLOOR_Y, 18), IncubatorFixtures::place);
        List<Twins> all = List.of(test, processors, sequencers, printers, incubators);
        for (Twins twins : all) {
            twins.live().definition().rig().accept(twins.live());
        }
        SequencerBlockEntity sequencer = (SequencerBlockEntity) sequencers.live();
        SequencerMachine.rigSynthesis(sequencer);
        sequencer.setItem(SequencerMachine.SLOT_DNA_INPUT, SequencerMachine.rigOtherSample());
        SequencerGameTests.beginWhenReady(helper, sequencer)
                .thenExecuteAfter(
                        2,
                        () -> {
                            ((TestMachineBlockEntity) test.live()).startRunAt(150);
                            IncubatorFixtures.setTurnWaits(
                                    helper, (IncubatorBlockEntity) incubators.live(), DUE);
                            for (Twins twins : all) {
                                twins.part(helper);
                            }
                            // The two arms would share the random of the level.
                            halfTurnsInPlace((IncubatorBlockEntity) incubators.live(), 3);
                            halfTurnsInPlace((IncubatorBlockEntity) incubators.away(), 3);
                        })
                .thenExecuteAfter(
                        200,
                        () -> {
                            for (Twins twins : all) {
                                MachineBlockEntity live = twins.live();
                                String name = live.definition().name();
                                helper.assertTrue(live.isDark(), name + " has power");
                                helper.assertFalse(live.isIdle(), name + " has no work");
                                replay(helper, twins.away(), 200);
                                twins.assertReplayed(helper, "after 200 ticks");
                                twins.away().setHeldForTests(false);
                            }
                            helper.assertValueEqual(
                                    test.away().getItem(TestMachine.SLOT_OUTPUT).getCount(),
                                    1,
                                    "stone");
                            helper.assertValueEqual(
                                    ((IncubatorBlockEntity) incubators.away()).armEvent().kind(),
                                    RETURN,
                                    "the arm");
                        })
                .thenExecuteAfter(
                        20,
                        () -> {
                            for (Twins twins : all) {
                                twins.assertAlike(helper, "20 ticks after the replay");
                            }
                        })
                .thenSucceed();
    }

    /** A machine with no power still counts the ticks in which its egg goes cold. */
    public static void aStalledEggDiesInAReplayAsInALiveLab(GameTestHelper helper) {
        IncubatorBlockEntity live = IncubatorFixtures.place(helper, MASTER);
        IncubatorBlockEntity away = IncubatorFixtures.place(helper, SECOND);
        Twins twins = new Twins(live, away);
        live.getEnergyStorage().setEnergy(0);
        IncubatorFixtures.putEgg(helper, live);
        helper.startSequence()
                .thenExecuteAfter(
                        2,
                        () -> {
                            IncubatorFixtures.setCount(helper, live, 0, STALL, 5_000);
                            twins.part(helper);
                            for (IncubatorBlockEntity incubator : List.of(live, away)) {
                                incubator.queueRolls(new float[] {1});
                                halfTurnsInPlace(incubator, 1);
                            }
                        })
                .thenExecuteAfter(
                        1_200,
                        () -> {
                            replay(helper, away, 1_200);
                            for (IncubatorBlockEntity incubator : List.of(live, away)) {
                                helper.assertTrue(
                                        incubator
                                                .getItem(0)
                                                .is(ItemInit.CRACKED_ARTIFICIAL_EGG.get()),
                                        "the bed holds " + incubator.getItem(0));
                            }
                            twins.assertReplayed(helper, "after 1,200 ticks");
                        })
                .thenSucceed();
    }

    /**
     * What happens in a replay is over when a player sees the machine again. In 500 replayed ticks
     * two runs end, an egg gets ready, an egg dies and three machines lose their power, with no
     * sound, no smoke and no update to a client. Then each sends one update with its look of now.
     */
    public static void aReplayIsSilent(GameTestHelper helper) {
        TestMachineBlockEntity machine = assemble(helper, MACHINE);
        machine.definition().rig().accept(machine);
        ProcessorBlockEntity processor =
                ProcessorFixtures.place(helper, new BlockPos(10, FLOOR_Y, 3));
        processor.definition().rig().accept(processor);
        IncubatorBlockEntity ready = IncubatorFixtures.ready(helper, new BlockPos(5, FLOOR_Y, 10));
        IncubatorBlockEntity dying = IncubatorFixtures.place(helper, new BlockPos(11, FLOOR_Y, 10));
        dying.getEnergyStorage().setEnergy(0);
        IncubatorFixtures.putEgg(helper, dying);
        List<MachineBlockEntity> all = List.of(machine, processor, ready, dying);
        List<List<Integer>> before = new ArrayList<>();
        helper.startSequence()
                .thenExecuteAfter(
                        30,
                        () -> {
                            ready.queueRolls(new float[] {1});
                            for (MachineBlockEntity working : List.of(machine, processor, ready)) {
                                helper.assertValueEqual(
                                        working.finishRunsNow(), 1, "runs at their last tick");
                            }
                            IncubatorFixtures.setCount(helper, dying, 0, STALL, 5_900);
                            for (MachineBlockEntity waiting : all) {
                                waiting.setHeldForTests(true);
                            }
                        })
                .thenExecuteAfter(
                        500,
                        () -> {
                            for (int i = 0; i < all.size(); i++) {
                                before.add(effects(all.get(i)));
                                replay(helper, all.get(i), 500);
                                assertEffects(helper, all.get(i), before.get(i), 0);
                            }
                            helper.assertFalse(
                                    machine.getItem(TestMachine.SLOT_OUTPUT).isEmpty(), "no stone");
                            helper.assertFalse(
                                    processor
                                            .getItem(ProcessorBlockEntity.OUTPUT_SLOT_START)
                                            .isEmpty(),
                                    "no tube of DNA");
                            IncubatorFixtures.assertKind(helper, ready, 0, EggKind.READY);
                            IncubatorFixtures.assertKind(helper, dying, 0, EggKind.DEAD);
                            for (MachineBlockEntity back : all) {
                                back.setHeldForTests(false);
                            }
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            for (int i = 0; i < all.size(); i++) {
                                assertEffects(helper, all.get(i), before.get(i), 1);
                            }
                        })
                .thenExecuteAfter(
                        30,
                        () -> {
                            helper.assertTrue(machine.isDark() && processor.isDark(), "power");
                            for (int i = 0; i < all.size(); i++) {
                                assertEffects(helper, all.get(i), before.get(i), 1);
                            }
                        })
                .thenSucceed();
    }

    /**
     * A player has the screen open while the Incubator catches up. Three eggs got ready in the past
     * and plant matter went in: the count of the units that go in stands, and the update names one
     * settlement, so that the screen takes the eggs as they are.
     */
    public static void anOpenScreenGetsNoBurstAfterAReplay(GameTestHelper helper) {
        IncubatorBlockEntity incubator = withEggs(helper, MASTER, 0, 0, 0);
        IncubatorMenu menu =
                IncubatorFixtures.open(helper, makeMenuPlayer(helper, MASTER), incubator);
        int[] before = new int[3];
        helper.startSequence()
                .thenExecuteAfter(
                        5,
                        () -> {
                            incubator.queueRolls(new float[] {1, 1, 1});
                            helper.assertValueEqual(incubator.finishRunsNow(), 3, "eggs");
                            before[0] = menu.intakeCount();
                            before[1] = incubator.plantMatter();
                            before[2] = IncubatorFixtures.client(helper, incubator).settlements();
                            incubator.setHeldForTests(true);
                        })
                .thenExecuteAfter(
                        500,
                        () -> {
                            replay(helper, incubator, 500);
                            helper.assertTrue(
                                    incubator.plantMatter() > before[1], "no plant matter went in");
                            helper.assertValueEqual(
                                    menu.intakeCount(), before[0], "the units that went in now");
                            IncubatorBlockEntity client =
                                    IncubatorFixtures.client(helper, incubator);
                            for (int place = 0; place < 3; place++) {
                                IncubatorFixtures.assertKind(helper, client, place, EggKind.READY);
                            }
                            helper.assertValueEqual(
                                    client.settlements(), before[2] + 1, "settlements");
                        })
                .thenSucceed();
    }

    /** Checks that a machine sent this many updates since then, and no sound and no smoke. */
    private static void assertEffects(
            GameTestHelper helper, MachineBlockEntity machine, List<Integer> before, int updates) {
        List<Integer> expected = new ArrayList<>(before);
        expected.set(0, before.getFirst() + updates);
        helper.assertValueEqual(
                effects(machine), expected, "what the " + machine.definition().name() + " showed");
    }

    /** Returns the count of the updates, then those of the sounds and of the smoke. */
    private static List<Integer> effects(MachineBlockEntity machine) {
        int syncs = machine.syncsSent();
        return switch (machine) {
            case TestMachineBlockEntity test ->
                    List.of(
                            syncs,
                            test.startSounds(),
                            test.finishedSounds(),
                            test.powerDownSounds(),
                            test.puffs());
            case ProcessorBlockEntity processor ->
                    List.of(
                            syncs,
                            processor.startSounds(),
                            processor.finishedSounds(),
                            processor.powerDownSounds());
            case IncubatorBlockEntity incubator ->
                    List.of(
                            syncs,
                            incubator.startSounds(),
                            incubator.eggDoneSounds(),
                            incubator.eggDiesSounds(),
                            incubator.powerDownSounds());
            default -> throw new IllegalArgumentException("No counts of " + machine);
        };
    }

    /**
     * The arm turns three eggs in a chain and goes back. The line feeds the Incubator meanwhile.
     */
    public static void aReplayPlaysNoArmSound(GameTestHelper helper) {
        IncubatorBlockEntity incubator = withEggs(helper, MASTER, DUE, DUE, DUE);
        halfTurnsInPlace(incubator, 3);
        incubator.setHeldForTests(true);
        helper.startSequence()
                .thenExecuteAfter(
                        500,
                        () -> {
                            assertReady(helper, incubator);
                            incubator.beginReplay();
                            for (int i = 0; i < 500; i++) {
                                replayTicks(incubator, 1);
                                incubator.fill(incubator.roomFe());
                            }
                            incubator.endReplay();
                            for (int place = 0; place < 3; place++) {
                                helper.assertTrue(
                                        IncubatorFixtures.count(
                                                        helper, incubator, place, "turn_wait")
                                                < DUE,
                                        "the arm did not turn egg " + place);
                            }
                            assertRests(helper, incubator);
                            for (Identifier sound :
                                    List.of(
                                            IncubatorSounds.ARM_SWING_ID,
                                            IncubatorSounds.ARM_REACH_ID,
                                            IncubatorSounds.ARM_GRIP_ID,
                                            IncubatorSounds.ARM_TURN_ID)) {
                                helper.assertValueEqual(incubator.armSounds(sound), 0, "" + sound);
                            }
                            helper.assertValueEqual(incubator.lidOpenSounds(), 0, "lid opens");
                            helper.assertValueEqual(incubator.lidCloseSounds(), 0, "lid closes");
                        })
                .thenSucceed();
    }

    /** The roll of a print is a result, so the egg breaks. Nobody hears or sees it. */
    public static void aFailedPrintInAReplayBreaksTheEggInSilence(GameTestHelper helper) {
        EggPrinterBlockEntity printer = EggPrinterFixtures.ready(helper, MACHINE, 1);
        printer.queueRolls(new float[] {0});
        hold(helper, printer);
        printer.setAwayClockForTests(now(helper) - 15);
        replay(helper, printer, 15);
        ItemStack egg = printer.getItem(EggPrinterMachine.SLOT_EGG_OUTPUT);
        helper.assertTrue(egg.is(ItemInit.CRACKED_ARTIFICIAL_EGG.get()), "the output is " + egg);
        helper.assertValueEqual(printer.eggBreakSounds(), 0, "break sounds");
        helper.assertValueEqual(printer.startSounds(), 0, "start sounds");
        helper.succeed();
    }

    /** Holds a machine that has done no tick, at the game time of now. */
    private static void hold(GameTestHelper helper, MachineBlockEntity machine) {
        machine.setHeldForTests(true);
        machine.skipAway(now(helper));
    }

    /** The syringe is there and the switch is off. An open screen gets no run that ends now. */
    public static void aSynthesisThatEndsInAReplaySwitchesOff(GameTestHelper helper) {
        SequencerBlockEntity sequencer = SequencerGameTests.placeAssembled(helper, SEQUENCER);
        SequencerMachine.rigSynthesis(sequencer);
        SequencerGameTests.beginWhenReady(helper, sequencer)
                .thenExecute(() -> {
                    sequencer.setHeldForTests(true);
                    helper.assertValueEqual(sequencer.finishRunsNow(), 1, "runs at the last tick");
                    // The skip gives up the time that the machine owes, so the clock goes back now.
                    sequencer.setAwayClockForTests(now(helper) - 5);
                    replay(helper, sequencer, 5);
                    helper.assertFalse(
                            sequencer.getItem(SequencerMachine.SLOT_SYNTHESIS_OUTPUT).isEmpty(),
                            "no syringe");
                    helper.assertFalse(sequencer.isSynthesizing(), "synthesis is still on");
                    helper.assertValueEqual(
                            sequencer.sequencerData().get(SequencerBlockEntity.DATA_SYNTHESIS_DONE),
                            0,
                            "runs that the screen counts");
                })
                .thenSucceed();
    }

    /**
     * An Incubator on another mod's cable got no energy while it was away, and nobody knows how
     * much it missed. A replay leaves its egg, its charge and its counts as they are and moves the
     * clock, and with it the turn that the arm is in.
     */
    public static void aMachineFedFromOutsideDoesNothingInAReplay(GameTestHelper helper) {
        IncubatorBlockEntity incubator = IncubatorFixtures.ready(helper, MASTER);
        IncubatorFixtures.setTurnWaits(helper, incubator, DUE);
        CompoundTag[] held = new CompoundTag[1];
        helper.startSequence()
                .thenWaitUntil(() -> reach(helper, incubator, TURN, 1, 30))
                .thenExecute(() -> incubator.getEnergyStorage().setEnergy(500))
                .thenExecuteAfter(2, () -> incubator.getEnergyStorage().fill(100, false))
                .thenExecuteAfter(
                        1,
                        () -> {
                            helper.assertFalse(incubator.takesPart(), "it is on no other cable");
                            helper.assertFalse(incubator.isIdle(), "no egg incubates");
                            incubator.setHeldForTests(true);
                            held[0] = save(helper, incubator);
                        })
                .thenExecuteAfter(
                        500,
                        () -> {
                            ArmEvent turn = incubator.armEvent();
                            assertReady(helper, incubator);
                            incubator.beginReplay();
                            replayTicks(incubator, 400);
                            incubator.passRest(100);
                            incubator.endReplay();
                            CompoundTag added = held[0].getCompoundOrEmpty(ADDED);
                            added.putLong(CLOCK, now(helper));
                            added.store("arm", ArmEvent.CODEC, turn.delayed(500));
                            helper.assertValueEqual(
                                    withoutCredit(helper, save(helper, incubator)),
                                    held[0],
                                    "the save after the replay");
                        })
                .thenSucceed();
    }

    /** A line may pass over the time of a machine at rest: nothing in it changes by itself. */
    public static void aMachineAtRestSaysSo(GameTestHelper helper) {
        TestMachineBlockEntity idle = assemble(helper, MACHINE);
        TestMachineBlockEntity asleep = assemble(helper, MACHINE.east(3));
        TestMachineBlockEntity counting = assemble(helper, MACHINE.east(6));
        TestMachineBlockEntity working = assemble(helper, MACHINE.east(9));
        IncubatorBlockEntity stalling =
                IncubatorFixtures.place(helper, new BlockPos(6, FLOOR_Y, 10));
        fillInput(asleep, 1);
        counting.getEnergyStorage().setEnergy(700);
        fillInput(working, 1);
        working.getEnergyStorage().setEnergy(700);
        stalling.getEnergyStorage().setEnergy(0);
        IncubatorFixtures.putEgg(helper, stalling);
        assertRestTicks(helper, idle, 0, "before its first rules check");
        helper.startSequence()
                // The manager first tells a new machine beside no cable that it has no line.
                .thenExecuteAfter(3, () -> counting.powerLineChanged(PowerLine.DARK))
                .thenExecuteAfter(
                        30,
                        () -> {
                            assertRestTicks(helper, idle, Long.MAX_VALUE, "with nothing to do");
                            helper.assertTrue(asleep.isDark() && !asleep.isIdle(), "not asleep");
                            assertRestTicks(helper, asleep, Long.MAX_VALUE, "in the dark sleep");
                            assertRestTicks(helper, working, 0, "at work");
                            assertRestTicks(helper, stalling, 0, "with an egg that stalls");
                            helper.assertFalse(counting.isDark(), "the count is over");
                            assertRestTicks(helper, counting, 0, "on a dead line");
                        })
                .thenExecuteAfter(
                        100,
                        () -> {
                            helper.assertTrue(counting.isDark(), "the count is not over");
                            assertRestTicks(
                                    helper, counting, Long.MAX_VALUE, "dark on a dead line");
                            assertRestTicks(helper, working, Long.MAX_VALUE, "out of charge");
                            assertRestTicks(helper, stalling, 0, "with an egg that stalls");
                            long clock = idle.awayClock();
                            idle.passRest(36_000);
                            helper.assertValueEqual(
                                    idle.awayClock() - clock, 36_000L, "the ticks passed");
                        })
                .thenSucceed();
    }

    private static void assertRestTicks(
            GameTestHelper helper, MachineBlockEntity machine, long ticks, String when) {
        helper.assertValueEqual(
                machine.restTicks(),
                ticks,
                "rest ticks of the " + machine.definition().name() + " " + when);
    }

    /** A config reload in the middle of a print is seen at the edge check, which is mostly look. */
    public static void aReplayStillSeesAChangedPrinterCost(GameTestHelper helper) {
        EggPrinterBlockEntity printer = EggPrinterFixtures.ready(helper, MACHINE, 1);
        printer.setItem(EggPrinterMachine.SLOT_BONE_MEAL, new ItemStack(Items.BONE_MEAL, 16));
        hold(helper, printer);
        assertReady(helper, printer);
        printer.beginReplay();
        replayTicks(printer, 5);
        helper.assertValueEqual(printProgress(printer), 5, "paid ticks before the change");

        var raised = new CommonConfigTestEnvironment("printer.bone_meal_per_egg", 20);
        int original = raised.setup(helper.getLevel());
        try {
            // The first tick sees the new cost at its end, the second one asks the rules.
            replayTicks(printer, 4);
            helper.assertValueEqual(printProgress(printer), 6, "paid ticks at the pause");
        } finally {
            raised.teardown(helper.getLevel(), original);
        }
        printer.endReplay();
        helper.succeed();
    }

    private static int printProgress(EggPrinterBlockEntity printer) {
        return printer.tasks().getFirst().progressTicks();
    }

    /**
     * The back half of a Sequencer stands in a chunk that is not loaded: nobody can say yet whether
     * it is whole. With the chunk it is ready. A Test Machine whose upper cell is gone breaks.
     */
    public static void aMachineWithAMissingCellChunkIsNotReady(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos arena = helper.absolutePos(MACHINE);
        int middleZ =
                SectionPos.sectionToBlockCoord(SectionPos.blockToSectionCoord(arena.getZ()), 8);
        BlockPos master = edgeMaster(level, new BlockPos(arena.getX(), 0, middleZ), WEST);
        List<BlockPos> cells = new ArrayList<>();
        try {
            SequencerBlockEntity sequencer = placeLoadedCells(level, master, cells);
            helper.assertValueEqual(cells.size(), 4, "loaded cells");
            helper.assertValueEqual(
                    sequencer.prepareReplay(), Readiness.WAIT, "with half of the cells");
            helper.assertFalse(level.isLoaded(master.west()), "the check loaded the chunk");

            level.getChunk(master.west());
            placeCells(level, sequencer, cells);
            helper.assertValueEqual(cells.size(), 8, "loaded cells");
            assertReady(helper, sequencer);
        } finally {
            for (BlockPos cell : cells) {
                level.setBlock(cell, Blocks.AIR.defaultBlockState(), SILENT);
            }
        }

        // A live tick has found every cell of this one before.
        TestMachineBlockEntity broken = assemble(helper, MACHINE);
        AllowedTick.allow(broken, level);
        MachineBlockEntity.serverTick(level, broken.getBlockPos(), broken.getBlockState(), broken);
        level.setBlock(helper.absolutePos(MACHINE.above()), Blocks.AIR.defaultBlockState(), SILENT);
        helper.assertValueEqual(broken.prepareReplay(), Readiness.GONE, "with a cell gone");
        assertMachineGone(helper, MACHINE);
        helper.succeed();
    }

    /** Places a Sequencer that faces east, so that its back half lies west of the master. */
    private static SequencerBlockEntity placeLoadedCells(
            ServerLevel level, BlockPos master, List<BlockPos> placed) {
        BlockState state =
                BlockInit.SEQUENCER
                        .block()
                        .get()
                        .defaultBlockState()
                        .setValue(MachineBlock.FACING, EAST)
                        .setValue(MachineBlock.PARTS, SequencerMachine.DEFINITION.fullPartsMask());
        level.setBlock(master, state, SILENT);
        placed.add(master);
        SequencerBlockEntity sequencer = (SequencerBlockEntity) level.getBlockEntity(master);
        placeCells(level, sequencer, placed);
        return sequencer;
    }

    /** Places the part cells that lie in a loaded chunk and are not placed yet. */
    private static void placeCells(
            ServerLevel level, SequencerBlockEntity sequencer, List<BlockPos> placed) {
        BlockState part =
                BlockInit.SEQUENCER
                        .partBlock()
                        .get()
                        .defaultBlockState()
                        .setValue(MachinePartBlock.FACING, EAST);
        int[] cell = new int[1];
        sequencer.anyCell(pos -> {
            if (!placed.contains(pos) && level.isLoaded(pos)) {
                level.setBlock(pos, part.setValue(MachinePartBlock.CELL, cell[0]), SILENT);
                placed.add(pos);
            }
            cell[0]++;
            return false;
        });
    }
}
