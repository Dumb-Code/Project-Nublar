package net.dumbcode.projectnublar.client.renderer.detail;

import java.util.Objects;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;

/**
 * Where an animal is drawn that rides along on a vehicle, and how it moves its legs there. The game
 * has the animal some ticks behind the vehicle, and takes the way of the vehicle for a walk. The
 * vehicles' client set-up sets the one {@link Carrier}, so the renderers and the clips of the
 * animals name no vehicle class. Before that, and for each animal that nothing carries, all stays
 * as the game has it.
 *
 * <p>Client thread only. A question makes no object.
 */
public final class CarriedAnimals {
    private static Carrier carrier = new Carrier() {};

    private CarriedAnimals() {
        throw new AssertionError("No instances");
    }

    /** Knows which animals ride along. Each method leaves every other animal as it is. */
    public interface Carrier {
        /** See {@link CarriedAnimals#draw}. */
        default void draw(LivingEntity animal, LivingEntityRenderState state, float partialTick) {}

        /** See {@link CarriedAnimals#isCarried}. */
        default boolean isCarried(LivingEntity animal) {
            return false;
        }

        /** See {@link CarriedAnimals#ownStep}. */
        default double ownStep(LivingEntity animal, Direction.Axis axis) {
            return wayOf(animal, axis);
        }
    }

    /**
     * Sets who knows the animals that ride along.
     *
     * @param newCarrier answers on the client thread
     */
    public static void setCarrier(Carrier newCarrier) {
        carrier = Objects.requireNonNull(newCarrier, "newCarrier");
    }

    /**
     * Puts the picture of an animal onto the vehicle on which it rides, with legs that move only by
     * its own steps there. Call it when the rest of its state is filled and before the game looks
     * for the ground under its shadow.
     *
     * @param animal the animal
     * @param state its render state
     * @param partialTick the part of the running tick, 0 to 1
     */
    public static void draw(LivingEntity animal, LivingEntityRenderState state, float partialTick) {
        carrier.draw(animal, state, partialTick);
    }

    /**
     * Returns whether an animal is drawn on a vehicle, or on its way down from it. The vehicle sets
     * the yaw of its body then.
     */
    public static boolean isCarried(LivingEntity animal) {
        return carrier.isCarried(animal);
    }

    /**
     * Returns how far an animal went by itself in this tick, in blocks: without the way of the
     * vehicle that carries it.
     *
     * @param animal the animal, which has moved in this tick already
     * @param axis the axis of the world
     */
    public static double ownStep(LivingEntity animal, Direction.Axis axis) {
        return carrier.ownStep(animal, axis);
    }

    /** Returns how far an animal went in this tick along an axis of the world, by whatever. */
    public static double wayOf(LivingEntity animal, Direction.Axis axis) {
        return axis.choose(
                animal.getX() - animal.xo, animal.getY() - animal.yo, animal.getZ() - animal.zo);
    }
}
