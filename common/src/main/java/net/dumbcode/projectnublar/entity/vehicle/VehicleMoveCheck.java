package net.dumbcode.projectnublar.entity.vehicle;

import java.util.UUID;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarSpace;
import net.dumbcode.projectnublar.entity.vehicle.rule.MoveGuard;
import net.dumbcode.projectnublar.entity.vehicle.rule.VehicleHandling;
import net.dumbcode.projectnublar.network.s2c.VehicleCorrectionPayload;
import net.dumbcode.projectnublar.platform.Services;
import net.minecraft.network.protocol.game.ServerboundMoveVehiclePacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The server's guard over a vehicle that a player's client drives: it takes a move that an honest
 * game can make and sets every other one back.
 *
 * <p>The client owns how the car drives, as with a vanilla boat. The guard never drives the car
 * again; it holds four gross limits: the way and the turn over time, the room at the new place and
 * on the way to it, the height above the last ground, and a place that exists. Server thread only.
 */
public final class VehicleMoveCheck {
    /**
     * The most that one packet moves a car up or down, in blocks. A client sends one packet per
     * tick, and in a tick the fastest launch with a climbed ledge gives 2.4 and the deepest hold on
     * falling ground 2. It bounds how many blocks one packet makes the server read.
     */
    private static final double MAX_HEIGHT_CHANGE = 4.0;

    /** The lowest and the highest pitch that a car has in the air, in degrees. */
    private static final float MIN_PITCH = -45.0F;

    private static final float MAX_PITCH = 50.0F;

    /** The two sides of a sum that rounding makes unequal. */
    private static final double ROUNDING = 1.0E-6;

    private static final double TICKS_PER_SECOND = 20.0;

    private VehicleMoveCheck() {
        throw new AssertionError("No instances");
    }

    /**
     * Takes or refuses a move that the driver's client sent. A move that is taken is done
     * afterwards, with the sections, the driver, the fall and the contacts. A refused one changes
     * nothing, and the driver's client is told where the vehicle stands.
     *
     * @param vehicle the vehicle
     * @param driver the player behind the wheel
     * @param packet the wanted place; not checked yet
     * @return the way that the vehicle has moved, or null when the move was refused
     */
    public static @Nullable Vec3 handle(
            VehicleEntity vehicle, ServerPlayer driver, ServerboundMoveVehiclePacket packet) {
        State state = vehicle.moveCheck;
        state.follow(vehicle, driver);

        Vec3 place = packet.position();
        float yaw = Mth.wrapDegrees(packet.yRot());
        if (!isFinite(place) || !state.pay(vehicle, place, yaw) || !isSane(vehicle, place)) {
            return refuse(vehicle, driver);
        }

        float pitch = Mth.wrapDegrees(packet.xRot());
        if (yaw == vehicle.getYRot() && place.equals(vehicle.position())) {
            return stay(vehicle, driver, pitch);
        }

        VehicleMover.Surroundings around = VehicleMover.surroundings();
        around.setBoxes(vehicle, vehicle.getYRot(), yaw);
        AABB region = regionOf(vehicle, place, yaw, around);
        if (!around.collectBlocks(vehicle.level(), vehicle, region)) {
            return refuse(vehicle, driver);
        }
        around.collectVehicles(vehicle.level(), vehicle, region);
        int walls = around.space.solids();

        // A car can stand on an animal's back, but no animal is a wall to the guard: the client
        // sees it at another place than the server does.
        around.collectStoppers(vehicle, region);
        around.space.at(place.x, place.y, place.z);
        boolean stands = around.space.stands(around.after);
        around.space.keepFirst(walls);
        if (!state.isLowEnough(vehicle, place.y) || !hasRoom(vehicle, place, yaw, around)) {
            return refuse(vehicle, driver);
        }
        return commit(vehicle, driver, place, yaw, pitch, stands);
    }

    /** A car at rest sends its place in each tick too: only the ground under it can be gone. */
    private static @Nullable Vec3 stay(VehicleEntity vehicle, ServerPlayer driver, float pitch) {
        Vec3 place = vehicle.position();
        float yaw = vehicle.getYRot();
        return vehicle.moveCheck.isLowEnough(vehicle, place.y)
                ? commit(
                        vehicle,
                        driver,
                        place,
                        yaw,
                        pitch,
                        VehicleMover.stands(vehicle, place.x, place.y, place.z, yaw))
                : refuse(vehicle, driver);
    }

    /** Vanilla refuses a place that is no number, but takes an infinite one. */
    private static boolean isFinite(Vec3 place) {
        return Double.isFinite(place.x) && Double.isFinite(place.y) && Double.isFinite(place.z);
    }

    /** A car that a shrinking border has left outside may drive back in. */
    private static boolean isSane(VehicleEntity vehicle, Vec3 place) {
        WorldBorder border = vehicle.level().getWorldBorder();
        return Math.abs(place.y - vehicle.getY()) <= MAX_HEIGHT_CHANGE
                && (border.isWithinBounds(place.x, place.z)
                        || !border.isWithinBounds(vehicle.getX(), vehicle.getZ()));
    }

    /** Returns the region of the old and the new pose and of every way between them. */
    private static AABB regionOf(
            VehicleEntity vehicle, Vec3 place, float yaw, VehicleMover.Surroundings around) {
        around.coverMove(
                vehicle.getX(),
                vehicle.getZ(),
                place.x,
                place.z,
                VehicleMover.swingX(vehicle.spec(), vehicle.getYRot(), yaw),
                VehicleMover.swingZ(vehicle.spec(), vehicle.getYRot(), yaw));
        return around.region(
                Math.min(place.y, vehicle.getY()) - CarSpace.GROUND_REACH,
                Math.max(place.y, vehicle.getY() + VehicleSpec.STEP_HEIGHT) + around.highest());
    }

    // ---- Room ----

    /**
     * Returns whether the vehicle has room at the new pose and could get there. What it stands in
     * already does not count: when a door has closed on a car, its driver can still drive out.
     */
    private static boolean hasRoom(
            VehicleEntity vehicle, Vec3 place, float yaw, VehicleMover.Surroundings around) {
        if (canGo(vehicle, place, yaw, around)) {
            return true;
        }
        around.space.at(vehicle.getX(), vehicle.getY(), vehicle.getZ());
        return around.space.dropOverlapping(around.before, MoveGuard.MARGIN)
                && canGo(vehicle, place, yaw, around);
    }

    /** Tries the two ways in which {@link VehicleMover#move} brings a car to a pose. */
    private static boolean canGo(
            VehicleEntity vehicle, Vec3 place, float yaw, VehicleMover.Surroundings around) {
        CarSpace space = around.space;
        space.at(place.x, place.y, place.z);
        if (!space.isFree(around.after, MoveGuard.MARGIN)) {
            return false;
        }
        double wayY = place.y - vehicle.getY();
        return MoveGuard.couldArrive(
                        space,
                        around.after,
                        rearWayX(vehicle, place, yaw),
                        wayY,
                        rearWayZ(vehicle, place, yaw),
                        VehicleSpec.STEP_HEIGHT)
                || (yaw != vehicle.getYRot()
                        && MoveGuard.couldArrive(
                                space,
                                around.before,
                                place.x - vehicle.getX(),
                                wayY,
                                place.z - vehicle.getZ(),
                                VehicleSpec.STEP_HEIGHT));
    }

    // ---- The answer ----

    /** Does what vanilla does after a good move, then what the vehicle itself needs. */
    private static Vec3 commit(
            VehicleEntity vehicle,
            ServerPlayer driver,
            Vec3 place,
            float yaw,
            float pitch,
            boolean stands) {
        Vec3 from = vehicle.position();
        float fromYaw = vehicle.getYRot();
        State state = vehicle.moveCheck;
        state.speed = speed(vehicle, place, yaw);
        state.ticksSinceMove = 0;

        vehicle.absSnapTo(place.x, place.y, place.z, yaw, Mth.clamp(pitch, MIN_PITCH, MAX_PITCH));
        vehicle.placeSections();
        keepOnSeat(vehicle, driver);
        driver.level().getChunkSource().move(driver);
        Vec3 way = vehicle.position().subtract(from);
        vehicle.setOnGroundWithMovement(stands, way);
        driver.checkMovementStatistics(way.x, way.y, way.z);

        double fall = state.moved(vehicle, stands);
        if (fall > 0.0) {
            VehicleRiders.fell(vehicle, fall);
        }
        VehicleContacts.moved(vehicle, from, fromYaw, state.speed);
        return way;
    }

    /** Returns the signed speed of the rear point on the way to a pose, in blocks per second. */
    private static double speed(VehicleEntity vehicle, Vec3 place, float yaw) {
        double wayX = rearWayX(vehicle, place, yaw);
        double wayZ = rearWayZ(vehicle, place, yaw);
        double ahead =
                wayX * VehicleSpec.offsetX(1.0, 0.0, yaw)
                        + wayZ * VehicleSpec.offsetZ(1.0, 0.0, yaw);
        double way = Math.sqrt(wayX * wayX + wayZ * wayZ);
        double speed = way * TICKS_PER_SECOND / Math.max(1, vehicle.moveCheck.ticksSinceMove);
        return ahead < 0.0 ? -speed : speed;
    }

    private static double rearWayX(VehicleEntity vehicle, Vec3 place, float yaw) {
        return place.x
                - vehicle.getX()
                - VehicleMover.swingX(vehicle.spec(), vehicle.getYRot(), yaw);
    }

    private static double rearWayZ(VehicleEntity vehicle, Vec3 place, float yaw) {
        return place.z
                - vehicle.getZ()
                - VehicleMover.swingZ(vehicle.spec(), vehicle.getYRot(), yaw);
    }

    /**
     * Sets a move back. Vanilla's own correction packet cannot tell a client its yaw, so the mod
     * sends one of its own, at most once per vehicle and tick.
     */
    private static @Nullable Vec3 refuse(VehicleEntity vehicle, ServerPlayer driver) {
        State state = vehicle.moveCheck;
        state.setBack(vehicle);
        keepOnSeat(vehicle, driver);
        if (!state.corrected) {
            state.corrected = true;
            Services.NETWORK.sendToPlayer(
                    driver,
                    new VehicleCorrectionPayload(
                            vehicle.getId(),
                            vehicle.getX(),
                            vehicle.getY(),
                            vehicle.getZ(),
                            vehicle.getYRot(),
                            vehicle.getXRot()));
        }
        return null;
    }

    /**
     * Puts the driver on his seat at once, as NeoForge does for vanilla's vehicles, and leaves
     * alone where he looks.
     */
    private static void keepOnSeat(VehicleEntity vehicle, ServerPlayer driver) {
        Vec3 before = driver.position();
        float yaw = driver.getYRot();
        float pitch = driver.getXRot();
        float headYaw = driver.getYHeadRot();
        vehicle.positionRider(driver);
        driver.setYRot(yaw);
        driver.setXRot(pitch);
        driver.setYHeadRot(headYaw);
        driver.xo = before.x;
        driver.yo = before.y;
        driver.zo = before.z;
    }

    // ---- Called by the rest of the vehicle ----

    /**
     * Fills the allowances of one server tick.
     *
     * @param vehicle the vehicle
     */
    public static void serverTick(VehicleEntity vehicle) {
        State state = vehicle.moveCheck;
        if (state.driver == null) {
            return;
        }
        Player driver = vehicle.driver();
        if (driver == null || !driver.getUUID().equals(state.driver)) {
            state.forgetDriver();
            return;
        }
        state.fill(vehicle, 1);
        state.ticksSinceMove++;
        state.corrected = false;
    }

    /**
     * Returns the speed that the server measured at the last move it took, in blocks per second;
     * below 0 in reverse. It is 0 for a new driver until his first move is taken, and still the
     * last speed at the moment in which a driver gets out.
     *
     * @param vehicle the vehicle
     */
    public static double lastSpeed(VehicleEntity vehicle) {
        return vehicle.moveCheck.speed;
    }

    /** What this class keeps for one vehicle, in the field {@code moveCheck} of the vehicle. */
    static final class State {
        /** The player whose moves this state is about; null = no client drives the vehicle. */
        private @Nullable UUID driver;

        /** The place that the guard knows; another one means that somebody else moved the car. */
        private @Nullable Vec3 place;

        private double speed;
        private int ticksSinceMove;

        /** Whether the driver's client was told in this tick where the vehicle stands. */
        private boolean corrected;

        /** The way in blocks and the turn in degrees that the driver may still make. */
        private double wayLeft;

        private double turnLeft;

        /** The height at which the vehicle last stood, and the moves that were taken since then. */
        private double standHeight;

        private int movesInAir;

        /** The highest place since the vehicle last stood. */
        private double highest;

        /** Whether the vehicle hangs in the air because it was set back or put there. */
        private boolean sinks;

        private double sinkHeight;
        private int sinkMoves;

        /** The handling values from which the two amounts below come. */
        private @Nullable VehicleHandling handling;

        private double wayPerTick;
        private double turnPerTick;

        /** Starts anew for another driver, and for a car that was moved by somebody else. */
        private void follow(VehicleEntity vehicle, ServerPlayer newDriver) {
            if (!newDriver.getUUID().equals(driver)) {
                forgetDriver();
                driver = newDriver.getUUID();
                fill(vehicle, NublarConfig.vehicles().serverCheckBudgetTicks());
            }
            if (!vehicle.position().equals(place)) {
                place = vehicle.position();
                stand(place.y);
                if (!vehicle.onGround()) {
                    // Nobody knows where it last stood, so it may only fall.
                    standHeight = Double.NEGATIVE_INFINITY;
                    sinkFrom(place.y);
                }
            }
        }

        private void forgetDriver() {
            driver = null;
            speed = 0.0;
            ticksSinceMove = 0;
            wayLeft = 0.0;
            turnLeft = 0.0;
        }

        /** Adds what some ticks give, up to the most that the server saves up. */
        private void fill(VehicleEntity vehicle, int ticks) {
            VehicleHandling now = vehicle.kind().handling();
            if (now != handling) {
                handling = now;
                wayPerTick = MoveGuard.wayPerTick(now);
                turnPerTick = MoveGuard.turnPerTick(now, vehicle.spec().wheelbase());
            }
            int saved = NublarConfig.vehicles().serverCheckBudgetTicks();
            wayLeft = Math.min(wayLeft + ticks * wayPerTick, saved * wayPerTick);
            turnLeft = Math.min(turnLeft + ticks * turnPerTick, saved * turnPerTick);
        }

        /**
         * Takes the way of the rear point and the turn out of what the driver has left.
         *
         * @return whether he had enough; what he had is gone in any case
         */
        private boolean pay(VehicleEntity vehicle, Vec3 to, float yaw) {
            double wayX = rearWayX(vehicle, to, yaw);
            double wayZ = rearWayZ(vehicle, to, yaw);
            double way = Math.sqrt(wayX * wayX + wayZ * wayZ);
            double turn = Math.abs(Mth.wrapDegrees(yaw - vehicle.getYRot()));
            boolean enough = way <= wayLeft + ROUNDING && turn <= turnLeft + ROUNDING;
            wayLeft = Math.max(0.0, wayLeft - way);
            turnLeft = Math.max(0.0, turnLeft - turn);
            return enough;
        }

        /** Returns whether a car that jumps, climbs or falls can be at a height by now. */
        private boolean isLowEnough(VehicleEntity vehicle, double height) {
            double launch = vehicle.kind().handling().air().airLaunchMax();
            double flight =
                    standHeight
                            + MoveGuard.ceiling(movesInAir + 1, launch)
                            + VehicleSpec.STEP_HEIGHT;
            return height <= flight + ROUNDING
                    || (sinks && height <= sinkHeight + MoveGuard.sink(sinkMoves + 1) + ROUNDING);
        }

        /**
         * Counts a move that was taken.
         *
         * @return how far the vehicle came down when it stands again after a flight, else 0
         */
        private double moved(VehicleEntity vehicle, boolean stands) {
            place = vehicle.position();
            highest = Math.max(highest, place.y);
            if (!stands) {
                movesInAir++;
                sinkMoves++;
                return 0.0;
            }
            double fall = movesInAir > 0 ? highest - place.y : 0.0;
            stand(place.y);
            return fall;
        }

        private void stand(double height) {
            standHeight = height;
            highest = height;
            movesInAir = 0;
            sinks = false;
        }

        /** After a refused move the client's car starts to fall from rest. */
        private void setBack(VehicleEntity vehicle) {
            if (!sinks && !vehicle.onGround()) {
                sinkFrom(vehicle.getY());
            }
        }

        private void sinkFrom(double height) {
            sinks = true;
            sinkHeight = height;
            sinkMoves = 0;
        }
    }
}
