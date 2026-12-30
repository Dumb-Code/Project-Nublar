package net.dumbcode.projectnublar.entity.vehicle;

import net.dumbcode.projectnublar.entity.vehicle.rule.GroundPose;
import net.dumbcode.projectnublar.entity.vehicle.rule.WinchRule;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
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

    /**
     * Eyes stay this far inside the side of the vehicle. The game hurts a player with a block
     * within 0.24 of his eyes, and a wall can stand right at that side.
     */
    private static final double SIDE_ROOM = 0.3;

    /**
     * In the air, eyes stay at least this far above the place of the vehicle: no block is there. A
     * truck that comes down nose first has its seats so far ahead that they go below its place.
     */
    private static final double LOWEST_IN_THE_AIR = 0.3;

    /** Under a ceiling, eyes stay this far below the top of the vehicle. */
    private static final double TOP_ROOM = 0.1;

    /** A tilt lifts eyes over the top of the vehicle by less than this, in blocks. */
    private static final double CEILING_REACH = 1.5;

    /** The game hurts a player when a block is this near to his eyes on any side, in blocks. */
    private static final double HEAD_ROOM = 0.24;

    /** A vehicle that goes up or down by more than this in one tick was teleported, in blocks. */
    private static final double TELEPORT = 3.0;

    /**
     * In the air the body comes to the place of the vehicle by this per tick. This number and
     * {@link #TELEPORT} are those of the picture ({@code BodyMotion}), which also comes by no more
     * than half of the way of the tick: near the top of a jump a seat here is a little ahead of it.
     */
    private static final double AIR_HEIGHT_STEP = 0.1;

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
        return Math.max(0, known == SavedSeats.NONE ? VehicleSeats.firstFreeSeat(vehicle) : known);
    }

    /**
     * Returns the top of the cushion under a rider, seen from the vehicle's place: straight below
     * his eyes. The eyes stay in the vehicle also when it leans toward a wall; only his picture
     * goes all the way with the body.
     *
     * @param vehicle the vehicle
     * @param rider one of its riders
     * @param body the body of the vehicle on this side
     */
    static Vec3 cushion(VehicleEntity vehicle, Entity rider, Body body) {
        int seat = seatOf(vehicle, rider);
        VehicleSpec.Point place = vehicle.spec().seats().get(seat);
        double up = vehicle.spec().seatUp(seat, vehicle.variation());
        Vec3 eyes = body.point(vehicle, place.forward(), place.left(), up + EYE);
        double top = highestForEyes(vehicle, vehicle.getX() + eyes.x, vehicle.getZ() + eyes.z);
        Vec3 inside = keepInside(vehicle.spec(), top, vehicle.getYRot(), eyes);
        Vec3 kept = VehicleDrive.isInTheAir(vehicle) ? keepOffTheGround(inside) : inside;
        return kept.subtract(0.0, EYE, 0.0);
    }

    /**
     * Keeps eyes in the air above the bottom of the vehicle, whatever pitch its driver's client
     * tells.
     *
     * @param eyes the point, seen from the vehicle's place along the axes of the world
     */
    static Vec3 keepOffTheGround(Vec3 eyes) {
        return eyes.y >= LOWEST_IN_THE_AIR ? eyes : new Vec3(eyes.x, LOWEST_IN_THE_AIR, eyes.z);
    }

    /**
     * Returns how high the eyes of a rider and his camera may be, in blocks above the vehicle's
     * place. In the open there is no limit: they go with the body, also while the place of the
     * vehicle hops under it from slab to slab. Under a ceiling it is {@link #topForEyes}.
     *
     * @param vehicle the vehicle
     * @param x the eyes in the world
     * @param z the eyes in the world
     */
    public static double highestForEyes(VehicleEntity vehicle, double x, double z) {
        double top = topForEyes(vehicle.spec(), vehicle.variation(), vehicle.coversRiders());
        boolean isLimited = hasCeiling(vehicle.level(), x, vehicle.getY() + top, z);
        return isLimited ? top : Double.POSITIVE_INFINITY;
    }

    /** Returns whether eyes that go up from a place soon come near a block that hurts them. */
    static boolean hasCeiling(BlockGetter level, double x, double y, double z) {
        BlockPos from = BlockPos.containing(x - HEAD_ROOM, y, z - HEAD_ROOM);
        BlockPos to = BlockPos.containing(x + HEAD_ROOM, y + CEILING_REACH, z + HEAD_ROOM);
        for (BlockPos above : BlockPos.betweenClosed(from, to)) {
            if (level.getBlockState(above).isSuffocating(level, above)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Returns how high the eyes of a rider may be under a ceiling, in blocks above the vehicle's
     * place. Under a closed roof that is just below the solid roof. The solid body of an open Jeep
     * ends below the heads of its riders, so there the top of its roll bar counts: their heads
     * stand out over the solid body as on level ground, and no jump lifts them above the bar.
     *
     * @param spec the vehicle
     * @param variation its variation, from 1
     * @param closedRoof whether its roof is closed
     */
    public static double topForEyes(VehicleSpec spec, int variation, boolean closedRoof) {
        double seat = spec.seats().getFirst().forward();
        return (closedRoof ? spec.topAt(seat, true) : spec.height(variation)) - TOP_ROOM;
    }

    /**
     * Returns how far to one side the eyes of a rider and his camera may be, in blocks from the
     * middle of the vehicle.
     */
    public static double sideForEyes(VehicleSpec spec) {
        return spec.bodyWidth() / 2.0 - SIDE_ROOM;
    }

    /**
     * Moves a point into the sides and below the top of a vehicle.
     *
     * @param spec the vehicle
     * @param top the top ({@link #highestForEyes})
     * @param yawDegrees the yaw of the vehicle
     * @param eyes the point, seen from the vehicle's place along the axes of the world
     */
    static Vec3 keepInside(VehicleSpec spec, double top, float yawDegrees, Vec3 eyes) {
        double leftX = VehicleSpec.offsetX(0.0, 1.0, yawDegrees);
        double leftZ = VehicleSpec.offsetZ(0.0, 1.0, yawDegrees);
        double side = sideForEyes(spec);
        double left = eyes.x * leftX + eyes.z * leftZ;
        double back = Math.clamp(left, -side, side) - left;
        return new Vec3(eyes.x + back * leftX, Math.min(eyes.y, top), eyes.z + back * leftZ);
    }

    /**
     * Returns how far the middle of the body is above the place of a vehicle that its winch lifts
     * over a bank, in blocks. The place goes up with the wheels at the raised end, and the others
     * stay on the old ground, so it is below 0.
     *
     * @param spec the vehicle
     * @param pitchDegrees the pitch of the body; above 0 the nose is up, below 0 the tail
     */
    public static double heightOnTheCable(VehicleSpec spec, double pitchDegrees) {
        return -WinchRule.middleBelowFront(Math.abs(pitchDegrees), spec.baseline());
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
        private double height;
        private int heightTick;
        private double pitch;
        private @Nullable WheelStance stance;

        @Override
        public Vec3 point(VehicleEntity vehicle, double forward, double left, double up) {
            VehicleEntity carrier = VehicleLashing.carrier(vehicle);
            if (carrier != null) {
                return VehicleLashing.bodyPoint(vehicle, carrier, forward, left, up);
            }
            double[] forwards = vehicle.spec().wheelForward();
            double pivot = (forwards[0] + forwards[forwards.length - 1]) / 2.0;
            boolean hangs = VehicleDrive.isOnItsCable(vehicle);
            // The driver's client says that the car flies, and only the server knows that it
            // stands. A car that stands does not take a pitch from him.
            if (VehicleDrive.isInTheAir(vehicle) && (hangs || !vehicle.onGround())) {
                float pitch = -vehicle.getXRot();
                double wanted = hangs ? heightOnTheCable(vehicle.spec(), pitch) : 0.0;
                double flying = heightInFlight(vehicle.tickCount, wanted);
                Tilt tilt = new Tilt(pitch, vehicle.roll(), flying, pivot);
                return tilt.move(forward, left, up, vehicle.getYRot());
            }
            double way = Math.hypot(vehicle.getX() - seenX, vehicle.getZ() - seenZ);
            boolean looks = looksAtTheGround(vehicle);
            if (looks) {
                VehicleTerrain.groundPose(vehicle, ground);
                stance(vehicle.kind()).readTops(vehicle);
            }
            // A car that has just stopped still turns, once per tick for all its riders.
            if (looks || vehicle.tickCount != heightTick) {
                stand(vehicle.kind(), ground, vehicle.getY(), way, vehicle.tickCount);
            }
            Tilt tilt = new Tilt(pitch, ground.rollDegrees(), height, pivot);
            return tilt.move(forward, left, up, vehicle.getYRot());
        }

        /**
         * Stands the body on its wheels as each client draws it, but without its springs. With one
         * end over an edge it turns about the wheels that carry it, and with no wheel on the ground
         * it stays where it was, unless the blocks of a steep ramp carry it.
         *
         * @param kind the kind of the vehicle, always the same one
         * @param pose the pose on the ground
         * @param placeY the height of the vehicle's place in the world
         * @param way how far it has gone in this tick, in blocks
         * @param tick the age of the vehicle
         */
        void stand(VehicleKind kind, GroundPose pose, double placeY, double way, int tick) {
            WheelStance stance = stance(kind);
            stance.read(pose, placeY);
            double before = seenY + height;
            boolean goesOn = tick - heightTick <= 1 && Math.abs(placeY - seenY) < TELEPORT;
            double roll = pose.rollDegrees();
            if (goesOn) {
                double wanted = stance.pitchAboutTheWheels(pose, placeY, pitch, roll, before);
                double turn = WheelStance.turnOnGround(wanted - pitch, stance.mostPitch(way));
                pitch += Math.copySign(turn, wanted - pitch);
            } else {
                pitch = pose.pitchDegrees();
            }
            double highest = stance.highest(pitch, roll);
            if (!goesOn) {
                height = pose.chassisHeight();
            } else if (highest == Double.NEGATIVE_INFINITY) {
                double carried = stance.carried(pose, pitch, roll);
                height = Math.min(Math.max(before - placeY, carried), 0.0);
            } else {
                height = Math.clamp(before, stance.lowest(pitch, roll), highest) - placeY;
            }
            seenY = placeY;
            heightTick = tick;
        }

        /** Returns the wheels under the body, for the terrain or a test to fill. */
        WheelStance stance(VehicleKind kind) {
            if (stance == null) {
                stance = new WheelStance(kind);
            }
            return stance;
        }

        /** Returns the height of the body above the vehicle's place. */
        double height() {
            return height;
        }

        /** Returns the pitch of the body on the ground, in degrees. */
        double pitch() {
            return pitch;
        }

        /**
         * Returns the height of the body in the air. It starts at the last height on the ground, so
         * that a rider does not jump up in his seat at the edge of a ramp.
         *
         * @param tick the age of the vehicle
         * @param wanted the height to which it goes: 0, or {@link #heightOnTheCable}
         */
        double heightInFlight(int tick, double wanted) {
            double step = AIR_HEIGHT_STEP * (tick - heightTick);
            height += Math.clamp(wanted - height, -step, step);
            heightTick = tick;
            // The car lands on its wheels, and goes on from no place that it left before.
            seenY = Double.NaN;
            return height;
        }

        /** Returns whether the ground must be read again, and notes the place for that. */
        private boolean looksAtTheGround(VehicleEntity vehicle) {
            boolean first = ground == null;
            if (first) {
                ground = new GroundPose(vehicle.spec().wheelCount());
            }
            if (!first && !hasMoved(vehicle) && vehicle.tickCount - seenTick < GROUND_CHECK_TICKS) {
                return false;
            }
            seenX = vehicle.getX();
            seenZ = vehicle.getZ();
            seenYaw = vehicle.getYRot();
            seenTick = vehicle.tickCount;
            return true;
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
