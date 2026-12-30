package net.dumbcode.projectnublar.entity.dinosaur;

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

    /** Returns the gait numbers of the animal, which is the same one at each call. */
    public GaitMix.Numbers of(Dinosaur animal) {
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
            this.numbers = make(animal);
        }
        return this.numbers;
    }

    private GaitMix.Numbers make(Dinosaur animal) {
        WalkLegs legs = animal.walkLegs();
        SpeciesGait gait = this.source.gaitByModel().get(this.model.getPath());
        if (gait == null) {
            gait = this.source.gait().orElse(null);
        }
        if (gait == null) {
            return walkOnly(animal.walkBlocksPerTick(), walkTicks(this.model), legs);
        }
        double sizeRatio = this.scale / animal.adultScaleOffset();
        GaitMix.Numbers upright = of(gait, sizeRatio, legs);
        return this.isLow && gait.stalkCycleBlocks().isPresent()
                ? low(upright, gait.stalkCycleBlocks().get() * sizeRatio)
                : upright;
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
        double settleSeconds = gait.feetSettleSeconds().orElse(0.0);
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
                (int) Math.round(TICKS_PER_SECOND * settleSeconds),
                returnTicks(legs, walkTicks));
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
        double cycle = blocksPerTick * walkTicks;
        return new GaitMix.Numbers(
                blocksPerTick * TICKS_PER_SECOND,
                Double.POSITIVE_INFINITY,
                cycle,
                cycle,
                walkTicks,
                walkTicks,
                0,
                new double[] {0, 0, 0, 0},
                legs == null ? 0 : legs.startPhase(),
                0,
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
