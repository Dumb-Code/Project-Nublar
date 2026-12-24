package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.action;

import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchControl;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.api.core.behaviour.custom.move.MoveToWalkTarget;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * The walk of a dinosaur to its walk target. It is the library's walk with four more rules. A
 * hunter that comes near the end of its path plans the next one as soon as its prey has moved a
 * block. The time since which an animal finds no way is the time of its first failed path in a row,
 * as in vanilla's walk. And a search that is refused, because too many animals want a path now, is
 * no failure: the animal keeps its walk target and the path that it has, and it asks again in the
 * next tick ({@link #attemptNewPath}). The time of the walk does not run in a turn ({@link
 * #timedOut}).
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

    /** How far away the library looks for another place when there is no path at all. */
    private static final int DETOUR_BLOCKS = 10;

    private static final int DETOUR_HEIGHT = 7;

    /**
     * So many ticks of its turns are not counted to the time of a walk, for an adult Brachiosaurus
     * that turns round to a place behind it. Without a limit an animal that never gets out of its
     * turn would walk for ever. Public for a test.
     */
    public static final int MOST_TURN_TICKS = 200;

    private int turnTicks;

    /**
     * The other place whose search was refused, or null for none. The next try takes the same one,
     * because a new place would lose the turn of the old one.
     */
    private @Nullable Vec3 detour;

    /** The walk target of that place. */
    private @Nullable WalkTarget detourWalk;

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

    /**
     * The library's test, but a member of a herd that walks through its mates does not stop inside
     * one of them when the end of its path has more room ({@link Dinosaur#walksOnPastMate}).
     */
    @Override
    protected boolean hasReachedTarget(Dinosaur animal, WalkTarget walk) {
        return super.hasReachedTarget(animal, walk) && !animal.walksOnPastMate();
    }

    @Override
    protected void start(Dinosaur animal) {
        super.start(animal);
        this.turnTicks = 0;
    }

    /**
     * The library gives each walk 150 to 249 ticks. A dinosaur walks its turns on a curve, and the
     * way round took a Brachiosaurus more than that: its walk to a feeder behind it ended on the
     * way there.
     */
    @Override
    protected boolean timedOut(long gameTime) {
        return super.timedOut(gameTime - this.turnTicks);
    }

    @Override
    protected void tick(Dinosaur animal) {
        super.tick(animal);
        if (this.turnTicks < MOST_TURN_TICKS && animal.isInTurn()) {
            this.turnTicks++;
        }
        if (follows(animal, animal.getTarget()) && this.isNearTheEnd(animal)) {
            this.planOn(animal);
        }
    }

    /**
     * The library's method, with two changes. A request that is refused changes nothing. And the
     * library writes the time of each failed path, so the time after which a hunter gives up its
     * prey never came: at the foot of a pillar it tries again every few ticks. Here the time of the
     * first one stays. A path that reaches the target still clears it, and so does the start of a
     * hunt.
     */
    @Override
    protected boolean attemptNewPath(Dinosaur animal, WalkTarget walk, boolean hasReached) {
        BlockPos goal = walk.getTarget().currentBlockPosition();
        Path found = animal.getNavigation().createPath(goal, 0);
        if (SearchControl.isRefused(animal)) {
            return false;
        }
        this.speedModifier = walk.getSpeedModifier();
        if (hasReached || (found != null && found.canReach())) {
            BrainUtil.clearMemory(animal, MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE);
        } else if (!BrainUtil.hasMemory(animal, MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE)) {
            BrainUtil.setMemory(
                    animal,
                    MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE,
                    animal.level().getGameTime());
        }
        if (hasReached || found != null) {
            this.path = found;
            return !hasReached;
        }
        return this.findDetour(animal, walk, goal);
    }

    /** With no path at all, the library walks to some place on the way to the target. */
    private boolean findDetour(Dinosaur animal, WalkTarget walk, BlockPos goal) {
        Vec3 place = this.detourWalk == walk ? this.detour : null;
        if (place == null) {
            Vec3 aim = Vec3.atBottomCenterOf(goal);
            place =
                    DefaultRandomPos.getPosTowards(
                            animal, DETOUR_BLOCKS, DETOUR_HEIGHT, aim, Math.PI / 2);
        }
        Path found =
                place == null
                        ? null
                        : animal.getNavigation().createPath(place.x, place.y, place.z, 0);
        boolean isRefused = place != null && SearchControl.isRefused(animal);
        this.detour = isRefused ? place : null;
        this.detourWalk = isRefused ? walk : null;
        if (!isRefused) {
            this.path = found;
        }
        return found != null;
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
