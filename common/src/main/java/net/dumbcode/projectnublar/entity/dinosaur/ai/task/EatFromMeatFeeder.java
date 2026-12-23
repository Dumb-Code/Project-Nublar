package net.dumbcode.projectnublar.entity.dinosaur.ai.task;

import net.dumbcode.projectnublar.api.dinosaur.DinoDietData;
import net.dumbcode.projectnublar.block.entity.DinosaurFeederBlockEntity;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.BodyFit;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.ReverseMove;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.declarative.MemoryCondition;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.api.core.behaviour.base.DelayedBehaviour;
import net.tslat.smartbrainlib.library.object.MemoryTest;
import net.tslat.smartbrainlib.util.BrainUtil;

import java.util.Map;
import java.util.Set;
import java.util.function.BiPredicate;

/**
 * A hungry animal in reach of the feeder its sensor found eats the food of its diet there. Any hungry animal in reach
 * eats, not only one that walked there. An animal on its walk to the feeder ({@link WalkToNearestFeeder}) first ends
 * that walk, so it eats beside the feeder and not at the edge of its reach.
 */
public class EatFromMeatFeeder<E extends Dinosaur> extends DelayedBehaviour<E> {
    private static final MemoryTest MEMORY_REQUIREMENTS =
            MemoryTest.builder(2).hasMemory(MemoryModuleTypeInit.HAS_FOUND_FEEDER.get())
                    .hasMemory(MemoryModuleTypeInit.IS_HUNGRY.get());

    /**
     * Eating reach of a body that covers one block column: 2 blocks from the feeder block's centre to the side of the
     * animal's body, so the width of the species does not count against it.
     */
    private static final double REACH_BLOCKS = 2.0D;
    /**
     * What each further block column of the body adds to the reach, in blocks: the walk of a wide body ends farther
     * away. The path search calls the spot beside the feeder reached half the columns of the body before it
     * ({@code FenceAwareNavigation.reachRange}), and a path ends up to half a block before its last place. So the side
     * of a body two columns wide can stay 2.5 blocks from the feeder's centre.
     */
    private static final double REACH_PER_COLUMN = 0.5D;
    /** An animal this near is beside the feeder, and its walk there ends: 1.41 blocks, squared, from the same point. */
    private static final double BESIDE_SQR = 2.0D;
    /**
     * The line to the feeder ends this part of its length before the feeder. Else, at a corner of the feeder's block,
     * rounding decides which of the blocks that meet there the line enters last.
     */
    private static final double LINE_END = 1.0E-4D;

    protected BiPredicate<E,? extends DinosaurFeederBlockEntity> targetPredicate = (dinosaur, feeder) -> true ;

    private DinosaurFeederBlockEntity feeder;

    public EatFromMeatFeeder(int delayTicks) {
        super(delayTicks);
    }

    @Override
    public Set<MemoryCondition<?, ?>> getMemoryRequirements() {
        return MEMORY_REQUIREMENTS;
    }

    /**
     * Whether the animal's body is in eating reach of the feeder at {@code feeder}: 2 blocks for a body one block
     * column wide, 2.5 for two columns, 3 for three, with nothing between them that holds the food back
     * ({@link #isWayFree}).
     */
    public static boolean inReach(Dinosaur dinosaur, BlockPos feeder) {
        double reach = REACH_BLOCKS + REACH_PER_COLUMN * (BodyFit.cells(dinosaur.getBbWidth()) - 1);
        return reaches(dinosaur, feeder, reach * reach);
    }

    /** Whether the animal stands beside the feeder, so that a walk to it has nothing left to do. */
    static boolean isBeside(Dinosaur dinosaur, BlockPos feeder) {
        return reaches(dinosaur, feeder, BESIDE_SQR);
    }

    private static boolean reaches(Dinosaur dinosaur, BlockPos feeder, double reachSqr) {
        return dinosaur.getBoundingBox().distanceToSqr(Vec3.atCenterOf(feeder)) <= reachSqr
                && isWayFree(dinosaur, feeder);
    }

    /**
     * Whether no full block, fence, wall, gate or electric fence lies on the shortest line between the animal's body
     * and the feeder's block. The line goes to the block and not to its middle, because a line to the middle can cut
     * the corner of a niche. Glass panes, iron bars, slabs and doors let the food through.
     */
    private static boolean isWayFree(Dinosaur dinosaur, BlockPos feeder) {
        AABB body = dinosaur.getBoundingBox();
        AABB block = new AABB(feeder);
        Vec3 from = nearestPoint(body, block);
        Vec3 to = nearestPoint(block, body).lerp(from, LINE_END);
        return BlockGetter.traverseBlocks(from, to, dinosaur.level(),
                (level, cell) -> !cell.equals(feeder) && holdsFoodBack(level, cell) ? Boolean.FALSE : null,
                level -> Boolean.TRUE);
    }

    private static boolean holdsFoodBack(BlockGetter level, BlockPos cell) {
        return level.getBlockState(cell).isCollisionShapeFullBlock(level, cell) || BodyFit.isFenceLike(level, cell);
    }

    /** The point of a box that is nearest to another box: on each axis that the two share, the middle of that part. */
    private static Vec3 nearestPoint(AABB box, AABB other) {
        return new Vec3(nearest(box, other, Direction.Axis.X), nearest(box, other, Direction.Axis.Y),
                nearest(box, other, Direction.Axis.Z));
    }

    private static double nearest(AABB box, AABB other, Direction.Axis axis) {
        double low = Math.max(box.min(axis), other.min(axis));
        double high = Math.min(box.max(axis), other.max(axis));
        if (low <= high) {
            return (low + high) / 2;
        }
        return box.max(axis) < other.min(axis) ? box.max(axis) : box.min(axis);
    }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, E dinosaur) {
        BlockPos pos = BrainUtil.getMemory(dinosaur, MemoryModuleTypeInit.HAS_FOUND_FEEDER.get());
        if (level.getBlockEntity(pos) instanceof DinosaurFeederBlockEntity fbe && fbe.holdsFoodFor(dinosaur)) {
            feeder = fbe;
            return inReach(dinosaur, pos) && (isBeside(dinosaur, pos) || !isOnWalkTo(dinosaur, pos));
        }
        return false;
    }

    /** Whether the animal is on its walk to this feeder, which goes to a block beside it. */
    private static boolean isOnWalkTo(Dinosaur dinosaur, BlockPos feeder) {
        WalkTarget walk = BrainUtil.getMemory(dinosaur, MemoryModuleType.WALK_TARGET);
        return walk != null && walk.getTarget().currentBlockPosition().distManhattan(feeder) == 1;
    }

    /**
     * Eats from the first feeder slot that holds food in the animal's diet, one item at a time through
     * {@link DinoNeedsUtils#feed} (as {@code Eat} does with food on the ground), until the animal no longer wants food
     * (above 90 % hunger, lead 2026-10-27; {@link DinoNeedsUtils#FULL_ABOVE}) or the slot is empty. The diet is keyed by
     * item description id; the old check looked items up by stack, which never matched, so a feeder visit fed nothing
     * (the same on 1.20.1).
     */
    @Override
    protected void doDelayedAction(E dinosaur) {
        DinoDietData dinoDiet = dinosaur.getDinoDiet();
        if (this.feeder == null || dinoDiet == null) {
            return;
        }
        Map<String, Double> diet = dinoDiet.foodMap();
        for (int slot = 0; slot < this.feeder.getContainerSize(); slot++) {
            ItemStack stack = this.feeder.getItem(slot);
            if (stack.isEmpty() || !diet.containsKey(stack.getItem().getDescriptionId())) {
                continue;
            }
            String food = stack.getItem().getDescriptionId();
            while (!this.feeder.getItem(slot).isEmpty() && DinoNeedsUtils.isHungry(dinosaur)) {
                float before = DinoNeedsUtils.getCurrentHunger(dinosaur);
                DinoNeedsUtils.feed(dinosaur, food);
                this.feeder.removeItem(slot, 1);
                // feed fills the hunger bar to the animal's own maximum at most. Food that adds nothing ends the meal
                // here, so the slot is not emptied for nothing.
                if (DinoNeedsUtils.getCurrentHunger(dinosaur) <= before) {
                    break;
                }
            }
            // An emptied feeder stops showing food; otherwise SetHunting keeps waiting for it and the carnivore
            // keeps walking back to an empty feeder.
            if (this.feeder.isEmpty()) {
                this.feeder.setTexture(false);
            }
            return;
        }
    }

    @Override
    protected void start(E dinosaur) {
        BrainUtil.clearMemory(dinosaur,MemoryModuleTypeInit.HAS_FOUND_FEEDER.get());
        // Also a walk of another behaviour: the animal stands still while it eats.
        BrainUtil.clearMemory(dinosaur, MemoryModuleType.WALK_TARGET);
      BrainUtil.setMemory(dinosaur, MemoryModuleTypeInit.IS_EATING.get(), true);
    }

    @Override
    protected void stop(E dinosaur) {

        BrainUtil.clearMemory(dinosaur,MemoryModuleTypeInit.HAS_FOUND_FEEDER.get());
        BrainUtil.clearMemory(dinosaur,MemoryModuleTypeInit.IS_EATING.get());
        BrainUtil.clearMemory(dinosaur, MemoryModuleType.WALK_TARGET);
        BrainUtil.clearMemory(dinosaur, MemoryModuleType.LOOK_TARGET);
        // An animal that still wants the rest of the food does not leave it.
        if (!DinoNeedsUtils.isHungry(dinosaur) || !this.feeder.holdsFoodFor(dinosaur)) {
            ReverseMove.tryStart(
                    dinosaur, ReverseMove.Trigger.DEPARTURE, this.feeder.getBlockPos());
        }
    }

}
