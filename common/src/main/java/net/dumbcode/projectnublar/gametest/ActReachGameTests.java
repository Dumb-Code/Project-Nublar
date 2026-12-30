package net.dumbcode.projectnublar.gametest;

import java.util.List;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.entity.DinosaurFeederBlockEntity;
import net.dumbcode.projectnublar.entity.dinosaur.ActReach;
import net.dumbcode.projectnublar.entity.dinosaur.CarcassEntity;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.task.Rest;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.OrderProgress;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * What an animal can do where it stands ({@link ActReach}): it eats and drinks what lies before its
 * mouth, with nothing between, and it lies down only after it has stopped. The animal is an adult
 * Velociraptor, which looks to the east.
 */
public final class ActReachGameTests {
    private static final int FLOOR_Y = BabyGameTests.FLOOR_Y;

    private static final BlockPos PLACE = new BlockPos(10, FLOOR_Y, 12);

    /** What stands between the animal and its goal. */
    private static final BlockPos BARRIER = PLACE.east();

    /** Right behind the barrier, and in the reach of each act. */
    private static final BlockPos BEHIND_BARRIER = PLACE.east(2);

    /** An animal that can act begins at once, so this is long enough to see that it does not. */
    private static final int NO_ACT_TICKS = 40;

    /** The first bite is still to come. */
    private static final int BEFORE_A_BITE_TICKS = 30;

    /**
     * An animal that eats would take a bite in this time, and one that turns round needs longer.
     */
    private static final int NO_BITE_TICKS = 80;

    /** The brain of the animal has seen a change of its food. */
    private static final int SETTLE_TICKS = 2;

    /** An animal drinks from water up to so far from its feet, in blocks. */
    private static final double DRINK_BLOCKS = Math.sqrt(5);

    /** A step before the edge of its reach, in blocks. */
    private static final double OUTSIDE_BLOCKS = 0.4;

    /** An animal that stands moves less than this, in blocks. */
    private static final double STANDING_BLOCKS = 0.05;

    /** More than the half angle of an act by the turn of a body in one tick, in degrees. */
    private static final double MOST_DEGREES = ActReach.HALF_ANGLE + 2;

    private static final float HALF_PERCENT = 50;

    /** The bar of a need of 50 percent after the animal ate or drank. */
    private static final float ACTED_SHARE = 0.51F;

    /** More than one piece of meat gives, and less than two (a guess). */
    private static final float ONE_PIECE_SHARE = 0.01F;

    /** A curve onto its food turns an animal less than once round. */
    private static final double FULL_TURN = 360;

    /** The middle of the field: no curve of a species leaves it from here. */
    private static final BlockPos FIELD_MIDDLE = new BlockPos(56, FLOOR_Y, 56);

    /** In the pen the animal stands so far beside its food. */
    private static final int PEN_BLOCKS_BESIDE_FOOD = 2;

    /** It gets a new path and leaves it in this time. A second ring takes hundreds of ticks. */
    private static final int SECOND_RING_TICKS = 20;

    /**
     * All places round the food in the pen take longer than this (196 to 205); a wait takes 100.
     */
    private static final int RING_TICKS = 150;

    /** No animal strolls in this time, longer than any test. */
    private static final int NO_STROLL_TICKS = 100_000;

    /** The body has not moved in so many ticks before an animal lies down. */
    private static final int STOPPED_TICKS = 3;

    private static final List<EntityType<? extends Dinosaur>> MEAT_EATERS =
            List.of(
                    EntityInit.VELOCIRAPTOR.get(),
                    EntityInit.DILOPHOSAURUS.get(),
                    EntityInit.TYRANNOSAURUS_REX.get());

    private static final List<EntityType<? extends Dinosaur>> PLANT_EATERS =
            List.of(
                    EntityInit.GALLIMIMUS.get(),
                    EntityInit.PARASAUROLOPHUS.get(),
                    EntityInit.TRICERATOPS.get(),
                    EntityInit.BRACHIOSAURUS.get());

    /** For them half of the smallest circle is wider than the reach of an act. */
    private static final List<EntityType<? extends Dinosaur>> LARGE_ONES =
            List.of(EntityInit.TYRANNOSAURUS_REX.get(), EntityInit.BRACHIOSAURUS.get());

    /** A pond or a wall goes on for so many blocks on both sides of the animal. */
    private static final int LINE_BLOCKS = 12;

    /** What an animal in a scene knows from its first tick. */
    private static final List<Goal> NEEDS = List.of(Goal.FOOD, Goal.WATER, Goal.FEEDER);

    private ActReachGameTests() {
        throw new AssertionError("No ActReachGameTests instances");
    }

    // What lies between.

    /** A wall between the animal and its food, its water and its feeder. */
    public static void behindAWall(GameTestHelper helper) {
        doesNotActBehind(helper, Blocks.STONE.defaultBlockState());
    }

    /** A closed gate in a fence, in the same three places. */
    public static void behindAClosedGate(GameTestHelper helper) {
        doesNotActBehind(helper, gate(false));
    }

    /** The same gate, but open: it eats and drinks through it from where it stands. */
    public static void throughAnOpenGate(GameTestHelper helper) {
        Scene scene = new Scene(helper);
        PlacedBlocks.Steps steps = scene.blocks.startSequence();
        for (Goal goal : NEEDS) {
            steps.thenExecute(
                            () -> {
                                scene.barrier(gate(true));
                                scene.start(goal, BEHIND_BARRIER);
                                scene.isHeld = true;
                            })
                    .thenWaitUntil(scene::assertHasActed)
                    .thenExecute(scene::end);
        }
        steps.thenSucceed();
    }

    private static void doesNotActBehind(GameTestHelper helper, BlockState barrier) {
        Scene scene = new Scene(helper);
        PlacedBlocks.Steps steps = scene.blocks.startSequence();
        for (Goal goal : NEEDS) {
            steps.thenExecute(
                            () -> {
                                scene.barrier(barrier);
                                scene.start(goal, BEHIND_BARRIER);
                                scene.isHeld = true;
                            })
                    .thenExecuteFor(NO_ACT_TICKS, scene::assertDoesNotAct)
                    .thenExecute(scene::end);
        }
        steps.thenSucceed();
    }

    private static BlockState gate(boolean isOpen) {
        return Blocks.OAK_FENCE_GATE
                .defaultBlockState()
                .setValue(FenceGateBlock.FACING, Direction.EAST)
                .setValue(FenceGateBlock.OPEN, isOpen);
    }

    /** What is low at the feet stops no mouth: a slab before food, and a lily pad on water. */
    public static void theMouthGoesOverASlabAndToWaterUnderALilyPad(GameTestHelper helper) {
        PlacedBlocks blocks = new PlacedBlocks(helper).stoneFloor();
        blocks.water(BEHIND_BARRIER.getX(), BEHIND_BARRIER.getZ());
        Dinosaur raptor = GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), PLACE, 1);
        WalkScenes.face(raptor, Direction.EAST.toYRot());
        Vec3 food = helper.absoluteVec(Vec3.atBottomCenterOf(BEHIND_BARRIER));
        Vec3 water = Vec3.atCenterOf(helper.absolutePos(BEHIND_BARRIER.below()));

        assertIsBeforeMouth(helper, raptor, food, true, "food");
        blocks.fill(BARRIER, BARRIER, Blocks.STONE_SLAB);
        assertIsBeforeMouth(helper, raptor, food, true, "food behind a slab");
        assertIsBeforeMouth(helper, raptor, water, true, "water behind a slab");
        blocks.fill(BARRIER, BARRIER, Blocks.AIR);
        blocks.fill(BEHIND_BARRIER, BEHIND_BARRIER, Blocks.LILY_PAD);
        assertIsBeforeMouth(helper, raptor, water, true, "water under a lily pad");
        blocks.fill(BEHIND_BARRIER, BEHIND_BARRIER, Blocks.STONE);
        assertIsBeforeMouth(helper, raptor, water, false, "water under a stone");
        raptor.discard();
        blocks.remove();
        helper.succeed();
    }

    private static void assertIsBeforeMouth(
            GameTestHelper helper, Dinosaur animal, Vec3 place, boolean isBefore, String what) {
        helper.assertValueEqual(
                ActReach.isBeforeMouth(animal, place, ActReach.HALF_ANGLE), isBefore, what);
    }

    // What is in reach.

    /** The meat lies 3 blocks away: the walk to an item went on until 2 blocks before it. */
    public static void whatTheHeadTouchesIsNotWalkedTo(GameTestHelper helper) {
        Scene scene = new Scene(helper);
        PlacedBlocks.Steps steps = scene.blocks.startSequence();
        for (Goal goal : NEEDS) {
            int blocksAway = goal == Goal.FOOD ? 3 : 2;
            steps.thenExecute(() -> scene.start(goal, PLACE.east(blocksAway)))
                    .thenWaitUntil(() -> {
                        scene.assertStands();
                        scene.assertHasActed();
                    })
                    .thenExecute(scene::end);
        }
        steps.thenSucceed();
    }

    /** It lies as near as before, but behind the animal. */
    public static void foodMovedAwayBetweenTheStartAndTheBiteFeedsNobody(GameTestHelper helper) {
        Scene scene = new Scene(helper);
        int[] eatTicks = new int[1];
        scene.blocks
                .startSequence()
                .thenExecute(() -> scene.start(Goal.FOOD, PLACE.east(2)))
                .thenWaitUntil(() -> {
                    eatTicks[0] += scene.animal.isEating() ? 1 : 0;
                    helper.assertTrue(eatTicks[0] >= BEFORE_A_BITE_TICKS, "it does not eat");
                })
                .thenExecute(() -> {
                    Vec3 behind = Vec3.atBottomCenterOf(PLACE.west(2));
                    scene.thing.setPos(helper.absoluteVec(behind));
                })
                .thenExecuteAfter(SETTLE_TICKS, scene::assertDoesNotAct)
                .thenExecuteFor(NO_BITE_TICKS, scene::assertDoesNotAct)
                .thenExecute(scene::end)
                .thenSucceed();
    }

    // The way back in.

    /** What it wants is in reach but beside it: it walks a curve and comes in facing it. */
    public static void besideIt(GameTestHelper helper) {
        comesInAgain(helper, PLACE.north(2));
    }

    /** The same with all that it wants behind it. */
    public static void behindIt(GameTestHelper helper) {
        comesInAgain(helper, PLACE.west(2));
    }

    /** The land ends at the water, and behind the food stands a wall, so half the ring is shut. */
    public static void besideItAtAPondAndBeforeAWall(GameTestHelper helper) {
        comesInAgainBeforeALine(helper, Direction.NORTH);
    }

    public static void behindItAtAPondAndBeforeAWall(GameTestHelper helper) {
        comesInAgainBeforeALine(helper, Direction.WEST);
    }

    private static void comesInAgainBeforeALine(GameTestHelper helper, Direction side) {
        Scene scene = new Scene(helper);
        GameTestSequence sequence = helper.startSequence();
        for (EntityType<? extends Dinosaur> type : LARGE_ONES) {
            for (Goal goal : List.of(Goal.WATER, Goal.FOOD)) {
                sequence.thenExecute(() -> scene.startBeforeALine(goal, type, side))
                        .thenWaitUntil(scene::assertHasActed)
                        .thenExecute(scene::assertWalkedOneCurve)
                        .thenExecute(scene::end);
            }
        }
        sequence.thenSucceed();
    }

    /**
     * Its food lies before a wall, a step out of its reach and 15 degrees beside its nose: so near
     * no curve leads to the food itself. It asked for the same path again and again.
     */
    public static void aStepOutsideItsReachItComesToItsFood(GameTestHelper helper) {
        Scene scene = new Scene(helper);
        GameTestSequence sequence = helper.startSequence();
        for (EntityType<? extends Dinosaur> type : LARGE_ONES) {
            sequence.thenExecute(() -> scene.startOutsideItsReach(type, 15))
                    .thenWaitUntil(scene::assertHasActed)
                    .thenExecute(scene::end);
        }
        sequence.thenSucceed();
    }

    /**
     * A hunter in a pen of its own length, with its prey behind it in reach: it has no room to turn
     * and lets the prey go. A path leads up to the prey, and that cleared the time of its failure
     * each time.
     */
    public static void aHunterThatCannotTurnToItsPreyLetsItGo(GameTestHelper helper) {
        Scene scene = new Scene(helper);
        BlockPos start = PLACE;
        BlockPos prey = start.west(2);
        for (int up = 0; up < 3; up++) {
            scene.blocks
                    .fill(prey.offset(-1, up, -1), start.offset(1, up, 1), Blocks.STONE)
                    .fill(prey.above(up), start.above(up), Blocks.AIR);
        }
        scene.start(Goal.PREY, prey);
        helper.startSequence()
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                scene.animal.tickCount > 1
                                        && BrainUtil.getTargetOfEntity(scene.animal) == null,
                                "it still wants its prey"))
                .thenExecute(() ->
                        helper.assertTrue(scene.share() <= HALF_PERCENT / 100, "it bit its prey"))
                .thenSucceed();
    }

    private static void comesInAgain(GameTestHelper helper, BlockPos place) {
        Scene scene = new Scene(helper);
        PlacedBlocks.Steps steps = scene.blocks.startSequence();
        for (Goal goal : Goal.values()) {
            steps.thenExecute(() -> scene.start(goal, place))
                    .thenWaitUntil(scene::assertHasActed)
                    .thenExecute(scene::assertWalkedOneCurve)
                    .thenExecute(scene::end);
        }
        steps.thenSucceed();
    }

    /** All seven species: the food lies inside the smallest circle of each. */
    public static void anActOneAndAHalfBlocksBesideItIsReachedWithNoCircle(GameTestHelper helper) {
        Scene scene = new Scene(helper);
        GameTestSequence sequence = helper.startSequence();
        for (EntityType<? extends Dinosaur> type : MEAT_EATERS) {
            eatsBesideItself(sequence, scene, type, Items.BEEF);
        }
        for (EntityType<? extends Dinosaur> type : PLANT_EATERS) {
            eatsBesideItself(sequence, scene, type, Items.WHEAT);
        }
        sequence.thenSucceed();
    }

    private static void eatsBesideItself(
            GameTestSequence sequence,
            Scene scene,
            EntityType<? extends Dinosaur> type,
            Item food) {
        Vec3 middle = Vec3.atBottomCenterOf(FIELD_MIDDLE);
        sequence.thenExecute(
                        () -> scene.startWithFood(type, food, FIELD_MIDDLE, middle.add(0, 0, -1.5)))
                .thenWaitUntil(scene::assertHasActed)
                .thenExecute(scene::assertWalkedOneCurve)
                .thenExecute(scene::end);
    }

    /**
     * The longest curve of all: a Brachiosaurus walks almost once round to the food beside it.
     * Three times something is in its way for a tick. It uses no try for that, and it goes on.
     */
    public static void aMomentInItsWayCostsALongCurveNothing(GameTestHelper helper) {
        Scene scene = new Scene(helper);
        Vec3 food = Vec3.atBottomCenterOf(FIELD_MIDDLE).add(0, 0, -1.5);
        Vec3[] place = new Vec3[1];
        float[] yaw = new float[1];
        int[] fewestTries = {OrderProgress.TRIES};
        helper.onEachTick(() -> {
            Dinosaur animal = scene.animal;
            if (animal == null || animal.isRemoved()) {
                return;
            }
            if (animal.orderProgress().isRunning()) {
                fewestTries[0] = Math.min(fewestTries[0], animal.orderProgress().triesLeft());
            }
            int ticks = animal.tickCount;
            if (ticks == 150 || ticks == 300 || ticks == 450) {
                animal.setPos(place[0]);
                WalkScenes.face(animal, yaw[0]);
                // The next step of the watch would begin where the animal is no more.
                scene.watch = null;
            }
            place[0] = animal.position();
            yaw[0] = animal.getYRot();
        });
        helper.startSequence()
                .thenExecute(() ->
                        scene.startWithFood(
                                EntityInit.BRACHIOSAURUS.get(), Items.WHEAT, FIELD_MIDDLE, food))
                .thenWaitUntil(scene::assertHasActed)
                .thenExecute(() -> {
                    helper.assertTrue(
                            scene.animal.tickCount > 450,
                            "it needed only " + scene.animal.tickCount + " ticks");
                    helper.assertValueEqual(
                            fewestTries[0], OrderProgress.TRIES, "the tries that it kept");
                    scene.assertWalkedOneCurve();
                    scene.end();
                })
                .thenSucceed();
    }

    /**
     * A Tyrannosaurus stands at its feeder in a pen with walls and looks away from it, and no curve
     * leads to a place from which it can eat. It tries the poses round its food once. A new path
     * would end at the same place, so it steps aside right after it.
     */
    public static void withNoWayRoundItsFoodItStepsAsideNext(GameTestHelper helper) {
        Scene scene = new Scene(helper);
        int[] triesLeft = {OrderProgress.TRIES};
        int[] newPathTicks = new int[1];
        helper.onEachTick(() -> {
            if (scene.animal != null && scene.animal.orderProgress().isRunning()) {
                triesLeft[0] = scene.animal.orderProgress().triesLeft();
                newPathTicks[0] += triesLeft[0] == OrderProgress.TRIES - 1 ? 1 : 0;
            }
        });
        helper.startSequence()
                .thenExecute(() -> scene.startInPen(EntityInit.TYRANNOSAURUS_REX.get(), 4))
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                triesLeft[0] < OrderProgress.TRIES - 1, "it does not step aside"))
                .thenExecute(() -> {
                    helper.assertTrue(
                            newPathTicks[0] <= SECOND_RING_TICKS,
                            "it stood at its food for " + newPathTicks[0] + " ticks more");
                    scene.end();
                })
                .thenSucceed();
    }

    /**
     * The same with a mate that rests at the feeder. The animal looks for a place and does not wait
     * for that one, so it takes the time that all the places need.
     */
    public static void withAMateAtItsFoodItTriesAllPlacesRoundIt(GameTestHelper helper) {
        Scene scene = new Scene(helper);
        int[] ringTicks = new int[1];
        helper.onEachTick(() -> {
            if (scene.animal != null && scene.animal.orderProgress().isRunning()) {
                boolean isFirstRing =
                        scene.animal.orderProgress().triesLeft() == OrderProgress.TRIES;
                ringTicks[0] += isFirstRing ? 1 : 0;
            }
        });
        helper.startSequence()
                .thenExecute(() -> {
                    scene.startInPen(EntityInit.BRACHIOSAURUS.get(), 6);
                    Dinosaur mate =
                            LandPathGameTests.walker(
                                    helper, EntityInit.GALLIMIMUS.get(), FIELD_MIDDLE, 1);
                    Vec3 place = Vec3.atBottomCenterOf(FIELD_MIDDLE).add(0, 0, -4);
                    mate.setPos(helper.absoluteVec(place));
                })
                .thenWaitUntil(() -> {
                    OrderProgress order = scene.animal.orderProgress();
                    helper.assertTrue(
                            order.isRunning() && order.triesLeft() < OrderProgress.TRIES,
                            "it still tries its places");
                })
                .thenExecute(() -> {
                    helper.assertTrue(
                            ringTicks[0] > RING_TICKS,
                            "it tried its places for only " + ringTicks[0] + " ticks");
                    scene.end();
                })
                .thenSucceed();
    }

    /** Two needs, each in reach: neither takes the walk of the other. */
    public static void withWaterOnOneSideAndAFeederOnTheOtherItGetsBoth(GameTestHelper helper) {
        Scene scene = new Scene(helper);
        scene.blocks
                .startSequence()
                .thenExecute(() -> {
                    scene.hasTwoGoals = true;
                    scene.start(Goal.FEEDER, PLACE.south(2));
                    scene.blocks.water(PLACE.getX(), PLACE.north(2).getZ());
                    scene.know(MemoryModuleTypeInit.HAS_FOUND_WATER.get(), PLACE.north(2).below());
                })
                .thenWaitUntil(() -> {
                    scene.assertHasActed();
                    helper.assertTrue(scene.shareOf(Goal.WATER) > ACTED_SHARE, "it does not drink");
                })
                .thenExecute(scene::end)
                .thenSucceed();
    }

    /**
     * Two poses at the feeder are equally near, one ahead and one behind. A hair to each side makes
     * each of them the first one that it tries.
     */
    public static void withAFeederOnOneSideAndACarcassOnTheOtherItEats(GameTestHelper helper) {
        Scene scene = new Scene(helper);
        PlacedBlocks.Steps steps = scene.blocks.startSequence();
        for (double hair : new double[] {-0.01, 0.01}) {
            steps.thenExecute(
                            () -> {
                                scene.hasTwoGoals = true;
                                CarcassEntity carcass =
                                        CarcassChoiceGameTests.carcassAt(helper, PLACE.north(2));
                                scene.start(Goal.FEEDER, PLACE.south(2));
                                scene.animal.setPos(scene.animal.position().add(hair, 0, 0));
                                scene.thing = carcass;
                            })
                    .thenWaitUntil(scene::assertHasActed)
                    .thenExecute(scene::end);
        }
        steps.thenSucceed();
    }

    /** Something shoves it past its feeder: it comes in again by one curve and eats on. */
    public static void aPushDuringItsMealCostsNoMeal(GameTestHelper helper) {
        Scene scene = new Scene(helper);
        float[] share = new float[1];
        scene.blocks
                .startSequence()
                .thenExecute(() -> scene.start(Goal.FEEDER, PLACE.east(2)))
                .thenWaitUntil(scene::assertHasActed)
                .thenExecute(() -> {
                    share[0] = scene.share();
                    scene.animal.setPos(
                            helper.absoluteVec(Vec3.atBottomCenterOf(PLACE.offset(2, 0, 2))));
                    scene.watch = null;
                })
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                scene.share() > share[0] + ONE_PIECE_SHARE, "it eats no more"))
                .thenExecute(scene::assertWalkedOneCurve)
                .thenExecute(scene::end)
                .thenSucceed();
    }

    /** It is tired and stands, so it would lie down at once. */
    public static void aTiredHungryAnimalWithFoodBehindItEatsFirst(GameTestHelper helper) {
        Scene scene = new Scene(helper);
        PlacedBlocks.Steps steps = scene.blocks.startSequence();
        for (Goal goal : NEEDS) {
            steps.thenExecute(
                            () -> {
                                scene.start(goal, PLACE.west(2));
                                BrainUtil.setMemory(
                                        scene.animal, MemoryModuleTypeInit.IS_TIRED.get(), true);
                            })
                    .thenWaitUntil(() -> {
                        helper.assertFalse(Rest.isDown(scene.animal), goal + ": it lies down");
                        scene.assertHasActed();
                    })
                    .thenExecute(scene::end);
        }
        steps.thenSucceed();
    }

    // The rest.

    /** It gets tired in the middle of a walk of 14 blocks. */
    public static void itLiesDownOnlyAfterItStopped(GameTestHelper helper) {
        setMorning(helper);
        BlockPos start = new BlockPos(4, FLOOR_Y, 12);
        Dinosaur raptor =
                WalkScenes.loadDinosaur(
                        helper,
                        EntityInit.VELOCIRAPTOR.get(),
                        DrinkGameTests.savedNeeds(DrinkGameTests.FULL_PERCENT),
                        start);
        WalkScenes.face(raptor, Direction.EAST.toYRot());
        Vec3 from = raptor.position();
        Vec3[] last = {from};
        int[] stillTicks = new int[1];
        helper.onEachTick(() -> {
            stillTicks[0] = raptor.position().equals(last[0]) ? stillTicks[0] + 1 : 0;
            last[0] = raptor.position();
            helper.assertTrue(
                    !Rest.isDown(raptor) || stillTicks[0] >= STOPPED_TICKS,
                    "it lies down " + stillTicks[0] + " ticks after its last move");
        });
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () ->
                                BrainUtil.setMemory(
                                        raptor,
                                        MemoryModuleType.WALK_TARGET,
                                        new WalkTarget(helper.absolutePos(start.east(14)), 1F, 0)))
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                raptor.position().distanceTo(from) > 3, "it does not walk"))
                .thenExecute(() -> {
                    DinoNeedsUtils.setCurrentStamina(
                            raptor, DinoNeedsUtils.getMaxStamina(raptor) * 0.1F);
                    BrainUtil.setMemory(raptor, MemoryModuleTypeInit.IS_TIRED.get(), true);
                })
                .thenWaitUntil(() -> helper.assertTrue(raptor.isResting(), "it does not rest"))
                .thenExecute(raptor::discard)
                .thenSucceed();
    }

    // The scene.

    /** The morning of the day that the save data names, so no step of the needs is left. */
    private static void setMorning(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        helper.setTime(DrinkGameTests.MORNING);
    }

    /** What the animal wants. */
    private enum Goal {
        FOOD,
        WATER,
        FEEDER,
        CARCASS,
        PLANT,
        PREY
    }

    /** One animal that wants one thing, on a floor with nothing else for it. */
    private static final class Scene {
        private final GameTestHelper helper;
        private final PlacedBlocks blocks;
        private Goal goal = Goal.FOOD;
        private Vec3 goalPlace = Vec3.ZERO;
        private BlockPos goalPos = PLACE;
        private @Nullable Dinosaur animal;

        /** The food on the ground, the carcass or the prey; null for a block. */
        private @Nullable Entity thing;

        /** The pond or the wall beside it; null for none. */
        private @Nullable BlockPos lineFrom;

        private BlockPos lineTo = PLACE;

        /** Its walk, from its second tick on. */
        private MoveMetrics.@Nullable Watch watch;

        private float lastShare;

        /** The test holds the animal where it is, so it cannot go round. */
        private boolean isHeld;

        /** The animal has a second goal, so not each meal and each drink is at the first one. */
        private boolean hasTwoGoals;

        /** Where its walk to food or water goes, until it eats or drinks; else null. */
        private @Nullable Vec3 walkGoal;

        Scene(GameTestHelper helper) {
            setMorning(helper);
            this.helper = helper;
            this.blocks = new PlacedBlocks(helper).stoneFloor();
            helper.onEachTick(this::tick);
        }

        private void tick() {
            if (this.animal == null || this.animal.isRemoved() || this.animal.tickCount == 0) {
                return;
            }
            float share = this.share();
            boolean isPaid = this.watch != null && share > this.lastShare;
            this.lastShare = share;
            if (!this.hasTwoGoals
                    && (isPaid || this.animal.isEating() || this.animal.isDrinking())) {
                this.assertFacesItsGoal();
            }
            this.assertKeepsItsWalk();
            if (this.isHeld) {
                this.animal.setPos(this.place());
            } else if (this.watch == null) {
                this.watch = new MoveMetrics.Watch(this.animal);
                this.watch.walk().order(this.goalPlace.x, this.goalPlace.z, 1, 0, 0);
            } else {
                this.watch.tick();
                MoveMetrics.Walk walk = this.watch.walk();
                this.helper.assertTrue(
                        walk.standingTurnTicks() + walk.standingBodyTurnTicks() == 0,
                        this.name() + ": it turns and does not walk");
            }
        }

        private String name() {
            return this.goal + " of " + this.animal;
        }

        /** Three blocks more on both sides of it: of the same wall, or of a fence round a gate. */
        void barrier(BlockState middle) {
            Block side = middle.is(Blocks.STONE) ? Blocks.STONE : Blocks.OAK_FENCE;
            this.blocks.fill(BARRIER.north(3), BARRIER.south(3), side);
            this.helper.setBlock(BARRIER, middle);
        }

        /** The animal knows what it wants from its first tick, but for a carcass and a plant. */
        void start(Goal goal, BlockPos pos) {
            Vec3 place = Vec3.atBottomCenterOf(pos);
            switch (goal) {
                case FOOD ->
                        this.startWithFood(EntityInit.VELOCIRAPTOR.get(), Items.BEEF, PLACE, place);
                case WATER -> {
                    this.load(goal, EntityInit.VELOCIRAPTOR.get(), PLACE, place);
                    this.blocks.water(pos.getX(), pos.getZ());
                    this.know(MemoryModuleTypeInit.HAS_FOUND_WATER.get(), pos.below());
                }
                case FEEDER -> {
                    this.load(goal, EntityInit.VELOCIRAPTOR.get(), PLACE, place);
                    this.blocks.openFeeder(pos, Items.BEEF);
                    this.know(MemoryModuleTypeInit.HAS_FOUND_FEEDER.get(), pos);
                }
                case CARCASS -> {
                    // Before the animal: another one of its species becomes the carcass.
                    CarcassEntity carcass = CarcassChoiceGameTests.carcassAt(this.helper, pos);
                    this.load(goal, EntityInit.VELOCIRAPTOR.get(), PLACE, place);
                    this.thing = carcass;
                }
                case PLANT -> {
                    // Its looks go to columns at random, so more of them find a fern sooner.
                    this.load(goal, EntityInit.TRICERATOPS.get(), PLACE, place);
                    this.blocks
                            .fill(pos.offset(-1, -1, -1), pos.below(), Blocks.COARSE_DIRT)
                            .fill(pos.offset(-1, 0, -1), pos, Blocks.FERN);
                }
                case PREY -> {
                    this.load(goal, EntityInit.VELOCIRAPTOR.get(), PLACE, place);
                    Mob cow = this.helper.spawnWithNoFreeWill(EntityTypes.COW, pos);
                    cow.setNoAi(true);
                    this.thing = cow;
                    BrainUtil.setTargetOfEntity(this.animal, cow);
                }
            }
        }

        /** Another species, another food or another place. */
        void startWithFood(
                EntityType<? extends Dinosaur> type, Item food, BlockPos start, Vec3 place) {
            this.load(Goal.FOOD, type, start, place);
            ItemEntity item = this.helper.spawnItem(food, place);
            item.setItem(new ItemStack(food, 64));
            item.setDeltaMovement(Vec3.ZERO);
            item.setPos(this.goalPlace);
            this.thing = item;
            BrainUtil.setMemory(this.animal, MemoryModuleType.NEAREST_VISIBLE_WANTED_ITEM, item);
        }

        /**
         * A large animal stands at its feeder in the middle of a pen with walls and looks away from
         * it. No curve leads to a place from which it can eat.
         *
         * @param blocks how far the free ground reaches from the feeder to each side
         */
        void startInPen(EntityType<? extends Dinosaur> type, int blocks) {
            BlockPos food = FIELD_MIDDLE;
            int wall = blocks + 1;
            this.blocks
                    .fill(food.offset(-wall, 0, -wall), food.offset(wall, 5, wall), Blocks.STONE)
                    .fill(
                            food.offset(-blocks, 0, -blocks),
                            food.offset(blocks, 5, blocks),
                            Blocks.AIR);
            this.load(
                    Goal.FEEDER,
                    type,
                    food.east(PEN_BLOCKS_BESIDE_FOOD),
                    Vec3.atBottomCenterOf(food));
            boolean eatsMeat = MEAT_EATERS.contains(type);
            this.blocks.openFeeder(food, eatsMeat ? Items.BEEF : Items.WHEAT);
            this.know(MemoryModuleTypeInit.HAS_FOUND_FEEDER.get(), food);
        }

        /** A long pond, or food with a long wall behind it, lies in reach of a large animal. */
        void startBeforeALine(Goal goal, EntityType<? extends Dinosaur> type, Direction side) {
            BlockPos pos = FIELD_MIDDLE.relative(side, goal == Goal.WATER ? 2 : 3);
            Vec3 place = Vec3.atBottomCenterOf(pos);
            Direction along = side.getClockWise();
            BlockPos first = pos.relative(along, -LINE_BLOCKS);
            BlockPos last = pos.relative(along, LINE_BLOCKS).relative(side, 2);
            if (goal == Goal.WATER) {
                this.load(goal, type, FIELD_MIDDLE, place);
                this.blocks.fill(first.below(2), last.below(2), Blocks.STONE);
                this.fillLine(first.below(), last.below(), Blocks.WATER);
                this.know(MemoryModuleTypeInit.HAS_FOUND_WATER.get(), pos.below());
            } else {
                this.startWithItsFood(type, FIELD_MIDDLE, pos);
                this.fillLine(first.relative(side), last.above(4), Blocks.STONE);
            }
        }

        private void fillLine(BlockPos from, BlockPos to, Block block) {
            this.blocks.fill(from, to, block);
            this.lineFrom = from;
            this.lineTo = to;
        }

        /** Meat in a feeder, or wheat on the ground: there is no feeder for plants. */
        private void startWithItsFood(
                EntityType<? extends Dinosaur> type, BlockPos start, BlockPos pos) {
            Vec3 place = Vec3.atBottomCenterOf(pos);
            if (MEAT_EATERS.contains(type)) {
                this.load(Goal.FEEDER, type, start, place);
                this.blocks.openFeeder(pos, Items.BEEF);
                this.know(MemoryModuleTypeInit.HAS_FOUND_FEEDER.get(), pos);
            } else {
                this.startWithFood(type, Items.WHEAT, start, place);
            }
        }

        /** Its food before a wall lies so many degrees beside the nose, and just out of reach. */
        void startOutsideItsReach(EntityType<? extends Dinosaur> type, float degrees) {
            this.startBeforeALine(Goal.FOOD, type, Direction.EAST);
            double reach = ActReach.foodBlocks(this.animal) + this.animal.bodyBox().width() / 2;
            this.animal.setPos(this.goalPlace.subtract(reach + OUTSIDE_BLOCKS, 0, 0));
            WalkScenes.face(this.animal, Direction.EAST.toYRot() + degrees);
        }

        private void load(
                Goal goal, EntityType<? extends Dinosaur> type, BlockPos start, Vec3 place) {
            this.goal = goal;
            this.goalPlace = this.helper.absoluteVec(place);
            this.goalPos = BlockPos.containing(place);
            this.thing = null;
            this.watch = null;
            CompoundTag needs =
                    DrinkGameTests.savedNeeds(
                            goal == Goal.WATER || this.hasTwoGoals
                                    ? HALF_PERCENT
                                    : DrinkGameTests.FULL_PERCENT);
            if (goal != Goal.WATER) {
                needs.putFloat(MealGameTests.HUNGER_BAR_KEY, HALF_PERCENT);
            }
            this.animal = WalkScenes.loadDinosaur(this.helper, type, needs, start);
            this.animal.linger().stayFor(this.helper.getLevel().getGameTime(), NO_STROLL_TICKS);
            WalkScenes.face(this.animal, Direction.EAST.toYRot());
        }

        private void know(MemoryModuleType<BlockPos> memory, BlockPos pos) {
            BrainUtil.setMemory(this.animal, memory, this.helper.absolutePos(pos));
        }

        /** Takes the animal and its goal away, and the barrier too. */
        void end() {
            this.isHeld = false;
            this.animal.discard();
            if (this.thing != null) {
                this.thing.discard();
            }
            if (this.goal == Goal.FEEDER) {
                // Else its meat falls out.
                this.helper
                        .getBlockEntity(this.goalPos, DinosaurFeederBlockEntity.class)
                        .clearContent();
            }
            if (this.lineFrom != null) {
                boolean isPond = this.lineFrom.getY() < FLOOR_Y;
                this.blocks.fill(this.lineFrom, this.lineTo, isPond ? Blocks.STONE : Blocks.AIR);
                this.lineFrom = null;
            }
            this.blocks.fill(BARRIER.north(3), BARRIER.south(3), Blocks.AIR);
            this.blocks.fill(this.goalPos.offset(-1, 0, -1), this.goalPos, Blocks.AIR);
            this.blocks.fill(this.goalPos.offset(-1, -1, -1), this.goalPos.below(), Blocks.STONE);
        }

        private Vec3 place() {
            return this.helper.absoluteVec(Vec3.atBottomCenterOf(PLACE));
        }

        /**
         * The bar of its need, as a share of the maximum; the first tick makes it from percents. Of
         * a prey it is the health that it lost.
         */
        private float share() {
            return this.goal == Goal.PREY && this.thing instanceof Mob prey
                    ? HALF_PERCENT / 100 + 1 - prey.getHealth() / prey.getMaxHealth()
                    : this.shareOf(this.goal);
        }

        private float shareOf(Goal need) {
            return need == Goal.WATER
                    ? DinoNeedsUtils.getCurrentThirst(this.animal)
                            / DinoNeedsUtils.getMaxThirst(this.animal)
                    : DinoNeedsUtils.getCurrentHunger(this.animal)
                            / DinoNeedsUtils.getMaxHunger(this.animal);
        }

        void assertHasActed() {
            this.helper.assertTrue(
                    this.animal.tickCount > 1 && this.share() > ACTED_SHARE,
                    this.name() + ": its bar is at " + this.share());
        }

        void assertDoesNotAct() {
            boolean isAtIt =
                    BrainUtil.hasMemory(this.animal, MemoryModuleTypeInit.IS_EATING.get())
                            || BrainUtil.hasMemory(
                                    this.animal, MemoryModuleTypeInit.IS_DRINKING.get());
            this.helper.assertFalse(isAtIt, this.goal + ": it eats or drinks");
            this.helper.assertTrue(
                    this.animal.tickCount <= 1 || this.share() < 0.501F,
                    this.goal + ": its bar is at " + this.share());
        }

        void assertStands() {
            double moved = this.animal.position().distanceTo(this.place());
            this.helper.assertTrue(
                    moved < STANDING_BLOCKS && !this.animal.getNavigation().isInProgress(),
                    this.goal + ": it walks to it");
        }

        /** It turned toward its goal, but never round and round. */
        void assertWalkedOneCurve() {
            double turned = this.watch.walk().turnedDegrees();
            Constants.LOG.info(
                    "{}: {} degrees, {} blocks, {} ticks",
                    this.name(),
                    turned,
                    this.watch.walk().walkedBlocks(),
                    this.watch.walk().ticks());
            this.helper.assertTrue(
                    turned > ActReach.HALF_ANGLE && turned < FULL_TURN,
                    this.name() + ": it turned by " + turned + " degrees");
        }

        /** In each tick with two goals: no need takes the walk of the other. */
        private void assertKeepsItsWalk() {
            ActReach.Aim aim = this.animal.walkAim();
            if (!this.hasTwoGoals || this.animal.isEating() || this.animal.isDrinking()) {
                this.walkGoal = null;
            } else if (aim != null && this.animal.getNavigation().isInProgress()) {
                this.helper.assertTrue(
                        this.walkGoal == null || this.walkGoal.equals(aim.place()),
                        "it leaves its walk to " + this.walkGoal + " for " + aim.place());
                this.walkGoal = aim.place();
            }
        }

        /** In each tick of each test: the animal eats and drinks only what lies before it. */
        private void assertFacesItsGoal() {
            Vec3 place = this.thing == null ? this.goalPlace : this.thing.position();
            if (this.goal == Goal.PLANT
                    && BrainUtil.getMemory(this.animal, MemoryModuleType.LOOK_TARGET)
                            instanceof BlockPosTracker fern) {
                place = fern.currentPosition();
            }
            double degrees = this.degreesAside(place);
            if (this.goal == Goal.WATER && this.lineFrom != null) {
                // It drinks from any block of the pond.
                for (BlockPos pos : BlockPos.betweenClosed(this.lineFrom, this.lineTo)) {
                    Vec3 water = this.helper.absoluteVec(Vec3.atBottomCenterOf(pos.above()));
                    if (water.closerThan(this.animal.position(), DRINK_BLOCKS)) {
                        degrees = Math.min(degrees, this.degreesAside(water));
                    }
                }
            }
            this.helper.assertTrue(
                    degrees <= MOST_DEGREES,
                    this.name() + ": it lies " + degrees + " degrees aside");
        }

        private double degreesAside(Vec3 place) {
            Vec3 way = place.subtract(this.animal.position()).horizontal();
            Vec3 facing = Vec3.directionFromRotation(0, this.animal.yBodyRot);
            return Math.toDegrees(Math.acos(Math.min(1, facing.dot(way.normalize()))));
        }
    }
}
