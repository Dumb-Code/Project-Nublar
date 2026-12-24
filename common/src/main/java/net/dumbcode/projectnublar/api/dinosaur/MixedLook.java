package net.dumbcode.projectnublar.api.dinosaur;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesLayers.Kind;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesLayers.Layer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import org.jetbrains.annotations.Nullable;

/**
 * The look of a young of two parents (D810, D249). A young of a Nublar and a Sorna Brachiosaurus
 * takes its base, its belly and its pattern each from one parent, so it shows a mix of both. Each
 * part has one roll:
 *
 * <ul>
 *   <li>the base, and with it the model: that of the parent whose base the young takes;
 *   <li>the belly;
 *   <li>the pattern: the pattern layers that are on, and their order, whole from one parent;
 *   <li>each layer that is a trait of its own ({@link Layer#trait}), such as the crest and the head
 *       quills of a Velociraptor;
 *   <li>the colour of each detail layer, such as the eyes. Its shape is that of the model.
 * </ul>
 *
 * <p>The sex of the young picks the rows. From a parent of the other sex it gets the rows that its
 * own sex has in the same skin sets. It takes a part of another set only when that set has files of
 * it for the model of the young ({@link LookRows#available}); else it has that part of the set of
 * its model. So a young never names a file that does not exist.
 *
 * <p>The horns are no part of it ({@link HornLook}). Pure but for the random.
 */
public final class MixedLook {
    /** How the names of the horn rows of a Triceratops start: they are detail rows too. */
    private static final String HORN_ROWS = "horn";

    private MixedLook() {
        throw new AssertionError("No MixedLook instances");
    }

    /**
     * Rolls the look of a young. Two parents of one look give that look. A named variant and every
     * other pick of a parent stay with the parent.
     *
     * @param rows the layers with a file for a model
     * @param sets the skin sets of the species, the base set first; at least one
     * @param mother the genome of one parent: its look, and its sex ({@link DinoData#gender})
     * @param father the genome of the other parent
     * @param sex the sex of the young
     * @param random the random source: one draw for each part, in the order of the class text
     * @return the look: the set of the model as the Variant pick, and the layer picks. There are no
     *     layer picks when the young has every part of one set, because it then is an animal of
     *     that set
     * @throws NullPointerException if an argument is null
     * @throws IndexOutOfBoundsException if there is no skin set
     */
    public static Phenotype ofParents(
            LookRows.Fitted rows,
            List<SkinSet> sets,
            DinoData mother,
            DinoData father,
            Gender sex,
            RandomSource random) {
        Objects.requireNonNull(sex, "sex");
        Objects.requireNonNull(random, "random");
        var table = new Table(rows, sets);
        Phenotype ofMother = mother.lookChoices().phenotype();
        Phenotype ofFather = father.lookChoices().phenotype();
        if (ofMother.modelVariant().equals(ofFather.modelVariant())
                && ofMother.layers().equals(ofFather.layers())
                && table.canDraw(ofMother, sex)) {
            return new Phenotype(ofMother.variant(), Optional.empty(), ofMother.layers());
        }
        return new Roll(table, Parent.of(mother, table), Parent.of(father, table), sex, random)
                .look();
    }

    private static boolean isBelly(Layer row) {
        return row.kind() == Kind.BELLY;
    }

    /** Whether a row is of the pattern that a young takes whole: a pattern row with no trait. */
    private static boolean isPattern(Layer row) {
        return row.kind() == Kind.PATTERN && row.trait() == null;
    }

    /** The layers of one part, in their order. A layer that no row names is in no part. */
    private static List<VariantLayer> layersOf(
            Predicate<Layer> part, List<VariantLayer> layers, Map<VariantLayer, Layer> rows) {
        return layers.stream()
                .filter(layer -> rows.containsKey(layer) && part.test(rows.get(layer)))
                .toList();
    }

    /**
     * The rows of one species.
     *
     * @param rows the layers with a file for a model
     * @param sets the skin sets, the base set first
     */
    private record Table(LookRows.Fitted rows, List<SkinSet> sets) {
        /** Every row that a sex has in some set, for its own model or for another one. */
        private Map<VariantLayer, Layer> all(Gender sex) {
            Map<VariantLayer, Layer> all = new LinkedHashMap<>();
            for (SkinSet set : this.sets) {
                for (SkinSet drawn : this.sets) {
                    for (Layer row : this.rows.rows(set, modelOf(drawn), sex)) {
                        all.putIfAbsent(new VariantLayer(set.id(), row.name()), row);
                    }
                }
            }
            return all;
        }

        /** The detail rows of a set: they are always those of its own model. */
        private List<Layer> details(String set, Gender sex) {
            SkinSet resolved = SkinSets.resolve(this.sets, set);
            return this.rows.rows(resolved, modelOf(resolved), sex).stream()
                    .filter(row -> row.kind() == Kind.DETAIL)
                    .toList();
        }

        /** The belly and the pattern layers of a whole set, from the bottom to the top. */
        private List<VariantLayer> wholeSet(String set, Gender sex) {
            return LookRows.defaultOrder(this.rows, this.sets, set, sex);
        }

        private List<VariantLayer> available(String modelSet, Gender sex) {
            return LookRows.available(this.rows, this.sets, modelSet, sex);
        }

        /** Whether an animal of a sex has the base and each other layer that a look names. */
        private boolean canDraw(Phenotype look, Gender sex) {
            LayerPicks picks = look.layers().orElse(null);
            if (picks == null) {
                return true;
            }
            String model = look.modelVariant();
            String base = picks.fixedLayers().getOrDefault(BaseSpecies.BASE_LAYER, model);
            List<VariantLayer> available = available(model, sex);
            return available.contains(new VariantLayer(base, BaseSpecies.BASE_LAYER))
                    && available.containsAll(picks.order());
        }

        /** The id of the set that an animal with this saved id draws. */
        private String resolved(String set) {
            return SkinSets.resolve(this.sets, set).id();
        }

        private static @Nullable Identifier modelOf(SkinSet set) {
            return set.model().map(SkinModel::files).orElse(null);
        }
    }

    /**
     * What a parent shows.
     *
     * @param sex the sex of the parent
     * @param model the set of its model
     * @param base the set of its base
     * @param order its belly and pattern layers, from the bottom to the top
     * @param fixedLayers the set of each detail colour that is not of the model's set
     * @param rows every row that the sex of the parent has
     */
    private record Parent(
            Gender sex,
            String model,
            String base,
            List<VariantLayer> order,
            Map<String, String> fixedLayers,
            Map<VariantLayer, Layer> rows) {
        private static Parent of(DinoData genome, Table table) {
            Phenotype look = genome.lookChoices().phenotype();
            LayerPicks picks = look.layers().orElse(null);
            Gender sex = genome.gender();
            String model = table.resolved(look.modelVariant());
            Map<String, String> fixed = picks == null ? Map.of() : picks.fixedLayers();
            String base = table.resolved(fixed.getOrDefault(BaseSpecies.BASE_LAYER, model));
            List<VariantLayer> order = picks == null ? table.wholeSet(model, sex) : picks.order();
            return new Parent(sex, model, base, order, fixed, table.all(sex));
        }

        /** The layers of a part that the parent shows, in its own order. */
        private List<VariantLayer> shown(Predicate<Layer> part) {
            return layersOf(part, this.order, this.rows);
        }

        /** Whether an animal of the parent's sex can show a part at all. */
        private boolean canShow(Predicate<Layer> part) {
            return this.rows.values().stream().anyMatch(part);
        }
    }

    /** One young. Not thread-safe; one per roll. */
    private static final class Roll {
        private final Table table;
        private final Parent mother;
        private final Parent father;
        private final Gender sex;
        private final RandomSource random;

        /** Every row that the sex of the young has. */
        private final Map<VariantLayer, Layer> rows;

        private Roll(Table table, Parent mother, Parent father, Gender sex, RandomSource random) {
            this.table = table;
            this.mother = mother;
            this.father = father;
            this.sex = sex;
            this.random = random;
            this.rows = table.all(sex);
        }

        private Phenotype look() {
            Parent body = either();
            String model = body.model();
            List<VariantLayer> available = this.table.available(model, this.sex);
            boolean fits =
                    available.contains(new VariantLayer(body.base(), BaseSpecies.BASE_LAYER));
            String base = fits ? body.base() : model;

            List<VariantLayer> belly =
                    fitting(passed(either(), MixedLook::isBelly), MixedLook::isBelly, model);
            List<VariantLayer> order =
                    fitting(passed(either(), MixedLook::isPattern), MixedLook::isPattern, model);
            for (String trait : traits()) {
                Predicate<Layer> isTrait = row -> trait.equals(row.trait());
                for (VariantLayer layer : fitting(passedTrait(either(), isTrait), isTrait, model)) {
                    order = withTrait(order, layer);
                }
            }
            order = withBelly(order, belly);

            Map<String, String> fixed = detailColours(model);
            fixed.put(BaseSpecies.BASE_LAYER, base);
            boolean isWholeSet =
                    order.equals(this.table.wholeSet(model, this.sex))
                            && fixed.values().stream().allMatch(model::equals);
            return new Phenotype(
                    Optional.of(model),
                    Optional.empty(),
                    isWholeSet ? Optional.empty() : Optional.of(new LayerPicks(fixed, order)));
        }

        private Parent either() {
            return this.random.nextBoolean() ? this.mother : this.father;
        }

        // What a parent passes on

        /**
         * The belly or the pattern that a parent passes on. A parent of the young's sex gives what
         * it shows. One of the other sex gives the rows that the young's sex has in the sets that
         * the parent shows, but none that both sexes have and that the parent has off.
         */
        private List<VariantLayer> passed(Parent parent, Predicate<Layer> part) {
            List<VariantLayer> shown = parent.shown(part);
            if (parent.sex() == this.sex) {
                return shown;
            }
            Set<String> sets = new LinkedHashSet<>();
            shown.forEach(layer -> sets.add(layer.variant()));
            // The sex of the parent has no such row in its set, so the parent has none off.
            if (shown.isEmpty() && wholePart(part, parent.base(), parent.sex()).isEmpty()) {
                sets.add(parent.base());
            }

            Map<String, VariantLayer> passed = new LinkedHashMap<>();
            for (String set : sets) {
                List<VariantLayer> ofParentsSex = wholePart(part, set, parent.sex());
                for (VariantLayer layer : wholePart(part, set, this.sex)) {
                    if (shown.contains(layer) || !ofParentsSex.contains(layer)) {
                        passed.putIfAbsent(layer.layer(), layer);
                    }
                }
            }
            return List.copyOf(passed.values());
        }

        /**
         * The layer of a trait that a parent passes on; empty for none, such as a male with no head
         * quills. A mother has no quills: she passes on those that a male of her base set has.
         */
        private List<VariantLayer> passedTrait(Parent parent, Predicate<Layer> isTrait) {
            List<VariantLayer> shown =
                    parent.canShow(isTrait)
                            ? parent.shown(isTrait)
                            : wholePart(isTrait, parent.base(), this.sex);
            if (!shown.isEmpty()) {
                return shown;
            }
            // A trait with a row for other models only is painted in the body, as the crest is.
            List<VariantLayer> own = this.table.wholeSet(parent.model(), this.sex);
            return this.rows.entrySet().stream()
                    .filter(row -> row.getKey().variant().equals(parent.model()))
                    .filter(row -> isTrait.test(row.getValue()) && !own.contains(row.getKey()))
                    .map(Map.Entry::getKey)
                    .toList();
        }

        /** The names of the traits that the sex of the young has, in the order of the rows. */
        private Set<String> traits() {
            Set<String> traits = new LinkedHashSet<>();
            for (Layer row : this.rows.values()) {
                if (row.trait() != null) {
                    traits.add(row.trait());
                }
            }
            return traits;
        }

        /**
         * A part as the young can draw it: as the parent passes it on when each of its layers has a
         * file for the model of the young, else that part of the set of the model.
         */
        private List<VariantLayer> fitting(
                List<VariantLayer> passed, Predicate<Layer> part, String model) {
            return this.table.available(model, this.sex).containsAll(passed)
                    ? passed
                    : wholePart(part, model, this.sex);
        }

        /** A part of a whole set, as an animal of a sex has it. */
        private List<VariantLayer> wholePart(Predicate<Layer> part, String set, Gender ofSex) {
            return layersOf(part, this.table.wholeSet(set, ofSex), this.table.all(ofSex));
        }

        /**
         * The set of the colour of each detail layer of the model. It is another set only when that
         * set has the layer for the sex of the young.
         */
        private Map<String, String> detailColours(String model) {
            Map<String, String> colours = new HashMap<>();
            for (Layer row : this.table.details(model, this.sex)) {
                if (row.name().startsWith(HORN_ROWS)) {
                    continue;
                }
                Parent parent = either();
                String set = parent.fixedLayers().getOrDefault(row.name(), parent.model());
                Layer named = this.rows.get(new VariantLayer(set, row.name()));
                boolean hasLayer = named != null && named.kind() == Kind.DETAIL;
                colours.put(row.name(), hasLayer ? set : model);
            }
            return colours;
        }

        // The order

        /**
         * Puts the layer of a trait over the pattern layers that its own set has under it. With no
         * layer of that set in the order it lies on top, as a crest for another model always does.
         */
        private List<VariantLayer> withTrait(List<VariantLayer> order, VariantLayer trait) {
            List<VariantLayer> own = this.table.wholeSet(trait.variant(), this.sex);
            int place = own.indexOf(trait);
            if (place < 0 || Collections.disjoint(own, order)) {
                return LookRows.withPick(order, trait);
            }
            int at = 0;
            for (VariantLayer under : own.subList(0, place)) {
                at = Math.max(at, order.indexOf(under) + 1);
            }
            List<VariantLayer> next = new ArrayList<>(order);
            next.add(at, trait);
            return next;
        }

        /**
         * Puts the belly between the layers that their own set has under its belly and the others.
         * Each of the two groups keeps its order.
         */
        private List<VariantLayer> withBelly(List<VariantLayer> order, List<VariantLayer> belly) {
            if (belly.isEmpty()) {
                return order;
            }
            List<VariantLayer> next = new ArrayList<>();
            List<VariantLayer> over = new ArrayList<>();
            for (VariantLayer layer : order) {
                (isUnderItsBelly(layer) ? next : over).add(layer);
            }
            next.addAll(belly);
            for (VariantLayer layer : over) {
                next = LookRows.withPick(next, layer);
            }
            return next;
        }

        private boolean isUnderItsBelly(VariantLayer layer) {
            List<VariantLayer> own = this.table.wholeSet(layer.variant(), this.sex);
            int place = own.indexOf(layer);
            return place >= 0
                    && own.subList(place, own.size()).stream()
                            .anyMatch(over -> isBelly(this.rows.get(over)));
        }
    }
}
