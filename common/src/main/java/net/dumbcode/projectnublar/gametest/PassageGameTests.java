package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.Trunk;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.FenceAwareNavigation;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.OrderProgress;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.OrderProgress.Answer;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * GameTests of animals that meet each other or a player (F2.2, rule 8). Run one with {@code /test
 * run projectnublar:<name>}, where the name is the method name in lower case. The animals have no
 * behaviours but for the meal, so they go only where the test sends them.
 */
public final class PassageGameTests {
    private static final int FLOOR_Y = LandPathGameTests.FLOOR_Y;
    private static final int STAND_TICKS = LandPathGameTests.STAND_TICKS;

    /** Higher than the trunk of a Triceratops, in blocks. */
    private static final int WALL_BLOCKS = 4;

    /** An animal waits so long for one that does not get on: the design's 5 seconds. */
    private static final int WAIT_TICKS = 100;

    /** Its last look for a way is over so much later. */
    private static final int LOOK_TICKS = 10;

    /** An order that has no way ends this long after the wait: a run on the free way and a look. */
    private static final int LADDER_TICKS = 400;

    /** Two bodies touch each other this deep at most: a light touch and one step, in blocks. */
    private static final double LIGHT_TOUCH = 0.25;

    private static final int ALL_TRIES = 3;

    /** Well inside the braking distance of a Tyrannosaurus at a walk, in blocks. */
    private static final double NEAR_BLOCKS = 0.6;

    /**
     * So near to its goal the test tells an order on its way back that the animal is, in blocks.
     */
    private static final double AWARDED_BLOCKS = 20;

    /** The first row of a lane in the middle of the field. */
    private static final int LANE_ROW = 55;

    /** The rear rank of a herd can only set off when the front one has. */
    private static final int SET_OFF_TICKS = 20;

    private PassageGameTests() {
        throw new AssertionError("No PassageGameTests instances");
    }

    // In a lane.

    /**
     * Two closed lanes, each as wide as one animal, with one at each end that wants to go to the
     * other end. They stop before each other, wait for 5 seconds, and then both orders end.
     */
    public static void withNoWayBackTheOneThatWaitsEndsItsWaitInTime(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        layClosedLane(helper, 5, 1);
        layClosedLane(helper, 14, 2);
        EntityType<? extends Dinosaur> light = EntityInit.VELOCIRAPTOR.get();
        EntityType<? extends Dinosaur> heavy = EntityInit.TRICERATOPS.get();
        Meeting lights =
                new Meeting(
                        helper,
                        new Walker(helper, light, 5.5, 5.5, new BlockPos(18, FLOOR_Y, 5)),
                        new Walker(helper, light, 18.5, 5.5, new BlockPos(5, FLOOR_Y, 5)));
        Meeting heavies =
                new Meeting(
                        helper,
                        new Walker(helper, heavy, 5, 15, new BlockPos(18, FLOOR_Y, 14)),
                        new Walker(helper, heavy, 19, 15, new BlockPos(5, FLOOR_Y, 14)));
        helper.startSequence()
                .thenExecuteAfter(
                        STAND_TICKS,
                        () -> {
                            lights.begin();
                            heavies.begin();
                        })
                .thenWaitUntil(() -> {
                    lights.assertAllWaitedAndEnded();
                    heavies.assertAllWaitedAndEnded();
                })
                .thenSucceed();
    }

    /** The first one meets another head on, and one more comes behind it. */
    public static void aThirdOneBehindDoesNotJamItForEver(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        layClosedLane(helper, 11, 1);
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        Meeting meeting =
                new Meeting(
                        helper,
                        new Walker(helper, type, 7.5, 11.5, new BlockPos(18, FLOOR_Y, 11)),
                        new Walker(helper, type, 18.5, 11.5, new BlockPos(5, FLOOR_Y, 11)),
                        new Walker(helper, type, 4.5, 11.5, new BlockPos(18, FLOOR_Y, 11)));
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, meeting::begin)
                .thenWaitUntil(meeting::assertAllEnded)
                .thenSucceed();
    }

    /** It stands before a mate that rests, and gets on as little as that one. */
    public static void theOneThatWaitsUsesNoTryBeforeTheEnd(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        layClosedLane(helper, 11, 1);
        EntityType<? extends Dinosaur> type = EntityInit.DILOPHOSAURUS.get();
        Walker walker = new Walker(helper, type, 5.5, 11.5, new BlockPos(18, FLOOR_Y, 11));
        Dinosaur resting = stander(helper, type, 13.5, 11.5, Direction.EAST);
        Meeting meeting = new Meeting(helper, walker);
        Vec3 before = resting.position();
        helper.onEachTick(() -> assertApart(helper, walker.animal, resting));
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, meeting::begin)
                .thenWaitUntil(() -> helper.assertTrue(walker.hasUsedATry(), "it used no try yet"))
                .thenExecute(() -> {
                    walker.assertWaitedOnce();
                    helper.assertTrue(
                            resting.position().closerThan(before, LIGHT_TOUCH),
                            "the resting one was pushed to " + resting.position());
                })
                .thenSucceed();
    }

    /**
     * A mate walks at it in a closed lane. Each 3 seconds the test puts both back to the same two
     * places, one step apart, and they step up again, so the mate gets on for ever. The animal
     * waits for it for longer than 5 seconds, but not for ever: a minute at one place.
     */
    public static void aWaitAtOnePlaceEndsAlthoughTheOtherOneStepsOn(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        layClosedLane(helper, 11, 1);
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        // The one that was there first goes first.
        Walker mate = new Walker(helper, type, 16.5, 11.5, new BlockPos(2, FLOOR_Y, 11));
        Walker walker = new Walker(helper, type, 5.5, 11.5, new BlockPos(20, FLOOR_Y, 11));
        Meeting meeting = new Meeting(helper, walker, mate);
        int[] ticks = new int[1];
        List<Vec3> places = new ArrayList<>();
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, meeting::begin)
                .thenWaitUntil(() -> {
                    ticks[0]++;
                    if (ticks[0] % 60 == 0 && walker.waited > 0) {
                        if (places.isEmpty()) {
                            places.add(mate.animal.position().add(1, 0, 0));
                            places.add(walker.animal.position().subtract(1, 0, 0));
                        }
                        mate.animal.setPos(places.getFirst());
                        walker.animal.setPos(places.getLast());
                    }
                    walker.assertEnded();
                })
                .thenExecute(() ->
                        helper.assertTrue(
                                walker.waited > WAIT_TICKS + LOOK_TICKS,
                                walker.text("was in no such meeting")))
                .thenSucceed();
    }

    /**
     * An adult looks at the closed end of a lane, with a mate at rest right before it, and wants to
     * go out behind it. That mate is not in its way: it goes out backward at once.
     */
    public static void aMateBesideItsWayMakesNoWait(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        layWall(helper, 2, 2, 10, 14);
        layWall(helper, 2, 13, 10, 10);
        layWall(helper, 2, 13, 14, 14);
        EntityType<? extends Dinosaur> type = EntityInit.TRICERATOPS.get();
        Dinosaur resting = stander(helper, type, 5, 12.5, Direction.WEST);
        Walker walker = new Walker(helper, type, 9, 12.5, new BlockPos(20, FLOOR_Y, 12));
        WalkScenes.face(walker.animal, Direction.WEST.toYRot());
        Meeting meeting = new Meeting(helper, walker);
        helper.onEachTick(() -> assertApart(helper, walker.animal, resting));
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, meeting::begin)
                .thenWaitUntil(meeting::assertAllArrivedWithAllTries)
                .thenExecute(
                        () -> helper.assertTrue(walker.waited < LOOK_TICKS, walker.text("waited")))
                .thenSucceed();
    }

    /**
     * A Triceratops goes backward out of a long lane, on its own way. The Velociraptor in the
     * closed end stands behind it for more than 5 seconds. That one gets on, so the wait uses no
     * try.
     */
    public static void itWaitsAsLongAsTheOneBeforeItGoesOutBackward(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        layWall(helper, 1, 24, 9, 9);
        layWall(helper, 1, 24, 13, 13);
        layWall(helper, 1, 1, 10, 12);
        Walker walker =
                new Walker(
                        helper,
                        EntityInit.VELOCIRAPTOR.get(),
                        4,
                        11.5,
                        new BlockPos(44, FLOOR_Y, 5));
        Walker mate =
                new Walker(
                        helper,
                        EntityInit.TRICERATOPS.get(),
                        9,
                        11.5,
                        new BlockPos(40, FLOOR_Y, 18));
        WalkScenes.face(mate.animal, Direction.WEST.toYRot());
        Meeting meeting = new Meeting(helper, walker, mate);
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, meeting::begin)
                .thenWaitUntil(meeting::assertAllArrivedWithAllTries)
                .thenSucceed();
    }

    /**
     * In the lane with one player the wait ends too, and in the wall with two gaps nobody waits.
     */
    public static void aPlayerWhoStandsInTheLaneEndsTheWaitInTimeToo(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        layClosedLane(helper, 11, 2);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(helper.absoluteVec(new Vec3(12.5, FLOOR_Y, 12)));
        helper.getLevel().addFreshEntity(player);
        helper.runBeforeTestEnd(player::discard);
        Walker walker = gallimimusTo(helper, 5, new BlockPos(18, FLOOR_Y, 11));
        Meeting meeting = new Meeting(helper, walker);
        helper.onEachTick(() -> assertApart(helper, walker.animal, player));
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, meeting::begin)
                .thenWaitUntil(meeting::assertAllWaitedAndEnded)
                .thenExecute(player::discard)
                .thenSucceed();
    }

    /**
     * The player for whom it waits goes after 3 seconds, and another one stands there at once. It
     * waits for that one as long as for the first one, and uses no try before.
     */
    public static void aWaitForAnotherOneHasItsOwnTime(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        layClosedLane(helper, 11, 2);
        Vec3 place = helper.absoluteVec(new Vec3(12.5, FLOOR_Y, 12));
        Player first = helper.makeMockPlayer(GameType.SURVIVAL);
        Player second = helper.makeMockPlayer(GameType.SURVIVAL);
        first.setPos(place);
        second.setPos(place);
        helper.getLevel().addFreshEntity(first);
        helper.runBeforeTestEnd(first::discard);
        helper.runBeforeTestEnd(second::discard);
        Walker walker = gallimimusTo(helper, 5, new BlockPos(18, FLOOR_Y, 11));
        Meeting meeting = new Meeting(helper, walker);
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, meeting::begin)
                .thenWaitUntil(walker::assertWaitsNow)
                .thenIdle(60)
                .thenExecute(() -> {
                    first.discard();
                    helper.getLevel().addFreshEntity(second);
                })
                .thenExecuteFor(
                        WAIT_TICKS - 2 * LOOK_TICKS,
                        () -> helper.assertFalse(walker.hasUsedATry(), walker.text("used a try")))
                .thenWaitUntil(() -> helper.assertTrue(walker.hasUsedATry(), "it used no try yet"))
                .thenSucceed();
    }

    /**
     * The player goes in the last ticks of the 5 seconds. The way is free then, so the wait was not
     * in vain: the animal goes on and uses no try.
     */
    public static void aWaitWhoseEndFindsTheWayFreeUsesNoTry(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        layClosedLane(helper, 11, 2);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(helper.absoluteVec(new Vec3(12.5, FLOOR_Y, 12)));
        helper.getLevel().addFreshEntity(player);
        helper.runBeforeTestEnd(player::discard);
        Walker walker = gallimimusTo(helper, 5, new BlockPos(18, FLOOR_Y, 11));
        Meeting meeting = new Meeting(helper, walker);
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, meeting::begin)
                .thenWaitUntil(walker::assertWaitsNow)
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                meeting.stood >= WAIT_TICKS - 2, "it stood " + meeting.stood))
                .thenExecute(player::discard)
                .thenWaitUntil(meeting::assertAllArrivedWithAllTries)
                .thenSucceed();
    }

    /**
     * Two walk along a lane one behind the other, and a player stands before the first one. That
     * one gives its way up after 5 seconds. The one behind it is not blocked by the player but
     * stands in a queue, so it uses no try with it.
     */
    public static void whoStandsBehindOneThatWaitsUsesNoTryWithIt(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        layClosedLane(helper, 11, 1);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(helper.absoluteVec(new Vec3(16.5, FLOOR_Y, 11.5)));
        helper.getLevel().addFreshEntity(player);
        helper.runBeforeTestEnd(player::discard);
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        BlockPos goal = new BlockPos(20, FLOOR_Y, 11);
        Walker first = new Walker(helper, type, 9.5, 11.5, goal);
        Walker behind = new Walker(helper, type, 5.5, 11.5, goal);
        Meeting meeting = new Meeting(helper, first, behind);
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, meeting::begin)
                .thenWaitUntil(() -> helper.assertTrue(first.hasUsedATry(), "it used no try yet"))
                .thenExecuteFor(
                        WAIT_TICKS / 2,
                        () -> helper.assertFalse(behind.hasUsedATry(), behind.text("used a try")))
                .thenSucceed();
    }

    /**
     * Six stand one behind the other in a lane for one, each on its way to a place of its own.
     * After each one that comes out another player steps into the way out and stands there for 4.5
     * seconds. The queue gets on after each of them, so everybody comes through with all tries,
     * however long the last one waits.
     */
    public static void aQueueOfSixComesThroughAGapForOne(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        int row = 24;
        int gapX = 28;
        layWall(helper, 1, gapX, row - 1, row - 1);
        layWall(helper, 1, gapX, row + 1, row + 1);
        layWall(helper, 1, 1, row, row);
        Walker[] six = new Walker[6];
        for (int i = 0; i < six.length; i++) {
            BlockPos goal = new BlockPos(34, FLOOR_Y, row - 10 + 4 * i);
            double x = gapX - 3.5 - 4 * i;
            six[i] = new Walker(helper, EntityInit.VELOCIRAPTOR.get(), x, row + 0.5, goal);
        }
        Vec3 gap = helper.absoluteVec(new Vec3(gapX + 0.5, FLOOR_Y, row + 0.5));
        Player[] player = new Player[1];
        int[] ticks = new int[1];
        int[] through = {-1};
        helper.runBeforeTestEnd(() -> {
            if (player[0] != null) {
                player[0].discard();
            }
        });
        helper.onEachTick(() -> {
            if (player[0] != null) {
                if (++ticks[0] == WAIT_TICKS - LOOK_TICKS) {
                    player[0].discard();
                    player[0] = null;
                }
                return;
            }
            int now = 0;
            boolean isFree = true;
            AABB room = AABB.ofSize(gap.add(0, 1, 0), 1, 2, 1);
            for (Walker walker : six) {
                now += helper.relativeVec(walker.animal.position()).x > gapX + 1 ? 1 : 0;
                isFree &= boxesOf(walker.animal).stream().noneMatch(room::intersects);
            }
            if (isFree && now > through[0] && now < six.length) {
                through[0] = now;
                ticks[0] = 0;
                player[0] = helper.makeMockPlayer(GameType.SURVIVAL);
                player[0].setPos(gap);
                helper.getLevel().addFreshEntity(player[0]);
            }
        });
        // Out of the gap they are a crowd in open ground, and there they may press past each other.
        Predicate<Walker> isInLane = one -> helper.relativeVec(one.animal.position()).x < gapX + 1;
        Meeting meeting = new Meeting(helper, isInLane, six);
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, meeting::begin)
                .thenWaitUntil(meeting::assertAllArrivedWithAllTries)
                .thenSucceed();
    }

    /**
     * A wall comes into the lane inside its braking distance, with no word of a changed block. It
     * brakes in its next tick, and it stops before the wall.
     */
    public static void aWallSetBeforeItSlowsItInItsNextTick(GameTestHelper helper) {
        slowsAtOnce(
                helper,
                animal -> {
                    AABB box = helper.relativeAABB(animal.getBoundingBox());
                    int x = Mth.ceil(box.maxX);
                    for (BlockPos pos :
                            BlockPos.betweenClosed(
                                    new BlockPos(x, FLOOR_Y, 11),
                                    new BlockPos(x, FLOOR_Y + WALL_BLOCKS - 1, 13))) {
                        helper.getLevel()
                                .setBlock(
                                        helper.absolutePos(pos),
                                        Blocks.STONE.defaultBlockState(),
                                        Block.UPDATE_KNOWN_SHAPE);
                    }
                    return null;
                });
    }

    /** As a wall, a mate that steps into its lane slows it at once. */
    public static void aMateThatStepsBeforeItSlowsItInItsNextTick(GameTestHelper helper) {
        slowsAtOnce(
                helper,
                animal -> {
                    EntityType<? extends Dinosaur> type = EntityInit.TYRANNOSAURUS_REX.get();
                    Dinosaur mate = stander(helper, type, 16, 12.5, Direction.EAST);
                    double front =
                            boxesOf(animal).stream()
                                    .mapToDouble(box -> box.maxX)
                                    .max()
                                    .orElseThrow();
                    double back =
                            boxesOf(mate).stream().mapToDouble(box -> box.minX).min().orElseThrow();
                    double x = mate.getX() + front + NEAR_BLOCKS - back;
                    mate.setPos(x, mate.getY(), mate.getZ());
                    return mate;
                });
    }

    /**
     * Lets a Tyrannosaurus walk along a lane and puts something right before it.
     *
     * @param obstacle puts it before the animal; it returns the other body, or null for a wall
     */
    private static void slowsAtOnce(
            GameTestHelper helper, Function<Dinosaur, @Nullable Dinosaur> obstacle) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        layClosedLane(helper, 11, 3);
        EntityType<? extends Dinosaur> type = EntityInit.TYRANNOSAURUS_REX.get();
        Walker walker = new Walker(helper, type, 6, 12.5, new BlockPos(19, FLOOR_Y, 12));
        Dinosaur animal = walker.animal;
        double[] pace = new double[1];
        Dinosaur[] mate = new Dinosaur[1];
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, walker::send)
                .thenWaitUntil(() -> {
                    double before = pace[0];
                    pace[0] = animal.ownMoveControl().ownMove();
                    helper.assertTrue(pace[0] > 0 && pace[0] == before, "it speeds up");
                    double front = animal.getBoundingBox().maxX;
                    double toBlock = Mth.ceil(front) - front;
                    helper.assertTrue(
                            toBlock > pace[0] && toBlock < NEAR_BLOCKS, "no wall fits now");
                })
                .thenExecute(() -> mate[0] = obstacle.apply(animal))
                .thenExecuteAfter(
                        1,
                        () -> {
                            double now = animal.ownMoveControl().ownMove();
                            helper.assertTrue(now < pace[0], "it goes on at " + now);
                        })
                .thenExecuteAfter(
                        WAIT_TICKS / 2,
                        () -> {
                            if (mate[0] != null) {
                                assertApart(helper, animal, mate[0]);
                            }
                            helper.assertTrue(
                                    helper.getLevel()
                                            .noBlockCollision(animal, animal.getBoundingBox()),
                                    "it is in the wall");
                        })
                .thenSucceed();
    }

    /** A mate that rests stands in the middle gap of a wall. The animal takes the gap beside it. */
    public static void anotherGapIsTakenAtOnceWhenAMateStandsInOne(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        layWallWithTwoGaps(helper);
        Dinosaur resting = stander(helper, EntityInit.GALLIMIMUS.get(), 12.5, 12, Direction.SOUTH);
        Walker walker = gallimimusTo(helper, 4, new BlockPos(20, FLOOR_Y, 11));
        Meeting meeting = new Meeting(helper, walker);
        helper.onEachTick(() -> assertApart(helper, walker.animal, resting));
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, meeting::begin)
                .thenWaitUntil(meeting::assertAllArrivedWithAllTries)
                .thenSucceed();
    }

    /**
     * Two alike walk at each other through the middle gap of the wall. The one with the lower id
     * goes on, and the other one takes the gap beside it at once.
     */
    public static void sameNeedAndWeightIsSettledByTheId(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        layWallWithTwoGaps(helper);
        Walker first = gallimimusTo(helper, 3, new BlockPos(21, FLOOR_Y, 11));
        Walker second = gallimimusTo(helper, 22, new BlockPos(3, FLOOR_Y, 11));
        Meeting meeting = new Meeting(helper, first, second);
        double[] aside = new double[1];
        helper.onEachTick(() -> {
            double z = helper.relativeVec(first.animal.position()).z;
            helper.assertTrue(Math.abs(z - 12) < 1.5, "the first one makes room, at " + z);
            double other = helper.relativeVec(second.animal.position()).z;
            aside[0] = Math.max(aside[0], Math.abs(other - 12));
        });
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, meeting::begin)
                .thenWaitUntil(meeting::assertAllArrivedWithAllTries)
                .thenExecute(() ->
                        helper.assertTrue(
                                aside[0] > 4, "the second one went only " + aside[0] + " aside"))
                .thenSucceed();
    }

    /**
     * The one wants to the closed end of a lane, and the other one comes from there. The one that
     * wants in goes first by its id, and the other one has no way back. Both stand for 5 seconds,
     * and then each does what it can.
     */
    public static void whenNeitherGetsOnFor100TicksBothSeekAnotherWayOrEnd(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        layWall(helper, 8, 22, 10, 10);
        layWall(helper, 8, 22, 13, 13);
        layWall(helper, 22, 22, 11, 12);
        Walker west = gallimimusTo(helper, 10, new BlockPos(19, FLOOR_Y, 11));
        Walker east = gallimimusTo(helper, 19, new BlockPos(4, FLOOR_Y, 11));
        Meeting meeting = new Meeting(helper, west, east);
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, meeting::begin)
                .thenWaitUntil(meeting::assertAllEnded)
                .thenSucceed();
    }

    /**
     * A pair of each species walks at each other through a lane as wide as one of them. They meet
     * in its middle. One of them goes on and arrives. The other one goes back once, out of the
     * lane, and arrives after it or says that there is no way. Walls across the field leave no
     * other way than the lane.
     */
    public static void twoHeadOnInALaneForOne(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        List<EntityType<? extends Dinosaur>> species =
                List.of(
                        EntityInit.VELOCIRAPTOR.get(),
                        EntityInit.TYRANNOSAURUS_REX.get(),
                        EntityInit.GALLIMIMUS.get(),
                        EntityInit.TRICERATOPS.get(),
                        EntityInit.DILOPHOSAURUS.get(),
                        EntityInit.PARASAUROLOPHUS.get(),
                        EntityInit.BRACHIOSAURUS.get());
        List<HeadOn> pairs = new ArrayList<>();
        for (int i = 0; i < species.size(); i++) {
            // Two columns of strips, 28 rows each. The last one has the rest of its column.
            int x = i / 4 * 56;
            int firstRow = i % 4 * 28;
            boolean isLast = i == species.size() - 1;
            int lastRow = isLast ? WalkScenes.FIELD_BLOCKS - 1 : firstRow + 27;
            int row = lastRow - 13;
            layOnlyLane(helper, x + 18, x + 37, row, rowsOf(species.get(i)), firstRow, lastRow);
            pairs.add(
                    new HeadOn(
                            walkerInLane(helper, species.get(i), x + 12, row, x + 50),
                            walkerInLane(helper, species.get(i), x + 44, row, x + 6)));
        }
        Meeting[] meetings =
                pairs.stream()
                        .map(pair -> new Meeting(helper, pair.first, pair.second))
                        .toArray(Meeting[]::new);
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, () -> List.of(meetings).forEach(Meeting::begin))
                .thenWaitUntil(() -> List.of(meetings).forEach(Meeting::assertAllEnded))
                .thenExecute(() -> pairs.forEach(HeadOn::assertOneWentBackOnce))
                .thenSucceed();
    }

    /** Both weigh the same. The hungry one goes on, although its id is the higher one. */
    public static void bothInsideOneBacksOut(GameTestHelper helper) {
        EntityType<? extends Dinosaur> type = EntityInit.TRICERATOPS.get();
        WalkScenes.removeLeftoverDinosaurs(helper);
        layOnlyLane(helper, 40, 63, LANE_ROW, rowsOf(type), 0, WalkScenes.FIELD_BLOCKS - 1);
        Walker full = walkerInLane(helper, type, 46, LANE_ROW, 75);
        Walker hungry = walkerInLane(helper, type, 58, LANE_ROW, 28);
        PreyGameTests.setHunger(hungry.animal, 0.5F);
        Meeting meeting = new Meeting(helper, hungry, full);
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, meeting::begin)
                .thenWaitUntil(meeting::assertAllEnded)
                .thenExecute(new HeadOn(hungry, full)::assertSecondWentBackOnce)
                .thenSucceed();
    }

    /**
     * It has to go back 15 blocks, which takes it more than 5 seconds. It uses no try on the way,
     * and the other one, which waits as long, uses none at all.
     */
    public static void aWayBackOfMoreThan100TicksIsNotTimedOutWhileItGetsOn(GameTestHelper helper) {
        HeadOn pair = farInALane(helper);
        Meeting meeting = new Meeting(helper, pair.first, pair.second);
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, meeting::begin)
                .thenWaitUntil(
                        () -> helper.assertTrue(pair.second.back.ends == 1, "it is not out yet"))
                .thenExecute(() -> {
                    int ticks = pair.second.back.ticks;
                    helper.assertTrue(ticks > WAIT_TICKS, "it went back only " + ticks + " ticks");
                    helper.assertFalse(pair.second.hasUsedATry(), pair.second.text("used a try"));
                })
                .thenWaitUntil(meeting::assertAllEnded)
                .thenExecute(pair.first::assertArrivedWithAllTries)
                .thenExecute(pair::assertSecondWentBackOnce)
                .thenSucceed();
    }

    /**
     * On its way back it comes nearer to its goal than before, as after a push. That gives the
     * order all its tries and its next way back, but not one for this meeting.
     */
    public static void anAwardInsideTheWayBackPermitsNoSecondOne(GameTestHelper helper) {
        HeadOn pair = farInALane(helper);
        Meeting meeting = new Meeting(helper, pair.first, pair.second);
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, meeting::begin)
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                pair.second.back.isOn && pair.second.back.ticks > STAND_TICKS,
                                "it is not on its way back"))
                .thenExecute(() -> {
                    OrderProgress order = pair.second.animal.orderProgress();
                    long now = helper.getLevel().getGameTime();
                    order.useTry(now);
                    order.noteWayLeft(AWARDED_BLOCKS, 2, now);
                    helper.assertValueEqual(order.triesLeft(), ALL_TRIES, "its tries");
                })
                .thenWaitUntil(meeting::assertAllEnded)
                .thenExecute(pair::assertSecondWentBackOnce)
                .thenSucceed();
    }

    /**
     * On its way back for the first one it gets another order, to a place a few blocks before it,
     * and a wall comes behind it. That way back fails, but the new order has nothing to do with it:
     * it keeps its tries.
     */
    public static void aWayBackThatFailsUsesNoTryOfTheNextOrder(GameTestHelper helper) {
        HeadOn pair = farInALane(helper);
        Walker walker = pair.second;
        Dinosaur animal = walker.animal;
        FenceAwareNavigation navigation = (FenceAwareNavigation) animal.getNavigation();
        Meeting meeting = new Meeting(helper, pair.first, walker);
        int[] oldOrder = new int[1];
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, meeting::begin)
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                walker.back.isOn && walker.back.ticks > WAIT_TICKS / 2,
                                "it is not on its way back"))
                .thenExecute(() -> {
                    oldOrder[0] = animal.orderProgress().order();
                    double x = helper.relativeVec(animal.position()).x;
                    int wall = Mth.floor(x - Trunk.reach(animal)) - 2;
                    int lastRow = LANE_ROW + rowsOf(EntityInit.TRICERATOPS.get()) - 1;
                    layWall(helper, wall, wall, LANE_ROW, lastRow);
                    BlockPos goal = new BlockPos(Mth.floor(x) + 1, FLOOR_Y, LANE_ROW);
                    BlockPos place = helper.absolutePos(goal);
                    BrainUtil.setMemory(
                            animal, MemoryModuleType.WALK_TARGET, new WalkTarget(place, 1, 0));
                    navigation.moveTo(navigation.createPath(place, 0), 1);
                })
                .thenWaitUntil(
                        () -> helper.assertFalse(navigation.isBackingOut(), "it still goes back"))
                .thenExecuteFor(
                        LOOK_TICKS,
                        () -> {
                            OrderProgress order = animal.orderProgress();
                            helper.assertTrue(order.order() != oldOrder[0], "no new order");
                            helper.assertValueEqual(order.triesLeft(), ALL_TRIES, "its tries");
                        })
                .thenSucceed();
    }

    /**
     * A pair walks at each other through a corridor in which one can pass beside the other, and
     * neither can turn round. Nobody goes backward: the second one walks round the first.
     */
    public static void twoHeadOnWhereBothFitPassWithNoStepBack(GameTestHelper helper) {
        EntityType<? extends Dinosaur> type = EntityInit.TRICERATOPS.get();
        WalkScenes.removeLeftoverDinosaurs(helper);
        int rows = 8;
        layOnlyLane(helper, 30, 73, LANE_ROW, rows, 0, WalkScenes.FIELD_BLOCKS - 1);
        double z = LANE_ROW + rows / 2.0;
        int goalRow = LANE_ROW + rows / 2 - 1;
        Walker first = new Walker(helper, type, 40, z, new BlockPos(80, FLOOR_Y, goalRow));
        Walker second = new Walker(helper, type, 63, z, new BlockPos(23, FLOOR_Y, goalRow));
        Meeting meeting = new Meeting(helper, first, second);
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, meeting::begin)
                .thenWaitUntil(meeting::assertAllArrivedWithAllTries)
                .thenExecute(() -> {
                    helper.assertValueEqual(first.back.starts, 0, first.text("went back"));
                    helper.assertValueEqual(second.back.starts, 0, second.text("went back"));
                })
                .thenSucceed();
    }

    /** Two adults in a long lane. The second one stands 15 blocks before the end behind it. */
    private static HeadOn farInALane(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        EntityType<? extends Dinosaur> type = EntityInit.TRICERATOPS.get();
        layOnlyLane(helper, 34, 69, LANE_ROW, rowsOf(type), 0, WalkScenes.FIELD_BLOCKS - 1);
        Walker first = walkerInLane(helper, type, 58, LANE_ROW, 23);
        return new HeadOn(first, walkerInLane(helper, type, 49, LANE_ROW, 78));
    }

    private static Walker walkerInLane(
            GameTestHelper helper,
            EntityType<? extends Dinosaur> type,
            double x,
            int firstRow,
            int goalX) {
        double z = firstRow + rowsOf(type) / 2.0;
        return new Walker(helper, type, x, z, new BlockPos(goalX, FLOOR_Y, firstRow));
    }

    /** Returns how wide a lane for one adult is, in rows of blocks. */
    private static int rowsOf(EntityType<? extends Dinosaur> type) {
        return Mth.ceil(type.getWidth());
    }

    /** Two that meet in a lane for one. */
    private record HeadOn(Walker first, Walker second) {
        /** The one goes back once, out of the lane. The other one never does, and arrives first. */
        void assertOneWentBackOnce() {
            if (this.first.back.starts > 0) {
                new HeadOn(this.second, this.first).assertSecondWentBackOnce();
            } else {
                this.assertSecondWentBackOnce();
            }
        }

        void assertSecondWentBackOnce() {
            GameTestHelper helper = this.first.helper;
            this.first.assertArrived();
            helper.assertValueEqual(this.first.back.starts, 0, this.first.text("went back"));
            helper.assertValueEqual(this.second.back.starts, 1, this.second.text("went back"));
            helper.assertTrue(
                    this.second.animal.orderProgress().answer() == Answer.NO_WAY
                            || this.first.endedAt < this.second.endedAt,
                    this.second.text("came at " + this.second.endedAt + ", before the first one"));
        }
    }

    private static Walker gallimimusTo(GameTestHelper helper, double x, BlockPos goal) {
        return new Walker(helper, EntityInit.GALLIMIMUS.get(), x, 12, goal);
    }

    // In open ground.

    /**
     * A pair of each species, 20 blocks apart, walks at each other. All arrive with all tries, and
     * in no tick is the trunk of one in the other.
     */
    public static void twoInOpenGroundStandSideBySideWithNoTrunkInTheOther(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        List<Meeting> meetings = new ArrayList<>();
        // Each large species has smaller ones beside it.
        List<EntityType<? extends Dinosaur>> species =
                List.of(
                        EntityInit.VELOCIRAPTOR.get(),
                        EntityInit.BRACHIOSAURUS.get(),
                        EntityInit.DILOPHOSAURUS.get(),
                        EntityInit.TYRANNOSAURUS_REX.get(),
                        EntityInit.GALLIMIMUS.get(),
                        EntityInit.TRICERATOPS.get(),
                        EntityInit.PARASAUROLOPHUS.get());
        for (int i = 0; i < species.size(); i++) {
            int row = 8 + 16 * i;
            EntityType<? extends Dinosaur> type = species.get(i);
            meetings.add(
                    new Meeting(
                            helper,
                            new Walker(
                                    helper, type, 17.5, row + 0.5, new BlockPos(44, FLOOR_Y, row)),
                            new Walker(
                                    helper,
                                    type,
                                    37.5,
                                    row + 0.5,
                                    new BlockPos(10, FLOOR_Y, row))));
        }
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, () -> meetings.forEach(Meeting::begin))
                .thenWaitUntil(() -> meetings.forEach(Meeting::assertAllArrivedWithAllTries))
                .thenSucceed();
    }

    /**
     * Three adults rest in a row, 3 blocks apart, right across its way, and the ground on both
     * sides is free. The way round one of them leads over the next one. It goes round all of them
     * at once.
     */
    public static void aRowOfThreeThatRestIsGoneRound(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        List<Dinosaur> row = new ArrayList<>();
        for (int z = 9; z <= 15; z += 3) {
            row.add(stander(helper, EntityInit.TRICERATOPS.get(), 12, z, Direction.EAST));
        }
        Walker walker = gallimimusTo(helper, 3, new BlockPos(21, FLOOR_Y, 11));
        Meeting meeting = new Meeting(helper, walker);
        helper.onEachTick(
                () -> row.forEach(resting -> assertApart(helper, walker.animal, resting)));
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, meeting::begin)
                .thenWaitUntil(meeting::assertAllArrivedWithAllTries)
                .thenExecute(
                        () -> helper.assertTrue(walker.waited < LOOK_TICKS, walker.text("waited")))
                .thenSucceed();
    }

    /**
     * A mate comes to rest right behind its goal when it has less than its radius to go, and leaves
     * after a while. The animal asks no way round, keeps its path and arrives.
     */
    public static void soNearItsGoalItGoesNoWayRound(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        EntityType<? extends Dinosaur> type = EntityInit.TRICERATOPS.get();
        BlockPos goal = new BlockPos(10, FLOOR_Y, 11);
        Dinosaur mate = stander(helper, type, 5, 20, Direction.EAST);
        Vec3 away = mate.position();
        Walker walker = new Walker(helper, type, 3, 12, goal);
        Meeting meeting = new Meeting(helper, walker);
        PathNavigation navigation = walker.animal.getNavigation();
        Path[] path = new Path[1];
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, meeting::begin)
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                helper.relativeVec(walker.animal.position()).x > goal.getX() - 3,
                                "it is not near its goal yet"))
                .thenExecute(() -> {
                    path[0] = navigation.getPath();
                    mate.setPos(helper.absoluteVec(new Vec3(goal.getX() + 3, FLOOR_Y, 12)));
                })
                .thenIdle(LOOK_TICKS)
                .thenExecute(() -> {
                    helper.assertTrue(navigation.getPath() == path[0], "it has another path");
                    // As long as it goes round somebody, no search gives it the path in use back.
                    helper.assertTrue(
                            navigation.createPath(helper.absolutePos(goal), 0) == path[0],
                            "it asked a way round");
                    mate.setPos(away);
                })
                .thenWaitUntil(meeting::assertAllArrivedWithAllTries)
                .thenSucceed();
    }

    /**
     * It went round a mate that still rests there. On its next walk it gets the path in use back
     * when it asks for the same one, as each animal does.
     */
    public static void theNextWalkKnowsNothingOfTheOneThatItWentRound(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        stander(helper, EntityInit.GALLIMIMUS.get(), 9, 12, Direction.SOUTH);
        Walker walker = gallimimusTo(helper, 3, new BlockPos(15, FLOOR_Y, 11));
        Meeting meeting = new Meeting(helper, walker);
        BlockPos next = new BlockPos(20, FLOOR_Y, 18);
        PathNavigation navigation = walker.animal.getNavigation();
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, meeting::begin)
                .thenWaitUntil(meeting::assertAllArrivedWithAllTries)
                .thenExecute(() -> walker.send(next))
                .thenIdle(LOOK_TICKS)
                .thenExecute(() -> {
                    helper.assertFalse(navigation.isDone(), "it is on no walk");
                    helper.assertTrue(
                            navigation.createPath(helper.absolutePos(next), 0)
                                    == navigation.getPath(),
                            "the same goal gets a new search");
                })
                .thenSucceed();
    }

    /**
     * Two ranks of three, as near to each other as they can walk. As soon as all are on their way
     * none of them stops.
     */
    public static void thoseWhoGoTheSameWayWalkSideBySideWithNoStop(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        EntityType<? extends Dinosaur> type = EntityInit.GALLIMIMUS.get();
        List<Walker> herd = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            int x = i < 3 ? 8 : 4;
            int z = 9 + 2 * (i % 3);
            herd.add(new Walker(helper, type, x, z, new BlockPos(x + 40, FLOOR_Y, z - 1)));
        }
        Meeting meeting = new Meeting(helper, herd.toArray(Walker[]::new));
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, meeting::begin)
                .thenIdle(SET_OFF_TICKS)
                .thenExecuteFor(160, () -> herd.forEach(Walker::assertWalks))
                .thenWaitUntil(meeting::assertAllArrivedWithAllTries)
                .thenSucceed();
    }

    /**
     * Two crowds of eight walk through each other in open ground, as near to each other as they can
     * walk. Nobody finds a way round all who come, and still they arrive in time; one of them may
     * give up. When each one waited for the others, four were still on their way after 650 ticks.
     */
    public static void twoCrowdsComeThroughEachOther(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        EntityType<? extends Dinosaur> type = EntityInit.GALLIMIMUS.get();
        List<Walker> all = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            int back = 4 * (i / 4);
            int z = 6 + 2 * (i % 4);
            all.add(new Walker(helper, type, 16 - back, z, new BlockPos(48 - back, FLOOR_Y, z)));
            all.add(new Walker(helper, type, 36 + back, z, new BlockPos(4 + back, FLOOR_Y, z)));
        }
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, () -> all.forEach(Walker::send))
                .thenWaitUntil(() -> {
                    long arrived = all.stream().filter(Walker::hasArrived).count();
                    helper.assertTrue(arrived >= all.size() - 1, "only " + arrived + " arrived");
                })
                .thenSucceed();
    }

    /**
     * Two swap their places over 22 blocks. The wall between them has one opening 4 wide, 6 blocks
     * from one of them: that is a journey of the cost scene ({@link WalkCostGameTests}).
     */
    public static void twoVelociraptorsSwapPlacesThroughOneOpening(GameTestHelper helper) {
        swapPlaces(helper, EntityInit.VELOCIRAPTOR.get(), 0.5);
    }

    private static void swapPlaces(
            GameTestHelper helper, EntityType<? extends Dinosaur> type, double middle) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        BlockPos west = new BlockPos(5, FLOOR_Y, 40);
        BlockPos east = new BlockPos(27, FLOOR_Y, 40);
        layWall(helper, 22, 22, 10, 38);
        layWall(helper, 22, 22, 43, 71);
        double z = west.getZ() + middle;
        Meeting meeting =
                new Meeting(
                        helper,
                        new Walker(helper, type, west.getX() + middle, z, east),
                        new Walker(helper, type, east.getX() + middle, z, west));
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, meeting::begin)
                .thenWaitUntil(meeting::assertAllArrived)
                .thenSucceed();
    }

    /**
     * A Velociraptor sits on a cow beside its way, and steers that: the game then gives the way of
     * the cow for that of the Velociraptor. The animal walks past the two.
     */
    public static void itWalksPastOneThatRidesACow(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        Mob cow = helper.spawnWithNoFreeWill(EntityTypes.COW, new BlockPos(12, FLOOR_Y, 15));
        helper.runBeforeTestEnd(cow::discard);
        Dinosaur rider = stander(helper, EntityInit.VELOCIRAPTOR.get(), 12.5, 15.5, Direction.EAST);
        helper.assertTrue(rider.startRiding(cow, true, true), "it does not ride");
        Walker walker = gallimimusTo(helper, 5, new BlockPos(20, FLOOR_Y, 11));
        Meeting meeting = new Meeting(helper, walker);
        helper.startSequence()
                .thenExecuteAfter(
                        STAND_TICKS,
                        () -> {
                            helper.assertTrue(
                                    rider.getNavigation() == cow.getNavigation(),
                                    "it does not steer the cow");
                            meeting.begin();
                        })
                .thenWaitUntil(meeting::assertAllArrivedWithAllTries)
                .thenExecute(cow::discard)
                .thenSucceed();
    }

    /**
     * The other one stands at the goal, but it has an order: it is only about to go. The walk to
     * there does not end before it. It waits, and goes on to its goal when the other one is gone.
     */
    public static void aStrollToAPlaceThatAnotherOneLeavesGoesOnToIt(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        EntityType<? extends Dinosaur> type = EntityInit.TRICERATOPS.get();
        Dinosaur leaving = stander(helper, type, 17, 12, Direction.NORTH);
        BlockPos away = new BlockPos(17, FLOOR_Y, 3);
        Walker walker = new Walker(helper, type, 5, 12, new BlockPos(17, FLOOR_Y, 11));
        Meeting meeting = new Meeting(helper, walker);
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, meeting::begin)
                .thenWaitUntil(() -> {
                    double x = helper.relativeVec(walker.animal.position()).x;
                    helper.assertTrue(x > 10, "it is only at x " + x);
                })
                .thenExecute(() -> {
                    BlockPos goal = helper.absolutePos(away);
                    long now = helper.getLevel().getGameTime();
                    leaving.orderProgress().begin("the way out", null, goal, now);
                })
                .thenWaitUntil(walker::assertWaitsNow)
                .thenExecute(() -> LandPathGameTests.findPath(helper, leaving, away))
                .thenWaitUntil(walker::assertArrivedWithAllTries)
                .thenExecute(walker::assertAtGoal)
                .thenSucceed();
    }

    /** A walk to no act is over before the animal that stands at its goal. */
    public static void aStrollToATakenPlaceEndsBeforeIt(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        EntityType<? extends Dinosaur> type = EntityInit.TRICERATOPS.get();
        BlockPos goal = new BlockPos(17, FLOOR_Y, 11);
        Dinosaur resting = stander(helper, type, 17, 12, Direction.NORTH);
        Walker walker = new Walker(helper, type, 5, 12, goal);
        Meeting meeting = new Meeting(helper, walker);
        helper.onEachTick(() -> assertApart(helper, walker.animal, resting));
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, meeting::begin)
                .thenWaitUntil(walker::assertArrivedWithAllTries)
                .thenSucceed();
    }

    /** A feeder at the end of a lane, and a mate that stands at it: no bite, and no arrival. */
    public static void aMealBehindAStandingAnimalIsNoArrival(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        layClosedLane(helper, 11, 2);
        Meal.placeFeeder(helper, new BlockPos(20, FLOOR_Y, 11), Items.WHEAT);
        Dinosaur resting = stander(helper, EntityInit.TRICERATOPS.get(), 17.5, 12, Direction.EAST);
        Meal meal =
                new Meal(
                        helper,
                        EntityInit.GALLIMIMUS.get(),
                        new BlockPos(5, FLOOR_Y, 11),
                        Direction.EAST);
        // The number of its walk to the feeder. After that walk it eats what else it finds.
        int[] order = new int[1];
        int[] waited = new int[1];
        helper.startSequence()
                .thenExecute(meal::start)
                .thenWaitUntil(meal::assertKnowsFeeder)
                .thenExecute(meal::makeHungry)
                .thenWaitUntil(() -> {
                    helper.assertTrue(meal.animal().walkAim() != null, "it goes to no feeder");
                    order[0] = meal.animal().orderProgress().order();
                })
                .thenExecuteFor(
                        WAIT_TICKS + LADDER_TICKS,
                        () -> {
                            assertApart(helper, meal.animal(), resting);
                            OrderProgress now = meal.animal().orderProgress();
                            if (now.order() == order[0]) {
                                helper.assertFalse(meal.isEating(), "it eats through its mate");
                                helper.assertTrue(
                                        now.answer() != Answer.ARRIVED, "its walk is over");
                                waited[0] += now.answer() == Answer.WAITING ? 1 : 0;
                            }
                        })
                .thenExecute(() -> {
                    helper.assertTrue(
                            waited[0] >= WAIT_TICKS - LOOK_TICKS, "it waited only " + waited[0]);
                    meal.end();
                })
                .thenSucceed();
    }

    // The scenes.

    /** Lays a lane from west to east with both ends closed. */
    private static void layClosedLane(GameTestHelper helper, int firstRow, int rows) {
        layWall(helper, 1, 22, firstRow - 1, firstRow - 1);
        layWall(helper, 1, 22, firstRow + rows, firstRow + rows);
        layWall(helper, 1, 1, firstRow, firstRow + rows - 1);
        layWall(helper, 22, 22, firstRow, firstRow + rows - 1);
    }

    /**
     * Lays such a lane with both ends open. At each end a wall goes from one row to another, across
     * the field: no way leads round the lane.
     *
     * @param rows how wide it is
     */
    private static void layOnlyLane(
            GameTestHelper helper,
            int firstX,
            int lastX,
            int firstRow,
            int rows,
            int firstWallRow,
            int lastWallRow) {
        int lastRow = firstRow + rows - 1;
        layWall(helper, firstX, lastX, firstRow - 1, firstRow - 1);
        layWall(helper, firstX, lastX, lastRow + 1, lastRow + 1);
        for (int x : new int[] {firstX, lastX}) {
            layWall(helper, x, x, firstWallRow, firstRow - 1);
            layWall(helper, x, x, lastRow + 1, lastWallRow);
        }
    }

    /** Lays a wall from north to south with a gap 2 wide in its middle and one to the north. */
    private static void layWallWithTwoGaps(GameTestHelper helper) {
        layWall(helper, 12, 12, 0, 2);
        layWall(helper, 12, 12, 5, 10);
        layWall(helper, 12, 12, 13, 23);
    }

    private static void layWall(
            GameTestHelper helper, int firstX, int lastX, int firstZ, int lastZ) {
        for (BlockPos pos :
                BlockPos.betweenClosed(
                        new BlockPos(firstX, FLOOR_Y, firstZ),
                        new BlockPos(lastX, FLOOR_Y + WALL_BLOCKS - 1, lastZ))) {
            helper.setBlock(pos, Blocks.STONE);
        }
    }

    /** Puts an adult with no order somewhere: it stands there. */
    private static Dinosaur stander(
            GameTestHelper helper,
            EntityType<? extends Dinosaur> type,
            double x,
            double z,
            Direction facing) {
        BlockPos place = BlockPos.containing(x, FLOOR_Y, z);
        Dinosaur animal = LandPathGameTests.walker(helper, type, place, 1);
        animal.setPos(helper.absoluteVec(new Vec3(x, FLOOR_Y, z)));
        WalkScenes.face(animal, facing.toYRot());
        return animal;
    }

    /** One animal, which walks to its goal and faces it from the start. */
    private static final class Walker {
        private final GameTestHelper helper;
        private final Dinosaur animal;
        private final BlockPos goal;
        private final BackWatch back;

        /** The tick in which its order was over for the first time; 0 before that. */
        private long endedAt;

        /** The ticks in which nobody of its meeting had moved when it used its first try. */
        private int stoodBeforeTry;

        private int waited;
        private int fewestTries = ALL_TRIES;

        Walker(
                GameTestHelper helper,
                EntityType<? extends Dinosaur> type,
                double x,
                double z,
                BlockPos goal) {
            this.helper = helper;
            this.goal = goal;
            Direction facing = goal.getX() > x ? Direction.EAST : Direction.WEST;
            this.animal = stander(helper, type, x, z, facing);
            this.back = new BackWatch(this.animal);
            MoveMetrics.noStandingTurn(helper, this.animal);
        }

        void send() {
            this.send(this.goal);
        }

        /** Its walk target keeps the order alive through its tries, as that of a behaviour does. */
        void send(BlockPos to) {
            BlockPos place = this.helper.absolutePos(to);
            BrainUtil.setMemory(
                    this.animal, MemoryModuleType.WALK_TARGET, new WalkTarget(place, 1, 0));
            LandPathGameTests.findPath(this.helper, this.animal, to);
        }

        void watch(int stood) {
            OrderProgress order = this.animal.orderProgress();
            if (order.isRunning()) {
                this.stoodBeforeTry = this.hasUsedATry() ? this.stoodBeforeTry : stood;
                this.fewestTries = Math.min(this.fewestTries, order.triesLeft());
            }
            this.waited += order.answer() == Answer.WAITING ? 1 : 0;
            boolean isOver = order.answer() == Answer.ARRIVED || order.answer() == Answer.NO_WAY;
            if (isOver && this.endedAt == 0) {
                this.endedAt = this.helper.getTick();
            }
            this.back.tick();
        }

        boolean hasUsedATry() {
            return this.fewestTries < ALL_TRIES;
        }

        void assertWaitedOnce() {
            this.helper.assertTrue(
                    Math.abs(this.stoodBeforeTry - WAIT_TICKS) <= LOOK_TICKS,
                    this.text("used a try after " + this.stoodBeforeTry + " ticks of standing"));
        }

        void assertWalks() {
            OrderProgress order = this.animal.orderProgress();
            this.helper.assertTrue(
                    order.answer() == Answer.WALKING && this.animal.ownMoveControl().ownMove() > 0,
                    this.text("stops, " + order.answer()));
        }

        void assertEnded() {
            Answer answer = this.animal.orderProgress().answer();
            this.helper.assertTrue(
                    answer == Answer.ARRIVED || answer == Answer.NO_WAY,
                    this.text("goes on: " + answer));
        }

        boolean hasArrived() {
            return this.animal.orderProgress().answer() == Answer.ARRIVED;
        }

        void assertArrived() {
            Answer answer = this.animal.orderProgress().answer();
            this.helper.assertTrue(answer == Answer.ARRIVED, this.text("did not come: " + answer));
        }

        void assertWaitsNow() {
            Answer answer = this.animal.orderProgress().answer();
            this.helper.assertTrue(answer == Answer.WAITING, this.text("waits not: " + answer));
        }

        /** The goal is the first cell of the body, which is 2 cells wide. */
        void assertAtGoal() {
            Vec3 at = this.helper.relativeVec(this.animal.position());
            double left = Math.hypot(at.x - this.goal.getX() - 1, at.z - this.goal.getZ() - 1);
            this.helper.assertTrue(left < 1.5, this.text("ended %.1f before it".formatted(left)));
        }

        void assertArrivedWithAllTries() {
            this.assertArrived();
            this.helper.assertFalse(this.hasUsedATry(), this.text("used a try"));
        }

        private String text(String what) {
            return "%s at %s to %s %s; it waited %d ticks"
                    .formatted(
                            this.animal.getType().toShortString(),
                            this.helper.relativeVec(this.animal.position()),
                            this.goal.toShortString(),
                            what,
                            this.waited);
        }
    }

    /** Animals that come into each other's way. */
    private static final class Meeting {
        private final List<Walker> walkers;

        /** The ticks since one of them moved. */
        private int stood;

        Meeting(GameTestHelper helper, Walker... walkers) {
            this(helper, walker -> true, walkers);
        }

        /**
         * @param staysApart for which walkers no trunk may be in the one of another such walker
         */
        Meeting(GameTestHelper helper, Predicate<Walker> staysApart, Walker... walkers) {
            this.walkers = List.of(walkers);
            helper.onEachTick(() -> {
                boolean moves = false;
                for (Walker walker : walkers) {
                    moves |= walker.animal.ownMoveControl().ownMove() != 0;
                }
                this.stood = moves ? 0 : this.stood + 1;
                this.walkers.forEach(walker -> walker.watch(this.stood));
                for (int i = 0; i < walkers.length; i++) {
                    for (int j = 0; j < i; j++) {
                        if (staysApart.test(walkers[i]) && staysApart.test(walkers[j])) {
                            assertApart(helper, walkers[i].animal, walkers[j].animal);
                        }
                    }
                }
            });
        }

        void begin() {
            this.walkers.forEach(Walker::send);
        }

        void assertAllWaitedAndEnded() {
            this.assertAllEnded();
            this.walkers.forEach(Walker::assertWaitedOnce);
        }

        void assertAllEnded() {
            this.walkers.forEach(Walker::assertEnded);
        }

        void assertAllArrived() {
            this.walkers.forEach(Walker::assertArrived);
        }

        void assertAllArrivedWithAllTries() {
            this.walkers.forEach(Walker::assertArrivedWithAllTries);
        }
    }

    // Checks.

    private static void assertApart(GameTestHelper helper, Dinosaur animal, Entity other) {
        for (AABB own : boxesOf(animal)) {
            for (AABB box : boxesOf(other)) {
                double x = Math.min(own.maxX, box.maxX) - Math.max(own.minX, box.minX);
                double z = Math.min(own.maxZ, box.maxZ) - Math.max(own.minZ, box.minZ);
                helper.assertTrue(
                        Math.min(x, z) <= LIGHT_TOUCH,
                        "%s at %s is %.2f deep in %s at %s"
                                .formatted(
                                        animal.getType().toShortString(),
                                        helper.relativeVec(animal.position()),
                                        Math.min(x, z),
                                        other.getType().toShortString(),
                                        helper.relativeVec(other.position())));
            }
        }
    }

    /** The movement box, and for a dinosaur both boxes of its trunk. */
    private static Collection<AABB> boxesOf(Entity body) {
        List<AABB> boxes = new ArrayList<>(List.of(body.getBoundingBox()));
        if (body instanceof Dinosaur animal) {
            double yaw = Math.toRadians(animal.getYRot());
            for (boolean isFront : new boolean[] {true, false}) {
                boxes.add(
                        Trunk.boxAt(
                                animal, isFront, animal.getX(), animal.getY(), animal.getZ(), yaw));
            }
        }
        return boxes;
    }
}
