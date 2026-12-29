package net.dumbcode.projectnublar.gametest;

import static net.dumbcode.projectnublar.gametest.JourneyScenes.FIRST_ROW;
import static net.dumbcode.projectnublar.gametest.JourneyScenes.FLOOR_Y;
import static net.dumbcode.projectnublar.gametest.JourneyScenes.FULL;
import static net.dumbcode.projectnublar.gametest.JourneyScenes.MIDDLE_ROW;
import static net.dumbcode.projectnublar.gametest.JourneyScenes.ONE_TICK_BLOCKS;
import static net.dumbcode.projectnublar.gametest.JourneyScenes.RIVER_LAST;
import static net.dumbcode.projectnublar.gametest.JourneyScenes.assertDoesNotSwim;
import static net.dumbcode.projectnublar.gametest.JourneyScenes.assertEnd;
import static net.dumbcode.projectnublar.gametest.JourneyScenes.assertHasRoomBehind;
import static net.dumbcode.projectnublar.gametest.JourneyScenes.assertIsAcross;
import static net.dumbcode.projectnublar.gametest.JourneyScenes.assertIsEastOf;
import static net.dumbcode.projectnublar.gametest.JourneyScenes.drinks;
import static net.dumbcode.projectnublar.gametest.JourneyScenes.fenceRing;
import static net.dumbcode.projectnublar.gametest.JourneyScenes.jumps;
import static net.dumbcode.projectnublar.gametest.JourneyScenes.place;
import static net.dumbcode.projectnublar.gametest.JourneyScenes.refusalsOf;
import static net.dumbcode.projectnublar.gametest.JourneyScenes.searchesOf;
import static net.dumbcode.projectnublar.gametest.JourneyScenes.swapBands;
import static net.dumbcode.projectnublar.gametest.JourneyScenes.walkOf;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.api.dinosaur.WaterMotion.Mode;
import net.dumbcode.projectnublar.entity.dinosaur.CarcassEntity;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchCount.Outcome;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.HerdYoung;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.JourneyState.Phase;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.LeaderJourney;
import net.dumbcode.projectnublar.gametest.JourneyScenes.Crowd;
import net.dumbcode.projectnublar.gametest.JourneyScenes.Obstacle;
import net.dumbcode.projectnublar.gametest.JourneyScenes.Scene;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;

/**
 * GameTests of the journeys of a herd over deep water and beside a cliff (F2.2): the dry way first,
 * a leg whose search is refused, the swim behind the leader, and the wait on the far bank until all
 * have room. {@link JourneyGameTests} has the other journeys and says how to run one.
 */
public final class JourneyWaterGameTests {
    /** The last row of the track inside its walls. */
    private static final int LAST_ROW = 22;

    /** The ticks in which each search of a leader is refused in these tests. */
    private static final int REFUSED_TICKS = 10;

    /** The end of a journey over the river: farther than the leader walks to make room. */
    private static final Vec3 BEHIND_THE_RIVER = new Vec3(60.5, Double.NaN, MIDDLE_ROW + 0.5);

    /** The length of a Gallimimus from its nose to the tip of its tail, in blocks. */
    private static final double GALLIMIMUS_LENGTH = 5.15;

    /** The first column of the river on the track. */
    private static final int RIVER_FIRST = 24;

    private JourneyWaterGameTests() {
        throw new AssertionError("No JourneyWaterGameTests instances");
    }

    // Deep water.

    /**
     * The pond lies across the straight way, and only the last 2 rows beside it are dry. The way
     * round is 11 blocks longer. The environment makes a swim cost no more than a walk, and the two
     * banks cost 8 blocks, so a search that may swim goes through the water.
     */
    public static void aHerdTakesTheDryWayRoundAPond(GameTestHelper helper) {
        Scene herd = Scene.onTrack(helper, EntityInit.GALLIMIMUS.get(), 3);
        SwimLake pond = SwimLake.pit(helper, 14, 27, FIRST_ROW, 20, 3);
        ChunkLoadWatch.guard(helper);
        herd.watch(animal -> assertDoesNotSwim(helper, animal));
        helper.startSequence()
                .thenWaitUntil(herd::join)
                .thenExecute(herd::roamEast)
                .thenWaitUntil(
                        () -> herd.animalList.forEach(animal -> assertIsEastOf(helper, animal, 30)))
                .thenExecute(() -> pond.end(herd.animals()))
                .thenSucceed();
    }

    /**
     * 24 blocks straight ahead lies an island with deep water round it. The leader does not walk to
     * the shore: it takes the next heading, 20 degrees to the side, where the way is dry.
     */
    public static void aPathThatEndsAtTheWaterIsNoDryWayAndTheLeaderTriesTheNextHeading(
            GameTestHelper helper) {
        Scene herd = Scene.inField(helper, EntityInit.GALLIMIMUS.get(), 2);
        SwimLake moat = SwimLake.pit(helper, 75, 85, 51, 61, 3);
        moat.fill(
                new BlockPos(79, FLOOR_Y - 3, 55), new BlockPos(81, FLOOR_Y - 1, 57), Blocks.STONE);
        ChunkLoadWatch.guard(helper);
        herd.watch(animal -> assertDoesNotSwim(helper, animal));
        TestCleanup.countSearches(helper);
        helper.startSequence()
                .thenWaitUntil(herd::join)
                .thenExecute(() -> {
                    herd.putLeaderAt(56.5, 56.5);
                    herd.roamTo(new Vec3(100.5, Double.NaN, 56.5));
                })
                .thenWaitUntil(() -> {
                    WalkTarget walk = walkOf(herd.leader());
                    helper.assertTrue(walk != null, "the leader does not walk yet");
                    Vec3 goal = helper.relativeVec(walk.getTarget().currentPosition());
                    double x = 56.5 + 24 * Math.cos(Math.toRadians(20));
                    double z = 56.5 + 24 * Math.sin(Math.toRadians(20));
                    helper.assertTrue(
                            Math.hypot(goal.x - x, goal.z - z) < 1.5, "its first leg is " + goal);
                })
                .thenExecute(() -> {
                    List<Outcome> outcomes = searchesOf(herd.leader());
                    helper.assertValueEqual(
                            outcomes, List.of(Outcome.PARTIAL, Outcome.FOUND), "its searches");
                })
                .thenWaitUntil(() -> {
                    double x = place(helper, herd.leader()).x;
                    helper.assertTrue(x > 74, "it is only at x " + x);
                })
                .thenExecute(() -> moat.end(herd.animals()))
                .thenSucceed();
    }

    /** Other animals take all searches of 5 ticks. Then the leader gets the way straight ahead. */
    public static void aLegSearchThatIsRefusedKeepsItsHeadingAndIsAskedAgain(
            GameTestHelper helper) {
        Scene herd = Scene.onTrack(helper, EntityInit.GALLIMIMUS.get(), 2);
        Crowd crowd = new Crowd(helper, 5);
        ChunkLoadWatch.guard(helper);
        TestCleanup.countSearches(helper);
        double[] start = new double[2];
        helper.startSequence()
                .thenWaitUntil(herd::join)
                .thenExecute(herd::roamEast)
                .thenWaitUntil(() -> {
                    crowd.askForNextTick();
                    Vec3 place = place(helper, herd.leader());
                    start[0] = place.x;
                    start[1] = place.z;
                    helper.assertTrue(
                            refusalsOf(herd.leader()) >= 5, "the leader was not refused 5 times");
                    crowd.leave();
                })
                .thenWaitUntil(
                        () -> helper.assertTrue(walkOf(herd.leader()) != null, "it does not walk"))
                .thenExecute(() -> {
                    Vec3 goal =
                            helper.relativeVec(walkOf(herd.leader()).getTarget().currentPosition());
                    helper.assertTrue(
                            Math.abs(goal.x - start[0] - 24) < 1.5
                                    && Math.abs(goal.z - start[1]) < 2,
                            "its leg is no more the one straight ahead: " + goal);
                    herd.end();
                })
                .thenSucceed();
    }

    public static void aFirstLegThatIsRefusedForTenTicksAfterTheCallDoesNotEndTheJourney(
            GameTestHelper helper) {
        refuseALeg(helper, 0);
    }

    /** The refusals begin while the leader walks its first leg, and last over its end. */
    public static void aLegThatIsRefusedForTenTicksBetweenTwoLegsCountsNoPathEnd(
            GameTestHelper helper) {
        refuseALeg(helper, 6);
    }

    private static void refuseALeg(GameTestHelper helper, double blocksBefore) {
        Scene herd = Scene.onTrack(helper, EntityInit.GALLIMIMUS.get(), 2);
        Crowd crowd = new Crowd(helper, REFUSED_TICKS);
        ChunkLoadWatch.guard(helper);
        TestCleanup.countSearches(helper);
        helper.startSequence()
                .thenWaitUntil(herd::join)
                .thenExecute(herd::roamEast)
                .thenWaitUntil(() -> {
                    double walked = place(helper, herd.leader()).x - Scene.LEADER_X;
                    helper.assertTrue(walked >= blocksBefore - 1, "it walked " + walked);
                })
                .thenWaitUntil(() -> {
                    crowd.askForNextTick();
                    herd.assertPhase(Phase.CALLING, Phase.WALKING, Phase.WAITING);
                    int refusals = refusalsOf(herd.leader());
                    boolean isEnough = refusals >= REFUSED_TICKS && walkOf(herd.leader()) == null;
                    helper.assertTrue(isEnough, "the leader was refused " + refusals + " times");
                    crowd.leave();
                })
                .thenWaitUntil(() -> {
                    herd.assertPhase(Phase.WALKING, Phase.WAITING);
                    assertIsEastOf(helper, herd.leader(), 40);
                })
                .thenExecute(herd::end)
                .thenSucceed();
    }

    /**
     * The herd has a young, so no leg of its journey jumps a fence. The water lies behind one. The
     * walk of the thirsty leader is no leg, so it jumps.
     */
    public static void aLeaderThatLeavesARoamingLegForWaterFindsItsWayWithNoJourneyLimits(
            GameTestHelper helper) {
        Scene herd = Scene.onTrack(helper, EntityInit.GALLIMIMUS.get(), 2);
        Obstacle fence = fenceRing(helper, 26, 34, 14, 22);
        SwimLake pool = SwimLake.pit(helper, 30, 30, 18, 18, 1);
        Dinosaur young = herd.addYoung(0.3, 4.5, 12.5);
        ChunkLoadWatch.guard(helper);
        boolean[] jumped = new boolean[1];
        helper.onEachTick(() -> jumped[0] |= jumps(herd.animalList.getFirst()));
        helper.startSequence()
                .thenWaitUntil(herd::join)
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                HerdYoung.herdOf(young) == herd.group(), "it is no young of them"))
                .thenExecute(herd::roamEast)
                .thenWaitUntil(() -> {
                    herd.assertTravels();
                    assertIsEastOf(helper, herd.leader(), 16);
                })
                .thenExecute(() -> {
                    helper.assertFalse(jumped[0], "a leg jumped");
                    herd.setBars(herd.leader(), FULL, 20);
                })
                .thenWaitUntil(() -> {
                    herd.assertTravels();
                    helper.assertTrue(drinks(herd.leader()), "the leader does not drink");
                })
                .thenExecute(() -> {
                    helper.assertTrue(jumped[0], "it came to the water with no jump");
                    fence.remove();
                    pool.end(herd.animals());
                })
                .thenSucceed();
    }

    /**
     * Nine animals in bands of three and a young come to a river from wall to wall. The leader
     * swims, walks up the bank and waits. It walks on only when all are across.
     */
    public static void
            withNoDryWayAHerdOfThreeBandsSwimsBehindTheLeaderAndTheLeaderWalksOnOnlyWhenEveryBandAndYoungIsAcross(
                    GameTestHelper helper) {
        swapBands(helper, 3);
        Scene herd = Scene.onTrack(helper, EntityInit.GALLIMIMUS.get(), 9);
        SwimLake river = SwimLake.pit(helper, RIVER_FIRST, RIVER_LAST, FIRST_ROW, LAST_ROW, 3);
        Dinosaur young = herd.addYoung(0.4, 6.5, 12.5);
        ChunkLoadWatch.guard(helper);
        double[] gatherX = new double[1];
        helper.startSequence()
                .thenWaitUntil(herd::join)
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                HerdYoung.herdOf(young) == herd.group(), "it is no young of them"))
                .thenExecute(() -> herd.roamTo(BEHIND_THE_RIVER))
                .thenWaitUntil(() -> herd.assertPhase(Phase.GATHERING))
                .thenExecute(() -> {
                    gatherX[0] = place(helper, herd.leader()).x;
                    assertHasRoomBehind(helper, gatherX[0]);
                    herd.always(() -> {
                        helper.assertFalse(
                                herd.phase() == Phase.SETTLING || herd.phase() == Phase.NONE,
                                "the journey ended at the river: the leader leads on no more");
                        if (place(helper, herd.leader()).x > gatherX[0] + 1.5) {
                            herd.animalList.forEach(animal -> assertIsAcross(helper, animal));
                            assertIsAcross(helper, young);
                        }
                    });
                })
                .thenWaitUntil(() -> assertIsEastOf(helper, herd.leader(), gatherX[0] + 4))
                .thenExecute(() -> river.end(herd.animals()))
                .thenSucceed();
    }

    /**
     * The target lies 6 blocks behind the river, where nine animals have no room. The leader walks
     * on, the herd comes across, and the journey ends there: each member has its slot on land.
     */
    public static void aHerdThatArrivesNearTheFarBankWalksOnUntilAllHaveRoom(
            GameTestHelper helper) {
        swapBands(helper, 3);
        Scene herd = Scene.onTrack(helper, EntityInit.GALLIMIMUS.get(), 9);
        SwimLake river = SwimLake.pit(helper, RIVER_FIRST, RIVER_LAST, FIRST_ROW, LAST_ROW, 3);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenWaitUntil(herd::join)
                .thenExecute(
                        () -> herd.roamTo(new Vec3(RIVER_LAST + 7, Double.NaN, MIDDLE_ROW + 0.5)))
                .thenWaitUntil(() -> herd.assertPhase(Phase.GATHERING))
                .thenExecute(() -> assertHasRoomBehind(helper, place(helper, herd.leader()).x))
                .thenWaitUntil(() -> herd.assertPhase(Phase.SETTLING))
                .thenWaitUntil(() -> herd.assertPhase(Phase.NONE))
                .thenExecute(() -> {
                    assertEnd(helper, herd, "ROAM journey ended ARRIVED", true);
                    assertEnd(helper, herd, "close-up not complete", false);
                    for (Dinosaur follower : herd.followers()) {
                        assertIsAcross(helper, follower);
                        double away = herd.blocksFromSlot(follower);
                        helper.assertTrue(
                                away <= 1 + ONE_TICK_BLOCKS,
                                "a member stands " + away + " blocks from its slot");
                    }
                    river.end(herd.animals());
                })
                .thenSucceed();
    }

    /**
     * The target is the first dry block behind the river, so the leader is 3 blocks from it while
     * it still swims. Its journey does not end there: it gets out and makes room, and the herd
     * comes across before it closes up.
     */
    public static void aLeaderWhoseGoalIsTheFarBankDoesNotArriveInTheRiver(GameTestHelper helper) {
        Scene herd = Scene.onTrack(helper, EntityInit.GALLIMIMUS.get(), 3);
        SwimLake river = SwimLake.pit(helper, RIVER_FIRST, RIVER_LAST, FIRST_ROW, LAST_ROW, 3);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenWaitUntil(herd::join)
                .thenExecute(() -> {
                    herd.roamTo(new Vec3(RIVER_LAST + 1.5, Double.NaN, MIDDLE_ROW + 0.5));
                    herd.always(() ->
                            helper.assertFalse(
                                    herd.phase() == Phase.SETTLING
                                            && place(helper, herd.leader()).x < RIVER_LAST + 1,
                                    "the journey ended in the river"));
                })
                .thenWaitUntil(() -> herd.assertPhase(Phase.GATHERING))
                .thenExecute(() -> {
                    double inland = place(helper, herd.leader()).x - (RIVER_LAST + 1);
                    helper.assertTrue(
                            inland >= 2 * GALLIMIMUS_LENGTH - 1.5,
                            "the leader waits " + inland + " blocks from the river");
                })
                .thenWaitUntil(() -> herd.assertPhase(Phase.SETTLING))
                .thenExecute(
                        () -> herd.followers().forEach(animal -> assertIsAcross(helper, animal)))
                .thenWaitUntil(() -> herd.assertPhase(Phase.NONE))
                .thenExecute(() -> {
                    assertEnd(helper, herd, "ROAM journey ended ARRIVED", true);
                    river.end(herd.animals());
                })
                .thenSucceed();
    }

    /**
     * As above, but 3 blocks behind the river the way goes between two walls, where the animals
     * have room for a single file only. The herd is longer there, so the leader walks on farther:
     * 21.6 blocks, against 16 on open ground. At the end each member stands on land at its slot,
     * also when the file grows by a block while the leader waits.
     */
    public static void whereTheBankIsNarrowTheLeaderMakesRoomForASingleFile(GameTestHelper helper) {
        swapBands(helper, 3);
        Scene herd = Scene.onTrack(helper, EntityInit.GALLIMIMUS.get(), 9);
        SwimLake river = SwimLake.pit(helper, RIVER_FIRST, RIVER_LAST, FIRST_ROW, LAST_ROW, 3);
        Obstacle walls = new Obstacle(helper);
        for (int x = RIVER_LAST + 4; x <= RIVER_LAST + 12; x++) {
            for (int y = FLOOR_Y; y < FLOOR_Y + 3; y++) {
                walls.set(new BlockPos(x, y, MIDDLE_ROW - 2), Blocks.STONE);
                walls.set(new BlockPos(x, y, MIDDLE_ROW + 2), Blocks.STONE);
            }
        }
        ChunkLoadWatch.guard(helper);
        List<Dinosaur> missing = new ArrayList<>();
        helper.startSequence()
                .thenWaitUntil(herd::join)
                .thenExecute(() -> {
                    missing.addAll(herd.followers());
                    herd.roamTo(new Vec3(RIVER_LAST + 7, Double.NaN, MIDDLE_ROW + 0.5));
                })
                .thenWaitUntil(() -> herd.assertPhase(Phase.GATHERING))
                .thenExecute(() -> {
                    double inland = place(helper, herd.leader()).x - (RIVER_LAST + 1);
                    helper.assertTrue(
                            inland > 19 && inland < 26,
                            "the leader waits " + inland + " blocks from the river");
                })
                .thenWaitUntil(() -> herd.assertPhase(Phase.SETTLING))
                .thenExecute(() ->
                        herd.always(() ->
                                missing.removeIf(animal ->
                                        herd.blocksFromSlot(animal) <= 1
                                                && place(helper, animal).x > RIVER_LAST + 1)))
                .thenWaitUntil(() -> {
                    // Later the herd grazes, and a member can come past its old slot by chance.
                    herd.assertPhase(Phase.SETTLING);
                    helper.assertTrue(
                            missing.size() <= 1, missing.size() + " did not come to their slots");
                    missing.forEach(last -> assertIsAcross(helper, last));
                })
                .thenExecute(() -> {
                    walls.remove();
                    river.end(herd.animals());
                })
                .thenSucceed();
    }

    /**
     * The land behind the river is 8 blocks long, and then the next water begins. Nine animals in
     * bands of three need 15 blocks, so the slots of the last ones lie on the near bank. The leader
     * does not swim on at once: it waits at the far end of that land until all are out of the first
     * river, and then the journey goes on.
     */
    public static void onTheLandBetweenTwoWatersTheLeaderWaitsForAllBeforeItSwimsOn(
            GameTestHelper helper) {
        crossTwoWaters(helper, leader -> {});
    }

    /**
     * As above, but the walk of the leader ends while it climbs out of the first river, as it does
     * now and then in play. So it looks for its next leg before it stands on land.
     */
    public static void aLeaderWhoseWalkEndsAsItClimbsOutWaitsOnTheLandBetweenTwoWatersToo(
            GameTestHelper helper) {
        crossTwoWaters(
                helper,
                leader -> {
                    if (leader.waterMode() == Mode.SWIM && !leader.isInWater()) {
                        BrainUtil.clearMemory(leader, MemoryModuleType.WALK_TARGET);
                        leader.getNavigation().stop();
                    }
                });
    }

    /**
     * @param eachTick what happens to the leader on every tick until it waits
     */
    private static void crossTwoWaters(GameTestHelper helper, Consumer<Dinosaur> eachTick) {
        swapBands(helper, 3);
        Scene herd = Scene.onTrack(helper, EntityInit.GALLIMIMUS.get(), 9);
        SwimLake first = SwimLake.pit(helper, RIVER_FIRST, RIVER_LAST, FIRST_ROW, LAST_ROW, 3);
        int nextWater = RIVER_LAST + 9;
        SwimLake second = SwimLake.pit(helper, nextWater, nextWater + 3, FIRST_ROW, LAST_ROW, 3);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenWaitUntil(herd::join)
                .thenExecute(() -> {
                    herd.roamTo(BEHIND_THE_RIVER);
                    herd.always(() -> {
                        if (herd.phase() != Phase.GATHERING) {
                            eachTick.accept(herd.leader());
                            return;
                        }
                        double x = place(helper, herd.leader()).x;
                        helper.assertTrue(
                                x > nextWater - 4 && x < nextWater,
                                "the leader waits at x " + x + ", not at the far end of the land");
                    });
                })
                .thenWaitUntil(() -> herd.assertPhase(Phase.GATHERING))
                .thenWaitUntil(() -> assertIsEastOf(helper, herd.leader(), nextWater + 0.5))
                .thenExecute(() -> {
                    herd.assertTravels();
                    for (Dinosaur follower : herd.followers()) {
                        double x = place(helper, follower).x;
                        helper.assertTrue(
                                x > RIVER_LAST, "one is still in the first river, at x " + x);
                    }
                    herd.always(() -> {});
                })
                .thenWaitUntil(() -> assertIsEastOf(helper, herd.leader(), nextWater + 5))
                .thenExecute(() -> {
                    second.end(herd.animals());
                    first.end();
                })
                .thenSucceed();
    }

    /**
     * A wall stands 6 blocks behind the river, so the last slots of nine animals lie in the water
     * and on the near bank. All come across, the journey ends, and nobody goes back into the river
     * for its slot.
     */
    public static void onABankWithNoRoomNobodyGoesBackIntoTheWaterWhenTheJourneyEnds(
            GameTestHelper helper) {
        swapBands(helper, 3);
        Scene herd = Scene.onTrack(helper, EntityInit.GALLIMIMUS.get(), 9);
        SwimLake river = SwimLake.pit(helper, RIVER_FIRST, RIVER_LAST, FIRST_ROW, LAST_ROW, 3);
        Obstacle wall = new Obstacle(helper);
        for (int z = FIRST_ROW; z <= LAST_ROW; z++) {
            for (int y = FLOOR_Y; y < FLOOR_Y + 3; y++) {
                wall.set(new BlockPos(RIVER_LAST + 7, y, z), Blocks.STONE);
            }
        }
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenWaitUntil(herd::join)
                .thenExecute(
                        () -> herd.roamTo(new Vec3(RIVER_LAST + 5, Double.NaN, MIDDLE_ROW + 0.5)))
                .thenWaitUntil(() -> herd.assertPhase(Phase.SETTLING))
                .thenExecute(() ->
                        herd.always(() -> {
                            for (Dinosaur animal : herd.animalList) {
                                double x = place(helper, animal).x;
                                helper.assertTrue(
                                        x > RIVER_LAST && !animal.isInWater(),
                                        "one is in the water or behind it at x "
                                                + x
                                                + ", "
                                                + herd.blocksFromSlot(animal)
                                                + " blocks from its slot, in "
                                                + herd.phase());
                            }
                        }))
                .thenWaitUntil(() -> herd.assertPhase(Phase.NONE))
                .thenExecute(() -> {
                    assertEnd(helper, herd, "ROAM journey ended ARRIVED", true);
                    // One slot lies on this bank, and the crowd can keep that one from it. The
                    // others have arrived where they came out.
                    for (int late = 2; late <= 8; late++) {
                        assertEnd(helper, herd, "close-up not complete: " + late + " of 8", false);
                    }
                })
                .thenIdle(200)
                .thenExecute(() -> {
                    wall.remove();
                    river.end(herd.animals());
                })
                .thenSucceed();
    }

    /**
     * The last band stands still for 1,300 ticks from the time on which the leader waits. After
     * 1,200 the journey ends on the far bank. When the band is free, it swims after the others. It
     * is a little thirsty, so it drinks in the river, and it still comes to its slots.
     */
    public static void
            whenTheRearBandIsHeldBeyondTheGatherTimeTheJourneyEndsOnTheFarBankAndTheLeaderTakesNoFurtherLeg(
                    GameTestHelper helper) {
        swapBands(helper, 3);
        Scene herd = Scene.onTrack(helper, EntityInit.GALLIMIMUS.get(), 9);
        SwimLake river = SwimLake.pit(helper, RIVER_FIRST, RIVER_LAST, FIRST_ROW, LAST_ROW, 3);
        ChunkLoadWatch.guard(helper);
        List<Dinosaur> rear = new ArrayList<>();
        double[] gatherX = new double[1];
        helper.startSequence()
                .thenWaitUntil(herd::join)
                .thenExecute(() -> {
                    rear.addAll(herd.followers().subList(5, 8));
                    rear.forEach(animal -> {
                        animal.setNoAi(true);
                        herd.setBars(animal, FULL, 90);
                    });
                    herd.roamTo(BEHIND_THE_RIVER);
                })
                .thenWaitUntil(() -> herd.assertPhase(Phase.GATHERING))
                .thenExecute(() -> {
                    gatherX[0] = place(helper, herd.leader()).x;
                    assertHasRoomBehind(helper, gatherX[0]);
                })
                .thenExecuteFor(1_190, () -> herd.assertPhase(Phase.GATHERING))
                .thenWaitUntil(() -> herd.assertPhase(Phase.SETTLING))
                .thenExecuteAfter(
                        100,
                        () -> {
                            double x = place(helper, herd.leader()).x;
                            helper.assertTrue(x < gatherX[0] + 2, "the leader walks on to " + x);
                            rear.forEach(animal -> animal.setNoAi(false));
                            herd.always(() ->
                                    rear.removeIf(animal ->
                                            herd.blocksFromSlot(animal) <= 1
                                                    && place(helper, animal).x > RIVER_LAST + 1));
                        })
                .thenWaitUntil(() -> herd.assertPhase(Phase.NONE))
                .thenExecute(() -> {
                    assertEnd(helper, herd, "GATHER_TIME_OVER", true);
                    for (Dinosaur animal : herd.followers().subList(5, 8)) {
                        assertEnd(helper, herd, animal.getUUID().toString(), true);
                    }
                    for (Dinosaur animal : rear) {
                        // The band is on its way now, and its slots are not there but behind the
                        // others.
                        double x = place(helper, animal).x + herd.blocksFromSlot(animal);
                        helper.assertTrue(x > RIVER_LAST + 1, "a slot lies in the river at " + x);
                    }
                })
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                rear.isEmpty(), rear.size() + " did not come to their slots"))
                .thenExecute(() -> river.end(herd.animals()))
                .thenSucceed();
    }

    /**
     * The pack lacks food, and a carcass lies behind the river. The walk of the leader ends 3
     * blocks from the river, as each walk does after some time, and there it finds the carcass. The
     * journey ends, but not at once: the leader makes room on the bank and waits for the others
     * first.
     */
    public static void aPackThatFindsACarcassBehindARiverGathersThereBeforeItsJourneyEnds(
            GameTestHelper helper) {
        Scene pack = Scene.onTrack(helper, EntityInit.VELOCIRAPTOR.get(), 3);
        SwimLake river = SwimLake.pit(helper, RIVER_FIRST, RIVER_LAST, FIRST_ROW, LAST_ROW, 3);
        Dinosaur dead =
                BabyGameTests.still(
                        helper, EntityInit.TRICERATOPS.get(), 1, new Vec3(50, FLOOR_Y, 6));
        CarcassEntity.spawnFrom(dead);
        dead.discard();
        helper.setTime(JourneyGameTests.RAPTORS_WAKE);
        ChunkLoadWatch.guard(helper);
        double[] gatherX = new double[1];
        helper.startSequence()
                .thenWaitUntil(pack::join)
                .thenWaitUntil(() ->
                        helper.assertTrue(pack.leader().hasWaterInReach(), "it sees no river yet"))
                .thenExecute(() ->
                        helper.assertTrue(
                                LeaderJourney.beginRoamForMissing(
                                        pack.leader(), helper.absoluteVec(BEHIND_THE_RIVER)),
                                "the pack lacks nothing"))
                .thenWaitUntil(() -> assertIsEastOf(helper, pack.leader(), RIVER_LAST + 4))
                .thenExecute(() -> {
                    helper.assertTrue(pack.leader().hasFoodInReach(), "it finds no carcass");
                    BrainUtil.clearMemory(pack.leader(), MemoryModuleType.WALK_TARGET);
                    pack.leader().getNavigation().stop();
                    pack.always(() -> {
                        if (pack.phase() == Phase.GATHERING) {
                            gatherX[0] = place(helper, pack.leader()).x;
                        }
                    });
                })
                .thenWaitUntil(() -> pack.assertPhase(Phase.SETTLING))
                .thenExecute(() -> {
                    // 2 lengths of a Velociraptor of 4.61 blocks. The trail has one point per
                    // block,
                    // so the way since the river can be up to a block shorter.
                    double inland = gatherX[0] - (RIVER_LAST + 1);
                    helper.assertTrue(
                            inland >= 8 && inland < 14,
                            "the leader waited "
                                    + inland
                                    + " blocks from the river, now at "
                                    + place(helper, pack.leader()));
                    pack.followers().forEach(animal -> assertIsAcross(helper, animal));
                })
                .thenWaitUntil(() -> pack.assertPhase(Phase.NONE))
                .thenExecute(() -> {
                    assertEnd(helper, pack, "FOUND_WHAT_WAS_MISSING", true);
                    helper.getLevel()
                            .getEntitiesOfClass(CarcassEntity.class, helper.getBounds())
                            .forEach(CarcassEntity::discard);
                    river.end(pack.animals());
                })
                .thenSucceed();
    }

    /**
     * The pack lacks food. While its leader swims, a carcass comes to lie on the near bank, 18
     * blocks from the place where the leader gets out. It is out of reach again where the leader
     * waits for the others, so only a look right at the landing finds it. No walk is cut short.
     */
    public static void aPackLeaderLooksForACarcassWhereItComesOutOfARiver(GameTestHelper helper) {
        Scene pack = Scene.onTrack(helper, EntityInit.VELOCIRAPTOR.get(), 3);
        SwimLake river = SwimLake.pit(helper, RIVER_FIRST, RIVER_LAST, FIRST_ROW, LAST_ROW, 3);
        helper.setTime(JourneyGameTests.RAPTORS_WAKE);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenWaitUntil(pack::join)
                .thenWaitUntil(() ->
                        helper.assertTrue(pack.leader().hasWaterInReach(), "it sees no river yet"))
                .thenExecute(() ->
                        helper.assertTrue(
                                LeaderJourney.beginRoamForMissing(
                                        pack.leader(), helper.absoluteVec(BEHIND_THE_RIVER)),
                                "the pack lacks nothing"))
                .thenWaitUntil(() -> {
                    helper.assertTrue(pack.leader().waterMode() == Mode.SWIM, "it does not swim");
                    assertIsEastOf(helper, pack.leader(), RIVER_FIRST + 2);
                })
                .thenExecute(() -> {
                    Dinosaur dead =
                            BabyGameTests.still(
                                    helper,
                                    EntityInit.TRICERATOPS.get(),
                                    1,
                                    new Vec3(12.5, FLOOR_Y, 6.5));
                    CarcassEntity.spawnFrom(dead);
                    dead.discard();
                })
                .thenWaitUntil(() -> pack.assertPhase(Phase.GATHERING))
                .thenExecute(() ->
                        helper.assertFalse(
                                pack.leader().hasFoodInReach(), "the carcass is still in reach"))
                .thenWaitUntil(() -> pack.assertPhase(Phase.SETTLING))
                .thenExecute(
                        () -> pack.followers().forEach(animal -> assertIsAcross(helper, animal)))
                .thenWaitUntil(() -> pack.assertPhase(Phase.NONE))
                .thenExecute(() -> {
                    assertEnd(helper, pack, "FOUND_WHAT_WAS_MISSING", true);
                    helper.getLevel()
                            .getEntitiesOfClass(CarcassEntity.class, helper.getBounds())
                            .forEach(CarcassEntity::discard);
                    river.end(pack.animals());
                })
                .thenSucceed();
    }

    /**
     * When the leader is out of the river, a wall closes the far bank. The follower finds no way
     * out there. It does not swim at the wall for ever: it goes back to the near bank.
     */
    public static void aSwimmerWithNoWayOutBehindItsLeaderGoesToAnotherBank(GameTestHelper helper) {
        Scene herd = Scene.onTrack(helper, EntityInit.GALLIMIMUS.get(), 2);
        SwimLake river = SwimLake.pit(helper, RIVER_FIRST, RIVER_LAST, FIRST_ROW, LAST_ROW, 3);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenWaitUntil(herd::join)
                .thenExecute(herd::roamEast)
                .thenWaitUntil(() -> assertIsEastOf(helper, herd.leader(), RIVER_LAST + 5))
                .thenExecute(() -> {
                    helper.assertTrue(
                            place(helper, herd.follower(0)).x < RIVER_LAST, "it is out already");
                    river.fill(
                            new BlockPos(RIVER_LAST + 1, FLOOR_Y, FIRST_ROW),
                            new BlockPos(RIVER_LAST + 1, FLOOR_Y + 3, LAST_ROW),
                            Blocks.STONE);
                })
                .thenWaitUntil(() -> assertIsEastOf(helper, herd.follower(0), RIVER_LAST - 2))
                .thenWaitUntil(() -> {
                    Dinosaur follower = herd.follower(0);
                    double x = place(helper, follower).x;
                    helper.assertTrue(
                            x < RIVER_FIRST && follower.onGround() && !follower.isInWater(),
                            "it is still in the river at x " + x);
                })
                .thenExecute(() -> river.end(herd.animals()))
                .thenSucceed();
    }

    /** It falls into the water near one bank, and it has nothing to do there. */
    public static void anAnimalThatClimbedOutStandsABodyLengthFromTheEdgeWithinOneHundredTicks(
            GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        SwimLake pond = SwimLake.pit(helper, 2, 7, FIRST_ROW, LAST_ROW, 3);
        Dinosaur animal = pond.dinosaur(EntityInit.GALLIMIMUS.get(), 1, 6, MIDDLE_ROW);
        BabyGameTests.stopStrolls(animal);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenWaitUntil(() -> pond.assertMode(animal, Mode.SWIM))
                .thenWaitUntil(() -> pond.assertOnBank(animal))
                .thenExecuteAfter(
                        100,
                        () -> {
                            double inland = place(helper, animal).x - 8;
                            helper.assertTrue(
                                    inland >= GALLIMIMUS_LENGTH - 0.5,
                                    "it stands " + inland + " blocks from the edge");
                            pond.end(animal);
                        })
                .thenSucceed();
    }

    // Heights.

    /**
     * The herd roams for two minutes on a plateau of 44 by 44 blocks, 6 blocks high. Its headings
     * lead over each edge in turn. On the east side the ground lies 10 blocks below the herd, which
     * is too low for the point of a leg.
     */
    public static void aHerdOnAPlateauKeepsEveryMemberOnTopAndEachLegPointWithinEightBlocksOfHeight(
            GameTestHelper helper) {
        int first = 34;
        int last = 77;
        Obstacle plateau = new Obstacle(helper);
        for (int x = first; x <= last; x++) {
            for (int z = first; z <= last; z++) {
                boolean isEdge = x == first || x == last || z == first || z == last;
                for (int y = isEdge ? FLOOR_Y : FLOOR_Y + 5; y <= FLOOR_Y + 5; y++) {
                    plateau.set(new BlockPos(x, y, z), Blocks.STONE);
                }
            }
        }
        for (int x = last + 1; x <= 100; x++) {
            for (int z = first; z <= last; z++) {
                for (int y = FLOOR_Y - 4; y < FLOOR_Y; y++) {
                    plateau.set(new BlockPos(x, y, z), Blocks.AIR);
                }
            }
        }
        int top = FLOOR_Y + 6;
        Scene herd = Scene.inField(helper, EntityInit.GALLIMIMUS.get(), 4, top);
        ChunkLoadWatch.guard(helper);
        int[] journeys = new int[1];
        WalkTarget[] lastWalk = new WalkTarget[1];
        herd.watch(animal -> {
            double y = place(helper, animal).y;
            helper.assertTrue(y > top - 0.6, "a member is at height " + y);
        });
        helper.startSequence()
                .thenWaitUntil(herd::join)
                .thenExecuteFor(
                        2_400,
                        () -> {
                            if (herd.phase() == Phase.NONE) {
                                double way = Math.toRadians(70 * journeys[0]++);
                                Vec3 from = place(helper, herd.leader());
                                herd.roamTo(
                                        new Vec3(
                                                from.x + 200 * Math.cos(way),
                                                Double.NaN,
                                                from.z + 200 * Math.sin(way)));
                            }
                            WalkTarget walk = walkOf(herd.leader());
                            if (walk != null && walk != lastWalk[0]) {
                                double rise =
                                        walk.getTarget().currentBlockPosition().getY()
                                                - herd.leader().getY();
                                helper.assertTrue(
                                        Math.abs(rise) <= 8.5, "a leg goes " + rise + " up");
                            }
                            lastWalk[0] = walk;
                        })
                .thenExecute(() -> {
                    helper.assertTrue(journeys[0] >= 2, "it made " + journeys[0] + " journeys");
                    herd.end();
                    plateau.remove();
                })
                .thenSucceed();
    }
}
