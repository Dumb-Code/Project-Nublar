package net.dumbcode.projectnublar.api.dinosaur;

import net.minecraft.util.ARGB;

/**
 * How different two colours look to the eye: CIEDE2000 (ΔE00) between two sRGB colours, through
 * CIELAB with the D65 white. About 1 is the smallest difference that an eye sees side by side. The
 * formula and its test pairs are those of Sharma, Wu and Dalal, "The CIEDE2000 Color-Difference
 * Formula" (2005), with all three weights at 1.
 *
 * <p>Pure functions of their arguments; no state.
 */
public final class ColourDistance {
    /** The linear value of each sRGB channel byte. */
    private static final double[] LINEAR = linearChannels();

    /** The D65 white point in CIE XYZ, with Y at 1. */
    private static final double WHITE_X = 0.95047;

    private static final double WHITE_Z = 1.08883;

    /** Below this fraction of the white, CIELAB is a line in place of a cube root. */
    private static final double LAB_EPSILON = 216.0 / 24389;

    private static final double LAB_KAPPA = 24389.0 / 27;

    /** 25 to the 7th power: the chroma past which the formula turns the blue region. */
    private static final double CHROMA_PIVOT = 6103515625.0;

    private static final double HALF_TURN = 180;
    private static final double TURN = 360;
    private static final double CHANNEL_MAX = 255;
    private static final double PERCENT = 100;

    private ColourDistance() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns the CIEDE2000 distance of two colours.
     *
     * @param rgbA a colour; an alpha byte is ignored
     * @param rgbB the other colour; the order does not change the result
     * @return the distance: 0 for the same colour, about 100 for black and white
     */
    public static double deltaE00(int rgbA, int rgbB) {
        if ((rgbA & LayerColour.MAX_RGB) == (rgbB & LayerColour.MAX_RGB)) {
            return 0;
        }
        return deltaE00(labOf(rgbA), labOf(rgbB));
    }

    /**
     * Returns the HSL lightness of a colour: the middle of its largest and its smallest channel.
     *
     * @param rgb the colour; an alpha byte is ignored
     * @return the lightness in percent, 0 to 100
     */
    public static double hslLightness(int rgb) {
        int red = ARGB.red(rgb);
        int green = ARGB.green(rgb);
        int blue = ARGB.blue(rgb);
        int high = Math.max(red, Math.max(green, blue));
        int low = Math.min(red, Math.min(green, blue));
        return (high + low) * PERCENT / (2 * CHANNEL_MAX);
    }

    /** The CIEDE2000 distance of two CIELAB colours. */
    static double deltaE00(Lab first, Lab second) {
        double meanChroma =
                (Math.hypot(first.a(), first.b()) + Math.hypot(second.a(), second.b())) / 2;
        double redScale = 1 + 0.5 * (1 - chromaWeight(meanChroma));
        double chroma1 = Math.hypot(first.a() * redScale, first.b());
        double chroma2 = Math.hypot(second.a() * redScale, second.b());
        double hue1 = hueDegrees(first.a() * redScale, first.b());
        double hue2 = hueDegrees(second.a() * redScale, second.b());
        boolean hasNoHue = chroma1 * chroma2 == 0;

        double hueStep = hasNoHue ? 0 : shortestTurn(hue2 - hue1);
        double lightnessDiff = second.lightness() - first.lightness();
        double chromaDiff = chroma2 - chroma1;
        double hueDiff = 2 * Math.sqrt(chroma1 * chroma2) * sinDegrees(hueStep / 2);

        double lightness = (first.lightness() + second.lightness()) / 2;
        double chroma = (chroma1 + chroma2) / 2;
        double hue = hasNoHue ? hue1 + hue2 : meanHue(hue1, hue2);
        double hueWeight =
                1
                        - 0.17 * cosDegrees(hue - 30)
                        + 0.24 * cosDegrees(2 * hue)
                        + 0.32 * cosDegrees(3 * hue + 6)
                        - 0.20 * cosDegrees(4 * hue - 63);
        double fromMiddle = (lightness - 50) * (lightness - 50);
        double lightnessTerm =
                lightnessDiff / (1 + 0.015 * fromMiddle / Math.sqrt(20 + fromMiddle));
        double chromaTerm = chromaDiff / (1 + 0.045 * chroma);
        double hueTerm = hueDiff / (1 + 0.015 * chroma * hueWeight);
        double blueTurn = 30 * Math.exp(-Math.pow((hue - 275) / 25, 2));
        double rotation = -sinDegrees(2 * blueTurn) * 2 * chromaWeight(chroma);
        // A sum of squares less a cross term: rounding can take a tiny distance just below 0.
        return Math.sqrt(
                Math.max(
                        0,
                        lightnessTerm * lightnessTerm
                                + chromaTerm * chromaTerm
                                + hueTerm * hueTerm
                                + rotation * chromaTerm * hueTerm));
    }

    /** The CIELAB colour of an sRGB one; an alpha byte is ignored. */
    static Lab labOf(int rgb) {
        double red = LINEAR[ARGB.red(rgb)];
        double green = LINEAR[ARGB.green(rgb)];
        double blue = LINEAR[ARGB.blue(rgb)];
        double x = labCurve((0.4124564 * red + 0.3575761 * green + 0.1804375 * blue) / WHITE_X);
        double y = labCurve(0.2126729 * red + 0.7151522 * green + 0.0721750 * blue);
        double z = labCurve((0.0193339 * red + 0.1191920 * green + 0.9503041 * blue) / WHITE_Z);
        return new Lab(116 * y - 16, 500 * (x - y), 200 * (y - z));
    }

    private static double labCurve(double fraction) {
        return fraction > LAB_EPSILON ? Math.cbrt(fraction) : (LAB_KAPPA * fraction + 16) / 116;
    }

    private static double[] linearChannels() {
        double[] linear = new double[256];
        for (int i = 0; i < linear.length; i++) {
            double channel = i / CHANNEL_MAX;
            linear[i] =
                    channel <= 0.04045 ? channel / 12.92 : Math.pow((channel + 0.055) / 1.055, 2.4);
        }
        return linear;
    }

    /** The formula's weight of a chroma: near 0 for a grey, near 1 for a strong colour. */
    private static double chromaWeight(double chroma) {
        double power = Math.pow(chroma, 7);
        return Math.sqrt(power / (power + CHROMA_PIVOT));
    }

    /** The hue angle, 0 to below 360; 0 for a grey. */
    private static double hueDegrees(double a, double b) {
        if (a == 0 && b == 0) {
            return 0;
        }
        double degrees = Math.toDegrees(Math.atan2(b, a));
        return degrees < 0 ? degrees + TURN : degrees;
    }

    /** The turn from one hue to another by the shorter way, -180 to 180. */
    private static double shortestTurn(double degrees) {
        if (degrees > HALF_TURN) {
            return degrees - TURN;
        }
        return degrees < -HALF_TURN ? degrees + TURN : degrees;
    }

    /** The hue in the middle of the shorter way between two hues. */
    private static double meanHue(double hue1, double hue2) {
        double sum = hue1 + hue2;
        if (Math.abs(hue1 - hue2) <= HALF_TURN) {
            return sum / 2;
        }
        return (sum < TURN ? sum + TURN : sum - TURN) / 2;
    }

    private static double sinDegrees(double degrees) {
        return Math.sin(Math.toRadians(degrees));
    }

    private static double cosDegrees(double degrees) {
        return Math.cos(Math.toRadians(degrees));
    }

    /**
     * A CIELAB colour.
     *
     * @param lightness L*, 0 (black) to 100 (white)
     * @param a green (negative) to red
     * @param b blue (negative) to yellow
     */
    record Lab(double lightness, double a, double b) {}
}
