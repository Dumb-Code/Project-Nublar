package net.dumbcode.projectnublar.gametest;

import net.dumbcode.projectnublar.block.entity.DinosaurFeederBlockEntity;
import net.dumbcode.projectnublar.entity.dinosaur.ActReach;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.task.Rest;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * What an animal can do where it stands ({@link ActReach}): it eats and drinks what lies before its
 * mouth, with nothing between, and it lies down only after it has stopped. The animal is an adult
 * Velociraptor, which looks to the east.
 */
public final class ActReachGameTests {
    private static final int FLOOR_Y = BabyGameTests.FLOOR_Y;

    private static final BlockPos PLACE = new BlockPos(10, FLOOR_Y, 12);

    /** What stands between the animal and its goal. */
    private static final BlockPos BARRIER = PLACE.east();

    /** Right behind the barrier, and in the reach of each act. */
    private static final BlockPos BEHIND_BARRIER = PLACE.east(2);

    /** An animal that can act begins at once, so this is long enough to see that it does not. */
    private static final int NO_ACT_TICKS = 40;

    /** The first bite is still to come. */
    private static final int BEFORE_A_BITE_TICKS = 30;

    /**
     * An animal that eats would take a bite in this time, and one that turns round needs longer.
     */
    private static final int NO_BITE_TICKS = 80;

    /** The brain of the animal has seen a change of its food. */
    private static final int SETTLE_TICKS = 2;

    /** An animal that stands moves less than this, in blocks. */
    private static final double STANDING_BLOCKS = 0.05;

    /** More than the half angle of an act by the turn of a body in one tick, in degrees. */
    private static final double MOST_DEGREES = ActReach.HALF_ANGLE + 2;

    private static final float HALF_PERCENT = 50;

    /** The body has not moved in so many ticks before an animal lies down. */
    private static final int STOPPED_TICKS = 3;

    private ActReachGameTests() {
        throw new AssertionError("No ActReachGameTests instances");
    }

    // What lies between.

    /** A wall between the animal and its food, its water and its feeder. */
    public static void behindAWall(GameTestHelper helper) {
        doesNotActBehind(helper, Blocks.STONE.defaultBlockState());
    }

    /** A closed gate in a fence, in the same three places. */
    public static void behindAClosedGate(GameTestHelper helper) {
        doesNotActBehind(helper, gate(false));
    }

    /** The same gate, but open: it eats and drinks through it from where it stands. */
    public static void throughAnOpenGate(GameTestHelper helper) {
        Scene scene = new Scene(helper);
        PlacedBlocks.Steps steps = scene.blocks.startSequence();
        for (Goal goal : Goal.values()) {
            steps.thenExecute(
                            () -> {
                                scene.barrier(gate(true));
                                scene.start(goal, BEHIND_BARRIER);
                                scene.isHeld = true;
                            })
                    .thenWaitUntil(scene::assertHasActed)
                    .thenExecute(scene::end);
        }
        steps.thenSucceed();
    }

    private static void doesNotActBehind(GameTestHelper helper, BlockState barrier) {
        Scene scene = new Scene(helper);
        PlacedBlocks.Steps steps = scene.blocks.startSequence();
        for (Goal goal : Goal.values()) {
            steps.thenExecute(
                            () -> {
                                scene.barrier(barrier);
                                scene.start(goal, BEHIND_BARRIER);
                                scene.isHeld = true;
                            })
                    .thenExecuteFor(NO_ACT_TICKS, scene::assertDoesNotAct)
                    .thenExecute(scene::end);
        }
        steps.thenSucceed();
    }

    private static BlockState gate(boolean isOpen) {
        return Blocks.OAK_FENCE_GATE
                .defaultBlockState()
                .setValue(FenceGateBlock.FACING, Direction.EAST)
                .setValue(FenceGateBlock.OPEN, isOpen);
    }

    /** What is low at the feet stops no mouth: a slab before food, and a lily pad on water. */
    public static void theMouthGoesOverASlabAndToWaterUnderALilyPad(GameTestHelper helper) {
        PlacedBlocks blocks = new PlacedBlocks(helper).stoneFloor();
        blocks.water(BEHIND_BARRIER.getX(), BEHIND_BARRIER.getZ());
        Dinosaur raptor = GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), PLACE, 1);
        WalkScenes.face(raptor, Direction.EAST.toYRot());
        Vec3 food = helper.absoluteVec(Vec3.atBottomCenterOf(BEHIND_BARRIER));
        Vec3 water = Vec3.atCenterOf(helper.absolutePos(BEHIND_BARRIER.below()));

        assertIsBeforeMouth(helper, raptor, food, true, "food");
        blocks.fill(BARRIER, BARRIER, Blocks.STONE_SLAB);
        assertIsBeforeMouth(helper, raptor, food, true, "food behind a slab");
        assertIsBeforeMouth(helper, raptor, water, true, "water behind a slab");
        blocks.fill(BARRIER, BARRIER, Blocks.AIR);
        blocks.fill(BEHIND_BARRIER, BEHIND_BARRIER, Blocks.LILY_PAD);
        assertIsBeforeMouth(helper, raptor, water, true, "water under a lily pad");
        blocks.fill(BEHIND_BARRIER, BEHIND_BARRIER, Blocks.STONE);
        assertIsBeforeMouth(helper, raptor, water, false, "water under a stone");
        raptor.discard();
        blocks.remove();
        helper.succeed();
    }

    private static void assertIsBeforeMouth(
            GameTestHelper helper, Dinosaur animal, Vec3 place, boolean isBefore, String what) {
        helper.assertValueEqual(
                ActReach.isBeforeMouth(animal, place, ActReach.HALF_ANGLE), isBefore, what);
    }

    // What is in reach.

    /** The meat lies 3 blocks away: the walk to an item went on until 2 blocks before it. */
    public static void whatTheHeadTouchesIsNotWalkedTo(GameTestHelper helper) {
        Scene scene = new Scene(helper);
        PlacedBlocks.Steps steps = scene.blocks.startSequence();
        for (Goal goal : Goal.values()) {
            int blocksAway = goal == Goal.FOOD ? 3 : 2;
            steps.thenExecute(() -> scene.start(goal, PLACE.east(blocksAway)))
                    .thenWaitUntil(() -> {
                        scene.assertStands();
                        scene.assertHasActed();
                    })
                    .thenExecute(scene::end);
        }
        steps.thenSucceed();
    }

    /** It lies as near as before, but behind the animal. */
    public static void foodMovedAwayBetweenTheStartAndTheBiteFeedsNobody(GameTestHelper helper) {
        Scene scene = new Scene(helper);
        int[] eatTicks = new int[1];
        scene.blocks
                .startSequence()
                .thenExecute(() -> scene.start(Goal.FOOD, PLACE.east(2)))
                .thenWaitUntil(() -> {
                    eatTicks[0] += scene.animal.isEating() ? 1 : 0;
                    helper.assertTrue(eatTicks[0] >= BEFORE_A_BITE_TICKS, "it does not eat");
                })
                .thenExecute(() -> {
                    Vec3 behind = Vec3.atBottomCenterOf(PLACE.west(2));
                    scene.food.setPos(helper.absoluteVec(behind));
                })
                .thenExecuteAfter(SETTLE_TICKS, scene::assertDoesNotAct)
                .thenExecuteFor(NO_BITE_TICKS, scene::assertDoesNotAct)
                .thenExecute(scene::end)
                .thenSucceed();
    }

    /**
     * Its food, its water or its feeder is in reach but behind it. No walk ends that wait, so it
     * turns to its goal where it stands.
     *
     * <p>TODO(W17, second half): {@code behindIt} takes the place of this test. The animal comes in
     * again then, and it never turns where it stands.
     */
    public static void whatLiesBehindItIsReachedByATurn(GameTestHelper helper) {
        Scene scene = new Scene(helper);
        PlacedBlocks.Steps steps = scene.blocks.startSequence();
        for (Goal goal : Goal.values()) {
            steps.thenExecute(() -> scene.start(goal, PLACE.west(2)))
                    .thenWaitUntil(scene::assertHasActed)
                    .thenExecute(scene::end);
        }
        steps.thenSucceed();
    }

    // The rest.

    /** It gets tired in the middle of a walk of 14 blocks. */
    public static void itLiesDownOnlyAfterItStopped(GameTestHelper helper) {
        setMorning(helper);
        BlockPos start = new BlockPos(4, FLOOR_Y, 12);
        Dinosaur raptor =
                WalkScenes.loadDinosaur(
                        helper,
                        EntityInit.VELOCIRAPTOR.get(),
                        DrinkGameTests.savedNeeds(DrinkGameTests.FULL_PERCENT),
                        start);
        WalkScenes.face(raptor, Direction.EAST.toYRot());
        Vec3 from = raptor.position();
        Vec3[] last = {from};
        int[] stillTicks = new int[1];
        helper.onEachTick(() -> {
            stillTicks[0] = raptor.position().equals(last[0]) ? stillTicks[0] + 1 : 0;
            last[0] = raptor.position();
            helper.assertTrue(
                    !Rest.isDown(raptor) || stillTicks[0] >= STOPPED_TICKS,
                    "it lies down " + stillTicks[0] + " ticks after its last move");
        });
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () ->
                                BrainUtil.setMemory(
                                        raptor,
                                        MemoryModuleType.WALK_TARGET,
                                        new WalkTarget(helper.absolutePos(start.east(14)), 1F, 0)))
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                raptor.position().distanceTo(from) > 3, "it does not walk"))
                .thenExecute(() -> {
                    DinoNeedsUtils.setCurrentStamina(
                            raptor, DinoNeedsUtils.getMaxStamina(raptor) * 0.1F);
                    BrainUtil.setMemory(raptor, MemoryModuleTypeInit.IS_TIRED.get(), true);
                })
                .thenWaitUntil(() -> helper.assertTrue(raptor.isResting(), "it does not rest"))
                .thenExecute(raptor::discard)
                .thenSucceed();
    }

    // The scene.

    /** The morning of the day that the save data names, so no step of the needs is left. */
    private static void setMorning(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        helper.setTime(DrinkGameTests.MORNING);
    }

    /** What the animal wants. */
    private enum Goal {
        FOOD,
        WATER,
        FEEDER
    }

    /** One animal that wants one thing, on a floor with nothing else for it. */
    private static final class Scene {
        private final GameTestHelper helper;
        private final PlacedBlocks blocks;
        private Goal goal = Goal.FOOD;
        private BlockPos goalPos = PLACE;
        private @Nullable Dinosaur animal;
        private @Nullable ItemEntity food;

        /** The test holds the animal where it is, so it cannot go round. */
        private boolean isHeld;

        Scene(GameTestHelper helper) {
            setMorning(helper);
            this.helper = helper;
            this.blocks = new PlacedBlocks(helper).stoneFloor();
            helper.onEachTick(() -> {
                if (this.animal != null && !this.animal.isRemoved()) {
                    this.assertFacesWhatItEats();
                    if (this.isHeld) {
                        this.animal.setPos(this.place());
                    }
                }
            });
        }

        /** Three blocks more on both sides of it: of the same wall, or of a fence round a gate. */
        void barrier(BlockState middle) {
            Block side = middle.is(Blocks.STONE) ? Blocks.STONE : Blocks.OAK_FENCE;
            this.blocks.fill(BARRIER.north(3), BARRIER.south(3), side);
            this.helper.setBlock(BARRIER, middle);
        }

        /** The animal knows what it wants from its first tick. */
        void start(Goal goal, BlockPos pos) {
            this.goal = goal;
            this.goalPos = pos;
            CompoundTag needs =
                    DrinkGameTests.savedNeeds(
                            goal == Goal.WATER ? HALF_PERCENT : DrinkGameTests.FULL_PERCENT);
            if (goal != Goal.WATER) {
                needs.putFloat(MealGameTests.HUNGER_BAR_KEY, HALF_PERCENT);
            }
            this.animal =
                    WalkScenes.loadDinosaur(
                            this.helper, EntityInit.VELOCIRAPTOR.get(), needs, PLACE);
            WalkScenes.face(this.animal, Direction.EAST.toYRot());
            BlockPos inLevel = this.helper.absolutePos(pos);
            switch (goal) {
                case FOOD -> {
                    this.food = this.helper.spawnItem(Items.BEEF, Vec3.atBottomCenterOf(pos));
                    this.food.setItem(new ItemStack(Items.BEEF, 64));
                    BrainUtil.setMemory(
                            this.animal, MemoryModuleType.NEAREST_VISIBLE_WANTED_ITEM, this.food);
                }
                case WATER -> {
                    this.blocks.water(pos.getX(), pos.getZ());
                    BrainUtil.setMemory(
                            this.animal,
                            MemoryModuleTypeInit.HAS_FOUND_WATER.get(),
                            inLevel.below());
                }
                case FEEDER -> {
                    this.blocks.openFeeder(pos, Items.BEEF);
                    BrainUtil.setMemory(
                            this.animal, MemoryModuleTypeInit.HAS_FOUND_FEEDER.get(), inLevel);
                }
            }
        }

        /** Takes the animal and its goal away, and the barrier too. */
        void end() {
            this.isHeld = false;
            this.animal.discard();
            if (this.goal == Goal.FOOD) {
                this.food.discard();
            } else if (this.goal == Goal.FEEDER) {
                // Else its meat falls out.
                this.helper
                        .getBlockEntity(this.goalPos, DinosaurFeederBlockEntity.class)
                        .clearContent();
            }
            this.blocks.fill(BARRIER.north(3), BARRIER.south(3), Blocks.AIR);
            this.blocks.fill(this.goalPos, this.goalPos, Blocks.AIR);
            this.blocks.fill(this.goalPos.below(), this.goalPos.below(), Blocks.STONE);
        }

        private Vec3 place() {
            return this.helper.absoluteVec(Vec3.atBottomCenterOf(PLACE));
        }

        /**
         * The bar of its need, as a share of the maximum; the first tick makes it from percents.
         */
        private float share() {
            return this.goal == Goal.WATER
                    ? DinoNeedsUtils.getCurrentThirst(this.animal)
                            / DinoNeedsUtils.getMaxThirst(this.animal)
                    : DinoNeedsUtils.getCurrentHunger(this.animal)
                            / DinoNeedsUtils.getMaxHunger(this.animal);
        }

        void assertHasActed() {
            this.helper.assertTrue(
                    this.animal.tickCount > 1 && this.share() > 0.51F,
                    this.goal + ": its bar is at " + this.share());
        }

        void assertDoesNotAct() {
            boolean isAtIt =
                    BrainUtil.hasMemory(this.animal, MemoryModuleTypeInit.IS_EATING.get())
                            || BrainUtil.hasMemory(
                                    this.animal, MemoryModuleTypeInit.IS_DRINKING.get());
            this.helper.assertFalse(isAtIt, this.goal + ": it eats or drinks");
            this.helper.assertTrue(
                    this.animal.tickCount <= 1 || this.share() < 0.501F,
                    this.goal + ": its bar is at " + this.share());
        }

        void assertStands() {
            double moved = this.animal.position().distanceTo(this.place());
            this.helper.assertTrue(
                    moved < STANDING_BLOCKS && !this.animal.getNavigation().isInProgress(),
                    this.goal + ": it walks to it");
        }

        /** In each tick of each test: the animal eats and drinks only what lies before it. */
        private void assertFacesWhatItEats() {
            if (!this.animal.isEating() && !this.animal.isDrinking()) {
                return;
            }
            Vec3 way =
                    this.helper
                            .absoluteVec(Vec3.atBottomCenterOf(this.goalPos))
                            .subtract(this.animal.position());
            Vec3 facing = Vec3.directionFromRotation(0, this.animal.yBodyRot);
            double degrees = Math.toDegrees(Math.acos(Math.min(1, facing.dot(way.normalize()))));
            this.helper.assertTrue(
                    degrees <= MOST_DEGREES, this.goal + ": it lies " + degrees + " degrees aside");
        }
    }
}
