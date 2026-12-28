package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.DinoGroup;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.GroupManager;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.HerdLeading;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.JoinGroup;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.JourneyState;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.LeaderJourney;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * GameTests of two herds that meet at a gap (F2.2). A wall stands across the field, 3 blocks thick,
 * with a gap 2 wide in its middle. One herd comes from the west and one from the east, and each
 * goes to the far side of the other one.
 *
 * <p>What stands in the gap is a parameter ({@link Opening}), so the tests of a gate can use the
 * same scene.
 */
public final class GapGameTests {
    private static final int FLOOR_Y = LandPathGameTests.FLOOR_Y;
    private static final int STAND_TICKS = LandPathGameTests.STAND_TICKS;

    /** The columns of the wall. */
    private static final int WALL_X = 54;

    private static final int WALL_BLOCKS = 3;
    private static final int WALL_END = WALL_X + WALL_BLOCKS;
    private static final int WALL_HEIGHT = 4;

    /** The rows of the gap. */
    private static final int GAP_Z = 56;

    private static final int GAP_WIDTH = 2;
    private static final int GAP_END = GAP_Z + GAP_WIDTH;

    /** The gene that makes an animal the leader of its herd. */
    private static final double STRONGEST = 50;

    private static final double MIDDLE_Z = GAP_Z + GAP_WIDTH / 2.0;

    /**
     * The call of a Gallimimus is so much longer than the one of a Triceratops, in ticks: 53 and
     * 45. Two leaders that call one after the other set off at the same time.
     */
    private static final int LONGER_CALL_TICKS = 8;

    /** The leader that waits looks at the gap once per so many ticks. */
    private static final int LOOK_TICKS = 5;

    private static final Vec3 IN_THE_GAP = new Vec3(WALL_X + WALL_BLOCKS / 2.0, FLOOR_Y, MIDDLE_Z);

    /** An animal is through when its middle is so far behind the wall: its hip has left it. */
    private static final double THROUGH_BLOCKS = 1.4;

    private GapGameTests() {
        throw new AssertionError("no instances");
    }

    /** What stands in the gap of the wall. */
    @FunctionalInterface
    interface Opening {
        /** A gap with nothing in it. */
        Opening EMPTY = (helper, gap) -> List.of();

        /** Open oak gates from end to end. No body touches one, so there is no solid box. */
        Opening OPEN_GATES =
                (helper, gap) -> {
                    BlockState gate =
                            Blocks.OAK_FENCE_GATE
                                    .defaultBlockState()
                                    .setValue(FenceGateBlock.FACING, Direction.EAST)
                                    .setValue(FenceGateBlock.OPEN, true);
                    for (int x = (int) gap.minX; x < gap.maxX; x++) {
                        for (int z = (int) gap.minZ; z < gap.maxZ; z++) {
                            helper.setBlock(new BlockPos(x, FLOOR_Y, z), gate);
                        }
                    }
                    return List.of();
                };

        /**
         * Builds what stands in the gap.
         *
         * @param gap the air of the gap, relative to the test
         * @return the solid boxes of it, relative to the test
         */
        List<AABB> build(GameTestHelper helper, AABB gap);
    }

    // Two herds.

    /**
     * A Triceratops walks 0.045 blocks per tick behind its leader and 0.1 when it catches up. A
     * herd needs about 500 ticks until its last one is through, and the second herd starts then.
     * With the waits at the gap both herds took 1,772 to 2,139 ticks in the first runs. In 1 of 19
     * later ones 2,400 were not enough: the journey of the first herd ended with two members before
     * the gap, and these lost the turn to the whole other herd. That is cured, and it took 1,788 to
     * 2,016 ticks. Since an animal walks its turns on a curve, it takes 1,956 to 2,631 (8 runs).
     */
    public static void
            twoHerdsOfSixTriceratopsPassAGapTwoWideInOppositeDirectionsWithin3000TicksAndNeverBothInTheGap(
                    GameTestHelper helper) {
        Scene scene = new Scene(helper, Opening.EMPTY);
        Herd west = scene.herd(EntityInit.TRICERATOPS.get(), 6, true, 5.5);
        Herd east = scene.herd(EntityInit.TRICERATOPS.get(), 6, false, 5.5);
        long[] start = new long[1];
        scene.watchWalks();
        helper.onEachTick(scene::assertNeverBothInTheGap);
        helper.startSequence()
                .thenExecuteAfter(
                        STAND_TICKS,
                        () -> {
                            west.start();
                            east.start();
                        })
                .thenWaitUntil(() -> {
                    west.assertSetOff();
                    east.assertSetOff();
                    start[0] = helper.getTick();
                })
                .thenWaitUntil(() -> {
                    long ticks = helper.getTick() - start[0];
                    if (ticks > 3000) {
                        helper.fail("not all are through after 3000 ticks: " + scene.places());
                    }
                    west.assertAllThrough();
                    east.assertAllThrough();
                })
                .thenExecute(scene::end)
                .thenSucceed();
    }

    /**
     * The first follower of the herd that goes first cannot walk any more in the middle of the gap,
     * and the ones behind it stand too: nobody gets on. After 200 ticks, and not before, the turn
     * of the other herd comes. Then all are free again. The follower leaves the gap, and all of the
     * other herd comes through before the last ones of the first herd.
     */
    public static void whenTheFirstHerdIsHeldInTheGapFor200TicksTheOrderChanges(
            GameTestHelper helper) {
        int leastTicks = 200;
        int mostTicks = 220;
        // Two herds of one species with room for more would become one.
        HerdScenes.swapCapacity(helper, EntityInit.TRICERATOPS.get(), 4);
        Scene scene = new Scene(helper, Opening.EMPTY);
        Herd first = scene.herd(EntityInit.TRICERATOPS.get(), 4, true, 4);
        Herd second = scene.herd(EntityInit.TRICERATOPS.get(), 4, false, 10);
        Dinosaur waiting = second.animals.getFirst();
        long[] holdTick = new long[1];
        scene.watchWalks();
        helper.startSequence()
                .thenExecuteAfter(
                        STAND_TICKS,
                        () -> {
                            first.start();
                            second.start();
                        })
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                first.followerAt(-WALL_BLOCKS / 2.0) != null
                                        && looksNow(helper, waiting),
                                "no follower is in the gap"))
                .thenExecute(() -> {
                    helper.assertTrue(
                            HerdLeading.waitsAtGap(waiting), "the second leader does not wait");
                    first.holdFollowers(true);
                    holdTick[0] = helper.getTick();
                })
                .thenWaitUntil(() ->
                        helper.assertFalse(
                                HerdLeading.waitsAtGap(waiting), "the order does not change"))
                .thenExecute(() -> {
                    long ticks = helper.getTick() - holdTick[0];
                    helper.assertTrue(
                            ticks >= leastTicks && ticks <= mostTicks,
                            "the order changed after " + ticks + " ticks");
                    helper.assertTrue(second.countThrough() == 0, "the second herd did not wait");
                    first.holdFollowers(false);
                })
                .thenWaitUntil(() -> {
                    int through = first.countThrough();
                    helper.assertTrue(second.countThrough() == 4, "the second herd is not through");
                    helper.assertTrue(
                            through < 4, "the first herd did not wait: all of it came through");
                })
                .thenWaitUntil(first::assertAllThrough)
                .thenExecute(scene::end)
                .thenSucceed();
    }

    /**
     * One of the herd that goes first stands in the near end of the gap for 450 ticks, and its
     * mates walk on. The order changes after some 200 ticks, and the leader of the other herd has
     * the time to come up to the far end, with its chest in the opening. That herd goes before the
     * first one: of two equal animals the older one does. When the one in the gap walks again, the
     * leader makes room for it, and both herds come through. The mates of the leader stand far
     * behind it until then: none of them can send it aside.
     */
    public static void bothHerdsComeThroughWhenOneIsHeldInTheGapFor450Ticks(GameTestHelper helper) {
        int heldTicks = 450;
        // Two herds of one species with room for more would become one.
        HerdScenes.swapCapacity(helper, EntityInit.TRICERATOPS.get(), 4);
        Scene scene = new Scene(helper, Opening.EMPTY);
        Herd second = scene.herd(EntityInit.TRICERATOPS.get(), 4, false, 10);
        Herd first = scene.herd(EntityInit.TRICERATOPS.get(), 4, true, 4);
        Dinosaur waiting = second.animals.getFirst();
        Dinosaur[] held = new Dinosaur[1];
        scene.watchWalks();
        helper.startSequence()
                .thenExecuteAfter(
                        STAND_TICKS,
                        () -> {
                            first.start();
                            second.start();
                            second.holdFollowers(true);
                        })
                .thenWaitUntil(() -> {
                    held[0] = first.followerAt(0.4 - WALL_BLOCKS);
                    helper.assertTrue(held[0] != null, "no follower is in the gap");
                })
                .thenExecute(() -> Herd.hold(held[0], true))
                .thenExecuteAfter(
                        heldTicks,
                        () -> {
                            double before = -WALL_BLOCKS - second.blocksThrough(waiting);
                            // Up to 2.02 blocks when it came up, from 2.9 on when it did not.
                            helper.assertTrue(
                                    before < 2.5,
                                    "the other leader did not come up to the gap: " + before);
                            Herd.hold(held[0], false);
                        })
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                first.through.contains(held[0]),
                                "the held one does not come out: " + scene.places()))
                .thenExecute(() -> second.holdFollowers(false))
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                first.countThrough() == 4 && second.countThrough() == 4,
                                "not all are through: " + scene.places()))
                .thenExecute(scene::end)
                .thenSucceed();
    }

    /**
     * Whether the leader that waits looks at the gap in this tick. The 200 ticks count from the
     * last look that saw a step, and a step after it is not seen: so the hold begins with a look.
     */
    private static boolean looksNow(GameTestHelper helper, Dinosaur leader) {
        return (helper.getLevel().getGameTime() + leader.getId()) % LOOK_TICKS == 0;
    }

    /**
     * Both leaders stand near the gap when they set off, and nobody is in it. The Gallimimus walk
     * twice as fast, and their leader is the older entity. The heavier herd goes first, and all of
     * it.
     */
    public static void aTriceratopsHerdGoesBeforeAGallimimusHerd(GameTestHelper helper) {
        Scene scene = new Scene(helper, Opening.EMPTY);
        Herd light = scene.herd(EntityInit.GALLIMIMUS.get(), 4, false, 5.5);
        Herd heavy = scene.herd(EntityInit.TRICERATOPS.get(), 4, true, 5.2);
        scene.watchWalks();
        helper.onEachTick(() -> {
            scene.assertNeverBothInTheGap();
            if (heavy.countThrough() < 4) {
                helper.assertTrue(
                        light.countThrough() == 0, "a Gallimimus came through before the others");
            }
        });
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, light::start)
                .thenExecuteAfter(LONGER_CALL_TICKS, heavy::start)
                .thenWaitUntil(heavy::assertSetOff)
                .thenExecute(light::assertSetOff)
                .thenWaitUntil(() -> {
                    heavy.assertAllThrough();
                    light.assertAllThrough();
                })
                .thenExecute(scene::end)
                .thenSucceed();
    }

    /**
     * As {@link #aTriceratopsHerdGoesBeforeAGallimimusHerd}, but open gates stand in the gap.
     * Nobody grazes in a gate, and it is a gap for the herds all the same.
     */
    public static void aHerdWaitsBeforeOpenGatesForAHeavierOne(GameTestHelper helper) {
        Scene scene = new Scene(helper, Opening.OPEN_GATES);
        Herd light = scene.herd(EntityInit.GALLIMIMUS.get(), 2, false, 5.5);
        Herd heavy = scene.herd(EntityInit.TRICERATOPS.get(), 2, true, 5.2);
        helper.onEachTick(scene::assertNeverBothInTheGap);
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, light::start)
                .thenExecuteAfter(LONGER_CALL_TICKS, heavy::start)
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                HerdLeading.waitsAtGap(light.animals.getFirst()),
                                "the light leader does not wait: " + scene.places()))
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                heavy.through.contains(heavy.animals.getFirst()),
                                "the heavy leader is not through: " + scene.places()))
                .thenExecute(() -> {
                    helper.assertTrue(light.countThrough() == 0, "a light one came through first");
                    scene.end();
                })
                .thenSucceed();
    }

    // Who does not wait.

    /**
     * A member of a herd that grazes walks to a place beyond the wall. Another herd has the turn,
     * so it stands before the gap. Then that herd is gone. No leader looks any more, and the member
     * goes on all the same. It begins between its own leader and the gap, and it stands there until
     * its walk begins: so no mate is in its way.
     */
    public static void aMemberOfAGrazingHerdIsNotHeldByAHerdThatIsGone(GameTestHelper helper) {
        Scene scene = new Scene(helper, Opening.EMPTY);
        Herd gone = scene.herd(EntityInit.TRICERATOPS.get(), 3, true, 4);
        Herd grazing = scene.herd(EntityInit.GALLIMIMUS.get(), 3, false, 12);
        Dinosaur walker = grazing.animals.get(1);
        walker.snapTo(helper.absoluteVec(new Vec3(WALL_END + 8, FLOOR_Y, MIDDLE_Z)));
        Vec3 need = new Vec3(40, FLOOR_Y, MIDDLE_Z);
        boolean[] walks = new boolean[1];
        helper.onEachTick(() -> {
            if (walks[0]) {
                keepWalkingToNeed(helper, walker, need);
            }
        });
        helper.startSequence()
                .thenExecuteAfter(
                        STAND_TICKS,
                        () -> {
                            grazing.join();
                            walker.setNoAi(true);
                            gone.start();
                        })
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                gone.isInTheGap(gone.animals.getFirst()),
                                "the leader is not in the gap"))
                .thenExecute(() -> {
                    walker.setNoAi(false);
                    walkToNeed(helper, walker, need);
                    walks[0] = true;
                })
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                HerdLeading.waitsAtGap(walker),
                                "the member does not wait: " + grazing.describe(walker)))
                .thenExecute(() -> gone.animals.forEach(Dinosaur::discard))
                .thenExecuteAfter(
                        300,
                        () ->
                                helper.assertTrue(
                                        grazing.through.contains(walker),
                                        "the member still waits: " + grazing.describe(walker)))
                .thenExecute(scene::end)
                .thenSucceed();
    }

    /**
     * The leader of a herd is through and walks on, and its mate stands in the gap for so long that
     * a gap nobody uses is forgotten. A member of another herd that comes then waits before the gap
     * all the same, and both come through when the first one walks again.
     */
    public static void aMemberWaitsWhenOneHasStoodInTheGapFor250Ticks(GameTestHelper helper) {
        int heldTicks = 250;
        Scene scene = new Scene(helper, Opening.EMPTY);
        Herd first = scene.herd(EntityInit.TRICERATOPS.get(), 2, true, 4);
        Herd grazing = scene.herd(EntityInit.GALLIMIMUS.get(), 2, true, 25);
        Dinosaur walker = grazing.animals.get(1);
        Dinosaur[] held = new Dinosaur[1];
        Vec3 need = new Vec3(WALL_END + 12, FLOOR_Y, MIDDLE_Z);
        boolean[] walks = new boolean[1];
        helper.onEachTick(() -> {
            if (walks[0]) {
                keepWalkingToNeed(helper, walker, need);
            }
        });
        helper.startSequence()
                .thenExecuteAfter(
                        STAND_TICKS,
                        () -> {
                            grazing.join();
                            Herd.hold(walker, true);
                            first.start();
                        })
                .thenWaitUntil(() -> {
                    held[0] = first.followerAt(0.4 - WALL_BLOCKS);
                    helper.assertTrue(held[0] != null, "the mate is not in the gap");
                })
                .thenExecute(() -> Herd.hold(held[0], true))
                .thenExecuteAfter(
                        heldTicks,
                        () -> {
                            walker.snapTo(
                                    helper.absoluteVec(new Vec3(WALL_X - 10, FLOOR_Y, MIDDLE_Z)));
                            Herd.hold(walker, false);
                            walkToNeed(helper, walker, need);
                            walks[0] = true;
                        })
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                HerdLeading.waitsAtGap(walker),
                                "the member does not wait: " + scene.places()))
                .thenExecute(() -> Herd.hold(held[0], false))
                .thenWaitUntil(() -> {
                    first.assertAllThrough();
                    helper.assertTrue(
                            grazing.through.contains(walker),
                            "the member does not come through: " + scene.places());
                })
                .thenExecute(scene::end)
                .thenSucceed();
    }

    /**
     * The leader of a herd is through, and its mate has the turn. But one of a herd that grazes
     * stands in the gap. No leader looks at the gap any more, so the mate does: after 200 ticks
     * without a step the order changes, and it waits before the gap.
     */
    public static void aMemberWithTheTurnWaitsWhenAnotherOneStandsInTheGapFor200Ticks(
            GameTestHelper helper) {
        int leastTicks = 200;
        Scene scene = new Scene(helper, Opening.EMPTY);
        Herd first = scene.herd(EntityInit.TRICERATOPS.get(), 2, true, 4);
        Herd grazing = scene.herd(EntityInit.GALLIMIMUS.get(), 3, false, 12);
        Dinosaur mate = first.animals.get(1);
        Dinosaur stays = grazing.animals.get(1);
        Vec3 need = new Vec3(WALL_END + 12, FLOOR_Y, MIDDLE_Z);
        long[] startTick = new long[1];
        helper.onEachTick(() -> {
            if (startTick[0] > 0) {
                keepWalkingToNeed(helper, mate, need);
            }
        });
        helper.startSequence()
                .thenExecuteAfter(
                        STAND_TICKS,
                        () -> {
                            grazing.join();
                            first.start();
                        })
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                first.blocksThrough(mate) > -WALL_BLOCKS - 6,
                                "the mate has not come near the gap"))
                .thenExecute(() -> Herd.hold(mate, true))
                .thenWaitUntil(() ->
                        helper.assertTrue(first.countThrough() == 1, "the leader is not through"))
                .thenExecute(() -> {
                    Herd.hold(stays, true);
                    stays.snapTo(helper.absoluteVec(IN_THE_GAP));
                    Herd.hold(mate, false);
                    walkToNeed(helper, mate, need);
                    startTick[0] = helper.getTick();
                })
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                HerdLeading.waitsAtGap(mate),
                                "the mate does not wait: " + scene.places()))
                .thenExecute(() -> {
                    long ticks = helper.getTick() - startTick[0];
                    helper.assertTrue(
                            ticks >= leastTicks, "the order changed after " + ticks + " ticks");
                })
                .thenExecute(scene::end)
                .thenSucceed();
    }

    /** Gives an animal a walk to a place. It leaves the walk that it is on, as for a real need. */
    private static void walkToNeed(GameTestHelper helper, Dinosaur animal, Vec3 goal) {
        BrainUtil.setMemory(
                animal,
                MemoryModuleType.WALK_TARGET,
                new WalkTarget(helper.absoluteVec(goal), 0.8F, 1));
    }

    /** Gives an animal the same walk again when the library ended it before its goal. */
    private static void keepWalkingToNeed(GameTestHelper helper, Dinosaur animal, Vec3 goal) {
        Vec3 place = helper.absoluteVec(goal);
        boolean isThere = place.subtract(animal.position()).horizontalDistance() < 3;
        if (!isThere && !BrainUtil.hasMemory(animal, MemoryModuleType.WALK_TARGET)) {
            walkToNeed(helper, animal, goal);
        }
    }

    /**
     * A heavier herd is right before the gap and has the turn. A hunter of a pack on the other side
     * runs after its prey: it goes through before them and does not wait.
     */
    public static void anAnimalThatFightsDoesNotStopBeforeTheGapOfAnotherHerd(
            GameTestHelper helper) {
        Scene scene = new Scene(helper, Opening.EMPTY);
        Herd heavy = scene.herd(EntityInit.TRICERATOPS.get(), 3, true, 5.5);
        Herd pack = scene.herd(EntityInit.VELOCIRAPTOR.get(), 3, false, 4);
        Pig prey = helper.spawnWithNoFreeWill(EntityTypes.PIG, new BlockPos(51, FLOOR_Y, 44));
        Dinosaur hunter = pack.animals.get(1);
        hunter.removeFreeWill();
        helper.onEachTick(() -> BrainUtil.setMemory(hunter, MemoryModuleType.ATTACK_TARGET, prey));
        helper.startSequence()
                .thenExecuteAfter(
                        STAND_TICKS,
                        () -> {
                            pack.join();
                            heavy.start();
                        })
                .thenWaitUntil(heavy::assertSetOff)
                .thenExecuteAfter(
                        20,
                        () -> {
                            BlockPos goal = helper.absolutePos(new BlockPos(51, FLOOR_Y, 51));
                            Path path = hunter.getNavigation().createPath(goal, 0);
                            helper.assertTrue(
                                    path != null && path.canReach(), "the hunter has no way");
                            hunter.getNavigation().moveTo(path, 1.5);
                        })
                .thenExecuteAfter(
                        120,
                        () -> {
                            helper.assertTrue(
                                    pack.through.contains(hunter),
                                    "the hunter waits: " + pack.describe(hunter));
                            scene.end();
                            prey.discard();
                        })
                .thenSucceed();
    }

    /**
     * A leader walks to a need, and the herd of Triceratops goes first. The library ends its walk
     * after 249 ticks at the latest, long before the other herd is through. The leader does not
     * take that for its arrival: it goes on when its turn comes.
     */
    public static void aLeaderWhoseWalkToANeedEndsWhileItWaitsGoesOnWhenItsTurnComes(
            GameTestHelper helper) {
        Scene scene = new Scene(helper, Opening.EMPTY);
        Herd light = scene.herd(EntityInit.GALLIMIMUS.get(), 3, false, 5.8);
        Herd heavy = scene.herd(EntityInit.TRICERATOPS.get(), 4, true, 5.2);
        Dinosaur leader = light.animals.getFirst();
        helper.startSequence()
                .thenExecuteAfter(
                        STAND_TICKS,
                        () -> {
                            light.join();
                            heavy.start();
                        })
                .thenWaitUntil(heavy::assertSetOff)
                .thenExecute(() -> walkToNeed(helper, leader, new Vec3(30, FLOOR_Y, MIDDLE_Z)))
                .thenWaitUntil(heavy::assertAllThrough)
                .thenExecute(() ->
                        helper.assertFalse(
                                light.through.contains(leader), "the leader did not wait"))
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                light.through.contains(leader),
                                "the leader does not go on: " + light.describe(leader)))
                .thenExecute(scene::end)
                .thenSucceed();
    }

    // Two in a lane.

    /**
     * Two adults stand one behind the other in a lane 3 wide with a closed end, and both want to go
     * out behind them. Neither has room to turn. The front one starts a little earlier, so it comes
     * to the back of the other one. It waits there and does not turn between the walls: its trunk
     * never lies in one.
     */
    public static void
            theFrontOneOfTwoThatBackOutOfALaneWaitsForTheOneBehindItAndDoesNotTurnInTheLane(
                    GameTestHelper helper) {
        HerdGameTests.removeLeftoverDinosaurs(helper);
        int lastX = 12;
        int row = 14;
        AABB end = wall(helper, 2, 2, row - 1, row + 1);
        AABB north = wall(helper, 2, lastX, row - 2, row - 2);
        AABB south = wall(helper, 2, lastX, row + 2, row + 2);
        List<AABB> walls = List.of(end, north, south);
        WalkVerdict verdict = WalkVerdict.of(helper, walls);
        Dinosaur front = backer(helper, 5.2, row + 0.5);
        Dinosaur rear = backer(helper, 6.8, row + 0.5);
        verdict.watch(front);
        verdict.watch(rear);
        BlockPos goal = new BlockPos(19, FLOOR_Y, row);
        boolean[] goes = new boolean[2];
        ChunkLoadWatch.guard(helper);
        helper.onEachTick(() -> {
            if (goes[0]) {
                walkOn(helper, front, goal);
                assertHoldsNoTrunk(helper, front, walls);
            }
            if (goes[1]) {
                walkOn(helper, rear, goal);
                assertHoldsNoTrunk(helper, rear, walls);
            }
        });
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, () -> goes[0] = true)
                .thenExecuteAfter(10, () -> goes[1] = true)
                .thenWaitUntil(() -> {
                    double x =
                            Math.min(
                                    LandPathGameTests.relative(helper, front).x,
                                    LandPathGameTests.relative(helper, rear).x);
                    helper.assertTrue(x > lastX + 3, "one of them is only at x " + x);
                })
                .thenExecute(() -> {
                    front.discard();
                    rear.discard();
                })
                .thenSucceed();
    }

    /** An adult Triceratops with no behaviours that looks to the west. */
    private static Dinosaur backer(GameTestHelper helper, double x, double z) {
        Dinosaur animal =
                LandPathGameTests.walker(
                        helper, EntityInit.TRICERATOPS.get(), LandPathGameTests.START, 1);
        Vec3 place = helper.absoluteVec(new Vec3(x, FLOOR_Y, z));
        animal.snapTo(place.x, place.y, place.z, 90, 0);
        animal.setYBodyRot(90);
        animal.setYHeadRot(90);
        return animal;
    }

    /** Sends an animal to its goal again when its walk ended. */
    private static void walkOn(GameTestHelper helper, Dinosaur animal, BlockPos goal) {
        boolean isThere = LandPathGameTests.relative(helper, animal).x > goal.getX() - 1;
        if (!isThere && animal.getNavigation().isDone() && animal.onGround()) {
            LandPathGameTests.findPath(helper, animal, goal);
        }
    }

    /**
     * Fails when the trunk of an adult Triceratops lies in a wall, by the numbers of its species
     * file: two boxes, 1.67 wide. It may touch a corner of the lane while it turns outside.
     */
    private static void assertHoldsNoTrunk(
            GameTestHelper helper, Dinosaur animal, List<AABB> walls) {
        double half = 0.835 - 0.15;
        Vec3 feet = helper.relativeVec(animal.position());
        Vec3 ahead = Vec3.directionFromRotation(0, animal.yBodyRot);
        for (double blocks : new double[] {1.17, -0.51}) {
            Vec3 middle = feet.add(ahead.scale(blocks));
            AABB trunk =
                    new AABB(
                            middle.x - half,
                            feet.y + 0.9,
                            middle.z - half,
                            middle.x + half,
                            feet.y + 2.81,
                            middle.z + half);
            for (AABB wall : walls) {
                helper.assertFalse(
                        trunk.intersects(wall),
                        "a trunk is in a wall at " + feet + ", body yaw " + animal.yBodyRot);
            }
        }
    }

    /** Sets stone on the columns and the rows, the last ones too, and returns its box. */
    private static AABB wall(GameTestHelper helper, int firstX, int lastX, int firstZ, int lastZ) {
        for (BlockPos pos :
                BlockPos.betweenClosed(
                        new BlockPos(firstX, FLOOR_Y, firstZ),
                        new BlockPos(lastX, FLOOR_Y + WALL_HEIGHT - 1, lastZ))) {
            helper.setBlock(pos, Blocks.STONE);
        }
        return new AABB(firstX, FLOOR_Y, firstZ, lastX + 1, FLOOR_Y + WALL_HEIGHT, lastZ + 1);
    }

    // The scene.

    /** The wall with its gap, and the herds. */
    private static final class Scene {
        private final GameTestHelper helper;
        private final WalkVerdict verdict;
        private final List<Herd> herds = new ArrayList<>();

        Scene(GameTestHelper helper, Opening opening) {
            this.helper = helper;
            LandPathGameTests.setMorning(helper);
            ChunkLoadWatch.guard(helper);
            List<AABB> solids = new ArrayList<>();
            int lastX = WALL_END - 1;
            solids.add(wall(helper, WALL_X, lastX, 0, GAP_Z - 1));
            solids.add(wall(helper, WALL_X, lastX, GAP_END, HerdScenes.FIELD_BLOCKS - 1));
            AABB gap = new AABB(WALL_X, FLOOR_Y, GAP_Z, WALL_END, FLOOR_Y + WALL_HEIGHT, GAP_END);
            solids.addAll(opening.build(helper, gap));
            this.verdict = WalkVerdict.of(helper, solids);
        }

        /**
         * A herd of adults in front of the gap, the leader first. The chest of a Triceratops is 2
         * blocks before its middle.
         *
         * @param isWest whether it comes from the west
         * @param blocks from the wall to the chest of the leader
         */
        Herd herd(EntityType<? extends Dinosaur> type, int count, boolean isWest, double blocks) {
            Herd herd = new Herd(this.helper, type, count, isWest, blocks);
            this.herds.add(herd);
            return herd;
        }

        /** Each animal walks, and none goes through the wall. */
        void watchWalks() {
            this.herds.forEach(herd -> herd.animals.forEach(this.verdict::watch));
        }

        void assertNeverBothInTheGap() {
            String inside = "";
            int count = 0;
            for (Herd herd : this.herds) {
                for (Dinosaur animal : herd.animals) {
                    if (herd.isInTheGap(animal)) {
                        count++;
                        inside += " " + herd.describe(animal);
                        break;
                    }
                }
            }
            this.helper.assertTrue(count < 2, "both herds are in the gap:" + inside);
        }

        String places() {
            StringBuilder text = new StringBuilder();
            for (Herd herd : this.herds) {
                text.append(herd.places()).append(';');
            }
            return text.toString();
        }

        void end() {
            this.herds.forEach(herd -> herd.animals.forEach(Dinosaur::discard));
        }
    }

    /** One herd that goes through the gap to the far side. The first animal leads. */
    private static final class Herd {
        private final GameTestHelper helper;
        private final boolean isWest;
        private final List<Dinosaur> animals = new ArrayList<>();
        private final List<Dinosaur> through = new ArrayList<>();

        Herd(
                GameTestHelper helper,
                EntityType<? extends Dinosaur> type,
                int count,
                boolean isWest,
                double blocks) {
            this.helper = helper;
            this.isWest = isWest;
            boolean isLarge = type == EntityInit.TRICERATOPS.get();
            double chest = isLarge ? 2 : type == EntityInit.VELOCIRAPTOR.get() ? 0.71 : 1.23;
            double step = isLarge ? 5.9 : 4.2;
            double lane = isLarge ? 4.45 : 3.8;
            // Rows of 1, 2 and 3, each animal at its own slot: the order goes by the distance to
            // the
            // leader, and in each row from the left to the right.
            double left = isWest ? -lane : lane;
            double[] sides = {0, left / 2, -left / 2, left, 0, -left};
            double[] backs = {0, step, step + 0.1, 2 * step, 2 * step + 0.9, 2 * step + 0.1};
            for (int i = 0; i < count; i++) {
                double back = blocks + chest + backs[i];
                Vec3 place = new Vec3(this.outside(back), FLOOR_Y, MIDDLE_Z + sides[i]);
                Dinosaur animal = HerdGameTests.hatch(helper, type, place, i == 0 ? STRONGEST : 0);
                float yaw = isWest ? -90 : 90;
                animal.setYRot(yaw);
                animal.setYBodyRot(yaw);
                animal.setYHeadRot(yaw);
                this.animals.add(animal);
            }
            helper.onEachTick(this::tick);
        }

        /** The x of a place so far before the wall, on the side from which the herd comes. */
        private double outside(double blocks) {
            return this.isWest ? WALL_X - blocks : WALL_END + blocks;
        }

        /** Nobody lies down or leaves the herd for a need. */
        private void tick() {
            for (Dinosaur animal : this.animals) {
                DinoNeedsUtils.setCurrentHunger(animal, DinoNeedsUtils.getMaxHunger(animal));
                DinoNeedsUtils.setCurrentThirst(animal, DinoNeedsUtils.getMaxThirst(animal));
                DinoNeedsUtils.setCurrentStamina(animal, DinoNeedsUtils.getMaxStamina(animal));
                if (this.blocksThrough(animal) > THROUGH_BLOCKS && !this.through.contains(animal)) {
                    this.through.add(animal);
                }
            }
        }

        /** Makes the animals one herd. */
        void join() {
            ServerLevel level = this.helper.getLevel();
            for (int round = 0; round < 4 && HerdScenes.herdOf(this.animals) == null; round++) {
                for (Dinosaur animal : this.animals) {
                    new JoinGroup<Dinosaur>().tryStart(level, animal, level.getGameTime());
                }
            }
            HerdScenes.assertOneHerd(this.helper, this.animals);
        }

        /** Sends the herd to the far side. Its leader calls first, and then it sets off. */
        void start() {
            this.join();
            Dinosaur leader = this.animals.getFirst();
            double x = this.isWest ? HerdScenes.FIELD_BLOCKS - 6 : 6;
            this.helper.assertTrue(
                    LeaderJourney.beginRoam(
                            leader, this.helper.absoluteVec(new Vec3(x, FLOOR_Y, MIDDLE_Z))),
                    "the leader starts no journey");
        }

        /** Whether the herd is on a journey and its leader has called. */
        boolean hasSetOff() {
            DinoGroup group = GroupManager.groupOf(this.animals.getFirst());
            return group != null
                    && group.journeyPhase() != JourneyState.Phase.NONE
                    && group.journeyPhase() != JourneyState.Phase.CALLING;
        }

        void assertSetOff() {
            this.helper.assertTrue(this.hasSetOff(), "the leader has not set off");
        }

        /** How far the middle of an animal is behind the wall; below 0 while it is not through. */
        private double blocksThrough(Dinosaur animal) {
            double x = this.helper.relativeVec(animal.position()).x;
            return this.isWest ? x - WALL_END : WALL_X - x;
        }

        boolean isInTheGap(Dinosaur animal) {
            double half = animal.getBbWidth() / 2;
            double blocks = this.blocksThrough(animal);
            return blocks > -WALL_BLOCKS - half && blocks < half;
        }

        /** A follower whose middle is so far behind the wall now, or null; below 0 in the gap. */
        @Nullable
        Dinosaur followerAt(double blocks) {
            for (Dinosaur animal : this.animals.subList(1, this.animals.size())) {
                if (Math.abs(this.blocksThrough(animal) - blocks) < 0.3) {
                    return animal;
                }
            }
            return null;
        }

        /** A mate can push one that is held, and it must not fly off when it is free again. */
        static void hold(Dinosaur animal, boolean isHeld) {
            animal.setNoAi(isHeld);
            animal.setDeltaMovement(Vec3.ZERO);
        }

        void holdFollowers(boolean isHeld) {
            for (Dinosaur animal : this.animals.subList(1, this.animals.size())) {
                hold(animal, isHeld);
            }
        }

        /** How many have come through; one that goes back counts still. */
        int countThrough() {
            return this.through.size();
        }

        void assertAllThrough() {
            this.helper.assertTrue(
                    this.countThrough() == this.animals.size(),
                    "only " + this.countThrough() + " of a herd are through:" + this.places());
        }

        String places() {
            StringBuilder text = new StringBuilder();
            for (Dinosaur animal : this.animals) {
                text.append(' ').append(this.describe(animal));
            }
            return text.toString();
        }

        String describe(Dinosaur animal) {
            Vec3 at = this.helper.relativeVec(animal.position());
            return String.format(
                    "%s%d %.1f %.1f",
                    this.isWest ? "W" : "E", this.animals.indexOf(animal), at.x, at.z);
        }
    }
}
