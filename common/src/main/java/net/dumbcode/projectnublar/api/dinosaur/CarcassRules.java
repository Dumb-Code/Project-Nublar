package net.dumbcode.projectnublar.api.dinosaur;

import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;

/**
 * The numbers of a carcass (F2.1): its pool of food, the stages that the pool is taken in, and how
 * far it darkens.
 *
 * <p>Pure functions of their arguments; no state.
 */
public final class CarcassRules {
    /** The smallest pool: a newborn's carcass still gives something. */
    private static final float MIN_POOL = 1F;

    /** The stages for each whole block of the body's size. */
    private static final int STAGES_PER_BLOCK = 2;

    private static final int MIN_STAGES = 1;
    private static final int MAX_STAGES = 10;

    /**
     * The part of a share that counts as nothing: what the rounding of several shares leaves is not
     * a stage of its own.
     */
    private static final double ROUNDING = 1.0E-3;

    /** The steps in which a carcass darkens until it goes. */
    private static final int TINT_STEPS = 4;

    /** The brightness that each tint step takes away (start value). */
    private static final float BRIGHTNESS_LOSS = 0.15F;

    /** The part of a layer colour's saturation that each tint step takes away (start value). */
    private static final float SATURATION_LOSS = 0.2F;

    private CarcassRules() {
        throw new AssertionError("No CarcassRules instances");
    }

    /**
     * Returns the food in the carcass of an animal: the hunger of its species for a grown one, less
     * for a young one, and at least 1.
     *
     * @param hunger the species' {@code stats.hunger}
     * @param fraction the growth fraction at the death, 0 to 1
     * @return the hunger points in the fresh carcass
     */
    public static float startPool(double hunger, double fraction) {
        return Math.max(MIN_POOL, (float) (hunger * fraction));
    }

    /**
     * Returns in how many stages the pool of a carcass is taken: two for each whole block of the
     * root of width times height, from 1 to 10.
     *
     * @param width the width of the box, in blocks
     * @param height the height of the box, in blocks
     * @return the stages, 1 to 10
     */
    public static int stageCount(double width, double height) {
        int blocks = Mth.floor(Math.sqrt(width * height));
        return Math.clamp((long) blocks * STAGES_PER_BLOCK, MIN_STAGES, MAX_STAGES);
    }

    /**
     * Returns the food of one stage: what one harvest or one bite takes.
     *
     * @param startPool the pool of the fresh carcass
     * @param stages the stages of the carcass, 1 or more
     * @return the hunger points of one share
     */
    public static float share(float startPool, int stages) {
        return startPool / stages;
    }

    /**
     * Returns how many stages are left: the shares in the pool, a part of a share counting as one.
     *
     * @param pool the hunger points left
     * @param share the hunger points of one share
     * @return the stages; 0 for an empty pool, and for a carcass with no share
     */
    public static int stagesLeft(float pool, float share) {
        return share > 0 ? Math.max(0, Mth.ceil(pool / (double) share - ROUNDING)) : 0;
    }

    /**
     * Returns how far a carcass has darkened: one step for each quarter of its time.
     *
     * @param ageTicks the ticks since the death
     * @param carcassTicks the ticks that a carcass stays, 1 or more
     * @return the step, 0 (fresh) to 3
     */
    public static int tintStep(long ageTicks, int carcassTicks) {
        return Math.clamp(TINT_STEPS * ageTicks / carcassTicks, 0, TINT_STEPS - 1);
    }

    /**
     * Returns what a tint step multiplies every colour of the carcass by.
     *
     * @param step the tint step, 0 to 3
     * @return 1, 0.85, 0.7 or 0.55
     */
    public static float brightness(int step) {
        return 1 - BRIGHTNESS_LOSS * step;
    }

    /**
     * Returns how much of its saturation a colour of the carcass keeps at a tint step.
     *
     * @param step the tint step, 0 to 3
     * @return 1, 0.8, 0.6 or 0.4
     */
    public static float saturation(int step) {
        return 1 - SATURATION_LOSS * step;
    }

    /**
     * Returns the colour of a recoloured layer at a tint step: the colour that the layer shows,
     * darker by {@link #brightness} and duller by {@link #saturation}.
     *
     * <p>From step 1 the result has the full tint strength: the paint that a weaker one lets
     * through is mixed into the colour here, because {@link LayerTint} would draw it at its full
     * brightness.
     *
     * @param colour the rolled or player colour of the layer
     * @param paintedRgb the colour that the layer is painted in ({@link
     *     SpeciesProjection#paintedOf}), {@code 0xRRGGBB}
     * @param step the tint step, 0 to 3
     * @return the colour at the step; {@code colour} itself at step 0 and for a layer with none
     */
    public static LayerColour tinted(LayerColour colour, int paintedRgb, int step) {
        if (step == 0 || colour.isUnset()) {
            return colour;
        }
        int shown = ARGB.opaque(colour.argb(paintedRgb));
        int darker = ARGB.scaleRGB(shown, brightness(step)) & LayerColour.MAX_RGB;
        int saturationPercent = Math.round(LayerColour.MAX_PERCENT * saturation(step));
        return new LayerColour(
                darker, saturationPercent, colour.opacityPercent(), LayerColour.MAX_PERCENT);
    }
}
