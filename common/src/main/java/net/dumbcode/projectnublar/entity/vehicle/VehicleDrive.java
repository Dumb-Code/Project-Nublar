package net.dumbcode.projectnublar.entity.vehicle;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarInput;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarModel;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarState;
import net.dumbcode.projectnublar.entity.vehicle.rule.GroundPose;
import net.dumbcode.projectnublar.entity.vehicle.rule.StateSender;
import net.dumbcode.projectnublar.entity.vehicle.rule.VehicleHandling;
import net.dumbcode.projectnublar.entity.vehicle.rule.WheelGround;
import net.dumbcode.projectnublar.entity.vehicle.rule.WinchRule;
import net.dumbcode.projectnublar.network.c2s.VehicleActionPayload;
import net.dumbcode.projectnublar.network.c2s.VehicleStatePayload;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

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

    /** Two heights this close are the same one, in blocks. */
    private static final double SAME_HEIGHT = 1.0E-3;

    /** A car that is drawn this close to its place stands there, in blocks. */
    private static final double SAME_PLACE = 0.01;

    /**
     * A car is drawn at most this far behind its place, in blocks: three ticks of the highest
     * speed. A longer way is a teleport.
     */
    private static final double DRAWN_BEHIND = 3.0 * VehicleHandling.MAX_SPEED / 20.0;

    /** Leaves slow a car down to this much above the speed at which it breaks them. */
    private static final double OVER_BREAK_SPEED = 0.5;

    /** The deepest way down in one tick, in blocks. The server's guard takes no deeper one. */
    private static final double MOST_SET_DOWN = 4.0;

    /** The ground can be this much below the lowest wheel, in blocks. */
    private static final double WHEELS_NEAR_GROUND = 0.05;

    private static final double TICKS_PER_SECOND = 20.0;

    /** The keys with which a driver frees a car that is fixed on another vehicle. */
    private static final int GO_KEYS = CarInput.GAS | CarInput.BRAKE;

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
        state.turnRiders(vehicle, car);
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
        state.turnRiders(vehicle, car);

        VehicleDriverLink.publish(
                vehicle, CarModel.bits(car, input), (float) car.airRoll, state.landing);
        if (moved) {
            VehicleContacts.moved(vehicle, from, fromYaw, car.speed);
        }
        double fall = VehicleMoveCheck.fallen(vehicle, car.standing);
        if (fall > 0.0) {
            VehicleRiders.fell(vehicle, fall);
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

    // ---- On the deck of another vehicle ----

    /**
     * Keeps a car at rest for one tick while it is fixed on another vehicle, on both sides: its car
     * model does not run and sees no key. It takes the place of {@link #tick} and {@link #follow}.
     * When it is free again, whoever runs it then starts it from rest.
     *
     * @param vehicle the vehicle on top
     */
    static void rideAlong(VehicleEntity vehicle) {
        State state = vehicle.drive;
        if (!state.followed) {
            restart(vehicle, 0.0);
            state.followed = true;
            // The server fixes no car whose driver gives gas, so a key that he holds now is a wish.
            state.goKeysHeld = 0;
        }
        state.drawnX = 0.0;
        state.drawnZ = 0.0;
        if (vehicle.level().isClientSide()) {
            askToBeFree(vehicle);
        }
        VehicleLashing.ride(vehicle);
    }

    /**
     * Tells the server that the local driver of a fixed car wants to drive off: he presses the gas
     * or the brake. It goes once per press of each key. A key that he held when he got in does not
     * count, but one that he held when the car was fixed does.
     */
    private static void askToBeFree(VehicleEntity vehicle) {
        State state = vehicle.drive;
        boolean drives = vehicle.driver() instanceof Player driver && driver.isLocalPlayer();
        int held = drives ? VehicleClientHooks.localHeld.getAsInt() & GO_KEYS : GO_KEYS;
        if (drives && (held & ~state.goKeysHeld) != 0) {
            vehicle.level()
                    .sendPacketToServer(
                            new ServerboundCustomPayloadPacket(
                                    new VehicleActionPayload(
                                            vehicle.getId(), VehicleActionPayload.UNLASH)));
        }
        state.goKeysHeld = held;
    }

    /**
     * Drives a vehicle by one whole tick: {@link #stepPose}, the mover and what the car does after
     * the move. It tells nobody: it sends no packet, writes no synced value and reports no fall and
     * no contact. {@link #tick} does that. The GameTest rig plays an honest client with it, on the
     * server's own vehicle, so all that lasts longer than this call belongs into {@code car}.
     *
     * <p>A car with no room to turn keeps its yaw, but its place still takes the way to the side
     * that the turn would have given it, as far as no wall is there. So a car that lies along a
     * wall comes free of it. That way is at most 0.2 block per tick, so nobody sees a jump.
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
        boolean stood = car.standing || car.atEdge;
        double fall = car.verticalSpeed;
        if (car.airTicks > 0) {
            state.flight.copyFrom(car);
        }
        state.landing = VehicleStatePayload.NO_LANDING;
        stepPose(vehicle, car, input, pose);
        boolean turnsOnly = car.winch.isTurning();
        boolean rests = CarModel.isAtRest(car) && !turnsOnly;
        if (rests && !looksForGround(vehicle)) {
            return false;
        }

        VehicleMover.Result real = state.result;
        Vec3 step =
                new Vec3(pose.x - vehicle.getX(), pose.y - vehicle.getY(), pose.z - vehicle.getZ());
        VehicleMover.move(vehicle, step, pose.yaw, real);
        if (real.waits && car.airTicks > 0) {
            // The flight goes on from here when the world is there.
            car.copyFrom(state.flight);
            return true;
        }
        car.standing = real.stands;
        if (!real.turned) {
            // There was no room to turn: the car drives on along its old heading.
            car.heading = car.oldHeading;
            car.slip = oldSlip;
            if (turnsOnly) {
                // The mover has made a part of the swing to the side. This car stays where it is.
                vehicle.setPos(vehicle.getX() - real.x, vehicle.getY(), vehicle.getZ() - real.z);
                vehicle.placeSections();
            }
        }
        CarModel.afterMove(
                car,
                real.wantedRearX,
                real.wantedRearZ,
                real.rearX,
                real.rearZ,
                real.cutX || real.cutZ);
        if (real.cutY && car.verticalSpeed > 0.0) {
            // A ceiling ends the way up.
            car.verticalSpeed = 0.0;
        }
        if (real.waits) {
            // Nobody knows the ground yet, so this is no flight, and later no landing.
            car.verticalSpeed = fall;
            return !rests;
        }
        boolean rolls = car.speed != 0.0 || car.oldSpeed != 0.0 || car.slides || turnsOnly;
        if (vehicle.spec().winchPoint() != null || car.winch.isPulling()) {
            noteThePull(vehicle, car.winch, car);
        }
        if (car.winch.isLifted()) {
            hangOnTheCable(vehicle, car);
        }
        if (!car.winch.isLifted()) {
            followTheGround(vehicle, car, stood && rolls);
        }
        vehicle.setXRot(car.airTicks > 0 ? (float) -car.airPitch : 0.0F);
        return !rests;
    }

    /**
     * Returns how the car that this side runs landed in its last tick, as {@link
     * VehicleStatePayload} names it: not at all, well or badly.
     *
     * @param vehicle the vehicle
     */
    public static byte landing(VehicleEntity vehicle) {
        return vehicle.drive.landing;
    }

    // ---- The winch ----

    /**
     * Returns whether a vehicle hangs at a bank, on its own winch or on that of the one that drags
     * it, as this side knows it. One that jumps from a ramp with a loose cable and the gas held has
     * the same two bits, but it is faster, and so is one that is dragged over a drop.
     *
     * @param vehicle the vehicle
     */
    public static boolean isOnItsCable(VehicleEntity vehicle) {
        if (!vehicle.drive.followed) {
            return vehicle.car().winch.isLifted();
        }
        if (!vehicle.flag(CarModel.AIR)) {
            return false;
        }
        VehicleEntity puller =
                vehicle.flag(VehicleEntity.WINCH_PULL)
                        ? vehicle
                        : VehicleWinch.isDragged(vehicle) ? VehicleWinch.puller(vehicle) : null;
        return puller != null
                && WinchRule.isAsSlowAsACable(
                        speedHere(vehicle), puller.kind().handling().extras());
    }

    /**
     * Returns whether a vehicle hangs on a cable, as far as this side knows: to one that only
     * follows it, a vehicle on its cable and one in a jump look the same.
     */
    static boolean hangs(VehicleEntity vehicle) {
        return vehicle.drive.followed ? vehicle.flag(CarModel.AIR) : vehicle.car().winch.isLifted();
    }

    /** Lets the cable lift the car over the bank that has stopped it in this tick. */
    private static void noteThePull(VehicleEntity vehicle, WinchRule.State winch, CarState car) {
        VehicleMover.Result real = vehicle.drive.result;
        WinchRule.moved(
                winch,
                car,
                vehicle.getY(),
                Math.hypot(real.wantedRearX, real.wantedRearZ),
                Math.hypot(real.rearX, real.rearZ));
        if (!WinchRule.isBlocked(winch) || !VehicleMover.isStoppedByBlocks(vehicle, winch, real)) {
            return;
        }
        WinchRule.stoppedByBlocks(winch);
        if (!WinchRule.mayLift(winch)) {
            return;
        }
        if (isPulledUp(vehicle) || VehicleMover.isBankLow(vehicle, winch, real)) {
            WinchRule.lift(winch, car, isHookedAtTheTail(vehicle));
        }
    }

    /** Returns whether the hook of another vehicle is on the tail of this one. */
    private static boolean isHookedAtTheTail(VehicleEntity vehicle) {
        VehicleEntity puller = VehicleWinch.puller(vehicle);
        return puller != null && puller.winchOffset().x() < 0.0F;
    }

    /**
     * Returns whether the other end of the cable that pulls a vehicle is higher than its own one.
     */
    private static boolean isPulledUp(VehicleEntity vehicle) {
        VehicleEntity puller = VehicleWinch.puller(vehicle);
        if (puller != null) {
            return VehicleWinch.heightAtTheOutlet(puller) > vehicle.getY();
        }
        Vec3 way = VehicleWinch.wayToBlock(vehicle);
        return way != null && way.y > 0.0;
    }

    /** Holds a car with one end on the cable, and sets it down on the bank at the end. */
    private static void hangOnTheCable(VehicleEntity vehicle, CarState car) {
        VehicleSpec spec = vehicle.spec();
        int raised = car.winch.isTailFirst() ? spec.wheelForward().length - 1 : 0;
        WinchRule.hang(
                car.winch,
                car,
                vehicle.getY(),
                VehicleTerrain.groundUnderAxle(vehicle, raised),
                spec.baseline());
        if (!car.winch.isLifted() && car.airTicks == 0) {
            setDown(vehicle, car);
        }
    }

    // ---- Ramps, slopes, flight and landing ----

    /**
     * Holds a car on falling ground, throws it from a ramp, lets it fall over an edge and lands it,
     * after its move.
     *
     * <p>A car that leaves a ramp over its side has the edge between two boxes of its outline for a
     * moment ({@link VehicleMover#isAtEdge}). It still rolls on that edge then: it does not fall,
     * it is not set down and it does not fly, or it would shake up and down.
     *
     * @param holds whether the car stood before the move and rolls, so its wheels stay on a slope
     */
    private static void followTheGround(VehicleEntity vehicle, CarState car, boolean holds) {
        if (car.deepWater) {
            CarModel.endFlight(car);
        } else if (car.airTicks > 0) {
            if (car.standing) {
                land(vehicle, car);
            } else if (car.verticalSpeed <= 0.0) {
                car.touched |= VehicleTerrain.touchesGround(vehicle, car);
            }
            return;
        }

        boolean overADrop = false;
        if (car.standing) {
            car.edgeWay = 0.0;
        }
        car.atEdge =
                !car.standing && holds && CarModel.isOnEdge(car) && VehicleMover.isAtEdge(vehicle);
        if (!car.standing && holds && !car.atEdge) {
            overADrop = !setDown(vehicle, car);
        }
        if (!car.standing && !car.atEdge) {
            car.overLip = false;
            CarModel.forgetGround(car);
            CarModel.slide(car, false);
            if (!car.deepWater) {
                CarModel.unheld(car, overADrop);
            }
            return;
        }
        car.unheldTicks = 0;
        rollOverTheGround(vehicle, car);
    }

    /** Notes how the ground lies, and throws the car when a ramp ends under its wheels. */
    private static void rollOverTheGround(VehicleEntity vehicle, CarState car) {
        VehicleSpec spec = vehicle.spec();
        GroundPose pose = VehicleTerrain.poseOfTheCar(vehicle);
        WheelGround wheels = VehicleTerrain.lastWheels(vehicle);
        CarModel.slide(car, VehicleTerrain.slidesOff(vehicle, car));
        car.overSide = wheels.isOverASide();
        if (car.deepWater) {
            CarModel.forgetGround(car);
            car.lowestWheel = wheels.lowestStanding();
            return;
        }
        boolean ahead = car.speed > 0.0;
        boolean hangs = ahead ? wheels.isFrontHanging() : wheels.isRearHanging();
        if (hangs && !car.overLip && wheels.isDropAcross(ahead)) {
            double axle = spec.wheelForward()[ahead ? 0 : spec.wheelCount() - 1];
            double behind = Math.abs(axle - (ahead ? spec.tail() : spec.nose()));
            if (CarModel.jump(car, vehicle.kind().handling(), behind)) {
                return;
            }
        }
        car.overLip = hangs;
        car.lowestWheel = wheels.lowestStanding();
        CarModel.follow(car, wheels.middleHeight(), pose.pitchDegrees(), pose.rollDegrees());
    }

    /**
     * Sets a car down on ground that falls away under it, in the same tick. So a slope or a step
     * down at top speed is no flight. Where a wheel stands on that ground already, and only the
     * rest of the car was still on a ledge, the ground can be farther down.
     *
     * @return whether the ground was near enough
     */
    private static boolean setDown(VehicleEntity vehicle, CarState car) {
        double hold = vehicle.kind().handling().air().downhillHold();
        double toTheWheels = vehicle.getY() - car.lowestWheel + WHEELS_NEAR_GROUND;
        if (hold > 0.0 && toTheWheels > hold) {
            hold = Math.min(MOST_SET_DOWN, toTheWheels);
        }
        double down = hold > 0.0 ? VehicleTerrain.wayDown(vehicle, hold) : Double.NaN;
        if (Double.isNaN(down)) {
            return false;
        }
        VehicleMover.Result real = vehicle.drive.result;
        VehicleMover.move(vehicle, new Vec3(0.0, -down, 0.0), vehicle.getYRot(), real);
        car.standing = real.stands;
        return real.stands;
    }

    private static void land(VehicleEntity vehicle, CarState car) {
        VehicleTerrain.lastWheels(vehicle).forget();
        GroundPose pose = VehicleTerrain.poseOfTheCar(vehicle);
        double pitch = pose.pitchDegrees();
        double roll = pose.rollDegrees();
        boolean bad = CarModel.land(car, vehicle.kind().handling(), pitch, roll);
        vehicle.drive.landing =
                bad ? VehicleStatePayload.BAD_LANDING : VehicleStatePayload.GOOD_LANDING;
        CarModel.follow(car, VehicleTerrain.lastWheels(vehicle).middleHeight(), pitch, roll);
    }

    // ---- One tick of the car model ----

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
        VehicleHandling handling = vehicle.kind().handling();
        GroundKind.Factors ground = vehicle.drive.ground;
        if (car.speed != 0.0 || !car.standing || !input.equals(CarInput.ofBits(0))) {
            // A parked car reads no block.
            VehicleTerrain.ground(vehicle, ground);
            car.deepWater = VehicleTerrain.isInDeepWater(vehicle);
        }
        car.brakeGrip = ground.brake;
        boolean reels = input.gas() || vehicle.flag(VehicleEntity.WINCH_MOTOR);
        // A parked car asks for no hook.
        Vec3 cable = reels ? VehicleWinch.wayToBlock(vehicle) : null;
        double flat = cable == null ? Double.NaN : cable.horizontalDistance();
        boolean isBelow =
                flat <= WinchRule.SHORTEST
                        && !car.winch.hasArrived()
                        && VehicleWinch.isBelowTheBankOfItsHook(vehicle);
        VehicleEntity puller =
                VehicleWinch.isDragged(vehicle, car.winch.isLifted())
                        ? VehicleWinch.puller(vehicle)
                        : null;
        boolean pulls = puller == null && WinchRule.pulls(car.winch, reels, flat, isBelow);
        if (puller != null) {
            WinchRule.tighten(car.winch);
        }
        CarInput keys =
                puller == null
                        ? WinchRule.keys(car.winch, car, input)
                        : WinchRule.dragKeys(car, input);
        CarModel.step(
                car,
                // The cable still gets the keys that the driver holds.
                VehicleTerrain.isStalled(vehicle) ? keys.withoutPedals() : keys,
                handling,
                spec.wheelbase(),
                ground.speed,
                ground.grip,
                VehicleSlipstream.behindLeader(vehicle, car));
        if (pulls) {
            WinchRule.pull(
                    car.winch,
                    car,
                    input,
                    new WinchRule.Cable(
                            cable.x,
                            cable.z,
                            VehicleWinch.hookHeight(vehicle),
                            spec.winchPoint().forward() - spec.rearPoint()),
                    vehicle.getY(),
                    handling.extras());
        } else if (puller != null) {
            drag(vehicle, car, input, puller);
        } else if (car.speed != 0.0 && vehicle.winchEntityId() != 0) {
            slowOnTheCable(vehicle, car);
        }
        slowInLeaves(vehicle, car, handling.hits());

        double way = CarModel.wantedForward(car);
        double angle = car.heading - car.skid;
        double stepX = way * Math.sin(angle) + car.slideX;
        double stepZ = way * Math.cos(angle) + car.slideZ;
        pose.x += stepX;
        pose.y += car.verticalSpeed;
        pose.z += stepZ;
        if (car.speed != 0.0 || car.winch.isTurning()) {
            // As a difference, because the vehicle can count its full turns in another way.
            float yaw = pose.yaw + Mth.wrapDegrees(car.yawDegrees() - pose.yaw);
            pose.x += VehicleMover.swingX(spec, pose.yaw, yaw);
            pose.z += VehicleMover.swingZ(spec, pose.yaw, yaw);
            pose.yaw = yaw;
        }
        pose.pitch = car.airTicks > 0 ? (float) -car.airPitch : 0.0F;
        if (way != 0.0 && VehicleWinch.isOnACable(vehicle)) {
            holdAtTheEnd(vehicle, car, stepX, stepZ, pose);
        }
    }

    /** Slows a car that rolls for its cable to another one ({@link WinchRule#slowThePuller}). */
    private static void slowOnTheCable(VehicleEntity vehicle, CarState car) {
        Vec3 cable = VehicleWinch.wayToHook(vehicle);
        VehicleEntity anchor = VehicleWinch.anchor(vehicle);
        double flat = cable == null ? 0.0 : cable.horizontalDistance();
        if (anchor == null || flat == 0.0) {
            return;
        }
        double toward = cable.x * Math.sin(car.heading) + cable.z * Math.cos(car.heading);
        double along = VehicleSpec.forwardOf(cable.x, cable.z, anchor.getYRot());
        WinchRule.slowThePuller(
                car,
                VehicleWinch.cableLength(vehicle),
                -Math.copySign(1.0, car.speed) * toward / flat,
                speedHere(anchor) * along / flat,
                vehicle.kind().handling());
    }

    /** Brings a car after the one whose cable is tight between them ({@link WinchRule#drag}). */
    private static void drag(
            VehicleEntity vehicle, CarState car, CarInput input, VehicleEntity puller) {
        Vec3 cable = VehicleWinch.wayAlongTheCable(vehicle);
        if (cable == null) {
            return;
        }
        VehicleSpec spec = vehicle.spec();
        double mostTurn = vehicle.kind().handling().largestHeadingTurnDegrees(spec.wheelbase());
        WinchRule.drag(
                car.winch,
                car,
                input,
                new WinchRule.Cable(
                        cable.x,
                        cable.z,
                        VehicleWinch.heightAtTheOutlet(puller),
                        puller.winchOffset().x() - spec.rearPoint()),
                VehicleWinch.beyondRange(puller),
                vehicle.getY(),
                puller.kind().handling(),
                Math.toRadians(mostTurn));
    }

    /**
     * Holds a car at the end of its cable: it loses what leads it away from the other end, and its
     * speed with it ({@link WinchRule#slowAtTheEnd}). A vehicle at the other end holds it too, and
     * so does the one that has its hook on this car.
     *
     * @param stepX the way that the rear point wants to go in this tick, in blocks to the east
     * @param stepZ the same way to the south
     * @param pose where the car wants to be; it is changed
     */
    private static void holdAtTheEnd(
            VehicleEntity vehicle, CarState car, double stepX, double stepZ, Pose pose) {
        Vec3 back = VehicleWinch.wayBack(vehicle, pose.x, pose.y, pose.z, pose.yaw);
        if (back == null) {
            return;
        }
        Vec3 cable = VehicleWinch.wayAlongTheCable(vehicle);
        double beyond = back.horizontalDistance();
        double left = WinchRule.slowAtTheEnd(car, stepX, stepZ, cable.x, cable.z, beyond);
        if (car.speed == 0.0) {
            // It stops here, so its wheels do not turn it either.
            car.heading = car.oldHeading;
            pose.x = vehicle.getX() + left * stepX;
            pose.z = vehicle.getZ() + left * stepZ;
            pose.yaw = vehicle.getYRot();
        } else {
            pose.x -= (1.0 - left) * stepX;
            pose.z -= (1.0 - left) * stepZ;
        }
        back = VehicleWinch.wayBack(vehicle, pose.x, pose.y, pose.z, pose.yaw);
        if (back != null) {
            pose.x += back.x;
            pose.z += back.z;
        }
    }

    /**
     * Leaves cost speed. Only a player with a client breaks them, so only his car is slowed. It
     * stays a little faster than the server asks for, or a truck would stop in the leaves for good.
     */
    private static void slowInLeaves(
            VehicleEntity vehicle, CarState car, VehicleHandling.Hits hits) {
        boolean breaks = vehicle.level().isClientSide() || vehicle.driver() instanceof ServerPlayer;
        double least = hits.foliageBreakSpeed() + OVER_BREAK_SPEED;
        if (breaks && car.speed > least && VehicleFoliage.isAhead(vehicle, car.speed)) {
            CarModel.slowDown(car, hits.foliageSlowdown(), least);
        }
    }

    /**
     * Hands a car to the server when its driver leaves the wheel, so that it rolls on straight
     * ahead with the speed that it had, and stops. The speed that a client gave it counts up to the
     * most that this vehicle can drive. In the air it keeps its tilt.
     *
     * @param vehicle the vehicle, on the server
     */
    public static void takeOver(VehicleEntity vehicle) {
        CarState car = vehicle.car();
        State state = vehicle.drive;
        double speed = CarModel.possibleSpeed(speedHere(vehicle), vehicle.kind().handling());
        double fall = state.followed ? 0.0 : car.verticalSpeed;
        boolean hangs = isOnItsCable(vehicle);
        state.followed = false;
        restart(vehicle, speed);
        car.verticalSpeed = fall;
        flyOn(vehicle);
        if (hangs) {
            hangOn(vehicle, car);
        }
    }

    /**
     * Stops the car at once: on the driver's client after the server has set the vehicle back, and
     * on the server when the driver leaves the game.
     *
     * @param vehicle the vehicle, already at its place
     */
    public static void corrected(VehicleEntity vehicle) {
        boolean hangs = isOnItsCable(vehicle);
        restart(vehicle, 0.0);
        if (hangs) {
            hangOn(vehicle, vehicle.car());
        }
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

    /** Returns whether a vehicle stands still, as this side knows it: it does not roll or fall. */
    static boolean isStanding(VehicleEntity vehicle) {
        return vehicle.drive.followed
                ? speedHere(vehicle) == 0.0 && !isInTheAir(vehicle)
                : CarModel.isAtRest(vehicle.car());
    }

    /** Returns whether a vehicle flies, as this side knows it. */
    static boolean isInTheAir(VehicleEntity vehicle) {
        return vehicle.drive.followed ? vehicle.flag(CarModel.AIR) : vehicle.car().airTicks > 0;
    }

    /**
     * Returns by how many degrees the riders turned with a vehicle in this tick. They look along
     * the way that the car rolls, so a drift does not swing their view; {@code VehicleView} adds
     * the slide to the driver's camera. No turn is faster than the sharpest curve ({@link
     * CarModel#riderTurn}), also when a drift ends in a dead stop. A side that only follows the car
     * knows no more than the yaw of its body.
     */
    public static float turnOfThisTick(VehicleEntity vehicle) {
        if (vehicle.drive.followed) {
            return Mth.wrapDegrees(vehicle.getYRot() - vehicle.yRotO);
        }
        return vehicle.drive.riderTurn;
    }

    /**
     * Returns the turn in degrees that the riders have not made yet, in the direction of {@link
     * #turnOfThisTick}. It is 0 but for some ticks after a slide has ended in a dead stop: then
     * their view still turns after the nose.
     *
     * @param vehicle the vehicle
     */
    public static double owedTurn(VehicleEntity vehicle) {
        return vehicle.drive.followed ? 0.0 : vehicle.drive.owedTurn;
    }

    /**
     * Makes the car ready for the local driver. In his first tick at the wheel it goes on with the
     * speed that he saw, from where he saw it. A teleport that vanilla draws as a movement ends
     * here at its target, and the car stands there; else his next packet would name the target
     * while he drives elsewhere.
     */
    private static void takeTheWheel(VehicleEntity vehicle) {
        State state = vehicle.drive;
        double seenSpeed = speedHere(vehicle);
        InterpolationHandler drawn = vehicle.getInterpolation();
        boolean moving = drawn.hasActiveInterpolation();
        if (moving) {
            if (!state.followed || !goesOnFrom(vehicle.position(), drawn.position())) {
                vehicle.setPos(drawn.position());
                vehicle.setYRot(drawn.yRot());
                vehicle.setXRot(drawn.xRot());
            }
            drawn.cancel();
        }

        if (state.followed) {
            boolean hangs = isOnItsCable(vehicle);
            state.followed = false;
            state.sender.forget();
            restart(vehicle, CarModel.possibleSpeed(seenSpeed, vehicle.kind().handling()));
            flyOn(vehicle);
            if (hangs) {
                hangOn(vehicle, vehicle.car());
            }
        } else if (moving || !vehicle.position().closerThan(state.leftAt, TELEPORT_BLOCKS)) {
            // No drawing of the way between the two places.
            vehicle.setOldPosAndRot();
            corrected(vehicle);
        }
    }

    /**
     * Returns whether a new driver goes on from where he sees the car. It is drawn two or three
     * ticks behind the place that the server has told, and a jump to that place would be three
     * ticks of way in one. The server takes the step back, because it is no longer than a few ticks
     * of driving. At another height, on a ledge or in the air, the place of the server counts. It
     * also counts when the car stands: nothing jumps then, and only the server knows the exact yaw
     * of a car that has just appeared.
     *
     * @param seen where the car is drawn
     * @param told where the server has it
     */
    static boolean goesOnFrom(Vec3 seen, Vec3 told) {
        return Math.abs(seen.y - told.y) < SAME_HEIGHT
                && seen.closerThan(told, DRAWN_BEHIND)
                && !seen.closerThan(told, SAME_PLACE);
    }

    /**
     * Lets a car that hung on its cable until now hang on, with its tilt, when another side runs it
     * from now on. Only that side knew the ground from which it was lifted, so this one looks for
     * it. A car that is over the edge already stands there.
     *
     * @param vehicle the vehicle
     * @param car the new state of the car; it is changed
     */
    public static void hangOn(VehicleEntity vehicle, CarState car) {
        VehicleEntity puller = VehicleWinch.puller(vehicle);
        VehicleKind kind = puller == null ? vehicle.kind() : puller.kind();
        double down = VehicleTerrain.wayDown(vehicle, kind.handling().extras().winchRange());
        if (down > WinchRule.ON_THE_BANK) {
            WinchRule.hangOn(car.winch, car, vehicle.getY() - down, isHookedAtTheTail(vehicle));
            car.airPitch = -vehicle.getXRot();
        }
    }

    /** Lets a car that is in the air for everybody else fly on with its tilt. */
    private static void flyOn(VehicleEntity vehicle) {
        if (vehicle.flag(CarModel.AIR)) {
            CarModel.flyOn(
                    vehicle.car(),
                    -vehicle.getXRot(),
                    vehicle.roll(),
                    vehicle.flag(CarModel.SIDE_FALL));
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
        vehicle.drive.owedTurn = 0.0;
        vehicle.drive.riderTurn = 0.0F;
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

        /** A flying car before its step: where the world is not loaded, nothing of it counts. */
        private final CarState flight = new CarState();

        /** The vehicles that {@link VehicleSlipstream} looks at; empty between two searches. */
        final List<VehicleEntity> vehiclesNear = new ArrayList<>();

        private final StateSender sender = new StateSender();

        /** Whether the other side ran the car in the last tick; its car state is old then. */
        private boolean followed;

        /** The place after the last tick of the local driver. */
        private Vec3 leftAt = Vec3.ZERO;

        /**
         * The {@link #GO_KEYS} that the driver of a fixed car held in the last tick, on his client.
         */
        private int goKeysHeld;

        /** The way that a followed car went here in the last tick. */
        private double drawnX;

        private double drawnZ;

        /** The turn in degrees that the riders have not made yet, and the one of this tick. */
        private double owedTurn;

        private float riderTurn;

        private void turnRiders(VehicleEntity vehicle, CarState car) {
            owedTurn += Math.toDegrees(car.oldHeading - car.heading);
            double turn =
                    CarModel.riderTurn(
                            owedTurn, vehicle.kind().handling(), vehicle.spec().wheelbase());
            owedTurn -= turn;
            riderTurn = (float) turn;
        }
    }
}
