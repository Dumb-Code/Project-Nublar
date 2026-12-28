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
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.FLOOR_Y;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.assemble;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.assertEnergy;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.assertProgress;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.fillInput;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.holdsKey;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.makeMenuPlayer;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.savedAndLoaded;
import static net.dumbcode.projectnublar.incubator.rule.ArmEvent.Kind.RETURN;
import static net.dumbcode.projectnublar.incubator.rule.ArmEvent.Kind.TURN;
import static net.dumbcode.projectnublar.power.api.AwayMember.NO_CLOCK;

import java.util.List;
import net.dumbcode.projectnublar.block.entity.GeneratorBlockEntity;
import net.dumbcode.projectnublar.block.entity.IncubatorBlockEntity;
import net.dumbcode.projectnublar.incubator.rule.ArmEvent;
import net.dumbcode.projectnublar.incubator.rule.ArmFrame;
import net.dumbcode.projectnublar.incubator.rule.ArmTimeline;
import net.dumbcode.projectnublar.incubator.rule.LidLift;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.machine.MachineRegistration;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.TagValueInput;

/**
 * A machine of a lab whose line is not whole: it remembers its last tick, and while it waits it
 * stands still and keeps what it has. A test holds the machine as its line would ({@link
 * MachineBlockEntity#setHeldForTests}).
 *
 * <p>The numbers are the default config's: a Test Machine draws 20 FE per tick and works for 100
 * ticks on its own charge.
 */
public final class MachineAwayGameTests {
    private static final BlockPos MACHINE = new BlockPos(3, FLOOR_Y, 3);

    /** A second machine, with room for a generator that touches both. */
    private static final BlockPos TWIN = MACHINE.east(2);

    private static final String ADDED = "projectnublar";
    private static final String CLOCK = "away_clock";
    private static final String STALL = "stall";

    /** Half an hour, the trip that the package is made for. */
    private static final int TRIP = 36_000;

    private MachineAwayGameTests() {
        throw new AssertionError("No instances");
    }

    // What the tests share.

    private static CompoundTag save(GameTestHelper helper, BlockEntity machine) {
        return machine.saveWithFullMetadata(helper.getLevel().registryAccess());
    }

    /** Reads a save into a block entity as a structure, a hand-over or a command does. */
    private static void read(GameTestHelper helper, BlockEntity target, CompoundTag save) {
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
}
