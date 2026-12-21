package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.dumbcode.projectnublar.Constants;
import net.minecraft.resources.Identifier;
import net.minecraft.util.InclusiveRange;
import org.junit.jupiter.api.Test;

/**
 * {@link SpeciesData#CODEC} reads and writes a species file (engineering backlog M0.B00 "Species
 * data"): every key survives a round trip, a missing required key fails, and a {@code _basis}
 * note is not a field.
 */
class SpeciesDataCodecTest {
    private static final double DELTA = 1e-9;
    /** The names of the six shipped species files. */
    static final List<String> SHIPPED = List.of("tyrannosaurus_rex", "velociraptor",
            "dilophosaurus", "gallimimus", "triceratops", "brachiosaurus");

    /** The record of one of the {@link #SHIPPED} files. */
    static SpeciesData shipped(String species) {
        String path = "/data/projectnublar/species/" + species + ".json";
        try (var stream = SpeciesDataCodecTest.class.getResourceAsStream(path)) {
            assertNotNull(stream, path + " is not on the test class path");
            Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8);
            return parse(JsonParser.parseReader(reader).getAsJsonObject()).getOrThrow();
        } catch (IOException e) {
            throw new UncheckedIOException(path, e);
        }
    }

    /**
     * {@link #full()} with two more colour layers, a colour family and a link, the only keys that
     * it leaves out.
     */
    static SpeciesData withColourGroups() {
        JsonObject json = toJson(full());
        JsonObject look = json.getAsJsonObject("look");
        look.getAsJsonArray("palettes").addAll(JsonParser.parseString("""
                [{"layer": "belly", "median": {"saturation": 30, "lightness": 70},
                  "palettes": [{"hue": [30, 40], "saturation": [25, 35], "lightness": [64, 76]}]},
                 {"layer": "chin", "median": {"saturation": 30, "lightness": 70},
                  "palettes": [{"hue": [30, 40], "saturation": [25, 35], "lightness": [60, 80]}]}]
                """).getAsJsonArray());
        look.add("colour_families", JsonParser.parseString("""
                [{"lead": "body", "members": ["belly"], "chance": 0.8, "hue_span": 20}]"""));
        look.add("colour_links", JsonParser.parseString("""
                [{"lead": "belly", "follower": "chin"}]"""));
        return parse(json).getOrThrow();
    }

    /**
     * A record with every key set, the optional ones included, but for the colour groups of
     * {@link #withColourGroups()}. The numbers are test values only, mostly the Tyrannosaurus row
     * of the M0.B00 table.
     */
    static SpeciesData full() {
        return new SpeciesData(
                Constants.modLoc("tyrannosaurus_rex"),
                Optional.of("tyrannosauridae"),
                new SpeciesData.Stats(155, Optional.of(15), 16, 12, 0.5, 203, 80, 70),
                new SpeciesData.Group(1, 2, new SpeciesData.DominanceWeights(0.5, 0.3, 0.2)),
                new SpeciesData.Breeding(12, 24, 0.06, 0.75, 30),
                new SpeciesData.Growth(45, 4.0, Optional.of(3.78), Optional.of(6.0),
                        new SpeciesData.YoungSizeRatios(0.08, 0.32),
                        Optional.of(new SpeciesData.GenderSizeWeights(1.0, 1.1))),
                new SpeciesData.Behaviour(ActivityWindow.CATHEMERAL,
                        List.of(new SleepWindow(16000, 21000), new SleepWindow(7000, 9000)),
                        List.of(new SleepWindow(3000, 5000)),
                        6000, 50, SpeciesData.FleeOrStand.STANDS_OR_RETREATS, 10, 3, 4,
                        Optional.of("hyper_intelligence"), 10,
                        Optional.of(32.0), Optional.of(120.0), Optional.of(3.5)),
                new SpeciesData.Diet(Constants.modLoc("tyrannosaurus_rex"),
                        Map.of("ceratopsidae", 0.4, "hadrosauridae", 0.6)),
                new SpeciesData.Fossil("cretaceous", Optional.of(40), Optional.of(75),
                        Map.of("desert", 75, "plains", 35), Optional.of("biped"),
                        Optional.of(0.05)),
                new SpeciesData.Movement(Optional.of(2.0), Optional.of(6.0), Optional.of(4.0)),
                new SpeciesData.Look(Optional.of(Constants.modLoc("tyrannosaurus")), 0xE8D8C0,
                        List.of(new SpeciesData.Variant("plain", "desert", "rex_plain")),
                        List.of(new Palette.Layer(VariantLayer.ownSet("body"), Optional.empty(),
                                        List.of(new Palette(new InclusiveRange<>(20, 40),
                                                new InclusiveRange<>(20, 30),
                                                new InclusiveRange<>(26, 34), 7)),
                                        Optional.empty(),
                                        Optional.of(new Palette.Median(28.7F, 33.5F))),
                                new Palette.Layer(VariantLayer.ownSet("outline"), List.of(),
                                        Optional.of(new Palette.Offset("body", -10, 0, -8)))),
                        1.6),
                new SpeciesData.CarriedOver(5.0, 5.0, 7, 3, 2.0, 0.6, 0.4, true, 50, 100, 100, 80,
                        10, 100, 10));
    }

    /** The species file form of {@code data}. */
    static JsonObject toJson(SpeciesData data) {
        return SpeciesData.CODEC.encodeStart(JsonOps.INSTANCE, data).getOrThrow().getAsJsonObject();
    }

    /** {@code json} read as a species file. */
    static DataResult<SpeciesData> parse(JsonObject json) {
        return SpeciesData.CODEC.parse(JsonOps.INSTANCE, json);
    }

    @Test
    void eggTintReadsAndDefaultsToWhite() {
        JsonObject json = toJson(full());
        JsonObject look = json.getAsJsonObject("look");
        assertTrue("#E8D8C0".equalsIgnoreCase(look.get("egg_tint").getAsString()));
        look.addProperty("egg_tint", "#1234ab");
        assertEquals(0x1234AB, parse(json).getOrThrow().look().eggTint());
        look.addProperty("egg_tint", "#ZZZZZZ");
        assertTrue(parse(json).error().isPresent());
        look.remove("egg_tint");
        assertEquals(0xFFFFFF, parse(json).getOrThrow().look().eggTint());
        assertEquals(0xFFFFFF, SpeciesData.Look.NONE.eggTint());
    }

    @Test
    void roundTripKeepsEveryField() {
        for (SpeciesData data : List.of(SpeciesData.FALLBACK, full(), withColourGroups())) {
            assertEquals(data, parse(toJson(data)).getOrThrow());
        }
    }

    @Test
    void aFamilyAndALinkReadEveryKey() {
        SpeciesData.Look look = withColourGroups().look();

        assertEquals(List.of(new SpeciesData.ColourFamily("body", List.of("belly"),
                Optional.of(0.8), Optional.of(20))), look.colourFamilies());
        assertEquals(List.of(new SpeciesData.ColourLink("belly", "chin")), look.colourLinks());
    }

    @Test
    void aFamilyNeedsNoChanceAndNoHueSpan() {
        JsonObject json = toJson(withColourGroups());
        JsonObject family = json.getAsJsonObject("look").getAsJsonArray("colour_families").get(0)
                .getAsJsonObject();
        family.remove("chance");
        family.remove("hue_span");

        assertEquals(List.of(new SpeciesData.ColourFamily("body", List.of("belly"),
                Optional.empty(), Optional.empty())),
                parse(json).getOrThrow().look().colourFamilies());
    }

    @Test
    void aFileWithoutFamiliesAndLinksReadsAsBefore() {
        JsonObject json = toJson(full());
        JsonObject look = json.getAsJsonObject("look");
        assertFalse(look.has("colour_families"), "an empty list writes no key");
        assertFalse(look.has("colour_links"), "an empty list writes no key");

        SpeciesData read = parse(json).getOrThrow();

        assertEquals(full(), read);
        assertEquals(List.of(), read.look().colourFamilies());
        assertEquals(List.of(), read.look().colourLinks());
    }

    @Test
    void aMissingRequiredKeyFails() {
        JsonObject json = toJson(full());
        json.getAsJsonObject("stats").remove("max_health");
        DataResult<SpeciesData> result = parse(json);
        assertTrue(result.error().isPresent(), "a file without stats.max_health must not load");
        assertTrue(result.error().orElseThrow().message().contains("max_health"),
                "the error names the missing key: " + result.error().orElseThrow().message());
    }

    @Test
    void aBasisNoteIsNotAField() {
        JsonObject json = toJson(full());
        json.addProperty("_basis", "a note at the root");
        for (Map.Entry<String, JsonElement> entry : json.entrySet()) {
            if (entry.getValue().isJsonObject()) {
                JsonObject block = entry.getValue().getAsJsonObject();
                block.addProperty("_basis", "source of " + entry.getKey());
            }
        }
        assertEquals(full(), parse(json).getOrThrow());
        assertEquals(List.of(), SpeciesValidation.unknownKeys(json));
    }

    /** The diurnal window of the fallback and the cathemeral windows of {@link #full()}. */
    @Test
    void inSleepWindowFollowsTheActivityWindow() {
        assertTrue(SpeciesData.FALLBACK.inSleepWindow(16000L));
        assertTrue(SpeciesData.FALLBACK.inSleepWindow(10L * SleepWindow.DAY_TICKS + 23999L));
        assertFalse(SpeciesData.FALLBACK.inSleepWindow(1000L));
        SpeciesData cathemeral = full();
        assertTrue(cathemeral.inSleepWindow(7000L));
        assertFalse(cathemeral.inSleepWindow(9000L));
        assertTrue(cathemeral.inSleepWindow(20999L));
        assertFalse(cathemeral.inSleepWindow(21000L));
        assertFalse(cathemeral.inSleepWindow(4000L), "the shifted windows do not count");
    }

    /**
     * {@link SpeciesData#BLOCK_CODECS} lists exactly the blocks of the root codec, so a new block
     * cannot skip the unknown-key check. Compared as sets: the map has no order.
     */
    @Test
    void theBlockListNamesEveryRootBlock() {
        Set<String> rootObjects = new HashSet<>();
        for (Map.Entry<String, JsonElement> entry : toJson(full()).entrySet()) {
            if (entry.getValue().isJsonObject()) {
                rootObjects.add(entry.getKey());
            }
        }
        assertEquals(rootObjects, SpeciesData.BLOCK_CODECS.keySet());
    }

    /**
     * {@link SpeciesData#NESTED_CODECS} lists exactly the records nested in the blocks, at every
     * depth, so a new nested record cannot skip the unknown-key check. A list counts through each
     * of its entries, and a record inside a nested record by its path without list indices, as the
     * unknown-key walk looks it up. The free-form maps are data, not records. Compared as sets: the
     * map has no order.
     */
    @Test
    void theNestedListNamesEveryNestedRecord() {
        Set<String> freeFormMaps =
                Set.of("fossil.biomes", "diet.prey_preferences", "look.named_variants.genes");
        JsonObject json = toJson(withColourGroups());
        json.getAsJsonObject("look").add("named_variants", JsonParser.parseString("""
                [{"id": "blue", "skin": "plain", "genes": {"aggression": 40}}]"""));
        Set<String> nested = new HashSet<>();
        for (String block : SpeciesData.BLOCK_CODECS.keySet()) {
            addRecords(block, json.getAsJsonObject(block), freeFormMaps, nested);
        }
        Set<String> expected = new HashSet<>(SpeciesData.NESTED_CODECS.keySet());
        expected.addAll(freeFormMaps);
        assertEquals(expected, nested);
    }

    /** Adds the path of each record under {@code parent}, and of the records inside them. */
    private static void addRecords(String path, JsonObject parent, Set<String> freeFormMaps,
                                   Set<String> records) {
        for (Map.Entry<String, JsonElement> entry : parent.entrySet()) {
            String keyPath = path + "." + entry.getKey();
            for (JsonObject record : recordsIn(entry.getValue())) {
                records.add(keyPath);
                if (!freeFormMaps.contains(keyPath)) {
                    addRecords(keyPath, record, freeFormMaps, records);
                }
            }
        }
    }

    /** The object that {@code value} is, or each object entry of a list. */
    private static List<JsonObject> recordsIn(JsonElement value) {
        List<JsonObject> records = new ArrayList<>();
        if (value.isJsonObject()) {
            records.add(value.getAsJsonObject());
        } else if (value.isJsonArray()) {
            for (JsonElement entry : value.getAsJsonArray()) {
                if (entry.isJsonObject()) {
                    records.add(entry.getAsJsonObject());
                }
            }
        }
        return records;
    }

    @Test
    void aFileWithNoColourRangeReadsOne() {
        JsonObject json = toJson(full());
        assertEquals(1.6, parse(json).getOrThrow().look().colourRange(), DELTA);

        json.getAsJsonObject("look").remove("colour_range");

        assertEquals(1.0, parse(json).getOrThrow().look().colourRange(), DELTA);
        assertEquals(1.0, SpeciesData.Look.NONE.colourRange(), DELTA);
    }

    @Test
    void aColourRangeOutsideZeroToThreeIsRefused() {
        for (double allowed : new double[] {0, 1, 3}) {
            assertEquals(List.of(), colourRangeBreaks(allowed), allowed + " is allowed");
        }
        for (double refused : new double[] {-0.1, 3.1}) {
            List<String> breaks = colourRangeBreaks(refused);
            assertEquals(1, breaks.size(), refused + " breaks one rule: " + breaks);
            assertTrue(breaks.getFirst().contains("field=look.colour_range value=" + refused),
                    breaks.getFirst());
        }
    }

    /** The rules that {@link #full()} breaks with a {@code look.colour_range} of {@code value}. */
    private static List<String> colourRangeBreaks(double value) {
        JsonObject json = toJson(full());
        json.getAsJsonObject("look").addProperty("colour_range", value);
        return SpeciesValidation.ruleBreaks(parse(json).getOrThrow());
    }

    /** {@code Codec.INT} would cut 45.5 to 45; a species file gets an error that names 45.5. */
    @Test
    void aFractionForAWholeNumberKeyFails() {
        List<List<String>> wholeNumberKeys = List.of(
                List.of("stats", "health_regen_ticks_per_half_heart"),
                List.of("group", "group_size_min"),
                List.of("breeding", "egg_clutch_max"),
                List.of("breeding", "incubation_minutes"),
                List.of("growth", "growth_days"),
                List.of("behaviour", "call_interval_ticks"),
                List.of("behaviour", "stress_threshold"),
                List.of("behaviour", "tracking_range_chunks"),
                List.of("fossil", "depth_min"),
                List.of("carried_over", "max_days_without_water"));
        for (List<String> path : wholeNumberKeys) {
            JsonObject json = toJson(full());
            json.getAsJsonObject(path.getFirst()).addProperty(path.getLast(), 45.5);
            assertFractionFails(json, path.toString());
        }
        JsonObject biomes = toJson(full());
        biomes.getAsJsonObject("fossil").getAsJsonObject("biomes").addProperty("desert", 45.5);
        assertFractionFails(biomes, "a biome percent");

        JsonObject whole = toJson(full());
        whole.getAsJsonObject("growth").addProperty("growth_days", 45.0);
        assertEquals(45, parse(whole).getOrThrow().growth().growthDays(), "45.0 is whole");
    }

    /** A whole number too large for an {@code int} gets an error that names the int range. */
    @Test
    void aWholeNumberOutsideTheIntRangeFails() {
        JsonObject json = toJson(full());
        json.getAsJsonObject("growth").addProperty("growth_days", 3_000_000_000L);

        DataResult<SpeciesData> result = parse(json);

        assertTrue(result.error().isPresent(), "3000000000 must not load");
        String message = result.error().orElseThrow().message();
        assertTrue(message.contains("Not a whole number in the int range: 3000000000"), message);
    }

    private static void assertFractionFails(JsonObject json, String where) {
        DataResult<SpeciesData> result = parse(json);
        assertTrue(result.error().isPresent(), where + ": 45.5 must not load");
        String message = result.error().orElseThrow().message();
        assertTrue(message.contains("45.5"), where + ": " + message);
    }

    /** Fail fast: a null component throws in the constructor, not later in a reader. */
    @Test
    void aNullComponentFailsAtOnce() {
        SpeciesData full = full();
        assertThrows(NullPointerException.class, () -> new SpeciesData(null, full.clade(),
                full.stats(), full.group(), full.breeding(), full.growth(), full.behaviour(),
                full.diet(), full.fossil(), full.movement(), full.look(), full.carriedOver()));
        assertThrows(NullPointerException.class, () -> new SpeciesData.Diet(null, Map.of()));
        assertThrows(NullPointerException.class, () -> new SpeciesData.Fossil(null,
                Optional.empty(), Optional.empty(), Map.of(), Optional.empty(), Optional.empty()));
    }

    /** The values of the fallback, one by one, so a swap of two positional arguments fails. */
    @Test
    void theFallbackHoldsItsBasisValues() {
        SpeciesData fallback = SpeciesData.FALLBACK;
        assertEquals(Identifier.withDefaultNamespace("pig"), fallback.entityType());
        assertEquals(Optional.empty(), fallback.clade());

        SpeciesData.Stats stats = fallback.stats();
        assertEquals(200, stats.maxHealth(), DELTA);
        assertEquals(Optional.empty(), stats.healthRegenTicksPerHalfHeart());
        assertEquals(5, stats.attackDamage(), DELTA);
        assertEquals(2, stats.defense(), DELTA);
        assertEquals(0.5, stats.speed(), DELTA);
        assertEquals(200, stats.energy(), DELTA);
        assertEquals(100, stats.hunger(), DELTA);
        assertEquals(100, stats.thirst(), DELTA);

        SpeciesData.Group group = fallback.group();
        assertEquals(1, group.groupSizeMin());
        assertEquals(1, group.groupSizeMax());
        assertEquals(0.5, group.dominanceWeights().age(), DELTA);
        assertEquals(0.3, group.dominanceWeights().size(), DELTA);
        assertEquals(0.2, group.dominanceWeights().aggression(), DELTA);

        SpeciesData.Breeding breeding = fallback.breeding();
        assertEquals(0, breeding.eggClutchMin());
        assertEquals(0, breeding.eggClutchMax());
        assertEquals(0, breeding.hatchSuccess(), DELTA);
        assertEquals(0, breeding.labHatchSuccess(), DELTA);
        assertEquals(30, breeding.incubationMinutes());

        SpeciesData.Growth growth = fallback.growth();
        assertEquals(45, growth.growthDays());
        assertEquals(1.0, growth.baseHeightBlocks(), DELTA);
        assertEquals(0.08, growth.youngSizeRatios().hatchling(), DELTA);
        assertEquals(0.32, growth.youngSizeRatios().infant(), DELTA);

        SpeciesData.Behaviour behaviour = fallback.behaviour();
        assertEquals(ActivityWindow.DIURNAL, behaviour.activityWindow());
        assertEquals(3000, behaviour.callIntervalTicks());
        assertEquals(50, behaviour.stressThreshold());
        assertEquals(SpeciesData.FleeOrStand.FLEES, behaviour.fleeOrStand());
        assertEquals(5, behaviour.personalSpaceRadius(), DELTA);
        assertEquals(1, behaviour.intelligenceRatingMin(), DELTA);
        assertEquals(1, behaviour.intelligenceRatingMax(), DELTA);
        assertEquals(10, behaviour.trackingRangeChunks());

        assertEquals(Constants.modLoc("none"), fallback.diet().diet());
        assertEquals("cretaceous", fallback.fossil().period());
        assertEquals(Map.of(), fallback.fossil().biomes());

        SpeciesData.CarriedOver carried = fallback.carriedOver();
        assertFalse(carried.canFormGroup());
        assertEquals(5.0, carried.eatRatePerDay(), DELTA);
        assertEquals(5.0, carried.drinkRatePerDay(), DELTA);
        assertEquals(7, carried.maxDaysWithoutFood());
        assertEquals(3, carried.maxDaysWithoutWater());
        assertEquals(2.0, carried.staminaDrainPerSecond(), DELTA);
        assertEquals(0.6, carried.uncomfortableThreshold(), DELTA);
        assertEquals(0.4, carried.rageThreshold(), DELTA);
        assertEquals(50, carried.maxSocialNeed(), DELTA);
        assertEquals(100, carried.tamingTrustThreshold(), DELTA);
        assertEquals(100, carried.visionQuality(), DELTA);
        assertEquals(80, carried.aggressionLevel(), DELTA);
        assertEquals(10, carried.intelligence(), DELTA);
        assertEquals(100, carried.fertilityChance(), DELTA);
        assertEquals(10, carried.immunity(), DELTA);
    }
}
