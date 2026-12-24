package net.dumbcode.projectnublar.entity.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.WaterMotion;
import net.dumbcode.projectnublar.api.dinosaur.WaterMotion.Column;
import net.dumbcode.projectnublar.api.dinosaur.WaterMotion.Surface;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.tags.TagLoader;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The column probe on small columns of blocks: the ground, the surface, a roof, and its reads. */
class WaterProbeTest {
    private static final double EXACT = 1.0E-6;

    /** The surface of a source block, above the bottom of its cell. */
    private static final double SOURCE_HEIGHT = 0.888889;

    private static final double GALLIMIMUS_HEIGHT = 3.3;
    private static final double GALLIMIMUS_ENTRY = 1.815;

    private static final Predicate<BlockState> NEVER = state -> false;
    private static final Predicate<BlockState> LILY_PADS = state -> state.is(Blocks.LILY_PAD);

    private static Map<TagKey<Fluid>, List<Holder<Fluid>>> tagsBefore = Map.of();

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
    void flowingWaterGivesItsFluidHeightNotTheBlockTop() {
        BlockColumn blocks = new BlockColumn();
        blocks.fill(59, 59, Blocks.STONE.defaultBlockState());
        blocks.fill(60, 60, Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, 4));

        Column column = gallimimusAt(blocks, 60);
        assertEquals(Surface.OPEN, column.surface());
        assertEquals(60.444444, column.surfaceY(), EXACT);
        assertEquals(0.444444, column.depth(), EXACT);
        assertEquals(61, column.waterTopY(), EXACT);
        assertFalse(column.deep());
    }

    @Test
    void theDepthStartsAtTheTopOfTheSolidShape() {
        BlockColumn blocks = pond(60, 61);
        blocks.fill(59, 59, Blocks.SOUL_SAND.defaultBlockState());
        // The feet stand at 59.875, in the cell of the soul sand itself.
        assertEquals(2.013889, gallimimusAt(blocks, 59).depth(), EXACT);
        assertEquals(2.013889, gallimimusAt(blocks, 60).depth(), EXACT);

        blocks.fill(60, 60, waterlogged(Blocks.STONE_SLAB));
        assertEquals(1.388889, gallimimusAt(blocks, 60).depth(), EXACT);
    }

    @Test
    void theTopOfAStairIsTheOneAtTheMiddleOfItsCell() {
        // The high half of a stair takes in the middle when it is at the south or the east side.
        BlockState stair = waterlogged(Blocks.STONE_STAIRS);
        BlockColumn blocks = pond(60, 61);
        blocks.fill(60, 60, stair.setValue(StairBlock.FACING, Direction.SOUTH));
        assertEquals(0.888889, gallimimusAt(blocks, 60).depth(), EXACT);
        blocks.fill(60, 60, stair.setValue(StairBlock.FACING, Direction.NORTH));
        assertEquals(1.388889, gallimimusAt(blocks, 60).depth(), EXACT);
    }

    @Test
    void aLadderAtTheSideOfTheCellIsNoGround() {
        BlockColumn blocks = pond(56, 63);
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            BlockState ladder = waterlogged(Blocks.LADDER).setValue(LadderBlock.FACING, facing);
            blocks.fill(63, 63, ladder);
            Column column = gallimimusAt(blocks, 63);
            assertTrue(column.deep(), facing + " ladder");
            assertEquals(WaterMotion.Mode.SWIM, WaterMotion.classify(column, GALLIMIMUS_ENTRY));
        }
    }

    @Test
    void aDryLadderOverTheWaterIsNoRoof() {
        BlockColumn blocks = pond(56, 63);
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            BlockState ladder = Blocks.LADDER.defaultBlockState();
            blocks.fill(64, 64, ladder.setValue(LadderBlock.FACING, facing));
            assertEquals(Surface.OPEN, gallimimusAt(blocks, 63).surface(), facing + " ladder");
        }
    }

    @Test
    void theScanDownStopsAtACellWithNoWater() {
        BlockColumn blocks = pond(60, 60);
        blocks.fill(59, 59, Blocks.AIR.defaultBlockState());
        blocks.fill(58, 58, Blocks.STONE.defaultBlockState());
        Column column = gallimimusAt(blocks, 60);
        assertTrue(column.deep());
        assertEquals(SOURCE_HEIGHT, column.depth(), EXACT);
        assertEquals(0, blocks.readsIn(58, 58));
    }

    @Test
    void aDryColumnHasNoWater() {
        BlockColumn blocks = new BlockColumn();
        blocks.fill(59, 59, Blocks.STONE.defaultBlockState());
        assertEquals(Surface.NONE, gallimimusAt(blocks, 60).surface());

        // Lava is not water.
        blocks.fill(60, 61, Blocks.LAVA.defaultBlockState());
        assertEquals(Surface.NONE, gallimimusAt(blocks, 60).surface());
    }

    @Test
    void eightDeepWaterIsDeepAfterAtMostThreeReadsDownForAGallimimus() {
        BlockColumn blocks = pond(56, 63);
        Column column = gallimimusAt(blocks, 62);
        assertTrue(column.deep());
        assertEquals(WaterMotion.Mode.SWIM, WaterMotion.classify(column, GALLIMIMUS_ENTRY));
        assertEquals(3, blocks.readsIn(0, 62));
        // Up: the water at 63 and the air on it.
        assertEquals(5, blocks.reads);

        // The most that one probe reads: no ground and no surface in reach.
        BlockColumn ocean = pond(0, 63);
        gallimimusAt(ocean, 30);
        assertEquals(9, ocean.reads);
    }

    @Test
    void aFloodedCaveHasARoof() {
        BlockColumn blocks = pond(60, 63);
        blocks.fill(64, 70, Blocks.STONE.defaultBlockState());
        Column column = gallimimusAt(blocks, 61);
        assertEquals(Surface.ROOFED, column.surface());
        assertEquals(64, column.roofY(), EXACT);
        assertEquals(60.7, WaterMotion.floatTarget(column, 61, 0.5, GALLIMIMUS_HEIGHT), EXACT);
    }

    @Test
    void waterToTheEndOfTheScanIsSubmerged() {
        // A Triceratops hatchling, 0.24 high, 20 blocks under the surface.
        Column column = WaterProbe.probe(pond(30, 63), new BlockPos(0, 44, 0), 0.132, 0.24, NEVER);
        assertEquals(Surface.SUBMERGED, column.surface());
        assertTrue(column.deep());
        // 3 cells up from the feet cell: the last one is 47.
        assertEquals(48, column.waterTopY(), EXACT);
        assertEquals(45, WaterMotion.floatTarget(column, 44, 0.5, 0.24), EXACT);
    }

    @Test
    void theWaterTopIsTheBlockTopOfTheHighestWaterCell() {
        Column column = gallimimusAt(pond(60, 63), 61);
        assertEquals(63.888889, column.surfaceY(), EXACT);
        assertEquals(64, column.waterTopY(), EXACT);
    }

    @Test
    void waterBehindAStoneCellIsNotRead() {
        BlockColumn blocks = pond(60, 61);
        blocks.fill(62, 62, Blocks.STONE.defaultBlockState());
        blocks.fill(63, 66, Blocks.WATER.defaultBlockState());
        Column column = gallimimusAt(blocks, 60);
        assertEquals(Surface.ROOFED, column.surface());
        assertEquals(62, column.roofY(), EXACT);
        assertEquals(62, column.waterTopY(), EXACT);
        assertEquals(1 + SOURCE_HEIGHT, column.depth(), EXACT);
        assertEquals(0, blocks.readsIn(63, 66));
    }

    @Test
    void aLilyPadThatMayBreakIsNoRoof() {
        Column column = fourHighUnder(Blocks.LILY_PAD.defaultBlockState(), LILY_PADS);
        assertEquals(Surface.OPEN, column.surface());
        assertEquals(63.888889, column.surfaceY(), EXACT);
        assertEquals(61.888889, WaterMotion.floatTarget(column, 60, 0.5, 4), EXACT);
    }

    @Test
    void aLilyPadThatMayNotBreakIsARoof() {
        Column column = fourHighUnder(Blocks.LILY_PAD.defaultBlockState(), NEVER);
        assertEquals(Surface.ROOFED, column.surface());
        assertEquals(64, column.roofY(), EXACT);
        assertEquals(60, WaterMotion.floatTarget(column, 60, 0.5, 4), EXACT);
    }

    @Test
    void aSlabIsARoofInBothCases() {
        BlockState slab =
                Blocks.STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
        for (Predicate<BlockState> readAsAir : Set.of(LILY_PADS, NEVER)) {
            Column column = fourHighUnder(slab, readAsAir);
            assertEquals(Surface.ROOFED, column.surface());
            assertEquals(64.5, column.roofY(), EXACT);
        }
    }

    /** The column of an animal 4 blocks high in a pond with its surface at 63.889 and a cover. */
    private static Column fourHighUnder(BlockState cover, Predicate<BlockState> readAsAir) {
        BlockColumn blocks = pond(58, 63);
        blocks.fill(64, 64, cover);
        return WaterProbe.probe(blocks, new BlockPos(0, 60, 0), 2.2, 4, readAsAir);
    }

    private static Column gallimimusAt(BlockColumn blocks, int feetY) {
        return WaterProbe.probe(
                blocks, new BlockPos(0, feetY, 0), GALLIMIMUS_ENTRY, GALLIMIMUS_HEIGHT, NEVER);
    }

    private static BlockState waterlogged(Block block) {
        return block.defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, true);
    }

    /** Still water from {@code lowestY} to {@code highestY}, on stone. */
    private static BlockColumn pond(int lowestY, int highestY) {
        BlockColumn blocks = new BlockColumn();
        blocks.fill(lowestY - 1, lowestY - 1, Blocks.STONE.defaultBlockState());
        blocks.fill(lowestY, highestY, Blocks.WATER.defaultBlockState());
        return blocks;
    }

    /** The blocks at x 0, z 0; every other place is air. It counts the reads. */
    private static final class BlockColumn implements BlockGetter {
        private final Map<BlockPos, BlockState> states = new HashMap<>();
        private final Set<Integer> heightsRead = new HashSet<>();
        private int reads;

        private void fill(int lowestY, int highestY, BlockState state) {
            for (int y = lowestY; y <= highestY; y++) {
                this.states.put(new BlockPos(0, y, 0), state);
            }
        }

        /** How many cells from {@code lowestY} to {@code highestY} were read. */
        private long readsIn(int lowestY, int highestY) {
            return this.heightsRead.stream().filter(y -> y >= lowestY && y <= highestY).count();
        }

        @Override
        public BlockState getBlockState(BlockPos pos) {
            this.reads++;
            this.heightsRead.add(pos.getY());
            return this.states.getOrDefault(pos.immutable(), Blocks.AIR.defaultBlockState());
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
