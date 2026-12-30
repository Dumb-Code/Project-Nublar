package net.dumbcode.projectnublar.gametest;

import java.util.List;
import net.dumbcode.projectnublar.block.entity.DinosaurFeederBlockEntity;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.task.Eat;
import net.dumbcode.projectnublar.entity.dinosaur.ai.task.EatFromMeatFeeder;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * GameTests of the eating reach (F2.1): how far an animal eats from a feeder or an item, and what
 * holds the food back.
 */
public final class FeederReachGameTests {
    /**
     * An animal that is held back in reach plays its eat clip before this many ticks are over: 20
     * on one spot and 3 to stand still, and some to come to that spot. One that loses its food
     * because the other pushes it back a little starts later.
     */
    private static final int HELD_TICKS = 35;

    private FeederReachGameTests() {
        throw new AssertionError("No FeederReachGameTests instances");
    }

    /** A body one block column wide: it stands 1.7 blocks from the feeder, and its reach is 2. */
    public static void aVelociraptorDoesNotEatThroughAWallOrAFence(GameTestHelper helper) {
        doesNotEatThroughAWallOrAFence(
                helper, EntityInit.VELOCIRAPTOR.get(), LandPathGameTests.BANK_X - 1, Items.BEEF);
    }

    /** A body three columns wide: it stands 1.8 blocks from the feeder, and its reach is 3. */
    public static void aBrachiosaurusDoesNotEatThroughAWallOrAFence(GameTestHelper helper) {
        doesNotEatThroughAWallOrAFence(
                helper, EntityInit.BRACHIOSAURUS.get(), LandPathGameTests.BANK_X - 2, Items.WHEAT);
    }

    /**
     * The feeder stands right behind the barrier and the animal right before it. At the same place
     * and with no barrier the animal eats, so only the barrier holds it back.
     */
    private static void doesNotEatThroughAWallOrAFence(
            GameTestHelper helper, EntityType<? extends Dinosaur> type, int animalX, Item food) {
        LandPathGameTests.setMorning(helper);
        BlockPos pos =
                new BlockPos(
                        LandPathGameTests.BANK_X + 1,
                        LandPathGameTests.FLOOR_Y,
                        LandPathGameTests.MIDDLE_ROW);
        BlockPos place =
                new BlockPos(animalX, LandPathGameTests.FLOOR_Y, LandPathGameTests.MIDDLE_ROW);
        DinosaurFeederBlockEntity feeder = Meal.placeFeeder(helper, pos, food);
        GameTestSequence sequence = helper.startSequence();
        for (Block barrier : List.of(Blocks.STONE, Blocks.OAK_FENCE)) {
            Meal held = new Meal(helper, type, place, Direction.EAST);
            Meal free = new Meal(helper, type, place, Direction.EAST);
            sequence.thenExecute(
                            () -> {
                                fillBarrier(helper, barrier);
                                held.start();
                                MoveMetrics.noStandingTurn(helper, held.animal());
                            })
                    .thenWaitUntil(held::assertKnowsFeeder)
                    .thenExecute(held::makeHungry)
                    .thenExecuteFor(
                            LandPathGameTests.NO_WAY_TICKS,
                            () -> {
                                helper.assertFalse(held.isEating(), "it eats through " + barrier);
                                helper.assertValueEqual(
                                        feeder.getItem(0).getCount(),
                                        food.getDefaultMaxStackSize(),
                                        "the food in the feeder");
                            })
                    .thenExecute(() -> {
                        held.end();
                        fillBarrier(helper, Blocks.AIR);
                        free.start();
                        MoveMetrics.noStandingTurn(helper, free.animal());
                    })
                    .thenWaitUntil(free::assertKnowsFeeder)
                    .thenExecute(free::makeHungry)
                    .thenWaitUntil(free::assertFed)
                    .thenExecute(() -> {
                        free.end();
                        feeder.setItem(0, Meal.fullStack(food));
                    });
        }
        sequence.thenExecute(() -> helper.setBlock(pos, Blocks.AIR)).thenSucceed();
    }

    /** A barrier 4 blocks high across the arena: higher than a Brachiosaurus steps. */
    private static void fillBarrier(GameTestHelper helper, Block block) {
        for (int up = 0; up < 4; up++) {
            LandPathGameTests.fillLine(
                    helper,
                    LandPathGameTests.BANK_X,
                    LandPathGameTests.FLOOR_Y + up,
                    block.defaultBlockState());
        }
    }

    /**
     * A Triceratops stands at the feeder, so the Velociraptor behind it gets in reach but not
     * beside the feeder. It must not wait for the end of its walk, which vanilla stops after 5 to 7
     * seconds without progress.
     */
    public static void anAnimalThatAnotherHoldsBackEatsInReach(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        BlockPos pos = new BlockPos(8, LandPathGameTests.FLOOR_Y, LandPathGameTests.MIDDLE_ROW);
        Meal.placeFeeder(helper, pos, Items.BEEF);
        Dinosaur other = GrowthGameTests.spawn(helper, EntityInit.TRICERATOPS.get(), pos.east(), 1);
        placeSide(helper, other, pos, 0.5);
        Meal meal = new Meal(helper, EntityInit.VELOCIRAPTOR.get(), pos.east(9));
        helper.startSequence()
                .thenExecute(() -> {
                    meal.start();
                    MoveMetrics.noStandingTurn(helper, meal.animal());
                })
                .thenWaitUntil(meal::assertKnowsFeeder)
                .thenExecute(meal::makeHungry)
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                EatFromMeatFeeder.inReach(meal.animal(), helper.absolutePos(pos)),
                                "the animal is not in reach"))
                .thenExecuteAfter(
                        HELD_TICKS,
                        () ->
                                helper.assertTrue(
                                        meal.animal().isEating(), "it waits in reach of the food"))
                .thenExecute(meal::end)
                .thenExecute(() -> helper.setBlock(pos, Blocks.AIR))
                .thenSucceed();
    }

    /**
     * Each body stands 0.01 blocks inside and then outside its reach: at a feeder 2 blocks and half
     * a block for each further block column of the body, at an item 3 blocks for each body.
     */
    public static void theEatingReachFollowsTheColumnsOfTheBody(GameTestHelper helper) {
        BlockPos pos =
                new BlockPos(
                        LandPathGameTests.MIDDLE_ROW,
                        LandPathGameTests.FLOOR_Y,
                        LandPathGameTests.MIDDLE_ROW);
        ItemEntity item = helper.spawnItem(Items.WHEAT, Vec3.atBottomCenterOf(pos));
        item.setDeltaMovement(Vec3.ZERO);
        item.setPos(helper.absoluteVec(Vec3.atBottomCenterOf(pos)));
        assertReaches(helper, EntityInit.VELOCIRAPTOR.get(), pos, item, 2);
        assertReaches(helper, EntityInit.TYRANNOSAURUS_REX.get(), pos, item, 2.5);
        assertReaches(helper, EntityInit.BRACHIOSAURUS.get(), pos, item, 3);
        helper.succeed();
    }

    private static void assertReaches(
            GameTestHelper helper,
            EntityType<? extends Dinosaur> type,
            BlockPos pos,
            ItemEntity item,
            double feederReach) {
        Dinosaur animal = GrowthGameTests.spawn(helper, type, pos.east(5), 1);
        WalkScenes.face(animal, Direction.WEST.toYRot());
        BlockPos feeder = helper.absolutePos(pos);
        for (double extra : new double[] {-0.01, 0.01}) {
            placeSide(helper, animal, pos, feederReach + extra);
            helper.assertValueEqual(
                    EatFromMeatFeeder.inReach(animal, feeder),
                    extra < 0,
                    type + " " + (feederReach + extra) + " from a feeder: in reach");
            placeSide(helper, animal, pos, 3 + extra);
            helper.assertValueEqual(
                    Eat.inReach(animal, item),
                    extra < 0,
                    type + " " + (3 + extra) + " from an item: in reach");
        }
        animal.discard();
    }

    /** Puts the west side of the body this far to the east of the middle of a block. */
    private static void placeSide(
            GameTestHelper helper, Dinosaur animal, BlockPos pos, double distance) {
        Vec3 middle = Vec3.atBottomCenterOf(pos);
        double half = animal.bodyBox().width() / 2.0;
        animal.setPos(helper.absoluteVec(middle.add(distance + half, 0, 0)));
    }
}
