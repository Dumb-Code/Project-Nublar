package net.dumbcode.projectnublar.entity.vehicle;

import java.util.UUID;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarSpace;
import net.dumbcode.projectnublar.entity.vehicle.rule.MoveGuard;
import net.dumbcode.projectnublar.entity.vehicle.rule.VehicleHandling;
import net.dumbcode.projectnublar.network.s2c.VehicleCorrectionPayload;
import net.dumbcode.projectnublar.platform.Services;
import net.minecraft.network.protocol.game.ServerboundMoveVehiclePacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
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

    /**
     * The most moves that are looked at in one server tick; the rest is dropped unread. The
     * allowance never pays for so many moves of an honest car at top speed.
     */
    private static final int MAX_MOVES_PER_TICK = 20;

    /** After so many ticks without a move that it took, the server knows no speed any more. */
    private static final int SPEED_LASTS_TICKS = 10;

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
        state.movesThisTick++;
        if (state.movesThisTick > MAX_MOVES_PER_TICK && !state.ownsTheWorld) {
            return null;
        }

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
        // A car can stand on an animal's back, but no animal is a wall to the guard: the client
        // sees it at another place than the server does.
        int walls = around.collectStoppersApart(vehicle, region);
        around.space.at(place.x, place.y, place.z);
        boolean stands = around.space.isHeld(around.after);
        around.space.keepFirst(walls);
        if (!state.isLowEnough(place.y, stands) || !hasRoom(vehicle, place, yaw, around)) {
            return refuse(vehicle, driver);
        }
        return commit(vehicle, driver, place, yaw, pitch, stands);
    }

    /** A car at rest sends its place in each tick too: only the ground under it can be gone. */
    private static @Nullable Vec3 stay(VehicleEntity vehicle, ServerPlayer driver, float pitch) {
        Vec3 place = vehicle.position();
        float yaw = vehicle.getYRot();
        boolean stands = VehicleMover.isHeld(vehicle);
        return vehicle.moveCheck.isLowEnough(place.y, stands)
                ? commit(vehicle, driver, place, yaw, pitch, stands)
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

    /**
     * Tries the ways in which {@link VehicleMover#move} brings a car to a pose: it turns and then
     * moves, or it moves and then turns. After that it can still come down onto falling ground.
     */
    private static boolean canGo(
            VehicleEntity vehicle, Vec3 place, float yaw, VehicleMover.Surroundings around) {
        CarSpace space = around.space;
        CarSpace.Boxes before = around.before;
        CarSpace.Boxes after = around.after;
        space.at(place.x, place.y, place.z);
        if (!space.isFree(after, MoveGuard.MARGIN)) {
            return false;
        }
        Vec3 way = place.subtract(vehicle.position());
        double rearX = rearWayX(vehicle, place, yaw);
        double rearZ = rearWayZ(vehicle, place, yaw);
        double climb = VehicleSpec.STEP_HEIGHT;
        return MoveGuard.couldArrive(space, after, after, rearX, way.y, rearZ, climb)
                || (yaw != vehicle.getYRot()
                        && (MoveGuard.couldArrive(space, before, before, way.x, way.y, way.z, climb)
                                || MoveGuard.couldArrive(
                                        space, before, after, way.x, way.y, way.z, climb)));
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
        // One packet can hold the way of many ticks. That is no speed that a car can have.
        state.speed = Math.clamp(speed(vehicle, place, yaw), -state.guardSpeed, state.guardSpeed);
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
     * Does what belongs to one server tick: it fills the allowances, and it lets a car fall whose
     * driver has kept it in the air for too long with no move that the guard took.
     *
     * @param vehicle the vehicle
     */
    public static void serverTick(VehicleEntity vehicle) {
        State state = vehicle.moveCheck;
        state.fill(vehicle);
        state.movesThisTick = 0;
        state.corrected = false;
        if (!vehicle.isClientAuthoritative()
                || !(vehicle.driver() instanceof ServerPlayer driver)) {
            // A driver who has died is still on his seat. The server takes his car over later in
            // this tick and needs his last speed; in the next tick it is gone.
            double speed = state.driver == null ? 0.0 : lastSpeed(vehicle);
            state.forgetDriver();
            state.speed = speed;
            state.rollOn(vehicle);
            return;
        }

        state.follow(vehicle, driver);
        state.ticksSinceMove++;
        state.silentTicks++;
        if (state.ownsTheWorld) {
            return;
        }
        int spare = NublarConfig.vehicles().serverCheckBudgetTicks();
        if (!vehicle.onGround()) {
            state.flight.tick(spare, isInWater(vehicle));
        }
        if (state.silentTicks > spare) {
            letFall(vehicle, state);
        }
    }

    /**
     * Lets a car fall from rest by one tick, as it falls with nobody at the wheel. Its driver's
     * game is silent, or sends only places that the guard refuses. The next move that is refused
     * tells it where the car is.
     */
    private static void letFall(VehicleEntity vehicle, State state) {
        boolean stood = vehicle.onGround();
        state.fallSpeed = stood ? 0.0 : MoveGuard.fall(state.fallSpeed, isInWater(vehicle));
        VehicleMover.move(
                vehicle, new Vec3(0.0, state.fallSpeed, 0.0), vehicle.getYRot(), state.fallen);
        state.place = vehicle.position();
        if (vehicle.onGround() && !stood) {
            VehicleRiders.fell(vehicle, state.land(vehicle));
        }
    }

    /** The server knows the water of the last tick, and a move can have come into it since. */
    private static boolean isInWater(VehicleEntity vehicle) {
        return vehicle.isInWater()
                || vehicle.level().getFluidState(vehicle.blockPosition()).is(FluidTags.WATER);
    }

    /**
     * Returns the speed that the server measured at the last move it took, in blocks per second;
     * below 0 in reverse. It is never above the guard speed, and 0 when that move is more than 10
     * ticks old: the car stands for everybody then. It is 0 for a new driver until his first move
     * is taken, and still the last speed at the moment in which a driver gets out.
     *
     * @param vehicle the vehicle
     */
    public static double lastSpeed(VehicleEntity vehicle) {
        State state = vehicle.moveCheck;
        return state.ticksSinceMove > SPEED_LASTS_TICKS ? 0.0 : state.speed;
    }

    /** What this class keeps for one vehicle, in the field {@code moveCheck} of the vehicle. */
    static final class State {
        /** The player whose moves this state is about; null = no client drives the vehicle. */
        private @Nullable UUID driver;

        /** Whether the server is this driver's own single-player world. */
        private boolean ownsTheWorld;

        /** The place that the guard knows; another one means that somebody else moved the car. */
        private @Nullable Vec3 place;

        private double speed;
        private int ticksSinceMove;
        private int movesThisTick;

        /**
         * The ticks with a driver and with no move that was taken, since the car stood. A new
         * driver goes on with them: else a change of seats would hold a silent car in the air.
         */
        private int silentTicks;

        /** Whether the driver's client was told in this tick where the vehicle stands. */
        private boolean corrected;

        /**
         * The way in blocks and the turn in degrees that the vehicle may still make. They belong to
         * the vehicle: a new driver gets what the last one has left.
         */
        private double wayLeft;

        private double turnLeft;

        /** How high the vehicle can be, and the highest place since it last stood. */
        private final MoveGuard.Flight flight = new MoveGuard.Flight();

        private double highest;

        /** Whether it was set back in the air. Until it stands it has no more way than at rest. */
        private boolean setBackInTheAir;

        /** The vertical speed of a car that the server lets fall. */
        private double fallSpeed;

        private final VehicleMover.Result fallen = new VehicleMover.Result();

        /** The handling values from which the amounts below come. */
        private @Nullable VehicleHandling handling;

        private double guardSpeed;
        private double wayPerTick;
        private double wayFromRest;
        private double turnPerTick;

        /** Starts anew for another driver, and goes along with a car that somebody else moved. */
        private void follow(VehicleEntity vehicle, ServerPlayer newDriver) {
            readHandling(vehicle);
            boolean takesOver = !newDriver.getUUID().equals(driver);
            if (takesOver) {
                forgetDriver();
                driver = newDriver.getUUID();
                ownsTheWorld =
                        newDriver.level().getServer().isSingleplayerOwner(newDriver.nameAndId());
            }
            if (!takesOver && vehicle.position().equals(place)) {
                return;
            }
            // A piston, a teleport and a vehicle that has just come into the level do not say
            // whether it stands.
            if (!vehicle.onGround() && VehicleMover.isHeld(vehicle)) {
                vehicle.setOnGround(true);
            }
            goAlong(vehicle, takesOver);
        }

        /**
         * Goes along with a car that the server runs, tick by tick. So its way is paid and its
         * flight goes on, and a player who leaves the wheel and comes back has won nothing.
         */
        private void rollOn(VehicleEntity vehicle) {
            if (vehicle.onGround() && !flight.isInTheAir() && vehicle.position().equals(place)) {
                return;
            }
            goAlong(vehicle, false);
            if (!vehicle.onGround()) {
                boolean inWater = isInWater(vehicle);
                flight.move(inWater);
                flight.tick(NublarConfig.vehicles().serverCheckBudgetTicks(), inWater);
            }
        }

        /**
         * Takes the place to which somebody else has brought the car since the last tick.
         *
         * <p>A teleport starts anew. It is told from driving by its way in that one tick: no car
         * that the server runs goes farther than the guard speed in a tick, or higher or lower than
         * {@link #MAX_HEIGHT_CHANGE}. A trip through a portal makes a new vehicle with a new state.
         * A shorter teleport counts as driving and is paid.
         *
         * <p>In the air a fall from rest that runs goes on, whoever sits down at the wheel. Only
         * for a car that somebody has lifted above it does another one begin.
         */
        private void goAlong(VehicleEntity vehicle, boolean newDriver) {
            Vec3 from = place;
            Vec3 now = vehicle.position();
            place = now;
            boolean anew = from == null || isTeleport(from, now);
            if (!anew) {
                wayLeft = Math.max(0.0, wayLeft - now.subtract(from).horizontalDistance());
            }
            if (vehicle.onGround()) {
                stand(vehicle);
                return;
            }
            boolean lifted =
                    !anew && now.y > from.y && !flight.allows(now.y, VehicleSpec.STEP_HEIGHT);
            int time = NublarConfig.vehicles().serverCheckBudgetTicks();
            if (anew || lifted) {
                flight.fallFrom(now.y);
                highest = now.y;
                setBackInTheAir = false;
                silentTicks = 0;
            } else if (newDriver && flight.changeDriver(now.y, time)) {
                highest = now.y;
                silentTicks = -time;
            }
        }

        private boolean isTeleport(Vec3 from, Vec3 to) {
            return to.subtract(from).horizontalDistance() > wayPerTick + ROUNDING
                    || Math.abs(to.y - from.y) > MAX_HEIGHT_CHANGE;
        }

        private void forgetDriver() {
            driver = null;
            ownsTheWorld = false;
            speed = 0.0;
            ticksSinceMove = 0;
            corrected = false;
        }

        /**
         * Takes over the amounts of the handling values. A new vehicle, and one whose values the
         * server owner has just changed, has all that can be saved up.
         */
        private void readHandling(VehicleEntity vehicle) {
            VehicleHandling now = vehicle.kind().handling();
            if (now == handling) {
                return;
            }
            handling = now;
            guardSpeed = MoveGuard.guardSpeed(now);
            wayPerTick = MoveGuard.wayPerTick(now);
            wayFromRest = MoveGuard.wayFromRest(now);
            turnPerTick = MoveGuard.turnPerTick(now, vehicle.spec().wheelbase());
            int saved = NublarConfig.vehicles().serverCheckBudgetTicks();
            wayLeft = saved * wayPerTick;
            turnLeft = saved * turnPerTick;
        }

        /** Adds what one server tick gives, up to the most that the server saves up. */
        private void fill(VehicleEntity vehicle) {
            readHandling(vehicle);
            MinecraftServer server = vehicle.level().getServer();
            double ticks =
                    server == null
                            ? 1.0
                            : MoveGuard.ticksOfDriving(
                                    server.getCurrentSmoothedTickTime(),
                                    server.tickRateManager().millisecondsPerTick());
            int saved = NublarConfig.vehicles().serverCheckBudgetTicks();
            double way = setBackInTheAir ? wayFromRest : wayPerTick;
            wayLeft = Math.min(wayLeft + ticks * way, saved * way);
            turnLeft = Math.min(turnLeft + ticks * turnPerTick, saved * turnPerTick);
        }

        /**
         * Takes the way of the rear point and the turn out of what the vehicle has left. The owner
         * of a single-player world pays nothing, as in vanilla: when his own computer stops for a
         * moment, all his moves come at once. His limit is the size of one move.
         *
         * @return whether there was enough; what was left is gone in any case
         */
        private boolean pay(VehicleEntity vehicle, Vec3 to, float yaw) {
            double wayX = rearWayX(vehicle, to, yaw);
            double wayZ = rearWayZ(vehicle, to, yaw);
            double way = Math.sqrt(wayX * wayX + wayZ * wayZ);
            if (ownsTheWorld) {
                return way <= NublarConfig.vehicles().serverCheckBudgetTicks() * wayPerTick;
            }
            double turn = Math.abs(Mth.wrapDegrees(yaw - vehicle.getYRot()));
            boolean enough = way <= wayLeft + ROUNDING && turn <= turnLeft + ROUNDING;
            wayLeft = Math.max(0.0, wayLeft - way);
            turnLeft = Math.max(0.0, turnLeft - turn);
            return enough;
        }

        /**
         * Returns whether a car that jumps, climbs or falls can be at a height by now. A car that
         * was set back in the air falls, so a ledge can lift it only when it stands there.
         */
        private boolean isLowEnough(double height, boolean stands) {
            boolean climbs = stands || !flight.fallsFromRest();
            return flight.allows(height, climbs ? VehicleSpec.STEP_HEIGHT : 0.0);
        }

        /**
         * Counts a move that was taken.
         *
         * @return how far the vehicle came down when it stands again after a flight, else 0
         */
        private double moved(VehicleEntity vehicle, boolean stands) {
            place = vehicle.position();
            fallSpeed = 0.0;
            silentTicks = 0;
            if (stands) {
                return land(vehicle);
            }
            highest = Math.max(highest, place.y);
            flight.move(isInWater(vehicle));
            return 0.0;
        }

        /** Ends a flight, and returns how far the vehicle came down in it, or 0 without one. */
        private double land(VehicleEntity vehicle) {
            double fall = flight.isInTheAir() ? highest - vehicle.getY() : 0.0;
            stand(vehicle);
            return Math.max(0.0, fall);
        }

        private void stand(VehicleEntity vehicle) {
            highest = vehicle.getY();
            flight.stand(highest, vehicle.kind().handling().air().airLaunchMax());
            setBackInTheAir = false;
            fallSpeed = 0.0;
            silentTicks = 0;
        }

        /**
         * After a refused move the client's car stands still where the server has it. In the air it
         * then falls from rest, and has no way that was saved up.
         */
        private void setBack(VehicleEntity vehicle) {
            if (vehicle.onGround()) {
                return;
            }
            wayLeft = 0.0;
            setBackInTheAir = true;
            if (!flight.fallsFromRest()) {
                flight.fallFrom(vehicle.getY());
            }
        }
    }
}
