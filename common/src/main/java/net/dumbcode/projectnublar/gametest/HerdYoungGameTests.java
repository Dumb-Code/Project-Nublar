package net.dumbcode.projectnublar.gametest;

import java.util.List;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.LabHatchling;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.DinoGroup;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.GroupManager;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.HerdNeeds;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.HerdState;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.HerdYoung;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.JoinGroup;
import net.dumbcode.projectnublar.gametest.JourneyScenes.Scene;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;

/**
 * GameTests of the young of a herd (F2.2): an animal up to half grown is no member, it follows an
 * adult and belongs to the herd of that adult. Run a test with {@code /test run
 * projectnublar:<name>}, where the name is the method name in lower case.
 *
 * <p>The set-up is that of {@link BabyGameTests}: each test has an environment of its own, which
 * puts the day time back. Adults have no AI unless a test says so: the test moves them.
 */
public final class HerdYoungGameTests {
    /** Ticks in which a young has looked for an adult: its senses look each 20 ticks. */
    private static final int LOOK_TICKS = 25;

    /** Ticks in which a young that may walk has started, and one that may not has not. */
    private static final int STAY_TICKS = 100;

    /** Ticks for 12 blocks at the step of {@link BabyGameTests#stepEast}. */
    private static final int TWELVE_BLOCKS_TICKS = 240;

    /** The ticks in which a young goes the last blocks to an adult that stands. */
    private static final int ARRIVE_TICKS = 100;

    /** The most ticks from the call of the leader until the young stands beside its herd. */
    private static final int JOURNEY_TICKS = 1_200;

    /** Farther than the 16 blocks at which the walk to an adult ends. */
    private static final double FAR_BLOCKS = 20;

    /** Farther than the join reach of a Triceratops: 24 blocks and two body widths. */
    private static final double OUT_OF_JOIN_REACH = 40;

    private HerdYoungGameTests() {
        throw new AssertionError("No HerdYoungGameTests instances");
    }

    /**
     * A herd of three Gallimimus that live goes 26 blocks away, with a young of 0.4 behind it. In
     * no tick of the journey has the young a slot, and it comes along because it follows an adult.
     */
    public static void aYoungOfFortyPercentHasNoSlotAndFollowsAnAdultOfTheHerd(
            GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        EntityType<? extends Dinosaur> type = EntityInit.GALLIMIMUS.get();
        List<Dinosaur> adults =
                List.of(
                        BabyGameTests.awake(helper, type, 1, BabyGameTests.at(8.5, 12.5)),
                        BabyGameTests.awake(helper, type, 1, BabyGameTests.at(6.5, 9.5)),
                        BabyGameTests.awake(helper, type, 1, BabyGameTests.at(6.5, 15.5)));
        Dinosaur young = onlyFollows(helper, type, 0.4, 3.5, 12.5);
        double startX = young.getX();
        join(helper, adults);
        ChunkLoadWatch.guard(helper);
        // Ticks on the way in which a follower had a slot, and in which the young walked to one.
        int[] ticks = new int[2];
        boolean[] travelled = new boolean[1];
        HerdGameTests.runJourney(
                helper,
                adults,
                new BlockPos(34, BabyGameTests.FLOOR_Y, 12),
                JOURNEY_TICKS,
                "the young did not come along in " + JOURNEY_TICKS + " ticks",
                () -> adults.forEach(HerdYoungGameTests::keepFresh),
                (herd, sinceStart) -> {
                    assertIsNoMember(helper, young, herd);
                    if (herd.state() == HerdState.TRAVEL) {
                        travelled[0] = true;
                        ticks[0] += adults.stream().anyMatch(a -> hasSlot(herd, a)) ? 1 : 0;
                        ticks[1] += followsOneOf(young, adults) ? 1 : 0;
                        return false;
                    }
                    if (!travelled[0] || young.getX() - startX < 20) {
                        return false;
                    }
                    helper.assertTrue(ticks[0] > 0, "no adult had a slot on the way");
                    helper.assertTrue(ticks[1] > 0, "the young followed no adult on the way");
                    helper.assertTrue(
                            HerdYoung.herdOf(young) == herd, "the young is not of the herd");
                    return true;
                });
    }

    private static void assertIsNoMember(GameTestHelper helper, Dinosaur young, DinoGroup herd) {
        helper.assertFalse(young.hasGroup(), "the young is a member of a herd");
        helper.assertFalse(hasSlot(herd, young), "the young has a slot");
    }

    private static boolean hasSlot(DinoGroup herd, Dinosaur animal) {
        return !Double.isNaN(herd.blocksFromSlot(animal));
    }

    private static boolean followsOneOf(Dinosaur young, List<Dinosaur> adults) {
        return adults.stream().anyMatch(adult -> BabyGameTests.follows(young, adult));
    }

    /** A tired adult lies down, which is no part of the journey. */
    private static void keepFresh(Dinosaur adult) {
        DinoNeedsUtils.setCurrentStamina(adult, DinoNeedsUtils.getMaxStamina(adult));
    }

    /**
     * A pack of Dilophosaurus has room for three. Two adults with two young take a third adult, and
     * a fourth finds no room.
     */
    public static void itDoesNotCountForTheCapacity(GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        EntityType<? extends Dinosaur> type = EntityInit.DILOPHOSAURUS.get();
        List<Dinosaur> pair = pairOf(helper, type, 12.5, 9.5);
        Dinosaur first = onlyFollows(helper, type, 0.4, 8.5, 12.5);
        Dinosaur second = onlyFollows(helper, type, 0, 8.5, 9.5);
        DinoGroup herd = GroupManager.groupOf(pair.getFirst());
        helper.startSequence()
                .thenExecuteAfter(
                        LOOK_TICKS,
                        () -> {
                            assertIsOfHerd(helper, first, herd);
                            assertIsOfHerd(helper, second, herd);
                            helper.assertValueEqual(herd.size(), 2, "herd size with two young");

                            Dinosaur third =
                                    BabyGameTests.still(
                                            helper, type, 1, BabyGameTests.at(12.5, 15.5));
                            join(helper, List.of(third));
                            helper.assertTrue(
                                    GroupManager.groupOf(third) == herd,
                                    "the third adult found no room");

                            Dinosaur fourth =
                                    BabyGameTests.still(
                                            helper, type, 1, BabyGameTests.at(12.5, 18.5));
                            join(helper, List.of(fourth));
                            helper.assertFalse(fourth.hasGroup(), "the fourth adult found room");
                        })
                .thenSucceed();
    }

    /**
     * Another herd stands nearer than its own when it grows past half. Up to then it also keeps its
     * adult, although an adult of the other herd is nearer.
     */
    public static void whenItGrowsPastHalfItJoinsTheHerdOfItsAdult(GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        EntityType<? extends Dinosaur> type = EntityInit.TRICERATOPS.get();
        List<Dinosaur> own = pairOf(helper, type, 13.5, 12.5);
        List<Dinosaur> others = pairHighAbove(helper, type);
        DinoGroup herd = GroupManager.groupOf(own.getFirst());
        helper.assertTrue(
                GroupManager.groupOf(others.getFirst()) != herd, "the test made one herd");
        Dinosaur young = onlyFollows(helper, type, 0.4, 8.5, 12.5);
        helper.startSequence()
                .thenExecuteAfter(
                        LOOK_TICKS,
                        () -> {
                            assertIsOfHerd(helper, young, herd);
                            others.getFirst().setPos(young.position().add(-2.5, 0, 0));
                            others.getLast().setPos(young.position().add(-2.5, 0, 3));
                        })
                .thenExecuteAfter(
                        LOOK_TICKS,
                        () -> {
                            assertIsOfHerd(helper, young, herd);
                            helper.assertTrue(
                                    young.distanceTo(others.getFirst())
                                            < young.distanceTo(own.getFirst()),
                                    "the other herd is not nearer");

                            young.setGrowthFraction(0.6);

                            helper.assertTrue(
                                    HerdYoung.herdOf(young) == null, "it still counts as a young");
                        })
                .thenWaitUntil(() -> helper.assertTrue(young.hasGroup(), "it joined no herd"))
                .thenExecute(() -> {
                    helper.assertTrue(
                            GroupManager.groupOf(young) == herd, "it joined the other herd");
                    // Only a bond that is still there could make it a young of the herd in no time.
                    young.setGrowthFraction(0.4);
                    helper.assertTrue(HerdYoung.herdOf(young) == null, "it kept its bond");
                })
                .thenSucceed();
    }

    /**
     * A lone adult in reach of the young looks for a herd right after the young grew past half. The
     * herd of the young's adult is out of its reach. It may start no herd with the young.
     */
    public static void nobodyStartsAHerdWithOneThatHasJustGrownPastHalf(GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        EntityType<? extends Dinosaur> type = EntityInit.TRICERATOPS.get();
        List<Dinosaur> own = pairOf(helper, type, 4.5, 12.5);
        DinoGroup herd = GroupManager.groupOf(own.getFirst());
        Dinosaur young = onlyFollows(helper, type, 0.4, 12.5, 12.5);
        Dinosaur loner = BabyGameTests.still(helper, type, 1, BabyGameTests.at(44.5, 12.5));
        helper.startSequence()
                .thenWaitUntil(() -> assertIsOfHerd(helper, young, herd))
                .thenExecute(() -> {
                    young.setNoAi(true);
                    young.setPos(helper.absoluteVec(BabyGameTests.at(18.5, 12.5)));
                    young.setGrowthFraction(0.6);

                    join(helper, List.of(loner));
                    helper.assertFalse(loner.hasGroup(), "it started a herd with the young");
                    join(helper, List.of(young));
                    helper.assertTrue(
                            GroupManager.groupOf(young) == herd, "it is not in its adult's herd");
                    join(helper, List.of(loner));
                    helper.assertTrue(
                            GroupManager.groupOf(loner) == herd, "the loner is out of reach");
                })
                .thenSucceed();
    }

    /** The parent walks 12 blocks. At first an adult that is no parent is nearer to the baby. */
    public static void aBabyBelowAQuarterStillFollowsItsParentAsBefore(GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        Dinosaur parent = BabyGameTests.parentAt(helper, type, BabyGameTests.at(8.5, 12.5));
        Dinosaur other = BabyGameTests.still(helper, type, 1, BabyGameTests.at(4.5, 9.5));
        Dinosaur baby = BabyGameTests.calfOf(helper, parent, 0, BabyGameTests.at(3.5, 12.5));
        double startX = baby.getX();
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteFor(
                        TWELVE_BLOCKS_TICKS,
                        () -> {
                            BabyGameTests.stepEast(parent);
                            helper.assertFalse(
                                    BabyGameTests.follows(baby, other), "it follows no parent");
                        })
                .thenExecuteAfter(
                        ARRIVE_TICKS,
                        () -> {
                            BabyGameTests.assertDistance(helper, baby, parent, 2, 4);
                            BabyGameTests.assertWalked(helper, baby, startX, 10);
                        })
                .thenSucceed();
    }

    /**
     * Its stamina is 30 percent: below the 40 at which a Gallimimus lies down, and above the 20 at
     * which one does so on a journey. The herd would leave it behind if it lay down.
     */
    public static void aTiredYoungOfFortyPercentGoesOnWithItsHerdOnAJourney(GameTestHelper helper) {
        Scene herd = Scene.onTrack(helper, EntityInit.GALLIMIMUS.get(), 3);
        Dinosaur young = herd.addYoung(0.4, 5.5, 9.5);
        roamWithYoung(
                        helper,
                        herd,
                        young,
                        () -> {
                            DinoNeedsUtils.setCurrentStamina(
                                    young, 0.3F * DinoNeedsUtils.getMaxStamina(young));
                            BrainUtil.setMemory(young, MemoryModuleTypeInit.IS_TIRED.get(), true);
                            helper.assertFalse(
                                    HerdNeeds.isDown(young), "it lies down on the journey");
                        })
                .thenExecute(herd::end)
                .thenSucceed();
    }

    /**
     * Its thirst is at 50 percent, and water lies beside the way. As a member it leaves the herd
     * for water only below 25. That holds until it has lost its adult: then it lives by its own
     * needs, also while its old herd is on the journey.
     */
    public static void aThirstyYoungOfFortyPercentDoesNotLeaveAJourneyForWater(
            GameTestHelper helper) {
        Scene herd = Scene.onTrack(helper, EntityInit.GALLIMIMUS.get(), 3);
        SwimLake pool = SwimLake.pit(helper, 24, 24, 4, 4, 1);
        Dinosaur young = herd.addYoung(0.4, 5.5, 9.5);
        boolean[] knewWater = new boolean[1];
        roamWithYoung(
                        helper,
                        herd,
                        young,
                        () -> {
                            DinoNeedsUtils.setCurrentThirst(
                                    young, 0.5F * DinoNeedsUtils.getMaxThirst(young));
                            BrainUtil.setMemory(young, MemoryModuleTypeInit.IS_THIRSTY.get(), true);
                            JourneyScenes.assertDoesNotDrink(helper, young);
                            knewWater[0] |= young.hasWaterInReach();
                        })
                .thenExecute(() -> {
                    helper.assertTrue(knewWater[0], "it never knew the water");
                    helper.assertFalse(
                            HerdNeeds.mayLeaveFor(young, HerdNeeds.Need.WATER),
                            "beside its adult it may leave the journey");
                    young.setPos(helper.absoluteVec(BabyGameTests.at(1.5, 9.5)));
                    double away = young.distanceTo(herd.leader());
                    helper.assertTrue(away > 16, "the leader is only " + away + " blocks away");
                    helper.assertTrue(
                            HerdNeeds.mayLeaveFor(young, HerdNeeds.Need.WATER),
                            "it keeps the rules of the journey without its adult");
                    pool.end(herd.animals());
                })
                .thenSucceed();
    }

    /**
     * Starts a roaming journey once the young follows an adult of the herd, and waits until the
     * young has come 25 blocks along.
     *
     * @param rule sets the bars of the young and checks it, on each tick of the journey
     */
    private static GameTestSequence roamWithYoung(
            GameTestHelper helper, Scene herd, Dinosaur young, Runnable rule) {
        ChunkLoadWatch.guard(helper);
        return helper.startSequence()
                .thenWaitUntil(herd::join)
                .thenWaitUntil(() -> assertIsOfHerd(helper, young, herd.group()))
                .thenExecute(() -> {
                    herd.roamEast();
                    herd.always(() -> {
                        herd.assertTravels();
                        rule.run();
                    });
                })
                .thenWaitUntil(() -> JourneyScenes.assertIsEastOf(helper, young, 30));
    }

    /** It follows an adult that is no parent of it, until its parent comes to 8 blocks from it. */
    public static void aYoungChangesToItsParentWhenThatIsInReach(GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        Dinosaur parent =
                BabyGameTests.parentAt(helper, type, BabyGameTests.at(3.5 + FAR_BLOCKS, 12.5));
        Dinosaur other = BabyGameTests.still(helper, type, 1, BabyGameTests.at(9.5, 12.5));
        Dinosaur baby = BabyGameTests.calfOf(helper, parent, 0, BabyGameTests.at(3.5, 12.5));
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenWaitUntil(() -> BabyGameTests.assertFollows(helper, baby, other))
                .thenExecute(() -> parent.setPos(baby.position().add(0, 0, 8)))
                .thenWaitUntil(() -> BabyGameTests.assertFollows(helper, baby, parent))
                .thenSucceed();
    }

    /** Its parent stands in a closed wall 8 blocks away, and a stranger in sight 6 blocks away. */
    public static void aParentBehindAWallWinsOverAStrangerInSight(GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        BabyGameTests.placeRing(helper, new BlockPos(11, BabyGameTests.FLOOR_Y, 12), Blocks.STONE);
        Dinosaur parent = BabyGameTests.parentAt(helper, type, BabyGameTests.at(11.5, 12.5));
        Dinosaur stranger = BabyGameTests.still(helper, type, 1, BabyGameTests.at(3.5, 18.5));
        Dinosaur baby = BabyGameTests.calfOf(helper, parent, 0, BabyGameTests.at(3.5, 12.5));
        ChunkLoadWatch.guard(helper);
        helper.onEachTick(() -> BabyGameTests.assertDoesNotFollow(helper, baby, stranger));
        helper.startSequence()
                .thenExecuteFor(
                        LOOK_TICKS,
                        () -> helper.assertFalse(baby.hasLineOfSight(parent), "it sees its parent"))
                .thenWaitUntil(() -> BabyGameTests.assertFollows(helper, baby, parent))
                .thenIdle(STAY_TICKS)
                .thenSucceed();
    }

    /**
     * It has no parent. The nearest animal is a Dilophosaurus, and the second Velociraptor is
     * farther away than the one that walks off. It leaves the 8 blocks round its hatch place.
     */
    public static void aLabHatchlingFollowsTheNearestAdultOfItsSpecies(GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        BabyGameTests.still(helper, EntityInit.DILOPHOSAURUS.get(), 1, BabyGameTests.at(4.5, 15.5));
        BabyGameTests.still(helper, type, 1, BabyGameTests.at(4.5, 2.5));
        Dinosaur nearest = BabyGameTests.still(helper, type, 1, BabyGameTests.at(9.5, 12.5));
        Dinosaur hatchling = onlyFollows(helper, type, 0, 4.5, 12.5);
        LabHatchling.onHatch(hatchling);
        double startX = hatchling.getX();
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteFor(TWELVE_BLOCKS_TICKS, () -> BabyGameTests.stepEast(nearest))
                .thenExecuteAfter(
                        ARRIVE_TICKS,
                        () -> {
                            BabyGameTests.assertDistance(helper, hatchling, nearest, 2, 4);
                            BabyGameTests.assertWalked(helper, hatchling, startX, 10);
                        })
                .thenSucceed();
    }

    /** One adult stands behind a wall and then 5 blocks above it; it follows it from the floor. */
    public static void aYoungTakesNoAdultBehindAWallOrFiveBlocksAbove(GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        BlockPos ring = new BlockPos(11, BabyGameTests.FLOOR_Y, 12);
        BabyGameTests.placeRing(helper, ring, Blocks.STONE);
        Dinosaur adult = BabyGameTests.still(helper, type, 1, BabyGameTests.at(11.5, 12.5));
        Dinosaur young = onlyFollows(helper, type, 0.3, 4.5, 12.5);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteFor(
                        STAY_TICKS, () -> BabyGameTests.assertDoesNotFollow(helper, young, adult))
                .thenExecute(() -> {
                    BabyGameTests.placeRing(helper, ring, Blocks.AIR);
                    adult.setPos(adult.position().add(0, 5, 0));
                })
                .thenExecuteFor(
                        STAY_TICKS, () -> BabyGameTests.assertDoesNotFollow(helper, young, adult))
                .thenExecute(() -> adult.setPos(adult.position().add(0, -5, 0)))
                .thenWaitUntil(() -> BabyGameTests.assertFollows(helper, young, adult))
                .thenSucceed();
    }

    /** Its walk ends, and it is still of the herd. When the herd comes back, it follows again. */
    public static void aYoungTwentyBlocksBehindIsStillAYoungOfTheHerd(GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        EntityType<? extends Dinosaur> type = EntityInit.TRICERATOPS.get();
        List<Dinosaur> adults = pairOf(helper, type, 10.5, 12.5);
        DinoGroup herd = GroupManager.groupOf(adults.getFirst());
        Dinosaur young = onlyFollows(helper, type, 0.4, 5.5, 12.5);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LOOK_TICKS,
                        () -> {
                            assertIsOfHerd(helper, young, herd);
                            move(adults, FAR_BLOCKS);
                        })
                .thenIdle(BabyGameTests.SETTLE_TICKS)
                .thenExecuteFor(
                        STAY_TICKS,
                        () -> {
                            helper.assertFalse(
                                    followsOneOf(young, adults), "it walks farther than 16 blocks");
                            assertIsOfHerd(helper, young, herd);
                        })
                .thenExecute(() -> move(adults, 4 - FAR_BLOCKS))
                .thenWaitUntil(() ->
                        helper.assertTrue(followsOneOf(young, adults), "it does not follow again"))
                .thenSucceed();
    }

    /** Another adult takes the place of one that is out of reach, and then dies. */
    public static void aYoungLeavesItsHerdWithItsAdult(GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        EntityType<? extends Dinosaur> type = EntityInit.TRICERATOPS.get();
        List<Dinosaur> adults = pairOf(helper, type, 10.5, 12.5);
        DinoGroup herd = GroupManager.groupOf(adults.getFirst());
        Dinosaur young = onlyFollows(helper, type, 0.4, 5.5, 12.5);
        Dinosaur[] loner = new Dinosaur[1];
        helper.startSequence()
                .thenExecuteAfter(
                        LOOK_TICKS,
                        () -> {
                            assertIsOfHerd(helper, young, herd);
                            move(adults, FAR_BLOCKS);
                            loner[0] =
                                    BabyGameTests.still(
                                            helper, type, 1, BabyGameTests.at(12.5, 12.5));
                        })
                .thenWaitUntil(() -> BabyGameTests.assertFollows(helper, young, loner[0]))
                .thenExecute(() -> {
                    helper.assertTrue(
                            HerdYoung.herdOf(young) == null, "it is of the herd that it left");
                    loner[0].discard();
                    move(adults, -FAR_BLOCKS);
                })
                .thenExecuteAfter(
                        LOOK_TICKS,
                        () -> {
                            assertIsOfHerd(helper, young, herd);
                            adults.forEach(Dinosaur::discard);
                            helper.assertTrue(
                                    HerdYoung.herdOf(young) == null, "it is of a herd of the dead");
                        })
                .thenSucceed();
    }

    /**
     * The adult that a young follows goes to the Nether, and later the young does. Each comes back
     * at once: a place in the herd or a bond that the trip did not end would still be there. The
     * young has no AI at the trips, so it takes no adult in between.
     */
    public static void anAnimalThatGoesToAnotherDimensionLeavesItsHerdAndItsBond(
            GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        EntityType<? extends Dinosaur> type = EntityInit.TRICERATOPS.get();
        List<Dinosaur> adults = pairOf(helper, type, 13.5, 12.5);
        DinoGroup herd = GroupManager.groupOf(adults.getFirst());
        Dinosaur young = onlyFollows(helper, type, 0.4, 8.5, 12.5);
        helper.startSequence()
                .thenWaitUntil(() -> assertIsOfHerd(helper, young, herd))
                .thenExecute(() -> {
                    young.setNoAi(true);
                    Dinosaur away = goTo(helper, adults.getFirst(), Level.NETHER);
                    helper.assertValueEqual(herd.size(), 1, "herd size after the trip");
                    Dinosaur back = goTo(helper, away, helper.getLevel().dimension());
                    helper.assertFalse(back.hasGroup(), "it came back into its herd");
                    join(helper, List.of(back));
                    helper.assertTrue(
                            GroupManager.groupOf(back) == herd, "the test made no herd again");
                    helper.assertTrue(
                            HerdYoung.herdOf(young) == null, "the bond is there after the trip");
                    young.setNoAi(false);
                })
                .thenWaitUntil(() -> assertIsOfHerd(helper, young, herd))
                .thenExecute(() -> {
                    young.setNoAi(true);
                    Dinosaur away = goTo(helper, young, Level.NETHER);
                    helper.assertTrue(HerdYoung.herdOf(away) == null, "it took its bond along");
                    Dinosaur back = goTo(helper, away, helper.getLevel().dimension());
                    helper.assertTrue(
                            HerdYoung.herdOf(back) == null, "its bond is there after the trip");
                    helper.assertValueEqual(herd.size(), 2, "herd size after the second trip");
                })
                .thenSucceed();
    }

    /** Takes an animal to the same place in a dimension, as a portal does. */
    private static Dinosaur goTo(
            GameTestHelper helper, Dinosaur animal, ResourceKey<Level> dimension) {
        ServerLevel level = helper.getLevel().getServer().getLevel(dimension);
        helper.assertTrue(level != null, "the server has no " + dimension.identifier());
        Entity arrived =
                animal.teleport(
                        new TeleportTransition(
                                level,
                                animal.position(),
                                Vec3.ZERO,
                                animal.getYRot(),
                                animal.getXRot(),
                                TeleportTransition.DO_NOTHING));
        helper.assertTrue(arrived instanceof Dinosaur, "it did not arrive");
        return (Dinosaur) arrived;
    }

    /** A member of 0.6 gets a growth of 0.4: it goes out of the herd and follows an adult. */
    public static void aMemberThatFallsToHalfLeavesTheHerdAndFollowsAnAdult(GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        EntityType<? extends Dinosaur> type = EntityInit.TRICERATOPS.get();
        List<Dinosaur> adults = pairOf(helper, type, 13.5, 12.5);
        DinoGroup herd = GroupManager.groupOf(adults.getFirst());
        Dinosaur young = BabyGameTests.still(helper, type, 0.6, BabyGameTests.at(4.5, 12.5));
        BabyGameTests.stopStrolls(young);
        join(helper, List.of(young));
        helper.assertTrue(GroupManager.groupOf(young) == herd, "the test made no herd of three");
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        BabyGameTests.SETTLE_TICKS,
                        () -> {
                            young.setGrowthFraction(0.4);
                            young.setNoAi(false);
                        })
                .thenWaitUntil(
                        () -> helper.assertTrue(followsOneOf(young, adults), "it follows no adult"))
                .thenExecute(() -> {
                    helper.assertFalse(young.hasGroup(), "it is still a member");
                    helper.assertValueEqual(herd.size(), 2, "herd size");
                    assertIsOfHerd(helper, young, herd);
                })
                .thenSucceed();
    }

    // The set-up.

    /** An animal that lives and goes nowhere but to the adult that it follows. */
    private static Dinosaur onlyFollows(
            GameTestHelper helper,
            EntityType<? extends Dinosaur> type,
            double fraction,
            double x,
            double z) {
        Dinosaur animal = BabyGameTests.awake(helper, type, fraction, BabyGameTests.at(x, z));
        BabyGameTests.stopStrolls(animal);
        return animal;
    }

    /** Two adults 3 blocks apart that are one herd. */
    private static List<Dinosaur> pairOf(
            GameTestHelper helper, EntityType<? extends Dinosaur> type, double x, double z) {
        return pairAt(helper, type, BabyGameTests.at(x, z));
    }

    /** A herd so far above the arena that it does not join a herd there. */
    private static List<Dinosaur> pairHighAbove(
            GameTestHelper helper, EntityType<? extends Dinosaur> type) {
        return pairAt(helper, type, BabyGameTests.at(12.5, 12.5).add(0, OUT_OF_JOIN_REACH, 0));
    }

    private static List<Dinosaur> pairAt(
            GameTestHelper helper, EntityType<? extends Dinosaur> type, Vec3 at) {
        List<Dinosaur> pair =
                List.of(
                        BabyGameTests.still(helper, type, 1, at),
                        BabyGameTests.still(helper, type, 1, at.add(0, 0, 3)));
        join(helper, pair);
        helper.assertTrue(HerdGameTests.herdOf(pair) != null, "the two are no herd");
        return pair;
    }

    /** Runs the join step of each animal once, now. */
    private static void join(GameTestHelper helper, List<Dinosaur> animals) {
        ServerLevel level = helper.getLevel();
        for (Dinosaur animal : animals) {
            new JoinGroup<Dinosaur>().tryStart(level, animal, level.getGameTime());
        }
    }

    /** Puts the animals that many blocks farther east. */
    private static void move(List<Dinosaur> animals, double blocks) {
        for (Dinosaur animal : animals) {
            animal.setPos(animal.position().add(blocks, 0, 0));
        }
    }

    private static void assertIsOfHerd(GameTestHelper helper, Dinosaur young, DinoGroup herd) {
        helper.assertTrue(
                HerdYoung.herdOf(young) == herd, young + " is no young of the herd of its adult");
        helper.assertFalse(young.hasGroup(), young + " is a member of a herd");
    }
}
