package net.dumbcode.projectnublar.entity.dinosaur;

import java.util.Optional;
import net.dumbcode.projectnublar.api.dinosaur.SkinNumbers;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesGait;
import net.dumbcode.projectnublar.entity.dinosaur.animation.AnimationChoice;
import net.dumbcode.projectnublar.entity.dinosaur.animation.WalkLegs;
import net.dumbcode.projectnublar.util.DinoAnimationLengths;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

/**
 * The gait numbers of one animal, from the values of its species and of the model that it draws.
 * They are made again only when one of these changes or the animal grows, so tick and frame code
 * may ask. Both sides work them out alike. Each game side needs an object of its own.
 */
public final class GaitNumbers {
    private static final double TICKS_PER_SECOND = 20.0;

    private @Nullable SkinNumbers source;
    private @Nullable Identifier model;
    private float scale;
    private boolean isLow;
    private GaitMix.@Nullable Numbers numbers;

    /** Those on two legs of a species that walks on four too; for any other one the same object. */
    private GaitMix.@Nullable Numbers onTwoLegs;

    /** Where in the walk clip each foot lands, for both ({@link #landings}). */
    private double[] landsAt = {};

    private double[] landsAtOnTwoLegs = {};

    /** Returns the gait numbers of the animal, which is the same one at each call. */
    public GaitMix.Numbers of(Dinosaur animal) {
        return this.of(animal, false);
    }

    /**
     * Returns the gait numbers of the animal, which is the same one at each call.
     *
     * @param animal the animal
     * @param isOnTwoLegs whether it goes on two legs now; it counts only for a species that walks
     *     on four too ({@link #hasTwoGaits})
     */
    public GaitMix.Numbers of(Dinosaur animal, boolean isOnTwoLegs) {
        this.follow(animal);
        return isOnTwoLegs ? this.onTwoLegs : this.numbers;
    }

    /**
     * Returns the phase of the walk clip in which each foot lands, in the order of {@link
     * WalkLegs.Leg}; empty for a species that is not measured. Do not change the array.
     *
     * @param animal the animal
     * @param isOnTwoLegs as in {@link #of(Dinosaur, boolean)}
     */
    double[] landings(Dinosaur animal, boolean isOnTwoLegs) {
        this.follow(animal);
        return isOnTwoLegs ? this.landsAtOnTwoLegs : this.landsAt;
    }

    /** Returns whether the species of the animal walks on four legs and goes up on two to run. */
    public boolean hasTwoGaits(Dinosaur animal) {
        this.follow(animal);
        return this.onTwoLegs != this.numbers;
    }

    private void follow(Dinosaur animal) {
        SkinNumbers source = animal.skinSet().numbers();
        Identifier model = animal.drawnModel();
        float scale = animal.scaleFactor();
        boolean isLow = animal.isCrouching();
        if (this.numbers == null
                || source != this.source
                || scale != this.scale
                || isLow != this.isLow
                || !model.equals(this.model)) {
            this.source = source;
            this.model = model;
            this.scale = scale;
            this.isLow = isLow;
            this.make(animal);
        }
    }

    /**
     * Returns how the clips of a model step: its own gait, else that of its species, or null for a
     * species that names none.
     */
    static @Nullable SpeciesGait gaitOf(SkinNumbers numbers, Identifier model) {
        SpeciesGait own = numbers.gaitByModel().get(model.getPath());
        return own == null ? numbers.gait().orElse(null) : own;
    }

    private void make(Dinosaur animal) {
        WalkLegs legs = animal.walkLegs();
        this.landsAt = landingPhases(legs);
        this.landsAtOnTwoLegs = this.landsAt;
        SpeciesGait gait = gaitOf(this.source, this.model);
        if (gait == null) {
            this.numbers = walkOnly(animal.walkBlocksPerTick(), walkTicks(this.model), legs);
            this.onTwoLegs = this.numbers;
            return;
        }
        double sizeRatio = this.scale / animal.adultScaleOffset();
        if (gait.uprightWalk().isPresent()) {
            this.numbers = onFourLegs(gait, sizeRatio, legs);
            WalkLegs twoLegs = WalkLegs.onTwoLegs(this.model.getPath());
            this.onTwoLegs = onTwoLegs(gait, gait.uprightWalk().get(), sizeRatio, twoLegs);
            this.landsAtOnTwoLegs = landingPhases(twoLegs);
            return;
        }
        GaitMix.Numbers upright = of(gait, sizeRatio, legs);
        this.numbers =
                this.isLow && gait.stalkCycleBlocks().isPresent()
                        ? low(upright, gait.stalkCycleBlocks().get() * sizeRatio)
                        : upright;
        this.onTwoLegs = this.numbers;
    }

    private static double[] landingPhases(@Nullable WalkLegs legs) {
        if (legs == null) {
            return new double[0];
        }
        double[] phases = new double[legs.steps().size()];
        legs.steps().forEach((leg, step) -> phases[leg.ordinal()] = step.lands());
        return phases;
    }

    /** The numbers of an animal that runs on two legs, while it is on four: its walk clip alone. */
    private static GaitMix.Numbers onFourLegs(
            SpeciesGait gait, double sizeRatio, @Nullable WalkLegs legs) {
        double walkTicks = TICKS_PER_SECOND * gait.walkCycleBlocks() / gait.walkClipSpeed();
        return oneClip(
                gait.walkClipSpeed() * sizeRatio,
                gait.walkCycleBlocks() * sizeRatio,
                walkTicks,
                settleTicks(gait),
                legs);
    }

    /** The same on two legs: its walk on two and its run. Its legs do not stand in such a step. */
    private static GaitMix.Numbers onTwoLegs(
            SpeciesGait gait,
            SpeciesGait.UprightWalk walk,
            double sizeRatio,
            @Nullable WalkLegs legs) {
        SpeciesGait onTwo =
                new SpeciesGait(
                        Optional.empty(),
                        walk.clipSpeed(),
                        gait.runClipSpeed(),
                        walk.cycleBlocks(),
                        gait.runCycleBlocks(),
                        gait.runShift(),
                        gait.legShifts(),
                        Optional.empty(),
                        Optional.empty());
        return of(onTwo, sizeRatio, legs);
    }

    /**
     * The numbers of the low pose: each cycle goes the way of the stalk clip at every pace, a walk
     * from a stand begins at its first frame, and the legs stay as they landed.
     */
    private static GaitMix.Numbers low(GaitMix.Numbers upright, double cycle) {
        return new GaitMix.Numbers(
                upright.walkClipSpeed(),
                upright.runClipSpeed(),
                cycle,
                cycle,
                upright.walkTicks(),
                upright.runTicks(),
                upright.runShift(),
                upright.legShifts(),
                0,
                0,
                upright.returnTicks());
    }

    /**
     * Returns the gait numbers of an animal whose species names a gait.
     *
     * @param gait the gait of its model
     * @param sizeRatio its render scale against that of an adult
     * @param legs the legs of its species; null for one that is not measured
     */
    public static GaitMix.Numbers of(SpeciesGait gait, double sizeRatio, @Nullable WalkLegs legs) {
        // A clip that is made for a speed walks its way in its own length. The server has no clip.
        double walkTicks = TICKS_PER_SECOND * gait.walkCycleBlocks() / gait.walkClipSpeed();
        double runTicks = TICKS_PER_SECOND * gait.runCycleBlocks() / gait.runClipSpeed();
        return new GaitMix.Numbers(
                gait.walkClipSpeed() * sizeRatio,
                gait.runClipSpeed() * sizeRatio,
                gait.walkCycleBlocks() * sizeRatio,
                gait.runCycleBlocks() * sizeRatio,
                walkTicks,
                runTicks,
                gait.runShift(),
                inOrder(gait.legShifts()),
                legs == null ? 0 : legs.startPhase(),
                settleTicks(gait),
                returnTicks(legs, walkTicks));
    }

    private static int settleTicks(SpeciesGait gait) {
        return (int) Math.round(TICKS_PER_SECOND * gait.feetSettleSeconds().orElse(0.0));
    }

    /** The shifts in the order of {@link WalkLegs.Leg}; a biped has two. */
    private static double[] inOrder(SpeciesGait.LegShifts shifts) {
        boolean isBiped = shifts.frontLeft().isEmpty() && shifts.frontRight().isEmpty();
        return isBiped
                ? new double[] {shifts.left(), shifts.right()}
                : new double[] {
                    shifts.left(),
                    shifts.right(),
                    shifts.frontLeft().orElse(0.0),
                    shifts.frontRight().orElse(0.0)
                };
    }

    /**
     * The numbers of an animal whose species names no gait: it shows its walk clip at every pace,
     * as the clip is made at its walk, and its legs stay as they landed.
     */
    private static GaitMix.Numbers walkOnly(
            double walkBlocksPerTick, double walkTicks, @Nullable WalkLegs legs) {
        // An effect can hold an animal still, and a cycle needs a way.
        double blocksPerTick = Math.max(walkBlocksPerTick, GroundSpeed.MIN_WALK_BLOCKS_PER_TICK);
        return oneClip(
                blocksPerTick * TICKS_PER_SECOND, blocksPerTick * walkTicks, walkTicks, 0, legs);
    }

    /** The numbers of an animal that shows one walk clip at every pace. */
    private static GaitMix.Numbers oneClip(
            double clipSpeed,
            double cycle,
            double walkTicks,
            int settleTicks,
            @Nullable WalkLegs legs) {
        return new GaitMix.Numbers(
                clipSpeed,
                Double.POSITIVE_INFINITY,
                cycle,
                cycle,
                walkTicks,
                walkTicks,
                0,
                new double[] {0, 0, 0, 0},
                legs == null ? 0 : legs.startPhase(),
                settleTicks,
                returnTicks(legs, walkTicks));
    }

    /** The length of the walk clip of a model, in ticks; that of a second for a model with none. */
    private static double walkTicks(Identifier model) {
        int ticks = DinoAnimationLengths.lengthTicks(model, AnimationChoice.WALK);
        return ticks > 0 ? ticks : TICKS_PER_SECOND;
    }

    private static int returnTicks(@Nullable WalkLegs legs, double walkTicks) {
        if (legs == null) {
            return 0;
        }
        double seconds = legs.returnSeconds(walkTicks / TICKS_PER_SECOND);
        return (int) Math.round(TICKS_PER_SECOND * seconds);
    }
}
