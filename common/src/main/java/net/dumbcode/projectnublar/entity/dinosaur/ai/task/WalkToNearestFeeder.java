package net.dumbcode.projectnublar.entity.dinosaur.ai.task;

import net.dumbcode.projectnublar.entity.dinosaur.ActReach;
import net.dumbcode.projectnublar.entity.dinosaur.ActReach.Aim;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.FoodFinds;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Owner;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.entity.ai.behavior.declarative.MemoryCondition;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.api.core.behaviour.base.ExtendedBehaviour;
import net.tslat.smartbrainlib.library.object.MemoryTest;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.BiPredicate;

/**
 * A hungry animal walks to the feeder its sensor found while that is usable ({@link FoodFinds#isUsableFeeder}): open,
 * with food that the animal eats (meat for a meat-eater).
 * The walk target is set once per walk, to the block beside the feeder on the animal's side (a path to the feeder block
 * itself ends on its top), and the walk ends where the animal stands and can eat ({@link EatFromMeatFeeder#standsAt})
 * or, for a body that comes no nearer, at the end of its path. It also ends in eating reach when another animal holds
 * the body back ({@link #isHeldInReach}).
 * Before Task 41 every animal that had seen any feeder walked to it, the walk target was set again every tick, and the
 * walk ended 3 blocks out, where eating failed, so animals stood at the feeder and held their herd there.
 */
public class WalkToNearestFeeder<E extends Dinosaur> extends ExtendedBehaviour<E> {

    private static final MemoryTest MEMORY_REQUIREMENTS = MemoryTest.builder(3)
            .hasMemory(MemoryModuleTypeInit.IS_HUNGRY.get())
            .noMemory(MemoryModuleTypeInit.HUNTING.get())
            .hasMemory(MemoryModuleTypeInit.HAS_FOUND_FEEDER.get());

    /** An animal that is held back trembles by up to 0.1 blocks; one that walks leaves a spot of this radius. */
    static final double STILL_BLOCKS = 0.25;
    /** A walk is held back when the animal stays on one spot this long. */
    static final int STILL_TICKS = 20;

    protected BiPredicate<E, BlockPos> predicate = (entity, block) -> true;
    protected BiFunction<E, BlockPos, Float> speedMod =
            (owner, pos) -> owner.paceModifier(Dinosaur.STROLL);

    protected BlockPos target = null;
    /** The block this walk heads for, beside {@link #target}. */
    protected BlockPos spot = null;
    /** The feeder that it walked to last. */
    private @Nullable Aim aim;
    /** Where the animal was when it last left a spot, and how many ticks ago that was. */
    private Vec3 lastPlace = Vec3.ZERO;
    private int stillTicks;
    private final Owner owner;
    private final WalkTry walkTry;

    /**
     * Makes the walk to the feeder.
     *
     * @param owner whose the walk and the look at the feeder are
     */
    public WalkToNearestFeeder(Owner owner) {
        this.owner = owner;
        this.walkTry = new WalkTry(owner);
        // It runs for the whole walk and ends by shouldKeepRunning, however long the walk takes.
        noTimeout();
    }
    @Override
    public Set<MemoryCondition<?, ?>> getMemoryRequirements() {
        return MEMORY_REQUIREMENTS;
    }
    public WalkToNearestFeeder<E> predicate(final BiPredicate<E, BlockPos> predicate) {
        this.predicate = predicate;

        return this;
    }

    public WalkToNearestFeeder<E> speedMod(BiFunction<E, BlockPos, Float> speedModifier) {
        this.speedMod = speedModifier;

        return this;
    }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, E entity) {
        this.target = entity.foodFinds().usableFeeder(level, level.getGameTime());
        // No walk when it can eat there already.
        return this.target != null && !ActReach.canAct(entity, this.aimOfTarget())
                && this.walkTry.mayWalk(entity);
    }

    /** The aim of {@link #target}, made once for each feeder. */
    private Aim aimOfTarget() {
        if (this.aim == null || !BlockPos.containing(this.aim.place()).equals(this.target)) {
            this.aim = EatFromMeatFeeder.aimOf(this.target);
        }
        return this.aim;
    }

    @Override
    protected void start(E entity) {
        this.owner.begin();
        this.spot = standingSpot(this.target, entity);
        this.lastPlace = entity.position();
        this.stillTicks = 0;
        this.walkTry.walk(entity, this.target,
                new WalkTarget(this.spot, this.speedMod.apply(entity, this.target), 0), this.aim);
        entity.setLook(this.owner, new BlockPosTracker(this.target));
    }

    @Override
    protected void tick(E entity) {
        if (entity.position().closerThan(this.lastPlace, STILL_BLOCKS)) {
            this.stillTicks++;
        } else {
            this.lastPlace = entity.position();
            this.stillTicks = 0;
        }
    }

    /** Whether the animal no longer gets nearer, and it can eat from the feeder where it is. */
    private boolean isHeldInReach(E entity) {
        return this.stillTicks >= STILL_TICKS && ActReach.canAct(entity, this.aim);
    }

    /**
     * The walk goes on while the animal still wants food, the feeder is usable, the animal does not yet stand at it and
     * is not held back in reach of it, and the walk target is still this walk's. At the end of the path the walk target goes
     * ({@code MoveToWalkTarget}).
     */
    @Override
    protected boolean shouldKeepRunning(E entity) {
        ServerLevel level = (ServerLevel) entity.level();
        WalkTarget walkTarget = BrainUtil.getMemory(entity, MemoryModuleType.WALK_TARGET);
        return walkTarget != null && walkTarget.getTarget().currentBlockPosition().equals(this.spot)
                && DinoNeedsUtils.isHungry(entity)
                && entity.foodFinds().isUsableFeeder(level, this.target, level.getGameTime())
                && !EatFromMeatFeeder.standsAt(entity, this.aim)
                && !this.isHeldInReach(entity);
    }

    /**
     * In reach, the walk target goes, so the animal stops beside the feeder and eats. A walk cut short (another walk
     * took over, the path ended away from the feeder, or the animal is no longer hungry) forgets the feeder too, so a
     * new walk waits for the sensor's next scan instead of starting again on the next tick. A feeder to which there is
     * no way is no goal for a while ({@link WalkTry}).
     *
     * <p>Another walk stays, also one to the same block. A walk whose activity was left has ended
     * already, and the animal still knows its feeder.
     */
    @Override
    protected void stop(E entity) {
        this.walkTry.note(entity);
        if (this.owner.releasedAt() < 0) {
            entity.endWalk(this.owner);
            if (!ActReach.canAct(entity, this.aim)) {
                this.forgetFeeder(entity);
            }
        }
        this.target = null;
        this.spot = null;
    }

    private void forgetFeeder(E entity) {
        if (this.walkTry.hasFailed(entity, this.target)) {
            entity.failedGoals().addFeeder(this.target, entity.level().getGameTime());
        }
        entity.endLook(this.owner);
        BrainUtil.clearMemory(entity, MemoryModuleTypeInit.HAS_FOUND_FEEDER.get());
    }

    /** The block beside the feeder on the animal's side. */
    static BlockPos standingSpot(BlockPos feeder, Dinosaur dinosaur) {
        Direction side = Direction.getApproximateNearest(dinosaur.getX() - (feeder.getX() + 0.5D), 0D,
                dinosaur.getZ() - (feeder.getZ() + 0.5D));
        return feeder.relative(side);
    }

}
