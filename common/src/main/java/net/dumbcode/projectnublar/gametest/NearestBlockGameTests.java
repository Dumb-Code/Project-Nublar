package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.NearestBlock;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SensorSpread;
import net.dumbcode.projectnublar.entity.dinosaur.ai.WaterSpots;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityTypes;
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
import net.tslat.smartbrainlib.api.core.sensor.custom.NearbyBlocksSensor;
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

    /** The blocks of a test lie in the arena: 24 to each side, and in the air above it. */
    private static final int WIDE = 24;

    private static final int LOW = 2;
    private static final int HIGH = 30;

    private static final BlockState WATER = Blocks.WATER.defaultBlockState();

    /** In no other test, and far from the land that is loaded. */
    private static final BlockPos FAR_AWAY = new BlockPos(2_000_000, 64, 2_000_000);

    private static final BlockPos MIDDLE = new BlockPos(12, 2, 12);

    private NearestBlockGameTests() {
        throw new AssertionError("No NearestBlockGameTests instances");
    }

    /** Water, waterlogged slabs and lava at random places, and one place refused. */
    public static void theSearchFindsTheBlockOfAPlainScan(GameTestHelper helper) {
        RandomSource random = RandomSource.create(7);
        int found = 0;
        int[] refusals = new int[1];
        for (int round = 0; round < ROUNDS; round++) {
            List<Placed> placed = new ArrayList<>();
            for (int block = 0; block < round % 6; block++) {
                placed.add(put(helper, anywhere(random), kind(random.nextInt(3))));
            }
            BlockPos refused = placed.isEmpty() ? BlockPos.ZERO : placed.getFirst().pos();
            Vec3 from =
                    Vec3.atLowerCornerOf(helper.absolutePos(anywhere(random)))
                            .add(random.nextDouble(), random.nextDouble(), random.nextDouble());
            Predicate<BlockPos> places =
                    pos -> {
                        refusals[0] += pos.equals(refused) ? 1 : 0;
                        return !pos.equals(refused);
                    };
            found += assertAsPlainScan(helper, from, places) ? 1 : 0;
            restore(helper, placed);
        }
        helper.assertTrue(found > ROUNDS / 3, "only " + found + " rounds had water to find");
        helper.assertTrue(refusals[0] > ROUNDS / 3, "only " + refusals[0] + " refusals");
        helper.succeed();
    }

    /**
     * Blocks at the same distance along each axis, round middles so many that the sections of the
     * two blocks and their distances come out in every way.
     */
    public static void ofTwoEquallyNearBlocksThePlainScansFirstOneWins(GameTestHelper helper) {
        for (Direction.Axis axis : Direction.Axis.values()) {
            for (int way = 0; way < 16; way++) {
                BlockPos middle = new BlockPos(4 + way, 12 + way, 4 + way);
                int steps = 1 + way % 4;
                List<Placed> placed = new ArrayList<>();
                placed.add(put(helper, middle.relative(axis, steps), WATER));
                placed.add(put(helper, middle.relative(axis, -steps), WATER));
                Vec3 from = Vec3.atCenterOf(helper.absolutePos(middle));
                boolean isFound = assertAsPlainScan(helper, from, _ -> true);
                restore(helper, placed);
                helper.assertTrue(isFound, "nothing found along " + axis);
            }
        }
        helper.succeed();
    }

    /** A block one step outside the box is not found, and one at its edge is, on all six sides. */
    public static void aBlockOutsideTheBoxIsNotFound(GameTestHelper helper) {
        BlockPos middle = MIDDLE.above(12);
        Vec3 from = Vec3.atCenterOf(helper.absolutePos(middle));
        BoundingBox box = new BoundingBox(helper.absolutePos(middle)).inflatedBy(3);
        for (Direction side : Direction.values()) {
            List<Placed> placed = new ArrayList<>();
            placed.add(put(helper, middle.relative(side, 4), WATER));
            BlockPos none = water(helper.getLevel(), from, box, _ -> true);
            placed.add(put(helper, middle.relative(side, 3), WATER));
            BlockPos one = water(helper.getLevel(), from, box, _ -> true);
            restore(helper, placed);
            helper.assertTrue(none == null, "it found " + none + " outside the box");
            helper.assertValueEqual(
                    one, helper.absolutePos(middle.relative(side, 3)), "the block to " + side);
        }
        helper.succeed();
    }

    /** It finds the lowest and the highest block of the world, and nothing past them. */
    public static void theSearchLoadsNoLandAndStaysInTheWorld(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos middle = helper.absolutePos(MIDDLE);
        int lowest = level.getMinY();
        int highest = level.getMaxY();
        for (int y : new int[] {lowest, highest}) {
            BlockPos edge = middle.atY(y);
            List<Placed> placed = List.of(putAt(level, edge, WATER));
            BlockPos beside = water(level, Vec3.atCenterOf(edge.east(2)), _ -> true);
            BlockPos past =
                    water(level, Vec3.atCenterOf(edge.above(y == lowest ? -9 : 9)), _ -> true);
            restore(helper, placed);
            helper.assertValueEqual(beside, edge, "the block at height " + y);
            helper.assertValueEqual(past, edge, "the block at height " + y + " from past it");
        }
        for (int y : new int[] {lowest - 100, highest + 100}) {
            BlockPos none = water(level, Vec3.atCenterOf(middle.atY(y)), _ -> true);
            helper.assertTrue(none == null, "it found " + none + " from height " + y);
        }
        helper.assertFalse(level.isLoaded(FAR_AWAY), "the far land is loaded");
        BlockPos far = water(level, Vec3.atCenterOf(FAR_AWAY), _ -> true);
        helper.assertTrue(far == null, "it found " + far + " in land that is not loaded");
        helper.assertFalse(level.isLoaded(FAR_AWAY), "the search loaded the far land");
        helper.succeed();
    }

    /**
     * An animal that starves looks for no fence 5 blocks away. One that was told of the fence and
     * is then fed forgets it in its next scan.
     */
    public static void aFedAnimalForgetsTheFencesAfterOneScan(GameTestHelper helper) {
        BlockPos fence = MIDDLE.east(5);
        helper.setBlock(fence, BlockInit.ELECTRIC_FENCE.get());
        Dinosaur animal = GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), MIDDLE, 1);
        // The animal has no AI, so only this test ticks its sensors.
        List<ExtendedSensor<Dinosaur>> sensors = sensors(animal);
        DinoNeedsUtils.setCurrentHunger(animal, 0);
        sensors.forEach(sensor -> sensor.tick(helper.getLevel(), animal));
        helper.assertFalse(
                BrainUtil.hasMemory(animal, SBLMemoryTypes.NEARBY_BLOCKS.get()),
                "a starving animal looks for fences");

        BrainUtil.setMemory(
                animal,
                SBLMemoryTypes.NEARBY_BLOCKS.get(),
                List.of(new BlockInWorld(helper.getLevel(), helper.absolutePos(fence), true)));
        DinoNeedsUtils.setCurrentHunger(animal, DinoNeedsUtils.getMaxHunger(animal));
        int period = NublarConfig.fenceSensorScanIntervalTicks();
        helper.onEachTick(() -> sensors.forEach(sensor -> sensor.tick(helper.getLevel(), animal)));
        helper.startSequence()
                .thenIdle(period + 1)
                .thenExecute(() ->
                        helper.assertFalse(
                                BrainUtil.hasMemory(animal, SBLMemoryTypes.NEARBY_BLOCKS.get()),
                                "a fed animal still knows the fence"))
                .thenSucceed();
    }

    /** A meat-eater that comes into the world hungry goes to its feeder and hunts nothing. */
    public static void aHungryHunterKnowsItsFeederInItsFirstTick(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        BlockPos feeder = MIDDLE.east(6);
        Meal.placeFeeder(helper, feeder, Items.BEEF);
        helper.spawn(EntityTypes.COW, MIDDLE.west(8)).setNoAi(true);
        Dinosaur hunter = GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), MIDDLE, 1);
        DinoNeedsUtils.setCurrentHunger(hunter, DinoNeedsUtils.getMaxHunger(hunter) / 2);
        DinoNeedsUtils.updateHungryFlag(hunter);
        hunter.setNoAi(false);
        BlockPos[] firstKnown = new BlockPos[1];
        boolean[] hasLived = new boolean[1];
        boolean[] hasHunted = new boolean[1];
        helper.onEachTick(() -> {
            if (!hasLived[0] && hunter.tickCount > 0) {
                hasLived[0] = true;
                firstKnown[0] =
                        BrainUtil.getMemory(hunter, MemoryModuleTypeInit.HAS_FOUND_FEEDER.get());
            }
            hasHunted[0] |= BrainUtil.hasMemory(hunter, MemoryModuleTypeInit.HUNTING.get());
        });
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(hasLived[0], "it did not live yet"))
                .thenExecute(() ->
                        helper.assertTrue(
                                helper.absolutePos(feeder).equals(firstKnown[0]),
                                "after its first tick it knows the feeder " + firstKnown[0]))
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                BrainUtil.hasMemory(hunter, MemoryModuleTypeInit.IS_EATING.get()),
                                "it does not eat"))
                .thenExecute(() -> helper.assertFalse(hasHunted[0], "it started a hunt"))
                .thenSucceed();
    }

    /**
     * All sensors of two animals scan in the first tick, then each only in the ticks of its animal,
     * and so again after a stop.
     */
    public static void eachAnimalKeepsATickOfItsOwnToScan(GameTestHelper helper) {
        List<Dinosaur> animals =
                List.of(
                        GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), MIDDLE, 1),
                        GrowthGameTests.spawn(
                                helper, EntityInit.GALLIMIMUS.get(), MIDDLE.east(4), 1));
        List<Scans> all = new ArrayList<>();
        for (Dinosaur animal : animals) {
            for (ExtendedSensor<Dinosaur> sensor : sensors(animal)) {
                boolean isFence = sensor instanceof NearbyBlocksSensor;
                int period = isFence ? NublarConfig.fenceSensorScanIntervalTicks() : 20;
                all.add(new Scans(helper, animal, sensor, period));
            }
        }
        helper.assertValueEqual(all.size(), 10, "the sensors of two animals");
        int[] tick = new int[1];
        helper.onEachTick(() -> {
            int now = tick[0]++;
            if (now < 50 || now >= 100) {
                boolean isFirst = now == 0 || now == 100;
                all.forEach(scans -> scans.tick(isFirst));
            }
        });
        helper.runAfterDelay(155, helper::succeed);
    }

    /** Whether the last scan of an animal for water and food is so new that the next one is far. */
    static boolean hasJustScanned(Dinosaur animal) {
        int period = 20;
        return SensorSpread.ticksToNextScan(animal.level().getGameTime(), animal.getId(), period)
                >= period - 2;
    }

    // Every sensor that getSensors makes takes the dinosaur that it was made for.
    @SuppressWarnings("unchecked")
    private static List<ExtendedSensor<Dinosaur>> sensors(Dinosaur animal) {
        List<ExtendedSensor<Dinosaur>> sensors = new ArrayList<>();
        for (ExtendedSensor<? extends Dinosaur> sensor : animal.getSensors(animal)) {
            sensors.add((ExtendedSensor<Dinosaur>) sensor);
        }
        return sensors;
    }

    /** Returns whether there was a block to find. */
    private static boolean assertAsPlainScan(
            GameTestHelper helper, Vec3 from, Predicate<BlockPos> places) {
        BlockPos expected = plainScan(helper.getLevel(), from, WaterSpots::isWater, places);
        BlockPos actual = water(helper.getLevel(), from, places);
        helper.assertTrue(
                Objects.equals(expected, actual),
                "from " + from + " it found " + actual + ", not " + expected);
        return expected != null;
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

    private static Placed put(GameTestHelper helper, BlockPos relative, BlockState state) {
        return putAt(helper.getLevel(), helper.absolutePos(relative), state);
    }

    private static Placed putAt(ServerLevel level, BlockPos pos, BlockState state) {
        Placed placed = new Placed(pos, level.getBlockState(pos));
        level.setBlock(pos, state, SILENT);
        return placed;
    }

    private static void restore(GameTestHelper helper, List<Placed> placed) {
        for (Placed block : placed.reversed()) {
            helper.getLevel().setBlock(block.pos(), block.before(), SILENT);
        }
    }

    private record Placed(BlockPos pos, BlockState before) {}

    /** One sensor of an animal with no AI, which only the test ticks. */
    private static final class Scans {
        private final GameTestHelper helper;
        private final Dinosaur animal;
        private final ExtendedSensor<Dinosaur> sensor;
        private final int period;
        private boolean hasScanned;

        private Scans(
                GameTestHelper helper,
                Dinosaur animal,
                ExtendedSensor<Dinosaur> sensor,
                int period) {
            this.helper = helper;
            this.animal = animal;
            this.sensor = sensor;
            this.period = period;
            sensor.afterScanning(_ -> this.hasScanned = true);
        }

        private void tick(boolean isFirst) {
            this.hasScanned = false;
            this.sensor.tick(this.helper.getLevel(), this.animal);
            long time = this.helper.getLevel().getGameTime();
            boolean isItsTick = Math.floorMod(time + this.animal.getId() + 1, this.period) == 0;
            this.helper.assertValueEqual(
                    this.hasScanned,
                    isFirst || isItsTick,
                    "a scan of " + this.sensor + " at " + time);
        }
    }
}
