package net.dumbcode.projectnublar.api.dinosaur;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.function.IntBinaryOperator;
import net.dumbcode.projectnublar.api.dinosaur.PigmentTable.Curve;
import net.dumbcode.projectnublar.api.dinosaur.PigmentTable.Gamut;
import net.dumbcode.projectnublar.api.dinosaur.PigmentTable.Paint;
import net.dumbcode.projectnublar.api.dinosaur.PigmentTable.Skin;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/**
 * How one layer of a dinosaur is recoloured when its skin is made. A normal animal takes its saved
 * or rolled colour ({@link LayerTint#apply}), or keeps the painted texels. An animal that shows a
 * pigment condition then moves to the colours of that look: the middle colour of each paint of the
 * layer goes to the colour of the {@link PigmentTable}, and every texel keeps its own difference
 * from the middle colour, so the artist's shading stays.
 *
 * <p>A recolour is an {@link IntBinaryOperator} of a painted texel (ARGB) and a patch strength (0
 * for no patch to 255 for a full white patch). It gives the drawn texel. It is a pure function, so
 * the caller can keep its result per colour. No saved colour of an animal changes.
 */
public final class PigmentTint {
    private static final double FULL_PATCH = 255;
    private static final int OPAQUE = 255;

    /** The largest b of the white of a patch: a trace of yellow, so it never looks blue. */
    private static final double PATCH_WHITE_B = 0.0032;

    /** The b of a patch white per step below white, for the lightest texels. */
    private static final double PATCH_WHITE_B_SLOPE = 0.27;

    /** The roles that take only one condition, so that a rare animal keeps a clear face. */
    private static final Set<String> FACE_ROLES =
            Set.of("eyes", "iris_light", "pupil", "highlight", "mouth", "nostrils");

    /** The largest shift of a coat that still counts as its natural colour, in OKLab a and b. */
    private static final double NATURAL_SHIFT = 0.10;

    /** The shift from which on a coat counts as another colour. */
    private static final double OWN_SHIFT = 0.15;

    /** The looks that soften a colour that is not natural, in place of a colour to go to. */
    private static final Set<String> PALE_LOOKS =
            Set.of(
                    PigmentCondition.HYPOMELANISTIC.getSerializedName(),
                    PigmentCondition.ISABELLINE.getSerializedName());

    /** Below this, a paint is grey and its chroma is no measure. */
    private static final double MIN_CHROMA = 1e-6;

    private static final String AXANTHIC = PigmentCondition.AXANTHIC.getSerializedName();
    private static final String ANERYTHRISTIC = PigmentCondition.ANERYTHRISTIC.getSerializedName();
    private static final String LEUCISTIC = PigmentCondition.LEUCISTIC.getSerializedName();

    private static final OkLab NO_MOVE = new OkLab(0, 0, 0);

    private PigmentTint() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns the recolour of one layer of an animal: its colour, then its shown conditions, then
     * its patches, then the chroma factor.
     *
     * <p>Two or more conditions act in gene order. The first that names the role of a paint moves
     * it to its look and gives the lightness. Each later one changes only a and b, but leucistic
     * turns the paint to its own white. The eyes, the mouth and the nostrils take only the first.
     *
     * <p>Hypomelanistic and isabelline keep the hue of a coat that is not natural: a blue animal
     * becomes a paler blue.
     *
     * @param skin the pigment looks of the skin that the layer comes from; null for none, and the
     *     chroma factor then still acts
     * @param layer the layer name
     * @param packedColour the colour of {@link LayerTint#pack}; {@link LayerTint#NONE} for a layer
     *     with no colour
     * @param shown the conditions that the animal shows
     * @param vitiligo true for an animal with vitiligo: its eyes take that look
     * @param strength how far the colours move to the look, 0 to 1
     * @param chromaFactor the factor of the colour strength, below 1 for a paler male and for a
     *     carcass; of the detail layers of a paler male only the frill has less than 1
     * @param ownColour how far the coat of the animal is from its natural colour ({@link
     *     #ownColour(double)}), 0 to 1; 0 for a detail layer
     * @return the recolour
     * @throws IllegalArgumentException if the strength or {@code ownColour} is outside 0 to 1, or
     *     the factor is below 0
     */
    public static IntBinaryOperator forLayer(
            @Nullable Skin skin,
            String layer,
            int packedColour,
            List<PigmentCondition> shown,
            boolean vitiligo,
            double strength,
            double chromaFactor,
            double ownColour) {
        checkShare("strength", strength);
        checkShare("ownColour", ownColour);
        if (!(chromaFactor >= 0)) {
            throw new IllegalArgumentException("chromaFactor must be 0 or more: " + chromaFactor);
        }
        IntBinaryOperator plain = plain(packedColour);
        PigmentTable.Layer entry = skin == null ? null : skin.layers().get(layer);
        if (entry == null) {
            return chromaFactor == 1
                    ? plain
                    : (painted, patch) -> {
                        int drawn = plain.applyAsInt(painted, 0);
                        return withChroma(OkLab.of(drawn), chromaFactor, drawn);
                    };
        }

        List<String> looks = looksOf(shown, vitiligo);
        List<PaintStep> steps = new ArrayList<>();
        for (Paint paint : entry.paints()) {
            OkLab drawnMiddle = drawnMiddle(paint.middle(), packedColour);
            steps.add(PaintStep.of(skin, layer, paint, drawnMiddle, looks, strength, ownColour));
        }
        return (painted, patch) ->
                recoloured(
                        plain.applyAsInt(painted, 0),
                        patch,
                        steps.get(entry.paintOf(painted)),
                        chromaFactor);
    }

    /**
     * Returns the recolour of a detail layer that takes the colour of another skin set, on an
     * animal with or without a condition. The file that draws decides which paint a texel has, so a
     * pupil stays a pupil. The paint then takes the look that the other set has for the same role.
     *
     * <p>Such a paint moves from its own middle colour to the one of the same role, so the black of
     * a pupil and the white of a highlight stay, whatever the colour of the iris. A paint that the
     * entry of the other set lacks does not move, and keeps the look of the set that draws. When
     * the other set has no entry for the layer, the whole file moves as in {@link #movedTo}, and
     * each paint goes from there to the look of the set that draws.
     *
     * @param drawn the pigment looks of the skin whose file draws; null for none, and the layer
     *     then moves as in {@link #movedTo}
     * @param named the pigment looks of the skin that gives the colour; null for none
     * @param layer the layer name
     * @param ownMiddleArgb the middle colour of the file that draws
     * @param sourceMiddleArgb the middle colour of the same layer in the other set
     * @param shown the conditions that the animal shows
     * @param vitiligo true for an animal with vitiligo
     * @param strength how far the colours move to the look, 0 to 1
     * @return the recolour
     * @throws IllegalArgumentException if the strength is outside 0 to 1
     */
    public static IntBinaryOperator forMovedDetail(
            @Nullable Skin drawn,
            @Nullable Skin named,
            String layer,
            int ownMiddleArgb,
            int sourceMiddleArgb,
            List<PigmentCondition> shown,
            boolean vitiligo,
            double strength) {
        checkShare("strength", strength);
        IntBinaryOperator movedFile = movedTo(ownMiddleArgb, sourceMiddleArgb);
        PigmentTable.Layer entry = drawn == null ? null : drawn.layers().get(layer);
        if (entry == null) {
            return movedFile;
        }

        PigmentTable.Layer namedEntry = named == null ? null : named.layers().get(layer);
        List<String> looks = looksOf(shown, vitiligo);
        List<IntBinaryOperator> moves = new ArrayList<>();
        List<PaintStep> steps = new ArrayList<>();
        for (Paint paint : entry.paints()) {
            Paint other = namedEntry == null ? null : paintWithRole(namedEntry, paint.role());
            if (namedEntry == null) {
                int middle = movedFile.applyAsInt(paint.middle().toArgb(OPAQUE), 0);
                moves.add(movedFile);
                var moved = new Paint(paint.role(), OkLab.of(middle));
                steps.add(PaintStep.ofDetail(drawn, layer, moved, looks, strength));
            } else if (other == null) {
                moves.add(plain(LayerTint.NONE));
                steps.add(PaintStep.ofDetail(drawn, layer, paint, looks, strength));
            } else {
                moves.add(movedBy(other.middle().minus(paint.middle())));
                steps.add(PaintStep.ofDetail(named, layer, other, looks, strength));
            }
        }
        return (painted, patch) -> {
            int paint = entry.paintOf(painted);
            return recoloured(moves.get(paint).applyAsInt(painted, 0), patch, steps.get(paint), 1);
        };
    }

    /**
     * Returns how far the colour of one colour layer is from its paint: the distance in OKLab a and
     * b between the drawn and the painted middle colour of the layer itself.
     *
     * @param skin the pigment looks of the skin that the layer comes from
     * @param layer the layer name
     * @param packedColour the colour of {@link LayerTint#pack}
     * @return the distance; 0 for {@link LayerTint#NONE} and for a layer with no entry
     */
    public static double coatShift(Skin skin, String layer, int packedColour) {
        PigmentTable.Layer entry = skin.layers().get(layer);
        if (entry == null) {
            return 0;
        }
        OkLab painted = entry.own().middle();
        return drawnMiddle(painted, packedColour).minus(painted).chroma();
    }

    /**
     * Returns how far the coat of an animal is from its natural colour.
     *
     * @param largestCoatShift the largest {@link #coatShift} of the animal's colour layers
     * @return 0 for a natural coat to 1 for another colour, such as a picked blue
     */
    public static double ownColour(double largestCoatShift) {
        return Mth.clamp((largestCoatShift - NATURAL_SHIFT) / (OWN_SHIFT - NATURAL_SHIFT), 0, 1);
    }

    /**
     * Returns the recolour of a layer with no pigment look: {@link LayerTint#apply}, or for {@link
     * LayerTint#NONE} the painted texel itself. A patch strength changes nothing.
     *
     * @param packedColour the colour of {@link LayerTint#pack}, or {@link LayerTint#NONE}
     */
    public static IntBinaryOperator plain(int packedColour) {
        return packedColour == LayerTint.NONE
                ? (painted, patch) -> painted
                : (painted, patch) -> LayerTint.apply(painted, packedColour);
    }

    /**
     * Returns the recolour of a detail layer, such as the claws, that takes the colour of another
     * skin set but keeps its own shape and shading. A patch strength changes nothing.
     *
     * @param ownMiddleArgb the middle colour of the file that draws ({@link OkLab#middleOf})
     * @param sourceMiddleArgb the middle colour of the same layer in the other set; when one of the
     *     two files draws no texel, the layer keeps its own colour
     */
    public static IntBinaryOperator movedTo(int ownMiddleArgb, int sourceMiddleArgb) {
        if (ownMiddleArgb == sourceMiddleArgb
                || ARGB.alpha(ownMiddleArgb) == 0
                || ARGB.alpha(sourceMiddleArgb) == 0) {
            return (painted, patch) -> painted;
        }
        return movedBy(OkLab.of(sourceMiddleArgb).minus(OkLab.of(ownMiddleArgb)));
    }

    private static IntBinaryOperator movedBy(OkLab difference) {
        return (painted, patch) ->
                OkLab.of(painted).plus(difference).fittedLightness().toArgb(ARGB.alpha(painted));
    }

    private static void checkShare(String name, double share) {
        if (!(share >= 0 && share <= 1)) {
            throw new IllegalArgumentException(name + " must be 0 to 1: " + share);
        }
    }

    private static int recoloured(int drawn, int patch, PaintStep step, double chromaFactor) {
        boolean patched = patch > 0 && step.takesPatches;
        if (!patched && step.first == null) {
            return chromaFactor == 1 ? drawn : withChroma(OkLab.of(drawn), chromaFactor, drawn);
        }
        OkLab before = OkLab.of(drawn);
        OkLab colour = step.coat(before);
        if (patched) {
            OkLab white = step.patchWhite(before);
            colour = colour.plus(white.minus(colour).times(patch / FULL_PATCH));
        }
        return withChroma(colour, chromaFactor, drawn);
    }

    private static int withChroma(OkLab colour, double chromaFactor, int drawn) {
        return colour.withChroma(chromaFactor).toArgb(ARGB.alpha(drawn));
    }

    private static @Nullable Paint paintWithRole(PigmentTable.Layer layer, String role) {
        for (Paint paint : layer.paints()) {
            if (paint.role().equals(role)) {
                return paint;
            }
        }
        return null;
    }

    /** The names of the looks that act: the shown conditions in gene order, then vitiligo. */
    private static List<String> looksOf(List<PigmentCondition> shown, boolean vitiligo) {
        List<PigmentCondition> conditions = new ArrayList<>(shown);
        conditions.removeIf(condition -> condition == PigmentCondition.NORMAL);
        conditions.sort(Comparator.comparing(PigmentCondition::gene));
        List<String> looks = new ArrayList<>();
        for (PigmentCondition condition : conditions) {
            looks.add(condition.getSerializedName());
        }
        if (vitiligo) {
            looks.add(PigmentTable.VITILIGO);
        }
        return looks;
    }

    /** The middle colour that a paint draws under the colour of its layer. */
    private static OkLab drawnMiddle(OkLab painted, int packedColour) {
        if (packedColour == LayerTint.NONE) {
            return painted;
        }
        return OkLab.of(LayerTint.apply(painted.toArgb(OPAQUE), packedColour));
    }

    private static OkLab bent(OkLab colour, Curve curve, double strength) {
        return colour.withLightness(curve.bent(colour.lightness(), strength));
    }

    /**
     * What a later condition does to every texel of a paint: a factor for a and b, then a
     * difference, then a curve.
     */
    private record LaterMove(
            double aFactor, double bFactor, OkLab added, Curve curve, double strength) {
        /**
         * The move of one later look. Only leucistic changes the lightness: a skin with no pigment
         * cells is white, whatever the other condition makes of it.
         *
         * @param look the name of the look
         * @param target the colour of the look for the role
         * @param painted the painted middle colour of the paint
         * @param now the middle colour of the paint after the looks before this one, without their
         *     curves
         * @param curve the curve of the look for the role
         */
        static LaterMove of(
                String look, OkLab target, OkLab painted, OkLab now, Curve curve, double strength) {
            if (look.equals(AXANTHIC)) {
                return new LaterMove(1, 1 - strength, NO_MOVE, Curve.NONE, strength);
            }
            if (look.equals(ANERYTHRISTIC)) {
                return new LaterMove(1 - strength, 1, NO_MOVE, Curve.NONE, strength);
            }
            if (look.equals(LEUCISTIC)) {
                OkLab added = target.minus(now).times(strength);
                return new LaterMove(1, 1, added, curve, strength);
            }
            OkLab added = target.minus(painted).times(strength).withLightness(0);
            return new LaterMove(1, 1, added, Curve.NONE, strength);
        }

        OkLab apply(OkLab colour) {
            return bent(withoutCurve(colour), curve, strength);
        }

        OkLab withoutCurve(OkLab colour) {
            return new OkLab(colour.lightness(), colour.a() * aFactor, colour.b() * bFactor)
                    .plus(added);
        }
    }

    /**
     * What happens to the texels of one paint.
     *
     * @param first the difference that the first look adds, or null when no look changes the paint
     * @param curve the curve of the first look
     * @param strength the strength of the conditions
     * @param later the moves of the further looks, in order
     * @param gamut the rule for the coat outside sRGB
     * @param takesPatches false for a layer that a white patch leaves alone
     * @param toWhite the difference that the leucistic look adds at full strength
     * @param whiteCurve the curve of the leucistic look
     * @param whiteGamut the rule for the white outside sRGB
     */
    private record PaintStep(
            @Nullable OkLab first,
            Curve curve,
            double strength,
            List<LaterMove> later,
            Gamut gamut,
            boolean takesPatches,
            OkLab toWhite,
            Curve whiteCurve,
            Gamut whiteGamut) {
        /** The step of a detail layer: it goes to the colours of the look. */
        static PaintStep ofDetail(
                Skin skin, String layer, Paint paint, List<String> looks, double strength) {
            return of(skin, layer, paint, paint.middle(), looks, strength, 0);
        }

        static PaintStep of(
                Skin skin,
                String layer,
                Paint paint,
                OkLab drawnMiddle,
                List<String> looks,
                double strength,
                double ownColour) {
            String role = paint.role();
            OkLab first = null;
            Curve curve = Curve.NONE;
            OkLab now = drawnMiddle;
            boolean stacked = false;
            List<LaterMove> later = new ArrayList<>();
            for (String look : looks) {
                OkLab target = skin.colourOf(look, role);
                if (target == null) {
                    continue;
                }
                if (first == null) {
                    OkLab goal =
                            PALE_LOOKS.contains(look)
                                    ? paleGoal(target, paint.middle(), drawnMiddle, ownColour)
                                    : target;
                    first = goal.minus(drawnMiddle).times(strength);
                    curve = skin.limits().curveOf(look, role);
                    now = drawnMiddle.plus(first);
                } else if (!FACE_ROLES.contains(role)) {
                    Curve ownCurve = skin.limits().curveOf(look, role);
                    LaterMove move =
                            LaterMove.of(look, target, paint.middle(), now, ownCurve, strength);
                    later.add(move);
                    now = move.withoutCurve(now);
                    stacked |= !look.equals(LEUCISTIC);
                }
            }

            OkLab white = skin.colourOf(LEUCISTIC, role);
            Gamut single = skin.limits().gamut();
            return new PaintStep(
                    first,
                    curve,
                    strength,
                    later,
                    stacked ? Gamut.CHROMA : single,
                    !skin.noPatch().contains(layer),
                    white == null ? NO_MOVE : white.minus(drawnMiddle),
                    white == null ? Curve.NONE : skin.limits().curveOf(LEUCISTIC, role),
                    single);
        }

        /**
         * The middle colour that a pale look gives a paint: as much lighter as on its sheet. The a
         * and b are those of the look for a natural coat. Another coat keeps its hue and gets less
         * chroma, never more.
         */
        private static OkLab paleGoal(OkLab target, OkLab painted, OkLab drawn, double ownColour) {
            double lightness = drawn.lightness() + target.lightness() - painted.lightness();
            double chromaShare =
                    Math.min(1, target.chroma() / Math.max(painted.chroma(), MIN_CHROMA));
            return target.withChroma(1 - ownColour)
                    .plus(drawn.withChroma(ownColour * chromaShare))
                    .withLightness(lightness);
        }

        /** The colour of a texel with no patch. */
        OkLab coat(OkLab drawn) {
            if (first == null) {
                return drawn;
            }
            OkLab colour = bent(drawn.plus(first), curve, strength);
            for (LaterMove move : later) {
                colour = move.apply(colour);
            }
            return fitted(colour, gamut);
        }

        /** The white of a patch: as light as the texel of a leucistic animal, and never blue. */
        OkLab patchWhite(OkLab drawn) {
            OkLab leucistic = bent(drawn.plus(toWhite), whiteCurve, 1);
            double lightness = fitted(leucistic, whiteGamut).lightness();
            double b = Math.min(PATCH_WHITE_B, (1 - lightness) * PATCH_WHITE_B_SLOPE);
            return new OkLab(lightness, 0, b);
        }

        private static OkLab fitted(OkLab colour, Gamut gamut) {
            return switch (gamut) {
                case LIGHTNESS -> colour.fittedLightness();
                case CHROMA -> colour.fittedChroma();
            };
        }
    }
}
