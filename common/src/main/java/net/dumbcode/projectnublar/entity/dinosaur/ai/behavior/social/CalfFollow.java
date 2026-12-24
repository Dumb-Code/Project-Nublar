package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import java.util.List;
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
import net.minecraft.world.entity.ai.memory.NearestVisibleLivingEntities;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.AABB;
import net.tslat.smartbrainlib.api.core.behaviour.custom.move.FollowParent;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * A young animal, up to half grown, follows an adult and stops beside it, at a distance that both
 * bodies need ({@link CalfDistance}). It takes its parent, also one that it does not see, else the
 * nearest adult of its species that it sees, each within {@value #GIVE_UP_BLOCKS} blocks and
 * {@value #SEARCH_HEIGHT_BLOCKS} blocks of height. It keeps that adult while it is in reach, also
 * out of sight, and changes only to its parent. A lab hatchling has no parent, so it follows the
 * nearest adult.
 *
 * <p>The walk ends when the adult is more than {@value #GIVE_UP_BLOCKS} blocks away. The bond does
 * not: {@link HerdYoung} keeps it, so the young still belongs to the herd of that adult, and it
 * goes on when the adult comes back. Another adult that it sees takes its place.
 *
 * <p>A young with a companion near it ({@link Companion}) walks at the side of the companion while
 * its adult is near, on the side that is nearer to the adult. The companion itself walks after the
 * adult, so the two walk side by side. Where there is no room at its side, the young follows the
 * adult as the others do.
 *
 * <p>An animal between half and three quarters grown with no herd follows its parent only. It finds
 * the parent by sight in the box of {@link CalfDistance#search} and keeps it while it is in reach.
 * In a herd it does not follow, because the herd gives it its place. A member whose growth falls to
 * half or less leaves its herd here.
 *
 * <p>The adults come from the memory of the living entities near the animal, so there is no search
 * of its own. A run ends after 60 ticks, or when its walk ends. When the adult is too far away
 * then, the next run starts at once and plans a new path. A calf that finds no way waits {@value
 * #NO_WAY_COOLDOWN_TICKS} ticks between two runs.
 *
 * <p>The needs of the calf come first: it does not follow while it eats, drinks or rests, or walks
 * to food or water. Nor does it while it walks to the place where it lies down beside its
 * companion.
 *
 * <p>Cost: a few compares per tick for each calf that walks to its adult. A calf that does not walk
 * has a few map look-ups per tick, and one with a family looks through that memory for its parent.
 * One with no adult in reach looks through it for an adult. One with a companion also works out the
 * goal at its side. An adult costs one division per tick.
 */
public final class CalfFollow extends FollowParent<Dinosaur> {
    /** The distance to the adult above which a calf gives up, and up to which a young takes one. */
    private static final int GIVE_UP_BLOCKS = 16;

    /** How far above or below itself a calf takes an adult. */
    private static final int SEARCH_HEIGHT_BLOCKS = 4;

    /** The wait between two runs of a calf that finds no way to its goal (start value). */
    private static final int NO_WAY_COOLDOWN_TICKS = 40;

    /** The parent of the last look, while the calf can still go to it. */
    private @Nullable Dinosaur lastParent;

    /** Whether this run goes to the side of the companion, and not to the adult. */
    private boolean isBeside;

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
        if (calf.isAdult() || (calf.hasGroup() && !calf.isYoung())) {
            // A field must not hold an animal that is gone.
            this.lastParent = null;
            return false;
        }
        if (calf.hasGroup()) {
            // A tool or a command made it younger: no young is a member.
            GroupManager.leave(calf);
        }
        if (!isFreeToFollow(calf)) {
            // It keeps no side while it eats or sleeps: another young may take it.
            calf.companion().leaveSide();
            return false;
        }
        // It also finds the adult, and keeps it when the calf is near to it.
        boolean isFar = super.checkExtraStartConditions(level, calf);
        this.isBeside = isYoungBeside(calf);
        return this.isBeside
                ? calf.companion().isAwayFromSide() && !isBlockedByAdult(calf)
                : isFar && !isTooNear(calf, this.followingEntity);
    }

    /** Whether the young walks at the side of its companion now, near its adult. */
    private boolean isYoungBeside(Dinosaur calf) {
        if (calf.isYoung() && this.followingEntity instanceof Dinosaur adult) {
            return calf.companion().takesSide(adult);
        }
        calf.companion().leaveSide();
        return false;
    }

    /** Whether the next step to the side of the companion would go into the adult. */
    private boolean isBlockedByAdult(Dinosaur calf) {
        return isTooNear(calf, this.followingEntity)
                && calf.companion().leadsTowards(this.followingEntity);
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
        if (this.isBeside) {
            // In place of the walk to the adult; the library takes this one away at the end.
            this.walkTarget = calf.companion().walkToSide();
            BrainUtil.setMemory(calf, MemoryModuleType.WALK_TARGET, this.walkTarget);
        }
    }

    /** Beside its companion the young keeps the pace of it. */
    @Override
    protected void tick(Dinosaur calf) {
        super.tick(calf);
        if (this.isBeside) {
            calf.getNavigation().setSpeedModifier(calf.companion().pace());
        }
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
        return (this.isBeside ? keepsBeside(calf) : keepsToAdult(calf))
                // The library sees a dead adult, but not one that was taken out of the world.
                && this.followingEntity.isAlive()
                && !calf.hasGroup()
                && isFreeToFollow(calf)
                && BrainUtil.hasMemory(calf, MemoryModuleType.WALK_TARGET)
                && isInReach(calf, this.followingEntity);
    }

    private boolean keepsToAdult(Dinosaur calf) {
        return super.shouldKeepRunning(calf) && !isTooNear(calf, this.followingEntity);
    }

    private boolean keepsBeside(Dinosaur calf) {
        return isYoungBeside(calf) && !calf.companion().isAtSide() && !isBlockedByAdult(calf);
    }

    /** Finds the adult for the next run. A young gets its bond to it here. */
    @Override
    protected @Nullable LivingEntity getFollowingEntity(Dinosaur calf) {
        if (!calf.isYoung()) {
            return parentOfGrown(calf);
        }
        Dinosaur adult = adultOfYoung(calf);
        // It goes on to the same parent when it is more than half grown.
        this.lastParent = adult != null && calf.isFamily(adult) ? adult : null;
        if (adult != null) {
            HerdYoung.take(calf, adult);
        }
        return adult;
    }

    /** Its nearest parent, else the adult that it has, else the nearest one in sight. */
    private static @Nullable Dinosaur adultOfYoung(Dinosaur calf) {
        Dinosaur parent = nearestParent(calf);
        if (parent != null) {
            return parent;
        }
        Dinosaur last = HerdYoung.adultOf(calf);
        if (last != null && last.isAdult() && isInReach(calf, last)) {
            return last;
        }
        return nearestAdultInSight(calf);
    }

    /** The nearest parent of a young, seen or not. */
    private static @Nullable Dinosaur nearestParent(Dinosaur calf) {
        List<LivingEntity> near =
                BrainUtil.getMemory(calf, MemoryModuleType.NEAREST_LIVING_ENTITIES);
        // Most animals have no family, so they need no look for a parent.
        if (near == null || calf.getFamilyId() == null) {
            return null;
        }
        for (LivingEntity other : near) {
            if (other instanceof Dinosaur parent
                    && calf.isFamily(parent)
                    && isAdultNear(calf, parent)) {
                return parent;
            }
        }
        return null;
    }

    /**
     * For a calf more than half grown: the nearest parent in the box, else the last one while it is
     * a parent in reach.
     */
    private @Nullable Dinosaur parentOfGrown(Dinosaur calf) {
        if (!JoinGroup.canBeGrouped(calf)) {
            // JoinGroup ends the bond of the others.
            HerdYoung.leaveAdult(calf);
        }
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

    private static @Nullable Dinosaur nearestAdultInSight(Dinosaur calf) {
        NearestVisibleLivingEntities near =
                BrainUtil.getMemory(calf, MemoryModuleType.NEAREST_VISIBLE_LIVING_ENTITIES);
        if (near == null) {
            return null;
        }
        return near.findClosest(other -> isAdultNear(calf, other))
                .map(Dinosaur.class::cast)
                .orElse(null);
    }

    /** Whether a young may take an animal of its species that a memory holds. */
    private static boolean isAdultNear(Dinosaur calf, LivingEntity other) {
        return other.getType() == calf.getType()
                && isInReach(calf, other)
                && isAtHeight(calf, other)
                // The memory is up to 20 ticks old: an animal in it can be dead or gone.
                && other.isAlive()
                && other instanceof Dinosaur adult
                && adult.isAdult();
    }

    /** Whether an adult is so near that a young goes to it. */
    static boolean isInReach(Dinosaur calf, LivingEntity adult) {
        return calf.distanceToSqr(adult) <= GIVE_UP_BLOCKS * GIVE_UP_BLOCKS;
    }

    /** Whether a young at a point would be in reach of its adult. */
    static boolean isInReach(LivingEntity adult, double x, double z) {
        return adult.distanceToSqr(x, adult.getY(), z) <= GIVE_UP_BLOCKS * GIVE_UP_BLOCKS;
    }

    private static boolean isAtHeight(Dinosaur calf, LivingEntity adult) {
        return Math.abs(adult.getY() - calf.getY()) <= SEARCH_HEIGHT_BLOCKS;
    }

    private static boolean isFreeToFollow(Dinosaur calf) {
        return calf.isIdle()
                && !HerdNeeds.isDown(calf)
                && !calf.companion().walksToRest()
                && !isWalkingForNeed(calf);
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
        if (!(other instanceof Dinosaur parent)
                || !calf.isFamily(parent)
                || !parent.isAdult()
                || !parent.isAlive()
                || !isAtHeight(calf, parent)) {
            return false;
        }
        double reach = CalfDistance.search(bodyWidth(parent), bodyWidth(calf));
        return Math.abs(parent.getX() - calf.getX()) <= reach
                && Math.abs(parent.getZ() - calf.getZ()) <= reach;
    }

    private static boolean isTooNear(Dinosaur calf, LivingEntity parent) {
        return CalfDistance.tooNear(
                bodyOf(calf), bodyOf(parent), bodyWidth(parent), bodyWidth(calf), rollBlocks(calf));
    }

    /** Whether a calf that stands at a point would be in its adult or right beside it. */
    static boolean isTooNearAt(Dinosaur calf, Dinosaur adult, double x, double z) {
        return CalfDistance.tooNear(
                bodyOf(calf).move(x - calf.getX(), 0, z - calf.getZ()),
                bodyOf(adult),
                bodyWidth(adult),
                bodyWidth(calf),
                0);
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

    /** The width that the herd counts for the distance between two animals. */
    private static double bodyWidth(LivingEntity animal) {
        return animal instanceof Dinosaur dinosaur ? dinosaur.spacingWidth() : animal.getBbWidth();
    }
}
