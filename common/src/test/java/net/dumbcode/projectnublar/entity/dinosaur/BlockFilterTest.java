package net.dumbcode.projectnublar.entity.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.LeafRule;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.api.dinosaur.WaterMotion;
import net.dumbcode.projectnublar.api.dinosaur.WaterMotion.Surface;
import net.dumbcode.projectnublar.entity.dinosaur.BlockFilter.Pace;
import net.dumbcode.projectnublar.entity.dinosaur.BlockFilter.Pass;
import net.dumbcode.projectnublar.registry.TagInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.tags.TagLoader;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.CollisionGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * What leaves and logs are for the body of an animal, by its species, its growth, its pace and the
 * game rule, and what the readers of blocks make of the answer. And how far its eyes see through
 * leaves ({@link LeafShapes.Look}).
 */
class BlockFilterTest {
    private static final double EXACT = 1.0E-6;

    /** The growth from which the species of these tests breaks leaves. */
    private static final double FROM_GROWTH = 0.75;

    private static final double GROWN = 1;
    private static final boolean MAY_BREAK = true;

    /** The feet of a body on the ground at 0. */
    private static final BlockPos FEET = new BlockPos(0, 1, 0);

    private static final Predicate<BlockState> NOTHING = state -> false;

    /** The eyes of an animal and those of its target, 20 blocks to the east. */
    private static final BlockPos LOOK_FROM = new BlockPos(0, 3, 0);

    private static final BlockPos LOOK_TO = LOOK_FROM.east(20);

    private static Map<TagKey<Block>, List<Holder<Block>>> blocksBefore = Map.of();
    private static Map<TagKey<Fluid>, List<Holder<Fluid>>> fluidsBefore = Map.of();

    /** Binds the two tags of the mod and the water tag: a unit test loads no data pack. */
    @BeforeAll
    static void bindTheTags() {
        TestBootstrap.ensure();
        blocksBefore = tagsOf(BuiltInRegistries.BLOCK);
        fluidsBefore = tagsOf(BuiltInRegistries.FLUID);
        var blocks = new HashMap<>(blocksBefore);
        blocks.put(TagInit.CHARGE_BREAKABLE, holders(BuiltInRegistries.BLOCK, Blocks.OAK_LOG));
        blocks.put(
                TagInit.DINOSAUR_BREAKABLE_LEAVES,
                holders(BuiltInRegistries.BLOCK, Blocks.OAK_LEAVES));
        bind(BuiltInRegistries.BLOCK, Registries.BLOCK, blocks);
        var fluids = new HashMap<>(fluidsBefore);
        fluids.put(
                FluidTags.WATER,
                holders(BuiltInRegistries.FLUID, Fluids.WATER, Fluids.FLOWING_WATER));
        bind(BuiltInRegistries.FLUID, Registries.FLUID, fluids);
    }

    @AfterAll
    static void putTheTagsBack() {
        bind(BuiltInRegistries.BLOCK, Registries.BLOCK, blocksBefore);
        bind(BuiltInRegistries.FLUID, Registries.FLUID, fluidsBefore);
    }

    private static <T> Map<TagKey<T>, List<Holder<T>>> tagsOf(Registry<T> registry) {
        return registry.getTags()
                .collect(Collectors.toMap(HolderSet.Named::key, tag -> tag.stream().toList()));
    }

    @SafeVarargs
    private static <T> List<Holder<T>> holders(Registry<T> registry, T first, T... rest) {
        List<Holder<T>> holders = new ArrayList<>(rest.length + 1);
        holders.add(registry.wrapAsHolder(first));
        for (T value : rest) {
            holders.add(registry.wrapAsHolder(value));
        }
        return holders;
    }

    private static <T> void bind(
            Registry<T> registry,
            ResourceKey<Registry<T>> key,
            Map<TagKey<T>, List<Holder<T>>> tags) {
        registry.prepareTagReload(new TagLoader.LoadResult<>(key, tags)).apply();
    }

    // Leaves.

    @Test
    void theModePassNeverBreaksALeaf() {
        for (Pace pace : Pace.values()) {
            BlockFilter filter = filter(LeafRule.Mode.PASS, GROWN, pace, MAY_BREAK);
            assertEquals(Pass.PASS, filter.of(oakLeaves()), pace.name());
            assertTrue(filter.readsAsAir(oakLeaves()), pace.name());
        }
    }

    @Test
    void theModeSolidStopsTheAnimalAtLeavesAtEachPace() {
        for (Pace pace : Pace.values()) {
            BlockFilter filter = filter(LeafRule.Mode.SOLID, GROWN, pace, MAY_BREAK);
            assertEquals(Pass.SOLID, filter.of(oakLeaves()), pace.name());
            assertFalse(filter.readsAsAir(oakLeaves()), pace.name());
        }
    }

    @Test
    void theModeBreakBreaksLeavesOnlyAtARunOrACharge() {
        assertEquals(Pass.PASS, breaker(GROWN, Pace.CALM, MAY_BREAK).of(oakLeaves()));
        assertEquals(Pass.BREAK, breaker(GROWN, Pace.RUNNING, MAY_BREAK).of(oakLeaves()));
        assertEquals(Pass.BREAK, breaker(GROWN, Pace.CHARGING, MAY_BREAK).of(oakLeaves()));
    }

    @Test
    void theModeBreakBeginsAtTheGrowthOfTheSpecies() {
        assertEquals(Pass.PASS, breaker(0.7499, Pace.RUNNING, MAY_BREAK).of(oakLeaves()));
        assertEquals(Pass.BREAK, breaker(FROM_GROWTH, Pace.RUNNING, MAY_BREAK).of(oakLeaves()));
    }

    @Test
    void withMobGriefingOffABreakerPassesLeaves() {
        BlockFilter filter = breaker(GROWN, Pace.CHARGING, !MAY_BREAK);
        assertEquals(Pass.PASS, filter.of(oakLeaves()));
        assertTrue(filter.readsAsAir(oakLeaves()));
    }

    @Test
    void aBreakerPassesLeavesThatAreNotInTheTag() {
        BlockFilter filter = breaker(GROWN, Pace.RUNNING, MAY_BREAK);
        assertEquals(Pass.PASS, filter.of(birchLeaves()));
        assertTrue(filter.readsAsAir(birchLeaves()));
    }

    // Logs and the other blocks.

    @Test
    void aLogBreaksOnlyAtAChargeOfASpeciesThatBreaksLogs() {
        assertEquals(Pass.BREAK, breaker(GROWN, Pace.CHARGING, MAY_BREAK).of(log()));
        assertTrue(breaker(GROWN, Pace.CHARGING, MAY_BREAK).readsAsAir(log()));
        assertEquals(Pass.SOLID, breaker(GROWN, Pace.RUNNING, MAY_BREAK).of(log()));
        assertEquals(Pass.SOLID, breaker(GROWN, Pace.CALM, MAY_BREAK).of(log()));
        assertEquals(Pass.SOLID, breaker(GROWN, Pace.CHARGING, !MAY_BREAK).of(log()));

        BlockFilter other = filter(LeafRule.Mode.PASS, GROWN, Pace.CHARGING, MAY_BREAK);
        assertEquals(Pass.SOLID, other.of(log()));
        assertFalse(other.readsAsAir(log()));
    }

    @Test
    void theGrowthOfTheLeavesDoesNotCountForALog() {
        assertEquals(Pass.BREAK, breaker(0.1, Pace.CHARGING, MAY_BREAK).of(log()));
    }

    @Test
    void everyOtherBlockIsSolid() {
        BlockFilter filter = breaker(GROWN, Pace.CHARGING, MAY_BREAK);
        for (Block block :
                List.of(Blocks.STONE, Blocks.AIR, Blocks.OAK_FENCE, Blocks.GLASS, Blocks.VINE)) {
            assertEquals(Pass.SOLID, filter.of(block.defaultBlockState()), block.toString());
            assertFalse(filter.readsAsAir(block.defaultBlockState()), block.toString());
        }
        assertEquals(Pass.SOLID, BlockFilter.VANILLA.of(oakLeaves()));
        assertFalse(BlockFilter.VANILLA.readsAsAir(oakLeaves()));
    }

    // The readers of blocks.

    @Test
    void theShapeOfALeafIsEmptyOnlyWithTheFilter() {
        SmallWorld world = new SmallWorld();
        world.set(FEET, oakLeaves());
        assertTrue(BlockReads.shape(world, FEET, oakLeaves(), passer()).isEmpty());
        assertTrue(Double.isNaN(BlockReads.groundTop(world, FEET, passer())));
        assertEquals(2, BlockReads.groundTop(world, FEET, BlockFilter.VANILLA), EXACT);
        assertEquals(1, BlockReads.groundTop(world, FEET.below(), passer()), EXACT);
        assertFalse(BlockReads.isFullBlock(world, FEET, oakLeaves(), passer()));
        assertTrue(BlockReads.isFullBlock(world, FEET, oakLeaves(), BlockFilter.VANILLA));
    }

    /** The ground lies 4 blocks under the canopy, so the leaves alone hold the body. */
    @Test
    void leavesUnderTheFeetAreNoGround() {
        SmallWorld world = new SmallWorld();
        world.set(new BlockPos(0, 4, 0), oakLeaves());
        AABB onLeaves = new AABB(0.1, 5, 0.1, 0.9, 7, 0.9);
        assertTrue(BlockReads.fullSupport(world, onLeaves));
        assertFalse(BlockReads.fullSupport(world, onLeaves, passer()));
    }

    @Test
    void aBodyHasRoomInLeavesButNotInALogAmongThem() {
        SmallWorld world = new SmallWorld();
        world.set(FEET, oakLeaves());
        world.set(FEET.above(), oakLeaves());
        AABB body = new AABB(0.1, 1, 0.1, 0.9, 3, 0.9);
        assertFalse(BlockReads.isFree(world, null, body, NOTHING));
        assertTrue(BlockReads.isFreeFor(world, null, body, NOTHING, passer()));

        world.set(FEET.above(), log());
        assertFalse(BlockReads.isFreeFor(world, null, body, NOTHING, passer()));
        BlockFilter charging = breaker(GROWN, Pace.CHARGING, MAY_BREAK);
        assertTrue(BlockReads.isFreeFor(world, null, body, NOTHING, charging));
    }

    /** A fence is half a block higher than its cell, so it is in the way of the body above it. */
    @Test
    void aFenceUnderABodyStillLeavesItNoRoom() {
        SmallWorld world = new SmallWorld();
        world.set(FEET, Blocks.OAK_FENCE.defaultBlockState());
        AABB above = new AABB(0.1, 2, 0.1, 0.9, 4, 0.9);
        assertFalse(BlockReads.isFreeFor(world, null, above, NOTHING, passer()));
        assertTrue(BlockReads.isFreeFor(world, null, above.move(0, 0.5, 0), NOTHING, passer()));
    }

    // Water.

    /** Water 3 blocks deep over the ground at 0. */
    @Test
    void aLeafIsNoGroundInTheWaterAndNoRoofOnIt() {
        SmallWorld world = new SmallWorld();
        world.set(new BlockPos(0, 1, 0), Blocks.WATER.defaultBlockState());
        world.set(new BlockPos(0, 2, 0), oakLeaves().setValue(LeavesBlock.WATERLOGGED, true));
        world.set(new BlockPos(0, 3, 0), Blocks.WATER.defaultBlockState());
        world.set(new BlockPos(0, 4, 0), oakLeaves());

        WaterMotion.Column passed = probe(world, passer());
        assertEquals(Surface.OPEN, passed.surface());
        assertEquals(2.888889, passed.depth(), EXACT);
        WaterMotion.Column solid = probe(world, BlockFilter.VANILLA);
        assertEquals(Surface.ROOFED, solid.surface());
        assertEquals(0.888889, solid.depth(), EXACT);
    }

    private static WaterMotion.Column probe(SmallWorld world, BlockFilter filter) {
        return WaterProbe.probe(world, new BlockPos(0, 3, 0), 4, 4, NOTHING, filter);
    }

    /** A type of its own, and not a price of 0: else the canopy is a floor for the search. */
    @Test
    void aSearchTakesLeavesForAirAndLeavesWithWaterForWater() {
        SmallWorld world = new SmallWorld();
        BlockPos dry = new BlockPos(0, 5, 0);
        world.set(dry, oakLeaves());
        world.set(dry.north(), stone());
        for (int y = 1; y <= 3; y++) {
            world.set(new BlockPos(2, y, 0), oakLeaves().setValue(LeavesBlock.WATERLOGGED, true));
        }

        WaterNodes nodes = search(world, passer());
        assertEquals(PathType.OPEN, typeOf(nodes, dry, PathType.LEAVES));
        assertEquals(PathType.BLOCKED, typeOf(nodes, dry.north(), PathType.BLOCKED));
        assertFalse(nodes.hasWater());
        assertEquals(PathType.WATER, typeOf(nodes, new BlockPos(2, 3, 0), PathType.LEAVES));
        assertTrue(nodes.hasWater());
        assertTrue(nodes.canSwimAt(2, 3, 0));

        WaterNodes vanilla = search(world, BlockFilter.VANILLA);
        assertEquals(PathType.LEAVES, typeOf(vanilla, dry, PathType.LEAVES));
        assertEquals(PathType.LEAVES, typeOf(vanilla, new BlockPos(2, 3, 0), PathType.LEAVES));
        assertFalse(vanilla.canSwimAt(2, 3, 0));
    }

    private static PathType typeOf(WaterNodes nodes, BlockPos pos, PathType vanilla) {
        return nodes.typeOf(pos.getX(), pos.getY(), pos.getZ(), vanilla);
    }

    /** A body one column wide and 2 blocks high, that swims in water deeper than 1.1. */
    private static WaterNodes search(SmallWorld world, BlockFilter filter) {
        WaterNodes nodes = new WaterNodes(NOTHING);
        WaterNodes.Body body = new WaterNodes.Body(1, 0.7, 2, 2, 0.5, 1.1, 1);
        nodes.begin(world, null, body, NOTHING, filter, false);
        return nodes;
    }

    // The look.

    /** The two eyes are 20 blocks apart, so 5 leaf blocks use up the 15 other blocks of 35. */
    @Test
    void eachLeafBlockTakesThreeBlocksFromTheRangeOfALook() {
        assertTrue(sees(leavesOnTheLine(0), 35));
        assertTrue(sees(leavesOnTheLine(1), 35));
        assertTrue(sees(leavesOnTheLine(5), 35));
        assertFalse(sees(leavesOnTheLine(5), 34.9));
        assertFalse(sees(leavesOnTheLine(6), 35));
        assertFalse(sees(leavesOnTheLine(1), 22.9));
    }

    /** Vanilla's look has no limit but the 128 blocks. */
    @Test
    void aLookThatMeetsNoLeafIsNotShorter() {
        SmallWorld world = new SmallWorld();
        world.set(LOOK_FROM.above(), oakLeaves());
        assertTrue(sees(world, 10));
    }

    /** The blocks of the two eyes count as those between them. */
    @Test
    void leavesRoundTheEyesDoNotStopALook() {
        SmallWorld world = new SmallWorld();
        world.set(LOOK_FROM, oakLeaves());
        world.set(LOOK_TO, birchLeaves());
        assertTrue(sees(world, 26));
        assertFalse(sees(world, 25.9));
    }

    @Test
    void everyOtherBlockStopsALookAlsoBehindLeaves() {
        for (BlockState wall : List.of(stone(), log(), Blocks.GLASS.defaultBlockState())) {
            SmallWorld world = leavesOnTheLine(2);
            world.set(LOOK_TO.west(), wall);
            assertFalse(sees(world, 100), wall.toString());
        }
    }

    /** Leaves in a row from the first block after the eyes. */
    private static SmallWorld leavesOnTheLine(int count) {
        SmallWorld world = new SmallWorld();
        for (int i = 1; i <= count; i++) {
            world.set(LOOK_FROM.east(i), oakLeaves());
        }
        return world;
    }

    /** A look from the middle of one block to the middle of the other. */
    private static boolean sees(SmallWorld world, double range) {
        LeafShapes.Look look =
                new LeafShapes.Look(
                        Vec3.atCenterOf(LOOK_FROM),
                        Vec3.atCenterOf(LOOK_TO),
                        ClipContext.Block.COLLIDER,
                        ClipContext.Fluid.NONE,
                        CollisionContext.empty(),
                        range);
        return look.isFree(LoadedLevel.of(world));
    }

    // The scenes.

    /** In the leaf tag of the mod. */
    private static BlockState oakLeaves() {
        return Blocks.OAK_LEAVES.defaultBlockState();
    }

    /** Leaves that the tag does not hold here, as those that a pack takes out. */
    private static BlockState birchLeaves() {
        return Blocks.BIRCH_LEAVES.defaultBlockState();
    }

    private static BlockState log() {
        return Blocks.OAK_LOG.defaultBlockState();
    }

    private static BlockState stone() {
        return Blocks.STONE.defaultBlockState();
    }

    private static BlockFilter passer() {
        return filter(LeafRule.Mode.PASS, GROWN, Pace.CALM, MAY_BREAK);
    }

    /** A species that breaks leaves from {@link #FROM_GROWTH} on, and logs when it charges. */
    private static BlockFilter breaker(double growth, Pace pace, boolean mayBreakBlocks) {
        return BlockFilter.OfAnimal.filterFor(
                movement(LeafRule.Mode.BREAK, true), growth, pace, mayBreakBlocks);
    }

    /** A species that breaks no log. */
    private static BlockFilter filter(
            LeafRule.Mode mode, double growth, Pace pace, boolean mayBreakBlocks) {
        return BlockFilter.OfAnimal.filterFor(movement(mode, false), growth, pace, mayBreakBlocks);
    }

    private static SpeciesData.Movement movement(LeafRule.Mode mode, boolean breaksLogs) {
        SpeciesData.Movement none = SpeciesData.Movement.NONE;
        return new SpeciesData.Movement(
                Optional.empty(),
                Optional.empty(),
                none.turnRateDegPerTick(),
                none.hatchlingTurnRateDegPerTick(),
                none.twoBlockJump(),
                none.turnRadiusBlocks(),
                Optional.empty(),
                none.pathNodeCap(),
                new LeafRule(mode, FROM_GROWTH),
                breaksLogs,
                none.pace(),
                none.heights(),
                none.gait(),
                none.options());
    }

    /** Stone at the height 0 and below it; every other place is air until a test sets a block. */
    private static final class SmallWorld implements CollisionGetter {
        private final Map<BlockPos, BlockState> states = new HashMap<>();
        private final WorldBorder border = new WorldBorder();

        void set(BlockPos pos, BlockState state) {
            this.states.put(pos, state);
        }

        @Override
        public BlockState getBlockState(BlockPos pos) {
            BlockState ground = pos.getY() <= 0 ? stone() : Blocks.AIR.defaultBlockState();
            return this.states.getOrDefault(pos.immutable(), ground);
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
        public BlockGetter getChunkForCollisions(int chunkX, int chunkZ) {
            return this;
        }

        @Override
        public WorldBorder getWorldBorder() {
            return this.border;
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

    /** The level of a look in a small world: each chunk of it is there. */
    private static final class LoadedLevel extends ServerLevel {
        private SmallWorld world;

        private LoadedLevel() {
            super(null, null, null, null, null, null, false, 0, null, false);
        }

        static LoadedLevel of(SmallWorld world) {
            LoadedLevel level = BareDinosaur.withoutConstructor(LoadedLevel.class);
            level.world = world;
            return level;
        }

        @Override
        public ServerChunkCache getChunkSource() {
            return TestChunks.ALL;
        }

        @Override
        public BlockState getBlockState(BlockPos pos) {
            return this.world.getBlockState(pos);
        }
    }
}
