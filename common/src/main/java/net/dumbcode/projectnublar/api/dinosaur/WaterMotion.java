package net.dumbcode.projectnublar.api.dinosaur;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.OptionalInt;
import org.jetbrains.annotations.Nullable;

/**
 * The rules of an animal in water (F2.1): when it wades and when it swims, the height that it
 * floats at, how it settles there, how a swim sprint builds up, what a swim costs and where a tired
 * swimmer looks for a bank.
 *
 * <p>Pure functions of their arguments. No method but {@link #bankRays} allocates, so tick and path
 * code may call them.
 */
public final class WaterMotion {
    /** The pull that sets how fast a floating body settles, in blocks per tick squared. */
    private static final double SETTLE_GRAVITY = 0.08;

    /** The factors of the damping series 1 + w + 0.48 w^2 + 0.235 w^3, which is close to e^w. */
    private static final double DAMPING_SQUARE = 0.48;

    private static final double DAMPING_CUBE = 0.235;

    /** The largest vertical motion of a swimmer, in blocks per tick. */
    private static final double MAX_VERTICAL_SPEED = 0.8;

    /** How far above its feet a body aims while no surface is in reach, in blocks. */
    private static final double RISE_BLOCKS = 1.0;

    /** The largest part of the entry depth that the exit gap takes. */
    private static final double MAX_GAP_SHARE = 0.5;

    /** What the rounding of several ramp steps may leave before the goal. */
    private static final double RAMP_ROUNDING = 1.0E-9;

    /** The bearings of a bank search, a half quarter turn from one to the next. */
    private static final int BANK_RAYS = 8;

    /** From one look of a ray to the next, in blocks. */
    private static final int BANK_STEP_BLOCKS = 2;

    private WaterMotion() {
        throw new AssertionError("No WaterMotion instances");
    }

    /** How an animal moves through the place where it is. */
    public enum Mode {
        /** Not known yet: the first update after a load or a spawn resolves it. */
        UNSET,
        /** No water at the feet. */
        LAND,
        /** The animal walks on the ground under the water. */
        WADE,
        /** The animal floats. */
        SWIM
    }

    /** What is at the top of the water. */
    public enum Surface {
        /** There is no water. */
        NONE,
        /** The surface is in reach, with nothing on it. */
        OPEN,
        /** A block with a collision shape lies on the water. */
        ROOFED,
        /** The scan ended in water. */
        SUBMERGED
    }

    /**
     * The water at one block column.
     *
     * @param depth the water surface minus the top of the solid shape below it, in blocks; the part
     *     that the scan saw when {@code deep} is true or the surface is {@code SUBMERGED}; 0 with
     *     no water
     * @param deep whether the scan found no ground
     * @param surface what is at the top of the water
     * @param surfaceY the height of the water surface; NaN for {@code NONE} and {@code SUBMERGED}
     * @param roofY the bottom of the shape on the water; NaN unless the surface is {@code ROOFED}
     * @param waterTopY the block top of the highest water cell that the scan saw; NaN with no water
     */
    public record Column(
            double depth,
            boolean deep,
            Surface surface,
            double surfaceY,
            double roofY,
            double waterTopY) {}

    /**
     * The vertical motion that a floating animal keeps between two ticks. One object per animal.
     */
    public static final class FloatState {
        /** The speed of the settling step, in blocks per tick. */
        public double velocity;

        /** The vertical motion that the last swim step left, in blocks per tick. */
        public double lastVy;
    }

    /**
     * The block columns round a swimmer, as a bank search reads them. Each column is given by how
     * far it is from the animal on the two level axes, in blocks.
     */
    public interface BankColumns {
        /** Returns whether the game runs the animals in this column now. Loads no chunk. */
        boolean isTicking(int blocksX, int blocksZ);

        /**
         * Returns the block row in which the feet of the animal are when it stands or wades in this
         * column; empty where it swims, where it does not fit and where there is no ground for it.
         */
        OptionalInt standRow(int blocksX, int blocksZ);
    }

    /**
     * A place where a swimmer can stand.
     *
     * @param blocksX how far it is from the animal on the x axis, in blocks
     * @param blocksZ how far it is from the animal on the z axis, in blocks
     * @param row the block row of the feet there
     */
    public record Bank(int blocksX, int blocksZ, int row) {
        private int distanceSqr() {
            return this.blocksX * this.blocksX + this.blocksZ * this.blocksZ;
        }
    }

    /**
     * Returns the depth above which an animal swims.
     *
     * @param wadeShare the part of its height that the animal wades in
     * @param heightBlocks the height of the animal, in blocks
     * @return the entry depth, in blocks
     */
    public static double swimEntryDepth(double wadeShare, double heightBlocks) {
        return wadeShare * heightBlocks;
    }

    /**
     * Returns the depth below which a swimmer on the ground wades again. It is less than the entry
     * depth, so an uneven bank does not switch the mode at each block, and at least half of it, so
     * a hatchling can leave the water. It is never more than the depth at which the animal floats:
     * in deeper water its feet do not reach the ground, so it could not wade there.
     *
     * @param entry the entry depth, in blocks
     * @param gapShare the gap between the two depths, as a share of the entry depth
     * @param gapMinBlocks the smallest gap, in blocks
     * @param floatDepth how deep the feet are when the animal floats, in blocks
     * @return the exit depth, in blocks
     */
    public static double exitDepth(
            double entry, double gapShare, double gapMinBlocks, double floatDepth) {
        double gap = Math.min(MAX_GAP_SHARE * entry, Math.max(gapMinBlocks, gapShare * entry));
        return Math.min(entry - gap, floatDepth);
    }

    /**
     * Returns how an animal with this entry depth moves through a column, with no regard to how it
     * moves now.
     *
     * @param column the water
     * @param entry the entry depth of the animal, in blocks
     * @return {@code LAND}, {@code WADE} or {@code SWIM}
     */
    public static Mode classify(Column column, double entry) {
        if (column.surface() == Surface.NONE) {
            return Mode.LAND;
        }
        return column.deep() || column.depth() > entry ? Mode.SWIM : Mode.WADE;
    }

    /**
     * Returns the mode after this update.
     *
     * @param mode the mode now
     * @param column the water at the animal
     * @param entry the entry depth, in blocks
     * @param exit the exit depth, in blocks
     * @param onGround whether the animal stands on the ground
     * @param heightBlocks the height of the animal; NaN before its first growth pass, which keeps
     *     {@code UNSET}
     * @return the new mode
     */
    public static Mode nextMode(
            Mode mode,
            Column column,
            double entry,
            double exit,
            boolean onGround,
            double heightBlocks) {
        if (mode == Mode.UNSET && Double.isNaN(heightBlocks)) {
            return Mode.UNSET;
        }

        Mode byDepth = classify(column, entry);
        if (byDepth != Mode.WADE) {
            return byDepth;
        }

        // Between the two depths the animal keeps what it does; a new one goes by its feet.
        return switch (mode) {
            case LAND, WADE -> Mode.WADE;
            case SWIM -> onGround && column.depth() < exit ? Mode.WADE : Mode.SWIM;
            case UNSET -> onGround || column.depth() < exit ? Mode.WADE : Mode.SWIM;
        };
    }

    /**
     * Returns the height at which the feet of a swimmer come to rest. It is finite for each column
     * with water.
     *
     * @param column the water at the animal
     * @param feetY the height of the feet
     * @param waterline the part of the body that is under water
     * @param heightBlocks the height of the animal, in blocks
     * @return the wanted height of the feet; {@code feetY} with no water
     */
    public static double floatTarget(
            Column column, double feetY, double waterline, double heightBlocks) {
        double line = column.surfaceY() - waterline * heightBlocks;
        return switch (column.surface()) {
            case NONE -> feetY;
            case OPEN -> line;
            case ROOFED -> Math.min(line, column.roofY() - heightBlocks);
            case SUBMERGED -> feetY + RISE_BLOCKS;
        };
    }

    /**
     * Returns the vertical motion of a swimmer for this tick: one critically damped step to the
     * target. From rest the feet never pass the target. Writes {@code state.velocity}.
     *
     * @param state the motion that the animal keeps
     * @param feetY the height of the feet
     * @param target the wanted height of the feet
     * @param waterline the part of the body that is under water, above 0
     * @param heightBlocks the height of the animal, in blocks, above 0
     * @param omegaCap the fastest settling, per tick; a small body reaches it
     * @return the vertical motion, −0.8 to 0.8 blocks per tick
     */
    public static double nextFloat(
            FloatState state,
            double feetY,
            double target,
            double waterline,
            double heightBlocks,
            double omegaCap) {
        double omega = Math.min(omegaCap, Math.sqrt(SETTLE_GRAVITY / (waterline * heightBlocks)));
        double square = omega * omega;
        double keep = 1 / (1 + omega + DAMPING_SQUARE * square + DAMPING_CUBE * square * omega);
        double error = feetY - target;
        double pull = state.velocity + omega * error;

        state.velocity = (state.velocity - omega * pull) * keep;
        double step = target + (error + pull) * keep - feetY;
        return Math.clamp(step, -MAX_VERTICAL_SPEED, MAX_VERTICAL_SPEED);
    }

    /**
     * Returns the swim speed factor after one tick: one step toward the goal, and the goal itself
     * when it is within that step.
     *
     * @param factor the factor now, 1 or more
     * @param goal the wanted factor: 1, or {@code sprintFactor} for a sprint
     * @param sprintFactor the factor of a full sprint
     * @param accelerationTicks the ticks from calm to a full sprint, above 0
     * @param brakingTicks the ticks from a full sprint to calm, above 0
     * @return the new factor
     */
    public static double nextSwimFactor(
            double factor,
            double goal,
            double sprintFactor,
            int accelerationTicks,
            int brakingTicks) {
        boolean faster = goal > factor;
        double step =
                faster
                        ? (sprintFactor - 1) / accelerationTicks
                        : Math.max(sprintFactor - 1, factor - 1) / brakingTicks;
        if (Math.abs(goal - factor) <= step + RAMP_ROUNDING) {
            return goal;
        }
        return faster ? factor + step : factor - step;
    }

    /**
     * Returns the stamina that a swimmer loses per second.
     *
     * @param maxStamina the full stamina bar
     * @param runSeconds the seconds in which a run empties a full bar, above 0
     * @param calmShare the drain of a calm swim, as a share of a sprint's
     * @param sprint whether the animal sprints
     * @return the stamina points per second
     */
    public static double swimDrainPerSecond(
            double maxStamina, int runSeconds, double calmShare, boolean sprint) {
        double running = maxStamina / runSeconds;
        return sprint ? running : calmShare * running;
    }

    /**
     * Looks for the banks round a swimmer: along 8 bearings, one column each 2 blocks. A ray ends
     * at its first bank, or at a column that the game does not run. So it asks for at most 8 x
     * ceil(radius / 2) columns.
     *
     * @param radiusBlocks how far a ray goes, in blocks
     * @param columns the columns round the animal
     * @return the first bank of each ray that has one, the nearest first
     */
    public static List<Bank> bankRays(int radiusBlocks, BankColumns columns) {
        List<Bank> banks = new ArrayList<>(BANK_RAYS);
        for (int ray = 0; ray < BANK_RAYS; ray++) {
            Bank bank = firstBank(2 * Math.PI * ray / BANK_RAYS, radiusBlocks, columns);
            if (bank != null) {
                banks.add(bank);
            }
        }
        banks.sort(Comparator.comparingInt(Bank::distanceSqr));
        return banks;
    }

    private static @Nullable Bank firstBank(double bearing, int radiusBlocks, BankColumns columns) {
        int looks = Math.ceilDiv(radiusBlocks, BANK_STEP_BLOCKS);
        for (int look = 1; look <= looks; look++) {
            int blocks = Math.min(look * BANK_STEP_BLOCKS, radiusBlocks);
            int x = (int) Math.round(blocks * Math.cos(bearing));
            int z = (int) Math.round(blocks * Math.sin(bearing));
            if (!columns.isTicking(x, z)) {
                return null;
            }
            OptionalInt row = columns.standRow(x, z);
            if (row.isPresent()) {
                return new Bank(x, z, row.getAsInt());
            }
        }
        return null;
    }
}
