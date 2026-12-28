package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.ReverseMove;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.ReverseMove.Trigger;
import net.dumbcode.projectnublar.registry.BlockInit;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;

/** The blocks and the entities of one test of the walk backward, which go away at its end. */
final class ReverseScene {
    static final int FLOOR_Y = LandPathGameTests.FLOOR_Y;
    static final int ROW = LandPathGameTests.MIDDLE_ROW;

    /** The food or the water that an animal leaves. */
    static final BlockPos FACED = new BlockPos(8, FLOOR_Y, ROW);

    /** The side of {@link #FACED} at which an animal stands. */
    static final double FACED_SIDE = 9;

    /** The place of the body on the other axis, in line with {@link #FACED}. */
    static final double MIDDLE_Z = ROW + 0.5;

    /** The yaw of an animal that looks to lower x. */
    static final float WEST = 90;

    /** The side of the barriers and of the pond that the back of an animal meets. */
    static final int BARRIER_X = 13;

    /** No drops and no neighbour updates: water beside a block that goes must not flow. */
    private static final int FLAGS =
            Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SKIP_ALL_SIDEEFFECTS;

    final GameTestHelper helper;
    private final List<Entity> entities = new ArrayList<>();

    /** What was at each place before the test. */
    private final Map<BlockPos, BlockState> before = new LinkedHashMap<>();

    ReverseScene(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        this.helper = helper;
        helper.runBeforeTestEnd(this::end);
    }

    void end() {
        this.entities.forEach(Entity::discard);
        this.before.forEach((pos, state) ->
                this.helper.getLevel().setBlock(this.helper.absolutePos(pos), state, FLAGS));
        this.before.clear();
    }

    // Blocks.

    void set(BlockPos pos, BlockState state) {
        this.before.putIfAbsent(pos.immutable(), this.helper.getBlockState(pos));
        this.helper.getLevel().setBlock(this.helper.absolutePos(pos), state, FLAGS);
    }

    void fill(BlockPos first, BlockPos last, BlockState state) {
        BlockPos.betweenClosed(first, last).forEach(pos -> this.set(pos, state));
    }

    /** One layer of a line across the way of the animal, at {@link #BARRIER_X}. */
    void fillBarrier(int y, BlockState state) {
        this.fill(new BlockPos(BARRIER_X, y, ROW - 3), new BlockPos(BARRIER_X, y, ROW + 3), state);
    }

    /** Raised ground that ends with the column {@code lastX}. */
    void platform(int lastX, int height) {
        this.fill(
                new BlockPos(4, FLOOR_Y, ROW - 3),
                new BlockPos(lastX, FLOOR_Y + height - 1, ROW + 3),
                Blocks.STONE.defaultBlockState());
    }

    void feeder(BlockPos pos) {
        this.before.putIfAbsent(pos, this.helper.getBlockState(pos));
        Meal.placeFeeder(this.helper, pos, Items.WHEAT);
    }

    /** Water in the floor from {@link #BARRIER_X} on, in a basin of stone. */
    void pond(int depth) {
        this.fill(
                new BlockPos(BARRIER_X - 1, FLOOR_Y - 4, ROW - 5),
                new BlockPos(BARRIER_X + 5, FLOOR_Y - 1, ROW + 5),
                Blocks.STONE.defaultBlockState());
        this.fill(
                new BlockPos(BARRIER_X, FLOOR_Y - depth, ROW - 4),
                new BlockPos(BARRIER_X + 4, FLOOR_Y - 1, ROW + 4),
                Blocks.WATER.defaultBlockState());
    }

    /** Two posts at {@link #BARRIER_X} and the wires between them, as a player makes them. */
    void placeElectricFence() {
        Player player = this.helper.makeMockPlayer(GameType.CREATIVE);
        player.setItemInHand(
                InteractionHand.MAIN_HAND, new ItemStack(ItemInit.WIRE_SPOOL.get(), 64));
        List<BlockPos> posts =
                List.of(
                        new BlockPos(BARRIER_X, FLOOR_Y, ROW - 3),
                        new BlockPos(BARRIER_X, FLOOR_Y, ROW + 3));
        for (BlockPos post : posts) {
            this.helper.setBlock(post, BlockInit.LOW_SECURITY_ELECTRIC_FENCE_POST.get());
        }
        for (BlockPos post : posts) {
            BlockPos place = this.helper.absolutePos(post);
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
                BlockInit.ELECTRIC_FENCE.get(), new BlockPos(BARRIER_X, FLOOR_Y, ROW));
    }

    // Animals.

    void add(Entity entity) {
        this.entities.add(entity);
    }

    /** An animal with no behaviours, whose front is this far from {@link #FACED}. */
    Dinosaur walker(EntityType<? extends Dinosaur> type, double gap, double fraction) {
        Dinosaur animal = LandPathGameTests.walker(this.helper, type, FACED, fraction);
        this.add(animal);
        this.place(animal, FACED_SIDE + gap + animal.getBbWidth() / 2.0, FLOOR_Y);
        return animal;
    }

    /** An adult with its own brain, whose front is this far from {@link #FACED}. */
    Dinosaur awake(EntityType<? extends Dinosaur> type, double gap) {
        Dinosaur animal = GrowthGameTests.spawn(this.helper, type, FACED, 1);
        animal.setNoAi(false);
        this.add(animal);
        this.place(animal, FACED_SIDE + gap + animal.getBbWidth() / 2.0, FLOOR_Y);
        return animal;
    }

    /** An awake, hungry adult at a full feeder, which it knows. */
    Dinosaur eater(EntityType<? extends Dinosaur> type, double gap) {
        this.feeder(FACED);
        Dinosaur animal = this.awake(type, gap);
        this.makeHungry(animal);
        this.showFeeder(animal, FACED);
        return animal;
    }

    /** Food on the ground, which stays where it is. */
    ItemEntity food(BlockPos pos, int count) {
        Vec3 place = Vec3.atBottomCenterOf(pos);
        ItemEntity food = this.helper.spawnItem(Items.WHEAT, place);
        food.setItem(new ItemStack(Items.WHEAT, count));
        food.setDeltaMovement(Vec3.ZERO);
        food.setPos(this.helper.absoluteVec(place));
        this.add(food);
        return food;
    }

    void makeHungry(Dinosaur animal) {
        DinoNeedsUtils.setCurrentHunger(animal, DinoNeedsUtils.getMaxHunger(animal) / 2);
        DinoNeedsUtils.updateHungryFlag(animal);
    }

    /** Spares the wait for the sensor, in which an animal walks away. */
    void showFeeder(Dinosaur animal, BlockPos feeder) {
        BrainUtil.setMemory(
                animal,
                MemoryModuleTypeInit.HAS_FOUND_FEEDER.get(),
                this.helper.absolutePos(feeder));
    }

    /** A mob that the test names as the threat. It does not move. */
    Mob threat(double x) {
        Mob threat = this.helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, FACED);
        threat.setNoAi(true);
        this.add(threat);
        this.put(threat, x);
        return threat;
    }

    void place(Dinosaur animal, double x, double y) {
        this.place(animal, new Vec3(x, y, MIDDLE_Z), WEST);
    }

    /** Puts an animal at a place and turns all of it. Before its first tick only. */
    void place(Dinosaur animal, Vec3 at, float yaw) {
        Vec3 place = this.helper.absoluteVec(at);
        animal.snapTo(place.x, place.y, place.z, yaw, 0F);
        animal.setYBodyRot(yaw);
        animal.setYHeadRot(yaw);
    }

    /** Moves an animal, which keeps its yaw. */
    void put(LivingEntity animal, double x) {
        animal.setPos(this.helper.absoluteVec(new Vec3(x, FLOOR_Y, MIDDLE_Z)));
    }

    ReverseWatch watch(Dinosaur animal) {
        ReverseWatch watch = new ReverseWatch(animal);
        this.helper.onEachTick(watch::tick);
        return watch;
    }

    /** Starts a reverse that no block in front of the animal ends. */
    void start(Dinosaur animal) {
        this.helper.assertTrue(
                ReverseMove.tryStart(animal, Trigger.TIGHT_TURN, null),
                "the reverse does not start");
    }

    /** Starts a reverse that ends when the animal is clear of {@link #FACED}. */
    void leaveFood(Dinosaur animal) {
        this.helper.assertTrue(
                ReverseMove.tryStart(animal, Trigger.TIGHT_TURN, this.helper.absolutePos(FACED)),
                "the reverse does not start");
    }
}
