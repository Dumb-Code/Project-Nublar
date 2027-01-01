package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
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
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.animation.Act;
import net.dumbcode.projectnublar.api.animation.IdleHabits;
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
    /** The names of the seven shipped species files. */
    static final List<String> SHIPPED = List.of("tyrannosaurus_rex", "velociraptor",
            "dilophosaurus", "gallimimus", "triceratops", "brachiosaurus", "parasaurolophus");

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
     * The record of one of the {@link #SHIPPED} files with no colours for a crest: the Velociraptor
     * has them for the model of another skin set, so a whole raptor gets none of them.
     */
    static SpeciesData shippedWithNoCrest(String species) {
        JsonObject json = toJson(shipped(species));
        JsonArray palettes = new JsonArray();
        json.getAsJsonObject("look").getAsJsonArray("palettes").forEach(entry -> {
            if (!entry.getAsJsonObject().get("layer").getAsString().equals("crest")) {
                palettes.add(entry);
            }
        });
        json.getAsJsonObject("look").add("palettes", palettes);
        return parse(json).getOrThrow();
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
     * {@link #withColourGroups()} and the two abilities that this species may not have
     * ({@link #withEveryNewKey()}). The numbers are test values only, mostly the Tyrannosaurus row
     * of the M0.B00 table.
     */
    static SpeciesData full() {
        return new SpeciesData(
                Constants.modLoc("tyrannosaurus_rex"),
                Optional.of("tyrannosauridae"),
                new SpeciesData.Stats(155, Optional.of(15), 16, 12, 0.5, 203, 80, 70, 22,
                        new InclusiveRange<>(110, 210), new InclusiveRange<>(120, 220)),
                new SpeciesData.Group(1, 2, new SpeciesData.DominanceWeights(0.5, 0.3, 0.2),
                        Optional.of(24), 10, 16, false, Optional.of(8.5), Optional.of(4.25)),
                new SpeciesData.Breeding(12, 24, 0.06, 0.75, 30),
                new SpeciesData.Growth(45, 4.0, Optional.of(3.78), Optional.of(6.0),
                        new SpeciesData.YoungSizeRatios(0.08, 0.32),
                        Optional.of(new SpeciesData.GenderSizeWeights(1.0, 1.1)),
                        Optional.of(8.0)),
                new SpeciesData.Behaviour(ActivityWindow.CATHEMERAL,
                        List.of(new SleepWindow(16000, 21000), new SleepWindow(7000, 9000)),
                        List.of(new SleepWindow(3000, 5000)),
                        6000, 50, SpeciesData.FleeOrStand.STANDS_OR_RETREATS, 10, 3, 4,
                        Optional.of("hyper_intelligence"), 10,
                        Optional.of(32.0), Optional.of(120.0), Optional.of(3.5),
                        new SpeciesData.Senses(1.5, 30, false, 16),
                        idle()),
                new SpeciesData.Diet(Constants.modLoc("tyrannosaurus_rex"),
                        Map.of("ceratopsidae", 0.4, "hadrosauridae", 0.6), List.of("paraves"),
                        List.of("tyrannosauridae")),
                new SpeciesData.Fossil("cretaceous", Optional.of(40), Optional.of(75),
                        Map.of("desert", 75, "plains", 35), Optional.of("biped"),
                        Optional.of(0.05)),
                new SpeciesData.Movement(Optional.of(2.0), Optional.of(6.0), 8, 16, false, 5, Optional.of(2.5),
                        300, new LeafRule(LeafRule.Mode.BREAK, 0.75), true,
                        Optional.of(new SpeciesData.Pace(1.5, 4, 2.9, 4.1)),
                        Optional.of(new SpeciesData.Heights(4, Optional.of(3.0))),
                        Optional.of(gait()),
                        new SpeciesData.MovementOptions(
                                Map.of("rex_plain", gaitOfPlain()), Optional.of(true))),
                new SpeciesData.Look(Optional.of(Constants.modLoc("tyrannosaurus")), 0xE8D8C0,
                        List.of(new SpeciesData.Variant("plain", "rex_plain", List.of("desert"),
                                Optional.of(new SkinModel(Constants.modLoc("rex_plain"), 4.4, 7,
                                        5)), 0.65,
                                new SkinProfile.Overrides(
                                        new SkinProfile.GrowthValues(Optional.of(4.2),
                                                Optional.of(3.9), Optional.of(5.8)),
                                        new SkinProfile.MovementValues(Optional.of(2.1),
                                                Optional.of(6.4), Optional.of(9.0),
                                                Optional.of(14.0)),
                                        new SkinProfile.BodyValues(Optional.of(17),
                                                Optional.of(0.5), Optional.of(0.4))))),
                        List.of(new Palette.Layer(VariantLayer.ownSet("body"), Optional.empty(),
                                        List.of(new Palette(new InclusiveRange<>(20, 40),
                                                new InclusiveRange<>(20, 30),
                                                new InclusiveRange<>(26, 34), 7)),
                                        Optional.empty(),
                                        Optional.of(new Palette.Median(28.7F, 33.5F))),
                                new Palette.Layer(VariantLayer.ownSet("outline"), List.of(),
                                        Optional.of(new Palette.Offset("body", -10, 0, -8)))),
                        1.6, List.of(), List.of(), List.of(), 1.5F),
                new SpeciesData.CarriedOver(5.0, 5.0, 2.5, 1.5, 2.0, 0.75, 0.4, true, 50, 100, 100,
                        80, 10, 100, 10),
                Optional.of(new SpeciesData.Body("heavy", Optional.of(3820.0), Optional.of(18),
                        Optional.of(0.6), Optional.of(0.45), Optional.of(spine()),
                        Optional.of(2.75))),
                new SpeciesData.Mouth(Optional.of(new SpeciesData.SpitOpening(-0.25, 3, 1.5))),
                BodyProfile.FALLBACK,
                Optional.of(new SpeciesData.Eyeshine(0xC8F03C, 0.4)));
    }

    /** Idle habits whose every number is different, with a stroll of each form. */
    private static IdleHabits idle() {
        return new IdleHabits(new InclusiveRange<>(150, 350), Map.of("sniffair", 3, "yawn", 0),
                List.of(new IdleHabits.Stroll("patrol", new InclusiveRange<>(210, 410), null,
                                new InclusiveRange<>(220, 520), 1),
                        new IdleHabits.Stroll("steps", null, new InclusiveRange<>(2, 7),
                                new InclusiveRange<>(330, 630), 5)),
                new IdleHabits.Looks(0.7, 17, 401, 601, 1201),
                Map.of("look_around", 0.45, "peek", 0.65),
                new InclusiveRange<>(405, 605), 2401, 1.25);
    }

    /** A gait whose every number is different, of an animal on four legs. */
    private static SpeciesGait gait() {
        return new SpeciesGait(Optional.of(1.5), 2.81, 6.64, 4.70, 8.30, 0.505,
                new SpeciesGait.LegShifts(0.013, -0.010, Optional.of(0.140), Optional.of(-0.180)),
                Optional.of(5.95), Optional.of(new SpeciesGait.UprightWalk(3.85, 6.40)));
    }

    /** The gait of another model, on two legs, whose feet stay as they landed. */
    private static SpeciesGait gaitOfPlain() {
        return new SpeciesGait(Optional.empty(), 2.55, 6.57, 4.25, 8.21, 0.405,
                new SpeciesGait.LegShifts(0.003, 0.002, Optional.empty(), Optional.empty()),
                Optional.empty(), Optional.empty());
    }

    /** Numbers with the amble and the gaits of {@link #full()}. */
    static SkinNumbers numbersOfFull(double height, double walk, double run, double turnRate,
                                     double hatchlingTurnRate) {
        return new SkinNumbers(height, walk, run, 1.5, turnRate, hatchlingTurnRate,
                Optional.of(gait()), Map.of("rex_plain", gaitOfPlain()));
    }

    /** A spine whose every number is different. */
    private static BodySpine spine() {
        return new BodySpine(4.09, 2.01, 1.02, 6.71, 0.78,
                new BodySpine.TrunkBox(1.25, 1.51, 1.8, 3.81),
                new BodySpine.TrunkBox(-0.26, 1.52, 1.81, 3.82));
    }

    /** {@link #full()} as a Gallimimus, the one species that may also have both abilities. */
    private static SpeciesData withEveryNewKey() {
        JsonObject json = toJson(full());
        json.addProperty("entity_type", "projectnublar:gallimimus");
        json.getAsJsonObject("movement").addProperty("two_block_jump", true);
        json.getAsJsonObject("behaviour").addProperty("cornered_defence", true);
        return parse(json).getOrThrow();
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

    /** Each value by its own accessor, so a key that reads into another component fails. */
    @Test
    void aSkinSetReadsEveryKey() {
        JsonObject json = toJson(full());
        JsonObject entry = json.getAsJsonObject("look").getAsJsonArray("variants").get(0)
                .getAsJsonObject();
        entry.addProperty("male_colour_strength", 0.65);
        entry.add("model", JsonParser.parseString("""
                {"files": "projectnublar:rex_plain", "height_blocks": 4.4, "bounds_width": 7,
                 "bounds_height": 5}"""));
        entry.add("overrides", JsonParser.parseString("""
                {"growth": {"base_height_blocks": 4.2, "height_range_min": 3.9,
                            "height_range_max": 5.8},
                 "movement": {"walk_speed": 2.1, "run_speed": 6.4,
                              "turn_rate_deg_per_tick": 9, "hatchling_turn_rate_deg_per_tick": 14},
                 "body": {"acceleration_ticks": 17, "wade_share": 0.5, "waterline": 0.4}}"""));
        SpeciesData.Variant set = parse(json).getOrThrow().look().variants().getFirst();

        assertEquals("plain", set.id());
        assertEquals("rex_plain", set.textureSet());
        assertEquals(List.of("desert"), set.biomeGroups());
        assertEquals(0.65, set.maleColourStrength(), DELTA);
        assertEquals(new SkinModel(Constants.modLoc("rex_plain"), 4.4, 7, 5),
                set.model().orElseThrow());
        assertEquals(new SkinProfile.GrowthValues(Optional.of(4.2), Optional.of(3.9),
                Optional.of(5.8)), set.overrides().growth());
        assertEquals(new SkinProfile.MovementValues(Optional.of(2.1), Optional.of(6.4),
                Optional.of(9.0), Optional.of(14.0)),
                set.overrides().movement());
        assertEquals(new SkinProfile.BodyValues(Optional.of(17), Optional.of(0.5),
                Optional.of(0.4)), set.overrides().body());
    }

    /** The older key {@code biome_group} still gives the set its one biome group. */
    @Test
    void theOlderBiomeGroupKeyIsAListOfOne() {
        JsonObject json = toJson(full());
        JsonObject set = json.getAsJsonObject("look").getAsJsonArray("variants").get(0)
                .getAsJsonObject();
        assertEquals(JsonParser.parseString("[\"desert\"]"), set.remove("biome_groups"));
        assertFalse(set.has("biome_group"), "a record writes the list only");
        assertEquals(List.of(), parse(json).getOrThrow().look().variants().getFirst()
                .biomeGroups());

        for (String key : List.of("model", "male_colour_strength", "overrides")) {
            assertNotNull(set.remove(key), key);
        }
        set.addProperty("biome_group", "forest");

        SpeciesData.Variant read = parse(json).getOrThrow().look().variants().getFirst();
        assertEquals(List.of("forest"), read.biomeGroups());
        assertEquals(1, read.maleColourStrength(), DELTA);
        assertEquals(Optional.empty(), read.model());
        assertEquals(SkinProfile.Overrides.NONE, read.overrides());
    }

    @Test
    void theEyeshineReadsItsColourAndItsPupil() {
        JsonObject json = toJson(full());
        JsonObject eyeshine = json.getAsJsonObject("eyeshine");
        assertTrue("#C8F03C".equalsIgnoreCase(eyeshine.get("colour").getAsString()));
        eyeshine.remove("pupil");
        assertEquals(Optional.of(new SpeciesData.Eyeshine(0xC8F03C, 0.55)),
                parse(json).getOrThrow().eyeshine());
        assertFirstAndLastOfRange("eyeshine", "pupil", 0, 1);
        assertRefused("eyeshine", "pupil", -0.1);
        assertRefused("eyeshine", "pupil", 1.1);

        json.remove("eyeshine");
        assertEquals(Optional.empty(), parse(json).getOrThrow().eyeshine());
        json.add("eyeshine", new JsonObject());
        assertTrue(parse(json).error().orElseThrow().message().startsWith("eyeshine: "));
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
                Set.of("fossil.biomes", "diet.prey_preferences", "look.named_variants.genes",
                        "behaviour.idle.acts", "behaviour.idle.act_chances",
                        "movement.gait_by_model");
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
    void aSpeciesWithNoEggScaleKeepsItsEgg() {
        JsonObject json = toJson(full());
        JsonObject look = json.getAsJsonObject("look");
        assertEquals(1.5F, look.remove("egg_scale").getAsFloat());
        assertEquals(1F, parse(json).getOrThrow().look().eggScale());
        assertEquals(1F, SpeciesData.Look.NONE.eggScale());
        for (float scale : new float[] {0.5F, 1.5F, 2F}) {
            look.addProperty("egg_scale", scale);
            SpeciesData data = parse(json).getOrThrow();
            assertEquals(scale, data.look().eggScale());
            assertEquals(List.of(), SpeciesValidation.ruleBreaks(data));
        }
        for (float scale : new float[] {0.49F, 2.01F}) {
            look.addProperty("egg_scale", scale);
            List<String> errors = SpeciesValidation.ruleBreaks(parse(json).getOrThrow());
            assertEquals(1, errors.size());
            assertTrue(errors.getFirst().contains("field=look.egg_scale"));
        }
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

    @Test
    void anOverrideReplacesOnlyItsValue() {
        WeightClass heavy = new WeightClass(2400, 20, 0.55, 0.5);
        assertEquals(new BodyProfile(3820, 20, 0.55, 0.5),
                BodyProfile.of(heavy, body("{'weight_class': 'heavy', 'adult_mass_kg': 3820}")));
        assertEquals(new BodyProfile(2400, 18, 0.55, 0.5),
                BodyProfile.of(heavy, body("{'weight_class': 'heavy', 'acceleration_ticks': 18}")));
        assertEquals(new BodyProfile(2400, 20, 0.6, 0.5),
                BodyProfile.of(heavy, body("{'weight_class': 'heavy', 'wade_share': 0.6}")));
        assertEquals(new BodyProfile(2400, 20, 0.55, 0.45),
                BodyProfile.of(heavy, body("{'weight_class': 'heavy', 'waterline': 0.45}")));
    }

    /** A {@code body} block; its text has single quotes for readability. */
    private static SpeciesData.Body body(String text) {
        JsonElement json = JsonParser.parseString(text.replace('\'', '"'));
        return SpeciesData.Body.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
    }

    @Test
    void aBodyWithNoWeightClassFails() {
        JsonObject json = toJson(full());
        json.getAsJsonObject("body").remove("weight_class");

        String message = parse(json).error().orElseThrow().message();

        assertTrue(message.startsWith("body: ") && message.contains("weight_class"), message);
    }

    @Test
    void aBodyValueOutsideItsRangeFails() {
        assertFirstAndLastOfRange("body", "adult_mass_kg", 0.1, 200_000);
        assertRefused("body", "adult_mass_kg", 0.05);
        assertRefused("body", "adult_mass_kg", 200_001);
        assertFirstAndLastOfRange("body", "acceleration_ticks", 1, 200);
        assertRefused("body", "acceleration_ticks", 0);
        assertRefused("body", "acceleration_ticks", 201);
        assertFirstAndLastOfRange("body", "wade_share", 0.2, 1);
        assertRefused("body", "wade_share", 0.1);
        assertRefused("body", "wade_share", 1.1);
        assertFirstAndLastOfRange("body", "waterline", 0.2, 0.9);
        assertRefused("body", "waterline", 0.1);
        assertRefused("body", "waterline", 0.95);
    }

    /** The load refuses a file that breaks a rule ({@link SpeciesValidation#ruleBreaks}). */
    @Test
    void twoBlockJumpOnATriceratopsFailsTheFile() {
        assertOneBreak(breaksOf(shipped("triceratops"),
                        json -> json.getAsJsonObject("movement")
                                .addProperty("two_block_jump", true)),
                "movement.two_block_jump", "true");
    }

    @Test
    void corneredDefenceOnATriceratopsFailsTheFile() {
        assertOneBreak(breaksOf(shipped("triceratops"),
                        json -> json.getAsJsonObject("behaviour")
                                .addProperty("cornered_defence", true)),
                "behaviour.cornered_defence", "true");
        // The Velociraptor may jump, but this ability is the Gallimimus' alone.
        assertOneBreak(breaksOf(shipped("velociraptor"),
                        json -> json.getAsJsonObject("behaviour")
                                .addProperty("cornered_defence", true)),
                "behaviour.cornered_defence", "true");
    }

    @Test
    void aTurnRateOutsideTwoToThirtyFails() {
        for (String key : List.of("turn_rate_deg_per_tick", "hatchling_turn_rate_deg_per_tick")) {
            assertFirstAndLastOfRange("movement", key, 2, 30);
            assertRefused("movement", key, 1);
            assertRefused("movement", key, 31);
        }
    }

    @Test
    void aWalkSpeedOutsideHalfToEightFails() {
        assertOneBreak(breaksWithSpeeds(0.4, 9), "movement.walk_speed", "0.4");
        assertOneBreak(breaksWithSpeeds(8.5, 9), "movement.walk_speed", "8.5");
        assertEquals(List.of(), breaksWithSpeeds(0.5, 9));
        assertEquals(List.of(), breaksWithSpeeds(8, 9));
    }

    @Test
    void aRunSpeedAboveTwelveFails() {
        assertOneBreak(breaksWithSpeeds(3, 12.5), "movement.run_speed", "12.5");
        assertEquals(List.of(), breaksWithSpeeds(3, 12));
    }

    @Test
    void aRunSpeedBelowTheWalkSpeedFails() {
        assertOneBreak(breaksWithSpeeds(3, 2.9), "movement.run_speed", "2.9");
        assertEquals(List.of(), breaksWithSpeeds(3, 3));
    }

    /** The message names the key that the file lacks. */
    @Test
    void aFileWithOnlyOneOfTheTwoSpeedsFails() {
        assertOneBreak(breaksOf(full(),
                        json -> json.getAsJsonObject("movement").remove("run_speed")),
                "movement.run_speed", "absent");
        assertOneBreak(breaksOf(full(),
                        json -> json.getAsJsonObject("movement").remove("walk_speed")),
                "movement.walk_speed", "absent");
    }

    @Test
    void aFileWithNeitherSpeedPasses() {
        assertEquals(List.of(), breaksOf(full(), json -> {
            json.getAsJsonObject("movement").remove("walk_speed");
            json.getAsJsonObject("movement").remove("run_speed");
            json.getAsJsonObject("movement").remove("pace");
        }));
    }

    private static List<String> breaksWithSpeeds(double walk, double run) {
        return breaksOf(full(), json -> {
            json.getAsJsonObject("movement").addProperty("walk_speed", walk);
            json.getAsJsonObject("movement").addProperty("run_speed", run);
        });
    }

    @Test
    void aFileWithNoHatchlingRateGivesTheAdultRate() {
        JsonObject json = toJson(full());
        json.getAsJsonObject("movement").remove("hatchling_turn_rate_deg_per_tick");

        SpeciesData.Movement movement = parse(json).getOrThrow().movement();

        assertEquals(8, movement.turnRateDegPerTick(), DELTA);
        assertEquals(8, movement.hatchlingTurnRateDegPerTick(), DELTA);

        // One rule for one key: the file names no hatchling rate, so no message does.
        json.getAsJsonObject("movement").addProperty("turn_rate_deg_per_tick", 31);
        assertOneBreak(SpeciesValidation.ruleBreaks(parse(json).getOrThrow()),
                "movement.turn_rate_deg_per_tick", "31.0");
    }

    @Test
    void aHearingOfThreeFails() {
        assertRefused("behaviour", "hearing", 3);
        assertRefused("behaviour", "hearing", -0.1);
        assertFirstAndLastOfRange("behaviour", "hearing", 0, 2);
    }

    /** With 0, no player would ever see the animal. */
    @Test
    void theTrackingRangeIsOneToThirtyTwoChunks() {
        String key = "tracking_range_chunks";
        assertOneBreak(breaksWith("behaviour", key, 0), "behaviour." + key, "0");
        assertOneBreak(breaksWith("behaviour", key, -1), "behaviour." + key, "-1");
        assertOneBreak(breaksWith("behaviour", key, 33), "behaviour." + key, "33");
        assertFirstAndLastOfRange("behaviour", key, 1, 32);
    }

    /** 64 blocks are 4 chunks: the message must tell an author who meant blocks. */
    @Test
    void aWrongTrackingRangeNamesItsKeyAndTheUnit() {
        List<String> breaks = breaksWith("behaviour", "tracking_range_chunks", 64);

        assertEquals(1, breaks.size(), breaks.toString());
        String message = breaks.getFirst();
        assertTrue(message.contains("behaviour.tracking_range_chunks"), message);
        assertTrue(message.contains("in chunks"), message);
    }

    @Test
    void theIdleHabitsReadTheirKeys() {
        JsonObject json = toJson(full());
        assertEquals(JsonParser.parseString("""
                {"calm_ticks": [150, 350], "acts": {"sniffair": 3, "yawn": 0},
                 "strolls": [
                   {"name": "patrol", "walk_ticks": [210, 410], "stand_ticks": [220, 520]},
                   {"name": "steps", "walk_blocks": [2, 7], "stand_ticks": [330, 630],
                    "weight": 5}],
                 "looks": {"chance": 0.7, "range_blocks": 17, "again_after_ticks": 401,
                           "check_every_ticks": 601, "own_group_every_ticks": 1201},
                 "act_chances": {"look_around": 0.45, "peek": 0.65},
                 "relaxed_after_ticks": [405, 605], "used_to_ticks": 2401, "shallows": 1.25}"""),
                json.getAsJsonObject("behaviour").get("idle"));

        IdleHabits read = parse(json).getOrThrow().behaviour().idle();
        assertEquals(new InclusiveRange<>(150, 350), read.calmTicks());
        assertEquals(3, read.weightOf("sniffair"));
        assertEquals(0, read.weightOf("yawn"));
        assertEquals(1, read.weightOf("scratch"), "an act that the file does not name");
        assertEquals(idle(), read);
        assertEquals(0.45, read.chanceOf(Act.LOOK_AROUND), DELTA);
        assertEquals(0.65, read.chanceOf(Act.PEEK_LEFT), DELTA);
        assertEquals(0.65, read.chanceOf(Act.PEEK_RIGHT), DELTA);
        assertEquals(0, read.chanceOf(Act.SNORT), DELTA, "an act that the file does not name");

        json.getAsJsonObject("behaviour").getAsJsonObject("idle").remove("acts");
        assertEquals(Map.of(), parse(json).getOrThrow().behaviour().idle().actWeights());
        json.getAsJsonObject("behaviour").getAsJsonObject("idle").addProperty("calm_ticks", 45.5);
        assertFractionFails(json, "behaviour.idle.calm_ticks");
        json.getAsJsonObject("behaviour").remove("idle");
        assertEquals(IdleHabits.DEFAULT, parse(json).getOrThrow().behaviour().idle());
    }

    /** A weight of 1 says nothing, so it is not kept and never sent. */
    @Test
    void anActOfTheWeightOneIsLeftOut() {
        InclusiveRange<Integer> calm = new InclusiveRange<>(150, 350);

        assertEquals(new IdleHabits(calm, Map.of("yawn", 2)),
                new IdleHabits(calm, Map.of("yawn", 2, "sneeze", 1)));
    }

    /** The client code and its tests give the two old parts only, until the acts move. */
    @Test
    void theConstructorOfTwoArgumentsGivesTheDefaultStrollsAndLooks() {
        InclusiveRange<Integer> calm = new InclusiveRange<>(150, 350);
        IdleHabits habits = new IdleHabits(calm, Map.of("yawn", 2));

        assertEquals(calm, habits.calmTicks());
        assertEquals(Map.of("yawn", 2), habits.actWeights());
        assertEquals(List.of(new IdleHabits.Stroll("stroll", new InclusiveRange<>(100, 200), null,
                new InclusiveRange<>(200, 600), 1)), habits.strolls());
        assertEquals(new IdleHabits.Looks(0.5, 16, 400, 600, 1200), habits.looks());
        assertEquals(Map.of(), habits.actChances());
        assertEquals(new InclusiveRange<>(400, 600), habits.relaxedAfterTicks());
        assertEquals(2400, habits.usedToTicks());
        assertEquals(0, habits.shallows(), DELTA);
    }

    /** One number of each species, from the lead's tables of 2026-12-31. */
    @Test
    void theSevenShippedFilesReadTheirStrollsAndLooks() {
        assertEquals(new InclusiveRange<>(800, 1800),
                stroll("tyrannosaurus_rex", "long_patrol").walkTicks());
        assertEquals(new InclusiveRange<>(2, 3), stroll("triceratops", "steps").walkBlocks());
        assertEquals(new InclusiveRange<>(16, 16),
                stroll("brachiosaurus", "body_length").walkBlocks());
        assertEquals(24, shippedIdle("gallimimus").looks().rangeBlocks());
        assertEquals(60, shippedIdle("velociraptor").looks().againAfterTicks());
        assertEquals(List.of("wait_and_move", "curious_wander", "long_roam"),
                shippedIdle("dilophosaurus").strolls().stream().map(IdleHabits.Stroll::name)
                        .toList());
        assertEquals(300, shippedIdle("parasaurolophus").looks().checkEveryTicks());
    }

    private static IdleHabits.Stroll stroll(String species, String name) {
        return shippedIdle(species).strolls().stream().filter(kind -> kind.name().equals(name))
                .findFirst().orElseThrow();
    }

    private static IdleHabits shippedIdle(String species) {
        return shipped(species).behaviour().idle();
    }

    @Test
    void theLookAroundChanceIsReadFromItsKey() {
        for (String species : SHIPPED) {
            assertEquals(0.5, shippedIdle(species).chanceOf(Act.LOOK_AROUND), DELTA, species);
        }
    }

    /** No Gallimimus model has these three clips; every other species has the greeting. */
    @Test
    void theShippedGallimimusHasNoSneezeYawnOrGreetKey() {
        Set<String> keys = shippedIdle("gallimimus").actChances().keySet();
        for (Act act : List.of(Act.SNEEZE, Act.YAWN, Act.GREET)) {
            assertFalse(keys.contains(act.key()), act.key());
            assertTrue(shippedIdle("velociraptor").actChances().containsKey(act.key()), act.key());
        }
    }

    /** D176: no sitting without a clip for it. So each key is that of an act, and none sits. */
    @Test
    void noShippedSpeciesHasASitAct() {
        Set<String> acts = Arrays.stream(Act.values()).map(Act::key).collect(Collectors.toSet());
        assertFalse(acts.contains("sit"));
        for (String species : SHIPPED) {
            Set<String> keys = shippedIdle(species).actChances().keySet();
            assertTrue(acts.containsAll(keys), species + ": " + keys);
        }
    }

    @Test
    void theVelociraptorHasTheShallowsZero() {
        assertEquals(0, shippedIdle("velociraptor").shallows(), DELTA);
        assertEquals(0.5, shippedIdle("gallimimus").shallows(), DELTA);
        assertEquals(1, shippedIdle("triceratops").shallows(), DELTA);
    }

    @Test
    void idleHabitsOutsideTheirBoundsFail() {
        String calm = "behaviour.idle.calm_ticks";
        assertOneBreak(breaksWithIdle("[240, 601]", "{}"), calm, "[240, 601]");
        assertOneBreak(breaksWithIdle("[-1, 300]", "{}"), calm, "[-1, 300]");
        assertEquals(List.of(), breaksWithIdle("[0, 600]", "{'yawn': 0, 'sneeze': 100}"));

        String acts = "behaviour.idle.acts";
        assertOneBreak(breaksWithIdle("[0, 9]", "{'yawn': -1}"), acts + ".yawn", "-1");
        assertOneBreak(breaksWithIdle("[0, 9]", "{'yawn': 101}"), acts + ".yawn", "101");
        String name = "a".repeat(33);
        assertOneBreak(breaksWithIdle("[0, 9]", "{'%s': 2}".formatted(name)), acts, name);
        assertEquals(List.of(), breaksWithIdle("[0, 9]", actsOf(24)));
        assertOneBreak(breaksWithIdle("[0, 9]", actsOf(25)), acts, "25 acts");
    }

    /** A JSON object with some acts of the weight 2. */
    private static String actsOf(int count) {
        return IntStream.range(0, count).mapToObj(i -> "'act%d': 2".formatted(i))
                .collect(Collectors.joining(", ", "{", "}"));
    }

    private static List<String> breaksWithIdle(String calmTicks, String acts) {
        String idle = "{'calm_ticks': %s, 'acts': %s}".formatted(calmTicks, acts);
        return breaksOf(full(), json -> json.getAsJsonObject("behaviour")
                .add("idle", JsonParser.parseString(idle.replace('\'', '"'))));
    }

    /** The view cone of {@link #full()} is 120 degrees, so its largest blind spot is 36. */
    @Test
    void aBlindSpotWithNoViewConeFails() {
        assertOneBreak(breaksOf(full(),
                        json -> json.getAsJsonObject("behaviour").remove("view_cone_degrees")),
                "behaviour.blind_spot_degrees", "30.0");
        assertFirstAndLastOfRange("behaviour", "blind_spot_degrees", 0, 36);
        assertRefused("behaviour", "blind_spot_degrees", 36.5);
        assertRefused("behaviour", "blind_spot_degrees", -1);
    }

    @Test
    void aLeadSnapDistanceOfThreeFails() {
        assertRefused("behaviour", "lead_snap_distance", 3);
        assertRefused("behaviour", "lead_snap_distance", 33);
        assertFirstAndLastOfRange("behaviour", "lead_snap_distance", 4, 32);
    }

    /** {@link #full()} prefers ceratopsidae and avoids paraves. */
    @Test
    void aCladeInTwoPreyListsFails() {
        assertOneBreak(breaksOf(full(), json -> json.getAsJsonObject("diet")
                        .getAsJsonArray("avoids").add("ceratopsidae")),
                "diet.avoids", "ceratopsidae");
        assertOneBreak(breaksOf(full(), json -> json.getAsJsonObject("diet")
                        .getAsJsonArray("never_attacks").add("ceratopsidae")),
                "diet.never_attacks", "ceratopsidae");
        assertOneBreak(breaksOf(full(), json -> json.getAsJsonObject("diet")
                        .getAsJsonArray("never_attacks").add("paraves")),
                "diet.never_attacks", "paraves");
    }

    /** {@code 1e400} is valid JSON and reads as Infinity. */
    @Test
    void aSpitOpeningWithANonFiniteNumberFails() {
        for (String axis : List.of("side", "up", "forward")) {
            assertOneBreak(breaksOf(full(),
                            json -> spitOpening(json).add(axis, JsonParser.parseString("1e400"))),
                    "mouth.spit_opening." + axis, "Infinity");
            assertOneBreak(breaksOf(full(), json -> spitOpening(json).addProperty(axis, -16.5)),
                    "mouth.spit_opening." + axis, "-16.5");
            assertEquals(List.of(),
                    breaksOf(full(), json -> spitOpening(json).addProperty(axis, 16)));
        }
    }

    private static JsonObject spitOpening(JsonObject file) {
        return file.getAsJsonObject("mouth").getAsJsonObject("spit_opening");
    }

    @Test
    void theNewKeysEncodeAndDecodeToTheSameRecord() {
        SpeciesData data = withEveryNewKey();

        assertEquals(data, parse(toJson(data)).getOrThrow());
        assertEquals(List.of(), SpeciesValidation.ruleBreaks(data));

        // Each value by its own accessor, so a key that reads into another component fails.
        assertEquals(new SpeciesData.Body("heavy", Optional.of(3820.0), Optional.of(18),
                Optional.of(0.6), Optional.of(0.45), Optional.of(spine()),
                Optional.of(2.75)), data.body().orElseThrow());
        assertEquals(8, data.movement().turnRateDegPerTick(), DELTA);
        assertEquals(16, data.movement().hatchlingTurnRateDegPerTick(), DELTA);
        assertTrue(data.movement().twoBlockJump());
        assertEquals(1.5, data.behaviour().senses().hearing(), DELTA);
        assertEquals(30, data.behaviour().senses().blindSpotDegrees(), DELTA);
        assertTrue(data.behaviour().senses().corneredDefence());
        assertEquals(16, data.behaviour().senses().leadSnapDistance(), DELTA);
        assertEquals(List.of("paraves"), data.diet().avoids());
        assertEquals(List.of("tyrannosauridae"), data.diet().neverAttacks());
        assertEquals(new SpeciesData.SpitOpening(-0.25, 3, 1.5),
                data.mouth().spitOpening().orElseThrow());

        // The names of the keys in the file.
        JsonObject json = toJson(data);
        assertEquals(Set.of("weight_class", "adult_mass_kg", "acceleration_ticks", "wade_share",
                "waterline", "spine", "wade_max_blocks"),
                json.getAsJsonObject("body").keySet());
        assertTrue(json.getAsJsonObject("movement").keySet().containsAll(List.of(
                "turn_rate_deg_per_tick", "hatchling_turn_rate_deg_per_tick", "two_block_jump")));
        assertTrue(json.getAsJsonObject("behaviour").keySet().containsAll(List.of("hearing",
                "blind_spot_degrees", "cornered_defence", "lead_snap_distance")));
        assertTrue(json.getAsJsonObject("diet").keySet().containsAll(List.of("avoids",
                "never_attacks")));
        assertEquals(Set.of("side", "up", "forward"), spitOpening(json).keySet());
    }

    /** The keys of F2.2 for the way a herd and an animal walk. */
    @Test
    void theTravelKeysReadTheirOwnValues() {
        SpeciesData data = parse(toJson(full())).getOrThrow();

        SpeciesData.Group group = data.group();
        assertEquals(Optional.of(24), group.bandLimit());
        assertEquals(10, group.bandSize());
        assertEquals(16, group.bandGapBlocks(), DELTA);
        assertFalse(group.roamsFreely());
        assertEquals(Optional.of(8.5), group.pitchOpenBlocks());
        assertEquals(Optional.of(4.25), group.pitchTightBlocks());
        SpeciesData.Movement movement = data.movement();
        assertEquals(5, movement.turnRadiusBlocks(), DELTA);
        assertEquals(Optional.of(2.5), movement.adultStepHeightBlocks());
        assertEquals(300, movement.pathNodeCap());
        assertEquals(new LeafRule(LeafRule.Mode.BREAK, 0.75), movement.leaves());
        assertTrue(movement.breaksLogsOnCharge());

        JsonObject json = toJson(full());
        assertEquals(Set.of("group_size_min", "group_size_max", "dominance_weights", "band_limit",
                "band_size", "band_gap_blocks", "roams_freely", "pitch_open_blocks",
                "pitch_tight_blocks"), json.getAsJsonObject("group").keySet());
        assertTrue(json.getAsJsonObject("movement").keySet().containsAll(List.of(
                "turn_radius_blocks", "adult_step_height_blocks", "path_node_cap",
                "leaves", "breaks_logs_on_charge")));
        assertEquals("break", json.getAsJsonObject("movement").getAsJsonObject("leaves")
                .get("mode").getAsString());
        assertEquals(Set.of("nose_reach", "chest_reach", "hip_reach", "tail_reach", "half_width",
                "trunk"), json.getAsJsonObject("body").getAsJsonObject("spine").keySet());
    }

    /** The keys of F2.2 for the pace and the legs, each value by its own accessor. */
    @Test
    void thePaceTheHeightsAndTheGaitsReadTheirOwnValues() {
        JsonObject json = toJson(full());
        JsonObject movement = json.getAsJsonObject("movement");
        movement.add("pace", JsonParser.parseString("""
                {"amble_speed": 1.1, "calm_half_turn_seconds": 5, "speed_up_per_second": 1.8,
                 "brake_per_second": 2.5}"""));
        movement.add("heights", JsonParser.parseString("""
                {"walk": 13, "duck": 7}"""));
        movement.add("gait_by_model", JsonParser.parseString("""
                {"rex_plain": {
                  "feet_settle_seconds": 0.7, "walk_clip_speed": 0.84, "run_clip_speed": 3.89,
                  "walk_cycle_blocks": 2.51, "run_cycle_blocks": 3.56, "run_shift": 0.01,
                  "leg_shifts": {"front_right": 0.14, "right": 0.084, "front_left": -0.18,
                                 "left": -0.034}}}"""));
        movement.addProperty("jumps_with_gene", false);

        SpeciesData.Movement read = parse(json).getOrThrow().movement();

        SpeciesData.Pace pace = read.pace().orElseThrow();
        assertEquals(1.1, pace.ambleSpeed(), DELTA);
        assertEquals(5, pace.calmHalfTurnSeconds(), DELTA);
        assertEquals(1.8, pace.speedUpPerSecond(), DELTA);
        assertEquals(2.5, pace.brakePerSecond(), DELTA);
        assertEquals(1.1, read.ambleSpeed(), DELTA);
        SpeciesData.Heights heights = read.heights().orElseThrow();
        assertEquals(13, heights.walk(), DELTA);
        assertEquals(Optional.of(7.0), heights.duck());
        assertEquals(Optional.of(gait()), read.gait());
        assertEquals(Set.of("rex_plain"), read.options().gaitByModel().keySet());
        SpeciesGait own = read.options().gaitByModel().get("rex_plain");
        assertEquals(Optional.of(0.7), own.feetSettleSeconds());
        assertEquals(0.84, own.walkClipSpeed(), DELTA);
        assertEquals(3.89, own.runClipSpeed(), DELTA);
        assertEquals(2.51, own.walkCycleBlocks(), DELTA);
        assertEquals(3.56, own.runCycleBlocks(), DELTA);
        assertEquals(0.01, own.runShift(), DELTA);
        assertEquals(-0.034, own.legShifts().left(), DELTA);
        assertEquals(0.084, own.legShifts().right(), DELTA);
        assertEquals(Optional.of(-0.18), own.legShifts().frontLeft());
        assertEquals(Optional.of(0.14), own.legShifts().frontRight());
        assertFalse(read.jumpsWithGene());
        assertTrue(full().movement().jumpsWithGene());
    }

    /** The defaults: its walk is its amble, and who jumps two blocks jumps with the gene. */
    @Test
    void aFileWithNoneOfTheNewBlocksReadsTheDefaults() {
        JsonObject json = toJson(full());
        JsonObject block = json.getAsJsonObject("movement");
        for (String key : List.of("pace", "heights", "gait", "gait_by_model", "jumps_with_gene")) {
            assertNotNull(block.remove(key), key);
        }
        SpeciesData data = parse(json).getOrThrow();
        SpeciesData.Movement movement = data.movement();

        assertEquals(List.of(), SpeciesValidation.ruleBreaks(data));
        assertEquals(Optional.empty(), movement.pace());
        assertEquals(2, movement.ambleSpeed(), DELTA);
        assertEquals(0, SpeciesData.Movement.NONE.ambleSpeed(), DELTA);
        assertEquals(Optional.empty(), movement.heights());
        assertEquals(Optional.empty(), movement.gait());
        assertEquals(Map.of(), movement.options().gaitByModel());
        assertFalse(movement.jumpsWithGene());
        assertEquals(json, toJson(data), "a file needs no key for a default");

        block.addProperty("two_block_jump", true);
        assertTrue(parse(json).getOrThrow().movement().jumpsWithGene());
    }

    @Test
    void aGaitWithAMissingKeyFailsWithTheKey() {
        for (String key : List.of("walk_clip_speed", "run_clip_speed", "walk_cycle_blocks",
                "run_cycle_blocks", "run_shift", "leg_shifts")) {
            JsonObject json = toJson(full());
            json.getAsJsonObject("movement").getAsJsonObject("gait").remove(key);
            assertMissing(json, key);
            JsonObject ofModel = toJson(full());
            ofModel.getAsJsonObject("movement").getAsJsonObject("gait_by_model")
                    .getAsJsonObject("rex_plain").remove(key);
            assertMissing(ofModel, key);
        }
        JsonObject oneLeg = toJson(full());
        oneLeg.getAsJsonObject("movement").getAsJsonObject("gait").getAsJsonObject("leg_shifts")
                .remove("right");
        assertMissing(oneLeg, "right");
        for (String key : List.of("amble_speed", "calm_half_turn_seconds", "speed_up_per_second",
                "brake_per_second")) {
            JsonObject json = toJson(full());
            json.getAsJsonObject("movement").getAsJsonObject("pace").remove(key);
            assertMissing(json, key);
        }
    }

    private static void assertMissing(JsonObject json, String key) {
        String message = parse(json).error().orElseThrow().message();
        assertTrue(message.startsWith("movement: ") && message.contains(key), message);
    }

    @Test
    void aBandLimitWithNoBandSizeIsTheSize() {
        JsonObject json = toJson(full());
        json.getAsJsonObject("group").remove("band_size");

        SpeciesData data = parse(json).getOrThrow();

        assertEquals(24, data.group().bandSize());
        assertFalse(toJson(data).getAsJsonObject("group").has("band_size"),
                "the file needs no key for it");
    }

    @Test
    void aLeafRuleNeedsNoKey() {
        JsonObject json = toJson(full());
        JsonObject leaves = json.getAsJsonObject("movement").getAsJsonObject("leaves");
        leaves.remove("break_from_growth");
        assertEquals(new LeafRule(LeafRule.Mode.BREAK, 0),
                parse(json).getOrThrow().movement().leaves());

        leaves.remove("mode");
        assertEquals(new LeafRule(LeafRule.Mode.PASS, 0),
                parse(json).getOrThrow().movement().leaves());

        leaves.addProperty("mode", "solid");
        assertEquals(LeafRule.Mode.SOLID, parse(json).getOrThrow().movement().leaves().mode());
        leaves.addProperty("mode", "burn");
        assertTrue(parse(json).error().isPresent(), "an unknown mode must not load");
    }

    @Test
    void theKnownKeyPathsHoldTheTwoNewBlocks() {
        Set<String> paths = SpeciesValidation.knownKeyPaths();

        for (String path : List.of("entity_type", "stats.max_health", "body", "body.weight_class",
                "body.adult_mass_kg", "body.acceleration_ticks", "body.wade_share",
                "body.waterline", "mouth", "mouth.spit_opening", "mouth.spit_opening.side",
                "mouth.spit_opening.up", "mouth.spit_opening.forward", "behaviour.hearing",
                "behaviour.sleep_windows.start", "behaviour.idle", "behaviour.idle.calm_ticks",
                "behaviour.idle.acts", "behaviour.idle.strolls.walk_blocks",
                "behaviour.idle.looks.chance", "behaviour.idle.act_chances",
                "movement.two_block_jump", "diet.avoids",
                "body.spine", "body.spine.nose_reach", "body.spine.trunk",
                "body.spine.trunk.ahead", "body.spine.trunk.top", "movement.turn_radius_blocks",
                "movement.adult_step_height_blocks", "movement.path_node_cap", "movement.leaves",
                "movement.leaves.mode", "movement.leaves.break_from_growth",
                "movement.pace.amble_speed", "movement.heights.duck", "movement.gait.run_shift",
                "movement.gait.leg_shifts.front_left", "movement.gait_by_model",
                "movement.jumps_with_gene",
                "movement.breaks_logs_on_charge", "group.band_limit", "group.band_size",
                "group.band_gap_blocks", "group.roams_freely", "group.pitch_open_blocks",
                "group.pitch_tight_blocks")) {
            assertTrue(paths.contains(path), path);
        }
        assertFalse(paths.contains("body.side"), "a key counts in its own block only");
        assertThrows(UnsupportedOperationException.class, () -> paths.add("body.colour"));
    }

    /** The rules that {@code data} breaks after {@code edit} changed its species file form. */
    private static List<String> breaksOf(SpeciesData data, Consumer<JsonObject> edit) {
        JsonObject json = toJson(data);
        edit.accept(json);
        return SpeciesValidation.ruleBreaks(parse(json).getOrThrow());
    }

    /** {@link #full()} with this value breaks one rule, on this key. */
    private static void assertRefused(String block, String key, double value) {
        assertOneBreak(breaksWith(block, key, value), block + "." + key, String.valueOf(value));
    }

    private static void assertFirstAndLastOfRange(String block, String key, double first,
                                                  double last) {
        assertEquals(List.of(), breaksWith(block, key, first), key + " " + first);
        assertEquals(List.of(), breaksWith(block, key, last), key + " " + last);
    }

    private static List<String> breaksWith(String block, String key, double value) {
        return breaksOf(full(), json -> json.getAsJsonObject(block).addProperty(key, value));
    }

    private static void assertOneBreak(List<String> breaks, String field, String value) {
        assertEquals(1, breaks.size(), "one broken rule: " + breaks);
        assertTrue(breaks.getFirst().startsWith("field=" + field + " value=" + value + " rule="),
                breaks.getFirst());
    }

    /** {@code Codec.INT} would cut 45.5 to 45; a species file gets an error that names 45.5. */
    @Test
    void aFractionForAWholeNumberKeyFails() {
        List<List<String>> wholeNumberKeys = List.of(
                List.of("stats", "health_regen_ticks_per_half_heart"),
                List.of("stats", "stay_after_drink_ticks"),
                List.of("stats", "stay_after_meal_ticks"),
                List.of("group", "group_size_min"),
                List.of("group", "band_limit"),
                List.of("group", "band_size"),
                List.of("movement", "path_node_cap"),
                List.of("breeding", "egg_clutch_max"),
                List.of("breeding", "incubation_minutes"),
                List.of("growth", "growth_days"),
                List.of("behaviour", "call_interval_ticks"),
                List.of("behaviour", "stress_threshold"),
                List.of("behaviour", "tracking_range_chunks"),
                List.of("fossil", "depth_min"));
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
                full.diet(), full.fossil(), full.movement(), full.look(), full.carriedOver(),
                full.body(), full.mouth(), full.bodyProfile()));
        assertThrows(NullPointerException.class, () -> full.withBodyProfile(null));
        assertThrows(NullPointerException.class,
                () -> new SpeciesData.Diet(null, Map.of(), List.of(), List.of()));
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
        assertEquals(20, stats.drinkSecondsToFull(), DELTA);
        assertEquals(new InclusiveRange<>(100, 200), stats.stayAfterDrinkTicks());
        assertEquals(new InclusiveRange<>(100, 200), stats.stayAfterMealTicks());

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
        assertEquals(1, behaviour.senses().hearing(), DELTA);
        assertEquals(0, behaviour.senses().blindSpotDegrees(), DELTA);
        assertFalse(behaviour.senses().corneredDefence());
        assertEquals(12, behaviour.senses().leadSnapDistance(), DELTA);

        assertEquals(10, fallback.movement().turnRateDegPerTick(), DELTA);
        assertEquals(10, fallback.movement().hatchlingTurnRateDegPerTick(), DELTA);
        assertFalse(fallback.movement().twoBlockJump());
        assertEquals(0, fallback.movement().turnRadiusBlocks(), DELTA);
        assertEquals(Optional.empty(), fallback.movement().adultStepHeightBlocks());
        assertEquals(200, fallback.movement().pathNodeCap());
        assertEquals(new LeafRule(LeafRule.Mode.PASS, 0), fallback.movement().leaves());
        assertFalse(fallback.movement().breaksLogsOnCharge());
        assertEquals(Optional.empty(), fallback.group().bandLimit());
        assertTrue(fallback.group().roamsFreely());
        assertEquals(Optional.empty(), fallback.body());
        assertEquals(new BodyProfile(400, 8, 0.55, 0.5), fallback.bodyProfile());
        assertEquals(Optional.empty(), fallback.mouth().spitOpening());

        assertEquals(Constants.modLoc("none"), fallback.diet().diet());
        assertEquals(List.of(), fallback.diet().avoids());
        assertEquals(List.of(), fallback.diet().neverAttacks());
        assertEquals("cretaceous", fallback.fossil().period());
        assertEquals(Map.of(), fallback.fossil().biomes());

        SpeciesData.CarriedOver carried = fallback.carriedOver();
        assertFalse(carried.canFormGroup());
        assertEquals(5.0, carried.eatRatePerDay(), DELTA);
        assertEquals(5.0, carried.drinkRatePerDay(), DELTA);
        assertEquals(2, carried.hungerDrainDays(), DELTA);
        assertEquals(1, carried.thirstDrainDays(), DELTA);
        assertEquals(2.0, carried.staminaDrainPerSecond(), DELTA);
        assertEquals(0.75, carried.uncomfortableThreshold(), DELTA);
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
