package net.dumbcode.projectnublar.entity.vehicle;

import net.dumbcode.projectnublar.entity.vehicle.rule.CarSpace;
import net.minecraft.SharedConstants;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The sounds of a vehicle that the server plays for everyone near: the horn at the press of its
 * key, the crashes and the thud of a blow on a closed roof. While the driver holds the horn key the
 * bit {@link #HORN} is on, and each client goes on with the horn by itself. The sounds follow the
 * vehicle. The server itself measures a crash and counts the horn, so a changed client can neither
 * fake the one nor fill the air with the other. Server thread only.
 */
public final class VehicleNoise {
    /** The synced bit of a horn whose key the driver holds. The server writes it. */
    public static final int HORN = 1 << 20;

    /**
     * The server plays the horn at most once in this many ticks. A client sends a press whenever it
     * likes.
     */
    public static final int HORN_TICKS = 10;

    /** Creatures and sculk sensors hear a horn that goes on once in this many ticks. */
    private static final int HORN_EVENT_TICKS = 20;

    /**
     * Two crash sounds of one vehicle are never closer together than this many ticks. The thud on
     * its roof is one of them.
     */
    private static final int CRASH_TICKS = 10;

    /** A vehicle that loses this much speed at once has bumped into something, in blocks/s. */
    private static final double BUMP_LOSS = 3.0;

    /** From this loss on it is a hard crash, in blocks per second. */
    private static final double CRASH_LOSS = 10.0;

    /** A crash with this loss is the loudest one, in blocks per second: a Jeep at top speed. */
    private static final double LOUDEST_LOSS = 28.0;

    // The softest and the loudest of the two sounds. Only a hard crash of the truck is above 1.
    private static final double SOFTEST_BUMP = 0.3;
    private static final double LOUDEST_BUMP = 0.6;
    private static final double SOFTEST_CRASH = 0.7;
    private static final double LOUDEST_CRASH = 1.0;

    private static final double THUD_VOLUME = 1.0;

    /**
     * The volume of the horn and of a hard crash of the truck. Its outside view stands up to 18.2
     * blocks from the cab, and a sound carries 16, so a driver would not hear his own horn there.
     * The game takes a volume above 1 as a longer reach: 2 is 32 blocks. Beside the truck it is as
     * loud as 1.
     */
    private static final double TRUCK_VOLUME = 2.0;

    /** How far ahead of a vehicle the thing is that has stopped it, in blocks. */
    private static final double AHEAD = 0.3;

    /**
     * Another vehicle counts up to this many times {@link #AHEAD}. Who hits one that is turned by
     * about 30 degrees slides a little to the side, and has more than 0.3 block free again then.
     */
    private static final int STEPS_TO_PARKED = 2;

    /**
     * A driver meets another moving car where his game draws it: three ticks late, and the packets
     * take their time too. By then that car has made the way of this many ticks on the server.
     */
    private static final int DRAWN_LATE_TICKS = 6;

    private static final double SECONDS_LATE =
            (double) DRAWN_LATE_TICKS / SharedConstants.TICKS_PER_SECOND;

    /**
     * The places of two vehicles that meet are at most this far apart, in blocks: twice the longest
     * tail, and the way of the fastest car in {@link #DRAWN_LATE_TICKS}.
     */
    private static final double FARTHEST_OTHER = 34.0;

    /** The brake takes exactly this much, but for the rounding. */
    private static final double ROUNDING = 0.01;

    /**
     * After 10 ticks with no move from the client of its driver a car has speed 0 for the server
     * ({@link VehicleMoveCheck#lastSpeed}). That is no crash: this many ticks were quiet before.
     */
    private static final int SILENT_TICKS = 9;

    private VehicleNoise() {
        throw new AssertionError("No instances");
    }

    // ---- The horn ----

    /**
     * Sounds the horn, unless it has just sounded, and lets it go on until {@link #hornOff}.
     * Creatures that listen, and a sculk sensor, hear it as they hear a goat horn.
     *
     * @param vehicle the vehicle, on the server
     */
    public static void horn(VehicleEntity vehicle) {
        vehicle.setFlag(HORN, true);
        if (!vehicle.noise.takeHorn(vehicle.level().getGameTime())) {
            return;
        }
        SoundEvent horn =
                switch (vehicle.kind()) {
                    case JEEP -> VehicleInit.JEEP_HORN_PLAY.get();
                    case TRUCK -> VehicleInit.TRUCK_HORN_PLAY.get();
                };
        play(vehicle, horn, hornVolume(vehicle.kind()));
        vehicle.gameEvent(GameEvent.INSTRUMENT_PLAY);
    }

    /**
     * Ends the horn. The sound of the press itself plays to its end.
     *
     * @param vehicle the vehicle, on the server
     */
    static void hornOff(VehicleEntity vehicle) {
        vehicle.setFlag(HORN, false);
    }

    /** Ends the horn when nobody drives, and tells creatures of one that goes on. */
    private static void tickHorn(VehicleEntity vehicle) {
        if (!vehicle.flag(HORN)) {
            return;
        }
        if (vehicle.driver() == null) {
            hornOff(vehicle);
        } else if (vehicle.noise.takeHornEvent(vehicle.level().getGameTime())) {
            vehicle.gameEvent(GameEvent.INSTRUMENT_PLAY);
        }
    }

    // ---- Crashes ----

    /**
     * Looks after the horn, and listens for a crash: the vehicle has lost more speed than its brake
     * takes, and something solid is right ahead of it. Server side, once per tick.
     *
     * <p>In the tick of a hit a car still goes the way that is left up to the wall, and it stands
     * after the next one. So a crash is spread over two moves, in any two parts. The loss counts
     * over the last two moves, and a small one is looked at again one tick later: else a crash at
     * top speed would now and then sound like a bump, and a slow bump would be silent.
     *
     * @param vehicle the vehicle
     */
    public static void tick(VehicleEntity vehicle) {
        tickHorn(vehicle);
        State state = vehicle.noise;
        boolean backward = state.speed < 0.0;
        boolean moved = state.measure(VehicleDrive.speedHere(vehicle), vehicle.position());
        double left = state.speedLeft();
        if (state.bumpedAt > 0.0) {
            crash(vehicle, state.bumpedAt - Math.min(state.leftByBump, left));
            return;
        }
        if (!moved || vehicle.level().getGameTime() < state.nextCrash) {
            return;
        }

        double loss = state.loss(vehicle.kind().handling().engine().braking());
        if (loss < BUMP_LOSS || !isSomethingAhead(vehicle, backward)) {
            return;
        }
        if (loss >= CRASH_LOSS) {
            crash(vehicle, loss);
        } else {
            state.bumpedAt = left + loss;
            state.leftByBump = left;
        }
    }

    /**
     * Returns whether a block or another vehicle stands right ahead of a vehicle, so that it could
     * not go on. A ledge that it climbs is no such block, and an animal does not count. Another
     * vehicle counts also a little farther ahead ({@link #stepsToVehicle}), but not the one on its
     * own deck.
     *
     * @param backward whether it has driven in reverse
     */
    private static boolean isSomethingAhead(VehicleEntity vehicle, boolean backward) {
        float yaw = vehicle.getYRot();
        VehicleMover.Surroundings around = VehicleMover.surroundings();
        around.setBoxes(vehicle, yaw, yaw);
        around.startRegion();
        around.cover(around.after, vehicle.getX(), vehicle.getZ());
        double y = vehicle.getY();
        AABB region =
                around.region(y, y + VehicleSpec.STEP_HEIGHT + around.highest())
                        .inflate(AHEAD, 0.0, AHEAD);
        if (!around.collectBlocks(vehicle.level(), vehicle, region)) {
            return false;
        }
        double step = backward ? -AHEAD : AHEAD;
        CarSpace space = around.space.at(vehicle.getX(), y, vehicle.getZ());
        CarSpace.Way way = vehicle.noise.way;
        if (isStopped(space, around.after, yaw, step, 1, way)) {
            return true;
        }

        AABB near = vehicle.getBoundingBox().inflate(FARTHEST_OTHER);
        for (VehicleEntity other : vehicle.level().getEntitiesOfClass(VehicleEntity.class, near)) {
            if (other != vehicle && VehicleLashing.carrier(other) != vehicle) {
                space.clear();
                around.addVehicle(other);
                space.at(vehicle.getX(), y, vehicle.getZ());
                int steps = stepsToVehicle(VehicleDrive.speedHere(other));
                if (isStopped(space, around.after, yaw, step, steps, way)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Returns in how many steps of {@link #AHEAD} another vehicle still counts as right ahead.
     *
     * @param speed the speed of that vehicle, in blocks per second
     */
    static int stepsToVehicle(double speed) {
        return STEPS_TO_PARKED + (int) Math.ceil(Math.abs(speed) * SECONDS_LATE / AHEAD);
    }

    /**
     * Moves the outline of a vehicle ahead in short steps, until something stops it. One long step
     * would go along the two axes of the world, round what is ahead at a slant.
     *
     * @param space the solid things, and the place of the vehicle
     * @param boxes the boxes of the vehicle at its yaw
     * @param yaw the yaw of the vehicle, in degrees
     * @param step the way of one step, in blocks; below 0 in reverse
     * @param steps the number of steps
     * @param way takes what became of the last step
     * @return whether something stopped it
     */
    static boolean isStopped(
            CarSpace space,
            CarSpace.Boxes boxes,
            float yaw,
            double step,
            int steps,
            CarSpace.Way way) {
        double x = VehicleSpec.offsetX(step, 0.0, yaw);
        double z = VehicleSpec.offsetZ(step, 0.0, yaw);
        for (int i = 0; i < steps; i++) {
            space.move(boxes, true, x, 0.0, z, VehicleSpec.STEP_HEIGHT, way);
            if (way.cutX || way.cutZ) {
                return true;
            }
        }
        return false;
    }

    /**
     * Sounds a blow that the closed roof has kept from a rider, unless the vehicle has just had
     * another crash sound.
     *
     * @param vehicle the vehicle, on the server
     */
    static void thud(VehicleEntity vehicle) {
        if (vehicle.noise.takeCrash(vehicle.level().getGameTime())) {
            play(vehicle, VehicleInit.CRASH_SLOW_BUMP.get(), THUD_VOLUME);
        }
    }

    /** Plays the sound of a hit that cost a speed, unless there has just been a thud. */
    private static void crash(VehicleEntity vehicle, double loss) {
        vehicle.noise.bumpedAt = 0.0;
        if (!vehicle.noise.takeCrash(vehicle.level().getGameTime())) {
            return;
        }
        boolean hard = loss >= CRASH_LOSS;
        play(
                vehicle,
                hard ? VehicleInit.CRASH_HARD_CRASH.get() : VehicleInit.CRASH_SLOW_BUMP.get(),
                crashVolume(vehicle.kind(), loss));
    }

    /**
     * Returns the volume of a hit: louder with the loss, and a bump is always softer than a hard
     * crash. The game knows no soft sound with a long reach, so all hard crashes of the truck are
     * equally loud, and its driver does not hear a light touch in the outside view.
     *
     * @param kind the kind of vehicle
     * @param loss the speed that the hit has cost, in blocks per second
     */
    static double crashVolume(VehicleKind kind, double loss) {
        if (loss < CRASH_LOSS) {
            double share = (loss - BUMP_LOSS) / (CRASH_LOSS - BUMP_LOSS);
            return SOFTEST_BUMP + (LOUDEST_BUMP - SOFTEST_BUMP) * share;
        }
        double share = Math.min(1.0, (loss - CRASH_LOSS) / (LOUDEST_LOSS - CRASH_LOSS));
        return farHeard(kind, SOFTEST_CRASH + (LOUDEST_CRASH - SOFTEST_CRASH) * share);
    }

    /**
     * Returns the volume of the horn, on the server and on each client that goes on with it.
     *
     * @param kind the kind of vehicle
     */
    public static double hornVolume(VehicleKind kind) {
        return farHeard(kind, 1.0);
    }

    /** Returns the volume of a sound that a driver must hear in the outside view too. */
    private static double farHeard(VehicleKind kind, double volume) {
        return switch (kind) {
            case JEEP -> volume;
            case TRUCK -> TRUCK_VOLUME;
        };
    }

    /** Plays a sound that goes along with the vehicle, for its riders too. */
    private static void play(VehicleEntity vehicle, SoundEvent sound, double volume) {
        if (!vehicle.isSilent()) {
            vehicle.level()
                    .playSound(null, vehicle, sound, SoundSource.NEUTRAL, (float) volume, 1.0F);
        }
    }

    /** What this class keeps for one vehicle, in the field {@code noise} of the vehicle. */
    static final class State {
        private final CarSpace.Way way = new CarSpace.Way();

        /** The game time from which the horn, or a crash, can sound again. */
        private long nextHorn;

        private long nextCrash;

        /** The game time from which creatures can hear a horn that goes on. */
        private long nextHornEvent;

        /** The speed after the last move, below 0 in reverse, and after the two before it. */
        private double speed;

        private double speedBefore;
        private double speedEarlier;

        /** The ticks that the last move took, and the one before it. */
        private int ticks;

        private int ticksBefore;

        private @Nullable Vec3 place;

        /** The ticks for which the vehicle has stood, or for which its client told no move. */
        private int quietTicks;

        /** The speed before a bump of the last tick, in blocks per second; 0 = there was none. */
        private double bumpedAt;

        /** The speed that this bump has left. */
        private double leftByBump;

        /**
         * Asks for the horn of a press at a game time. Creatures hear that horn too.
         *
         * @return false when the last one is less than {@link #HORN_TICKS} ago
         */
        boolean takeHorn(long now) {
            if (now < nextHorn) {
                return false;
            }
            nextHorn = now + HORN_TICKS;
            nextHornEvent = now + HORN_EVENT_TICKS;
            return true;
        }

        /** Returns whether creatures hear a horn that goes on at this game time. */
        boolean takeHornEvent(long now) {
            if (now < nextHornEvent) {
                return false;
            }
            nextHornEvent = now + HORN_EVENT_TICKS;
            return true;
        }

        /**
         * Asks for a crash sound at a game time.
         *
         * @return false when the last one is less than {@link #CRASH_TICKS} ago
         */
        boolean takeCrash(long now) {
            if (now < nextCrash) {
                return false;
            }
            nextCrash = now + CRASH_TICKS;
            return true;
        }

        /**
         * Takes the speed and the place of this tick.
         *
         * @return whether the vehicle has moved, or stopped, since the last tick
         */
        boolean measure(double newSpeed, Vec3 newPlace) {
            if (newSpeed == speed && newPlace.equals(place)) {
                quietTicks++;
                return false;
            }
            speedEarlier = speedBefore;
            speedBefore = speed;
            speed = newSpeed;
            place = newPlace;
            ticksBefore = ticks;
            ticks = quietTicks + 1;
            quietTicks = 0;
            return true;
        }

        /**
         * Returns the most speed that the last move can have left, without a sign. After a tick
         * with no word of the client the guard shares the way of the next move out over both ticks.
         * That move can be one that comes late, so the car may be as fast as before. When it is
         * not, the next move tells.
         */
        double speedLeft() {
            return Math.abs(speed) * ticks;
        }

        /**
         * Returns the speed that the last move, or the last two together, have cost; 0 when the
         * brake alone can take that much, and for a client that was silent before.
         *
         * @param braking the strength of the brake, in blocks per second squared
         */
        double loss(double braking) {
            double now = speedLeft();
            double loss = 0.0;
            double lastMove = Math.abs(speedBefore) - now;
            if (ticks <= SILENT_TICKS && lastMove > brakes(braking, ticks)) {
                loss = lastMove;
            }
            double lastTwo = Math.abs(speedEarlier) - now;
            int both = ticks + ticksBefore;
            return both <= SILENT_TICKS && lastTwo > brakes(braking, both)
                    ? Math.max(loss, lastTwo)
                    : loss;
        }

        private static double brakes(double braking, int ticks) {
            return braking * ticks / SharedConstants.TICKS_PER_SECOND + ROUNDING;
        }
    }
}
