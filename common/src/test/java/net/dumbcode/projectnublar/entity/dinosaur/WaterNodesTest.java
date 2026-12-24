package net.dumbcode.projectnublar.entity.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.entity.dinosaur.WaterNodes.Body;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.tags.TagLoader;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.CollisionGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The water of one search on small worlds of blocks. The ground lies at 60, so a pond with its
 * surface in row 63 is 4 blocks deep, less the 1/9 block that a water source lacks at its top.
 */
class WaterNodesTest {
    private static final double EXACT = 1.0E-6;
    private static final int FLOOR = 59;
    private static final int SURFACE = 63;

    /** 3 blocks high, 1.5 wide: it swims in water deeper than 1.65. */
    private static final Body THREE_HIGH = body(2, 1.5, 3);

    /** One block column wide, so there is a gap between two of its places. */
    private static final Body NARROW = body(1, 0.67, 2.1);

    /** An adult: it floats 3.08 deep and swims in water deeper than 2.2. */
    private static final Body TYRANNOSAURUS = new Body(2, 1.56, 4, 4, 0.77, 2.2, 1);

    /** An adult: it floats 2.112 deep and swims in water deeper than 1.716. */
    private static final Body GALLIMIMUS = new Body(2, 1.2, 2.6, 3.3, 0.64, 1.716, 1);

    /** A Tyrannosaurus with a large size gene: it floats 4.004 deep. */
    private static final Body TALL_TYRANNOSAURUS = new Body(3, 2.03, 5.2, 5.2, 0.77, 2.86, 1.5);

    private static final Predicate<BlockState> NEVER = state -> false;
    private static final Predicate<BlockState> LILY_PADS = state -> state.is(Blocks.LILY_PAD);

    /** Stands for an electric fence: as the wire there, tripwire has no shape in the cache. */
    private static final Predicate<BlockState> WIRES = state -> state.is(Blocks.TRIPWIRE);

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
    void aSwimNodeLiesInTheHighestCellOfDeepWater() {
        WaterNodes nodes = search(pond(SURFACE), THREE_HIGH, NEVER);
        assertTrue(nodes.canSwimAt(0, SURFACE, 0));
        assertFalse(nodes.canSwimAt(0, SURFACE - 1, 0));
        assertFalse(nodes.canSwimAt(0, SURFACE + 1, 0));
        assertEquals(62.388889, nodes.swimFeet(0, SURFACE, 0), EXACT);

        // The same body wades in water 1 block deep.
        assertFalse(search(pond(FLOOR + 1), THREE_HIGH, NEVER).canSwimAt(0, FLOOR + 1, 0));
    }

    @Test
    void aSwimNodeNeedsWaterUnderTheWholeFootprint() {
        Pond pond = pond(SURFACE);
        pond.fill(1, FLOOR, 1, SURFACE, Blocks.STONE);
        assertFalse(search(pond, THREE_HIGH, NEVER).canSwimAt(0, SURFACE, 0));
        assertTrue(search(pond, THREE_HIGH, NEVER).canSwimAt(-1, SURFACE, -1));
    }

    @Test
    void aDeckOneAboveTheSurfaceGivesNoSwimNodeForAThreeHighBody() {
        // The body reaches 1.5 blocks above the water, to 65.39. The deck is over one column.
        assertFalse(underDeck(SURFACE + 2).canSwimAt(0, SURFACE, 0));
        assertTrue(underDeck(SURFACE + 3).canSwimAt(0, SURFACE, 0));
    }

    private static WaterNodes underDeck(int y) {
        Pond pond = pond(SURFACE);
        pond.set(1, y, 1, Blocks.STONE);
        return search(pond, THREE_HIGH, NEVER);
    }

    /** The low body is 0.5 blocks high, and its head stays under the water. */
    @Test
    void aFenceClosesEachNodeWhoseBodyIsInItAndOneInTheFirstRowOverTheWater() {
        Body low = body(1, 0.4, 0.5);
        assertFalse(underWire(SURFACE + 1).canSwimAt(0, SURFACE, 0));
        assertFalse(search(wire(SURFACE + 1), low, NEVER).canSwimAt(1, SURFACE, 1));
        assertTrue(search(wire(SURFACE + 1), low, NEVER).canSwimAt(0, SURFACE, 1));
        // The high body reaches to 65.39, into the second row over the water.
        assertFalse(underWire(SURFACE + 2).canSwimAt(0, SURFACE, 0));
        assertTrue(search(wire(SURFACE + 2), low, NEVER).canSwimAt(1, SURFACE, 1));
        assertTrue(underWire(SURFACE + 3).canSwimAt(0, SURFACE, 0));
        // A desperate animal goes at the fence.
        assertTrue(search(wire(SURFACE + 1), THREE_HIGH, NEVER, true).canSwimAt(0, SURFACE, 0));
    }

    private static WaterNodes underWire(int y) {
        return search(wire(y), THREE_HIGH, NEVER);
    }

    private static Pond wire(int y) {
        Pond pond = pond(SURFACE);
        pond.set(1, y, 1, Blocks.TRIPWIRE);
        return pond;
    }

    @Test
    void lavaAboveTheSurfaceGivesNoNode() {
        Pond pond = pond(SURFACE);
        pond.set(1, SURFACE + 2, 0, Blocks.LAVA);
        assertFalse(search(pond, THREE_HIGH, NEVER).canSwimAt(0, SURFACE, 0));
        pond.set(1, SURFACE + 2, 0, Blocks.AIR);
        assertTrue(search(pond, THREE_HIGH, NEVER).canSwimAt(0, SURFACE, 0));
    }

    /** The body swims past the fence on both sides of it, but not across the corner. */
    @Test
    void aWaterloggedFenceBetweenTwoNodesBlocksTheStep() {
        Pond pond = pond(SURFACE);
        BlockState fence =
                Blocks.OAK_FENCE
                        .defaultBlockState()
                        .setValue(FenceBlock.WATERLOGGED, true)
                        .setValue(FenceBlock.NORTH, true)
                        .setValue(FenceBlock.WEST, true);
        pond.set(1, SURFACE, 1, fence);
        WaterNodes nodes = search(pond, NARROW, NEVER);
        assertTrue(nodes.canSwimAt(1, SURFACE, 0));
        assertTrue(nodes.canSwimAt(0, SURFACE, 1));
        assertFalse(isWayFree(nodes, 1, 0, 0, 1));
        assertTrue(isWayFree(nodes, 0, 0, 0, 1));
        assertFalse(nodes.canSwimAt(1, SURFACE, 1));

        pond.set(1, SURFACE, 1, Blocks.WATER);
        assertTrue(isWayFree(search(pond, NARROW, NEVER), 1, 0, 0, 1));
    }

    private static boolean isWayFree(WaterNodes nodes, int fromX, int fromZ, int toX, int toZ) {
        double feet = nodes.swimFeet(fromX, SURFACE, fromZ);
        return nodes.isWayFree(fromX, feet, fromZ, toX, SURFACE, toZ);
    }

    /** The body goes over the bank first and then down. */
    @Test
    void aBlockOverTheWayFromTheBankBlocksTheStep() {
        Pond pond = pond(SURFACE);
        pond.fill(0, FLOOR, 0, SURFACE, Blocks.STONE);
        double bank = SURFACE + 1;
        assertTrue(search(pond, NARROW, NEVER).isWayFree(0, bank, 0, 1, SURFACE, 0));
        // The swimmer's head is at 65.94 and passes below the block, the walker's at 66.1 does not.
        pond.set(1, SURFACE + 3, 0, Blocks.STONE);
        assertTrue(search(pond, NARROW, NEVER).canSwimAt(1, SURFACE, 0));
        assertFalse(search(pond, NARROW, NEVER).isWayFree(0, bank, 0, 1, SURFACE, 0));
    }

    // Ground under the feet of a swimmer.

    @Test
    void aSwimmerGoesOverAStepOfTheBottomInBothDirections() {
        assertGoesOverTheStep(TYRANNOSAURUS, SURFACE, 60.808889);
        assertGoesOverTheStep(GALLIMIMUS, SURFACE - 1, 60.776889);
    }

    /**
     * The water is 4 or 3 blocks deep, and one block less on one side of the line at x 0. The feet
     * are on the higher ground, at 61, as soon as one column of the body is over it.
     */
    private static void assertGoesOverTheStep(Body body, int surface, double line) {
        for (boolean isEastHigh : new boolean[] {true, false}) {
            Pond pond = pond(surface);
            raise(pond, isEastHigh, FLOOR + 1);
            WaterNodes nodes = search(pond, body, NEVER);
            for (int x = -3; x <= 2; x++) {
                boolean isOverStep = isEastHigh ? x + 1 >= 0 : x < 0;
                String place = "at x " + x + ", the east is high: " + isEastHigh;
                assertTrue(nodes.canSwimAt(x, surface, 0), place);
                assertEquals(isOverStep ? 61 : line, nodes.swimFeet(x, surface, 0), EXACT, place);
            }
            for (int x = -3; x < 2; x++) {
                double west = nodes.swimFeet(x, surface, 0);
                double east = nodes.swimFeet(x + 1, surface, 0);
                assertTrue(nodes.isWayFree(x, west, 0, x + 1, surface, 0), "east from " + x);
                assertTrue(nodes.isWayFree(x + 1, east, 0, x, surface, 0), "west to " + x);
            }
        }
    }

    /** Fills the columns from x 0 on, or those before it, with stone up to a row. */
    private static void raise(Pond pond, boolean isEastHigh, int highestY) {
        int first = isEastHigh ? 0 : -3;
        int last = isEastHigh ? 3 : -1;
        for (int x = first; x <= last; x++) {
            for (int z = -3; z <= 3; z++) {
                pond.fill(x, FLOOR, z, highestY, Blocks.STONE);
            }
        }
    }

    /** The line of the body is at 59.885, under the ground of water 4 blocks deep. */
    @Test
    void theGroundIsFoundWhetherTheSearchReadsTheTopOrTheBottomOfTheWaterFirst() {
        Pond pond = pond(SURFACE);
        WaterNodes fromTop = search(pond, TALL_TYRANNOSAURUS, NEVER);
        assertTrue(fromTop.canSwimAt(0, SURFACE, 0));
        assertEquals(60, fromTop.swimFeet(0, SURFACE, 0), EXACT);

        WaterNodes fromBottom = search(pond, TALL_TYRANNOSAURUS, NEVER);
        assertSwimWater(fromBottom, 3, FLOOR + 1);
        assertTrue(fromBottom.canSwimAt(0, SURFACE, 0));
        assertEquals(60, fromBottom.swimFeet(0, SURFACE, 0), EXACT);
    }

    /** Up from the lowest cell the scan ends in the sixth one, the highest cell of the water. */
    @Test
    void theSurfaceIsFoundWhenAScanFromTheBottomEndsRightUnderIt() {
        int surface = FLOOR + 6;
        WaterNodes nodes = search(pond(surface), THREE_HIGH, NEVER);
        assertSwimWater(nodes, 2, FLOOR + 1);
        assertTrue(nodes.canSwimAt(0, surface, 0));
    }

    /** Reads one row of the water under a body at 0, 0. */
    private static void assertSwimWater(WaterNodes nodes, int columns, int y) {
        for (int x = 0; x < columns; x++) {
            for (int z = 0; z < columns; z++) {
                assertTrue(nodes.isSwimWater(x, y, z));
            }
        }
    }

    /** The body is 4.2 blocks high: under the deck it reaches 64.85, and 65.2 over the step. */
    @Test
    void aDeckClosesTheNodeWhereTheGroundLiftsTheBodyIntoIt() {
        Pond pond = pond(SURFACE);
        raise(pond, true, FLOOR + 1);
        for (int x = -3; x <= 3; x++) {
            for (int z = -3; z <= 3; z++) {
                pond.set(x, SURFACE + 2, z, Blocks.STONE);
            }
        }
        WaterNodes nodes = search(pond, new Body(2, 1.64, 4.2, 4.2, 0.77, 2.31, 1.5), NEVER);
        assertTrue(nodes.canSwimAt(-2, SURFACE, 0));
        assertFalse(nodes.canSwimAt(-1, SURFACE, 0));
        assertFalse(nodes.canSwimAt(1, SURFACE, 0));
    }

    /** The ledge lies one block under the water block, 2.2 blocks over the feet of the swimmer. */
    @Test
    void aSwimmerGoesDownFromALedgeThatIsTooHighForItsStepButNotUp() {
        Pond pond = pond(SURFACE);
        raise(pond, false, SURFACE - 1);
        WaterNodes nodes = search(pond, TYRANNOSAURUS, NEVER);
        assertEquals(63, nodes.swimFeet(-1, SURFACE, 0), EXACT);
        assertTrue(nodes.isWayFree(-1, 63, 0, 0, SURFACE, 0));
        assertFalse(nodes.isWayFree(0, 60.808889, 0, -1, SURFACE, 0));
    }

    /** The top of the fence is at 61.5: over the line of one body, under that of the other. */
    @Test
    void aFenceOnTheBottomIsNoGroundForASwimmer() {
        Pond pond = pond(SURFACE);
        BlockState fence =
                Blocks.OAK_FENCE.defaultBlockState().setValue(FenceBlock.WATERLOGGED, true);
        pond.set(1, FLOOR + 1, 1, fence);
        assertFalse(search(pond, TYRANNOSAURUS, NEVER).canSwimAt(0, SURFACE, 0));
        assertTrue(search(pond, THREE_HIGH, NEVER).canSwimAt(0, SURFACE, 0));
    }

    /** The shore is the block at 0, 0, and the water beside it is 1 or 4 blocks deep. */
    @Test
    void aShoreCellBesideSwimWaterIsNotWalkable() throws ReflectiveOperationException {
        assertEquals(PathType.WATER_BORDER, typeOnShore(SURFACE, SURFACE));
        assertEquals(PathType.WALKABLE, typeOnShore(SURFACE, SURFACE - 1));
        // One deep column at a corner is enough.
        Pond pond = shore(SURFACE, SURFACE - 1);
        pond.fill(1, FLOOR, 1, SURFACE, Blocks.WATER);
        assertEquals(PathType.WATER_BORDER, typeAt(pond, 0, SURFACE + 1, 0));
    }

    private static PathType typeOnShore(int surface, int ground)
            throws ReflectiveOperationException {
        return typeAt(shore(surface, ground), 0, surface + 1, 0);
    }

    /** A pond with the ground up to {@code ground} and a dry block up to the surface at 0, 0. */
    private static Pond shore(int surface, int ground) {
        Pond pond = pond(surface);
        if (ground < surface) {
            for (int x = -3; x <= 3; x++) {
                for (int z = -3; z <= 3; z++) {
                    pond.fill(x, FLOOR, z, ground, Blocks.STONE);
                }
            }
        }
        pond.fill(0, FLOOR, 0, surface, Blocks.STONE);
        return pond;
    }

    /** Vanilla's type of one block, in the view that the search gives to vanilla. */
    private static PathType typeAt(Pond pond, int x, int y, int z)
            throws ReflectiveOperationException {
        PathfindingContext view =
                search(pond, THREE_HIGH, NEVER).view(pond, withoutConstructor(Cow.class));
        return WalkNodeEvaluator.getPathTypeStatic(view, new BlockPos.MutableBlockPos(x, y, z));
    }

    /** An animal with no level: vanilla's view asks it only for its level and its place. */
    private static <T> T withoutConstructor(Class<T> type) throws ReflectiveOperationException {
        // By name, because javac warns on a direct use of Unsafe.
        Class<?> unsafeType = Class.forName("sun.misc.Unsafe");
        Field field = unsafeType.getDeclaredField("theUnsafe");
        field.setAccessible(true);
        return type.cast(
                unsafeType
                        .getMethod("allocateInstance", Class.class)
                        .invoke(field.get(null), type));
    }

    @Test
    void aLilyPadThatMayBreakLeavesTheColumnOpen() {
        Pond deep = pond(SURFACE);
        deep.set(0, SURFACE + 1, 0, Blocks.LILY_PAD);
        WaterNodes nodes = search(deep, THREE_HIGH, LILY_PADS);
        assertTrue(nodes.canSwimAt(0, SURFACE, 0));
        assertEquals(PathType.OPEN, nodes.typeOf(0, SURFACE + 1, 0, PathType.TRAPDOOR));

        Pond shallow = pond(FLOOR + 1);
        shallow.set(0, FLOOR + 2, 0, Blocks.LILY_PAD);
        nodes = search(shallow, THREE_HIGH, LILY_PADS);
        assertEquals(PathType.OPEN, nodes.typeOf(0, FLOOR + 1, 0, PathType.WATER));
        assertFalse(nodes.isUnderRoof(0, FLOOR + 1, 0));

        // A pad on ice does not break, and a slab on water neither.
        shallow.set(0, FLOOR + 1, 0, Blocks.ICE);
        assertEquals(
                PathType.TRAPDOOR,
                search(shallow, THREE_HIGH, LILY_PADS).typeOf(0, FLOOR + 2, 0, PathType.TRAPDOOR));
        deep.set(0, SURFACE + 1, 0, Blocks.STONE_SLAB);
        assertFalse(search(deep, THREE_HIGH, LILY_PADS).canSwimAt(0, SURFACE, 0));
    }

    /** A slab has the type of ground, so the view must see that it lies on water. */
    @Test
    void aCoverWithTheTypeOfGroundIsOpenOnWaterOnly() throws ReflectiveOperationException {
        Pond pond = pond(SURFACE);
        pond.set(0, SURFACE + 1, 0, Blocks.STONE_SLAB);
        pond.set(1, SURFACE, 0, Blocks.STONE);
        pond.set(1, SURFACE + 1, 0, Blocks.STONE_SLAB);
        PathfindingContext view =
                search(pond, THREE_HIGH, state -> state.is(Blocks.STONE_SLAB))
                        .view(pond, withoutConstructor(Cow.class));
        assertEquals(PathType.OPEN, view.getPathTypeFromState(0, SURFACE + 1, 0));
        assertEquals(PathType.BLOCKED, view.getPathTypeFromState(1, SURFACE + 1, 0));
    }

    @Test
    void aLilyPadThatMayNotBreakClosesTheNodeUnderIt() {
        Pond deep = pond(SURFACE);
        deep.set(1, SURFACE + 1, 1, Blocks.LILY_PAD);
        WaterNodes nodes = search(deep, THREE_HIGH, NEVER);
        assertFalse(nodes.canSwimAt(0, SURFACE, 0));
        assertEquals(PathType.TRAPDOOR, nodes.typeOf(1, SURFACE + 1, 1, PathType.TRAPDOOR));

        Pond shallow = pond(FLOOR + 1);
        shallow.set(1, FLOOR + 2, 1, Blocks.LILY_PAD);
        nodes = search(shallow, THREE_HIGH, NEVER);
        assertTrue(nodes.isUnderRoof(0, FLOOR + 1, 0));
        assertFalse(nodes.isUnderRoof(-1, FLOOR + 1, -1));
        // The body on top of the pad stands above the water.
        assertFalse(nodes.isUnderRoof(0, FLOOR + 2, 0));
    }

    /** An adult Brachiosaurus: 3 columns on each axis, 13 rows, so 117 cells. */
    @Test
    void aColumnIsReadOnceInASearch() {
        Pond pond = pond(FLOOR + 13);
        WaterNodes nodes = search(pond, body(3, 2.37, 12.43), NEVER);
        askForTheBody(nodes);
        // For each column the 13 cells of water, the air above them and the ground below them.
        assertEquals(9 * 15, pond.reads);
        askForTheBody(nodes);
        assertEquals(9 * 15, pond.reads);

        nodes.clear();
        nodes.begin(pond, null, body(3, 2.37, 12.43), NEVER, false, false);
        askForTheBody(nodes);
        assertEquals(2 * 9 * 15, pond.reads);
    }

    private static void askForTheBody(WaterNodes nodes) {
        for (int x = 0; x < 3; x++) {
            for (int y = 0; y < 13; y++) {
                for (int z = 0; z < 3; z++) {
                    assertEquals(PathType.WATER, nodes.typeOf(x, FLOOR + 1 + y, z, PathType.WATER));
                }
            }
        }
    }

    /** A cave pond under another pond: the search must not take one for the other. */
    @Test
    void twoWatersInOneColumnAreTwoAnswers() {
        Pond pond = pond(FLOOR + 1);
        pond.fill(0, FLOOR + 2, 0, FLOOR + 6, Blocks.STONE);
        pond.fill(0, FLOOR + 7, 0, FLOOR + 10, Blocks.WATER);
        WaterNodes nodes = search(pond, THREE_HIGH, NEVER);
        for (int round = 0; round < 2; round++) {
            assertFalse(nodes.isSwimWater(0, FLOOR + 1, 0));
            assertTrue(nodes.isSwimWater(0, FLOOR + 8, 0));
        }
    }

    private static Body body(int columns, double width, double height) {
        return new Body(columns, width, height, height, 0.5, 0.55 * height, 1);
    }

    private static WaterNodes search(Pond pond, Body body, Predicate<BlockState> readAsAir) {
        return search(pond, body, readAsAir, false);
    }

    private static WaterNodes search(
            Pond pond, Body body, Predicate<BlockState> readAsAir, boolean opensFences) {
        WaterNodes nodes = new WaterNodes(WIRES);
        nodes.begin(pond, null, body, readAsAir, false, opensFences);
        return nodes;
    }

    /** Still water from the ground at {@link #FLOOR} up to a row, 7 x 7 blocks. */
    private static Pond pond(int surface) {
        Pond pond = new Pond();
        for (int x = -3; x <= 3; x++) {
            for (int z = -3; z <= 3; z++) {
                pond.set(x, FLOOR, z, Blocks.STONE);
                pond.fill(x, FLOOR + 1, z, surface, Blocks.WATER);
            }
        }
        return pond;
    }

    /** A small world of blocks; every other place is air. It counts the reads. */
    private static final class Pond implements CollisionGetter {
        private final Map<BlockPos, BlockState> states = new HashMap<>();
        private int reads;

        private void set(int x, int y, int z, Block block) {
            this.set(x, y, z, block.defaultBlockState());
        }

        private void set(int x, int y, int z, BlockState state) {
            this.states.put(new BlockPos(x, y, z), state);
        }

        private void fill(int x, int lowestY, int z, int highestY, Block block) {
            for (int y = lowestY; y <= highestY; y++) {
                this.set(x, y, z, block);
            }
        }

        @Override
        public BlockState getBlockState(BlockPos pos) {
            this.reads++;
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
        public WorldBorder getWorldBorder() {
            return new WorldBorder();
        }

        @Override
        public BlockGetter getChunkForCollisions(int chunkX, int chunkZ) {
            return this;
        }

        @Override
        public List<VoxelShape> getEntityCollisions(@Nullable Entity source, AABB testArea) {
            return List.of();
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
