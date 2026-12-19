// Data table: no file length reminder.
package net.dumbcode.projectnublar.api.dinosaur;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.dumbcode.projectnublar.Constants;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

/**
 * The texture layers of each species of the mod, by variant and sex, in list order: the one table
 * of the client's renderer, which makes its lists from it ({@code DinoLayerLists}), and of the
 * server's edit check ({@link BaseSpecies#detailLayers()}). The texture of a layer is {@code
 * textures/entity/<species>/<male|female>/<name>.png}, so the names are frozen texture-path
 * contracts. The base pass draws {@code base.png} of the sex under every layer.
 *
 * <p>A layer is drawn at its place in the list, or directly below the layer that it names. Its
 * colour comes by its name (D587), never by its place. Every row is of the own set ({@link
 * VariantLayer#OWN_SET}): another variant has no rows until F2.2 brings its skin set. A row of one
 * sex is in the list of that sex only. Immutable.
 */
public final class SpeciesLayers {
    /** The colour index of a detail layer: the layer keeps the artist's colour. */
    public static final int FIXED = -1;

    private static final String BELLY = "belly";

    /**
     * The twelve Triceratops horn layers of both sexes, one per horn set and horn colour: the art's
     * Brown ({@code horn<N>}), Grey ({@code horn<N>_grey}) and Black ({@code horn<N>_black}) v1
     * textures. Each paints one horn set, plus the nose horn, beak and frill spikes that every set
     * shares. Each animal draws one of them (D571, D921).
     */
    private static final List<Row> TRICERATOPS_HORNS =
            List.of(
                    both("horn1", FIXED),
                    both("horn1_grey", FIXED),
                    both("horn1_black", FIXED),
                    both("horn2", FIXED),
                    both("horn2_grey", FIXED),
                    both("horn2_black", FIXED),
                    both("horn3", FIXED),
                    both("horn3_grey", FIXED),
                    both("horn3_black", FIXED),
                    both("horn4", FIXED),
                    both("horn4_grey", FIXED),
                    both("horn4_black", FIXED));

    /** The rows of the own set of each species, by the path of its id, in list order. */
    private static final Map<String, List<Row>> OWN_SET_ROWS =
            Map.of(
                    "tyrannosaurus_rex",
                    List.of(
                            both("base", 0),
                            both(BELLY, 2),
                            both("back", 1),
                            both("pattern", 3),
                            both("mouth", FIXED),
                            both("teeth", FIXED),
                            both("eyes", FIXED),
                            both("nostrils", FIXED),
                            both("claws", FIXED),
                            // The art stacks the feet under the mouth, the yellow under the back.
                            male("feet", 3, "mouth"),
                            male("yellow", 2, "back")),
                    // Cut from the painted skin in base.png, so no texel is in two layers.
                    "velociraptor",
                    List.of(
                            both("base", 0),
                            both(BELLY, 2),
                            female("back", 1),
                            male("yellow", 2), // as the male Tyrannosaurus yellow
                            both("stripes", 3),
                            both("head", 3), // the dark face mask, as the Triceratops head
                            both("feet", 3), // as the male Tyrannosaurus feet
                            both("claws", FIXED),
                            both("mouth", FIXED),
                            both("nostrils", FIXED),
                            both("eyes", FIXED)),
                    "dilophosaurus",
                    List.of(
                            both("back", 1),
                            both(BELLY, 2),
                            both("pattern", 3),
                            both("red", 3),
                            // The art has the red on top.
                            both("whiteoutline", 3, "red"),
                            both("mouth", FIXED),
                            both("nostrils", FIXED),
                            both("teeth", FIXED),
                            both("eyes", FIXED),
                            both("frills", FIXED),
                            both("frillsgreen", FIXED),
                            both("frillswhite", FIXED),
                            both("frillsred", FIXED),
                            both("claws", FIXED)),
                    // The art team's Nublar skins: the female set, then the male set, in the art
                    // set's order, then the horns. A colour index follows the layer with the same
                    // role in another species.
                    "triceratops",
                    withTriceratopsHorns(
                            female(BELLY, 2),
                            female("osteoderms", 1), // as back (proposed)
                            female("toes", FIXED),
                            female("mouth", FIXED),
                            female("nostrils", FIXED),
                            female("eyes", FIXED),
                            female("eyelids", FIXED),
                            male("midtone", 1), // as back (proposed)
                            male("darkercolor", 1), // as Gallimimus body-darkness (proposed)
                            male("pattern", 3), // as Tyrannosaurus and Dilophosaurus pattern
                            male("head", 3), // markings, as pattern (proposed)
                            male("brown", 2), // as Gallimimus brown
                            male("spots", 3), // markings, as pattern (proposed)
                            male("toes", FIXED),
                            male("mouth", FIXED),
                            male("eyesockets", 1), // dark shade, as back (proposed)
                            male("nostrils", FIXED),
                            male("eyes", FIXED),
                            male("eyelids", FIXED)),
                    "brachiosaurus",
                    List.of(
                            both("back", 1),
                            // The art has the back on top.
                            both(BELLY, 2, "back"),
                            // The JW male skin's blue on the male crest and neck: markings, as
                            // Tyrannosaurus and Dilophosaurus pattern.
                            male("blue", 3),
                            both("eyes", FIXED),
                            both("mouth", FIXED),
                            both("nostrils", FIXED),
                            both("toes", FIXED)),
                    // The male has its own art. Each male colour layer mirrors the female layer
                    // with the same role.
                    "gallimimus",
                    List.of(
                            female("body-darkness", 1),
                            female("peach", 2),
                            female("tail-darkness", 1),
                            female("brown", 2),
                            female("body-stripes", 3),
                            female(BELLY, 2),
                            female("tail-stripes", 2),
                            female("claws", FIXED),
                            female("mouth", FIXED),
                            female("nostrils", FIXED),
                            female("eyes", FIXED),
                            female("eyelids", FIXED),
                            male("speckle", 1), // as female body-darkness (proposed)
                            male("green", 2), // as female peach (proposed)
                            male(BELLY, 2),
                            // The art has the belly on top of the next three.
                            male("tail", 1, BELLY), // as female tail-darkness (proposed)
                            male("pattern", 2, BELLY), // as female brown (proposed)
                            male("body-stripes", 3, BELLY),
                            male("mouth", FIXED),
                            male("claws", FIXED),
                            male("nostrils", FIXED),
                            male("eyes", FIXED),
                            male("eyelids", FIXED)));

    /** The lists of the own set: by species id, then by sex. */
    private static final Map<Identifier, Map<Gender, List<Layer>>> OWN_SET_LISTS =
            listsOf(OWN_SET_ROWS);

    private SpeciesLayers() {
        throw new AssertionError("No SpeciesLayers instances");
    }

    /**
     * Returns the layers of one variant of a species for one sex, in list order.
     *
     * @param species the species' entity type id
     * @param variant the variant id; {@link VariantLayer#OWN_SET} for the animal's own set
     * @param sex the sex
     * @return the layers, unmodifiable; empty for an unknown species or variant
     * @throws NullPointerException if an argument is null
     */
    public static List<Layer> of(Identifier species, String variant, Gender sex) {
        Objects.requireNonNull(species, "species");
        Objects.requireNonNull(variant, "variant");
        Objects.requireNonNull(sex, "sex");
        Map<Gender, List<Layer>> lists = OWN_SET_LISTS.get(species);
        if (lists == null || !VariantLayer.OWN_SET.equals(variant)) {
            return List.of();
        }
        return lists.get(sex);
    }

    /**
     * Returns true when {@code layer} is a detail layer ({@link Kind#DETAIL}) of the variant of a
     * species for the sex.
     *
     * @param species the species' entity type id
     * @param variant the variant id
     * @param sex the sex
     * @param layer the layer name
     * @throws NullPointerException if an argument is null
     */
    public static boolean isDetail(Identifier species, String variant, Gender sex, String layer) {
        Objects.requireNonNull(layer, "layer");
        for (Layer row : of(species, variant, sex)) {
            if (row.kind() == Kind.DETAIL && row.name().equals(layer)) {
                return true;
            }
        }
        return false;
    }

    private static Map<Identifier, Map<Gender, List<Layer>>> listsOf(Map<String, List<Row>> rows) {
        Map<Identifier, Map<Gender, List<Layer>>> lists = new HashMap<>();
        for (Map.Entry<String, List<Row>> species : rows.entrySet()) {
            Map<Gender, List<Layer>> bySex = new EnumMap<>(Gender.class);
            for (Gender sex : Gender.values()) {
                List<Layer> layers = new ArrayList<>(species.getValue().size());
                for (Row row : species.getValue()) {
                    if (row.sex() == null || row.sex() == sex) {
                        layers.add(row.layer());
                    }
                }
                bySex.put(sex, List.copyOf(layers));
            }
            lists.put(Constants.modLoc(species.getKey()), Map.copyOf(bySex));
        }
        return Map.copyOf(lists);
    }

    private static List<Row> withTriceratopsHorns(Row... rows) {
        List<Row> all = new ArrayList<>(List.of(rows));
        all.addAll(TRICERATOPS_HORNS);
        return List.copyOf(all);
    }

    private static Row both(String name, int colourIndex) {
        return row(name, colourIndex, null, null);
    }

    private static Row both(String name, int colourIndex, String below) {
        return row(name, colourIndex, below, null);
    }

    private static Row female(String name, int colourIndex) {
        return row(name, colourIndex, null, Gender.FEMALE);
    }

    private static Row male(String name, int colourIndex) {
        return row(name, colourIndex, null, Gender.MALE);
    }

    private static Row male(String name, int colourIndex, String below) {
        return row(name, colourIndex, below, Gender.MALE);
    }

    private static Row row(
            String name, int colourIndex, @Nullable String below, @Nullable Gender sex) {
        return new Row(new Layer(name, kindOf(name, colourIndex), colourIndex, below), sex);
    }

    /** The kind by its rule: Base, Belly, a detail layer of colour index -1, else a pattern. */
    private static Kind kindOf(String name, int colourIndex) {
        if (BaseSpecies.BASE_LAYER.equals(name)) {
            return Kind.BASE;
        }
        if (BELLY.equals(name)) {
            return Kind.BELLY;
        }
        return colourIndex == FIXED ? Kind.DETAIL : Kind.PATTERN;
    }

    /** What a layer is to the colour rules. */
    public enum Kind {
        /** The base pass, {@code base}: the body colour. */
        BASE,
        /** The {@code belly} layer. */
        BELLY,
        /** A colour layer that is not the base or the belly: stripes, spots and the like. */
        PATTERN,
        /** A layer that keeps the artist's colour, such as the eyes, the teeth or a horn layer. */
        DETAIL
    }

    /**
     * One layer of a list.
     *
     * @param name the layer name, as its texture names it
     * @param kind what the layer is to the colour rules
     * @param colourIndex the renderer's colour index: {@link SpeciesLayers#FIXED} for a detail
     *     layer, else 0 to 3
     * @param below the name of the layer of the same list that this one is drawn directly below, or
     *     null to draw it at its place in the list
     */
    public record Layer(String name, Kind kind, int colourIndex, @Nullable String below) {
        /**
         * Checks the layer.
         *
         * @throws NullPointerException if the name or the kind is null
         * @throws IllegalArgumentException if the kind is {@link Kind#DETAIL} and the colour index
         *     is not {@link SpeciesLayers#FIXED}, or the other way round
         */
        public Layer {
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(kind, "kind");
            if ((kind == Kind.DETAIL) != (colourIndex == FIXED)) {
                throw new IllegalArgumentException(
                        "a detail layer, and only a detail layer, has colour index "
                                + FIXED
                                + ": "
                                + name);
            }
        }
    }

    /** One row of the table: a layer, and the sex whose list holds it, or null for both. */
    private record Row(Layer layer, @Nullable Gender sex) {}
}
