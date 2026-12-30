package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.dumbcode.projectnublar.entity.dinosaur.ChargeFlag;
import net.dumbcode.projectnublar.entity.dinosaur.DinoMoveControl;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests;
import net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.RecordingPacketListener;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.world.LevelWork;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundLevelEventPacket;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.BlockPositionSource;
import net.minecraft.world.level.gameevent.DynamicGameEventListener;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gameevent.GameEventListener;
import net.minecraft.world.level.gameevent.PositionSource;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * GameTests of what the body of a dinosaur breaks (F2.2): leaves at a run, logs in a charge, and
 * their drops, which wait in the work queue of the level. Run a test with {@code /test run
 * projectnublar:<name>}, where the name is the method name in lower case.
 *
 * <p>The animals have no behaviours: the test sends them straight to higher x. A test compares the
 * drops with those of vanilla for the same leaves: both roll from the random sequence of the loot
 * table, which the test starts again from one seed.
 *
 * <p>The arena is the track, 64 x 24 blocks and open to the sky. Each test runs alone in an
 * environment of its own: it reads the one queue of the level, and other tests break leaves too.
 */
public final class LeafBreakGameTests {
    private static final int FLOOR_Y = LandPathGameTests.FLOOR_Y;

    /** The highest row of blocks that the body of an adult Tyrannosaurus is in. */
    private static final int BODY_TOP_Y = FLOOR_Y + 3;

    /** The rows of blocks between the two side walls of the track. */
    private static final int FIRST_ROW = 1;

    private static final int LAST_ROW = 22;
    private static final int MIDDLE_ROW = 12;

    private static final int START_X = 4;

    /** The column of the prey of a runner, near the end of the track. */
    private static final int PREY_X = 62;

    /** The long wood: 20 blocks, after a run-up in which each species gets to its run. */
    private static final int WOOD_FIRST = 16;

    private static final int WOOD_LAST = 35;

    /** An animal so far behind a wood touches it no more, in blocks. */
    private static final int CLEAR_BLOCKS = 4;

    private static final int LEAVES_PER_TICK = 8;
    private static final int LOGS_PER_TICK = 8;

    /** How long an animal goes straight at logs that stop it, in ticks. */
    private static final int PUSH_TICKS = 60;

    private static final float EAST_YAW = -90F;

    /** The test sends an animal to a place so far ahead of it, in blocks. */
    private static final double AHEAD_BLOCKS = 5;

    private static final double TOLERANCE = 1.0E-3;

    /** A body touches a block that it reaches into so far, in blocks, as in the game. */
    private static final double TOUCH_BLOCKS = 1.0E-7;

    /** Start of the drop rolls. With it 100 leaves give some drops. */
    private static final long DROP_SEED = 20_261_224L;

    /** The leaves of a tree fall when their log is gone; these stay. */
    private static final BlockState LEAVES =
            Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);

    private LeafBreakGameTests() {
        throw new AssertionError("No LeafBreakGameTests instances");
    }

    // Leaves at a run.

    public static void
            aRunningTyrannosaurusBreaksTheLeavesItsBodyTouchesOnTwentyBlocksOfWoodWithTheDropsOfVanilla(
                    GameTestHelper helper) {
        // One row above the body too: these leaves stay.
        Trees wood = Trees.leaves(helper, WOOD_FIRST, WOOD_LAST, FLOOR_Y, BODY_TOP_Y + 1);
        Runner runner = new Runner(helper, EntityInit.TYRANNOSAURUS_REX.get(), MIDDLE_ROW, 1);
        runner.watchLeaves(wood);
        WalkVerdict verdict = WalkVerdict.of(helper, sideWalls());
        verdict.watch(runner.animal);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            startDropRolls(helper);
                            runner.sprintAhead();
                        })
                .thenWaitUntil(() -> {
                    runner.assertIsBehind(WOOD_LAST + CLEAR_BLOCKS);
                    assertNothingWaits(helper);
                })
                .thenExecute(() -> {
                    double walked = verdict.walkedBlocks(runner.animal);
                    helper.assertTrue(
                            walked >= WOOD_LAST - START_X, "it walked only " + walked + " blocks");
                    Set<BlockPos> broken = wood.gone();
                    helper.assertValueEqual(broken, runner.touched, "the broken leaves");
                    long columns = broken.stream().map(BlockPos::getX).distinct().count();
                    helper.assertValueEqual(columns, 20L, "the columns with a broken leaf");

                    Map<Item, Integer> drops = takeItems(helper);
                    helper.assertFalse(drops.isEmpty(), "no leaf dropped an item");
                    helper.assertValueEqual(
                            drops, dropsOfVanilla(helper, broken), "the drops of the leaves");
                })
                .thenSucceed();
    }

    /** Units that drop more than one stack holds of an item, all in one tick. */
    public static void noStackIsOverItsLimit(GameTestHelper helper) {
        BlockPos place = helper.absolutePos(new BlockPos(MIDDLE_ROW, FLOOR_Y, MIDDLE_ROW));
        LevelWork work = LevelWork.of(helper.getLevel());
        for (int i = 0; i < 3; i++) {
            work.add(drops -> {
                drops.add(place, new ItemStack(Items.STICK, 40));
                drops.add(place, new ItemStack(Items.EGG, 10));
                drops.add(place, new ItemStack(Items.IRON_SWORD));
            });
        }
        helper.startSequence()
                .thenWaitUntil(() -> assertNothingWaits(helper))
                .thenExecute(() -> {
                    List<ItemEntity> stacks = items(helper);
                    // 120 sticks in stacks of 64, 30 eggs in stacks of 16, and 3 swords.
                    helper.assertValueEqual(stacks.size(), 7, "the stacks in the world");
                    helper.assertValueEqual(
                            takeItems(helper),
                            Map.of(Items.STICK, 120, Items.EGG, 30, Items.IRON_SWORD, 3),
                            "the items in the world");
                })
                .thenSucceed();
    }

    /** Two animals side by side touch more leaves than the queue breaks at first. */
    public static void noTickBreaksMoreThanEightLeavesInTheLevel(GameTestHelper helper) {
        Trees wood = Trees.leaves(helper, WOOD_FIRST, WOOD_LAST, FLOOR_Y, BODY_TOP_Y);
        Runner first = new Runner(helper, EntityInit.TYRANNOSAURUS_REX.get(), 7, 1);
        Runner second = new Runner(helper, EntityInit.TYRANNOSAURUS_REX.get(), 16, 1);
        first.watchLeaves(wood);
        second.watchLeaves(wood);
        BreakCount breaks = new BreakCount(wood);
        helper.onEachTick(() -> {
            int now = breaks.countTick();
            helper.assertTrue(now <= LEAVES_PER_TICK, now + " leaves broke in one tick");
        });
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            first.sprintAhead();
                            second.sprintAhead();
                        })
                .thenWaitUntil(() -> {
                    first.assertIsBehind(WOOD_LAST + CLEAR_BLOCKS);
                    second.assertIsBehind(WOOD_LAST + CLEAR_BLOCKS);
                    assertNothingWaits(helper);
                })
                .thenExecute(() -> {
                    helper.assertValueEqual(
                            breaks.most, LEAVES_PER_TICK, "the most leaves in one tick");
                    Set<BlockPos> touched = new HashSet<>(first.touched);
                    touched.addAll(second.touched);
                    helper.assertValueEqual(wood.gone(), touched, "the broken leaves");
                })
                .thenSucceed();
    }

    /**
     * A player beside the wood gets the packets of the sounds, and a listener in it hears the game
     * events. The player loads land, so this test watches no chunk load.
     */
    public static void noTickHasMoreThanOneBreakSoundForOneAnimal(GameTestHelper helper) {
        Trees wood = Trees.leaves(helper, WOOD_FIRST, WOOD_LAST, FLOOR_Y, BODY_TOP_Y);
        Runner runner = new Runner(helper, EntityInit.TYRANNOSAURUS_REX.get(), MIDDLE_ROW, 1);
        runner.watchLeaves(wood);
        BreakListener listener = new BreakListener(helper, new BlockPos(START_X, FLOOR_Y, 2));
        BreakCount breaks = new BreakCount(wood);
        int[] ticksWithMany = new int[1];
        List<String> wrongTicks = new ArrayList<>();
        helper.onEachTick(() -> {
            int leaves = breaks.countTick();
            long sounds = listener.takeSounds();
            if (sounds != (leaves > 0 ? 1 : 0)) {
                wrongTicks.add(sounds + " sounds for " + leaves + " leaves");
            }
            if (leaves > 1) {
                ticksWithMany[0]++;
            }
        });
        helper.startSequence()
                .thenExecuteAfter(LandPathGameTests.STAND_TICKS, runner::sprintAhead)
                .thenWaitUntil(() -> {
                    runner.assertIsBehind(WOOD_LAST + CLEAR_BLOCKS);
                    assertNothingWaits(helper);
                })
                .thenExecute(() -> {
                    // First: a failed check must not leave the player in the world.
                    listener.leave();
                    helper.assertValueEqual(wrongTicks, List.of(), "the ticks with a wrong sound");
                    helper.assertTrue(ticksWithMany[0] > 0, "no tick broke more leaves than one");
                    helper.assertValueEqual(
                            listener.gameEvents, runner.movesWithNewLeaves, "the game events");
                })
                .thenSucceed();
    }

    // Leaves that stay.

    public static void aWalkingTyrannosaurusBreaksNone(GameTestHelper helper) {
        int last = WOOD_FIRST + 5;
        Trees wood = Trees.leaves(helper, WOOD_FIRST, last, FLOOR_Y, BODY_TOP_Y);
        Runner walker = new Runner(helper, EntityInit.TYRANNOSAURUS_REX.get(), MIDDLE_ROW, 1);
        helper.onEachTick(() -> helper.assertFalse(walker.animal.sprints(), "the walker sprints"));
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(LandPathGameTests.STAND_TICKS, () -> walker.sendAhead(1))
                .thenWaitUntil(() -> walker.assertIsBehind(last + CLEAR_BLOCKS))
                .thenExecute(() -> wood.assertAllStand())
                .thenSucceed();
    }

    /**
     * One after the other goes through the wood at the same speed, that of a run. The first one
     * only walks fast. The second one follows prey, and that alone makes it a sprint.
     */
    public static void aWalkerBreaksNoLeafAndASprinterDoes(GameTestHelper helper) {
        int last = WOOD_FIRST + 5;
        Trees wood = Trees.leaves(helper, WOOD_FIRST, last, FLOOR_Y, BODY_TOP_Y);
        Runner walker = new Runner(helper, EntityInit.TYRANNOSAURUS_REX.get(), 7, 1);
        Runner sprinter = new Runner(helper, EntityInit.TYRANNOSAURUS_REX.get(), 16, 1);
        sprinter.watchLeaves(wood);
        helper.onEachTick(() -> helper.assertFalse(walker.animal.sprints(), "the walker sprints"));
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> walker.sendAhead(walker.animal.runModifier()))
                .thenWaitUntil(() -> walker.assertIsBehind(last + CLEAR_BLOCKS))
                .thenExecute(() -> {
                    wood.assertAllStand();
                    sprinter.sprintAhead();
                })
                .thenWaitUntil(() -> {
                    sprinter.assertIsBehind(last + CLEAR_BLOCKS);
                    assertNothingWaits(helper);
                })
                .thenExecute(() -> {
                    helper.assertFalse(sprinter.touched.isEmpty(), "it did not sprint in the wood");
                    helper.assertValueEqual(wood.gone(), sprinter.touched, "the broken leaves");
                })
                .thenSucceed();
    }

    /**
     * The three species that break leaves, each a little below its value and at its run. Behind the
     * first wood they get a little older than their value, and in the second one they break leaves.
     */
    public static void aYoungOneBelowItsGrowthValuePassesAndBreaksNone(GameTestHelper helper) {
        Trees firstWood = Trees.leaves(helper, 14, 17, FLOOR_Y, BODY_TOP_Y);
        Trees secondWood = Trees.leaves(helper, 34, 37, FLOOR_Y, BODY_TOP_Y);
        List<Runner> young =
                List.of(
                        new Runner(helper, EntityInit.TYRANNOSAURUS_REX.get(), 4, 0.70),
                        new Runner(helper, EntityInit.TRICERATOPS.get(), 11, 0.70),
                        new Runner(helper, EntityInit.BRACHIOSAURUS.get(), 18, 0.45));
        List<Double> olderFractions = List.of(0.80, 0.80, 0.55);
        young.forEach(runner -> runner.watchLeaves(firstWood));
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS, () -> young.forEach(Runner::sprintAhead))
                .thenWaitUntil(
                        () -> young.forEach(runner -> runner.assertIsBehind(17 + CLEAR_BLOCKS)))
                .thenExecute(() -> {
                    firstWood.assertAllStand();
                    for (int i = 0; i < young.size(); i++) {
                        Runner runner = young.get(i);
                        helper.assertFalse(
                                runner.touched.isEmpty(),
                                runner.animal.getType() + " did not run in the wood");
                        runner.watchLeaves(secondWood);
                        runner.animal.setGrowthFraction(olderFractions.get(i));
                    }
                })
                .thenWaitUntil(() -> {
                    young.forEach(runner -> runner.assertIsBehind(37 + CLEAR_BLOCKS));
                    assertNothingWaits(helper);
                })
                .thenExecute(() -> {
                    Set<BlockPos> touched = new HashSet<>();
                    young.forEach(runner -> touched.addAll(runner.touched));
                    helper.assertValueEqual(secondWood.gone(), touched, "the broken leaves");
                })
                .thenSucceed();
    }

    /**
     * The leaves hang over the way to a bank of one block, just above the body. Only the reach of
     * the climb gets to them while the feet are still on the lower ground.
     */
    public static void onAClimbTheLeavesAStepHigherBreakToo(GameTestHelper helper) {
        int bankX = 22;
        for (int x = bankX; x <= bankX + 20; x++) {
            LandPathGameTests.fillLine(helper, x, FLOOR_Y, Blocks.STONE.defaultBlockState());
        }
        Trees canopy = Trees.leaves(helper, 10, bankX - 1, BODY_TOP_Y + 1, BODY_TOP_Y + 1);
        Runner runner = new Runner(helper, EntityInit.TYRANNOSAURUS_REX.get(), MIDDLE_ROW, 1);
        Set<BlockPos> brokenFromTheFloor = new HashSet<>();
        helper.onEachTick(() -> {
            if (runner.place().y < FLOOR_Y + TOLERANCE) {
                brokenFromTheFloor.addAll(canopy.gone());
            }
        });
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            BlockPos goal = new BlockPos(bankX + 12, FLOOR_Y + 1, MIDDLE_ROW);
                            Path path = LandPathGameTests.findPath(helper, runner.animal, goal);
                            helper.assertTrue(path.canReach(), "there is no way up the bank");
                            WalkScenes.letSprintAfterPrey(helper, runner.animal, goal);
                            runner.animal.getNavigation().moveTo(path, runner.animal.runModifier());
                        })
                .thenWaitUntil(() -> runner.assertIsBehind(bankX + CLEAR_BLOCKS))
                .thenExecute(() -> {
                    helper.assertFalse(
                            brokenFromTheFloor.isEmpty(),
                            "no leaf a step higher broke before the body was up");
                    int nearBank = helper.absolutePos(new BlockPos(bankX - 6, 0, 0)).getX();
                    for (BlockPos leaf : canopy.gone()) {
                        helper.assertTrue(
                                leaf.getX() >= nearBank,
                                "a leaf over level ground broke, at " + leaf);
                    }
                })
                .thenSucceed();
    }

    // Logs.

    /**
     * A Tyrannosaurus runs through leaves after its prey, and stops behind them. Beside it a
     * Triceratops charges at a wall of logs.
     */
    public static void withMobGriefingOffNothingBreaksAndALogStaysSolid(GameTestHelper helper) {
        int logX = 28;
        int lastLeaf = 17;
        Trees wood = Trees.leaves(helper, 14, lastLeaf, FLOOR_Y, BODY_TOP_Y);
        Trees logs = Trees.logs(helper, logX);
        Runner runner = new Runner(helper, EntityInit.TYRANNOSAURUS_REX.get(), 6, 1);
        runner.watchLeaves(wood);
        Runner charging =
                new Runner(
                        helper,
                        EntityInit.TRICERATOPS.get(),
                        new BlockPos(logX - 4, FLOOR_Y, 17),
                        1);
        ChargeFlag.setForTest(charging.animal, true);
        helper.onEachTick(() -> charging.assertIsBefore(logX));
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            runner.sprintTo(logX - 5);
                            charging.sendAhead(charging.animal.runModifier());
                        })
                .thenWaitUntil(() -> {
                    runner.assertIsBehind(lastLeaf + 2);
                    charging.assertIsAt(logX);
                })
                .thenIdle(PUSH_TICKS)
                .thenExecute(() -> {
                    helper.assertFalse(
                            runner.touched.isEmpty(), "it did not run through the leaves");
                    wood.assertAllStand();
                    logs.assertAllStand();
                    assertNothingWaits(helper);
                    helper.assertValueEqual(items(helper).size(), 0, "the stacks in the world");
                })
                .thenSucceed();
    }

    /**
     * Two adults, each on its row, run at one wall of logs of 4 blocks. The body of the one that
     * charges is 3 rows wide and 3 high, so it breaks 9 logs and goes under the highest row.
     */
    public static void
            aChargingTriceratopsThatComesAtAWholeLogFromThreeBlocksAwayBreaksItAndPassesAndACalmOneIsStopped(
                    GameTestHelper helper) {
        int logX = 20;
        int chargeRow = 6;
        Trees logs = Trees.logs(helper, logX);
        Runner charging =
                new Runner(
                        helper,
                        EntityInit.TRICERATOPS.get(),
                        new BlockPos(logX - 4, FLOOR_Y, chargeRow),
                        1);
        Runner calm =
                new Runner(
                        helper,
                        EntityInit.TRICERATOPS.get(),
                        new BlockPos(logX - 4, FLOOR_Y, 17),
                        1);
        ChargeFlag.setForTest(charging.animal, true);
        BreakCount breaks = new BreakCount(logs);
        helper.onEachTick(() -> {
            calm.assertIsBefore(logX);
            int now = breaks.countTick();
            helper.assertTrue(now <= LOGS_PER_TICK, now + " logs broke in one tick");
        });
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            charging.sendAhead(charging.animal.runModifier());
                            calm.sendAhead(calm.animal.runModifier());
                        })
                .thenWaitUntil(() -> {
                    charging.assertIsBehind(logX + CLEAR_BLOCKS);
                    calm.assertIsAt(logX);
                })
                .thenIdle(PUSH_TICKS)
                .thenExecute(() -> {
                    Set<BlockPos> inTheWay =
                            BlockPos.betweenClosedStream(
                                            helper.absolutePos(
                                                    new BlockPos(logX, FLOOR_Y, chargeRow - 1)),
                                            helper.absolutePos(
                                                    new BlockPos(logX, FLOOR_Y + 2, chargeRow + 1)))
                                    .map(BlockPos::immutable)
                                    .collect(Collectors.toSet());
                    helper.assertValueEqual(logs.gone(), inTheWay, "the broken logs");
                    helper.assertValueEqual(
                            takeItems(helper), Map.of(Items.OAK_LOG, 9), "the drops of the logs");
                })
                .thenSucceed();
    }

    /**
     * One slanted move by the test. The box round it also holds a log beside the way. The drop of
     * the broken log comes at the stop of the server.
     */
    public static void aSlantedChargeTakesOnlyTheLogsInItsWay(GameTestHelper helper) {
        BlockPos middle = new BlockPos(MIDDLE_ROW, FLOOR_Y, MIDDLE_ROW);
        BlockPos ahead = middle.offset(2, 0, 2);
        BlockPos beside = middle.offset(2, 0, -1);
        BlockPos under = middle.below();
        List.of(ahead, beside, under).forEach(pos -> helper.setBlock(pos, Blocks.OAK_LOG));
        Dinosaur animal = GrowthGameTests.spawn(helper, EntityInit.TRICERATOPS.get(), middle, 1);
        ChargeFlag.setForTest(animal, true);
        helper.startSequence()
                .thenExecuteAfter(
                        1,
                        () -> {
                            // Down as well, as in each move of a body that stands.
                            animal.move(MoverType.SELF, new Vec3(0.15, -0.08, 0.15));
                            helper.assertBlockPresent(Blocks.AIR, ahead);
                            helper.assertBlockPresent(Blocks.OAK_LOG, beside);
                            helper.assertBlockPresent(Blocks.OAK_LOG, under);

                            // The log is gone and its drop waits, so a stop must bring it.
                            helper.assertValueEqual(
                                    items(helper).size(), 0, "the stacks before the stop step");
                            LevelWork.finishAll(helper.getLevel().getServer());
                            helper.assertValueEqual(
                                    takeItems(helper),
                                    Map.of(Items.OAK_LOG, 1),
                                    "the drops after the stop step");
                        })
                .thenSucceed();
    }

    /**
     * A leaf waits to break when somebody switches {@code mob_griefing} off, so it stays. With the
     * rule on again it breaks. All in one tick, so no other test meets the rule.
     */
    public static void aLeafThatWaitsStaysWhenMobGriefingGoesOff(GameTestHelper helper) {
        WorldStateTestEnvironment.requireTestServer(helper);
        ServerLevel level = helper.getLevel();
        Dinosaur animal =
                GrowthGameTests.spawn(
                        helper,
                        EntityInit.TYRANNOSAURUS_REX.get(),
                        new BlockPos(MIDDLE_ROW, FLOOR_Y, MIDDLE_ROW),
                        1);
        ChargeFlag.setForTest(animal, true);
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        () -> {
                            BlockPos leaf = animal.blockPosition().above();
                            level.setBlockAndUpdate(leaf, LEAVES);
                            animal.move(MoverType.SELF, new Vec3(0.05, 0, 0));
                            helper.assertTrue(
                                    LevelWork.of(level).isWaitingFor(leaf), "it touches no leaf");
                            setMobGriefing(level, false);
                            try {
                                LevelWork.finishAll(level.getServer());
                            } finally {
                                setMobGriefing(level, true);
                            }
                            helper.assertTrue(
                                    level.getBlockState(leaf).is(Blocks.OAK_LEAVES),
                                    "the leaf broke with the rule off");

                            animal.move(MoverType.SELF, new Vec3(0.05, 0, 0));
                            LevelWork.finishAll(level.getServer());
                            helper.assertTrue(level.getBlockState(leaf).isAir(), "the leaf stays");
                        })
                .thenSucceed();
    }

    /** The rule goes off while an animal charges, so the next log stays. All in one tick. */
    public static void aChargeBreaksNoLogFromTheTickInWhichMobGriefingGoesOff(
            GameTestHelper helper) {
        WorldStateTestEnvironment.requireTestServer(helper);
        ServerLevel level = helper.getLevel();
        BlockPos middle = new BlockPos(MIDDLE_ROW, FLOOR_Y, MIDDLE_ROW);
        BlockPos ahead = middle.offset(2, 0, 0);
        helper.setBlock(ahead, Blocks.OAK_LOG);
        Dinosaur animal = GrowthGameTests.spawn(helper, EntityInit.TRICERATOPS.get(), middle, 1);
        ChargeFlag.setForTest(animal, true);
        helper.startSequence()
                .thenExecuteAfter(
                        1,
                        () -> {
                            Vec3 step = new Vec3(0.15, -0.08, 0);
                            // It asks for its rights with the rule on.
                            animal.blockFilter();
                            setMobGriefing(level, false);
                            try {
                                animal.move(MoverType.SELF, step);
                            } finally {
                                setMobGriefing(level, true);
                            }
                            helper.assertBlockPresent(Blocks.OAK_LOG, ahead);

                            animal.move(MoverType.SELF, step);
                            helper.assertBlockPresent(Blocks.AIR, ahead);
                        })
                .thenSucceed();
    }

    private static void setMobGriefing(ServerLevel level, boolean isOn) {
        level.getGameRules().set(GameRules.MOB_GRIEFING, isOn, level.getServer());
    }

    // The edge of the loaded land.

    /**
     * The land south of the arena ends. In its last row a charging animal touches a leaf, with a
     * log ahead. A block that breaks there would load the next chunk, so both stay.
     */
    public static void atTheEdgeOfTheLoadedLandALeafAndALogStayAndNoChunkLoads(
            GameTestHelper helper) {
        WorldStateTestEnvironment.requireTestServer(helper);
        Dinosaur animal =
                GrowthGameTests.spawn(
                        helper,
                        EntityInit.TYRANNOSAURUS_REX.get(),
                        new BlockPos(MIDDLE_ROW, FLOOR_Y, MIDDLE_ROW),
                        1);
        ChargeFlag.setForTest(animal, true);
        helper.startSequence()
                .thenWaitUntil(() -> assertTheLandEnds(helper))
                .thenExecute(() -> chargeAtTheEdge(helper, animal))
                .thenSucceed();
    }

    private static void chargeAtTheEdge(GameTestHelper helper, Dinosaur animal) {
        ServerLevel level = helper.getLevel();
        ChunkPos unloaded = firstUnloadedChunk(helper);
        int x = unloaded.getMiddleBlockX();
        int lastRow = unloaded.getMinBlockZ() - 1;
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, lastRow);
        BlockPos leaf = new BlockPos(x, y, lastRow);
        BlockPos log = leaf.east(2);
        helper.assertTrue(
                level.getBlockState(leaf).isAir() && level.getBlockState(log).isAir(),
                "a block stands where the test puts the leaf or the log");
        // These flags touch no neighbour, so the test itself loads no chunk.
        int flags = Block.UPDATE_CLIENTS | Block.UPDATE_SKIP_ALL_SIDEEFFECTS;
        Vec3 home = animal.position();
        level.setBlock(leaf, LEAVES, flags);
        level.setBlock(log, Blocks.OAK_LOG.defaultBlockState(), flags);
        try {
            ChunkLoadWatch watch = ChunkLoadWatch.arm(helper);
            // The box ends inside the last row.
            animal.setPos(x + 0.5, y, lastRow - 0.3);
            animal.move(MoverType.SELF, new Vec3(0.05, 0, 0));
            helper.assertTrue(LevelWork.of(level).isWaitingFor(leaf), "it did not touch the leaf");
            LevelWork.finishAll(level.getServer());

            helper.assertTrue(level.getBlockState(leaf).is(Blocks.OAK_LEAVES), "the leaf broke");
            helper.assertTrue(level.getBlockState(log).is(Blocks.OAK_LOG), "the log broke");
            watch.assertNoLoads();
            helper.assertFalse(
                    level.getChunkSource().hasChunk(unloaded.x(), unloaded.z()),
                    "the land past the edge is loaded");
        } finally {
            // The place lies outside the arena, where a later test can stand.
            level.setBlock(leaf, Blocks.AIR.defaultBlockState(), flags);
            level.setBlock(log, Blocks.AIR.defaultBlockState(), flags);
            animal.setPos(home);
        }
    }

    /**
     * Waits until the land south of the arena ends, and no chunk at that edge is on its way: a test
     * before this one can leave it loaded.
     */
    private static void assertTheLandEnds(GameTestHelper helper) {
        ServerChunkCache chunks = helper.getLevel().getChunkSource();
        ChunkPos unloaded = firstUnloadedChunk(helper);
        helper.assertTrue(unloaded != null, "all land south of the arena is loaded");
        ChunkPos.rangeClosed(unloaded, 2)
                .forEach(chunk ->
                        helper.assertTrue(
                                !chunks.hasChunk(chunk.x(), chunk.z())
                                        || chunks.getChunkNow(chunk.x(), chunk.z()) != null,
                                "the chunk " + chunk + " still loads"));
    }

    /** Returns the first chunk south of the arena that is not loaded, or null with none near. */
    private static @Nullable ChunkPos firstUnloadedChunk(GameTestHelper helper) {
        ChunkPos middle =
                ChunkPos.containing(
                        helper.absolutePos(new BlockPos(MIDDLE_ROW, FLOOR_Y, MIDDLE_ROW)));
        for (int south = 1; south <= 4; south++) {
            if (!helper.getLevel().getChunkSource().hasChunk(middle.x(), middle.z() + south)) {
                return new ChunkPos(middle.x(), middle.z() + south);
            }
        }
        return null;
    }

    // The stop of the server.

    public static void oneHundredLeafDropsWaitTheStopStepRunsAndTheWorldHoldsTheSameItems(
            GameTestHelper helper) {
        checkOneHundredDrops(
                helper,
                () -> LevelWork.finishAll(helper.getLevel().getServer()),
                (inWorld, ofVanilla) -> {
                    assertNothingWaits(helper);
                    helper.assertValueEqual(inWorld, ofVanilla, "the items after the stop step");
                });
    }

    /** The twin of the test before: the last save would have none of the drops. */
    public static void withNoStopStepTheSameDropsAreMissing(GameTestHelper helper) {
        checkOneHundredDrops(
                helper,
                () -> {},
                (inWorld, ofVanilla) ->
                        helper.assertValueEqual(inWorld, Map.of(), "the items with no stop step"));
    }

    /** Compares the items in the world at the last save with those that vanilla drops. */
    @FunctionalInterface
    private interface DropCheck {
        void run(Map<Item, Integer> inWorld, Map<Item, Integer> ofVanilla);
    }

    /**
     * An adult Tyrannosaurus goes through 100 leaves, 5 x 5 columns 4 blocks high, all inside one
     * tick, so no unit of the queue runs before the stop.
     */
    private static void checkOneHundredDrops(
            GameTestHelper helper, Runnable stop, DropCheck check) {
        int first = 10;
        Set<BlockPos> leaves =
                BlockPos.betweenClosedStream(
                                helper.absolutePos(new BlockPos(first, FLOOR_Y, first)),
                                helper.absolutePos(new BlockPos(first + 4, BODY_TOP_Y, first + 4)))
                        .map(BlockPos::immutable)
                        .collect(Collectors.toSet());
        Dinosaur animal =
                GrowthGameTests.spawn(
                        helper,
                        EntityInit.TYRANNOSAURUS_REX.get(),
                        new BlockPos(START_X, FLOOR_Y, first),
                        1);
        helper.startSequence()
                .thenExecuteAfter(
                        1,
                        () -> {
                            leaves.forEach(
                                    leaf -> helper.getLevel().setBlockAndUpdate(leaf, LEAVES));
                            // The body is 3 columns wide in each of these places.
                            for (double x : new double[] {first + 1.5, first + 3.5}) {
                                for (double z : new double[] {first + 1.5, first + 3.5}) {
                                    runTo(helper, animal, new Vec3(x, FLOOR_Y, z));
                                }
                            }
                            helper.assertValueEqual(
                                    LevelWork.of(helper.getLevel()).waiting(),
                                    100,
                                    "the leaves that wait");
                            startDropRolls(helper);
                            stop.run();
                            Map<Item, Integer> inWorld = takeItems(helper);
                            Map<Item, Integer> ofVanilla = dropsOfVanilla(helper, leaves);
                            helper.assertFalse(
                                    ofVanilla.isEmpty(), "vanilla drops nothing with this seed");
                            check.run(inWorld, ofVanilla);
                        })
                .thenSucceed();
    }

    /** Puts an animal just before a place and moves it there with one step of its sprint. */
    private static void runTo(GameTestHelper helper, Dinosaur animal, Vec3 place) {
        double step = 0.3;
        Vec3 there = helper.absoluteVec(place);
        animal.snapTo(there.x - step, there.y, there.z, EAST_YAW, 0);
        animal.setOnGround(true);
        DinoMoveControl control = animal.ownMoveControl();
        // It takes its speed at once, as in a charge.
        control.setSpeedExempt(true);
        control.drive(step, 0, true);
        control.tick();
        animal.travel(Vec3.ZERO);
    }

    // Drops.

    /** Starts the random sequence of the drops of oak leaves again, so that a run repeats. */
    private static void startDropRolls(GameTestHelper helper) {
        helper.getLevel()
                .getServer()
                .getRandomSequences()
                .reset(Blocks.OAK_LEAVES.getLootTable().orElseThrow().identifier(), DROP_SEED);
    }

    /** Sets the same leaves again, and breaks them as vanilla does, with the same rolls. */
    private static Map<Item, Integer> dropsOfVanilla(GameTestHelper helper, Set<BlockPos> leaves) {
        ServerLevel level = helper.getLevel();
        leaves.forEach(leaf -> level.setBlockAndUpdate(leaf, LEAVES));
        startDropRolls(helper);
        leaves.forEach(leaf -> level.destroyBlock(leaf, true));
        return takeItems(helper);
    }

    private static List<ItemEntity> items(GameTestHelper helper) {
        return helper.getLevel()
                .getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(2));
    }

    /** Takes all items of the arena out of the world, and counts them. */
    private static Map<Item, Integer> takeItems(GameTestHelper helper) {
        Map<Item, Integer> counts = new HashMap<>();
        for (ItemEntity entity : items(helper)) {
            ItemStack stack = entity.getItem();
            helper.assertTrue(
                    stack.getCount() <= stack.getMaxStackSize(),
                    "a stack over its limit: " + stack);
            counts.merge(stack.getItem(), stack.getCount(), Integer::sum);
            entity.discard();
        }
        return counts;
    }

    private static void assertNothingWaits(GameTestHelper helper) {
        int waiting = LevelWork.of(helper.getLevel()).waiting();
        helper.assertTrue(waiting == 0, waiting + " units wait in the queue");
    }

    // Sounds and game events.

    /**
     * A player on the server that gets the break sounds as packets, and a listener for the game
     * events of broken blocks in the middle of the long wood.
     */
    private static final class BreakListener implements GameEventListener {
        /** From the middle of the wood it hears the last leaf at each side. */
        private static final int RADIUS_BLOCKS = 16;

        private final GameTestHelper helper;
        private final PositionSource source;
        private final DynamicGameEventListener<BreakListener> registration =
                new DynamicGameEventListener<>(this);
        private final ServerPlayer player;
        private int gameEvents;

        /**
         * Puts the player into the list of the server by a respawn. That is the way into the list
         * on both loaders: NeoForge refuses the log-in of a mock player.
         */
        BreakListener(GameTestHelper helper, BlockPos playerPos) {
            this.helper = helper;
            int middle = (WOOD_FIRST + WOOD_LAST) / 2;
            this.source =
                    new BlockPositionSource(
                            helper.absolutePos(new BlockPos(middle, FLOOR_Y, MIDDLE_ROW)));
            this.registration.add(helper.getLevel());
            this.player =
                    this.online()
                            .respawn(
                                    MachineFrameworkGameTests.makeMenuPlayer(helper, playerPos),
                                    true,
                                    Entity.RemovalReason.CHANGED_DIMENSION);
            Vec3 place = helper.absoluteVec(Vec3.atBottomCenterOf(playerPos));
            this.player.snapTo(place.x, place.y, place.z);
            // For a test that runs out of time.
            helper.runBeforeTestEnd(this::leave);
        }

        private PlayerList online() {
            return this.helper.getLevel().getServer().getPlayerList();
        }

        /** Takes the player and the listener out of the world. A second call does nothing. */
        void leave() {
            this.registration.remove(this.helper.getLevel());
            if (this.online().getPlayers().contains(this.player)) {
                this.online().remove(this.player);
            }
        }

        /** Returns how many break sounds of leaves the player got since the last call. */
        long takeSounds() {
            List<Packet<?>> packets = ((RecordingPacketListener) this.player.connection).sent();
            long sounds = packets.stream().filter(BreakListener::isBreakSound).count();
            packets.clear();
            return sounds;
        }

        private static boolean isBreakSound(Packet<?> packet) {
            return packet instanceof ClientboundLevelEventPacket event
                    && event.getType() == LevelEvent.PARTICLES_DESTROY_BLOCK
                    && event.getData() == Block.getId(LEAVES);
        }

        @Override
        public PositionSource getListenerSource() {
            return this.source;
        }

        @Override
        public int getListenerRadius() {
            return RADIUS_BLOCKS;
        }

        @Override
        public boolean handleGameEvent(
                ServerLevel level, Holder<GameEvent> event, GameEvent.Context context, Vec3 pos) {
            if (!event.is(GameEvent.BLOCK_DESTROY.key())) {
                return false;
            }
            this.gameEvents++;
            return true;
        }
    }

    // The scene.

    /** The two side walls of the track. */
    private static List<AABB> sideWalls() {
        return List.of(
                new AABB(0, FLOOR_Y, 0, 64, FLOOR_Y + 4, FIRST_ROW),
                new AABB(0, FLOOR_Y, LAST_ROW + 1, 64, FLOOR_Y + 4, LAST_ROW + 2));
    }

    /**
     * Blocks of one kind from one side wall of the track to the other.
     *
     * @param places the places of the blocks in the world
     */
    private record Trees(GameTestHelper helper, Block block, Set<BlockPos> places) {
        static Trees leaves(GameTestHelper helper, int firstX, int lastX, int firstY, int lastY) {
            return place(helper, LEAVES, firstX, lastX, firstY, lastY);
        }

        /** A wall of logs, 4 blocks high. */
        static Trees logs(GameTestHelper helper, int x) {
            BlockState log = Blocks.OAK_LOG.defaultBlockState();
            return place(helper, log, x, x, FLOOR_Y, FLOOR_Y + 3);
        }

        private static Trees place(
                GameTestHelper helper,
                BlockState state,
                int firstX,
                int lastX,
                int firstY,
                int lastY) {
            Set<BlockPos> places = new HashSet<>();
            for (BlockPos pos :
                    BlockPos.betweenClosed(firstX, firstY, FIRST_ROW, lastX, lastY, LAST_ROW)) {
                helper.setBlock(pos, state);
                places.add(helper.absolutePos(pos));
            }
            return new Trees(helper, state.getBlock(), places);
        }

        /** Returns the places whose block is gone. */
        Set<BlockPos> gone() {
            ServerLevel level = this.helper.getLevel();
            return this.places.stream()
                    .filter(pos -> !level.getBlockState(pos).is(this.block))
                    .collect(Collectors.toSet());
        }

        void assertAllStand() {
            this.helper.assertValueEqual(this.gone(), Set.of(), "the places with no " + this.block);
        }
    }

    /** Counts the blocks that go from tick to tick. */
    private static final class BreakCount {
        private final Trees trees;
        private int gone;
        private int most;

        BreakCount(Trees trees) {
            this.trees = trees;
        }

        /** Returns how many blocks went since the last call. */
        int countTick() {
            int before = this.gone;
            this.gone = this.trees.gone().size();
            this.most = Math.max(this.most, this.gone - before);
            return this.gone - before;
        }
    }

    /** One animal that the test sends straight to higher x. */
    private static final class Runner {
        private final GameTestHelper helper;
        private final Dinosaur animal;

        /** The speed modifier with which the test sends it ahead; 0 for not at all. */
        private double modifier;

        private Set<BlockPos> leaves = Set.of();

        /** The leaves in which its movement box was after a tick in which it ran. */
        private final Set<BlockPos> touched = new HashSet<>();

        private int movesWithNewLeaves;

        Runner(
                GameTestHelper helper,
                EntityType<? extends Dinosaur> type,
                int row,
                double fraction) {
            this(helper, type, new BlockPos(START_X, FLOOR_Y, row), fraction);
        }

        Runner(
                GameTestHelper helper,
                EntityType<? extends Dinosaur> type,
                BlockPos start,
                double fraction) {
            this.helper = helper;
            this.animal = LandPathGameTests.walker(helper, type, start, fraction);
            // Before its first tick a body takes a yaw with no turn.
            this.animal.setYRot(EAST_YAW);
            helper.onEachTick(this::tick);
        }

        void sendAhead(double speedModifier) {
            this.modifier = speedModifier;
        }

        /** Sends it to the end of the track at its run, after prey there. */
        void sprintAhead() {
            this.sprintTo(PREY_X);
        }

        /** Sends it on a path at its run, after prey: only such a walk is a sprint. */
        void sprintTo(int x) {
            BlockPos prey = new BlockPos(x, FLOOR_Y, Mth.floor(this.place().z));
            WalkScenes.letSprintAfterPrey(this.helper, this.animal, prey);
            // Longer than an animal looks, so the path is made here: one place in each column.
            List<Node> places = new ArrayList<>();
            for (int column = START_X; column <= x; column++) {
                BlockPos place =
                        this.helper.absolutePos(new BlockPos(column, FLOOR_Y, prey.getZ()));
                Node node = new Node(place.getX(), place.getY(), place.getZ());
                node.type = PathType.WALKABLE;
                places.add(node);
            }
            Path path = new Path(places, this.helper.absolutePos(prey), true);
            this.animal.getNavigation().moveTo(path, this.animal.runModifier());
        }

        /** Notes from now on which of these leaves it touches at a run. */
        void watchLeaves(Trees wood) {
            this.leaves = wood.places();
            this.touched.clear();
        }

        private void tick() {
            if (this.animal.sprints() && this.touchLeaves()) {
                this.movesWithNewLeaves++;
            }
            if (this.modifier > 0) {
                Vec3 at = this.animal.position();
                this.animal
                        .getMoveControl()
                        .setWantedPosition(at.x + AHEAD_BLOCKS, at.y, at.z, this.modifier);
            }
        }

        /** Returns whether its box is in a leaf in which it was not before. */
        private boolean touchLeaves() {
            AABB body = this.animal.getBoundingBox().deflate(TOUCH_BLOCKS);
            boolean isNew = false;
            for (int x = Mth.floor(body.minX); x <= Mth.floor(body.maxX); x++) {
                for (int y = Mth.floor(body.minY); y <= Mth.floor(body.maxY); y++) {
                    for (int z = Mth.floor(body.minZ); z <= Mth.floor(body.maxZ); z++) {
                        BlockPos pos = new BlockPos(x, y, z);
                        isNew |= this.leaves.contains(pos) && this.touched.add(pos);
                    }
                }
            }
            return isNew;
        }

        /** Its place in the arena. */
        Vec3 place() {
            return LandPathGameTests.relative(this.helper, this.animal);
        }

        /** The place of its front in the arena. */
        private double front() {
            return this.place().x + this.animal.getBbWidth() / 2.0;
        }

        void assertIsBehind(double x) {
            this.helper.assertTrue(
                    this.place().x > x, this.animal.getType() + " is only at " + this.place());
        }

        void assertIsBefore(double x) {
            this.helper.assertTrue(
                    this.front() <= x + TOLERANCE,
                    this.animal.getType() + " is in the logs, at " + this.place());
        }

        /** It came to a wall, so the wall stops it, and not something before it. */
        void assertIsAt(double x) {
            this.helper.assertTrue(
                    this.front() >= x - 0.1, this.animal.getType() + " is only at " + this.place());
        }
    }
}
