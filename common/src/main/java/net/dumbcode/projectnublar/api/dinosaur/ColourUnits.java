package net.dumbcode.projectnublar.api.dinosaur;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData.ColourFamily;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData.ColourLink;
import org.jetbrains.annotations.Nullable;

/**
 * The colour layers of one animal as units: the layers that get their colours together, so that a
 * rule tests and moves them together (D796). A unit is a layer with palettes, its link follower and
 * the offset layers of the two. A follower and an offset layer are never a unit alone.
 *
 * <p>An animal of a mixed look draws layers of more than one skin set (D810, D811). Its units hold
 * all of them, each with the palettes of its own set.
 *
 * <p>The load check ({@link ColourSolve}), the hatch roll, an edit and the "Too close" note all
 * take their units from this class and their distances from {@link #smallestDistance}, so they
 * agree.
 *
 * <p>Pure functions of their arguments; no state.
 */
public final class ColourUnits {
    /** The lead of the family of a species that lists none and has no base layer (D925). */
    private static final String BODY_LAYER = "body";

    private ColourUnits() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns the units of every layer that the species file lists for one variant and sex, in roll
     * order ({@link #of(SpeciesData.Look, Collection, Gender)}). A whole animal can draw fewer: the
     * file also lists a layer that only another model draws, such as a raptor's second crest.
     *
     * @param look the species' look; it breaks no rule of {@link SpeciesValidation}
     * @param variant the variant id; {@link VariantLayer#OWN_SET} for the animal's own set
     * @param sex the animal's sex
     * @return the units, unmodifiable; empty for a variant with no palettes
     * @throws NullPointerException if an argument is null
     */
    public static List<Unit> of(SpeciesData.Look look, String variant, Gender sex) {
        Objects.requireNonNull(variant, "variant");
        Set<VariantLayer> listed = new HashSet<>();
        for (Palette.Layer layer : look.palettes()) {
            if (layer.key().variant().equals(variant)) {
                listed.add(layer.key());
            }
        }
        return of(look, listed, sex);
    }

    /**
     * Returns the units of the layers that an animal draws, whatever their skin sets, in roll
     * order: the family leads, the family members, the link leads in no family, then the other
     * layers; each group in the order of the species file. A layer that follows another one so
     * comes after it.
     *
     * <p>The families are the listed ones. Only a species that lists none has the family of D925:
     * its lead is the layer {@code base}, else {@code body}, and its members are all other units.
     *
     * <p>A family, a link and an offset hold by the names of the layers, so in a mixed look the
     * belly of one set follows the base of another. They hold only where the animal draws the lead:
     * without it, a member or a follower is a layer like any other, and an offset layer is in no
     * unit and keeps the artist's colour.
     *
     * <p>Two sets can have a layer of one name, such as the stripes of both raptors (D811). The
     * first in the file is the one that a link or an offset means. Each other one is a unit of its
     * own at the end of its group, and a member of the family of that name.
     *
     * @param look the species' look; it breaks no rule of {@link SpeciesValidation}
     * @param drawn the layers that the animal draws; one that the file does not list has no colour
     *     and is in no unit
     * @param sex the animal's sex
     * @return the units, unmodifiable
     * @throws NullPointerException if an argument is null
     */
    public static List<Unit> of(SpeciesData.Look look, Collection<VariantLayer> drawn, Gender sex) {
        Objects.requireNonNull(drawn, "drawn");
        Objects.requireNonNull(sex, "sex");
        Map<String, Palette.Layer> leads = new LinkedHashMap<>();
        List<Palette.Layer> twins = new ArrayList<>();
        List<Palette.Layer> offsets = new ArrayList<>();
        for (Palette.Layer layer : look.palettes()) {
            if (!drawn.contains(layer.key()) || !layer.isFor(sex)) {
                continue;
            }
            if (!layer.palettes().isEmpty()) {
                if (leads.putIfAbsent(layer.key().layer(), layer) != null) {
                    twins.add(layer);
                }
            } else if (layer.offset().isPresent()) {
                offsets.add(layer);
            }
        }
        Map<String, Palette.Layer> followers = takeFollowers(look.colourLinks(), leads);
        List<ColourFamily> families = familiesOf(look.colourFamilies(), leads);

        List<Unit> units = new ArrayList<>(leads.size());
        for (Map.Entry<String, Palette.Layer> lead : leads.entrySet()) {
            String name = lead.getKey();
            Palette.Layer follower = followers.get(name);
            ColourFamily family = familyOf(name, families);
            units.add(
                    new Unit(
                            lead.getValue(),
                            follower,
                            offsetsOf(name, follower, offsets),
                            family,
                            family != null && family.lead().equals(name),
                            look));
        }
        for (Palette.Layer twin : twins) {
            ColourFamily family = familyOf(twin.key().layer(), families);
            units.add(new Unit(twin, null, List.of(), family, false, look));
        }
        // The sort is stable, so each group keeps the order of the file, with its twins last.
        units.sort(Comparator.comparingInt(ColourUnits::rollGroup));
        return List.copyOf(units);
    }

    /**
     * Returns the units of the layers that an animal with some picks draws, in roll order. With
     * layer picks these are the base that they name and the layers of their order. With none they
     * are the own rows of the skin set, so never a crest that was fitted to another model.
     *
     * @param look the species' look; it breaks no rule of {@link SpeciesValidation}
     * @param sets the skin sets of the species, the base set first; empty when they are not known
     * @param rows the layers with a file for a model; null when they are not known. With no sets or
     *     no rows a whole animal draws every layer that the file lists for its set
     * @param phenotype the picks of the animal; an id that is no skin set counts as the base set
     * @param sex the animal's sex
     * @return the units, unmodifiable
     */
    static List<Unit> ofAnimal(
            SpeciesData.Look look,
            List<SkinSet> sets,
            LookRows.@Nullable Fitted rows,
            Phenotype phenotype,
            Gender sex) {
        String model = resolved(sets, phenotype.modelVariant());
        LayerPicks picks = phenotype.layers().orElse(null);
        if (picks == null && (sets.isEmpty() || rows == null)) {
            return of(look, model, sex);
        }
        String base =
                picks == null
                        ? model
                        : picks.fixedLayers().getOrDefault(BaseSpecies.BASE_LAYER, model);
        Set<VariantLayer> drawn = new HashSet<>();
        drawn.add(new VariantLayer(resolved(sets, base), BaseSpecies.BASE_LAYER));
        drawn.addAll(picks == null ? LookRows.defaultOrder(rows, sets, model, sex) : picks.order());
        return of(look, drawn, sex);
    }

    private static String resolved(List<SkinSet> sets, String variant) {
        return sets.isEmpty() ? variant : SkinSets.resolve(sets, variant).id();
    }

    /**
     * Returns how close a unit comes to the other layers, as the player sees them: the smallest
     * {@link ColourDistance#deltaE00} between the drawn colours ({@link LayerTint#drawn}) of each
     * layer of the unit and each other layer, and between the unit's own layers.
     *
     * @param unit the unit
     * @param colours the colour of each layer of the unit; a layer with no entry is not tested, and
     *     an entry of another layer is not read
     * @param othersDrawn the drawn colours of the layers outside the unit, {@code 0xRRGGBB}
     * @return the distance; {@link Double#POSITIVE_INFINITY} when there is no pair to test
     */
    public static double smallestDistance(
            Unit unit, Map<VariantLayer, LayerColour> colours, Collection<Integer> othersDrawn) {
        List<Integer> own = drawn(unit, colours);
        double smallest = Double.POSITIVE_INFINITY;
        for (int i = 0; i < own.size(); i++) {
            for (int other : othersDrawn) {
                smallest = Math.min(smallest, ColourDistance.deltaE00(own.get(i), other));
            }
            for (int other : own.subList(i + 1, own.size())) {
                smallest = Math.min(smallest, ColourDistance.deltaE00(own.get(i), other));
            }
        }
        return smallest;
    }

    /**
     * The drawn colours of a unit, for {@link #smallestDistance} of the units after it.
     *
     * @param unit the unit
     * @param colours the colour of each layer of the unit; a layer with no entry gives none
     * @return the colours, {@code 0xRRGGBB}: the lead's, the follower's, then the offset layers'
     */
    static List<Integer> drawn(Unit unit, Map<VariantLayer, LayerColour> colours) {
        List<Integer> drawn = new ArrayList<>();
        addDrawn(unit.lead(), null, colours, drawn);
        if (unit.follower() != null) {
            addDrawn(unit.follower(), null, colours, drawn);
        }
        for (Palette.Layer offset : unit.offsets()) {
            addDrawn(offset, unit.sourceOf(offset), colours, drawn);
        }
        return drawn;
    }

    private static void addDrawn(
            Palette.Layer layer,
            Palette.@Nullable Layer source,
            Map<VariantLayer, LayerColour> colours,
            List<Integer> drawn) {
        LayerColour colour = colours.get(layer.key());
        if (colour != null) {
            drawn.add(LayerTint.drawn(colour, layer, source));
        }
    }

    /**
     * Takes the link followers out of {@code leads}.
     *
     * @return each follower by the name of its lead
     */
    private static Map<String, Palette.Layer> takeFollowers(
            List<ColourLink> links, Map<String, Palette.Layer> leads) {
        Map<String, Palette.Layer> followers = new HashMap<>();
        for (ColourLink link : links) {
            if (leads.containsKey(link.lead()) && leads.containsKey(link.follower())) {
                followers.put(link.lead(), leads.remove(link.follower()));
            }
        }
        return followers;
    }

    /** The families whose lead is a unit: the listed ones, else the one of D925. */
    private static List<ColourFamily> familiesOf(
            List<ColourFamily> listed, Map<String, Palette.Layer> leads) {
        if (!listed.isEmpty()) {
            return listed.stream().filter(family -> leads.containsKey(family.lead())).toList();
        }
        String lead =
                leads.containsKey(BaseSpecies.BASE_LAYER) ? BaseSpecies.BASE_LAYER : BODY_LAYER;
        List<String> members = leads.keySet().stream().filter(name -> !name.equals(lead)).toList();
        if (!leads.containsKey(lead) || members.isEmpty()) {
            return List.of();
        }
        return List.of(new ColourFamily(lead, members, Optional.empty(), Optional.empty()));
    }

    private static @Nullable ColourFamily familyOf(String layer, List<ColourFamily> families) {
        for (ColourFamily family : families) {
            if (family.lead().equals(layer) || family.members().contains(layer)) {
                return family;
            }
        }
        return null;
    }

    /** The offset layers that follow a unit's lead or its follower, in the order of the file. */
    private static List<Palette.Layer> offsetsOf(
            String lead, Palette.@Nullable Layer follower, List<Palette.Layer> offsets) {
        List<Palette.Layer> riding = new ArrayList<>();
        for (Palette.Layer layer : offsets) {
            String source = layer.offset().orElseThrow().from();
            if (source.equals(lead) || follower != null && source.equals(follower.key().layer())) {
                riding.add(layer);
            }
        }
        return riding;
    }

    /** The place of a unit's group in the roll order. */
    private static int rollGroup(Unit unit) {
        if (unit.familyLead()) {
            return 0;
        }
        if (unit.family() != null) {
            return 1;
        }
        return unit.follower() != null ? 2 : 3;
    }

    /**
     * The layers that get their colours together. Immutable.
     *
     * @param lead the layer with palettes that the others follow
     * @param follower the layer that a link makes follow the lead; null for none
     * @param offsets the offset layers of the lead and of the follower
     * @param family the family of the lead layer, as its lead or a member; null for none
     * @param familyLead whether the lead layer leads {@code family}
     * @param look the look of the species that the unit is of: the facts of a species ({@link
     *     BaseSpecies#colourUnits()}) hold the units of whole sets, and the units of a mixed look
     *     are made from it
     */
    public record Unit(
            Palette.Layer lead,
            Palette.@Nullable Layer follower,
            List<Palette.Layer> offsets,
            @Nullable ColourFamily family,
            boolean familyLead,
            SpeciesData.Look look) {
        /**
         * Checks the lead and the look and copies the offset layers.
         *
         * @throws NullPointerException if the lead, the list, an offset layer or the look is null
         */
        public Unit {
            Objects.requireNonNull(lead, "lead");
            offsets = List.copyOf(offsets);
            Objects.requireNonNull(look, "look");
        }

        /** The layer of this unit that one of its offset layers follows, by its name. */
        Palette.Layer sourceOf(Palette.Layer offsetLayer) {
            String source = offsetLayer.offset().orElseThrow().from();
            return follower != null && follower.key().layer().equals(source) ? follower : lead;
        }

        /**
         * Puts the colour of the lead or the follower into a map, with the colours that its offset
         * layers take from it.
         *
         * @param layer {@link #lead()} or {@link #follower()}
         * @param colour the layer's colour
         * @param colours the map of the unit's colours; it changes
         */
        void put(Palette.Layer layer, LayerColour colour, Map<VariantLayer, LayerColour> colours) {
            colours.put(layer.key(), colour);
            for (Palette.Layer offset : offsets) {
                if (sourceOf(offset).key().equals(layer.key())) {
                    colours.put(offset.key(), offset.offset().orElseThrow().apply(colour));
                }
            }
        }
    }
}
