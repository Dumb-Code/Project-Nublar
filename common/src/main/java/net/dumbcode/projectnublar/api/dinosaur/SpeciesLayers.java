// Data table: no file length reminder.
package net.dumbcode.projectnublar.api.dinosaur;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;
import net.dumbcode.projectnublar.Constants;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

/**
 * The texture layers of each species of the mod, by skin set and sex, in list order: the one table
 * of the client, which draws the skins and fills the Edit page from it, and of the server's edit
 * check ({@link BaseSpecies#detailLayers()}). The texture of a layer of the base set is {@code
 * textures/entity/<species>/<male|female>/<name>.png}, and one of another set lies in the folder of
 * that set, so the names are frozen texture-path contracts. A layer that both sexes share has one
 * file, in the folder {@code shared} in place of the folder of the sex. The base pass draws {@code
 * base.png} of the sex under every layer.
 *
 * <p>Some layers were painted again for the model of another set, so a young of two sets can mix
 * them ({@link #fitted}). Their files lie in {@code on_<model>} in front of the sex folder.
 *
 * <p>A layer is drawn at its place in the list, or directly below the layer that it names. Its
 * colour comes by its name (D587), never by its place. A skin set with no rows of its own, such as
 * one of a data pack, has the layers of the base set ({@link VariantLayer#OWN_SET}) and its own
 * files. A row of one sex is in the list of that sex only. Immutable.
 */
public final class SpeciesLayers {
    /** The colour index of a detail layer: the layer keeps the artist's colour. */
    public static final int FIXED = -1;

    private static final String BELLY = "belly";
    private static final String QUILLS = "quills";
    private static final String CREST = "crest";

    /** The bones of the Nublar crest on the Velociraptor model of the base set. */
    private static final List<String> NUBLAR_CREST_BONES =
            List.of("crest1LNublar", "crest2LNublar", "crest1RNublar", "crest2RNublar");

    /** The bones of the Sorna crest on the Velociraptor model of the Sorna set. */
    private static final List<String> SORNA_CREST_BONES =
            List.of(
                    "crest1LSorna",
                    "crest2LSorna",
                    "crest3LSorna",
                    "crest4LSorna",
                    "crest1RSorna",
                    "crest2RSorna",
                    "crest3RSorna",
                    "crest4RSorna");

    /**
     * The three crests of a Parasaurolophus, one detail layer per shape. Each paints the whole
     * crest of its shape and the beak. Each animal draws one of them (D1238).
     */
    private static final List<String> PARASAUROLOPHUS_CRESTS =
            List.of("crest_walkeri", "crest_tubicen", "crest_cyrtocristatus");

    /**
     * The twelve Triceratops horn layers of both sexes, one per horn set and horn colour: the art's
     * Brown ({@code horn<N>}), Grey ({@code horn<N>_grey}) and Black ({@code horn<N>_black})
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

    /**
     * The yellow tips of the horns, one layer per horn set. The one of the animal's horn set lies
     * on its horn layer when the animal has yellow tips.
     */
    private static final List<Row> YELLOW_TIPS =
            List.of(
                    shared(both("horn1_yellow", FIXED)),
                    shared(both("horn2_yellow", FIXED)),
                    shared(both("horn3_yellow", FIXED)),
                    shared(both("horn4_yellow", FIXED)));

    /** The rows of the base set of each species, in list order. */
    private static final Map<SetKey, List<Row>> ROWS =
            Map.of(
                    baseSetOf("tyrannosaurus_rex"),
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
                            male("yellow", 2, "back"),
                            both("eyelids", FIXED)),
                    // Cut from the painted skin in base.png, so no texel is in two layers.
                    baseSetOf("velociraptor"),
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
                            both("eyes", FIXED),
                            both("eyelids", FIXED)),
                    // The male skin has no paint for the white outline and two of the frill
                    // layers.
                    baseSetOf("dilophosaurus"),
                    List.of(
                            both("back", 1),
                            both(BELLY, 2),
                            both("pattern", 3),
                            both("red", 3),
                            // The art has the red on top.
                            female("whiteoutline", 3, "red"),
                            both("mouth", FIXED),
                            both("nostrils", FIXED),
                            both("teeth", FIXED),
                            both("eyes", FIXED),
                            both("frills", FIXED),
                            female("frillsgreen", FIXED),
                            female("frillswhite", FIXED),
                            both("frillsred", FIXED),
                            both("claws", FIXED),
                            both("eyelids", FIXED)),
                    // The art team's Nublar skins: the female set, then the male set, in the art
                    // set's order, then the horns. A colour index follows the layer with the same
                    // role in another species.
                    baseSetOf("triceratops"),
                    withTriceratopsHorns(
                            UnaryOperator.identity(),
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
                    baseSetOf("brachiosaurus"),
                    List.of(
                            both("back", 1),
                            // The art has the back on top.
                            both(BELLY, 2, "back"),
                            // The JW male skin's blue on the male crest and neck: markings, as
                            // Tyrannosaurus and Dilophosaurus pattern.
                            male("blue", 3),
                            both("eyes", FIXED),
                            shared(both("mouth", FIXED)),
                            both("nostrils", FIXED),
                            shared(both("toes", FIXED)),
                            both("eyelids", FIXED)),
                    // The male has its own art. Each male colour layer mirrors the female layer
                    // with the same role.
                    baseSetOf("gallimimus"),
                    List.of(
                            female("body-darkness", 1),
                            female("peach", 2),
                            female("tail-darkness", 1),
                            female("brown", 2),
                            female("body-stripes", 3),
                            female(BELLY, 2),
                            female("tail-stripes", 2),
                            shared(female("claws", FIXED)),
                            shared(female("mouth", FIXED)),
                            shared(female("nostrils", FIXED)),
                            shared(female("eyes", FIXED)),
                            female("eyelids", FIXED),
                            male("speckle", 1), // as female body-darkness (proposed)
                            male("green", 2), // as female peach (proposed)
                            male(BELLY, 2),
                            // The art has the belly on top of the next three.
                            male("tail", 1, BELLY), // as female tail-darkness (proposed)
                            male("pattern", 2, BELLY), // as female brown (proposed)
                            male("body-stripes", 3, BELLY),
                            shared(male("mouth", FIXED)),
                            shared(male("claws", FIXED)),
                            shared(male("nostrils", FIXED)),
                            shared(male("eyes", FIXED)),
                            male("eyelids", FIXED)),
                    // The JP skins.
                    baseSetOf("parasaurolophus"),
                    withCrestsAndEyelids(
                            // The crest of the male paints his head, and the stripes lie on it.
                            "stripes",
                            shared(both("greenback", 1)), // as back
                            female("purpleback", 1), // as back
                            male("blackback", 1), // as back
                            // The two paints of one patch: one layer would get one hue.
                            female("red", 3), // markings, as the Dilophosaurus red
                            female("yellow", 2), // as the male Tyrannosaurus yellow
                            both("stripes", 3),
                            female("feet", 3), // as the male Tyrannosaurus feet
                            both(BELLY, 2),
                            both("mouth", FIXED),
                            shared(both("eyes", FIXED)),
                            shared(both("nostrils", FIXED)),
                            shared(both("toes", FIXED))));

    /**
     * The rows of each other skin set of the mod, in the art set's order. A colour index follows
     * the layer with the same role in the base set, else in another species.
     */
    private static final Map<SetKey, List<Row>> ROWS_OF_SETS =
            Map.of(
                    new SetKey("velociraptor", "sorna"),
                    List.of(
                            both("base", 0),
                            both(BELLY, 2),
                            male("red", 2), // as the male yellow
                            both("stripes", 3),
                            male("blue", 3), // as the male Brachiosaurus blue
                            both("eyesockets", 1), // as the male Triceratops eyesockets
                            female("feet", 3),
                            shared(both("claws", FIXED)),
                            shared(both("mouth", FIXED)),
                            both("nostrils", FIXED),
                            both("eyes", FIXED),
                            trait(male(QUILLS, 3), QUILLS),
                            both("eyelids", FIXED)),
                    // One body for both sexes; the male has weaker colours.
                    new SetKey("dilophosaurus", "jptg"),
                    List.of(
                            shared(both("base", 0)),
                            shared(both("back", 1)),
                            shared(both(BELLY, 2)),
                            shared(both("pattern", 3)),
                            shared(both("whiteoutline", 3)),
                            shared(both("mouth", FIXED)),
                            shared(both("nostrils", FIXED)),
                            shared(both("teeth", FIXED)),
                            shared(both("eyes", FIXED)),
                            shared(both("frills", FIXED)),
                            shared(both("frillsgreen", FIXED)),
                            shared(both("frillsred", FIXED)),
                            shared(both("claws", FIXED)),
                            shared(both("eyelids", FIXED))),
                    new SetKey("triceratops", "sorna"),
                    withTriceratopsHorns(
                            SpeciesLayers::shared,
                            both(BELLY, 2),
                            both("midtone", 1),
                            both("darkgreen", 1), // as the Nublar male darkercolor
                            female("purple", 3), // markings, as pattern
                            both("feet", 3), // as the male Tyrannosaurus feet
                            male("white", 2), // as the Nublar male brown
                            male("osteoderms", 1),
                            // The art has the toes of the female lowest, those of the male on top.
                            shared(female("toes", FIXED)),
                            both("mouth", FIXED),
                            female("snout", 3), // markings, as the Nublar male head
                            female("eyesockets", 1),
                            shared(both("nostrils", FIXED)),
                            shared(male("toes", FIXED)),
                            shared(both("eyes", FIXED)),
                            both("eyelids", FIXED)),
                    new SetKey("brachiosaurus", "sorna"),
                    List.of(
                            both("red", 1), // as back
                            shared(both(BELLY, 2)),
                            both("stripes", 3), // markings, as pattern
                            shared(both("eyes", FIXED)),
                            shared(both("mouth", FIXED)),
                            shared(both("nostrils", FIXED)),
                            shared(both("toes", FIXED)),
                            both("eyelids", FIXED)),
                    new SetKey("gallimimus", "jw"),
                    List.of(
                            female("darker-color", 1), // as body-darkness
                            female(BELLY, 2),
                            female("stripes", 3), // as body-stripes
                            male("lighter-color", 2), // as green
                            male("head-light", 2), // as green
                            male("body-spots", 3), // markings, as body-stripes
                            belly(male("white", 2)),
                            male("leg-spots", 3), // markings, as body-stripes
                            both("claws", FIXED),
                            // The art has the nostrils of the female on top of the mouth.
                            shared(male("nostrils", FIXED)),
                            shared(both("mouth", FIXED)),
                            shared(female("nostrils", FIXED)),
                            shared(both("eyes", FIXED)),
                            both("eyelids", FIXED)),
                    new SetKey("parasaurolophus", "jp3"),
                    withCrestsAndEyelids(
                            "mouth",
                            male("dark-spots", 3), // markings, as pattern
                            both(BELLY, 2),
                            female("spots", 3), // markings, as pattern
                            female("stripes", 3),
                            male("leg-stripes", 3), // as stripes
                            both("black-stripe", 3), // as stripes
                            both("tan-stripe", 3), // as stripes
                            both("red", 3), // markings, as the Dilophosaurus red
                            both("mouth", FIXED),
                            both("claws", FIXED),
                            both("eyes", FIXED),
                            both("nostrils", FIXED)),
                    new SetKey("parasaurolophus", "jw"),
                    withCrestsAndEyelids(
                            "mouth",
                            both("back", 1),
                            both(BELLY, 2),
                            both("stripes", 3),
                            shared(both("mouth", FIXED)),
                            shared(both("eyes", FIXED)),
                            shared(both("nostrils", FIXED)),
                            shared(both("toes", FIXED))),
                    // The base is the pale underside of this set, so it has no belly layer.
                    new SetKey("parasaurolophus", "tlw"),
                    withCrestsAndEyelids(
                            "mouth",
                            female("tan-tail", 2), // as tan
                            female("stripe-yellow", 3), // as stripes
                            both("tan", 2), // as the female Gallimimus peach
                            male("feet", 3), // as the male Tyrannosaurus feet
                            female("dark-yellow", 2), // as the male Tyrannosaurus yellow
                            male("yellow", 2), // as the male Tyrannosaurus yellow
                            male("red", 1), // as the Sorna Brachiosaurus red
                            female("back-striping", 3), // as stripes
                            both("brown", 2), // as Gallimimus brown
                            both("claws", FIXED),
                            both("mouth", FIXED),
                            female("eyesockets", 1), // as the male Triceratops eyesockets
                            both("eyes", FIXED),
                            both("nostrils", FIXED)));

    /**
     * The layers that were painted again for the model of another set of the species. The body
     * layers have the rows of their own set. The {@code crest} of a Velociraptor set is only here:
     * on its own model the body layers paint it. It hides the crest of the body under it, so an
     * animal has one crest.
     */
    private static final Map<SetKey, FittedRows> FITTED =
            Map.of(
                    baseSetOf("velociraptor"),
                    new FittedRows(
                            "velociraptor_sorna",
                            bodyRowsOf(
                                    ROWS.get(baseSetOf("velociraptor")), crest(SORNA_CREST_BONES))),
                    new SetKey("velociraptor", "sorna"),
                    new FittedRows(
                            "velociraptor",
                            bodyRowsOf(
                                    ROWS_OF_SETS.get(new SetKey("velociraptor", "sorna")),
                                    crest(NUBLAR_CREST_BONES))),
                    baseSetOf("brachiosaurus"),
                    new FittedRows(
                            "brachiosaurus_sorna",
                            bodyRowsOf(ROWS.get(baseSetOf("brachiosaurus")))),
                    new SetKey("brachiosaurus", "sorna"),
                    new FittedRows(
                            "brachiosaurus",
                            bodyRowsOf(ROWS_OF_SETS.get(new SetKey("brachiosaurus", "sorna")))));

    /** The lists by species id, then by the id of the skin set, then by sex. */
    private static final Map<Identifier, Map<String, Map<Gender, List<Layer>>>> LISTS =
            listsOf(ROWS, ROWS_OF_SETS);

    /** The fitted lists by skin set, then by sex. */
    private static final Map<SetKey, Map<Gender, List<Layer>>> FITTED_LISTS = fittedLists();

    private SpeciesLayers() {
        throw new AssertionError("No SpeciesLayers instances");
    }

    /**
     * Returns the layers of one skin set of a species for one sex, in list order. A set with no
     * rows in the table has the layers of the base set.
     *
     * @param species the species' entity type id
     * @param variant the id of the skin set; {@link VariantLayer#OWN_SET} for the base set
     * @param sex the sex
     * @return the layers, unmodifiable; empty for an unknown species
     * @throws NullPointerException if an argument is null
     */
    public static List<Layer> of(Identifier species, String variant, Gender sex) {
        Objects.requireNonNull(species, "species");
        Objects.requireNonNull(variant, "variant");
        Objects.requireNonNull(sex, "sex");
        Map<String, Map<Gender, List<Layer>>> sets = LISTS.get(species);
        if (sets == null) {
            return List.of();
        }
        Map<Gender, List<Layer>> own = sets.get(variant);
        return (own == null ? sets.get(VariantLayer.OWN_SET) : own).get(sex);
    }

    /**
     * Returns the layers of a skin set that have a file for a model: all of them for the model of
     * the set itself, and for another model of the species those that were painted again for it. An
     * animal can draw a layer of another set only when this list has it for the model of the
     * animal.
     *
     * @param species the species' entity type id
     * @param set the skin set that the layers are of
     * @param model the model that draws them; null for the model of the species
     * @param sex the sex
     * @return the layers, unmodifiable; empty for an unknown species
     * @throws NullPointerException if the species, the set or the sex is null
     */
    public static List<Layer> fitted(
            Identifier species, SkinSet set, @Nullable Identifier model, Gender sex) {
        Identifier ownModel = set.model().map(SkinModel::files).orElse(null);
        if (Objects.equals(ownModel, model)) {
            return of(species, set.id(), sex);
        }
        SetKey key = new SetKey(species.getPath(), set.id());
        FittedRows rows = FITTED.get(key);
        boolean isForModel =
                rows != null
                        && species.equals(Constants.modLoc(key.species()))
                        && Constants.modLoc(rows.model()).equals(model == null ? species : model);
        return isForModel ? FITTED_LISTS.get(key).get(sex) : List.of();
    }

    /**
     * Returns true when {@code layer} is a detail layer ({@link Kind#DETAIL}) of a skin set of a
     * species for the sex.
     *
     * @param species the species' entity type id
     * @param variant the id of the skin set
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

    private static Map<Identifier, Map<String, Map<Gender, List<Layer>>>> listsOf(
            Map<SetKey, List<Row>> baseSets, Map<SetKey, List<Row>> otherSets) {
        Map<Identifier, Map<String, Map<Gender, List<Layer>>>> lists = new HashMap<>();
        for (Map<SetKey, List<Row>> rows : List.of(baseSets, otherSets)) {
            rows.forEach((key, ofSet) ->
                    lists.computeIfAbsent(Constants.modLoc(key.species()), _ -> new HashMap<>())
                            .put(key.set(), bySex(ofSet)));
        }
        lists.replaceAll((_, sets) -> Map.copyOf(sets));
        return Map.copyOf(lists);
    }

    private static Map<SetKey, Map<Gender, List<Layer>>> fittedLists() {
        Map<SetKey, Map<Gender, List<Layer>>> lists = new HashMap<>();
        FITTED.forEach((key, fitted) -> lists.put(key, bySex(fitted.rows())));
        return Map.copyOf(lists);
    }

    private static Map<Gender, List<Layer>> bySex(List<Row> rows) {
        Map<Gender, List<Layer>> bySex = new EnumMap<>(Gender.class);
        for (Gender sex : Gender.values()) {
            List<Layer> layers = new ArrayList<>(rows.size());
            for (Row row : rows) {
                if (row.sex() == null || row.sex() == sex) {
                    layers.add(row.layer());
                }
            }
            bySex.put(sex, List.copyOf(layers));
        }
        return Map.copyOf(bySex);
    }

    private static SetKey baseSetOf(String species) {
        return new SetKey(species, VariantLayer.OWN_SET);
    }

    /**
     * Returns the rows with the horns and the yellow tips after them.
     *
     * @param horns makes the horn row of the set: shared when both sexes have the same horns
     */
    private static List<Row> withTriceratopsHorns(UnaryOperator<Row> horns, Row... rows) {
        return Stream.of(
                        Stream.of(rows),
                        TRICERATOPS_HORNS.stream().map(horns),
                        YELLOW_TIPS.stream())
                .flatMap(all -> all)
                .toList();
    }

    /**
     * Returns the rows of a Parasaurolophus set with the crests and the eyelids after them.
     *
     * @param above the layer that the crests are drawn directly below, as the artist stacked them:
     *     on top, they would hide the nostrils
     */
    private static List<Row> withCrestsAndEyelids(String above, Row... rows) {
        return Stream.of(
                        Stream.of(rows),
                        PARASAUROLOPHUS_CRESTS.stream().map(name -> both(name, FIXED, above)),
                        Stream.of(both("eyelids", FIXED)))
                .flatMap(all -> all)
                .toList();
    }

    /** The base and the colour layers of a set, then the rows that only its fitted files have. */
    private static List<Row> bodyRowsOf(List<Row> ofSet, Row... onlyFitted) {
        List<Row> rows = new ArrayList<>();
        // Every set has a base file, also when its rows name none.
        if (ofSet.stream().noneMatch(row -> row.layer().kind() == Kind.BASE)) {
            rows.add(both(BaseSpecies.BASE_LAYER, 0));
        }
        ofSet.stream().filter(row -> row.layer().kind() != Kind.DETAIL).forEach(rows::add);
        rows.addAll(List.of(onlyFitted));
        return List.copyOf(rows);
    }

    /** The crest of a Velociraptor set for the model whose own crest has these bones. */
    private static Row crest(List<String> bonesOfBody) {
        return trait(both(CREST, 3), CREST, bonesOfBody);
    }

    /** The row with one file for both sexes. */
    private static Row shared(Row row) {
        Layer of = row.layer();
        return new Row(
                new Layer(
                        of.name(),
                        of.kind(),
                        of.colourIndex(),
                        of.below(),
                        true,
                        of.trait(),
                        of.hides()),
                row.sex());
    }

    /** The row of a belly that the artist gave another name. */
    private static Row belly(Row row) {
        Layer of = row.layer();
        return new Row(
                new Layer(
                        of.name(),
                        Kind.BELLY,
                        of.colourIndex(),
                        of.below(),
                        of.sharedByGenders(),
                        of.trait(),
                        of.hides()),
                row.sex());
    }

    /** The row of a body part that a young inherits by itself, and that hides these bones. */
    private static Row trait(Row row, String trait, List<String> hides) {
        Layer of = row.layer();
        return new Row(
                new Layer(
                        of.name(),
                        of.kind(),
                        of.colourIndex(),
                        of.below(),
                        of.sharedByGenders(),
                        trait,
                        hides),
                row.sex());
    }

    private static Row trait(Row row, String trait) {
        return trait(row, trait, List.of());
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

    private static Row female(String name, int colourIndex, String below) {
        return row(name, colourIndex, below, Gender.FEMALE);
    }

    private static Row male(String name, int colourIndex) {
        return row(name, colourIndex, null, Gender.MALE);
    }

    private static Row male(String name, int colourIndex, String below) {
        return row(name, colourIndex, below, Gender.MALE);
    }

    private static Row row(
            String name, int colourIndex, @Nullable String below, @Nullable Gender sex) {
        Kind kind = kindOf(name, colourIndex);
        return new Row(new Layer(name, kind, colourIndex, below, false, null, List.of()), sex);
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

    /**
     * The layers of one species, for the questions of {@link LookRows}. Two of one species are
     * equal, so the facts of a species that hold one are too.
     *
     * @param species the species' entity type id
     */
    public record OfSpecies(Identifier species) implements LookRows.Fitted {
        /**
         * Checks the id.
         *
         * @throws NullPointerException if {@code species} is null
         */
        public OfSpecies {
            Objects.requireNonNull(species, "species");
        }

        @Override
        public List<Layer> rows(SkinSet set, @Nullable Identifier model, Gender sex) {
            return fitted(species, set, model, sex);
        }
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
     * @param sharedByGenders whether both sexes draw one file, in the folder {@code shared} in
     *     place of the folder of the sex
     * @param trait the name of the body part that a young inherits by itself with this layer, such
     *     as a crest (D249); null for a layer that comes with its skin
     * @param hides the names of the bones on which no other layer shows; empty for most
     */
    public record Layer(
            String name,
            Kind kind,
            int colourIndex,
            @Nullable String below,
            boolean sharedByGenders,
            @Nullable String trait,
            List<String> hides) {
        /**
         * Copies the bone names and checks the layer.
         *
         * @throws NullPointerException if the name, the kind, the list of bones or a bone is null
         * @throws IllegalArgumentException if the kind is {@link Kind#DETAIL} and the colour index
         *     is not {@link SpeciesLayers#FIXED}, or the other way round
         */
        public Layer {
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(kind, "kind");
            hides = List.copyOf(hides);
            if ((kind == Kind.DETAIL) != (colourIndex == FIXED)) {
                throw new IllegalArgumentException(
                        "a detail layer, and only a detail layer, has colour index "
                                + FIXED
                                + ": "
                                + name);
            }
        }
    }

    /**
     * The skin set that a list of rows is of.
     *
     * @param species the path of the species id
     * @param set the id of the set; {@link VariantLayer#OWN_SET} for the base set
     */
    private record SetKey(String species, String set) {}

    /** One row of the table: a layer, and the sex whose list holds it, or null for both. */
    private record Row(Layer layer, @Nullable Gender sex) {}

    /**
     * The layers of a skin set that were painted again for the model of another set.
     *
     * @param model the path of the model id
     * @param rows the rows
     */
    private record FittedRows(String model, List<Row> rows) {}
}
