package net.dumbcode.projectnublar.api.dinosaur;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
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
     * Returns an order with one more layer on top. When the order has a layer of the same name, the
     * new one takes its place instead: an animal has one belly and one crest.
     *
     * @param order the layers that are on, each name once; not changed
     * @param pick the new layer
     * @return the new order; unmodifiable
     * @throws NullPointerException if an argument is null
     */
    public static List<VariantLayer> withPick(List<VariantLayer> order, VariantLayer pick) {
        Objects.requireNonNull(pick, "pick");
        List<VariantLayer> next = new ArrayList<>(order);
        for (int i = 0; i < next.size(); i++) {
            if (next.get(i).layer().equals(pick.layer())) {
                next.set(i, pick);
                return List.copyOf(next);
            }
        }
        next.add(pick);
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
