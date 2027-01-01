package net.dumbcode.projectnublar.entity.dinosaur.behaviour;

import java.util.function.ToIntFunction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.tslat.smartbrainlib.api.core.behaviour.base.DelayedBehaviour;

/**
 * An act that comes a number of ticks after its start, such as the end of a roar. It happens once
 * for each start: in the first brain tick at or after its time. SmartBrainLib's own {@link
 * DelayedBehaviour} drops the act when the brain does not run in that very tick, as in an animal
 * far from every player.
 *
 * <p>A behaviour that stops before its time does not act. With a delay of 0 the act is a part of
 * the start. For the game thread only.
 *
 * @param <E> the animal
 */
public abstract class DelayedOnce<E extends LivingEntity> extends DelayedBehaviour<E> {
    private boolean hasActed;

    /**
     * Creates the behaviour with the same delay at each start.
     *
     * @param delayTicks the ticks from the start to the act
     */
    protected DelayedOnce(int delayTicks) {
        super(delayTicks);
    }

    /**
     * Creates the behaviour with a delay that it asks for at each start.
     *
     * @param delayTicks gives the ticks from the start to the act
     */
    protected DelayedOnce(ToIntFunction<E> delayTicks) {
        super(delayTicks);
    }

    /** Does the act: in the first tick at or after its time, once for each start. */
    protected abstract void actOnce(E entity);

    /** Returns whether the act of the last start has happened. */
    protected final boolean hasActed() {
        return this.hasActed;
    }

    /**
     * Goes on until the act has happened.
     *
     * @implSpec A subclass with a test of its own returns {@code super.shouldKeepRunning(entity)}
     *     and that test. It has no side effect: a group asks twice in a tick.
     */
    @Override
    protected boolean shouldKeepRunning(E entity) {
        return !this.hasActed;
    }

    @Override
    protected final void start(ServerLevel level, E entity, long gameTime) {
        this.hasActed = false;
        super.start(level, entity, gameTime);
    }

    /** SmartBrainLib calls this in each tick from the time of the act on. */
    @Override
    protected final void doDelayedAction(E entity) {
        if (!this.hasActed) {
            this.hasActed = true;
            this.actOnce(entity);
        }
    }
}
