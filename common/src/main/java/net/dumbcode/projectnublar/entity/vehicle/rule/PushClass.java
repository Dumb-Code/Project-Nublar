package net.dumbcode.projectnublar.entity.vehicle.rule;

import java.util.function.ToDoubleFunction;

/** How strongly an animal that walks against a parked vehicle moves it. */
public enum PushClass {
    /** It moves nothing. */
    NONE(hits -> 0.0),

    /** An animal of about the size of a cow: it shoves a little at a time. */
    MEDIUM(VehicleHandling.Hits::animalNudgeSpeed),

    /** An animal that stands like a wall: it pushes the vehicle out of its way. */
    HEAVY(VehicleHandling.Hits::animalPushSpeed);

    /** The width of a box in the game is a float: a cow of 0.9 blocks is a little below 0.9. */
    private static final double WIDTH_ROUNDING = 1.0E-4;

    private final ToDoubleFunction<VehicleHandling.Hits> speed;

    PushClass(ToDoubleFunction<VehicleHandling.Hits> speed) {
        this.speed = speed;
    }

    /**
     * From where on an animal counts, for all vehicles.
     *
     * @param fullResistance the knockback resistance of a heavy animal
     * @param nudgeMinWidth the box width of a medium animal, in blocks
     */
    public record Limits(double fullResistance, double nudgeMinWidth) {}

    /**
     * Returns the class of an animal against one vehicle. A truck is too heavy for some animals
     * that move a Jeep: only those in the truck tag push it.
     *
     * @param resistance the knockback resistance of the animal
     * @param boxWidth the width of its box, in blocks
     * @param inTruckTag whether its species is one that moves a parked truck
     * @param truck whether the vehicle is a truck
     * @param limits from where on an animal counts
     */
    public static PushClass of(
            double resistance, double boxWidth, boolean inTruckTag, boolean truck, Limits limits) {
        if (resistance >= limits.fullResistance() && (inTruckTag || !truck)) {
            return HEAVY;
        }
        return boxWidth >= limits.nudgeMinWidth() - WIDTH_ROUNDING ? MEDIUM : NONE;
    }

    /**
     * Returns the speed at which such an animal moves a vehicle, in blocks per second.
     *
     * @param hits the values of the vehicle
     */
    public double speed(VehicleHandling.Hits hits) {
        return speed.applyAsDouble(hits);
    }
}
