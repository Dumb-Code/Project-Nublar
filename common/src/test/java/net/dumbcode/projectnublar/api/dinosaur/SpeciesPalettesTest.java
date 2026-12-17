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
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.MatchResult;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.IntStream;
import javax.imageio.ImageIO;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.InclusiveRange;
import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.Test;

/**
 * The natural colour palettes of the six shipped species files (F1.5 Task 8b, D572, D587), read
 * through the codec. Each colour layer of each sex has its own palettes, and every range lies
 * inside the 10th to 90th percentile spread of the layer's own texture plus a small margin, as
 * {@code tools/palettes/draft_palettes.py} measures it: the texels that draw, alpha 0.1 and up and
 * on a face of the sex's model.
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
                    "blue",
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

    /** A put into the renderer's layer lists: a male-only list, and the species. */
    private static final Pattern REGISTRY_PUT =
            Pattern.compile("(MALE_)?LAYER_REGISTRY\\.put\\(EntityInit\\.(\\w+)\\.get\\(\\)");

    /** One layer of a list: its name and its basic layer, -1 for a fixed layer. */
    private static final Pattern DINO_LAYER =
            Pattern.compile("new DinoLayer\\(\"([^\"]+)\",\\s*(-?\\d+)");

    private static final String REGISTRY_END =
            "private static List<DinoLayer> withTriceratopsHorns";

    private static final String FIXED_BASIC_LAYER = "-1";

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
     * A layer whose median saturation is below this is near-grey, as {@code GREY_SATURATION} of
     * {@code draft_palettes.py}: a controller default, tuned in playtest.
     */
    private static final int GREY_SATURATION = 12;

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

    private static final int COMMON_WEIGHT = 40;

    /** How far a common palette reaches: this share of the way from the median to each limit. */
    private static final double COMMON_SHARE = 0.15;

    private static final int MAX_PERCENT = 100;

    @Test
    void everyEditableLayerOfEachSpeciesHasFiveToSevenPalettes() throws IOException {
        Map<String, Map<String, Set<String>>> colourLayers = rendererColourLayers();
        for (String species : SPECIES) {
            List<Palette.Layer> layers = palettes(species);
            for (Gender sex : Gender.values()) {
                String sexName = sex.name().toLowerCase(Locale.ROOT);
                for (String layerName : colourLayers.get(species).get(sexName)) {
                    // A layer with no texture for this sex draws nothing, so it has no colour.
                    if (SpeciesPalettesTest.class.getResource(
                                    texturePath(species, sexName, layerName))
                            == null) {
                        continue;
                    }
                    assertTrue(
                            layers.stream()
                                    .anyMatch(layer ->
                                            layer.sex().equals(Optional.of(sex))
                                                    && layer.key().layer().equals(layerName)),
                            species + " " + sex + " " + layerName + " has no palettes");
                }
            }
            for (Palette.Layer layer : layers) {
                int count = layer.palettes().size();
                assertTrue(
                        count >= MIN_PALETTES && count <= MAX_PALETTES,
                        name(species, layer) + " has " + count + " palettes");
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
                    for (int hue = palette.hue().minInclusive();
                            hue <= palette.hue().maxInclusive();
                            hue++) {
                        assertTrue(
                                spread.hueInside(hue),
                                where + " hue " + hue + " outside " + spread);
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

    /**
     * The lead's "grey layers keep own hue" (2026-12-11): the hue of a near-grey layer is noise, so
     * each of its palettes keeps the layer's median hue as one value, and its measured saturation
     * with no margin. Only the lightness rolls.
     */
    @Test
    void aNearGreyLayerKeepsItsMedianHueAndItsMeasuredSaturation() throws IOException {
        for (String species : SPECIES) {
            for (Palette.Layer layer : palettes(species)) {
                Spread spread = measure(species, layer);
                if (spread.medianSaturation() >= GREY_SATURATION) {
                    continue;
                }
                for (Palette palette : layer.palettes()) {
                    String where = name(species, layer) + " " + palette;
                    int hue = palette.hue().minInclusive();
                    assertEquals(hue, palette.hue().maxInclusive(), where + " rolls its hue");
                    int off = Math.floorMod(hue - spread.medianHue(), HUE_TURN);
                    assertTrue(
                            Math.min(off, HUE_TURN - off) <= ROUNDING,
                            where + " hue is not the median " + spread.medianHue());
                    assertTrue(
                            inside(palette.saturation().minInclusive(), spread.saturation(), 0)
                                    && inside(
                                            palette.saturation().maxInclusive(),
                                            spread.saturation(),
                                            0),
                            where + " saturation outside " + spread);
                }
            }
        }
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

    @Test
    void eachLayerHasTwoCommonTwoUncommonAndTwoRarePalettes() throws IOException {
        for (String species : SPECIES) {
            for (Palette.Layer layer : palettes(species)) {
                List<Integer> weights =
                        layer.palettes().stream().map(Palette::weight).sorted().toList();
                assertEquals(TIER_WEIGHTS, weights, name(species, layer) + " weights");
            }
        }
    }

    /**
     * Most rolls stay near the normal look (the lead, round 2): every channel of a common palette
     * lies within {@link #COMMON_SHARE} of the way from the layer's median to that channel's limit,
     * so a re-draft cannot widen the common palettes unseen. The hue limits are the measured spread
     * plus the margin; the saturation limits the same, or the spread alone for a near-grey layer.
     */
    @Test
    void theCommonPalettesStayInTheInnerBandAroundTheMedian() throws IOException {
        for (String species : SPECIES) {
            for (Palette.Layer layer : palettes(species)) {
                InnerBands bands = InnerBands.of(measure(species, layer), layer);
                for (Palette palette : layer.palettes()) {
                    if (palette.weight() == COMMON_WEIGHT) {
                        assertCommonPaletteInside(
                                name(species, layer) + " " + palette, palette, bands);
                    }
                }
            }
        }
    }

    /** Every hue degree and both ends of the saturation and lightness of one common palette. */
    private static void assertCommonPaletteInside(String where, Palette palette, InnerBands bands) {
        assertHueInside(where, palette.hue(), bands);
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
            boolean grey = spread.medianSaturation() < GREY_SATURATION;
            return new InnerBands(
                    spread.hueStart(),
                    Math.floorMod(spread.medianHue() - spread.hueStart(), HUE_TURN),
                    new double[] {
                        spread.turnedHue()[0] - HUE_MARGIN, spread.turnedHue()[1] + HUE_MARGIN
                    },
                    median.saturation(),
                    grey ? spread.saturation() : withMargin(spread.saturation()),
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
     * rolled from. One random of seed 1 gives each roll a seed of its own, so no two rolls of the
     * sheet share draws, and the sheet is the same on each run. No shipped class writes them.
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
            value.add(picked.weight());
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
        return SpeciesData.CODEC
                .parse(JsonOps.INSTANCE, file(species))
                .getOrThrow()
                .look()
                .palettes();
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
                median(saturation),
                median(lightness));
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
     * Each species' colour layers per sex, from the renderer's lists in {@code
     * CommonClientClass.java}, as {@code draft_palettes.py} reads them: the list {@code
     * LAYER_REGISTRY} for both sexes, {@code MALE_LAYER_REGISTRY} for the male where a species has
     * one; every layer whose basic layer is not -1, and {@code base}.
     */
    private static Map<String, Map<String, Set<String>>> rendererColourLayers() throws IOException {
        String source =
                Files.readString(
                        repositoryRoot()
                                .resolve(
                                        "common/src/main/java/net/dumbcode/projectnublar/client/"
                                                + "CommonClientClass.java"));
        List<MatchResult> puts = REGISTRY_PUT.matcher(source).results().toList();
        Map<String, Map<String, Set<String>>> lists = new HashMap<>();
        for (int i = 0; i < puts.size(); i++) {
            MatchResult put = puts.get(i);
            int end = i + 1 < puts.size() ? puts.get(i + 1).start() : source.indexOf(REGISTRY_END);
            Set<String> colour = new TreeSet<>(Set.of("base"));
            Matcher layer = DINO_LAYER.matcher(source.substring(put.end(), end));
            while (layer.find()) {
                if (!FIXED_BASIC_LAYER.equals(layer.group(2))) {
                    colour.add(layer.group(1));
                }
            }
            String species = put.group(2).toLowerCase(Locale.ROOT);
            List<String> sexes = put.group(1) != null ? List.of("male") : List.of("male", "female");
            for (String sex : sexes) {
                lists.computeIfAbsent(species, key -> new HashMap<>()).put(sex, colour);
            }
        }
        return lists;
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
                    + ", median saturation "
                    + medianSaturation
                    + ", median lightness "
                    + medianLightness;
        }
    }
}
