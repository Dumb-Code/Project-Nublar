package net.dumbcode.projectnublar.gametest;

import static net.dumbcode.projectnublar.gametest.JourneyScenes.FIRST_ROW;
import static net.dumbcode.projectnublar.gametest.JourneyScenes.FLOOR_Y;
import static net.dumbcode.projectnublar.gametest.JourneyScenes.FULL;
import static net.dumbcode.projectnublar.gametest.JourneyScenes.MIDDLE_ROW;
import static net.dumbcode.projectnublar.gametest.JourneyScenes.ONE_TICK_BLOCKS;
import static net.dumbcode.projectnublar.gametest.JourneyScenes.assertDoesNotDrink;
import static net.dumbcode.projectnublar.gametest.JourneyScenes.assertDoesNotEat;
import static net.dumbcode.projectnublar.gametest.JourneyScenes.assertDoesNotJump;
import static net.dumbcode.projectnublar.gametest.JourneyScenes.assertDoesNotWalkTo;
import static net.dumbcode.projectnublar.gametest.JourneyScenes.assertEnd;
import static net.dumbcode.projectnublar.gametest.JourneyScenes.assertIsEastOf;
import static net.dumbcode.projectnublar.gametest.JourneyScenes.assertWalksLegsOnly;
import static net.dumbcode.projectnublar.gametest.JourneyScenes.drag;
import static net.dumbcode.projectnublar.gametest.JourneyScenes.drinks;
import static net.dumbcode.projectnublar.gametest.JourneyScenes.eats;
import static net.dumbcode.projectnublar.gametest.JourneyScenes.fenceRing;
import static net.dumbcode.projectnublar.gametest.JourneyScenes.jumps;
import static net.dumbcode.projectnublar.gametest.JourneyScenes.place;
import static net.dumbcode.projectnublar.gametest.JourneyScenes.thirst;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.HerdYoung;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.JourneyState.Phase;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.LeaderJourney;
import net.dumbcode.projectnublar.gametest.JourneyScenes.Family;
import net.dumbcode.projectnublar.gametest.JourneyScenes.Obstacle;
import net.dumbcode.projectnublar.gametest.JourneyScenes.Scene;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * GameTests of the journeys of a herd (F2.2): when they start, who leaves them for food and water,
 * how the herd closes up at the end, how a pack of hunters roams, how a herd goes with its young,
 * and how it comes over deep water. Run a test with {@code /test run projectnublar:<name>}, where
 * the name is the method name in lower case.
 *
 * <p>Each test has an environment of its own, because it sets the day time and watches chunk loads.
 * The arenas are flat: {@code herd_arena} (24 by 24), {@code herd_track} (64 by 24) and {@link
 * HerdScenes#FIELD} (112 by 112). A roaming journey needs 24 blocks of ground to each side for a
 * leg, so a scene with a heading of its own choice lies in the middle of the field.
 *
 * <p>The time limits follow the walk of a Gallimimus: 0.088 blocks per tick as a leader, 0.198 as a
 * late follower.
 */
public final class JourneyGameTests {
    private static final int SUNSET = 12_000;
    private static final int MORNING = 1_000;

    /**
     * An animal so far from the end of the loaded land looks past it, because it knows of water up
     * to 20 blocks away. A leg of 24 blocks away from there ends where the animals live.
     */
    private static final int BLOCKS_BEFORE_EDGE = 18;

    /** The height of a wall on the low ground that nobody steps up, also not from the bank. */
    private static final int LANE_WALL = 6;

    /** An adult needs about 200 ticks from its call to the bank. */
    private static final int LANE_TICKS = 700;

    /** The last row of the track before its south wall. */
    private static final int LAST_ROW = 22;

    /** Velociraptors are awake for 11,400 ticks from here on. */
    static final int RAPTORS_WAKE = 8_600;

    private JourneyGameTests() {
        throw new AssertionError("No JourneyGameTests instances");
    }

    // Night.

    /**
     * From sunset on its leader tries again and again, and no journey starts. In the morning the
     * next try starts one at the same place, so nothing but the night held it back.
     */
    public static void aGallimimusHerdStartsNoRoamingJourneyFromSunsetToMorning(
            GameTestHelper helper) {
        Scene herd = Scene.inField(helper, EntityInit.GALLIMIMUS.get(), 2);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenWaitUntil(herd::join)
                .thenExecute(() -> helper.setTime(SUNSET))
                .thenExecuteFor(
                        400,
                        () -> {
                            LeaderJourney.makeJourneyDue(herd.leader());
                            herd.assertPhase(Phase.NONE);
                        })
                .thenExecute(() -> helper.setTime(MORNING))
                .thenWaitUntil(() -> {
                    LeaderJourney.makeJourneyDue(herd.leader());
                    herd.assertTravels();
                })
                .thenExecute(herd::end)
                .thenSucceed();
    }

    // Food and water on the way.

    /**
     * One follower is very hungry and a little thirsty, the other one the other way round. Water
     * and a feeder lie beside the way. Each leaves only for what it needs badly.
     */
    public static void aHungryFollowerDoesNotLeaveAJourneyForWaterAndAThirstyOneDoesNotLeaveForFood(
            GameTestHelper helper) {
        Scene herd = Scene.onTrack(helper, EntityInit.GALLIMIMUS.get(), 3);
        SwimLake pool = SwimLake.pit(helper, 30, 30, 19, 19, 1);
        BlockPos feeder = new BlockPos(30, FLOOR_Y, 5);
        Meal.placeFeeder(helper, feeder, Items.WHEAT);
        ChunkLoadWatch.guard(helper);
        boolean[] done = new boolean[2];
        helper.startSequence()
                .thenWaitUntil(herd::join)
                .thenExecute(() -> {
                    herd.setBars(herd.follower(0), 20, 60);
                    herd.setBars(herd.follower(1), 60, 20);
                    herd.roamEast();
                    herd.always(() -> {
                        if (herd.phase() != Phase.NONE) {
                            assertDoesNotDrink(helper, herd.follower(0));
                            assertDoesNotEat(helper, herd.follower(1));
                            done[0] |= eats(herd.follower(0));
                            done[1] |= drinks(herd.follower(1));
                        }
                    });
                })
                .thenWaitUntil(() -> {
                    helper.assertTrue(done[0], "the very hungry one did not eat on the journey");
                    helper.assertTrue(done[1], "the very thirsty one did not drink on the journey");
                })
                .thenExecute(() -> pool.end(herd.animals()))
                .thenSucceed();
    }

    /** The feeder stands on its way to the water, and it is hungry too. */
    public static void aThirstyFollowerThatPassesAFeederDoesNotStopToEat(GameTestHelper helper) {
        Scene herd = Scene.onTrack(helper, EntityInit.GALLIMIMUS.get(), 2);
        SwimLake pool = SwimLake.pit(helper, 32, 32, 18, 18, 1);
        Meal.placeFeeder(helper, new BlockPos(22, FLOOR_Y, 17), Items.WHEAT);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenWaitUntil(herd::join)
                .thenExecute(() -> {
                    herd.setBars(herd.follower(0), 50, 20);
                    herd.roamEast();
                    herd.always(() -> assertDoesNotEat(helper, herd.follower(0)));
                })
                .thenWaitUntil(() -> {
                    herd.assertTravels();
                    helper.assertTrue(drinks(herd.follower(0)), "it does not drink yet");
                })
                .thenExecute(() -> pool.end(herd.animals()))
                .thenSucceed();
    }

    public static void aThirstyFollowerDrinksAndThenWalksBackToItsSlot(GameTestHelper helper) {
        Scene herd = Scene.onTrack(helper, EntityInit.GALLIMIMUS.get(), 3);
        SwimLake pool = SwimLake.pit(helper, 24, 24, 4, 4, 1);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenWaitUntil(herd::join)
                .thenExecute(() -> {
                    herd.setBars(herd.follower(0), FULL, 20);
                    herd.roamEast();
                })
                .thenWaitUntil(
                        () -> helper.assertTrue(drinks(herd.follower(0)), "it does not drink"))
                .thenWaitUntil(() -> {
                    herd.assertTravels();
                    helper.assertTrue(
                            thirst(herd.follower(0)) > 90, "it left the water before it was full");
                })
                .thenWaitUntil(() -> {
                    herd.assertTravels();
                    double away = herd.blocksFromSlot(herd.follower(0));
                    helper.assertTrue(away <= 1.5, "it is " + away + " blocks from its slot");
                })
                .thenExecute(() -> pool.end(herd.animals()))
                .thenSucceed();
    }

    /**
     * With its thirst at 60 percent the leader passes the first water. At 20 percent it goes to the
     * second one, drinks, and then leads on to the end of the same journey.
     */
    public static void theLeaderOfARoamingJourneyHasTheSameRuleAndALeaderOnItsOwnNeedWalkGoesOn(
            GameTestHelper helper) {
        Scene herd = Scene.onTrack(helper, EntityInit.GALLIMIMUS.get(), 2);
        SwimLake first = SwimLake.pit(helper, 18, 18, 9, 9, 1);
        SwimLake second = SwimLake.pit(helper, 38, 38, 18, 18, 1);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenWaitUntil(herd::join)
                .thenExecute(() -> {
                    herd.setBars(herd.leader(), FULL, 60);
                    herd.roamEast();
                    herd.always(() -> assertDoesNotDrink(helper, herd.leader()));
                })
                .thenWaitUntil(() -> {
                    herd.assertTravels();
                    assertIsEastOf(helper, herd.leader(), 28);
                })
                .thenExecute(() -> {
                    herd.always(() -> {});
                    herd.setBars(herd.leader(), FULL, 20);
                })
                .thenWaitUntil(() -> {
                    herd.assertTravels();
                    helper.assertTrue(drinks(herd.leader()), "the leader does not drink");
                })
                .thenWaitUntil(() -> {
                    herd.assertTravels();
                    assertIsEastOf(helper, herd.leader(), 50);
                })
                .thenExecute(() -> {
                    first.end();
                    second.end(herd.animals());
                })
                .thenSucceed();
    }

    /**
     * The water lies outside the herd area, so the walk of the leader takes the herd along. It
     * passes the first feeder with its hunger at 30 percent, and stops at the second one at 20.
     */
    public static void
            onAnUrgentTripToWaterTheLeaderPassesAFeederWithItsHungerAtThirtyPercentAndEatsThereAtTwenty(
                    GameTestHelper helper) {
        Scene herd = Scene.onTrack(helper, EntityInit.GALLIMIMUS.get(), 2, 20);
        SwimLake pool = SwimLake.pit(helper, 38, 38, MIDDLE_ROW, MIDDLE_ROW, 1);
        Meal.placeFeeder(helper, new BlockPos(25, FLOOR_Y, 9), Items.WHEAT);
        Meal.placeFeeder(helper, new BlockPos(33, FLOOR_Y, 9), Items.WHEAT);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenWaitUntil(herd::join)
                .thenExecute(() -> herd.setBars(herd.leader(), FULL, 50))
                .thenWaitUntil(herd::assertTravels)
                .thenExecute(() -> {
                    herd.setBars(herd.leader(), 30, 50);
                    herd.always(() -> assertDoesNotEat(helper, herd.leader()));
                })
                .thenWaitUntil(() -> {
                    herd.assertTravels();
                    assertIsEastOf(helper, herd.leader(), 30);
                })
                .thenExecute(() -> {
                    herd.always(() -> {});
                    herd.setBars(herd.leader(), 20, 50);
                })
                .thenWaitUntil(() ->
                        helper.assertTrue(eats(herd.leader()), "it passes the second feeder too"))
                .thenExecute(() -> pool.end(herd.animals()))
                .thenSucceed();
    }

    /**
     * The test drags the leader out of the herd area. While it stands there, water lies in its
     * reach: at 30 percent it stays, at 20 percent it goes, and its followers come with it.
     */
    public static void
            aDraggedLeaderWithItsThirstAtThirtyPercentStartsNoWalkToWaterAndAtTwentyPercentItDoesAndTheHerdFollowsThatWalk(
                    GameTestHelper helper) {
        Scene herd = Scene.onTrack(helper, EntityInit.GALLIMIMUS.get(), 3);
        SwimLake pool = SwimLake.pit(helper, 44, 44, MIDDLE_ROW, MIDDLE_ROW, 1);
        BlockPos water = helper.absolutePos(new BlockPos(44, FLOOR_Y - 1, MIDDLE_ROW));
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenWaitUntil(herd::join)
                .thenWaitUntil(() -> {
                    drag(herd.leader());
                    assertIsEastOf(helper, herd.leader(), 28);
                })
                .thenExecute(() -> {
                    herd.assertTravels();
                    herd.setBars(herd.leader(), FULL, 30);
                })
                .thenExecuteFor(
                        60,
                        () -> {
                            herd.assertTravels();
                            assertDoesNotWalkTo(helper, herd.leader(), water);
                        })
                .thenExecute(() -> {
                    herd.setBars(herd.leader(), FULL, 20);
                    // Its walk takes over the trip of the drag, which would end soon.
                    herd.always(herd::assertTravels);
                })
                .thenWaitUntil(
                        () -> helper.assertTrue(drinks(herd.leader()), "the leader does not drink"))
                .thenExecute(() -> herd.always(() -> {}))
                .thenWaitUntil(() -> {
                    assertIsEastOf(helper, herd.follower(0), 32);
                    assertIsEastOf(helper, herd.follower(1), 32);
                })
                .thenExecute(() -> pool.end(herd.animals()))
                .thenSucceed();
    }

    /**
     * Its holder goes on past the water. The trip of the herd stays a drag, with the leader as its
     * target: the lead decides where the leader goes, and not its thirst.
     */
    public static void aLeashedLeaderWithItsThirstAtTwentyPercentTakesNoNeedWalk(
            GameTestHelper helper) {
        Scene herd = Scene.onTrack(helper, EntityInit.GALLIMIMUS.get(), 2);
        SwimLake pool = SwimLake.pit(helper, 34, 34, 13, 13, 1);
        Pig holder = helper.spawnWithNoFreeWill(EntityTypes.PIG, new BlockPos(12, FLOOR_Y, 6));
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenWaitUntil(herd::join)
                .thenExecute(() -> herd.leader().setLeashedTo(holder, true))
                .thenWaitUntil(() -> {
                    drag(holder);
                    assertIsEastOf(helper, holder, 26);
                })
                .thenExecute(() -> {
                    herd.assertTravels();
                    herd.setBars(herd.leader(), FULL, 20);
                    herd.always(() -> {
                        helper.assertTrue(herd.leader().isLeashed(), "it is on no lead any more");
                        helper.assertFalse(drinks(herd.leader()), "it went to the water");
                        String trip = herd.group().describe(herd.leader().getUUID());
                        helper.assertTrue(
                                trip.contains("(dragged)"), "its need has the trip: " + trip);
                    });
                })
                .thenWaitUntil(() -> {
                    drag(holder);
                    assertIsEastOf(helper, holder, 46);
                })
                .thenExecute(() -> {
                    herd.always(() -> {});
                    herd.leader().removeLeash();
                    holder.discard();
                    pool.end(herd.animals());
                })
                .thenSucceed();
    }

    // The close-up at the end.

    /**
     * The last member stands still at the end of the way and for 150 ticks of the close-up. The
     * herd does not graze before it is at its slot too.
     */
    public static void
            afterAJourneyEveryMemberOfAFiveAnimalGallimimusHerdStandsWithinOneBlockOfItsSlot(
                    GameTestHelper helper) {
        Scene herd = Scene.onTrack(helper, EntityInit.GALLIMIMUS.get(), 5);
        ChunkLoadWatch.guard(helper);
        Dinosaur[] last = new Dinosaur[1];
        helper.startSequence()
                .thenWaitUntil(herd::join)
                .thenExecute(herd::roamEast)
                .thenWaitUntil(() -> assertIsEastOf(helper, herd.leader(), 45))
                .thenExecute(() -> {
                    last[0] = herd.follower(3);
                    last[0].setNoAi(true);
                })
                .thenWaitUntil(() -> herd.assertPhase(Phase.SETTLING))
                .thenExecuteFor(150, () -> herd.assertPhase(Phase.SETTLING))
                .thenExecute(() -> last[0].setNoAi(false))
                .thenWaitUntil(() -> herd.assertPhase(Phase.NONE))
                .thenExecute(() -> {
                    for (Dinosaur follower : herd.followers()) {
                        double away = herd.blocksFromSlot(follower);
                        helper.assertTrue(
                                away <= 1 + ONE_TICK_BLOCKS,
                                "a member stands " + away + " blocks from its slot");
                    }
                    assertEnd(helper, herd, "close-up not complete", false);
                    herd.end();
                })
                .thenSucceed();
    }

    /**
     * The way is 6 blocks long, shorter than the herd, so the last slots lie behind its start. A
     * member that stands 20 blocks behind the leader is not there yet, and the herd waits for it.
     */
    public static void aMemberFarBehindTheStartOfAShortWayComesToTheHerdBeforeItGrazes(
            GameTestHelper helper) {
        Scene herd = Scene.onTrack(helper, EntityInit.GALLIMIMUS.get(), 5, 26);
        ChunkLoadWatch.guard(helper);
        Dinosaur[] last = new Dinosaur[1];
        helper.startSequence()
                .thenWaitUntil(herd::join)
                .thenExecute(() -> {
                    last[0] = herd.follower(3);
                    last[0].setNoAi(true);
                    last[0].setPos(helper.absoluteVec(new Vec3(8.5, FLOOR_Y, MIDDLE_ROW + 0.5)));
                    herd.roamTo(new Vec3(32.5, Double.NaN, MIDDLE_ROW + 0.5));
                })
                .thenWaitUntil(() -> herd.assertPhase(Phase.SETTLING))
                .thenExecuteFor(150, () -> herd.assertPhase(Phase.SETTLING))
                .thenExecute(() -> last[0].setNoAi(false))
                .thenWaitUntil(() -> herd.assertPhase(Phase.NONE))
                .thenExecute(() -> {
                    double away = last[0].distanceTo(herd.leader());
                    // Two rows of open ground and the block that counts as there.
                    helper.assertTrue(away < 13, "it is " + away + " blocks behind the leader");
                    assertEnd(helper, herd, "close-up not complete", false);
                    herd.end();
                })
                .thenSucceed();
    }

    /** It stands still from the start of the journey until the herd grazes at the other end. */
    public static void aRearMemberThatIsHeldAndFreedLateStillReachesItsSlotAndTheLogNamesTheCloseUp(
            GameTestHelper helper) {
        Scene herd = Scene.onTrack(helper, EntityInit.GALLIMIMUS.get(), 5);
        ChunkLoadWatch.guard(helper);
        Dinosaur[] held = new Dinosaur[1];
        helper.startSequence()
                .thenWaitUntil(herd::join)
                .thenExecute(() -> {
                    held[0] = herd.follower(3);
                    held[0].setNoAi(true);
                    herd.roamEast();
                })
                .thenWaitUntil(() -> herd.assertPhase(Phase.SETTLING))
                .thenWaitUntil(() -> herd.assertPhase(Phase.NONE))
                .thenExecute(() -> {
                    assertEnd(helper, herd, "close-up not complete: 1 of 4", true);
                    held[0].setNoAi(false);
                })
                .thenWaitUntil(() -> {
                    double away = herd.blocksFromSlot(held[0]);
                    helper.assertTrue(
                            away <= 1 || Double.isNaN(herd.group().spotX(held[0].getUUID())),
                            "it took a graze spot " + away + " blocks from its slot");
                    helper.assertTrue(away <= 1, "it is still " + away + " blocks from its slot");
                })
                .thenExecute(herd::end)
                .thenSucceed();
    }

    /**
     * A member that never moves stands so near to the straight way that the leader has 0.4 blocks
     * of room there, and the two must keep 1. So the leader stops before it, and the same leg again
     * would stop there each time. A heading to the other side leads it past.
     */
    public static void aLeaderHeldByAMemberThatNeverMovesTakesAnotherHeadingAndGoesOn(
            GameTestHelper helper) {
        Scene herd = Scene.onTrack(helper, EntityInit.GALLIMIMUS.get(), 3);
        ChunkLoadWatch.guard(helper);
        Dinosaur[] still = new Dinosaur[1];
        Vec3[] last = {Vec3.ZERO};
        int[] stood = new int[1];
        helper.startSequence()
                .thenWaitUntil(herd::join)
                .thenExecute(() -> {
                    still[0] = herd.follower(0);
                    still[0].setNoAi(true);
                    still[0].setPos(herd.leader().position().add(3.4, 0, -3.1));
                    still[0].setYRot(180F);
                    still[0].setYBodyRot(180F);
                    herd.roamTo(new Vec3(27.5, Double.NaN, MIDDLE_ROW - 9.5));
                    // Its journey is not over: that is SETTLING and then NONE.
                    herd.always(() -> {
                        herd.assertPhase(Phase.CALLING, Phase.WALKING, Phase.WAITING);
                        Vec3 now = herd.leader().position();
                        boolean stands =
                                herd.phase() != Phase.CALLING && now.closerThan(last[0], 0.01);
                        stood[0] = stands ? stood[0] + 1 : 0;
                        last[0] = now;
                    });
                })
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                stood[0] >= 60, "the member did not stop it: it stood " + stood[0]))
                .thenWaitUntil(() -> {
                    double away = herd.leader().distanceTo(still[0]);
                    helper.assertTrue(away > 8, "it is " + away + " blocks past the member");
                })
                .thenExecute(herd::end)
                .thenSucceed();
    }

    // Packs.

    /**
     * It has pigs and water on each side, so its leader has both in reach wherever it goes in its
     * area, and it wants for nothing.
     */
    public static void
            aFedRaptorPackWithPreyAndWaterInReachStartsNoJourneyOverTheLongestIntervalAndItsLeaderStillMovesInItsArea(
                    GameTestHelper helper) {
        Scene pack = Scene.inField(helper, EntityInit.VELOCIRAPTOR.get(), 3);
        SwimLake east = pack.placeWater(8, 0);
        SwimLake west = pack.placeWater(-8, 0);
        List<Pig> prey = List.of(pack.placePig(-6, 6), pack.placePig(6, 6), pack.placePig(0, -8));
        helper.setTime(RAPTORS_WAKE);
        ChunkLoadWatch.guard(helper);
        double[] walked = new double[1];
        Vec3[] last = new Vec3[1];
        helper.startSequence()
                .thenWaitUntil(pack::join)
                .thenExecute(() -> {
                    LeaderJourney.makeJourneyDue(pack.leader());
                    last[0] = pack.leader().position();
                })
                .thenExecuteFor(
                        6_000,
                        () -> {
                            Dinosaur leader = pack.leader();
                            helper.assertTrue(
                                    pack.phase() == Phase.NONE,
                                    pack.group().describe(leader.getUUID())
                                            + " at "
                                            + place(helper, leader)
                                            + "; water: "
                                            + leader.hasWaterInReach()
                                            + ", food: "
                                            + leader.hasFoodInReach());
                            Vec3 now = leader.position();
                            walked[0] += now.distanceTo(last[0]);
                            last[0] = now;
                            double away =
                                    Math.hypot(
                                            now.x - pack.group().centreX(),
                                            now.z - pack.group().centreZ());
                            helper.assertTrue(away < 20, "the leader is " + away + " blocks off");
                        })
                .thenExecute(() -> {
                    helper.assertTrue(
                            walked[0] > 6, "the leader walked only " + walked[0] + " blocks");
                    prey.forEach(Pig::discard);
                    west.end();
                    east.end(pack.animals());
                })
                .thenSucceed();
    }

    public static void aRaptorPackWithNoWaterInReachStartsAJourneyThoughNoAnimalIsThirsty(
            GameTestHelper helper) {
        Scene pack = Scene.inField(helper, EntityInit.VELOCIRAPTOR.get(), 3);
        Pig prey = pack.placePig(-7, 4);
        helper.setTime(RAPTORS_WAKE);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenWaitUntil(pack::join)
                .thenExecute(() -> LeaderJourney.makeJourneyDue(pack.leader()))
                .thenWaitUntil(pack::assertSetsOff)
                .thenExecute(() -> {
                    prey.discard();
                    pack.end();
                })
                .thenSucceed();
    }

    public static void
            aRaptorPackWithNoPreyNoCarcassAndNoFeederFoodInReachStartsAJourneyThoughNoAnimalIsHungry(
                    GameTestHelper helper) {
        Scene pack = Scene.inField(helper, EntityInit.VELOCIRAPTOR.get(), 3);
        SwimLake pool = pack.placeWater(8, 0);
        helper.setTime(RAPTORS_WAKE);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenWaitUntil(pack::join)
                .thenExecute(() -> LeaderJourney.makeJourneyDue(pack.leader()))
                .thenWaitUntil(pack::assertSetsOff)
                .thenExecute(() -> pool.end(pack.animals()))
                .thenSucceed();
    }

    /** With meat in the feeder the pack stays. With wheat in it the same pack sets off. */
    public static void aFeederThatHoldsOnlyPlantsIsNoFoodForARaptorPack(GameTestHelper helper) {
        Scene pack = Scene.inField(helper, EntityInit.VELOCIRAPTOR.get(), 3);
        SwimLake pool = pack.placeWater(8, 0);
        BlockPos feeder = pack.at(-7, 4);
        Meal.placeFeeder(helper, feeder, Items.BEEF);
        helper.setTime(RAPTORS_WAKE);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenWaitUntil(pack::join)
                .thenExecuteAfter(40, () -> LeaderJourney.makeJourneyDue(pack.leader()))
                .thenExecuteFor(300, () -> pack.assertPhase(Phase.NONE))
                .thenExecute(() -> {
                    helper.setBlock(feeder, Blocks.AIR);
                    Meal.placeFeeder(helper, feeder, Items.WHEAT);
                })
                .thenExecuteAfter(40, () -> LeaderJourney.makeJourneyDue(pack.leader()))
                .thenWaitUntil(pack::assertSetsOff)
                .thenExecute(() -> pool.end(pack.animals()))
                .thenSucceed();
    }

    /**
     * Prey stands beside the pack, but there is no water in reach. Pools lie in a ring round it, so
     * the leader comes to one on each way. It stops there, long before the end of its journey.
     */
    public static void aPackJourneyForWaterEndsWhenWaterComesIntoReachAndThePackSettlesThere(
            GameTestHelper helper) {
        Scene pack = Scene.inField(helper, EntityInit.VELOCIRAPTOR.get(), 3);
        Pig prey = pack.placePig(-7, 4);
        List<SwimLake> ring = new ArrayList<>();
        for (int degrees = 0; degrees < 360; degrees += 20) {
            double way = Math.toRadians(degrees);
            ring.add(
                    pack.placeWater(
                            (int) Math.round(38 * Math.cos(way)),
                            (int) Math.round(38 * Math.sin(way))));
        }
        helper.setTime(RAPTORS_WAKE);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenWaitUntil(pack::join)
                .thenExecute(() -> LeaderJourney.makeJourneyDue(pack.leader()))
                .thenWaitUntil(pack::assertRoams)
                .thenWaitUntil(() -> pack.assertPhase(Phase.SETTLING))
                .thenWaitUntil(() -> pack.assertPhase(Phase.NONE))
                .thenExecute(() -> {
                    assertEnd(helper, pack, "FOUND_WHAT_WAS_MISSING", true);
                    Vec3 leader = pack.leader().position();
                    double fromCentre =
                            Math.hypot(
                                    leader.x - pack.group().centreX(),
                                    leader.z - pack.group().centreZ());
                    helper.assertTrue(fromCentre < 3, "its home area is still elsewhere");
                    double walked = place(helper, pack.leader()).distanceTo(pack.middle());
                    // It knows of water up to 20 blocks away along each axis: on a slanted way
                    // after
                    // 10 blocks, on a straight one after 18.
                    helper.assertTrue(
                            walked > 7 && walked < 36, "it settled after " + walked + " blocks");
                    prey.discard();
                    ring.forEach(SwimLake::end);
                    pack.end();
                })
                .thenSucceed();
    }

    /**
     * The leader is hungry, so on its own it would look for prey up to 40 blocks away. On the
     * journey it walks only the legs. When a pig comes into sight, the hunt ends the journey.
     */
    public static void
            aPackLeaderOnARoamingJourneyStartsNoHuntRoamAndAHuntOfTheLeaderEndsTheJourney(
                    GameTestHelper helper) {
        Scene pack = Scene.inField(helper, EntityInit.VELOCIRAPTOR.get(), 3);
        helper.setTime(RAPTORS_WAKE);
        ChunkLoadWatch.guard(helper);
        WalkTarget[] lastWalk = new WalkTarget[1];
        Pig[] prey = new Pig[1];
        helper.startSequence()
                .thenWaitUntil(pack::join)
                .thenExecute(() -> LeaderJourney.makeJourneyDue(pack.leader()))
                .thenWaitUntil(pack::assertRoams)
                .thenExecute(() -> pack.setBars(pack.leader(), 50, FULL))
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                BrainUtil.hasMemory(
                                        pack.leader(), MemoryModuleTypeInit.HUNTING.get()),
                                "the leader does not want to hunt"))
                .thenExecuteFor(
                        300,
                        () -> {
                            pack.assertRoams();
                            helper.assertTrue(
                                    BrainUtil.hasMemory(
                                            pack.leader(), MemoryModuleTypeInit.HUNTING.get()),
                                    "the leader does not want to hunt");
                            assertWalksLegsOnly(helper, pack.leader(), lastWalk);
                        })
                .thenExecute(() -> {
                    Vec3 ahead = pack.leader().getLookAngle().multiply(1, 0, 1).normalize();
                    Vec3 place = place(helper, pack.leader()).add(ahead.scale(7));
                    prey[0] =
                            helper.spawnWithNoFreeWill(EntityTypes.PIG, BlockPos.containing(place));
                })
                .thenWaitUntil(() -> assertEnd(helper, pack, "ROAM journey ended HUNT", true))
                .thenExecute(() -> {
                    helper.assertTrue(
                            pack.leader().getTarget() == prey[0], "it does not hunt the pig");
                    prey[0].discard();
                    pack.end();
                })
                .thenSucceed();
    }

    /**
     * A hungry leader looks for prey all the time. When a journey is due, it starts the journey.
     */
    public static void aHungryPackWithNoPreyStartsARoamingJourneyWhenOneIsDue(
            GameTestHelper helper) {
        Scene pack = Scene.inField(helper, EntityInit.VELOCIRAPTOR.get(), 3);
        SwimLake pool = pack.placeWater(8, 0);
        helper.setTime(RAPTORS_WAKE);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenWaitUntil(pack::join)
                .thenExecute(() -> pack.setBars(pack.leader(), 50, FULL))
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                BrainUtil.hasMemory(
                                        pack.leader(), MemoryModuleTypeInit.HUNTING.get()),
                                "the leader does not want to hunt"))
                .thenExecute(() -> LeaderJourney.makeJourneyDue(pack.leader()))
                .thenWaitUntil(pack::assertSetsOff)
                .thenExecute(() -> pool.end(pack.animals()))
                .thenSucceed();
    }

    /**
     * The leader stands 18 blocks before the end of the loaded land and sees no water and no food.
     * There is land for a first leg, but the leader cannot know what lies behind the end, so it
     * starts no journey. In the middle of the arena, where all land in its reach is loaded, the
     * same two looks start one.
     */
    public static void aPackAtTheEdgeOfTheLoadedLandStartsNoJourneyForWhatItCannotKnow(
            GameTestHelper helper) {
        Scene pack = Scene.inField(helper, EntityInit.VELOCIRAPTOR.get(), 2);
        helper.setTime(RAPTORS_WAKE);
        ChunkLoadWatch watch = ChunkLoadWatch.guard(helper);
        LeaderJourney<Dinosaur> journeys = new LeaderJourney<>();
        Vec3[] home = new Vec3[1];
        helper.startSequence()
                .thenWaitUntil(pack::join)
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                firstUnloadedChunk(helper) != null, "the land has no end"))
                .thenExecute(() -> {
                    // From here on only the test asks for a journey.
                    pack.leader().setNoAi(true);
                    home[0] = pack.leader().position();
                    pack.leader().setPos(beforeTheEdge(helper));
                    helper.assertFalse(pack.leader().reachIsLoaded(), "all land is loaded");
                    look(helper, pack, journeys);
                })
                .thenExecuteAfter(45, () -> look(helper, pack, journeys))
                .thenExecuteAfter(
                        45,
                        () -> {
                            pack.assertPhase(Phase.NONE);
                            watch.assertNoLoads();
                            pack.leader().setPos(home[0]);
                            helper.assertTrue(pack.leader().reachIsLoaded(), "the arena ends");
                            look(helper, pack, journeys);
                        })
                .thenExecuteAfter(
                        45,
                        () -> {
                            look(helper, pack, journeys);
                            pack.assertTravels();
                            pack.end();
                        })
                .thenSucceed();
    }

    /** The behaviour rests for 20 ticks after each look. */
    private static void look(GameTestHelper helper, Scene pack, LeaderJourney<Dinosaur> journeys) {
        ServerLevel level = helper.getLevel();
        BrainUtil.clearMemory(pack.leader(), MemoryModuleType.WALK_TARGET);
        LeaderJourney.makeJourneyDue(pack.leader());
        helper.assertTrue(
                journeys.tryStart(level, pack.leader(), level.getGameTime()),
                "the leader does not look");
        journeys.doStop(level, pack.leader(), level.getGameTime());
    }

    private static @Nullable ChunkPos firstUnloadedChunk(GameTestHelper helper) {
        ChunkPos middle = ChunkPos.containing(helper.absolutePos(new BlockPos(56, 1, 56)));
        for (int south = 1; south <= 40; south++) {
            ChunkPos chunk = new ChunkPos(middle.x(), middle.z() + south);
            if (!helper.getLevel().getChunkSource().hasChunk(chunk.x(), chunk.z())) {
                return chunk;
            }
        }
        return null;
    }

    private static Vec3 beforeTheEdge(GameTestHelper helper) {
        ChunkPos unloaded = firstUnloadedChunk(helper);
        int x = unloaded.getMiddleBlockX();
        int z = unloaded.getMinBlockZ() - BLOCKS_BEFORE_EDGE;
        int y = helper.getLevel().getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
        return new Vec3(x + 0.5, y, z + 0.5);
    }

    // Young.

    /**
     * Both start in a small pen of oak fence with a gap on one side. The adult can jump out, but
     * its young cannot, so its strolls lead through the gap.
     */
    public static void aLoneGallimimusWithAYoungWandersRoundAnOakFenceAndNotOverIt(
            GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        Obstacle fence = fenceRing(helper, 7, 15, 7, 15);
        for (int z = 10; z <= 12; z++) {
            fence.set(new BlockPos(7, FLOOR_Y, z), Blocks.AIR);
        }
        Family family = new Family(helper, 13, 11, 12, 13);
        ChunkLoadWatch.guard(helper);
        helper.onEachTick(() -> assertDoesNotJump(helper, family.adult));
        helper.startSequence()
                .thenWaitUntil(family::assertTogether)
                .thenWaitUntil(() -> {
                    Vec3 place = place(helper, family.adult);
                    boolean isInside = place.x > 7 && place.x < 16 && place.z > 7 && place.z < 16;
                    helper.assertFalse(isInside, "it is still in the pen at " + place);
                })
                .thenExecute(() -> {
                    fence.remove();
                    family.end();
                })
                .thenSucceed();
    }

    /**
     * The pen is closed, and the water lies 18 blocks from it. So the adult is more than 16 blocks
     * from its young when it drinks, and it still comes back over the fence.
     */
    public static void aLoneParentThatJumpedAFenceToDrinkComesBackToItsYoung(
            GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        Obstacle fence = fenceRing(helper, 2, 12, 6, 18);
        SwimLake pool = SwimLake.pit(helper, 30, 30, MIDDLE_ROW, MIDDLE_ROW, 1);
        Family family = new Family(helper, 10.5, 12.5, 6.5, 12.5);
        ChunkLoadWatch.guard(helper);
        double[] farthest = new double[1];
        long[] drankAt = new long[1];
        helper.startSequence()
                .thenWaitUntil(family::assertTogether)
                .thenExecute(() -> BabyGameTests.makeThirsty(family.adult))
                .thenWaitUntil(() -> helper.assertTrue(drinks(family.adult), "it does not drink"))
                .thenWaitUntil(() -> {
                    farthest[0] = Math.max(farthest[0], family.adult.distanceTo(family.young));
                    helper.assertFalse(drinks(family.adult), "it still drinks");
                })
                .thenExecute(() -> {
                    helper.assertTrue(
                            farthest[0] > 16, "it was only " + farthest[0] + " blocks away");
                    drankAt[0] = helper.getTick();
                })
                .thenWaitUntil(() -> {
                    double x = place(helper, family.adult).x;
                    double away = family.adult.distanceTo(family.young);
                    helper.assertTrue(x < 12 && away <= 4.5, "it is at x " + x);
                })
                .thenExecute(() -> {
                    // 24 blocks at 0.13 blocks per tick and up to 40 ticks before each walk.
                    long ticks = helper.getTick() - drankAt[0];
                    helper.assertTrue(ticks < 400, "it came back only after " + ticks + " ticks");
                    fence.remove();
                    pool.end(family.adult, family.young);
                })
                .thenSucceed();
    }

    /** The fence goes from one wall of the arena to a gap at the other one. */
    public static void aHerdWithAYoungOfFortyPercentGoesRoundAnOakFenceAndAllArrive(
            GameTestHelper helper) {
        Scene herd = Scene.onTrack(helper, EntityInit.GALLIMIMUS.get(), 3);
        Obstacle fence = new Obstacle(helper);
        for (int z = FIRST_ROW; z <= 15; z++) {
            fence.set(new BlockPos(24, FLOOR_Y, z), Blocks.OAK_FENCE);
        }
        Dinosaur young = herd.addYoung(0.4, 5.5, 9.5);
        ChunkLoadWatch.guard(helper);
        herd.watch(animal -> assertDoesNotJump(helper, animal));
        helper.startSequence()
                .thenWaitUntil(herd::join)
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                HerdYoung.herdOf(young) == herd.group(), "it is no young of them"))
                .thenExecute(herd::roamEast)
                .thenWaitUntil(() -> {
                    herd.animalList.forEach(animal -> assertIsEastOf(helper, animal, 26));
                    assertIsEastOf(helper, young, 26);
                })
                .thenExecute(() -> {
                    fence.remove();
                    herd.end();
                })
                .thenSucceed();
    }

    /**
     * The herd stands in a closed pen, and the thirsty leader jumps out to the water. The test sets
     * both other adults outside the fence too, so the young is alone. One of them jumps back to it
     * and stays with it while the trip lasts.
     */
    public static void onAnUrgentTripTheAdultsJumpAndOneAdultStaysWithOrComesBackToTheYoung(
            GameTestHelper helper) {
        Scene herd = Scene.onTrack(helper, EntityInit.GALLIMIMUS.get(), 3);
        Obstacle fence = fenceRing(helper, 1, 13, 4, 20);
        SwimLake pool = SwimLake.pit(helper, 27, 27, MIDDLE_ROW, MIDDLE_ROW, 1);
        Dinosaur young = herd.addYoung(0.3, 4.5, 12.5);
        ChunkLoadWatch.guard(helper);
        boolean[] jumped = new boolean[2];
        int[] together = new int[1];
        helper.startSequence()
                .thenWaitUntil(herd::join)
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                HerdYoung.herdOf(young) == herd.group(), "it is no young of them"))
                .thenExecute(() -> herd.setBars(herd.leader(), FULL, 50))
                .thenWaitUntil(() -> {
                    herd.assertTravels();
                    jumped[0] |= jumps(herd.leader());
                    assertIsEastOf(helper, herd.leader(), 16);
                })
                .thenExecute(() -> {
                    helper.assertTrue(jumped[0], "the leader came out with no jump");
                    for (int i = 0; i < 2; i++) {
                        herd.follower(i).getNavigation().stop();
                        herd.follower(i)
                                .setPos(helper.absoluteVec(new Vec3(17.5, FLOOR_Y, 9.5 + 6 * i)));
                    }
                    herd.always(() -> {
                        helper.assertTrue(
                                herd.phase() != Phase.NONE, "the trip ended with the young alone");
                        herd.followers().forEach(adult -> jumped[1] |= jumps(adult));
                    });
                })
                .thenWaitUntil(() -> {
                    boolean hasCompany =
                            herd.followers().stream()
                                    .anyMatch(adult ->
                                            place(helper, adult).x < 13
                                                    && adult.distanceTo(young) <= 4.5);
                    together[0] = hasCompany ? together[0] + 1 : 0;
                    helper.assertTrue(
                            together[0] >= 60, "an adult is with it for " + together[0] + " ticks");
                })
                .thenExecute(() -> {
                    helper.assertTrue(jumped[1], "the adult came back with no jump");
                    fence.remove();
                    pool.end(herd.animals());
                })
                .thenSucceed();
    }

    /**
     * The ground is 2 blocks higher from x = 24 on. An adult Brachiosaurus steps up there, and a
     * young of 0.3 cannot. A ramp of one-block steps leads up in the south, 5 rows beside the way,
     * and all arrive by it. {@link #aHerdOfBrachiosaurusWithAYoungDoesNotStepUpABankOfTwoBlocks}
     * has the bank with no ramp.
     */
    public static void aHerdOfBrachiosaurusWithAYoungOfThirtyPercentTakesTheRampUpATwoBlockBank(
            GameTestHelper helper) {
        EntityType<? extends Dinosaur> type = EntityInit.BRACHIOSAURUS.get();
        Scene herd = Scene.onTrack(helper, type, 2);
        Obstacle bank = new Obstacle(helper);
        placeBank(bank, 24, 62, FIRST_ROW, LAST_ROW, 2);
        placeBank(bank, 20, 23, 18, LAST_ROW, 1);
        Dinosaur young = herd.addYoung(type, 0.3, 4.5, 16.5);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenWaitUntil(herd::join)
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                HerdYoung.herdOf(young) == herd.group(), "it is no young of them"))
                .thenExecute(() -> {
                    herd.always(leaderTakesNoHighStep(helper, herd));
                    herd.roamEast();
                })
                .thenWaitUntil(() -> {
                    herd.animalList.forEach(animal -> assertIsEastOf(helper, animal, 28));
                    assertIsEastOf(helper, young, 28);
                })
                .thenExecute(() -> {
                    bank.remove();
                    herd.end();
                })
                .thenSucceed();
    }

    /**
     * The herd stands in a lane that ends at a bank of 2 blocks, with no other way out. An adult
     * steps up there, and the young of 0.3 cannot, so on its journeys the herd stays below. A step
     * up such a bank has a high price in a search, because the body hangs over the edge: in open
     * ground a search ends before it finds it. In the lane there are few other places to look at.
     */
    public static void aHerdOfBrachiosaurusWithAYoungDoesNotStepUpABankOfTwoBlocks(
            GameTestHelper helper) {
        EntityType<? extends Dinosaur> type = EntityInit.BRACHIOSAURUS.get();
        Scene herd = Scene.onTrack(helper, type, 2, 14);
        Obstacle bank = new Obstacle(helper);
        placeBank(bank, 24, 62, FIRST_ROW, LAST_ROW, 2);
        placeLane(bank, 8, 30);
        Dinosaur young = herd.addYoung(type, 0.3, 10.5, 12.5);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenWaitUntil(herd::join)
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                HerdYoung.herdOf(young) == herd.group(), "it is no young of them"))
                .thenExecute(() -> {
                    herd.always(leaderTakesNoHighStep(helper, herd));
                    herd.roamEast();
                })
                .thenExecuteFor(
                        LANE_TICKS,
                        () -> {
                            if (herd.phase() == Phase.NONE) {
                                // A journey with no way ends soon, and the next one begins at once.
                                Vec3 goal = helper.absoluteVec(new Vec3(56.5, 0, MIDDLE_ROW + 0.5));
                                LeaderJourney.beginRoam(
                                        herd.leader(), new Vec3(goal.x, Double.NaN, goal.z));
                            }
                        })
                .thenExecute(() -> {
                    for (Dinosaur animal : herd.animalList) {
                        double x = place(helper, animal).x;
                        helper.assertTrue(x < 24, "an adult is on the bank at x " + x);
                    }
                    bank.remove();
                    herd.end();
                })
                .thenSucceed();
    }

    /** Fails in the tick in which the leader steps up more than a block and a half. */
    private static Runnable leaderTakesNoHighStep(GameTestHelper helper, Scene herd) {
        double[] height = {herd.leader().getY()};
        return () -> {
            double rise = herd.leader().getY() - height[0];
            height[0] = herd.leader().getY();
            helper.assertTrue(
                    rise < 1.5,
                    "the leader stepped up " + rise + " blocks at " + place(helper, herd.leader()));
        };
    }

    /**
     * A ridge of 2 blocks lies across a closed lane, and the thirsty leader steps over it to water.
     * The test sets the other adult behind the ridge too, so the young is alone. That adult comes
     * back over the ridge while the trip lasts, and stays with it. Two adults cannot turn beside
     * each other in the lane, so the leader is 7 blocks farther on by then. The lane is there for
     * the searches, as in {@link #aHerdOfBrachiosaurusWithAYoungDoesNotStepUpABankOfTwoBlocks}.
     */
    public static void onAnUrgentTripOverABankOfTwoBlocksAnAdultComesBackToTheYoungBelowIt(
            GameTestHelper helper) {
        comeBackOverARidge(helper, 0);
    }

    /** As above, and the adult is still with the young 15 seconds after the trip. */
    public static void afterAnUrgentTripTheAdultStaysWithTheYoungBelowTheBank(
            GameTestHelper helper) {
        comeBackOverARidge(helper, 300);
    }

    private static void comeBackOverARidge(GameTestHelper helper, int ticksAfterTheTrip) {
        EntityType<? extends Dinosaur> type = EntityInit.BRACHIOSAURUS.get();
        Scene herd = Scene.onTrack(helper, type, 2);
        Obstacle ridge = new Obstacle(helper);
        placeBank(ridge, 14, 16, FIRST_ROW, LAST_ROW, 2);
        placeLane(ridge, 4, 33);
        placeBank(ridge, 33, 33, 8, 14, LANE_WALL);
        SwimLake pool = SwimLake.pit(helper, 28, 28, MIDDLE_ROW, MIDDLE_ROW, 1);
        Dinosaur young = herd.addYoung(type, 0.3, 6.5, 12.5);
        ChunkLoadWatch.guard(helper);
        int[] together = new int[1];
        GameTestSequence trip =
                helper.startSequence()
                        .thenWaitUntil(herd::join)
                        .thenWaitUntil(() ->
                                helper.assertTrue(
                                        HerdYoung.herdOf(young) == herd.group(),
                                        "it is no young of them"))
                        .thenExecute(() -> herd.setBars(herd.leader(), FULL, 50))
                        .thenWaitUntil(() -> {
                            herd.assertTravels();
                            assertIsEastOf(helper, herd.leader(), 25.5);
                        })
                        .thenExecute(() -> {
                            helper.assertTrue(place(helper, young).x < 14, "the young came along");
                            herd.follower(0).getNavigation().stop();
                            herd.follower(0)
                                    .setPos(helper.absoluteVec(new Vec3(18.5, FLOOR_Y, 12.5)));
                            herd.always(() ->
                                    helper.assertTrue(
                                            herd.phase() != Phase.NONE
                                                    || place(helper, herd.follower(0)).x < 14,
                                            "the trip ended with the young alone"));
                        })
                        .thenWaitUntil(() -> {
                            Dinosaur adult = herd.follower(0);
                            double away = adult.distanceTo(young);
                            boolean isWithIt = place(helper, adult).x < 14 && away <= 6;
                            together[0] = isWithIt ? together[0] + 1 : 0;
                            helper.assertTrue(
                                    together[0] >= 60,
                                    "the adult is at "
                                            + place(helper, adult)
                                            + ", "
                                            + away
                                            + " blocks from the young, for "
                                            + together[0]
                                            + " ticks");
                        });
        if (ticksAfterTheTrip > 0) {
            trip.thenWaitUntil(() -> herd.assertPhase(Phase.NONE))
                    .thenExecuteFor(
                            ticksAfterTheTrip,
                            () -> {
                                double x = place(helper, herd.follower(0)).x;
                                double away = herd.follower(0).distanceTo(young);
                                helper.assertTrue(
                                        x < 14 && away <= 6,
                                        "the adult left the young: it is at x "
                                                + x
                                                + ", "
                                                + away
                                                + " away");
                            });
        }
        trip.thenExecute(
                        () -> {
                            ridge.remove();
                            pool.end(herd.animals());
                        })
                .thenSucceed();
    }

    /**
     * The way over the ridge is too long for one search in open ground, so the first one finds a
     * part of it. The goal is water, so a second search comes after it, and a herd of a large
     * species has one place in a tick: that search waits for the next one. The thirst gives the
     * leader a new walk target in each tick, and the leader still gets its answer. From the end of
     * the part it finds the rest.
     */
    public static void aThirstyLeaderOfALargeSpeciesGoesAPartOfItsWayWhenOneSearchFindsNoMore(
            GameTestHelper helper) {
        Scene herd = Scene.onTrack(helper, EntityInit.BRACHIOSAURUS.get(), 2);
        Obstacle ridge = new Obstacle(helper);
        placeBank(ridge, 15, 20, FIRST_ROW, LAST_ROW, 2);
        SwimLake pool = SwimLake.pit(helper, 27, 27, MIDDLE_ROW, MIDDLE_ROW, 1);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenWaitUntil(herd::join)
                .thenExecute(() -> herd.setBars(herd.leader(), FULL, 50))
                .thenExecuteAfter(100, () -> assertIsEastOf(helper, herd.leader(), 11))
                .thenWaitUntil(() -> assertIsEastOf(helper, herd.leader(), 23))
                .thenExecute(() -> {
                    ridge.remove();
                    pool.end(herd.animals());
                })
                .thenSucceed();
    }

    /** Two walls beside the middle rows and one at the west end. The east end stays open. */
    private static void placeLane(Obstacle walls, int firstX, int lastX) {
        placeBank(walls, firstX, lastX, 7, 7, LANE_WALL);
        placeBank(walls, firstX, lastX, 15, 15, LANE_WALL);
        placeBank(walls, firstX, firstX, 8, 14, LANE_WALL);
    }

    private static void placeBank(
            Obstacle bank, int firstX, int lastX, int firstZ, int lastZ, int height) {
        for (int x = firstX; x <= lastX; x++) {
            for (int z = firstZ; z <= lastZ; z++) {
                for (int up = 0; up < height; up++) {
                    bank.set(new BlockPos(x, FLOOR_Y + up, z), Blocks.STONE);
                }
            }
        }
    }

    /**
     * The only adult leads a half-grown member and a young out of a closed pen to the water. Nobody
     * else can stay with the young, so the leader goes back over the fence when it has drunk.
     */
    public static void aLeaderWithNoOtherAdultGoesBackToItsYoungAfterItsTrip(
            GameTestHelper helper) {
        leaveYoungForWater(helper, young -> {});
    }

    /** As above, but the middle of the young lies in the block of the fence: it leans on it. */
    public static void aLeaderGoesBackOverTheFenceToAYoungThatLeansOnItToo(GameTestHelper helper) {
        leaveYoungForWater(
                helper,
                young -> {
                    young.setNoAi(true);
                    young.setPos(helper.absoluteVec(new Vec3(13.07, FLOOR_Y, 12.2)));
                });
    }

    private static void leaveYoungForWater(GameTestHelper helper, Consumer<Dinosaur> whileAway) {
        Scene herd = Scene.onTrack(helper, EntityInit.GALLIMIMUS.get(), 1);
        Obstacle fence = fenceRing(helper, 1, 13, 4, 20);
        SwimLake pool = SwimLake.pit(helper, 27, 27, MIDDLE_ROW, MIDDLE_ROW, 1);
        herd.animalList.add(
                BabyGameTests.awake(
                        helper, EntityInit.GALLIMIMUS.get(), 0.7, BabyGameTests.at(6.5, 9.5)));
        Dinosaur young = herd.addYoung(0.3, 4.5, 12.5);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenWaitUntil(herd::join)
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                HerdYoung.herdOf(young) == herd.group(), "it is no young of them"))
                .thenExecute(() -> herd.setBars(herd.leader(), FULL, 50))
                .thenWaitUntil(
                        () -> helper.assertTrue(drinks(herd.leader()), "the leader does not drink"))
                .thenExecute(() -> whileAway.accept(young))
                .thenWaitUntil(() -> {
                    double x = place(helper, herd.leader()).x;
                    double away = herd.leader().distanceTo(young);
                    helper.assertTrue(
                            x < 13 && away <= 4.5,
                            "it is at x " + x + ", " + away + " blocks from the young");
                })
                .thenExecute(() -> {
                    fence.remove();
                    pool.end(herd.animals());
                })
                .thenSucceed();
    }
}
