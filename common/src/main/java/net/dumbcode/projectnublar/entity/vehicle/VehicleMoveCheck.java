package net.dumbcode.projectnublar.entity.vehicle;

import java.util.UUID;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarModel;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarSpace;
import net.dumbcode.projectnublar.entity.vehicle.rule.MoveGuard;
import net.dumbcode.projectnublar.entity.vehicle.rule.VehicleHandling;
import net.dumbcode.projectnublar.entity.vehicle.rule.WinchRule;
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

    /**
     * The pitches with which a car points its nose highest and lowest in the air, in degrees. The
     * car model counts up as above 0, and an entity counts down so.
     */
    static final float MIN_PITCH = (float) -CarModel.HIGHEST_PITCH;

    static final float MAX_PITCH = (float) -CarModel.LOWEST_PITCH;

    /**
     * For so many ticks a client can go on with a cable that has let go. The news needs up to 250
     * ms, the car falls for up to 12 ticks, the game can stand still for a second just then, and
     * the next move needs 250 ms back.
     */
    private static final int CABLE_NEWS_TICKS = 45;

    /** So many moves after a slide off an edge the rest of it has run out. */
    private static final int SLIDE_MOVES = 10;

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
        if (!isFinite(place)
                || !state.pay(vehicle, place, yaw)
                || !isSane(vehicle, place)
                || VehicleWinch.tearsTheCable(vehicle, place, yaw)) {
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
        if (!state.isLowEnough(vehicle, place, yaw, stands)
                || !hasRoom(vehicle, place, yaw, around)) {
            return refuse(vehicle, driver);
        }
        return commit(vehicle, driver, place, yaw, pitch, stands);
    }

    /** A car at rest sends its place in each tick too: only the ground under it can be gone. */
    private static @Nullable Vec3 stay(VehicleEntity vehicle, ServerPlayer driver, float pitch) {
        Vec3 place = vehicle.position();
        float yaw = vehicle.getYRot();
        boolean stands = VehicleMover.isHeld(vehicle);
        return vehicle.moveCheck.isLowEnough(vehicle, place, yaw, stands)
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
        double rearX = rearWayX(vehicle, place, yaw);
        double rearZ = rearWayZ(vehicle, place, yaw);
        around.coverMove(
                vehicle.getX(),
                vehicle.getZ(),
                place.x,
                place.z,
                VehicleMover.swingX(vehicle.spec(), vehicle.getYRot(), yaw),
                VehicleMover.swingZ(vehicle.spec(), vehicle.getYRot(), yaw));
        int parts = turnParts(vehicle, yaw);
        for (int part = 1; part < parts; part++) {
            float between = yawBetween(vehicle, yaw, part, parts);
            around.setBetween(between);
            double x = vehicle.getX() + swingX(vehicle, between);
            double z = vehicle.getZ() + swingZ(vehicle, between);
            around.cover(around.between, x, z);
            around.cover(around.between, x + rearX, z + rearZ);
        }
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
        if (canGo(vehicle, place, yaw, around) && couldTurn(vehicle, place, yaw, around)) {
            return true;
        }
        around.space.at(vehicle.getX(), vehicle.getY(), vehicle.getZ());
        return around.space.dropOverlapping(around.before, MoveGuard.MARGIN)
                && canGo(vehicle, place, yaw, around)
                && couldTurn(vehicle, place, yaw, around);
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

    /**
     * Returns whether the body had room at the headings between the old one and the new one. One
     * move with the turn of some ticks leaves them out, and with them a post beside the car, which
     * its nose or its tail would hit. The turn of one tick has none, as in {@link
     * VehicleMover#move}.
     *
     * <p>Nobody knows how far the rear point was at each heading. It counts when the body had room
     * with that point at the start, at the end or as far on as the turn, at one of the two heights.
     */
    private static boolean couldTurn(
            VehicleEntity vehicle, Vec3 place, float yaw, VehicleMover.Surroundings around) {
        double rearX = rearWayX(vehicle, place, yaw);
        double rearZ = rearWayZ(vehicle, place, yaw);
        int parts = turnParts(vehicle, yaw);
        for (int part = 1; part < parts; part++) {
            float between = yawBetween(vehicle, yaw, part, parts);
            around.setBetween(between);
            double x = vehicle.getX() + swingX(vehicle, between);
            double z = vehicle.getZ() + swingZ(vehicle, between);
            double share = (double) part / parts;
            if (!isFreeBetween(vehicle, place, x, z, around)
                    && !isFreeBetween(vehicle, place, x + rearX, z + rearZ, around)
                    && !isFreeBetween(
                            vehicle, place, x + share * rearX, z + share * rearZ, around)) {
                return false;
            }
        }
        return true;
    }

    /** Tries the boxes of the way at the height of the old place and of the new one. */
    private static boolean isFreeBetween(
            VehicleEntity vehicle,
            Vec3 place,
            double x,
            double z,
            VehicleMover.Surroundings around) {
        CarSpace space = around.space;
        return space.at(x, place.y, z).isFree(around.between, MoveGuard.MARGIN)
                || space.at(x, vehicle.getY(), z).isFree(around.between, MoveGuard.MARGIN);
    }

    private static int turnParts(VehicleEntity vehicle, float yaw) {
        return MoveGuard.turnParts(
                Mth.wrapDegrees(yaw - vehicle.getYRot()), vehicle.moveCheck.turnPerTick);
    }

    private static float yawBetween(VehicleEntity vehicle, float yaw, int part, int parts) {
        return vehicle.getYRot() + Mth.wrapDegrees(yaw - vehicle.getYRot()) * part / parts;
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
        double measured =
                Math.clamp(speed(vehicle, place, yaw), -state.guardSpeed, state.guardSpeed);
        boolean stepsBack = state.stepsBackToTheDriver(measured);
        state.measure(measured);
        state.ticksSinceMove = 0;
        boolean moves = yaw != fromYaw || !place.equals(from);

        vehicle.absSnapTo(place.x, place.y, place.z, yaw, Mth.clamp(pitch, MIN_PITCH, MAX_PITCH));
        vehicle.placeSections();
        if (state.looksForAnEdge(moves) && stands && VehicleTerrain.hangsOnAnEdge(vehicle)) {
            state.slideMoves = SLIDE_MOVES;
        }
        keepOnSeat(vehicle, driver);
        driver.level().getChunkSource().move(driver);
        Vec3 way = vehicle.position().subtract(from);
        vehicle.setOnGroundWithMovement(stands, way);
        driver.checkMovementStatistics(way.x, way.y, way.z);

        double fall = state.moved(vehicle, stands);
        if (fall > 0.0) {
            VehicleRiders.fell(vehicle, fall);
        }
        if (!stepsBack) {
            VehicleContacts.moved(vehicle, from, fromYaw, state.speed);
        }
        // A burst of late moves passes the plates and portals one by one, as moves in time do.
        vehicle.pressBlocksOnTheWay();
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
        return place.x - vehicle.getX() - swingX(vehicle, yaw);
    }

    private static double rearWayZ(VehicleEntity vehicle, Vec3 place, float yaw) {
        return place.z - vehicle.getZ() - swingZ(vehicle, yaw);
    }

    /** Returns the way that the place goes when the vehicle turns about its rear point. */
    private static double swingX(VehicleEntity vehicle, float yaw) {
        return VehicleMover.swingX(vehicle.spec(), vehicle.getYRot(), yaw);
    }

    private static double swingZ(VehicleEntity vehicle, float yaw) {
        return VehicleMover.swingZ(vehicle.spec(), vehicle.getYRot(), yaw);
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
        state.watchTheCable(vehicle);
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
        if (!vehicle.onGround()) {
            state.countTick(isInWater(vehicle));
        }
        if (state.silentTicks > NublarConfig.vehicles().serverCheckBudgetTicks()
                && !state.canHang(vehicle.getY())) {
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
        double before = state.fallSpeed;
        state.fallSpeed = stood ? 0.0 : MoveGuard.fall(before, isInWater(vehicle));
        VehicleMover.move(
                vehicle, new Vec3(0.0, state.fallSpeed, 0.0), vehicle.getYRot(), state.fallen);
        if (state.fallen.waits) {
            // It does not fall where the world is not loaded, so it gets no faster either.
            state.fallSpeed = before;
        }
        state.place = vehicle.position();
        if (vehicle.onGround() && !stood) {
            VehicleRiders.fell(vehicle, state.land(vehicle));
        }
    }

    /**
     * Counts how far a car comes down that the server runs, after its move of this tick. It is the
     * same count as for a car that a client drives, so nobody ends a fall by leaving the wheel.
     *
     * @param vehicle the vehicle
     * @param stands whether it stands now
     * @return how far it came down when it stands again after a flight, else 0
     */
    static double fallen(VehicleEntity vehicle, boolean stands) {
        State state = vehicle.moveCheck;
        if (stands) {
            return state.land(vehicle);
        }
        state.countHeight(vehicle);
        return 0.0;
    }

    /** The server knows the water of the last tick, and a move can have come into it since. */
    private static boolean isInWater(VehicleEntity vehicle) {
        return vehicle.isInWater()
                || vehicle.level().getFluidState(vehicle.blockPosition()).is(FluidTags.WATER);
    }

    /**
     * Returns the speed that the server measured at the last move it took, in blocks per second;
     * below 0 in reverse. It is never above the guard speed, and 0 when that move is more than 10
     * ticks old: the car stands for everybody then. For a new driver it is the speed that the car
     * had, until his first move tells more ({@link MoveGuard#firstSpeed}), and it is still the last
     * speed at the moment in which a driver gets out. The way to the side of a car that slides off
     * an edge is no speed.
     *
     * @param vehicle the vehicle
     */
    public static double lastSpeed(VehicleEntity vehicle) {
        return vehicle.moveCheck.lastSpeed();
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

        /** Whether a new driver has the wheel, of whom the guard has taken no move yet. */
        private boolean awaitsFirstMove;

        /** For so many moves a slide off an edge can still be a part of the way. */
        private int slideMoves;

        /** The moves at rest since the last look for an edge; below 0 there was no look yet. */
        private int restMoves = -1;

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

        /** How high the vehicle can be. */
        private final MoveGuard.Flight flight = new MoveGuard.Flight();

        /**
         * The highest place since the vehicle last stood or was in water. It belongs to the vehicle
         * and not to its driver: a change of seats does not shorten a fall.
         */
        private double highest;

        /** The height on which the vehicle stood last. Its winch lifts it from there. */
        private double stoodAt;

        /**
         * For so many ticks its cable may still hold the vehicle up. Its driver's client learns a
         * little late that the hook has let go.
         */
        private int cableTicks;

        /** The height of the hook toward which the cable has pulled last. */
        private double hookY;

        /** The speed of that cable in blocks per second, or of the vehicle's own winch. */
        private double cableSpeed;

        /**
         * The way in blocks that the vehicle may still make in the air on its cable. Below 0 it was
         * too fast for the cable, and the cable does not hold it up for a while.
         */
        private double cableWay;

        /** Whether the cable holds the vehicle at the place that the guard has looked at last. */
        private boolean hangs;

        /** How high the vehicle can be since its cable has let go; only while it has fallen. */
        private final MoveGuard.Flight drop = new MoveGuard.Flight();

        private boolean drops;

        /** Whether it was set back in the air. Until it stands it has no more way than at rest. */
        private boolean setBackInTheAir;

        /** The vertical speed of a car that the server lets fall. */
        private double fallSpeed;

        private final VehicleMover.Result fallen = new VehicleMover.Result();

        /** The handling values from which the amounts below come. */
        private @Nullable VehicleHandling handling;

        /**
         * The highest speed that the guard takes, in blocks per second. It falls no faster than the
         * speed of a car ({@link MoveGuard#nextGuardSpeed}).
         */
        private double guardSpeed;

        private double wayFromRest;
        private double turnPerTick;

        /** Starts anew for another driver, and goes along with a car that somebody else moved. */
        private void follow(VehicleEntity vehicle, ServerPlayer newDriver) {
            readHandling(vehicle);
            boolean takesOver = !newDriver.getUUID().equals(driver);
            if (takesOver) {
                double speedNow = VehicleDrive.speedHere(vehicle);
                forgetDriver();
                speed = Math.clamp(speedNow, -guardSpeed, guardSpeed);
                awaitsFirstMove = true;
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
                countMove(inWater);
                countTick(inWater);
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
                stoodAt = now.y;
                drops = false;
                setBackInTheAir = false;
                silentTicks = 0;
            } else if (newDriver && flight.changeDriver(now.y, time)) {
                silentTicks = -time;
            }
        }

        private boolean isTeleport(Vec3 from, Vec3 to) {
            return to.subtract(from).horizontalDistance() > wayPerTick() + ROUNDING
                    || Math.abs(to.y - from.y) > MAX_HEIGHT_CHANGE;
        }

        private double lastSpeed() {
            return ticksSinceMove > SPEED_LASTS_TICKS ? 0.0 : speed;
        }

        /**
         * Returns whether a move only brings a rolling car back to where its new driver has seen
         * it. Ask before {@link #measure}.
         */
        private boolean stepsBackToTheDriver(double measured) {
            return awaitsFirstMove && measured * lastSpeed() < 0.0;
        }

        /**
         * Takes the speed of a move. A car that slides off an edge has no engine, so the way that
         * it goes faster than before is its slide.
         */
        private void measure(double measured) {
            if (awaitsFirstMove) {
                awaitsFirstMove = false;
                speed = MoveGuard.firstSpeed(lastSpeed(), measured);
            } else if (slideMoves == 0 || Math.abs(measured) < Math.abs(speed)) {
                speed = measured;
            }
            slideMoves = Math.max(0, slideMoves - 1);
        }

        /**
         * Returns whether the server looks after a move whether the car lies on an edge. For a car
         * at rest it looks once in {@link #SLIDE_MOVES} moves: the answer stays the same, unless
         * somebody digs its ground away.
         *
         * @param moves whether the car has moved or turned
         */
        boolean looksForAnEdge(boolean moves) {
            restMoves = moves ? 0 : restMoves + 1;
            return restMoves % SLIDE_MOVES == 0;
        }

        private void forgetDriver() {
            driver = null;
            ownsTheWorld = false;
            awaitsFirstMove = false;
            speed = 0.0;
            ticksSinceMove = 0;
            corrected = false;
        }

        /**
         * Takes over the amounts of the handling values. A new vehicle, and one whose values the
         * server owner has just changed, has all that can be saved up. A lower guard speed comes
         * with the next ticks: the car that drives now is as fast as before.
         */
        private void readHandling(VehicleEntity vehicle) {
            VehicleHandling now = vehicle.kind().handling();
            if (now == handling) {
                return;
            }
            handling = now;
            guardSpeed = Math.max(guardSpeed, MoveGuard.guardSpeed(now));
            wayFromRest = MoveGuard.wayFromRest(now);
            turnPerTick = MoveGuard.turnPerTick(now, vehicle.spec().wheelbase());
            int saved = NublarConfig.vehicles().serverCheckBudgetTicks();
            wayLeft = saved * wayPerTick();
            turnLeft = saved * turnPerTick;
        }

        /** Returns the way of the rear point that the guard takes for one tick, in blocks. */
        private double wayPerTick() {
            return guardSpeed / TICKS_PER_SECOND;
        }

        /**
         * Returns the highest speed that the guard takes where the vehicle is. On the bottom of
         * deep water and on its cable a car can be faster than on every ground, if the server owner
         * wants it so.
         */
        private double guardSpeedHere(VehicleEntity vehicle) {
            double highest = MoveGuard.guardSpeed(handling);
            if (VehicleTerrain.isInDeepWater(vehicle)) {
                highest = Math.max(highest, MoveGuard.guardSpeedInDeepWater(handling));
            }
            if (vehicle.flag(VehicleEntity.WINCH_PULL)) {
                highest = Math.max(highest, MoveGuard.guardSpeedOfACable(winchSpeed(vehicle)));
            }
            VehicleEntity puller = VehicleWinch.puller(vehicle);
            if (puller != null) {
                highest = Math.max(highest, MoveGuard.guardSpeedOnTheTow(puller.kind().handling()));
            }
            return highest;
        }

        /**
         * Returns the highest speed that the guard takes from a vehicle whose engine has stalled:
         * that of its own cable, of the one that drags it or of a slide off an edge, and else none.
         * A hook alone is enough for a cable, because the first move of a pull or of a drag can
         * come before the server has seen the cable tight. A client can also go on for a while with
         * a cable that has let go.
         */
        private double guardSpeedInAStall(VehicleEntity vehicle) {
            double highest = slideMoves > 0 ? MoveGuard.guardSpeedOffAnEdge() : 0.0;
            if (cableTicks > 0) {
                highest = Math.max(highest, MoveGuard.guardSpeedOfACable(cableSpeed));
            }
            if (vehicle.winchBlock() != null) {
                highest = Math.max(highest, MoveGuard.guardSpeedOfACable(winchSpeed(vehicle)));
            }
            VehicleEntity puller = VehicleWinch.puller(vehicle);
            return puller == null
                    ? highest
                    : Math.max(highest, MoveGuard.guardSpeedOnTheTow(puller.kind().handling()));
        }

        /** Adds what one server tick gives, up to the most that the server saves up. */
        private void fill(VehicleEntity vehicle) {
            readHandling(vehicle);
            guardSpeed =
                    VehicleTerrain.isStalled(vehicle)
                            ? MoveGuard.nextGuardSpeedInAStall(
                                    guardSpeed, guardSpeedInAStall(vehicle))
                            : MoveGuard.nextGuardSpeed(
                                    guardSpeed,
                                    guardSpeedHere(vehicle),
                                    handling,
                                    vehicle.onGround());
            MinecraftServer server = vehicle.level().getServer();
            double ticks =
                    server == null
                            ? 1.0
                            : MoveGuard.ticksOfDriving(
                                    server.getCurrentSmoothedTickTime(),
                                    server.tickRateManager().millisecondsPerTick());
            int saved = NublarConfig.vehicles().serverCheckBudgetTicks();
            double way = setBackInTheAir ? Math.min(wayFromRest, wayPerTick()) : wayPerTick();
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
                int budget = NublarConfig.vehicles().serverCheckBudgetTicks();
                return way <= budget * wayPerTick() + ROUNDING;
            }
            double turn = Math.abs(Mth.wrapDegrees(yaw - vehicle.getYRot()));
            boolean enough = way <= wayLeft + ROUNDING && turn <= turnLeft + ROUNDING;
            wayLeft = Math.max(0.0, wayLeft - way);
            turnLeft = Math.max(0.0, turnLeft - turn);
            return enough;
        }

        /**
         * Returns whether a car that jumps, climbs, falls or hangs on its cable can be at a height
         * by now. A car that was set back in the air falls, so a ledge can lift it only when it
         * stands there.
         *
         * <p>The jump and the cable count apart. A car with a loose cable can jump from a ramp, and
         * one that has hung for a long time still falls from where its cable has let go.
         */
        private boolean isLowEnough(VehicleEntity vehicle, Vec3 to, float yaw, boolean stands) {
            boolean climbs = stands || !flight.fallsFromRest();
            hangs = isHeldByCable(vehicle, to, yaw);
            return hangs
                    || flight.allows(to.y, climbs ? VehicleSpec.STEP_HEIGHT : 0.0)
                    || (drops && drop.allows(to.y, stands ? VehicleSpec.STEP_HEIGHT : 0.0));
        }

        /**
         * Each move in the air is paid from the way of the slow cable, also one that only falls. A
         * dragged vehicle has the cable of the one that drags it.
         */
        private boolean isHeldByCable(VehicleEntity vehicle, Vec3 to, float yaw) {
            if (cableTicks == 0 || (vehicle.onGround() && to.y <= stoodAt)) {
                return false;
            }
            double way = Math.hypot(rearWayX(vehicle, to, yaw), rearWayZ(vehicle, to, yaw));
            cableWay = Math.max(-savedCableWay(), cableWay - way);
            return canHang(to.y) && (ownsTheWorld || cableWay >= -ROUNDING);
        }

        /**
         * Returns whether the cable can hold the vehicle up at a height: as high as the car model
         * lifts it ({@link WinchRule#highest}). A cable with no speed holds nothing.
         */
        boolean canHang(double height) {
            double highest = WinchRule.highest(stoodAt, hookY) + CarSpace.EDGE_FALL;
            return cableTicks > 0 && cableSpeed > 0.0 && height <= highest + ROUNDING;
        }

        private static double winchSpeed(VehicleEntity vehicle) {
            return vehicle.kind().handling().extras().winchSpeed();
        }

        private double savedCableWay() {
            return NublarConfig.vehicles().serverCheckBudgetTicks()
                    * MoveGuard.cableWayPerTick(cableSpeed);
        }

        /**
         * Notes that the cable pulls. The height stays for as long as the news of the end of the
         * pull can be on its way.
         *
         * @param height the height of the hook, in the coordinates of the world
         * @param speed the speed of the cable, in blocks per second
         */
        void pullsUpTo(double height, double speed) {
            cableTicks = CABLE_NEWS_TICKS;
            hookY = height;
            cableSpeed = speed;
        }

        /** Counts one tick of the server for the cable. */
        private void watchTheCable(VehicleEntity vehicle) {
            if (VehicleWinch.isDragged(vehicle)) {
                VehicleEntity puller = VehicleWinch.puller(vehicle);
                pullsUpTo(
                        VehicleWinch.heightAtTheOutlet(puller),
                        WinchRule.towSpeed(puller.kind().handling()));
            } else if (vehicle.flag(VehicleEntity.WINCH_PULL) && vehicle.winchBlock() != null) {
                pullsUpTo(VehicleWinch.hookHeight(vehicle), winchSpeed(vehicle));
            } else if (cableTicks > 0) {
                cableTicks--;
            } else {
                cableSpeed = winchSpeed(vehicle);
            }
            cableWay = Math.min(cableWay + MoveGuard.cableWayPerTick(cableSpeed), savedCableWay());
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
            countHeight(vehicle);
            countMove(isInWater(vehicle));
            if (hangs) {
                // From wherever the cable lets go the car falls from rest.
                drop.fallFrom(place.y);
                drops = true;
            }
            return 0.0;
        }

        private void countMove(boolean inWater) {
            flight.move(inWater);
            if (drops) {
                drop.move(inWater);
            }
        }

        private void countTick(boolean inWater) {
            int spare = NublarConfig.vehicles().serverCheckBudgetTicks();
            flight.tick(spare, inWater);
            if (drops) {
                drop.tick(spare, inWater);
            }
        }

        /** Water breaks every fall, as it does for a player on foot. */
        private void countHeight(VehicleEntity vehicle) {
            double y = vehicle.getY();
            highest = isInWater(vehicle) ? y : Math.max(highest, y);
        }

        /** Ends a flight, and returns how far the vehicle came down in it, or 0 without one. */
        private double land(VehicleEntity vehicle) {
            countHeight(vehicle);
            double fall = flight.isInTheAir() ? highest - vehicle.getY() : 0.0;
            stand(vehicle);
            return Math.max(0.0, fall);
        }

        private void stand(VehicleEntity vehicle) {
            highest = vehicle.getY();
            stoodAt = highest;
            drops = false;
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
            flight.setBack(vehicle.getY(), ownsTheWorld);
        }
    }
}
