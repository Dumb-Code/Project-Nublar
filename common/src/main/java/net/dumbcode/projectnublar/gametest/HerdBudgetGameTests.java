package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.NeedWalkNavigation;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchControl;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchCount;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchCount.Outcome;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.DinoGroup;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.FallbackBudget;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.GroupManager;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.HerdMoveControl;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.JoinGroup;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.world.SearchAdmission;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.behavior.BehaviorControl;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;

/**
 * The path searches of a herd (F2.2): how many run in one tick, who is served first, and how many
 * animals fit into a herd after a change of the species record.
 *
 * <p>The animals have no behaviours of their own. The test starts the walk behaviour of an animal
 * itself, in each tick until the walk starts ({@link Asker}). So a test knows who asks in which
 * tick. The level has the path budget of a normal world, 4 searches in a tick.
 *
 * <p>Each test first takes away the dinosaurs that a failed one before it left standing: one of
 * them would join its herd.
 */
public final class HerdBudgetGameTests {
    private static final int FLOOR_Y = LandPathGameTests.FLOOR_Y;

    /** The searches of a level in one tick, in the environments of these tests. */
    private static final int LEVEL_PLACES = 4;

    /** The fallback paths of a herd in one tick. */
    private static final int FALLBACK_PLACES = 2;

    /** An asker loses its place in a line when it says nothing for longer. In ticks. */
    private static final int LONGEST_GAP = 20;

    /** After a change of the lead a herd drops the walks of the leaders in its next tick. */
    private static final int SETTLE_TICKS = 3;

    /** Vanilla plans a path again only so long after the last plan. In ticks. */
    private static final int PLAN_GAP_TICKS = 22;

    /** The fallback paths of one member are so many ticks apart. */
    private static final int COOLDOWN_TICKS = 60;

    /** Each asker of a herd of five Brachiosaurus has its path after so many ticks. */
    private static final int SERVED_WITHIN_TICKS = 10;

    /** Higher than a Gallimimus jumps. */
    private static final int WALL_HEIGHT = 3;

    /** Higher than a Brachiosaurus steps, and as high as its movement box. */
    private static final int TALL_WALL = 6;

    private static final double ARRIVAL_BLOCKS = 2.5;

    /** The walk behaviour of a dinosaur, by its name. */
    private static final String WALK = "ChaseWalk";

    private HerdBudgetGameTests() {
        throw new AssertionError("no instances");
    }

    // The fallback gate.

    /**
     * The far member asks only every 20 ticks, and others ask before it each time. It keeps its
     * place in the line, so it gets its path at the second ask.
     */
    public static void aFarMemberWithGapsOfUpToTwentyTicksBetweenAsksStillGetsItsFallbackPath(
            GameTestHelper helper) {
        HerdGameTests.removeLeftoverDinosaurs(helper);
        EntityType<? extends Dinosaur> type = EntityInit.GALLIMIMUS.get();
        List<BlockPos> places =
                List.of(floor(4, 12), floor(24, 6), floor(24, 10), floor(24, 14), floor(24, 18));
        List<Dinosaur> herd = spawn(helper, type, places);
        List<Asker> askers = new ArrayList<>();
        ChunkLoadWatch.guard(helper);
        TestCleanup.countSearches(helper);
        helper.startSequence()
                .thenExecuteAfter(LandPathGameTests.STAND_TICKS, () -> formHerd(helper, herd))
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            for (Dinosaur member : herd) {
                                BlockPos goal = member.blockPosition().east(10);
                                askers.add(Asker.forFallback(member, goal));
                            }
                            helper.assertTrue(askers.get(1).ask(), "the first of the tick waits");
                            helper.assertTrue(askers.get(2).ask(), "the second one waits");
                            helper.assertFalse(askers.getFirst().ask(), "a third path in one tick");
                        })
                .thenExecuteAfter(
                        LONGEST_GAP,
                        () -> {
                            helper.assertTrue(askers.get(3).ask(), "no place for the first one");
                            helper.assertFalse(
                                    askers.get(4).ask(), "it takes the place of the far member");
                            helper.assertTrue(askers.getFirst().ask(), "the far one still waits");
                            assertOutcomes(
                                    helper,
                                    herd.getFirst(),
                                    List.of(Outcome.REFUSED, Outcome.FOUND));
                        })
                .thenWaitUntil(() -> assertArrived(helper, askers.getFirst()))
                .thenExecute(() -> end(herd))
                .thenSucceed();
    }

    // The capacity.

    /** The animals ask to join themselves. The records change as at a {@code /reload}. */
    public static void
            afterAReloadThatRaisesTheMaximumANewcomerJoinsAndAfterOneThatLowersItANewcomerIsRefused(
                    GameTestHelper helper) {
        HerdGameTests.removeLeftoverDinosaurs(helper);
        EntityType<? extends Dinosaur> type = EntityInit.GALLIMIMUS.get();
        HerdScenes.swapCapacity(helper, type, 2);
        List<Dinosaur> pair = spawn(helper, type, List.of(floor(4, 4), floor(4, 8)));
        Dinosaur third = spawn(helper, type, List.of(floor(14, 6))).getFirst();
        List<Dinosaur> fourth = new ArrayList<>();
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            formHerd(helper, pair);
                            DinoGroup herd = GroupManager.groupOf(pair.getFirst());
                            lookForHerd(helper, third);
                            helper.assertTrue(
                                    GroupManager.groupOf(third) == null, "a third one in a pair");

                            HerdScenes.swapCapacity(helper, type, 3);
                            lookForHerd(helper, third);
                            helper.assertTrue(
                                    GroupManager.groupOf(third) == herd,
                                    "the raised maximum does not reach the herd that exists");
                            fourth.addAll(spawn(helper, type, List.of(floor(14, 12))));
                        })
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            Dinosaur newcomer = fourth.getFirst();
                            DinoGroup herd = GroupManager.groupOf(third);
                            HerdScenes.swapCapacity(helper, type, 2);
                            lookForHerd(helper, newcomer);
                            helper.assertTrue(
                                    GroupManager.groupOf(newcomer) == null,
                                    "it joins a herd over the lowered maximum");
                            helper.assertValueEqual(herd.size(), 3, "the herd keeps its members");

                            third.discard();
                            lookForHerd(helper, newcomer);
                            helper.assertTrue(
                                    GroupManager.groupOf(newcomer) == null,
                                    "it joins a herd at the lowered maximum");
                            HerdScenes.swapCapacity(helper, type, 3);
                            lookForHerd(helper, newcomer);
                            helper.assertTrue(
                                    GroupManager.groupOf(newcomer) == herd, "it does not join");
                            pair.forEach(Dinosaur::discard);
                            newcomer.discard();
                        })
                .thenSucceed();
    }

    // All kinds of searches.

    /**
     * Eight Gallimimus at the edge of a wood want a path in one tick: the leader its leg, five
     * members a fallback path, one a drink behind walls, and one goes to a place behind walls. The
     * drink costs a second try. No tick has more than 4 searches or 2 fallback paths.
     */
    public static void aHerdInAForestCountsEverySearchAndStaysInsideItsBudget(
            GameTestHelper helper) {
        HerdGameTests.removeLeftoverDinosaurs(helper);
        BlockPos drink = floor(8, 17);
        BlockPos walled = floor(8, 5);
        wallIn(helper, drink, 1, WALL_HEIGHT);
        wallIn(helper, walled, 1, WALL_HEIGHT);
        WaterPathGameTests.fillWater(helper, 8, 8, 20, 20, 1);
        List<BlockPos> places =
                List.of(
                        floor(18, 6),
                        floor(18, 9),
                        floor(18, 12),
                        floor(18, 15),
                        floor(18, 18),
                        floor(14, 6),
                        floor(14, 11),
                        floor(14, 16));
        List<Dinosaur> herd = spawn(helper, EntityInit.GALLIMIMUS.get(), places);
        List<Asker> askers = new ArrayList<>();
        List<Dinosaur> followers = new ArrayList<>();
        ChunkLoadWatch.guard(helper);
        TestCleanup.countSearches(helper);
        helper.startSequence()
                .thenExecuteAfter(LandPathGameTests.STAND_TICKS, () -> formHerd(helper, herd))
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            Dinosaur leader = leaderFirst(helper, herd);
                            // 12 blocks east of each of the eight places the ground is free. 14
                            // blocks east
                            // of one of them stands a tree, and any animal can be the leader.
                            askers.add(Asker.forWalk(leader, leader.blockPosition().east(12)));
                            for (Dinosaur member : herd.subList(1, 6)) {
                                BlockPos goal = member.blockPosition().east(12);
                                askers.add(Asker.forFallback(member, goal));
                                followers.add(member);
                            }
                            askers.add(Asker.forNeed(herd.get(6), helper.absolutePos(drink)));
                            askers.add(Asker.forWalk(herd.get(7), helper.absolutePos(walled)));
                            askers.forEach(Asker::ask);
                        })
                .thenExecuteAfter(1, () -> askers.forEach(Asker::ask))
                .thenExecuteAfter(1, () -> askers.forEach(Asker::ask))
                .thenExecute(() -> {
                    askers.forEach(asker -> asker.assertServed(helper));
                    helper.assertValueEqual(
                            perTick(herd).values().stream().mapToInt(Integer::intValue).sum(),
                            9,
                            "all searches of the herd");
                    assertAtMost(helper, perTick(herd), LEVEL_PLACES);
                    assertAtMost(helper, perTick(followers), FALLBACK_PLACES);
                    for (Dinosaur walker : herd.subList(0, 6)) {
                        helper.assertValueEqual(
                                ranOutcomes(walker), List.of(Outcome.FOUND), "a free goal");
                    }
                    helper.assertValueEqual(
                            ranOutcomes(herd.get(6)),
                            List.of(Outcome.PARTIAL, Outcome.PARTIAL),
                            "the drink and its second try");
                    helper.assertValueEqual(
                            ranOutcomes(herd.get(7)), List.of(Outcome.PARTIAL), "a walled goal");
                    helper.assertTrue(
                            SearchCount.searches().stream()
                                    .anyMatch(search -> search.outcome() == Outcome.REFUSED),
                            "nobody had to wait");
                    end(herd);
                })
                .thenSucceed();
    }

    /** The gate for large species is not for a Gallimimus: four searches run in one tick. */
    public static void
            aLeaderAFallbackMemberAndAThirstyMemberOfAGallimimusHerdThatAskInOneTickAreAllServedAndNoneLosesItsGoal(
                    GameTestHelper helper) {
        HerdGameTests.removeLeftoverDinosaurs(helper);
        BlockPos drink = floor(17, 15);
        wallIn(helper, drink, 1, WALL_HEIGHT);
        WaterPathGameTests.fillWater(helper, 17, 17, 18, 18, 1);
        List<Dinosaur> herd =
                spawn(
                        helper,
                        EntityInit.GALLIMIMUS.get(),
                        List.of(floor(5, 5), floor(5, 9), floor(5, 13)));
        ChunkLoadWatch.guard(helper);
        TestCleanup.countSearches(helper);
        helper.startSequence()
                .thenExecuteAfter(LandPathGameTests.STAND_TICKS, () -> formHerd(helper, herd))
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            Dinosaur leader = leaderFirst(helper, herd);
                            Dinosaur member = herd.get(1);
                            BlockPos leg = leader.blockPosition().east(8);
                            BlockPos trail = member.blockPosition().east(6);
                            List<Asker> askers =
                                    List.of(
                                            Asker.forWalk(leader, leg),
                                            Asker.forFallback(member, trail),
                                            Asker.forNeed(herd.get(2), helper.absolutePos(drink)));
                            askers.forEach(Asker::ask);
                            askers.forEach(asker -> asker.assertServed(helper));
                            helper.assertValueEqual(
                                    List.copyOf(perTick(herd).values()), List.of(4), "searches");
                            assertOutcomes(
                                    helper, herd.get(2), List.of(Outcome.PARTIAL, Outcome.PARTIAL));
                            end(herd);
                        })
                .thenSucceed();
    }

    // The large gate.

    /**
     * Five members ask in one tick, each for another reason, and the drink needs a second try. Six
     * searches run in six ticks.
     */
    public static void
            inAHerdOfFiveBrachiosaurusALeaderLegAFallbackPathANeedWalkAReplacementPathAndASecondTryThatAreAskedInOneTickRunOnePerTickAndEachIsServed(
                    GameTestHelper helper) {
        HerdGameTests.removeLeftoverDinosaurs(helper);
        BlockPos drink = drinkBehindWalls(helper);
        List<BlockPos> places =
                List.of(floor(5, 12), floor(14, 12), floor(23, 12), floor(32, 12), floor(41, 12));
        List<Dinosaur> herd = spawn(helper, EntityInit.BRACHIOSAURUS.get(), places);
        List<Asker> askers = new ArrayList<>();
        Path[] before = new Path[1];
        long[] asked = new long[1];
        ChunkLoadWatch.guard(helper);
        TestCleanup.countSearches(helper);
        helper.startSequence()
                .thenExecuteAfter(LandPathGameTests.STAND_TICKS, () -> formHerd(helper, herd))
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            leaderFirst(helper, herd);
                            Dinosaur walker = herd.get(3);
                            Asker walk = Asker.forWalk(walker, towardMiddle(helper, walker, 16));
                            helper.assertTrue(walk.ask(), "the walker has no path");
                            before[0] = walker.getNavigation().getPath();
                        })
                .thenExecuteAfter(
                        PLAN_GAP_TICKS,
                        () -> {
                            asked[0] = helper.getLevel().getGameTime();
                            for (int i : new int[] {0, 1, 2}) {
                                Dinosaur member = herd.get(i);
                                BlockPos goal = member.blockPosition().south(6);
                                askers.add(
                                        i == 1
                                                ? Asker.forFallback(member, goal)
                                                : i == 0
                                                        ? Asker.forWalk(member, goal)
                                                        : Asker.forNeed(member, goal));
                            }
                            askers.add(Asker.forNeed(herd.get(4), helper.absolutePos(drink)));
                            askers.forEach(Asker::ask);
                            SearchControl.of(herd.get(3)).requestReplacement();
                        })
                .thenExecuteFor(SERVED_WITHIN_TICKS, () -> askers.forEach(Asker::ask))
                .thenExecute(() -> {
                    askers.forEach(asker -> asker.assertServed(helper));
                    Path after = herd.get(3).getNavigation().getPath();
                    helper.assertTrue(
                            after != null && after != before[0] && !after.isDone(),
                            "the walker has no new path");
                    helper.assertValueEqual(
                            after.getTarget(), before[0].getTarget(), "the goal of the walker");
                    Map<Long, Integer> searches = perTick(herd);
                    searches.keySet().removeIf(tick -> tick < asked[0]);
                    helper.assertValueEqual(
                            List.copyOf(searches.values()),
                            List.of(1, 1, 1, 1, 1, 1),
                            "searches per tick");
                    end(herd);
                })
                .thenSucceed();
    }

    /**
     * A member had a fallback path that ended at once, and it asks for the next one in each tick.
     * For 60 ticks it gets none. In the first four of them each mate has its path in the tick in
     * which it asks, whether it asks before that member or after it.
     */
    public static void aBrachiosaurusMemberInsideItsSixtyTicksHoldsNoMateBack(
            GameTestHelper helper) {
        HerdGameTests.removeLeftoverDinosaurs(helper);
        List<Dinosaur> herd =
                spawn(
                        helper,
                        EntityInit.BRACHIOSAURUS.get(),
                        List.of(
                                floor(4, 12),
                                floor(4, 4),
                                floor(4, 19),
                                floor(12, 4),
                                floor(12, 19)));
        Asker[] stuck = new Asker[1];
        ChunkLoadWatch.guard(helper);
        TestCleanup.countSearches(helper);
        helper.startSequence()
                .thenExecuteAfter(LandPathGameTests.STAND_TICKS, () -> formHerd(helper, herd))
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            Dinosaur member = herd.getFirst();
                            BlockPos goal = member.blockPosition().east(8);
                            Asker first = Asker.forFallback(member, goal);
                            helper.assertTrue(first.ask(), "no first path");
                            first.endWalk();
                            stuck[0] = Asker.forFallback(member, goal.east(6));
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            assertServedAtOnce(helper, herd.get(1));
                            assertRefused(helper, stuck[0]);
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            assertServedAtOnce(helper, herd.get(2));
                            assertRefused(helper, stuck[0]);
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            assertRefused(helper, stuck[0]);
                            assertServedAtOnce(helper, herd.get(3));
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            assertServedAtOnce(helper, herd.get(4));
                            assertRefused(helper, stuck[0]);
                        })
                .thenExecuteAfter(COOLDOWN_TICKS - 5, () -> assertRefused(helper, stuck[0]))
                .thenExecuteAfter(
                        1,
                        () -> {
                            helper.assertTrue(stuck[0].ask(), "no path after 60 ticks");
                            // The rule against standing still can ask for it too, so only the
                            // searches that ran count.
                            List<Long> ran = ranTimes(herd.getFirst());
                            helper.assertValueEqual(ran.size(), 2, "its searches");
                            helper.assertValueEqual(
                                    ran.getLast() - ran.getFirst(),
                                    (long) COOLDOWN_TICKS,
                                    "the ticks between its paths");
                            end(herd);
                        })
                .thenSucceed();
    }

    /** The ask must come to the gates: an ask that no gate hears proves nothing. */
    private static void assertRefused(GameTestHelper helper, Asker stuck) {
        helper.assertFalse(stuck.ask(), "a second path within 60 ticks");
        SearchCount.Search last = searchesOf(stuck.animal).getLast();
        helper.assertValueEqual(last.outcome(), Outcome.REFUSED, "its last request");
        helper.assertValueEqual(
                last.gameTime(), helper.getLevel().getGameTime(), "the time of its last request");
    }

    private static void assertServedAtOnce(GameTestHelper helper, Dinosaur mate) {
        BlockPos goal = mate.blockPosition().east(6);
        helper.assertTrue(Asker.forWalk(mate, goal).ask(), mate + " waits for the stuck one");
    }

    /** The herd has spent its place of this tick. Two members ask, and then four lone animals. */
    public static void aMemberThatItsHerdHoldsBackTakesNoPlaceOfTheLevel(GameTestHelper helper) {
        HerdGameTests.removeLeftoverDinosaurs(helper);
        List<Dinosaur> herd =
                spawn(helper, EntityInit.BRACHIOSAURUS.get(), List.of(floor(5, 5), floor(5, 17)));
        List<Dinosaur> loners =
                spawn(
                        helper,
                        EntityInit.VELOCIRAPTOR.get(),
                        List.of(floor(14, 4), floor(14, 8), floor(14, 12), floor(14, 16)));
        List<Asker> members = new ArrayList<>();
        ChunkLoadWatch.guard(helper);
        TestCleanup.countSearches(helper);
        helper.startSequence()
                .thenExecuteAfter(LandPathGameTests.STAND_TICKS, () -> formHerd(helper, herd))
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            for (Dinosaur member : herd) {
                                BlockPos goal = towardMiddle(helper, member, 5);
                                members.add(Asker.forWalk(member, goal));
                            }
                            takePlaceOfHerd(helper, herd.getFirst());
                            for (Asker member : members) {
                                helper.assertFalse(member.ask(), "a second search of the herd");
                            }
                            for (Dinosaur loner : loners) {
                                BlockPos goal = loner.blockPosition().east(5);
                                helper.assertTrue(
                                        Asker.forWalk(loner, goal).ask(),
                                        "a lone animal waits for the herd");
                            }
                        })
                .thenExecuteAfter(1, () -> members.forEach(Asker::ask))
                .thenExecuteAfter(1, () -> members.forEach(Asker::ask))
                .thenExecute(() -> {
                    members.forEach(member -> member.assertServed(helper));
                    end(herd);
                    loners.forEach(Dinosaur::discard);
                })
                .thenSucceed();
    }

    /** The herds stand 40 blocks apart, farther than an animal looks for a herd. */
    public static void twoHerdsOfBrachiosaurusRunOneSearchEachInOneTick(GameTestHelper helper) {
        HerdGameTests.removeLeftoverDinosaurs(helper);
        EntityType<? extends Dinosaur> type = EntityInit.BRACHIOSAURUS.get();
        List<Dinosaur> west = spawn(helper, type, List.of(floor(5, 6), floor(5, 17)));
        List<Dinosaur> east = spawn(helper, type, List.of(floor(56, 6), floor(56, 17)));
        List<Asker> askers = new ArrayList<>();
        ChunkLoadWatch.guard(helper);
        TestCleanup.countSearches(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            formHerd(helper, west);
                            formHerd(helper, east);
                        })
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            for (List<Dinosaur> herd : List.of(west, east)) {
                                for (Dinosaur member : herd) {
                                    BlockPos goal = towardMiddle(helper, member, 6);
                                    askers.add(Asker.forWalk(member, goal));
                                }
                            }
                            askers.forEach(Asker::ask);
                        })
                .thenExecuteAfter(1, () -> askers.forEach(Asker::ask))
                .thenExecute(() -> {
                    askers.forEach(asker -> asker.assertServed(helper));
                    for (List<Dinosaur> herd : List.of(west, east)) {
                        helper.assertValueEqual(
                                List.copyOf(perTick(herd).values()), List.of(1, 1), "searches");
                    }
                    end(west);
                    east.forEach(Dinosaur::discard);
                })
                .thenSucceed();
    }

    /**
     * The first search of the drink finds no way and spends the place of the herd. In the next tick
     * the second try comes before the mate that asks first.
     */
    public static void inAHerdOfBrachiosaurusAPendingSecondTryRunsInTheNextTickWithNoNewFirstSearch(
            GameTestHelper helper) {
        HerdGameTests.removeLeftoverDinosaurs(helper);
        BlockPos drink = drinkBehindWalls(helper);
        List<Dinosaur> herd =
                spawn(
                        helper,
                        EntityInit.BRACHIOSAURUS.get(),
                        List.of(floor(41, 12), floor(32, 12)));
        List<Asker> askers = new ArrayList<>();
        long[] asked = new long[1];
        ChunkLoadWatch.guard(helper);
        TestCleanup.countSearches(helper);
        helper.startSequence()
                .thenExecuteAfter(LandPathGameTests.STAND_TICKS, () -> formHerd(helper, herd))
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            Dinosaur mate = herd.get(1);
                            askers.add(Asker.forWalk(mate, mate.blockPosition().south(6)));
                            askers.add(Asker.forNeed(herd.getFirst(), helper.absolutePos(drink)));
                            asked[0] = helper.getLevel().getGameTime();
                            helper.assertFalse(askers.get(1).ask(), "two searches in one tick");
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            helper.assertFalse(askers.getFirst().ask(), "the mate takes the place");
                            helper.assertTrue(askers.get(1).ask(), "the second try does not run");
                            List<SearchCount.Search> searches = searchesOf(herd.getFirst());
                            assertOutcomes(
                                    helper,
                                    herd.getFirst(),
                                    List.of(Outcome.PARTIAL, Outcome.REFUSED, Outcome.PARTIAL));
                            helper.assertValueEqual(
                                    searches.getLast().gameTime(), asked[0] + 1, "the second try");
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            helper.assertTrue(askers.getFirst().ask(), "the mate still waits");
                            askers.forEach(asker -> asker.assertServed(helper));
                            end(herd);
                        })
                .thenSucceed();
    }

    // The askers.

    /** An animal that wants one path. It has a walk target, and its walk behaviour asks. */
    private static final class Asker {
        private final Dinosaur animal;
        private final WalkTarget target;
        private final boolean isFallback;
        private final BehaviorControl<Dinosaur> walk;
        private boolean isServed;

        private Asker(Dinosaur animal, BlockPos goal, boolean isFallback) {
            this.animal = animal;
            this.target = new WalkTarget(goal, 1, 0);
            this.isFallback = isFallback;
            this.walk = walkOf(animal);
            BrainUtil.setMemory(animal, MemoryModuleType.WALK_TARGET, this.target);
        }

        /** Makes the walk behaviour that the brain of this animal has in play. */
        private static BehaviorControl<Dinosaur> walkOf(Dinosaur animal) {
            for (BehaviorControl<?> behaviour : animal.getAlwaysRunningBehaviours(animal)) {
                if (behaviour.debugString().equals(WALK)) {
                    // The list holds the behaviours of a dinosaur.
                    @SuppressWarnings("unchecked")
                    BehaviorControl<Dinosaur> walk = (BehaviorControl<Dinosaur>) behaviour;
                    return walk;
                }
            }
            throw new IllegalStateException(animal + " has no walk behaviour");
        }

        /** A walk with no more than a goal, such as a leg of the leader. */
        static Asker forWalk(Dinosaur animal, BlockPos goal) {
            return new Asker(animal, goal, false);
        }

        /** A walk to food or water, which has a second try near water. */
        static Asker forNeed(Dinosaur animal, BlockPos goal) {
            Asker asker = new Asker(animal, goal, false);
            NeedWalkNavigation.name(animal, goal);
            return asker;
        }

        /** A herd fallback path: the follower names its goal right before each ask. */
        static Asker forFallback(Dinosaur animal, BlockPos goal) {
            return new Asker(animal, goal, true);
        }

        /** Asks when it has no path yet. Returns whether it has one now. */
        boolean ask() {
            if (!this.isServed) {
                if (this.isFallback) {
                    ((HerdMoveControl) this.animal.getMoveControl())
                            .fallbackRequested(this.target.getTarget().currentBlockPosition());
                }
                ServerLevel level = (ServerLevel) this.animal.level();
                this.isServed = this.walk.tryStart(level, this.animal, level.getGameTime());
            }
            return this.isServed;
        }

        /** Ends the walk, as the brain does when it is over: the walk target and the path go. */
        void endWalk() {
            ServerLevel level = (ServerLevel) this.animal.level();
            this.walk.doStop(level, this.animal, level.getGameTime());
        }

        void assertServed(GameTestHelper helper) {
            helper.assertTrue(this.isServed, this.animal + " has no path");
            helper.assertTrue(
                    BrainUtil.getMemory(this.animal, MemoryModuleType.WALK_TARGET) == this.target,
                    this.animal + " lost its goal");
            helper.assertTrue(
                    this.animal.getNavigation().isInProgress(), this.animal + " does not walk");
        }
    }

    // The scene.

    private static BlockPos floor(int x, int z) {
        return new BlockPos(x, FLOOR_Y, z);
    }

    private static List<Dinosaur> spawn(
            GameTestHelper helper, EntityType<? extends Dinosaur> type, List<BlockPos> places) {
        List<Dinosaur> animals = new ArrayList<>();
        for (BlockPos place : places) {
            animals.add(LandPathGameTests.walker(helper, type, place, 1));
        }
        return animals;
    }

    /** Lets an animal look for a herd now, as it does every 2 seconds in play. */
    private static void lookForHerd(GameTestHelper helper, Dinosaur animal) {
        ServerLevel level = helper.getLevel();
        new JoinGroup<Dinosaur>().tryStart(level, animal, level.getGameTime());
    }

    private static void formHerd(GameTestHelper helper, List<Dinosaur> animals) {
        animals.forEach(animal -> lookForHerd(helper, animal));
        HerdScenes.assertOneHerd(helper, animals);
    }

    /** Puts the leader at the front of the list and returns it. */
    private static Dinosaur leaderFirst(GameTestHelper helper, List<Dinosaur> herd) {
        DinoGroup group = GroupManager.groupOf(herd.getFirst());
        Dinosaur leader = GroupManager.leaderOf(group, helper.getLevel());
        helper.assertTrue(leader != null, "the herd has no leader");
        herd.remove(leader);
        herd.addFirst(leader);
        return leader;
    }

    /** A place so many blocks east or west of an animal, on the side of the middle. */
    private static BlockPos towardMiddle(GameTestHelper helper, Dinosaur animal, int blocks) {
        Vec3 place = LandPathGameTests.relative(helper, animal);
        boolean isWest = place.x < helper.getBounds().getXsize() / 2;
        return animal.blockPosition().east(isWest ? blocks : -blocks);
    }

    /** A place that no Brachiosaurus reaches, near water. */
    private static BlockPos drinkBehindWalls(GameTestHelper helper) {
        BlockPos drink = floor(57, 12);
        wallIn(helper, drink, 2, TALL_WALL);
        WaterPathGameTests.fillWater(helper, 57, 57, 16, 16, 1);
        return drink;
    }

    /** Builds a wall round a place, so many blocks thick. */
    private static void wallIn(GameTestHelper helper, BlockPos middle, int thick, int height) {
        BlockPos first = middle.offset(-thick, 0, -thick);
        BlockPos last = middle.offset(thick, height - 1, thick);
        for (BlockPos pos : BlockPos.betweenClosed(first, last)) {
            if (pos.getX() != middle.getX() || pos.getZ() != middle.getZ()) {
                helper.setBlock(pos, Blocks.STONE);
            }
        }
    }

    /** Spends the place that the herd of an animal has in this tick, and none of the level. */
    private static void takePlaceOfHerd(GameTestHelper helper, Dinosaur member) {
        SearchAdmission[] gates = FallbackBudget.gatesOf(member, member.blockPosition());
        helper.assertValueEqual(gates.length, 1, "the gates of a Brachiosaurus herd");
        helper.assertTrue(
                SearchAdmission.admitAll(UUID.randomUUID(), helper.getLevel().getGameTime(), gates),
                "the herd has no place in this tick");
    }

    private static void end(List<Dinosaur> animals) {
        animals.forEach(Dinosaur::discard);
    }

    // The checks.

    private static List<SearchCount.Search> searchesOf(Dinosaur animal) {
        return SearchCount.searches().stream()
                .filter(search -> search.animal().equals(animal.getUUID()))
                .toList();
    }

    /** How the searches of an animal ended, with no refusal among them. */
    private static List<Outcome> ranOutcomes(Dinosaur animal) {
        return searchesOf(animal).stream()
                .map(SearchCount.Search::outcome)
                .filter(outcome -> outcome != Outcome.REFUSED)
                .toList();
    }

    /** The game times of the searches of an animal that ran. */
    private static List<Long> ranTimes(Dinosaur animal) {
        return searchesOf(animal).stream()
                .filter(search -> search.outcome() != Outcome.REFUSED)
                .map(SearchCount.Search::gameTime)
                .toList();
    }

    private static void assertOutcomes(
            GameTestHelper helper, Dinosaur animal, List<Outcome> expected) {
        List<Outcome> outcomes =
                searchesOf(animal).stream().map(SearchCount.Search::outcome).toList();
        helper.assertValueEqual(outcomes, expected, "the requests of " + animal);
    }

    /** Returns how many searches of the animals ran in each tick with one, by the game time. */
    private static Map<Long, Integer> perTick(List<Dinosaur> animals) {
        Map<Long, Integer> counts = new TreeMap<>();
        for (Dinosaur animal : animals) {
            for (SearchCount.Search search : searchesOf(animal)) {
                if (search.outcome() != Outcome.REFUSED) {
                    counts.merge(search.gameTime(), 1, Integer::sum);
                }
            }
        }
        return counts;
    }

    private static void assertAtMost(GameTestHelper helper, Map<Long, Integer> searches, int most) {
        for (int count : searches.values()) {
            helper.assertTrue(count <= most, count + " searches in one tick, at most " + most);
        }
    }

    private static void assertArrived(GameTestHelper helper, Asker asker) {
        Vec3 goal = asker.target.getTarget().currentPosition();
        double way = asker.animal.position().distanceTo(goal);
        helper.assertTrue(way < ARRIVAL_BLOCKS, "it is still " + way + " blocks from its goal");
    }
}
