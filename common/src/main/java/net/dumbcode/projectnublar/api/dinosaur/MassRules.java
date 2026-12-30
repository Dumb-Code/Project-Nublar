package net.dumbcode.projectnublar.api.dinosaur;

import java.util.OptionalDouble;

/**
 * The formulas of an animal's body: its height, scale and mass, and what follows from them (the
 * knockback resistance, the push between two bodies, the step height, the speed-up ticks and the
 * turn rate). No method allocates, so tick and render code may call them.
 */
public final class MassRules {
    /**
     * The blocks that a walking body moves per tick for each squared unit of its movement speed, on
     * ground with vanilla's normal friction: each tick keeps 0.6 × 0.91 of the last tick's motion.
     */
    public static final double GROUND_BLOCKS_PER_SPEED_SQUARED = 1 / (1 - 0.6 * 0.91);

    private static final double TICKS_PER_SECOND = 20.0;

    /** Up to this share of the walk clip's speed, only the walk clip shows (F2.2 design). */
    private static final double ONLY_WALK_CLIP = 1.1;

    /** From this share of the run clip's speed on, only the run clip shows (F2.2 design). */
    private static final double ONLY_RUN_CLIP = 0.97;

    /** The fastest pace backward, against the speed of the walk clip (F2.2 design). */
    private static final double BACK_PER_WALK_CLIP = 1.8;

    /** No animal goes backward faster than this, in blocks per second (F2.2 design). */
    private static final double MAX_BACK_SPEED = 2.6;

    /** The limits of vanilla's {@code SCALE} attribute. */
    private static final double MIN_SCALE_ATTRIBUTE = 0.0625;

    private static final double MAX_SCALE_ATTRIBUTE = 16.0;

    /** The mass of one cubic block of a body that is not a dinosaur: a player gets 65 kg. */
    private static final double BOX_KG_PER_CUBIC_BLOCK = 100.0;

    /** A body this many times lighter than another does not push it. */
    private static final double NO_PUSH_MASS_RATIO = 10.0;

    private static final int MIN_SPEED_CHANGE_TICKS = 2;
    private static final double BRAKING_SHARE = 2.0 / 3.0;

    private static final double MIN_STEP_BLOCKS = 1.0;

    private static final double MIN_TURN_DEGREES = 2.0;
    private static final double MAX_TURN_DEGREES = 30.0;
    private static final double PERCENT = 100.0;

    /** The speed-up per degree of top turn: 2 degrees per tick at a top turn of 10. */
    private static final double SPEED_UP_PER_TURN = 0.2;

    private MassRules() {
        throw new AssertionError();
    }

    /**
     * Returns the adult height: base height × size factor, held inside the species' height range.
     *
     * @param baseHeight the species' base height, in blocks
     * @param sizeFactor the size factor of the gene and the rolled size
     * @param rangeMin the smallest adult height, in blocks; empty for no lower limit
     * @param rangeMax the largest adult height, in blocks; empty for no upper limit
     * @return the adult height, in blocks
     */
    public static double adultHeight(
            double baseHeight,
            double sizeFactor,
            OptionalDouble rangeMin,
            OptionalDouble rangeMax) {
        double atLeastMin = Math.max(baseHeight * sizeFactor, rangeMin.orElse(0));
        return Math.min(atLeastMin, rangeMax.orElse(Double.POSITIVE_INFINITY));
    }

    /**
     * Returns the size ratio: a height against the species' base height.
     *
     * @param heightBlocks the height in use, in blocks
     * @param baseHeight the species' base height, in blocks, above 0
     * @return the size ratio; NaN for a NaN height
     */
    public static double sizeRatio(double heightBlocks, double baseHeight) {
        return heightBlocks / baseHeight;
    }

    /**
     * Returns the value of the {@code SCALE} attribute: the size ratio inside vanilla's limits.
     *
     * @param sizeRatio the size ratio
     * @return the attribute value, 0.0625 to 16
     */
    public static double scaleAttribute(double sizeRatio) {
        return Math.clamp(sizeRatio, MIN_SCALE_ATTRIBUTE, MAX_SCALE_ATTRIBUTE);
    }

    /**
     * Returns the part of the size ratio that the {@code SCALE} attribute cannot hold.
     *
     * @param sizeRatio the size ratio
     * @return the factor, 1 unless the attribute is at a limit
     */
    public static double restFactor(double sizeRatio) {
        return sizeRatio / scaleAttribute(sizeRatio);
    }

    /**
     * Returns the mass of a dinosaur, which follows its volume: the cube of the size ratio.
     *
     * @param adultMassKg the species' adult mass, in kg
     * @param sizeRatio the size ratio
     * @return the mass, in kg
     */
    public static double massKg(double adultMassKg, double sizeRatio) {
        return adultMassKg * sizeRatio * sizeRatio * sizeRatio;
    }

    /**
     * Returns the knockback resistance: it rises with the logarithm of the mass, from 0 at the zero
     * mass to the largest value at the full mass.
     *
     * @param massKg the animal's mass, in kg, 0 or more
     * @param zeroKg the mass up to which the resistance is 0, in kg, above 0
     * @param fullKg the mass from which the resistance is the largest, in kg, above {@code zeroKg}
     * @param maxResistance the largest resistance, 0 to 1
     * @return the resistance, 0 to {@code maxResistance}
     */
    public static double knockbackResistance(
            double massKg, double zeroKg, double fullKg, double maxResistance) {
        double share = Math.log10(massKg / zeroKg) / Math.log10(fullKg / zeroKg);
        return maxResistance * Math.clamp(share, 0.0, 1.0);
    }

    /**
     * Returns the mass of a living body that is not a dinosaur, from its box.
     *
     * @param boxWidth the width of the box, in blocks
     * @param boxHeight the height of the box, in blocks
     * @return the mass, in kg
     */
    public static double boxKg(double boxWidth, double boxHeight) {
        return BOX_KG_PER_CUBIC_BLOCK * boxWidth * boxWidth * boxHeight;
    }

    /**
     * Returns the share of vanilla's push that a body takes from a body that it touches. Two equal
     * bodies take the whole push, as in vanilla.
     *
     * @param ownKg the mass of the body that is pushed, in kg, above 0
     * @param otherKg the mass of the other body, in kg
     * @return the share, 0 to 1; 0 when the other body is more than ten times lighter
     */
    public static double pushShare(double ownKg, double otherKg) {
        if (otherKg < ownKg / NO_PUSH_MASS_RATIO) {
            return 0.0;
        }
        return Math.min(1.0, 2 * otherKg / (ownKg + otherKg));
    }

    /**
     * Returns the ticks that an animal needs to reach its speed; a smaller animal needs fewer.
     *
     * @param adultTicks the ticks of an adult
     * @param sizeRatio the size ratio
     * @return the ticks, 2 or more
     */
    public static int accelerationTicks(int adultTicks, double sizeRatio) {
        return atLeastMinTicks(adultTicks * sizeRatio);
    }

    /**
     * Returns the ticks that an animal needs to stop: two thirds of the ticks to reach its speed.
     *
     * @param accelerationTicks the ticks to reach the speed
     * @return the ticks, 2 or more
     */
    public static int brakingTicks(int accelerationTicks) {
        return atLeastMinTicks(accelerationTicks * BRAKING_SHARE);
    }

    private static int atLeastMinTicks(double ticks) {
        return (int) Math.max(MIN_SPEED_CHANGE_TICKS, Math.round(ticks));
    }

    /**
     * Returns the step height of a species with no step of its own: a quarter of the height of its
     * movement box, rounded up to a half block.
     *
     * @param boxHeight the height of the movement box, in blocks
     * @return the step height, in blocks, 1 or more
     */
    public static double stepHeight(double boxHeight) {
        return Math.max(MIN_STEP_BLOCKS, Math.ceil(boxHeight / 2) / 2);
    }

    /**
     * Returns the step height of a species that has one in its file: that step times the size,
     * rounded down to a half block.
     *
     * @param adultStepBlocks the step height of an adult of the base height, in blocks
     * @param sizeRatio the size ratio of the animal
     * @return the step height, in blocks, 1 or more
     */
    public static double speciesStepHeight(double adultStepBlocks, double sizeRatio) {
        return Math.max(MIN_STEP_BLOCKS, Math.floor(adultStepBlocks * sizeRatio * 2) / 2);
    }

    /**
     * Returns the factor on the movement speed attribute that gives a share of the ground speed.
     * The ground speed rises with the square of the attribute, so the factor is the square root.
     *
     * @param groundSpeedShare the wanted share of the ground speed, 0 or more
     * @return the factor on the attribute
     */
    public static double attributeFactor(double groundSpeedShare) {
        return Math.sqrt(groundSpeedShare);
    }

    /**
     * Returns the movement speed attribute that moves an animal at a pace on flat ground, at the
     * speed modifier 1.
     *
     * @param walkBlocksPerSecond the pace, in blocks per second, 0 or more
     * @return the attribute value
     */
    public static double speedAttribute(double walkBlocksPerSecond) {
        return Math.sqrt(walkBlocksPerSecond / TICKS_PER_SECOND / GROUND_BLOCKS_PER_SPEED_SQUARED);
    }

    /**
     * Returns the speed modifier that turns the walk of a species into its run. It works on the
     * animal's own attribute, so it holds for each age and each speed gene.
     *
     * @param walkBlocksPerSecond the species' walk speed, in blocks per second, above 0
     * @param runBlocksPerSecond the species' run speed, in blocks per second, 0 or more
     * @return the speed modifier of the run
     */
    public static double runModifier(double walkBlocksPerSecond, double runBlocksPerSecond) {
        return Math.sqrt(runBlocksPerSecond / walkBlocksPerSecond);
    }

    /**
     * Returns amble x (top / amble)^wish, for a wish held to 0 to 1. Even steps of the wish are
     * even factors of the speed.
     *
     * @param ambleSpeed the slowest pace, in blocks per second, above 0
     * @param topSpeed the fastest pace, in blocks per second, the amble or more
     * @param wish how fast the animal wants to go: 0 for the amble, 1 for the top speed
     * @return the speed, in blocks per second
     */
    public static double paceSpeed(double ambleSpeed, double topSpeed, double wish) {
        return ambleSpeed * Math.pow(topSpeed / ambleSpeed, Math.clamp(wish, 0.0, 1.0));
    }

    /**
     * Returns the wish that gives a speed: ln(speed / amble) / ln(top / amble), held to 0 to 1.
     *
     * @param ambleSpeed the slowest pace, in blocks per second, above 0
     * @param topSpeed the fastest pace, in blocks per second, the amble or more
     * @param speed the wanted speed, in blocks per second, above 0
     * @return the wish; 0 for an animal whose amble is its top speed
     */
    public static double paceWish(double ambleSpeed, double topSpeed, double speed) {
        if (topSpeed <= ambleSpeed) {
            return 0.0;
        }
        double wish = Math.log(speed / ambleSpeed) / Math.log(topSpeed / ambleSpeed);
        return Math.clamp(wish, 0.0, 1.0);
    }

    /**
     * Returns a number from a range: below and above its middle with equal chance, and evenly
     * inside each half. The middle need not lie half-way.
     *
     * @param lowest the lower end
     * @param middle the middle, the lower end or more
     * @param highest the upper end, the middle or more
     * @param draw a random number, 0 to below 1
     */
    public static double drawRoundMiddle(
            double lowest, double middle, double highest, double draw) {
        double fromMiddle = 2 * draw - 1;
        double half = fromMiddle < 0 ? middle - lowest : highest - middle;
        return middle + fromMiddle * half;
    }

    /**
     * Returns the fastest backward speed: the smaller of 1.8 x W and 2.6.
     *
     * @param walkClipSpeed the speed that the walk clip is made for, W, in blocks per second
     * @return the speed, in blocks per second, above 0 for a W above 0
     */
    public static double backSpeed(double walkClipSpeed) {
        return Math.min(BACK_PER_WALK_CLIP * walkClipSpeed, MAX_BACK_SPEED);
    }

    /**
     * Returns whether there are speeds between the last one of the walk clip alone and the first
     * one of the run clip alone, so that {@link #runClipShare} has a share for each speed.
     *
     * @param walkClipSpeed the speed that the walk clip is made for, W
     * @param runClipSpeed the speed that the run clip is made for, R, in the same unit
     */
    static boolean canMixClips(double walkClipSpeed, double runClipSpeed) {
        return ONLY_WALK_CLIP * walkClipSpeed < ONLY_RUN_CLIP * runClipSpeed;
    }

    /**
     * Returns the share of the run clip: x = (v - 1.1 W) / (0.97 R - 1.1 W), held to 0 to 1, then
     * x*x*(3 - 2x).
     *
     * @param speed the speed of the animal, v, in blocks per second
     * @param walkClipSpeed the speed that the walk clip is made for, W, in blocks per second
     * @param runClipSpeed the speed that the run clip is made for, R, in blocks per second; 0.97 R
     *     is above 1.1 W
     * @return the share, 0 for the walk clip alone to 1 for the run clip alone
     */
    public static double runClipShare(double speed, double walkClipSpeed, double runClipSpeed) {
        double onlyWalk = ONLY_WALK_CLIP * walkClipSpeed;
        double onlyRun = ONLY_RUN_CLIP * runClipSpeed;
        double x = Math.clamp((speed - onlyWalk) / (onlyRun - onlyWalk), 0.0, 1.0);
        return x * x * (3 - 2 * x);
    }

    /**
     * Returns the top turn: a straight line from the hatchling rate to the adult rate, changed by
     * the agility gene.
     *
     * @param adultRate the adult's top turn, in degrees per tick
     * @param hatchlingRate the hatchling's top turn, in degrees per tick
     * @param fraction the growth fraction, 0 to 1
     * @param agilityPercent the agility gene's percent, held in -100 to 100
     * @param spread the share that the gene adds at 100 percent and takes at -100
     * @return the top turn, in degrees per tick, held in 2 to 30
     */
    public static double maxTurn(
            double adultRate,
            double hatchlingRate,
            double fraction,
            double agilityPercent,
            double spread) {
        double ageRate = hatchlingRate + (adultRate - hatchlingRate) * fraction;
        double geneFactor = 1 + spread * Math.clamp(agilityPercent / PERCENT, -1.0, 1.0);
        return Math.clamp(ageRate * geneFactor, MIN_TURN_DEGREES, MAX_TURN_DEGREES);
    }

    /**
     * Returns how much a turn speeds up and brakes in each tick: a fifth of the top turn.
     *
     * @param maxTurn the top turn, in degrees per tick
     * @return the change of the turn rate, in degrees per tick, each tick
     */
    public static float turnSpeedUp(double maxTurn) {
        return (float) (SPEED_UP_PER_TURN * maxTurn);
    }
}
