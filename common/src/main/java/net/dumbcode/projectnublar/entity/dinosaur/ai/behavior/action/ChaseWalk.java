package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.action;

import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.level.pathfinder.Node;
import net.tslat.smartbrainlib.api.core.behaviour.custom.move.MoveToWalkTarget;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * The walk of a dinosaur to its walk target. It is the library's walk with two more rules. A hunter
 * that comes near the end of its path plans the next one as soon as its prey has moved a block. And
 * the time since which an animal finds no way is the time of its first failed path in a row, as in
 * vanilla's walk ({@link #attemptNewPath}).
 *
 * <p>The library plans a new path only when the target is more than 2 blocks from the place of the
 * last plan, and it has no setting for that. A hunter that is only a little faster than its prey
 * and has a short reach got to the end of its path first. There it stopped, and it lost much of
 * what it had gained.
 *
 * <p>Cost: at most one more path search per block that the prey moves, for a hunter in the last 2
 * blocks of a path that reaches its prey. An animal with no attack target costs nothing more.
 */
public final class ChaseWalk extends MoveToWalkTarget<Dinosaur> {
    /** How near the end of its path a hunter plans the next one, in blocks. */
    private static final double NEAR_END_BLOCKS = 2;

    /**
     * Returns whether an animal walks after an entity: its walk target follows the entity.
     *
     * @param entity the entity, or null, which nothing follows
     */
    public static boolean follows(Dinosaur animal, @Nullable Entity entity) {
        WalkTarget walk = BrainUtil.getMemory(animal, MemoryModuleType.WALK_TARGET);
        return walk != null
                && walk.getTarget() instanceof EntityTracker tracker
                && tracker.getEntity() == entity;
    }

    @Override
    protected void tick(Dinosaur animal) {
        super.tick(animal);
        if (follows(animal, animal.getTarget()) && this.isNearTheEnd(animal)) {
            this.planOn(animal);
        }
    }

    /**
     * {@inheritDoc}
     *
     * <p>The library writes the time of each failed path, so the time after which a hunter gives up
     * its prey never came: at the foot of a pillar it tries again every few ticks. A path that
     * reaches the target still clears the time, and so does the start of a hunt.
     */
    @Override
    protected boolean attemptNewPath(Dinosaur animal, WalkTarget walk, boolean hasReached) {
        @Nullable
        Long firstFailure =
                BrainUtil.getMemory(animal, MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE);
        boolean hasPath = super.attemptNewPath(animal, walk, hasReached);
        if (firstFailure != null
                && BrainUtil.hasMemory(animal, MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE)) {
            BrainUtil.setMemory(
                    animal, MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE, firstFailure);
        }
        return hasPath;
    }

    /** Whether the path reaches the prey and the animal has run almost all of it. */
    private boolean isNearTheEnd(Dinosaur animal) {
        if (this.path == null || !this.path.canReach()) {
            return false;
        }
        Node end = this.path.getEndNode();
        return end != null
                && end.distanceToSqr(animal.blockPosition()) <= NEAR_END_BLOCKS * NEAR_END_BLOCKS;
    }

    /** Plans a new path when the prey is in another block than at the last plan. */
    private void planOn(Dinosaur animal) {
        WalkTarget walk = BrainUtil.getMemory(animal, MemoryModuleType.WALK_TARGET);
        BlockPos place = walk.getTarget().currentBlockPosition();
        if (place.equals(this.lastTargetPos) || this.hasReachedTarget(animal, walk)) {
            return;
        }
        if (this.attemptNewPath(animal, walk, false)) {
            this.lastTargetPos = place;
            this.startOnNewPath(animal, this.path);
        }
    }
}
