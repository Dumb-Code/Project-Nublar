package net.dumbcode.projectnublar.client.vehicle;

import net.dumbcode.projectnublar.entity.vehicle.GroundKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleLashing;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarModel;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarState;
import net.dumbcode.projectnublar.entity.vehicle.rule.VehicleHandling;
import net.minecraft.SharedConstants;
import net.minecraft.util.Mth;

/**
 * How far the wheels of one vehicle have turned, and how far its front wheels steer. The car of the
 * local driver shows his own car state. Every other car shows the way that it moved and the state
 * bits that its driver sends. Client thread only.
 */
public final class WheelSpin {
    private static final double FULL_TURN = 2.0 * Math.PI;

    /**
     * No wheel turns by a longer way than this in one tick, in blocks: a little more than the
     * fastest car. A teleport and a car state that starts anew are longer.
     */
    private static final double MAX_WAY = 2.5;

    /** The angles in radians, now and one tick ago. */
    private double front;

    private double oldFront;
    private double rear;
    private double oldRear;
    private double steer;
    private double oldSteer;

    /** The place of the steering wheel, −1 (full right) to +1 (full left). */
    private double lock;

    private double oldLock;

    /** Whether the last tick read a car state, and what its two ways were then. */
    private boolean following;

    private double seenWay;
    private double seenRearWay;

    /**
     * Runs at the end of each client tick of the vehicle.
     *
     * @param vehicle the vehicle
     * @param ground the ground under it
     */
    void tick(VehicleEntity vehicle, GroundKind ground) {
        if (vehicle.isLocalInstanceAuthoritative()) {
            follow(vehicle.car(), vehicle.spec());
        } else {
            VehicleHandling handling = vehicle.kind().handling();
            watch(
                    vehicle.flags(),
                    wayForward(vehicle),
                    handling.steering(),
                    ground.on(handling.ground()).grip(),
                    vehicle.spec());
        }
    }

    /**
     * Returns the way of the last tick along the nose, in blocks; below 0 in reverse. A vehicle on
     * the deck of another one does not drive: its wheels stand still.
     */
    static double wayForward(VehicleEntity vehicle) {
        return VehicleLashing.isLashed(vehicle) ? 0.0 : wayAlongTheNose(vehicle);
    }

    /** Returns the same for a vehicle that stands on no other one. */
    static double wayAlongTheNose(VehicleEntity vehicle) {
        return VehicleSpec.forwardOf(
                vehicle.getX() - vehicle.xo, vehicle.getZ() - vehicle.zo, vehicle.getYRot());
    }

    /**
     * Shows one tick of the car that the local player drives.
     *
     * @param car his car state after the tick
     * @param spec the measures of his vehicle
     */
    void follow(CarState car, VehicleSpec spec) {
        keepOldAngles();
        // The front way rolls on in a hard brake, but the brake holds every wheel then.
        if (following && !car.hardBrake) {
            roll(car.wheelTravel - seenWay, car.rearWheelTravel - seenRearWay, spec.wheelRadius());
        }
        following = true;
        seenWay = car.wheelTravel;
        seenRearWay = car.rearWheelTravel;
        lock = car.lock;
        steer = car.steer;
    }

    /**
     * Shows one tick of a car that somebody else drives, or nobody.
     *
     * @param flags its state bits, {@link VehicleEntity#flags()}
     * @param way the way that it moved along its nose, in blocks
     * @param steering how its wheels steer
     * @param groundGrip the grip factor of the ground: on ice the wheels turn less
     * @param spec its measures
     */
    void watch(
            int flags,
            double way,
            VehicleHandling.Steering steering,
            double groundGrip,
            VehicleSpec spec) {
        keepOldAngles();
        following = false;
        if ((flags & CarModel.HARD_BRAKE) == 0) {
            roll(way, rearWay(flags, way), spec.wheelRadius());
        }

        int left = (flags & CarModel.STEER_LEFT) != 0 ? 1 : 0;
        int right = (flags & CarModel.STEER_RIGHT) != 0 ? 1 : 0;
        lock = CarModel.nextLock(lock, left - right, steering);
        double speed = way * SharedConstants.TICKS_PER_SECOND;
        double grip = steering.grip() * groundGrip;
        steer = lock * CarModel.largestWheelAngle(steering, grip, spec.wheelbase(), speed);
    }

    private static double rearWay(int flags, double way) {
        if ((flags & CarModel.BURNOUT) != 0) {
            return CarModel.BURNOUT_SPIN;
        }
        return (flags & CarModel.WHEELS_LOCKED) != 0 ? 0.0 : way;
    }

    /** The angles stay inside one full turn, so a float holds them well after a long drive. */
    private void keepOldAngles() {
        front = Mth.positiveModulo(front, FULL_TURN);
        rear = Mth.positiveModulo(rear, FULL_TURN);
        oldFront = front;
        oldRear = rear;
        oldSteer = steer;
        oldLock = lock;
    }

    private void roll(double way, double rearWay, double radius) {
        front += Math.clamp(way, -MAX_WAY, MAX_WAY) / radius;
        rear += Math.clamp(rearWay, -MAX_WAY, MAX_WAY) / radius;
    }

    /**
     * Returns how far the front wheels have turned, in radians; it grows while the car drives
     * forward.
     *
     * @param partialTick the part of the running tick, 0 to 1
     */
    float front(float partialTick) {
        return (float) Mth.lerp(partialTick, oldFront, front);
    }

    /** Returns how far the rear wheels have turned, as {@link #front} does for the front ones. */
    float rear(float partialTick) {
        return (float) Mth.lerp(partialTick, oldRear, rear);
    }

    /**
     * Returns the angle of the front wheels in radians; above 0 they point to the left.
     *
     * @param partialTick the part of the running tick, 0 to 1
     */
    float steer(float partialTick) {
        return (float) Mth.lerp(partialTick, oldSteer, steer);
    }

    /**
     * Returns the place of the steering wheel, −1 (full right) to +1 (full left).
     *
     * @param partialTick the part of the running tick, 0 to 1
     */
    float lock(float partialTick) {
        return (float) Mth.lerp(partialTick, oldLock, lock);
    }
}
