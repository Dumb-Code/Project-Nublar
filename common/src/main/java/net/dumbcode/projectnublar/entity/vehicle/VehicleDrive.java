package net.dumbcode.projectnublar.entity.vehicle;

import net.dumbcode.projectnublar.entity.vehicle.rule.CarInput;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarModel;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarState;
import net.dumbcode.projectnublar.entity.vehicle.rule.StateSender;
import net.dumbcode.projectnublar.network.c2s.VehicleStatePayload;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Drives a vehicle on the side that runs it: keys in, one tick of the car model, the move. The
 * client of the player behind the wheel runs his car, and with no such player the server does. This
 * class also hands the car from the one to the other, so that it keeps its speed. Game thread only.
 */
public final class VehicleDrive {
    /** A car at rest looks for the ground under it once in this many ticks. */
    private static final int GROUND_CHECK_TICKS = 5;

    /**
     * A car that is this far from where its driver left it, in blocks, was teleported. Vanilla
     * draws a shorter teleport as a movement, which the driver's client ends by itself.
     */
    private static final double TELEPORT_BLOCKS = 32.0;

    private static final double TICKS_PER_SECOND = 20.0;

    private VehicleDrive() {
        throw new AssertionError("No instances");
    }

    /**
     * Runs one tick of the car. Called on the side that runs it only: the client of the driver, or
     * the server when no client drives.
     *
     * @param vehicle the vehicle
     */
    public static void tick(VehicleEntity vehicle) {
        if (vehicle.level().isClientSide()) {
            tickOnDriversClient(vehicle);
        } else {
            tickOnServer(vehicle);
        }
    }

    /** Drives by the keys of the local player and tells the server how the car looks. */
    private static void tickOnDriversClient(VehicleEntity vehicle) {
        takeTheWheel(vehicle);
        CarInput input = CarInput.ofBits(VehicleClientHooks.localHeld.getAsInt());
        CarState car = vehicle.car();
        moveCar(vehicle, car, input);

        State state = vehicle.drive;
        state.leftAt = vehicle.position();
        int bits = CarModel.bits(car, input);
        float roll = (float) car.airRoll;
        boolean landed = state.landing != VehicleStatePayload.NO_LANDING;
        if (state.sender.isDue(vehicle.riderId(0), bits, roll, landed)) {
            // As a boat tells its paddles: the level sends it, so no client class is named here.
            vehicle.level()
                    .sendPacketToServer(
                            new ServerboundCustomPayloadPacket(
                                    new VehicleStatePayload(
                                            vehicle.getId(), bits, roll, state.landing)));
        }
    }

    /** Lets a car with nobody at the wheel roll on, and drives one by the keys of a GameTest. */
    private static void tickOnServer(VehicleEntity vehicle) {
        State state = vehicle.drive;
        if (state.followed) {
            takeOver(vehicle);
        }
        CarInput input = CarInput.ofBits(vehicle.driver() == null ? 0 : vehicle.testKeys);
        CarState car = vehicle.car();
        Vec3 from = vehicle.position();
        float fromYaw = vehicle.getYRot();
        boolean moved = moveCar(vehicle, car, input);

        VehicleDriverLink.publish(
                vehicle, CarModel.bits(car, input), (float) car.airRoll, state.landing);
        if (moved) {
            VehicleContacts.moved(vehicle, from, fromYaw, car.speed);
        }
    }

    /**
     * Follows a car that the other side runs; a client draws it between two packets. Called once
     * per tick in place of {@link #tick}.
     *
     * @param vehicle the vehicle
     */
    static void follow(VehicleEntity vehicle) {
        double x = vehicle.getX();
        double z = vehicle.getZ();
        vehicle.getInterpolation().interpolate();
        State state = vehicle.drive;
        state.followed = true;
        state.drawnX = vehicle.getX() - x;
        state.drawnZ = vehicle.getZ() - z;
    }

    /**
     * Drives a vehicle by one whole tick: {@link #stepPose}, the mover and what the car does after
     * the move. It tells nobody: it sends no packet, writes no synced value and reports no fall and
     * no contact. {@link #tick} does that. The GameTest rig plays an honest client with it, on the
     * server's own vehicle, so all that lasts longer than this call belongs into {@code car}.
     *
     * <p>A car with no room to turn keeps its yaw, but its place still takes the way to the side
     * that the turn would have given it, as far as no wall is there. So a car that lies along a
     * wall comes free of it. At the start values that way is at most 0.17 block per tick for a Jeep
     * and 0.37 for a truck, and 0.34 and 1.13 while the car slides into or out of a drift.
     *
     * @param vehicle the vehicle to move
     * @param car the state of the car; it changes
     * @param input the keys that are held
     * @return whether the car moved or tried to; false for a car at rest
     */
    public static boolean moveCar(VehicleEntity vehicle, CarState car, CarInput input) {
        State state = vehicle.drive;
        Pose pose = state.pose;
        pose.copyFrom(vehicle);
        double oldSlip = car.slip;
        state.landing = VehicleStatePayload.NO_LANDING;
        stepPose(vehicle, car, input, pose);
        boolean rests = car.speed == 0.0 && car.oldSpeed == 0.0 && car.verticalSpeed == 0.0;
        if (rests && !looksForGround(vehicle)) {
            return false;
        }

        VehicleMover.Result real = state.result;
        Vec3 step =
                new Vec3(pose.x - vehicle.getX(), pose.y - vehicle.getY(), pose.z - vehicle.getZ());
        VehicleMover.move(vehicle, step, pose.yaw, real);
        car.standing = real.stands;
        if (!real.turned) {
            // There was no room to turn: the car drives on along its old heading.
            car.heading = car.oldHeading;
            car.slip = oldSlip;
        }
        CarModel.afterMove(
                car,
                real.wantedRearX,
                real.wantedRearZ,
                real.rearX,
                real.rearZ,
                real.cutX || real.cutZ);
        return !rests;
    }

    /**
     * Works out where a car wants to be after one tick, before any wall is asked. The car model
     * moves the rear point, about which the car turns; the vehicle's own place follows from it.
     *
     * @param vehicle the vehicle, for its measures and the ground under it; it does not move
     * @param car the state of the car; it changes
     * @param input the keys that are held
     * @param pose the pose now; takes the wanted one
     */
    public static void stepPose(VehicleEntity vehicle, CarState car, CarInput input, Pose pose) {
        VehicleSpec spec = vehicle.spec();
        GroundKind.Factors ground = vehicle.drive.ground;
        VehicleTerrain.ground(vehicle, ground);
        CarModel.step(
                car,
                input,
                vehicle.kind().handling(),
                spec.wheelbase(),
                ground.speed,
                ground.grip,
                VehicleSlipstream.behindLeader(vehicle, car));

        double way = CarModel.wantedForward(car);
        double angle = car.heading - car.skid;
        pose.x += way * Math.sin(angle);
        pose.y += car.verticalSpeed;
        pose.z += way * Math.cos(angle);
        if (car.speed != 0.0) {
            // As a difference, because the vehicle can count its full turns in another way.
            float yaw = pose.yaw + Mth.wrapDegrees(car.yawDegrees() - pose.yaw);
            pose.x += VehicleMover.swingX(spec, pose.yaw, yaw);
            pose.z += VehicleMover.swingZ(spec, pose.yaw, yaw);
            pose.yaw = yaw;
        }
    }

    /**
     * Hands a car to the server when its driver leaves the wheel, so that it rolls on straight
     * ahead with the speed that it had, and stops.
     *
     * @param vehicle the vehicle, on the server
     */
    public static void takeOver(VehicleEntity vehicle) {
        CarState car = vehicle.car();
        double speed = speedHere(vehicle);
        double fall = vehicle.drive.followed ? 0.0 : car.verticalSpeed;
        vehicle.drive.followed = false;
        restart(vehicle, speed);
        car.verticalSpeed = fall;
    }

    /**
     * Stops the car on the driver's client after the server has set the vehicle back.
     *
     * @param vehicle the vehicle, already at its corrected place
     */
    public static void corrected(VehicleEntity vehicle) {
        restart(vehicle, 0.0);
        vehicle.drive.leftAt = vehicle.position();
    }

    /**
     * Returns the signed speed of a vehicle in blocks per second, as this side knows it: that of
     * its car, the one that the server measured, or the one that a client sees.
     */
    static double speedHere(VehicleEntity vehicle) {
        State state = vehicle.drive;
        if (!state.followed) {
            return vehicle.car().speed;
        }
        if (!vehicle.level().isClientSide()) {
            return VehicleMoveCheck.lastSpeed(vehicle);
        }
        return VehicleSpec.forwardOf(state.drawnX, state.drawnZ, vehicle.getYRot())
                * TICKS_PER_SECOND;
    }

    /**
     * Returns by how many degrees the riders turned with a vehicle in this tick. They look along
     * the way that the car rolls, so a drift does not swing their view; {@code VehicleView} adds
     * the slide to the driver's camera. A side that only follows the car knows no more than the yaw
     * of its body.
     */
    static float turnOfThisTick(VehicleEntity vehicle) {
        if (vehicle.drive.followed) {
            return Mth.wrapDegrees(vehicle.getYRot() - vehicle.yRotO);
        }
        CarState car = vehicle.car();
        return (float) Math.toDegrees(car.oldHeading - car.heading);
    }

    /**
     * Makes the car ready for the local driver. In his first tick at the wheel it goes on with the
     * speed that he saw. A teleport that vanilla draws as a movement ends here at its target, and
     * the car stands there; else his next packet would name the target while he drives elsewhere.
     */
    private static void takeTheWheel(VehicleEntity vehicle) {
        State state = vehicle.drive;
        double seenSpeed = speedHere(vehicle);
        InterpolationHandler drawn = vehicle.getInterpolation();
        boolean moving = drawn.hasActiveInterpolation();
        if (moving) {
            vehicle.setPos(drawn.position());
            vehicle.setYRot(drawn.yRot());
            vehicle.setXRot(drawn.xRot());
            drawn.cancel();
        }

        if (state.followed) {
            state.followed = false;
            state.sender.forget();
            double topSpeed = vehicle.topSpeedBlocksPerSecond();
            restart(vehicle, Math.clamp(seenSpeed, -topSpeed, topSpeed));
        } else if (moving || !vehicle.position().closerThan(state.leftAt, TELEPORT_BLOCKS)) {
            // No drawing of the way between the two places.
            vehicle.setOldPosAndRot();
            corrected(vehicle);
        }
    }

    /**
     * Sets a car going straight along its nose, with no slide, charge, boost or flight. It counts
     * as off the ground until the mover has looked for the ground in the next tick. The wheels stay
     * as far turned as they are.
     */
    private static void restart(VehicleEntity vehicle, double speed) {
        CarState car = vehicle.car();
        double frontWheels = car.wheelTravel;
        double rearWheels = car.rearWheelTravel;
        car.clear();
        car.wheelTravel = frontWheels;
        car.rearWheelTravel = rearWheels;
        car.faceYaw(vehicle.getYRot());
        car.speed = speed;
        car.oldSpeed = speed;
        car.standing = false;
    }

    /**
     * Returns whether a car at rest asks the mover in this tick. A parked car costs no search for
     * walls, but it must fall when somebody digs its ground away.
     */
    private static boolean looksForGround(VehicleEntity vehicle) {
        return !vehicle.onGround()
                || (vehicle.tickCount + vehicle.getId()) % GROUND_CHECK_TICKS == 0;
    }

    /** Where a car is and how it stands. One object is reused, so a tick makes no new one. */
    public static final class Pose {
        /** The place. */
        public double x;

        /** The place. */
        public double y;

        /** The place. */
        public double z;

        /** The yaw of the body in degrees. */
        public float yaw;

        /** The pitch in the air in degrees, as the entity has it: above 0 the nose is down. */
        public float pitch;

        /** Whether the car stands on something. */
        public boolean stands;

        /**
         * Takes the pose of a vehicle.
         *
         * @param vehicle the vehicle
         */
        public void copyFrom(VehicleEntity vehicle) {
            x = vehicle.getX();
            y = vehicle.getY();
            z = vehicle.getZ();
            yaw = vehicle.getYRot();
            pitch = vehicle.getXRot();
            stands = vehicle.onGround();
        }
    }

    /** What this class keeps for one vehicle, in the field {@code drive} of the vehicle. */
    static final class State {
        /** The landing in the last {@link #moveCar}, as {@link VehicleStatePayload} names it. */
        private byte landing = VehicleStatePayload.NO_LANDING;

        // Reused in each tick, so that a car makes no new object for them.
        private final Pose pose = new Pose();
        private final GroundKind.Factors ground = new GroundKind.Factors();
        private final VehicleMover.Result result = new VehicleMover.Result();

        /** The vehicles that {@link VehicleSlipstream} looks at; empty between two searches. */
        final List<VehicleEntity> vehiclesNear = new ArrayList<>();

        private final StateSender sender = new StateSender();

        /** Whether the other side ran the car in the last tick; its car state is old then. */
        private boolean followed;

        /** The place after the last tick of the local driver. */
        private Vec3 leftAt = Vec3.ZERO;

        /** The way that a followed car went here in the last tick. */
        private double drawnX;

        private double drawnZ;
    }
}
