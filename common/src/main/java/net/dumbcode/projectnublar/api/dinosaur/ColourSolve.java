package net.dumbcode.projectnublar.api.dinosaur;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import net.dumbcode.projectnublar.api.dinosaur.ColourUnits.Unit;
import net.dumbcode.projectnublar.api.dinosaur.ShadeNudge.Window;
import net.dumbcode.projectnublar.config.ColourGates;
import net.minecraft.resources.Identifier;
import net.minecraft.util.InclusiveRange;

/**
 * The load check of a species' palettes (D436): whether each colour layer of an animal can have a
 * shade of its own from its palettes alone. It takes the units of a whole animal of the base set in
 * roll order ({@link ColourUnits}) and gives each one the first colour of its palettes that is far
 * enough from the units before it. A unit is tested whole, with its link follower and its offset
 * layers. A layer that such an animal never draws, such as its crest for the model of another set,
 * plays no part.
 *
 * <p>It tries a grid of each palette, not every colour, and it never goes back to an earlier unit.
 * So it can refuse palettes that have a solution, but a file that passes has one.
 *
 * <p>Pure functions of their arguments; no state. They run at a load only, not at a hatch.
 */
public final class ColourSolve {
    /** The grid steps of a range; both ends of the range are always in the grid. */
    private static final int HUE_STEP = 5;

    private static final int SATURATION_STEP = 5;
    private static final int LIGHTNESS_STEP = 2;

    /** How many colours of a lead, at most, a link follower gets to find its own. */
    private static final int MAX_LEAD_COLOURS = 8;

    private static final int HUE_TURN = 360;

    private ColourSolve() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns whether each colour layer of the base set has a shade of its own ({@link
     * #unsolvedLayer}).
     *
     * @param species the species' entity type id, for its rows in the layer table
     * @param look the species' look; it breaks no other rule of {@link SpeciesValidation}
     * @param sex the sex to check
     * @param gates the least distance, and the window of a link follower
     * @return true when every layer has one, and for a species with no palettes
     * @throws NullPointerException if an argument is null
     */
    public static boolean hasSolution(
            Identifier species, SpeciesData.Look look, Gender sex, ColourGates gates) {
        return unsolvedLayer(species, look, sex, gates).isEmpty();
    }

    /**
     * Returns the first layer that finds no shade of its own.
     *
     * @param species the species' entity type id, for its rows in the layer table; for a species
     *     that the table does not hold, every layer of the file counts
     * @param look the species' look; it breaks no other rule of {@link SpeciesValidation}
     * @param sex the sex to check
     * @param gates the least distance, and the window of a link follower
     * @return the lead of a unit, or its follower when only that one finds none; empty when every
     *     layer has a shade
     * @throws NullPointerException if an argument is null
     */
    public static Optional<VariantLayer> unsolvedLayer(
            Identifier species, SpeciesData.Look look, Gender sex, ColourGates gates) {
        Objects.requireNonNull(gates, "gates");
        List<Integer> placed = new ArrayList<>();
        for (Unit unit : unitsOfBaseSet(species, look, sex)) {
            Optional<VariantLayer> unsolved = place(unit, placed, gates);
            if (unsolved.isPresent()) {
                return unsolved;
            }
        }
        return Optional.empty();
    }

    /** The units of the base set's own rows; of every layer of its file for a species with none. */
    private static List<Unit> unitsOfBaseSet(
            Identifier species, SpeciesData.Look look, Gender sex) {
        List<SpeciesLayers.Layer> rows = SpeciesLayers.of(species, VariantLayer.OWN_SET, sex);
        if (rows.isEmpty()) {
            return ColourUnits.of(look, VariantLayer.OWN_SET, sex);
        }
        Set<VariantLayer> drawn = new HashSet<>();
        drawn.add(VariantLayer.ownSet(BaseSpecies.BASE_LAYER));
        for (SpeciesLayers.Layer row : rows) {
            if (row.kind() != SpeciesLayers.Kind.DETAIL) {
                drawn.add(VariantLayer.ownSet(row.name()));
            }
        }
        return ColourUnits.of(look, drawn, sex);
    }

    /**
     * Gives a unit its first free colours and adds their drawn colours to {@code placed}.
     *
     * @return the layer that finds no colour; {@code placed} then stays as it is
     */
    private static Optional<VariantLayer> place(
            Unit unit, List<Integer> placed, ColourGates gates) {
        int freeLeadColours = 0;
        for (Palette palette : unit.lead().palettes()) {
            for (LayerColour lead : grid(palette)) {
                Map<VariantLayer, LayerColour> colours = new HashMap<>();
                unit.put(unit.lead(), lead, colours);
                if (!isFree(unit, colours, placed, gates)) {
                    continue;
                }
                if (unit.follower() == null || placeFollower(unit, lead, colours, placed, gates)) {
                    placed.addAll(ColourUnits.drawn(unit, colours));
                    return Optional.empty();
                }
                freeLeadColours++;
                if (freeLeadColours == MAX_LEAD_COLOURS) {
                    return Optional.of(unit.follower().key());
                }
            }
        }
        return Optional.of(freeLeadColours == 0 ? unit.lead().key() : unit.follower().key());
    }

    /**
     * Gives the follower its first free colour in the window of its lead's colour.
     *
     * @param colours the colours of the lead and its offset layers; the follower's are added
     * @return false when the follower finds none
     */
    private static boolean placeFollower(
            Unit unit,
            LayerColour lead,
            Map<VariantLayer, LayerColour> colours,
            List<Integer> placed,
            ColourGates gates) {
        // The window of the saved colour, as at a hatch: its bytes can turn the hue of a near-grey.
        var window =
                new Window(
                        LayerTint.hueOf(lead.rgb()) * HUE_TURN,
                        gates.familyHueSpan(),
                        ColourDistance.hslLightness(lead.rgb()),
                        gates.lightnessStep());
        for (Palette palette : unit.follower().palettes()) {
            for (LayerColour colour : gridIn(palette, window)) {
                unit.put(unit.follower(), colour, colours);
                if (isFree(unit, colours, placed, gates)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean isFree(
            Unit unit,
            Map<VariantLayer, LayerColour> colours,
            List<Integer> placed,
            ColourGates gates) {
        return ColourUnits.smallestDistance(unit, colours, placed) >= gates.minDifference();
    }

    /** The grid of a palette: by hue, then by saturation, then by lightness. */
    private static List<LayerColour> grid(Palette palette) {
        InclusiveRange<Integer> hue = palette.hue();
        InclusiveRange<Integer> lightness = palette.lightness();
        return colours(
                steps(hue.minInclusive(), hue.maxInclusive(), HUE_STEP),
                saturations(palette),
                steps(lightness.minInclusive(), lightness.maxInclusive(), LIGHTNESS_STEP));
    }

    /**
     * The grid of the part of a palette that lies in a window; empty when none does. The window can
     * reach past 0 or 360, so its hues count one turn lower and higher too.
     */
    private static List<LayerColour> gridIn(Palette palette, Window window) {
        InclusiveRange<Integer> lightness = palette.lightness();
        List<Float> lightnesses =
                steps(
                        Math.max(
                                lightness.minInclusive(),
                                (float) window.lightness() - window.lightnessStep()),
                        Math.min(
                                lightness.maxInclusive(),
                                (float) window.lightness() + window.lightnessStep()),
                        LIGHTNESS_STEP);
        List<Float> hues = new ArrayList<>();
        for (int turn = -HUE_TURN; turn <= HUE_TURN; turn += HUE_TURN) {
            float middle = window.hue() + turn;
            hues.addAll(
                    steps(
                            Math.max(palette.hue().minInclusive(), middle - window.hueSpan()),
                            Math.min(palette.hue().maxInclusive(), middle + window.hueSpan()),
                            HUE_STEP));
        }
        return colours(hues, saturations(palette), lightnesses).stream()
                .filter(colour -> window.contains(colour.rgb()))
                .toList();
    }

    private static List<Float> saturations(Palette palette) {
        InclusiveRange<Integer> range = palette.saturation();
        return steps(range.minInclusive(), range.maxInclusive(), SATURATION_STEP);
    }

    private static List<LayerColour> colours(
            List<Float> hues, List<Float> saturations, List<Float> lightnesses) {
        List<LayerColour> colours =
                new ArrayList<>(hues.size() * saturations.size() * lightnesses.size());
        for (float hue : hues) {
            for (float saturation : saturations) {
                for (float lightness : lightnesses) {
                    colours.add(new Palette.HslPoint(hue, saturation, lightness).toColour());
                }
            }
        }
        return colours;
    }

    /** The values from a start in steps, and the end; none when the end is below the start. */
    private static List<Float> steps(float start, float end, int step) {
        List<Float> values = new ArrayList<>();
        for (float value = start; value < end; value += step) {
            values.add(value);
        }
        if (start <= end) {
            values.add(end);
        }
        return values;
    }
}
