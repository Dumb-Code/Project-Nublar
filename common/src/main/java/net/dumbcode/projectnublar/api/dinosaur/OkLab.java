package net.dumbcode.projectnublar.api.dinosaur;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import it.unimi.dsi.fastutil.ints.Int2IntMap;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;

/**
 * One colour in OKLab, a colour space in which equal steps look equally large. The pigment looks
 * move colours in it ({@link PigmentTint}), so a white or a dark animal keeps the light and dark
 * detail that the artist painted.
 *
 * <p>A colour can lie outside sRGB, so no screen can show it. {@link #fittedLightness} and {@link
 * #fittedChroma} give the colour that stands for it. They move the lightness or the chroma, never
 * one channel of red, green and blue alone, so the hue stays. Immutable.
 *
 * @param lightness 0 (black) to 1 (white)
 * @param a from green (below 0) to red (above 0)
 * @param b from blue (below 0) to yellow (above 0)
 */
public record OkLab(double lightness, double a, double b) {
    /** The largest a or b of a saved colour, on both sides of 0; sRGB ends at about 0.32. */
    private static final double MAX_SAVED_CHROMA = 0.5;

    /** The lowest alpha of a texel that draws, as in the cutout pass of the animals. */
    private static final int MIN_DRAWN_ALPHA = 26;

    private static final int OPAQUE = 255;
    private static final double CHANNEL_MAX = 255;

    /** What a channel may lie outside 0 to 1 and still count as inside: the rounding of doubles. */
    private static final double GAMUT_TOLERANCE = 1e-10;

    /** The halving steps of the searches for a limit of sRGB. */
    private static final int LIMIT_STEPS = 25;

    private static final int CHROMA_STEPS = 24;
    private static final int CUSP_STEPS = 32;

    /** Below this distance of the two lightness limits, no lightness exists for an a and b. */
    private static final double NO_ROOM = 1e-6;

    /** The part of the largest chroma of a hue that a colour with too much chroma gets. */
    private static final double CUSP_SHARE = 0.99995;

    /** The largest width of the bend at a lightness limit. */
    private static final double LIMIT_BEND = 0.001;

    /**
     * Returns the codec of a colour as a list of three numbers, {@code [lightness, a, b]}.
     *
     * @param darkest the lowest lightness that it accepts
     * @param lightest the highest lightness that it accepts
     */
    static Codec<OkLab> codec(double darkest, double lightest) {
        return Codec.DOUBLE
                .listOf(3, 3)
                .xmap(
                        numbers -> new OkLab(numbers.get(0), numbers.get(1), numbers.get(2)),
                        colour -> List.of(colour.lightness, colour.a, colour.b))
                .validate(colour ->
                        colour.lightness >= darkest
                                        && colour.lightness <= lightest
                                        && Math.abs(colour.a) <= MAX_SAVED_CHROMA
                                        && Math.abs(colour.b) <= MAX_SAVED_CHROMA
                                ? DataResult.success(colour)
                                : DataResult.error(() ->
                                        "Not an OKLab colour with a lightness of "
                                                + darkest
                                                + " to "
                                                + lightest
                                                + ": "
                                                + colour));
    }

    /**
     * Returns a texel's colour in OKLab.
     *
     * @param argb the texel; its alpha is not read
     */
    public static OkLab of(int argb) {
        double red = toLinear(ARGB.red(argb) / CHANNEL_MAX);
        double green = toLinear(ARGB.green(argb) / CHANNEL_MAX);
        double blue = toLinear(ARGB.blue(argb) / CHANNEL_MAX);
        double cone1 = Math.cbrt(0.4122214708 * red + 0.5363325363 * green + 0.0514459929 * blue);
        double cone2 = Math.cbrt(0.2119034982 * red + 0.6806995451 * green + 0.1073969566 * blue);
        double cone3 = Math.cbrt(0.0883024619 * red + 0.2817188376 * green + 0.6299787005 * blue);
        return new OkLab(
                0.2104542553 * cone1 + 0.7936177850 * cone2 - 0.0040720468 * cone3,
                1.9779984951 * cone1 - 2.4285922050 * cone2 + 0.4505937099 * cone3,
                0.0259040371 * cone1 + 0.7827717662 * cone2 - 0.8086757660 * cone3);
    }

    /**
     * Returns the middle colour of one texture file: the median lightness, a and b of its drawn
     * texels. Each of the three is a median of its own, so the file need not hold the colour.
     *
     * @param argb the texels of the file; it does not change
     * @return the middle colour, opaque; 0 when the file draws no texel
     */
    public static int middleOf(int[] argb) {
        var counts = new Int2IntOpenHashMap();
        int drawn = 0;
        for (int texel : argb) {
            if (ARGB.alpha(texel) >= MIN_DRAWN_ALPHA) {
                counts.addTo(ARGB.opaque(texel), 1);
                drawn++;
            }
        }
        if (drawn == 0) {
            return 0;
        }

        var shades = new Shade[counts.size()];
        int next = 0;
        for (Int2IntMap.Entry entry : counts.int2IntEntrySet()) {
            shades[next++] = new Shade(of(entry.getIntKey()), entry.getIntValue());
        }
        Arrays.sort(shades, Comparator.comparingDouble(shade -> shade.colour().lightness()));
        double lightness =
                (at(shades, (drawn - 1) / 2).lightness() + at(shades, drawn / 2).lightness()) / 2;
        Arrays.sort(shades, Comparator.comparingDouble(shade -> shade.colour().a()));
        double a = (at(shades, (drawn - 1) / 2).a() + at(shades, drawn / 2).a()) / 2;
        Arrays.sort(shades, Comparator.comparingDouble(shade -> shade.colour().b()));
        double b = (at(shades, (drawn - 1) / 2).b() + at(shades, drawn / 2).b()) / 2;
        return new OkLab(lightness, a, b).toArgb(OPAQUE);
    }

    /** The colour of one texel of the sorted shades, counted from 0. */
    private static OkLab at(Shade[] sorted, int texel) {
        int before = 0;
        for (Shade shade : sorted) {
            before += shade.texels();
            if (texel < before) {
                return shade.colour();
            }
        }
        throw new IndexOutOfBoundsException(texel);
    }

    /** Returns this colour plus a difference. */
    public OkLab plus(OkLab difference) {
        return new OkLab(lightness + difference.lightness, a + difference.a, b + difference.b);
    }

    /** Returns the difference that leads from another colour to this one. */
    public OkLab minus(OkLab other) {
        return new OkLab(lightness - other.lightness, a - other.a, b - other.b);
    }

    /** Returns this colour, or difference, with all three values multiplied. */
    public OkLab times(double factor) {
        return new OkLab(lightness * factor, a * factor, b * factor);
    }

    /** Returns the square of the distance to another colour. */
    double distanceSquared(OkLab other) {
        OkLab difference = minus(other);
        return difference.lightness * difference.lightness
                + difference.a * difference.a
                + difference.b * difference.b;
    }

    /** Returns this colour with another lightness and the same a and b. */
    OkLab withLightness(double newLightness) {
        return new OkLab(newLightness, a, b);
    }

    /** Returns this colour with less or more chroma: the same lightness and hue. */
    public OkLab withChroma(double factor) {
        return new OkLab(lightness, a * factor, b * factor);
    }

    /** Returns the chroma, the distance from grey; of a difference, the distance in a and b. */
    double chroma() {
        return Math.hypot(a, b);
    }

    /** Returns the hue in degrees, 0 inclusive to 360 exclusive. A grey has no real hue. */
    public double hueDegrees() {
        double degrees = Math.toDegrees(Math.atan2(b, a));
        return degrees < 0 ? degrees + 360 : degrees;
    }

    /**
     * Returns the colour that stands for this one in sRGB. A colour inside sRGB stays. Else a and b
     * stay and the lightness bends to the nearest one that exists; when none exists for this a and
     * b, the chroma shrinks on the same hue first.
     */
    public OkLab fittedLightness() {
        if (isInside()) {
            return this;
        }
        OkLab colour = this;
        double high = whiteLimit(colour);
        double low = blackLimit(colour, high);
        if (high - low < NO_ROOM) {
            colour = withChroma(CUSP_SHARE / Math.cbrt(largestAtCusp()));
            high = whiteLimit(colour);
            low = blackLimit(colour, high);
        }

        double width = Math.min(LIMIT_BEND, (high - low) / 3);
        double bent = colour.lightness;
        double pastWhite = bent - high + width;
        if (pastWhite > 0) {
            bent = high - width * width / (width + pastWhite);
        }
        double pastBlack = low - bent + width;
        if (pastBlack > 0) {
            bent = low + width * width / (width + pastBlack);
        }
        return new OkLab(bent, colour.a, colour.b);
    }

    /**
     * Returns the colour that stands for this one in sRGB. A colour inside sRGB stays. Else the
     * lightness and the hue stay, and the chroma shrinks until the colour exists.
     */
    public OkLab fittedChroma() {
        var colour = new OkLab(Mth.clamp(lightness, 0, 1), a, b);
        if (colour.isInside()) {
            return colour;
        }
        double inside = 0;
        double outside = 1;
        for (int step = 0; step < CHROMA_STEPS; step++) {
            double share = (inside + outside) / 2;
            if (colour.withChroma(share).isInside()) {
                inside = share;
            } else {
                outside = share;
            }
        }
        return colour.withChroma(inside);
    }

    /**
     * Returns the nearest texel colour of {@link #fittedChroma}.
     *
     * @param alpha the alpha of the texel, 0 to 255
     */
    public int toArgb(int alpha) {
        OkLab shown = fittedChroma();
        return ARGB.color(alpha, toByte(shown.red()), toByte(shown.green()), toByte(shown.blue()));
    }

    /** The lightness at which the first channel reaches 1 on the way to white. */
    private static double whiteLimit(OkLab colour) {
        double low = 0;
        double high = 1;
        for (int step = 0; step < LIMIT_STEPS; step++) {
            double middle = (low + high) / 2;
            if (colour.withLightness(middle).largest() >= 1) {
                high = middle;
            } else {
                low = middle;
            }
        }
        return low;
    }

    /** The lightness at which the last channel leaves 0 on the way to white. */
    private static double blackLimit(OkLab colour, double whiteLimit) {
        double low = 0;
        double high = whiteLimit;
        for (int step = 0; step < LIMIT_STEPS; step++) {
            double middle = (low + high) / 2;
            if (colour.withLightness(middle).smallest() >= 0) {
                high = middle;
            } else {
                low = middle;
            }
        }
        return high;
    }

    /**
     * The largest channel at the lowest lightness with no channel below 0. The channels grow with
     * the third power of a scale of all three OKLab values, so the cube root of this one is what
     * the chroma is too large by.
     */
    private double largestAtCusp() {
        double low = 0;
        double high = 1;
        for (int step = 0; step < CUSP_STEPS; step++) {
            double middle = (low + high) / 2;
            if (withLightness(middle).smallest() < 0) {
                low = middle;
            } else {
                high = middle;
            }
        }
        return withLightness((low + high) / 2).largest();
    }

    private boolean isInside() {
        return smallest() >= -GAMUT_TOLERANCE && largest() <= 1 + GAMUT_TOLERANCE;
    }

    private double largest() {
        return Math.max(red(), Math.max(green(), blue()));
    }

    private double smallest() {
        return Math.min(red(), Math.min(green(), blue()));
    }

    // The two matrices below are the inverses of the ones in of(int), to the last digit of a
    // double: a texel that goes into OKLab and back is the same texel.

    private double cone1() {
        return cube(
                0.9999999984505197 * lightness + 0.3963377921737678 * a + 0.21580375806075877 * b);
    }

    private double cone2() {
        return cube(
                1.0000000088817607 * lightness - 0.10556134232365633 * a - 0.0638541747717059 * b);
    }

    private double cone3() {
        return cube(
                1.0000000546724108 * lightness - 0.08948418209496574 * a - 1.2914855378640917 * b);
    }

    /** The linear red channel; outside 0 to 1 for a colour outside sRGB. */
    private double red() {
        return 4.076741661347994 * cone1()
                - 3.3077115904081933 * cone2()
                + 0.2309699287294279 * cone3();
    }

    /** The linear green channel. */
    private double green() {
        return -1.2684380040921763 * cone1()
                + 2.6097574006633715 * cone2()
                - 0.3413193963102196 * cone3();
    }

    /** The linear blue channel. */
    private double blue() {
        return -0.00419608654183708 * cone1()
                - 0.7034186144594495 * cone2()
                + 1.7076147009309446 * cone3();
    }

    private static double cube(double value) {
        return value * value * value;
    }

    private static double toLinear(double channel) {
        return channel <= 0.04045 ? channel / 12.92 : Math.pow((channel + 0.055) / 1.055, 2.4);
    }

    private static int toByte(double linear) {
        double channel =
                linear <= 0.0031308 ? 12.92 * linear : 1.055 * Math.pow(linear, 1 / 2.4) - 0.055;
        return (int) Math.round(Mth.clamp(channel, 0, 1) * CHANNEL_MAX);
    }

    /** One colour of a file and the count of its texels. */
    private record Shade(OkLab colour, int texels) {}
}
