package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.DinoActivity;
import net.dumbcode.projectnublar.api.dinosaur.PlantFood;
import net.dumbcode.projectnublar.block.entity.DinosaurFeederBlockEntity;
import net.dumbcode.projectnublar.entity.dinosaur.ActReach;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.FoodFinds;
import net.dumbcode.projectnublar.entity.dinosaur.ai.task.GrazeReads;
import net.dumbcode.projectnublar.entity.dinosaur.ai.task.GrazeScan;
import net.dumbcode.projectnublar.entity.dinosaur.ai.task.Rest;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Kind;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Owner;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Slot;
import net.dumbcode.projectnublar.gametest.BodyRuleGameTests.At;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * GameTests of the plants that a plant eater eats where they grow (F1.15): grass, flowers and
 * leaves go, the bar rises, and an animal that only stands on grass gets a little.
 *
 * <p>The needs of each animal change only by what it eats ({@link DrinkGameTests#savedNeeds}), and
 * no animal strolls off. The floor of each arena is of grass blocks. A test with other plants puts
 * a floor of coarse dirt there, on which no grass spreads. The tests set the clock of the world, so
 * each has an environment of its own.
 */
public final class GrazeGameTests {
    private static final int FLOOR_Y = LandPathGameTests.FLOOR_Y;
    private static final int ROW = LandPathGameTests.MIDDLE_ROW;

    /** The first and the last free row of the arena. */
    private static final int FIRST = 1;

    private static final int LAST = 22;

    private static final BlockPos START = new BlockPos(5, FLOOR_Y, ROW);

    /** The plants of the ground that a Triceratops eats. */
    private static final TagKey<Block> LOW_PLANTS =
            TagKey.create(Registries.BLOCK, Constants.modLoc("diet/triceratops"));

    /** The save key of the hunger bar. The data names no maximum, so it holds percents. */
    private static final String HUNGER_BAR_KEY = "hunger_bar";

    private static final float HUNGRY_PERCENT = 50;

    /** Not hungry, and with room for more. */
    private static final float FED_PERCENT = 80;

    /** No animal strolls in this time, longer than any test. */
    private static final int NO_STROLL_TICKS = 10_000;

    /** From the first look of a Triceratops to a bar above 90 percent. */
    private static final int FULL_TICKS = 1_200;

    /** Ten bites of an animal that stands on grass, one each 600 ticks. */
    private static final int STANDING_TICKS = 6_000;

    /** The time in which a meat eater must eat no plant. */
    private static final int MEAT_EATER_TICKS = 2_400;

    /** Five looks for leaves, one each 40 ticks, and the next one. */
    private static final int FIVE_LOOKS_TICKS = 200;

    /**
     * Two walks to leaves with no way, of up to 500 ticks each, with the looks before them, and the
     * way to the grass. Before, it had no grass after two minutes.
     */
    private static final int LEAVES_BEHIND_FENCE_TICKS = 1_800;

    /** In the middle of a pen, 9 blocks from the leaves behind the fence. */
    private static final BlockPos IN_THE_PEN = new BlockPos(7, FLOOR_Y, ROW);

    /** The leaves of the low tree, and of the high one, above the floor. */
    private static final int LOW_LEAVES = 5;

    private static final int HIGH_LEAVES = 13;

    /** Half of a bar of 160, and three leaves of 6 points: 0.6125. */
    private static final float THREE_LEAVES_SHARE = 0.61F;

    /** An animal keeps a failed plant for 600 ticks. */
    private static final int LEFT_ALONE_TICKS = 500;

    /** Water in the floor, 15 blocks from an animal and beside no fern. */
    private static final BlockPos FAR_WATER = new BlockPos(19, FLOOR_Y - 1, 15);

    /** The way to that water, and before it one walk to a fern. */
    private static final int DRINK_TICKS = 800;

    /**
     * The middle of the arena. A look for plants from here reaches no other arena. Near a wall it
     * does, and the animal walks to the grass there again and again.
     */
    private static final BlockPos MIDDLE = new BlockPos(11, FLOOR_Y, ROW);

    /** The ferns stand farther than this from the middle, so an animal there has to walk to one. */
    private static final int BARE_BLOCKS = 5;

    /** The walk to a plant 12 blocks away, and some room. */
    private static final int GIVE_UP_TICKS = 400;

    /** The behaviours run in each tick, so two would do. */
    private static final int FORGET_TICKS = 5;

    /** The day of the save data, when the night of a Gallimimus begins. */
    private static final long EVENING = DrinkGameTests.MORNING + 15_500;

    /** An animal that is down gets up for its food below 25 percent. */
    private static final float URGENT_PERCENT = 20;

    private static final int WHEAT_STACK = 64;

    /**
     * A place for each phase of a refresh of the gates, 4 blocks and more from the next one. A look
     * from any of them reaches no other arena.
     */
    private static final List<BlockPos> APART =
            List.of(
                    MIDDLE,
                    new BlockPos(7, FLOOR_Y, 8),
                    new BlockPos(15, FLOOR_Y, 8),
                    new BlockPos(7, FLOOR_Y, 16),
                    new BlockPos(15, FLOOR_Y, 16));

    /** One refresh of the gates, and 2 ticks: so a look that waits for a refresh comes too late. */
    private static final int NO_ROOM_TICKS = 7;

    private static final int ANIMALS = 100;

    private static final int COST_TICKS = 600;

    /** The looks of an animal that must find none of the grass below other blocks. */
    private static final int LOOKS_FOR_NOTHING = 5;

    /** The fence of the pen with no open grass, in blocks from its middle. */
    private static final int WIDE_PEN_BLOCKS = 9;

    /**
     * How far from the middle grass is opened in that pen. More than a fifth of the columns of a
     * look lie there, and each one is so far from the fence that the animal has room to turn.
     */
    private static final int OPEN_BLOCKS = 6;

    /** What shuts the top of a grass block, and lets the light through, so the grass stays. */
    private static final List<Block> COVERS =
            List.of(Blocks.OAK_FENCE, Blocks.COBBLESTONE_WALL, Blocks.OAK_FENCE_GATE, Blocks.GLASS);

    /** What stands or lies on a grass block and leaves its top open. */
    private static final List<Block> LEAVE_OPEN =
            List.of(
                    Blocks.AIR,
                    Blocks.SHORT_GRASS,
                    Blocks.DANDELION,
                    Blocks.TORCH,
                    Blocks.STONE_PRESSURE_PLATE,
                    Blocks.SNOW,
                    Blocks.MOSS_CARPET,
                    Blocks.GLASS_PANE,
                    Blocks.FLOWER_POT);

    private GrazeGameTests() {
        throw new AssertionError("No GrazeGameTests instances");
    }

    // Plants of the ground.

    /** Seven bites take it from 50 to above 90 percent. */
    public static void aHungryTriceratopsEatsTheGrass(GameTestHelper helper) {
        PlacedBlocks blocks = meadow(helper);
        Dinosaur triceratops = hungry(helper, EntityInit.TRICERATOPS.get(), MIDDLE);
        int before = countPlants(helper);
        blocks.startSequence()
                .thenWaitUntil(() -> assertFull(helper, triceratops))
                .thenExecute(() -> {
                    assertInTime(helper, FULL_TICKS);
                    int eaten = before - countPlants(helper);
                    helper.assertTrue(eaten >= 3, "only " + eaten + " plants are gone");
                })
                .thenSucceed();
    }

    /** It is fed in the same way. */
    public static void withGriefingOffThePlantStays(GameTestHelper helper) {
        PlacedBlocks blocks = meadow(helper);
        ServerLevel level = helper.getLevel();
        setMobGriefing(level, false);
        TestCleanup.atEnd(helper, () -> setMobGriefing(level, true));
        Dinosaur triceratops = hungry(helper, EntityInit.TRICERATOPS.get(), MIDDLE);
        int before = countPlants(helper);
        blocks.startSequence()
                .thenWaitUntil(() -> assertFull(helper, triceratops))
                .thenExecute(() -> {
                    assertInTime(helper, FULL_TICKS);
                    helper.assertValueEqual(countPlants(helper), before, "the plants");
                })
                .thenSucceed();
    }

    /** Only grass blocks, so it eats from the ground. */
    public static void aGrassBlockTurnsToDirt(GameTestHelper helper) {
        PlacedBlocks blocks = arena(helper);
        Dinosaur triceratops = hungry(helper, EntityInit.TRICERATOPS.get(), MIDDLE);
        blocks.startSequence()
                .thenWaitUntil(() -> {
                    int dirt = countOnFloor(helper, Blocks.DIRT);
                    helper.assertTrue(
                            dirt >= 2,
                            dirt
                                    + " blocks are dirt, its bar is at "
                                    + share(triceratops)
                                    + ", it is at "
                                    + LandPathGameTests.relative(helper, triceratops)
                                    + " and goes to "
                                    + plantOf(helper, triceratops));
                })
                .thenExecute(() -> {
                    helper.assertValueEqual(countOnFloor(helper, Blocks.AIR), 0, "the holes");
                    float share = share(triceratops);
                    helper.assertTrue(share > HUNGRY_PERCENT / 100, "its bar is at " + share);
                })
                .thenSucceed();
    }

    /**
     * A pen on bare ground. All grass that a look can read lies below its fence, and below fences,
     * walls, gates and glass behind it, so each look meets some. The animal looks some times and
     * goes to none. Then the ground round the middle is grass until the animal takes one block of
     * it, and it eats that one.
     */
    public static void grassBelowAFenceOrAWallIsNoFood(GameTestHelper helper) {
        PlacedBlocks blocks = shutAllGrass(arena(helper));
        int shutGrass = countOnFloor(helper, Blocks.GRASS_BLOCK);
        Dinosaur triceratops = hungry(helper, EntityInit.TRICERATOPS.get(), MIDDLE);
        long[] firstLook = new long[1];
        boolean[] isOpen = new boolean[1];
        BlockPos[] open = new BlockPos[1];
        helper.onEachTick(() -> {
            boolean hasFood = goesToPlantOrEats(triceratops);
            helper.assertFalse(!isOpen[0] && hasFood, "it goes to " + plantOf(helper, triceratops));
            helper.assertFalse(
                    !isOpen[0] && triceratops.activity() == DinoActivity.FEED, "it is in feed");
            helper.assertTrue(
                    open[0] == null || !hasFood || looksAt(triceratops, open[0]),
                    "it does not go to the open block at " + open[0]);
        });
        blocks.startSequence()
                .thenWaitUntil(() -> {
                    firstLook[0] = triceratops.foodFinds().nextPlantTime();
                    helper.assertTrue(firstLook[0] > 0, "it does not look for plants");
                })
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                triceratops.foodFinds().nextPlantTime()
                                        >= firstLook[0] + LOOKS_FOR_NOTHING * FoodFinds.PLANT_TICKS,
                                "it has not looked often enough"))
                .thenExecute(() -> {
                    assertLooksFindNothing(helper, triceratops);
                    isOpen[0] = true;
                    fillGround(blocks, OPEN_BLOCKS, Blocks.GRASS_BLOCK);
                })
                .thenWaitUntil(() -> {
                    BlockPos plant = plantOf(helper, triceratops);
                    helper.assertTrue(
                            plant != null && goesToPlantOrEats(triceratops), "it goes to no plant");
                    fillGround(blocks, OPEN_BLOCKS, Blocks.COARSE_DIRT);
                    putBack(helper, plant, Blocks.GRASS_BLOCK);
                    open[0] = plant;
                })
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                helper.getLevel().getBlockState(open[0]).is(Blocks.DIRT),
                                "it has not eaten the block at "
                                        + open[0]
                                        + ", it is at "
                                        + LandPathGameTests.relative(helper, triceratops)))
                .thenExecute(() -> {
                    float share = share(triceratops);
                    helper.assertTrue(share > HUNGRY_PERCENT / 100, "its bar is at " + share);
                    helper.assertValueEqual(
                            countOnFloor(helper, Blocks.GRASS_BLOCK),
                            shutGrass,
                            "the grass below the fences");
                })
                .thenSucceed();
    }

    private static void assertLooksFindNothing(GameTestHelper helper, Dinosaur animal) {
        for (int i = 0; i < LOOKS_FOR_NOTHING; i++) {
            GrazeScan.Look look = GrazeScan.look(helper.getLevel(), animal, i);
            helper.assertTrue(look.hasRun(), "no room for a look");
            helper.assertTrue(look.find() == null, "a look found " + look.find());
        }
    }

    /** Bare ground in a pen of fences round the middle, and a block on all grass behind it. */
    private static PlacedBlocks shutAllGrass(PlacedBlocks blocks) {
        fillGround(blocks, WIDE_PEN_BLOCKS - 1, Blocks.COARSE_DIRT);
        for (BlockPos pos :
                BlockPos.betweenClosed(floor(FIRST, FIRST).above(), floor(LAST, LAST).above())) {
            if (fromMiddle(pos) > WIDE_PEN_BLOCKS) {
                blocks.fill(pos, pos, COVERS.get(pos.getX() % COVERS.size()));
            }
        }
        return blocks.fencePen(MIDDLE, WIDE_PEN_BLOCKS);
    }

    /** One block on the floor up to some blocks from the middle along each axis. */
    private static void fillGround(PlacedBlocks blocks, int radius, Block block) {
        BlockPos middle = MIDDLE.below();
        blocks.fill(middle.offset(-radius, 0, -radius), middle.offset(radius, 0, radius), block);
    }

    private static boolean goesToPlantOrEats(Dinosaur animal) {
        return LadderGameTests.isNeedWalk(animal) || isAtFood(animal);
    }

    /**
     * For each thing on a grass block a look says the same as the mouth of an animal that stands
     * beside that block, on one of many places all round it.
     */
    public static void aLookAndTheMouthAgreeAboutWhatStandsOnAGrassBlock(GameTestHelper helper) {
        PlacedBlocks blocks = arena(helper);
        Dinosaur triceratops = hungry(helper, EntityInit.TRICERATOPS.get(), START);
        blocks.startSequence()
                .thenExecute(() -> {
                    for (Block open : LEAVE_OPEN) {
                        assertShuts(helper, blocks, triceratops, open.defaultBlockState(), false);
                    }
                    for (Block cover : COVERS) {
                        assertShuts(helper, blocks, triceratops, cover.defaultBlockState(), true);
                    }
                    Block post = BlockInit.LOW_SECURITY_ELECTRIC_FENCE_POST.get();
                    assertShuts(helper, blocks, triceratops, post.defaultBlockState(), true);
                    BlockState slab = Blocks.OAK_SLAB.defaultBlockState();
                    assertShuts(helper, blocks, triceratops, slab, true);
                    BlockState snow = Blocks.SNOW.defaultBlockState();
                    assertShuts(
                            helper,
                            blocks,
                            triceratops,
                            snow.setValue(SnowLayerBlock.LAYERS, 2),
                            true);
                })
                .thenSucceed();
    }

    private static void assertShuts(
            GameTestHelper helper,
            PlacedBlocks blocks,
            Dinosaur animal,
            BlockState thing,
            boolean shuts) {
        // The fill keeps what was there for the end of the test.
        blocks.fill(MIDDLE, MIDDLE, thing.getBlock());
        helper.setBlock(MIDDLE, thing);
        ServerLevel level = helper.getLevel();
        BlockPos above = helper.absolutePos(MIDDLE);
        BlockPos grass = above.below();
        helper.assertTrue(
                ActReach.isEatenFromAbove(animal, grass, level.getBlockState(grass)),
                "no grass block of the ground");
        helper.assertValueEqual(
                ActReach.isShutBy(level, above, level.getBlockState(above), animal.blockFilter()),
                shuts,
                "a look at a grass block below " + thing);
        helper.assertValueEqual(
                canBeEatenFromSomewhere(animal, grass),
                !shuts,
                "the mouth on its way below " + thing);
    }

    /**
     * Whether the animal could eat a block of the ground from a place round it, half a step apart.
     */
    private static boolean canBeEatenFromSomewhere(Dinosaur animal, BlockPos grass) {
        Vec3 middle = Vec3.atCenterOf(grass);
        PlantFood food = animal.getDinoDiet().foodBlocks().getFirst();
        ActReach.Aim aim =
                new ActReach.Aim(middle, GrazeScan.reachTo(food, grass, 0), ActReach.ANY_SIDE);
        for (double x = -2; x <= 2; x += 0.5) {
            for (double z = -2; z <= 2; z += 0.5) {
                Vec3 feet = new Vec3(middle.x + x, grass.getY() + 1, middle.z + z);
                boolean isBeside = Math.max(Math.abs(x), Math.abs(z)) >= 1.5;
                if (isBeside && ActReach.canActFrom(animal, aim, feet)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** It has no eat clip: it stands, and takes a bite each 60 ticks. */
    public static void aGallimimusEatsWithNoClip(GameTestHelper helper) {
        PlacedBlocks blocks = meadow(helper);
        Dinosaur gallimimus = hungry(helper, EntityInit.GALLIMIMUS.get(), MIDDLE);
        Vec3[] place = new Vec3[1];
        blocks.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(gallimimus.isEating(), "it does not eat"))
                .thenExecute(() -> place[0] = gallimimus.position())
                .thenWaitUntil(() -> {
                    helper.assertValueEqual(gallimimus.actionVariant(), -1, "the clip");
                    assertFull(helper, gallimimus);
                })
                .thenExecute(() -> {
                    double blocksAway = gallimimus.position().distanceTo(place[0]);
                    helper.assertTrue(blocksAway < 0.1, "it went " + blocksAway + " blocks");
                })
                .thenSucceed();
    }

    /**
     * One plant is one bite and one round of 60 ticks: it does not stand there for a second one. A
     * look reads random places, so it starts on a meadow, which is gone after the first bite.
     */
    public static void aMealOfOnePlantEndsWithItsRound(GameTestHelper helper) {
        // A grass block of the floor is food too.
        BlockPos first = floor(FIRST, FIRST).above();
        BlockPos last = floor(LAST, LAST).above();
        PlacedBlocks blocks =
                arena(helper).floor(Blocks.DIRT).fill(first, last, Blocks.SHORT_GRASS);
        Dinosaur gallimimus = hungry(helper, EntityInit.GALLIMIMUS.get(), MIDDLE);
        int before = countPlants(helper);
        long[] start = new long[1];
        blocks.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(gallimimus.isEating(), "it does not eat"))
                .thenExecute(() -> start[0] = helper.getTick())
                .thenWaitUntil(
                        () -> helper.assertTrue(countPlants(helper) < before, "it took no bite"))
                .thenExecute(() -> blocks.fill(first, last, Blocks.AIR))
                .thenWaitUntil(() -> helper.assertFalse(gallimimus.isEating(), "it still eats"))
                .thenExecute(() -> {
                    long ticks = helper.getTick() - start[0];
                    helper.assertTrue(ticks >= 55 && ticks <= 70, "it ate for " + ticks + " ticks");
                })
                .thenSucceed();
    }

    /** It is hungry on a meadow for two minutes, and its diet names no plant. */
    public static void aTyrannosaurusNeverEatsAPlant(GameTestHelper helper) {
        PlacedBlocks blocks = meadow(helper);
        Dinosaur tyrannosaurus = hungry(helper, EntityInit.TYRANNOSAURUS_REX.get(), START);
        int before = countPlants(helper);
        blocks.startSequence()
                .thenExecuteFor(
                        MEAT_EATER_TICKS,
                        () -> {
                            helper.assertValueEqual(countPlants(helper), before, "the plants");
                            helper.assertTrue(
                                    tyrannosaurus.tickCount == 0
                                            || share(tyrannosaurus) <= HUNGRY_PERCENT / 100,
                                    "it ate something");
                        })
                .thenSucceed();
    }

    // Leaves.

    /**
     * The crown of one tree is 5 to 8 blocks high, and the leaves of the other one 13. The low
     * crown is so wide that a few looks find it.
     */
    public static void aBrachiosaurusEatsLeavesInItsReach(GameTestHelper helper) {
        PlacedBlocks blocks = arena(helper).stoneFloor();
        BlockPos low = new BlockPos(13, FLOOR_Y + LOW_LEAVES, 3);
        BlockPos lowEnd = low.offset(4, 3, 17);
        BlockPos trunk = new BlockPos(15, FLOOR_Y, ROW);
        blocks.fill(trunk, trunk.above(8), Blocks.OAK_LOG)
                .leaves(low, low.offset(1, 3, 17))
                .leaves(low.offset(3, 0, 0), lowEnd);
        BlockPos high = new BlockPos(6, FLOOR_Y + HIGH_LEAVES, 4);
        blocks.leaves(high, high.offset(8, 1, 3));
        Dinosaur brachiosaurus = hungry(helper, EntityInit.BRACHIOSAURUS.get(), START);
        int lowBefore = countLeaves(helper, low, lowEnd);
        int highBefore = countLeaves(helper, high, high.offset(8, 1, 3));
        helper.onEachTick(() -> {
            BlockPos plant = plantOf(helper, brachiosaurus);
            helper.assertTrue(
                    plant == null || plant.getY() < helper.absolutePos(high).getY(),
                    "it goes to the leaves at " + plant);
        });
        blocks.startSequence()
                .thenWaitUntil(() -> {
                    // A body that goes through leaves breaks them too, but only a bite fills a bar.
                    float share = share(brachiosaurus);
                    helper.assertTrue(
                            brachiosaurus.tickCount > 1 && share > THREE_LEAVES_SHARE,
                            "its bar is at " + share);
                })
                .thenExecute(() -> {
                    int eaten = lowBefore - countLeaves(helper, low, lowEnd);
                    helper.assertTrue(eaten >= 3, "only " + eaten + " leaves are gone");
                    helper.assertValueEqual(
                            countLeaves(helper, high, high.offset(8, 1, 3)),
                            highBefore,
                            "the high leaves");
                })
                .thenSucceed();
    }

    /** No tree is near. It looks for one five times, and then it takes the grass. */
    public static void aBrachiosaurusOnBareGrassEatsGrassAfterFiveScans(GameTestHelper helper) {
        PlacedBlocks blocks = arena(helper);
        Dinosaur brachiosaurus = hungry(helper, EntityInit.BRACHIOSAURUS.get(), MIDDLE);
        blocks.startSequence()
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                plantOf(helper, brachiosaurus) != null, "it goes to no plant"))
                .thenExecute(() ->
                        helper.assertTrue(
                                helper.getTick() >= FIVE_LOOKS_TICKS,
                                "it took the grass after " + helper.getTick() + " ticks"))
                .thenWaitUntil(
                        () -> helper.assertTrue(countOnFloor(helper, Blocks.DIRT) > 0, "no dirt"))
                .thenExecute(() -> {
                    float share = share(brachiosaurus);
                    helper.assertTrue(share > HUNGRY_PERCENT / 100, "its bar is at " + share);
                })
                .thenSucceed();
    }

    /**
     * A fence goes from wall to wall, and behind it leaves hang over more than a tenth of the
     * columns that the animal looks at. It tries to get to them for the time of five looks at
     * least, and not only once. Then it eats the grass at its feet.
     */
    public static void aBrachiosaurusInAPenBesideAForestEatsItsGrass(GameTestHelper helper) {
        BlockPos fence = new BlockPos(11, FLOOR_Y, FIRST);
        BlockPos from = new BlockPos(16, FLOOR_Y + LOW_LEAVES, FIRST);
        BlockPos to = new BlockPos(LAST, FLOOR_Y + LOW_LEAVES + 2, LAST);
        PlacedBlocks blocks =
                arena(helper).fill(fence, fence.offset(0, 4, LAST - FIRST), Blocks.OAK_FENCE);
        blocks.leaves(from, to);
        Dinosaur brachiosaurus = hungry(helper, EntityInit.BRACHIOSAURUS.get(), IN_THE_PEN);
        int leaves = countLeaves(helper, from, to);
        blocks.startSequence()
                .thenWaitUntil(
                        () -> helper.assertTrue(countOnFloor(helper, Blocks.DIRT) > 0, "no dirt"))
                .thenExecute(() -> {
                    helper.assertTrue(
                            helper.getTick() >= FIVE_LOOKS_TICKS,
                            "it took the grass after " + helper.getTick() + " ticks");
                    assertInTime(helper, LEAVES_BEHIND_FENCE_TICKS);
                    helper.assertValueEqual(countLeaves(helper, from, to), leaves, "the leaves");
                })
                .thenSucceed();
    }

    // An animal that only stands.

    /** Ten bites of one percent. */
    public static void standingOnGrassFeedsSlowly(GameTestHelper helper) {
        PlacedBlocks blocks = arena(helper);
        Dinosaur triceratops = animal(helper, EntityInit.TRICERATOPS.get(), START, FED_PERCENT);
        int before = countPlants(helper);
        blocks.startSequence()
                .thenExecuteAfter(
                        STANDING_TICKS,
                        () -> {
                            float percent = share(triceratops) * 100;
                            GrowthGameTests.assertNear(
                                    helper, percent, FED_PERCENT + 10, 1, "its bar");
                            helper.assertValueEqual(countPlants(helper), before, "the grass");
                        })
                .thenSucceed();
    }

    /** Two times the wait between two bites. */
    public static void standingOnStoneFeedsNothing(GameTestHelper helper) {
        PlacedBlocks blocks = arena(helper).stoneFloor();
        Dinosaur triceratops = animal(helper, EntityInit.TRICERATOPS.get(), START, FED_PERCENT);
        blocks.startSequence()
                .thenExecuteAfter(
                        STANDING_TICKS / 5,
                        () -> {
                            float percent = share(triceratops) * 100;
                            GrowthGameTests.assertNear(
                                    helper, percent, FED_PERCENT, 0.01, "its bar");
                        })
                .thenSucceed();
    }

    // What it does not get, and what comes first.

    /**
     * A fence stands round the animal, and all plants behind it. It walks to the fence, and it does
     * not try that plant again.
     */
    public static void aPlantBehindAFenceIsLeftAfterOneTry(GameTestHelper helper) {
        PlacedBlocks blocks = arena(helper).floor(Blocks.COARSE_DIRT).fencePen(MIDDLE, BARE_BLOCKS);
        fillRound(blocks, Blocks.FERN);
        Dinosaur triceratops = hungry(helper, EntityInit.TRICERATOPS.get(), MIDDLE);
        int before = countPlants(helper);
        BlockPos[] first = new BlockPos[1];
        helper.onEachTick(() -> {
            BlockPos fern = plantOf(helper, triceratops);
            if (fern == null
                    || !helper.getLevel().getBlockState(fern).is(Blocks.FERN)
                    || !BrainUtil.hasMemory(triceratops, MemoryModuleType.WALK_TARGET)) {
                // It also looks about.
                return;
            }
            helper.assertFalse(hasFailed(helper, triceratops, fern), "it goes back to " + fern);
            if (first[0] == null) {
                first[0] = fern;
            }
        });
        blocks.startSequence()
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                first[0] != null && hasFailed(helper, triceratops, first[0]),
                                "it has not given up a fern"))
                .thenExecuteAfter(
                        LEFT_ALONE_TICKS,
                        () -> {
                            helper.assertValueEqual(countPlants(helper), before, "the ferns");
                            helper.assertFalse(triceratops.isEating(), "it eats through the fence");
                        })
                .thenSucceed();
    }

    /**
     * It is hungry too, and more ferns stand in a pen than it can give up. The way to them does not
     * take its way to the water away.
     */
    public static void aThirstyAnimalDrinksThoughPlantsStandBehindAFence(GameTestHelper helper) {
        BlockPos pen = new BlockPos(10, FLOOR_Y, 6);
        PlacedBlocks blocks =
                arena(helper)
                        .floor(Blocks.COARSE_DIRT)
                        .fencePen(pen, 4)
                        .fill(pen.offset(-3, 0, -3), pen.offset(3, 0, 3), Blocks.FERN)
                        .water(FAR_WATER.getX(), FAR_WATER.getZ());
        Dinosaur triceratops =
                animal(helper, EntityInit.TRICERATOPS.get(), FAR_WATER.above().west(15), 100);
        long[] needTime = new long[1];
        blocks.startSequence()
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                helper.absolutePos(FAR_WATER)
                                        .equals(
                                                BrainUtil.getMemory(
                                                        triceratops,
                                                        MemoryModuleTypeInit.HAS_FOUND_WATER
                                                                .get())),
                                "it does not know the water"))
                .thenExecute(() -> {
                    DinoNeedsUtils.setCurrentHunger(
                            triceratops, DinoNeedsUtils.getMaxHunger(triceratops) / 2);
                    DinoNeedsUtils.updateHungryFlag(triceratops);
                    DinoNeedsUtils.setCurrentThirst(
                            triceratops, DinoNeedsUtils.getMaxThirst(triceratops) / 2);
                    BrainUtil.setMemory(triceratops, MemoryModuleTypeInit.IS_THIRSTY.get(), true);
                    needTime[0] = helper.getTick();
                })
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                DinoNeedsUtils.getCurrentThirst(triceratops)
                                        > DinoNeedsUtils.getMaxThirst(triceratops) / 2,
                                "it has not drunk"))
                .thenExecute(() -> {
                    long ticks = helper.getTick() - needTime[0];
                    helper.assertTrue(ticks <= DRINK_TICKS, "it drank after " + ticks + " ticks");
                })
                .thenSucceed();
    }

    /**
     * Carpet lies round each grass block, three blocks wide. On it the animal stands too high to
     * eat from the ground. It gets to the end of its walk, and it does not stay there for ever.
     */
    public static void aPlantThatIsOutOfReachAtTheEndOfTheWalkIsLeft(GameTestHelper helper) {
        PlacedBlocks blocks = arena(helper).floor(Blocks.COARSE_DIRT);
        Set<BlockPos> plants = new HashSet<>();
        for (BlockPos pos : BlockPos.betweenClosed(floor(FIRST, FIRST), floor(LAST, LAST))) {
            int fromStart = Math.abs(pos.getX() - MIDDLE.getX());
            if (fromStart >= 6 && pos.getX() % 3 == 2 && pos.getZ() % 3 == 2) {
                blocks.fill(pos, pos, Blocks.GRASS_BLOCK);
                plants.add(helper.absolutePos(pos));
            } else if (fromStart >= 3) {
                blocks.fill(pos.above(), pos.above(), Blocks.MOSS_CARPET);
            }
        }
        Dinosaur gallimimus = hungry(helper, EntityInit.GALLIMIMUS.get(), MIDDLE);
        BlockPos[] first = new BlockPos[1];
        long[] startTime = new long[1];
        blocks.startSequence()
                .thenWaitUntil(() -> {
                    BlockPos plant = plantOf(helper, gallimimus);
                    helper.assertTrue(
                            plants.contains(plant)
                                    && BrainUtil.hasMemory(
                                            gallimimus, MemoryModuleType.WALK_TARGET),
                            "it goes to no grass block of the arena");
                    first[0] = plant;
                    startTime[0] = helper.getTick();
                })
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                hasFailed(helper, gallimimus, first[0]),
                                "it has not given up the grass at " + first[0]))
                .thenExecute(() -> {
                    long ticks = helper.getTick() - startTime[0];
                    helper.assertTrue(ticks <= GIVE_UP_TICKS, "it stood there " + ticks + " ticks");
                    helper.assertFalse(looksAt(gallimimus, first[0]), "it still looks at it");
                    helper.assertValueEqual(countOnFloor(helper, Blocks.DIRT), 0, "the dirt");
                })
                .thenSucceed();
    }

    /**
     * The test takes the plant, as a mate does that is faster: once on the walk to it, and once
     * before the first bite.
     */
    public static void aPlantThatAMateAteIsForgotten(GameTestHelper helper) {
        PlacedBlocks blocks = arena(helper).floor(Blocks.COARSE_DIRT);
        fillRound(blocks, Blocks.FERN);
        Dinosaur triceratops = hungry(helper, EntityInit.TRICERATOPS.get(), MIDDLE);
        BlockPos[] fern = new BlockPos[1];
        WalkTarget[] walk = new WalkTarget[1];
        blocks.startSequence()
                .thenWaitUntil(() -> {
                    fern[0] = plantOf(helper, triceratops);
                    walk[0] = BrainUtil.getMemory(triceratops, MemoryModuleType.WALK_TARGET);
                    helper.assertTrue(fern[0] != null && walk[0] != null, "it goes to no fern");
                    fillRound(blocks, Blocks.AIR);
                })
                .thenExecuteAfter(
                        FORGET_TICKS,
                        () -> {
                            helper.assertFalse(
                                    looksAt(triceratops, fern[0]), "it looks at the bare place");
                            helper.assertFalse(
                                    BrainUtil.getMemory(triceratops, MemoryModuleType.WALK_TARGET)
                                            == walk[0],
                                    "it still goes there");
                            fillRound(blocks, Blocks.FERN);
                        })
                .thenWaitUntil(() -> {
                    fern[0] = plantOf(helper, triceratops);
                    helper.assertTrue(
                            fern[0] != null && isAtFood(triceratops) && !triceratops.isEating(),
                            "it does not begin a meal");
                    fillRound(blocks, Blocks.AIR);
                })
                .thenExecuteAfter(
                        FORGET_TICKS,
                        () -> {
                            helper.assertFalse(
                                    looksAt(triceratops, fern[0]), "it looks at the bare place");
                            helper.assertFalse(isAtFood(triceratops), "its meal goes on");
                        })
                .thenSucceed();
    }

    /** Whether it has begun a meal. The clip starts a moment later. */
    private static boolean isAtFood(Dinosaur animal) {
        return BrainUtil.hasMemory(animal, MemoryModuleTypeInit.IS_EATING.get());
    }

    /** It stands on a meadow, and one wheat fills its bar by 10 points. */
    public static void wheatOnTheGroundComesFirst(GameTestHelper helper) {
        PlacedBlocks blocks = meadow(helper);
        Vec3 place = Vec3.atBottomCenterOf(new BlockPos(13, FLOOR_Y, ROW));
        ItemEntity wheat = helper.spawnItem(Items.WHEAT, place);
        wheat.setDeltaMovement(Vec3.ZERO);
        Dinosaur triceratops = animal(helper, EntityInit.TRICERATOPS.get(), START, 100);
        int before = countPlants(helper);
        blocks.startSequence()
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                BrainUtil.getMemory(
                                                triceratops,
                                                MemoryModuleType.NEAREST_VISIBLE_WANTED_ITEM)
                                        == wheat,
                                "it does not see the wheat"))
                .thenExecute(() -> {
                    DinoNeedsUtils.setCurrentHunger(
                            triceratops, DinoNeedsUtils.getMaxHunger(triceratops) / 2);
                    DinoNeedsUtils.updateHungryFlag(triceratops);
                })
                .thenWaitUntil(() -> {
                    helper.assertValueEqual(countPlants(helper), before, "the plants");
                    helper.assertTrue(wheat.isRemoved(), "the wheat is still there");
                })
                .thenSucceed();
    }

    // The cost.

    /** They all get hungry in one tick, and look for plants from then on. */
    public static void aHundredHungryGallimimusStayInsideTheAllowance(GameTestHelper helper) {
        setMorning(helper);
        BlockPos corner = new BlockPos(40, FLOOR_Y, 40);
        PlacedBlocks blocks =
                new PlacedBlocks(helper).fill(corner, corner.offset(31, 0, 31), Blocks.SHORT_GRASS);
        List<Dinosaur> animals =
                IntStream.range(0, ANIMALS)
                        .mapToObj(i ->
                                animal(
                                        helper,
                                        EntityInit.GALLIMIMUS.get(),
                                        corner.offset(2 + 3 * (i % 10), 0, 2 + 3 * (i / 10)),
                                        100))
                        .toList();
        int[] most = new int[1];
        helper.onEachTick(() -> {
            ServerLevel level = helper.getLevel();
            int reads = GrazeReads.of(level).in(level.getGameTime());
            most[0] = Math.max(most[0], reads);
            helper.assertTrue(reads <= GrazeReads.MOST_PER_TICK, reads + " blocks in one tick");
        });
        blocks.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        () ->
                                animals.forEach(animal -> {
                                    float half = DinoNeedsUtils.getMaxHunger(animal) / 2;
                                    DinoNeedsUtils.setCurrentHunger(animal, half);
                                }))
                .thenExecuteAfter(
                        COST_TICKS,
                        () -> {
                            long fed =
                                    animals.stream()
                                            .filter(animal -> share(animal) > HUNGRY_PERCENT / 100)
                                            .count();
                            Constants.LOG.info(
                                    "[graze cost] {} Gallimimus: at most {} block reads in one tick, {} fed"
                                            + " after {} ticks",
                                    ANIMALS,
                                    most[0],
                                    fed,
                                    COST_TICKS);
                            helper.assertTrue(most[0] > 0, "nobody looked for a plant");
                            helper.assertTrue(fed > ANIMALS / 2, "only " + fed + " animals ate");
                        })
                .thenSucceed();
    }

    // The feed rung of a plant eater.

    /**
     * Leaves give this animal more than the low plants of its diet. Nothing but its look tells it
     * of them, and its first bite gives the points of leaves.
     */
    public static void aPlantFoundByItsScanStartsFeedAndIsEatenWithItsFood(GameTestHelper helper) {
        PlacedBlocks blocks = arena(helper).stoneFloor();
        BlockPos from = new BlockPos(13, FLOOR_Y + LOW_LEAVES, 3);
        BlockPos to = from.offset(4, 3, 17);
        blocks.leaves(from, to);
        int leaves = countLeaves(helper, from, to);
        Dinosaur brachiosaurus = hungry(helper, EntityInit.BRACHIOSAURUS.get(), START);
        float[] bar = new float[1];
        float[] points = new float[1];
        blocks.startSequence()
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                brachiosaurus.activity() == DinoActivity.FEED, "it is not in feed"))
                .thenExecute(() -> {
                    ServerLevel level = helper.getLevel();
                    FoodFinds.PlantFind find =
                            brachiosaurus.foodFinds().plant(level, level.getGameTime());
                    helper.assertTrue(find != null, "it is in feed with no plant");
                    helper.assertTrue(
                            level.getBlockState(find.pos()).is(BlockTags.LEAVES),
                            "it found no leaves at " + find.pos());
                    List<PlantFood> foods = brachiosaurus.getDinoDiet().foodBlocks();
                    points[0] = foods.getFirst().points();
                    helper.assertTrue(
                            points[0] != foods.getLast().points(), "all its plants give the same");
                    helper.assertValueEqual(find.food(), foods.getFirst(), "the food of leaves");
                    bar[0] = DinoNeedsUtils.getCurrentHunger(brachiosaurus);
                })
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                DinoNeedsUtils.getCurrentHunger(brachiosaurus) > bar[0],
                                "it takes no bite"))
                .thenExecute(() -> {
                    helper.assertValueEqual(
                            brachiosaurus.activity(), DinoActivity.FEED, "the rung of its meal");
                    GrowthGameTests.assertNear(
                            helper,
                            DinoNeedsUtils.getCurrentHunger(brachiosaurus) - bar[0],
                            points[0],
                            0.01,
                            "the points of its first bite");
                    helper.assertTrue(
                            countLeaves(helper, from, to) < leaves, "all the leaves are there");
                })
                .thenSucceed();
    }

    /**
     * The shut feeder stands beside the animal. With grass all over the floor it eats grass. With
     * none, and an open feeder farther away, it eats there.
     */
    public static void aShutFeederNearByDoesNotHideAPlantOrAFartherOpenFeeder(
            GameTestHelper helper) {
        BlockPos shut = MIDDLE.west(3);
        BlockPos open = MIDDLE.east(8);
        PlacedBlocks blocks = arena(helper).floor(Blocks.COARSE_DIRT).feeder(shut, Items.WHEAT);
        fillAllBut(blocks, shut, Blocks.SHORT_GRASS);
        int grass = countPlants(helper);
        EntityType<? extends Dinosaur> type = EntityInit.GALLIMIMUS.get();
        Dinosaur[] animal = {hungry(helper, type, MIDDLE)};
        blocks.startSequence()
                .thenWaitUntil(() -> assertHasEaten(helper, animal[0]))
                .thenExecute(() -> {
                    helper.assertTrue(
                            BrainUtil.hasMemory(
                                    animal[0], MemoryModuleTypeInit.HAS_FOUND_FEEDER.get()),
                            "it never saw the shut feeder");
                    helper.assertTrue(countPlants(helper) < grass, "it ate no grass");
                    helper.assertValueEqual(
                            wheatIn(helper, shut), WHEAT_STACK, "the wheat in the shut one");
                    animal[0].discard();
                    fillAllBut(blocks, shut, Blocks.AIR);
                    blocks.openFeeder(open, Items.WHEAT);
                    animal[0] = hungry(helper, type, MIDDLE);
                })
                .thenWaitUntil(() -> assertHasEaten(helper, animal[0]))
                .thenExecute(() -> {
                    helper.assertTrue(
                            wheatIn(helper, open) < WHEAT_STACK, "it ate nothing at the open one");
                    helper.assertValueEqual(
                            wheatIn(helper, shut), WHEAT_STACK, "the wheat in the shut one");
                })
                .thenSucceed();
    }

    /**
     * One block on the whole floor but for one place. A feeder that is taken away drops its food.
     */
    private static void fillAllBut(PlacedBlocks blocks, BlockPos place, Block block) {
        for (BlockPos pos :
                BlockPos.betweenClosed(floor(FIRST, FIRST).above(), floor(LAST, LAST).above())) {
            if (!pos.equals(place)) {
                blocks.fill(pos, pos, block);
            }
        }
    }

    private static int wheatIn(GameTestHelper helper, BlockPos feeder) {
        return helper.getBlockEntity(feeder, DinosaurFeederBlockEntity.class).getItem(0).getCount();
    }

    /** It took a bite: a plant gives it 7.5 percent of its bar, and a wheat 25. */
    private static void assertHasEaten(GameTestHelper helper, Dinosaur animal) {
        float share = share(animal);
        helper.assertTrue(
                animal.tickCount > 1 && share > (HUNGRY_PERCENT + 5) / 100,
                "its bar is at " + share);
    }

    /**
     * All plants stand 11 blocks away, so the walk to one of them takes longer than the 40 ticks to
     * the next look. Then grass stands everywhere, and that look sees some. All but the plant of
     * the walk go, as when mates eat them, and the walk goes on to its meal.
     */
    public static void aWalkToAPlantGoesOnWhenTheOtherPlantsAreEaten(GameTestHelper helper) {
        BlockPos first = floor(FIRST, FIRST).above();
        BlockPos last = floor(LAST, LAST).above();
        PlacedBlocks blocks =
                arena(helper)
                        .floor(Blocks.COARSE_DIRT)
                        .fill(first, floor(LAST, FIRST).above(), Blocks.SHORT_GRASS)
                        .fill(floor(LAST, FIRST).above(), last, Blocks.SHORT_GRASS);
        Dinosaur gallimimus = hungry(helper, EntityInit.GALLIMIMUS.get(), MIDDLE);
        BlockPos[] plant = new BlockPos[1];
        long[] nextLook = new long[1];
        boolean[] isAlone = new boolean[1];
        helper.onEachTick(() -> {
            if (isAlone[0] && helper.getLevel().getBlockState(plant[0]).is(Blocks.SHORT_GRASS)) {
                helper.assertValueEqual(
                        gallimimus.activity(), DinoActivity.FEED, "the rung of its walk");
            }
        });
        blocks.startSequence()
                .thenWaitUntil(() -> {
                    plant[0] = plantOf(helper, gallimimus);
                    helper.assertTrue(
                            plant[0] != null && LadderGameTests.isNeedWalk(gallimimus),
                            "it goes to no plant");
                })
                .thenExecute(() -> {
                    nextLook[0] = gallimimus.foodFinds().nextPlantTime();
                    blocks.fill(first, last, Blocks.SHORT_GRASS);
                })
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                gallimimus.foodFinds().nextPlantTime() > nextLook[0],
                                "it has not looked again"))
                .thenExecute(() -> {
                    helper.assertTrue(
                            LadderGameTests.isNeedWalk(gallimimus), "its walk was too short");
                    blocks.fill(first, last, Blocks.AIR);
                    putBack(helper, plant[0], Blocks.SHORT_GRASS);
                    isAlone[0] = true;
                })
                .thenWaitUntil(() -> assertHasEaten(helper, gallimimus))
                .thenExecute(
                        () -> helper.assertValueEqual(countPlants(helper), 0, "the plants left"))
                .thenSucceed();
    }

    /** Puts a plant back at one place of the world. */
    private static void putBack(GameTestHelper helper, BlockPos place, Block plant) {
        helper.getLevel().setBlockAndUpdate(place, plant.defaultBlockState());
    }

    /**
     * A fence goes from wall to wall, and all plants stand behind it. An adult comes when the young
     * is on its way to one. In the tick after the walk has ended the young follows it already. The
     * plant counts as failed all the same, and the young goes on to its adult.
     *
     * <p>Before it gives up it can go some blocks back from the fence. So the adult stands so far
     * away that the young follows it from there too, and less than 16 blocks from each place at the
     * fence that is beside a plant.
     */
    public static void aYoungThatFindsNoWayToItsPlantGoesBackToItsAdult(GameTestHelper helper) {
        BlockPos fence = new BlockPos(16, FLOOR_Y, FIRST);
        BlockPos first = new BlockPos(19, FLOOR_Y, 6);
        BlockPos last = new BlockPos(LAST, FLOOR_Y, 19);
        PlacedBlocks blocks =
                arena(helper)
                        .floor(Blocks.COARSE_DIRT)
                        .fill(fence, fence.offset(0, 4, LAST - FIRST), Blocks.OAK_FENCE)
                        .fill(first, last, Blocks.SHORT_GRASS);
        EntityType<? extends Dinosaur> type = EntityInit.GALLIMIMUS.get();
        Dinosaur[] adult = new Dinosaur[1];
        Dinosaur young = BabyGameTests.awake(helper, type, 0.4, BabyGameTests.at(11.5, 12.5));
        BabyGameTests.stopStrolls(young);
        BabyGameTests.makeHungry(young);
        BlockPos[] plant = new BlockPos[1];
        boolean[] hasGivenUp = new boolean[1];
        helper.onEachTick(() -> {
            if (hasGivenUp[0]) {
                helper.assertFalse(
                        LadderGameTests.isNeedWalk(young), "it goes to " + plantOf(helper, young));
            }
        });
        blocks.startSequence()
                .thenWaitUntil(() -> {
                    plant[0] = plantOf(helper, young);
                    helper.assertTrue(
                            plant[0] != null && LadderGameTests.isNeedWalk(young),
                            "it goes to no plant");
                    adult[0] = BabyGameTests.still(helper, type, 1, BabyGameTests.at(3.5, 12.5));
                })
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                hasFailed(helper, young, plant[0]),
                                "it has not given up the plant at " + plant[0]))
                .thenExecute(() -> {
                    helper.assertTrue(isFollowing(young), "it has not begun to follow");
                    // A look finds only the plant that failed.
                    blocks.fill(first, last, Blocks.AIR);
                    putBack(helper, plant[0], Blocks.SHORT_GRASS);
                    hasGivenUp[0] = true;
                })
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                young.distanceTo(adult[0]) < 5,
                                "it is " + young.distanceTo(adult[0]) + " blocks away"))
                .thenSucceed();
    }

    /** Whether the walk of a young is the one to its adult. */
    private static boolean isFollowing(Dinosaur young) {
        WalkTarget walk = BrainUtil.getMemory(young, MemoryModuleType.WALK_TARGET);
        Owner walker = walk == null ? null : young.ledger().ownerOf(Slot.WALK, walk);
        return walker != null && walker.kind() == Kind.FOLLOW;
    }

    /**
     * It sleeps on a meadow when its hunger gets urgent. It finds a plant where it lies, and it
     * walks and looks nowhere before it stands.
     */
    public static void aLyingHungryPlantEaterStillFindsAPlant(GameTestHelper helper) {
        PlacedBlocks blocks = meadow(helper);
        helper.setTime(EVENING);
        int grass = countPlants(helper);
        Dinosaur gallimimus = animal(helper, EntityInit.GALLIMIMUS.get(), MIDDLE, 100);
        boolean[] foundWhileDown = new boolean[1];
        helper.onEachTick(() -> {
            if (!Rest.isDown(gallimimus)) {
                return;
            }
            foundWhileDown[0] |= gallimimus.activity() == DinoActivity.FEED;
            helper.assertFalse(
                    BrainUtil.hasMemory(gallimimus, MemoryModuleType.WALK_TARGET),
                    "it has a walk while it lies");
            helper.assertTrue(
                    plantOf(helper, gallimimus) == null, "it looks at a plant while it lies");
        });
        blocks.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(gallimimus.isResting(), "it does not sleep"))
                .thenExecute(() -> {
                    helper.assertFalse(foundWhileDown[0], "it was in feed before it was hungry");
                    DinoNeedsUtils.setCurrentHunger(
                            gallimimus,
                            URGENT_PERCENT / 100 * DinoNeedsUtils.getMaxHunger(gallimimus));
                })
                .thenWaitUntil(
                        () -> helper.assertFalse(Rest.isDown(gallimimus), "it does not get up"))
                .thenExecute(() -> helper.assertTrue(foundWhileDown[0], "it found no plant"))
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                share(gallimimus) > (URGENT_PERCENT + 5) / 100
                                        && countPlants(helper) < grass,
                                "its bar is at " + share(gallimimus)))
                .thenSucceed();
    }

    /**
     * Five hungry Gallimimus with nothing to eat, whose ids give each phase against the refresh of
     * the gates. For each of them in turn the allowance of the level is used up in the 7 ticks from
     * the time of its look on. It looks in the first tick with room, and its next look is due 40
     * ticks after the time of this one.
     */
    public static void aPlantScanThatFindsNoRoomInTheReadBudgetIsOwedAndRunsInTheFirstTickWithRoom(
            GameTestHelper helper) {
        PlacedBlocks blocks = arena(helper).stoneFloor();
        ReadSpender spender = new ReadSpender(helper);
        List<Dinosaur> animals = new ArrayList<>();
        for (int phase = 0; phase < APART.size(); phase++) {
            LadderGameTests.skipIdsTo(helper, phase);
            Dinosaur animal = hungry(helper, EntityInit.GALLIMIMUS.get(), APART.get(phase));
            helper.assertValueEqual(
                    Math.floorMod(animal.getId(), APART.size()), phase, "the phase of its id");
            animals.add(animal);
        }
        PlacedBlocks.Steps steps = blocks.startSequence();
        // The first ask of an animal sets the time of its first look.
        steps.thenIdle(FoodFinds.PLANT_TICKS);
        animals.forEach(animal -> waitsForRoom(helper, steps, spender, animal));
        steps.thenExecute(() ->
                        animals.forEach(animal ->
                                helper.assertValueEqual(
                                        animal.activity(),
                                        DinoActivity.IDLE,
                                        "the rung of an animal with nothing to eat")))
                .thenSucceed();
    }

    /** Adds the steps for the look of one animal. */
    private static void waitsForRoom(
            GameTestHelper helper, PlacedBlocks.Steps steps, ReadSpender spender, Dinosaur animal) {
        long[] due = new long[1];
        steps.thenWaitUntil(
                        () -> {
                            due[0] = animal.foodFinds().nextPlantTime();
                            helper.assertValueEqual(
                                    helper.getLevel().getGameTime(),
                                    due[0] - 1,
                                    "the tick before its look");
                        })
                .thenExecute(spender::spendsAllInTheNextTick);
        for (int tick = 1; tick <= NO_ROOM_TICKS; tick++) {
            boolean isLast = tick == NO_ROOM_TICKS;
            steps.thenExecuteAfter(
                    1,
                    () -> {
                        spender.assertSpentAll();
                        helper.assertValueEqual(
                                animal.foodFinds().nextPlantTime(),
                                due[0],
                                "its look with no room");
                        if (!isLast) {
                            spender.spendsAllInTheNextTick();
                        }
                    });
        }
        long[] next = new long[1];
        steps.thenExecuteAfter(
                        1,
                        () -> {
                            next[0] = due[0] + FoodFinds.PLANT_TICKS;
                            helper.assertValueEqual(
                                    animal.foodFinds().nextPlantTime(),
                                    next[0],
                                    "the time of the look after the one that waited");
                        })
                .thenExecuteAfter(
                        NO_ROOM_TICKS,
                        () ->
                                helper.assertValueEqual(
                                        animal.foodFinds().nextPlantTime(),
                                        next[0],
                                        "the time of the next look some ticks later"));
    }

    /**
     * Uses up the block reads of a tick before the other animals of the test live in it: the
     * animals of a level live in the order in which they came into it, and it comes first.
     */
    private static final class ReadSpender {
        private static final BlockPos CORNER = new BlockPos(20, FLOOR_Y, 20);
        private static final BlockPos OTHER_CORNER = new BlockPos(20, FLOOR_Y, 3);

        private final GameTestHelper helper;
        private final TestRungs first;

        /** It only lends its eyes. */
        private final Dinosaur looker;

        ReadSpender(GameTestHelper helper) {
            this.helper = helper;
            this.first = TestRungs.withNothingElse().spawn(helper, CORNER);
            this.looker =
                    GrowthGameTests.spawn(helper, EntityInit.GALLIMIMUS.get(), OTHER_CORNER, 1);
        }

        void spendsAllInTheNextTick() {
            this.first.inNextTick(At.BRAIN, this::spendAll);
        }

        private void spendAll() {
            ServerLevel level = this.helper.getLevel();
            for (int i = 0; i < GrazeReads.MOST_PER_TICK; i++) {
                if (!GrazeScan.look(level, this.looker, 0).hasRun()) {
                    return;
                }
            }
            this.helper.fail("the allowance has no end");
        }

        void assertSpentAll() {
            this.first.assertSteps(this.helper);
        }
    }

    // The scene.

    /** An arena in the morning, with its floor of grass blocks and no animal of another test. */
    private static PlacedBlocks arena(GameTestHelper helper) {
        setMorning(helper);
        return new PlacedBlocks(helper);
    }

    /** The morning of the day that the save data names, so no step of the needs is left. */
    private static void setMorning(GameTestHelper helper) {
        WalkScenes.requireClockChangeAllowed(helper);
        WalkScenes.removeLeftoverDinosaurs(helper);
        helper.setTime(DrinkGameTests.MORNING);
    }

    /**
     * The arena with short grass on each block of its floor. No grass block lies below the walls,
     * where no animal can eat it.
     */
    private static PlacedBlocks meadow(GameTestHelper helper) {
        return arena(helper)
                .floor(Blocks.COARSE_DIRT)
                .fill(floor(FIRST, FIRST), floor(LAST, LAST), Blocks.GRASS_BLOCK)
                .fill(floor(FIRST, FIRST).above(), floor(LAST, LAST).above(), Blocks.SHORT_GRASS);
    }

    /**
     * One block on the whole floor but for the middle. The places are more than half of the columns
     * at which a look from the middle can read, so with a plant there each look finds one.
     */
    private static void fillRound(PlacedBlocks blocks, Block block) {
        for (BlockPos pos :
                BlockPos.betweenClosed(floor(FIRST, FIRST).above(), floor(LAST, LAST).above())) {
            if (fromMiddle(pos) > BARE_BLOCKS) {
                blocks.fill(pos, pos, block);
            }
        }
    }

    /** How far a place of the arena is from its middle, in blocks along the longer axis. */
    private static int fromMiddle(BlockPos pos) {
        return Math.max(Math.abs(pos.getX() - MIDDLE.getX()), Math.abs(pos.getZ() - MIDDLE.getZ()));
    }

    /** A block of the floor. */
    private static BlockPos floor(int x, int z) {
        return new BlockPos(x, FLOOR_Y - 1, z);
    }

    private static Dinosaur hungry(
            GameTestHelper helper, EntityType<? extends Dinosaur> type, BlockPos pos) {
        return animal(helper, type, pos, HUNGRY_PERCENT);
    }

    /** An adult whose bar changes only by what it eats, and that does not stroll off. */
    private static Dinosaur animal(
            GameTestHelper helper,
            EntityType<? extends Dinosaur> type,
            BlockPos pos,
            float hungerPercent) {
        CompoundTag needs = DrinkGameTests.savedNeeds(DrinkGameTests.FULL_PERCENT);
        needs.putFloat(HUNGER_BAR_KEY, hungerPercent);
        Dinosaur animal = WalkScenes.loadDinosaur(helper, type, needs, pos);
        animal.linger().stayFor(helper.getLevel().getGameTime(), NO_STROLL_TICKS);
        return animal;
    }

    private static void setMobGriefing(ServerLevel level, boolean isOn) {
        level.getGameRules().set(GameRules.MOB_GRIEFING, isOn, level.getServer());
    }

    /** The bar as a share of its maximum. The first tick turns the percents of the data into it. */
    private static float share(Dinosaur animal) {
        return DinoNeedsUtils.getCurrentHunger(animal) / DinoNeedsUtils.getMaxHunger(animal);
    }

    /**
     * The place in the world of the plant that an animal goes to or eats, or null for none. It
     * looks at other places too. Vanilla's {@code relativePos} mirrors a place, so none is used.
     */
    private static @Nullable BlockPos plantOf(GameTestHelper helper, Dinosaur animal) {
        if (!(BrainUtil.getMemory(animal, MemoryModuleType.LOOK_TARGET)
                instanceof BlockPosTracker look)) {
            return null;
        }
        BlockPos place = look.currentBlockPosition();
        BlockState block = helper.getLevel().getBlockState(place);
        return block.is(LOW_PLANTS) || block.is(BlockTags.LEAVES) ? place : null;
    }

    private static boolean looksAt(Dinosaur animal, BlockPos place) {
        return BrainUtil.getMemory(animal, MemoryModuleType.LOOK_TARGET)
                        instanceof BlockPosTracker look
                && look.currentBlockPosition().equals(place);
    }

    private static boolean hasFailed(GameTestHelper helper, Dinosaur animal, BlockPos plant) {
        return animal.failedGoals().isFailedPlant(plant, helper.getLevel().getGameTime());
    }

    /** The blocks of the floor and on it that a Triceratops eats, below the walls too. */
    private static int countPlants(GameTestHelper helper) {
        return count(
                helper,
                floor(FIRST - 1, FIRST - 1),
                floor(LAST + 1, LAST + 1).above(2),
                LOW_PLANTS);
    }

    private static int countLeaves(GameTestHelper helper, BlockPos from, BlockPos to) {
        return count(helper, from, to, BlockTags.LEAVES);
    }

    private static int count(GameTestHelper helper, BlockPos from, BlockPos to, TagKey<Block> tag) {
        int count = 0;
        for (BlockPos pos : BlockPos.betweenClosed(from, to)) {
            count += helper.getBlockState(pos).is(tag) ? 1 : 0;
        }
        return count;
    }

    /**
     * Counts the floor below the walls too. No animal eats a grass block there: a look does not
     * take it, and the wall stops the mouth.
     */
    private static int countOnFloor(GameTestHelper helper, Block block) {
        int count = 0;
        for (BlockPos pos :
                BlockPos.betweenClosed(floor(FIRST - 1, FIRST - 1), floor(LAST + 1, LAST + 1))) {
            count += helper.getBlockState(pos).is(block) ? 1 : 0;
        }
        return count;
    }

    private static void assertFull(GameTestHelper helper, Dinosaur animal) {
        helper.assertTrue(
                animal.tickCount > 1 && share(animal) > 0.9F, "its bar is at " + share(animal));
    }

    private static void assertInTime(GameTestHelper helper, int ticks) {
        helper.assertTrue(
                helper.getTick() <= ticks, "it took " + helper.getTick() + " ticks, not " + ticks);
    }
}
