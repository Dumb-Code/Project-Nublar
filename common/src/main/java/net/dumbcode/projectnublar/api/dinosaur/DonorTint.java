package net.dumbcode.projectnublar.api.dinosaur;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.config.ColourGates;
import net.dumbcode.projectnublar.config.EditGates;
import net.minecraft.util.ARGB;

/**
 * The tint that donors give an animal by themselves (D878, D923): each colour layer that the player
 * did not colour shifts to the colours of the donors' coats, more with a larger share. {@link #of}
 * is the one rule of the target colour and its weight. The hatch shifts each rolled colour with it
 * one time ({@link #shifted}), and the Edit tab's preview shows it on the painted layer ({@link
 * #preview}), as no colour is rolled there yet.
 *
 * <p>Pure functions of their arguments; no state.
 */
public final class DonorTint {
    private DonorTint() {
        throw new AssertionError("No DonorTint instances");
    }

    /**
     * Returns the tint of one layer. The target is the mean of the donors' colours by share, with
     * no share above {@link EditGates#donorMaxShare()}, so two coats blend into one colour (D905).
     * A donor gives its first swatch ({@link EditRules#donorSwatchColours}) to the first layer and
     * its second swatch to every other one. The weight is {@link ColourGates#donorTintStrength()}
     * for one donor at the most share, less for a lower share, and at most 1.
     *
     * @param genome the genome
     * @param layerIndex the layer's place in {@link EditRules#colourLayers}; 0 is the first, and
     *     any other value is every other layer, also one that the list does not name
     * @param table the gene table with the donors' coats
     * @param gates the most share of one donor
     * @param colours the strength of the tint
     * @return the tint; empty with no donor that has a share and a colour, or with a strength of 0
     */
    public static Optional<Tint> of(
            DinoData genome,
            int layerIndex,
            GeneTable table,
            EditGates gates,
            ColourGates colours) {
        int mostShare = gates.donorMaxShare();
        double red = 0;
        double green = 0;
        double blue = 0;
        double shares = 0;
        for (Map.Entry<DinoData.EntityInfo, Double> donor :
                genome.getEntityPercentages().entrySet()) {
            DinoData.EntityInfo animal = donor.getKey();
            // Whole percents, so the sums are exact and their order does not change the mean.
            double share = Math.min(donor.getValue(), mostShare);
            if (!(share > 0) || !CloneRoll.isDonor(genome, animal.type())) {
                continue;
            }
            List<Integer> swatches =
                    EditRules.donorSwatchColours(table.of(animal.type()), animal.variant());
            if (swatches.isEmpty()) {
                continue;
            }
            int rgb = layerIndex == 0 ? swatches.getFirst() : swatches.getLast();
            red += share * ARGB.red(rgb);
            green += share * ARGB.green(rgb);
            blue += share * ARGB.blue(rgb);
            shares += share;
        }
        // Divided first, as in the formula: the other order can give a little less than a half,
        // which then rounds down.
        double weight = Math.min(1, colours.donorTintStrength() * (shares / mostShare));
        if (weight == 0) {
            return Optional.empty();
        }
        int target = rgbOf(red / shares, green / shares, blue / shares);
        return Optional.of(new Tint(target, weight));
    }

    /**
     * Returns a colour shifted to a tint: a rolled colour as the hatch saves it, and the painted
     * colour that the Edit tab's colour window starts from. Its saturation, opacity and tint
     * strength stay.
     *
     * @param rolled the colour that the hatch rolled, or the painted colour
     * @param tint the tint of its layer
     * @return the shifted colour
     */
    public static LayerColour shifted(LayerColour rolled, Tint tint) {
        int from = rolled.rgb();
        int to = tint.rgb();
        int rgb =
                rgbOf(
                        mixed(ARGB.red(from), ARGB.red(to), tint.weight()),
                        mixed(ARGB.green(from), ARGB.green(to), tint.weight()),
                        mixed(ARGB.blue(from), ARGB.blue(to), tint.weight()));
        return new LayerColour(
                rgb,
                rolled.saturationPercent(),
                rolled.opacityPercent(),
                rolled.tintStrengthPercent());
    }

    /**
     * Returns the tints as the Edit tab's preview shows them: for each colour layer of the species
     * that the player did not colour, the tint's colour with the weight as its tint strength, so
     * the painted layer shows through. No edit packet holds these colours.
     *
     * @param genome the candidate genome; not changed
     * @param species the facts of its base species
     * @param table the gene table with the donors' coats
     * @param gates the most share of one donor
     * @param colours the strength of the tint
     * @return the colour of each tinted layer; immutable, empty with no tint
     */
    public static Map<VariantLayer, LayerColour> preview(
            DinoData genome,
            BaseSpecies species,
            GeneTable table,
            EditGates gates,
            ColourGates colours) {
        List<VariantLayer> listed = EditRules.colourLayers(genome, species);
        Map<VariantLayer, LayerColour> tints = new HashMap<>();
        for (BaseSpecies.ColourLayer layer : species.colourLayers()) {
            VariantLayer key = layer.key();
            if (!genome.layerColours().containsKey(key)) {
                of(genome, listed.indexOf(key), table, gates, colours)
                        .ifPresent(tint -> tints.put(key, onPaintedLayer(tint)));
            }
        }
        return Map.copyOf(tints);
    }

    private static LayerColour onPaintedLayer(Tint tint) {
        int strength = (int) Math.round(LayerColour.MAX_PERCENT * tint.weight());
        return new LayerColour(
                tint.rgb(), LayerColour.MAX_PERCENT, LayerColour.MAX_PERCENT, strength);
    }

    private static double mixed(int from, int to, double weight) {
        return from + (to - from) * weight;
    }

    /** The colour {@code 0xRRGGBB} of three channels, each 0 to 255, rounded. */
    private static int rgbOf(double red, double green, double blue) {
        return ARGB.color(
                0, (int) Math.round(red), (int) Math.round(green), (int) Math.round(blue));
    }

    /**
     * What the donors of a genome do to one layer.
     *
     * @param rgb the colour that the layer shifts to, {@code 0xRRGGBB}
     * @param weight how far it shifts, above 0 up to 1 (the colour itself)
     */
    public record Tint(int rgb, double weight) {}
}
