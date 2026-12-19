package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.IntStream;
import javax.imageio.ImageIO;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.InclusiveRange;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.Test;

/**
 * The natural colour palettes of the six shipped species files (F1.5 Task 8b, D572, D587), read
 * through the codec. Each colour layer of each sex has its own palettes, and every range lies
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
                    "brachiosaurus");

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
                    "frillsred");

    private static final int SHEET_ROLLS = 10;
    private static final long SHEET_SEED = 1;
    private static final int MIN_PALETTES = 5;
    private static final int MAX_PALETTES = 7;
    private static final double LOW_PERCENTILE = 10;
    private static final double HIGH_PERCENTILE = 90;
    private static final int HUE_TURN = 360;

    /** The other gender's crest bone, which {@code DinosaurRenderer} hides (Brachiosaurus only). */
    private static final Map<String, String> HIDDEN_CREST =
            Map.of("male", "crestFemale1", "female", "crestMale1");

    /** entityTranslucent discards a texel below alpha 0.1. */
    private static final int MIN_ALPHA = 26;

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

    /**
     * The colour window lists a layer by its palettes ({@link EditRules#colourLayers}), so each
     * colour layer of the layer table has an entry for each sex that draws it, and no other layer
     * has one.
     */
    @Test
    void everyColourLayerOfTheTableHasPalettes() throws IOException {
        for (String species : SPECIES) {
            List<Palette.Layer> layers = palettes(species);
            for (Gender sex : Gender.values()) {
                Set<String> withPalettes = new TreeSet<>();
                for (Palette.Layer layer : layers) {
                    if (layer.isFor(sex) && !layer.palettes().isEmpty()) {
                        withPalettes.add(layer.key().layer());
                    }
                }
                assertEquals(colourLayers(species, sex), withPalettes, species + " " + sex);
            }
        }
    }

    /**
     * The blue of the male Brachiosaurus drew fixed before F1.5b Task 17. The test above cannot see
     * that: it only compares the files with the table, and both lacked the blue.
     */
    @Test
    void theMaleBrachiosaurusBlueIsAColourLayer() throws IOException {
        assertTrue(colourLayers("brachiosaurus", Gender.MALE).contains("blue"), "the layer table");
        assertFalse(
                layer(look("brachiosaurus"), Gender.MALE, "blue").palettes().isEmpty(),
                "the species file");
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
    void theSixSpeciesFilesStillLoad() throws IOException {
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
                    rolls.add(sheetRoll(data, sex, seeds.nextLong()));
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
     * CloneRoll} draws them; the test fails if that run draws another colour.
     */
    private static JsonObject sheetRoll(SpeciesData data, Gender sex, long seed) {
        Map<VariantLayer, LayerColour> rolled =
                CloneRoll.rollNatural(data, sex, RandomSource.create(seed));
        RandomSource replay = RandomSource.create(seed);
        JsonObject roll = new JsonObject();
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
            roll.add(layer.key().layer(), value);
        }
        assertFalse(roll.isEmpty(), sex + " rolled no colour");
        assertEquals(rolled.size(), roll.size(), "layers rolled against layers replayed");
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
        String sex = layer.sex().orElseThrow().name().toLowerCase(Locale.ROOT);
        String path = texturePath(species, sex, layer.key().layer());
        BufferedImage image;
        try (InputStream stream = SpeciesPalettesTest.class.getResourceAsStream(path)) {
            assertNotNull(stream, path + " is not on the test class path");
            image = ImageIO.read(stream);
        }
        int width = image.getWidth();
        int[] argb = image.getRGB(0, 0, width, image.getHeight(), null, 0, width);
        boolean[] onModel = modelTexels(species, sex, width, image.getHeight());
        int[] alphaKept =
                IntStream.range(0, argb.length)
                        .filter(i -> onModel[i] && argb[i] >>> 24 >= MIN_ALPHA)
                        .map(i -> argb[i])
                        .toArray();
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
     * Whether each texel of a layer texture (row by row) lies on a face of the sex's model, as
     * {@code uv_mask} of the script reads the geo: the male T. rex geo for the male, the other
     * gender's crest left out. A texel that no face uses never draws.
     */
    private static boolean[] modelTexels(String species, String sex, int width, int height)
            throws IOException {
        JsonObject geo = geo(species, sex);
        JsonObject description = geo.getAsJsonObject("description");
        double scaleX = (double) width / GsonHelper.getAsInt(description, "texture_width");
        double scaleY = (double) height / GsonHelper.getAsInt(description, "texture_height");
        JsonArray bones = geo.getAsJsonArray("bones");
        Set<String> hidden = boneAndBelow(bones, HIDDEN_CREST.get(sex));
        boolean[] onModel = new boolean[width * height];
        for (JsonElement element : bones) {
            JsonObject bone = element.getAsJsonObject();
            if (hidden.contains(GsonHelper.getAsString(bone, "name"))) {
                continue;
            }
            for (JsonElement cube : GsonHelper.getAsJsonArray(bone, "cubes", new JsonArray())) {
                for (double[] rect : faceRects(cube.getAsJsonObject())) {
                    mark(onModel, width, rect, scaleX, scaleY);
                }
            }
        }
        return onModel;
    }

    /**
     * Marks the texels under one face rectangle {u, v, width, height} (geo pixels, scaled to the
     * texture): every texel that the rectangle touches, as the script's floor and ceiling.
     */
    private static void mark(
            boolean[] onModel, int width, double[] rect, double scaleX, double scaleY) {
        int height = onModel.length / width;
        int left = Math.max(0, (int) Math.floor(Math.min(rect[0], rect[0] + rect[2]) * scaleX));
        int right = Math.min(width, (int) Math.ceil(Math.max(rect[0], rect[0] + rect[2]) * scaleX));
        int top = Math.max(0, (int) Math.floor(Math.min(rect[1], rect[1] + rect[3]) * scaleY));
        int bottom =
                Math.min(height, (int) Math.ceil(Math.max(rect[1], rect[1] + rect[3]) * scaleY));
        for (int y = top; y < bottom; y++) {
            Arrays.fill(onModel, y * width + left, y * width + Math.max(left, right), true);
        }
    }

    /**
     * The colour layers of a species for one sex, from the layer table ({@link SpeciesLayers}):
     * {@code base} and every layer of the own set that is not a detail layer.
     */
    private static Set<String> colourLayers(String species, Gender sex) {
        Set<String> colour = new TreeSet<>(Set.of(BaseSpecies.BASE_LAYER));
        for (SpeciesLayers.Layer layer :
                SpeciesLayers.of(
                        Identifier.fromNamespaceAndPath("projectnublar", species),
                        VariantLayer.OWN_SET,
                        sex)) {
            if (layer.kind() != SpeciesLayers.Kind.DETAIL) {
                colour.add(layer.name());
            }
        }
        return colour;
    }

    private static String texturePath(String species, String sex, String layer) {
        return "/assets/projectnublar/textures/entity/"
                + species
                + "/"
                + sex
                + "/"
                + layer
                + ".png";
    }

    /** The sex's geometry: {@code <species>_male.geo.json} for a male when there is one. */
    private static JsonObject geo(String species, String sex) throws IOException {
        String folder = "/assets/projectnublar/geckolib/models/entity/" + species;
        URL male =
                "male".equals(sex)
                        ? SpeciesPalettesTest.class.getResource(folder + "_male.geo.json")
                        : null;
        URL url = male != null ? male : SpeciesPalettesTest.class.getResource(folder + ".geo.json");
        assertNotNull(url, folder + ".geo.json is not on the test class path");
        try (Reader reader = new InputStreamReader(url.openStream(), StandardCharsets.UTF_8)) {
            return GsonHelper.parse(reader)
                    .getAsJsonArray("minecraft:geometry")
                    .get(0)
                    .getAsJsonObject();
        }
    }

    /** The names of a bone and of every bone under it. */
    private static Set<String> boneAndBelow(JsonArray bones, String root) {
        Set<String> names = new HashSet<>(Set.of(root));
        boolean grew = true;
        while (grew) {
            grew = false;
            for (JsonElement element : bones) {
                JsonObject bone = element.getAsJsonObject();
                if (bone.has("parent") && names.contains(GsonHelper.getAsString(bone, "parent"))) {
                    grew |= names.add(GsonHelper.getAsString(bone, "name"));
                }
            }
        }
        return names;
    }

    /**
     * The texture rectangles {u, v, width, height} of a cube's faces, in geo pixels: its per-face
     * UV, or the six faces of box UV.
     */
    private static List<double[]> faceRects(JsonObject cube) {
        JsonElement uv = cube.get("uv");
        if (uv.isJsonObject()) {
            List<double[]> rects = new ArrayList<>();
            for (Map.Entry<String, JsonElement> face : uv.getAsJsonObject().entrySet()) {
                JsonObject faceUv = face.getValue().getAsJsonObject();
                double[] at = doubles(faceUv.getAsJsonArray("uv"));
                double[] size = doubles(faceUv.getAsJsonArray("uv_size"));
                rects.add(new double[] {at[0], at[1], size[0], size[1]});
            }
            return rects;
        }
        double[] at = doubles(uv.getAsJsonArray());
        double[] size = doubles(cube.getAsJsonArray("size"));
        double u = at[0];
        double v = at[1];
        double w = size[0];
        double h = size[1];
        double d = size[2];
        return List.of(
                new double[] {u, v + d, d, h},
                new double[] {u + d, v + d, w, h},
                new double[] {u + d + w, v + d, d, h},
                new double[] {u + 2 * d + w, v + d, w, h},
                new double[] {u + d, v, w, d},
                new double[] {u + d + w, v, w, d});
    }

    private static double[] doubles(JsonArray array) {
        double[] values = new double[array.size()];
        for (int i = 0; i < values.length; i++) {
            values[i] = array.get(i).getAsDouble();
        }
        return values;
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
