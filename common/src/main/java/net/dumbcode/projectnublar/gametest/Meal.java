package net.dumbcode.projectnublar.gametest;

import net.dumbcode.projectnublar.block.entity.DinosaurFeederBlockEntity;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/** One awake, hungry adult that walks to food and eats. */
final class Meal {
    private final GameTestHelper helper;
    private final EntityType<? extends Dinosaur> type;
    private final BlockPos place;
    private final Direction facing;
    private @Nullable Dinosaur animal;
    private float hungerAtStart;
    private boolean walkFailed;

    /** An animal that looks to the south at first, as each new one of the tests. */
    Meal(GameTestHelper helper, EntityType<? extends Dinosaur> type, BlockPos place) {
        this(helper, type, place, Direction.SOUTH);
    }

    /** An animal that looks to a side at first, for a place with no room to turn round. */
    Meal(
            GameTestHelper helper,
            EntityType<? extends Dinosaur> type,
            BlockPos place,
            Direction facing) {
        this.helper = helper;
        this.type = type;
        this.place = place;
        this.facing = facing;
    }

    void start() {
        this.animal = GrowthGameTests.spawn(this.helper, this.type, this.place, 1);
        // Before its first tick: after it a dinosaur eases each change of its yaw.
        float yaw = this.facing.toYRot();
        this.animal.snapTo(this.animal.position(), yaw, 0F);
        this.animal.setYBodyRot(yaw);
        this.animal.setYHeadRot(yaw);
        this.animal.setNoAi(false);
    }

    void end() {
        this.animal.discard();
    }

    Dinosaur animal() {
        return this.animal;
    }

    /** The way from the spawn to the first bite at the feeder, in one walk. */
    void walkToFeeder(GameTestSequence sequence) {
        sequence.thenExecute(this::start)
                .thenWaitUntil(this::assertKnowsFeeder)
                .thenExecute(this::makeHungry)
                .thenWaitUntil(this::assertEatsAfterOneWalk);
    }

    boolean isEating() {
        return BrainUtil.hasMemory(this.animal, MemoryModuleTypeInit.IS_EATING.get());
    }

    private boolean knowsFeeder() {
        return BrainUtil.hasMemory(this.animal, MemoryModuleTypeInit.HAS_FOUND_FEEDER.get());
    }

    void assertKnowsFeeder() {
        this.helper.assertTrue(this.knowsFeeder(), "the animal does not find the feeder");
    }

    void makeHungry() {
        this.hungerAtStart = DinoNeedsUtils.getMaxHunger(this.animal) / 2;
        DinoNeedsUtils.setCurrentHunger(this.animal, this.hungerAtStart);
        DinoNeedsUtils.updateHungryFlag(this.animal);
    }

    /**
     * Waits for the start of the meal. A walk that ends out of reach forgets the feeder, and the
     * animal then finds it again and comes nearer with each new walk: this shows the first end.
     */
    void assertEatsAfterOneWalk() {
        this.walkFailed |= !this.isEating() && !this.knowsFeeder();
        this.helper.assertFalse(this.walkFailed, "the first walk ended out of eating reach");
        this.helper.assertTrue(this.isEating(), "the animal is not at the feeder");
    }

    void assertFed() {
        this.helper.assertTrue(
                DinoNeedsUtils.getCurrentHunger(this.animal) > this.hungerAtStart,
                "it did not eat, it is at " + LandPathGameTests.relative(this.helper, this.animal));
    }

    /** Places a feeder with its hatch open and one stack of food in it. */
    static DinosaurFeederBlockEntity placeFeeder(GameTestHelper helper, BlockPos pos, Item food) {
        helper.setBlock(pos, BlockInit.CARNIVORE_FEEDER_ONE.get());
        DinosaurFeederBlockEntity feeder =
                helper.getBlockEntity(pos, DinosaurFeederBlockEntity.class);
        helper.assertTrue(feeder.fill(fullStack(food)), "the feeder took no food");
        feeder.dispenseFood();
        return feeder;
    }

    static ItemStack fullStack(Item food) {
        return new ItemStack(food, food.getDefaultMaxStackSize());
    }
}
