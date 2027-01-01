package net.dumbcode.projectnublar.entity.dinosaur.ai.task;

import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.SwimEffort;
import net.dumbcode.projectnublar.entity.dinosaur.ai.NeedWalkNavigation;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoAnimationUtils;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.declarative.MemoryCondition;
import net.tslat.smartbrainlib.api.core.behaviour.base.DelayedBehaviour;
import net.tslat.smartbrainlib.util.BrainUtil;

import java.util.Set;
import java.util.function.ToIntFunction;

/**
 * The animal sits down, then rests. It starts when the animal is tired, or when its sleep window has begun
 * ({@link #sleepsNow}, Task 42). In its sleep window it sleeps on until the window ends; outside it, it
 * gets up at full stamina. A starving or dehydrated animal gets up at once, in its window too, to
 * eat or drink; a tired one ({@link DinoNeedsUtils#isTired}) first rests until it is no longer
 * tired. An animal that is tired from a swim ({@link Dinosaur#isWaterTired}) counts as tired until it may swim again,
 * also a starving one: its food can lie behind the water. An animal that swims does not rest (F2.1).
 * An animal lies down only after it has stopped ({@link StillTicks}). Until then it begins no
 * stroll and no hunt ({@link #isDue}).
 *
 * <p>Whatever ends the rest, and however far the animal had lain down, it gets up for its whole time
 * ({@link net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.action.GettingUpFromRestBehaviour}). No rest starts
 * before that is over.
 *
 * @param <E> the dinosaur that rests
 */
public class Rest<E extends Dinosaur> extends DelayedBehaviour<E> {
    private final StillTicks stillTicks = new StillTicks();

    /**
     * Creates the behaviour.
     *
     * @param sitTicks gives the ticks in which an animal lies down before it rests, asked at each
     *     start
     */
    public Rest(ToIntFunction<E> sitTicks) {
        super(sitTicks);
    }

    /** Returns whether an animal is down: it sits down, rests or gets up. */
    public static boolean isDown(Dinosaur dinosaur) {
        return Rules.isDown(dinosaur.isSitting(), dinosaur.isResting(), dinosaur.isRising(),
                BrainUtil.hasMemory(dinosaur, MemoryModuleTypeInit.IS_RESTING.get()),
                BrainUtil.hasMemory(dinosaur, MemoryModuleTypeInit.GETTING_UP.get()));
    }

    /** {@link Rules#sleepsNow} for an animal: besides tiredness, the start test. */
    private static boolean sleepsNow(Dinosaur dinosaur) {
        long dayTime = dinosaur.level().getOverworldClockTime();
        return Rules.sleepsNow(dinosaur.getSpeciesData().inSleepWindow(dayTime),
                isRising(dinosaur), dinosaur.onGround() && !dinosaur.isInWater(),
                DinoNeedsUtils.isDehydratedOrStarving(dinosaur));
    }

    /** The animal gets up from a rest: the get-up state, or the getting-up memory (fix round 1, item 2). */
    private static boolean isRising(Dinosaur dinosaur) {
        return dinosaur.isRising() || BrainUtil.hasMemory(dinosaur, MemoryModuleTypeInit.GETTING_UP.get());
    }

    /**
     * Counts the ticks in a row in which the body of an animal did not move at all. It is a class
     * of its own, because no unit test can load a behaviour.
     */
    static final class StillTicks {
        /** An animal has stopped after so many of these ticks. */
        static final int STOPPED_TICKS = 3;

        private int ticks;
        private long lastTime;

        /**
         * Counts one tick and returns whether the animal has stopped. A tick with no call begins
         * the count again.
         *
         * @param now the game time
         * @param isStill whether the body did not move in the last tick
         */
        boolean hasStopped(long now, boolean isStill) {
            boolean goesOn = now == this.lastTime + 1;
            this.lastTime = now;
            if (!isStill) {
                this.ticks = 0;
            } else {
                this.ticks = goesOn ? this.ticks + 1 : 1;
            }
            return this.ticks >= STOPPED_TICKS;
        }
    }

    /** The plain logic of a rest. It is a class of its own, because no unit test can load a behaviour. */
    static final class Rules {
        private Rules() {
            throw new AssertionError("No instances");
        }

        /**
         * P13a item 1: an animal is down while it sits down, rests or gets up. The memories cover the ticks the
         * animation states do not: the rest sets its resting memory before the sit state shows, and sets the
         * getting-up memory one tick before the get-up behaviour starts.
         */
        static boolean isDown(boolean sitting, boolean resting, boolean rising, boolean restingMemory,
                boolean gettingUpMemory) {
            return sitting || resting || rising || restingMemory || gettingUpMemory;
        }

        /**
         * Task 42 (backlog F2.0 "Sleep windows"): the animal lies down because its sleep window has begun, tired or
         * not. The rest starts on this or on tiredness, and keeps the sleeper down until the window ends. No sleep
         * starts while the animal gets up, off dry ground, or with an empty hunger or thirst bar (it must eat or
         * drink; the rest also gets it up then, unless it is tired).
         *
         * @param inSleepWindow        the day time is in the species' sleep window
         * @param rising               the animal gets up from a rest ({@link Rest#isRising})
         * @param onDryGround          the animal stands on the ground and not in water
         * @param starvingOrDehydrated its hunger or thirst bar is at zero
         */
        static boolean sleepsNow(boolean inSleepWindow, boolean rising, boolean onDryGround,
                boolean starvingOrDehydrated) {
            return inSleepWindow && !rising && onDryGround && !starvingOrDehydrated;
        }
    }

    /** Only after the stop. The count comes first: an animal that stands lies down at once. */
    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, E dinosaur) {
        return this.stillTicks.hasStopped(level.getGameTime(), isStill(dinosaur))
                && !isRising(dinosaur)
                && isDue(dinosaur);
    }

    /** Whether the body did not move in the last tick and nothing is about to move it. */
    private static boolean isStill(Dinosaur dinosaur) {
        return dinosaur.getKnownSpeed().lengthSqr() == 0 && !dinosaur.isInMoveOperation()
                // It can look for its way before its first step.
                && !dinosaur.getNavigation().isInProgress()
                && !NeedWalkNavigation.isOnNeedWalk(dinosaur);
    }

    /**
     * Returns whether an animal wants to lie down, and does so as soon as it has stopped. No stroll
     * and no hunt begins then: with one walk after the other it would never stop.
     */
    public static boolean isDue(Dinosaur dinosaur) {
        // Nobody lies down in deep water. A rest that the water reaches ends in SwimEffort.
        if (SwimEffort.swims(dinosaur)) {
            return false;
        }
        boolean waterTired = dinosaur.isWaterTired();
        boolean tired = waterTired || BrainUtil.hasMemory(dinosaur, MemoryModuleTypeInit.IS_TIRED.get());
        if (BrainUtil.hasMemory(dinosaur, MemoryModuleTypeInit.IS_DEHYDRATED.get()) || BrainUtil.hasMemory(dinosaur, MemoryModuleTypeInit.IS_STARVING.get())){
            return waterTired || tired && BrainUtil.hasMemory(dinosaur, MemoryModuleTypeInit.IS_EXHAUSTED.get());
        }
        return (tired || sleepsNow(dinosaur))
                && !BrainUtil.hasMemory(dinosaur, MemoryModuleTypeInit.IS_RESTING.get());
    }

    @Override
    protected void tick(E dinosaur) {
        super.tick(dinosaur);

        // Hunger or thirst at zero gets the animal up, in its sleep window too (Task 42), so it goes to eat or drink.
        // Not while it is tired (F2.1): a starving hunter that ran its stamina empty would never get
        // stamina back. Nor while it may not swim: it would stand at the water and rest no more.
        if (DinoNeedsUtils.isDehydratedOrStarving(dinosaur) && !dinosaur.isWornOut()) {
            endRest(dinosaur);
        }
        // In its sleep window (backlog F2.0) the animal sleeps on; outside it, the rest ends once it is rested.
        if (!dinosaur.getSpeciesData().inSleepWindow(dinosaur.level().getOverworldClockTime())
                && DinoNeedsUtils.getCurrentStamina(dinosaur) >= DinoNeedsUtils.getMaxStamina(dinosaur)) {
            endRest(dinosaur);
        }
    }

    /** The behaviour stops in the next tick, and its stop gets the animal up. */
    private static void endRest(Dinosaur dinosaur) {
        BrainUtil.clearMemory(dinosaur, MemoryModuleTypeInit.IS_RESTING.get());
        dinosaur.ladderGates().mark();
    }

    @Override
    public Set<MemoryCondition<?, ?>> getMemoryRequirements() {
        // No tired memory needed: the sleep window starts a rest too (checkExtraStartConditions).
        return Set.of();
    }

    @Override
    protected void start(E dinosaur) {
        BrainUtil.setMemory(dinosaur, MemoryModuleTypeInit.IS_RESTING.get(), true);
        BrainUtil.setMemory(dinosaur, MemoryModuleTypeInit.IS_SITTING.get(), true);
        dinosaur.ladderGates().mark();
    }

    @Override
    protected void doDelayedAction(E entity) {
        super.doDelayedAction(entity);
        BrainUtil.clearMemory(entity, MemoryModuleTypeInit.IS_SITTING.get());
        DinoAnimationUtils.setAnimationState(entity,"sit",false);
        DinoAnimationUtils.setAnimationState(entity,"rest",true);
    }

    @Override
    protected boolean shouldKeepRunning(E entity) {
        return BrainUtil.hasMemory(entity, MemoryModuleTypeInit.IS_RESTING.get());
    }

    @Override
    protected boolean timedOut(long gameTime) {
        return false;
    }

    /**
     * Also for a rest that is cut because its activity was left: in the middle of the lie-down, and of the rest. Both
     * poses go, because the delayed action that changes the one into the other may not have come.
     */
    @Override
    protected void stop(E entity) {
        super.stop(entity);
        BrainUtil.clearMemory(entity, MemoryModuleTypeInit.IS_TIRED.get());
        BrainUtil.clearMemory(entity, MemoryModuleTypeInit.IS_SITTING.get());
        BrainUtil.clearMemory(entity, MemoryModuleTypeInit.IS_RESTING.get());
        DinoAnimationUtils.setAnimationState(entity, "sit", false);
        DinoAnimationUtils.setAnimationState(entity, "rest", false);
        BrainUtil.setMemory(entity, MemoryModuleTypeInit.GETTING_UP.get(), true);
        entity.ladderGates().mark();
    }
}
