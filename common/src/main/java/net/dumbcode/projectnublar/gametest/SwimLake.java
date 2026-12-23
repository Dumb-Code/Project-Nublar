package net.dumbcode.projectnublar.gametest;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.api.dinosaur.WaterMotion.Mode;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.NeedWalkNavigation;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;

/** Water with stone under it and round it. It puts all blocks back at the end. */
final class SwimLake {
    private static final int FLOOR_Y = LandPathGameTests.FLOOR_Y;
    private static final int MIDDLE = LandPathGameTests.MIDDLE_ROW;

    /** Where a swimmer that goes to and fro turns, on the x axis. */
    private static final int WEST_TURN = 5;

    private static final int EAST_TURN = 17;

    private static final double EXACT = 1.0E-6;

    /** No drops and no neighbour updates: water beside a block that goes must not flow. */
    private static final int FLAGS =
            Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SKIP_ALL_SIDEEFFECTS;

    /** In deeper water the top of the walls of the arena is low enough to count as a bank. */
    static final int TANK_DEPTH = 2;

    /** No animal gets onto a wall this high. */
    private static final int WALL_BLOCKS = 4;

    private final GameTestHelper helper;
    private final BlockPos lowest;
    private final BlockPos highest;
    private final Map<BlockPos, BlockState> before = new LinkedHashMap<>();

    private SwimLake(GameTestHelper helper, BlockPos lowest, BlockPos highest, int wallBlocks) {
        this.helper = helper;
        this.lowest = lowest;
        this.highest = highest;
        helper.runBeforeTestEnd(this::failAtTimeLimit);
        this.fill(lowest.offset(-1, -1, -1), highest.offset(1, wallBlocks, 1), Blocks.STONE);
        this.fill(lowest, highest.above(wallBlocks), Blocks.AIR);
        this.fill(Blocks.WATER);
    }

    /** A pit in the floor of the arena, so its banks are 1/9 of a block above the surface. */
    static SwimLake pit(
            GameTestHelper helper, int firstX, int lastX, int firstZ, int lastZ, int depth) {
        return new SwimLake(
                helper,
                new BlockPos(firstX, FLOOR_Y - depth, firstZ),
                new BlockPos(lastX, FLOOR_Y - 1, lastZ),
                0);
    }

    /** A tank on the floor of the arena, {@value #TANK_DEPTH} blocks deep, with no bank. */
    static SwimLake tank(GameTestHelper helper, int firstX, int lastX, int firstZ, int lastZ) {
        return new SwimLake(
                helper,
                new BlockPos(firstX, FLOOR_Y, firstZ),
                new BlockPos(lastX, FLOOR_Y + TANK_DEPTH - 1, lastZ),
                WALL_BLOCKS);
    }

    void fill(Block block) {
        this.fill(this.lowest, this.highest, block);
    }

    void fill(BlockPos first, BlockPos last, Block block) {
        for (BlockPos pos : BlockPos.betweenClosed(first, last)) {
            this.set(pos, block.defaultBlockState());
        }
    }

    void set(BlockPos pos, BlockState state) {
        this.before.putIfAbsent(pos.immutable(), this.helper.getBlockState(pos));
        this.helper.getLevel().setBlock(this.helper.absolutePos(pos), state, FLAGS);
    }

    /** Sets the banks of a pit 2 blocks higher, so that no animal gets onto them. */
    void raiseBanks() {
        BlockPos first = this.lowest.atY(FLOOR_Y);
        BlockPos last = this.highest.atY(FLOOR_Y + 1);
        this.fill(first.offset(-2, 0, -2), last.offset(2, 0, 2), Blocks.STONE);
        this.fill(first, last, Blocks.AIR);
    }

    /** Makes a part of the raised banks as low as the floor again. */
    void openBank(int firstX, int lastX, int firstZ, int lastZ) {
        this.fill(
                new BlockPos(firstX, FLOOR_Y, firstZ),
                new BlockPos(lastX, FLOOR_Y + 1, lastZ),
                Blocks.AIR);
    }

    /** A place of 3 by 3 blocks with its top at the feet of an animal at this position. */
    void placeIsland(BlockPos feet) {
        this.fill(feet.offset(-1, -1, -1), feet.offset(1, -1, 1), Blocks.STONE);
    }

    /** Sets posts on pillars in the water and strings the wires, as a player does. */
    void placeFence(int x, int... rows) {
        Player player = this.helper.makeMockPlayer(GameType.CREATIVE);
        player.setItemInHand(
                InteractionHand.MAIN_HAND, new ItemStack(ItemInit.WIRE_SPOOL.get(), 64));
        Block post = BlockInit.LOW_SECURITY_ELECTRIC_FENCE_POST.get();
        int lastRow = rows[rows.length - 1];
        BlockPos firstWire = new BlockPos(x, FLOOR_Y, rows[0]);
        this.fill(firstWire, new BlockPos(x, FLOOR_Y + 1, lastRow), Blocks.AIR);
        for (int row : rows) {
            BlockPos foot = firstWire.atY(this.lowest.getY()).south(row - rows[0]);
            this.fill(foot, foot.atY(FLOOR_Y - 1), Blocks.STONE);
            this.helper.setBlock(foot.atY(FLOOR_Y), post);
        }
        for (int row : rows) {
            BlockPos place = this.helper.absolutePos(new BlockPos(x, FLOOR_Y, row));
            BlockHitResult hit =
                    new BlockHitResult(Vec3.atCenterOf(place), Direction.NORTH, place, false);
            this.helper
                    .getLevel()
                    .getBlockState(place)
                    .useItemOn(
                            player.getMainHandItem(),
                            this.helper.getLevel(),
                            player,
                            InteractionHand.MAIN_HAND,
                            hit);
        }
        this.helper.assertBlockPresent(
                BlockInit.ELECTRIC_FENCE.get(), new BlockPos(x, FLOOR_Y, rows[0] + 1));
        this.helper.assertBlockPresent(
                BlockInit.ELECTRIC_FENCE.get(), new BlockPos(x, FLOOR_Y, lastRow - 1));
    }

    /** An animal of a species in the water, with no behaviours. */
    Dinosaur swimmer(EntityType<? extends Dinosaur> type, double fraction, int x, int z) {
        Dinosaur animal = this.dinosaur(type, fraction, x, z);
        animal.removeFreeWill();
        return animal;
    }

    /** An animal of a species in the water, with all its behaviours. */
    Dinosaur dinosaur(EntityType<? extends Dinosaur> type, double fraction, int x, int z) {
        Dinosaur animal = GrowthGameTests.spawn(this.helper, type, this.startAt(x, z), fraction);
        animal.setNoAi(false);
        return animal;
    }

    TestSwimmer add(TestSwimmer animal, double fraction, int x, int z) {
        GrowthGameTests.place(
                this.helper,
                animal,
                this.startAt(x, z),
                DefaultBase.cleanGenome(EntityInit.VELOCIRAPTOR.get()),
                fraction);
        animal.setNoAi(false);
        return animal;
    }

    private BlockPos startAt(int x, int z) {
        int y = Math.max(this.lowest.getY(), this.highest.getY() - 1);
        return new BlockPos(x, y, z);
    }

    /** A pig that stays where it is, on the ground beside the water. */
    Pig prey(int x, int z) {
        BlockPos place = new BlockPos(x, FLOOR_Y, z);
        this.set(place.below(), Blocks.STONE.defaultBlockState());
        return this.helper.spawnWithNoFreeWill(EntityTypes.PIG, place);
    }

    /**
     * Whether an animal on the west or east bank of a pit has a way to the bank opposite, also in
     * the second search of a walk to food or water. It ends the walk of the animal: for the goal of
     * the last search vanilla gives the path in use back, wherever that one goes.
     */
    boolean canCross(Dinosaur animal) {
        // On the edge the middle of the body can still be over the water.
        double middle = (this.lowest.getX() + this.highest.getX() + 1) / 2.0;
        boolean isWest = LandPathGameTests.relative(this.helper, animal).x < middle;
        int x = isWest ? this.highest.getX() + 4 : this.lowest.getX() - 4;
        BlockPos goal = this.helper.absolutePos(new BlockPos(x, FLOOR_Y, MIDDLE));
        animal.getNavigation().stop();
        NeedWalkNavigation.name(animal, goal);
        Path path = animal.getNavigation().createPath(goal, 0);
        return path != null && path.canReach();
    }

    /**
     * Takes away the food that an earlier test left near an animal, also beside the arena. An
     * animal knows it through walls, and a hungry hunter goes to meat on the ground or in an open
     * feeder before it hunts.
     */
    void removeOtherFood(Dinosaur animal) {
        AABB reach = animal.getBoundingBox().inflate(Dinosaur.FOOD_ITEM_RANGE + 1);
        for (BlockPos pos : BlockPos.betweenClosed(reach)) {
            if (this.helper
                    .getLevel()
                    .getBlockState(pos)
                    .is(BlockInit.CARNIVORE_FEEDER_ONE.get())) {
                this.set(this.relative(pos), Blocks.AIR.defaultBlockState());
            }
        }
        this.helper
                .getLevel()
                .getEntitiesOfClass(ItemEntity.class, reach)
                .forEach(ItemEntity::discard);
    }

    /** Sends an animal with no behaviours over the water. */
    void swimTo(Dinosaur animal, int x, int z) {
        BlockPos goal = new BlockPos(x, this.highest.getY(), z);
        Path path = LandPathGameTests.findPath(this.helper, animal, goal);
        this.helper.assertTrue(path.canReach(), "no way over the water to " + goal);
    }

    void keepSwimming(Dinosaur animal, int x, int z) {
        if (animal.getNavigation().isDone()) {
            this.swimTo(animal, x, z);
        }
    }

    /** Keeps an animal on its way along its row, some blocks at a time. */
    void keepSwimmingEast(Dinosaur animal) {
        Vec3 place = LandPathGameTests.relative(this.helper, animal);
        this.keepSwimming(animal, (int) place.x + 10, (int) place.z);
    }

    /** Keeps an animal on its way between the west end and the east end. */
    void swimToAndFro(Dinosaur animal) {
        boolean isWest = LandPathGameTests.relative(this.helper, animal).x < MIDDLE;
        this.keepSwimming(animal, isWest ? EAST_TURN : WEST_TURN, MIDDLE);
    }

    void setStamina(Dinosaur animal, double share) {
        float full = DinoNeedsUtils.getMaxStamina(animal);
        DinoNeedsUtils.setCurrentStamina(animal, (float) (share * full));
    }

    void end(Entity... entities) {
        for (Entity entity : entities) {
            entity.discard();
        }
        this.before.forEach((pos, state) ->
                this.helper.getLevel().setBlock(this.helper.absolutePos(pos), state, FLAGS));
        this.before.clear();
    }

    /**
     * Puts the blocks back in a test that did not end in its time, and fails it. Without the fail a
     * test that waits for land would pass: with the water gone, no animal swims.
     */
    private void failAtTimeLimit() {
        List<String> animals =
                this.helper
                        .getLevel()
                        .getEntitiesOfClass(Dinosaur.class, this.helper.getBounds())
                        .stream()
                        .map(animal ->
                                animal.waterMode() + " at " + this.relative(animal.blockPosition()))
                        .toList();
        this.end();
        this.helper.fail("the time is over with these animals: " + animals);
    }

    /** Vanilla's {@code relativePos} turns the place by half a circle. */
    BlockPos relative(BlockPos pos) {
        return pos.subtract(this.helper.absolutePos(BlockPos.ZERO));
    }

    // Checks.

    void assertFactor(Dinosaur animal, double expected) {
        GrowthGameTests.assertNear(
                this.helper, animal.swimFactor(), expected, EXACT, "the swim factor");
    }

    void assertStamina(Dinosaur animal, double expected, double tolerance) {
        double stamina = DinoNeedsUtils.getCurrentStamina(animal);
        GrowthGameTests.assertNear(this.helper, stamina, expected, tolerance, "the stamina");
    }

    void assertMode(Dinosaur animal, Mode expected) {
        this.helper.assertValueEqual(animal.waterMode(), expected, "the water mode");
    }

    void assertRests(Dinosaur animal, boolean expected) {
        boolean isDown =
                animal.isResting()
                        || animal.isSitting()
                        || BrainUtil.hasMemory(animal, MemoryModuleTypeInit.IS_RESTING.get());
        this.helper.assertValueEqual(isDown, expected, "it rests");
    }

    /** Whether it stands at the height of the floor of the arena. */
    void assertOnBank(Dinosaur animal) {
        this.assertMode(animal, Mode.LAND);
        double feet = LandPathGameTests.relative(this.helper, animal).y;
        GrowthGameTests.assertNear(this.helper, feet, FLOOR_Y, 0.05, "the height of its feet");
        this.helper.assertTrue(animal.onGround(), "it is in the air");
    }
}
