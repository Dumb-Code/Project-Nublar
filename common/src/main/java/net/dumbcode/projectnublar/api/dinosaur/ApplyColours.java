package net.dumbcode.projectnublar.api.dinosaur;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.dumbcode.projectnublar.api.dinosaur.ColourUnits.Unit;
import net.dumbcode.projectnublar.api.dinosaur.Palette.HslPoint;
import net.dumbcode.projectnublar.api.dinosaur.ShadeNudge.Window;
import net.dumbcode.projectnublar.config.ColourGates;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.minecraft.util.Mth;

/**
 * The colour rules of an Apply and of "Save preset" in the Edit tab (D796): the ones that need the
 * species' colour units ({@link ColourUnits}) and the genome that the Sequencer holds. {@link
 * EditRules} calls them after its own steps.
 *
 * <ul>
 *   <li>A link follower moves with its lead and stays in the window of its colour ({@link
 *       HatchColours#linkWindow}). An edit of the follower alone is refused.
 *   <li>A colour that comes too close to another coloured layer is never refused: the server stores
 *       it moved by the smallest step ({@link ShadeNudge}).
 *   <li>While the drive allows no colour of the player's own ({@link EditRules#canColourFreely}),
 *       the server reads only the donor swatch of a colour ({@link LayerColour#picked}).
 * </ul>
 *
 * <p>The units are those of the layers that the genome draws, each of its own skin set, for the sex
 * that it picks; for Random, for both sexes, each tested on its own, because no animal has the
 * layers of both. A client has no units, so there every rule passes and the server decides.
 *
 * <p>Pure functions of their arguments, but for the log line of {@link ShadeNudge}; the public ones
 * read the colour values of the server file ({@link ColourGates}) one time per call.
 */
public final class ApplyColours {
    private static final int HUE_TURN = 360;

    private ApplyColours() {
        throw new AssertionError("No ApplyColours instances");
    }

    /**
     * Checks the colours of a wish that passed every other step of {@link EditRules#check}.
     *
     * @param wish the genome that the player's screen sent
     * @param stored the genome on the Sequencer before this wish
     * @param context the drive, the gene table, the editing values and the base species' facts
     * @return {@link EditVerdict#COLOUR_LINKED_FOLLOWER} for a follower that is edited alone, else
     *     {@link EditVerdict#OK}
     */
    public static EditVerdict check(DinoData wish, DinoData stored, EditContext context) {
        return leadOfFollowerEditedAlone(wish, stored, context).isEmpty()
                ? EditVerdict.OK
                : EditVerdict.COLOUR_LINKED_FOLLOWER;
    }

    /**
     * Returns the lead of the first link follower, in unit order, whose colour a wish changes while
     * it keeps the lead's colour. Only what the server takes of a colour counts, so a forged part
     * of the lead's colour is no change. Nor is the loss of a stored colour that the drive or the
     * mix does not allow any more: it would block every later edit.
     *
     * @param wish the genome that the player's screen sent
     * @param stored the genome on the Sequencer before this wish
     * @param context the drive, the gene table, the editing values and the base species' facts
     * @return the lead; empty when no follower is edited alone
     */
    public static Optional<VariantLayer> leadOfFollowerEditedAlone(
            DinoData wish, DinoData stored, EditContext context) {
        DinoData allowed =
                EditRules.withoutLockedColours(
                        wish.withLayerColours(coloursBefore(wish, stored)), context);
        boolean isFree = isFree(wish, context);
        Map<VariantLayer, LayerColour> before =
                taken(allowed.layerColours(), allowed.layerColours(), isFree);
        Set<VariantLayer> changed =
                changedLayers(before, taken(wish.layerColours(), before, isFree));
        for (List<Unit> units : unitsOfSexes(wish, context.base())) {
            for (Unit unit : units) {
                Palette.Layer follower = unit.follower();
                if (follower != null
                        && changed.contains(follower.key())
                        && !changed.contains(unit.lead().key())) {
                    return Optional.of(unit.lead().key());
                }
            }
        }
        return Optional.empty();
    }

    /**
     * Returns the lead of each link follower that the animal of a genome can have: the layers that
     * the player cannot edit alone.
     *
     * @param genome the stored genome: its gender choice and the layers that it draws
     * @param base the facts of its base species
     * @return the lead by its follower; a new map
     */
    public static Map<VariantLayer, VariantLayer> leadOfFollower(
            DinoData genome, BaseSpecies base) {
        Map<VariantLayer, VariantLayer> leads = new HashMap<>();
        for (List<Unit> units : unitsOfSexes(genome, base)) {
            for (Unit unit : units) {
                if (unit.follower() != null) {
                    leads.put(unit.follower().key(), unit.lead().key());
                }
            }
        }
        return leads;
    }

    /**
     * Returns the first two coloured layers of a genome, in unit order, that look alike on the
     * animal: information for the Edit tab, for a pair that an older edit or other config values
     * left too close. Only the player's colours count.
     *
     * @param genome the stored genome
     * @param base the facts of its base species
     * @param minDifference the distance that is far enough ({@link ColourGates#minDifference})
     * @return the first layer and the one after it; empty when every pair is far enough
     */
    public static Optional<Map.Entry<VariantLayer, VariantLayer>> firstClosePair(
            DinoData genome, BaseSpecies base, double minDifference) {
        Map<VariantLayer, LayerColour> colours = genome.layerColours();
        for (List<Unit> units : unitsOfSexes(genome, base)) {
            List<VariantLayer> layers = new ArrayList<>();
            List<Integer> drawn = new ArrayList<>();
            for (Unit unit : units) {
                for (Palette.Layer layer : HatchColours.layersOf(unit)) {
                    LayerColour colour = colours.get(layer.key());
                    if (colour != null) {
                        layers.add(layer.key());
                        drawn.addAll(ColourUnits.drawn(unit, Map.of(layer.key(), colour)));
                    }
                }
            }
            for (int first = 0; first < layers.size(); first++) {
                for (int second = first + 1; second < layers.size(); second++) {
                    if (ColourDistance.deltaE00(drawn.get(first), drawn.get(second))
                            < minDifference) {
                        return Optional.of(Map.entry(layers.get(first), layers.get(second)));
                    }
                }
            }
        }
        return Optional.empty();
    }

    /**
     * Returns a wish with the colours that the server stores. A layer whose colour differs from the
     * stored genome is set or moved; every other layer keeps its colour.
     *
     * <ol>
     *   <li>A lead that the wish changes moves its follower by the same step in hue, saturation and
     *       lightness; a follower that the wish changes too takes the wish's colour. Either way it
     *       ends in the window of its lead. A lead that loses its colour takes the colour of its
     *       follower with it.
     *   <li>A follower too close to its own lead moves alone in that window. Then, in unit order,
     *       each set or moved layer moves, a lead with its follower, until it is far enough from
     *       every other coloured layer and the layers that move together are far enough from each
     *       other. Offset layers that the player did not colour count as they will hatch. Two
     *       layers that the wish did not change are never compared.
     *   <li>While the drive allows no colour of the player's own, a moved donor swatch keeps the
     *       swatch that it came from ({@link LayerColour#swatch}); otherwise no colour has one.
     * </ol>
     *
     * @param wish a genome that passed {@link #check}; not changed
     * @param stored the genome on the Sequencer that the check read
     * @param context the context that the check read
     * @return the wish itself when it has no colour, else a copy
     */
    public static DinoData resolved(DinoData wish, DinoData stored, EditContext context) {
        return resolved(wish, stored, context, NublarConfig.colours().gates());
    }

    /** {@link #resolved(DinoData, DinoData, EditContext)} with given colour values. */
    static DinoData resolved(
            DinoData wish, DinoData stored, EditContext context, ColourGates gates) {
        if (wish.layerColours().isEmpty()) {
            return wish;
        }
        var edit =
                new ColourEdit(
                        coloursBefore(wish, stored),
                        wish.layerColours(),
                        unitsOfSexes(wish, context.base()),
                        isFree(wish, context),
                        gates);
        return wish.withLayerColours(edit.resolve());
    }

    /**
     * Returns the colours of a new preset with no two of them too close: the ones that an Apply of
     * the preset would store on a genome with no colour yet. A preset can colour layers of both
     * sexes, whatever the sex of the genome: each sex is tested on its own. The layers are those
     * that the animal draws, as for an edit ({@link NamedVariants#withBiomeVariant}).
     *
     * @param colours the colours of a preset that passed {@link ColourPresets#check}
     * @param genome the genome on the Sequencer
     * @param context the context that the check read
     * @return the colours, without the unset ones
     */
    public static Map<VariantLayer, LayerColour> resolvedPreset(
            Map<VariantLayer, LayerColour> colours, DinoData genome, EditContext context) {
        DinoData drawn = NamedVariants.withBiomeVariant(genome, context);
        return new ColourEdit(
                        Map.of(),
                        genome.withLayerColours(colours).layerColours(),
                        unitsOfSexes(drawn, EnumSet.allOf(Gender.class), context.base()),
                        true,
                        NublarConfig.colours().gates())
                .resolve();
    }

    /** The colours that a wish edits: those of the stored genome, or none after a new base. */
    private static Map<VariantLayer, LayerColour> coloursBefore(DinoData wish, DinoData stored) {
        return wish.getBaseDino() == stored.getBaseDino() ? stored.layerColours() : Map.of();
    }

    private static boolean isFree(DinoData wish, EditContext context) {
        return EditRules.canColourFreely(
                context.drive(), EditRules.baseDnaPercent(wish, context.drive()), context.gates());
    }

    /**
     * Colours as the server takes them, so that a forged part of one never counts. While the drive
     * allows every colour, that is the colour without its swatch. Else it is the donor swatch
     * alone: the stored colour for the swatch that the layer already has, or the swatch itself.
     *
     * @param colours the colours of a genome
     * @param before the colours of the same layers on the Sequencer
     * @param isFree whether the drive allows every colour
     * @return a new map
     */
    private static Map<VariantLayer, LayerColour> taken(
            Map<VariantLayer, LayerColour> colours,
            Map<VariantLayer, LayerColour> before,
            boolean isFree) {
        Map<VariantLayer, LayerColour> taken = new HashMap<>();
        colours.forEach((layer, colour) -> {
            LayerColour old = before.get(layer);
            if (isFree) {
                taken.put(layer, colour.withoutSwatch());
            } else if (old != null && old.picked().equals(colour.picked())) {
                taken.put(layer, old);
            } else {
                taken.put(layer, LayerColour.of(colour.picked().rgb()));
            }
        });
        return taken;
    }

    /** The layers that have another colour, a new one or none any more. */
    private static Set<VariantLayer> changedLayers(
            Map<VariantLayer, LayerColour> before, Map<VariantLayer, LayerColour> after) {
        Set<VariantLayer> changed = new HashSet<>();
        after.forEach((layer, colour) -> {
            if (!colour.equals(before.get(layer))) {
                changed.add(layer);
            }
        });
        for (VariantLayer layer : before.keySet()) {
            if (!after.containsKey(layer)) {
                changed.add(layer);
            }
        }
        return changed;
    }

    /** The units of the layers that a genome draws, for each sex that its animal can have. */
    private static List<List<Unit>> unitsOfSexes(DinoData genome, BaseSpecies base) {
        Set<Gender> sexes =
                switch (genome.genderChoice()) {
                    case RANDOM -> EnumSet.allOf(Gender.class);
                    case MALE -> EnumSet.of(Gender.MALE);
                    case FEMALE -> EnumSet.of(Gender.FEMALE);
                };
        return unitsOfSexes(genome, sexes, base);
    }

    private static List<List<Unit>> unitsOfSexes(
            DinoData genome, Set<Gender> sexes, BaseSpecies base) {
        Phenotype phenotype = genome.lookChoices().phenotype();
        List<List<Unit>> units = new ArrayList<>(sexes.size());
        for (Gender sex : sexes) {
            List<Unit> ofEverySet = base.colourUnits().getOrDefault(sex, List.of());
            units.add(
                    ofEverySet.isEmpty()
                            ? List.of()
                            : ColourUnits.ofAnimal(
                                    ofEverySet.getFirst().look(),
                                    base.sets(),
                                    base.rows(),
                                    phenotype,
                                    sex));
        }
        return units;
    }

    /** One wish: the colours that its layers have up to now. Not thread-safe; one per wish. */
    private static final class ColourEdit {
        private final Map<VariantLayer, LayerColour> before;
        private final List<List<Unit>> sexes;
        private final boolean isFree;
        private final ColourGates gates;

        /** The colour of each coloured layer. */
        private final Map<VariantLayer, LayerColour> colours;

        /** The layers that the wish itself sets or clears. */
        private final Set<VariantLayer> changed;

        /** The lead of each coloured follower whose lead the wish sets, in unit order. */
        private final Map<VariantLayer, VariantLayer> leads = new LinkedHashMap<>();

        private ColourEdit(
                Map<VariantLayer, LayerColour> stored,
                Map<VariantLayer, LayerColour> wish,
                List<List<Unit>> sexes,
                boolean isFree,
                ColourGates gates) {
            this.before = taken(stored, stored, isFree);
            this.sexes = sexes;
            this.isFree = isFree;
            this.gates = gates;
            this.colours = taken(wish, before, isFree);
            this.changed = changedLayers(before, colours);
        }

        private Map<VariantLayer, LayerColour> resolve() {
            Map<VariantLayer, Integer> swatches = new HashMap<>();
            colours.forEach((layer, colour) -> swatches.put(layer, colour.picked().rgb()));

            for (List<Unit> units : sexes) {
                units.forEach(this::moveFollower);
            }
            leads.forEach(this::partFromLead);
            Set<VariantLayer> parted = new HashSet<>();
            for (List<Unit> units : sexes) {
                for (Unit unit : units) {
                    for (Palette.Layer layer : HatchColours.layersOf(unit)) {
                        VariantLayer key = layer.key();
                        // A follower moves in the turn of its lead.
                        if (changed.contains(key)
                                && colours.containsKey(key)
                                && !leads.containsKey(key)
                                && parted.add(key)) {
                            part(key);
                        }
                    }
                }
            }

            if (!isFree) {
                colours.replaceAll((layer, colour) -> {
                    int swatch = swatches.get(layer);
                    return swatch == colour.rgb()
                            ? colour.withoutSwatch()
                            : colour.withSwatch(swatch);
                });
            }
            return colours;
        }

        // Linked layers

        /** Moves a follower by the step of its lead, or clears it with its lead. */
        private void moveFollower(Unit unit) {
            VariantLayer lead = unit.lead().key();
            if (unit.follower() == null || !changed.contains(lead)) {
                return;
            }
            VariantLayer follower = unit.follower().key();
            LayerColour to = colours.get(lead);
            if (to == null) {
                colours.remove(follower);
                return;
            }
            LayerColour own = colours.get(follower);
            // Both sexes can have the same link.
            if (own == null || leads.putIfAbsent(follower, lead) != null) {
                return;
            }
            LayerColour old = before.get(lead);
            // A new follower colour sets by itself how far the two are apart.
            LayerColour from = old == null || changed.contains(follower) ? to : old;
            colours.put(follower, movedWith(own, from, to));
        }

        /**
         * A follower's colour after its lead moved: the same step in hue, saturation and lightness,
         * or the nearest colour to it in the window of the lead.
         */
        private LayerColour movedWith(LayerColour follower, LayerColour from, LayerColour to) {
            Window window = HatchColours.linkWindow(to, gates);
            if (from.rgb() == to.rgb() && window.contains(follower.rgb())) {
                return follower;
            }
            HslPoint own = HatchColours.hslOf(follower.rgb());
            HslPoint start = HatchColours.hslOf(from.rgb());
            HslPoint end = HatchColours.hslOf(to.rgb());
            float offLead =
                    Mth.degreesDifference(window.hue(), own.hue() + end.hue() - start.hue());
            float lightness = own.lightness() + end.lightness() - start.lightness();
            var point =
                    new HslPoint(
                            Mth.positiveModulo(
                                    window.hue()
                                            + Math.clamp(
                                                    offLead, -window.hueSpan(), window.hueSpan()),
                                    HUE_TURN),
                            heldPercent(own.saturation() + end.saturation() - start.saturation()),
                            heldPercent(
                                    Math.clamp(
                                            lightness,
                                            end.lightness() - window.lightnessStep(),
                                            end.lightness() + window.lightnessStep())));
            return HatchColours.withRgb(follower, HatchColours.rgbIn(window, point, to.rgb()));
        }

        private static float heldPercent(float percent) {
            return Math.clamp(percent, 0F, Palette.MAX_PERCENT);
        }

        /**
         * Moves a follower alone, in the window of its lead, until the two look different: a move
         * of both keeps their distance.
         */
        private void partFromLead(VariantLayer follower, VariantLayer lead) {
            LayerColour to =
                    ShadeNudge.nudge(
                            colours.get(follower),
                            colour -> distanceToLead(follower, colour, lead),
                            gates.minDifference(),
                            HatchColours.linkWindow(colours.get(lead), gates));
            colours.put(follower, to);
        }

        private double distanceToLead(
                VariantLayer follower, LayerColour colour, VariantLayer lead) {
            double smallest = Double.POSITIVE_INFINITY;
            for (List<Unit> units : sexes) {
                for (Unit unit : units) {
                    if (unit.lead().key().equals(lead)) {
                        List<Integer> leadDrawn =
                                ColourUnits.drawn(
                                        unit, shown(unit, Map.of(lead, colours.get(lead))));
                        smallest =
                                Math.min(
                                        smallest,
                                        ColourUnits.smallestDistance(
                                                unit,
                                                shown(unit, Map.of(follower, colour)),
                                                leadDrawn));
                    }
                }
            }
            return smallest;
        }

        // The test and the nudge

        /** Moves a layer, and its follower with it, until the two pass against each other layer. */
        private void part(VariantLayer layer) {
            LayerColour from = colours.get(layer);
            Set<VariantLayer> moving = moved(layer, from, from).keySet();
            List<List<Integer>> others = new ArrayList<>(sexes.size());
            for (List<Unit> units : sexes) {
                others.add(drawnWithout(units, moving));
            }
            LayerColour to =
                    ShadeNudge.nudge(
                            from,
                            colour -> distance(moved(layer, from, colour), others),
                            gates.minDifference(),
                            null);
            colours.putAll(moved(layer, from, to));
        }

        /** The colours that change when a layer does: its own, and that of its follower. */
        private Map<VariantLayer, LayerColour> moved(
                VariantLayer layer, LayerColour from, LayerColour to) {
            Map<VariantLayer, LayerColour> moved = new HashMap<>();
            moved.put(layer, to);
            leads.forEach((follower, lead) -> {
                if (lead.equals(layer)) {
                    moved.put(follower, movedWith(colours.get(follower), from, to));
                }
            });
            return moved;
        }

        /**
         * The unit test, in either sex, of layers that move together: they and the offset layers
         * that follow them, against every layer that stays and against each other.
         */
        private double distance(
                Map<VariantLayer, LayerColour> moving, List<List<Integer>> othersOfSexes) {
            double smallest = Double.POSITIVE_INFINITY;
            for (int sex = 0; sex < sexes.size(); sex++) {
                for (Unit unit : sexes.get(sex)) {
                    smallest =
                            Math.min(
                                    smallest,
                                    ColourUnits.smallestDistance(
                                            unit, shown(unit, moving), othersOfSexes.get(sex)));
                }
            }
            return smallest;
        }

        /** The drawn colours of one sex's coloured layers but the moving ones. */
        private List<Integer> drawnWithout(List<Unit> units, Set<VariantLayer> moving) {
            Map<VariantLayer, LayerColour> still = new HashMap<>(colours);
            still.keySet().removeAll(moving);
            List<Integer> drawn = new ArrayList<>();
            for (Unit unit : units) {
                drawn.addAll(ColourUnits.drawn(unit, shown(unit, still)));
            }
            return drawn;
        }

        /**
         * The colours of some layers, where they are in a unit, with those that their offset layers
         * take from them at the hatch. An offset layer that the player coloured takes none.
         */
        private Map<VariantLayer, LayerColour> shown(
                Unit unit, Map<VariantLayer, LayerColour> some) {
            Map<VariantLayer, LayerColour> shown = new HashMap<>();
            for (Palette.Layer layer : HatchColours.layersOf(unit)) {
                LayerColour colour = some.get(layer.key());
                if (colour == null) {
                    continue;
                }
                if (layer.offset().isPresent()) {
                    shown.put(layer.key(), colour);
                } else {
                    unit.put(layer, colour, shown);
                }
            }
            shown.keySet().removeIf(key -> !some.containsKey(key) && colours.containsKey(key));
            return shown;
        }
    }
}
