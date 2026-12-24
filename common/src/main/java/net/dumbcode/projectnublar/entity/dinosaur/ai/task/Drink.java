package net.dumbcode.projectnublar.entity.dinosaur.ai.task;

import net.dumbcode.projectnublar.api.dinosaur.WaterMotion.Mode;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.WaterSpots;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.ReverseMove;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.declarative.MemoryCondition;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.api.core.behaviour.base.DelayedBehaviour;
import net.tslat.smartbrainlib.library.object.MemoryTest;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

import java.util.Set;
import java.util.function.Predicate;


public class Drink<E extends Dinosaur> extends DelayedBehaviour<E> {
    // The found water is not required: an animal that stands in water needs no search.
    private static final MemoryTest MEMORY_REQUIREMENTS = MemoryTest.builder(2)
            .usesMemory(MemoryModuleTypeInit.HAS_FOUND_WATER.get())
            .hasMemory(MemoryModuleTypeInit.IS_THIRSTY.get());

    /** Drinking reach, squared: 2.24 blocks from the animal's feet to the middle of the water block. */
    private static final double REACH_SQR = 5.0D;

    protected Predicate<? extends BlockState> targetPredicate = (blockState) -> true;
    protected Predicate<E> canTargetPredicate = (dinosaur) -> true;
    /** The block this drink is at. The sensor can change or clear the memory during the drink. */
    private @Nullable BlockPos drinkSpot;

    public Drink(int delayTicks) {
        super(delayTicks);
    }


    public Drink<E> targetPredicate(final Predicate<BlockState> predicate) {
        this.targetPredicate = predicate; return this;
    }
    public Drink<E> canTargetPredicate(final Predicate<E> predicate) {
        this.canTargetPredicate = predicate; return this;
    }

    @Override
    public Set<MemoryCondition<?, ?>> getMemoryRequirements() {
        return MEMORY_REQUIREMENTS;
    }

    /** Returns whether the animal can drink from the water block at {@code water} where it stands. */
    static boolean inReach(Dinosaur dinosaur, BlockPos water) {
        return dinosaur.distanceToSqr(Vec3.atCenterOf(water)) <= REACH_SQR;
    }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, E dinosaur) {
        this.drinkSpot = waterAround(dinosaur);
        if (this.drinkSpot == null) {
            this.drinkSpot =
                    WaterSpots.keepIfWater(dinosaur, MemoryModuleTypeInit.HAS_FOUND_WATER.get());
            if (this.drinkSpot == null || !inReach(dinosaur, this.drinkSpot)) {
                return false;
            }
        }

        return !BrainUtil.hasMemory(dinosaur, MemoryModuleTypeInit.IS_DRINKING.get());

    }

    /**
     * Returns the water in which a thirsty animal wades or swims: it drinks where it is. Null for
     * an animal on land and for one that is not thirsty ({@link DinoNeedsUtils#isThirsty}).
     */
    private static @Nullable BlockPos waterAround(Dinosaur dinosaur) {
        Mode mode = dinosaur.waterMode();
        if ((mode != Mode.WADE && mode != Mode.SWIM) || !DinoNeedsUtils.isThirsty(dinosaur)) {
            return null;
        }
        // As the water mode has it: the feet can be on a dry block, such as soul sand, with the
        // water above it.
        BlockPos feet = dinosaur.blockPosition();
        BlockPos water = WaterSpots.isWater(dinosaur.level(), feet) ? feet : feet.above();
        return WaterSpots.isWater(dinosaur.level(), water) ? water : null;
    }

    /**
     * Ends the drink at once when its spot is no longer water. This runs before each tick, the one
     * that fills the thirst bar included, so only water fills it.
     */
    @Override
    protected boolean shouldKeepRunning(E dinosaur) {
        return super.shouldKeepRunning(dinosaur)
                && this.drinkSpot != null
                && WaterSpots.isWater(dinosaur.level(), this.drinkSpot);
    }

    @Override
    protected void start(E dinosaur) {
        BrainUtil.setMemory(dinosaur, MemoryModuleTypeInit.IS_DRINKING.get(), true);
    }

    @Override
    protected void doDelayedAction(E dinosaur) {
        BrainUtil.clearMemory(dinosaur, MemoryModuleTypeInit.IS_DRINKING.get());
        DinoNeedsUtils.drink(dinosaur);
        // Only here: an animal whose drink stops before the bar is full is still thirsty.
        BrainUtil.clearMemory(dinosaur, MemoryModuleTypeInit.IS_THIRSTY.get());
    }

    @Override
    protected void stop(E entity) {
        BrainUtil.clearMemory(entity, MemoryModuleTypeInit.IS_DRINKING.get());
        BrainUtil.clearMemory(entity, MemoryModuleTypeInit.HAS_FOUND_WATER.get());
        // The walk to the water is over. Else the animal goes back to it after the reverse.
        BrainUtil.clearMemory(entity, MemoryModuleType.WALK_TARGET);
        ReverseMove.tryStart(entity, ReverseMove.Trigger.DEPARTURE, this.drinkSpot);
        this.drinkSpot = null;
    }
}
