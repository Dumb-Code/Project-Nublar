package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import net.dumbcode.projectnublar.entity.dinosaur.BodyMass;
import net.dumbcode.projectnublar.entity.dinosaur.CarcassEntity;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.AABB;
import net.tslat.smartbrainlib.api.core.behaviour.custom.move.FollowParent;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * A young animal follows an adult of its family and stops beside it, at a distance that both bodies
 * need ({@link CalfDistance}). It gives up when the parent is more than {@value #GIVE_UP_BLOCKS}
 * blocks away.
 *
 * <p>It takes a parent from the memory of the living entities near the animal, inside the box of
 * {@link CalfDistance#search}, so there is no search of its own. A run ends after 60 ticks, or when
 * its walk ends. When the parent is too far away then, the next run starts at once and plans a new
 * path. An adult walks faster than a hatchling, so the calf keeps its last parent: the next run
 * takes that one also outside the box, up to {@value #GIVE_UP_BLOCKS} blocks away. A calf that
 * finds no way waits {@value #NO_WAY_COOLDOWN_TICKS} ticks between two runs.
 *
 * <p>The needs of the calf come first: it does not follow while it eats, drinks or rests, or walks
 * to food or water. In a herd it does not follow either, because the herd gives it its place.
 *
 * <p>Cost: a few compares per tick for each calf that follows, and one look through that memory per
 * tick for each calf that does not. An adult costs one division per tick.
 */
public final class CalfFollow extends FollowParent<Dinosaur> {
    /** The distance to the parent above which a calf gives up. */
    private static final int GIVE_UP_BLOCKS = 16;

    /** How far above or below itself a calf takes a parent. */
    private static final int SEARCH_HEIGHT_BLOCKS = 4;

    /** The wait between two runs of a calf that finds no way to its goal (start value). */
    private static final int NO_WAY_COOLDOWN_TICKS = 40;

    /** The parent of the last look, while the calf can still go to it. */
    private @Nullable Dinosaur lastParent;

    /** Makes the behaviour with its whole rule; it needs no setter. */
    public CalfFollow() {
        parentPredicate(CalfFollow::isParentNear);
        closeEnoughDist((calf, parent) -> CalfDistance.stop(bodyWidth(parent), bodyWidth(calf)));
        startFollowingAfter(
                (calf, parent) -> CalfDistance.start(bodyWidth(parent), bodyWidth(calf)));
        // Each run plans a path. Without the wait a calf behind a wall plans one every few ticks.
        cooldownFor(calf -> hasNoWay(calf) ? NO_WAY_COOLDOWN_TICKS : 0);
    }

    private static boolean hasNoWay(Dinosaur calf) {
        return BrainUtil.hasMemory(calf, MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE);
    }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, Dinosaur calf) {
        if (calf.isAdult() || calf.hasGroup()) {
            // A field must not hold an animal that is gone.
            this.lastParent = null;
            return false;
        }
        return isFreeToFollow(calf)
                && super.checkExtraStartConditions(level, calf)
                && !isTooNear(calf, this.followingEntity);
    }

    /**
     * The library sets the price of water in a path to 0 for the run. A calf keeps its own price:
     * else it would swim to its parent where it can walk.
     */
    @Override
    protected void start(Dinosaur calf) {
        float price = calf.getPathfindingMalus(PathType.WATER);
        super.start(calf);
        calf.setPathfindingMalus(PathType.WATER, price);
    }

    /** The library writes the price from before the run, which can be an old one by now. */
    @Override
    protected void stop(Dinosaur calf) {
        float price = calf.getPathfindingMalus(PathType.WATER);
        super.stop(calf);
        calf.setPathfindingMalus(PathType.WATER, price);
    }

    @Override
    protected boolean shouldKeepRunning(Dinosaur calf) {
        return super.shouldKeepRunning(calf)
                && !calf.hasGroup()
                && isFreeToFollow(calf)
                && BrainUtil.hasMemory(calf, MemoryModuleType.WALK_TARGET)
                && isInReach(calf, this.followingEntity)
                && !isTooNear(calf, this.followingEntity);
    }

    /** The nearest parent in the box, else the last one while it is a parent in reach. */
    @Override
    protected @Nullable LivingEntity getFollowingEntity(Dinosaur calf) {
        if (super.getFollowingEntity(calf) instanceof Dinosaur parent) {
            this.lastParent = parent;
        } else if (this.lastParent != null && !canStillReach(calf, this.lastParent)) {
            this.lastParent = null;
        }
        return this.lastParent;
    }

    private static boolean canStillReach(Dinosaur calf, Dinosaur parent) {
        return parent.isAlive()
                && parent.level() == calf.level()
                && calf.isFamily(parent)
                && isInReach(calf, parent);
    }

    private static boolean isInReach(Dinosaur calf, LivingEntity parent) {
        return calf.distanceToSqr(parent) <= GIVE_UP_BLOCKS * GIVE_UP_BLOCKS;
    }

    private static boolean isFreeToFollow(Dinosaur calf) {
        return calf.isIdle() && !HerdNeeds.isDown(calf) && !isWalkingForNeed(calf);
    }

    /**
     * Whether the walk of the calf goes to food or water. A stroll is no such walk: the follow rule
     * takes its place.
     */
    private static boolean isWalkingForNeed(Dinosaur calf) {
        WalkTarget walk = BrainUtil.getMemory(calf, MemoryModuleType.WALK_TARGET);
        if (walk == null) {
            return false;
        }
        if (walk.getTarget() instanceof EntityTracker tracker) {
            Entity goal = tracker.getEntity();
            return goal instanceof ItemEntity || goal instanceof CarcassEntity;
        }
        BlockPos goal = walk.getTarget().currentBlockPosition();
        BlockPos feeder = BrainUtil.getMemory(calf, MemoryModuleTypeInit.HAS_FOUND_FEEDER.get());
        // The walk to a feeder goes to a block beside it.
        return goal.equals(BrainUtil.getMemory(calf, MemoryModuleTypeInit.HAS_FOUND_WATER.get()))
                || (feeder != null && goal.distManhattan(feeder) == 1);
    }

    private static boolean isParentNear(Dinosaur calf, LivingEntity other) {
        if (!(other instanceof Dinosaur parent) || !calf.isFamily(parent) || !parent.isAdult()) {
            return false;
        }
        double reach = CalfDistance.search(bodyWidth(parent), bodyWidth(calf));
        return Math.abs(parent.getY() - calf.getY()) <= SEARCH_HEIGHT_BLOCKS
                && Math.abs(parent.getX() - calf.getX()) <= reach
                && Math.abs(parent.getZ() - calf.getZ()) <= reach;
    }

    private static boolean isTooNear(Dinosaur calf, LivingEntity parent) {
        return CalfDistance.tooNear(
                bodyOf(calf), bodyOf(parent), bodyWidth(parent), bodyWidth(calf), rollBlocks(calf));
    }

    /**
     * How far the calf goes on when its walk ends ({@link BendBrake#rollBlocks(double, int)}). For
     * a calf at rest the speed of its walk counts: it starts only where it has the room to stop
     * again, so it does not start over and over beside its parent.
     */
    private static double rollBlocks(Dinosaur calf) {
        double speed = Math.max(calf.walkBlocksPerTick(), BendBrake.speedOf(calf));
        return BendBrake.rollBlocks(speed, BodyMass.brakingTicks(calf));
    }

    /** The body with its neck: under a parent on a ledge the head of a calf would be in it. */
    private static AABB bodyOf(LivingEntity animal) {
        return animal instanceof Dinosaur dinosaur
                ? dinosaur.bodyBoxInWorld()
                : animal.getBoundingBox();
    }

    /** The width that the herd counts: the wider of the body box and the drawn body. */
    private static double bodyWidth(LivingEntity animal) {
        return animal instanceof Dinosaur dinosaur
                ? HerdSpacing.spacingBoxWidth(dinosaur)
                : animal.getBbWidth();
    }
}
