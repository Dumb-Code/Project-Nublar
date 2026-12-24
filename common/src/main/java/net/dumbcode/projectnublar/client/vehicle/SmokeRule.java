package net.dumbcode.projectnublar.client.vehicle;

import net.dumbcode.projectnublar.entity.vehicle.GroundKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarModel;
import net.minecraft.SharedConstants;
import org.joml.Vector3f;

/**
 * How much smoke, dust and how many sparks a vehicle makes, and how large, how dark and how fast
 * they are. Only numbers: {@link EffectState} asks for them and {@link VehicleEffects} makes the
 * particles. Speeds are in blocks per second. A parameter that is called {@code random} takes a
 * number from 0 to 1.
 */
final class SmokeRule {
    /** A tyre that slides leaves one puff for each such way over the ground, in blocks. */
    private static final double BLOCKS_PER_PUFF = 0.35;

    /** The puffs of one spinning wheel in each tick of a burnout. */
    private static final double BURNOUT_PUFFS = 3.0;

    /** On dirt, sand and mud a car that is faster than this raises dust. */
    private static final double DUST_SPEED = 1.0;

    /** The dust of a car that only rolls is this much smaller and thinner than drift smoke. */
    private static final double DUST_SIZE = 0.74;

    private static final double DUST_OPACITY = 0.65;

    /** A puff of a tyre gets larger by this share with each step of the charge. */
    private static final double SIZE_PER_CHARGE = 0.16;

    private static final double OPACITY_PER_CHARGE = 0.1;

    /** From this speed on the tyres throw up grass. */
    private static final double GRASS_SPEED = 8.0;

    /** At this speed each rear wheel throws up grass in every tick. */
    private static final double EVERY_TICK_GRASS_SPEED = 45.0;

    /** The sparks of one rear wheel in each tick of a charged drift. */
    private static final int SPARKS = 2;

    private static final int SMALL_CHARGE_SPARK = 0x66FAFF;
    private static final int FULL_CHARGE_SPARK = 0xFFAA29;

    /** The smoke goes this far from the colour of the ground toward white. */
    private static final double TOWARD_WHITE = 0.3;

    private static final int WHITE = 0xFFFFFF;

    /** The exhaust smokes thickly for this many ticks after the driver has sat down. */
    static final int START_TICKS = 9;

    /** From this share of the top speed on the engine only holds the speed. */
    private static final double CRUISE_SHARE = 0.9;

    /** A working engine puffs once for each such way of its exhaust, in blocks. */
    private static final double EXHAUST_BLOCKS_PER_PUFF = 0.7;

    private static final int MOST_EXHAUST_PUFFS = 3;
    private static final double CRUISE_PUFFS = 1.0 / 4.0;

    /** A puff of a working engine is this much larger. */
    private static final double WORK_SIZE = 1.3;

    /** A puff starts this far outside the opening of the exhaust, in blocks. */
    static final double OUTSIDE = 0.06;

    /** A puff from an exhaust has its full size and its full rise after this many ticks. */
    private static final double GROWTH_TICKS = 8.0;

    /** The part of its speed that a puff from an exhaust keeps in each tick. */
    static final double KEPT_SPEED = 0.82;

    private SmokeRule() {
        throw new AssertionError("No instances");
    }

    // ---- The tyres ----

    /** Returns whether a car drifts. */
    static boolean drifts(int flags) {
        return (flags & (CarModel.DRIFT_LEFT | CarModel.DRIFT_RIGHT)) != 0;
    }

    /** Returns 1 for a car that drifts to the left, −1 for one that drifts to the right, or 0. */
    static int driftSide(int flags) {
        if ((flags & CarModel.DRIFT_LEFT) != 0) {
            return 1;
        }
        return (flags & CarModel.DRIFT_RIGHT) != 0 ? -1 : 0;
    }

    /** Returns whether the tyres of a car slide or spin; else its smoke is dust of the ground. */
    static boolean burnsRubber(int flags) {
        return drifts(flags) || (flags & CarModel.BURNOUT) != 0;
    }

    /** Returns the step of the charge, 0 to 2. Only a drift has one. */
    static int chargeLevel(int flags) {
        if (!drifts(flags)) {
            return 0;
        }
        if ((flags & CarModel.CHARGE_FULL) != 0) {
            return 2;
        }
        return (flags & CarModel.CHARGE_SMALL) != 0 ? 1 : 0;
    }

    /**
     * Returns how many puffs one rear wheel on the ground makes in a tick; a part of one counts for
     * a later tick.
     *
     * @param flags the state bits of the car
     * @param ground what the wheel stands on
     * @param way how far the wheel went over the ground in this tick, in blocks
     */
    static double tyrePuffs(int flags, GroundKind ground, double way) {
        if ((flags & CarModel.BURNOUT) != 0) {
            return BURNOUT_PUFFS;
        }
        boolean raisesDust = isLoose(ground) && perSecond(way) > DUST_SPEED;
        return drifts(flags) || raisesDust ? way / BLOCKS_PER_PUFF : 0.0;
    }

    private static boolean isLoose(GroundKind ground) {
        return switch (ground) {
            case DIRT, SAND, MUD -> true;
            case ROAD, GRASS, ICE -> false;
        };
    }

    /** Returns the size of a puff of a tyre, in blocks. */
    static double tyreSize(int flags, double random, double otherRandom) {
        double spread = 0.5 + 0.5 * random;
        double size = spread * spread * (1.1 + 0.9 * otherRandom);
        return size * (burnsRubber(flags) ? 1.0 + SIZE_PER_CHARGE * chargeLevel(flags) : DUST_SIZE);
    }

    /** Returns the opacity with which a puff of a tyre begins. */
    static double tyreOpacity(int flags, double random) {
        double opacity = 0.34 + 0.36 * random;
        return opacity
                * (burnsRubber(flags)
                        ? 1.0 + OPACITY_PER_CHARGE * chargeLevel(flags)
                        : DUST_OPACITY);
    }

    /** Returns how many sparks fly from a rear wheel in a tick. */
    static int sparks(int flags) {
        return chargeLevel(flags) > 0 ? SPARKS : 0;
    }

    /** Returns the colour of the sparks: cyan at the small charge, orange at the full one. */
    static int sparkColour(int flags) {
        return chargeLevel(flags) > 1 ? FULL_CHARGE_SPARK : SMALL_CHARGE_SPARK;
    }

    /**
     * Returns the chance that a rear wheel throws up grass in a tick.
     *
     * @param ground what the wheel stands on
     * @param speed the speed of the car, without a sign
     */
    static double grassChance(GroundKind ground, double speed) {
        return ground == GroundKind.GRASS && speed >= GRASS_SPEED
                ? speed / EVERY_TICK_GRASS_SPEED
                : 0.0;
    }

    /**
     * Returns the colour of smoke and dust over a block.
     *
     * @param mapColour the colour of the block on a map; 0 for a block that a map does not show,
     *     such as glass, whose dust is white
     */
    static int tint(int mapColour) {
        if (mapColour == 0) {
            return WHITE;
        }
        return towardWhite(mapColour >> 16 & 0xFF) << 16
                | towardWhite(mapColour >> 8 & 0xFF) << 8
                | towardWhite(mapColour & 0xFF);
    }

    private static int towardWhite(int channel) {
        return (int) Math.round(channel + (255 - channel) * TOWARD_WHITE);
    }

    /** Returns a colour with its opacity in the high byte. */
    static int argb(double opacity, int rgb) {
        return (int) Math.round(255.0 * Math.clamp(opacity, 0.0, 1.0)) << 24 | rgb;
    }

    // ---- The exhaust ----

    /** What an engine does, as its exhaust shows it. */
    enum Engine {
        /** Nobody sits at the wheel: no smoke. */
        OFF(0.0),
        /** It runs while the car stands. */
        IDLE(0.72),
        /** It has just started, pulls or spins the wheels. */
        WORK(0.8),
        /** It holds the speed, or the car rolls. */
        CRUISE(0.4);

        private final double opacity;

        Engine(double opacity) {
            this.opacity = opacity;
        }

        /** Returns the opacity with which its smoke begins. */
        double opacity() {
            return opacity;
        }
    }

    /**
     * The exhaust of one kind of vehicle.
     *
     * @param opening the width of a puff in the opening, in blocks
     * @param idlePuffs the puffs of a tick at idle
     * @param smallest the smallest full size of a puff, in blocks
     * @param largest the largest one
     * @param slowestRise how fast a puff rises at least
     * @param fastestRise how fast it rises at most
     * @param idleSpeed how fast it leaves the opening
     * @param workSpeed how fast it leaves it from a working engine
     * @param colour its colour
     * @param workColour its colour from a working engine
     */
    record Pipe(
            double opening,
            double idlePuffs,
            double smallest,
            double largest,
            double slowestRise,
            double fastestRise,
            double idleSpeed,
            double workSpeed,
            int colour,
            int workColour) {
        private static final Pipe JEEP =
                new Pipe(0.15, 1.0 / 3.0, 0.32, 0.5, 0.25, 0.65, 0.8, 1.6, 0xF0F0EE, 0xD2D2D0);
        private static final Pipe TRUCK =
                new Pipe(0.12, 1.0 / 2.0, 0.44, 0.7, 1.1, 1.9, 1.2, 2.4, 0x5C5A57, 0x2E2C2A);

        /** Returns the exhaust of a kind of vehicle. */
        static Pipe of(VehicleKind kind) {
            return switch (kind) {
                case JEEP -> JEEP;
                case TRUCK -> TRUCK;
            };
        }

        /** Returns the puffs of a tick; {@code way} is that of the opening in this tick. */
        double puffs(Engine engine, double way) {
            return switch (engine) {
                case OFF -> 0.0;
                case IDLE -> idlePuffs;
                case WORK ->
                        Math.min(
                                MOST_EXHAUST_PUFFS,
                                1.0 + Math.floor(way / EXHAUST_BLOCKS_PER_PUFF));
                case CRUISE -> CRUISE_PUFFS;
            };
        }

        /** Returns the full size of a puff, in blocks. */
        double size(Engine engine, double random) {
            double size = smallest + (largest - smallest) * random;
            return engine == Engine.WORK ? size * WORK_SIZE : size;
        }

        /** Returns the width of a puff at its birth as a share of its full size. */
        double birthShare(double size) {
            return Math.min(1.0, opening / size);
        }

        /** Returns how fast a puff leaves the opening. */
        double leavingSpeed(Engine engine) {
            return engine == Engine.WORK ? workSpeed : idleSpeed;
        }

        /** Returns how fast a puff rises once it is free of the vehicle. */
        double rise(double random) {
            return slowestRise + (fastestRise - slowestRise) * random;
        }

        /** Returns the colour of the smoke. */
        int colour(Engine engine) {
            return engine == Engine.WORK ? workColour : colour;
        }
    }

    /**
     * Returns what the engine of a vehicle does.
     *
     * @param ticks the ticks since the driver sat down; 0 = there is none
     * @param flags the state bits of the car
     * @param speed its speed, without a sign
     * @param topSpeed its top speed
     */
    static Engine engine(int ticks, int flags, double speed, double topSpeed) {
        if (ticks == 0) {
            return Engine.OFF;
        }
        boolean gas = (flags & CarModel.GAS) != 0;
        boolean pulls = gas && (flags & CarModel.AIR) == 0 && speed < CRUISE_SHARE * topSpeed;
        if (ticks <= START_TICKS || pulls || (flags & CarModel.BURNOUT) != 0) {
            return Engine.WORK;
        }
        return speed < 1.0 && !gas ? Engine.IDLE : Engine.CRUISE;
    }

    // ---- The life of a puff ----

    /** How a puff that is not born in an exhaust spreads as it thins out. */
    enum Spread {
        /** The smoke and the dust of a tyre. */
        TYRE(0.85, 1.71),
        /** The dust that a landing throws up: from small to large. */
        LANDING(0.55, 1.85);

        private final double start;
        private final double end;

        Spread(double start, double end) {
            this.start = start;
            this.end = end;
        }

        /** Returns the width as a share of the size, at a part of the life from 0 to 1. */
        private double at(double life) {
            return start + (end - start) * life;
        }
    }

    /**
     * Returns the width of a puff at a moment of its life, in blocks. A puff that is born small, in
     * the opening of an exhaust, grows in a straight line to its size and keeps it. Any other one
     * spreads until it is gone.
     *
     * @param size its size
     * @param birthShare its width at birth as a share of its size; 1 = not from an exhaust
     * @param spread how it spreads when it is not from an exhaust
     * @param ticks its age
     * @param lifeTicks its whole life
     */
    static double width(
            double size, double birthShare, Spread spread, double ticks, double lifeTicks) {
        if (birthShare < 1.0) {
            return size * (birthShare + (1.0 - birthShare) * grown(ticks));
        }
        return size * spread.at(Math.clamp(ticks / lifeTicks, 0.0, 1.0));
    }

    /**
     * Returns how much of its size, and of its rise, a puff from an exhaust has at an age, 0 to 1.
     */
    static double grown(double ticks) {
        return Math.clamp(ticks / GROWTH_TICKS, 0.0, 1.0);
    }

    /** Returns blocks per second as blocks per tick. */
    static double perTick(double blocksPerSecond) {
        return blocksPerSecond / SharedConstants.TICKS_PER_SECOND;
    }

    /** Returns blocks per tick as blocks per second. */
    static double perSecond(double blocksPerTick) {
        return blocksPerTick * SharedConstants.TICKS_PER_SECOND;
    }

    /**
     * Spreads the puffs of one wheel evenly over its way, also over many ticks, so that no gap and
     * no lump shows where one tick ends.
     */
    static final class Drops {
        /** The part of the next puff that is due, 0 to 1. */
        private double due;

        private double first;
        private double step;

        /**
         * Counts one tick.
         *
         * @param puffs the puffs of this tick, with a part of one; 0 forgets the part that is due
         * @return how many puffs are born in this tick
         */
        int take(double puffs) {
            if (puffs <= 0.0) {
                due = 0.0;
                return 0;
            }
            first = (1.0 - due) / puffs;
            step = 1.0 / puffs;
            due += puffs;
            int born = (int) due;
            due -= born;
            return born;
        }

        /**
         * Returns when a puff of this tick is born, as the part of the tick that is over then.
         *
         * @param index the puff, from 0
         */
        double partOfTick(int index) {
            return Math.min(1.0, first + index * step);
        }
    }

    /**
     * Shares a limited number of particles between all vehicles near the player, so that ten cars
     * that drift all smoke a little, and not the first one only. It counts what the vehicles would
     * like to make, as if there were no limit.
     */
    static final class Crowd {
        /** A count goes over to the usual one within about so many ticks. */
        private static final double SETTLING_TICKS = 3.0;

        private final double perTick;

        /** What the vehicles want in this tick up to now, and what they usually want in a tick. */
        private double now;

        private double usual;
        private long time;

        /**
         * Makes the count.
         *
         * @param room the most particles that may live at a time
         * @param lifeTicks how long one lives, on average
         */
        Crowd(double room, double lifeTicks) {
            perTick = room / lifeTicks;
        }

        /**
         * Returns the share of its particles that each vehicle may make, 0 to 1.
         *
         * @param gameTime the time of the level, in ticks
         */
        double share(long gameTime) {
            if (gameTime != time) {
                usual += (now - usual) / SETTLING_TICKS;
                now = 0.0;
                long idleTicks = Math.max(0, gameTime - time - 1);
                usual *= Math.pow(1.0 - 1.0 / SETTLING_TICKS, idleTicks);
                time = gameTime;
            }
            double wanted = Math.max(usual, now);
            return wanted <= perTick ? 1.0 : perTick / wanted;
        }

        /** Counts particles that a vehicle would like to make now. Ask for the share first. */
        void want(double particles) {
            now += particles;
        }
    }

    /**
     * Where a puff leaves the exhaust of the drawn vehicle: a little outside the opening, which
     * moves with the ground, the springs and the shake of the engine.
     */
    static final class Outlet {
        private final Vector3f place = new Vector3f();
        private final Vector3f ahead = new Vector3f();

        /** The place in the world. */
        double x;

        double y;
        double z;

        /** The way out of the opening in the world, 1 block long. */
        double outX;

        double outY;
        double outZ;

        /**
         * Finds the place.
         *
         * @param pose how the vehicle is drawn
         * @param opening the middle of the opening on the vehicle
         * @param direction the way out of it, 1 block long
         * @param vehicleX the drawn place of the vehicle
         * @param vehicleY the drawn place of the vehicle
         * @param vehicleZ the drawn place of the vehicle
         * @param yaw the drawn yaw of the vehicle
         */
        void find(
                BodyMotion.Pose pose,
                VehicleSpec.Point opening,
                VehicleSpec.Point direction,
                double vehicleX,
                double vehicleY,
                double vehicleZ,
                float yaw) {
            along(pose, opening, direction, OUTSIDE, place);
            along(pose, opening, direction, OUTSIDE + 1.0, ahead).sub(place);
            x = vehicleX + VehicleSpec.offsetX(-place.z, -place.x, yaw);
            y = vehicleY + place.y;
            z = vehicleZ + VehicleSpec.offsetZ(-place.z, -place.x, yaw);
            outX = VehicleSpec.offsetX(-ahead.z, -ahead.x, yaw);
            outY = ahead.y;
            outZ = VehicleSpec.offsetZ(-ahead.z, -ahead.x, yaw);
        }

        private static Vector3f along(
                BodyMotion.Pose pose,
                VehicleSpec.Point opening,
                VehicleSpec.Point direction,
                double blocks,
                Vector3f out) {
            return pose.moveWithBody(
                    opening.forward() + blocks * direction.forward(),
                    opening.left() + blocks * direction.left(),
                    opening.up() + blocks * direction.up(),
                    out);
        }

        /** Returns the way from another place of the outlet to this one, in blocks. */
        double distanceTo(Outlet other) {
            double wayX = x - other.x;
            double wayY = y - other.y;
            double wayZ = z - other.z;
            return Math.sqrt(wayX * wayX + wayY * wayY + wayZ * wayZ);
        }
    }
}
