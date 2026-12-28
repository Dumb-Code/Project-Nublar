package net.dumbcode.projectnublar.gametest.machine;

import static net.dumbcode.projectnublar.gametest.machine.IncubatorArmGameTests.DUE;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorArmGameTests.FIRST_TURN;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorArmGameTests.NEXT_TURN;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorArmGameTests.REX;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorArmGameTests.assertNear;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorArmGameTests.assertRests;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorArmGameTests.assertReturnsNow;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorArmGameTests.assertSpin;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorArmGameTests.assertWait;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorArmGameTests.drawNewDirection;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorArmGameTests.laid;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorArmGameTests.now;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorArmGameTests.pose;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorArmGameTests.reach;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorArmGameTests.withEggs;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorArmGameTests.withRex;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.MASTER;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.MID_PX;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.MID_PY;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.SECOND;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.assertKind;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.client;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.editSave;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.fillBuffer;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.finish;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.halfTurnsInPlace;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.open;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.place;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.progress;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.putEgg;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.reload;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.setCount;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.setSpin;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.setTurnWaits;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.tabEggs;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.takeIn;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.makeMenuPlayer;
import static net.dumbcode.projectnublar.incubator.rule.ArmEvent.Kind.RETURN;
import static net.dumbcode.projectnublar.incubator.rule.ArmEvent.Kind.TURN;
import static net.dumbcode.projectnublar.incubator.rule.IncubatorRules.EGG_PLACES;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.dumbcode.projectnublar.block.entity.IncubatorBlockEntity;
import net.dumbcode.projectnublar.incubator.rule.ArmEvent;
import net.dumbcode.projectnublar.incubator.rule.ArmFrame;
import net.dumbcode.projectnublar.incubator.rule.ArmSolver;
import net.dumbcode.projectnublar.incubator.rule.ArmTimeline;
import net.dumbcode.projectnublar.incubator.rule.EggKind;
import net.dumbcode.projectnublar.incubator.rule.HandPose;
import net.dumbcode.projectnublar.incubator.rule.LidLift;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;

/**
 * The Incubator's lid, and what the arm and the lid leave outside the server's tick: the updates,
 * the save and the pose on two clients. {@link IncubatorArmGameTests} has the turns of the arm.
 */
public final class IncubatorLidAndSaveGameTests {
    /** Chunks west of the test to the chunks of the two unload tests; Task 10's is at 704. */
    private static final int RELOAD_CHUNKS_WEST = 768;

    private static final int RETURN_CHUNKS_WEST = 832;

    /** The next tick with no power ends the five minutes in which an egg can live without it. */
    private static final int LAST_STALL_TICK = 5999;

    private IncubatorLidAndSaveGameTests() {
        throw new AssertionError("No instances");
    }

    // The lid.

    private static void assertLid(
            GameTestHelper helper, IncubatorBlockEntity incubator, boolean up, int ticks) {
        LidLift lid = incubator.lid();
        helper.assertValueEqual(lid.up(), up, "whether the lid goes up");
        helper.assertValueEqual(lid.ticks(now(helper), 0), (float) ticks, "the count of the lid");
    }

    /** First an open screen with no egg due, then a whole turn with the screen closed. */
    public static void theIncubatorLidIsUpForAnOpenScreenForATurnAndFor50TicksOfTheReturn(
            GameTestHelper helper) {
        var incubator = withEggs(helper, MASTER, 0);
        var player = makeMenuPlayer(helper, MASTER);
        helper.startSequence()
                .thenExecuteAfter(
                        5,
                        () -> {
                            assertLid(helper, incubator, false, 0);
                            open(helper, player, MASTER);
                        })
                .thenExecuteAfter(1, () -> assertLid(helper, incubator, true, 0))
                .thenExecuteAfter(12, () -> assertLid(helper, incubator, true, 12))
                .thenExecuteAfter(30, () -> assertLid(helper, incubator, true, 20))
                .thenExecute(player::closeContainer)
                .thenExecuteAfter(1, () -> assertLid(helper, incubator, false, 20))
                .thenExecuteAfter(5, () -> assertLid(helper, incubator, false, 15))
                .thenExecuteAfter(
                        30,
                        () -> {
                            assertLid(helper, incubator, false, 0);
                            assertRests(helper, incubator);
                            setTurnWaits(helper, incubator, DUE);
                        })
                .thenWaitUntil(() -> reach(helper, incubator, TURN, 1, 0))
                .thenExecuteFor(
                        FIRST_TURN + 49,
                        () -> helper.assertTrue(incubator.lid().up(), "the lid is not up"))
                .thenExecute(() -> {
                    reach(helper, incubator, RETURN, 1, 49);
                    assertLid(helper, incubator, true, 20);
                })
                .thenExecuteAfter(1, () -> assertLid(helper, incubator, false, 20))
                .thenExecuteAfter(20, () -> assertLid(helper, incubator, false, 0))
                .thenSucceed();
    }

    /** The folded arm stands under the lid until the lid is out of its way. */
    public static void theLidIsFullyUpBeforeTheArmTurns(GameTestHelper helper) {
        var incubator = withEggs(helper, MASTER, DUE);
        helper.startSequence()
                .thenWaitUntil(() -> reach(helper, incubator, TURN, 1, 0))
                .thenExecuteFor(
                        20,
                        () ->
                                helper.assertValueEqual(
                                        pose(incubator.armEvent(), now(helper)).yaw,
                                        0F,
                                        "the arm under the lid"))
                .thenExecute(() -> {
                    reach(helper, incubator, TURN, 1, 20);
                    assertLid(helper, incubator, true, 20);
                    ArmEvent turn = incubator.armEvent();
                    assertNear(helper, pose(turn, now(helper)).yaw, 0, "the arm at tick 20");
                    helper.assertTrue(
                            Math.abs(pose(turn, now(helper) + 1).yaw) > 1,
                            "the arm does not turn after tick 20");
                })
                .thenSucceed();
    }

    /** One lid is up when its egg is due, one is on its way: each arm waits only for the rest. */
    public static void aTurnWithTheLidAlreadyUpStartsWithItsTurnAtOnce(GameTestHelper helper) {
        var lifted = withEggs(helper, MASTER, DUE - 40);
        var lifting = withEggs(helper, SECOND, DUE - 40);
        open(helper, makeMenuPlayer(helper, MASTER), MASTER);
        helper.startSequence()
                .thenExecuteAfter(30, () -> open(helper, makeMenuPlayer(helper, SECOND), SECOND))
                .thenWaitUntil(() ->
                        helper.assertValueEqual(lifted.armEvent().kind(), TURN, "the first arm"))
                .thenExecute(() -> {
                    helper.assertValueEqual(progress(lifted, 0), 40, "the tick of the turn");
                    ArmEvent turn = lifted.armEvent();
                    helper.assertValueEqual(turn.startGameTime(), now(helper) - 20, "the start");
                    assertLid(helper, lifted, true, 20);
                    helper.assertTrue(
                            Math.abs(pose(turn, now(helper) + 1).yaw) > 1,
                            "the arm waits for the open lid");

                    helper.assertValueEqual(lifting.armEvent().kind(), TURN, "the second arm");
                    long soFar = now(helper) - lifting.armEvent().startGameTime();
                    helper.assertValueInBetween(5L, soFar, 15L, "the ticks of the lid so far");
                    assertLid(helper, lifting, true, (int) soFar);
                })
                .thenSucceed();
    }

    /** At tick 50 of the return the arm stands beside the lid again; an open screen holds it up. */
    public static void theLidGoesDownOnlyWhenTheArmIsAtRest(GameTestHelper helper) {
        var closed = withEggs(helper, MASTER, DUE);
        var watched = withEggs(helper, SECOND, DUE);
        var player = makeMenuPlayer(helper, SECOND);
        open(helper, player, SECOND);
        helper.startSequence()
                .thenWaitUntil(() -> reach(helper, closed, RETURN, 1, 49))
                .thenExecute(() -> {
                    helper.assertTrue(closed.lid().up(), "the lid came down on the arm");
                    helper.assertTrue(
                            Math.abs(pose(closed.armEvent(), now(helper)).yaw) > 1,
                            "the arm is back too early for this test");
                })
                .thenExecuteAfter(
                        1,
                        () -> {
                            assertLid(helper, closed, false, 20);
                            ArmFrame arm = pose(closed.armEvent(), now(helper));
                            assertNear(helper, arm.yaw, 0, "the arm beside the lid");
                            assertNear(helper, arm.x, HandPose.REST.x(), "the hand's x");
                            assertNear(helper, arm.z, HandPose.REST.z(), "the hand's z");
                        })
                .thenWaitUntil(() -> assertRests(helper, watched))
                .thenExecute(() -> {
                    assertLid(helper, watched, true, 20);
                    player.closeContainer();
                })
                .thenExecuteAfter(1, () -> assertLid(helper, watched, false, 20))
                .thenSucceed();
    }

    // The updates and the ticks.

    /** Three eggs: one update for each turn, one for the return and one for the lid's way down. */
    public static void oneSyncGoesOutAtEachPickAndNoneBetween(GameTestHelper helper) {
        var incubator = withEggs(helper, MASTER, DUE - 40, DUE - 41, DUE - 42);
        List<Long> sent = new ArrayList<>();
        int[] last = new int[1];
        long[] start = new long[1];
        helper.startSequence()
                .thenExecuteAfter(20, () -> last[0] = incubator.syncsSent())
                .thenExecuteFor(
                        FIRST_TURN + 2 * NEXT_TURN + 160,
                        () -> {
                            ArmEvent event = incubator.armEvent();
                            if (start[0] == 0 && event.kind() == TURN) {
                                start[0] = event.startGameTime();
                            }
                            for (; last[0] < incubator.syncsSent(); last[0]++) {
                                sent.add(now(helper) - start[0]);
                            }
                        })
                .thenExecute(() -> {
                    assertRests(helper, incubator);
                    helper.assertValueEqual(
                            sent, List.of(0L, 155L, 265L, 375L, 425L), "the ticks of the updates");
                })
                .thenSucceed();
    }

    /** With no egg on the bed the arm alone keeps the Incubator awake, until it is back. */
    public static void anIncubatorAtRestWithNoDueEggAsksForNoTickOfTheArm(GameTestHelper helper) {
        var incubator = withEggs(helper, MASTER, DUE);
        int[] checks = new int[1];
        helper.startSequence()
                .thenWaitUntil(() -> reach(helper, incubator, TURN, 1, 30))
                .thenExecute(() -> {
                    incubator.removeItem(0, 1);
                    checks[0] = incubator.edgeChecks();
                })
                .thenExecuteAfter(
                        60,
                        () ->
                                helper.assertValueEqual(
                                        incubator.edgeChecks() - checks[0],
                                        60,
                                        "checked ticks of the return"))
                .thenExecuteAfter(
                        20,
                        () -> {
                            assertRests(helper, incubator);
                            checks[0] = incubator.edgeChecks();
                        })
                .thenExecuteAfter(
                        40,
                        () ->
                                helper.assertValueEqual(
                                        incubator.edgeChecks(), checks[0], "checks at rest"))
                .thenSucceed();
    }

    // The save.

    /** An Incubator in a chunk of its own, far from the test, that the test lets go. */
    private record FarIncubator(GameTestHelper helper, ChunkPos chunk, BlockPos master) {
        static FarIncubator load(GameTestHelper helper, int chunksWest) {
            BlockPos origin = helper.absolutePos(MASTER);
            var chunk = new ChunkPos((origin.getX() >> 4) - chunksWest, origin.getZ() >> 4);
            var master = new BlockPos(chunk.getBlockX(8), origin.getY(), chunk.getBlockZ(8));
            var far = new FarIncubator(helper, chunk, master);
            far.keepLoaded(true);
            return far;
        }

        private ServerLevel level() {
            return helper.getLevel();
        }

        void keepLoaded(boolean loaded) {
            level().setChunkForced(chunk.x(), chunk.z(), loaded);
        }

        /** Fails until the blocks of the chunk tick. */
        void assertTicks() {
            helper.assertTrue(
                    level().isPositionTickingWithEntitiesLoaded(chunk.pack()), "chunk not ready");
        }

        /** Fails until the chunk with this Incubator is away. */
        void assertAway(IncubatorBlockEntity unloaded) {
            helper.assertTrue(
                    unloaded.isRemoved()
                            && level().getChunkSource().getChunkNow(chunk.x(), chunk.z()) == null,
                    "the Incubator is still loaded");
        }

        /** Loads the chunk again and returns the Incubator of its save before its first tick. */
        IncubatorBlockEntity loadAgain(IncubatorBlockEntity unloaded) {
            var found = level().getChunk(chunk.x(), chunk.z()).getBlockEntity(master);
            keepLoaded(true);
            if (found == unloaded || !(found instanceof IncubatorBlockEntity loaded)) {
                throw helper.assertionException(
                        Component.literal("no Incubator was loaded: " + found));
            }
            return loaded;
        }

        /** Runs the last checks, then removes the Incubator and lets the chunk go. */
        void finish(Runnable checks) {
            try {
                checks.run();
            } finally {
                level().setBlockAndUpdate(master, Blocks.AIR.defaultBlockState());
                keepLoaded(false);
            }
        }
    }

    /** A real unload of the chunk: three eggs with a wait and a spin of their own. */
    public static void aWorldReloadKeepsEachIncubatorEggsTurnWaitAndSpin(GameTestHelper helper) {
        var far = FarIncubator.load(helper, RELOAD_CHUNKS_WEST);
        var incubator = new IncubatorBlockEntity[1];
        helper.startSequence()
                .thenWaitUntil(far::assertTicks)
                .thenExecute(() -> {
                    incubator[0] = laid(helper, place(far.level(), far.master()), 3000, 10, 5999);
                    setSpin(helper, incubator[0], 0, 180);
                    setSpin(helper, incubator[0], 2, 180);
                })
                .thenExecuteAfter(5, () -> far.keepLoaded(false))
                .thenWaitUntil(() -> far.assertAway(incubator[0]))
                .thenExecute(() -> {
                    incubator[0] = far.loadAgain(incubator[0]);
                    assertWaitsAndSpins(helper, incubator[0]);
                })
                .thenWaitUntil(far::assertTicks)
                .thenExecuteAfter(
                        5, () -> far.finish(() -> assertWaitsAndSpins(helper, incubator[0])))
                .thenSucceed();
    }

    private static void assertWaitsAndSpins(GameTestHelper helper, IncubatorBlockEntity incubator) {
        assertWait(helper, incubator, 0, 3000);
        assertWait(helper, incubator, 1, 10);
        assertWait(helper, incubator, 2, 5999);
        assertSpin(helper, incubator, 0, 180);
        assertSpin(helper, incubator, 1, 0);
        assertSpin(helper, incubator, 2, 180);
    }

    /** One turn goes on after the load, and one was over while the Incubator was away. */
    public static void anIncubatorReloadedInTheMiddleOfATurnGoesOnFromTheGameTime(
            GameTestHelper helper) {
        var incubator = new IncubatorBlockEntity[] {withEggs(helper, MASTER, DUE)};
        var late = withEggs(helper, SECOND, DUE);
        halfTurnsInPlace(incubator[0], 1);
        halfTurnsInPlace(late, 1);
        ArmEvent[] turn = new ArmEvent[1];
        helper.startSequence()
                .thenWaitUntil(() -> reach(helper, incubator[0], TURN, 1, 100))
                .thenExecute(() -> {
                    turn[0] = incubator[0].armEvent();
                    incubator[0] = reload(helper, incubator[0]);
                    helper.assertValueEqual(incubator[0].armEvent(), turn[0], "the loaded turn");
                    editSave(helper, late, save -> startEarlier(save, 1000));
                })
                .thenExecuteAfter(
                        1,
                        () -> {
                            helper.assertValueEqual(
                                    incubator[0].armEvent(), turn[0], "the turn after a tick");
                            reach(helper, late, RETURN, 1, 0);
                            helper.assertValueEqual(
                                    late.armEvent().startGameTime(), now(helper), "the return");
                            assertSpin(helper, late, 0, 180);
                            assertWait(helper, late, 0, 0);
                        })
                .thenWaitUntil(() -> reach(helper, incubator[0], RETURN, 1, 0))
                .thenExecute(() -> {
                    helper.assertValueEqual(
                            incubator[0].armEvent().startGameTime(),
                            turn[0].startGameTime() + FIRST_TURN,
                            "the end of the turn");
                    assertSpin(helper, incubator[0], 0, 180);
                })
                .thenSucceed();
    }

    /** Moves the start of the saved move of the arm, as if this many more ticks had gone by. */
    private static void startEarlier(CompoundTag save, int ticks) {
        CompoundTag arm = save.getCompoundOrEmpty("projectnublar").getCompoundOrEmpty("arm");
        arm.putLong("start_game_time", arm.getLongOr("start_game_time", 0) - ticks);
    }

    /** The chunk counts as saved when an egg is taken with no power: the unload saves it again. */
    public static void aReturnWithNoPowerSurvivesASaveAndAReload(GameTestHelper helper) {
        var far = FarIncubator.load(helper, RETURN_CHUNKS_WEST);
        var incubator = new IncubatorBlockEntity[1];
        ArmEvent[] back = new ArmEvent[1];
        helper.startSequence()
                .thenWaitUntil(far::assertTicks)
                .thenExecute(() -> {
                    incubator[0] = laid(helper, place(far.level(), far.master()), DUE, 0);
                    fillBuffer(incubator[0]);
                })
                .thenWaitUntil(() -> reach(helper, incubator[0], TURN, 1, 30))
                .thenExecute(() -> incubator[0].getEnergyStorage().setEnergy(0))
                .thenWaitUntil(() -> reach(helper, incubator[0], TURN, 1, 100))
                .thenExecute(() -> {
                    ArmEvent turn = incubator[0].armEvent();
                    far.level().getChunkAt(far.master()).tryMarkSaved();
                    incubator[0].removeItem(0, 1);
                    back[0] = incubator[0].armEvent();
                    assertReturnsNow(helper, back[0], turn);
                    far.keepLoaded(false);
                })
                .thenWaitUntil(() -> far.assertAway(incubator[0]))
                .thenExecute(() -> {
                    incubator[0] = far.loadAgain(incubator[0]);
                    helper.assertValueEqual(incubator[0].armEvent(), back[0], "the loaded return");
                    assertKind(helper, incubator[0], 0, EggKind.NONE);
                    assertKind(helper, incubator[0], 1, EggKind.INCUBATING);
                })
                .thenWaitUntil(() -> assertRests(helper, incubator[0]))
                .thenExecute(() ->
                        far.finish(
                                () -> helper.assertFalse(incubator[0].lid().up(), "the lid is up")))
                .thenSucceed();
    }

    /** One lid is up for a turn. The other was up for a screen that nobody looks at any more. */
    public static void aReloadedIncubatorWithAnOpenLidPlaysNoMotion(GameTestHelper helper) {
        var turning = new IncubatorBlockEntity[] {withEggs(helper, MASTER, DUE)};
        var watched = new IncubatorBlockEntity[] {withEggs(helper, SECOND, 0)};
        open(helper, makeMenuPlayer(helper, SECOND), SECOND);
        helper.startSequence()
                .thenWaitUntil(() -> reach(helper, turning[0], TURN, 1, 60))
                .thenExecute(() -> {
                    assertLid(helper, turning[0], true, 20);
                    assertLid(helper, watched[0], true, 20);
                    turning[0] = reload(helper, turning[0]);
                    watched[0] = reload(helper, watched[0]);
                    assertLid(helper, turning[0], true, 20);
                    assertLid(helper, watched[0], true, 20);
                })
                .thenExecuteAfter(
                        1,
                        () -> {
                            assertLid(helper, turning[0], true, 20);
                            assertLid(helper, watched[0], false, 0);
                        })
                .thenExecuteAfter(
                        10,
                        () -> {
                            assertLid(helper, turning[0], true, 20);
                            assertLid(helper, watched[0], false, 0);
                            helper.assertTrue(turning[0].syncsSent() <= 1, "updates of a turn");
                            helper.assertTrue(watched[0].syncsSent() <= 1, "updates of a screen");
                        })
                .thenSucceed();
    }

    /** Neither the end of its incubation nor a reload prints a code on an egg of the Eggs tab. */
    public static void aReadyCreativeEggIsStillPlain(GameTestHelper helper) {
        var incubator = place(helper, MASTER);
        takeIn(helper, incubator, 1);
        putEgg(helper, incubator, creativeEgg(helper), MID_PX, MID_PY);
        finish(helper, incubator, 1);
        assertPlain(helper, incubator, EggKind.READY);

        var loaded = reload(helper, incubator);
        assertPlain(helper, loaded, EggKind.READY);
        helper.assertTrue(
                loaded.getItem(0).getOrDefault(DataComponentInit.PLAIN_SHELL.get(), false),
                "the ready egg has no mark");
        helper.succeed();
    }

    /**
     * A creative egg dies of five minutes with no power. The Cracked Artificial Egg in its slot has
     * no mark, so the place saves it. A dead egg of an older save keeps its code.
     */
    public static void aDeadCreativeEggIsStillPlain(GameTestHelper helper) {
        var incubator = place(helper, MASTER);
        takeIn(helper, incubator, 1);
        putEgg(helper, incubator, creativeEgg(helper), MID_PX, MID_PY);
        incubator.getEnergyStorage().setEnergy(0);
        setCount(helper, incubator, 0, "stall", LAST_STALL_TICK);
        helper.startSequence()
                .thenWaitUntil(() -> assertKind(helper, incubator, 0, EggKind.DEAD))
                .thenExecute(() -> {
                    assertPlain(helper, incubator, EggKind.DEAD);
                    var loaded = reload(helper, incubator);
                    assertPlain(helper, loaded, EggKind.DEAD);
                    editSave(helper, loaded, save -> forgetPlainShell(helper, save));
                    assertKind(helper, loaded, 0, EggKind.DEAD);
                    helper.assertFalse(loaded.hasPlainShell(0), "a dead egg lost its code");
                })
                .thenSucceed();
    }

    /** Returns the first egg of the Eggs tab that the bed takes. */
    private static ItemStack creativeEgg(GameTestHelper helper) {
        return tabEggs(helper).stream()
                .filter(egg -> egg.is(ItemInit.UNINCUBATED_EGG.get()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("The tab has no unincubated egg"));
    }

    /** Checks the one egg on the bed as a client has it. */
    private static void assertPlain(
            GameTestHelper helper, IncubatorBlockEntity incubator, EggKind kind) {
        var bed = client(helper, incubator);
        assertKind(helper, bed, 0, kind);
        helper.assertTrue(bed.hasPlainShell(0), "a code on the egg that is " + kind);
    }

    /** Takes the mark of the first egg out of a save, as in one from before the mark. */
    private static void forgetPlainShell(GameTestHelper helper, CompoundTag save) {
        CompoundTag egg =
                save.getCompoundOrEmpty("projectnublar")
                        .getListOrEmpty("eggs")
                        .getCompoundOrEmpty(0);
        helper.assertTrue(egg.remove("plain") != null, "no mark in the save: " + egg);
    }

    // What two clients see.

    /** One client with its own frame rate, which draws from its own copy of the Incubator. */
    private static final class View {
        private static final int WRIST = 6;

        private final IncubatorBlockEntity copy;
        private final int framesPerSecond;
        private final ArmFrame frame = new ArmFrame();
        private final float[] points = new float[12];
        private final ArmTimeline.EggLean lean = new ArmTimeline.EggLean();

        View(GameTestHelper helper, IncubatorBlockEntity incubator, int framesPerSecond) {
            this.copy = client(helper, incubator);
            this.framesPerSecond = framesPerSecond;
        }

        /**
         * Returns the wrist, the direction, the roll, the claw, the three angles, the height of the
         * lid, and the spin and the lean of each egg in one frame.
         */
        List<Float> draw(long startGameTime, int frameNumber) {
            int ticks = frameNumber * 20;
            long gameTime = startGameTime + ticks / framesPerSecond;
            float partialTick = (float) (ticks % framesPerSecond) / framesPerSecond;
            ArmEvent event = copy.armEvent();
            ArmTimeline.pose(event, gameTime, partialTick, frame);
            ArmSolver.points(frame, points);
            List<Float> seen =
                    new ArrayList<>(
                            Arrays.asList(
                                    points[WRIST],
                                    points[WRIST + 1],
                                    points[WRIST + 2],
                                    frame.dirX,
                                    frame.dirY,
                                    frame.dirZ,
                                    frame.roll,
                                    frame.claw,
                                    frame.yaw,
                                    frame.upper,
                                    frame.fore,
                                    copy.lid().heightPx(gameTime, partialTick)));
            for (int place = 0; place < EGG_PLACES; place++) {
                boolean turns = event.kind() == TURN && event.place() == place;
                seen.add(
                        turns
                                ? ArmTimeline.eggSpin(event, gameTime, partialTick)
                                : copy.eggSpin(place));
                if (copy.eggSpot(place) != null) {
                    lean.set(copy.eggSpot(place), event, place, gameTime, partialTick);
                    seen.addAll(List.of(lean.sideRadians(), lean.tiltRadians(), lean.baseY()));
                }
            }
            return seen;
        }
    }

    /**
     * Draws the next 200 ticks, which are 10 seconds, for a client at 30 and one at 144 frames per
     * second. They share a time six times in a second, and there every value is the same.
     */
    private static void assertTwoClientsAgree(
            GameTestHelper helper, IncubatorBlockEntity incubator, String when) {
        View slow = new View(helper, incubator, 30);
        View fast = new View(helper, incubator, 144);
        long start = now(helper);
        List<Float> first = slow.draw(start, 0);
        boolean moves = false;
        int fastFrame = 0;
        for (int slowFrame = 0; slowFrame <= 300; slowFrame++) {
            List<Float> atThirty = slow.draw(start, slowFrame);
            if (slowFrame % 5 != 0) {
                continue;
            }
            // Every frame between the shared times too: a value kept from one would show.
            while (fastFrame < slowFrame / 5 * 24) {
                fast.draw(start, fastFrame++);
            }
            helper.assertValueEqual(
                    fast.draw(start, fastFrame), atThirty, "frame " + fastFrame + " " + when);
            moves |= !atThirty.equals(first);
        }
        helper.assertTrue(moves, "nothing moves " + when);
    }

    /**
     * The arm swings the egg on after a load in the middle of its turn, with nothing drawn again.
     */
    public static void aLoadInMidTurnGivesTheSamePose(GameTestHelper helper) {
        var incubator = new IncubatorBlockEntity[] {withRex(helper, MASTER)};
        drawNewDirection(incubator[0], 3);
        ArmEvent[] turn = new ArmEvent[1];
        helper.startSequence()
                .thenWaitUntil(() -> reach(helper, incubator[0], TURN, 1, 120))
                .thenExecute(() -> {
                    turn[0] = incubator[0].armEvent();
                    var loaded = reload(helper, incubator[0]);
                    assertSamePose(helper, loaded, incubator[0]);
                    incubator[0] = loaded;
                })
                .thenWaitUntil(() -> reach(helper, incubator[0], RETURN, 1, 0))
                .thenExecute(() -> {
                    helper.assertValueEqual(
                            incubator[0].armEvent().startGameTime(),
                            turn[0].startGameTime() + FIRST_TURN,
                            "the end of the turn");
                    helper.assertValueEqual(
                            incubator[0].eggSpot(REX), turn[0].turnTo(), "the new spot");
                    assertSpin(helper, incubator[0], REX, 270);
                })
                .thenSucceed();
    }

    /** A client that comes near in the middle of a turn sees the same way to the end. */
    public static void theUpdateTagInMidTurnGivesTheSamePose(GameTestHelper helper) {
        var incubator = withRex(helper, MASTER);
        drawNewDirection(incubator, 1);
        helper.startSequence()
                .thenWaitUntil(() -> reach(helper, incubator, TURN, 1, 110))
                .thenExecute(() -> {
                    helper.assertTrue(incubator.armEvent().turnTo() != null, "no new direction");
                    assertSamePose(helper, client(helper, incubator), incubator);
                    assertTwoClientsAgree(helper, incubator, "in a swing");
                })
                .thenWaitUntil(() -> reach(helper, incubator, RETURN, 1, 0))
                .thenExecute(() -> assertSamePose(helper, client(helper, incubator), incubator))
                .thenSucceed();
    }

    /** Compares the arm and the egg of two Incubators from this tick to the end of a turn. */
    private static void assertSamePose(
            GameTestHelper helper, IncubatorBlockEntity copy, IncubatorBlockEntity incubator) {
        helper.assertValueEqual(copy.armEvent(), incubator.armEvent(), "the move");
        var expected = new ArmTimeline.EggLean();
        var lean = new ArmTimeline.EggLean();
        for (int tick = 0; tick <= FIRST_TURN; tick++) {
            long time = now(helper) + tick;
            helper.assertValueEqual(
                    pose(copy.armEvent(), time).toHandPose(),
                    pose(incubator.armEvent(), time).toHandPose(),
                    "the hand");
            expected.set(incubator.eggSpot(REX), incubator.armEvent(), REX, time, 0);
            lean.set(copy.eggSpot(REX), copy.armEvent(), REX, time, 0);
            helper.assertValueEqual(lean.sideRadians(), expected.sideRadians(), "the side");
            helper.assertValueEqual(lean.tiltRadians(), expected.tiltRadians(), "the tilt");
            helper.assertValueEqual(lean.baseY(), expected.baseY(), "the height");
        }
        assertSpin(helper, copy, REX, incubator.eggSpin(REX));
    }

    /** The clients agree in each kind of move, at any frame rate, from the one synced event. */
    public static void
            twoClientCopiesOfOneIncubatorGiveTheSameArmAndLidAtThirtyAnd144FramesPerSecond(
                    GameTestHelper helper) {
        var incubator = withEggs(helper, MASTER, DUE + 1, DUE);
        var reloaded = withEggs(helper, SECOND, DUE);
        helper.startSequence()
                .thenWaitUntil(() -> reach(helper, incubator, TURN, 1, 90))
                .thenExecute(() -> {
                    assertTwoClientsAgree(helper, incubator, "in a first turn");
                    assertTwoClientsAgree(helper, reload(helper, reloaded), "after a reload");
                })
                .thenWaitUntil(() -> reach(helper, incubator, TURN, 2, 70))
                .thenExecute(() -> {
                    assertTwoClientsAgree(helper, incubator, "in a chain step");
                    incubator.removeItem(incubator.armEvent().place(), 1);
                })
                .thenWaitUntil(() -> reach(helper, incubator, RETURN, 2, 5))
                .thenExecute(() ->
                        assertTwoClientsAgree(helper, incubator, "in a return of a taken egg"))
                .thenWaitUntil(() -> reach(helper, incubator, RETURN, 2, 60))
                .thenExecute(() -> {
                    assertLid(helper, incubator, false, 10);
                    assertTwoClientsAgree(helper, incubator, "with the lid half down");
                })
                .thenSucceed();
    }
}
