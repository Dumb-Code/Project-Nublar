package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.WaterSpots;
import net.dumbcode.projectnublar.entity.dinosaur.ai.sensor.NearestBlock;
import net.dumbcode.projectnublar.entity.dinosaur.ai.sensor.SensorSpread;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.pattern.BlockInWorld;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.api.core.sensor.ExtendedSensor;
import net.tslat.smartbrainlib.registry.SBLMemoryTypes;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * GameTests of the search for water and feeders ({@link NearestBlock}) against a plain read of
 * every block, and of the scans that use it. Run a test with {@code /test run
 * projectnublar:<name>}, where the name is the method name in lower case.
 *
 * <p>The blocks of a search test are there for one tick only and touch nothing, so no water flows.
 */
public final class NearestBlockGameTests {
    private static final int RADIUS = 20;
    private static final int ROUNDS = 40;
    private static final int SILENT = Block.UPDATE_CLIENTS | Block.UPDATE_SKIP_ALL_SIDEEFFECTS;

    /** The blocks of a test lie in the arena: 24 to each side and 7 up. */
    private static final int WIDE = 24;

    private static final int LOW = 2;
    private static final int HIGH = 7;

    /** In no other test, and far from the land that is loaded. */
    private static final BlockPos FAR_AWAY = new BlockPos(2_000_000, 64, 2_000_000);

    private static final BlockPos MIDDLE = new BlockPos(12, 2, 12);

    private NearestBlockGameTests() {
        throw new AssertionError("No NearestBlockGameTests instances");
    }

    /** Water, waterlogged slabs and lava at random places, and every third place refused. */
    public static void theSearchFindsTheBlockOfAPlainScan(GameTestHelper helper) {
        RandomSource random = RandomSource.create(7);
        int found = 0;
        for (int round = 0; round < ROUNDS; round++) {
            List<BlockPos> placed = new ArrayList<>();
            for (int block = 0; block < round % 6; block++) {
                placed.add(put(helper, anywhere(random), kind(random.nextInt(3))));
            }
            Vec3 from =
                    Vec3.atLowerCornerOf(helper.absolutePos(anywhere(random)))
                            .add(random.nextDouble(), random.nextDouble(), random.nextDouble());
            int refused = round % 2 == 0 ? 3 : Integer.MAX_VALUE;
            Predicate<BlockPos> places = pos -> Math.floorMod(pos.getX(), refused) != 1;

            BlockPos expected = plainScan(helper.getLevel(), from, WaterSpots::isWater, places);
            BlockPos actual = water(helper.getLevel(), from, places);
            clear(helper, placed);

            helper.assertTrue(
                    expected == null ? actual == null : expected.equals(actual),
                    "round " + round + ": " + actual + ", not " + expected);
            found += expected == null ? 0 : 1;
        }
        helper.assertTrue(found > ROUNDS / 3, "only " + found + " rounds had water to find");
        helper.succeed();
    }

    /** From the middle of a block, the blocks at the same distance to each side. */
    public static void ofTwoEquallyNearBlocksThePlainScansFirstOneWins(GameTestHelper helper) {
        BlockPos middle = helper.absolutePos(MIDDLE);
        for (int steps = 1; steps < 10; steps++) {
            List<BlockPos> placed = new ArrayList<>();
            for (BlockPos side :
                    List.of(
                            MIDDLE.east(steps),
                            MIDDLE.west(steps),
                            MIDDLE.south(steps),
                            MIDDLE.north(steps))) {
                placed.add(put(helper, side, Blocks.WATER.defaultBlockState()));
            }
            BlockPos actual = water(helper.getLevel(), Vec3.atCenterOf(middle), _ -> true);
            clear(helper, placed);
            helper.assertValueEqual(actual, middle.north(steps), "the block at " + steps);
        }
        helper.succeed();
    }

    /** A block one step outside the box, on each of its six sides, is not found. */
    public static void aBlockOutsideTheBoxIsNotFound(GameTestHelper helper) {
        BlockPos middle = helper.absolutePos(MIDDLE);
        BoundingBox box = new BoundingBox(middle).inflatedBy(3);
        for (BlockPos outside :
                List.of(
                        MIDDLE.east(4),
                        MIDDLE.west(4),
                        MIDDLE.south(4),
                        MIDDLE.north(4),
                        MIDDLE.above(4))) {
            BlockPos inside = MIDDLE.offset(outside.subtract(MIDDLE).multiply(3).getX() / 4, 0, 0);
            List<BlockPos> placed = new ArrayList<>();
            placed.add(put(helper, outside, Blocks.WATER.defaultBlockState()));
            BlockPos none = water(helper.getLevel(), Vec3.atCenterOf(middle), box, _ -> true);
            placed.add(put(helper, inside, Blocks.WATER.defaultBlockState()));
            BlockPos one = water(helper.getLevel(), Vec3.atCenterOf(middle), box, _ -> true);
            clear(helper, placed);
            helper.assertTrue(none == null, "it found " + none + " outside the box");
            helper.assertValueEqual(one, helper.absolutePos(inside), "the block in the box");
        }
        helper.succeed();
    }

    /** Below and above the world there is nothing, and land that is not loaded stays so. */
    public static void theSearchLoadsNoLandAndStaysInTheWorld(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos middle = helper.absolutePos(MIDDLE);
        for (int y : new int[] {level.getMinY() - 100, level.getMinY(), level.getMaxY(), 5_000}) {
            Vec3 from = Vec3.atCenterOf(middle.atY(y));
            BlockPos expected = plainScan(level, from, WaterSpots::isWater, _ -> true);
            BlockPos actual = water(level, from, _ -> true);
            helper.assertTrue(
                    expected == null ? actual == null : expected.equals(actual),
                    "at height " + y + ": " + actual + ", not " + expected);
        }
        helper.assertFalse(level.isLoaded(FAR_AWAY), "the far land is loaded");
        BlockPos far = water(level, Vec3.atCenterOf(FAR_AWAY), _ -> true);
        helper.assertTrue(far == null, "it found " + far + " in land that is not loaded");
        helper.assertFalse(level.isLoaded(FAR_AWAY), "the search loaded the far land");
        helper.succeed();
    }

    /** It starves beside a fence and is then fed: its next scan forgets the fence. */
    public static void aFedAnimalForgetsTheFencesAfterOneScan(GameTestHelper helper) {
        BlockPos fence = MIDDLE.east(5);
        helper.setBlock(fence, BlockInit.ELECTRIC_FENCE.get());
        Dinosaur animal = GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), MIDDLE, 1);
        DinoNeedsUtils.setCurrentHunger(animal, 0);
        for (var sensor : animal.getSensors(animal)) {
            tick(helper, sensor, animal);
        }
        helper.assertValueEqual(fences(animal), 1, "the fences that a starving animal knows");

        DinoNeedsUtils.setCurrentHunger(animal, DinoNeedsUtils.getMaxHunger(animal));
        for (var sensor : animal.getSensors(animal)) {
            tick(helper, sensor, animal);
        }
        helper.assertValueEqual(fences(animal), 0, "the fences that a fed animal knows");
        helper.succeed();
    }

    /** A meat-eater that comes into the world hungry goes to its feeder and hunts nothing. */
    public static void aHungryHunterKnowsItsFeederInItsFirstTick(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        Meal.placeFeeder(helper, MIDDLE.east(6), Items.BEEF);
        Dinosaur hunter = GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), MIDDLE, 1);
        DinoNeedsUtils.setCurrentHunger(hunter, DinoNeedsUtils.getMaxHunger(hunter) / 2);
        DinoNeedsUtils.updateHungryFlag(hunter);
        hunter.setNoAi(false);
        boolean[] hasHunted = new boolean[1];
        helper.onEachTick(() ->
                hasHunted[0] |= BrainUtil.hasMemory(hunter, MemoryModuleTypeInit.HUNTING.get()));
        helper.startSequence()
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                BrainUtil.hasMemory(hunter, MemoryModuleTypeInit.IS_EATING.get()),
                                "it does not eat"))
                .thenExecute(() -> helper.assertFalse(hasHunted[0], "it started a hunt"))
                .thenSucceed();
    }

    /** Whether the last scan of an animal for water and food is so new that the next one is far. */
    static boolean hasJustScanned(Dinosaur animal) {
        int period = 20;
        return SensorSpread.ticksToNextScan(animal.level().getGameTime(), animal.getId(), period)
                >= period - 2;
    }

    private static int fences(Dinosaur animal) {
        List<BlockInWorld> blocks = BrainUtil.getMemory(animal, SBLMemoryTypes.NEARBY_BLOCKS.get());
        return blocks == null ? -1 : blocks.size();
    }

    // Every sensor that getSensors makes takes the dinosaur that it was made for.
    @SuppressWarnings("unchecked")
    private static void tick(
            GameTestHelper helper, ExtendedSensor<? extends Dinosaur> sensor, Dinosaur animal) {
        ((ExtendedSensor<Dinosaur>) sensor).tick(helper.getLevel(), animal);
    }

    private static @Nullable BlockPos water(
            ServerLevel level, Vec3 from, Predicate<BlockPos> places) {
        return water(
                level, from, new BoundingBox(BlockPos.containing(from)).inflatedBy(RADIUS), places);
    }

    private static @Nullable BlockPos water(
            ServerLevel level, Vec3 from, BoundingBox box, Predicate<BlockPos> places) {
        return NearestBlock.find(
                level, from, box, LevelChunkSection::hasFluid, WaterSpots::isWater, places);
    }

    /** The search of the sensors before F2.13: it reads every block of the box. */
    private static @Nullable BlockPos plainScan(
            ServerLevel level,
            Vec3 from,
            Predicate<BlockState> states,
            Predicate<BlockPos> places) {
        BlockPos feet = BlockPos.containing(from);
        BlockPos nearest = null;
        double nearestSqr = Double.MAX_VALUE;
        for (BlockPos pos :
                BlockPos.betweenClosed(
                        feet.offset(-RADIUS, -RADIUS, -RADIUS),
                        feet.offset(RADIUS, RADIUS, RADIUS))) {
            double distanceSqr = pos.distToCenterSqr(from);
            if (distanceSqr < nearestSqr
                    && level.isLoaded(pos)
                    && states.test(level.getBlockState(pos))
                    && places.test(pos)) {
                nearest = pos.immutable();
                nearestSqr = distanceSqr;
            }
        }
        return nearest;
    }

    private static BlockPos anywhere(RandomSource random) {
        return new BlockPos(
                random.nextInt(WIDE),
                random.nextIntBetweenInclusive(LOW, HIGH),
                random.nextInt(WIDE));
    }

    private static BlockState kind(int number) {
        return switch (number) {
            case 0 -> Blocks.WATER.defaultBlockState();
            case 1 ->
                    Blocks.OAK_SLAB
                            .defaultBlockState()
                            .setValue(BlockStateProperties.WATERLOGGED, true);
            default -> Blocks.LAVA.defaultBlockState();
        };
    }

    private static BlockPos put(GameTestHelper helper, BlockPos relative, BlockState state) {
        BlockPos pos = helper.absolutePos(relative);
        helper.getLevel().setBlock(pos, state, SILENT);
        return pos;
    }

    private static void clear(GameTestHelper helper, List<BlockPos> placed) {
        for (BlockPos pos : placed) {
            helper.getLevel().setBlock(pos, Blocks.AIR.defaultBlockState(), SILENT);
        }
    }
}
