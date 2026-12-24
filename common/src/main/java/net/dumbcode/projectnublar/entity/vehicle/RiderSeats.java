package net.dumbcode.projectnublar.entity.vehicle;

import net.dumbcode.projectnublar.entity.vehicle.rule.GroundPose;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Where a rider is while his vehicle stands on a slope, leans over an edge or flies. He goes along
 * with the body, so that his view, his aim and his hit box are in the car and not above it.
 *
 * <p>A rider always stands upright for the game, and only his picture tilts. His eyes are what
 * counts, so they are put where they are in the tilted car, and the rest of him hangs below them.
 *
 * <p>A client takes the body as it draws it ({@link VehicleClientHooks}). The server has no
 * picture: it takes the ground under the wheels or the tilt of the flight.
 */
public final class RiderSeats {
    /** The eyes of a sitting player are this far above the cushion, in blocks. */
    private static final double EYE = 1.02;

    /** A parked vehicle looks at its ground once in this many ticks: somebody can dig there. */
    private static final int GROUND_CHECK_TICKS = 20;

    /** Says where the body of a vehicle has a point now. */
    @FunctionalInterface
    public interface Body {
        /** A body that never tilts: that of a vehicle on level ground. */
        Body LEVEL = (vehicle, forward, left, up) -> inWorld(forward, left, up, vehicle.getYRot());

        /**
         * Returns the point as seen from the vehicle's place, along the axes of the world.
         *
         * @param vehicle the vehicle
         * @param forward blocks ahead of its place, on level ground
         * @param left blocks to the left of it
         * @param up blocks above it
         */
        Vec3 point(VehicleEntity vehicle, double forward, double left, double up);
    }

    private RiderSeats() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns the seat on which a rider is shown. A client can know a rider some moments before it
     * knows his seat. Until then he sits on the first free one, which is where {@link
     * VehicleSeats#board} puts him, and not in the lap of the driver.
     *
     * @param vehicle the vehicle
     * @param rider one of its riders
     */
    public static int seatOf(VehicleEntity vehicle, Entity rider) {
        int known = vehicle.seatOf(rider);
        return Math.max(0, known == SavedSeats.NONE ? vehicle.firstFreeSeat() : known);
    }

    /**
     * Returns the top of the cushion under a rider, seen from the vehicle's place: straight below
     * his eyes.
     *
     * @param vehicle the vehicle
     * @param rider one of its riders
     * @param body the body of the vehicle on this side
     */
    static Vec3 cushion(VehicleEntity vehicle, Entity rider, Body body) {
        int seat = seatOf(vehicle, rider);
        VehicleSpec.Point place = vehicle.spec().seats().get(seat);
        double up = vehicle.spec().seatUp(seat, vehicle.variation());
        return body.point(vehicle, place.forward(), place.left(), up + EYE).subtract(0.0, EYE, 0.0);
    }

    /** Turns a point in the frame of a vehicle into one along the axes of the world. */
    static Vec3 inWorld(double forward, double left, double up, float yawDegrees) {
        return new Vec3(
                VehicleSpec.offsetX(forward, left, yawDegrees),
                up,
                VehicleSpec.offsetZ(forward, left, yawDegrees));
    }

    /**
     * The body of one vehicle on the server. It reads the ground only while the vehicle moves, and
     * only when somebody asks, so a vehicle with no rider costs nothing.
     */
    static final class OnServer implements Body {
        private @Nullable GroundPose ground;
        private double seenX;
        private double seenY;
        private double seenZ;
        private float seenYaw;
        private int seenTick;

        @Override
        public Vec3 point(VehicleEntity vehicle, double forward, double left, double up) {
            double[] forwards = vehicle.spec().wheelForward();
            double pivot = (forwards[0] + forwards[forwards.length - 1]) / 2.0;
            if (VehicleDrive.isInTheAir(vehicle)) {
                Tilt tilt = new Tilt(-vehicle.getXRot(), vehicle.roll(), 0.0, pivot);
                return tilt.move(forward, left, up, vehicle.getYRot());
            }
            GroundPose pose = look(vehicle);
            Tilt tilt =
                    new Tilt(pose.pitchDegrees(), pose.rollDegrees(), pose.chassisHeight(), pivot);
            return tilt.move(forward, left, up, vehicle.getYRot());
        }

        private GroundPose look(VehicleEntity vehicle) {
            boolean first = ground == null;
            if (first) {
                ground = new GroundPose(vehicle.spec().wheelCount());
            }
            if (first || hasMoved(vehicle) || vehicle.tickCount - seenTick >= GROUND_CHECK_TICKS) {
                VehicleTerrain.groundPose(vehicle, ground);
                seenX = vehicle.getX();
                seenY = vehicle.getY();
                seenZ = vehicle.getZ();
                seenYaw = vehicle.getYRot();
                seenTick = vehicle.tickCount;
            }
            return ground;
        }

        private boolean hasMoved(VehicleEntity vehicle) {
            return vehicle.getX() != seenX
                    || vehicle.getY() != seenY
                    || vehicle.getZ() != seenZ
                    || vehicle.getYRot() != seenYaw;
        }
    }

    /**
     * How a body lies, as {@link GroundPose} counts it: it turns about the middle of its axles,
     * first by the roll and then by the pitch.
     *
     * @param pitch in degrees; above 0 the nose is up
     * @param roll in degrees; above 0 the right side is up
     * @param height the body above the vehicle's place, in blocks
     * @param pivot the middle of the axles, in blocks ahead of the vehicle's place
     */
    record Tilt(double pitch, double roll, double height, double pivot) {
        /**
         * Returns where a point goes, seen from the vehicle's place along the axes of the world.
         */
        Vec3 move(double forward, double left, double up, float yawDegrees) {
            double sinPitch = Math.sin(Math.toRadians(pitch));
            double cosPitch = Math.cos(Math.toRadians(pitch));
            double sinRoll = Math.sin(Math.toRadians(roll));
            double cosRoll = Math.cos(Math.toRadians(roll));

            double aside = left * cosRoll + up * sinRoll;
            double above = up * cosRoll - left * sinRoll;
            double ahead = forward - pivot;
            return inWorld(
                    pivot + ahead * cosPitch - above * sinPitch,
                    aside,
                    height + ahead * sinPitch + above * cosPitch,
                    yawDegrees);
        }
    }
}
