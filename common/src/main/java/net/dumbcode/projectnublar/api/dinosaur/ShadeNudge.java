package net.dumbcode.projectnublar.api.dinosaur;

import java.util.Objects;
import java.util.function.ToDoubleFunction;
import net.dumbcode.projectnublar.Constants;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/**
 * Moves a layer's colour by the smallest step that makes it a shade of its own (D796): first
 * lighter or darker, one percent at a time, then round the hue circle, one degree at a time. The
 * saturation, the opacity and the tint strength stay. The same input always gives the same colour.
 *
 * <p>The caller measures. Its function gives, for a colour of the layer, the smallest distance that
 * the layer's whole unit then has ({@code ColourUnits.smallestDistance}).
 *
 * <p>Pure, but for one log line when no shade is free.
 */
public final class ShadeNudge {
    private static final int MAX_LIGHTNESS = 100;
    private static final int HALF_TURN = 180;
    private static final int TURN = 360;
    private static final float PERCENT = 100F;

    private ShadeNudge() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns the colour itself when it is far enough from the others, else the first one of these
     * that is: lightness plus and minus k for k = 1 to 100, then hue plus and minus k degrees for k
     * = 1 to 180. The side of the lightness that leads away from the closest other comes first: the
     * one whose first step is farther, plus when they are equal. A lightness past 0 or 100 and a
     * colour outside {@code stayIn} are skipped.
     *
     * <p>When none is far enough, the result is the farthest of them, the colour itself included
     * when {@code stayIn} allows it, and the log gets one line.
     *
     * @param colour a colour, not {@link LayerColour#UNSET}
     * @param smallestDistance the smallest distance that the layer's unit has with a colour; called
     *     at most one time for each of at most 560 candidates, and one time for {@code colour}
     * @param minDifference the distance that is far enough; equal passes
     * @param stayIn the window of the lead that a matched layer never leaves, or null for none
     * @return the colour to use, with the saturation, opacity and tint strength of {@code colour}
     */
    public static LayerColour nudge(
            LayerColour colour,
            ToDoubleFunction<LayerColour> smallestDistance,
            double minDifference,
            @Nullable Window stayIn) {
        Objects.requireNonNull(colour, "colour");
        double distance = smallestDistance.applyAsDouble(colour);
        if (distance >= minDifference) {
            return colour;
        }
        var search = new Search(colour, smallestDistance, minDifference, stayIn);
        if (stayIn == null || stayIn.contains(colour.rgb())) {
            search.offer(colour, distance);
        }
        if (search.findsLightness() || search.findsHue()) {
            return search.best;
        }
        Constants.LOG.warn(
                "No shade of {} is {} from the other layers; took {} at {}",
                colour,
                minDifference,
                search.best,
                search.bestDistance);
        return search.best;
    }

    /**
     * The colours that match a lead: its hue, give or take the span, and its lightness, give or
     * take the step. A grey has no hue, so it matches any.
     *
     * @param hue the lead's hue in degrees, 0 to below 360
     * @param hueSpan the degrees to each side, 0 to 180
     * @param lightness the lead's HSL lightness in percent ({@link ColourDistance#hslLightness})
     * @param lightnessStep the percents to each side
     */
    public record Window(float hue, int hueSpan, double lightness, int lightnessStep) {
        /** The rounding of a colour's channels to bytes, in percent and, for a full colour, hue. */
        private static final double ROUNDING = 1e-4;

        /**
         * Returns true when a colour lies in the window, its edges included.
         *
         * @param rgb the colour as it is saved; an alpha byte is ignored
         */
        public boolean contains(int rgb) {
            if (Math.abs(ColourDistance.hslLightness(rgb) - this.lightness)
                    > this.lightnessStep + ROUNDING) {
                return false;
            }
            float other = LayerTint.hueOf(rgb) * TURN;
            return LayerTint.saturationOf(rgb) == 0
                    || Math.abs(Mth.degreesDifference(this.hue, other)) <= this.hueSpan + ROUNDING;
        }
    }

    /** One search: the start in HSL, and the farthest candidate up to now. */
    private static final class Search {
        private final LayerColour start;
        private final float hue;
        private final float saturation;
        private final float lightness;
        private final ToDoubleFunction<LayerColour> smallestDistance;
        private final double minDifference;
        private final @Nullable Window stayIn;

        private LayerColour best;
        private double bestDistance = Double.NEGATIVE_INFINITY;

        private Search(
                LayerColour start,
                ToDoubleFunction<LayerColour> smallestDistance,
                double minDifference,
                @Nullable Window stayIn) {
            this.start = start;
            this.hue = LayerTint.hueOf(start.rgb()) * TURN;
            this.saturation = LayerTint.saturationOf(start.rgb()) * PERCENT;
            this.lightness = (float) ColourDistance.hslLightness(start.rgb());
            this.smallestDistance = smallestDistance;
            this.minDifference = minDifference;
            this.stayIn = stayIn;
            this.best = start;
        }

        private boolean findsLightness() {
            LayerColour lighter = lighter(1);
            LayerColour darker = lighter(-1);
            double up = measured(lighter);
            double down = measured(darker);
            boolean isUpFirst = up >= down;
            if (offer(isUpFirst ? lighter : darker, Math.max(up, down))
                    || offer(isUpFirst ? darker : lighter, Math.min(up, down))) {
                return true;
            }
            int side = isUpFirst ? 1 : -1;
            for (int k = 2; k <= MAX_LIGHTNESS; k++) {
                if (offer(lighter(side * k)) || offer(lighter(-side * k))) {
                    return true;
                }
            }
            return false;
        }

        private boolean findsHue() {
            for (int k = 1; k <= HALF_TURN; k++) {
                if (offer(turned(k)) || offer(turned(-k))) {
                    return true;
                }
            }
            return false;
        }

        private boolean offer(@Nullable LayerColour candidate) {
            return offer(candidate, measured(candidate));
        }

        /** Keeps a candidate that is farther than the best; true when it is far enough. */
        private boolean offer(@Nullable LayerColour candidate, double distance) {
            if (candidate != null && distance > this.bestDistance) {
                this.best = candidate;
                this.bestDistance = distance;
            }
            return candidate != null && distance >= this.minDifference;
        }

        private double measured(@Nullable LayerColour candidate) {
            return candidate == null
                    ? Double.NEGATIVE_INFINITY
                    : this.smallestDistance.applyAsDouble(candidate);
        }

        private @Nullable LayerColour lighter(int percents) {
            float next = this.lightness + percents;
            return next < 0 || next > MAX_LIGHTNESS ? null : candidate(this.hue, next);
        }

        private @Nullable LayerColour turned(int degrees) {
            return candidate(Mth.positiveModulo(this.hue + degrees, TURN), this.lightness);
        }

        private @Nullable LayerColour candidate(float hueDegrees, float lightnessPercent) {
            int rgb = Palette.rgbOf(hueDegrees, this.saturation, lightnessPercent);
            if (this.stayIn != null && !this.stayIn.contains(rgb)) {
                return null;
            }
            return new LayerColour(
                    rgb,
                    this.start.saturationPercent(),
                    this.start.opacityPercent(),
                    this.start.tintStrengthPercent());
        }
    }
}
