package net.dumbcode.projectnublar.api.dinosaur;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

/**
 * The layers that a look can have: which layers of which skin sets have a file for the model that
 * the animal draws. The Edit page offers these layers, the server refuses each other one, and a
 * young of two parents takes its layers from them, so no animal names a file that does not exist.
 *
 * <p>The model of a look is that of the set of its Variant pick. On its own model a set has its own
 * layers; on the model of another set only the layers that were fitted to it. A detail layer, such
 * as the eyes, is never in an answer: an animal always draws the detail files of its own model.
 *
 * <p>Pure functions of their arguments. An empty list of sets gives an empty answer.
 */
public final class LookRows {
    private static final String BELLY = "belly";

    private LookRows() {
        throw new AssertionError("No LookRows instances");
    }

    /**
     * Returns every layer that a look on the model of a skin set can have, set by set: the base,
     * the belly and the pattern layers, each set's own in drawing order. The base of a set is in
     * the answer for its own model also when its rows name none, because every set has a base file.
     *
     * @param rows the layers with a file for a model
     * @param sets the skin sets of the species, the base set first
     * @param modelSet the id of the set whose model the animal draws; an unknown one counts as the
     *     base set
     * @param sex the sex of the animal
     * @return the layers, each once; unmodifiable
     * @throws NullPointerException if an argument is null
     */
    public static List<VariantLayer> available(
            Fitted rows, List<SkinSet> sets, String modelSet, Gender sex) {
        Objects.requireNonNull(sex, "sex");
        if (sets.isEmpty()) {
            return List.of();
        }
        Identifier model = modelOf(SkinSets.resolve(sets, modelSet));
        Set<VariantLayer> available = new LinkedHashSet<>();
        for (SkinSet set : sets) {
            if (Objects.equals(modelOf(set), model)) {
                available.add(new VariantLayer(set.id(), BaseSpecies.BASE_LAYER));
            }
            for (SpeciesLayers.Layer row : inDrawingOrder(rows.rows(set, model, sex))) {
                if (row.kind() != SpeciesLayers.Kind.DETAIL) {
                    available.add(new VariantLayer(set.id(), row.name()));
                }
            }
        }
        return List.copyOf(available);
    }

    /**
     * Returns the belly and the pattern layers of a whole skin set on its own model, in the order
     * in which the artist stacked them: what an animal with no layer picks draws over its base. A
     * layer that the set has only for another model is not in it, so a raptor has one crest.
     *
     * @param rows the layers with a file for a model
     * @param sets the skin sets of the species, the base set first
     * @param modelSet the id of the set; an unknown one counts as the base set
     * @param sex the sex of the animal
     * @return the layers; unmodifiable
     * @throws NullPointerException if an argument is null
     */
    public static List<VariantLayer> defaultOrder(
            Fitted rows, List<SkinSet> sets, String modelSet, Gender sex) {
        Objects.requireNonNull(sex, "sex");
        if (sets.isEmpty()) {
            return List.of();
        }
        SkinSet set = SkinSets.resolve(sets, modelSet);
        List<VariantLayer> order = new ArrayList<>();
        for (SpeciesLayers.Layer row : inDrawingOrder(rows.rows(set, modelOf(set), sex))) {
            if (row.kind() == SpeciesLayers.Kind.BELLY
                    || row.kind() == SpeciesLayers.Kind.PATTERN) {
                order.add(new VariantLayer(set.id(), row.name()));
            }
        }
        return List.copyOf(order);
    }

    /**
     * Returns true when a layer is the belly of its skin set, whatever the artist called it: the
     * one of the male JW Gallimimus is {@code white}. An animal has one belly at most.
     *
     * @param species the facts of the species; facts with no rows know a belly by its name
     * @param layer the layer, with the id of its set
     * @throws NullPointerException if an argument is null
     */
    public static boolean isBelly(BaseSpecies species, VariantLayer layer) {
        Objects.requireNonNull(layer, "layer");
        Fitted rows = species.rows();
        if (rows == null) {
            return BELLY.equals(layer.layer());
        }
        for (SkinSet set : species.sets()) {
            if (set.id().equals(layer.variant())) {
                Identifier model = modelOf(set);
                return Stream.of(Gender.values())
                        .anyMatch(sex -> hasBelly(rows.rows(set, model, sex), layer.layer()));
            }
        }
        return false;
    }

    private static boolean hasBelly(List<SpeciesLayers.Layer> rows, String name) {
        return rows.stream()
                .anyMatch(row -> row.kind() == SpeciesLayers.Kind.BELLY && row.name().equals(name));
    }

    /**
     * Returns the name of the part of the body that a layer is, of which an animal has one at most:
     * its belly, its crest or its head quills. Two layers of one part shut each other out, whatever
     * their skin sets. Any number of the other layers can be on together (D811).
     *
     * @param species the facts of the species; facts with no rows know only a belly
     * @param layer the layer, with the id of its set
     * @return the name of the part, or null for a pattern layer
     * @throws NullPointerException if an argument is null
     */
    public static @Nullable String partOf(BaseSpecies species, VariantLayer layer) {
        Fitted rows = species.rows();
        if (rows == null) {
            return isBelly(species, layer) ? BELLY : null;
        }
        // A crest can have a row for the models of the other sets alone.
        return species.sets().stream()
                .filter(set -> set.id().equals(layer.variant()))
                .flatMap(set -> rowsOnEveryModel(rows, set, species.sets()))
                .filter(row -> row.name().equals(layer.layer()) && partOf(row) != null)
                .map(LookRows::partOf)
                .findFirst()
                .orElse(null);
    }

    /**
     * Returns the name of the part of the body that the layer of a row is, as {@link
     * #partOf(BaseSpecies, VariantLayer)}, or null for none.
     */
    static @Nullable String partOf(SpeciesLayers.Layer row) {
        return row.kind() == SpeciesLayers.Kind.BELLY ? BELLY : row.trait();
    }

    private static Stream<SpeciesLayers.Layer> rowsOnEveryModel(
            Fitted rows, SkinSet set, List<SkinSet> sets) {
        return sets.stream()
                .flatMap(drawn ->
                        Stream.of(Gender.values())
                                .flatMap(sex -> rows.rows(set, modelOf(drawn), sex).stream()));
    }

    /**
     * Returns an order with one more layer on top. When the order has a layer of the same part of
     * the body ({@link #partOf}), the new one takes its place instead, such as the crest of another
     * set. A pattern takes the place of none, also not of one with its name.
     *
     * @param species the facts of the species
     * @param order the layers that are on; not changed
     * @param pick the new layer
     * @return the new order; unmodifiable
     * @throws NullPointerException if an argument is null
     */
    public static List<VariantLayer> withPick(
            BaseSpecies species, List<VariantLayer> order, VariantLayer pick) {
        String part = partOf(species, pick);
        if (part != null) {
            for (int i = 0; i < order.size(); i++) {
                if (part.equals(partOf(species, order.get(i)))) {
                    List<VariantLayer> next = new ArrayList<>(order);
                    next.set(i, pick);
                    return List.copyOf(next);
                }
            }
        }
        return withPick(order, pick);
    }

    /**
     * Returns an order with one more layer on top, for a caller that knows that the order has no
     * layer of the same part of the body.
     *
     * @param order the layers that are on; not changed
     * @param pick the new layer; one that is in the order keeps its place
     * @return the new order; unmodifiable
     * @throws NullPointerException if an argument is null
     */
    static List<VariantLayer> withPick(List<VariantLayer> order, VariantLayer pick) {
        Objects.requireNonNull(pick, "pick");
        List<VariantLayer> next = new ArrayList<>(order);
        if (!next.contains(pick)) {
            next.add(pick);
        }
        return List.copyOf(next);
    }

    /** The files of the model that a set has for itself; null for the model of the species. */
    private static @Nullable Identifier modelOf(SkinSet set) {
        return set.model().map(SkinModel::files).orElse(null);
    }

    /**
     * Returns the rows of a skin set from the bottom to the top: in list order, but a row that
     * names another one lies directly under it. A row under one that the list does not have keeps
     * its place.
     *
     * @param rows the rows of the set for one model and sex
     * @return the same rows, a new list
     */
    public static List<SpeciesLayers.Layer> inDrawingOrder(List<SpeciesLayers.Layer> rows) {
        List<SpeciesLayers.Layer> drawn = new ArrayList<>(rows.size());
        for (SpeciesLayers.Layer row : rows) {
            if (rows.stream().noneMatch(other -> other.name().equals(row.below()))) {
                addWithRowsUnder(row, rows, drawn);
            }
        }
        return drawn;
    }

    private static void addWithRowsUnder(
            SpeciesLayers.Layer row,
            List<SpeciesLayers.Layer> rows,
            List<SpeciesLayers.Layer> drawn) {
        for (SpeciesLayers.Layer other : rows) {
            if (row.name().equals(other.below())) {
                addWithRowsUnder(other, rows, drawn);
            }
        }
        drawn.add(row);
    }

    /**
     * The layers of a skin set that have a file for a model, its own rows for its own model. The
     * game asks the layer table ({@link SpeciesLayers.OfSpecies}); a test gives rows of its own.
     */
    @FunctionalInterface
    public interface Fitted {
        /**
         * Returns the rows of a set for a model, in list order.
         *
         * @param set the skin set
         * @param model the files of the model; null for the model of the species
         * @param sex the sex
         * @return the rows; empty when no layer of the set was fitted to the model
         */
        List<SpeciesLayers.Layer> rows(SkinSet set, @Nullable Identifier model, Gender sex);
    }
}
