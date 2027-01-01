package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Supplier;
import net.dumbcode.projectnublar.block.entity.DinosaurFeederBlockEntity;
import net.dumbcode.projectnublar.entity.dinosaur.CarcassEntity;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.task.EatFromMeatFeeder;
import net.dumbcode.projectnublar.entity.dinosaur.ai.task.GrazePlant;
import net.dumbcode.projectnublar.entity.dinosaur.ai.task.WalkToPlant;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Kind;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Owner;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Slot;
import net.dumbcode.projectnublar.gametest.DrinkGameTests.DrivenDrinker;
import net.dumbcode.projectnublar.gametest.DrinkGameTests.WalkOfAnother;
import net.dumbcode.projectnublar.gametest.GrowthGameTests.RecordChange;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * GameTests of a meal at a feeder and from the ground (F1.15): whole rounds of the eat clip, one
 * piece of food each 3 seconds, and a stay after it. The expected times are numbers from the
 * animation files, not from the code.
 *
 * <p>The needs of each animal change only by its meal ({@link DrinkGameTests#load}). The tests set
 * the clock of the world, so each has an environment of its own.
 */
public final class MealGameTests {
    private static final BlockPos FEEDER = new BlockPos(13, 1, 12);

    /** The feeder of a second animal, which stands 6 blocks beside the first one. */
    private static final BlockPos SECOND_FEEDER = new BlockPos(13, 1, 18);

    /** Where an animal starts that walks to the feeder. */
    private static final BlockPos ON_ITS_WAY = new BlockPos(5, 1, 12);

    /** The side of a body that stands at the feeder is this far from its middle, in blocks. */
    private static final double SIDE_BLOCKS = 1.2;

    /** A Velociraptor starts a meal at a feeder up to this far from its side, in blocks. */
    private static final double REACH_BLOCKS = 2;

    /** The pieces of food in the feeder. */
    private static final int PIECES = 8;

    /** Just hungry: an animal wants food below 75 percent of its bar. */
    private static final float HUNGRY_SHARE = 0.74F;

    /** Several pieces of food fill the rest of this bar. */
    private static final float VERY_HUNGRY_SHARE = 0.5F;

    /** Three pieces of beef leave a Velociraptor with this bar hungry. */
    private static final float HUNGRY_AFTER_THREE_SHARE = 0.25F;

    /** An animal wants no more food above 90 percent of its bar. A plant still fits in this one. */
    private static final float FULL_SHARE = 0.92F;

    /** The save key of the hunger bar. The data names no maximum, so it holds percents. */
    static final String HUNGER_BAR_KEY = "hunger_bar";

    /** The blend into a clip. */
    private static final int BLEND_TICKS = 10;

    private static final int BITE_TICKS = 60;

    /** A gap in the runs of a brain. Two bites fall due in it. */
    private static final int MISSED_TICKS = 130;

    /** A plant of the ground in the diet of the Gallimimus. */
    private static final float PLANT_POINTS = 3;

    /** Raw beef in the diet of the meat eaters. */
    private static final float BEEF_POINTS = 5;

    /** The first bite is still to come. */
    private static final int BEFORE_A_BITE_TICKS = 30;

    /** An animal that eats would take a bite in this time. */
    private static final int NO_BITE_TICKS = 80;

    /** The brain of the animal has seen a change of its food. */
    private static final int SETTLE_TICKS = 2;

    /** The least time after a meal in which a lone animal strolls again: the longest pause. */
    private static final int STROLL_AGAIN_TICKS = 620;

    private static final int FORWARD_TICKS = 200;

    /** Longer than the longest pause between two strolls, which is 600 ticks. */
    private static final int LONG_STAY_TICKS = 700;

    /** In drinking reach of an animal that stands to the west of the feeder. */
    private static final BlockPos POOL_AT_FEEDER = new BlockPos(11, 0, 14);

    /** The pools of two animals that drink beside the two that eat. */
    private static final BlockPos POOL = new BlockPos(20, 0, 12);

    private static final BlockPos SECOND_POOL = new BlockPos(20, 0, 18);

    /** One bite of a meal has fallen due since its clip began, and the second one has not. */
    private static final int ONE_BITE_DUE_TICKS = BLEND_TICKS + BITE_TICKS + BEFORE_A_BITE_TICKS;

    /** The blocks round the middle of the arena with no plant. */
    private static final int BARE_BLOCKS = 8;

    private static final BlockPos MIDDLE = new BlockPos(12, 1, 12);

    /** The whole floor inside the walls of the arena. */
    private static final BlockPos FIRST_CORNER = new BlockPos(1, 1, 1);

    private static final BlockPos LAST_CORNER = new BlockPos(22, 1, 22);

    /** A meal that leaves its animal hungry ends its own walk so long after it. */
    private static final int HOLD_TICKS = 40;

    /** An animal that walked on to the feeder is this near to it, 8 blocks from its start. */
    private static final double AT_FEEDER_BLOCKS = 3.5;

    /** An animal that is held back trembles by up to this much, in blocks. */
    private static final double TREMBLE_BLOCKS = 0.1;

    /** 20 ticks on one spot, and some to spare. A walk that is held back ends after 100 or more. */
    private static final int HELD_TICKS = 30;

    /** The least ticks between two meals: a client reads the clip only when the pose begins. */
    private static final int LEAST_GAP_TICKS = 3;

    private static final List<Numbers> SPECIES =
            List.of(
                    new Numbers(EntityInit.TYRANNOSAURUS_REX, Items.BEEF, 3, 200, 400),
                    new Numbers(EntityInit.VELOCIRAPTOR, Items.BEEF, 1, 100, 200),
                    new Numbers(EntityInit.DILOPHOSAURUS, Items.BEEF, 1, 200, 400),
                    new Numbers(EntityInit.TRICERATOPS, Items.WHEAT, 2, 100, 200),
                    new Numbers(EntityInit.BRACHIOSAURUS, Items.WHEAT, 3, 100, 200),
                    new Numbers(EntityInit.GALLIMIMUS, Items.WHEAT, 1, 60, 160),
                    new Numbers(EntityInit.PARASAUROLOPHUS, Items.WHEAT, 2, 80, 180));

    /** How far the body may turn while the animal eats, in degrees. */
    private static final float MOST_TURN_IN_MEAL = 10;

    private static final Numbers TYRANNOSAURUS = SPECIES.get(0);
    private static final Numbers VELOCIRAPTOR = SPECIES.get(1);
    private static final Numbers GALLIMIMUS = SPECIES.get(5);

    /**
     * The numbers of one species.
     *
     * @param type the species
     * @param food what it eats in these tests
     * @param pieces the pieces of a meal that starts at {@link #HUNGRY_SHARE}
     * @param leastStay the least ticks at the food after a meal
     * @param mostStay the most ticks at the food after a meal
     */
    private record Numbers(
            Supplier<? extends EntityType<? extends Dinosaur>> type,
            Item food,
            int pieces,
            int leastStay,
            int mostStay) {}

    private MealGameTests() {
        throw new AssertionError("No MealGameTests instances");
    }

    // Whole rounds, and one piece each 3 seconds.

    /** The old meal emptied the slot in one tick. */
    public static void aFeederMealTakesOnePieceEachThreeSeconds(GameTestHelper helper) {
        PlacedBlocks blocks = prepare(helper);
        Eater eater = new Eater(helper, VELOCIRAPTOR);
        blocks.startSequence()
                .thenExecute(() -> {
                    fill(helper, PIECES);
                    eater.standsAtTheFeeder(VERY_HUNGRY_SHARE);
                })
                .thenWaitUntil(() -> eater.assertPieces(1))
                .thenExecute(() -> {
                    assertLeft(helper, PIECES - 1);
                    eater.assertRoseBy(BEEF_POINTS);
                })
                .thenWaitUntil(() -> eater.assertPieces(2))
                .thenExecute(() -> {
                    assertLeft(helper, PIECES - 2);
                    eater.assertBiteTimes();
                })
                .thenSucceed();
    }

    /** All seven species, one after the other, each at a full feeder. */
    public static void theEatFlagIsOnForWholeRounds(GameTestHelper helper) {
        eachSpecies(
                helper,
                (steps, eater) ->
                        steps.thenExecute(() -> eater.standsAtTheFeeder(HUNGRY_SHARE))
                                .thenWaitUntil(eater::assertHasEaten)
                                .thenExecute(() -> {
                                    eater.assertPieces(eater.numbers.pieces);
                                    eater.assertBiteTimes();
                                    eater.assertAteWholeRounds();
                                }));
    }

    /** The third piece fills its bar above 90 percent, in the middle of a round. */
    public static void aMealOfThreePiecesTakesThree(GameTestHelper helper) {
        PlacedBlocks blocks = prepare(helper);
        Eater eater = new Eater(helper, TYRANNOSAURUS);
        blocks.startSequence()
                .thenExecute(() -> {
                    fill(helper, PIECES);
                    eater.standsAtTheFeeder(HUNGRY_SHARE);
                })
                .thenWaitUntil(eater::assertHasEaten)
                .thenExecute(() -> assertLeft(helper, 5))
                .thenSucceed();
    }

    /** It is still hungry after the only piece, and the round of its clip plays to the end. */
    public static void theLastPieceDoesNotCutTheClip(GameTestHelper helper) {
        PlacedBlocks blocks = prepare(helper);
        Eater eater = new Eater(helper, TYRANNOSAURUS);
        blocks.startSequence()
                .thenExecute(() -> {
                    fill(helper, 1);
                    eater.standsAtTheFeeder(VERY_HUNGRY_SHARE);
                })
                .thenWaitUntil(eater::assertMealIsOver)
                .thenExecute(() -> {
                    assertLeft(helper, 0);
                    eater.assertPieces(1);
                    eater.assertAteWholeRounds();
                    helper.assertTrue(DinoNeedsUtils.isHungry(eater.animal), "it had enough");
                    helper.assertFalse(
                            feeder(helper).shouldDisplayFood, "the empty feeder shows food");
                })
                .thenSucceed();
    }

    /** It has no eat clip: it stands, with a round and a piece each 60 ticks and no blend. */
    public static void theGallimimusEatsWheatWithNoClip(GameTestHelper helper) {
        prepare(helper).remove();
        Eater eater = new Eater(helper, GALLIMIMUS);
        ItemEntity[] food = new ItemEntity[1];
        helper.startSequence()
                .thenExecute(() -> food[0] = eater.standsAtFoodOnTheGround(Items.WHEAT, 4))
                .thenWaitUntil(eater::assertHasEaten)
                .thenExecute(() -> {
                    helper.assertValueEqual(eater.variant, -1, "the clip");
                    eater.assertPieces(2);
                    eater.assertBiteTimes();
                    eater.assertAteWholeRounds();
                    helper.assertValueEqual(food[0].getItem().getCount(), 2, "the wheat");
                    food[0].discard();
                })
                .thenSucceed();
    }

    /**
     * Others hold it back in reach of its food, so it never stands still. The test moves it to and
     * fro in place of them.
     */
    public static void anAnimalThatOthersHoldBackEatsFromTheGround(GameTestHelper helper) {
        prepare(helper).remove();
        Eater eater = new Eater(helper, VELOCIRAPTOR);
        ItemEntity[] food = new ItemEntity[1];
        helper.startSequence()
                .thenExecute(() -> food[0] = eater.standsAtFoodOnTheGround(Items.BEEF, 4))
                .thenExecuteFor(HELD_TICKS, eater::trembles)
                .thenExecute(() -> {
                    eater.assertEatsFor(1);
                    food[0].discard();
                })
                .thenSucceed();
    }

    // What ends a meal at once.

    /** It burns or a player takes it, before the first bite. */
    public static void aTakenSteakFeedsNobody(GameTestHelper helper) {
        prepare(helper).remove();
        Eater eater = new Eater(helper, VELOCIRAPTOR);
        ItemEntity[] food = new ItemEntity[1];
        helper.startSequence()
                .thenExecute(() -> food[0] = eater.standsAtFoodOnTheGround(Items.COOKED_BEEF, 1))
                .thenWaitUntil(() -> eater.assertEatsFor(BEFORE_A_BITE_TICKS))
                .thenExecute(() -> food[0].discard())
                .thenIdle(SETTLE_TICKS)
                .thenExecuteFor(NO_BITE_TICKS, eater::assertAteNothing)
                .thenSucceed();
    }

    /** The meat goes with the feeder. A feeder that a player breaks drops it on the ground. */
    public static void aBrokenFeederFeedsNobody(GameTestHelper helper) {
        PlacedBlocks blocks = prepare(helper);
        Eater eater = new Eater(helper, VELOCIRAPTOR);
        blocks.startSequence()
                .thenExecute(() -> {
                    fill(helper, PIECES);
                    eater.standsAtTheFeeder(VERY_HUNGRY_SHARE);
                })
                .thenWaitUntil(() -> eater.assertEatsFor(BEFORE_A_BITE_TICKS))
                .thenExecute(() ->
                        helper.getLevel()
                                .setBlock(
                                        helper.absolutePos(FEEDER),
                                        Blocks.AIR.defaultBlockState(),
                                        Block.UPDATE_CLIENTS | Block.UPDATE_SKIP_ALL_SIDEEFFECTS))
                .thenExecuteAfter(SETTLE_TICKS, eater::assertAteNothing)
                .thenExecuteFor(NO_BITE_TICKS, eater::assertAteNothing)
                .thenSucceed();
    }

    /**
     * Others push it a little out of its reach, and it eats on. Pushed 0.3 blocks more, it stops
     * before its next bite.
     */
    public static void anAnimalPushedOutOfReachStopsEating(GameTestHelper helper) {
        PlacedBlocks blocks = prepare(helper);
        Eater eater = new Eater(helper, VELOCIRAPTOR);
        blocks.startSequence()
                .thenExecute(() -> {
                    fill(helper, PIECES);
                    eater.standsAtTheFeeder(VERY_HUNGRY_SHARE);
                })
                .thenWaitUntil(() -> eater.assertPieces(1))
                .thenExecute(() -> eater.standsBeside(FEEDER, REACH_BLOCKS + 0.1))
                .thenWaitUntil(() -> eater.assertPieces(2))
                .thenExecute(() -> eater.standsBeside(FEEDER, REACH_BLOCKS + 0.4))
                .thenExecuteAfter(SETTLE_TICKS, () -> eater.assertEndedAfter(2))
                .thenExecuteFor(NO_BITE_TICKS, () -> eater.assertEndedAfter(2))
                .thenExecute(() -> assertLeft(helper, PIECES - 2))
                .thenSucceed();
    }

    /** A hit ends the clip. The piece that it ate counts, and then it begins a new meal. */
    public static void aHitStopsAMealAndTheNextOneBeginsAnew(GameTestHelper helper) {
        PlacedBlocks blocks = prepare(helper);
        Eater eater = new Eater(helper, VELOCIRAPTOR);
        blocks.startSequence()
                .thenExecute(() -> {
                    fill(helper, PIECES);
                    eater.standsAtTheFeeder(VERY_HUNGRY_SHARE);
                })
                .thenWaitUntil(() -> eater.assertPieces(1))
                .thenExecute(() ->
                        eater.animal.hurtServer(
                                helper.getLevel(), eater.animal.damageSources().generic(), 1))
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            helper.assertFalse(eater.animal.isEating(), "it eats on");
                            eater.assertRoseBy(BEEF_POINTS);
                        })
                .thenWaitUntil(() -> helper.assertTrue(eater.meals > 1, "no second meal"))
                .thenExecute(() ->
                        helper.assertTrue(
                                eater.ticksAfter >= LEAST_GAP_TICKS,
                                "only " + eater.ticksAfter + " ticks between two meals"))
                .thenSucceed();
    }

    // A brain that does not run in every tick.

    /** The same food for two animals, and the same hunger: one brain runs in every tick. */
    public static void aMealOnABrainOfEvery7thTickGivesTheHungerOfAMealOnEveryTick(
            GameTestHelper helper) {
        PlacedBlocks blocks = prepareTwoFeeders(helper);
        SkippingEater onEach = new SkippingEater(helper, FEEDER, 1);
        SkippingEater onEvery7th = new SkippingEater(helper, SECOND_FEEDER, 7);
        float[] mostApart = new float[1];
        helper.onEachTick(() -> {
            onEach.brainTick();
            onEvery7th.brainTick();
            mostApart[0] = Math.max(mostApart[0], Math.abs(onEach.rise() - onEvery7th.rise()));
        });
        blocks.startSequence()
                .thenExecute(() -> {
                    onEach.appears(PIECES, VERY_HUNGRY_SHARE);
                    onEvery7th.appears(PIECES, VERY_HUNGRY_SHARE);
                })
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            onEach.begins();
                            onEvery7th.begins();
                        })
                .thenWaitUntil(() -> {
                    onEach.assertIsDone();
                    onEvery7th.assertIsDone();
                })
                .thenExecute(() -> {
                    helper.assertTrue(
                            mostApart[0] <= BEEF_POINTS + 0.01F,
                            "the two bars were " + mostApart[0] + " points apart");
                    onEach.assertLeft(PIECES - 3);
                    onEvery7th.assertLeft(PIECES - 3);
                    onEvery7th.assertRoseBy(onEach.rise());
                })
                .thenSucceed();
    }

    /** Something ends one of two meals. The other one goes on, and its animal gets its bite. */
    public static void aMealThatIsCutBeforeItsFirstBiteGivesNothing(GameTestHelper helper) {
        PlacedBlocks blocks = prepareTwoFeeders(helper);
        SkippingEater cut = new SkippingEater(helper, FEEDER, 7);
        SkippingEater goesOn = new SkippingEater(helper, SECOND_FEEDER, 7);
        helper.onEachTick(() -> {
            cut.brainTick();
            goesOn.brainTick();
        });
        blocks.startSequence()
                .thenExecute(() -> {
                    cut.appears(PIECES, VERY_HUNGRY_SHARE);
                    goesOn.appears(PIECES, VERY_HUNGRY_SHARE);
                })
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            cut.begins();
                            goesOn.begins();
                        })
                .thenWaitUntil(() -> {
                    cut.assertEats();
                    goesOn.assertEats();
                })
                .thenExecuteAfter(BEFORE_A_BITE_TICKS, cut::isCut)
                .thenExecuteAfter(
                        NO_BITE_TICKS,
                        () -> {
                            cut.assertAte(0);
                            goesOn.assertAte(1);
                        })
                .thenSucceed();
    }

    /** Both brains miss the ticks of three bites. One feeder holds one piece, the other three. */
    public static void aLateBrainTickAtAFeederWithOnePieceLandsOneBiteAndNotASecond(
            GameTestHelper helper) {
        PlacedBlocks blocks = prepareTwoFeeders(helper);
        SkippingEater atOnePiece = new SkippingEater(helper, FEEDER, 1);
        SkippingEater atThree = new SkippingEater(helper, SECOND_FEEDER, 1);
        blocks.startSequence()
                .thenExecute(() -> {
                    atOnePiece.appears(1, HUNGRY_AFTER_THREE_SHARE);
                    atThree.appears(3, HUNGRY_AFTER_THREE_SHARE);
                })
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            atOnePiece.begins();
                            atThree.begins();
                        })
                .thenWaitUntil(() -> {
                    atOnePiece.brainTick();
                    atThree.brainTick();
                    atOnePiece.assertEats();
                    atThree.assertEats();
                })
                .thenExecuteAfter(
                        BLEND_TICKS + 3 * BITE_TICKS + BEFORE_A_BITE_TICKS,
                        () -> {
                            atOnePiece.assertRoseBy(0);
                            atThree.assertRoseBy(0);
                            atOnePiece.brainTick();
                            atThree.brainTick();
                            atOnePiece.assertAte(1);
                            atThree.assertAte(3);
                        })
                .thenSucceed();
    }

    /** Both animals are hungry after each bite. One has two plants in its reach, the other one. */
    public static void aGrazerWhoseBrainMisses130TicksLandsBothBitesAtTwoPlantsAndOneAtOne(
            GameTestHelper helper) {
        WalkScenes.requireClockChangeAllowed(helper);
        WalkScenes.removeLeftoverDinosaurs(helper);
        // It is no food, and no grass spreads on it.
        PlacedBlocks blocks = new PlacedBlocks(helper).floor(Blocks.COARSE_DIRT);
        DrivenGrazer atTwo = new DrivenGrazer(helper, ON_ITS_WAY);
        DrivenGrazer atOne = new DrivenGrazer(helper, ON_ITS_WAY.south(6));
        blocks.startSequence()
                .thenExecute(() -> {
                    BlockPos first = atTwo.plant();
                    blocks.fill(first.north(), first, Blocks.SHORT_GRASS);
                    blocks.fill(atOne.plant(), atOne.plant(), Blocks.SHORT_GRASS);
                    atTwo.appears();
                    atOne.appears();
                })
                .thenWaitUntil(atTwo::findsItsPlant)
                .thenWaitUntil(atOne::findsItsPlant)
                .thenExecute(() -> {
                    atTwo.begins();
                    atOne.begins();
                })
                .thenWaitUntil(() -> {
                    atTwo.runBrain();
                    atOne.runBrain();
                    atTwo.assertEats();
                    atOne.assertEats();
                })
                .thenExecuteAfter(
                        MISSED_TICKS,
                        () -> {
                            atTwo.assertAte(0);
                            atOne.assertAte(0);
                            atTwo.runBrain();
                            atOne.runBrain();
                            atTwo.assertAte(2);
                            atOne.assertAte(1);
                        })
                .thenSucceed();
    }

    /**
     * Two animals take a bite, and each has one more plant in its reach. Before the next bite one
     * gets full by other food, as by the grass that it stands on. The other one stays hungry.
     */
    public static void aGrazerThatGetsFullAfterABiteEatsNoFurtherPlant(GameTestHelper helper) {
        WalkScenes.requireClockChangeAllowed(helper);
        WalkScenes.removeLeftoverDinosaurs(helper);
        // It is no food, and no grass spreads on it.
        PlacedBlocks blocks = new PlacedBlocks(helper).floor(Blocks.COARSE_DIRT);
        DrivenGrazer getsFull = new DrivenGrazer(helper, ON_ITS_WAY);
        DrivenGrazer staysHungry = new DrivenGrazer(helper, ON_ITS_WAY.south(6));
        blocks.startSequence()
                .thenExecute(() -> {
                    for (DrivenGrazer grazer : List.of(getsFull, staysHungry)) {
                        BlockPos first = grazer.plant();
                        blocks.fill(first.north(), first, Blocks.SHORT_GRASS);
                        grazer.appears();
                    }
                })
                .thenWaitUntil(getsFull::findsItsPlant)
                .thenWaitUntil(staysHungry::findsItsPlant)
                .thenExecute(() -> {
                    getsFull.begins();
                    staysHungry.begins();
                })
                .thenWaitUntil(() -> {
                    getsFull.runBrain();
                    staysHungry.runBrain();
                    getsFull.assertAte(1);
                    staysHungry.assertAte(1);
                })
                .thenExecute(() -> {
                    getsFull.setBar(FULL_SHARE);
                    staysHungry.setBar(VERY_HUNGRY_SHARE);
                })
                .thenWaitUntil(() -> {
                    getsFull.runBrain();
                    staysHungry.runBrain();
                    staysHungry.assertAte(1);
                })
                .thenExecute(() -> {
                    getsFull.assertEats();
                    getsFull.assertAte(0);
                    helper.assertBlockPresent(Blocks.SHORT_GRASS, getsFull.plant().north());
                    helper.assertBlockPresent(Blocks.AIR, staysHungry.plant().north());
                })
                .thenSucceed();
    }

    // A meal and a walk to food end what is their own.

    /**
     * Each animal walks to its food and eats. Meanwhile it gets a walk to another place. That one
     * is still there when the meal is over, and the animal goes. The first one is still hungry
     * then: a meal ends its own walk a little later, but not this one.
     */
    public static void aMealThatEndsKeepsTheWalkOfAnother(GameTestHelper helper) {
        WalkScenes.requireClockChangeAllowed(helper);
        WalkScenes.removeLeftoverDinosaurs(helper);
        // It is no food, and no grass spreads on it.
        PlacedBlocks blocks = new PlacedBlocks(helper).floor(Blocks.COARSE_DIRT);
        PlacedBlocks.Steps steps = blocks.startSequence();
        keepsTheWalkOfAnother(
                helper,
                steps,
                new Diner(VELOCIRAPTOR, ON_ITS_WAY, DrinkGameTests.BEYOND_POOL, true),
                () ->
                        helper.spawnItem(Items.BEEF, Vec3.atBottomCenterOf(FEEDER))
                                .setDeltaMovement(Vec3.ZERO));
        keepsTheWalkOfAnother(
                helper,
                steps,
                new Diner(GALLIMIMUS, MIDDLE, MIDDLE, false),
                () ->
                        blocks.fill(FIRST_CORNER, LAST_CORNER, Blocks.SHORT_GRASS)
                                .fill(
                                        MIDDLE.offset(-BARE_BLOCKS, 0, -BARE_BLOCKS),
                                        MIDDLE.offset(BARE_BLOCKS, 0, BARE_BLOCKS),
                                        Blocks.AIR));
        keepsTheWalkOfAnother(
                helper,
                steps,
                new Diner(VELOCIRAPTOR, ON_ITS_WAY, DrinkGameTests.BEYOND_POOL, false),
                () -> {
                    blocks.fill(FIRST_CORNER, LAST_CORNER, Blocks.AIR);
                    Vec3 place = Vec3.atBottomCenterOf(FEEDER);
                    Dinosaur dead =
                            BabyGameTests.still(helper, EntityInit.TRICERATOPS.get(), 1, place);
                    CarcassEntity.spawnFrom(dead);
                    dead.discard();
                });
        // Last: an animal that knows a feeder looks for no plant.
        keepsTheWalkOfAnother(
                helper,
                steps,
                new Diner(VELOCIRAPTOR, ON_ITS_WAY, DrinkGameTests.BEYOND_POOL, false),
                () -> blocks.openFeeder(FEEDER, Items.BEEF));
        steps.thenSucceed();
    }

    /**
     * An animal that walks to its food.
     *
     * @param numbers its species
     * @param start where it starts
     * @param goal where something else sends it while it eats
     * @param staysHungry whether its meal leaves it hungry
     */
    private record Diner(Numbers numbers, BlockPos start, BlockPos goal, boolean staysHungry) {}

    /** Adds the steps for one animal. They take it and a carcass away at the end. */
    private static void keepsTheWalkOfAnother(
            GameTestHelper helper, PlacedBlocks.Steps steps, Diner diner, Runnable placeFood) {
        Eater eater = new Eater(helper, diner.numbers);
        WalkOfAnother other = new WalkOfAnother(helper, diner.goal);
        steps.thenExecute(
                        () -> {
                            placeFood.run();
                            eater.appears(diner.start, VERY_HUNGRY_SHARE);
                            other.comesFor(eater.animal);
                        })
                .thenWaitUntil(() -> eater.assertEatsFor(1))
                .thenExecute(() -> {
                    if (!diner.staysHungry) {
                        // Then the meal ends with the round of its first bite.
                        float full = FULL_SHARE * DinoNeedsUtils.getMaxHunger(eater.animal);
                        DinoNeedsUtils.setCurrentHunger(eater.animal, full);
                        DinoNeedsUtils.updateHungryFlag(eater.animal);
                    }
                })
                .thenWaitUntil(eater::assertMealIsOver)
                .thenExecute(() -> {
                    other.assertWasKept();
                    helper.assertValueEqual(
                            DinoNeedsUtils.isHungry(eater.animal),
                            diner.staysHungry,
                            "whether it is hungry after its meal");
                })
                .thenWaitUntil(() -> other.assertIsWalked(diner.staysHungry ? HOLD_TICKS + 2 : 0))
                .thenExecute(() -> WalkScenes.removeLeftoverDinosaurs(helper));
    }

    /**
     * On their way to the feeder the animals are no longer hungry. The walk of the first one ends
     * with that. The second one has just got another walk to the same block, and it goes on.
     */
    public static void aFeederWalkDoesNotEraseAnotherWalkToTheSameBlock(GameTestHelper helper) {
        PlacedBlocks.Steps steps = prepare(helper).startSequence();
        for (boolean hasOther : new boolean[] {false, true}) {
            Eater eater = new Eater(helper, VELOCIRAPTOR);
            WalkTarget[] other = new WalkTarget[1];
            int[] walkTicks = new int[1];
            steps.thenExecute(
                            () -> {
                                fill(helper, PIECES);
                                eater.walksToTheFeeder(VERY_HUNGRY_SHARE);
                            })
                    .thenWaitUntil(() -> {
                        boolean walks = eater.wantsToWalk() && !eater.animal.stoodInLastTick();
                        walkTicks[0] += walks ? 1 : 0;
                        helper.assertTrue(
                                walkTicks[0] >= DrinkGameTests.WALKED_TICKS, "it does not walk");
                    })
                    .thenExecute(() -> {
                        WalkTarget own = eater.walk();
                        Owner walker = eater.animal.ledger().ownerOf(Slot.WALK, own);
                        helper.assertTrue(
                                walker != null && walker.kind() == Kind.NEED_WALK,
                                "its walk is not the one to the feeder");
                        if (hasOther) {
                            BlockPos spot = own.getTarget().currentBlockPosition();
                            other[0] = new WalkTarget(spot, own.getSpeedModifier(), 0);
                            BrainUtil.setMemory(
                                    eater.animal, MemoryModuleType.WALK_TARGET, other[0]);
                        }
                        float full = FULL_SHARE * DinoNeedsUtils.getMaxHunger(eater.animal);
                        DinoNeedsUtils.setCurrentHunger(eater.animal, full);
                        DinoNeedsUtils.updateHungryFlag(eater.animal);
                    })
                    .thenExecuteAfter(
                            1,
                            () -> {
                                helper.assertFalse(
                                        BrainUtil.hasMemory(
                                                eater.animal,
                                                MemoryModuleTypeInit.HAS_FOUND_FEEDER.get()),
                                        "the walk to the feeder goes on");
                                helper.assertTrue(
                                        eater.walk() == other[0],
                                        "it has the walk " + eater.walk() + ", not " + other[0]);
                            });
            if (hasOther) {
                steps.thenWaitUntil(() -> {
                    Vec3 food = helper.absoluteVec(Vec3.atBottomCenterOf(FEEDER));
                    double away = eater.animal.position().distanceTo(food);
                    helper.assertTrue(
                            away <= AT_FEEDER_BLOCKS, "it is " + away + " blocks from the feeder");
                });
            }
            steps.thenExecute(() -> eater.animal.discard());
        }
        steps.thenSucceed();
    }

    /**
     * Four animals drink and eat at the same time. The ledger of one drinker and of one eater hears
     * that their activity is left: each gets what it earned. Then something else gives all four a
     * walk, a clip and their source anew, and then each behaviour stops. The stop of a behaviour
     * that was let go changes none of these. The stop of the two others forgets the source, as
     * before.
     */
    public static void theStopOfARunThatWasReleasedLeavesANewerWalkSourceAndVariantAlone(
            GameTestHelper helper) {
        PlacedBlocks blocks =
                prepareTwoFeeders(helper)
                        .water(POOL.getX(), POOL.getZ())
                        .water(SECOND_POOL.getX(), SECOND_POOL.getZ());
        DrivenDrinker cutDrinker = new DrivenDrinker(helper, POOL);
        DrivenDrinker drinker = new DrivenDrinker(helper, SECOND_POOL);
        SkippingEater cutEater = new SkippingEater(helper, FEEDER, 1);
        SkippingEater eater = new SkippingEater(helper, SECOND_FEEDER, 1);
        NewThings[] things = new NewThings[4];
        blocks.startSequence()
                .thenExecute(() -> {
                    cutDrinker.appears();
                    drinker.appears();
                    cutEater.appears(PIECES, VERY_HUNGRY_SHARE);
                    eater.appears(PIECES, VERY_HUNGRY_SHARE);
                })
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            cutDrinker.begins();
                            drinker.begins();
                            cutEater.begins();
                            eater.begins();
                        })
                .thenWaitUntil(() -> {
                    cutDrinker.runBrain();
                    drinker.runBrain();
                    cutEater.brainTick();
                    eater.brainTick();
                    cutDrinker.assertDrinks();
                    drinker.assertDrinks();
                    cutEater.assertEats();
                    eater.assertEats();
                })
                .thenExecuteAfter(
                        ONE_BITE_DUE_TICKS,
                        () -> {
                            double drunk = drinker.pointsOf(ONE_BITE_DUE_TICKS - BLEND_TICKS);
                            double tick = drinker.pointsOf(1);
                            cutDrinker.assertRoseBy(0, 0);
                            cutEater.assertAte(0);
                            cutDrinker.leavesItsActivity();
                            cutEater.leavesItsActivity();
                            cutDrinker.assertRoseBy(drunk, tick);
                            cutEater.assertAte(1);

                            MemoryModuleType<BlockPos> water =
                                    MemoryModuleTypeInit.HAS_FOUND_WATER.get();
                            MemoryModuleType<BlockPos> feeder =
                                    MemoryModuleTypeInit.HAS_FOUND_FEEDER.get();
                            things[0] = new NewThings(helper, cutDrinker.animal(), water, POOL);
                            things[1] = new NewThings(helper, drinker.animal(), water, SECOND_POOL);
                            things[2] = new NewThings(helper, cutEater.animal, feeder, FEEDER);
                            things[3] = new NewThings(helper, eater.animal, feeder, SECOND_FEEDER);
                            cutDrinker.stops();
                            drinker.stops();
                            cutEater.isCut();
                            eater.isCut();
                            things[0].assertAreLeft();
                            things[2].assertAreLeft();
                            cutDrinker.assertRoseBy(drunk, tick);
                            cutEater.assertAte(1);

                            things[1].assertOnlyTheWalkIsLeft();
                            things[3].assertOnlyTheWalkIsLeft();
                            drinker.assertRoseBy(drunk, tick);
                            eater.assertAte(0);
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            cutDrinker.leavesItsActivity();
                            cutEater.leavesItsActivity();
                            drinker.leavesItsActivity();
                            eater.leavesItsActivity();
                            double drunk = drinker.pointsOf(ONE_BITE_DUE_TICKS - BLEND_TICKS);
                            cutDrinker.assertRoseBy(drunk, drinker.pointsOf(1));
                            drinker.assertRoseBy(drunk, drinker.pointsOf(1));
                            cutEater.assertAte(1);
                            eater.assertAte(0);
                        })
                .thenSucceed();
    }

    /** A walk, a clip and a source that an animal gets while its drink or its meal still runs. */
    private static final class NewThings {
        /** No drink and no meal of these animals has this clip. */
        private static final byte CLIP = 9;

        private final GameTestHelper helper;
        private final Dinosaur animal;
        private final MemoryModuleType<BlockPos> memory;
        private final BlockPos source;
        private final WalkTarget walk;

        /** Gives the animal all three. */
        NewThings(
                GameTestHelper helper,
                Dinosaur animal,
                MemoryModuleType<BlockPos> memory,
                BlockPos source) {
            this.helper = helper;
            this.animal = animal;
            this.memory = memory;
            this.source = helper.absolutePos(source);
            this.walk = new WalkTarget(helper.absolutePos(MIDDLE), 1, 0);
            BrainUtil.setMemory(animal, MemoryModuleType.WALK_TARGET, this.walk);
            BrainUtil.setMemory(animal, memory, this.source);
            animal.getEntityData().set(Dinosaur.ACTION_VARIANT, CLIP);
        }

        /** As the stop of a run that was let go leaves them. */
        void assertAreLeft() {
            this.assertWalkIsLeft();
            this.helper.assertTrue(
                    BrainUtil.getMemory(this.animal, this.memory) == this.source,
                    "the stop took its source away");
            this.helper.assertValueEqual(
                    this.animal.getEntityData().get(Dinosaur.ACTION_VARIANT), CLIP, "its clip");
        }

        /** As the stop of any other run leaves them. */
        void assertOnlyTheWalkIsLeft() {
            this.assertWalkIsLeft();
            this.helper.assertFalse(
                    BrainUtil.hasMemory(this.animal, this.memory), "it still knows its source");
            this.helper.assertValueEqual(this.animal.actionVariant(), -1, "its clip");
        }

        private void assertWalkIsLeft() {
            this.helper.assertTrue(
                    BrainUtil.getMemory(this.animal, MemoryModuleType.WALK_TARGET) == this.walk,
                    "the stop took its walk away");
        }
    }

    // The body.

    /**
     * It gets thirsty in its meal, with water some blocks behind it. It does not turn to the water
     * before the meal is over.
     */
    public static void aThirstyAnimalEndsItsMealBeforeItWalksOff(GameTestHelper helper) {
        int poolX = FEEDER.getX() - 8;
        PlacedBlocks blocks = prepare(helper).water(poolX, FEEDER.getZ());
        Eater eater = new Eater(helper, TYRANNOSAURUS);
        blocks.startSequence()
                .thenExecute(() -> {
                    fill(helper, PIECES);
                    eater.standsAtTheFeeder(HUNGRY_SHARE);
                    eater.held = null;
                })
                .thenWaitUntil(() -> eater.assertEatsFor(BEFORE_A_BITE_TICKS))
                .thenExecute(() -> {
                    float half = DinoNeedsUtils.getMaxThirst(eater.animal) / 2;
                    DinoNeedsUtils.setCurrentThirst(eater.animal, half);
                    BrainUtil.setMemory(eater.animal, MemoryModuleTypeInit.IS_THIRSTY.get(), true);
                    BrainUtil.setMemory(
                            eater.animal,
                            MemoryModuleTypeInit.HAS_FOUND_WATER.get(),
                            helper.absolutePos(new BlockPos(poolX, 0, FEEDER.getZ())));
                })
                .thenWaitUntil(eater::assertHasEaten)
                .thenExecute(() -> {
                    eater.assertAteWholeRounds();
                    helper.assertTrue(
                            eater.blocksInMeal < 0.05,
                            "it went " + eater.blocksInMeal + " blocks in its meal");
                    helper.assertTrue(
                            eater.turnInMeal <= MOST_TURN_IN_MEAL,
                            "it turned " + eater.turnInMeal + " degrees in its meal");
                })
                .thenWaitUntil(
                        () -> helper.assertTrue(eater.animal.isDrinking(), "it does not drink"))
                .thenSucceed();
    }

    /** It walks to the feeder, eats, stands there for a while and strolls again. */
    public static void itStaysAndLeavesForward(GameTestHelper helper) {
        eachSpecies(
                helper,
                (steps, eater) ->
                        steps.thenExecute(() -> eater.walksToTheFeeder(HUNGRY_SHARE))
                                .thenWaitUntil(() -> {
                                    eater.assertHasEaten();
                                    helper.assertTrue(
                                            eater.standsTicks > 0
                                                    && eater.ticksAfter >= FORWARD_TICKS,
                                            eater.name() + " does not stroll");
                                })
                                .thenExecute(eater::assertStayedAndLeftForward));
    }

    /**
     * The pause between two strolls hides the stays of the species files. Here both stays are
     * longer than any pause, so only they can keep the animal there.
     */
    public static void aLongStayAfterAMealAndADrinkKeepsTheAnimalThere(GameTestHelper helper) {
        RecordChange record = new RecordChange(helper, VELOCIRAPTOR.type.get());
        PlacedBlocks blocks = prepare(helper).water(POOL_AT_FEEDER.getX(), POOL_AT_FEEDER.getZ());
        Eater eater = new Eater(helper, VELOCIRAPTOR);
        Runnable staysThere =
                record.step(() -> helper.assertFalse(eater.wantsToWalk(), "it leaves too early"));
        blocks.startSequence()
                .thenExecute(
                        record.step(() -> {
                            record.setStays(LONG_STAY_TICKS);
                            fill(helper, PIECES);
                            eater.standsAtTheFeeder(HUNGRY_SHARE);
                        }))
                .thenWaitUntil(eater::assertHasEaten)
                .thenExecuteFor(LONG_STAY_TICKS - 20, staysThere)
                .thenExecute(
                        record.step(() -> {
                            // The water is beside it, so it has to walk a curve to face it.
                            eater.held = null;
                            TestSwimmer.makeThirsty(
                                    eater.animal, helper.absolutePos(POOL_AT_FEEDER));
                        }))
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                DinoNeedsUtils.isThirstFull(eater.animal)
                                        && !eater.animal.isDrinking(),
                                "it is not done with its drink"))
                .thenExecuteFor(LONG_STAY_TICKS - 20, staysThere)
                .thenWaitUntil(
                        () -> helper.assertTrue(eater.wantsToWalk(), "it does not stroll again"))
                .thenExecute(record::restore)
                .thenSucceed();
    }

    // Helpers.

    /** Sets the morning and places an empty feeder, on a floor with no grass to eat. */
    private static PlacedBlocks prepare(GameTestHelper helper) {
        WalkScenes.requireClockChangeAllowed(helper);
        WalkScenes.removeLeftoverDinosaurs(helper);
        PlacedBlocks blocks = new PlacedBlocks(helper).stoneFloor().meatFeeder(FEEDER);
        feeder(helper).clearContent();
        feeder(helper).dispenseFood();
        return blocks;
    }

    /** {@link #prepare} with a second feeder, for two animals that eat at the same time. */
    private static PlacedBlocks prepareTwoFeeders(GameTestHelper helper) {
        return prepare(helper).meatFeeder(SECOND_FEEDER);
    }

    /** Runs the steps for one species after the other, each at a full feeder. */
    private static void eachSpecies(
            GameTestHelper helper, BiConsumer<PlacedBlocks.Steps, Eater> scene) {
        PlacedBlocks.Steps steps = prepare(helper).startSequence();
        for (Numbers numbers : SPECIES) {
            Eater eater = new Eater(helper, numbers);
            steps.thenExecute(() -> fill(helper, numbers.food, PIECES));
            scene.accept(steps, eater);
            steps.thenExecute(() -> eater.animal.discard());
        }
        steps.thenSucceed();
    }

    private static DinosaurFeederBlockEntity feeder(GameTestHelper helper) {
        return helper.getBlockEntity(FEEDER, DinosaurFeederBlockEntity.class);
    }

    private static void fill(GameTestHelper helper, int pieces) {
        fill(helper, Items.BEEF, pieces);
    }

    /** A hunter hunts when its feeder does not show its food. */
    private static void fill(GameTestHelper helper, Item food, int pieces) {
        feeder(helper).setItem(0, new ItemStack(food, pieces));
        feeder(helper).setTexture(true);
    }

    private static void assertLeft(GameTestHelper helper, int pieces) {
        helper.assertValueEqual(
                feeder(helper).getItem(0).getCount(), pieces, "the food in the feeder");
    }

    /**
     * A Velociraptor at a feeder of its own, whose brain runs in each so many ticks. It has no AI,
     * so the meal that the test drives is all that it does.
     */
    private static final class SkippingEater {
        private final GameTestHelper helper;
        private final BlockPos feederPos;
        private final int stride;
        private final EatFromMeatFeeder<Dinosaur> meal = new EatFromMeatFeeder<>(Activity.IDLE);
        private @Nullable Dinosaur animal;
        private int pieces;
        private float firstBar;

        /** The ticks since the start of its meal. */
        private int ticks;

        SkippingEater(GameTestHelper helper, BlockPos feederPos, int stride) {
            this.helper = helper;
            this.feederPos = feederPos;
            this.stride = stride;
        }

        /** It stands at its feeder, which holds so many pieces of beef. */
        void appears(int beef, float hungerShare) {
            this.helper.setTime(DrinkGameTests.MORNING);
            this.pieces = beef;
            this.box().clearContent();
            this.box().setItem(0, new ItemStack(Items.BEEF, beef));
            this.box().setTexture(true);

            CompoundTag needs = DrinkGameTests.savedNeeds(DrinkGameTests.FULL_PERCENT);
            needs.putFloat(HUNGER_BAR_KEY, 100 * hungerShare);
            this.animal =
                    WalkScenes.loadDinosaur(
                            this.helper, VELOCIRAPTOR.type.get(), needs, this.feederPos.west(3));
            this.animal.setNoAi(true);
            WalkScenes.face(this.animal, Direction.EAST.toYRot());
            double away = SIDE_BLOCKS + this.animal.bodyBox().width() / 2.0;
            Vec3 food = Vec3.atBottomCenterOf(this.feederPos);
            this.animal.setPos(this.helper.absoluteVec(food.subtract(away, 0, 0)));
        }

        /** Starts the meal. The first tick of the animal has set its bars. */
        void begins() {
            this.firstBar = DinoNeedsUtils.getCurrentHunger(this.animal);
            BrainUtil.setMemory(
                    this.animal,
                    MemoryModuleTypeInit.HAS_FOUND_FEEDER.get(),
                    this.helper.absolutePos(this.feederPos));
            ServerLevel level = this.helper.getLevel();
            this.helper.assertTrue(
                    this.meal.tryStart(level, this.animal, level.getGameTime()),
                    "the meal does not start");
        }

        /** One tick of the world. The brain runs in each {@link #stride}th of them. */
        void brainTick() {
            if (this.meal.getStatus() != Behavior.Status.RUNNING) {
                return;
            }
            this.ticks++;
            if (this.ticks % this.stride == 0) {
                ServerLevel level = this.helper.getLevel();
                this.meal.tickOrStop(level, this.animal, level.getGameTime());
            }
        }

        /** As when the animal leaves the activity of the meal. */
        void isCut() {
            ServerLevel level = this.helper.getLevel();
            this.meal.doStop(level, this.animal, level.getGameTime());
        }

        /** The ledger of the animal hears that the activity of the meal is left. */
        void leavesItsActivity() {
            long now = this.helper.getLevel().getGameTime();
            this.animal.ledger().release(Activity.IDLE, now, (slot, value) -> {});
        }

        /** The points that its bar rose by; 0 before the meal. */
        float rise() {
            return this.ticks == 0
                    ? 0
                    : DinoNeedsUtils.getCurrentHunger(this.animal) - this.firstBar;
        }

        void assertEats() {
            this.helper.assertTrue(this.animal.isEating(), "its clip does not play yet");
        }

        void assertIsDone() {
            this.helper.assertTrue(
                    this.ticks > 0 && this.meal.getStatus() == Behavior.Status.STOPPED,
                    "the meal is not over");
        }

        /** So many pieces went from the feeder, and all of them into the bar. */
        void assertAte(int eaten) {
            this.assertLeft(this.pieces - eaten);
            this.assertRoseBy(eaten * BEEF_POINTS);
        }

        void assertLeft(int beef) {
            this.helper.assertValueEqual(
                    this.box().getItem(0).getCount(),
                    beef,
                    "the beef at the brain of stride " + this.stride);
        }

        void assertRoseBy(float points) {
            GrowthGameTests.assertNear(
                    this.helper,
                    this.rise(),
                    points,
                    0.01,
                    "the food of the brain of stride " + this.stride);
        }

        private DinosaurFeederBlockEntity box() {
            return this.helper.getBlockEntity(this.feederPos, DinosaurFeederBlockEntity.class);
        }
    }

    /**
     * A Gallimimus with a plant before it, whose brain runs when the test says so. It has no AI, so
     * the meal is all that it does.
     */
    private static final class DrivenGrazer {
        /** From the animal to its plant, in blocks to the east. */
        private static final int PLANT_BLOCKS = 2;

        /** How far to each side an animal looks for plants. */
        private static final int LOOK_BLOCKS = 12;

        private final GameTestHelper helper;
        private final BlockPos pos;
        private final GrazePlant<Dinosaur> meal = new GrazePlant<>(Activity.IDLE);
        private final WalkToPlant<Dinosaur> look =
                new WalkToPlant<>(this.meal, new Owner(Activity.IDLE, Kind.NEED_WALK));
        private @Nullable Dinosaur animal;
        private float firstBar;

        DrivenGrazer(GameTestHelper helper, BlockPos pos) {
            this.helper = helper;
            this.pos = pos;
        }

        /** The place of its first plant. */
        BlockPos plant() {
            return this.pos.east(PLANT_BLOCKS);
        }

        void appears() {
            this.helper.setTime(DrinkGameTests.MORNING);
            CompoundTag needs = DrinkGameTests.savedNeeds(DrinkGameTests.FULL_PERCENT);
            needs.putFloat(HUNGER_BAR_KEY, 100 * VERY_HUNGRY_SHARE);
            this.animal =
                    WalkScenes.loadDinosaur(this.helper, GALLIMIMUS.type.get(), needs, this.pos);
            this.animal.setNoAi(true);
            WalkScenes.face(this.animal, Direction.EAST.toYRot());
        }

        /**
         * Fails until the tick in which the animal may look for a plant, one in each 40. A look
         * reads random columns, so the test picks a seed whose first column is that of its plant.
         */
        void findsItsPlant() {
            RandomSource random = this.animal.getRandom();
            long seed = 0;
            while (!isFirstColumnAtThePlant(random, seed)) {
                seed++;
            }
            random.setSeed(seed);
            ServerLevel level = this.helper.getLevel();
            this.helper.assertTrue(
                    this.look.tryStart(level, this.animal, level.getGameTime()),
                    "it finds no plant yet");
        }

        private static boolean isFirstColumnAtThePlant(RandomSource random, long seed) {
            random.setSeed(seed);
            int east = Mth.nextInt(random, -LOOK_BLOCKS, LOOK_BLOCKS);
            int south = Mth.nextInt(random, -LOOK_BLOCKS, LOOK_BLOCKS);
            return east == PLANT_BLOCKS && south == 0;
        }

        void begins() {
            this.firstBar = DinoNeedsUtils.getCurrentHunger(this.animal);
            ServerLevel level = this.helper.getLevel();
            this.helper.assertTrue(
                    this.meal.tryStart(level, this.animal, level.getGameTime()),
                    "the meal does not start");
        }

        void runBrain() {
            ServerLevel level = this.helper.getLevel();
            this.meal.tickOrStop(level, this.animal, level.getGameTime());
        }

        void assertEats() {
            this.helper.assertTrue(this.animal.isEating(), "it does not eat yet");
        }

        /** Gives it a new bar, from which {@link #assertAte} counts. */
        void setBar(float hungerShare) {
            this.firstBar = DinoNeedsUtils.getMaxHunger(this.animal) * hungerShare;
            DinoNeedsUtils.setCurrentHunger(this.animal, this.firstBar);
            DinoNeedsUtils.updateHungryFlag(this.animal);
        }

        /** So many plants went into its bar. */
        void assertAte(int plants) {
            GrowthGameTests.assertNear(
                    this.helper,
                    DinoNeedsUtils.getCurrentHunger(this.animal) - this.firstBar,
                    plants * PLANT_POINTS,
                    0.01,
                    "the food of the animal at " + this.pos);
        }
    }

    /** An animal of one species at its meal, and what a client sees of it in each tick. */
    private static final class Eater {
        private final GameTestHelper helper;
        private final Numbers numbers;
        private @Nullable Dinosaur animal;

        /** Where the test holds the animal; null for one that walks as it wants. */
        private @Nullable Vec3 held;

        private Vec3 last = Vec3.ZERO;
        private float firstBar;
        private float bar;

        // Of the first meal.
        private int meals;
        private int eatTicks;
        private int variant;
        private double blocksInMeal;
        private float yawAtFirst;
        private float turnInMeal;

        /** The ticks from the start of the pose to each bite. */
        private final List<Integer> bites = new ArrayList<>();

        // After the first meal.
        private int ticksAfter;
        private int standsTicks;
        private double blocksBack;
        private boolean looksBack;

        Eater(GameTestHelper helper, Numbers numbers) {
            this.helper = helper;
            this.numbers = numbers;
            helper.onEachTick(this::watch);
        }

        void standsAtTheFeeder(float hungerShare) {
            this.appears(ON_ITS_WAY, hungerShare);
            WalkScenes.face(this.animal, Direction.EAST.toYRot());
            this.standsBeside(FEEDER, SIDE_BLOCKS);
            this.showFeeder();
        }

        void walksToTheFeeder(float hungerShare) {
            this.appears(ON_ITS_WAY, hungerShare);
            this.showFeeder();
        }

        /** Returns the food, which stays where it is. */
        ItemEntity standsAtFoodOnTheGround(Item item, int count) {
            this.appears(ON_ITS_WAY, VERY_HUNGRY_SHARE);
            WalkScenes.face(this.animal, Direction.EAST.toYRot());
            this.standsBeside(FEEDER, SIDE_BLOCKS);
            Vec3 place = Vec3.atBottomCenterOf(FEEDER);
            ItemEntity food = this.helper.spawnItem(item, place);
            food.setItem(new ItemStack(item, count));
            food.setDeltaMovement(Vec3.ZERO);
            food.setPos(this.helper.absoluteVec(place));
            BrainUtil.setMemory(this.animal, MemoryModuleType.NEAREST_VISIBLE_WANTED_ITEM, food);
            return food;
        }

        /** Each species starts in the morning, before the sleep windows. */
        private void appears(BlockPos pos, float hungerShare) {
            this.helper.setTime(DrinkGameTests.MORNING);
            CompoundTag needs = DrinkGameTests.savedNeeds(DrinkGameTests.FULL_PERCENT);
            // The first tick fills a bar that the data does not name.
            needs.putFloat(HUNGER_BAR_KEY, 100 * hungerShare);
            this.animal = WalkScenes.loadDinosaur(this.helper, this.numbers.type.get(), needs, pos);
            this.last = this.animal.position();
        }

        /** Holds the animal to the west of a block, its side this far from the middle of it. */
        void standsBeside(BlockPos food, double sideBlocks) {
            double away = sideBlocks + this.animal.bodyBox().width() / 2.0;
            this.held = this.helper.absoluteVec(Vec3.atBottomCenterOf(food).subtract(away, 0, 0));
            this.animal.setPos(this.held);
            this.last = this.held;
        }

        /** Spares the wait for the sensor. */
        private void showFeeder() {
            BrainUtil.setMemory(
                    this.animal,
                    MemoryModuleTypeInit.HAS_FOUND_FEEDER.get(),
                    this.helper.absolutePos(FEEDER));
        }

        /** One tick, after the tick of the animal. */
        private void watch() {
            if (this.animal == null || this.animal.isRemoved()) {
                return;
            }
            if (this.animal.tickCount == 1) {
                // The first tick turned the percents of the data into points.
                this.firstBar = DinoNeedsUtils.getCurrentHunger(this.animal);
                this.bar = this.firstBar;
            }
            Vec3 move = this.animal.position().subtract(this.last);
            boolean isEating = this.animal.isEating();
            if (isEating && (this.meals == 0 || this.ticksAfter > 0 && this.meals == 1)) {
                this.meals++;
                this.variant = this.animal.actionVariant();
            }
            if (this.meals == 1 && isEating) {
                this.watchMeal(move);
            } else if (this.meals == 1) {
                this.watchAfter(move);
            }
            if (this.held != null) {
                this.animal.setPos(this.held);
            }
            this.last = this.animal.position();
        }

        private void watchMeal(Vec3 move) {
            float now = DinoNeedsUtils.getCurrentHunger(this.animal);
            if (now > this.bar) {
                this.bites.add(this.eatTicks);
                this.bar = now;
            }
            // The first tick of the pose tells of the tick before it.
            this.blocksInMeal += this.eatTicks == 0 ? 0 : move.horizontalDistance();
            if (this.eatTicks == 0) {
                this.yawAtFirst = this.animal.yBodyRot;
            }
            float turn = Mth.degreesDifferenceAbs(this.yawAtFirst, this.animal.yBodyRot);
            this.turnInMeal = Math.max(this.turnInMeal, turn);
            this.eatTicks++;
        }

        private void watchAfter(Vec3 move) {
            this.ticksAfter++;
            if (this.ticksAfter <= FORWARD_TICKS) {
                Vec3 facing = Vec3.directionFromRotation(0, this.animal.yBodyRot);
                this.blocksBack += Math.max(0, -move.dot(facing));
                this.looksBack |=
                        BrainUtil.getMemory(this.animal, MemoryModuleType.LOOK_TARGET)
                                        instanceof BlockPosTracker look
                                && look.currentBlockPosition()
                                        .equals(this.helper.absolutePos(FEEDER));
            }
            if (this.standsTicks == 0 && this.wantsToWalk()) {
                this.standsTicks = this.ticksAfter - 1;
            }
        }

        /** One tick of an animal that others hold back. */
        void trembles() {
            double side = this.animal.tickCount % 2 == 0 ? TREMBLE_BLOCKS : -TREMBLE_BLOCKS;
            this.held = this.held.add(0, 0, side);
            this.animal.setPos(this.held);
        }

        boolean wantsToWalk() {
            return this.walk() != null;
        }

        private @Nullable WalkTarget walk() {
            return BrainUtil.getMemory(this.animal, MemoryModuleType.WALK_TARGET);
        }

        void assertEatsFor(int ticks) {
            this.helper.assertTrue(this.eatTicks >= ticks, this.name() + " does not eat");
        }

        void assertMealIsOver() {
            this.helper.assertTrue(this.ticksAfter > 0, this.name() + " is not done");
        }

        /** The first meal is over, and the animal is full. */
        void assertHasEaten() {
            this.assertMealIsOver();
            this.helper.assertFalse(
                    DinoNeedsUtils.isHungry(this.animal), this.name() + " is still hungry");
            this.helper.assertValueEqual(
                    this.animal.actionVariant(), -1, "the clip of " + this.name() + " after it");
        }

        void assertAteNothing() {
            this.assertEndedAfter(0);
        }

        /** It eats no more, and it has eaten this many pieces of beef. */
        void assertEndedAfter(int pieces) {
            this.helper.assertFalse(this.animal.isEating(), this.name() + " eats on");
            this.assertRoseBy(pieces * BEEF_POINTS);
        }

        void assertRoseBy(float points) {
            float rise = DinoNeedsUtils.getCurrentHunger(this.animal) - this.firstBar;
            this.assertNear(rise, points, 0.01, "the food in its bar");
        }

        void assertPieces(int pieces) {
            this.helper.assertValueEqual(this.bites.size(), pieces, "the pieces of " + this.name());
        }

        void assertBiteTimes() {
            for (int i = 0; i < this.bites.size(); i++) {
                int expected = this.blendTicks() + (i + 1) * BITE_TICKS;
                this.assertNear(this.bites.get(i), expected, 1, "the ticks to bite " + (i + 1));
            }
        }

        /** The round with the last bite is the last round. */
        void assertAteWholeRounds() {
            int clipTicks = this.clipTicks();
            int rounds = Math.ceilDiv(this.bites.size() * BITE_TICKS, clipTicks);
            int expected = this.blendTicks() + rounds * clipTicks;
            this.assertNear(this.eatTicks, expected, 1, "the ticks in which it eats");
        }

        void assertStayedAndLeftForward() {
            int most = Math.max(STROLL_AGAIN_TICKS, this.numbers.mostStay + 20);
            this.helper.assertTrue(
                    this.standsTicks >= this.numbers.leastStay && this.standsTicks <= most,
                    this.name() + " stands for " + this.standsTicks + " ticks at its food");
            this.helper.assertTrue(
                    this.blocksBack <= 0.05, this.name() + " went back " + this.blocksBack);
            this.helper.assertFalse(this.looksBack, this.name() + " looks at its food");
        }

        private void assertNear(double actual, double expected, double tolerance, String what) {
            GrowthGameTests.assertNear(
                    this.helper, actual, expected, tolerance, what + ", " + this.name());
        }

        private String name() {
            return this.animal.drawnModel().getPath();
        }

        private int blendTicks() {
            return this.variant < 0 ? 0 : BLEND_TICKS;
        }

        /** The length of the clip that the server picked, from the animation files. */
        private int clipTicks() {
            return switch (this.name()) {
                case "brachiosaurus", "brachiosaurus_sorna" -> 137;
                case "dilophosaurus" -> 72;
                case "gallimimus" -> BITE_TICKS;
                case "parasaurolophus" -> 112;
                case "triceratops" -> 134;
                case "tyrannosaurus_rex", "tyrannosaurus_rex_male" -> this.variant == 0 ? 150 : 78;
                case "velociraptor", "velociraptor_sorna" -> 80;
                default -> throw new IllegalStateException("No eat clip known for " + this.name());
            };
        }
    }
}
