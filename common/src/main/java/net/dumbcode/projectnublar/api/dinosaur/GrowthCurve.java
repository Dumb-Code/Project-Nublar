package net.dumbcode.projectnublar.api.dinosaur;

/**
 * How an animal grows: its growth fraction (0 at birth, 1 for an adult) from the growth clock, and
 * what the fraction gives: the share of the adult size and stats, the age band and the stage. No
 * method allocates, so tick and render code may call them.
 */
public final class GrowthCurve {
    /** The ticks of one Minecraft day. */
    public static final int TICKS_PER_DAY = 24_000;

    /** The ticks between two growth passes of one animal. */
    public static final int PASS_TICKS = 8;

    /** The largest growth fraction of a young animal. */
    public static final double YOUNG_MAX = 0.5;

    /** An animal is adult above this growth fraction. */
    public static final double ADULT_ABOVE = 0.75;

    /** The height difference, in blocks, above which an animal takes its new size. */
    public static final double SIZE_STEP_BLOCKS = 0.01;

    /** The steps in which the stats rise from birth to adult (start value). */
    public static final int STAT_STEPS = 1_000;

    /** The growth fraction at which stage 2 starts, and the voice starts to get deeper. */
    private static final double SECOND_STAGE_FROM = 0.25;

    /** The voice of a hatchling, as vanilla's baby; an adult's is 1. */
    private static final double HATCHLING_VOICE_PITCH = 1.5;

    /** The step of a hatchling, times the pitch of the block (start value); an adult's is 1. */
    private static final double HATCHLING_STEP_PITCH = 2.0;

    private GrowthCurve() {
        throw new AssertionError();
    }

    /**
     * Returns the growth fraction of an animal.
     *
     * @param clock the growth clock now, in ticks
     * @param birthStamp the growth clock at the animal's birth, in ticks
     * @param growthDays the species' days from birth to adult; 0 gives an adult
     * @return the fraction, held in 0 to 1
     */
    public static double fraction(long clock, long birthStamp, int growthDays) {
        return fractionOfAge(clock - birthStamp, growthTicks(growthDays));
    }

    /**
     * Returns the growth fraction of an age.
     *
     * @param ageTicks the age, in ticks
     * @param growthTicks the ticks from birth to adult; 0 gives an adult
     * @return the fraction, held in 0 to 1
     */
    public static double fractionOfAge(long ageTicks, long growthTicks) {
        return growthTicks <= 0 ? 1.0 : Math.clamp((double) ageTicks / growthTicks, 0.0, 1.0);
    }

    /**
     * Returns the birth stamp that gives an animal a growth fraction now, to the nearest tick.
     *
     * @param clock the growth clock now, in ticks
     * @param fraction the wanted growth fraction, held in 0 to 1
     * @param growthDays the species' days from birth to adult
     * @return the birth stamp, a growth clock value; it can be negative
     */
    public static long birthStampFor(long clock, double fraction, int growthDays) {
        return clock - Math.round(Math.clamp(fraction, 0.0, 1.0) * growthTicks(growthDays));
    }

    /**
     * Returns the growth time of a species in ticks.
     *
     * @param growthDays the species' days from birth to adult
     * @return the ticks from birth to adult, 0 or more
     */
    public static long growthTicks(int growthDays) {
        return (long) Math.max(0, growthDays) * TICKS_PER_DAY;
    }

    /**
     * Returns the share of the adult height: a straight line from the hatchling share to the infant
     * share, then a straight line to 1. It is exactly 1 at the fraction 1, because {@link
     * #sizeMoved} compares the last step with the adult height.
     *
     * @param fraction the growth fraction, 0 to 1
     * @param hatchling the share at birth
     * @param infant the share at the infant point
     * @param infantFraction the growth fraction of the infant point, above 0 and below 1
     * @return the share of the adult height
     */
    public static double sizeShare(
            double fraction, double hatchling, double infant, double infantFraction) {
        if (fraction < infantFraction) {
            return hatchling + (infant - hatchling) * (fraction / infantFraction);
        }
        // The brackets keep the ratio, and so the share, at exactly 1 for an adult.
        return infant + (1 - infant) * ((fraction - infantFraction) / (1 - infantFraction));
    }

    /**
     * Returns the share of the adult maximum health, which rises with the square root of the
     * fraction: fast at first, then slowly.
     *
     * @param fraction the growth fraction, 0 to 1
     * @param hatchlingShare the share at birth
     * @return the share of the adult maximum health
     */
    public static double healthShare(double fraction, double hatchlingShare) {
        return linearShare(Math.sqrt(fraction), hatchlingShare);
    }

    /**
     * Returns the share of an adult value that rises in a straight line from birth to adult: the
     * attack, the armour and the ground speed.
     *
     * @param fraction the growth fraction, 0 to 1
     * @param hatchlingShare the share at birth
     * @return the share of the adult value
     */
    public static double linearShare(double fraction, double hatchlingShare) {
        return hatchlingShare + (1 - hatchlingShare) * fraction;
    }

    /**
     * Returns the growth fraction that the stats of an animal use: the fraction, rounded down to
     * one of {@link #STAT_STEPS} steps from birth to adult. The steps are even in the square root,
     * which the health follows ({@link #healthShare}), so each one is the same small rise of the
     * maximum health. The server sends the stats once per step and not in every pass.
     *
     * @param fraction the growth fraction, 0 to 1
     * @return the fraction of the last step; 0 at birth and 1 for a fraction of 1
     */
    public static double statFraction(double fraction) {
        double step = Math.floor(Math.sqrt(fraction) * STAT_STEPS) / STAT_STEPS;
        return step * step;
    }

    /**
     * Returns the middle pitch of an animal's voice: a hatchling's up to a quarter grown, then a
     * straight line down to 1 where the animal is adult (start value: the line is a guess).
     *
     * @param fraction the growth fraction, 0 to 1
     * @return the pitch, 1.5 to 1
     */
    public static double voicePitch(double fraction) {
        double deepened = (fraction - SECOND_STAGE_FROM) / (ADULT_ABOVE - SECOND_STAGE_FROM);
        return HATCHLING_VOICE_PITCH + (1 - HATCHLING_VOICE_PITCH) * Math.clamp(deepened, 0.0, 1.0);
    }

    /**
     * Returns the middle pitch of an animal's step, times the block's own: a straight line down
     * from the hatchling to the adult, so every older animal steps lower than a younger one.
     *
     * @param fraction the growth fraction, 0 to 1
     * @return the pitch, 2 to 1
     */
    public static double stepPitch(double fraction) {
        return linearShare(fraction, HATCHLING_STEP_PITCH);
    }

    /**
     * Returns whether an animal is young: at most half grown.
     *
     * @param fraction the growth fraction, 0 to 1
     * @return whether the fraction is at most {@link #YOUNG_MAX}
     */
    public static boolean isYoung(double fraction) {
        return fraction <= YOUNG_MAX;
    }

    /**
     * Returns whether an animal is adult: more than three quarters grown.
     *
     * @param fraction the growth fraction, 0 to 1
     * @return whether the fraction is above {@link #ADULT_ABOVE}
     */
    public static boolean isAdult(double fraction) {
        return fraction > ADULT_ABOVE;
    }

    /**
     * Returns the growth stage: 1 below a quarter grown, 2 for the rest of the young band, 3
     * between the bands and 4 for an adult.
     *
     * @param fraction the growth fraction, 0 to 1
     * @return the stage, 1 to 4
     */
    public static int stage(double fraction) {
        if (fraction < SECOND_STAGE_FROM) {
            return 1;
        }
        if (isYoung(fraction)) {
            return 2;
        }
        return isAdult(fraction) ? 4 : 3;
    }

    /**
     * Returns whether an animal must take a new size: it has none yet, the wanted height differs by
     * more than {@link #SIZE_STEP_BLOCKS}, or this is the last step to the adult height.
     *
     * @param heightInUse the height in use, in blocks; NaN before the first size
     * @param wanted the wanted height, in blocks
     * @param adultHeight the adult height, in blocks
     * @return whether the size must change
     */
    public static boolean sizeMoved(double heightInUse, double wanted, double adultHeight) {
        if (Double.isNaN(heightInUse) || Math.abs(wanted - heightInUse) > SIZE_STEP_BLOCKS) {
            return true;
        }
        return Double.compare(wanted, adultHeight) == 0
                && Double.compare(heightInUse, adultHeight) != 0;
    }
}
