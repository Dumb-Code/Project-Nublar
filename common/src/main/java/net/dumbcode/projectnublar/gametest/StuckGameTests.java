package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import net.dumbcode.projectnublar.block.ElectricFencePostBlock;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.entity.dinosaur.DinoMoveControl;
import net.dumbcode.projectnublar.entity.dinosaur.DinoMoveControl.StuckRung;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.OrderProgress;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.OrderProgress.Answer;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.dumbcode.projectnublar.util.DinoAnimationUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;

/**
 * GameTests of an animal that blocks hold (F2.2): when it counts as stuck, and how it gets free.
 * Run a test with {@code /test run projectnublar:<name>}, where the name is the method name in
 * lower case.
 *
 * <p>The animals have no behaviours: each has the walk target that the test gives it, and walks
 * only the paths that the test or the ladder asks for. A test judges the place of the animal and
 * reads the rung on which it is.
 */
public final class StuckGameTests {
    private static final int FLOOR_Y = LandPathGameTests.FLOOR_Y;
    private static final int STAND_TICKS = LandPathGameTests.STAND_TICKS;
    private static final int MIDDLE = LandPathGameTests.MIDDLE_ROW;

    /** An order with no progress for so many ticks uses its next try. */
    private static final int WINDOW_TICKS = OrderProgress.OVERDUE_TICKS;

    /** The order begins in the tick after the wish, and the test sees the rung a tick later. */
    private static final int LATE_TICKS = 2;

    /** The time before the first try, that of 3 tries, and a tick for each step from one to it. */
    private static final int NO_WAY_TICKS = 4 * WINDOW_TICKS + 8;

    /** So far behind the animal its lane ends at the lava. */
    private static final int LAVA_LANE_BLOCKS = 4;

    /** A Velociraptor that goes backward stands after so many ticks. */
    private static final int BRAKE_TICKS = 10;

    private static final int WALL_BLOCKS = 3;
    private static final float EAST = -90;
    private static final double TOLERANCE = 1.0E-3;

    private StuckGameTests() {
        throw new AssertionError("No StuckGameTests instances");
    }

    // The clock of the order.

    /** Each species in a cage of glass, with its goal outside. */
    public static void anAnimalHeldForAHundredTicksStartsTheLadder(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        GameTestSequence sequence = helper.startSequence();
        for (EntityType<? extends Dinosaur> type :
                List.of(
                        EntityInit.VELOCIRAPTOR.get(),
                        EntityInit.GALLIMIMUS.get(),
                        EntityInit.DILOPHOSAURUS.get(),
                        EntityInit.TYRANNOSAURUS_REX.get(),
                        EntityInit.PARASAUROLOPHUS.get(),
                        EntityInit.TRICERATOPS.get(),
                        EntityInit.BRACHIOSAURUS.get())) {
            Held[] held = new Held[1];
            sequence.thenExecute(
                            () -> {
                                held[0] = new Held(helper, type);
                                held[0].placeCage(Blocks.GLASS);
                            })
                    .thenIdle(STAND_TICKS)
                    .thenExecute(() -> held[0].wantTo(new Vec3(MIDDLE + 9, FLOOR_Y, MIDDLE + 0.5)))
                    .thenWaitUntil(
                            () -> held[0].assertRung(StuckRung.NEW_PATH, "it does not get free"))
                    .thenExecute(() -> {
                        held[0].assertStuckInTime();
                        held[0].placeCage(Blocks.AIR);
                        held[0].animal.discard();
                    })
                    .thenIdle(2);
        }
        ChunkLoadWatch.guard(helper);
        sequence.thenSucceed();
    }

    /**
     * It has the pose of a drink for the 100 ticks of the clip, as long as the time of a try.
     * Nothing else changes when the clip ends, and then it is stuck.
     */
    public static void
            aTriceratopsThatDrinksForTheWholeClipWithAWalkTargetTenBlocksAwayNeverStartsTheLadder(
                    GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        Held held = triceratopsAtAWall(helper);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenIdle(STAND_TICKS)
                .thenExecute(() -> {
                    held.wantToEast(10);
                    DinoAnimationUtils.setAnimationState(held.animal, "drink", true);
                })
                .thenExecuteFor(
                        100,
                        () -> {
                            helper.assertTrue(held.animal.isDrinking(), "it does not drink");
                            held.assertRung(StuckRung.NONE, "it drinks");
                        })
                .thenExecute(() -> {
                    DinoAnimationUtils.setAnimationState(held.animal, "drink", false);
                    held.wantToEast(10);
                })
                .thenWaitUntil(() -> held.assertRung(StuckRung.NEW_PATH, "the drink is over"))
                .thenExecute(held::assertStuckInTime)
                .thenSucceed();
    }

    /** The wall goes from one side of the arena to the other. */
    public static void theSameAnimalBehindABlockItCannotPassStartsItAtAHundredTicks(
            GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        Held held = triceratopsAtAWall(helper);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenIdle(STAND_TICKS)
                .thenExecute(() -> held.wantToEast(10))
                .thenWaitUntil(() -> held.assertRung(StuckRung.NEW_PATH, "it is not stuck"))
                .thenExecute(held::assertStuckInTime)
                .thenSucceed();
    }

    private static Held triceratopsAtAWall(GameTestHelper helper) {
        fill(helper, MIDDLE, MIDDLE, 1, 22, Blocks.STONE);
        Vec3 place = new Vec3(MIDDLE - 0.9, FLOOR_Y, MIDDLE + 0.5);
        return new Held(helper, EntityInit.TRICERATOPS.get(), place);
    }

    /**
     * A graze walk, at 0.6 of the walk speed: that is slower than the slowest walk, which gives
     * 1.67 blocks in 60 ticks.
     */
    public static void aTriceratopsAtItsSlowestWalkIsNotStuck(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        int startX = 5;
        int goalX = 16;
        Held held =
                new Held(
                        helper,
                        EntityInit.TRICERATOPS.get(),
                        new Vec3(startX + 0.5, FLOOR_Y, MIDDLE + 0.5));
        ChunkLoadWatch.guard(helper);
        helper.onEachTick(() -> held.assertRung(StuckRung.NONE, "it grazes"));
        helper.startSequence()
                .thenIdle(STAND_TICKS)
                .thenExecute(() -> {
                    held.wantTo(new Vec3(goalX + 0.5, FLOOR_Y, MIDDLE + 0.5));
                    LandPathGameTests.findPath(
                            helper, held.animal, new BlockPos(goalX, FLOOR_Y, MIDDLE));
                    held.animal.getNavigation().setSpeedModifier(0.6);
                })
                .thenWaitUntil(() -> held.assertBetween(goalX - 1, goalX + 1, "at its goal"))
                .thenExecute(() ->
                        helper.assertTrue(
                                held.ticksSinceWish() > 280,
                                "it needed only " + held.ticksSinceWish() + " ticks"))
                .thenSucceed();
    }

    /**
     * 15 walks that end 3 blocks before the target, as those to water do; then the animal has no
     * target any more. Each walk is 2 ticks longer than the one before. Three animals walk side by
     * side. Each stays where it stopped.
     */
    public static void aTriceratopsThatStoppedBeforeItsTargetStartsNoLadder(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        GameTestSequence sequence = helper.startSequence();
        for (int round = 0; round < 5; round++) {
            List<Held> resting = new ArrayList<>();
            List<Vec3> stops = new ArrayList<>();
            List<Held> held = new ArrayList<>();
            int first = 44 + 6 * round;
            sequence.thenExecute(
                            () -> {
                                for (int row : new int[] {MIDDLE - 7, MIDDLE, MIDDLE + 7}) {
                                    Vec3 start = new Vec3(5.5, FLOOR_Y, row + 0.5);
                                    held.add(new Held(helper, EntityInit.TRICERATOPS.get(), start));
                                }
                            })
                    .thenIdle(STAND_TICKS)
                    .thenExecute(() -> {
                        for (int i = 0; i < 3; i++) {
                            // 0.07 blocks per tick, and 3 blocks more.
                            Vec3 goal =
                                    held.get(i).relative().add(0.07 * (first + 2 * i) + 3, 0, 0);
                            held.get(i).wantTo(goal);
                            LandPathGameTests.findPath(
                                    helper, held.get(i).animal, BlockPos.containing(goal));
                        }
                    })
                    .thenIdle(first);
            for (int i = 0; i < 3; i++) {
                int number = i;
                sequence.thenExecute(
                                () -> {
                                    Held walker = held.get(number);
                                    walker.assertBetween(6.5, 11, "on its way");
                                    walker.stopWanting();
                                    resting.add(walker);
                                })
                        .thenExecuteFor(2, () -> assertNoneClimbs(resting));
            }
            // They roll on for some ticks.
            sequence.thenExecuteFor(18, () -> assertNoneClimbs(resting))
                    .thenExecute(() -> held.forEach(animal -> stops.add(animal.relative())))
                    .thenExecuteFor(
                            45,
                            () -> {
                                assertNoneClimbs(resting);
                                for (int i = 0; i < 3; i++) {
                                    Vec3 at = held.get(i).relative();
                                    helper.assertTrue(
                                            at.distanceTo(stops.get(i)) < 0.1,
                                            "it goes on to " + at);
                                }
                            })
                    .thenExecute(() -> held.forEach(animal -> animal.animal.discard()))
                    .thenIdle(2);
        }
        ChunkLoadWatch.guard(helper);
        sequence.thenSucceed();
    }

    private static void assertNoneClimbs(List<Held> resting) {
        resting.forEach(animal -> animal.assertRung(StuckRung.NONE, "it rests"));
    }

    /** No block holds an animal that a lead holds. Without the lead it is stuck in time. */
    public static void anAnimalOnALeadIsNotStuck(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        Held held = triceratopsAtAWall(helper);
        Mob holder = helper.spawnWithNoFreeWill(EntityTypes.PIG, new BlockPos(8, FLOOR_Y, MIDDLE));
        held.animal.setLeashedTo(holder, true);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenIdle(STAND_TICKS)
                .thenExecute(() -> held.wantToEast(10))
                .thenExecuteFor(
                        150,
                        () -> {
                            helper.assertTrue(held.animal.isLeashed(), "it is on no lead");
                            held.assertRung(StuckRung.NONE, "it is on a lead");
                        })
                .thenExecute(() -> {
                    held.animal.removeLeash();
                    held.wantToEast(10);
                })
                .thenWaitUntil(() -> held.assertRung(StuckRung.NEW_PATH, "it has no lead now"))
                .thenExecute(() ->
                        // Its holder stands behind it and closes its way back: it can know at once.
                        helper.assertTrue(
                                held.ticksSinceWish() <= WINDOW_TICKS + LATE_TICKS,
                                "it was stuck after " + held.ticksSinceWish() + " ticks"))
                .thenSucceed();
    }

    /** Nor does one that carries somebody. Without its rider it is stuck in time. */
    public static void anAnimalWithARiderIsNotStuck(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        Held held = triceratopsAtAWall(helper);
        // An armour stand steers nothing, so the animal walks as it wants.
        ArmorStand rider = helper.spawn(EntityTypes.ARMOR_STAND, new BlockPos(8, FLOOR_Y, MIDDLE));
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenIdle(STAND_TICKS)
                .thenExecute(() -> {
                    rider.startRiding(held.animal, true, false);
                    held.wantToEast(10);
                })
                .thenExecuteFor(
                        150,
                        () -> {
                            helper.assertTrue(held.animal.isVehicle(), "it has no rider");
                            held.assertRung(StuckRung.NONE, "it has a rider");
                        })
                .thenExecute(() -> {
                    rider.discard();
                    held.wantToEast(10);
                })
                .thenWaitUntil(() -> held.assertRung(StuckRung.NEW_PATH, "it has no rider now"))
                .thenExecute(held::assertStuckInTime)
                .thenSucceed();
    }

    // Each order ends. Its animal has no way to the goal, whatever happens to it.

    /** A cage of glass leaves the animal no step. */
    public static void anAnimalHeldFast(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        Held held = new Held(helper, EntityInit.VELOCIRAPTOR.get());
        held.placeCage(Blocks.GLASS);
        endsInNoWay(helper, held, NO_WAY_TICKS, () -> held.wantToEast(9), () -> {});
    }

    /** It asks for a path whenever it has none, and each one ends before the wall. */
    public static void withPartialPathsThatComeNoNearer(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        Held held = triceratopsAtAWall(helper);
        endsInNoWay(
                helper,
                held,
                NO_WAY_TICKS,
                () -> {
                    held.wantToEast(10);
                    held.walksByPaths();
                },
                () -> {});
    }

    /** Its behaviour sets a new walk target to the same goal in each tick. */
    public static void withTheSameGoalAskedAgainEachTime(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        Held held = triceratopsAtAWall(helper);
        endsInNoWay(helper, held, NO_WAY_TICKS, () -> held.wantToEast(10), held::wantAgain);
    }

    /** Something carries it a block back and forth before the wall. */
    public static void oneThatIsMovedAboutButComesNoNearer(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        Held held = triceratopsAtAWall(helper);
        Vec3 near = held.animal.position();
        endsInNoWay(
                helper,
                held,
                NO_WAY_TICKS,
                () -> held.wantToEast(10),
                () -> {
                    if (held.ticksSinceWish() % 10 == 0) {
                        boolean isBack = held.ticksSinceWish() % 20 == 0;
                        held.animal.snapTo(isBack ? near.subtract(1, 0, 0) : near);
                    }
                });
    }

    /**
     * The goal lies behind it. It begins its turn, and before it is round something sets it back to
     * its start. It has the time of its turn once, and one block of way counts once. After a run
     * straight back it brakes in that time too.
     */
    public static void repeatedCheckedTurnsEndInNoWay(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        Held held = new Held(helper, EntityInit.VELOCIRAPTOR.get());
        Vec3 start = held.animal.position();
        // Half a circle, and 8 blocks back.
        double turnBlocks = Math.PI * held.animal.turnLimits().radius() + 8;
        int turnTicks = Mth.ceil(turnBlocks / held.animal.walkBlocksPerTick());
        endsInNoWay(
                helper,
                held,
                NO_WAY_TICKS + WINDOW_TICKS + turnTicks + BRAKE_TICKS,
                () -> {
                    held.wantToEast(-8);
                    held.walksByPaths();
                },
                () -> {
                    if (held.ticksSinceWish() % 10 == 0) {
                        held.animal.snapTo(start.x, start.y, start.z, EAST, 0);
                    }
                });
    }

    /**
     * Sends an animal off and waits for "no way", which comes in the time of its tries.
     *
     * @param mostTicks the deadline, from the wish on
     * @param wish gives the animal its goal
     * @param eachTick what happens to it in each tick until the order is over
     */
    private static void endsInNoWay(
            GameTestHelper helper, Held held, int mostTicks, Runnable wish, Runnable eachTick) {
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenIdle(STAND_TICKS)
                .thenExecute(wish)
                .thenWaitUntil(() -> {
                    boolean isOver = held.order().answer() == Answer.NO_WAY;
                    if (!isOver) {
                        eachTick.run();
                    }
                    helper.assertTrue(isOver, "its order goes on");
                })
                .thenExecute(() -> {
                    long ticks = held.ticksSinceWish();
                    helper.assertTrue(ticks <= mostTicks, "no way only after " + ticks + " ticks");
                })
                .thenExecuteFor(20, held::assertWantsNothing)
                .thenSucceed();
    }

    /** One drinks before the wall, and the other one only stands there. */
    public static void aTriceratopsThatDrinksUsesNoTryAndOneBehindABlockDoes(
            GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        Held drinks = triceratopsAtAWall(helper);
        Held stands =
                new Held(
                        helper,
                        EntityInit.TRICERATOPS.get(),
                        new Vec3(MIDDLE - 0.9, FLOOR_Y, MIDDLE - 6.5));
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenIdle(STAND_TICKS)
                .thenExecute(() -> {
                    drinks.wantToEast(10);
                    stands.wantToEast(10);
                    DinoAnimationUtils.setAnimationState(drinks.animal, "drink", true);
                })
                .thenExecuteAfter(
                        WINDOW_TICKS,
                        () -> helper.assertTrue(drinks.animal.isDrinking(), "it does not drink"))
                .thenExecuteAfter(
                        LATE_TICKS,
                        () -> {
                            helper.assertValueEqual(
                                    drinks.order().triesLeft(), 3, "the tries of the one");
                            helper.assertTrue(
                                    stands.order().triesLeft() < 3, "the other one used no try");
                        })
                .thenSucceed();
    }

    /** Something holds it in its place, and then carries it 2.5 blocks along its way. */
    public static void aPushTowardTheGoalEarnsNoProgress(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        Held held = new Held(helper, EntityInit.VELOCIRAPTOR.get());
        Vec3[] place = {held.animal.position()};
        helper.onEachTick(() -> held.animal.setPos(place[0]));
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenIdle(STAND_TICKS)
                .thenExecute(() -> held.wantToEast(9))
                .thenWaitUntil(() -> assertHasATryLess(held))
                .thenIdle(2)
                .thenExecuteFor(5, () -> place[0] = place[0].add(0.5, 0, 0))
                .thenExecuteFor(20, () -> assertHasATryLess(held))
                .thenExecute(() -> {
                    Path path = held.animal.getNavigation().getPath();
                    helper.assertTrue(
                            path != null && path.getNextNodeIndex() >= 2,
                            "it is no farther on its path: " + path);
                })
                .thenSucceed();
    }

    /**
     * The goal goes 5 blocks to and fro, and something sets the animal back whenever it has walked
     * 3 blocks. It gets no nearer than that, so its order ends.
     */
    public static void aGoalThatGoesToAndFroEarnsNoProgress(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        Vec3 start = new Vec3(4.5, FLOOR_Y, MIDDLE + 0.5);
        Held held = new Held(helper, EntityInit.VELOCIRAPTOR.get(), start);
        int swing = 5;
        // Its tries, the run of one of them, and the first 3 blocks.
        int mostTicks = 2 * NO_WAY_TICKS;
        endsInNoWay(
                helper,
                held,
                mostTicks,
                () -> {
                    held.wantTo(start.add(10, 0, 0));
                    held.walksByPaths();
                },
                () -> {
                    int steps = Math.toIntExact(held.ticksSinceWish() / 10);
                    int beyond = Math.abs(steps % (2 * swing) - swing);
                    held.wantAgainAt(start.add(10 + swing - beyond, 0, 0));
                    if (held.relative().x > start.x + 3) {
                        held.animal.snapTo(helper.absoluteVec(start));
                    }
                });
    }

    /** A wall makes its path long. The wall goes, and it gets a short one where it stands. */
    public static void aShorterReplacementWithNoMoveEarnsNone(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        fill(helper, MIDDLE + 3, MIDDLE + 3, MIDDLE - 5, MIDDLE + 5, Blocks.STONE);
        Held held = new Held(helper, EntityInit.VELOCIRAPTOR.get());
        int[] places = new int[1];
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenIdle(STAND_TICKS)
                .thenExecute(() -> held.wantTo(held.relative().add(8, 0, 0), 0))
                .thenWaitUntil(() -> assertHasATryLess(held))
                .thenExecuteAfter(
                        2,
                        () -> {
                            Path path = held.animal.getNavigation().getPath();
                            helper.assertTrue(path != null && path.canReach(), "no way round");
                            places[0] = path.getNodeCount();
                            fill(
                                    helper,
                                    MIDDLE + 3,
                                    MIDDLE + 3,
                                    MIDDLE - 5,
                                    MIDDLE + 5,
                                    Blocks.AIR);
                            BlockPos goal = path.getTarget();
                            held.animal.getNavigation().stop();
                            Path shorter = held.animal.getNavigation().createPath(goal, 0);
                            held.animal.getNavigation().moveTo(shorter, 0);
                        })
                .thenExecuteFor(20, () -> assertHasATryLess(held))
                .thenExecute(() -> {
                    int now = held.animal.getNavigation().getPath().getNodeCount();
                    helper.assertTrue(now < places[0] - 2, now + " places, not " + places[0]);
                })
                .thenSucceed();
    }

    /**
     * A wall closes the arena, and its path ends there. On its way it gets another path that ends
     * at the same place. That one uses a try at once, long before the order is overdue.
     */
    public static void aNewPathThatEndsNoNearerUsesATryAtOnce(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        fill(helper, 17, 17, 1, 22, Blocks.STONE);
        Vec3 start = new Vec3(4.5, FLOOR_Y, MIDDLE + 0.5);
        Held held = new Held(helper, EntityInit.VELOCIRAPTOR.get(), start);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenIdle(STAND_TICKS)
                .thenExecute(() -> {
                    held.wantTo(new Vec3(20.5, FLOOR_Y, MIDDLE + 0.5));
                    held.takePath();
                })
                .thenWaitUntil(() -> held.assertBetween(6.5, 12, "on its way"))
                .thenExecute(() -> {
                    helper.assertValueEqual(held.order().triesLeft(), 3, "its tries so far");
                    held.animal.getNavigation().stop();
                    held.takePath();
                    Path path = held.animal.getNavigation().getPath();
                    helper.assertTrue(path != null && !path.canReach(), "its path: " + path);
                })
                .thenExecuteAfter(
                        LATE_TICKS,
                        () ->
                                helper.assertTrue(
                                        held.order().triesLeft() < 3, "the new path used no try"))
                .thenSucceed();
    }

    private static void assertHasATryLess(Held held) {
        held.assertRung(StuckRung.NEW_PATH, "it stands");
    }

    // The second rung.

    /** One lane has a cactus on its fourth block. 4 animals, one after the other. */
    public static void aStuckVelociraptorWithTwoEqualLanesNeverTakesTheCactusLane(
            GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        placeLanes(helper, Direction.WEST, Direction.EAST);
        BlockPos cactus = new BlockPos(MIDDLE - 4, FLOOR_Y, MIDDLE);
        // With no look at its neighbours: a cactus breaks beside a block.
        helper.getLevel()
                .setBlock(
                        helper.absolutePos(cactus),
                        Blocks.CACTUS.defaultBlockState(),
                        Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        Set<Direction> taken = EnumSet.noneOf(Direction.class);
        ChunkLoadWatch.guard(helper);
        GameTestSequence sequence = helper.startSequence();
        for (int episode = 0; episode < 4; episode++) {
            addLaneEpisode(helper, sequence, taken);
        }
        sequence.thenExecute(
                        () -> {
                            helper.assertBlockPresent(Blocks.CACTUS, cactus);
                            helper.assertValueEqual(
                                    taken, EnumSet.of(Direction.EAST), "the lanes that it took");
                        })
                .thenSucceed();
    }

    /**
     * 3 equal lanes, and in a lane as narrow as these the animal cannot turn into the one to the
     * south: it goes ahead or straight back. 16 times the same comes up by chance once in 32,000
     * runs.
     */
    public static void overTenEpisodesItDoesNotTakeTheSameLaneEveryTime(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        placeLanes(helper, Direction.WEST, Direction.EAST, Direction.SOUTH);
        Set<Direction> taken = EnumSet.noneOf(Direction.class);
        ChunkLoadWatch.guard(helper);
        GameTestSequence sequence = helper.startSequence();
        for (int episode = 0; episode < 16; episode++) {
            addLaneEpisode(helper, sequence, taken);
        }
        sequence.thenExecute(() ->
                        helper.assertTrue(taken.size() > 1, "it always took the lane " + taken))
                .thenSucceed();
    }

    /**
     * A new Velociraptor stands where the lanes meet. Its goal lies to the north, behind the wall,
     * and no place of the lanes is nearer to it. So the first rung brings nothing, and the second
     * one takes a lane.
     */
    private static void addLaneEpisode(
            GameTestHelper helper, GameTestSequence sequence, Set<Direction> taken) {
        Vec3 middle = new Vec3(MIDDLE + 0.5, FLOOR_Y, MIDDLE + 0.5);
        Held[] held = new Held[1];
        sequence.thenExecute(() -> held[0] = new Held(helper, EntityInit.VELOCIRAPTOR.get()))
                .thenIdle(STAND_TICKS)
                .thenExecute(() -> held[0].wantTo(middle.add(0, 0, -7)))
                .thenWaitUntil(() -> {
                    Vec3 way = held[0].relative().subtract(middle);
                    helper.assertTrue(way.horizontalDistance() > 2.5, "it takes no lane");
                    held[0].assertRungSeen(StuckRung.NEW_PATH);
                    held[0].assertRungSeen(StuckRung.FREE_WAY);
                    taken.add(Direction.getApproximateNearest(way));
                })
                .thenExecute(() -> held[0].animal.discard())
                .thenIdle(2);
    }

    /**
     * Its only run goes straight back along a lane 4 blocks long and 2 wide, with lava at the level
     * of the floor beside and behind it. Something shoves the animal to the side, so it misses the
     * end of its run; or it does not look along the lane. It stands before the lava.
     */
    public static void aRunStraightBackStopsBeforeTheLavaBesideAndBehindItsLane(
            GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        fill(helper, MIDDLE - 9, MIDDLE + 9, MIDDLE - 5, MIDDLE + 4, Blocks.STONE);
        fill(helper, MIDDLE - 8, MIDDLE - 1, MIDDLE - 4, MIDDLE + 3, Blocks.AIR);
        fill(helper, MIDDLE, MIDDLE, MIDDLE - 1, MIDDLE, Blocks.AIR);
        for (BlockPos pos :
                BlockPos.betweenClosed(
                        new BlockPos(MIDDLE - 8, FLOOR_Y - 1, MIDDLE - 4),
                        new BlockPos(MIDDLE - 1, FLOOR_Y - 1, MIDDLE + 3))) {
            boolean isInRows = pos.getZ() == MIDDLE || pos.getZ() == MIDDLE - 1;
            if (!isInRows || pos.getX() < MIDDLE - LAVA_LANE_BLOCKS) {
                helper.setBlock(pos, Blocks.LAVA);
            }
        }
        GameTestSequence sequence = helper.startSequence();
        addRunBesideLava(helper, sequence, MIDDLE + 0.5, EAST, 0.55);
        addRunBesideLava(helper, sequence, MIDDLE - 0.5, EAST + 6, 0);
        ChunkLoadWatch.guard(helper);
        sequence.thenSucceed();
    }

    /**
     * Lets an animal go back along the lane, and waits for the end of its order.
     *
     * @param z where it stands across the lane
     * @param shove how far something moves it to the north on its way, in blocks
     */
    private static void addRunBesideLava(
            GameTestHelper helper, GameTestSequence sequence, double z, float yaw, double shove) {
        Held[] held = new Held[1];
        double[] outside = {Double.NEGATIVE_INFINITY};
        sequence.thenExecute(
                        () -> {
                            Vec3 place = new Vec3(MIDDLE + 0.5, FLOOR_Y, z);
                            held[0] = new Held(helper, EntityInit.VELOCIRAPTOR.get(), place);
                            WalkScenes.face(held[0].animal, yaw);
                        })
                .thenIdle(STAND_TICKS)
                .thenExecute(() -> held[0].wantTo(new Vec3(MIDDLE + 0.5, FLOOR_Y, MIDDLE - 7)))
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                held[0].relative().x < MIDDLE - 0.5, "it does not go back"))
                .thenExecute(() -> {
                    held[0].assertRung(StuckRung.FREE_WAY, "it goes back, but on no run");
                    held[0].animal.setPos(held[0].animal.position().add(0, 0, -shove));
                })
                .thenWaitUntil(() -> {
                    AABB body = helper.relativeAABB(held[0].animal.getBoundingBox());
                    double behind = MIDDLE - LAVA_LANE_BLOCKS - body.minX;
                    outside[0] = Math.max(outside[0], Math.max(behind, MIDDLE - 1 - body.minZ));
                    helper.assertTrue(
                            outside[0] > 0.5 || held[0].order().answer() == Answer.NO_WAY,
                            "its order goes on");
                })
                .thenExecute(() -> {
                    // Its run was the way back of the order: no turn gets another one.
                    helper.assertFalse(
                            held[0].order().beginBackOut(BlockPos.ZERO), "it may go back again");
                    helper.assertTrue(
                            outside[0] < 0.01,
                            "at yaw " + yaw + " it was " + outside[0] + " blocks over the lava");
                    held[0].animal.discard();
                })
                .thenIdle(2);
    }

    /**
     * It goes backward out of a dead end, and after a block a pig stands behind it. When its first
     * try is due the pig is gone. The animal went backward already, so it does not run back too.
     */
    public static void afterAWayOutBackwardThereIsNoRunStraightBack(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        fill(helper, 15, 21, MIDDLE - 1, MIDDLE + 2, Blocks.STONE);
        fill(helper, 15, 20, MIDDLE, MIDDLE + 1, Blocks.AIR);
        Vec3 end = new Vec3(20.4, FLOOR_Y, MIDDLE + 1);
        Held held = new Held(helper, EntityInit.VELOCIRAPTOR.get(), end);
        Mob pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, new BlockPos(2, FLOOR_Y, 2));
        pig.setNoAi(true);
        double[] stoppedAtX = {Double.NaN};
        helper.onEachTick(() -> {
            if (held.order().isRunning() && held.order().triesLeft() < OrderProgress.TRIES) {
                pig.discard();
            }
        });
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenIdle(STAND_TICKS)
                .thenExecute(() -> {
                    held.wantTo(new Vec3(2.5, FLOOR_Y, MIDDLE + 1));
                    held.walksByPaths();
                })
                .thenWaitUntil(
                        () -> helper.assertTrue(held.relative().x < 19.5, "it does not go back"))
                .thenExecute(() -> pig.setPos(held.animal.position().subtract(1, 0, 0)))
                .thenExecuteAfter(20, () -> stoppedAtX[0] = held.relative().x)
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                held.order().answer() == Answer.NO_WAY
                                        || held.relative().x < stoppedAtX[0] - 1.5,
                                "its order goes on"))
                .thenExecute(() -> {
                    held.assertRungSeen(StuckRung.FREE_WAY);
                    helper.assertTrue(pig.isRemoved(), "the pig stood behind it to the end");
                    helper.assertTrue(
                            held.relative().x > stoppedAtX[0] - 1.5,
                            "it went backward once more, from x " + stoppedAtX[0]);
                })
                .thenSucceed();
    }

    /**
     * The only run is straight back along a lane. A way out began in this order, but it never moved
     * the animal: so the run comes, and it is the one way backward of the order.
     */
    public static void aWayOutThatNeverMovedLeavesItsRunStraightBack(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        placeLanes(helper, Direction.WEST);
        Held held = new Held(helper, EntityInit.VELOCIRAPTOR.get());
        BlockPos corner = helper.absolutePos(new BlockPos(MIDDLE, FLOOR_Y, MIDDLE));
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenIdle(STAND_TICKS)
                .thenExecute(() -> held.wantTo(new Vec3(MIDDLE + 0.5, FLOOR_Y, MIDDLE - 6.5)))
                .thenWaitUntil(() -> helper.assertTrue(held.order().isRunning(), "it has no order"))
                .thenExecute(() -> {
                    helper.assertTrue(held.order().beginBackOut(corner), "no way out begins");
                    helper.assertFalse(held.order().hasGoneBack(), "it moved before its run");
                })
                .thenWaitUntil(() ->
                        helper.assertTrue(held.relative().x < MIDDLE - 2, "it does not go back"))
                .thenExecute(() -> {
                    held.assertRungSeen(StuckRung.FREE_WAY);
                    helper.assertTrue(held.order().hasGoneBack(), "its run counts for nothing");
                })
                .thenSucceed();
    }

    /**
     * It stands in berry bushes, and its only lane leads through 3 more blocks of them. No path
     * leads through a bush, but its run leads out of the patch in which it stands.
     */
    public static void aRunLeadsOutOfTheBerryPatchInWhichItStands(GameTestHelper helper) {
        GameTestSequence sequence = helper.startSequence();
        Held held = addRunToTheEast(helper, sequence);
        for (int x = MIDDLE; x <= MIDDLE + 3; x++) {
            // With no look at its neighbours: a bush stays only on soil.
            helper.getLevel()
                    .setBlock(
                            helper.absolutePos(new BlockPos(x, FLOOR_Y, MIDDLE)),
                            Blocks.SWEET_BERRY_BUSH.defaultBlockState(),
                            Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        sequence.thenExecute(() ->
                        helper.assertBlockPresent(
                                Blocks.SWEET_BERRY_BUSH, new BlockPos(MIDDLE + 3, FLOOR_Y, MIDDLE)))
                .thenWaitUntil(() -> held.assertBetween(MIDDLE + 5, MIDDLE + 9, "out of its patch"))
                .thenSucceed();
    }

    /** Its lane is 3 blocks high, so it is low, and too narrow for a turn. It runs back so. */
    public static void aDuckedTyrannosaurusRunsStraightBackUnderItsLowRoof(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        for (BlockPos pos :
                BlockPos.betweenClosed(
                        new BlockPos(3, FLOOR_Y, MIDDLE - 2),
                        new BlockPos(17, FLOOR_Y + 5, MIDDLE + 2))) {
            boolean isInLane = pos.getX() > 3 && pos.getX() < 17;
            isInLane &= Math.abs(pos.getZ() - MIDDLE) <= 1 && pos.getY() < FLOOR_Y + 3;
            helper.setBlock(pos, isInLane ? Blocks.AIR : Blocks.STONE);
        }
        Vec3 place = new Vec3(12.5, FLOOR_Y, MIDDLE + 0.5);
        Held held = new Held(helper, EntityInit.TYRANNOSAURUS_REX.get(), place);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenIdle(STAND_TICKS)
                .thenExecute(() -> held.wantTo(new Vec3(MIDDLE + 0.5, FLOOR_Y, 2.5)))
                .thenWaitUntil(
                        () -> helper.assertTrue(held.relative().x < 10, "it does not run back"))
                .thenExecute(() -> {
                    held.assertRungSeen(StuckRung.FREE_WAY);
                    helper.assertTrue(held.animal.isCrouching(), "it is not low");
                })
                .thenSucceed();
    }

    /**
     * The animal is led away from its run and set free in another place. It stays there: the way
     * from there to the end of the old run was never tested.
     */
    public static void aLeadEndsTheRunOfAStuckAnimal(GameTestHelper helper) {
        GameTestSequence sequence = helper.startSequence();
        Held held = addRunToTheEast(helper, sequence);
        Vec3 other = new Vec3(8.5, FLOOR_Y, 5.5);
        Mob holder = helper.spawnWithNoFreeWill(EntityTypes.PIG, new BlockPos(6, FLOOR_Y, 5));
        Vec3[] free = new Vec3[1];
        sequence.thenExecute(
                        () -> {
                            held.animal.setLeashedTo(holder, true);
                            held.stopWanting();
                            held.animal.snapTo(helper.absoluteVec(other));
                        })
                .thenExecuteAfter(
                        10,
                        () -> {
                            helper.assertTrue(held.animal.isLeashed(), "it is on no lead");
                            held.animal.removeLeash();
                            held.stopWanting();
                            free[0] = held.relative();
                        })
                .thenExecuteFor(60, () -> held.assertNear(free[0], 1))
                .thenSucceed();
    }

    /**
     * The new goal lies in a lane to the west, away from the run, and that lane opens only now. The
     * animal comes back to the middle within 40 ticks.
     */
    public static void aNewGoalEndsTheRunOfAStuckAnimal(GameTestHelper helper) {
        GameTestSequence sequence = helper.startSequence();
        Held held = addRunToTheEast(helper, sequence);
        Vec3[] turn = new Vec3[1];
        boolean[] isBack = new boolean[1];
        sequence.thenExecute(
                        () -> {
                            turn[0] = held.relative();
                            // No animal goes backward along a path that ends short of its goal.
                            fill(helper, MIDDLE - 8, MIDDLE - 1, MIDDLE, MIDDLE, Blocks.AIR);
                            held.wantTo(new Vec3(MIDDLE - 7.5, FLOOR_Y, MIDDLE + 0.5));
                        })
                .thenExecuteFor(
                        40,
                        () -> {
                            isBack[0] |= held.relative().x < MIDDLE + 1;
                            if (!isBack[0]) {
                                held.assertBetween(MIDDLE, turn[0].x + 1, "back from its run");
                            }
                        })
                .thenExecute(() -> helper.assertTrue(isBack[0], "it is not back in the middle"))
                .thenSucceed();
    }

    /**
     * A Velociraptor in a lane of 8 blocks to the east, with its goal behind the wall in the north.
     * The sequence goes on when its run has begun.
     */
    private static Held addRunToTheEast(GameTestHelper helper, GameTestSequence sequence) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        placeLanes(helper, Direction.EAST);
        Held held = new Held(helper, EntityInit.VELOCIRAPTOR.get());
        ChunkLoadWatch.guard(helper);
        sequence.thenIdle(STAND_TICKS)
                .thenExecute(() -> held.wantTo(new Vec3(MIDDLE + 0.5, FLOOR_Y, MIDDLE - 6.5)))
                .thenWaitUntil(() -> {
                    held.assertRung(StuckRung.FREE_WAY, "it does not come to the second rung");
                    held.assertBetween(MIDDLE + 1, MIDDLE + 9, "on its way");
                });
        return held;
    }

    /** After the run it asks its way from there, and comes to its goal. */
    public static void aWalkWithNoWalkTargetGoesOnAfterItsFreeRun(GameTestHelper helper) {
        GameTestSequence sequence = helper.startSequence();
        Held held = addRunWithNoWalkTarget(helper, sequence);
        sequence.thenWaitUntil(() -> held.assertBetween(19, 22, "at its goal")).thenSucceed();
    }

    /** Whoever sent it stops the walk on the run: the animal stands, and goes on to no goal. */
    public static void aStopEndsTheRunOfAWalkWithNoWalkTarget(GameTestHelper helper) {
        GameTestSequence sequence = helper.startSequence();
        Held held = addRunWithNoWalkTarget(helper, sequence);
        Vec3[] stopped = new Vec3[1];
        sequence.thenExecute(() -> held.animal.getNavigation().stop())
                .thenExecuteAfter(BRAKE_TICKS, () -> stopped[0] = held.relative())
                .thenExecuteFor(60, () -> held.assertNear(stopped[0], 1))
                .thenSucceed();
    }

    /**
     * A Velociraptor on open ground gets only a path to the east, and no walk target. Something
     * holds it until its second try begins, which is a free run and takes the path away. The
     * sequence goes on in that tick.
     */
    private static Held addRunWithNoWalkTarget(GameTestHelper helper, GameTestSequence sequence) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        Held held = new Held(helper, EntityInit.VELOCIRAPTOR.get());
        Vec3 place = held.animal.position();
        boolean[] isFree = new boolean[1];
        helper.onEachTick(() -> {
            if (!isFree[0]) {
                held.animal.setPos(place);
            }
        });
        ChunkLoadWatch.guard(helper);
        sequence.thenIdle(STAND_TICKS)
                .thenExecute(() -> {
                    BlockPos goal = helper.absolutePos(new BlockPos(20, FLOOR_Y, MIDDLE));
                    Path path = held.animal.getNavigation().createPath(goal, 0);
                    helper.assertTrue(path != null && path.canReach(), "no way over open ground");
                    held.animal.getNavigation().moveTo(path, 1);
                })
                .thenWaitUntil(() -> held.assertRung(StuckRung.FREE_WAY, "it makes no free run"))
                .thenExecute(() -> isFree[0] = true);
        return held;
    }

    /** Solid rock with lanes in it, each 8 blocks long and 1 wide, that meet in the middle. */
    private static void placeLanes(GameTestHelper helper, Direction... lanes) {
        fill(helper, MIDDLE - 9, MIDDLE + 9, MIDDLE - 1, MIDDLE + 9, Blocks.STONE);
        BlockPos middle = new BlockPos(MIDDLE, FLOOR_Y, MIDDLE);
        for (Direction lane : lanes) {
            for (int step = 0; step <= 8; step++) {
                BlockPos foot = middle.relative(lane, step);
                fill(helper, foot.getX(), foot.getX(), foot.getZ(), foot.getZ(), Blocks.AIR);
            }
        }
    }

    // The last rung.

    /**
     * A Dilophosaurus in a hole 1.5 blocks deep: it steps up 1 block and does not jump. The snap
     * sets it on the edge, and from there it walks to its goal.
     */
    public static void aStuckAnimalReachesTheSnapRungAndContinues(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        List<AABB> solids = new ArrayList<>();
        for (BlockPos pos :
                BlockPos.betweenClosed(
                        new BlockPos(MIDDLE - 1, FLOOR_Y, MIDDLE - 1),
                        new BlockPos(MIDDLE + 1, FLOOR_Y, MIDDLE + 1))) {
            if (pos.getX() != MIDDLE || pos.getZ() != MIDDLE) {
                helper.setBlock(pos, Blocks.STONE);
                helper.setBlock(pos.above(), Blocks.SMOOTH_STONE_SLAB);
                solids.add(new AABB(pos).expandTowards(0, 0.5, 0));
            }
        }
        Held held = new Held(helper, EntityInit.DILOPHOSAURUS.get());
        WalkVerdict verdict = WalkVerdict.of(helper, solids);
        BlockPos goal = new BlockPos(20, FLOOR_Y, MIDDLE);
        ChunkLoadWatch.guard(helper);
        verdict.allowOneLongStep(held.animal);
        verdict.watch(held.animal);
        helper.startSequence()
                .thenIdle(STAND_TICKS)
                .thenExecute(() -> {
                    held.wantTo(Vec3.atBottomCenterOf(goal));
                    held.walksByPaths();
                })
                .thenWaitUntil(() -> held.assertRung(StuckRung.SNAP, "it is not set free"))
                .thenExecute(() -> {
                    held.assertRungSeen(StuckRung.NEW_PATH);
                    held.assertRungSeen(StuckRung.FREE_WAY);
                    helper.assertTrue(
                            held.relative().y > FLOOR_Y + 1.4,
                            "it is still in the hole, at " + held.relative());
                })
                .thenWaitUntil(() -> held.assertBetween(19, 22, "at its goal"))
                .thenExecute(() -> {
                    helper.assertValueEqual(verdict.longSteps(held.animal), 1, "its long steps");
                    helper.assertTrue(
                            verdict.walkedBlocks(held.animal) > 5,
                            "it walked only " + verdict.walkedBlocks(held.animal));
                    held.assertRung(StuckRung.NONE, "it is free");
                })
                .thenSucceed();
    }

    /**
     * The hole of the test before, with one low side. A Triceratops stands there, so the snap does
     * not set the Dilophosaurus into it, and its order ends. When the other one is gone, the snap
     * of the next order does.
     */
    public static void aSnapSetsNoAnimalIntoAnotherOne(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        fill(helper, MIDDLE - 1, MIDDLE + 1, MIDDLE - 1, MIDDLE + 1, Blocks.STONE);
        fill(helper, MIDDLE, MIDDLE, MIDDLE, MIDDLE, Blocks.AIR);
        for (int z = MIDDLE - 1; z <= MIDDLE + 1; z++) {
            helper.setBlock(new BlockPos(MIDDLE + 1, FLOOR_Y + 1, z), Blocks.SMOOTH_STONE_SLAB);
            helper.setBlock(new BlockPos(MIDDLE + 1, FLOOR_Y + 2, z), Blocks.AIR);
        }
        BlockPos lowSide = new BlockPos(MIDDLE + 1, FLOOR_Y + 2, MIDDLE);
        Dinosaur other = GrowthGameTests.spawn(helper, EntityInit.TRICERATOPS.get(), lowSide, 1);
        other.setPos(other.position().subtract(0, 0.5, 0));
        Held held = new Held(helper, EntityInit.DILOPHOSAURUS.get());
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenIdle(STAND_TICKS)
                .thenExecute(() -> {
                    held.wantTo(new Vec3(20.5, FLOOR_Y, MIDDLE + 0.5));
                    held.walksByPaths();
                })
                .thenWaitUntil(() -> held.assertRung(StuckRung.SNAP, "it is not at the last rung"))
                .thenExecuteFor(
                        5,
                        () ->
                                helper.assertTrue(
                                        held.relative().y < FLOOR_Y + 1,
                                        "it stands in the other one, at " + held.relative()))
                .thenExecute(() -> {
                    other.discard();
                    held.wantTo(new Vec3(20.5, FLOOR_Y, MIDDLE + 0.5));
                })
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                held.relative().y > FLOOR_Y + 1.4,
                                "it is still in the hole, at " + held.relative()))
                .thenSucceed();
    }

    /**
     * Each species near a fence from one side of the arena to the other, with its goal behind it.
     * It stands at four headings, near the fence and a block from it. Its path ends short, and
     * nothing holds it: so it walks or stands until "no way", and nothing sets it anywhere.
     */
    public static void noAnimalAtALongFenceIsSetAnywhere(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        int fenceX = 16;
        fill(helper, fenceX, fenceX, 1, 22, Blocks.OAK_FENCE);
        GameTestSequence sequence = helper.startSequence();
        for (EntityType<? extends Dinosaur> type :
                List.of(
                        EntityInit.VELOCIRAPTOR.get(),
                        EntityInit.GALLIMIMUS.get(),
                        EntityInit.DILOPHOSAURUS.get(),
                        EntityInit.TYRANNOSAURUS_REX.get(),
                        EntityInit.PARASAUROLOPHUS.get(),
                        EntityInit.TRICERATOPS.get(),
                        EntityInit.BRACHIOSAURUS.get())) {
            for (int turn = 0; turn < 4; turn++) {
                double room = turn % 2 == 0 ? 0.25 : 1;
                float yaw = EAST + 30 * turn;
                Held[] held = new Held[1];
                Vec3[] last = new Vec3[1];
                double[] longest = new double[1];
                sequence.thenExecute(
                                () -> {
                                    Dinosaur animal =
                                            LandPathGameTests.walker(
                                                    helper, type, LandPathGameTests.START, 1);
                                    // The sides of a fence begin 6 pixels into its block.
                                    double x = fenceX + 0.375 - room - animal.getBbWidth() / 2;
                                    held[0] =
                                            new Held(
                                                    helper,
                                                    animal,
                                                    new Vec3(x, FLOOR_Y, MIDDLE + 0.5));
                                    WalkScenes.face(animal, yaw);
                                })
                        .thenIdle(STAND_TICKS)
                        .thenExecute(() -> {
                            BlockPos goal = new BlockPos(fenceX + 4, FLOOR_Y, MIDDLE);
                            held[0].wantTo(Vec3.atBottomCenterOf(goal));
                            held[0].takePath();
                            last[0] = held[0].relative();
                        })
                        .thenWaitUntil(() -> {
                            Vec3 at = held[0].relative();
                            double step = at.subtract(last[0]).horizontalDistance();
                            last[0] = at;
                            longest[0] = Math.max(longest[0], step);
                            helper.assertTrue(
                                    held[0].order().answer() == Answer.NO_WAY, "its order goes on");
                        })
                        .thenExecute(() -> {
                            // A snap goes to the middle of a block, mostly 0.5 to 1 block away.
                            // Its own longest step can be one backward: the Brachiosaurus walks
                            // 0.065 blocks in a tick, and goes backward 0.105.
                            double ownStep =
                                    Math.max(
                                            held[0].animal.walkBlocksPerTick(),
                                            held[0].animal.ownMoveControl().backPace());
                            helper.assertTrue(
                                    longest[0] < 1.5 * ownStep,
                                    type.toShortString()
                                            + " at yaw "
                                            + yaw
                                            + " was set "
                                            + longest[0]
                                            + " blocks away");
                            held[0].animal.discard();
                        })
                        .thenIdle(2);
            }
        }
        ChunkLoadWatch.guard(helper);
        sequence.thenSucceed();
    }

    /**
     * A Velociraptor in the open does not get on along a whole path. With nothing beside it that is
     * a corner of a block, and it is set free. With a Triceratops in its way it is set nowhere.
     */
    public static void anAnimalBehindAnotherOneIsSetNowhere(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        GameTestSequence sequence = helper.startSequence();
        for (boolean isAnotherInWay : new boolean[] {false, true}) {
            addHeldEpisode(helper, sequence, isAnotherInWay);
        }
        ChunkLoadWatch.guard(helper);
        sequence.thenSucceed();
    }

    /** Holds an animal at the corner of a block until its order ends, or until it is set away. */
    private static void addHeldEpisode(
            GameTestHelper helper, GameTestSequence sequence, boolean isAnotherInWay) {
        Vec3 place = new Vec3(MIDDLE, FLOOR_Y, MIDDLE);
        Held[] held = new Held[1];
        Dinosaur[] other = new Dinosaur[1];
        Vec3[] otherPlace = new Vec3[1];
        boolean[] isSet = new boolean[1];
        sequence.thenExecute(
                        () -> {
                            held[0] = new Held(helper, EntityInit.VELOCIRAPTOR.get(), place);
                            if (isAnotherInWay) {
                                other[0] =
                                        GrowthGameTests.spawn(
                                                helper,
                                                EntityInit.TRICERATOPS.get(),
                                                new BlockPos(MIDDLE + 3, FLOOR_Y, MIDDLE),
                                                1);
                                double blocks =
                                        (held[0].animal.bodyBoxInWorld().getXsize()
                                                        + other[0].bodyBoxInWorld().getXsize())
                                                / 2;
                                otherPlace[0] = helper.absoluteVec(place.add(blocks, 0, 0));
                                other[0].setPos(otherPlace[0]);
                            }
                        })
                .thenIdle(STAND_TICKS)
                .thenExecute(() -> {
                    held[0].animal.setPos(helper.absoluteVec(place));
                    held[0].wantTo(new Vec3(20.5, FLOOR_Y, MIDDLE + 0.5));
                    held[0].walksByPaths();
                })
                .thenWaitUntil(() -> {
                    // Vanilla's pushes do not hold a body for so long.
                    double blocks = held[0].relative().subtract(place).horizontalDistance();
                    isSet[0] |= blocks > 0.4;
                    held[0].animal.setPos(helper.absoluteVec(place));
                    if (isAnotherInWay) {
                        other[0].setPos(otherPlace[0]);
                    }
                    helper.assertTrue(
                            isSet[0] || held[0].order().answer() == Answer.NO_WAY,
                            "its order goes on");
                })
                .thenExecute(() -> {
                    helper.assertValueEqual(
                            isSet[0], !isAnotherInWay, "whether it is set to another place");
                    held[0].animal.discard();
                    if (isAnotherInWay) {
                        other[0].discard();
                    }
                })
                .thenIdle(2);
    }

    /**
     * A young Velociraptor is pressed to the inside of its pen, with its middle in the column of
     * the fence. A post stands in the middle of the pen, so the only free top in reach lies
     * outside. The same in a pen of walls, and in one with a closed gate.
     */
    public static void aStuckRaptorWithFreeSpotsOnlyOutsideItsFenceStaysInside(
            GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        GameTestSequence sequence = helper.startSequence();
        for (Pen pen : Pen.values()) {
            Held[] held = new Held[1];
            sequence.thenExecute(
                            () -> {
                                pen.place(helper);
                                placePost(helper);
                                held[0] = pen.presses(helper);
                            })
                    .thenIdle(STAND_TICKS)
                    .thenExecute(() -> held[0].wantToEast(8))
                    .thenWaitUntil(() -> {
                        held[0].assertInside(pen);
                        held[0].assertRung(StuckRung.SNAP, "it does not come to the last rung");
                    })
                    .thenExecuteFor(20, () -> held[0].assertInside(pen))
                    .thenExecute(() -> held[0].animal.discard())
                    .thenIdle(2);
        }
        ChunkLoadWatch.guard(helper);
        sequence.thenSucceed();
    }

    /** The same pens with no post: the middle of the pen is free. Only the snap sets it there. */
    public static void withOneFreeSpotInsideItGoesThere(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        Vec3 middle = new Vec3(MIDDLE + 0.5, FLOOR_Y, MIDDLE + 0.5);
        GameTestSequence sequence = helper.startSequence();
        for (Pen pen : Pen.values()) {
            Held[] held = new Held[1];
            sequence.thenExecute(
                            () -> {
                                pen.place(helper);
                                held[0] = pen.presses(helper);
                            })
                    .thenIdle(STAND_TICKS)
                    .thenExecute(() -> held[0].wantToEast(8))
                    .thenWaitUntil(() -> {
                        held[0].assertInside(pen);
                        held[0].assertRung(StuckRung.SNAP, "it does not come to the last rung");
                    })
                    .thenExecute(() -> {
                        double blocks = held[0].relative().distanceTo(middle);
                        helper.assertTrue(
                                blocks < TOLERANCE, pen + ": it is " + blocks + " from the spot");
                        held[0].animal.discard();
                    })
                    .thenIdle(2);
        }
        ChunkLoadWatch.guard(helper);
        sequence.thenSucceed();
    }

    /**
     * A pen 2 blocks wide between fences. The body of each of the two animals reaches over the
     * block onto whose middle it is set, into the column of a fence.
     */
    public static void aWideAnimalBetweenTwoFencesIsSetOnTheMiddleOfABlock(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        for (BlockPos pos :
                BlockPos.betweenClosed(
                        new BlockPos(MIDDLE - 2, FLOOR_Y, MIDDLE - 2),
                        new BlockPos(MIDDLE + 1, FLOOR_Y + 1, MIDDLE + 1))) {
            boolean isInside =
                    Math.abs(pos.getX() + 0.5 - MIDDLE) < 1
                            && Math.abs(pos.getZ() + 0.5 - MIDDLE) < 1;
            if (!isInside) {
                helper.setBlock(pos, Blocks.OAK_FENCE);
            }
        }
        GameTestSequence sequence = helper.startSequence();
        for (EntityType<? extends Dinosaur> type :
                List.of(EntityInit.TRICERATOPS.get(), EntityInit.TYRANNOSAURUS_REX.get())) {
            Held[] held = new Held[1];
            sequence.thenExecute(() ->
                            held[0] =
                                    new Held(
                                            helper,
                                            type,
                                            new Vec3(MIDDLE + 0.2, FLOOR_Y, MIDDLE + 0.2)))
                    .thenIdle(STAND_TICKS)
                    .thenExecute(() -> held[0].wantToEast(8))
                    .thenWaitUntil(() ->
                            held[0].assertRung(StuckRung.SNAP, "it does not come to the last rung"))
                    .thenExecute(() -> {
                        Vec3 at = held[0].relative();
                        helper.assertTrue(
                                Math.abs(Math.abs(at.x - MIDDLE) - 0.5) < TOLERANCE
                                        && Math.abs(Math.abs(at.z - MIDDLE) - 0.5) < TOLERANCE,
                                type + " is not on the middle of a block, but at " + at);
                        held[0].animal.discard();
                    })
                    .thenIdle(2);
        }
        ChunkLoadWatch.guard(helper);
        sequence.thenSucceed();
    }

    /**
     * The lowest wire is 0.25 blocks up. A hatchling and a young animal at 0.11 of the adult size
     * fit under it.
     */
    public static void noSnapSetsASmallRaptorOutsideALowSecurityFence(GameTestHelper helper) {
        staysInAnElectricPen(helper, BlockInit.LOW_SECURITY_ELECTRIC_FENCE_POST.get(), 0.11, 0.2);
    }

    /** The lowest wire is 0.5 blocks up. The larger one is at 0.24 of the adult size. */
    public static void noSnapSetsASmallRaptorOutsideAHighSecurityFence(GameTestHelper helper) {
        staysInAnElectricPen(helper, BlockInit.HIGH_SECURITY_ELECTRIC_FENCE_POST.get(), 0.24, 0.45);
    }

    /**
     * A pen of 4 posts with a wire block between two of them, first with no power and then with it.
     * One animal stands at the wire in the east and one at that in the south. The middle of the pen
     * is full, so each free way and the only free tops in reach lie outside, under the wire. None
     * of the three rungs may take an animal there. A wire with power pushes the animal away, so the
     * test then holds both at their places until the last rung of both has run.
     */
    private static void staysInAnElectricPen(
            GameTestHelper helper, Block post, double sizeRatio, double wireBlocks) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        BlockPos first = new BlockPos(MIDDLE - 1, FLOOR_Y, MIDDLE - 1);
        placeWires(
                helper, post, first, first.east(2), first.offset(2, 0, 2), first.south(2), first);
        placePost(helper);
        GameTestSequence sequence = helper.startSequence();
        for (boolean isPowered : new boolean[] {false, true}) {
            List<Held> young = new ArrayList<>();
            sequence.thenExecute(
                            () -> {
                                if (isPowered) {
                                    helper.setBlock(
                                            first.west(), BlockInit.CREATIVE_GENERATOR.get());
                                }
                            })
                    .thenIdle(20)
                    .thenExecute(() -> {
                        helper.assertBlockPresent(
                                BlockInit.ELECTRIC_FENCE.get(), first.offset(2, 0, 1));
                        helper.assertBlockPresent(
                                BlockInit.ELECTRIC_FENCE.get(), first.offset(1, 0, 2));
                        helper.assertValueEqual(
                                helper.getBlockState(first)
                                        .getValue(ElectricFencePostBlock.POWERED_PROPERTY),
                                isPowered,
                                "the power of the fence");
                        young.add(atWire(helper, 0.08, wireBlocks, true));
                        young.add(atWire(helper, sizeRatio, wireBlocks, false));
                        keepBetweenWires(helper, young, isPowered);
                    })
                    .thenWaitUntil(() -> young.forEach(held -> held.assertRungSeen(StuckRung.SNAP)))
                    // The snap can ask for a path too.
                    .thenIdle(60)
                    .thenExecute(() -> young.forEach(held -> held.animal.discard()))
                    .thenIdle(2);
        }
        ChunkLoadWatch.guard(helper);
        sequence.thenSucceed();
    }

    /**
     * Fails in the first tick in which one of the animals is outside.
     *
     * @param isHeld whether they are set back in each tick until all had the last rung
     */
    private static void keepBetweenWires(GameTestHelper helper, List<Held> young, boolean isHeld) {
        List<Vec3> places = young.stream().map(held -> held.animal.position()).toList();
        helper.onEachTick(() -> {
            boolean isOver = young.stream().allMatch(held -> held.seen.contains(StuckRung.SNAP));
            for (int i = 0; i < young.size(); i++) {
                Dinosaur animal = young.get(i).animal;
                if (animal.isAlive()) {
                    young.get(i).assertBetweenWires();
                    if (isHeld && !isOver) {
                        animal.setPos(places.get(i));
                    }
                }
            }
        });
    }

    /** A young Velociraptor beside the wire in the east or in the south, that nothing hurts. */
    private static Held atWire(
            GameTestHelper helper, double sizeRatio, double wireBlocks, boolean isEast) {
        double infant = NublarConfig.species().infantFraction();
        double fraction = (sizeRatio - 0.08) / (0.32 - 0.08) * infant;
        Dinosaur young =
                LandPathGameTests.walker(
                        helper, EntityInit.VELOCIRAPTOR.get(), LandPathGameTests.START, fraction);
        young.setInvulnerable(true);
        helper.assertTrue(
                young.getBbHeight() < wireBlocks,
                "its body is too high for the wire: " + young.getBbHeight());
        double side = MIDDLE + 1.5 - 0.06 - young.getBbWidth() / 2;
        double middle = MIDDLE + 0.5;
        Vec3 place = isEast ? new Vec3(side, FLOOR_Y, middle) : new Vec3(middle, FLOOR_Y, side);
        Held held = new Held(helper, young, place);
        held.wantTo(place.add(isEast ? 8 : 0, 0, isEast ? 0 : 8));
        return held;
    }

    /** Sets posts and strings the wires from each to the next, as a player does. */
    private static void placeWires(GameTestHelper helper, Block postBlock, BlockPos... posts) {
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        player.setItemInHand(
                InteractionHand.MAIN_HAND, new ItemStack(ItemInit.WIRE_SPOOL.get(), 64));
        for (BlockPos post : posts) {
            if (!helper.getBlockState(post).is(postBlock)) {
                helper.setBlock(post, postBlock);
            }
            BlockPos place = helper.absolutePos(post);
            BlockHitResult hit =
                    new BlockHitResult(Vec3.atCenterOf(place), Direction.NORTH, place, false);
            helper.getLevel()
                    .getBlockState(place)
                    .useItemOn(
                            player.getMainHandItem(),
                            helper.getLevel(),
                            player,
                            InteractionHand.MAIN_HAND,
                            hit);
        }
    }

    /** A pen of one free block, two parts high, so that a Velociraptor does not jump out. */
    private enum Pen {
        FENCE(Blocks.OAK_FENCE, Blocks.OAK_FENCE, 0.125),
        WALL(Blocks.COBBLESTONE_WALL, Blocks.COBBLESTONE_WALL, 0.1875),
        CLOSED_GATE(Blocks.OAK_FENCE, Blocks.OAK_FENCE_GATE, 0.125);

        private final Block sides;
        private final Block east;

        /** Half the thickness of the eastern side. */
        private final double halfThickness;

        Pen(Block sides, Block east, double halfThickness) {
            this.sides = sides;
            this.east = east;
            this.halfThickness = halfThickness;
        }

        void place(GameTestHelper helper) {
            BlockState gate =
                    this.east
                            .defaultBlockState()
                            .trySetValue(FenceGateBlock.FACING, Direction.EAST);
            for (BlockPos pos :
                    BlockPos.betweenClosed(
                            new BlockPos(MIDDLE - 1, FLOOR_Y, MIDDLE - 1),
                            new BlockPos(MIDDLE + 1, FLOOR_Y + 1, MIDDLE + 1))) {
                boolean isEast = pos.getX() == MIDDLE + 1 && pos.getZ() == MIDDLE;
                boolean isMiddle = pos.getX() == MIDDLE && pos.getZ() == MIDDLE;
                if (!isMiddle) {
                    helper.setBlock(pos, isEast ? gate : this.sides.defaultBlockState());
                }
            }
        }

        /** The x at which the inside of the eastern side begins. */
        private double sideX() {
            return MIDDLE + 1.5 - this.halfThickness;
        }

        /** Makes a young Velociraptor that touches the eastern side. */
        Held presses(GameTestHelper helper) {
            EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
            Dinosaur young =
                    LandPathGameTests.walker(
                            helper, type, new BlockPos(MIDDLE, FLOOR_Y, MIDDLE), 0);
            double x = this.sideX() - young.getBbWidth() / 2 - 0.005;
            helper.assertTrue(
                    MIDDLE + 2.5 - x <= 1.5, "the free top outside is not in reach from x " + x);
            return new Held(helper, young, new Vec3(x, FLOOR_Y, MIDDLE + 0.5));
        }
    }

    /** Rods join to no fence and no wall. */
    private static void placePost(GameTestHelper helper) {
        BlockPos middle = new BlockPos(MIDDLE, FLOOR_Y, MIDDLE);
        for (int up = 0; up < WALL_BLOCKS; up++) {
            helper.setBlock(middle.above(up), Blocks.END_ROD);
        }
    }

    /** Sets walls of 3 blocks on the columns and the rows, the last ones too. */
    private static void fill(
            GameTestHelper helper, int firstX, int lastX, int firstZ, int lastZ, Block block) {
        for (BlockPos pos :
                BlockPos.betweenClosed(
                        new BlockPos(firstX, FLOOR_Y, firstZ),
                        new BlockPos(lastX, FLOOR_Y + WALL_BLOCKS - 1, lastZ))) {
            helper.setBlock(pos, block);
        }
    }

    /** One animal with no behaviours that wants to get somewhere, and the rungs that it was on. */
    private static final class Held {
        final Dinosaur animal;
        final DinoMoveControl control;
        private final GameTestHelper helper;
        private final Set<StuckRung> seen = EnumSet.noneOf(StuckRung.class);
        private long wishTick;

        /** An adult in the middle of the arena. */
        Held(GameTestHelper helper, EntityType<? extends Dinosaur> type) {
            this(helper, type, new Vec3(MIDDLE + 0.5, FLOOR_Y, MIDDLE + 0.5));
        }

        Held(GameTestHelper helper, EntityType<? extends Dinosaur> type, Vec3 place) {
            this(helper, LandPathGameTests.walker(helper, type, LandPathGameTests.START, 1), place);
        }

        /** Looks to the east, and has not ticked yet: a dinosaur eases each later turn. */
        Held(GameTestHelper helper, Dinosaur animal, Vec3 place) {
            this.helper = helper;
            this.animal = animal;
            this.control = animal.ownMoveControl();
            Vec3 at = helper.absoluteVec(place);
            animal.snapTo(at.x, at.y, at.z, EAST, 0F);
            animal.setYBodyRot(EAST);
            animal.setYHeadRot(EAST);
            helper.onEachTick(() -> {
                if (animal.isAlive()) {
                    this.seen.add(this.control.stuckRung());
                }
            });
        }

        // What the test tells it.

        /** Gives it a walk target. It has no behaviour that walks there or drops it. */
        void wantTo(Vec3 place) {
            this.wantTo(place, 1);
        }

        void wantTo(Vec3 place, float speedModifier) {
            this.wishTick = this.helper.getTick();
            BlockPos goal = BlockPos.containing(this.helper.absoluteVec(place));
            BrainUtil.setMemory(
                    this.animal,
                    MemoryModuleType.WALK_TARGET,
                    new WalkTarget(goal, speedModifier, 0));
        }

        /** Moves its goal; the time of its wish stays. */
        void wantAgainAt(Vec3 place) {
            BlockPos goal = BlockPos.containing(this.helper.absoluteVec(place));
            BrainUtil.setMemory(
                    this.animal, MemoryModuleType.WALK_TARGET, new WalkTarget(goal, 1F, 0));
        }

        /** Sets off on one path to its target, and asks for no other one. */
        void takePath() {
            WalkTarget walk = BrainUtil.getMemory(this.animal, MemoryModuleType.WALK_TARGET);
            BlockPos goal = walk.getTarget().currentBlockPosition();
            this.animal.getNavigation().moveTo(this.animal.getNavigation().createPath(goal, 0), 1);
        }

        /** Sets a new walk target to the goal that it has. */
        void wantAgain() {
            BlockPos goal =
                    BrainUtil.getMemory(this.animal, MemoryModuleType.WALK_TARGET)
                            .getTarget()
                            .currentBlockPosition();
            BrainUtil.setMemory(
                    this.animal, MemoryModuleType.WALK_TARGET, new WalkTarget(goal, 1F, 0));
        }

        /** Ends its walk, as the walk behaviour does near its target. */
        void stopWanting() {
            this.animal.getNavigation().stop();
            BrainUtil.clearMemory(this.animal, MemoryModuleType.WALK_TARGET);
        }

        void wantToEast(double blocks) {
            this.wantTo(this.relative().add(blocks, 0, 0));
        }

        /**
         * Walks to its target by paths, and asks for a new one when the last one ended, as long as
         * it has the target.
         */
        void walksByPaths() {
            WalkTarget walk = BrainUtil.getMemory(this.animal, MemoryModuleType.WALK_TARGET);
            BlockPos goal = walk.getTarget().currentBlockPosition();
            this.helper.onEachTick(() -> {
                if (this.animal.isAlive()
                        && BrainUtil.hasMemory(this.animal, MemoryModuleType.WALK_TARGET)
                        && this.animal.getNavigation().isDone()
                        && this.animal.onGround()) {
                    Path path = this.animal.getNavigation().createPath(goal, 0);
                    this.animal.getNavigation().moveTo(path, 1);
                }
            });
        }

        /** Sets blocks round the body, one block wider than it at most, and as high as it. */
        void placeCage(Block block) {
            int columns = Mth.ceil(this.animal.getBbWidth());
            int first = MIDDLE - (columns - 1) / 2;
            int last = first + columns - 1;
            if (columns == 2) {
                // An even cage has its middle between two blocks.
                Vec3 at = this.helper.absoluteVec(new Vec3(first + 1, FLOOR_Y, first + 1));
                this.animal.snapTo(at);
            }
            for (BlockPos pos :
                    BlockPos.betweenClosed(
                            new BlockPos(first - 1, FLOOR_Y, first - 1),
                            new BlockPos(
                                    last + 1,
                                    FLOOR_Y + Mth.ceil(this.animal.getBbHeight()),
                                    last + 1))) {
                boolean isInside =
                        pos.getX() >= first
                                && pos.getX() <= last
                                && pos.getZ() >= first
                                && pos.getZ() <= last;
                if (!isInside) {
                    this.helper.setBlock(pos, block);
                }
            }
        }

        // What it did.

        Vec3 relative() {
            return LandPathGameTests.relative(this.helper, this.animal);
        }

        long ticksSinceWish() {
            return this.helper.getTick() - this.wishTick;
        }

        OrderProgress order() {
            return this.animal.orderProgress();
        }

        void assertWantsNothing() {
            this.helper.assertFalse(
                    BrainUtil.hasMemory(this.animal, MemoryModuleType.WALK_TARGET),
                    "it still has a walk target");
            this.helper.assertTrue(this.animal.getNavigation().isDone(), "it still has a path");
        }

        void assertRung(StuckRung rung, String why) {
            this.helper.assertValueEqual(this.control.stuckRung(), rung, why + ": its rung");
        }

        void assertRungSeen(StuckRung rung) {
            this.helper.assertTrue(this.seen.contains(rung), "it was never on the rung " + rung);
        }

        /** It got the rung of this tick 100 ticks after its wish. */
        void assertStuckInTime() {
            long ticks = this.ticksSinceWish();
            this.helper.assertTrue(
                    ticks >= WINDOW_TICKS && ticks <= WINDOW_TICKS + LATE_TICKS,
                    "it was stuck after " + ticks + " ticks");
        }

        void assertBetween(double fromX, double toX, String where) {
            double x = this.relative().x;
            this.helper.assertTrue(x >= fromX && x <= toX, "it is not " + where + ", x " + x);
        }

        /** It is on the inner side of the wires, which hang in the middle of their blocks. */
        void assertBetweenWires() {
            Vec3 at = this.relative();
            boolean isInside =
                    Math.abs(at.x - MIDDLE - 0.5) < 1 && Math.abs(at.z - MIDDLE - 0.5) < 1;
            this.helper.assertTrue(isInside, "it is outside its pen, at " + at);
        }

        void assertNear(Vec3 place, double blocks) {
            Vec3 at = this.relative();
            this.helper.assertTrue(at.distanceTo(place) < blocks, "it went on to " + at);
        }

        /** Its body is on the inner side of the eastern side and of the three others. */
        void assertInside(Pen pen) {
            Vec3 at = this.relative();
            double half = this.animal.getBbWidth() / 2;
            this.helper.assertTrue(
                    at.x + half <= pen.sideX() + TOLERANCE
                            && at.x > MIDDLE - 0.5
                            && Math.abs(at.z - MIDDLE - 0.5) < 1
                            && at.y < FLOOR_Y + 1,
                    pen + ": it left its pen, it is at " + at);
        }
    }
}
