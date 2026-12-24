package net.dumbcode.projectnublar.client.vehicle;

import java.lang.ref.WeakReference;
import java.util.function.Supplier;
import net.dumbcode.projectnublar.entity.vehicle.VehicleInit;
import net.dumbcode.projectnublar.entity.vehicle.VehicleParticleOptions;
import net.dumbcode.projectnublar.entity.vehicle.VehicleParticleOptions.Tread;
import net.dumbcode.projectnublar.entity.vehicle.VehicleParticleOptions.TyreMark;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Makes the particles of the vehicles. {@link EffectState} says what each vehicle does.
 *
 * <p>The game's own way to add a particle cannot say in which moment of a tick it is born, so this
 * class asks the particle engine itself and keeps the game's rules: smoke, sparks and wind lines
 * show up to 32 blocks from the camera, with the option "Particles" at "Decreased" one third of
 * them is left out, and at "Minimal" there are none. A tyre mark with holes would look broken, so
 * marks are whole at "All" and at "Decreased", and there are none at "Minimal".
 *
 * <p>Client thread only.
 */
class VehicleEffects {
    /** The one that makes real particles. */
    static final VehicleEffects CLIENT = new VehicleEffects();

    /** The game shows its own particles up to this far from the camera, in blocks. */
    private static final double SMOKE_RANGE = 32.0;

    /** A mark that is laid farther away than this is too small to see, in blocks. */
    private static final double MARK_RANGE = 64.0;

    /** No part of a vehicle is farther from its place than this, in blocks. */
    private static final double LONGEST_REACH = 11.0;

    /**
     * The vehicles share a little less than the limit, so that the engine refuses nothing. For the
     * marks the rest holds what twenty cars lay in one tick: the old ones go at its end.
     */
    private static final double SHARED_PART = 0.9;

    /** How long a puff lives on average, in ticks. */
    private static final double SMOKE_TICKS = 25.0;

    /** At "Decreased" the game leaves out one in so many particles. */
    private static final int DECREASED_LOSS = 3;

    private static final float SHAKE_SECONDS = 0.24F;

    /** The smallest size of a particle, in blocks: its options refuse 0. */
    private static final double SMALLEST_SIZE = 0.01;

    private final RandomSource random = RandomSource.create();

    /** The level whose vehicles smoke now. It is not held, because this object outlives it. */
    private WeakReference<Object> home = new WeakReference<>(null);

    private SmokeRule.Crowd smoke = noSmoke();
    private final TyreMarkRule.Room marks =
            new TyreMarkRule.Room((int) (SHARED_PART * TyreMarkParticle.LIMIT.limit()));

    /**
     * Where, when and how fast a particle is born. One object is reused, so a tick makes none.
     * Speeds count in blocks per tick.
     */
    static final class Birth {
        double x;
        double y;
        double z;
        double speedX;
        double speedY;
        double speedZ;

        /** The part of the running tick that is over at the birth, 0 to 1. */
        double partOfTick;

        /** Sets the place and the moment. */
        Birth at(double partOfTick, double x, double y, double z) {
            this.partOfTick = partOfTick;
            this.x = x;
            this.y = y;
            this.z = z;
            return this;
        }

        /**
         * Sets the speed, seen from a vehicle.
         *
         * @param forward blocks per second to its front
         * @param left blocks per second to its left
         * @param up blocks per second upward
         * @param yaw the yaw of the vehicle
         */
        Birth flying(double forward, double left, double up, float yaw) {
            speedX = SmokeRule.perTick(VehicleSpec.offsetX(forward, left, yaw));
            speedY = SmokeRule.perTick(up);
            speedZ = SmokeRule.perTick(VehicleSpec.offsetZ(forward, left, yaw));
            return this;
        }
    }

    /** What a player sees of a vehicle at a distance. */
    enum View {
        /** Nothing. */
        NONE,
        /** Its tyre marks. */
        MARKS,
        /** Everything. */
        ALL
    }

    /** Returns what the camera sees of a vehicle at a place. */
    View viewOf(double x, double y, double z) {
        if (isWithin(MARK_RANGE + LONGEST_REACH, x, y, z)) {
            return isWithin(SMOKE_RANGE + LONGEST_REACH, x, y, z) ? View.ALL : View.MARKS;
        }
        return View.NONE;
    }

    private boolean isWithin(double range, double x, double y, double z) {
        return camera().distanceToSqr(x, y, z) <= range * range;
    }

    private boolean shows(Birth birth) {
        ParticleStatus status = status();
        boolean left =
                status == ParticleStatus.DECREASED
                        ? random.nextInt(DECREASED_LOSS) != 0
                        : status == ParticleStatus.ALL;
        return left && isWithin(SMOKE_RANGE, birth.x, birth.y, birth.z);
    }

    // ---- The running game: a test has a stand-in for each ----

    /** Returns the place of the camera. */
    Vec3 camera() {
        return Minecraft.getInstance().gameRenderer.mainCamera().position();
    }

    /** Returns the option "Particles" of the player. */
    ParticleStatus status() {
        return Minecraft.getInstance().options.particles().get();
    }

    /** Returns a registered type of particle. */
    ParticleType<VehicleParticleOptions> type(
            Supplier<ParticleType<VehicleParticleOptions>> registered) {
        return registered.get();
    }

    /** Makes a particle; null when nothing makes this type. The game may still refuse to add it. */
    @Nullable
    Particle make(Birth birth, ParticleOptions options) {
        return Minecraft.getInstance()
                .particleEngine
                .createParticle(
                        options,
                        birth.x,
                        birth.y,
                        birth.z,
                        birth.speedX,
                        birth.speedY,
                        birth.speedZ);
    }

    // ---- Smoke ----

    private static SmokeRule.Crowd noSmoke() {
        return new SmokeRule.Crowd(SHARED_PART * SmokeParticle.LIMIT.limit(), SMOKE_TICKS);
    }

    /**
     * Takes the level of a vehicle that ticks now. The game has thrown away the smoke of the level
     * before it, so in a new one nobody has asked for a puff yet, whatever its time is.
     *
     * @param level the client's level
     */
    void enter(Object level) {
        if (!home.refersTo(level)) {
            home = new WeakReference<>(level);
            smoke = noSmoke();
        }
    }

    /**
     * Counts puffs that a vehicle would like to make in this tick, so that {@link #smokeShare}
     * shares the limit fairly. Those that the player does not see take no part of it.
     *
     * @param puffs how many, with a part of one
     * @param x where they would be born
     * @param y where they would be born
     * @param z where they would be born
     */
    void wantSmoke(double puffs, double x, double y, double z) {
        if (isWithin(SMOKE_RANGE, x, y, z)) {
            smoke.want(puffs * shownPart(status()));
        }
    }

    private static double shownPart(ParticleStatus status) {
        return switch (status) {
            case ALL -> 1.0;
            case DECREASED -> 1.0 - 1.0 / DECREASED_LOSS;
            case MINIMAL -> 0.0;
        };
    }

    /** Returns the share of its puffs that each vehicle may make at a time of the level, 0 to 1. */
    double smokeShare(long gameTime) {
        return smoke.share(gameTime);
    }

    /**
     * Makes a puff of a tyre.
     *
     * @param birth where, when and how fast
     * @param argb its colour, with the opacity in the high byte
     * @param size its size in blocks
     * @param lifeTicks its life
     */
    void puff(Birth birth, int argb, double size, int lifeTicks) {
        if (shows(birth)) {
            add(birth, options(VehicleInit.SMOKE, argb, size, lifeTicks, 1.0));
        }
    }

    /** Makes a puff of the dust that a landing throws up; as {@link #puff}. */
    void landingPuff(Birth birth, int argb, double size, int lifeTicks) {
        if (shows(birth)
                && make(birth, options(VehicleInit.SMOKE, argb, size, lifeTicks, 1.0))
                        instanceof SmokeParticle puff) {
            puff.bornAt(birth.partOfTick);
            puff.spreadAs(SmokeRule.Spread.LANDING);
        }
    }

    /**
     * Makes a puff that comes out of an exhaust.
     *
     * @param before the outlet at the begin of the running tick
     * @param birth the outlet at its end, the speed out of it, and the moment
     * @param now the outlet at its end
     * @param rise how fast it rises later, in blocks per second
     * @param argb its colour, with the opacity in the high byte
     * @param size its full size in blocks
     * @param lifeTicks its life
     * @param birthShare its width at birth as a share of its size
     */
    @SuppressWarnings("checkstyle:parameternumber")
    void exhaustPuff(
            SmokeRule.Outlet before,
            Birth birth,
            SmokeRule.Outlet now,
            double rise,
            int argb,
            double size,
            int lifeTicks,
            double birthShare) {
        if (shows(birth)
                && make(birth, options(VehicleInit.SMOKE, argb, size, lifeTicks, birthShare))
                        instanceof SmokeParticle puff) {
            puff.leaveExhaust(before, now, SmokeRule.perTick(rise), birth.partOfTick);
        }
    }

    // ---- Sparks and wind ----

    /** Makes a spark; {@code rgb} is its colour. */
    void spark(Birth birth, int rgb, double size, int lifeTicks) {
        if (shows(birth)) {
            int argb = SmokeRule.argb(1.0, rgb);
            add(birth, options(VehicleInit.SPARK, argb, size, lifeTicks, 1.0));
        }
    }

    /** Makes a line of wind that lies along its way; {@code size} is its length in blocks. */
    void windLine(Birth birth, int argb, double size, int lifeTicks) {
        if (shows(birth)) {
            add(birth, options(VehicleInit.WIND_LINE, argb, size, lifeTicks, 1.0));
        }
    }

    // ---- Tyre marks ----

    /**
     * Lays a square of a tyre mark. Marks last for 10 seconds; while so many vehicles mark the
     * ground that the limit would be reached, the oldest ones fade sooner and none has a gap.
     *
     * @param birth its middle on the ground, and when the wheel has left it
     * @param tread the tread of the tyre
     * @param trail the mark, which has just laid the square
     */
    void mark(Birth birth, Tread tread, TyreMarkRule.Trail trail) {
        if (status() == ParticleStatus.MINIMAL
                || !isWithin(MARK_RANGE, birth.x, birth.y, birth.z)) {
            return;
        }
        TyreMark square = new TyreMark(tread, trail.yaw(), trail.printStart(), trail.printEnd());
        if (make(birth, square) instanceof TyreMarkParticle mark) {
            mark.bornAt(birth.partOfTick);
            mark.takeRoom(marks);
        }
    }

    // ---- The view ----

    /** Shakes the view of the local player, who rides the vehicle that landed. */
    void shakeView() {
        VehicleView.shake(SHAKE_SECONDS);
    }

    private VehicleParticleOptions options(
            Supplier<ParticleType<VehicleParticleOptions>> type,
            int argb,
            double size,
            int lifeTicks,
            double birthShare) {
        return new VehicleParticleOptions(
                type(type),
                argb,
                (float) Math.clamp(size, SMALLEST_SIZE, VehicleParticleOptions.MAX_SIZE_BLOCKS),
                Mth.clamp(lifeTicks, 1, VehicleParticleOptions.MAX_LIFE_TICKS),
                (float) Math.clamp(birthShare, SMALLEST_SIZE, 1.0));
    }

    private void add(Birth birth, ParticleOptions options) {
        if (make(birth, options) instanceof VehicleParticle particle) {
            particle.bornAt(birth.partOfTick);
        }
    }
}
