package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.Test;

/**
 * {@link SpeciesValidation} names a key typo and each broken value rule of engineering backlog
 * M0.B00 "Validation", one message per rule in the form
 * {@code field=<key> value=<value> rule=<rule>}.
 */
class SpeciesValidationTest {

    /** {@link SpeciesDataCodecTest#full()} with {@code edit} applied to its species file form. */
    private static SpeciesData edited(Consumer<JsonObject> edit) {
        JsonObject json = SpeciesDataCodecTest.toJson(SpeciesDataCodecTest.full());
        edit.accept(json);
        return SpeciesDataCodecTest.parse(json).getOrThrow();
    }

    /** {@link SpeciesDataCodecTest#full()} with {@code block.key} set to {@code value}. */
    private static SpeciesData with(String block, String key, Number value) {
        return edited(json -> json.getAsJsonObject(block).addProperty(key, value));
    }

    /** Asserts exactly one rule break, on {@code field}, that shows {@code value}. */
    private static void assertOneBreak(SpeciesData data, String field, String value) {
        List<String> breaks = SpeciesValidation.ruleBreaks(data);
        assertEquals(1, breaks.size(), "one broken rule: " + breaks);
        String message = breaks.getFirst();
        assertTrue(message.contains("field=" + field + " "), message);
        assertTrue(message.contains("value=" + value + " "), message);
        assertTrue(message.contains("rule="), message);
    }

    @Test
    void anUnknownEggModelIsOneBreak() {
        SpeciesData data = edited(json -> json.getAsJsonObject("look")
                .addProperty("egg_model", "projectnublar:unknown"));
        assertOneBreak(data, "look.egg_model", "projectnublar:unknown");
    }

    @Test
    void aKeyTypoIsNamed() {
        JsonObject json = SpeciesDataCodecTest.toJson(SpeciesDataCodecTest.full());
        JsonObject stats = json.getAsJsonObject("stats");
        stats.add("max_helth", stats.remove("max_health"));
        json.addProperty("entity_typo", "minecraft:pig");
        List<String> unknown = SpeciesValidation.unknownKeys(json);
        assertTrue(unknown.contains("stats.max_helth"), unknown.toString());
        assertTrue(unknown.contains("entity_typo"), unknown.toString());
        assertEquals(2, unknown.size(), unknown.toString());
    }

    @Test
    void anExtraKeyInTheDominanceWeightsIsNamed() {
        JsonObject json = SpeciesDataCodecTest.toJson(SpeciesDataCodecTest.full());
        json.getAsJsonObject("group").getAsJsonObject("dominance_weights")
                .addProperty("rank", 0.1);

        assertEquals(List.of("group.dominance_weights.rank"), SpeciesValidation.unknownKeys(json));
    }

    /** A list entry is named by its index, counted from 0. */
    @Test
    void anExtraKeyInASleepWindowEntryIsNamed() {
        JsonObject json = SpeciesDataCodecTest.toJson(SpeciesDataCodecTest.full());
        json.getAsJsonObject("behaviour").getAsJsonArray("sleep_windows").get(1)
                .getAsJsonObject().addProperty("nap", true);

        assertEquals(List.of("behaviour.sleep_windows[1].nap"),
                SpeciesValidation.unknownKeys(json));
    }

    /** The other nested records: young size ratios, gender weights, shifted windows, variants. */
    @Test
    void anExtraKeyInEveryOtherNestedRecordIsNamed() {
        JsonObject json = SpeciesDataCodecTest.toJson(SpeciesDataCodecTest.full());
        JsonObject growth = json.getAsJsonObject("growth");
        growth.getAsJsonObject("young_size_ratios").addProperty("x", 1);
        growth.getAsJsonObject("gender_size_weights").addProperty("other", 1);
        json.getAsJsonObject("behaviour").getAsJsonArray("shifted_sleep_windows").get(0)
                .getAsJsonObject().addProperty("shift", 1);
        json.getAsJsonObject("look").getAsJsonArray("variants").get(0).getAsJsonObject()
                .addProperty("colour", "red");

        assertEquals(List.of("growth.young_size_ratios.x", "growth.gender_size_weights.other",
                        "behaviour.shifted_sleep_windows[0].shift", "look.variants[0].colour"),
                SpeciesValidation.unknownKeys(json));
    }

    /** A palette entry, its palettes and its offset are records inside a list entry. */
    @Test
    void anExtraKeyInAPaletteEntryIsNamed() {
        JsonObject json = SpeciesDataCodecTest.toJson(SpeciesDataCodecTest.full());
        JsonArray palettes = json.getAsJsonObject("look").getAsJsonArray("palettes");
        JsonObject body = palettes.get(0).getAsJsonObject();
        body.addProperty("colour", "red");
        body.getAsJsonArray("palettes").get(0).getAsJsonObject().addProperty("wieght", 5);
        palettes.get(1).getAsJsonObject().getAsJsonObject("offset").addProperty("hue_shift", 5);

        assertEquals(List.of("look.palettes[0].palettes[0].wieght", "look.palettes[0].colour",
                        "look.palettes[1].offset.hue_shift"),
                SpeciesValidation.unknownKeys(json));
    }

    @Test
    void anOffsetFromALayerWithNoPalettesIsRefused() {
        SpeciesData data = withPalettes("""
                [{"layer": "body", "palettes": [%s]},
                 {"layer": "outline", "offset": {"from": "belly", "hue": 0, "saturation": 0,
                  "lightness": -8}}]""");

        assertOneBreak(data, "look.palettes[1].offset.from", "belly");
    }

    @Test
    void anOffsetFromAnotherVariantsLayerIsRefused() {
        SpeciesData data = withPalettes("""
                [{"layer": "body", "palettes": [%s]},
                 {"variant": "sorna", "layer": "outline", "offset": {"from": "body", "hue": 0,
                  "saturation": 0, "lightness": -8}}]""");

        assertOneBreak(data, "look.palettes[1].offset.from", "body");
    }

    @Test
    void anOffsetChainIsRefused() {
        SpeciesData data = withPalettes("""
                [{"layer": "body", "palettes": [%s]},
                 {"layer": "outline", "offset": {"from": "body", "hue": 0, "saturation": 0,
                  "lightness": -8}},
                 {"layer": "rim", "offset": {"from": "outline", "hue": 0, "saturation": 0,
                  "lightness": -8}}]""");

        assertOneBreak(data, "look.palettes[2].offset.from", "outline");
    }

    @Test
    void aLayerListedTwiceIsRefused() {
        SpeciesData data = withPalettes("""
                [{"layer": "body", "palettes": [%1$s]},
                 {"layer": "body", "palettes": [%1$s]}]""");

        assertOneBreak(data, "look.palettes[1]", "body");
    }

    @Test
    void aLayerListedOnceForEachSexIsAllowed() {
        SpeciesData data = withPalettes("""
                [{"layer": "body", "sex": "male", "palettes": [%1$s]},
                 {"layer": "body", "sex": "female", "palettes": [%1$s]},
                 {"layer": "outline", "sex": "male", "offset": {"from": "body", "hue": 0,
                  "saturation": 0, "lightness": -8}}]""");

        assertEquals(List.of(), SpeciesValidation.ruleBreaks(data));
    }

    @Test
    void aLayerListedForBothSexesAndForOneSexIsRefused() {
        SpeciesData data = withPalettes("""
                [{"layer": "body", "palettes": [%1$s]},
                 {"layer": "body", "sex": "male", "palettes": [%1$s]}]""");

        assertOneBreak(data, "look.palettes[1]", "body");
    }

    @Test
    void anOffsetFromTheOtherSexsLayerIsRefused() {
        SpeciesData data = withPalettes("""
                [{"layer": "body", "sex": "female", "palettes": [%s]},
                 {"layer": "outline", "sex": "male", "offset": {"from": "body", "hue": 0,
                  "saturation": 0, "lightness": -8}}]""");

        assertOneBreak(data, "look.palettes[1].offset.from", "body");
    }

    @Test
    void aLayerNeedsPalettesOrAnOffsetButNotBoth() {
        assertOneBreak(withPalettes("[{\"layer\": \"body\"}]"), "look.palettes[0]", "body");
        assertOneBreak(withPalettes("""
                [{"layer": "belly", "palettes": [%s]},
                 {"layer": "body", "palettes": [%s], "offset": {"from": "belly", "hue": 0,
                  "saturation": 0, "lightness": 0}}]"""), "look.palettes[1]", "body");
    }

    @Test
    void aLayerWhosePalettesAllWeighZeroIsRefused() {
        SpeciesData data = withPalettes("""
                [{"layer": "body", "palettes": [{"hue": [20, 40], "saturation": [20, 30],
                  "lightness": [26, 34], "weight": 0}]}]""");

        assertOneBreak(data, "look.palettes[0].palettes[0].weight", "0");
    }

    /** The families and links of these tests name the layers of {@link #withGroups}. */
    @Test
    void aFamilyAndALinkOfColourLayersBreakNoRule() {
        assertEquals(List.of(), SpeciesValidation.ruleBreaks(withGroups("""
                [{"lead": "body", "members": ["belly", "stripes"]}]""", """
                [{"lead": "belly", "follower": "chin"}]""")));
    }

    @Test
    void anExtraKeyInAFamilyOrALinkIsNamed() {
        JsonObject json = SpeciesDataCodecTest.toJson(SpeciesDataCodecTest.withColourGroups());
        JsonObject look = json.getAsJsonObject("look");
        assertEquals(List.of(), SpeciesValidation.unknownKeys(json));

        look.getAsJsonArray("colour_families").get(0).getAsJsonObject().addProperty("span", 5);
        look.getAsJsonArray("colour_links").get(0).getAsJsonObject().addProperty("chance", 1);

        assertEquals(List.of("look.colour_families[0].span", "look.colour_links[0].chance"),
                SpeciesValidation.unknownKeys(json));
    }

    @Test
    void aFamilyOrALinkOfAnUnknownLayerIsRefused() {
        assertOneBreak(withFamilies("[{\"lead\": \"tail\", \"members\": [\"belly\"]}]"),
                "look.colour_families[0]", "tail");
        assertOneBreak(withFamilies("[{\"lead\": \"body\", \"members\": [\"tail\"]}]"),
                "look.colour_families[0]", "tail");
        assertOneBreak(withLinks("[{\"lead\": \"tail\", \"follower\": \"chin\"}]"),
                "look.colour_links[0]", "tail");
        assertOneBreak(withLinks("[{\"lead\": \"body\", \"follower\": \"tail\"}]"),
                "look.colour_links[0]", "tail");
    }

    @Test
    void aFamilyWithNoMemberIsRefused() {
        assertOneBreak(withFamilies("[{\"lead\": \"body\", \"members\": []}]"),
                "look.colour_families[0].members", "empty");
    }

    @Test
    void aLeadInItsOwnMembersIsRefused() {
        assertOneBreak(withFamilies("[{\"lead\": \"body\", \"members\": [\"belly\", \"body\"]}]"),
                "look.colour_families[0].members", "body");
    }

    @Test
    void aLayerInTwoFamiliesIsRefused() {
        assertOneBreak(withFamilies("""
                [{"lead": "body", "members": ["belly"]},
                 {"lead": "stripes", "members": ["belly"]}]"""),
                "look.colour_families[1]", "belly");
    }

    @Test
    void aLinkFollowerInAFamilyIsRefused() {
        assertOneBreak(withGroups("[{\"lead\": \"body\", \"members\": [\"chin\"]}]",
                        "[{\"lead\": \"belly\", \"follower\": \"chin\"}]"),
                "look.colour_families[0]", "chin");
    }

    /** An offset layer has no colour of its own: it follows its source. */
    @Test
    void anOffsetLayerInAFamilyOrALinkIsRefused() {
        assertOneBreak(withFamilies("[{\"lead\": \"body\", \"members\": [\"outline\"]}]"),
                "look.colour_families[0]", "outline");
        assertOneBreak(withLinks("[{\"lead\": \"belly\", \"follower\": \"outline\"}]"),
                "look.colour_links[0]", "outline");
    }

    @Test
    void aLayerInTwoLinksIsRefused() {
        assertOneBreak(withLinks("""
                [{"lead": "belly", "follower": "chin"},
                 {"lead": "belly", "follower": "stripes"}]"""),
                "look.colour_links[1]", "belly");
        assertOneBreak(withLinks("""
                [{"lead": "belly", "follower": "chin"}, {"lead": "body", "follower": "chin"}]"""),
                "look.colour_links[1]", "chin");
    }

    @Test
    void aFollowerThatLeadsALinkIsRefused() {
        assertOneBreak(withLinks("""
                [{"lead": "body", "follower": "belly"}, {"lead": "belly", "follower": "chin"}]"""),
                "look.colour_links[0].follower", "belly");
        assertOneBreak(withLinks("[{\"lead\": \"belly\", \"follower\": \"belly\"}]"),
                "look.colour_links[0].follower", "belly");
    }

    @Test
    void aFamilyChanceOutsideZeroToOneIsRefused() {
        for (String allowed : List.of("0", "1")) {
            assertEquals(List.of(), SpeciesValidation.ruleBreaks(withFamily("chance", allowed)));
        }
        assertOneBreak(withFamily("chance", "-0.1"), "look.colour_families[0].chance", "-0.1");
        assertOneBreak(withFamily("chance", "1.1"), "look.colour_families[0].chance", "1.1");
    }

    @Test
    void aFamilyHueSpanOutsideZeroTo180IsRefused() {
        for (String allowed : List.of("0", "180")) {
            assertEquals(List.of(), SpeciesValidation.ruleBreaks(withFamily("hue_span", allowed)));
        }
        assertOneBreak(withFamily("hue_span", "-1"), "look.colour_families[0].hue_span", "-1.0");
        assertOneBreak(withFamily("hue_span", "181"), "look.colour_families[0].hue_span", "181.0");
    }

    private static SpeciesData withFamily(String key, String value) {
        return withFamilies("[{\"lead\": \"body\", \"members\": [\"belly\"], \"" + key + "\": "
                + value + "}]");
    }

    private static SpeciesData withFamilies(String families) {
        return withGroups(families, "[]");
    }

    private static SpeciesData withLinks(String links) {
        return withGroups("[]", links);
    }

    /**
     * {@link SpeciesDataCodecTest#full()} with the families and links, and with the colour layers
     * body, belly, stripes and chin, each with palettes, and outline, an offset from body.
     */
    private static SpeciesData withGroups(String families, String links) {
        JsonObject colours = JsonParser.parseString("""
                {"palettes": [
                  {"layer": "body", "median": {"saturation": 25, "lightness": 40},
                   "palettes": [{"hue": [20, 40], "saturation": [20, 30], "lightness": [36, 44]}]},
                  {"layer": "belly", "median": {"saturation": 30, "lightness": 70},
                   "palettes": [{"hue": [30, 40], "saturation": [25, 35], "lightness": [60, 80]}]},
                  {"layer": "stripes", "median": {"saturation": 40, "lightness": 70},
                   "palettes": [{"hue": [20, 40], "saturation": [40, 50], "lightness": [60, 80]}]},
                  {"layer": "chin", "median": {"saturation": 30, "lightness": 70},
                   "palettes": [{"hue": [30, 40], "saturation": [25, 35], "lightness": [60, 80]}]},
                  {"layer": "outline", "median": {"saturation": 25, "lightness": 20},
                   "offset": {"from": "body", "hue": 0, "saturation": 0, "lightness": -20}}]}""")
                .getAsJsonObject();
        colours.add("colour_families", JsonParser.parseString(families));
        colours.add("colour_links", JsonParser.parseString(links));
        return edited(json -> json.add("look", colours));
    }

    /**
     * A skin is a {@code look.variants} id: {@link SpeciesDataCodecTest#full()} lists plain. The
     * same entries with a skin that it does not list break the rule.
     */
    @Test
    void aNamedVariantWithAListedSkinOrTheOwnSetBreaksNoRule() {
        String entries = """
                [{"id": "blue", "skin": "%s", "genes": {"aggression": 40}},
                 {"id": "delta", "genes": {"agility": 10}}]""";
        assertEquals(List.of(), SpeciesValidation.ruleBreaks(
                withNamedVariants(entries.formatted("plain"))));
        assertOneBreak(withNamedVariants(entries.formatted("sorna")),
                "look.named_variants[0].skin", "sorna");
    }

    @Test
    void aNamedVariantWithASkinThatTheSpeciesLacksIsRefused() {
        assertOneBreak(withNamedVariants("""
                [{"id": "blue", "genes": {"aggression": 40}},
                 {"id": "delta", "skin": "sorna", "genes": {"agility": 10}}]"""),
                "look.named_variants[1].skin", "sorna");
    }

    @Test
    void aNamedVariantListedTwiceIsRefused() {
        assertOneBreak(withNamedVariants("""
                [{"id": "blue", "genes": {"aggression": 40}},
                 {"id": "blue", "skin": "plain", "genes": {"agility": 10}}]"""),
                "look.named_variants[1].id", "blue");
    }

    /** A genome saves a pick by its genes, so one with none would be gone after a load. */
    @Test
    void aNamedVariantWithNoGeneIsRefused() {
        assertOneBreak(withNamedVariants("[{\"id\": \"blue\", \"genes\": {}}]"),
                "look.named_variants[0].genes", "empty");
    }

    @Test
    void anExtraKeyInANamedVariantIsNamed() {
        JsonObject json = SpeciesDataCodecTest.toJson(
                withNamedVariants("[{\"id\": \"blue\", \"genes\": {\"agility\": 10}}]"));
        json.getAsJsonObject("look").getAsJsonArray("named_variants").get(0).getAsJsonObject()
                .addProperty("skn", "plain");

        assertEquals(List.of("look.named_variants[0].skn"), SpeciesValidation.unknownKeys(json));
    }

    private static SpeciesData withNamedVariants(String entries) {
        return edited(json -> json.getAsJsonObject("look")
                .add("named_variants", JsonParser.parseString(entries)));
    }

    /** The shade check is the last look rule: it names the species, the sex and the layer. */
    @Test
    void twoLayersOfOneShadeNameTheSpeciesTheSexAndTheLayer() {
        SpeciesData data = withPalettes("""
                [{"layer": "base", "palettes": [{"hue": 30, "saturation": 20, "lightness": 30}]},
                 {"layer": "feet", "sex": "male",
                  "palettes": [{"hue": 30, "saturation": 20, "lightness": 30}]}]""");

        assertOneBreak(data, "look.palettes", "feet");
        String message = SpeciesValidation.ruleBreaks(data).getFirst();
        assertTrue(message.contains("male projectnublar:tyrannosaurus_rex"), message);
    }

    /** The layer table has no crest of a Tyrannosaurus, so none is drawn and none can be alike. */
    @Test
    void aLayerThatNoWholeAnimalDrawsIsInNoShadeCheck() {
        SpeciesData data = withPalettes("""
                [{"layer": "base", "palettes": [{"hue": 30, "saturation": 20, "lightness": 30}]},
                 {"layer": "crest",
                  "palettes": [{"hue": 30, "saturation": 20, "lightness": 30}]}]""");

        assertEquals(List.of(), SpeciesValidation.ruleBreaks(data));
    }

    @Test
    void theSixFilesPass() {
        for (String species : SpeciesDataCodecTest.SHIPPED) {
            assertEquals(List.of(),
                    SpeciesValidation.ruleBreaks(SpeciesDataCodecTest.shipped(species)), species);
        }
    }

    /** The control of {@link #theSixFilesPass}: one change of a shipped file, and it fails. */
    @Test
    void aShippedFileWithTwoLayersOfOneShadeFails() {
        JsonObject json = SpeciesDataCodecTest.toJson(SpeciesDataCodecTest.shipped("triceratops"));
        for (JsonElement entry : json.getAsJsonObject("look").getAsJsonArray("palettes")) {
            JsonObject layer = entry.getAsJsonObject();
            String name = layer.get("layer").getAsString();
            if (layer.get("sex").getAsString().equals("female")
                    && (name.equals("base") || name.equals("belly"))) {
                layer.add("palettes", JsonParser.parseString(
                        "[{\"hue\": 60, \"saturation\": 6, \"lightness\": 45}]"));
            }
        }
        SpeciesData data = SpeciesDataCodecTest.parse(json).getOrThrow();

        assertOneBreak(data, "look.palettes", "belly");
        String message = SpeciesValidation.ruleBreaks(data).getFirst();
        assertTrue(message.contains("female projectnublar:triceratops"), message);
    }

    /**
     * {@link SpeciesDataCodecTest#full()} with {@code palettes} as its {@code look.palettes}; each
     * {@code %s} in it is a valid palette.
     */
    private static SpeciesData withPalettes(String palettes) {
        String palette = "{\"hue\": [20, 40], \"saturation\": [20, 30], \"lightness\": [26, 34]}";
        String list = palettes.replace("%1$s", palette).replace("%s", palette);
        return edited(json -> json.getAsJsonObject("look")
                .add("palettes", JsonParser.parseString(list)));
    }

    @Test
    void aNoteInANestedRecordStaysAllowed() {
        JsonObject json = SpeciesDataCodecTest.toJson(SpeciesDataCodecTest.full());
        json.getAsJsonObject("group").getAsJsonObject("dominance_weights")
                .addProperty("_note", "half of it is the age");
        json.getAsJsonObject("behaviour").getAsJsonArray("sleep_windows").get(0)
                .getAsJsonObject().addProperty("_note", "the night sleep");

        assertEquals(List.of(), SpeciesValidation.unknownKeys(json));
    }

    /**
     * Only the loaders' load-condition keys at the root are not unknown keys. A near miss at the
     * root and a load-condition key inside a block are still named.
     */
    @Test
    void aRealUnknownKeyBesideTheLoadConditionsIsNamed() {
        JsonObject json = SpeciesDataCodecTest.toJson(SpeciesDataCodecTest.full());
        json.add("fabric:load_conditions", new JsonArray());
        json.add("neoforge:conditions", new JsonArray());
        json.add("fabric:load_condition", new JsonArray());
        json.getAsJsonObject("stats").add("neoforge:conditions", new JsonArray());

        assertEquals(List.of("stats.neoforge:conditions", "fabric:load_condition"),
                SpeciesValidation.unknownKeys(json));
    }

    /**
     * {@code fossil.biomes}, {@code diet.prey_preferences}, {@code behaviour.idle.acts} and
     * {@code behaviour.idle.act_chances} are maps: their keys are data.
     */
    @Test
    void theFreeFormMapsTakeAnyKey() {
        JsonObject json = SpeciesDataCodecTest.toJson(SpeciesDataCodecTest.full());
        json.getAsJsonObject("fossil").getAsJsonObject("biomes").addProperty("swamp", 5);
        json.getAsJsonObject("diet").getAsJsonObject("prey_preferences")
                .addProperty("sauropoda", 0.2);
        json.getAsJsonObject("behaviour").getAsJsonObject("idle").getAsJsonObject("acts")
                .addProperty("my_own_clip", 2);
        json.getAsJsonObject("behaviour").getAsJsonObject("idle").getAsJsonObject("act_chances")
                .addProperty("snort", 0.5);

        assertEquals(List.of(), SpeciesValidation.unknownKeys(json));
    }

    @Test
    void anExtraKeyInAStrollOrInTheLooksIsNamed() {
        JsonObject json = SpeciesDataCodecTest.toJson(SpeciesDataCodecTest.full());
        JsonObject idle = json.getAsJsonObject("behaviour").getAsJsonObject("idle");
        idle.getAsJsonArray("strolls").get(1).getAsJsonObject().addProperty("walk_block", 2);
        idle.getAsJsonObject("looks").addProperty("range", 2);

        assertEquals(Set.of("behaviour.idle.strolls[1].walk_block", "behaviour.idle.looks.range"),
                Set.copyOf(SpeciesValidation.unknownKeys(json)));
    }

    @Test
    void aStrollWithBothWalkKeysFails() {
        assertStrollBreak("""
                {"name": "odd", "walk_ticks": [20, 40], "walk_blocks": [2, 3],
                 "stand_ticks": [20, 40]}""", "walk_blocks", "[2, 3]");
    }

    @Test
    void withNoWalkKeyFails() {
        assertStrollBreak("""
                {"name": "odd", "stand_ticks": [20, 40]}""", "walk_ticks", "absent");
    }

    /** The first and the last allowed value load; the next one breaks one rule. */
    @Test
    void theNumbersOfAStrollKeepTheirRanges() {
        String walk = """
                {"name": "odd", "%s": %s, "stand_ticks": [20, 2400]}""";
        assertEquals(List.of(), SpeciesValidation.ruleBreaks(
                withStrolls(walk.formatted("walk_ticks", "[20, 2400]"))));
        assertStrollBreak(walk.formatted("walk_ticks", "[19, 40]"), "walk_ticks", "[19, 40]");
        assertStrollBreak(walk.formatted("walk_ticks", "[20, 2401]"), "walk_ticks", "[20, 2401]");
        assertEquals(List.of(), SpeciesValidation.ruleBreaks(
                withStrolls(walk.formatted("walk_blocks", "[1, 64]"))));
        assertStrollBreak(walk.formatted("walk_blocks", "[0, 4]"), "walk_blocks", "[0, 4]");
        assertStrollBreak(walk.formatted("walk_blocks", "[1, 65]"), "walk_blocks", "[1, 65]");

        String stand = """
                {"name": "odd", "walk_blocks": 2, "stand_ticks": %s, "weight": %d}""";
        assertEquals(List.of(), SpeciesValidation.ruleBreaks(
                withStrolls(stand.formatted("[20, 40]", 100))));
        assertStrollBreak(stand.formatted("[19, 40]", 1), "stand_ticks", "[19, 40]");
        assertStrollBreak(stand.formatted("[20, 2401]", 1), "stand_ticks", "[20, 2401]");
        assertStrollBreak(stand.formatted("[20, 40]", 0), "weight", "0");
        assertStrollBreak(stand.formatted("[20, 40]", 101), "weight", "101");
    }

    @Test
    void aNinthKindFails() {
        assertEquals(List.of(), SpeciesValidation.ruleBreaks(withStrolls(kinds(8))));
        assertOneBreak(withStrolls(kinds(9)), "behaviour.idle.strolls[8]", "kind9");
        assertOneBreak(withStrolls(""), "behaviour.idle.strolls", "empty");
    }

    private static String kinds(int count) {
        return IntStream.rangeClosed(1, count).mapToObj("""
                {"name": "kind%d", "walk_blocks": 2, "stand_ticks": 20}"""::formatted)
                .collect(Collectors.joining(","));
    }

    /** No data can make a small act certain: it must stay a chance. */
    @Test
    void aLookChanceOf1FailsAndOneOf099Loads() {
        assertChance("looks", "chance", 0.99);
    }

    @Test
    void anActChanceOf1FailsAndOneOf0Loads() {
        assertChance("act_chances", "yawn", 0);
    }

    private static void assertChance(String object, String key, double allowed) {
        assertEquals(List.of(), SpeciesValidation.ruleBreaks(withIdle(object, key, allowed)));
        String field = "behaviour.idle." + object + "." + key;
        assertOneBreak(withIdle(object, key, 1), field, "1.0");
        assertOneBreak(withIdle(object, key, -0.1), field, "-0.1");
    }

    @Test
    void theLookRangeAndTheShallowsKeepTheirRanges() {
        for (int allowed : new int[] {4, 32}) {
            assertEquals(List.of(), SpeciesValidation.ruleBreaks(
                    withIdle("looks", "range_blocks", allowed)), "" + allowed);
        }
        assertOneBreak(withIdle("looks", "range_blocks", 3), "behaviour.idle.looks.range_blocks",
                "3");
        assertOneBreak(withIdle("looks", "range_blocks", 33), "behaviour.idle.looks.range_blocks",
                "33");
        assertRange("behaviour.idle", "shallows", 0, 4, -0.5, 4.5);
    }

    @Test
    void theTimesOfTheLooksKeepTheirRanges() {
        assertIdleTicks("behaviour.idle.looks", "again_after_ticks", 0);
        assertIdleTicks("behaviour.idle.looks", "check_every_ticks", 20);
        assertIdleTicks("behaviour.idle.looks", "own_group_every_ticks", 0);
    }

    /** The time divides: 0 cannot, and a time below 0 would make a look certain. */
    @Test
    void aUsedToTimeOfZeroOrBelowOrOfMoreThanADayFails() {
        assertIdleTicks("behaviour.idle", "used_to_ticks", 1);
        assertOneBreak(withTicks("behaviour.idle", "used_to_ticks", -2_400),
                "behaviour.idle.used_to_ticks", "-2400");
    }

    @Test
    void aRelaxedTimeOutsideItsRangeFails() {
        String field = "behaviour.idle.relaxed_after_ticks";
        assertEquals(List.of(), SpeciesValidation.ruleBreaks(withRelaxed(0, 24_000)));
        assertEquals(List.of(), SpeciesValidation.ruleBreaks(withRelaxed(24_000, 24_000)));
        assertOneBreak(withRelaxed(-1, 600), field, "[-1, 600]");
        assertOneBreak(withRelaxed(400, 24_001), field, "[400, 24001]");
        assertTrue(SpeciesValidation.ruleBreaks(withRelaxed(-1, 600)).getFirst()
                .endsWith("rule=within 0 to 24000"));
    }

    @Test
    void aRelaxedTimeWithTheLeastAboveTheMostDoesNotLoad() {
        JsonObject json = SpeciesDataCodecTest.toJson(SpeciesDataCodecTest.full());
        at(json, "behaviour.idle").add("relaxed_after_ticks", JsonParser.parseString("[601, 600]"));

        String message = SpeciesDataCodecTest.parse(json).error().orElseThrow().message();

        assertTrue(message.contains(
                "idle.relaxed_after_ticks: 601 to 600: the least is above the most"), message);
    }

    /** {@code least} and a day load; the next number on each side breaks one rule. */
    private static void assertIdleTicks(String path, String key, int least) {
        String field = path + "." + key;
        for (int allowed : new int[] {least, 24_000}) {
            assertEquals(List.of(), SpeciesValidation.ruleBreaks(withTicks(path, key, allowed)),
                    field + " " + allowed);
        }
        for (int refused : new int[] {least - 1, 24_001}) {
            SpeciesData data = withTicks(path, key, refused);
            assertOneBreak(data, field, String.valueOf(refused));
            String message = SpeciesValidation.ruleBreaks(data).getFirst();
            assertTrue(message.endsWith("rule=within " + least + " to 24000"), message);
        }
    }

    private static SpeciesData withTicks(String path, String key, int ticks) {
        return edited(json -> at(json, path).addProperty(key, ticks));
    }

    private static SpeciesData withRelaxed(int least, int most) {
        return edited(json -> at(json, "behaviour.idle").add("relaxed_after_ticks",
                JsonParser.parseString("[" + least + ", " + most + "]")));
    }

    private static SpeciesData withIdle(String object, String key, Number value) {
        return edited(json -> json.getAsJsonObject("behaviour").getAsJsonObject("idle")
                .getAsJsonObject(object).addProperty(key, value));
    }

    private static SpeciesData withStrolls(String entries) {
        return edited(json -> json.getAsJsonObject("behaviour").getAsJsonObject("idle")
                .add("strolls", JsonParser.parseString("[" + entries + "]")));
    }

    /** Asserts one rule break, on {@code key} of the one stroll, that names its kind. */
    private static void assertStrollBreak(String stroll, String key, String value) {
        SpeciesData data = withStrolls(stroll);
        assertOneBreak(data, "behaviour.idle.strolls[0]." + key, value);
        String message = SpeciesValidation.ruleBreaks(data).getFirst();
        assertTrue(message.contains("the kind odd"), message);
    }

    @Test
    void groupMinAboveMaxFails() {
        assertOneBreak(edited(json -> {
            json.getAsJsonObject("group").addProperty("group_size_min", 7);
            json.getAsJsonObject("group").addProperty("group_size_max", 3);
        }), "group.group_size_min", "7");
    }

    /** The first and the last allowed value load; the next one breaks one rule. */
    @Test
    void theTravelKeysKeepTheirRanges() {
        assertRange("group", "band_gap_blocks", 0, 24, -0.5, 24.5);
        assertRange("group", "pitch_open_blocks", 0.1, 32, 0, 32.5);
        assertRange("group", "pitch_tight_blocks", 0.1, 32, 0, 32.5);
        assertRange("movement", "turn_radius_blocks", 0.5, 32, -0.5, 32.5);
        assertRange("movement", "adult_step_height_blocks", 0.5, 4, 0.25, 4.5);
        for (int allowed : new int[] {50, 2000}) {
            assertEquals(List.of(), SpeciesValidation.ruleBreaks(
                    with("movement", "path_node_cap", allowed)), "" + allowed);
        }
        assertOneBreak(with("movement", "path_node_cap", 49), "movement.path_node_cap", "49");
        assertOneBreak(with("movement", "path_node_cap", 2001), "movement.path_node_cap", "2001");
        assertRange("movement.leaves", "break_from_growth", 0, 1, -0.5, 1.5);
    }

    @Test
    void theAmbleIsAboveZeroAndBelowTheRun() {
        assertRange("movement.pace", "amble_speed", 0.01, 5.99, 0, 6);
        assertOneBreak(withNumber("movement.pace", "amble_speed", 7),
                "movement.pace.amble_speed", "7.0");
        // The end of the range: a file with a pace has both speeds.
        assertOneBreak(edited(json -> {
            json.getAsJsonObject("movement").remove("walk_speed");
            json.getAsJsonObject("movement").remove("run_speed");
        }), "movement.run_speed", "absent");
    }

    /** A skin set that runs slower than its species ambles has the values of its species. */
    @Test
    void aSetDoesNotRunSlowerThanTheAmbleOfItsSpecies() {
        SpeciesData full = SpeciesDataCodecTest.full();
        assertEquals(List.of(), SpeciesValidation.overrideBreaks(full, speeds(1.0, 1.6)));

        List<String> breaks = SpeciesValidation.overrideBreaks(full, speeds(1.0, 1.5));

        assertEquals(1, breaks.size(), breaks.toString());
        assertTrue(breaks.getFirst().startsWith("field=movement.pace.amble_speed value=1.5 "),
                breaks.getFirst());
    }

    private static SkinProfile.Overrides speeds(double walk, double run) {
        return new SkinProfile.Overrides(SkinProfile.GrowthValues.NONE,
                new SkinProfile.MovementValues(Optional.of(walk), Optional.of(run),
                        Optional.empty(), Optional.empty()),
                SkinProfile.BodyValues.NONE);
    }

    @Test
    void aCalmHalfTurnHasATimeAndACircle() {
        assertRange("movement.pace", "calm_half_turn_seconds", 0.5, 30, 0.4, 30.5);
        assertOneBreak(withNumber("movement", "turn_radius_blocks", 0),
                "movement.turn_radius_blocks", "0.0");
        assertEquals(List.of(), SpeciesValidation.ruleBreaks(edited(json -> {
            json.getAsJsonObject("movement").addProperty("turn_radius_blocks", 0);
            json.getAsJsonObject("movement").remove("pace");
        })), "no pace, no circle");
    }

    @Test
    void aPaceSpeedsUpAndBrakes() {
        assertRange("movement.pace", "speed_up_per_second", 0.01, 100, 0, -1);
        assertRange("movement.pace", "brake_per_second", 0.01, 100, 0, -1);
    }

    @Test
    void aDuckedBodyIsLowerThanAnUprightOne() {
        assertRange("movement.heights", "duck", 0.01, 3.99, 0, 4);
        assertOneBreak(withNumber("movement.heights", "walk", 3), "movement.heights.duck", "3.0");
        assertOneBreak(edited(json -> {
            JsonObject heights = json.getAsJsonObject("movement").getAsJsonObject("heights");
            heights.remove("duck");
            heights.addProperty("walk", 0);
        }), "movement.heights.walk", "0.0");
    }

    /** Both the gait of the species and the one of a model of its own. */
    @Test
    void theTwoClipsOfAGaitCanMixAndStep() {
        for (String gait : List.of("movement.gait", "movement.gait_by_model.rex_plain")) {
            assertRange(gait, "feet_settle_seconds", 0.01, 60, 0, -1);
            assertRange(gait, "walk_cycle_blocks", 0.01, 60, 0, -1);
            assertRange(gait, "run_cycle_blocks", 0.01, 60, 0, -1);
            assertRange(gait, "stalk_cycle_blocks", 0.01, 60, 0, -1);
            assertRange(gait, "run_shift", -1, 1, -1.1, 1.1);
            assertRange(gait + ".leg_shifts", "left", -1, 1, -1.1, 1.1);
            assertRange(gait + ".leg_shifts", "right", -1, 1, -1.1, 1.1);
            // 1.1 x 4.40 = 4.84 and 0.97 x 5.00 = 4.85; 1.1 x 4.41 = 4.851.
            assertEquals(List.of(), SpeciesValidation.ruleBreaks(withClips(gait, 4.40, 5)));
            assertOneBreak(withClips(gait, 4.41, 5), gait + ".walk_clip_speed", "4.41");
            assertOneBreak(withClips(gait, 0, 5), gait + ".walk_clip_speed", "0.0");
            assertOneBreak(withClips(gait, 1, 0), gait + ".run_clip_speed", "0.0");
        }
        String upright = "movement.gait.upright_walk";
        assertRange(upright, "cycle_blocks", 0.01, 60, 0, -1);
        // The run clip of the file is made for 6.64: 1.1 x 5.85 = 6.435 and 0.97 x 6.64 = 6.441.
        assertRange(upright, "clip_speed", 0.01, 5.85, 0, 5.86);
    }

    private static SpeciesData withClips(String gait, double walk, double run) {
        return edited(json -> {
            at(json, gait).addProperty("walk_clip_speed", walk);
            at(json, gait).addProperty("run_clip_speed", run);
        });
    }

    @Test
    void anAnimalHasTwoOrFourLegs() {
        String legs = "movement.gait.leg_shifts";
        assertRange(legs, "front_left", -1, 1, -1.1, 1.1);
        assertRange(legs, "front_right", -1, 1, -1.1, 1.1);
        for (String leg : List.of("front_left", "front_right")) {
            assertOneBreak(edited(json -> at(json, legs).remove(leg)), legs, "3 legs");
        }
        assertEquals(List.of(), SpeciesValidation.ruleBreaks(edited(json -> {
            at(json, legs).remove("front_left");
            at(json, legs).remove("front_right");
        })), "two legs");
    }

    /** A file that loads can always be sent to the clients. */
    @Test
    void aFileHasAtMostEightModelsWithShortNames() {
        assertEquals(List.of(), SpeciesValidation.ruleBreaks(withModels(8, "m".repeat(63))));
        assertOneBreak(withModels(9, "m"), "movement.gait_by_model", "9 models");
        String tooLong = "m".repeat(64);
        assertOneBreak(withModels(1, tooLong), "movement.gait_by_model", tooLong + "0");
    }

    private static SpeciesData withModels(int count, String start) {
        return edited(json -> {
            JsonObject gaits = at(json, "movement.gait_by_model");
            JsonElement gait = gaits.remove("rex_plain");
            for (int i = 0; i < count; i++) {
                gaits.add(start + i, gait);
            }
        });
    }

    /** The name of a model is free; the keys of its gait are not. */
    @Test
    void anUnknownKeyInTheGaitOfAModelIsNamed() {
        JsonObject json = SpeciesDataCodecTest.toJson(SpeciesDataCodecTest.full());
        JsonObject gait = at(json, "movement.gait_by_model.rex_plain");
        assertEquals(List.of(), SpeciesValidation.unknownKeys(json));
        gait.addProperty("_basis", "a note");
        gait.addProperty("feet_setle_seconds", 1);
        gait.getAsJsonObject("leg_shifts").addProperty("middle", 0.1);
        at(json, "movement.gait.leg_shifts").addProperty("middle", 0.1);

        assertEquals(Set.of("movement.gait_by_model.rex_plain.feet_setle_seconds",
                        "movement.gait_by_model.rex_plain.leg_shifts.middle",
                        "movement.gait.leg_shifts.middle"),
                Set.copyOf(SpeciesValidation.unknownKeys(json)));
    }

    @Test
    void theSpineKeepsItsRanges() {
        for (String key : List.of("nose_reach", "chest_reach", "hip_reach", "tail_reach",
                "half_width")) {
            assertRange("body.spine", key, 0, 32, -0.5, 32.5);
        }
        assertEquals(List.of(), SpeciesValidation.ruleBreaks(withRearBox("ahead", -16)));
        assertEquals(List.of(), SpeciesValidation.ruleBreaks(withRearBox("ahead", 16)));
        assertOneBreak(withRearBox("ahead", -16.5), "body.spine.trunk[1].ahead", "-16.5");
        assertOneBreak(withRearBox("ahead", 16.5), "body.spine.trunk[1].ahead", "16.5");
        assertEquals(List.of(), SpeciesValidation.ruleBreaks(withRearBox("side", 16)));
        assertOneBreak(withRearBox("side", 0), "body.spine.trunk[1].side", "0.0");
        assertOneBreak(withRearBox("side", 16.5), "body.spine.trunk[1].side", "16.5");
        // The top of this box is 3.82.
        assertOneBreak(withRearBox("bottom", 3.82), "body.spine.trunk[1].bottom", "3.82");
        assertOneBreak(withRearBox("bottom", 4), "body.spine.trunk[1].bottom", "4.0");
        assertEquals(List.of(), SpeciesValidation.ruleBreaks(withRearBox("bottom", -16)));
        assertOneBreak(withRearBox("bottom", -16.5), "body.spine.trunk[1].bottom", "-16.5");
        assertEquals(List.of(), SpeciesValidation.ruleBreaks(withRearBox("top", 32)));
        assertOneBreak(withRearBox("top", 32.5), "body.spine.trunk[1].top", "32.5");
    }

    @Test
    void aBandHasTwoAnimalsOrMoreAndIsNotAboveTheLimit() {
        assertOneBreak(withBands(1, 1), "group.band_limit", "1");
        assertOneBreak(withBands(6, 1), "group.band_size", "1");
        assertOneBreak(withBands(null, 0), "group.band_size", "0");
        assertOneBreak(withBands(6, 7), "group.band_size", "7");
        assertEquals(List.of(), SpeciesValidation.ruleBreaks(withBands(2, 2)));
        assertEquals(List.of(), SpeciesValidation.ruleBreaks(withBands(6, null)));
    }

    /** {@code full()} with these band keys; null for no key. */
    private static SpeciesData withBands(@Nullable Integer limit, @Nullable Integer size) {
        return edited(json -> {
            JsonObject group = json.getAsJsonObject("group");
            group.remove("band_limit");
            group.remove("band_size");
            if (limit != null) {
                group.addProperty("band_limit", limit);
            }
            if (size != null) {
                group.addProperty("band_size", size);
            }
        });
    }

    private static SpeciesData withRearBox(String key, double value) {
        return edited(json -> json.getAsJsonObject("body").getAsJsonObject("spine")
                .getAsJsonArray("trunk").get(1).getAsJsonObject().addProperty(key, value));
    }

    /** {@code path} is a block, or an object in a block. */
    private static void assertRange(String path, String key, double first, double last,
                                    double below, double above) {
        for (double allowed : new double[] {first, last}) {
            assertEquals(List.of(), SpeciesValidation.ruleBreaks(withNumber(path, key, allowed)),
                    key + " " + allowed);
        }
        for (double refused : new double[] {below, above}) {
            assertOneBreak(withNumber(path, key, refused), path + "." + key,
                    String.valueOf(refused));
        }
    }

    private static SpeciesData withNumber(String path, String key, double value) {
        return edited(json -> at(json, path).addProperty(key, value));
    }

    /** The object at a path of block and object keys. */
    private static JsonObject at(JsonObject json, String path) {
        JsonObject object = json;
        for (String part : path.split("\\.")) {
            object = object.getAsJsonObject(part);
        }
        return object;
    }

    /** Clutch, height range, depth and intelligence rating: the other four pairs. */
    @Test
    void everyOtherMinAboveItsMaxFails() {
        SpeciesData data = edited(json -> {
            json.getAsJsonObject("breeding").addProperty("egg_clutch_min", 30);
            json.getAsJsonObject("growth").addProperty("height_range_min", 7.0);
            json.getAsJsonObject("fossil").addProperty("depth_min", 80);
            json.getAsJsonObject("behaviour").addProperty("intelligence_rating_min", 5.0);
        });
        List<String> breaks = SpeciesValidation.ruleBreaks(data);
        assertEquals(4, breaks.size(), breaks.toString());
        List<String> fields = List.of("breeding.egg_clutch_min", "growth.height_range_min",
                "fossil.depth_min", "behaviour.intelligence_rating_min");
        for (String field : fields) {
            String prefix = "field=" + field + " ";
            assertTrue(breaks.stream().anyMatch(message -> message.startsWith(prefix)),
                    field + " in " + breaks);
        }
    }

    @Test
    void hatchSuccessAboveOneFails() {
        assertOneBreak(with("breeding", "hatch_success", 1.5), "breeding.hatch_success", "1.5");
        assertOneBreak(with("breeding", "lab_hatch_success", 1.2),
                "breeding.lab_hatch_success", "1.2");
    }

    @Test
    void aNegativeStatFails() {
        assertOneBreak(with("stats", "attack_damage", -1.0), "stats.attack_damage", "-1.0");
    }

    @Test
    void aSpeedOutsideTheSpeciesRangeFails() {
        assertOneBreak(with("stats", "speed", 2.5), "stats.speed", "2.5");
        assertOneBreak(with("stats", "speed", 0.01), "stats.speed", "0.01");
    }

    @Test
    void aDrinkOutsideItsRangeFails() {
        String seconds = "drink_seconds_to_full";
        assertOneBreak(with("stats", seconds, 0.5), "stats." + seconds, "0.5");
        assertOneBreak(with("stats", seconds, 601), "stats." + seconds, "601.0");

        assertStayRange("stay_after_drink_ticks");
    }

    @Test
    void aStayAfterAMealOutsideItsRangeFails() {
        assertStayRange("stay_after_meal_ticks");
    }

    private static void assertStayRange(String stay) {
        assertOneBreak(withStay(stay, -1, 200), "stats." + stay, "[-1, 200]");
        assertOneBreak(withStay(stay, 100, 12_001), "stats." + stay, "[100, 12001]");
        assertEquals(List.of(), SpeciesValidation.ruleBreaks(withStay(stay, 0, 12_000)));
    }

    private static SpeciesData withStay(String key, int least, int most) {
        return edited(json -> {
            JsonArray stay = new JsonArray();
            stay.add(least);
            stay.add(most);
            json.getAsJsonObject("stats").add(key, stay);
        });
    }

    @Test
    void aSizeAbove15Fails() {
        assertOneBreak(with("body", "wade_max_blocks", 15.5), "body.wade_max_blocks", "15.5");
        assertOneBreak(with("growth", "size_variation_percent", 50.5),
                "growth.size_variation_percent", "50.5");
        assertOneBreak(with("growth", "base_height_blocks", 15.5),
                "growth.base_height_blocks", "15.5");
    }

    /** With 0 days each animal is an adult at once. */
    @Test
    void negativeGrowthDaysFailAndZeroPasses() {
        assertOneBreak(with("growth", "growth_days", -1), "growth.growth_days", "-1");
        assertEquals(List.of(), SpeciesValidation.ruleBreaks(with("growth", "growth_days", 0)));
    }

    @Test
    void aYoungSizeRatioOfZeroOrBelowOrAboveOneFails() {
        assertOneBreak(withYoungSizes(0, 0.32), "growth.young_size_ratios.hatchling", "0.0");
        assertOneBreak(withYoungSizes(-0.08, 0.32), "growth.young_size_ratios.hatchling", "-0.08");
        assertOneBreak(withYoungSizes(0.08, 1.01), "growth.young_size_ratios.infant", "1.01");
        // 8 for 0.08 breaks two rules: it is above 1 and above the infant's ratio.
        List<String> breaks = SpeciesValidation.ruleBreaks(withYoungSizes(8, 0.32));
        assertEquals(2, breaks.size(), breaks.toString());
        assertTrue(breaks.stream().allMatch(message ->
                message.startsWith("field=growth.young_size_ratios.hatchling value=8.0 ")),
                breaks.toString());
        assertEquals(List.of(), SpeciesValidation.ruleBreaks(withYoungSizes(1, 1)));
    }

    /** The base height is 4 blocks, and an adult is 0.01 to 15 blocks high. */
    @Test
    void aSizeWeightThatMakesNoAdultOfAKnownSizeFails() {
        assertOneBreak(withSizeWeights(1, 0), "growth.gender_size_weights.female", "0.0");
        assertOneBreak(withSizeWeights(-1, 1.1), "growth.gender_size_weights.male", "-1.0");
        assertOneBreak(withSizeWeights(1, 1_000), "growth.gender_size_weights.female", "1000.0");
        assertOneBreak(withSizeWeights(3.76, 1), "growth.gender_size_weights.male", "3.76");
        assertEquals(List.of(), SpeciesValidation.ruleBreaks(withSizeWeights(3.75, 0.0025)));
        assertEquals(List.of(), SpeciesValidation.ruleBreaks(withSizeWeights(1, 1.1)));
    }

    private static SpeciesData withSizeWeights(double male, double female) {
        return edited(json -> {
            JsonObject growth = json.getAsJsonObject("growth");
            growth.addProperty("base_height_blocks", 4);
            growth.remove("height_range_min");
            growth.remove("height_range_max");
            JsonObject weights = growth.getAsJsonObject("gender_size_weights");
            weights.addProperty("male", male);
            weights.addProperty("female", female);
        });
    }

    @Test
    void aHatchlingThatIsLargerThanTheInfantFails() {
        assertOneBreak(withYoungSizes(0.33, 0.32), "growth.young_size_ratios.hatchling", "0.33");
        assertEquals(List.of(), SpeciesValidation.ruleBreaks(withYoungSizes(0.32, 0.32)));
    }

    private static SpeciesData withYoungSizes(double hatchling, double infant) {
        return edited(json -> {
            JsonObject ratios =
                    json.getAsJsonObject("growth").getAsJsonObject("young_size_ratios");
            ratios.addProperty("hatchling", hatchling);
            ratios.addProperty("infant", infant);
        });
    }

    @Test
    void aCathemeralSpeciesNeedsWindows() {
        assertOneBreak(edited(json -> json.getAsJsonObject("behaviour").remove("sleep_windows")),
                "behaviour.sleep_windows", "empty");
    }

    @Test
    void anUnknownBiomeGroupFails() {
        assertOneBreak(withBiomePercent("jungle", 10), "fossil.biomes.jungle", "jungle");
    }

    @Test
    void aBiomePercentAbove100Fails() {
        assertOneBreak(withBiomePercent("forest", 101), "fossil.biomes.forest", "101");
    }

    @Test
    void biomePercentIncludesBothEndpointsAndRejectsNegativeValues() {
        assertEquals(List.of(), SpeciesValidation.ruleBreaks(withBiomePercent("forest", 0)));
        assertEquals(List.of(), SpeciesValidation.ruleBreaks(withBiomePercent("forest", 100)));
        assertOneBreak(withBiomePercent("forest", -1), "fossil.biomes.forest", "-1");
    }

    private static SpeciesData withBiomePercent(String group, int percent) {
        return edited(json -> json.getAsJsonObject("fossil").getAsJsonObject("biomes")
                .addProperty(group, percent));
    }

    @Test
    void aDepthPairNeedsBothEnds() {
        assertOneBreak(edited(json -> json.getAsJsonObject("fossil").remove("depth_max")),
                "fossil.depth_max", "absent");
    }

    @Test
    void theDominanceWeightsSumToOne() {
        SpeciesData data = edited(json -> json.getAsJsonObject("group")
                .getAsJsonObject("dominance_weights").addProperty("aggression", 0.3));
        List<String> breaks = SpeciesValidation.ruleBreaks(data);
        assertEquals(1, breaks.size(), breaks.toString());
        assertTrue(breaks.getFirst().startsWith("field=group.dominance_weights value=1.1"),
                breaks.getFirst());
    }

    /**
     * Each weight on its own stays in 0 to 1, so their weighted sum stays there too: age 2,
     * size -1 and aggression 0 sum to 1 but break the rule twice.
     */
    @Test
    void eachDominanceWeightIsWithinZeroToOne() {
        SpeciesData data = edited(json -> {
            JsonObject weights = json.getAsJsonObject("group").getAsJsonObject("dominance_weights");
            weights.addProperty("age", 2.0);
            weights.addProperty("size", -1.0);
            weights.addProperty("aggression", 0.0);
        });
        List<String> breaks = SpeciesValidation.ruleBreaks(data);
        assertEquals(2, breaks.size(), breaks.toString());
        assertTrue(breaks.contains("field=group.dominance_weights.age value=2.0"
                + " rule=within 0.0 to 1.0"), breaks.toString());
        assertTrue(breaks.contains("field=group.dominance_weights.size value=-1.0"
                + " rule=within 0.0 to 1.0"), breaks.toString());
    }

    /**
     * The daily schedule makes one entry per unit of rate per animal each dawn, and the need
     * ticks divide by the rate: 0, a negative rate and 1e9 each fail, for both rates.
     */
    @Test
    void anEatOrDrinkRateOutsideItsSafetyRangeFails() {
        for (double rate : new double[] {0D, -1D, 1e9D}) {
            assertOneBreak(with("carried_over", "eat_rate_per_day", rate),
                    "carried_over.eat_rate_per_day", String.valueOf(rate));
            assertOneBreak(with("carried_over", "drink_rate_per_day", rate),
                    "carried_over.drink_rate_per_day", String.valueOf(rate));
        }
    }

    @Test
    void aRateAboveZeroUpTo100Passes() {
        assertEquals(List.of(), SpeciesValidation.ruleBreaks(
                with("carried_over", "eat_rate_per_day", 100.0)));
        assertEquals(List.of(), SpeciesValidation.ruleBreaks(
                with("carried_over", "drink_rate_per_day", 0.5)));
    }

    /** A step divides the bar by the days: 0 divides by zero, and a negative one fills the bar. */
    @Test
    void drainDaysOfHungerAndThirstAreAQuarterTo30() {
        for (String key : List.of("hunger_drain_days", "thirst_drain_days")) {
            for (double days : new double[] {0.25, 30}) {
                assertEquals(List.of(), SpeciesValidation.ruleBreaks(
                        with("carried_over", key, days)), key + " " + days);
            }
            for (double days : new double[] {-1, 0, 0.24, 30.1}) {
                assertOneBreak(with("carried_over", key, days),
                        "carried_over." + key, String.valueOf(days));
            }
        }
    }

    /**
     * Every number of the record is finite, wherever it sits, and a non-finite one breaks one
     * rule only. A file can hold {@code 1e400}, which reads as Infinity; NaN comes only from a
     * lenient reader or from code, so this test puts it in the parsed tree.
     */
    @Test
    void aNumberThatIsNotFiniteFailsOnce() {
        SpeciesData infinite = edited(json -> json.getAsJsonObject("carried_over")
                .add("eat_rate_per_day", JsonParser.parseString("1e400")));
        assertOneBreak(infinite, "carried_over.eat_rate_per_day", "Infinity");
        assertOneBreak(with("stats", "speed", Double.NaN), "stats.speed", "NaN");
        SpeciesData nanPrey = edited(json -> json.getAsJsonObject("diet")
                .getAsJsonObject("prey_preferences").addProperty("ceratopsidae", Double.NaN));
        assertOneBreak(nanPrey, "diet.prey_preferences.ceratopsidae", "NaN");
    }

    @Test
    void aValidRecordHasNoBreaks() {
        assertEquals(List.of(), SpeciesValidation.ruleBreaks(SpeciesDataCodecTest.full()));
    }

    /** A dinosaur with no species record loads with the fallback, so it must pass the rules too. */
    @Test
    void theFallbackHasNoBreaks() {
        assertEquals(List.of(), SpeciesValidation.ruleBreaks(SpeciesData.FALLBACK));
    }
}
