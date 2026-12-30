package net.dumbcode.projectnublar.entity.dinosaur.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.entity.dinosaur.BareDinosaur;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.tags.TagLoader;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Tests which goals {@link FailedGoals} refuses, and for how long. */
class FailedGoalsTest {
    private static final long NOW = 1_000;
    private static final BlockPos PLACE = new BlockPos(-5, 64, 7);

    private static Map<TagKey<Fluid>, List<Holder<Fluid>>> tagsBefore = Map.of();

    private final FailedGoals goals = new FailedGoals();
    private final Ponds ponds = new Ponds();

    /** Binds the water tag, because a unit test loads no data pack. */
    @BeforeAll
    static void bindTheWater() {
        TestBootstrap.ensure();
        tagsBefore =
                BuiltInRegistries.FLUID
                        .getTags()
                        .collect(
                                Collectors.toMap(
                                        HolderSet.Named::key, tag -> tag.stream().toList()));
        var tags = new HashMap<>(tagsBefore);
        tags.put(
                FluidTags.WATER,
                List.of(
                        BuiltInRegistries.FLUID.wrapAsHolder(Fluids.WATER),
                        BuiltInRegistries.FLUID.wrapAsHolder(Fluids.FLOWING_WATER)));
        bindTags(tags);
    }

    @AfterAll
    static void putTheTagsBack() {
        bindTags(tagsBefore);
    }

    private static void bindTags(Map<TagKey<Fluid>, List<Holder<Fluid>>> tags) {
        BuiltInRegistries.FLUID
                .prepareTagReload(new TagLoader.LoadResult<>(Registries.FLUID, tags))
                .apply();
    }

    @Test
    void aGoalIsRefusedForSixHundredTicksAndNoLonger() {
        Entity item = entity(3);
        this.ponds.fill(PLACE, 1, 1);
        this.goals.addFeeder(PLACE, NOW);
        this.goals.addItem(item, NOW);
        this.goals.addPlant(PLACE, NOW);
        this.goals.addPrey(item, NOW);
        this.goals.addWater(this.ponds, PLACE, NOW);
        for (long tick : new long[] {NOW, NOW + 600}) {
            assertTrue(this.goals.isFailedFeeder(PLACE, tick));
            assertTrue(this.goals.isFailedItem(item, tick));
            assertTrue(this.goals.isFailedPlant(PLACE, tick));
            assertTrue(this.goals.isFailedPrey(item, tick));
            assertTrue(this.goals.isFailedWater(PLACE, tick));
        }
        assertFalse(this.goals.isFailedFeeder(PLACE, NOW + 601));
        assertFalse(this.goals.isFailedItem(item, NOW + 601));
        assertFalse(this.goals.isFailedPlant(PLACE, NOW + 601));
        assertFalse(this.goals.isFailedPrey(item, NOW + 601));
        assertFalse(this.goals.isFailedWater(PLACE, NOW + 601));
    }

    @Test
    void aGoalIsRefusedForItsOwnKindOnly() {
        this.goals.addFeeder(PLACE, NOW);
        assertFalse(this.goals.isFailedPlant(PLACE, NOW));
        assertFalse(this.goals.isFailedWater(PLACE, NOW));
    }

    /** The first one failed again, so the second one is the oldest. */
    @Test
    void theSeventeenthFeederTakesThePlaceOfTheOldest() {
        for (int i = 0; i < 16; i++) {
            this.goals.addFeeder(PLACE.east(i), NOW + i);
        }
        this.goals.addFeeder(PLACE, NOW + 16);
        for (int i = 0; i < 16; i++) {
            assertTrue(this.goals.isFailedFeeder(PLACE.east(i), NOW + 17), "feeder " + i);
        }
        this.goals.addFeeder(PLACE.east(16), NOW + 17);
        assertFalse(this.goals.isFailedFeeder(PLACE.east(1), NOW + 17));
        assertTrue(this.goals.isFailedFeeder(PLACE, NOW + 17));
        assertTrue(this.goals.isFailedFeeder(PLACE.east(2), NOW + 17));
        assertTrue(this.goals.isFailedFeeder(PLACE.east(16), NOW + 17));
    }

    @Test
    void aFeederBesideAFailedOneIsAGoal() {
        this.goals.addFeeder(PLACE, NOW);
        assertFalse(this.goals.isFailedFeeder(PLACE.east(), NOW));
        assertFalse(this.goals.isFailedFeeder(PLACE.above(), NOW));
    }

    @Test
    void anItemCountsByItsId() {
        this.goals.addItem(entity(3), NOW);
        assertTrue(this.goals.isFailedItem(entity(3), NOW));
        assertFalse(this.goals.isFailedItem(entity(4), NOW));
    }

    @Test
    void preyCountsByItsIdAndApartFromItems() {
        this.goals.addItem(entity(3), NOW);
        this.goals.addPrey(entity(4), NOW);
        assertTrue(this.goals.isFailedPrey(entity(4), NOW));
        assertFalse(this.goals.isFailedPrey(entity(3), NOW));
        assertFalse(this.goals.isFailedItem(entity(4), NOW));
    }

    @Test
    void aFailureMarksItsWholePondAndNotTheNextOne() {
        this.ponds.fill(PLACE, 5, 4);
        this.ponds.fill(PLACE.east(6), 5, 4);
        this.goals.addWater(this.ponds, PLACE.east(2), NOW);
        assertEquals(20, this.failedWaters(NOW));
        assertTrue(this.goals.isFailedWater(PLACE.offset(4, 0, 3), NOW));
        assertFalse(this.goals.isFailedWater(PLACE.east(6), NOW));
    }

    /** The next failure starts beside the first piece, and marks as many blocks again. */
    @Test
    void aLakeFailsPieceByPiece() {
        this.ponds.fill(PLACE, 25, 20);
        this.goals.addWater(this.ponds, PLACE, NOW);
        assertEquals(FailedGoals.WATER_BLOCKS, this.failedWaters(NOW));
        assertTrue(this.ponds.reads <= FailedGoals.WATER_BLOCKS * 6, this.ponds.reads + " reads");
        BlockPos next =
                this.ponds.water.stream()
                        .filter(pos -> !this.goals.isFailedWater(pos, NOW + 40))
                        .min((a, b) -> Double.compare(a.distSqr(PLACE), b.distSqr(PLACE)))
                        .orElseThrow();
        this.goals.addWater(this.ponds, next, NOW + 40);
        assertEquals(2 * FailedGoals.WATER_BLOCKS, this.failedWaters(NOW + 40));
        assertEquals(FailedGoals.WATER_BLOCKS, this.failedWaters(NOW + 601));
    }

    private long failedWaters(long now) {
        return this.ponds.water.stream().filter(pos -> this.goals.isFailedWater(pos, now)).count();
    }

    private static Entity entity(int id) {
        Entity entity = BareDinosaur.make();
        entity.setId(id);
        return entity;
    }

    /** Ponds one block deep; every other place is air. It counts the reads. */
    private static final class Ponds implements BlockGetter {
        final Set<BlockPos> water = new HashSet<>();
        int reads;

        void fill(BlockPos corner, int xBlocks, int zBlocks) {
            BlockPos.betweenClosed(corner, corner.offset(xBlocks - 1, 0, zBlocks - 1))
                    .forEach(pos -> this.water.add(pos.immutable()));
        }

        @Override
        public BlockState getBlockState(BlockPos pos) {
            this.reads++;
            return (this.water.contains(pos.immutable()) ? Blocks.WATER : Blocks.AIR)
                    .defaultBlockState();
        }

        @Override
        public FluidState getFluidState(BlockPos pos) {
            return this.getBlockState(pos).getFluidState();
        }

        @Override
        public @Nullable BlockEntity getBlockEntity(BlockPos pos) {
            return null;
        }

        @Override
        public int getHeight() {
            return 384;
        }

        @Override
        public int getMinY() {
            return -64;
        }
    }
}
