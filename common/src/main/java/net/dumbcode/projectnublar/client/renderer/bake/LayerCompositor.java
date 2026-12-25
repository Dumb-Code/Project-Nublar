package net.dumbcode.projectnublar.client.renderer.bake;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.function.IntBinaryOperator;
import net.dumbcode.projectnublar.client.renderer.mask.PatchMask;
import net.dumbcode.projectnublar.client.renderer.mask.SparseLayer;
import net.minecraft.util.ARGB;
import org.jetbrains.annotations.Nullable;

/**
 * Lays the layers of one look into one skin, so that the animal draws in one pass and looks as if
 * each layer was drawn over the ones before it. The channels blend as the game's frame buffer does:
 * straight 8-bit values with no gamma, rounded after each pass.
 *
 * <p>Pure functions on int arrays; no state.
 */
public final class LayerCompositor {
    private static final int OPAQUE = 255;

    private LayerCompositor() {
        throw new AssertionError("No instances");
    }

    /**
     * One body half of a layer. An animal that is no chimera has only one.
     *
     * @param texels the painted texels that show
     * @param recolour gives the colour to lay from a painted texel and its patch strength (0 to
     *     255, 0 for no patch); the same two values must always give the same colour
     * @param passes how often the layer is laid, 1 or more
     * @param patch where a patch lies on this half, or null for none
     */
    public record Half(
            SparseLayer texels, IntBinaryOperator recolour, int passes, @Nullable PatchMask patch) {
        /**
         * Checks the half.
         *
         * @throws IllegalArgumentException if {@code passes} is below 1
         */
        public Half {
            Objects.requireNonNull(texels, "texels");
            Objects.requireNonNull(recolour, "recolour");
            BakeLayer.checkPasses(passes);
        }
    }

    /**
     * One layer of the look.
     *
     * @param main the layer on the main half of the body
     * @param second the layer on the second half of a chimera, or null for any other animal
     * @param split where the second half shows; null when {@code second} is null
     */
    public record Source(Half main, @Nullable Half second, @Nullable PatchMask split) {
        /**
         * Checks the source.
         *
         * @throws IllegalArgumentException if only one of {@code second} and {@code split} is given
         */
        public Source {
            Objects.requireNonNull(main, "main");
            if ((second == null) != (split == null)) {
                throw new IllegalArgumentException(
                        "A second half needs a split, and a split a half");
            }
        }
    }

    /**
     * Lays the sources into a skin. The base is laid opaque; a texel that ends fainter than a
     * cutout pass draws is fully clear, and every other one fully opaque.
     *
     * <p>A texel of the skin shows one body half only, so it gets the stack of the half that its
     * split names, and the other half never mixes into it.
     *
     * @param out the texels of the skin, ARGB, row by row; what it holds before is lost
     * @param sources the layers in the order in which they are laid, the base first
     * @throws IllegalArgumentException if a layer has another number of texels than {@code out};
     *     {@code out} is then not a whole skin
     */
    public static void composite(int[] out, List<Source> sources) {
        Arrays.fill(out, 0);
        boolean base = true;
        for (Source source : sources) {
            lay(out, source.main(), source.split(), false, base);
            if (source.second() != null) {
                lay(out, source.second(), source.split(), true, base);
            }
            base = false;
        }
        for (int texel = 0; texel < out.length; texel++) {
            out[texel] =
                    ARGB.alpha(out[texel]) < SparseLayer.MIN_ALPHA ? 0 : ARGB.opaque(out[texel]);
        }
    }

    /** Lays one half of a layer on the texels of its side of the split. */
    private static void lay(
            int[] out, Half half, @Nullable PatchMask split, boolean second, boolean base) {
        SparseLayer texels = half.texels();
        if (texels.width() * texels.height() != out.length) {
            throw new IllegalArgumentException(
                    "A layer of %d x %d texels does not fit a skin of %d texels"
                            .formatted(texels.width(), texels.height(), out.length));
        }
        ColourTable colours = new ColourTable(half.recolour());
        PatchMask patch = half.patch();
        for (int i = 0; i < texels.size(); i++) {
            int texel = texels.index(i);
            if (split != null && split.strengthAt(texel) != 0 != second) {
                continue;
            }
            int strength = patch == null ? 0 : patch.strengthAt(texel);
            int colour = colours.get(texels.argb(i), strength);
            if (base) {
                out[texel] = ARGB.opaque(colour);
                continue;
            }
            for (int pass = 0; pass < half.passes(); pass++) {
                out[texel] = over(colour, out[texel]);
            }
        }
    }

    /** Lays one colour over another, both with straight alpha, rounded to 8 bits. */
    private static int over(int colour, int below) {
        int alpha = ARGB.alpha(colour);
        int weight = alpha * OPAQUE;
        int weightBelow = ARGB.alpha(below) * (OPAQUE - alpha);
        int total = weight + weightBelow;
        if (total == 0) {
            return below;
        }
        return ARGB.color(
                rounded(total, OPAQUE),
                rounded(ARGB.red(colour) * weight + ARGB.red(below) * weightBelow, total),
                rounded(ARGB.green(colour) * weight + ARGB.green(below) * weightBelow, total),
                rounded(ARGB.blue(colour) * weight + ARGB.blue(below) * weightBelow, total));
    }

    /** Divides and rounds to the nearest; both numbers are positive. */
    private static int rounded(int number, int divisor) {
        return (number + divisor / 2) / divisor;
    }
}
