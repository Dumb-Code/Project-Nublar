package net.dumbcode.projectnublar.api.dinosaur;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiFunction;
import net.dumbcode.projectnublar.api.dinosaur.ColourUnits.Unit;
import net.dumbcode.projectnublar.api.dinosaur.Palette.HslPoint;
import net.dumbcode.projectnublar.api.dinosaur.ShadeNudge.Window;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData.ColourFamily;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.config.ColourGates;
import net.dumbcode.projectnublar.config.EditGates;
import net.minecraft.util.InclusiveRange;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import org.jetbrains.annotations.Nullable;

/**
 * The colours of one hatching animal: the one place where a clone gets them. It walks the {@link
 * ColourUnits} of the layers that the animal draws, so that no two layers hatch in the same shade
 * (D796). In a mixed look each layer rolls the palettes of its own skin set, and the layers of all
 * sets are tested against each other. The colours are those before a pigment condition, which only
 * changes how the animal looks.
 *
 * <ol>
 *   <li>The player's colours stand first. In a lab egg, a unit of them that is too close to one
 *       before it moves as a whole, in the clone only. A nest egg has inherited them, and an
 *       inherited colour never changes.
 *   <li>Each layer that the player did not colour then draws. A plain draw is a palette by weight
 *       and a colour in it, scaled by the species' {@code look.colour_range} and shifted one time
 *       to the donors' colours ({@link DonorTint}, D878). A match draw lies in the {@link Window}
 *       of its lead's final colour: a member of a colour family takes one at the family's chance,
 *       in a lab egg only (D718), and a link follower always. It is not scaled and not shifted: the
 *       donors show through the lead. An offset layer follows its source.
 *   <li>A unit that comes too close to another layer draws again, up to {@link
 *       ColourGates#maxDraws()} times. Then {@link ShadeNudge} moves its first draw: a follower
 *       that is too close to its own lead first, then the unit as a whole. A matched layer never
 *       leaves its window, also when no shade in it is free.
 * </ol>
 *
 * <p>Pure functions of their arguments but for the random and the log line of {@link ShadeNudge}.
 * The work runs at a hatch only.
 */
public final class HatchColours {
    /** The saturation of a link follower with no palette in its lead's window, in percent. */
    private static final InclusiveRange<Integer> FREE_SATURATION = new InclusiveRange<>(20, 35);

    private static final InclusiveRange<Integer> ANY_LIGHTNESS =
            new InclusiveRange<>(0, Palette.MAX_PERCENT);

    private static final int HUE_TURN = 360;
    private static final float PERCENT = 100F;

    /** The even steps that take a colour back to its lead when a byte rounds it out of a window. */
    private static final int ROUNDING_STEPS = 10;

    private HatchColours() {
        throw new AssertionError("No HatchColours instances");
    }

    /**
     * Rolls the colours of one hatch. A species lists at most {@link DinoData#MAX_LAYER_COLOURS}
     * layers, so a genome has room for the result.
     *
     * @param species the species record; its look breaks no rule of {@link SpeciesValidation}
     * @param rows the layers with a file for a model, so that a whole animal gets no colour for a
     *     layer that only another model draws; null for a species with no layer table
     * @param gender the animal's rolled gender
     * @param genome the egg's genome: the player's colours, the donors and the look ({@link
     *     Phenotype}); it does not change
     * @param origin the egg's origin: a nest egg never draws a family match and keeps every colour
     *     that it has
     * @param table the gene table with the donors' coats
     * @param gates the most share of one donor
     * @param colours the values of the colour rules
     * @param random the random source
     * @return the rolled colours and the moved colours of the player
     * @throws NullPointerException if an argument but {@code rows} is null
     */
    public static Result roll(
            SpeciesData species,
            LookRows.@Nullable Fitted rows,
            Gender gender,
            DinoData genome,
            EggOrigin origin,
            GeneTable table,
            EditGates gates,
            ColourGates colours,
            RandomSource random) {
        Objects.requireNonNull(origin, "origin");
        Objects.requireNonNull(random, "random");
        SpeciesData.Look look = species.look();
        Phenotype phenotype = genome.lookChoices().phenotype();
        List<Unit> units =
                ColourUnits.ofAnimal(look, SkinSets.of(species), rows, phenotype, gender);
        var shift = donorShift(look, genome, table, gates, colours);
        var roll =
                new Roll(look.colourRange(), genome.layerColours(), origin, shift, colours, random);

        for (Unit unit : units) {
            roll.takeFixed(unit);
        }
        for (Unit unit : units) {
            roll.drawUnset(unit);
        }
        return roll.result();
    }

    /**
     * The plain draw of a layer: a palette by weight, then a colour in it, scaled by the species'
     * {@code look.colour_range}.
     *
     * @return the colour; empty when the layer's palettes weigh 0 in all
     */
    static Optional<LayerColour> plainDraw(
            Palette.Layer layer, double colourRange, RandomSource random) {
        return Palette.pick(layer.palettes(), random)
                .map(palette -> palette.roll(random, layer.centre(), colourRange));
    }

    /**
     * The donor tint of a hatch (D878): gives a layer's plain colour shifted to the colours of the
     * genome's donors, or the colour itself with no donor. A layer has the place that it has in the
     * Edit tab's list, so the preview shows the same tint.
     */
    private static BiFunction<VariantLayer, LayerColour, LayerColour> donorShift(
            SpeciesData.Look look,
            DinoData genome,
            GeneTable table,
            EditGates gates,
            ColourGates colours) {
        // Facts with the colour layers of the look and nothing else, for the layer list.
        var layers =
                new BaseSpecies(
                        true,
                        false,
                        false,
                        List.of(VariantLayer.OWN_SET),
                        BaseSpecies.colourLayersOf(look));
        List<VariantLayer> listed = EditRules.colourLayers(genome, layers);
        return (layer, rolled) ->
                DonorTint.of(genome, listed.indexOf(layer), table, gates, colours)
                        .map(tint -> DonorTint.shifted(rolled, tint))
                        .orElse(rolled);
    }

    /** The colour as hue, saturation and lightness. */
    static HslPoint hslOf(int rgb) {
        return new HslPoint(
                LayerTint.hueOf(rgb) * HUE_TURN,
                LayerTint.saturationOf(rgb) * PERCENT,
                (float) ColourDistance.hslLightness(rgb));
    }

    static LayerColour withRgb(LayerColour colour, int rgb) {
        return new LayerColour(
                rgb,
                colour.saturationPercent(),
                colour.opacityPercent(),
                colour.tintStrengthPercent());
    }

    /**
     * The saved colour of a point of a window. The bytes of a colour can round a point at the edge
     * to just outside: it then goes step by step to the lead, whose own colour is always inside.
     */
    static int rgbIn(Window window, HslPoint point, int leadRgb) {
        for (int step = 0; step < ROUNDING_STEPS; step++) {
            float part = step / (float) ROUNDING_STEPS;
            float hue = Mth.rotLerp(part, point.hue(), window.hue());
            int rgb =
                    Palette.rgbOf(
                            Mth.positiveModulo(hue, HUE_TURN),
                            point.saturation(),
                            Mth.lerp(part, point.lightness(), (float) window.lightness()));
            if (window.contains(rgb)) {
                return rgb;
            }
        }
        return leadRgb;
    }

    /** The window of a link follower, round the colour of its lead. */
    static Window linkWindow(LayerColour lead, ColourGates gates) {
        return windowOf(lead, gates.familyHueSpan(), gates);
    }

    private static Window windowOf(LayerColour lead, int hueSpan, ColourGates gates) {
        HslPoint middle = hslOf(lead.rgb());
        return new Window(
                middle.hue(),
                hueSpan,
                ColourDistance.hslLightness(lead.rgb()),
                gates.lightnessStep());
    }

    /** The lead, the follower and the offset layers: a source stands before its followers. */
    static List<Palette.Layer> layersOf(Unit unit) {
        List<Palette.Layer> layers = new ArrayList<>();
        layers.add(unit.lead());
        if (unit.follower() != null) {
            layers.add(unit.follower());
        }
        layers.addAll(unit.offsets());
        return layers;
    }

    /**
     * What a hatch gives the layers of one animal.
     *
     * @param rolled the colour of each layer that the player did not colour, for {@link
     *     CloneVariation#layerColours()}
     * @param nudgedFixed the player's colours that this clone has moved, for its {@link
     *     DinoData#layerColours()}; the drive keeps its own
     */
    public record Result(
            Map<VariantLayer, LayerColour> rolled, Map<VariantLayer, LayerColour> nudgedFixed) {
        /** Copies the maps. */
        public Result {
            rolled = Map.copyOf(rolled);
            nudgedFixed = Map.copyOf(nudgedFixed);
        }
    }

    /** One hatch: the colours that the layers have up to now. Not thread-safe; one per roll. */
    private static final class Roll {
        private final double colourRange;

        /** The player's colours, or those that a nest egg has inherited. */
        private final Map<VariantLayer, LayerColour> fixed;

        private final EggOrigin origin;
        private final BiFunction<VariantLayer, LayerColour, LayerColour> donorShift;
        private final ColourGates gates;
        private final RandomSource random;

        /** The final colour of each layer that has one. */
        private final Map<VariantLayer, LayerColour> colours = new HashMap<>();

        /** The drawn colour of each layer in {@link #colours}, of every skin set. */
        private final List<Integer> drawn = new ArrayList<>();

        /** The colour of each family lead that has one, by the layer's name. */
        private final Map<String, LayerColour> familyLeads = new HashMap<>();

        private Roll(
                double colourRange,
                Map<VariantLayer, LayerColour> fixed,
                EggOrigin origin,
                BiFunction<VariantLayer, LayerColour, LayerColour> donorShift,
                ColourGates gates,
                RandomSource random) {
            this.colourRange = colourRange;
            this.fixed = fixed;
            this.origin = origin;
            this.donorShift = donorShift;
            this.gates = gates;
            this.random = random;
        }

        private Result result() {
            Map<VariantLayer, LayerColour> rolled = new HashMap<>();
            Map<VariantLayer, LayerColour> nudgedFixed = new HashMap<>();
            for (Map.Entry<VariantLayer, LayerColour> layer : colours.entrySet()) {
                LayerColour before = fixed.get(layer.getKey());
                if (before == null) {
                    rolled.put(layer.getKey(), layer.getValue());
                } else if (!before.equals(layer.getValue())) {
                    nudgedFixed.put(layer.getKey(), layer.getValue());
                }
            }
            return new Result(rolled, nudgedFixed);
        }

        // The player's colours

        /**
         * Takes the player's colours of a unit, with the offset layers that follow them. In a lab
         * egg, colours too close to a unit before them move as a whole.
         */
        private void takeFixed(Unit unit) {
            Map<VariantLayer, LayerColour> own = new HashMap<>();
            @Nullable VariantLayer first = null;
            for (Palette.Layer layer : layersOf(unit)) {
                LayerColour picked = fixed.get(layer.key());
                if (picked == null) {
                    continue;
                }
                first = first == null ? layer.key() : first;
                if (layer.offset().isPresent()) {
                    own.put(layer.key(), picked);
                } else {
                    unit.put(layer, picked, own);
                }
            }
            boolean moves =
                    origin == EggOrigin.LAB
                            && distanceToOthers(unit, own, drawn) < gates.minDifference();
            take(unit, moves ? nudged(unit, own, first, null) : own);
        }

        // The other layers

        /** Draws the colours of a unit's layers that have none yet. */
        private void drawUnset(Unit unit) {
            @Nullable Window familyWindow = familyWindow(unit);
            Map<VariantLayer, LayerColour> first = draw(unit, familyWindow);
            Map<VariantLayer, LayerColour> candidate = first;
            for (int draws = 1; isTooClose(unit, candidate); draws++) {
                if (draws == gates.maxDraws()) {
                    take(unit, nudgedDraw(unit, first, familyWindow));
                    return;
                }
                candidate = draw(unit, familyWindow);
            }
            take(unit, candidate);
        }

        private Map<VariantLayer, LayerColour> nudgedDraw(
                Unit unit, Map<VariantLayer, LayerColour> first, @Nullable Window familyWindow) {
            VariantLayer lead = unit.lead().key();
            if (first.containsKey(lead)) {
                return nudged(unit, partedFromLead(unit, first), lead, familyWindow);
            }
            // The player coloured the lead, so the follower moves alone.
            VariantLayer follower = Objects.requireNonNull(unit.follower(), "follower").key();
            return nudged(unit, first, follower, linkWindow(colours.get(lead), gates));
        }

        /**
         * A draw of a unit with the follower far enough from its own lead: when it is not, it moves
         * alone in the lead's window. A move of the whole unit keeps the offset of the two, so it
         * cannot part them.
         */
        private Map<VariantLayer, LayerColour> partedFromLead(
                Unit unit, Map<VariantLayer, LayerColour> first) {
            Palette.Layer follower = unit.follower();
            if (follower == null || !first.containsKey(follower.key())) {
                return first;
            }
            Map<VariantLayer, LayerColour> parted = new HashMap<>(first);
            Map<VariantLayer, LayerColour> followers = new HashMap<>();
            for (Palette.Layer layer : layersOf(unit)) {
                boolean isFollowers =
                        layer == follower
                                || layer.offset().isPresent() && unit.sourceOf(layer) == follower;
                if (isFollowers && first.containsKey(layer.key())) {
                    followers.put(layer.key(), parted.remove(layer.key()));
                }
            }
            List<Integer> leadDrawn = ColourUnits.drawn(unit, parted);
            LayerColour to =
                    ShadeNudge.nudge(
                            first.get(follower.key()),
                            colour ->
                                    distanceToOthers(
                                            unit,
                                            moved(unit, followers, follower.key(), colour),
                                            leadDrawn),
                            gates.minDifference(),
                            linkWindow(first.get(unit.lead().key()), gates));
            parted.putAll(moved(unit, followers, follower.key(), to));
            return parted;
        }

        /**
         * One draw of a unit: the lead, its follower and their offset layers, each only when it has
         * no colour yet.
         */
        private Map<VariantLayer, LayerColour> draw(Unit unit, @Nullable Window familyWindow) {
            Map<VariantLayer, LayerColour> unitColours = new HashMap<>();
            Palette.Layer lead = unit.lead();
            LayerColour leadColour = colours.get(lead.key());
            if (leadColour == null) {
                leadColour =
                        familyWindow == null
                                ? plainDraw(lead, colourRange, random)
                                        .map(rolled -> donorShift.apply(lead.key(), rolled))
                                        .orElse(null)
                                : matchDraw(lead, familyWindow, familyLeadOf(unit));
                if (leadColour == null) {
                    return unitColours;
                }
                unit.put(lead, leadColour, unitColours);
            }
            Palette.Layer follower = unit.follower();
            if (follower != null && !colours.containsKey(follower.key())) {
                unit.put(
                        follower,
                        matchDraw(follower, linkWindow(leadColour, gates), leadColour),
                        unitColours);
            }
            // The player's own colour of an offset layer stays.
            unitColours.keySet().removeAll(colours.keySet());
            return unitColours;
        }

        /**
         * The window of a unit that matches its family's lead: a member of a lab egg, at the
         * family's chance. Null for a plain draw, also for a member with no palette in the window:
         * a pale belly stays pale (D925).
         */
        private @Nullable Window familyWindow(Unit unit) {
            ColourFamily family = unit.family();
            if (family == null
                    || unit.familyLead()
                    || origin != EggOrigin.LAB
                    || colours.containsKey(unit.lead().key())) {
                return null;
            }
            LayerColour lead = familyLeadOf(unit);
            double chance = family.chance().orElse(gates.familyChance());
            // With a chance of 0 the roll takes no draw: it is the roll of a nest egg.
            if (lead == null || chance <= 0 || random.nextDouble() >= chance) {
                return null;
            }
            Window window = windowOf(lead, family.hueSpan().orElse(gates.familyHueSpan()), gates);
            return palettesIn(unit.lead(), window).isEmpty() ? null : window;
        }

        /** The colour of the lead of a unit's family, which can be of another skin set. */
        private @Nullable LayerColour familyLeadOf(Unit unit) {
            return familyLeads.get(unit.family().lead());
        }

        // The match draw

        /**
         * A colour of a layer's palettes inside a window, or any colour of the window for a layer
         * with no palette in it.
         */
        private LayerColour matchDraw(Palette.Layer layer, Window window, LayerColour lead) {
            HslPoint point =
                    Palette.pick(palettesIn(layer, window), random)
                            .map(palette -> pointIn(palette, window))
                            .orElseGet(() -> anyPointIn(window));
            return LayerColour.of(rgbIn(window, point, lead.rgb()));
        }

        /** The palettes that a layer can roll and that reach into a window. */
        private static List<Palette> palettesIn(Palette.Layer layer, Window window) {
            return layer.palettes().stream()
                    .filter(palette -> palette.weight() > 0)
                    .filter(palette -> !huesIn(palette, window).isEmpty())
                    .filter(palette -> !lightnessIn(palette.lightness(), window).isEmpty())
                    .toList();
        }

        private HslPoint pointIn(Palette palette, Window window) {
            List<Span> hues = huesIn(palette, window);
            float length = 0;
            for (Span span : hues) {
                length += span.length();
            }
            float at = random.nextFloat() * length;
            Span hue = hues.getFirst();
            for (int i = 1; i < hues.size() && at > hue.length(); i++) {
                at -= hue.length();
                hue = hues.get(i);
            }
            return new HslPoint(
                    hue.from() + at,
                    drawSaturation(palette.saturation()),
                    lightnessIn(palette.lightness(), window).draw(random));
        }

        private HslPoint anyPointIn(Window window) {
            var hue = new Span(window.hue() - window.hueSpan(), window.hue() + window.hueSpan());
            return new HslPoint(
                    hue.draw(random),
                    drawSaturation(FREE_SATURATION),
                    lightnessIn(ANY_LIGHTNESS, window).draw(random));
        }

        private float drawSaturation(InclusiveRange<Integer> range) {
            return random.nextIntBetweenInclusive(range.minInclusive(), range.maxInclusive());
        }

        /**
         * The parts of a palette's hue range inside a window, in degrees. The window can reach past
         * 0 or 360, so the range counts in the turn before and the turn after too.
         */
        private static List<Span> huesIn(Palette palette, Window window) {
            List<Span> spans = new ArrayList<>(2);
            for (int turn = -HUE_TURN; turn <= HUE_TURN; turn += HUE_TURN) {
                var span =
                        new Span(
                                Math.max(
                                        palette.hue().minInclusive() + turn,
                                        window.hue() - window.hueSpan()),
                                Math.min(
                                        palette.hue().maxInclusive() + turn,
                                        window.hue() + window.hueSpan()));
                if (!span.isEmpty()) {
                    spans.add(span);
                }
            }
            return spans;
        }

        private static Span lightnessIn(InclusiveRange<Integer> range, Window window) {
            float middle = (float) window.lightness();
            return new Span(
                    Math.max(range.minInclusive(), middle - window.lightnessStep()),
                    Math.min(range.maxInclusive(), middle + window.lightnessStep()));
        }

        // The test and the nudge

        /**
         * The unit test: each given layer against every layer that has a colour, and each other.
         */
        private double distanceOf(Unit unit, Map<VariantLayer, LayerColour> unitColours) {
            return ColourUnits.smallestDistance(unit, unitColours, drawn);
        }

        /**
         * The unit test for layers that move together: each against the others, without the pairs
         * inside the group, because a move of the group does not part them.
         */
        private static double distanceToOthers(
                Unit unit, Map<VariantLayer, LayerColour> group, List<Integer> othersDrawn) {
            double smallest = Double.POSITIVE_INFINITY;
            for (Map.Entry<VariantLayer, LayerColour> layer : group.entrySet()) {
                Map<VariantLayer, LayerColour> alone = Map.of(layer.getKey(), layer.getValue());
                smallest =
                        Math.min(smallest, ColourUnits.smallestDistance(unit, alone, othersDrawn));
            }
            return smallest;
        }

        private boolean isTooClose(Unit unit, Map<VariantLayer, LayerColour> unitColours) {
            return distanceOf(unit, unitColours) < gates.minDifference();
        }

        private void take(Unit unit, Map<VariantLayer, LayerColour> unitColours) {
            colours.putAll(unitColours);
            drawn.addAll(ColourUnits.drawn(unit, unitColours));
            VariantLayer lead = unit.lead().key();
            if (unit.familyLead() && unitColours.containsKey(lead)) {
                familyLeads.put(lead.layer(), unitColours.get(lead));
            }
        }

        /**
         * Moves the colours of a unit by the smallest step that passes: one layer by {@link
         * ShadeNudge}, and the others with it.
         */
        private Map<VariantLayer, LayerColour> nudged(
                Unit unit,
                Map<VariantLayer, LayerColour> from,
                VariantLayer moving,
                @Nullable Window stayIn) {
            LayerColour to =
                    ShadeNudge.nudge(
                            from.get(moving),
                            colour -> distanceOf(unit, moved(unit, from, moving, colour)),
                            gates.minDifference(),
                            stayIn);
            return moved(unit, from, moving, to);
        }

        /**
         * The colours of a unit after one of its layers moved: an offset layer that the player did
         * not colour follows its source, and every other layer keeps its distance in hue and
         * lightness.
         */
        private Map<VariantLayer, LayerColour> moved(
                Unit unit,
                Map<VariantLayer, LayerColour> from,
                VariantLayer moving,
                LayerColour to) {
            LayerColour start = from.get(moving);
            Map<VariantLayer, LayerColour> result = new HashMap<>();
            from.forEach((layer, colour) -> result.put(layer, movedWith(colour, start, to)));
            result.put(moving, to);
            for (Palette.Layer offset : unit.offsets()) {
                LayerColour source = result.get(unit.sourceOf(offset).key());
                if (source != null
                        && result.containsKey(offset.key())
                        && !fixed.containsKey(offset.key())) {
                    result.put(offset.key(), offset.offset().orElseThrow().apply(source));
                }
            }
            return result;
        }

        /**
         * A colour moved by the hue and the lightness that its lead moved; a nudge never changes
         * the saturation. A follower in its lead's window is in the window of the moved lead too.
         */
        private LayerColour movedWith(LayerColour colour, LayerColour from, LayerColour to) {
            if (from.rgb() == to.rgb()) {
                return colour;
            }
            HslPoint own = hslOf(colour.rgb());
            HslPoint before = hslOf(from.rgb());
            HslPoint after = hslOf(to.rgb());
            var point =
                    new HslPoint(
                            Mth.positiveModulo(own.hue() + after.hue() - before.hue(), HUE_TURN),
                            own.saturation(),
                            Math.clamp(
                                    own.lightness() + after.lightness() - before.lightness(),
                                    0F,
                                    Palette.MAX_PERCENT));
            int rgb =
                    linkWindow(from, gates).contains(colour.rgb())
                            ? rgbIn(linkWindow(to, gates), point, to.rgb())
                            : Palette.rgbOf(point.hue(), point.saturation(), point.lightness());
            return withRgb(colour, rgb);
        }
    }

    /**
     * A part of a range of hues or of lightnesses, both ends included.
     *
     * @param from the lower end
     * @param to the upper end; below {@code from} for a part that holds nothing
     */
    private record Span(float from, float to) {
        private boolean isEmpty() {
            return to < from;
        }

        private float length() {
            return to - from;
        }

        private float draw(RandomSource random) {
            return from + random.nextFloat() * length();
        }
    }
}
