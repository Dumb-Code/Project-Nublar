package net.dumbcode.projectnublar.entity.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.BodySpine;
import net.dumbcode.projectnublar.api.dinosaur.PlantFood;
import net.dumbcode.projectnublar.entity.dinosaur.ActReach.Aim;
import net.dumbcode.projectnublar.entity.dinosaur.ActReach.Reach;
import net.dumbcode.projectnublar.entity.dinosaur.ai.task.GrazeScan;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.MoveOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.tags.TagLoader;
import net.minecraft.util.InclusiveRange;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * What an adult Tyrannosaurus can eat and bite where it stands: in the middle of the block 0, 0, 0,
 * with its feet at 0. Its body box is 1.56 blocks wide and 4 high, and its nose is 4.09 blocks
 * ahead. A body yaw of 0 looks to higher z, and one that grows turns to lower x.
 */
class ActReachTest {
    /** The reach of a meal from the ground: from the side of the body box, in blocks. */
    private static final double FOOD_REACH = 3;

    private static final double NOSE_REACH = 4.09;

    private static Map<TagKey<Block>, List<Holder<Block>>> tagsBefore;

    private World world;
    private BareDinosaur animal;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
        tagsBefore =
                BuiltInRegistries.BLOCK
                        .getTags()
                        .collect(
                                Collectors.toMap(
                                        HolderSet.Named::key, tag -> tag.stream().toList()));
        // The electric fences do not exist in a unit test, and only a block with no tag asks them.
        Map<TagKey<Block>, List<Holder<Block>>> tags = new HashMap<>(tagsBefore);
        tags.put(BlockTags.FENCES, holders(Blocks.OAK_FENCE));
        bind(tags);
    }

    @AfterAll
    static void putTheTagsBack() {
        bind(tagsBefore);
    }

    private static List<Holder<Block>> holders(Block block) {
        List<Holder<Block>> holders = new ArrayList<>();
        holders.add(BuiltInRegistries.BLOCK.wrapAsHolder(block));
        return holders;
    }

    private static void bind(Map<TagKey<Block>, List<Holder<Block>>> tags) {
        BuiltInRegistries.BLOCK
                .prepareTagReload(new TagLoader.LoadResult<>(Registries.BLOCK, tags))
                .apply();
    }

    @BeforeEach
    void makeTheAnimal() {
        this.world = BareDinosaur.withoutConstructor(World.class);
        this.world.states = new HashMap<>();
        this.world.fill(-6, -1, -6, 6, -1, 6, Blocks.STONE.defaultBlockState());
        this.animal = tyrannosaurus(0.5, 0, 0.5);
    }

    private BareDinosaur tyrannosaurus(double x, double y, double z) {
        BareDinosaur made = BareDinosaur.make();
        made.level = this.world;
        // Only the reach of the nose counts here.
        made.spine = new BodySpine(NOSE_REACH, 0, 0, 0, 0, NO_TRUNK, NO_TRUNK);
        made.standAt(x, y, z);
        return made;
    }

    private static final BodySpine.TrunkBox NO_TRUNK = new BodySpine.TrunkBox(0, 0, 0, 0);

    // The direction.

    @Test
    void inFrontAndNearItCanAct() {
        assertTrue(this.canEat(0.5, 0, 3.5), "food before its feet");
        assertTrue(this.canEat(0.5, 0, 0.5), "food at its feet");
        assertFalse(this.canEat(0.5, 0, 4.5), "food beyond the reach of the act");
    }

    @Test
    void beyondFortyDegreesItCannot() {
        for (int side : new int[] {-1, 1}) {
            assertTrue(this.canEatAt(side * 39, 3), "39 degrees to the side " + side);
            assertFalse(this.canEatAt(side * 41, 3), "41 degrees to the side " + side);
        }
        // Its yaw is still 0: a standing body turns with its look, and that is what a player sees.
        this.animal.yBodyRot = 41;
        assertTrue(this.canEatAt(41, 3), "the way that its body faces counts");
    }

    @Test
    void behindItItCannot() {
        assertFalse(this.canEat(0.5, 0, -2.5));
        assertFalse(this.canEat(0.5, 0, 0.2), "under its tail");
        assertTrue(this.canEat(0.5, 0, 0.3), "at its feet: no direction");
    }

    @Test
    void anySideForAFollower() {
        Vec3 behind = new Vec3(0.5, 0, -2.5);
        Aim aim = new Aim(behind, this.itemReach(behind), ActReach.ANY_SIDE);
        assertTrue(ActReach.canAct(this.animal, aim));
        this.wall(2, Blocks.STONE.defaultBlockState());
        Aim beyondTheNose =
                new Aim(new Vec3(0.5, 0, -4.5), (eater, feet) -> true, ActReach.ANY_SIDE);
        assertTrue(ActReach.canAct(this.animal, beyondTheNose), "a wall on the other side");
        this.wall(-1, Blocks.STONE.defaultBlockState());
        assertFalse(ActReach.canAct(this.animal, aim), "a wall between");
    }

    /** It cannot turn there. */
    @Test
    void inABoatItReachesFoodOnAnySide() {
        this.animal.rides = true;
        assertTrue(this.canEat(0.5, 0, -2.5));
        assertFalse(this.canBite(tyrannosaurus(0.5, 0, -2.5)), "prey behind it");
        this.wall(-1, Blocks.STONE.defaultBlockState());
        assertFalse(this.canEat(0.5, 0, -2.5), "a wall between");
    }

    // The way of the mouth.

    @Test
    void aWallNearerThanTheNoseStopsIt() {
        assertTrue(this.canEat(0.5, 0, 3.5));
        this.wall(2, Blocks.STONE.defaultBlockState());
        assertFalse(this.canEat(0.5, 0, 3.5), "food behind the wall, nearer than the nose");
        assertFalse(this.canBite(tyrannosaurus(0.5, 0, 5.2)), "prey behind it, beyond the nose");
        assertTrue(this.canEat(0.5, 0, 1.9), "food before the wall");
    }

    /** The head is before the body, so what stands before the head stops it. */
    @Test
    void theWayGoesThroughThePlaceOfTheHead() {
        Vec3 aside = new Vec3(3, 0, 4.5);
        BareDinosaur prey = tyrannosaurus(aside.x, aside.y, aside.z);
        assertTrue(this.canBite(prey), "the way is free");
        this.world.fill(0, 0, 3, 0, 3, 3, Blocks.STONE.defaultBlockState());
        assertFalse(this.canBite(prey), "a pillar stands where its neck is");
    }

    @Test
    void aFenceStopsIt() {
        this.wall(2, Blocks.OAK_FENCE.defaultBlockState());
        assertFalse(this.canEat(0.5, 0, 3.5));
    }

    /** A fence is 1.5 blocks high, so its top is in the cell above it. */
    @Test
    void aFenceStopsItAlsoForAGoalOneBlockUp() {
        this.isOneBlockUpBehind(Blocks.OAK_FENCE.defaultBlockState(), false);
        this.isOneBlockUpBehind(Blocks.STONE.defaultBlockState(), true);
    }

    /** The mouth does not go through beside the post, as no body does. */
    @Test
    void aFencePostStopsItWithItsWholeBlock() {
        this.world.fill(0, 0, 2, 0, 0, 2, Blocks.OAK_FENCE.defaultBlockState());
        this.animal.standAt(0.1, 0, 0.5);
        assertFalse(this.canEat(0.1, 0, 3.5));
    }

    @Test
    void anOpenGateDoesNot() {
        this.wall(2, Blocks.OAK_FENCE.defaultBlockState());
        this.world.fill(0, 0, 2, 0, 0, 2, gate(true));
        assertTrue(this.canEat(0.5, 0, 3.5));
    }

    @Test
    void aClosedGateDoes() {
        this.wall(2, Blocks.OAK_FENCE.defaultBlockState());
        this.world.fill(0, 0, 2, 0, 0, 2, gate(false));
        assertFalse(this.canEat(0.5, 0, 3.5));
        this.isOneBlockUpBehind(gate(false), false);
        this.isOneBlockUpBehind(gate(true), true);
    }

    /** One row of blocks, and behind it food and a feeder that lie one block higher. */
    private void isOneBlockUpBehind(BlockState row, boolean canEat) {
        this.world.fill(-6, 0, 2, 6, 2, 2, Blocks.AIR.defaultBlockState());
        this.world.fill(-6, 0, 2, 6, 0, 2, row);
        this.world.fill(-6, 0, 3, 6, 0, 6, Blocks.STONE.defaultBlockState());
        assertEquals(canEat, this.canEat(0.5, 1, 3.5), "food behind " + row);
        assertEquals(canEat, this.canEat(0.5, 1.5, 3.5), "the middle of a feeder behind " + row);
    }

    @Test
    void theFeederItselfIsNoWall() {
        BlockState feeder = Blocks.STONE.defaultBlockState();
        this.world.fill(0, 0, 3, 0, 0, 3, feeder);
        Vec3 middle = new Vec3(0.5, 0.5, 3.5);
        assertTrue(ActReach.canAct(this.animal, forward(middle, this.itemReach(middle))));
        // A second one before it is a wall.
        this.world.fill(0, 0, 2, 0, 0, 2, feeder);
        assertFalse(ActReach.canAct(this.animal, forward(middle, this.itemReach(middle))));
    }

    // The height.

    /** The food lies 2 blocks above the body, and the reach of a meal is 3 blocks from the body. */
    @Test
    void aTargetOneFloorUpIsOutOfReach() {
        this.world.fill(-6, 5, 1, 6, 5, 6, Blocks.STONE.defaultBlockState());
        Vec3 place = new Vec3(0.5, 6, 2.5);
        assertTrue(this.itemReach(place).holds(this.animal), "the act's own reach holds");
        assertFalse(this.canEat(place.x, place.y, place.z));
    }

    /** The food lies at the very edge, so no block hangs over the way up to it. */
    @Test
    void foodAtTheEdgeOfALedgeIsOutOfReach() {
        this.world.fill(-6, 0, 2, 6, 5, 6, Blocks.STONE.defaultBlockState());
        Vec3 place = new Vec3(0.5, 6, 2.1);
        assertTrue(this.itemReach(place).holds(this.animal), "the act's own reach holds");
        assertFalse(this.canEat(place.x, place.y, place.z), "a ledge 6 blocks high");
    }

    /** A body 1.5 blocks high, and a pillar 2 blocks high right before it. */
    @Test
    void aSmallOneReachesNothingOnAPillarOfTwoBlocks() {
        this.animal.shrinkTo(0.375F);
        this.world.fill(0, 0, 2, 0, 1, 2, Blocks.STONE.defaultBlockState());
        BareDinosaur prey = tyrannosaurus(0.5, 2, 2.5);
        assertTrue(this.animal.isWithinBiteReach(prey, 1), "the bite's own reach holds");
        assertFalse(this.animal.canBite(prey, 1), "a bite that has begun");
        this.world.fill(0, 2, 2, 0, 2, 2, Blocks.STONE.defaultBlockState());
        assertFalse(this.canEat(0.5, 2.5, 2.5), "a feeder on it");
    }

    @Test
    void aTargetUnderItsFloorIsOutOfReach() {
        Vec3 place = new Vec3(0.5, -2, 2.5);
        assertTrue(this.itemReach(place).holds(this.animal), "the act's own reach holds");
        assertFalse(this.canEat(place.x, place.y, place.z));
        this.world.fill(0, -1, 2, 0, -1, 2, Blocks.AIR.defaultBlockState());
        assertTrue(this.canEat(place.x, place.y, place.z), "food in a hole in the floor");
    }

    /** A feeder stands on a block, and the animal is 0.8 blocks high: lower than that block. */
    @Test
    void aSmallOneEatsFromAFeederOnABlock() {
        this.animal.shrinkTo(0.2F);
        Vec3 feeder = new Vec3(0.5, 1.5, 2.5);
        this.world.fill(0, 0, 2, 0, 1, 2, Blocks.STONE.defaultBlockState());
        for (double z : new double[] {0.5, 1.4}) {
            // From 1.4 the place of its head is already inside the block.
            // On a full block, on a path and on mud.
            for (double floor : new double[] {0, -0.0625, -0.125}) {
                this.animal.standAt(0.5, floor, z);
                assertTrue(this.canEat(feeder.x, feeder.y, feeder.z), "from " + z + ", " + floor);
            }
        }
        this.world.fill(0, 1, 1, 0, 1, 1, Blocks.STONE.defaultBlockState());
        assertFalse(this.canEat(feeder.x, feeder.y, feeder.z), "a block over its head");
    }

    /** From the jump the food up there is near enough, but the animal does not stand there. */
    @Test
    void inAJumpAndInAFallItCannot() {
        assertTrue(this.canEat(0.5, 0, 3.5));
        for (MoveOperation operation : MoveOperation.values()) {
            this.animal.operation = operation;
            boolean staysOnItsFloor = operation == MoveOperation.NONE;
            assertEquals(staysOnItsFloor, this.canEat(0.5, 0, 3.5), operation.name());
        }
        this.animal.operation = MoveOperation.NONE;
        this.animal.fallDistance = 1;
        assertTrue(this.canEat(0.5, 0, 3.5), "a step down");
        this.animal.fallDistance = 1.5;
        assertFalse(this.canEat(0.5, 0, 3.5), "a fall");
    }

    /**
     * The bite of a Tyrannosaurus at another one reaches 4.84 blocks in three dimensions. 4.6
     * blocks ahead are within it, and so are 2 up, but both together are 5.02 blocks.
     */
    @Test
    void aTargetInsideTheLevelAndTheHeightLimitButBeyondTheBiteDistanceIsOutOfReach() {
        assertTrue(this.canBite(tyrannosaurus(0.5, 0, 5.1)), "4.6 blocks ahead");
        assertTrue(this.canBite(tyrannosaurus(0.5, 2, 1.5)), "2 blocks up");
        BareDinosaur both = tyrannosaurus(0.5, 2, 5.1);
        assertFalse(this.canBite(both), "4.6 blocks ahead and 2 up");
        assertTrue(this.animal.canBite(both, 1), "a bite that has begun reaches 1 block more");
    }

    @Test
    void aPlantOutsideItsHeightBandIsOutOfReach() {
        PlantFood food = new PlantFood(BlockTags.LEAVES, 1, new InclusiveRange<>(0.0, 3.0), 0);
        assertTrue(this.canGraze(food, 2), "the block from 2 to 3");
        assertFalse(this.canGraze(food, 3), "the block above");
        this.animal.growth = 0.5;
        assertFalse(this.canGraze(food, 2), "a young animal reaches half as high");
        assertTrue(this.canGraze(food, 1), "the block from 1 to 2 begins in its reach");
    }

    /** What shuts the top of a grass block is what stops the mouth on its way down to it. */
    @Test
    void whatStopsTheMouthShutsTheBlockBelow() {
        BlockPos above = new BlockPos(0, 0, 3);
        Map<BlockState, Boolean> shuts = new LinkedHashMap<>();
        shuts.put(Blocks.AIR.defaultBlockState(), false);
        shuts.put(Blocks.SHORT_GRASS.defaultBlockState(), false);
        shuts.put(Blocks.DANDELION.defaultBlockState(), false);
        shuts.put(Blocks.TORCH.defaultBlockState(), false);
        shuts.put(Blocks.STONE_PRESSURE_PLATE.defaultBlockState(), false);
        shuts.put(snow(1), false);
        shuts.put(gate(true), false);
        shuts.put(gate(false), true);
        shuts.put(Blocks.OAK_FENCE.defaultBlockState(), true);
        shuts.put(Blocks.GLASS.defaultBlockState(), true);
        shuts.put(Blocks.CHEST.defaultBlockState(), true);
        shuts.forEach((state, isShut) -> {
            this.world.states.put(above, state);
            assertEquals(isShut, this.isShutBy(above, state), "it is shut by " + state);
            assertEquals(!isShut, this.canEat(0.5, -0.5, 3.5), "the mouth gets below " + state);
        });
    }

    /** The mouth goes over them, and not down through them. */
    @Test
    void aLowBlockThatCoversTheGroundShutsItToo() {
        BlockPos above = new BlockPos(0, 0, 3);
        assertTrue(this.isShutBy(above, Blocks.OAK_SLAB.defaultBlockState()));
        assertTrue(this.isShutBy(above, snow(2)));
    }

    private boolean isShutBy(BlockPos above, BlockState state) {
        return ActReach.isShutBy(this.world, above, state, BlockFilter.VANILLA);
    }

    private static BlockState snow(int layers) {
        return Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, layers);
    }

    /** From lower ground the same block is eaten from its side. */
    @Test
    void onlyAWholeBlockBelowTheMouthIsEatenFromAbove() {
        BlockState grass = Blocks.GRASS_BLOCK.defaultBlockState();
        BlockPos ground = new BlockPos(0, -1, 3);
        assertTrue(ActReach.isEatenFromAbove(this.animal, ground, grass), "the ground");
        assertFalse(ActReach.isEatenFromAbove(this.animal, ground.above(), grass), "a step up");
        BlockState fern = Blocks.FERN.defaultBlockState();
        assertFalse(ActReach.isEatenFromAbove(this.animal, ground, fern), "a fern in a hole");
        this.animal.standAt(0.5, -0.5, 0.5);
        assertTrue(ActReach.isEatenFromAbove(this.animal, ground, grass), "from a slab");
        this.animal.standAt(0.5, -1, 0.5);
        assertFalse(ActReach.isEatenFromAbove(this.animal, ground, grass), "from one block down");
    }

    private boolean canGraze(PlantFood food, int y) {
        BlockPos plant = new BlockPos(0, y, 2);
        Reach reach = GrazeScan.reachTo(food, plant, 0);
        return ActReach.canAct(this.animal, forward(Vec3.atCenterOf(plant), reach));
    }

    // The scene.

    /** Whether the animal can eat an item, with the reach of a meal from the ground. */
    private boolean canEat(double x, double y, double z) {
        Vec3 place = new Vec3(x, y, z);
        return ActReach.canAct(this.animal, forward(place, this.itemReach(place)));
    }

    /** As {@link #canEat}, for an item so many degrees from the way of yaw 0. */
    private boolean canEatAt(double degrees, double blocks) {
        double yaw = Math.toRadians(degrees);
        return this.canEat(0.5 - Math.sin(yaw) * blocks, 0, 0.5 + Math.cos(yaw) * blocks);
    }

    private boolean canBite(Dinosaur prey) {
        return this.animal.isWithinMeleeAttackRange(prey);
    }

    private Reach itemReach(Vec3 place) {
        return (eater, feet) ->
                eater.bodyBox().makeBoundingBox(feet).distanceToSqr(place)
                        <= FOOD_REACH * FOOD_REACH;
    }

    private static Aim forward(Vec3 place, Reach reach) {
        return new Aim(place, reach, ActReach.HALF_ANGLE);
    }

    private static BlockState gate(boolean isOpen) {
        return Blocks.OAK_FENCE_GATE.defaultBlockState().setValue(FenceGateBlock.OPEN, isOpen);
    }

    /** Fills a wall 3 blocks high across the whole scene. */
    private void wall(int z, BlockState state) {
        this.world.fill(-6, 0, z, 6, 2, z, state);
    }

    /** A small world of blocks; every other place is air. */
    private static final class World extends ServerLevel {
        private Map<BlockPos, BlockState> states;

        private World() {
            super(null, null, null, null, null, null, false, 0, null, false);
        }

        void fill(int x1, int y1, int z1, int x2, int y2, int z2, BlockState state) {
            for (BlockPos pos : BlockPos.betweenClosed(x1, y1, z1, x2, y2, z2)) {
                this.states.put(pos.immutable(), state);
            }
        }

        @Override
        public ServerChunkCache getChunkSource() {
            return TestChunks.ALL;
        }

        @Override
        public BlockState getBlockState(BlockPos pos) {
            return this.states.getOrDefault(pos.immutable(), Blocks.AIR.defaultBlockState());
        }
    }
}
