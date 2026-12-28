package net.dumbcode.projectnublar.entity.dinosaur.ai.task;

import net.dumbcode.projectnublar.api.dinosaur.WaterMotion.Mode;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.WaterSpots;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.ActionClips;
import net.dumbcode.projectnublar.util.DinoAnimationUtils;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.InclusiveRange;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.entity.ai.behavior.declarative.MemoryCondition;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.api.core.behaviour.base.ExtendedBehaviour;
import net.tslat.smartbrainlib.library.object.MemoryTest;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

import java.util.Set;
import java.util.function.Predicate;

/**
 * A thirsty animal drinks from the water in its reach: it stands still for a moment, and then it
 * plays whole rounds of its drink clip until its thirst bar is full. Each round fills a part of the
 * bar at its end. A drink that something stops pays for the ticks that its clip played.
 *
 * <p>An animal that drank enough stays at the water for a while ({@link Dinosaur#linger}).
 */
public class Drink<E extends Dinosaur> extends ExtendedBehaviour<E> {
    // The found water is not required: an animal that stands in water needs no search.
    private static final MemoryTest MEMORY_REQUIREMENTS = MemoryTest.builder(2)
            .usesMemory(MemoryModuleTypeInit.HAS_FOUND_WATER.get())
            .hasMemory(MemoryModuleTypeInit.IS_THIRSTY.get());

    /** Drinking reach, squared: 2.24 blocks from the animal's feet to the middle of the water block. */
    private static final double REACH_SQR = 5.0D;

    /** The ticks of a round for a model with no drink clip. */
    private static final int TICKS_WITHOUT_CLIP = 100;

    protected Predicate<? extends BlockState> targetPredicate = (blockState) -> true;
    protected Predicate<E> canTargetPredicate = (dinosaur) -> true;
    /** The block this drink is at. The sensor can change or clear the memory during the drink. */
    private @Nullable BlockPos drinkSpot;
    private final DrinkRounds rounds = new DrinkRounds();
    /** The game time at which the clip starts if the animal stands still until then. */
    private long clipTime;
    /** The last round filled the bar, so the drink is over. */
    private boolean isFull;

    /** Makes the behaviour with no time limit: the drink ends with a round of its clip. */
    public Drink() {
        this.noTimeout();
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
        this.drinkSpot = DinoNeedsUtils.isThirsty(dinosaur) ? waterAround(dinosaur) : null;
        if (this.drinkSpot == null) {
            this.drinkSpot =
                    WaterSpots.keepIfWater(dinosaur, MemoryModuleTypeInit.HAS_FOUND_WATER.get());
            if (this.drinkSpot == null || !inReach(dinosaur, this.drinkSpot)) {
                return false;
            }
        }

        return !dinosaur.isInterrupted()
                && !BrainUtil.hasMemory(dinosaur, MemoryModuleTypeInit.IS_DRINKING.get());

    }

    /** Returns whether the clip may start: a body that glides needs its legs, but not in water. */
    private static boolean standsStill(Dinosaur dinosaur) {
        Mode mode = dinosaur.waterMode();
        return mode == Mode.WADE || mode == Mode.SWIM || dinosaur.stoodInLastTick();
    }

    /**
     * Returns the water in which an animal wades or swims: it drinks where it is. Null for an
     * animal on land.
     */
    private static @Nullable BlockPos waterAround(Dinosaur dinosaur) {
        Mode mode = dinosaur.waterMode();
        if (mode != Mode.WADE && mode != Mode.SWIM) {
            return null;
        }
        // As the water mode has it: the feet can be on a dry block, such as soul sand, with the
        // water above it.
        BlockPos feet = dinosaur.blockPosition();
        BlockPos water = WaterSpots.isWater(dinosaur.level(), feet) ? feet : feet.above();
        return WaterSpots.isWater(dinosaur.level(), water) ? water : null;
    }

    /**
     * Ends the drink at once when its spot is no longer water, when something took the animal away
     * from its water, when the bar is full, and when a hit or a startle takes the place of its
     * clip: the clip would start from its first frame again. This runs before each tick, the one
     * that fills the thirst bar included, so only water fills it.
     */
    @Override
    protected boolean shouldKeepRunning(E dinosaur) {
        return !this.isFull
                && this.drinkSpot != null
                && WaterSpots.isWater(dinosaur.level(), this.drinkSpot)
                && (inReach(dinosaur, this.drinkSpot) || waterAround(dinosaur) != null)
                && !dinosaur.isInterrupted();
    }

    /** From its arrival on the animal counts as one that drinks, so no mate moves it off. */
    @Override
    protected void start(E dinosaur) {
        this.isFull = false;
        this.clipTime = dinosaur.level().getGameTime() + MealRounds.SETTLE_TICKS;
        BrainUtil.setMemory(dinosaur, MemoryModuleTypeInit.IS_DRINKING.get(), true);
    }

    @Override
    protected void tick(E dinosaur) {
        long now = dinosaur.level().getGameTime();
        if (!dinosaur.isDrinking()) {
            if (!standsStill(dinosaur)) {
                this.clipTime = now + MealRounds.SETTLE_TICKS;
            } else if (now >= this.clipTime) {
                ActionClips.Round round = ActionClips.startDrink(dinosaur, TICKS_WITHOUT_CLIP);
                DinoAnimationUtils.setAnimationState(dinosaur, "drink", true);
                this.rounds.start(now, round.firstTicks(), round.clipTicks());
            }
        } else if (this.rounds.isRoundEnd(now)) {
            this.sip(dinosaur, now);
            this.isFull = DinoNeedsUtils.isThirstFull(dinosaur);
        }
    }

    /** Pays for the ticks that the clip played in the round that runs, and starts the next one. */
    private void sip(E dinosaur, long now) {
        float maxThirst = DinoNeedsUtils.getMaxThirst(dinosaur);
        double secondsToFull = dinosaur.getSpeciesData().stats().drinkSecondsToFull();
        float points = this.rounds.sip(now, maxThirst, secondsToFull);
        if (points > 0) {
            DinoNeedsUtils.sip(dinosaur, points);
            // Until F1.15 D10b removes the count: an animal that drinks does not die by its days.
            BrainUtil.setMemory(dinosaur, MemoryModuleTypeInit.DAYS_SINCE_LAST_DRANK.get(), 0);
        }
    }

    @Override
    protected void stop(E entity) {
        BrainUtil.clearMemory(entity, MemoryModuleTypeInit.IS_DRINKING.get());
        if (!entity.isDrinking()) {
            // It only stood still for a moment: no drink began, and its way to the water goes on.
            return;
        }
        long now = entity.level().getGameTime();
        if (this.isFull) {
            InclusiveRange<Integer> stay = entity.getSpeciesData().stats().stayAfterDrinkTicks();
            int ticks =
                    entity.getRandom()
                            .nextIntBetweenInclusive(stay.minInclusive(), stay.maxInclusive());
            entity.linger().stayFor(now, ticks);
        } else {
            this.sip(entity, now);
        }
        DinoAnimationUtils.setAnimationState(entity, "drink", false);
        entity.getEntityData().set(Dinosaur.ACTION_VARIANT, (byte) 0);
        this.forgetWater(entity);
    }

    /** Ends the walk to the water and the look at it. A look that another behaviour set stays. */
    private void forgetWater(E entity) {
        // The walk looks at the water that the sensor holds, which can be another block by now.
        BlockPos found = BrainUtil.getMemory(entity, MemoryModuleTypeInit.HAS_FOUND_WATER.get());
        if (BrainUtil.getMemory(entity, MemoryModuleType.LOOK_TARGET)
                        instanceof BlockPosTracker look
                && (look.currentBlockPosition().equals(this.drinkSpot)
                        || look.currentBlockPosition().equals(found))) {
            BrainUtil.clearMemory(entity, MemoryModuleType.LOOK_TARGET);
        }
        BrainUtil.clearMemory(entity, MemoryModuleTypeInit.HAS_FOUND_WATER.get());
        BrainUtil.clearMemory(entity, MemoryModuleType.WALK_TARGET);
    }
}
