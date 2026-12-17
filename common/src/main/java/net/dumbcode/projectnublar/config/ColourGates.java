package net.dumbcode.projectnublar.config;

/**
 * The values of the server file's {@code colors} block, which decide the colours of a clone: an
 * immutable snapshot that the pure colour rules read, so a test needs no loaded file. {@link
 * ColourConfig#gates()} makes one from the file, and {@link #DEFAULTS} holds the defaults of the
 * keys.
 *
 * @param familyChance the chance, 0 to 1, that a layer of a colour family takes a colour that
 *     matches its lead layer
 * @param familyHueSpan how far in degrees, each way, the hue of a matching colour can be from the
 *     lead's
 * @param lightnessStep how far in HSL lightness points, each way, a matching colour can be from the
 *     lead's
 * @param minDifference the least difference (ΔE00, the CIEDE2000 colour distance) between the drawn
 *     colours of two layers of one animal
 * @param maxDraws how many times a clone draws the colour of a layer, at most, to reach {@code
 *     minDifference}
 * @param donorTintStrength how far, 0 to 1, a donor at {@link EditGates#donorMaxShare()} shifts a
 *     layer to its own colour (D878, D923); a lower share shifts it less
 */
public record ColourGates(
        double familyChance,
        int familyHueSpan,
        int lightnessStep,
        double minDifference,
        int maxDraws,
        double donorTintStrength) {
    /** The defaults of the {@code colors} keys; {@link ColourConfig} defines each key with them. */
    public static final ColourGates DEFAULTS = new ColourGates(0.5, 30, 4, 3.5, 16, 0.6);

    /**
     * Checks the values that the rules count with or mix a colour by.
     *
     * @throws IllegalArgumentException if {@code donorTintStrength} is not 0 to 1, or {@code
     *     maxDraws} is below 1
     */
    public ColourGates {
        // Written as "not inside", so that NaN fails too.
        if (!(donorTintStrength >= 0 && donorTintStrength <= 1)) {
            throw new IllegalArgumentException(
                    "donorTintStrength must be 0 to 1: " + donorTintStrength);
        }
        if (maxDraws < 1) {
            throw new IllegalArgumentException("maxDraws must be 1 or more: " + maxDraws);
        }
    }
}
