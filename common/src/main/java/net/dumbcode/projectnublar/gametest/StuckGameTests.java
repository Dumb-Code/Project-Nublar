package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import net.dumbcode.projectnublar.block.ElectricFencePostBlock;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.GroupManager;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.HerdMoveControl;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.HerdMoveControl.StuckRung;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.JoinGroup;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.dumbcode.projectnublar.util.DinoAnimationUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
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

    /** The counted ticks after which an animal is stuck, and the ones of each rung. */
    private static final int WINDOW_TICKS = 60;

    /** The detector looks every second tick, and the test sees the rung a tick later. */
    private static final int LATE_TICKS = 4;

    /** The window of the detector began when the animal came, and it stood for some ticks first. */
    private static final int EARLY_TICKS = STAND_TICKS + 2;

    private static final int WALL_BLOCKS = 3;
    private static final float EAST = -90;
    private static final double TOLERANCE = 1.0E-3;

    private StuckGameTests() {
        throw new AssertionError("No StuckGameTests instances");
    }

    // The detector.

    /**
     * Each species in a cage of glass, with its goal outside. A slow one has a longer window
     * ({@link Held#assertStuckInTime}).
     */
    public static void anAnimalHeldForSixtyTicksStartsTheLadder(GameTestHelper helper) {
        HerdGameTests.removeLeftoverDinosaurs(helper);
        GameTestSequence sequence = helper.startSequence();
        for (EntityType<? extends Dinosaur> type :
                List.of(
                        EntityInit.VELOCIRAPTOR.get(),
                        EntityInit.GALLIMIMUS.get(),
                        EntityInit.DILOPHOSAURUS.get(),
                        EntityInit.TYRANNOSAURUS_REX.get(),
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
     * Two Gallimimus of one herd in a corridor 1 wide. The one in front stands, and the other wants
     * to pass, first by its steering and then on a path. It waits for longer than a yield lasts
     * (160 ticks). Then a wall stands there in place of the mate, and that holds it.
     */
    public static void aMemberWaitingBehindAMateDoesNot(GameTestHelper helper) {
        HerdGameTests.removeLeftoverDinosaurs(helper);
        fill(helper, 3, 20, MIDDLE - 1, MIDDLE - 1, Blocks.STONE);
        fill(helper, 3, 20, MIDDLE + 1, MIDDLE + 1, Blocks.STONE);
        // Both ends are closed, so there is no way round the wall.
        fill(helper, 3, 3, MIDDLE, MIDDLE, Blocks.STONE);
        fill(helper, 20, 20, MIDDLE, MIDDLE, Blocks.STONE);
        EntityType<? extends Dinosaur> type = EntityInit.GALLIMIMUS.get();
        Dinosaur mate =
                LandPathGameTests.walker(helper, type, new BlockPos(11, FLOOR_Y, MIDDLE), 1);
        Held walker = new Held(helper, type, new Vec3(6.5, FLOOR_Y, MIDDLE + 0.5));
        ServerLevel level = helper.getLevel();
        for (Dinosaur member : List.of(mate, walker.animal)) {
            new JoinGroup<Dinosaur>().tryStart(level, member, level.getGameTime());
        }
        Vec3 goal = helper.absoluteVec(new Vec3(18.5, FLOOR_Y, MIDDLE + 0.5));
        boolean[] steers = {false};
        helper.onEachTick(() -> {
            if (steers[0]) {
                walker.control.steerTo(goal.x, goal.z, 1);
            }
        });
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenIdle(STAND_TICKS)
                .thenExecute(() -> {
                    helper.assertTrue(
                            GroupManager.groupOf(mate) != null
                                    && GroupManager.groupOf(mate)
                                            == GroupManager.groupOf(walker.animal),
                            "the two are no herd");
                    steers[0] = true;
                })
                .thenExecuteFor(250, () -> walker.assertRung(StuckRung.NONE, "it steers"))
                .thenExecute(() -> {
                    walker.assertBetween(6.5, 11, "behind its mate");
                    steers[0] = false;
                    walker.control.stopSteering();
                    walker.wantTo(new Vec3(18.5, FLOOR_Y, MIDDLE + 0.5));
                    LandPathGameTests.findPath(
                            helper, walker.animal, new BlockPos(18, FLOOR_Y, MIDDLE));
                })
                .thenExecuteFor(100, () -> walker.assertRung(StuckRung.NONE, "its path leads on"))
                .thenExecute(() -> {
                    walker.assertBetween(6.5, 11, "behind its mate");
                    mate.discard();
                    fill(helper, 12, 12, MIDDLE, MIDDLE, Blocks.STONE);
                })
                // When the mate led, the walker leads now, and a new leader drops its walk.
                .thenExecuteAfter(2, () -> walker.wantTo(new Vec3(18.5, FLOOR_Y, MIDDLE + 0.5)))
                .thenWaitUntil(() -> walker.assertRung(StuckRung.NEW_PATH, "a wall holds it"))
                .thenSucceed();
    }

    /**
     * It has the pose of a drink for the 100 ticks of the clip, longer than the 60 of the detector.
     * Nothing else changes when the clip ends, and then it is stuck.
     */
    public static void
            aTriceratopsThatDrinksForTheWholeClipWithAWalkTargetTenBlocksAwayNeverStartsTheLadder(
                    GameTestHelper helper) {
        HerdGameTests.removeLeftoverDinosaurs(helper);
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
    public static void theSameAnimalBehindABlockItCannotPassStartsItAtSixtyCountedTicks(
            GameTestHelper helper) {
        HerdGameTests.removeLeftoverDinosaurs(helper);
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
     * A Triceratops in a lane 5 wide gets a point behind it in each tick, so it turns on the spot
     * for longer than the 60 ticks. As soon as it has no point any more, it is stuck in time.
     */
    public static void anAnimalThatStepTurnsIsNotStuck(GameTestHelper helper) {
        HerdGameTests.removeLeftoverDinosaurs(helper);
        fill(helper, 3, 20, MIDDLE - 3, MIDDLE - 3, Blocks.STONE);
        fill(helper, 3, 20, MIDDLE + 3, MIDDLE + 3, Blocks.STONE);
        Held held =
                new Held(
                        helper,
                        EntityInit.TRICERATOPS.get(),
                        new Vec3(MIDDLE, FLOOR_Y, MIDDLE + 0.5));
        boolean[] turns = {false};
        double[] turned = {0};
        float[] yaw = {EAST};
        helper.onEachTick(() -> {
            turned[0] += Mth.degreesDifferenceAbs(yaw[0], held.animal.getYRot());
            yaw[0] = held.animal.getYRot();
            if (turns[0]) {
                Vec3 behind =
                        held.animal
                                .position()
                                .add(Vec3.directionFromRotation(0, yaw[0] + 110).scale(4));
                held.control.setWantedPosition(behind.x, behind.y, behind.z, 1);
            }
        });
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenIdle(STAND_TICKS)
                .thenExecute(() -> {
                    turns[0] = true;
                    turned[0] = 0;
                })
                .thenIdle(2)
                .thenExecute(() -> held.wantToEast(10))
                .thenExecuteFor(150, () -> held.assertRung(StuckRung.NONE, "it turns on the spot"))
                .thenExecute(() -> {
                    helper.assertTrue(turned[0] > 360, "it turned only " + turned[0] + " degrees");
                    held.assertBetween(MIDDLE - 0.5, MIDDLE + 0.5, "at its place");
                    turns[0] = false;
                    held.wantToEast(10);
                })
                .thenWaitUntil(() -> held.assertRung(StuckRung.NEW_PATH, "it stands"))
                .thenExecute(held::assertStuckInTime)
                .thenSucceed();
    }

    /**
     * A graze walk, at 0.6 of the walk speed: that is slower than the slowest walk, which gives
     * 1.67 blocks in 60 ticks.
     */
    public static void aTriceratopsAtItsSlowestWalkIsNotStuck(GameTestHelper helper) {
        HerdGameTests.removeLeftoverDinosaurs(helper);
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
     * target any more. Each walk is 2 ticks longer than the one before. The animal walks 2 blocks
     * in about 29 ticks and then its counts are 0, so some walks end shortly before that. Three
     * animals walk side by side. Each stays where it stopped.
     */
    public static void aTriceratopsThatStoppedBeforeItsTargetStartsNoLadder(GameTestHelper helper) {
        HerdGameTests.removeLeftoverDinosaurs(helper);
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
        HerdGameTests.removeLeftoverDinosaurs(helper);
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
                .thenExecute(held::assertStuckInTime)
                .thenSucceed();
    }

    /** Nor does one that carries somebody. Without its rider it is stuck in time. */
    public static void anAnimalWithARiderIsNotStuck(GameTestHelper helper) {
        HerdGameTests.removeLeftoverDinosaurs(helper);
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

    // The second rung.

    /** One lane has a cactus on its fourth block. 4 animals, one after the other. */
    public static void aStuckVelociraptorWithTwoEqualLanesNeverTakesTheCactusLane(
            GameTestHelper helper) {
        HerdGameTests.removeLeftoverDinosaurs(helper);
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

    /** 3 equal lanes: ten times the same one comes up by chance once in 20,000 runs. */
    public static void overTenEpisodesItDoesNotTakeTheSameLaneEveryTime(GameTestHelper helper) {
        HerdGameTests.removeLeftoverDinosaurs(helper);
        placeLanes(helper, Direction.WEST, Direction.EAST, Direction.SOUTH);
        Set<Direction> taken = EnumSet.noneOf(Direction.class);
        ChunkLoadWatch.guard(helper);
        GameTestSequence sequence = helper.startSequence();
        for (int episode = 0; episode < 10; episode++) {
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

    /** The new goal lies to the west, away from the run. */
    public static void aNewGoalEndsTheRunOfAStuckAnimal(GameTestHelper helper) {
        GameTestSequence sequence = helper.startSequence();
        Held held = addRunToTheEast(helper, sequence);
        Vec3[] turn = new Vec3[1];
        sequence.thenExecute(
                        () -> {
                            turn[0] = held.relative();
                            held.wantTo(new Vec3(2.5, FLOOR_Y, MIDDLE + 0.5));
                        })
                .thenExecuteFor(
                        40, () -> held.assertBetween(MIDDLE, turn[0].x + 1, "back from its run"))
                .thenSucceed();
    }

    /**
     * A mate that does not move stands in the lane. When it goes away after 130 ticks, the animal
     * does not go on to the end of the lane.
     */
    public static void aRunBehindAMateEndsInTime(GameTestHelper helper) {
        GameTestSequence sequence = helper.startSequence();
        Held held = addRunToTheEast(helper, sequence);
        Dinosaur mate =
                LandPathGameTests.walker(
                        helper,
                        EntityInit.VELOCIRAPTOR.get(),
                        new BlockPos(MIDDLE + 5, FLOOR_Y, MIDDLE),
                        1);
        ServerLevel level = helper.getLevel();
        for (Dinosaur member : List.of(mate, held.animal)) {
            new JoinGroup<Dinosaur>().tryStart(level, member, level.getGameTime());
        }
        mate.setNoAi(true);
        Vec3[] end = new Vec3[1];
        sequence.thenExecute(
                        () -> {
                            helper.assertTrue(
                                    GroupManager.groupOf(mate) != null
                                            && GroupManager.groupOf(mate)
                                                    == GroupManager.groupOf(held.animal),
                                    "the two are no herd");
                            held.stopWanting();
                        })
                .thenExecuteAfter(
                        130,
                        () -> {
                            held.assertBetween(MIDDLE + 1, MIDDLE + 5, "behind its mate");
                            end[0] = held.relative();
                            mate.discard();
                        })
                .thenExecuteFor(60, () -> held.assertNear(end[0], 1))
                .thenSucceed();
    }

    /**
     * A Velociraptor in a lane of 8 blocks to the east, with its goal behind the wall in the north.
     * The sequence goes on when its run has begun.
     */
    private static Held addRunToTheEast(GameTestHelper helper, GameTestSequence sequence) {
        HerdGameTests.removeLeftoverDinosaurs(helper);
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
        HerdGameTests.removeLeftoverDinosaurs(helper);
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
     * not set the Dilophosaurus into it. When it is gone, the next snap does.
     */
    public static void aSnapSetsNoAnimalIntoAnotherOne(GameTestHelper helper) {
        HerdGameTests.removeLeftoverDinosaurs(helper);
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
                .thenExecute(other::discard)
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                held.relative().y > FLOOR_Y + 1.4,
                                "it is still in the hole, at " + held.relative()))
                .thenSucceed();
    }

    /**
     * A young Velociraptor is pressed to the inside of its pen, with its middle in the column of
     * the fence. A post stands in the middle of the pen, so the only free top in reach lies
     * outside. The same in a pen of walls, and in one with a closed gate.
     */
    public static void aStuckRaptorWithFreeSpotsOnlyOutsideItsFenceStaysInside(
            GameTestHelper helper) {
        HerdGameTests.removeLeftoverDinosaurs(helper);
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
        HerdGameTests.removeLeftoverDinosaurs(helper);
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
        HerdGameTests.removeLeftoverDinosaurs(helper);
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
        HerdGameTests.removeLeftoverDinosaurs(helper);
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
        final HerdMoveControl control;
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
            this.control = (HerdMoveControl) animal.getMoveControl();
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
            this.wishTick = this.helper.getTick();
            BlockPos goal = BlockPos.containing(this.helper.absoluteVec(place));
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

        /** Walks to its target by paths, and asks for a new one when the last one ended. */
        void walksByPaths() {
            WalkTarget walk = BrainUtil.getMemory(this.animal, MemoryModuleType.WALK_TARGET);
            BlockPos goal = walk.getTarget().currentBlockPosition();
            this.helper.onEachTick(() -> {
                if (this.animal.isAlive()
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

        void assertRung(StuckRung rung, String why) {
            this.helper.assertValueEqual(this.control.stuckRung(), rung, why + ": its rung");
        }

        void assertRungSeen(StuckRung rung) {
            this.helper.assertTrue(this.seen.contains(rung), "it was never on the rung " + rung);
        }

        /** It got the rung of this tick 60 ticks after its wish. */
        void assertStuckInTime() {
            long ticks = this.ticksSinceWish();
            double attribute = this.animal.getAttributeValue(Attributes.MOVEMENT_SPEED);
            // A slow animal has a longer window: 79 ticks for a Triceratops, 85 for a
            // Brachiosaurus.
            int window = Math.max(WINDOW_TICKS, Mth.ceil(40 * Mth.square(0.25 / attribute)));
            this.helper.assertTrue(
                    ticks >= window - EARLY_TICKS && ticks <= window + LATE_TICKS,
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
