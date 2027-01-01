package net.dumbcode.projectnublar.entity.dinosaur.ai.task;

import net.dumbcode.projectnublar.api.dinosaur.DinoActivity;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.SwimEffort;
import net.dumbcode.projectnublar.entity.dinosaur.ai.NeedWalkNavigation;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoAnimationUtils;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.declarative.MemoryCondition;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.api.core.behaviour.base.DelayedBehaviour;
import net.tslat.smartbrainlib.library.object.MemoryTest;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

import java.util.Set;
import java.util.function.ToIntFunction;

/**
 * The animal sits down, then rests. It is the one behaviour of the rest rung, whose gate decides who rests
 * ({@link #isRestTime}, {@code LadderGates}): an animal that is worn out, and one with no urgent need that is tired or
 * whose sleep window has begun. It lies down only after it has stopped ({@link StillTicks}).
 *
 * <p>In its sleep window the animal sleeps on until the window ends; outside it, it gets up at full stamina. With an
 * urgent need it gets up as soon as it is no longer worn out, in its window too: its gate closes then. An animal that
 * is tired from a swim ({@link Dinosaur#isWaterTired}) counts as worn out until it may swim again, also a starving one:
 * its food can lie behind the water. An animal that swims does not rest (F2.1).
 *
 * <p>Whatever ends the rest, and however far the animal had lain down, it gets up for its whole time
 * ({@link net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.action.GettingUpFromRestBehaviour}). No rest starts
 * before that is over. One that is cut short leaves the animal tired.
 *
 * @param <E> the dinosaur that rests
 */
public class Rest<E extends Dinosaur> extends DelayedBehaviour<E> {
    private static final MemoryTest MEMORY_REQUIREMENTS = MemoryTest.builder(2)
            .hasMemory(MemoryModuleTypeInit.REST_DUE.get())
            .noMemory(MemoryModuleTypeInit.IS_RESTING.get());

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

    /**
     * Returns whether an animal rests now: the rule of the rest gate. Nobody lies down in deep water, and a rest that
     * the water reaches ends in {@link SwimEffort}. No rest starts while the animal gets up from the last one.
     *
     * @param dinosaur      the animal, on the server
     * @param hasUrgentNeed whether its hunger or its thirst is urgent, or the bar empty
     */
    public static boolean isRestTime(Dinosaur dinosaur, boolean hasUrgentNeed) {
        return !SwimEffort.swims(dinosaur)
                && !isRising(dinosaur)
                && Rules.isRestTime(dinosaur.isWornOut(), hasUrgentNeed, wantsRest(dinosaur));
    }

    /**
     * Whether an animal with no urgent need wants to rest: it is tired, it rests already, or its sleep time has come.
     * A rest that runs ends by itself ({@link #tick}), also one that began in a sleep window which is over.
     */
    private static boolean wantsRest(Dinosaur dinosaur) {
        return BrainUtil.hasMemory(dinosaur, MemoryModuleTypeInit.IS_TIRED.get())
                || dinosaur.activity() == DinoActivity.REST
                        && BrainUtil.hasMemory(dinosaur, MemoryModuleTypeInit.IS_RESTING.get())
                || Rules.sleepsNow(isSleepTime(dinosaur), dinosaur.onGround() && !dinosaur.isInWater(),
                        dinosaur.foodFinds().waitsForFirstCarcassSearch());
    }

    /** Returns whether the day time is in the sleep window of an animal. */
    public static boolean isSleepTime(Dinosaur dinosaur) {
        return dinosaur.getSpeciesData().inSleepWindow(dinosaur.level().getOverworldClockTime());
    }

    /** The animal gets up from a rest: the get-up state, or the getting-up memory (fix round 1, item 2). */
    private static boolean isRising(Dinosaur dinosaur) {
        return dinosaur.isRising() || BrainUtil.hasMemory(dinosaur, MemoryModuleTypeInit.GETTING_UP.get());
    }

    /**
     * Measures how long the body of an animal has not moved at all. It goes by the game time, so a brain that does not
     * run in every tick counts as well as one that does. It is a class of its own, because no unit test can load a
     * behaviour.
     */
    static final class StillTicks {
        /** An animal has stopped after so many ticks of game time. */
        static final int STOPPED_TICKS = 3;

        /** Where the animal stands still; null after a move. */
        private @Nullable Vec3 place;

        private long stillSince;

        /**
         * Returns whether the animal has stopped.
         *
         * @param now      the game time
         * @param placeNow where the animal is
         * @param isStill  whether the body did not move in the last tick
         */
        boolean hasStopped(long now, Vec3 placeNow, boolean isStill) {
            if (!isStill) {
                this.place = null;
                return false;
            }
            // Elsewhere: it has moved since the last call, and nobody saw that.
            if (!placeNow.equals(this.place)) {
                this.place = placeNow;
                this.stillSince = now - 1;
            }
            return now - this.stillSince >= STOPPED_TICKS;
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
         * The rule of the rest gate for an animal on land that does not get up. A need that is urgent comes before
         * each rest but that of an animal which is worn out now: the memory that it was tired does not count then.
         *
         * @param isWornOut     its stamina is below the line now, or it is tired from a swim
         * @param hasUrgentNeed its hunger or its thirst is urgent, or the bar empty
         * @param wantsRest     it is tired, rests already, or its sleep time has come
         */
        static boolean isRestTime(boolean isWornOut, boolean hasUrgentNeed, boolean wantsRest) {
            return isWornOut || !hasUrgentNeed && wantsRest;
        }

        /**
         * Task 42 (backlog F2.0 "Sleep windows"): the animal lies down because its sleep window has begun, tired or
         * not. No sleep starts off dry ground, or before the first search for food of a hungry meat eater.
         *
         * @param isSleepTime    the day time is in its sleep window
         * @param isOnDryGround  the animal stands on the ground and not in water
         * @param waitsForSearch its first search for a carcass is still to come
         */
        static boolean sleepsNow(boolean isSleepTime, boolean isOnDryGround, boolean waitsForSearch) {
            return isSleepTime && isOnDryGround && !waitsForSearch;
        }

        /**
         * Whether a rest ends by itself: in its sleep window the animal sleeps on; outside it, the rest ends once it is
         * rested.
         */
        static boolean isRested(boolean isSleepTime, float stamina, float maxStamina) {
            return !isSleepTime && stamina >= maxStamina;
        }

        /**
         * Whether the end of a rest takes the tired memory away. A rest that is cut short, whatever cuts it, leaves an
         * animal tired that is below the line still.
         *
         * @param isTiredNow its stamina is below the tired line
         */
        static boolean endsTiredness(boolean isTiredNow) {
            return !isTiredNow;
        }
    }

    /** Only after the stop. The count comes first: an animal that stands lies down at once. */
    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, E dinosaur) {
        return this.stillTicks.hasStopped(level.getGameTime(), dinosaur.position(), isStill(dinosaur))
                && !isRising(dinosaur);
    }

    /** Whether the body did not move in the last tick and nothing is about to move it. */
    private static boolean isStill(Dinosaur dinosaur) {
        return dinosaur.getKnownSpeed().lengthSqr() == 0 && !dinosaur.isInMoveOperation()
                // It can look for its way before its first step.
                && !dinosaur.getNavigation().isInProgress()
                && !NeedWalkNavigation.isOnNeedWalk(dinosaur);
    }

    @Override
    protected void tick(E dinosaur) {
        super.tick(dinosaur);
        if (Rules.isRested(isSleepTime(dinosaur), DinoNeedsUtils.getCurrentStamina(dinosaur),
                DinoNeedsUtils.getMaxStamina(dinosaur))) {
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
        return MEMORY_REQUIREMENTS;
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
     * poses go, because the delayed action that changes the one into the other may not have come. An animal whose
     * stamina is still below the line stays tired.
     */
    @Override
    protected void stop(E entity) {
        super.stop(entity);
        if (Rules.endsTiredness(DinoNeedsUtils.isTired(entity))) {
            BrainUtil.clearMemory(entity, MemoryModuleTypeInit.IS_TIRED.get());
        }
        BrainUtil.clearMemory(entity, MemoryModuleTypeInit.IS_SITTING.get());
        BrainUtil.clearMemory(entity, MemoryModuleTypeInit.IS_RESTING.get());
        DinoAnimationUtils.setAnimationState(entity, "sit", false);
        DinoAnimationUtils.setAnimationState(entity, "rest", false);
        BrainUtil.setMemory(entity, MemoryModuleTypeInit.GETTING_UP.get(), true);
        entity.ladderGates().mark();
    }
}
