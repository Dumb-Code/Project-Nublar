package net.dumbcode.projectnublar.entity.dinosaur;

import java.util.List;
import net.dumbcode.projectnublar.entity.dinosaur.ai.NeedWalkNavigation;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.action.ChaseWalk;
import net.dumbcode.projectnublar.entity.dinosaur.ai.task.Rest;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CalfDistance;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Kind;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Owner;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.behavior.PositionTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.NearestVisibleLivingEntities;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.schedule.Activity;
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
 * not: {@link HerdYoung} keeps it, and the young goes on when the adult comes back. Another adult
 * that it sees takes its place.
 *
 * <p>An animal between half and three quarters grown follows its parent only. It finds the parent
 * by sight in the box of {@link CalfDistance#search} and keeps it while it is in reach.
 *
 * <p>The adults come from the memory of the living entities near the animal, so there is no search
 * of its own. A run ends after 60 ticks, or when its walk ends. When the adult is too far away
 * then, the next run starts at once and plans a new path. A calf that finds no way waits {@value
 * #NO_WAY_COOLDOWN_TICKS} ticks between two runs.
 *
 * <p>It follows at its stroll, and at its run from {@value #CATCH_UP_BLOCKS} blocks away on.
 *
 * <p>The needs of the calf come first: it does not follow while it eats, drinks or rests, or walks
 * to food or water. And it waits where it is while its adult comes back to it over a fence or a
 * bank ({@link YoungGuard}).
 *
 * <p>Cost: a few compares per tick for each calf that walks to its adult. A calf that does not walk
 * has a few map look-ups per tick, and one with a family looks through that memory for its parent.
 * One with no adult in reach looks through it for an adult. An adult costs one division per tick.
 */
public final class CalfFollow extends FollowParent<Dinosaur> {
    /** The distance to the adult above which a calf gives up, and up to which a young takes one. */
    private static final int GIVE_UP_BLOCKS = 16;

    /** From this far away a calf runs to its adult, in blocks (a guess): half of the most. */
    private static final int CATCH_UP_BLOCKS = GIVE_UP_BLOCKS / 2;

    /** How far above or below itself a calf takes an adult. */
    private static final int SEARCH_HEIGHT_BLOCKS = 4;

    /** The wait between two runs of a calf that finds no way to its goal (start value). */
    private static final int NO_WAY_COOLDOWN_TICKS = 40;

    private final Owner owner;

    /** The parent of the last look, while the calf can still go to it. */
    private @Nullable Dinosaur lastParent;

    /** The adult of this run: a calf that is near enough to it on any side has arrived. */
    private ActReach.@Nullable Aim aim;

    /** Makes the follow rule of the core activity ({@link #CalfFollow(Owner)}). */
    public CalfFollow() {
        this(new Owner(Activity.CORE, Kind.FOLLOW));
    }

    /**
     * Makes the behaviour with its whole rule; it needs no setter.
     *
     * @param owner whose the walk and the look at the adult are
     */
    public CalfFollow(Owner owner) {
        this.owner = owner;
        parentPredicate(CalfFollow::isParentNear);
        closeEnoughDist(
                (calf, parent) -> CalfDistance.stop(parent.getBbWidth(), calf.getBbWidth()));
        startFollowingAfter(
                (calf, parent) -> CalfDistance.start(parent.getBbWidth(), calf.getBbWidth()));
        speedModifier((calf, parent) ->
                calf.paceModifier(calf.closerThan(parent, CATCH_UP_BLOCKS) ? Dinosaur.STROLL : 1));
        // Each run plans a path. Without the wait a calf behind a wall plans one every few ticks.
        cooldownFor(calf -> hasNoWay(calf) ? NO_WAY_COOLDOWN_TICKS : 0);
    }

    private static boolean hasNoWay(Dinosaur calf) {
        return BrainUtil.hasMemory(calf, MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE);
    }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, Dinosaur calf) {
        if (calf.isAdult()) {
            // A field must not hold an animal that is gone.
            this.lastParent = null;
            return false;
        }
        return isFreeToFollow(calf)
                // It also finds the adult, and keeps it when the calf is near to it.
                && super.checkExtraStartConditions(level, calf)
                && !isTooNear(calf, this.followingEntity)
                && !comesBackTo(calf, this.followingEntity);
    }

    /**
     * The library sets the price of water in a path to 0 for the run. A calf keeps its own price:
     * else it would swim to its parent where it can walk. The library sets the walk and the look.
     */
    @Override
    protected void start(Dinosaur calf) {
        this.owner.begin();
        WalkTarget walk = BrainUtil.getMemory(calf, MemoryModuleType.WALK_TARGET);
        PositionTracker look = BrainUtil.getMemory(calf, MemoryModuleType.LOOK_TARGET);
        float price = calf.getPathfindingMalus(PathType.WATER);
        super.start(calf);
        calf.noteWalk(this.owner, walk);
        calf.noteLook(this.owner, look);
        calf.setPathfindingMalus(PathType.WATER, price);
        LivingEntity adult = this.followingEntity;
        double stop = CalfDistance.stop(adult.getBbWidth(), calf.getBbWidth());
        this.aim =
                new ActReach.Aim(
                        adult.position(),
                        (young, feet) -> feet.closerThan(adult.position(), stop),
                        ActReach.ANY_SIDE);
        calf.aimWalkAt(this.aim);
    }

    /** The adult walks on, and so does the end of the walk. */
    @Override
    protected void tick(Dinosaur calf) {
        super.tick(calf);
        this.aim = this.aim.at(this.followingEntity.position());
        if (BrainUtil.getMemory(calf, MemoryModuleType.WALK_TARGET) == this.walkTarget) {
            calf.aimWalkAt(this.aim);
        }
    }

    /**
     * The library writes the price from before the run, which can be an old one by now. It ends the
     * very walk and the very look that it set, and no other.
     */
    @Override
    protected void stop(Dinosaur calf) {
        float price = calf.getPathfindingMalus(PathType.WATER);
        super.stop(calf);
        calf.setPathfindingMalus(PathType.WATER, price);
    }

    @Override
    protected boolean shouldKeepRunning(Dinosaur calf) {
        return super.shouldKeepRunning(calf)
                && !isTooNear(calf, this.followingEntity)
                // The library sees a dead adult, but not one that was taken out of the world.
                && this.followingEntity.isAlive()
                && isFreeToFollow(calf)
                && BrainUtil.hasMemory(calf, MemoryModuleType.WALK_TARGET)
                && isInReach(calf, this.followingEntity)
                && !comesBackTo(calf, this.followingEntity);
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
        HerdYoung.leaveAdult(calf);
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

    private static boolean isAtHeight(Dinosaur calf, LivingEntity adult) {
        return Math.abs(adult.getY() - calf.getY()) <= SEARCH_HEIGHT_BLOCKS;
    }

    /**
     * Whether an adult is on its way back to the calf ({@link YoungGuard}). If the calf went to the
     * adult too, both would walk to and fro along the fence between them: each step of the calf
     * gives the adult another goal, and so no run-up for its jump.
     */
    private static boolean comesBackTo(Dinosaur calf, LivingEntity adult) {
        return adult instanceof Dinosaur parent && ChaseWalk.follows(parent, calf);
    }

    private static boolean isFreeToFollow(Dinosaur calf) {
        return calf.isIdle() && !Rest.isDown(calf) && !isWalkingForNeed(calf);
    }

    /**
     * Whether the walk of the calf goes to food, a plant included, or to water. A stroll is no such
     * walk: the follow rule takes its place.
     */
    private static boolean isWalkingForNeed(Dinosaur calf) {
        if (NeedWalkNavigation.isOnNeedWalk(calf)) {
            return true;
        }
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
        double reach = CalfDistance.search(parent.getBbWidth(), calf.getBbWidth());
        return Math.abs(parent.getX() - calf.getX()) <= reach
                && Math.abs(parent.getZ() - calf.getZ()) <= reach;
    }

    private static boolean isTooNear(Dinosaur calf, LivingEntity parent) {
        return CalfDistance.tooNear(
                bodyOf(calf),
                bodyOf(parent),
                parent.getBbWidth(),
                calf.getBbWidth(),
                rollBlocks(calf));
    }

    /**
     * How far the calf goes on when its walk ends ({@link CurveStep.Limits#brakingWay}). For a calf
     * at rest the speed of its stroll counts: it starts only where it has the room to stop again,
     * so it does not start over and over beside its parent.
     */
    private static double rollBlocks(Dinosaur calf) {
        double stroll =
                GroundSpeed.groundSpeed(
                        calf.paceModifier(Dinosaur.STROLL),
                        calf.getAttributeValue(Attributes.MOVEMENT_SPEED));
        double speed = Math.max(stroll, calf.ownMoveControl().pose().speed());
        return calf.turnLimits().brakingWay(speed);
    }

    /** The body with its neck: under a parent on a ledge the head of a calf would be in it. */
    private static AABB bodyOf(LivingEntity animal) {
        return animal instanceof Dinosaur dinosaur
                ? dinosaur.bodyBoxInWorld()
                : animal.getBoundingBox();
    }
}
