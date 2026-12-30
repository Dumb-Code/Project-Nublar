package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.IntStream;
import net.dumbcode.projectnublar.Constants;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.InclusiveRange;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.Test;

/**
 * The natural colour palettes of the shipped species files (F1.5 Task 8b, D572, D587), read through
 * the codec. Each colour layer of each skin set and sex has its own palettes, and every range lies
 * inside the 10th to 90th percentile spread of the layer's own texture plus a small margin, as
 * {@code tools/palettes/draft_palettes.py} measures it: the texels that draw, alpha 0.1 and up and
 * on a face of the sex's model. A near-grey layer has its own rules (F1.5b Task 17): one hue, the
 * mean of its texels by chroma, and rolls that stay close to its median saturation.
 */
class SpeciesPalettesTest {
    private static final List<String> SPECIES =
            List.of(
                    "tyrannosaurus_rex",
                    "velociraptor",
                    "dilophosaurus",
                    "gallimimus",
                    "triceratops",
                    "brachiosaurus",
                    "parasaurolophus");

    /** The layers that keep the artist's colour: they are drawn untinted (basic layer -1). */
    private static final Set<String> FIXED_LAYERS =
            Set.of(
                    "claws",
                    "teeth",
                    "nostrils",
                    "eyes",
                    "eyelids",
                    "mouth",
                    "toes",
                    "frills",
                    "frillsgreen",
                    "frillswhite",
                    "frillsred",
                    "color",
                    "crest_walkeri",
                    "crest_tubicen",
                    "crest_cyrtocristatus");

    private static final int SHEET_ROLLS = 10;
    private static final long SHEET_SEED = 1;
    private static final int MIN_PALETTES = 5;
    private static final int MAX_PALETTES = 7;
    private static final double LOW_PERCENTILE = 10;
    private static final double HIGH_PERCENTILE = 90;
    private static final int HUE_TURN = 360;

    /** entityTranslucent discards a texel below alpha 0.1. */
    private static final int MIN_ALPHA = 26;

    private static final int SOLID = 255;

    /**
     * The margin around a layer's measured spread, as {@code HUE_MARGIN} and {@code PERCENT_MARGIN}
     * of {@code draft_palettes.py}: a controller default of Task 8b, tuned in playtest.
     */
    private static final int HUE_MARGIN = 6;

    private static final int PERCENT_MARGIN = 4;

    /** The script rounds in doubles, {@link Palette#hslOf} in floats: a bound may differ by 1. */
    private static final int ROUNDING = 1;

    /**
     * A layer whose recorded median saturation is below this is near-grey, as {@code
     * GREY_SATURATION} of {@code draft_palettes.py}: a controller default, tuned in playtest.
     */
    private static final int GREY_SATURATION = 12;

    /**
     * How far, in saturation points, a roll of a near-grey layer can end from the layer's median,
     * as {@code GREY_REACH} of {@code draft_palettes.py}. The roll scales its distance from the
     * median by {@code look.colour_range}, so a factor above 1 narrows the palettes by it.
     */
    private static final int GREY_REACH = 2;

    /** The median is a float, so a bound of the reach can be off by its rounding. */
    private static final double EPSILON = 1e-4;

    private static final int ROLLS = 1_000;
    private static final long ROLL_SEED = 17;

    /** The plan's limit for the rolls of the female Brachiosaurus back, percent. */
    private static final int NO_RED_SATURATION = 9;

    private static final double MEDIAN_PERCENTILE = 50;

    /**
     * The script writes the median of the unrounded texel values to one decimal; this test takes
     * the median of the whole numbers of {@link Palette#hslOf}. The two may differ by up to 1.
     */
    private static final double MEDIAN_TOLERANCE = 1;

    /**
     * The tiers of {@code draft_palettes.py} (Task 8b round 2, a controller default tuned in
     * playtest): two common palettes of weight 40, two uncommon of 8, a rare dark one of 3 and a
     * rare light one of 1.
     */
    private static final List<Integer> TIER_WEIGHTS = List.of(1, 3, 8, 8, 40, 40);

    /**
     * The tiers of a near-grey layer: its two common palettes differ only in the hue, and it has
     * one hue, so they are equal and joined into one of weight 80.
     */
    private static final List<Integer> GREY_TIER_WEIGHTS = List.of(1, 3, 8, 8, 80);

    /** The weight of a common palette; a joined one has more. */
    private static final int COMMON_WEIGHT = 40;

    /** How far a common palette reaches: this share of the way from the median to each limit. */
    private static final double COMMON_SHARE = 0.15;

    private static final int MAX_PERCENT = 100;

    /** What each file measured: the textures stay the same, and several tests ask for them. */
    private static final Map<String, Spread> measured = new HashMap<>();

    /** The skin sets of each species, from its file. */
    private static final Map<String, List<SkinSet>> skinSets = new HashMap<>();

    /**
     * The colour window lists a layer by its palettes ({@link EditRules#colourLayers}), so each
     * colour layer that a set draws on its own model has an entry for each sex that draws it, and
     * no other layer has one. A layer with a file for another model only has a test of its own.
     */
    @Test
    void everyColourLayerOfTheTableHasPalettes() throws IOException {
        for (String species : SPECIES) {
            for (SkinSet set : sets(species)) {
                for (Gender sex : Gender.values()) {
                    Set<String> own = layersWithPalettes(species, set.id(), sex);
                    own.removeAll(fittedOnly(species, set, sex));
                    assertEquals(
                            colourLayers(species, set.id(), sex),
                            own,
                            species + " " + set.id() + " " + sex);
                }
            }
        }
    }

    /**
     * A young can draw the layers that were painted again for the model of another set, so each has
     * a colour in the file of its own set. The crest is the one layer that is only there.
     */
    @Test
    void everyFittedRowHasItsPaletteEntry() throws IOException {
        Map<String, Set<String>> fittedOnly = new TreeMap<>();
        int fitted = 0;
        for (String species : SPECIES) {
            for (SkinSet set : sets(species)) {
                for (Gender sex : Gender.values()) {
                    Set<String> entries = layersWithPalettes(species, set.id(), sex);
                    for (SpeciesLayers.Layer row : fittedRows(species, set, sex)) {
                        String where = species + " " + set.id() + " " + sex + " " + row.name();
                        assertTrue(entries.contains(row.name()), where + " has no palettes");
                        fitted++;
                    }
                    Set<String> only = fittedOnly(species, set, sex);
                    if (!only.isEmpty()) {
                        fittedOnly.put(species + "/" + set.id() + "/" + sex, only);
                    }
                }
            }
        }
        // Velociraptor: 7 and 7 of the base set, 6 and 8 of Sorna. Brachiosaurus: 3, 4, 4 and 4.
        assertEquals(43, fitted);
        assertEquals(
                Map.of(
                        "velociraptor//FEMALE", Set.of("crest"),
                        "velociraptor//MALE", Set.of("crest"),
                        "velociraptor/sorna/FEMALE", Set.of("crest"),
                        "velociraptor/sorna/MALE", Set.of("crest")),
                fittedOnly);
    }

    /**
     * The blue of the male Brachiosaurus drew fixed before F1.5b Task 17. The test above cannot see
     * that: it only compares the files with the table, and both lacked the blue.
     */
    @Test
    void theMaleBrachiosaurusBlueIsAColourLayer() throws IOException {
        assertTrue(
                colourLayers("brachiosaurus", "", Gender.MALE).contains("blue"), "the layer table");
        assertFalse(
                layer(look("brachiosaurus"), Gender.MALE, "blue").palettes().isEmpty(),
                "the species file");
    }

    /**
     * The Velociraptor had only its base before F1.5b Task 17. If the table and the file both lost
     * the new layers, the comparison of the two would still pass, as with the blue.
     */
    @Test
    void theVelociraptorHasSixColourLayersOfEachSex() throws IOException {
        Map<Gender, Set<String>> expected =
                Map.of(
                        Gender.MALE, Set.of("base", "belly", "yellow", "stripes", "head", "feet"),
                        Gender.FEMALE, Set.of("base", "belly", "back", "stripes", "head", "feet"));
        for (Gender sex : Gender.values()) {
            Set<String> layers = expected.get(sex);
            assertEquals(
                    layers, colourLayers("velociraptor", "", sex), sex + " in the layer table");
            // The crest has an entry for the model of another set, which these raptors never draw.
            Set<String> entries = layersWithPalettes("velociraptor", "", sex);
            assertTrue(entries.remove("crest"), sex + " has no crest");
            assertEquals(layers, entries, sex + " in the species file");
        }
    }

    @Test
    void everyEditableLayerOfEachSpeciesHasFiveToSevenPalettes() throws IOException {
        for (String species : SPECIES) {
            for (Palette.Layer layer : palettes(species)) {
                int count = layer.palettes().size();
                assertTrue(
                        count >= MIN_PALETTES && count <= MAX_PALETTES,
                        name(species, layer) + " has " + count + " palettes");
            }
        }
    }

    /** The script joins equal palettes into one with the sum of their weights (F1.5b Task 17). */
    @Test
    void noShippedLayerRepeatsAPalette() throws IOException {
        for (String species : SPECIES) {
            for (Palette.Layer layer : palettes(species)) {
                Set<List<InclusiveRange<Integer>>> seen = new HashSet<>();
                for (Palette palette : layer.palettes()) {
                    assertTrue(
                            seen.add(
                                    List.of(
                                            palette.hue(),
                                            palette.saturation(),
                                            palette.lightness())),
                            name(species, layer) + " repeats " + palette);
                }
            }
        }
    }

    @Test
    void everyPaletteRangeIsInsideTheLayersMeasuredSpreadAndTheMargin() throws IOException {
        for (String species : SPECIES) {
            for (Palette.Layer layer : palettes(species)) {
                Spread spread = measure(species, layer);
                for (Palette palette : layer.palettes()) {
                    String where = name(species, layer) + " " + palette;
                    // The one hue of a near-grey layer is a mean, so it can lie outside the spread.
                    if (!isNearGrey(layer)) {
                        assertHuesMeasured(where, palette.hue(), spread);
                    }
                    assertTrue(
                            inside(
                                            palette.saturation().minInclusive(),
                                            spread.saturation(),
                                            PERCENT_MARGIN)
                                    && inside(
                                            palette.saturation().maxInclusive(),
                                            spread.saturation(),
                                            PERCENT_MARGIN),
                            where + " saturation outside " + spread);
                    assertTrue(
                            inside(
                                            palette.lightness().minInclusive(),
                                            spread.lightness(),
                                            PERCENT_MARGIN)
                                    && inside(
                                            palette.lightness().maxInclusive(),
                                            spread.lightness(),
                                            PERCENT_MARGIN),
                            where + " lightness outside " + spread);
                }
            }
        }
    }

    private static void assertHuesMeasured(
            String where, InclusiveRange<Integer> hues, Spread spread) {
        for (int hue = hues.minInclusive(); hue <= hues.maxInclusive(); hue++) {
            assertTrue(spread.hueInside(hue), where + " hue " + hue + " outside " + spread);
        }
    }

    /**
     * The lead's "grey layers keep own hue" (2026-12-11): the hue of a grey texel is noise, so each
     * palette of a near-grey layer keeps one hue, the mean of the layer's texels by chroma. Its
     * saturation is the measured spread with no margin, held so close to the median that a roll
     * ends within {@link #GREY_REACH} points of it.
     */
    @Test
    void aNearGreyLayerKeepsItsMeanHueAndASaturationNearItsMedian() throws IOException {
        for (String species : SPECIES) {
            SpeciesData.Look look = look(species);
            double reach = GREY_REACH / Math.max(1, look.colourRange()) + EPSILON;
            for (Palette.Layer layer : look.palettes()) {
                if (!isNearGrey(layer)) {
                    continue;
                }
                Spread spread = measure(species, layer);
                double median = layer.median().orElseThrow().saturation();
                for (Palette palette : layer.palettes()) {
                    String where = name(species, layer) + " " + palette;
                    int hue = palette.hue().minInclusive();
                    assertEquals(hue, palette.hue().maxInclusive(), where + " rolls its hue");
                    assertEquals(
                            0,
                            Mth.degreesDifference(hue, (float) spread.meanHue()),
                            ROUNDING,
                            where + " hue is not the mean " + spread.meanHue());
                    int low = palette.saturation().minInclusive();
                    int high = palette.saturation().maxInclusive();
                    assertTrue(
                            inside(low, spread.saturation(), 0)
                                    && inside(high, spread.saturation(), 0),
                            where + " saturation outside " + spread);
                    assertTrue(
                            low >= median - reach && high <= median + reach,
                            where + " saturation too far from the median " + median);
                }
            }
        }
    }

    /**
     * The recolour adds the rolled saturation minus the median to every texel, so a wide roll
     * colours a whole grey animal (F1.5b Task 17: the red Brachiosaurus). The rolls run as the
     * hatch runs them, with the species' {@code colour_range}. The saturation is read before the
     * roll becomes an RGB colour: a nearly white RGB colour holds no exact saturation.
     */
    @Test
    void aNearGreyLayerRollsAtMostTwoPointsOverItsMedianSaturation() throws IOException {
        for (String species : SPECIES) {
            SpeciesData.Look look = look(species);
            for (Palette.Layer layer : look.palettes()) {
                if (!isNearGrey(layer)) {
                    continue;
                }
                double median = layer.median().orElseThrow().saturation();
                for (Palette.HslPoint rolled : rolls(layer, look.colourRange())) {
                    assertEquals(
                            median,
                            rolled.saturation(),
                            GREY_REACH + EPSILON,
                            name(species, layer) + " rolled " + rolled);
                }
            }
        }
    }

    /** The playtest's "the Brachiosaurus rolls too red" (F1.5b Task 17). */
    @Test
    void theFemaleBrachiosaurusBackRollsNoRed() throws IOException {
        SpeciesData.Look look = look("brachiosaurus");
        Palette.Layer back = layer(look, Gender.FEMALE, "back");
        for (Palette.HslPoint rolled : rolls(back, look.colourRange())) {
            Palette.Hsl shown = Palette.hslOf(rolled.toColour().rgb());
            assertTrue(shown.saturation() <= NO_RED_SATURATION, "rolled " + shown);
        }
    }

    /**
     * {@link #ROLLS} seeded rolls of a layer as the hatch rolls them, each before it becomes an RGB
     * colour. {@link Palette#roll} gives only the RGB colour, so a second random of the same seed
     * draws the same values, and the test fails if they make another colour.
     */
    private static List<Palette.HslPoint> rolls(Palette.Layer layer, double colourRange) {
        RandomSource random = RandomSource.create(ROLL_SEED);
        RandomSource replay = RandomSource.create(ROLL_SEED);
        List<Palette.HslPoint> rolled = new ArrayList<>(ROLLS);
        for (int i = 0; i < ROLLS; i++) {
            LayerColour colour =
                    Palette.pick(layer.palettes(), random)
                            .orElseThrow()
                            .roll(random, layer.centre(), colourRange);
            Palette picked = Palette.pick(layer.palettes(), replay).orElseThrow();
            Palette.HslPoint drawn =
                    new Palette.HslPoint(
                            draw(picked.hue(), replay),
                            draw(picked.saturation(), replay),
                            draw(picked.lightness(), replay));
            Palette.HslPoint point = Palette.scaled(drawn, layer.centre(), colourRange);
            assertEquals(colour, point.toColour(), "the replay of roll " + i);
            rolled.add(point);
        }
        return rolled;
    }

    private static int draw(InclusiveRange<Integer> range, RandomSource random) {
        return random.nextIntBetweenInclusive(range.minInclusive(), range.maxInclusive());
    }

    /**
     * The in-game recolour (F1.5 Task 8c, D587) moves each texel of a layer by the rolled colour
     * minus the layer's median, so each entry carries the median saturation and lightness of its
     * own texture for its sex, measured on the texels that draw as the script measures them.
     */
    @Test
    void everyEntryCarriesTheMedianSaturationAndLightnessOfItsTexture() throws IOException {
        for (String species : SPECIES) {
            for (Palette.Layer layer : palettes(species)) {
                String where = name(species, layer);
                assertTrue(layer.median().isPresent(), where + " has no median");
                Palette.Median median = layer.median().orElseThrow();
                Spread spread = measure(species, layer);
                assertEquals(
                        spread.medianSaturation(),
                        median.saturation(),
                        MEDIAN_TOLERANCE,
                        where + " median saturation");
                assertEquals(
                        spread.medianLightness(),
                        median.lightness(),
                        MEDIAN_TOLERANCE,
                        where + " median lightness");
            }
        }
    }

    /** A near-grey layer's two common palettes are one, with the weight of both. */
    @Test
    void eachLayerHasTwoCommonTwoUncommonAndTwoRarePalettes() throws IOException {
        for (String species : SPECIES) {
            for (Palette.Layer layer : palettes(species)) {
                List<Integer> weights =
                        layer.palettes().stream().map(Palette::weight).sorted().toList();
                assertEquals(
                        isNearGrey(layer) ? GREY_TIER_WEIGHTS : TIER_WEIGHTS,
                        weights,
                        name(species, layer) + " weights");
            }
        }
    }

    /**
     * Most rolls stay near the normal look (the lead, round 2): every channel of a common palette
     * lies within {@link #COMMON_SHARE} of the way from the layer's median to that channel's limit,
     * so a re-draft cannot widen the common palettes unseen. The hue limits are the measured spread
     * plus the margin; the saturation limits the same, or the spread alone for a near-grey layer.
     * The one hue of a near-grey layer has its own test.
     */
    @Test
    void theCommonPalettesStayInTheInnerBandAroundTheMedian() throws IOException {
        for (String species : SPECIES) {
            for (Palette.Layer layer : palettes(species)) {
                // P14. Only 7.2% of Natural rolls changed the male Back clearly in the playtest.
                if (species.equals("velociraptor")
                        && layer.sex().equals(Optional.of(Gender.MALE))
                        && layer.key().equals(VariantLayer.ownSet("yellow"))) {
                    continue;
                }
                Spread spread = measure(species, layer);
                InnerBands bands = InnerBands.of(spread, layer);
                for (Palette palette : layer.palettes()) {
                    if (palette.weight() < COMMON_WEIGHT) {
                        continue;
                    }
                    String where = name(species, layer) + " " + palette;
                    if (!isNearGrey(layer)) {
                        assertHueInside(where, palette.hue(), bands);
                    }
                    assertPercentsInside(where, palette, bands);
                }
            }
        }
    }

    /** Both ends of the saturation and the lightness of one common palette. */
    private static void assertPercentsInside(String where, Palette palette, InnerBands bands) {
        assertRangeInside(
                where + " saturation",
                palette.saturation(),
                bands.saturationCentre(),
                bands.saturationLimits());
        assertRangeInside(
                where + " lightness",
                palette.lightness(),
                bands.lightnessCentre(),
                bands.lightnessLimits());
    }

    /**
     * Walks a hue range degree by degree, upward from its start to its end and across 360 if the
     * end is below the start. A file range never wraps ({@link InclusiveRange} refuses a start
     * above its end), so the walk is the plain one; it still checks every degree if that changes.
     */
    private static void assertHueInside(
            String where, InclusiveRange<Integer> hue, InnerBands bands) {
        int degrees = Math.floorMod(hue.maxInclusive() - hue.minInclusive(), HUE_TURN);
        for (int step = 0; step <= degrees; step++) {
            int degree = (hue.minInclusive() + step) % HUE_TURN;
            int turned = Math.floorMod(degree - bands.hueStart(), HUE_TURN);
            if (turned > bands.hueLimits()[1] + ROUNDING) {
                turned -= HUE_TURN;
            }
            assertTrue(
                    inInnerBand(turned, bands.hueCentre(), bands.hueLimits()),
                    where + " hue " + degree + " outside the inner band");
        }
    }

    private static void assertRangeInside(
            String where, InclusiveRange<Integer> range, double centre, double[] limits) {
        assertTrue(
                inInnerBand(range.minInclusive(), centre, limits)
                        && inInnerBand(range.maxInclusive(), centre, limits),
                where + " outside the inner band");
    }

    /**
     * A layer's centres and limits for the inner band of its common palettes. The hue is turned to
     * start at {@code hueStart}; its limits are the measured spread plus the margin. The saturation
     * limits are the same, or the spread alone for a near-grey layer.
     */
    private record InnerBands(
            int hueStart,
            double hueCentre,
            double[] hueLimits,
            double saturationCentre,
            double[] saturationLimits,
            double lightnessCentre,
            double[] lightnessLimits) {
        static InnerBands of(Spread spread, Palette.Layer layer) {
            Palette.Median median = layer.median().orElseThrow();
            return new InnerBands(
                    spread.hueStart(),
                    Math.floorMod(spread.medianHue() - spread.hueStart(), HUE_TURN),
                    new double[] {
                        spread.turnedHue()[0] - HUE_MARGIN, spread.turnedHue()[1] + HUE_MARGIN
                    },
                    median.saturation(),
                    isNearGrey(layer) ? spread.saturation() : withMargin(spread.saturation()),
                    median.lightness(),
                    withMargin(spread.lightness()));
        }
    }

    @Test
    void theFixedLayersHaveNoPalette() throws IOException {
        for (String species : SPECIES) {
            for (Palette.Layer layer : palettes(species)) {
                String layerName = layer.key().layer();
                assertFalse(
                        FIXED_LAYERS.contains(layerName) || layerName.startsWith("horn"),
                        name(species, layer) + " is a fixed layer");
            }
        }
    }

    @Test
    void theSpeciesFilesStillLoad() throws IOException {
        for (String species : SPECIES) {
            JsonObject json = file(species);
            assertEquals(List.of(), SpeciesValidation.unknownKeys(json), species);
            SpeciesData data = SpeciesData.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
            assertEquals(List.of(), SpeciesValidation.ruleBreaks(data), species);
        }
    }

    /**
     * {@code draft_palettes.py} writes the whole {@code look} block again, so a new draft would
     * drop the tuned factor unseen.
     */
    @Test
    void eachSpeciesFileNamesItsColourRange() throws IOException {
        for (String species : SPECIES) {
            assertTrue(file(species).getAsJsonObject("look").has("colour_range"), species);
        }
    }

    /**
     * The rolls of the lead's palette sheet ({@code tools/palettes/palette_sheet.py}): {@link
     * #SHEET_ROLLS} {@link CloneRoll#rollNatural} rolls per species and sex, written to {@code
     * build/concept/f1.5/palette-rolls.json} as each layer's HSL and the weight of the palette it
     * rolled from, by which the sheet names its tier. One random of seed 1 gives each roll a seed
     * of its own, so no two rolls of the sheet share draws, and the sheet is the same on each run.
     * No shipped class writes them.
     */
    @Test
    void naturalRollsPerSpeciesAndSexAreWrittenForTheSheet() throws IOException {
        RandomSource seeds = RandomSource.create(SHEET_SEED);
        JsonObject all = new JsonObject();
        for (String species : SPECIES) {
            SpeciesData data =
                    SpeciesData.CODEC.parse(JsonOps.INSTANCE, file(species)).getOrThrow();
            JsonObject bySex = new JsonObject();
            for (Gender sex : Gender.values()) {
                JsonArray rolls = new JsonArray();
                for (int i = 0; i < SHEET_ROLLS; i++) {
                    rolls.add(sheetRoll(species, data, sex, seeds.nextLong()));
                }
                bySex.add(sex.name().toLowerCase(Locale.ROOT), rolls);
            }
            all.add(species, bySex);
        }
        Path out = repositoryRoot().resolve("build/concept/f1.5/palette-rolls.json");
        Files.createDirectories(out.getParent());
        Files.writeString(out, all.toString(), StandardCharsets.UTF_8);
    }

    /**
     * One roll of the sheet: each layer's HSL and the weight of its palette. The weight comes from
     * a second run of the roll's draws on a random of the same seed, layer by layer as {@link
     * CloneRoll} draws them; the test fails if that run draws another colour. The sheet draws the
     * base set, so it gets the layers of that set only.
     */
    private static JsonObject sheetRoll(String species, SpeciesData data, Gender sex, long seed) {
        Map<VariantLayer, LayerColour> rolled =
                CloneRoll.rollNatural(data, sex, RandomSource.create(seed));
        RandomSource replay = RandomSource.create(seed);
        Set<String> onTheSheet = colourLayers(species, SkinSets.BASE, sex);
        JsonObject roll = new JsonObject();
        int replayed = 0;
        for (Palette.Layer layer : data.look().palettes()) {
            if (!layer.isFor(sex) || layer.palettes().isEmpty()) {
                continue;
            }
            Palette picked = Palette.pick(layer.palettes(), replay).orElseThrow();
            LayerColour colour = picked.roll(replay, layer.centre(), data.look().colourRange());
            assertEquals(rolled.get(layer.key()), colour, "the replay of " + layer.key());
            JsonArray value = hslArray(colour);
            // Two joined common palettes are still the common tier of the sheet.
            value.add(Math.min(picked.weight(), COMMON_WEIGHT));
            replayed++;
            if (layer.key().variant().isEmpty() && onTheSheet.contains(layer.key().layer())) {
                roll.add(layer.key().layer(), value);
            }
        }
        assertFalse(roll.isEmpty(), sex + " rolled no colour");
        assertEquals(rolled.size(), replayed, "layers rolled against layers replayed");
        return roll;
    }

    private static JsonArray hslArray(LayerColour colour) {
        Palette.Hsl hsl = Palette.hslOf(colour.rgb());
        JsonArray array = new JsonArray();
        array.add(hsl.hue());
        array.add(hsl.saturation());
        array.add(hsl.lightness());
        return array;
    }

    /** The folder with {@code settings.gradle}: Gradle runs a module's tests in the module. */
    private static Path repositoryRoot() {
        Path folder = Path.of("").toAbsolutePath();
        while (folder != null && !Files.exists(folder.resolve("settings.gradle"))) {
            folder = folder.getParent();
        }
        assertNotNull(folder, "no settings.gradle above the test's working folder");
        return folder;
    }

    private static List<Palette.Layer> palettes(String species) throws IOException {
        return look(species).palettes();
    }

    private static SpeciesData.Look look(String species) throws IOException {
        return SpeciesData.CODEC.parse(JsonOps.INSTANCE, file(species)).getOrThrow().look();
    }

    /** The entry of one sex for a layer of the animal's own set. */
    private static Palette.Layer layer(SpeciesData.Look look, Gender sex, String name) {
        return look.palettes().stream()
                .filter(entry ->
                        entry.sex().equals(Optional.of(sex))
                                && entry.key().equals(VariantLayer.ownSet(name)))
                .findFirst()
                .orElseThrow(() -> new AssertionError("no palettes of " + sex + " " + name));
    }

    /** Whether a layer follows the near-grey rules: the script decides by the median it records. */
    private static boolean isNearGrey(Palette.Layer layer) {
        return layer.median().orElseThrow().saturation() < GREY_SATURATION;
    }

    private static JsonObject file(String species) throws IOException {
        InputStream stream =
                SpeciesPalettesTest.class.getResourceAsStream(
                        "/data/projectnublar/species/" + species + ".json");
        assertNotNull(stream, species + " species file is not on the test class path");
        try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            return GsonHelper.parse(reader);
        }
    }

    private static String name(String species, Palette.Layer layer) {
        return species
                + " "
                + layer.sex().map(Gender::name).orElse("both")
                + " "
                + (layer.key().variant().isEmpty() ? "" : layer.key().variant() + "/")
                + layer.key().layer();
    }

    /** A measured spread plus the percent margin, inside 0 to 100. */
    private static double[] withMargin(double[] spread) {
        return new double[] {
            Math.max(0, spread[0] - PERCENT_MARGIN),
            Math.min(MAX_PERCENT, spread[1] + PERCENT_MARGIN)
        };
    }

    /**
     * Whether a value lies within {@link #COMMON_SHARE} of the way from the centre to each limit,
     * give or take {@link #ROUNDING}; the centre is held inside the limits, as the script holds it.
     */
    private static boolean inInnerBand(double value, double centre, double[] limits) {
        double held = Math.clamp(centre, limits[0], limits[1]);
        return value >= held - COMMON_SHARE * (held - limits[0]) - ROUNDING
                && value <= held + COMMON_SHARE * (limits[1] - held) + ROUNDING;
    }

    private static boolean inside(int value, double[] range, int margin) {
        return value >= range[0] - margin - ROUNDING && value <= range[1] + margin + ROUNDING;
    }

    /** The layer's spread, measured as the draft script does. */
    private static Spread measure(String species, Palette.Layer layer) throws IOException {
        Gender sex = layer.sex().orElseThrow();
        SkinSet set = SkinSets.resolve(sets(species), layer.key().variant());
        assertEquals(layer.key().variant(), set.id(), name(species, layer) + " is of no set");
        Identifier model = modelOf(set);
        if (fittedOnly(species, set, sex).contains(layer.key().layer())) {
            List<@Nullable Identifier> others = otherModels(species, set);
            assertEquals(1, others.size(), name(species, layer) + " has a file for two models");
            model = others.getFirst();
        }
        String file = LayerTextures.fileOf(species, set, model, sex, layer.key().layer());
        // Two sexes can share a file and still have models, or layers over the base, of their own.
        String key = file + " " + sex;
        Spread known = measured.get(key);
        if (known == null) {
            known = spreadOf(ownTexels(species, set, model, sex, layer.key().layer()));
            measured.put(key, known);
        }
        return known;
    }

    private static List<SkinSet> sets(String species) throws IOException {
        List<SkinSet> known = skinSets.get(species);
        if (known == null) {
            known =
                    SkinSets.of(
                            SpeciesData.CODEC.parse(JsonOps.INSTANCE, file(species)).getOrThrow());
            skinSets.put(species, known);
        }
        return known;
    }

    /** The model of a set; null for the model of the species. */
    private static @Nullable Identifier modelOf(SkinSet set) {
        return set.model().map(SkinModel::files).orElse(null);
    }

    /** The models of the other sets of the species. A null entry is the model of the species. */
    private static List<@Nullable Identifier> otherModels(String species, SkinSet set)
            throws IOException {
        List<@Nullable Identifier> models = new ArrayList<>();
        for (SkinSet other : sets(species)) {
            Identifier model = modelOf(other);
            if (!Objects.equals(model, modelOf(set)) && !models.contains(model)) {
                models.add(model);
            }
        }
        return models;
    }

    private static List<SpeciesLayers.Layer> fitted(
            String species, SkinSet set, @Nullable Identifier model, Gender sex) {
        return SpeciesLayers.fitted(Constants.modLoc(species), set, model, sex);
    }

    /** The rows of a set that have a file for the model of another set. */
    private static List<SpeciesLayers.Layer> fittedRows(String species, SkinSet set, Gender sex)
            throws IOException {
        List<SpeciesLayers.Layer> rows = new ArrayList<>();
        for (Identifier model : otherModels(species, set)) {
            rows.addAll(fitted(species, set, model, sex));
        }
        return rows;
    }

    /** The layers that a set has for the model of another set, and not for its own. */
    private static Set<String> fittedOnly(String species, SkinSet set, Gender sex)
            throws IOException {
        Set<String> names = new TreeSet<>();
        fittedRows(species, set, sex).forEach(row -> names.add(row.name()));
        names.removeAll(colourLayers(species, set.id(), sex));
        return names;
    }

    /**
     * The texels of a layer that draw, as {@code texels} of the script gives them: alpha 0.1 and up
     * and on a face of the sex's model. A texel of the base that another layer repeats, solid and
     * in the same colour, is that layer's paint and left out: {@code base.png} of the Velociraptor
     * is the whole painted animal, and its layers are cut from it (F1.5b Task 17). For a skin set
     * beside the base set, {@code tools/skins/set_palettes.py} drafted the palettes: it leaves out
     * the paint of the colour layers only.
     */
    private static int[] ownTexels(
            String species, SkinSet set, @Nullable Identifier model, Gender sex, String layer)
            throws IOException {
        LayerTextures.Texture texture =
                LayerTextures.read(LayerTextures.fileOf(species, set, model, sex, layer));
        int[] argb = texture.argb();
        boolean[] own =
                LayerTextures.onModel(species, model, sex, texture.width(), texture.height());
        if (layer.equals(BaseSpecies.BASE_LAYER)) {
            for (SpeciesLayers.Layer other : table(species, set.id(), sex)) {
                boolean isLeftOut = set.id().isEmpty() || other.kind() != SpeciesLayers.Kind.DETAIL;
                if (!other.name().equals(layer) && isLeftOut) {
                    String file = LayerTextures.fileOf(species, set, model, sex, other.name());
                    int[] above = LayerTextures.read(file).argb();
                    for (int i = 0; i < argb.length; i++) {
                        boolean isRepeated =
                                ARGB.alpha(above[i]) == SOLID
                                        && (above[i] & LayerColour.MAX_RGB)
                                                == (argb[i] & LayerColour.MAX_RGB);
                        own[i] &= !isRepeated;
                    }
                }
            }
        }
        return IntStream.range(0, argb.length)
                .filter(i -> own[i] && ARGB.alpha(argb[i]) >= MIN_ALPHA)
                .map(i -> argb[i])
                .toArray();
    }

    private static Spread spreadOf(int[] alphaKept) {
        double[] hue = new double[alphaKept.length];
        double[] saturation = new double[alphaKept.length];
        double[] lightness = new double[alphaKept.length];
        for (int i = 0; i < alphaKept.length; i++) {
            Palette.Hsl hsl = Palette.hslOf(alphaKept[i]);
            hue[i] = hsl.hue();
            saturation[i] = hsl.saturation();
            lightness[i] = hsl.lightness();
        }
        int start = widestGapEnd(hue);
        double[] turned =
                Arrays.stream(hue).map(h -> Math.floorMod((int) h - start, HUE_TURN)).toArray();
        int medianHue = Math.floorMod(Math.round((float) median(turned)) + start, HUE_TURN);
        return new Spread(
                start,
                spread(turned),
                spread(saturation),
                spread(lightness),
                medianHue,
                meanHue(alphaKept),
                median(saturation),
                median(lightness));
    }

    /**
     * The mean hue of the texels on the hue circle, degrees, as {@code mean_hue} of the script.
     * Each texel is weighted by its chroma, its largest channel less its smallest. The HSL
     * saturation would not do: an almost white texel can have a high one, and shows no colour.
     */
    private static double meanHue(int[] texels) {
        double x = 0;
        double y = 0;
        for (int texel : texels) {
            double angle = LayerTint.hueOf(texel) * 2 * Math.PI;
            int red = ARGB.red(texel);
            int green = ARGB.green(texel);
            int blue = ARGB.blue(texel);
            int chroma =
                    Math.max(red, Math.max(green, blue)) - Math.min(red, Math.min(green, blue));
            x += chroma * Math.cos(angle);
            y += chroma * Math.sin(angle);
        }
        return Math.toDegrees(Math.atan2(y, x));
    }

    /**
     * The colour layers of a species for one sex, from the layer table ({@link SpeciesLayers}):
     * {@code base} and every layer of the skin set that is not a detail layer.
     */
    private static Set<String> colourLayers(String species, String set, Gender sex) {
        Set<String> colour = new TreeSet<>(Set.of(BaseSpecies.BASE_LAYER));
        for (SpeciesLayers.Layer layer : table(species, set, sex)) {
            if (layer.kind() != SpeciesLayers.Kind.DETAIL) {
                colour.add(layer.name());
            }
        }
        return colour;
    }

    /** The layers of a skin set for one sex that the species file gives palettes. */
    private static Set<String> layersWithPalettes(String species, String set, Gender sex)
            throws IOException {
        Set<String> names = new TreeSet<>();
        for (Palette.Layer layer : palettes(species)) {
            if (layer.key().variant().equals(set)
                    && layer.isFor(sex)
                    && !layer.palettes().isEmpty()) {
                names.add(layer.key().layer());
            }
        }
        return names;
    }

    private static List<SpeciesLayers.Layer> table(String species, String set, Gender sex) {
        return SpeciesLayers.of(Constants.modLoc(species), set, sex);
    }

    /** The first hue after the widest empty arc of the wheel: no part of the layer crosses it. */
    private static int widestGapEnd(double[] hues) {
        TreeSet<Integer> present = new TreeSet<>();
        for (double h : hues) {
            present.add((int) h);
        }
        Integer[] sorted = present.toArray(Integer[]::new);
        int best = 0;
        int bestGap = -1;
        for (int i = 0; i < sorted.length; i++) {
            int next = i + 1 < sorted.length ? sorted[i + 1] : sorted[0] + HUE_TURN;
            if (next - sorted[i] > bestGap) {
                bestGap = next - sorted[i];
                best = (i + 1) % sorted.length;
            }
        }
        return sorted[best];
    }

    /** The 10th and 90th percentile, with linear interpolation as numpy's default. */
    private static double[] spread(double[] values) {
        double[] sorted = values.clone();
        Arrays.sort(sorted);
        return new double[] {
            percentile(sorted, LOW_PERCENTILE), percentile(sorted, HIGH_PERCENTILE)
        };
    }

    private static double median(double[] values) {
        double[] sorted = values.clone();
        Arrays.sort(sorted);
        return percentile(sorted, MEDIAN_PERCENTILE);
    }

    private static double percentile(double[] sorted, double percent) {
        double index = percent / 100 * (sorted.length - 1);
        int below = (int) Math.floor(index);
        int above = Math.min(below + 1, sorted.length - 1);
        return sorted[below] + (sorted[above] - sorted[below]) * (index - below);
    }

    /** A layer's measured spread; the hue as an arc that starts at {@code hueStart}. */
    private record Spread(
            int hueStart,
            double[] turnedHue,
            double[] saturation,
            double[] lightness,
            int medianHue,
            double meanHue,
            double medianSaturation,
            double medianLightness) {
        /**
         * Whether a hue is inside the arc plus the margin; the margin may reach below its start.
         */
        boolean hueInside(int hue) {
            int turned = Math.floorMod(hue - hueStart, HUE_TURN);
            int belowStart = turned - HUE_TURN;
            return inside(turned, turnedHue, HUE_MARGIN)
                    || inside(belowStart, turnedHue, HUE_MARGIN);
        }

        @Override
        public String toString() {
            return "hue from "
                    + hueStart
                    + " +"
                    + Arrays.toString(turnedHue)
                    + ", saturation "
                    + Arrays.toString(saturation)
                    + ", lightness "
                    + Arrays.toString(lightness)
                    + ", median hue "
                    + medianHue
                    + ", mean hue "
                    + meanHue
                    + ", median saturation "
                    + medianSaturation
                    + ", median lightness "
                    + medianLightness;
        }
    }
}
