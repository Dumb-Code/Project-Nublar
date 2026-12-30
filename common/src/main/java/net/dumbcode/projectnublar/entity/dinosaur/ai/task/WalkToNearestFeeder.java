package net.dumbcode.projectnublar.entity.dinosaur.ai.task;

import net.dumbcode.projectnublar.block.entity.DinosaurFeederBlockEntity;
import net.dumbcode.projectnublar.entity.dinosaur.ActReach;
import net.dumbcode.projectnublar.entity.dinosaur.ActReach.Aim;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.NeedWalkNavigation;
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
 * A hungry animal walks to the feeder its sensor found, if the feeder holds food it eats (meat for a meat-eater).
 * The walk target is set once per walk, to the block beside the feeder on the animal's side (a path to the feeder block
 * itself ends on its top), and the walk ends beside the feeder ({@link EatFromMeatFeeder#isBeside}) or, for a body that
 * comes no nearer, at the end of its path. It also ends in eating reach when another animal holds the body back
 * ({@link #isHeldInReach}). The animal then eats when it can do so from where it stands ({@link
 * ActReach#canAct}).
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
    protected BiFunction<E, BlockPos, Float> speedMod = (owner, pos) -> 1f;
    /** The walk's own close-enough distance: 0, so the walk goes on until the animal is beside the feeder. */
    protected BiFunction<E, BlockPos, Integer> closeEnoughDist = (entity, pos) -> 0;

    protected BlockPos target = null;
    /** The block this walk heads for, beside {@link #target}. */
    protected BlockPos spot = null;
    /** The feeder that it walked to last. */
    private @Nullable Aim aim;
    /**
     * TODO(W17, second half): remove. The walk is over where the animal stands: it only turns to
     * the feeder.
     */
    private boolean turnsOnly;
    /** Where the animal was when it last left a spot, and how many ticks ago that was. */
    private Vec3 lastPlace = Vec3.ZERO;
    private int stillTicks;
    private final WalkTry walkTry = new WalkTry();

    public WalkToNearestFeeder() {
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

    public WalkToNearestFeeder<E> closeEnoughWhen(final BiFunction<E, BlockPos, Integer> function) {
        this.closeEnoughDist = function;

        return this;
    }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, E entity) {
        this.target = BrainUtil.getMemory(entity, MemoryModuleTypeInit.HAS_FOUND_FEEDER.get());
        // No walk to a feeder without food this animal eats, and none when it can eat there
        // already.
        return this.target != null && level.getBlockEntity(this.target) instanceof DinosaurFeederBlockEntity feeder
                && feeder.holdsFoodFor(entity) && !ActReach.canAct(entity, this.aimOfTarget())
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
        this.spot = standingSpot(this.target, entity);
        this.lastPlace = entity.position();
        this.stillTicks = 0;
        this.turnsOnly = ActReach.needsTurnOnly(entity, this.aim);
        int closeEnough = this.turnsOnly
                ? this.spot.distManhattan(entity.blockPosition())
                : this.closeEnoughDist.apply(entity, this.target);
        this.walkTry.walk(entity, this.target,
                new WalkTarget(this.spot, this.speedMod.apply(entity, this.target), closeEnough));
        NeedWalkNavigation.name(entity, this.spot);
        BrainUtil.setMemory(entity, MemoryModuleType.LOOK_TARGET, new BlockPosTracker(this.target));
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
     * The walk goes on while the animal still wants food, is not yet beside the feeder and not held back in reach of
     * it, and the walk target is still this walk's. At the end of the path the walk target goes
     * ({@code MoveToWalkTarget}).
     */
    @Override
    protected boolean shouldKeepRunning(E entity) {
        WalkTarget walkTarget = BrainUtil.getMemory(entity, MemoryModuleType.WALK_TARGET);
        return walkTarget != null && walkTarget.getTarget().currentBlockPosition().equals(this.spot)
                && DinoNeedsUtils.isHungry(entity) && !EatFromMeatFeeder.isBeside(entity, this.aim)
                && !this.isHeldInReach(entity)
                // Something pushed it out of reach before it faced the feeder.
                && (!this.turnsOnly || ActReach.needsTurnOnly(entity, this.aim));
    }

    /**
     * In reach, the walk target goes, so the animal stops beside the feeder and eats. A walk cut short (another walk
     * took over, the path ended away from the feeder, or the animal is no longer hungry) forgets the feeder too, so a
     * new walk waits for the sensor's next scan instead of starting again on the next tick. A feeder to which there is
     * no way is no goal for a while ({@link WalkTry}). One that the animal has beside it stays: it
     * turns there first.
     */
    @Override
    protected void stop(E entity) {
        this.walkTry.note(entity);
        WalkTarget walkTarget = BrainUtil.getMemory(entity, MemoryModuleType.WALK_TARGET);
        if (walkTarget != null && walkTarget.getTarget().currentBlockPosition().equals(this.spot)) {
            BrainUtil.clearMemory(entity, MemoryModuleType.WALK_TARGET);
        }
        if (!ActReach.canAct(entity, this.aim) && !ActReach.needsTurnOnly(entity, this.aim)) {
            if (this.walkTry.hasFailed(entity, this.target)) {
                entity.failedGoals().addFeeder(this.target, entity.level().getGameTime());
            }
            NeedLook.end(entity, this.target);
            BrainUtil.clearMemory(entity, MemoryModuleTypeInit.HAS_FOUND_FEEDER.get());
        }
        this.target = null;
        this.spot = null;
    }

    /** The block beside the feeder on the animal's side. */
    static BlockPos standingSpot(BlockPos feeder, Dinosaur dinosaur) {
        Direction side = Direction.getApproximateNearest(dinosaur.getX() - (feeder.getX() + 0.5D), 0D,
                dinosaur.getZ() - (feeder.getZ() + 0.5D));
        return feeder.relative(side);
    }

}
