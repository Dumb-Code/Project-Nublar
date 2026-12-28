package net.dumbcode.projectnublar.gametest;

import static net.dumbcode.projectnublar.gametest.ReverseScene.BARRIER_X;
import static net.dumbcode.projectnublar.gametest.ReverseScene.FACED;
import static net.dumbcode.projectnublar.gametest.ReverseScene.FACED_SIDE;
import static net.dumbcode.projectnublar.gametest.ReverseScene.FLOOR_Y;
import static net.dumbcode.projectnublar.gametest.ReverseScene.MIDDLE_Z;
import static net.dumbcode.projectnublar.gametest.ReverseScene.ROW;
import static net.dumbcode.projectnublar.gametest.ReverseScene.WEST;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.api.dinosaur.WaterMotion.Mode;
import net.dumbcode.projectnublar.block.entity.DinosaurFeederBlockEntity;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.LabHatchling;
import net.dumbcode.projectnublar.entity.dinosaur.ReverseLimits;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.BodyFit;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.HerdMoveControl;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.JoinGroup;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.MoveOperation;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.ReverseMove;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.ReverseMove.Trigger;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;

/**
 * GameTests of the walk backward (F2.1, D753). Run a test with {@code /test run
 * projectnublar:<name>}, where the name is the method name in lower case.
 *
 * <p>In each test the animal looks to lower x, with its food in front of it, so it backs to higher
 * x. The tests of a meal run the animal's own brain. In the others it has no behaviours, and the
 * test asks for the reverse.
 */
public final class ReverseGameTests {
    /** An adult Triceratops walks 1.4 blocks per second, and backs at a third of it. */
    private static final double LONGEST_STEP = 1.4 / 20 / 3 + 0.01;

    /** The limits of {@code movement.reverse}, at their defaults. */
    private static final int MAX_TICKS = 60;

    private static final int COOLDOWN_TICKS = 100;

    /** The most that an animal goes on while it brakes, with some room, in blocks. */
    private static final double BRAKING_BLOCKS = 0.2;

    private static final int WALL_HEIGHT = 4;

    /** The time after a meal in which an old walk would bring the animal back to its food. */
    private static final int AFTER_MEAL_TICKS = 40;

    /** A hungry animal waits 40 ticks for its next bite. Then its walk to the food is over. */
    private static final int NO_FOOD_TICKS = 45;

    private static final double TOLERANCE = 1.0E-3;

    private ReverseGameTests() {
        throw new AssertionError("No ReverseGameTests instances");
    }

    // The meal and the drink, with the animal's own brain.

    /**
     * It walks to the feeder and eats. After its meal it stands there for a while, and then it
     * finds its way out of the pen.
     */
    public static void aTriceratopsLeavingAFeederInAFourWidePenWalksOff(GameTestHelper helper) {
        ReverseScene scene = new ReverseScene(helper);
        for (int z : new int[] {ROW - 2, ROW + 3}) {
            scene.fill(
                    new BlockPos(FACED.getX(), FLOOR_Y, z),
                    new BlockPos(20, FLOOR_Y + WALL_HEIGHT, z),
                    Blocks.STONE.defaultBlockState());
        }
        Dinosaur animal = scene.eater(EntityInit.TRICERATOPS.get(), 5);
        Vec3 spawn = animal.position();
        ReverseWatch watch = scene.watch(animal);
        Vec3[] food = new Vec3[1];
        helper.startSequence()
                .thenWaitUntil(() -> assertHasEaten(helper, animal))
                .thenExecute(() -> {
                    food[0] = animal.position();
                    double walked = food[0].distanceTo(spawn);
                    helper.assertTrue(walked > 2, "it walked only " + walked + " blocks");
                })
                .thenExecuteFor(AFTER_MEAL_TICKS, () -> assertNeverBacked(helper, watch))
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                animal.position().distanceTo(food[0]) > 2, "it does not walk off"))
                .thenExecute(() -> {
                    helper.assertTrue(
                            watch.longestStep <= LONGEST_STEP,
                            "one step was " + watch.longestStep + " blocks");
                    scene.end();
                })
                .thenSucceed();
    }

    /** The wall touches the back of the animal. */
    public static void withAWallBehindItItDoesNotBack(GameTestHelper helper) {
        ReverseScene scene = new ReverseScene(helper);
        Dinosaur animal = scene.walker(EntityInit.TRICERATOPS.get(), 0, 1);
        placeBeforeWall(scene, animal);
        ReverseWatch watch = scene.watch(animal);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> helper.assertFalse(starts(animal), "it backs into the wall"))
                .thenExecuteFor(20, () -> assertNeverBacked(helper, watch))
                .thenExecute(scene::end)
                .thenSucceed();
    }

    /** It drinks from a block of water in the ground before it, and stands dry. */
    public static void aTriceratopsLeavingItsWaterDoesNotBack(GameTestHelper helper) {
        ReverseScene scene = new ReverseScene(helper);
        BlockPos water = FACED.below();
        scene.set(water.below(), Blocks.STONE.defaultBlockState());
        scene.set(water, Blocks.WATER.defaultBlockState());
        Dinosaur animal = scene.awake(EntityInit.TRICERATOPS.get(), 0.3);
        makeThirsty(animal);
        BrainUtil.setMemory(
                animal, MemoryModuleTypeInit.HAS_FOUND_WATER.get(), helper.absolutePos(water));
        ReverseWatch watch = scene.watch(animal);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(animal.isDrinking(), "it does not drink"))
                .thenWaitUntil(() -> helper.assertFalse(animal.isDrinking(), "it drinks on"))
                .thenExecute(() ->
                        helper.assertTrue(DinoNeedsUtils.isThirstFull(animal), "it is thirsty"))
                .thenExecuteFor(
                        AFTER_MEAL_TICKS,
                        () -> {
                            assertNeverBacked(helper, watch);
                            watch.assertMealWalkIsOver(helper);
                        })
                .thenExecute(scene::end)
                .thenSucceed();
    }

    /**
     * It makes no room backward, and the time until its next reverse does not begin. Its walk to
     * the food is over: it goes to a new place, or stands.
     */
    public static void anAnimalThatLeavesFoodOnTheGroundDoesNotGoBackToIt(GameTestHelper helper) {
        ReverseScene scene = new ReverseScene(helper);
        Dinosaur animal = scene.awake(EntityInit.TRICERATOPS.get(), 0.3);
        showFood(scene, animal, 64);
        ReverseWatch watch = scene.watch(animal);
        helper.startSequence()
                .thenWaitUntil(() -> assertHasEaten(helper, animal))
                .thenIdle(1)
                .thenExecuteFor(
                        AFTER_MEAL_TICKS,
                        () -> {
                            assertNeverBacked(helper, watch);
                            watch.assertMealWalkIsOver(helper);
                        })
                .thenExecute(scene::end)
                .thenSucceed();
    }

    /**
     * With a wall at its back no reverse starts. An animal that keeps its old walk target stands at
     * the food: each walk of its own waits for the end of that one.
     */
    public static void anAnimalThatCannotBackWalksOffFromFoodOnTheGround(GameTestHelper helper) {
        ReverseScene scene = new ReverseScene(helper);
        Dinosaur animal = scene.awake(EntityInit.TRICERATOPS.get(), 0);
        placeBeforeWall(scene, animal);
        showFood(scene, animal, 64);
        ReverseWatch watch = scene.watch(animal);
        Vec3 start = animal.position();
        helper.startSequence()
                .thenWaitUntil(() -> assertHasEaten(helper, animal))
                .thenExecuteAfter(
                        1,
                        () -> {
                            assertNeverBacked(helper, watch);
                            watch.assertMealWalkIsOver(helper);
                        })
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                animal.position().distanceTo(start) > 1, "it stands at its food"))
                .thenExecute(scene::end)
                .thenSucceed();
    }

    /**
     * It stands in a ford, a little behind the middle of the block at its feet, and drinks there.
     * It cannot get clear of the water around it.
     */
    public static void aWadingAnimalDoesNotBackFromTheWaterAtItsFeet(GameTestHelper helper) {
        ReverseScene scene = new ReverseScene(helper);
        scene.pond(1);
        Dinosaur animal = scene.awake(EntityInit.TRICERATOPS.get(), 0);
        scene.place(animal, BARRIER_X + 2.9, FLOOR_Y - 1);
        makeThirsty(animal);
        ReverseWatch watch = scene.watch(animal);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(animal.isDrinking(), "it does not drink"))
                .thenExecute(() ->
                        helper.assertValueEqual(animal.waterMode(), Mode.WADE, "the water mode"))
                .thenWaitUntil(() -> {
                    helper.assertFalse(animal.isDrinking(), "it drinks on");
                    helper.assertTrue(DinoNeedsUtils.isThirstFull(animal), "it is thirsty");
                })
                .thenExecuteFor(20, () -> assertNeverBacked(helper, watch))
                .thenExecute(scene::end)
                .thenSucceed();
    }

    /**
     * One meal takes an item with each bite. The animal leaves only when it has had enough, and it
     * takes no stroll before that. It never backs, also not after the last bite.
     */
    public static void anAnimalDoesNotBackBetweenTwoBitesOfAStack(GameTestHelper helper) {
        ReverseScene scene = new ReverseScene(helper);
        Dinosaur animal = scene.awake(EntityInit.TRICERATOPS.get(), 0.3);
        ItemEntity food = showFood(scene, animal, 64);
        Vec3 start = animal.position();
        ReverseWatch watch = scene.watch(animal);
        helper.onEachTick(() ->
                helper.assertFalse(
                        animal.isAlive()
                                && animal.position().distanceTo(start) > BRAKING_BLOCKS
                                && DinoNeedsUtils.isHungry(animal),
                        "it leaves before it has had enough"));
        helper.startSequence()
                .thenWaitUntil(() -> assertHasEaten(helper, animal))
                .thenExecuteFor(AFTER_MEAL_TICKS, () -> assertNeverBacked(helper, watch))
                .thenExecute(() -> {
                    helper.assertTrue(food.getItem().getCount() < 63, "it had one bite only");
                    scene.end();
                })
                .thenSucceed();
    }

    /** The first item is gone after one bite. The animal is still hungry and goes to the next. */
    public static void aHungryAnimalDoesNotBackBetweenTwoItems(GameTestHelper helper) {
        ReverseScene scene = new ReverseScene(helper);
        Dinosaur animal = scene.awake(EntityInit.TRICERATOPS.get(), 0.3);
        ItemEntity first = scene.food(FACED, 1);
        ItemEntity second = scene.food(FACED.south(), 1);
        scene.makeHungry(animal);
        BrainUtil.setMemory(animal, MemoryModuleType.NEAREST_VISIBLE_WANTED_ITEM, first);
        ReverseWatch watch = scene.watch(animal);
        helper.onEachTick(() -> {
            if (animal.isAlive()) {
                assertNeverBacked(helper, watch);
            }
        });
        helper.startSequence()
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                first.getItem().isEmpty() && second.getItem().isEmpty(),
                                "it did not eat both"))
                .thenExecuteAfter(
                        20,
                        () -> {
                            helper.assertTrue(DinoNeedsUtils.isHungry(animal), "it had enough");
                            scene.end();
                        })
                .thenSucceed();
    }

    /** It waits a moment for its next bite. Then its walk is over, and it looks for more food. */
    public static void aHungryAnimalDoesNotStayWhereItsFoodWas(GameTestHelper helper) {
        ReverseScene scene = new ReverseScene(helper);
        Dinosaur animal = scene.awake(EntityInit.TRICERATOPS.get(), 0.3);
        ItemEntity food = showFood(scene, animal, 1);
        ReverseWatch watch = scene.watch(animal);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(food.getItem().isEmpty(), "it did not eat"))
                .thenWaitUntil(() -> helper.assertFalse(animal.isEating(), "it eats on"))
                .thenExecuteAfter(
                        NO_FOOD_TICKS,
                        () -> {
                            helper.assertTrue(DinoNeedsUtils.isHungry(animal), "it had enough");
                            assertNeverBacked(helper, watch);
                            watch.assertMealWalkIsOver(helper);
                            scene.end();
                        })
                .thenSucceed();
    }

    /** The meal goes on with the next slot when one is empty. */
    public static void anAnimalDoesNotBackBetweenTwoSlotsOfAFeeder(GameTestHelper helper) {
        ReverseScene scene = new ReverseScene(helper);
        Dinosaur animal = scene.eater(EntityInit.TRICERATOPS.get(), 0.3);
        DinosaurFeederBlockEntity feeder =
                helper.getBlockEntity(FACED, DinosaurFeederBlockEntity.class);
        feeder.setItem(0, new ItemStack(Items.WHEAT));
        feeder.setItem(1, new ItemStack(Items.WHEAT, 64));
        ReverseWatch watch = scene.watch(animal);
        helper.onEachTick(() ->
                helper.assertFalse(
                        animal.isAlive() && watch.isOn && DinoNeedsUtils.isHungry(animal),
                        "it backs before it has had enough"));
        helper.startSequence()
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                feeder.getItem(1).getCount() < 64, "it had one bite only"))
                .thenExecute(scene::end)
                .thenSucceed();
    }

    /**
     * Four Triceratops of one herd eat from one feeder at the same time, one on each side, and a
     * Gallimimus waits half a block behind one of them. Each backs when its meal is over. None
     * backs into another one, no reverse lasts, and each of the four finds a way out.
     */
    public static void aHerdAtOneFeederBacksIntoNobody(GameTestHelper helper) {
        ReverseScene scene = new ReverseScene(helper);
        BlockPos feeder = new BlockPos(ROW, FLOOR_Y, ROW);
        scene.feeder(feeder);
        List<Dinosaur> herd = new ArrayList<>();
        for (Direction side : Direction.Plane.HORIZONTAL) {
            Dinosaur animal =
                    GrowthGameTests.spawn(helper, EntityInit.TRICERATOPS.get(), feeder, 1);
            Vec3 at = Vec3.atBottomCenterOf(feeder).relative(side, 1.5);
            scene.place(animal, at, side.getOpposite().toYRot());
            animal.setNoAi(false);
            scene.add(animal);
            herd.add(animal);
        }
        Dinosaur first = herd.getFirst();
        Direction away = Direction.fromYRot(first.getYRot()).getOpposite();
        // Another species: the herd would take one of its own that never moves as its leader.
        Dinosaur next = GrowthGameTests.spawn(helper, EntityInit.GALLIMIMUS.get(), feeder, 1);
        scene.add(next);
        Vec3 behind = LandPathGameTests.relative(helper, first).relative(away, first.getBbWidth());
        scene.place(next, behind.relative(away, 0.5), away.getOpposite().toYRot());

        List<Dinosaur> all = new ArrayList<>(herd);
        all.add(next);
        List<ReverseWatch> watches = new ArrayList<>();
        for (Dinosaur animal : herd) {
            new JoinGroup<Dinosaur>()
                    .tryStart(helper.getLevel(), animal, helper.getLevel().getGameTime());
            helper.assertTrue(animal.hasGroup(), "it has no herd");
            scene.makeHungry(animal);
            scene.showFeeder(animal, feeder);
            watches.add(scene.watch(animal));
        }
        List<Dinosaur> atFood = new ArrayList<>(herd);
        helper.onEachTick(() -> {
            watches.forEach(watch -> watch.assertBacksIntoNobody(helper, all));
            atFood.removeIf(animal -> {
                boolean isDone = hasEaten(animal);
                if (isDone) {
                    helper.assertTrue(
                            ReverseMove.tryStart(
                                    animal, Trigger.TIGHT_TURN, helper.absolutePos(feeder)),
                            "the reverse does not start");
                }
                return isDone;
            });
        });
        helper.startSequence()
                .thenWaitUntil(() -> watches.forEach(watch -> assertBackedOnce(helper, watch)))
                .thenExecute(() -> herd.forEach(animal -> assertFindsWayOut(helper, animal)))
                .thenExecute(scene::end)
                .thenSucceed();
    }

    // The end of a reverse.

    /**
     * From 1.2 blocks before the feeder: the time ends a longer way of a Triceratops. It is clear
     * at two blocks, and brakes a little farther.
     */
    public static void inTheOpenItBacksUntilItsFrontIsTwoBlocksFromTheFeeder(
            GameTestHelper helper) {
        ReverseScene scene = new ReverseScene(helper);
        scene.feeder(FACED);
        Dinosaur animal = scene.walker(EntityInit.TRICERATOPS.get(), 1.2, 1);
        backs(
                scene,
                animal,
                () -> scene.leaveFood(animal),
                watch -> {
                    helper.assertValueEqual(
                            ReverseLimits.current().clearBlocks(), 2.0, "the default");
                    assertClear(helper, watch);
                });
    }

    /**
     * With no block that it leaves, the reverse ends with its time: 60 ticks at 1.4 / 60 blocks per
     * tick, less the speeding up and the braking, are 1.1 blocks. The braking is part of the 60.
     */
    public static void aReverseWithNoOtherEndTakesSixtyTicks(GameTestHelper helper) {
        ReverseScene scene = new ReverseScene(helper);
        Dinosaur animal = scene.walker(EntityInit.TRICERATOPS.get(), 0, 1);
        backs(
                scene,
                animal,
                () -> scene.start(animal),
                watch -> {
                    helper.assertValueEqual(watch.ticks, MAX_TICKS, "the ticks of the reverse");
                    double backed = watch.backed();
                    helper.assertTrue(
                            backed > 1.0 && backed < 1.2, "it backed " + backed + " blocks");
                    helper.assertValueEqual(
                            operation(animal), MoveOperation.NONE, "the operation at the end");
                });
    }

    /**
     * After a meal the head can have turned the body away from the way of the last walk. The animal
     * backs in line with its body, which does not turn back meanwhile.
     */
    public static void aTurnedBodyBacksInItsOwnLineAndDoesNotTurn(GameTestHelper helper) {
        ReverseScene scene = new ReverseScene(helper);
        Dinosaur animal = scene.walker(EntityInit.TRICERATOPS.get(), 0, 1);
        float yaw = WEST + 30;
        helper.onEachTick(() ->
                helper.assertTrue(
                        !isReversing(animal) || Math.abs(animal.yBodyRot - yaw) < 1,
                        "its body turned to " + animal.yBodyRot));
        backs(
                scene,
                animal,
                () -> {
                    animal.setYBodyRot(yaw);
                    animal.setYHeadRot(yaw);
                    scene.start(animal);
                },
                watch -> {
                    Vec3 way = watch.end.subtract(watch.start).normalize();
                    double inLine = -way.dot(Vec3.directionFromRotation(0, yaw));
                    helper.assertTrue(inLine > 0.999, "it backed at an angle of its body");
                });
    }

    /** It stands 4 blocks up on a platform, with the edge one block behind its body. */
    public static void aReverseOneBlockFromARimEndsWithEveryFootprintColumnOnGround(
            GameTestHelper helper) {
        ReverseScene scene = new ReverseScene(helper);
        int up = 4;
        scene.platform(BARRIER_X - 1, up);
        Dinosaur animal = scene.walker(EntityInit.TRICERATOPS.get(), 0, 1);
        scene.place(animal, BARRIER_X - 1 - animal.getBbWidth() / 2.0, FLOOR_Y + up);
        ReverseWatch watch = scene.watch(animal);
        helper.startSequence()
                .thenExecuteAfter(LandPathGameTests.STAND_TICKS, () -> scene.start(animal))
                .thenWaitUntil(() -> assertBackedOnce(helper, watch))
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            helper.assertTrue(
                                    BodyFit.fullSupport(helper.getLevel(), animal.getBoundingBox()),
                                    "a column of its footprint is over the edge");
                            assertStopsShortly(helper, animal);
                            scene.end();
                        })
                .thenSucceed();
    }

    /**
     * The ground behind the animal is one block lower. It goes down, and stands there: a body that
     * only moves level stays in the air.
     */
    public static void itBacksDownAOneBlockStepAndStandsBelow(GameTestHelper helper) {
        ReverseScene scene = new ReverseScene(helper);
        int edgeX = 11;
        scene.platform(edgeX - 1, 1);
        Dinosaur animal = scene.walker(EntityInit.VELOCIRAPTOR.get(), 0, 1);
        scene.place(animal, edgeX - animal.getBbWidth() / 2.0, FLOOR_Y + 1);
        backs(
                scene,
                animal,
                () -> scene.start(animal),
                watch -> {
                    double backed = watch.backed();
                    helper.assertTrue(backed > 1.5, "it backed only " + backed + " blocks");
                    double feet = LandPathGameTests.relative(helper, animal).y;
                    helper.assertTrue(
                            Math.abs(feet - FLOOR_Y) < TOLERANCE, "its feet are at " + feet);
                });
    }

    /** As {@link #itBacksDownAOneBlockStepAndStandsBelow}, but the ground below is magma. */
    public static void aStepDownOntoMagmaBehindItStopsTheReverse(GameTestHelper helper) {
        ReverseScene scene = new ReverseScene(helper);
        int edgeX = 11;
        scene.platform(edgeX - 1, 1);
        scene.fill(
                new BlockPos(edgeX, FLOOR_Y - 1, ROW - 3),
                new BlockPos(edgeX + 6, FLOOR_Y - 1, ROW + 3),
                Blocks.MAGMA_BLOCK.defaultBlockState());
        Dinosaur animal = scene.walker(EntityInit.VELOCIRAPTOR.get(), 0, 1);
        scene.place(animal, edgeX - 0.4 - animal.getBbWidth() / 2.0, FLOOR_Y + 1);
        ReverseWatch watch = scene.watch(animal);
        helper.startSequence()
                .thenExecuteAfter(LandPathGameTests.STAND_TICKS, () -> scene.start(animal))
                .thenWaitUntil(() -> assertBackedOnce(helper, watch))
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            double feet = LandPathGameTests.relative(helper, animal).y;
                            helper.assertTrue(
                                    Math.abs(feet - FLOOR_Y - 1) < TOLERANCE,
                                    "it went down, its feet are at " + feet);
                            scene.end();
                        })
                .thenSucceed();
    }

    /** A reverse goes down a step, and not up one. */
    public static void aStairUpBehindItStopsTheReverse(GameTestHelper helper) {
        BlockState stair =
                Blocks.STONE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST);
        stopsBefore(helper, scene -> scene.fillBarrier(FLOOR_Y, stair));
    }

    /** The cell of a fence belongs to the fence, although its posts and rails are thinner. */
    public static void aFenceBehindItStopsTheReverse(GameTestHelper helper) {
        stopsBefore(
                helper, scene -> scene.fillBarrier(FLOOR_Y, Blocks.OAK_FENCE.defaultBlockState()));
    }

    /** As with the fence of oak: the animal does not touch the wires. */
    public static void anElectricFenceBehindItStopsTheReverse(GameTestHelper helper) {
        stopsBefore(helper, ReverseScene::placeElectricFence);
    }

    /** Fire has no shape that stops a body. */
    public static void fireBehindItStopsTheReverse(GameTestHelper helper) {
        stopsBefore(
                helper,
                scene -> {
                    scene.fillBarrier(FLOOR_Y - 1, Blocks.NETHERRACK.defaultBlockState());
                    scene.fillBarrier(FLOOR_Y, Blocks.FIRE.defaultBlockState());
                });
    }

    /** The barrier fills the column {@link #BARRIER_X}, 0.4 blocks behind the body. */
    private static void stopsBefore(GameTestHelper helper, Consumer<ReverseScene> barrier) {
        ReverseScene scene = new ReverseScene(helper);
        barrier.accept(scene);
        Dinosaur animal = scene.walker(EntityInit.TRICERATOPS.get(), 0, 1);
        scene.place(animal, BARRIER_X - 0.4 - animal.getBbWidth() / 2.0, FLOOR_Y);
        ReverseWatch watch = scene.watch(animal);
        helper.onEachTick(() ->
                helper.assertTrue(
                        !animal.isAlive() || freeBehind(helper, animal) >= 0,
                        "it is in the cell of the barrier"));
        helper.startSequence()
                .thenExecuteAfter(LandPathGameTests.STAND_TICKS, () -> scene.start(animal))
                .thenWaitUntil(() -> assertBackedOnce(helper, watch))
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            assertStopsShortly(helper, animal);
                            scene.end();
                        })
                .thenSucceed();
    }

    /**
     * An adult does not back into a pond of 3 blocks, and a hatchling not into one of 1 block, in
     * which it would swim. The adult wades there, so it goes in.
     */
    public static void deepWaterBehindGivesNoReverse(GameTestHelper helper) {
        ReverseScene scene = new ReverseScene(helper);
        EntityType<? extends Dinosaur> type = EntityInit.TRICERATOPS.get();
        scene.pond(3);
        Dinosaur adult = scene.walker(type, 0, 1);
        scene.place(adult, BARRIER_X - adult.getBbWidth() / 2.0 - TOLERANCE, FLOOR_Y);
        ReverseWatch watch = scene.watch(adult);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            helper.assertFalse(starts(adult), "the adult backs into deep water");
                            scene.pond(1);
                            Dinosaur hatchling = scene.walker(type, 0, 0);
                            scene.place(
                                    hatchling,
                                    BARRIER_X - hatchling.getBbWidth() / 2.0 - TOLERANCE,
                                    FLOOR_Y);
                            helper.assertFalse(
                                    starts(hatchling), "the hatchling backs into deep water");
                            hatchling.discard();
                            helper.assertTrue(starts(adult), "the adult does not back into a ford");
                        })
                .thenWaitUntil(() -> assertBackedOnce(helper, watch))
                .thenExecute(() -> {
                    helper.assertTrue(
                            watch.backed() > 0.9, "it backed " + watch.backed() + " blocks");
                    scene.end();
                })
                .thenSucceed();
    }

    /** A walk that is planned while the animal backs waits for the reverse and then goes on. */
    public static void aWalkThatBeginsInTheReverseGoesOnAfterIt(GameTestHelper helper) {
        ReverseScene scene = new ReverseScene(helper);
        Dinosaur animal = scene.walker(EntityInit.VELOCIRAPTOR.get(), 0.3, 1);
        BlockPos goal = new BlockPos(BARRIER_X, FLOOR_Y, ROW + 6);
        ReverseWatch watch = scene.watch(animal);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            scene.leaveFood(animal);
                            LandPathGameTests.findPath(helper, animal, goal);
                        })
                .thenWaitUntil(() -> assertBackedOnce(helper, watch))
                .thenWaitUntil(() -> {
                    Vec3 place = LandPathGameTests.relative(helper, animal);
                    helper.assertTrue(
                            place.closerThan(Vec3.atBottomCenterOf(goal), 1.5),
                            "it does not walk to its goal");
                })
                .thenExecute(scene::end)
                .thenSucceed();
    }

    // Other animals.

    /** The threat stands 6 blocks behind it: first the mob that hurt it, then its target. */
    public static void aGallimimusWithItsThreatBehindNeverBacks(GameTestHelper helper) {
        ReverseScene scene = new ReverseScene(helper);
        Dinosaur animal = scene.walker(EntityInit.GALLIMIMUS.get(), 0.3, 1);
        Mob threat = scene.threat(FACED_SIDE + 6);
        ReverseWatch watch = scene.watch(animal);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS, () -> animal.setLastHurtByMob(threat))
                .thenExecuteFor(
                        20, () -> helper.assertFalse(starts(animal), "it backs to its attacker"))
                .thenExecute(() -> {
                    animal.setLastHurtByMob(null);
                    BrainUtil.setTargetOfEntity(animal, threat);
                })
                .thenExecuteFor(
                        20, () -> helper.assertFalse(starts(animal), "it backs to its target"))
                .thenExecute(() -> {
                    helper.assertValueEqual(watch.starts, 0, "the reverses with a threat behind");
                    scene.put(threat, FACED_SIDE - 6);
                    helper.assertTrue(starts(animal), "a threat in front of it stops it");
                    scene.end();
                })
                .thenSucceed();
    }

    /** The threat hurts it after 20 ticks of the reverse. */
    public static void aThreatThatAppearsBehindStopsTheReverseWithinOneTick(GameTestHelper helper) {
        ReverseScene scene = new ReverseScene(helper);
        Dinosaur animal = scene.walker(EntityInit.TRICERATOPS.get(), 0, 1);
        Mob threat = scene.threat(FACED_SIDE + 8);
        ReverseWatch watch = scene.watch(animal);
        Vec3[] seen = new Vec3[1];
        helper.startSequence()
                .thenExecuteAfter(LandPathGameTests.STAND_TICKS, () -> scene.start(animal))
                .thenExecuteAfter(
                        20,
                        () -> {
                            helper.assertTrue(
                                    watch.isOn && watch.backed() > 0.2, "it does not back");
                            animal.setLastHurtByMob(threat);
                            seen[0] = animal.position();
                        })
                .thenExecuteAfter(
                        1, () -> helper.assertFalse(isReversing(animal), "it backs to its threat"))
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            double farther = animal.getX() - seen[0].x;
                            helper.assertTrue(farther < 0.01, "it went " + farther + " blocks on");
                            scene.end();
                        })
                .thenSucceed();
    }

    /** A calf behind its parent is in the way: the parent stops before it and never covers it. */
    public static void aCalfBehindItStopsTheReverse(GameTestHelper helper) {
        ReverseScene scene = new ReverseScene(helper);
        EntityType<? extends Dinosaur> type = EntityInit.TRICERATOPS.get();
        Dinosaur parent = scene.walker(type, 0, 1);
        Dinosaur calf = GrowthGameTests.spawn(helper, type, FACED, 0);
        scene.add(calf);
        double back = FACED_SIDE + parent.getBbWidth();
        scene.place(calf, back + 0.4 + calf.getBbWidth() / 2.0, FLOOR_Y);
        helper.onEachTick(() ->
                helper.assertFalse(
                        parent.isAlive()
                                && parent.getBoundingBox().intersects(calf.getBoundingBox()),
                        "the parent stands on its calf"));
        backs(
                scene,
                parent,
                () -> scene.start(parent),
                watch -> {
                    double backed = watch.backed();
                    helper.assertTrue(
                            backed > 0.35 && backed <= 0.4 + TOLERANCE,
                            "it backed " + backed + " blocks");
                });
    }

    /**
     * The ground behind the raptor is one block lower, and a hatchling stands there. It is below
     * the box of the raptor, but the raptor would go down onto it. Neither has a behaviour, so the
     * test needs no {@link ReverseScene}, which sets the clock.
     */
    public static void aHatchlingAtTheFootOfAStepStopsTheReverse(GameTestHelper helper) {
        int edgeX = 11;
        BlockPos.betweenClosed(
                        new BlockPos(edgeX - 4, FLOOR_Y, ROW - 1),
                        new BlockPos(edgeX - 1, FLOOR_Y, ROW + 1))
                .forEach(pos -> helper.setBlock(pos, Blocks.STONE));
        Dinosaur raptor =
                LandPathGameTests.walker(helper, EntityInit.VELOCIRAPTOR.get(), FACED.above(), 1);
        double startX = edgeX - raptor.getBbWidth() / 2.0;
        Vec3 start = helper.absoluteVec(new Vec3(startX, FLOOR_Y + 1, MIDDLE_Z));
        raptor.snapTo(start.x, start.y, start.z, WEST, 0F);
        raptor.setYBodyRot(WEST);
        raptor.setYHeadRot(WEST);
        BlockPos foot = new BlockPos(edgeX, FLOOR_Y, ROW);
        Dinosaur hatchling = GrowthGameTests.spawn(helper, EntityInit.TRICERATOPS.get(), foot, 0);
        helper.assertTrue(
                hatchling.bodyBox().height() < 1, "the hatchling is higher than the step");
        ReverseWatch watch = new ReverseWatch(raptor);
        helper.onEachTick(watch::tick);
        helper.onEachTick(() ->
                helper.assertFalse(
                        raptor.getBoundingBox().intersects(hatchling.getBoundingBox()),
                        "the raptor stands on the hatchling"));
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> helper.assertTrue(starts(raptor), "the reverse does not start"))
                .thenWaitUntil(() -> assertBackedOnce(helper, watch))
                .thenExecute(() -> {
                    double feet = LandPathGameTests.relative(helper, raptor).y;
                    helper.assertTrue(
                            Math.abs(feet - (FLOOR_Y + 1)) < TOLERANCE, "its feet are at " + feet);
                })
                .thenSucceed();
    }

    /**
     * The animal stands at a slant, and the other one at its flank, where the box of the first one
     * comes to although it is far from straight behind. One of them can be pushed, one not.
     */
    public static void aBodyAtTheRearFlankStopsASlantedReverse(GameTestHelper helper) {
        ReverseScene scene = new ReverseScene(helper);
        EntityType<? extends Dinosaur> type = EntityInit.TRICERATOPS.get();
        List<Dinosaur> backing = new ArrayList<>();
        List<Dinosaur> others = new ArrayList<>();
        List<Vec3> places = new ArrayList<>();
        double gap = 0.1;
        for (boolean canBePushed : new boolean[] {false, true}) {
            Dinosaur animal = scene.walker(type, 0, 1);
            Dinosaur other = scene.walker(type, 0, 1);
            other.setNoAi(!canBePushed);
            Vec3 at = new Vec3(canBePushed ? 17 : 7, FLOOR_Y, MIDDLE_Z);
            double width = animal.getBbWidth();
            scene.place(animal, at, WEST / 2);
            scene.place(other, at.add(-width / 2, 0, -width - gap), WEST);
            backing.add(animal);
            others.add(other);
            places.add(other.position());
        }
        List<ReverseWatch> watches = backing.stream().map(scene::watch).toList();
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS, () -> backing.forEach(scene::start))
                .thenWaitUntil(() -> watches.forEach(watch -> assertBackedOnce(helper, watch)))
                .thenExecuteFor(
                        5,
                        () -> {
                            for (int i = 0; i < others.size(); i++) {
                                AABB box = backing.get(i).getBoundingBox();
                                AABB other = others.get(i).getBoundingBox();
                                helper.assertFalse(box.intersects(other), "it is in the other one");
                                double pushed = others.get(i).position().distanceTo(places.get(i));
                                helper.assertTrue(
                                        pushed < TOLERANCE, "it pushed it " + pushed + " blocks");
                            }
                        })
                .thenExecute(scene::end)
                .thenSucceed();
    }

    /** A boat is solid, but no living body. The wall behind it holds it, so nothing pushes it. */
    public static void aBoatBehindItStopsTheReverse(GameTestHelper helper) {
        ReverseScene scene = new ReverseScene(helper);
        Dinosaur animal = scene.walker(EntityInit.TRICERATOPS.get(), 0, 1);
        Entity boat = helper.spawn(EntityTypes.OAK_BOAT, FACED);
        scene.add(boat);
        scene.fillBarrier(FLOOR_Y, Blocks.STONE.defaultBlockState());
        double front = BARRIER_X - boat.getBbWidth();
        boat.setPos(helper.absoluteVec(new Vec3((front + BARRIER_X) / 2, FLOOR_Y, MIDDLE_Z)));
        scene.place(animal, front - 0.4 - animal.getBbWidth() / 2.0, FLOOR_Y);
        long[] startTime = {0};
        backs(
                scene,
                animal,
                () -> {
                    startTime[0] = helper.getLevel().getGameTime();
                    scene.start(animal);
                },
                watch -> {
                    long took = watch.endTime - startTime[0];
                    helper.assertTrue(took < MAX_TICKS / 2, "it pushed for " + took + " ticks");
                });
    }

    /** A herd mate at each side, a little behind, whose box is in its box, does not hold it. */
    public static void aNeighbourOnEachSideDoesNotStopTheReverse(GameTestHelper helper) {
        ReverseScene scene = new ReverseScene(helper);
        EntityType<? extends Dinosaur> type = EntityInit.TRICERATOPS.get();
        Dinosaur animal = scene.walker(type, 1.2, 1);
        double middle = FACED_SIDE + 1.2 + animal.getBbWidth() / 2.0;
        double beside = animal.getBbWidth() - 0.05;
        for (int side : new int[] {-1, 1}) {
            Dinosaur neighbour = GrowthGameTests.spawn(helper, type, FACED, 1);
            scene.add(neighbour);
            scene.place(neighbour, new Vec3(middle + 0.1, FLOOR_Y, MIDDLE_Z + side * beside), WEST);
        }
        backs(scene, animal, () -> scene.leaveFood(animal), watch -> assertClear(helper, watch));
    }

    // The rules of the operation.

    /** The animal asks in each tick. The time counts from the end of the first reverse. */
    public static void noSecondReverseWithin100Ticks(GameTestHelper helper) {
        ReverseScene scene = new ReverseScene(helper);
        Dinosaur animal = scene.walker(EntityInit.TRICERATOPS.get(), 0, 1);
        ReverseWatch watch = scene.watch(animal);
        helper.startSequence()
                .thenExecuteAfter(LandPathGameTests.STAND_TICKS, () -> scene.start(animal))
                .thenWaitUntil(() -> assertBackedOnce(helper, watch))
                .thenWaitUntil(() -> helper.assertTrue(starts(animal), "no second reverse"))
                .thenExecute(() -> {
                    long wait = helper.getLevel().getGameTime() - watch.endTime;
                    helper.assertValueEqual(
                            wait, (long) COOLDOWN_TICKS, "the ticks to the second reverse");
                    scene.end();
                })
                .thenSucceed();
    }

    /** The test environment sets {@code movement.reverse.max_blocks} to 0. */
    public static void maxBlocksZeroTurnsItOff(GameTestHelper helper) {
        ReverseScene scene = new ReverseScene(helper);
        Dinosaur animal = scene.walker(EntityInit.TRICERATOPS.get(), 0.3, 1);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            helper.assertFalse(starts(animal), "it backs with a limit of 0");
                            scene.end();
                        })
                .thenSucceed();
    }

    /** One write at the start and one at the end. A refused reverse writes nothing. */
    public static void theFlagIsWrittenTwicePerReverse(GameTestHelper helper) {
        ReverseScene scene = new ReverseScene(helper);
        Dinosaur raptor = scene.walker(EntityInit.VELOCIRAPTOR.get(), 0.3, 1);
        List<Boolean> writes = new ArrayList<>();
        // The edge listens on a client. Here it tells each write of the server.
        raptor.reverseEdge().endPairing();
        raptor.reverseEdge().listen(writes::add);
        ReverseWatch watch = scene.watch(raptor);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            scene.start(raptor);
                            helper.assertValueEqual(writes, List.of(true), "the writes so far");
                        })
                .thenWaitUntil(() -> assertBackedOnce(helper, watch))
                .thenExecuteFor(
                        20,
                        () -> {
                            helper.assertFalse(starts(raptor), "a reverse in the cooldown");
                            helper.assertValueEqual(
                                    writes, List.of(true, false), "the writes in all");
                        })
                .thenExecute(scene::end)
                .thenSucceed();
    }

    /** The move control of a dead animal does not tick, so nothing else ends its reverse. */
    public static void theReverseEndsWhenTheAnimalDies(GameTestHelper helper) {
        ReverseScene scene = new ReverseScene(helper);
        Dinosaur animal = scene.walker(EntityInit.TRICERATOPS.get(), 0, 1);
        helper.startSequence()
                .thenExecuteAfter(LandPathGameTests.STAND_TICKS, () -> scene.start(animal))
                .thenExecuteAfter(10, () -> animal.kill(helper.getLevel()))
                .thenExecuteAfter(
                        2,
                        () -> {
                            helper.assertTrue(animal.isDeadOrDying(), "it lives");
                            helper.assertFalse(isReversing(animal), "a dead animal backs");
                            helper.assertValueEqual(
                                    operation(animal), MoveOperation.NONE, "its operation");
                            scene.end();
                        })
                .thenSucceed();
    }

    /** The home of a lone lab hatchling goes 8 blocks round its hatch point. */
    public static void aLoneLabHatchlingDoesNotBackOutOfItsHome(GameTestHelper helper) {
        ReverseScene scene = new ReverseScene(helper);
        double home = 6.5;
        Dinosaur hatchling = scene.walker(EntityInit.TRICERATOPS.get(), 0, 0);
        scene.place(hatchling, home, FLOOR_Y);
        LabHatchling.onHatch(hatchling);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            helper.assertTrue(hatchling.isAlone(), "it is not alone");
                            scene.put(hatchling, home + 7.9999);
                            helper.assertFalse(starts(hatchling), "it backs out of its home");
                            hatchling.setAlone(false);
                            helper.assertTrue(starts(hatchling), "a free one does not back");
                            scene.end();
                        })
                .thenSucceed();
    }

    // Helpers.

    private static boolean hasEaten(Dinosaur animal) {
        return !DinoNeedsUtils.isHungry(animal) && !animal.isEating();
    }

    /** The animal is full, and the last round of its clip is over. */
    private static void assertHasEaten(GameTestHelper helper, Dinosaur animal) {
        helper.assertTrue(hasEaten(animal), "its meal is not over");
    }

    /** Starts a reverse, waits for its end, runs the check and takes the scene away. */
    private static void backs(
            ReverseScene scene, Dinosaur animal, Runnable start, Consumer<ReverseWatch> check) {
        ReverseWatch watch = scene.watch(animal);
        scene.helper
                .startSequence()
                .thenExecuteAfter(LandPathGameTests.STAND_TICKS, start)
                .thenWaitUntil(() -> assertBackedOnce(scene.helper, watch))
                .thenExecute(() -> {
                    check.accept(watch);
                    scene.end();
                })
                .thenSucceed();
    }

    private static boolean starts(Dinosaur animal) {
        return ReverseMove.tryStart(animal, Trigger.TIGHT_TURN, null);
    }

    private static MoveOperation operation(Dinosaur animal) {
        return ((HerdMoveControl) animal.getMoveControl()).moveOperation();
    }

    private static boolean isReversing(Dinosaur animal) {
        return animal.getEntityData().get(Dinosaur.REVERSING);
    }

    private static void assertBackedOnce(GameTestHelper helper, ReverseWatch watch) {
        helper.assertTrue(watch.starts > 0, "it did not back");
        helper.assertTrue(watch.ends > 0 && !watch.isOn, "it still backs");
    }

    /** A reverse that began and ended in the same tick shows only in the time of the next one. */
    private static void assertNeverBacked(GameTestHelper helper, ReverseWatch watch) {
        helper.assertValueEqual(watch.starts, 0, "the reverses");
        helper.assertTrue(watch.animal.isReverseReady(), "a reverse began and ended at once");
    }

    /** The front of the box has the free space of the config, and little more. */
    private static void assertClear(GameTestHelper helper, ReverseWatch watch) {
        double clear = ReverseLimits.current().clearBlocks();
        double before = gap(helper, watch.animal, watch.start);
        double after = gap(helper, watch.animal, watch.end);
        helper.assertTrue(
                before < clear && after >= clear && after < clear + BRAKING_BLOCKS,
                "it backed from " + before + " to " + after + " blocks");
    }

    /** The blocks between {@link #FACED} and the box of an animal at a place in the world. */
    private static double gap(GameTestHelper helper, Dinosaur animal, Vec3 at) {
        AABB block = new AABB(helper.absolutePos(FACED));
        return Math.sqrt(
                animal.getDimensions(animal.getPose()).makeBoundingBox(at).distanceToSqr(block));
    }

    private static void placeBeforeWall(ReverseScene scene, Dinosaur animal) {
        int wallX = 11;
        scene.fill(
                new BlockPos(wallX, FLOOR_Y, ROW - 5),
                new BlockPos(wallX, FLOOR_Y + WALL_HEIGHT, ROW + 5),
                Blocks.STONE.defaultBlockState());
        scene.place(animal, wallX - animal.getBbWidth() / 2.0 - TOLERANCE, FLOOR_Y);
    }

    /** Makes an animal hungry and shows it food at {@link ReverseScene#FACED}. */
    private static ItemEntity showFood(ReverseScene scene, Dinosaur animal, int count) {
        ItemEntity food = scene.food(FACED, count);
        scene.makeHungry(animal);
        BrainUtil.setMemory(animal, MemoryModuleType.NEAREST_VISIBLE_WANTED_ITEM, food);
        return food;
    }

    private static void makeThirsty(Dinosaur animal) {
        DinoNeedsUtils.setCurrentThirst(animal, DinoNeedsUtils.getMaxThirst(animal) / 2);
        BrainUtil.setMemory(animal, MemoryModuleTypeInit.IS_THIRSTY.get(), true);
    }

    private static void assertFindsWayOut(GameTestHelper helper, Dinosaur animal) {
        BlockPos corner = helper.absolutePos(new BlockPos(3, FLOOR_Y, 3));
        Path path = animal.getNavigation().createPath(corner, 0);
        helper.assertTrue(path != null && path.canReach(), "an animal is stuck at the feeder");
    }

    /** The blocks between the back of an animal and {@link #BARRIER_X}. */
    private static double freeBehind(GameTestHelper helper, Dinosaur animal) {
        return BARRIER_X
                - LandPathGameTests.relative(helper, animal).x
                - animal.getBbWidth() / 2.0
                + 1.0E-6;
    }

    private static void assertStopsShortly(GameTestHelper helper, Dinosaur animal) {
        double free = freeBehind(helper, animal);
        helper.assertTrue(free >= 0 && free < 0.05, "it stopped " + free + " blocks before it");
    }
}
