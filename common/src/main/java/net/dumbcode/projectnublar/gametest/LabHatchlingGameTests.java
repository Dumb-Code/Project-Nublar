package net.dumbcode.projectnublar.gametest;

import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.api.dinosaur.GrowthCurve;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.HerdYoung;
import net.dumbcode.projectnublar.entity.dinosaur.LabHatchling;
import net.dumbcode.projectnublar.entity.dinosaur.ai.FailedGoals;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.OrderProgress;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;

/**
 * GameTests of the home of a lab hatchling (F2.1): with no adult of its species near, it stays at
 * its hatch place and looks for food and water only there. Run a test with {@code /test run
 * projectnublar:<name>}, where the name is the method name in lower case.
 *
 * <p>The set-up and the environments are those of {@link BabyGameTests}.
 */
public final class LabHatchlingGameTests {
    /** Ticks in which a lab hatchling has looked for an adult at least one time. */
    private static final int CHECK_TICKS = 45;

    private static final double HOME_BLOCKS = 8.0;

    private static final String HATCH_POS_KEY = "hatch_pos";

    /** The middle of a pen 12 blocks from the home at x 4.5. */
    private static final BlockPos PEN_MIDDLE = new BlockPos(16, BabyGameTests.FLOOR_Y, 12);

    private LabHatchlingGameTests() {
        throw new AssertionError("No LabHatchlingGameTests instances");
    }

    /**
     * Hungry, with a full feeder 12 blocks away. The test sends it there again and again, as any
     * behaviour could: it goes to the edge and no farther.
     */
    public static void aLabHatchlingWithNoAdultStaysWithinEightBlocksOfItsHatchPoint(
            GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        BlockPos feeder = new BlockPos(16, BabyGameTests.FLOOR_Y, 12);
        PlacedBlocks food = new PlacedBlocks(helper).openFeeder(feeder, Items.BEEF);
        BlockPos beside = helper.absolutePos(feeder.west());
        Dinosaur hatchling =
                labHatchling(helper, EntityInit.VELOCIRAPTOR.get(), 0, BabyGameTests.at(4.5, 12.5));
        Vec3 home = hatchling.position();
        double[] farthest = new double[1];
        food.startSequence()
                .thenExecuteAfter(
                        BabyGameTests.SETTLE_TICKS, () -> BabyGameTests.makeHungry(hatchling))
                .thenExecuteFor(
                        BabyGameTests.LONG_STAY_TICKS,
                        () -> {
                            farthest[0] = assertAtHome(helper, hatchling, home, farthest[0]);
                            if (!BrainUtil.hasMemory(hatchling, MemoryModuleType.WALK_TARGET)) {
                                BrainUtil.setMemory(
                                        hatchling,
                                        MemoryModuleType.WALK_TARGET,
                                        new WalkTarget(beside, 1F, 0));
                            }
                        })
                .thenExecute(() ->
                        helper.assertTrue(
                                farthest[0] > 5, "it never walked to the feeder: " + farthest[0]))
                .thenSucceed();
    }

    /** One feeder is 4 blocks from it but outside its home, the other 10 blocks from it inside. */
    public static void aLabHatchlingEatsInsideItsHomeWhenANearerFeederIsOutside(
            GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        PlacedBlocks food =
                new PlacedBlocks(helper)
                        .openFeeder(new BlockPos(20, BabyGameTests.FLOOR_Y, 12), Items.BEEF);
        food.openFeeder(new BlockPos(5, BabyGameTests.FLOOR_Y, 12), Items.BEEF);
        Dinosaur hatchling = labHatchlingFiveBlocksFromHome(helper);
        food.startSequence()
                .thenExecuteAfter(
                        BabyGameTests.SETTLE_TICKS, () -> BabyGameTests.makeHungry(hatchling))
                .thenWaitUntil(() -> BabyGameTests.assertFed(helper, hatchling))
                .thenSucceed();
    }

    /** The same with two blocks of water. */
    public static void aLabHatchlingDrinksInsideItsHomeWhenNearerWaterIsOutside(
            GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        PlacedBlocks pool = new PlacedBlocks(helper).water(5, 12);
        pool.water(20, 12);
        Dinosaur hatchling = labHatchlingFiveBlocksFromHome(helper);
        pool.startSequence()
                .thenExecuteAfter(
                        BabyGameTests.SETTLE_TICKS, () -> BabyGameTests.makeThirsty(hatchling))
                .thenWaitUntil(() -> BabyGameTests.assertDrank(helper, hatchling))
                .thenSucceed();
    }

    /** Its home is at x 10.5 of the arena. */
    private static Dinosaur labHatchlingFiveBlocksFromHome(GameTestHelper helper) {
        Dinosaur hatchling =
                labHatchling(
                        helper, EntityInit.VELOCIRAPTOR.get(), 0, BabyGameTests.at(10.5, 12.5));
        hatchling.setPos(helper.absoluteVec(BabyGameTests.at(15.5, 12.5)));
        return hatchling;
    }

    /** The feeder stands 6 blocks away behind a wall, and the way round it goes 11 blocks out. */
    public static void aRouteThatLeavesTheEightBlocksStopsAtTheEdge(GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        for (int x = 1; x <= 21; x++) {
            for (int y = BabyGameTests.FLOOR_Y; y < BabyGameTests.FLOOR_Y + 3; y++) {
                helper.setBlock(new BlockPos(x, y, 9), Blocks.STONE);
            }
        }
        // Not straight behind the wall: vanilla's path search counts a way round a wall longer than
        // it is, 40 blocks for 25, and finds none above the follow range of 35.
        PlacedBlocks food =
                new PlacedBlocks(helper)
                        .openFeeder(new BlockPos(15, BabyGameTests.FLOOR_Y, 11), Items.BEEF);
        Dinosaur hatchling =
                labHatchling(helper, EntityInit.VELOCIRAPTOR.get(), 0, BabyGameTests.at(11.5, 6.5));
        BabyGameTests.stopStrolls(hatchling);
        Vec3 home = hatchling.position();
        double[] farthest = new double[1];
        int[] waits = new int[1];
        food.startSequence()
                .thenExecuteAfter(
                        BabyGameTests.SETTLE_TICKS, () -> BabyGameTests.makeHungry(hatchling))
                .thenExecuteFor(
                        BabyGameTests.LONG_STAY_TICKS,
                        () -> {
                            farthest[0] = assertAtHome(helper, hatchling, home, farthest[0]);
                            // At the edge its walk is over, and it does not wait for its time.
                            boolean isWaiting =
                                    hatchling.orderProgress().isRunning()
                                            && hatchling.getKnownSpeed().lengthSqr() == 0;
                            waits[0] = isWaiting ? waits[0] + 1 : 0;
                            helper.assertTrue(
                                    waits[0] < OrderProgress.OVERDUE_TICKS / 2,
                                    "it stands on its way for " + waits[0] + " ticks");
                        })
                .thenExecute(() ->
                        helper.assertTrue(
                                farthest[0] > 5, "it never walked along the wall: " + farthest[0]))
                .thenSucceed();
    }

    /** The hatch from a placed egg makes it alone, and so does a load, before any check. */
    public static void aLabHatchlingCountsAsAloneFromItsFirstTickAndAfterALoad(
            GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        ItemStack egg = new ItemStack(ItemInit.INCUBATED_EGG.get());
        DefaultBase.cleanGenome(type).saveTo(egg);
        Dinosaur hatchling = EggTestSupport.hatchEgg(helper, egg);
        helper.assertTrue(hatchling.isAlone(), "not alone at the hatch");
        Dinosaur[] loaded = new Dinosaur[1];
        helper.startSequence()
                .thenExecuteAfter(
                        BabyGameTests.SETTLE_TICKS,
                        () -> {
                            helper.assertTrue(
                                    hatchling.isAlone(), "not alone after its first tick");
                            CompoundTag saved = GrowthGameTests.save(helper, hatchling);
                            hatchling.discard();
                            loaded[0] = GrowthGameTests.load(helper, type, saved);
                        })
                .thenExecuteAfter(
                        BabyGameTests.SETTLE_TICKS,
                        () -> helper.assertTrue(loaded[0].isAlone(), "not alone after a load"))
                .thenSucceed();
    }

    /** An adult 2 blocks beside it that is not its parent: it goes the 12 blocks and eats. */
    public static void aLabHatchlingWithAnAdultOfItsSpeciesNearWalksToTheFeeder(
            GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        PlacedBlocks food =
                new PlacedBlocks(helper)
                        .openFeeder(new BlockPos(16, BabyGameTests.FLOOR_Y, 12), Items.BEEF);
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        BabyGameTests.still(helper, type, 1, BabyGameTests.at(4.5, 14.5));
        Dinosaur hatchling = labHatchling(helper, type, 0, BabyGameTests.at(4.5, 12.5));
        food.startSequence()
                .thenExecuteAfter(
                        CHECK_TICKS,
                        () -> {
                            helper.assertFalse(hatchling.isAlone(), "alone beside an adult");
                            BabyGameTests.makeHungry(hatchling);
                        })
                .thenWaitUntil(() -> BabyGameTests.assertFed(helper, hatchling))
                .thenSucceed();
    }

    /** The home ends in the growth pass in which the animal is more than half grown. */
    public static void aLabHatchlingPastTheYoungBandIsFreeAndNotAlone(GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        PlacedBlocks food =
                new PlacedBlocks(helper)
                        .openFeeder(new BlockPos(16, BabyGameTests.FLOOR_Y, 12), Items.BEEF);
        Dinosaur hatchling =
                labHatchling(
                        helper, EntityInit.VELOCIRAPTOR.get(), 0.4, BabyGameTests.at(4.5, 12.5));
        food.startSequence()
                .thenExecuteAfter(
                        BabyGameTests.SETTLE_TICKS,
                        () -> {
                            helper.assertTrue(hatchling.isAlone(), "not alone while it is young");

                            hatchling.setGrowthFraction(0.51);

                            helper.assertTrue(
                                    hatchling
                                            .saveContainer()
                                            .get(HATCH_POS_KEY, GlobalPos.CODEC)
                                            .isEmpty(),
                                    "the hatch place is still in the save");
                            helper.assertFalse(hatchling.isAlone(), "alone past the young band");
                            BabyGameTests.makeHungry(hatchling);
                        })
                .thenWaitUntil(() -> BabyGameTests.assertFed(helper, hatchling))
                .thenSucceed();
    }

    /** From 12 blocks out each block of its way home is nearer than the one before. */
    public static void aLabHatchlingPushedTwelveBlocksOutWalksBackInside(GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        Dinosaur hatchling =
                labHatchling(helper, EntityInit.VELOCIRAPTOR.get(), 0, BabyGameTests.at(4.5, 12.5));
        BabyGameTests.stopStrolls(hatchling);
        Vec3 home = hatchling.position();
        double[] nearest = {12};
        helper.startSequence()
                .thenExecuteAfter(
                        BabyGameTests.SETTLE_TICKS,
                        () -> {
                            // It faces home, so that no turn takes it to the side.
                            hatchling.snapTo(home.x + 12, home.y, home.z);
                            WalkScenes.turnTo(hatchling, 90F);
                        })
                .thenExecuteFor(
                        400,
                        () -> {
                            double distance = levelDistance(hatchling, home);
                            // Inside the 8 blocks it may walk as it likes.
                            double most = Math.max(nearest[0] + 0.05, HOME_BLOCKS);
                            helper.assertTrue(
                                    distance <= most,
                                    "it went from " + nearest[0] + " out to " + distance);
                            nearest[0] = Math.min(nearest[0], distance);
                        })
                .thenExecute(() ->
                        helper.assertTrue(
                                levelDistance(hatchling, home) <= HOME_BLOCKS,
                                "it is still " + levelDistance(hatchling, home) + " out"))
                .thenSucceed();
    }

    /**
     * A wall with two wings stands between it and its home, open on the far side only, so the way
     * home first leads away from it.
     */
    public static void aLabHatchlingBehindAWallWalksRoundItToItsHome(GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        placeWallWithWings(helper);
        Dinosaur hatchling =
                labHatchling(helper, EntityInit.VELOCIRAPTOR.get(), 0, BabyGameTests.at(4.5, 12.5));
        BabyGameTests.stopStrolls(hatchling);
        Vec3 home = hatchling.position();
        double[] farthest = new double[1];
        helper.startSequence()
                .thenExecuteAfter(
                        BabyGameTests.SETTLE_TICKS,
                        () -> hatchling.setPos(helper.absoluteVec(BabyGameTests.at(16.5, 12.5))))
                .thenWaitUntil(() -> {
                    double distance = levelDistance(hatchling, home);
                    farthest[0] = Math.max(farthest[0], distance);
                    helper.assertTrue(distance <= HOME_BLOCKS, "it is " + distance + " blocks out");
                })
                .thenExecute(() ->
                        helper.assertTrue(
                                farthest[0] > 13.5, "it did not go round the wall: " + farthest[0]))
                .thenSucceed();
    }

    /**
     * The same wall, but the animal is thirsty and there is water beside its hatch place: the walk
     * to the water takes the place of the walk home, and goes round the wall too.
     */
    public static void aThirstyLabHatchlingBehindAWallWalksRoundItToTheWater(
            GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        placeWallWithWings(helper);
        PlacedBlocks pool = new PlacedBlocks(helper).water(6, 12);
        Dinosaur hatchling =
                labHatchling(helper, EntityInit.VELOCIRAPTOR.get(), 0, BabyGameTests.at(4.5, 12.5));
        BabyGameTests.stopStrolls(hatchling);
        pool.startSequence()
                .thenExecuteAfter(
                        BabyGameTests.SETTLE_TICKS,
                        () -> {
                            hatchling.setPos(helper.absoluteVec(BabyGameTests.at(16.5, 12.5)));
                            BabyGameTests.makeThirsty(hatchling);
                        })
                .thenWaitUntil(() -> BabyGameTests.assertDrank(helper, hatchling))
                .thenSucceed();
    }

    /** In a closed pen outside its home it gives the way home up, and tries it again later. */
    public static void aLabHatchlingWithNoWayHomeTriesAgainLater(GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        PlacedBlocks pen = new PlacedBlocks(helper).fencePen(PEN_MIDDLE, 3);
        Dinosaur hatchling =
                labHatchling(helper, EntityInit.VELOCIRAPTOR.get(), 0, BabyGameTests.at(4.5, 12.5));
        BabyGameTests.stopStrolls(hatchling);
        BlockPos home = hatchling.blockPosition();
        pen.startSequence()
                .thenExecuteAfter(
                        BabyGameTests.SETTLE_TICKS,
                        () ->
                                hatchling.setPos(
                                        helper.absoluteVec(Vec3.atBottomCenterOf(PEN_MIDDLE))))
                .thenWaitUntil(
                        () -> helper.assertTrue(walksTo(hatchling, home), "it does not go home"))
                .thenWaitUntil(() ->
                        helper.assertValueEqual(
                                hatchling.orderProgress().answer(),
                                OrderProgress.Answer.NO_WAY,
                                "the answer to its way home"))
                .thenExecuteFor(
                        FailedGoals.KEEP_TICKS - 10,
                        () ->
                                helper.assertFalse(
                                        walksTo(hatchling, home), "it tries the way again"))
                .thenWaitUntil(
                        () -> helper.assertTrue(walksTo(hatchling, home), "it does not try again"))
                .thenSucceed();
    }

    /**
     * Its way home ends with "no way", and one tick later another walk begins in its pen. It still
     * knows that it has no way home. The test ends the order itself, in a tick with no growth pass
     * in the next one: such a pass reads the answer too.
     */
    public static void aLabHatchlingRemembersNoWayHomeThroughAnotherWalk(GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        PlacedBlocks pen = new PlacedBlocks(helper).fencePen(PEN_MIDDLE, 3);
        Dinosaur hatchling =
                labHatchling(helper, EntityInit.VELOCIRAPTOR.get(), 0, BabyGameTests.at(4.5, 12.5));
        BabyGameTests.stopStrolls(hatchling);
        BlockPos home = hatchling.blockPosition();
        pen.startSequence()
                .thenExecuteAfter(
                        BabyGameTests.SETTLE_TICKS,
                        () ->
                                hatchling.setPos(
                                        helper.absoluteVec(Vec3.atBottomCenterOf(PEN_MIDDLE))))
                .thenWaitUntil(() -> {
                    helper.assertTrue(walksTo(hatchling, home), "it does not go home");
                    helper.assertValueEqual(
                            hatchling.orderProgress().answer(),
                            OrderProgress.Answer.WALKING,
                            "the answer to its way home");
                    int nextTick = hatchling.tickCount + 1 + hatchling.getId();
                    helper.assertFalse(
                            nextTick % GrowthCurve.PASS_TICKS == 0, "a growth pass comes next");
                })
                .thenExecute(() -> {
                    hatchling.ownMoveControl().endOrderWithNoWay();
                    BrainUtil.clearMemory(hatchling, MemoryModuleType.WALK_TARGET);
                })
                .thenExecuteAfter(
                        1,
                        () -> {
                            WalkTarget other = new WalkTarget(helper.absolutePos(PEN_MIDDLE), 1, 0);
                            hatchling.ownMoveControl().beginOrder(other);
                            BrainUtil.setMemory(hatchling, MemoryModuleType.WALK_TARGET, other);
                        })
                .thenExecuteFor(
                        4 * CHECK_TICKS,
                        () ->
                                helper.assertFalse(
                                        walksTo(hatchling, home), "it tries the way again"))
                .thenSucceed();
    }

    private static boolean walksTo(Dinosaur animal, BlockPos place) {
        WalkTarget walk = BrainUtil.getMemory(animal, MemoryModuleType.WALK_TARGET);
        return walk != null && walk.getTarget().currentBlockPosition().equals(place);
    }

    /** The wall is open to the east only; the middle is at x 16.5. */
    private static void placeWallWithWings(GameTestHelper helper) {
        for (int y = BabyGameTests.FLOOR_Y; y < BabyGameTests.FLOOR_Y + 3; y++) {
            for (int z = 10; z <= 14; z++) {
                helper.setBlock(new BlockPos(14, y, z), Blocks.STONE);
            }
            for (int x = 15; x <= 18; x++) {
                helper.setBlock(new BlockPos(x, y, 10), Blocks.STONE);
                helper.setBlock(new BlockPos(x, y, 14), Blocks.STONE);
            }
        }
    }

    /**
     * As after a load: it follows an adult when its first growth pass runs. The adult then goes 20
     * blocks away. That alone does not end the bond of a young to its adult; the check of a lab
     * hatchling that finds no adult does.
     */
    public static void theFirstPassOfALabHatchlingKeepsItsAdult(GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        EntityType<? extends Dinosaur> type = EntityInit.TRICERATOPS.get();
        Dinosaur adult = BabyGameTests.still(helper, type, 1, BabyGameTests.at(9.5, 12.5));
        Dinosaur young = BabyGameTests.walker(helper, type, 0.4, BabyGameTests.at(13.5, 12.5));
        helper.startSequence()
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                HerdYoung.adultOf(young) == adult, "it did not take the adult"))
                .thenExecute(() -> {
                    // Its next growth pass is the first one that knows of a hatch place. With no AI
                    // the young cannot take its adult again when the pass ends the bond.
                    young.setNoAi(true);
                    LabHatchling.onHatch(young);
                    young.setAlone(false);
                })
                .thenExecuteFor(
                        CHECK_TICKS,
                        () ->
                                helper.assertTrue(
                                        HerdYoung.adultOf(young) == adult, "it lost its adult"))
                .thenExecute(() -> adult.setPos(adult.position().add(-20, 0, 0)))
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                HerdYoung.adultOf(young) == null,
                                "it has an adult, and none is near"))
                .thenSucceed();
    }

    /** A home in the Nether: here the animal is not alone, and it keeps the place. */
    public static void aLabHatchlingInAnotherDimensionIsNotAlone(GameTestHelper helper) {
        EntityType<? extends Dinosaur> type = EntityInit.TRICERATOPS.get();
        Dinosaur hatchling = BabyGameTests.still(helper, type, 0, BabyGameTests.at(5.5, 7.5));
        GlobalPos home = GlobalPos.of(Level.NETHER, hatchling.blockPosition());
        hatchling.saveContainer().put(HATCH_POS_KEY, GlobalPos.CODEC, home);
        CompoundTag saved = GrowthGameTests.save(helper, hatchling);
        hatchling.discard();
        Dinosaur loaded = GrowthGameTests.load(helper, type, saved);
        helper.startSequence()
                .thenIdle(BabyGameTests.SETTLE_TICKS)
                .thenExecuteFor(
                        CHECK_TICKS,
                        () -> helper.assertFalse(loaded.isAlone(), "alone in another dimension"))
                .thenExecute(() -> assertSavedHome(helper, loaded, home))
                .thenSucceed();
    }

    /** The block and its dimension are in the save and in the animal that loads from it. */
    public static void theHatchPointSurvivesSaveAndLoad(GameTestHelper helper) {
        EntityType<? extends Dinosaur> type = EntityInit.TRICERATOPS.get();
        Dinosaur hatchling = BabyGameTests.still(helper, type, 0, BabyGameTests.at(5.25, 7.75));
        LabHatchling.onHatch(hatchling);
        GlobalPos home =
                GlobalPos.of(
                        helper.getLevel().dimension(),
                        helper.absolutePos(new BlockPos(5, BabyGameTests.FLOOR_Y, 7)));

        CompoundTag saved = GrowthGameTests.save(helper, hatchling);
        hatchling.discard();
        // It loads in the middle of the arena, as if something had pushed it there.
        Dinosaur loaded = GrowthGameTests.load(helper, type, saved);

        helper.startSequence()
                .thenExecuteAfter(
                        BabyGameTests.SETTLE_TICKS, () -> assertSavedHome(helper, loaded, home))
                .thenSucceed();
    }

    private static void assertSavedHome(GameTestHelper helper, Dinosaur animal, GlobalPos home) {
        GlobalPos saved = animal.saveContainer().get(HATCH_POS_KEY, GlobalPos.CODEC).orElse(null);
        helper.assertTrue(home.equals(saved), "the hatch place is " + saved + ", not " + home);
    }

    // The set-up and the checks.

    private static Dinosaur labHatchling(
            GameTestHelper helper, EntityType<? extends Dinosaur> type, double fraction, Vec3 at) {
        Dinosaur animal = BabyGameTests.awake(helper, type, fraction, at);
        LabHatchling.onHatch(animal);
        return animal;
    }

    private static double levelDistance(Dinosaur animal, Vec3 home) {
        return animal.position().subtract(home).horizontalDistance();
    }

    /** Returns the larger of the distance now and the farthest before. */
    private static double assertAtHome(
            GameTestHelper helper, Dinosaur animal, Vec3 home, double farthest) {
        double distance = levelDistance(animal, home);
        helper.assertTrue(
                distance <= HOME_BLOCKS,
                "the lab hatchling is " + distance + " blocks from its hatch place");
        return Math.max(farthest, distance);
    }
}
