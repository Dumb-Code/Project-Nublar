package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchCount;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchCount.Outcome;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.DinoGroup;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.Dominance;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.GroupManager;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.HerdMoveControl;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.HerdSpacing;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.HerdState;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.JoinGroup;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.JourneyState;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.LeaderJourney;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.LevelBodies;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.dumbcode.projectnublar.world.SearchAdmission;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * How a herd travels (F2.2): its slots and bands behind the leader, what it does in a gap, and what
 * a member does that has no slot or that waits for a path.
 *
 * <p>Each test has an environment of its own with the three parts of a scale scene: it puts the
 * species records and the day time back at its end, and it sets the path budget of a normal world,
 * 4 searches in a tick. No test may load a chunk ({@link ChunkLoadWatch}).
 */
public final class HerdTravelGameTests {
    private static final int FLOOR_Y = 1;

    /** The row in which a journey on {@link HerdScenes#FIELD} goes, from west to east. */
    private static final int MIDDLE = HerdScenes.FIELD_BLOCKS / 2;

    /** A new animal takes its species stats and stands on the ground after so many ticks. */
    private static final int STAND_TICKS = 5;

    /** The aggression gene of the animal that leads, in percent; the others have 0. */
    private static final double LEADER_AGGRESSION = 50;

    /**
     * Blocks between two neighbours at the start. All face along the grid, so two trunks lie in
     * line: 1.63 blocks from middle to middle when they touch, and the least gap is 1.0 more.
     */
    private static final double START_STEP = 3;

    private static final int WALL_HEIGHT = 4;

    /** The searches of a level in one tick, in the environments of these tests. */
    private static final int LEVEL_PLACES = 4;

    /** The searches are held back for so long, and the follower asks in each tick. */
    private static final int HELD_TICKS = 40;

    /**
     * It turns to the trail in 10 ticks, comes to its pace of 0.198 blocks per tick in 20, and
     * keeps it for 10: 4 blocks. Half of that is left to the steering.
     */
    private static final double HELD_WAY = 2;

    /**
     * A follower steers to a slot from 1.06 blocks behind it, and steering stops 1 block before its
     * target.
     */
    private static final double AT_SLOT_BLOCKS = 1.5;

    /** The herd with a hole on the way, and the time in which it closes the hole. */
    private static final int HOLE_HERD = 12;

    private static final int HOLE_TICKS = 600;

    /** On the way a member walks about so far behind its slot. */
    private static final double WALKS_BEHIND_BLOCKS = 1;

    /** On the way a member walks up to so far from its slot, and the herd has no hole. */
    private static final double WALKS_AT_SLOT_BLOCKS = 3;

    /** Two members walk side by side when they are closer than this along the corridor. */
    private static final double SIDE_BY_SIDE_BLOCKS = 1;

    /** From row to row in open ground: tail 2.95 and chest 1.23. */
    private static final double GALLIMIMUS_OPEN_PITCH = 4.18;

    private static final double GALLIMIMUS_TIGHT_PITCH = 2.8;

    /** From the last row of a band to the lead animal of the next: a gap of 12 and one row step. */
    private static final double OPEN_BAND_STEP = 12 + GALLIMIMUS_OPEN_PITCH;

    /**
     * A band stands this much nearer or farther than its place, with both animals at their slots.
     */
    private static final double GAP_TOLERANCE = 3;

    /** So long all bands walk at their distance: at a walk of 0.1 blocks per tick 10 blocks. */
    private static final int BANDS_APART_TICKS = 100;

    private HerdTravelGameTests() {
        throw new AssertionError("no instances");
    }

    // A follower that asks for a path.

    /**
     * A follower far beside the trail asks for a path to it. The test holds each search of the
     * level back for forty ticks: the follower walks on toward the trail meanwhile, and it has no
     * walk target. Then it gets its path and comes to its slot.
     */
    public static void
            aFollowerWhoseFallbackSearchIsRefusedForTenTicksKeepsSteeringAndMovesAndThenWalksItsPath(
                    GameTestHelper helper) {
        FarFollower scene = new FarFollower(helper);
        Vec3[] from = new Vec3[1];
        helper.startSequence()
                .thenWaitUntil(scene::assertAsksSoon)
                .thenExecute(scene::holdBackSearches)
                .thenWaitUntil(() -> {
                    scene.assertNoPathYet();
                    helper.assertTrue(scene.refusals() > 0, "it does not ask");
                    from[0] = scene.follower.position();
                })
                .thenIdle(HELD_TICKS)
                .thenExecute(() -> {
                    scene.assertNoPathYet();
                    helper.assertValueEqual(
                            scene.refusals(), HELD_TICKS + 1, "the refusals, one in each tick");
                    double way = from[0].z - scene.follower.getZ();
                    helper.assertTrue(
                            way > HELD_WAY, "it came only " + way + " blocks nearer to the trail");
                    scene.letSearchesGo();
                })
                .thenExecuteAfter(2, scene::assertWalksToTrail)
                .thenWaitUntil(() -> scene.travel.assertAtSlot(scene.follower))
                .thenExecute(scene::end)
                .thenSucceed();
    }

    /** The follower searches its path itself, and the walk behaviour takes that one. */
    public static void aTakenFallbackPathIsSearchedOnce(GameTestHelper helper) {
        FarFollower scene = new FarFollower(helper);
        helper.startSequence()
                .thenWaitUntil(scene::assertWalksToTrail)
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                BrainUtil.hasMemory(scene.follower, MemoryModuleType.PATH),
                                "the walk behaviour has not begun"))
                .thenWaitUntil(() -> {
                    helper.assertValueEqual(scene.searches(), 1, "the searches of the follower");
                    helper.assertFalse(
                            scene.follower.getNavigation().isInProgress(), "it still walks");
                })
                .thenExecute(scene::end)
                .thenSucceed();
    }

    /** A walk to a need starts while the ask waits: the ask is given up, and the need is served. */
    public static void aNeedWalkThatStartsWhileAFallbackIsPendingCancelsIt(GameTestHelper helper) {
        FarFollower scene = new FarFollower(helper);
        BlockPos need = helper.absolutePos(new BlockPos(FarFollower.START_X, FLOOR_Y, MIDDLE + 40));
        WalkTarget walk = new WalkTarget(need, 1, 1);
        helper.startSequence()
                .thenWaitUntil(scene::assertAsksSoon)
                .thenExecute(scene::holdBackSearches)
                .thenWaitUntil(() ->
                        helper.assertTrue(scene.refusals() >= 3, "the follower does not ask yet"))
                .thenExecute(() ->
                        BrainUtil.setMemory(scene.follower, MemoryModuleType.WALK_TARGET, walk))
                .thenExecuteAfter(3, scene::letSearchesGo)
                .thenWaitUntil(() -> {
                    Path path = scene.follower.getNavigation().getPath();
                    helper.assertTrue(
                            path == null || path.getTarget().getZ() == need.getZ(),
                            "it walks to the trail and not to its need");
                    double away =
                            Vec3.atBottomCenterOf(need)
                                    .subtract(scene.follower.position())
                                    .horizontalDistance();
                    helper.assertTrue(away < 2.5, "it is " + away + " blocks from its need");
                })
                .thenExecute(scene::end)
                .thenSucceed();
    }

    /**
     * Three others wait before the follower, so it holds the last of the four places of the level.
     * It comes near the trail and gives its ask up. In that tick a stranger gets the place.
     */
    public static void aCancelledFallbackDelaysNoOtherAnimal(GameTestHelper helper) {
        FarFollower scene = new FarFollower(helper);
        helper.startSequence()
                .thenWaitUntil(scene::assertAsksSoon)
                .thenExecute(scene::holdBackSearches)
                .thenWaitUntil(() ->
                        helper.assertTrue(scene.refusals() >= 3, "the follower does not ask yet"))
                .thenExecute(() -> {
                    scene.letOneSearchGo();
                    helper.assertFalse(scene.hasPlaceForStranger(), "a place is free too early");
                    Vec3 place = scene.follower.position();
                    scene.follower.setPos(place.x, place.y, scene.trailZ() + 5);
                })
                .thenExecuteAfter(
                        1,
                        () -> {
                            helper.assertFalse(
                                    scene.follower.getNavigation().isInProgress(),
                                    "it got its path");
                            helper.assertTrue(
                                    scene.hasPlaceForStranger(),
                                    "the cancelled ask still holds its place");
                            scene.letSearchesGo();
                        })
                .thenExecute(scene::end)
                .thenSucceed();
    }

    /**
     * Two herds go the same way, 51 blocks apart, each on its first journey. A follower of the
     * weaker one waits for a path to its trail when the herds merge. The path that it gets then
     * leads to the trail of the herd that took it in.
     */
    public static void aFollowerThatWaitsForAPathWhenItsHerdMergesGetsOneToTheNewTrail(
            GameTestHelper helper) {
        StrongPair strong = new StrongPair(helper);
        FarFollower[] weak = new FarFollower[1];
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, strong::start)
                .thenWaitUntil(strong::assertHasLongTrail)
                .thenExecute(() -> weak[0] = new FarFollower(helper, false))
                .thenWaitUntil(() -> weak[0].assertAsksSoon())
                .thenExecute(() -> weak[0].holdBackSearches())
                .thenWaitUntil(() ->
                        helper.assertTrue(weak[0].refusals() >= 3, "the follower does not ask yet"))
                .thenExecute(() -> strong.takeIn(weak[0]))
                .thenExecuteAfter(3, () -> weak[0].letSearchesGo())
                .thenWaitUntil(() -> weak[0].assertWalksToTrail())
                .thenExecute(() -> {
                    Path path = weak[0].follower.getNavigation().getPath();
                    double z = path.getTarget().getZ();
                    helper.assertTrue(
                            Math.abs(z - strong.trailZ()) < Math.abs(z - weak[0].trailZ()),
                            "it walks to the trail of the herd that is no more");
                    strong.end();
                    weak[0].end();
                })
                .thenSucceed();
    }

    /** The follower is on its path to the old trail already. */
    public static void aFollowerOnItsPathWhenItsHerdMergesTurnsToTheNewTrail(
            GameTestHelper helper) {
        StrongPair strong = new StrongPair(helper);
        FarFollower[] weak = new FarFollower[1];
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, strong::start)
                .thenWaitUntil(strong::assertHasLongTrail)
                .thenExecute(() -> weak[0] = new FarFollower(helper, false))
                .thenWaitUntil(() -> weak[0].assertAsksSoon())
                .thenWaitUntil(() -> weak[0].assertWalksToTrail())
                .thenExecute(() -> strong.takeIn(weak[0]))
                .thenExecuteAfter(
                        // It looks at its herd again 10 ticks after the start of a walk.
                        12,
                        () -> {
                            Path path = weak[0].follower.getNavigation().getPath();
                            helper.assertTrue(
                                    path == null || path.isDone() || leadsTo(path, strong, weak[0]),
                                    "it goes on to the trail of the herd that is no more");
                        })
                .thenWaitUntil(() -> weak[0].assertWalksToTrail())
                .thenExecute(() -> {
                    Path path = weak[0].follower.getNavigation().getPath();
                    helper.assertTrue(
                            leadsTo(path, strong, weak[0]),
                            "its path leads to "
                                    + helper.relativeVec(Vec3.atCenterOf(path.getTarget()))
                                    + " from "
                                    + helper.relativeVec(weak[0].follower.position()));
                    strong.end();
                    weak[0].end();
                })
                .thenSucceed();
    }

    /** Whether a path leads to the trail of the strong herd, and not to that of the weak one. */
    private static boolean leadsTo(Path path, StrongPair strong, FarFollower weak) {
        double z = path.getTarget().getZ();
        return Math.abs(z - strong.trailZ()) < Math.abs(z - weak.trailZ());
    }

    /** A herd of two that is stronger than each other one, on its way over the field. */
    private static final class StrongPair {
        /** The follower stands 31 blocks from it, too far to join this herd by itself. */
        private static final int ROW = MIDDLE + 51;

        private static final int START_X = 10;
        private static final double AGGRESSION = 100;

        /** With so long a trail the place of the follower lies ahead of it, in blocks. */
        private static final double LONG_TRAIL = 20;

        private final GameTestHelper helper;
        private final Dinosaur leader;
        private final Dinosaur mate;

        StrongPair(GameTestHelper helper) {
            this.helper = helper;
            LandPathGameTests.setMorning(helper);
            this.leader =
                    HerdGameTests.hatch(
                            helper, EntityInit.GALLIMIMUS.get(), at(START_X, ROW), AGGRESSION);
            this.mate =
                    HerdGameTests.hatch(
                            helper, EntityInit.GALLIMIMUS.get(), at(START_X - 5, ROW), 0);
            helper.onEachTick(() -> {
                Travel.keepFresh(this.leader);
                Travel.keepFresh(this.mate);
            });
        }

        void start() {
            this.lookForHerd(this.leader);
            HerdScenes.assertOneHerd(this.helper, List.of(this.leader, this.mate));
            JourneyScenes.openGround(this.leader);
            this.helper.assertTrue(
                    LeaderJourney.beginRoam(this.leader, this.helper.absoluteVec(at(100, ROW))),
                    "the strong leader starts no journey");
        }

        private void lookForHerd(Dinosaur animal) {
            ServerLevel level = this.helper.getLevel();
            new JoinGroup<Dinosaur>().tryStart(level, animal, level.getGameTime());
        }

        void assertHasLongTrail() {
            double x = LandPathGameTests.relative(this.helper, this.leader).x;
            this.helper.assertTrue(x > START_X + LONG_TRAIL, "the strong leader is at x " + x);
        }

        /** The leader of the other herd comes near, and its whole herd joins this one. */
        void takeIn(FarFollower other) {
            Dinosaur weakLeader = other.travel.leader();
            weakLeader.setPos(this.mate.position().add(0, 0, -5));
            this.lookForHerd(weakLeader);
            DinoGroup own = GroupManager.groupOf(this.leader);
            DinoGroup others = GroupManager.groupOf(other.follower);
            this.helper.assertTrue(
                    own == others,
                    "the herds did not merge: "
                            + describe(own)
                            + " and "
                            + describe(others)
                            + ", ranks "
                            + Dominance.of(this.leader)
                            + " and "
                            + Dominance.of(weakLeader)
                            + ", "
                            + weakLeader.distanceTo(this.mate)
                            + " blocks apart, leads: "
                            + GroupManager.isLeader(weakLeader));
            this.helper.assertTrue(GroupManager.isLeader(this.leader), "the wrong one leads");
        }

        private static String describe(@Nullable DinoGroup herd) {
            return herd == null ? "no herd" : herd.size() + " animals";
        }

        double trailZ() {
            return this.helper.absoluteVec(at(0, ROW)).z;
        }

        void end() {
            this.leader.discard();
            this.mate.discard();
        }
    }

    /** A herd of four on the way over the field, and one of them 20 blocks beside the trail. */
    private static final class FarFollower {
        private static final int START_X = 24;
        private static final int BESIDE = 20;

        /** A follower goes when its slot is so near before the end of the trail, in blocks. */
        private static final double ASKS_BEFORE_TRAIL = 0.5;

        /** The trail gets a point after each block of way, up to one tick's walk later. */
        private static final double TRAIL_STEP = 1.1;

        /** The yaw of the way that the leader takes. */
        private static final float EAST = -90;

        private final GameTestHelper helper;
        private final Travel travel;
        private final Dinosaur follower;
        private final List<UUID> waiting = new ArrayList<>();

        FarFollower(GameTestHelper helper) {
            this(helper, true);
        }

        /** As {@link Travel}: a second herd leaves the first one on the field. */
        FarFollower(GameTestHelper helper, boolean isFirst) {
            this.helper = helper;
            TestCleanup.countSearches(helper);
            this.travel =
                    new Travel(
                            helper,
                            EntityInit.GALLIMIMUS.get(),
                            List.of(
                                    at(START_X, MIDDLE),
                                    at(START_X - 4, MIDDLE - 2),
                                    at(START_X - 4, MIDDLE + 2),
                                    at(START_X, MIDDLE + BESIDE)),
                            isFirst);
            this.follower = this.travel.animals.getLast();
            this.travel.startAfterStanding(at(100, MIDDLE));
            helper.onEachTick(this::keepLeaderAhead);
            helper.onEachTick(this::holdPlaces);
        }

        /**
         * The herd forms in the tick in which the journey starts, so the leader looks at the
         * newcomers while it calls: it would turn away from its way, and its trail would begin with
         * a bend beside the follower. The follower must ask first when its slot is on the trail.
         */
        private void keepLeaderAhead() {
            if (this.travel.isUnderWay()
                    && this.travel.herd().journeyPhase() == JourneyState.Phase.CALLING) {
                Dinosaur leader = this.travel.leader();
                leader.setYRot(EAST);
                leader.setYBodyRot(EAST);
                leader.setYHeadRot(EAST);
            }
        }

        private double trailZ() {
            return this.helper.absoluteVec(at(0, MIDDLE)).z;
        }

        /**
         * The follower asks in the tick in which its slot comes near enough to the trail. The slot
         * moves with each new point of the trail, so the scene must see it one whole step before.
         */
        void assertAsksSoon() {
            double slot = this.travel.herd().targetArcOf(this.follower.getUUID());
            this.helper.assertTrue(
                    slot > -(ASKS_BEFORE_TRAIL + TRAIL_STEP),
                    "the slot of the follower is not near the trail: " + slot);
        }

        /**
         * Puts four strangers into the line of the level, before the follower asks. Until {@link
         * #letSearchesGo} no search of an animal runs.
         */
        void holdBackSearches() {
            this.assertNoPathYet();
            this.helper.assertValueEqual(this.refusals(), 0, "the refusals before the hold");
            for (int i = 0; i < LEVEL_PLACES; i++) {
                this.waiting.add(UUID.randomUUID());
            }
            this.holdPlaces();
        }

        /** The strangers ask again: one that is silent for 20 ticks loses its place. */
        private void holdPlaces() {
            if (this.waiting.isEmpty()) {
                return;
            }
            // With no search per tick none of them gets its turn. The next animal that asks sets
            // the number of the level again.
            SearchAdmission closed = SearchAdmission.of(this.helper.getLevel(), 0);
            for (UUID stranger : this.waiting) {
                SearchAdmission.admitAll(stranger, this.now(), closed);
            }
        }

        void letSearchesGo() {
            while (!this.waiting.isEmpty()) {
                this.letOneSearchGo();
            }
        }

        void letOneSearchGo() {
            SearchAdmission.withdraw(this.waiting.removeLast(), this.gate());
        }

        /** Whether one who waits in no line gets a place now, after all that wait. */
        boolean hasPlaceForStranger() {
            for (SearchCount.Search search : SearchCount.searches()) {
                this.helper.assertFalse(
                        search.gameTime() == this.now() && search.outcome() != Outcome.REFUSED,
                        "a search ran in this tick, so the test cannot count the places");
            }
            return SearchAdmission.admitNoQueue(UUID.randomUUID(), this.now(), this.gate());
        }

        private SearchAdmission gate() {
            return SearchAdmission.of(this.helper.getLevel(), LEVEL_PLACES);
        }

        private long now() {
            return this.helper.getLevel().getGameTime();
        }

        int refusals() {
            return this.count(true);
        }

        /** The searches of the follower that ran. */
        int searches() {
            return this.count(false);
        }

        private int count(boolean isRefused) {
            int count = 0;
            for (SearchCount.Search search : SearchCount.searches()) {
                if (search.animal().equals(this.follower.getUUID())
                        && (search.outcome() == Outcome.REFUSED) == isRefused) {
                    count++;
                }
            }
            return count;
        }

        void assertNoPathYet() {
            this.helper.assertFalse(
                    this.follower.getNavigation().isInProgress()
                            || BrainUtil.hasMemory(this.follower, MemoryModuleType.WALK_TARGET),
                    "the follower has a path while no search runs");
        }

        void assertWalksToTrail() {
            this.helper.assertTrue(
                    this.follower.getNavigation().isInProgress()
                            && BrainUtil.hasMemory(this.follower, MemoryModuleType.WALK_TARGET),
                    "the follower does not walk on a path");
        }

        void end() {
            this.travel.end();
        }
    }

    // Corridors and bands.

    /**
     * Twenty animals walk through a corridor 2 wide and 10 long. In it they walk one behind the
     * other, and behind it they stand in their wedge again.
     */
    public static void aTwentyAnimalHerdPassesATwoWideCorridorInSingleFileAndRegroups(
            GameTestHelper helper) {
        int firstX = 14;
        int lastX = 23;
        WalkVerdict walls = wallWithAGap(helper, firstX, lastX, 24, 11);
        HerdScenes.swapCapacity(helper, EntityInit.GALLIMIMUS.get(), 20);
        Travel travel =
                new Travel(
                        helper,
                        EntityInit.GALLIMIMUS.get(),
                        startGrid(new BlockPos(2, FLOOR_Y, 4), 6, 20));
        travel.animals.forEach(walls::watch);
        travel.startAfterStanding(at(60, 12).add(-0.5, 0, -0.5));
        helper.onEachTick(() -> travel.assertSingleFile(firstX, lastX + 1));
        helper.succeedWhen(() -> {
            travel.assertInFormation(
                    1,
                    () -> {
                        travel.assertAllPast(lastX + 1);
                        travel.assertFewPassers();
                        travel.assertAbreast(7);
                    });
            travel.end();
        });
    }

    /**
     * Thirty-six animals: three wedges, one behind the other, with free ground between them. They
     * walk so, and they stand so at the end.
     */
    public static void aHerdOfThirtySixWalksAsThreeBandsOnOneRoute(GameTestHelper helper) {
        Travel travel = thirtySix(helper);
        travel.startAfterStanding(at(108, MIDDLE));
        int[] ticksApart = new int[1];
        helper.onEachTick(() -> ticksApart[0] += travel.walksInOpenBands(3) ? 1 : 0);
        helper.succeedWhen(() -> {
            helper.assertTrue(
                    ticksApart[0] >= BANDS_APART_TICKS,
                    "the bands walked apart for only "
                            + ticksApart[0]
                            + " ticks; at the end of the walk: "
                            + travel.bandsAtLastStep);
            travel.assertInFormation(
                    3,
                    () -> {
                        for (int band = 1; band < 3; band++) {
                            travel.assertBandGap(
                                    band,
                                    OPEN_BAND_STEP - GAP_TOLERANCE,
                                    OPEN_BAND_STEP + GAP_TOLERANCE);
                        }
                        for (Dinosaur animal : travel.animals) {
                            double beside = Math.abs(travel.relative(animal).z - MIDDLE - 0.5);
                            helper.assertTrue(
                                    beside < 6, "a member walks " + beside + " beside the route");
                        }
                    });
            travel.end();
        });
    }

    /**
     * Behind the start of thirty-six animals stands a wall with a gap 2 wide. A band that comes to
     * the gap closes up to the one ahead, in single file. At the end of the journey all three stand
     * apart again.
     */
    public static void inAGapTheBandsCloseUpToOneFileAndOpenAgainBehindIt(GameTestHelper helper) {
        int firstX = 17;
        int lastX = 19;
        WalkVerdict walls = wallWithAGap(helper, firstX, lastX, HerdScenes.FIELD_BLOCKS, MIDDLE);
        Travel travel = thirtySix(helper);
        travel.animals.forEach(walls::watch);
        travel.startAfterStanding(at(108, MIDDLE).add(0, 0, 0.5));
        double[] nearest = {Double.MAX_VALUE, Double.MAX_VALUE, Double.MAX_VALUE};
        helper.onEachTick(() -> {
            travel.assertSingleFile(firstX, lastX + 1);
            for (int band = 1; band < 3 && travel.isUnderWay(); band++) {
                Dinosaur lead = travel.leadOf(band);
                double x = lead == null ? 0 : travel.relative(lead).x;
                if (x > firstX && x < lastX + 1) {
                    nearest[band] = Math.min(nearest[band], travel.blocksToBandAhead(band));
                }
            }
        });
        helper.succeedWhen(() -> {
            travel.assertInFormation(
                    3,
                    () -> {
                        travel.assertAllPast(lastX + 1);
                        travel.assertFewPassers();
                        for (int band = 1; band < 3; band++) {
                            helper.assertTrue(
                                    nearest[band] < 2 * GALLIMIMUS_TIGHT_PITCH,
                                    "band "
                                            + band
                                            + " came through "
                                            + nearest[band]
                                            + " behind the one ahead");
                            travel.assertBandGap(
                                    band,
                                    OPEN_BAND_STEP - GAP_TOLERANCE,
                                    OPEN_BAND_STEP + GAP_TOLERANCE);
                        }
                    });
            travel.end();
        });
    }

    /**
     * The leader walks to a need out of the herd area: the whole herd comes in one short column.
     */
    public static void onAnUrgentTripAHerdOfThirtySixIsOneFormation(GameTestHelper helper) {
        Travel travel = thirtySix(helper);
        Vec3 goal = at(80, MIDDLE);
        helper.onEachTick(() -> travel.walkToNeed(goal));
        helper.succeedWhen(() -> {
            travel.assertInFormation(
                    3,
                    () -> {
                        // Three times 4 rows, and a step to each of the 2 lead animals behind the
                        // first band.
                        double column = 14 * GALLIMIMUS_TIGHT_PITCH;
                        double depth = travel.farthestFromLeader();
                        helper.assertTrue(
                                depth < column + AT_SLOT_BLOCKS && depth > column - 4,
                                "the column is " + depth + " blocks long");
                        for (int band = 1; band < 3; band++) {
                            travel.assertBandGap(band, 1.5, GALLIMIMUS_TIGHT_PITCH + 1.5);
                        }
                    });
            travel.end();
        });
    }

    // Who comes later.

    /**
     * Two join in the tick in which the herd sets off. The bodies of the tick are noted already, so
     * the list of followers from which the journey starts lacks the first one. Both walk along, the
     * later one as the last of the column.
     */
    public static void aMemberThatJoinsInTheTickTheJourneyStartsGetsASlot(GameTestHelper helper) {
        Travel travel =
                new Travel(
                        helper,
                        EntityInit.GALLIMIMUS.get(),
                        List.of(
                                at(24, MIDDLE),
                                at(20, MIDDLE - 2),
                                at(20, MIDDLE + 2),
                                at(16, MIDDLE)));
        Dinosaur early = travel.stranger(at(12, MIDDLE - 6));
        Dinosaur newcomer = travel.stranger(at(12, MIDDLE + 6));
        helper.startSequence()
                .thenExecuteAfter(
                        STAND_TICKS,
                        () -> {
                            travel.formHerd();
                            LevelBodies.of(helper.getLevel());
                            travel.join(early);
                            travel.start(at(90, MIDDLE));
                            travel.join(newcomer);
                        })
                .thenWaitUntil(() -> {
                    travel.assertHasSlot(early);
                    travel.assertHasSlot(newcomer);
                })
                .thenExecute(() -> travel.assertIsLast(newcomer))
                .thenWaitUntil(() -> travel.assertInFormation(1))
                .thenExecute(travel::end)
                .thenSucceed();
    }

    /** One unloads and loads again while the herd walks: it gets a place again and comes there. */
    public static void aMemberThatLoadsDuringAJourneyGetsASlot(GameTestHelper helper) {
        Travel travel =
                new Travel(
                        helper,
                        EntityInit.GALLIMIMUS.get(),
                        List.of(
                                at(24, MIDDLE),
                                at(20, MIDDLE - 2),
                                at(20, MIDDLE + 2),
                                at(16, MIDDLE),
                                at(16, MIDDLE + 4)));
        travel.startAfterStanding(at(100, MIDDLE));
        Dinosaur gone = travel.animals.get(1);
        CompoundTag[] saved = new CompoundTag[1];
        helper.startSequence()
                .thenWaitUntil(() -> travel.assertAtSlot(gone))
                .thenExecute(() -> {
                    saved[0] = unload(helper, gone);
                })
                .thenExecuteAfter(
                        60,
                        () -> {
                            helper.assertTrue(travel.herd().size() == 5, "it left its herd");
                            helper.assertTrue(
                                    Double.isNaN(travel.herd().targetArcOf(gone.getUUID())),
                                    "an animal that is not loaded has a slot");
                            travel.animals.set(1, load(helper, saved[0]));
                        })
                .thenExecuteAfter(
                        2,
                        () -> {
                            travel.assertHasSlot(travel.animals.get(1));
                            travel.assertIsLast(travel.animals.get(1));
                        })
                .thenWaitUntil(() -> travel.assertInFormation(1))
                .thenExecute(travel::end)
                .thenSucceed();
    }

    /** Takes an animal out of the world as an unloaded chunk does, and returns what is saved. */
    private static CompoundTag unload(GameTestHelper helper, Dinosaur animal) {
        TagValueOutput output =
                TagValueOutput.createWithContext(
                        ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
        animal.saveWithoutId(output);
        animal.setRemoved(Entity.RemovalReason.UNLOADED_TO_CHUNK);
        return output.buildResult();
    }

    /** The same animal, with its id, at the place where it was. */
    private static Dinosaur load(GameTestHelper helper, CompoundTag saved) {
        ServerLevel level = helper.getLevel();
        Dinosaur animal = EntityInit.GALLIMIMUS.get().create(level, EntitySpawnReason.LOAD);
        helper.assertTrue(animal != null, "the animal does not load");
        animal.load(
                TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved));
        helper.assertTrue(level.addFreshEntity(animal), "the world does not take the animal");
        return animal;
    }

    /**
     * A Triceratops walks slowly. A fifth one comes from the side in the middle of the way: no pair
     * stays too close, and at the end each stands at its slot.
     */
    public static void aSlowHerdDoesNotBunchUpWhenAMemberJoinsFromTheSide(GameTestHelper helper) {
        Travel travel =
                new Travel(
                        helper,
                        EntityInit.TRICERATOPS.get(),
                        List.of(
                                at(24, MIDDLE),
                                at(18, MIDDLE - 3),
                                at(18, MIDDLE + 3),
                                at(12, MIDDLE)));
        travel.startAfterStanding(at(80, MIDDLE));
        Dinosaur newcomer = travel.stranger(at(40, MIDDLE + 14));
        int[][] close = new int[5][5];
        helper.startSequence()
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                travel.isUnderWay() && travel.relative(travel.leader()).x > 40,
                                "the leader has not passed the newcomer"))
                .thenExecute(() -> {
                    travel.join(newcomer);
                    helper.onEachTick(
                            () -> HerdGameTests.checkSpacing(helper, travel.animals, close));
                })
                .thenWaitUntil(() -> travel.assertInFormation(1))
                .thenExecute(travel::end)
                .thenSucceed();
    }

    /**
     * Fifty animals walk through a corridor 2 wide and 140 long: their column of 137 blocks is
     * longer than the 128 points that a trail once had. The last one comes through too.
     */
    public static void inAHerdOfFiftyInALongCorridorTheLastMemberCrosses(GameTestHelper helper) {
        int corridorEnd = 188;
        HerdScenes.swapCapacity(helper, EntityInit.GALLIMIMUS.get(), 50);
        Travel travel =
                new Travel(
                        helper,
                        EntityInit.GALLIMIMUS.get(),
                        startGrid(new BlockPos(3, FLOOR_Y, 1), 5, 50));
        travel.startAfterStanding(new Vec3(corridorEnd + 145, FLOOR_Y, 8));
        helper.succeedWhen(() -> {
            travel.assertAllPast(corridorEnd);
            helper.assertTrue(
                    travel.herd().state() == HerdState.TRAVEL, "the journey ended before that");
            travel.end();
        });
    }

    /**
     * A member of the left lane walks in the right lane, and the mates behind it there are a row
     * late each. So the herd has a hole on the left side, with mates in between. It closes on the
     * way. Sometimes a herd closes such a hole without a change of the slots, so this is only a
     * guard: {@code TravelOrderTest} and {@code HoleWatchTest} hold the rule.
     */
    public static void aHerdWithAHoleClosesItOnTheWay(GameTestHelper helper) {
        HerdScenes.swapCapacity(helper, EntityInit.GALLIMIMUS.get(), HOLE_HERD);
        Travel travel =
                new Travel(
                        helper,
                        EntityInit.GALLIMIMUS.get(),
                        startGrid(new BlockPos(2, FLOOR_Y, MIDDLE - 5), 5, HOLE_HERD));
        travel.startAfterStanding(at(108, MIDDLE));
        helper.startSequence()
                .thenWaitUntil(() -> {
                    double x = travel.relative(travel.leader()).x;
                    helper.assertTrue(x > 35, "the leader is only at x " + x);
                })
                .thenExecute(travel::placeWithAHole)
                .thenExecuteAfter(
                        HOLE_TICKS,
                        () -> {
                            helper.assertTrue(
                                    travel.herd().journeyPhase() == JourneyState.Phase.WALKING,
                                    "the journey is over");
                            travel.assertHasNoHole();
                            travel.end();
                        })
                .thenSucceed();
    }

    /** At the end of the journey the last member stands beside the leader: it goes back. */
    public static void aMemberAheadOfItsSlotAtTheEndGoesBackToIt(GameTestHelper helper) {
        Travel travel =
                new Travel(
                        helper,
                        EntityInit.GALLIMIMUS.get(),
                        List.of(
                                at(24, MIDDLE),
                                at(20, MIDDLE - 2),
                                at(20, MIDDLE + 2),
                                at(16, MIDDLE)));
        travel.startAfterStanding(at(60, MIDDLE));
        helper.startSequence()
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                travel.herd().journeyPhase() == JourneyState.Phase.SETTLING,
                                "the journey is not over"))
                .thenExecute(() -> {
                    Vec3 front = travel.leader().position();
                    travel.animals.getLast().setPos(front.x + 2, front.y, front.z + 4);
                })
                .thenWaitUntil(() -> travel.assertInFormation(1))
                .thenExecute(travel::end)
                .thenSucceed();
    }

    // The scene.

    private static Travel thirtySix(GameTestHelper helper) {
        HerdScenes.swapCapacity(helper, EntityInit.GALLIMIMUS.get(), 36);
        return new Travel(
                helper,
                EntityInit.GALLIMIMUS.get(),
                startGrid(new BlockPos(2, FLOOR_Y, MIDDLE - 12), 9, 36));
    }

    private static Vec3 at(int x, int z) {
        return new Vec3(x + 0.5, FLOOR_Y, z + 0.5);
    }

    /**
     * Places in columns of so many, 2.4 blocks apart, the first one in the middle of the east side:
     * the animal there leads and does not have to walk through its herd.
     */
    private static List<Vec3> startGrid(BlockPos northWest, int rows, int count) {
        List<Vec3> places =
                HerdScenes.grid(northWest, Math.ceilDiv(count, rows), count, START_STEP);
        double middle = northWest.getZ() + 0.5 + START_STEP * (rows - 1) / 2;
        places.sort(
                Comparator.comparingDouble((Vec3 place) -> -place.x)
                        .thenComparingDouble(place -> Math.abs(place.z - middle)));
        return places;
    }

    /** Builds a wall across an arena with a gap of two rows, the first of them {@code gapZ}. */
    private static WalkVerdict wallWithAGap(
            GameTestHelper helper, int firstX, int lastX, int depth, int gapZ) {
        BlockPos first = new BlockPos(firstX, FLOOR_Y, 0);
        BlockPos last = new BlockPos(lastX, FLOOR_Y + WALL_HEIGHT - 1, depth - 1);
        for (BlockPos pos : BlockPos.betweenClosed(first, last)) {
            if (pos.getZ() != gapZ && pos.getZ() != gapZ + 1) {
                helper.setBlock(pos, Blocks.STONE);
            }
        }
        double top = FLOOR_Y + WALL_HEIGHT;
        return WalkVerdict.of(
                helper,
                List.of(
                        new AABB(firstX, FLOOR_Y, 0, lastX + 1, top, gapZ),
                        new AABB(firstX, FLOOR_Y, gapZ + 2, lastX + 1, top, depth)));
    }

    /** One herd and its journey. The first animal leads. */
    private static final class Travel {
        private final GameTestHelper helper;
        private final EntityType<? extends Dinosaur> type;
        private final List<Dinosaur> animals = new ArrayList<>();
        private boolean isUnderWay;

        /** What was not true yet in the latest tick of the close-up. */
        @Nullable private String unmet;

        /** The bands in the latest tick of the walk, for the message of a test that fails. */
        private String bandsAtLastStep = "no walk";

        /** Who came through the corridor on a path of its own, on which it may pass its mates. */
        private final Set<UUID> passers = new HashSet<>();

        /** The first herd of a test. It begins the morning, and that clears the field. */
        Travel(GameTestHelper helper, EntityType<? extends Dinosaur> type, List<Vec3> places) {
            this(helper, type, places, true);
        }

        /**
         * @param isFirst whether this is the first herd of the test; a later one leaves the others
         */
        Travel(
                GameTestHelper helper,
                EntityType<? extends Dinosaur> type,
                List<Vec3> places,
                boolean isFirst) {
            this.helper = helper;
            this.type = type;
            if (isFirst) {
                LandPathGameTests.setMorning(helper);
            }
            ChunkLoadWatch.guard(helper);
            for (Vec3 place : places) {
                double aggression = this.animals.isEmpty() ? LEADER_AGGRESSION : 0;
                this.animals.add(HerdGameTests.hatch(helper, type, place, aggression));
            }
            helper.onEachTick(() -> this.animals.forEach(Travel::keepFresh));
        }

        /** Nobody lies down or leaves the herd for a need. */
        private static void keepFresh(Dinosaur animal) {
            DinoNeedsUtils.setCurrentHunger(animal, DinoNeedsUtils.getMaxHunger(animal));
            DinoNeedsUtils.setCurrentThirst(animal, DinoNeedsUtils.getMaxThirst(animal));
            DinoNeedsUtils.setCurrentStamina(animal, DinoNeedsUtils.getMaxStamina(animal));
        }

        /** Spawns an animal of the species that has no herd and stands where it is. */
        Dinosaur stranger(Vec3 place) {
            Dinosaur animal = HerdGameTests.hatch(this.helper, this.type, place, 0);
            animal.setNoAi(true);
            return animal;
        }

        void join(Dinosaur newcomer) {
            newcomer.setNoAi(false);
            this.animals.add(newcomer);
            this.formHerd();
        }

        void formHerd() {
            ServerLevel level = this.helper.getLevel();
            for (int round = 0; round < 4 && HerdScenes.herdOf(this.animals) == null; round++) {
                for (Dinosaur animal : this.animals) {
                    new JoinGroup<Dinosaur>().tryStart(level, animal, level.getGameTime());
                }
            }
            HerdScenes.assertOneHerd(this.helper, this.animals);
        }

        void startAfterStanding(Vec3 goal) {
            this.helper.runAfterDelay(
                    STAND_TICKS,
                    () -> {
                        this.formHerd();
                        this.assertKeepsDistance();
                        this.start(goal);
                    });
        }

        /** At the start nobody stands nearer to a mate than the hard minimum lets it walk. */
        private void assertKeepsDistance() {
            for (int i = 0; i < this.animals.size(); i++) {
                for (int j = i + 1; j < this.animals.size(); j++) {
                    double spare = HerdSpacing.spareGapOf(this.animals.get(i), this.animals.get(j));
                    this.helper.assertTrue(
                            spare >= 0, "two stand " + -spare + " blocks too near at the start");
                }
            }
        }

        void start(Vec3 goal) {
            Dinosaur leader = this.leader();
            this.helper.assertTrue(leader == this.animals.getFirst(), "another animal leads");
            JourneyScenes.openGround(leader);
            this.helper.assertTrue(
                    LeaderJourney.beginRoam(leader, this.helper.absoluteVec(goal)),
                    "the leader starts no journey");
            this.isUnderWay = true;
        }

        /** Gives the leader a walk to a need, and a new one when the library ends a walk. */
        void walkToNeed(Vec3 goal) {
            if (this.helper.getTick() < STAND_TICKS) {
                return;
            }
            if (!this.isUnderWay) {
                this.formHerd();
                this.isUnderWay = true;
            }
            Dinosaur leader = this.leader();
            Vec3 way = this.helper.absoluteVec(goal).subtract(leader.position());
            boolean isThere = way.horizontalDistance() < 3;
            if (!isThere && !BrainUtil.hasMemory(leader, MemoryModuleType.WALK_TARGET)) {
                WalkTarget walk = new WalkTarget(this.helper.absoluteVec(goal), 0.8F, 1);
                BrainUtil.setMemory(leader, MemoryModuleType.WALK_TARGET, walk);
            }
        }

        boolean isUnderWay() {
            return this.isUnderWay;
        }

        DinoGroup herd() {
            DinoGroup herd = GroupManager.groupOf(this.animals.getFirst());
            this.helper.assertTrue(herd != null, "the herd is not formed yet");
            return herd;
        }

        Dinosaur leader() {
            Dinosaur leader = GroupManager.leaderOf(this.herd(), this.helper.getLevel());
            this.helper.assertTrue(leader != null, "the herd has no leader");
            return leader;
        }

        Vec3 relative(Dinosaur animal) {
            return LandPathGameTests.relative(this.helper, animal);
        }

        /**
         * Sets the followers down at their slots, but one from the left end of a row at the right
         * end of it, and the mates in the right lane from there on one row late.
         */
        void placeWithAHole() {
            DinoGroup herd = this.herd();
            Map<Dinosaur, Vec3> slots = new LinkedHashMap<>();
            for (Dinosaur animal : this.animals.subList(1, this.animals.size())) {
                slots.put(animal, this.slotPlace(animal));
            }
            Dinosaur left =
                    Collections.min(
                            slots.keySet(),
                            Comparator.comparingDouble(each -> herd.laneOffsetOf(each.getUUID())));
            Vec3 hole = slots.get(left);
            double laneOfHole = herd.laneOffsetOf(left.getUUID());
            slots.forEach((animal, slot) -> {
                double lane = herd.laneOffsetOf(animal.getUUID());
                boolean isLate = Math.abs(lane + laneOfHole) < 0.1 && slot.x < hole.x + 1;
                double x = slot.x - WALKS_BEHIND_BLOCKS - (isLate ? GALLIMIMUS_OPEN_PITCH : 0);
                animal.setPos(x, slot.y, slot.z);
            });
            double middle = this.leader().getZ();
            left.setPos(hole.x - WALKS_BEHIND_BLOCKS, hole.y, 2 * middle - hole.z);
            double away = herd.blocksFromSlot(left);
            this.helper.assertTrue(away > 5, "the hole is only " + away + " blocks away");
        }

        /**
         * Returns the slot of a follower behind a leader that walks straight east. It sets the
         * animal down there, because the herd tells only how far an animal is from its slot.
         */
        private Vec3 slotPlace(Dinosaur animal) {
            DinoGroup herd = this.herd();
            Vec3 front = this.leader().position();
            double lane = herd.laneOffsetOf(animal.getUUID());
            animal.setPos(front);
            double away = herd.blocksFromSlot(animal);
            double behind = Math.sqrt(Math.max(0, away * away - lane * lane));
            animal.setPos(front.x - behind, front.y, front.z + lane);
            if (herd.blocksFromSlot(animal) > Math.abs(lane)) {
                animal.setPos(front.x - behind, front.y, front.z - lane);
            }
            return animal.position();
        }

        void assertHasNoHole() {
            for (Dinosaur animal : this.animals.subList(1, this.animals.size())) {
                double blocks = this.herd().blocksFromSlot(animal);
                this.helper.assertTrue(
                        blocks <= WALKS_AT_SLOT_BLOCKS,
                        animal.getId() + " still walks " + blocks + " blocks from its slot");
            }
        }

        void assertHasSlot(Dinosaur animal) {
            this.helper.assertFalse(
                    Double.isNaN(this.herd().targetArcOf(animal.getUUID())), "it has no slot");
        }

        void assertIsLast(Dinosaur animal) {
            double arc = this.herd().targetArcOf(animal.getUUID());
            for (Dinosaur other : this.animals) {
                this.helper.assertFalse(
                        this.herd().targetArcOf(other.getUUID()) < arc,
                        "another member walks behind the newcomer");
            }
        }

        void assertAtSlot(Dinosaur animal) {
            double blocks = this.herd().blocksFromSlot(animal);
            this.helper.assertTrue(
                    blocks <= AT_SLOT_BLOCKS,
                    animal.getId()
                            + " is "
                            + blocks
                            + " blocks from its slot, at "
                            + this.relative(animal));
        }

        /** The journey is over, and the herd closes up: each follower stands at its slot. */
        void assertInFormation(int bands) {
            this.assertInFormation(bands, () -> {});
        }

        /**
         * {@link #assertInFormation(int)}, and more that must be true at the same time. The
         * close-up ends as soon as all have arrived. What was not true then can come true no more,
         * so the test names it.
         */
        void assertInFormation(int bands, Runnable more) {
            DinoGroup herd = this.herd();
            this.helper.assertTrue(
                    herd.journeyPhase() == JourneyState.Phase.SETTLING,
                    this.unmet == null
                            ? "the journey is not over: " + herd.journeyPhase()
                            : "at the end of the close-up: " + this.unmet);
            try {
                more.run();
                this.helper.assertValueEqual(herd.bandCount(), bands, "the bands of the herd");
                for (Dinosaur animal : this.animals) {
                    if (animal != this.leader()) {
                        this.assertAtSlot(animal);
                    }
                }
            } catch (GameTestAssertException e) {
                this.unmet = e.getMessage();
                throw e;
            }
        }

        /** At least so many followers walk beside the trail: the herd is no file. */
        void assertAbreast(int least) {
            int count = 0;
            for (Dinosaur animal : this.animals) {
                if (Math.abs(this.herd().laneOffsetOf(animal.getUUID())) > 1) {
                    count++;
                }
            }
            this.helper.assertTrue(count >= least, "only " + count + " walk beside the trail");
        }

        void assertAllPast(double x) {
            for (Dinosaur animal : this.animals) {
                double now = this.relative(animal).x;
                this.helper.assertTrue(now > x, animal.getId() + " is only at x " + now);
            }
        }

        /** No two members are side by side between two places of the way. */
        void assertSingleFile(double fromX, double toX) {
            for (int i = 0; i < this.animals.size(); i++) {
                double x = this.relative(this.animals.get(i)).x;
                if (x < fromX || x > toX) {
                    continue;
                }
                if (isGhost(this.animals.get(i))) {
                    this.passers.add(this.animals.get(i).getUUID());
                    continue;
                }
                for (int j = i + 1; j < this.animals.size(); j++) {
                    double other = this.relative(this.animals.get(j)).x;
                    boolean isIn = other >= fromX && other <= toX && !isGhost(this.animals.get(j));
                    this.helper.assertFalse(
                            isIn && Math.abs(x - other) < SIDE_BY_SIDE_BLOCKS,
                            "two members are side by side in the corridor, at "
                                    + this.relative(this.animals.get(i))
                                    + " and "
                                    + this.relative(this.animals.get(j)));
                }
            }
        }

        /** A herd that files needs few paths: at most one member in four comes through on one. */
        void assertFewPassers() {
            this.helper.assertTrue(
                    this.passers.size() * 4 <= this.animals.size(),
                    this.passers.size() + " members came through the corridor on a path");
        }

        /** On a path of its own a member may pass its mates. */
        private static boolean isGhost(Dinosaur animal) {
            return animal.getMoveControl() instanceof HerdMoveControl control
                    && control.ghostExempt();
        }

        /** The lead animal of a later band: the member of it whose slot is the first. */
        @Nullable
        Dinosaur leadOf(int band) {
            DinoGroup herd = this.herd();
            Dinosaur lead = null;
            for (Dinosaur animal : this.animals) {
                if (herd.bandOf(animal.getUUID()) == band
                        && (lead == null
                                || herd.targetArcOf(animal.getUUID())
                                        > herd.targetArcOf(lead.getUUID()))) {
                    lead = animal;
                }
            }
            return lead;
        }

        /**
         * How far the lead animal of a band is behind the last animal of the band ahead, along x.
         */
        double blocksToBandAhead(int band) {
            double last = Double.MAX_VALUE;
            for (Dinosaur animal : this.animals) {
                if (this.herd().bandOf(animal.getUUID()) == band - 1) {
                    last = Math.min(last, this.relative(animal).x);
                }
            }
            Dinosaur lead = this.leadOf(band);
            this.helper.assertTrue(lead != null, "there is no band " + band);
            return last - this.relative(lead).x;
        }

        /** Whether the leader walks and each later band is at its distance from the one ahead. */
        boolean walksInOpenBands(int bands) {
            if (!this.isUnderWay
                    || this.herd().journeyPhase() != JourneyState.Phase.WALKING) {
                return false;
            }
            int count = this.herd().bandCount();
            StringBuilder state = new StringBuilder(count + " bands, " + this.farthestFromSlot());
            boolean isOpen = count == bands;
            for (int band = 1; count == bands && band < bands; band++) {
                double blocks = this.blocksToBandAhead(band);
                isOpen &= Math.abs(blocks - OPEN_BAND_STEP) <= GAP_TOLERANCE;
                state.append(String.format(", band %d is %.1f blocks behind", band, blocks));
            }
            this.bandsAtLastStep = state.toString();
            return isOpen;
        }

        /** Names the follower that is farthest from its slot. */
        private String farthestFromSlot() {
            Dinosaur last = this.leader();
            double most = 0;
            for (Dinosaur animal : this.animals) {
                double blocks = animal == this.leader() ? 0 : this.herd().blocksFromSlot(animal);
                if (blocks > most) {
                    most = blocks;
                    last = animal;
                }
            }
            return String.format(
                    "%d in band %d is %.1f blocks from its slot",
                    last.getId(), this.herd().bandOf(last.getUUID()), most);
        }

        void assertBandGap(int band, double least, double most) {
            double blocks = this.blocksToBandAhead(band);
            this.helper.assertTrue(
                    blocks >= least && blocks <= most,
                    "band " + band + " is " + blocks + " blocks behind the one ahead");
        }

        double farthestFromLeader() {
            double farthest = 0;
            for (Dinosaur animal : this.animals) {
                Vec3 way = animal.position().subtract(this.leader().position());
                farthest = Math.max(farthest, way.horizontalDistance());
            }
            return farthest;
        }

        void end() {
            this.animals.forEach(Dinosaur::discard);
        }
    }
}
