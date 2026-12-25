package net.dumbcode.projectnublar.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.NamedVariant;
import net.dumbcode.projectnublar.api.dinosaur.SkinProfile;
import net.dumbcode.projectnublar.api.dinosaur.SkinSet;
import net.dumbcode.projectnublar.api.dinosaur.SkinSets;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import net.dumbcode.projectnublar.config.ColourGates;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The skin sets of a data pack's species file, {@code look.variants}: a mistake in one entry costs
 * the player that skin set only. Each test loads the Velociraptor file of the mod with other skin
 * sets and a health of 99; the file that the mod ships has 35, so the health tells which file
 * loaded. The Velociraptor is 2.1 blocks high, walks at 2.2 and runs at 7.5 blocks per second.
 */
class SkinSetEntriesTest {
    private static final Identifier RAPTOR = Constants.modLoc("velociraptor");
    private static final double PACK_HEALTH = 99;
    private static final double SHIPPED_HEALTH = 35;
    private static final double DELTA = 1e-9;
    private static final String SORNA =
            "{'id': 'sorna', 'texture_set': 'sorna', 'biome_groups': ['forest', 'hills']}";
    private static final String ISLA =
            "{'id': 'isla', 'texture_set': 'isla', 'biome_group': 'desert'}";

    private final List<String> errors = new ArrayList<>();
    private final List<String> warnings = new ArrayList<>();

    /** The bad references of the last file. */
    private ReferenceReport.SpeciesCheck references;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void everyKeyOfAnEntryReachesTheSet() {
        SpeciesData species =
                load(
                        """
                        {'_basis': 'a note', 'id': 'sorna', 'texture_set': 'raptor/sorna',
                         'biome_groups': ['badlands', 'caves'], 'male_colour_strength': 0.65,
                         'model': {'files': 'projectnublar:velociraptor_sorna',
                                   'height_blocks': 2.3, 'bounds_width': 3, 'bounds_height': 64},
                         'overrides': {'_why': 'a note', 'growth': {'base_height_blocks': 2.4},
                                       'movement': {'run_speed': 8, 'turn_rate_deg_per_tick': 12},
                                       'body': {'wade_share': 0.5}}}\
                        """);

        assertEquals(List.of(), errors);
        assertEquals(List.of(), warnings);
        SkinSet sorna = SkinSets.resolve(SkinSets.of(species), "sorna");
        assertEquals("raptor/sorna", sorna.textureSet());
        assertEquals(List.of(BiomeGroup.BADLANDS, BiomeGroup.CAVES), sorna.biomeGroups());
        assertEquals(0.65, sorna.maleColourStrength(), DELTA);
        assertEquals(Constants.modLoc("velociraptor_sorna"), sorna.model().orElseThrow().files());
        assertEquals(2.3, sorna.model().orElseThrow().heightBlocks(), DELTA);
        assertEquals(2.4, sorna.numbers().adultHeightBlocks(), DELTA);
        assertEquals(2.2, sorna.numbers().walkSpeed(), DELTA);
        assertEquals(8, sorna.numbers().runSpeed(), DELTA);
        assertEquals(12, sorna.numbers().turnRateDegrees(), DELTA);
        assertEquals(20, sorna.numbers().hatchlingTurnRateDegrees(), DELTA);
        SkinProfile profile = SkinSets.profile(species, "sorna");
        assertEquals(0.5, profile.body().wadeShare(), DELTA);
        assertEquals(0.61, profile.body().waterline(), DELTA);
        assertEquals(425, profile.body().adultMassKg(), DELTA);
    }

    @Test
    void anEntryWithNoIdIsDroppedAloneWithOneError() {
        for (String broken :
                List.of(
                        "{'texture_set': 'jp', 'biome_groups': ['caves']}",
                        "{'id': '', 'texture_set': 'jp'}",
                        "{'id': 3, 'texture_set': 'jp'}",
                        "{'id': 'jp', 'biome_groups': ['caves']}",
                        "{'id': 'jp', 'texture_set': 'jp', 'biome_groups': 'caves'}",
                        "'jp'")) {
            errors.clear();

            SpeciesData species = load(SORNA, broken, ISLA);

            assertEquals(List.of("", "sorna", "isla"), idsOf(species), broken);
            assertOneError("look.variants[1]");
        }
    }

    @Test
    void aRepeatedIdKeepsTheFirstEntry() {
        SpeciesData species =
                load(SORNA, "{'id': 'sorna', 'texture_set': 'other', 'biome_groups': ['caves']}");

        assertEquals(List.of("", "sorna"), idsOf(species));
        assertEquals("sorna", SkinSets.of(species).get(1).textureSet());
        assertTrue(SkinSets.of(species).getFirst().biomeGroups().contains(BiomeGroup.CAVES));
        assertOneError("look.variants[1]", "(sorna)");
    }

    /** The id of an entry that did not load is free for the next one. */
    @Test
    void aGoodEntryAfterABrokenOneWithItsIdLoads() {
        SpeciesData species =
                loadWithNamed(
                        List.of("{'id': 'blue', 'skin': 'sorna', 'genes': {'agility': 10}}"),
                        "{'id': 'sorna', 'texture_set': 'Not A Path'}",
                        SORNA);

        assertEquals(List.of("", "sorna"), idsOf(species));
        assertEquals("sorna", SkinSets.of(species).get(1).textureSet());
        assertEquals(List.of("blue"), namedOf(species));
        assertOneError("look.variants[0]");
    }

    @Test
    void anUnknownKeyInOneEntryDropsThatEntryOnly() {
        SpeciesData species =
                load("{'id': 'jp', 'texture_set': 'jp', 'biome_grups': ['caves']}", SORNA);

        assertEquals(List.of("", "sorna"), idsOf(species));
        assertOneError("(jp)", "unknown key look.variants[0].biome_grups");

        errors.clear();
        species =
                load(
                        SORNA,
                        """
                        {'id': 'jp', 'texture_set': 'jp',
                         'model': {'files': 'projectnublar:jp', 'height_blocks': 2,
                                   'bounds_width': 2, 'bounds_height': 2, 'depth': 2}}\
                        """);

        assertEquals(List.of("", "sorna"), idsOf(species));
        assertOneError("(jp)", "unknown key look.variants[1].model.depth");
    }

    @Test
    void anUnknownBiomeGroupDropsThatEntryOnly() {
        SpeciesData species =
                load(
                        "{'id': 'jp', 'texture_set': 'jp', 'biome_groups': ['caves', 'jungle']}",
                        "{'id': 'jw', 'texture_set': 'jw', 'biome_group': 'ocean'}",
                        SORNA);

        assertEquals(List.of("", "sorna"), idsOf(species));
        assertEquals(2, errors.size(), errors.toString());
        assertTrue(errors.getFirst().contains("(jp)"), errors.getFirst());
        assertTrue(errors.getFirst().contains("value=jungle"), errors.getFirst());
        assertTrue(errors.getLast().contains("value=ocean"), errors.getLast());
        assertTrue(SkinSets.of(species).getFirst().biomeGroups().contains(BiomeGroup.CAVES));
    }

    /** 17 characters with 33 bytes: the bound counts bytes, as the packet to the clients does. */
    @Test
    void anEntryWithAnIdOfThirtyThreeBytesIsDroppedAlone() {
        String longest = "\u00e9".repeat(16);
        assertEquals(List.of("", longest), idsOf(load(entryOf(longest, "jp"))));
        assertEquals(List.of(), errors);

        SpeciesData species = load(entryOf(longest + "a", "jp"), SORNA);

        assertEquals(List.of("", "sorna"), idsOf(species));
        assertOneError("field=look.variants[0].id");
    }

    @Test
    void aValueOutsideItsRangeDropsThatEntryOnly() {
        String model =
                "{'id': 'jp', 'texture_set': 'jp', 'model': {'files': '%s', 'height_blocks': %s,"
                        + " 'bounds_width': %s, 'bounds_height': %s}}";
        String strength = "{'id': 'jp', 'texture_set': 'jp', 'male_colour_strength': %s}";
        Map<String, String> fieldOfEntry =
                Map.of(
                        entryOf("jp", "x".repeat(33)), "texture_set",
                        entryOf("jp", "Raptor JP"), "texture_set",
                        strength.formatted("0.05"), "male_colour_strength",
                        strength.formatted("1.1"), "male_colour_strength",
                        model.formatted("projectnublar:" + "x".repeat(51), 2, 2, 2), "model.files",
                        model.formatted("projectnublar:jp", "15.5", 2, 2), "model.height_blocks",
                        model.formatted("projectnublar:jp", "0.001", 2, 2), "model.height_blocks",
                        model.formatted("projectnublar:jp", 2, 0, 2), "model.bounds_width",
                        model.formatted("projectnublar:jp", 2, 2, "64.5"), "model.bounds_height",
                        model.formatted("projectnublar:jp", 2, 2, "1e400"), "model.bounds_height");
        fieldOfEntry.forEach((entry, field) -> {
            errors.clear();
            assertEquals(List.of("", "sorna"), idsOf(load(entry, SORNA)), entry);
            assertOneError("field=look.variants[0]." + field + " ");
        });

        errors.clear();
        load(
                strength.formatted("0.1"),
                model.formatted("projectnublar:" + "x".repeat(50), 15, "0.1", 64)
                        .replace("'id': 'jp'", "'id': 'jw'"));
        assertEquals(List.of(), errors, "the first and last value of each range");
    }

    @Test
    void aNamedVariantOfADroppedEntryGoesWithIt() {
        SpeciesData species =
                loadWithNamed(
                        List.of(
                                "{'id': 'blue', 'skin': 'jw', 'genes': {'agility': 10}}",
                                "{'id': 'delta', 'genes': {'agility': 10}}",
                                "{'id': 'echo', 'skin': 'jw', 'genes': {}}",
                                "{'id': 'alpha', 'skin': 'sorna', 'genes': {'agility': 10}}"),
                        SORNA,
                        "{'id': 'jw', 'texture_set': 'jw', 'biome_groups': ['jungle']}");

        assertEquals(PACK_HEALTH, species.stats().maxHealth(), DELTA);
        assertEquals(List.of("delta", "alpha"), namedOf(species));
        assertOneError("(jw)", "blue", "echo");
    }

    /** The names of the variants that stay are free: one is that of a variant that left. */
    @Test
    void aNamedVariantOfAnyNameStaysBesideOneThatLeft() {
        SpeciesData species =
                loadWithNamed(
                        List.of(
                                "{'id': 'blue', 'skin': 'jw', 'genes': {'agility': 10}}",
                                "{'id': 'blue', 'genes': {'agility': 20}}",
                                "{'id': 'left_out_0', 'genes': {'agility': 10}}",
                                "{'id': 'echo', 'skin': 'jw', 'genes': {'agility': 10}}",
                                "{'id': 'left_out_1', 'genes': {'agility': 10}}"),
                        "{'id': 'jw', 'texture_set': 'jw', 'biome_groups': ['jungle']}");

        assertEquals(PACK_HEALTH, species.stats().maxHealth(), DELTA);
        assertEquals(List.of("blue", "left_out_0", "left_out_1"), namedOf(species));
        assertEquals(
                List.of(20.0),
                List.copyOf(species.look().namedVariants().getFirst().genes().values()));
        assertOneError("(jw)", "blue, echo");
    }

    /** The owner of the data pack counts the entries in the file, with those that left. */
    @Test
    void aMessageNamesTheIndexOfANamedVariantInTheFile() {
        List<String> named =
                List.of(
                        "{'id': 'blue', 'skin': 'jw', 'genes': {'agility': 10}}",
                        "{'id': 'delta', 'genes': {}}",
                        "{'id': 'echo', 'skin': 'jw', 'genes': {'agility': 10}}",
                        "{'id': 'alpha', 'skin': 'nublar', 'genes': {'agility': 10}, 'gene': 1}",
                        "{'id': 'alpha', 'genes': {'agility': 10}}");

        loadWithNamed(
                named, SORNA, "{'id': 'jw', 'texture_set': 'jw', 'biome_groups': ['jungle']}");

        assertEquals(2, errors.size(), errors.toString());
        String line = errors.getLast();
        assertTrue(line.contains("field=look.named_variants[1].genes "), line);
        assertTrue(line.contains("unknown key look.named_variants[3].gene;"), line);
        assertTrue(line.contains("field=look.named_variants[4].id value=alpha"), line);
        List<String> report = ReferenceReport.lines(references.faults(), null);
        assertEquals(1, report.size(), report.toString());
        assertTrue(
                report.getFirst().contains(" look.named_variants[3].skin nublar "),
                report.getFirst());
    }

    /** The limit of 16 counts the entries as the file lists them, as that of the skin sets does. */
    @Test
    void seventeenNamedVariantsStopTheFileAlsoWhenOneLeaves() {
        for (int count : new int[] {16, 17}) {
            errors.clear();
            List<String> named = new ArrayList<>();
            named.add("{'id': 'blue', 'skin': 'jw', 'genes': {'agility': 10}}");
            for (int i = 1; i < count; i++) {
                named.add("{'id': 'v" + i + "', 'genes': {'agility': 10}}");
            }

            SpeciesData species = loadWithNamed(named, "{'id': 'jw'}");

            boolean loads = count == 16;
            assertEquals(loads ? PACK_HEALTH : SHIPPED_HEALTH, species.stats().maxHealth(), DELTA);
            assertEquals(loads ? 15 : 0, species.look().namedVariants().size());
            assertEquals(loads ? 1 : 2, errors.size(), errors.toString());
        }
    }

    @Test
    void aNamedVariantWithASkinThatNoEntryHasStopsTheFile() {
        SpeciesData species =
                loadWithNamed(
                        List.of("{'id': 'blue', 'skin': 'nublar', 'genes': {'agility': 10}}"),
                        SORNA,
                        "{'id': 'jw', 'texture_set': 'jw', 'biome_groups': ['jungle']}");

        assertEquals(SHIPPED_HEALTH, species.stats().maxHealth(), DELTA);
        assertEquals(2, errors.size(), errors.toString());
        assertTrue(errors.getLast().contains("bad reference"), errors.getLast());
    }

    /** The set keeps its textures and its biomes, and is as large and as fast as the species. */
    @Test
    void aBrokenOverrideLeavesTheSetAtTheSpeciesValuesWithOneError() {
        for (String overrides :
                List.of(
                        "{'growth': {'base_height_blocks': 2.4, 'growth_days': 3}}",
                        "{'growth': {'base_height_blocks': 'tall'}, 'body': {'wade_share': 0.5}}",
                        "{'growth': {'base_height_blocks': 15.5}}",
                        "{'growth': {'base_height_blocks': 1e400}}",
                        "{'movement': {'turn_rate_deg_per_tick': 31}}",
                        "{'movement': {'walk_speed': 7.6}}",
                        "{'movement': {'two_block_jump': false}}",
                        "{'body': {'acceleration_ticks': 7.5}}",
                        "{'body': {'acceleration_ticks': 0}}",
                        "{'body': {'wade_share': 1.5}}",
                        "{'body': {'waterline': 0.1}}",
                        "{'body': {'adult_mass_kg': 500}}",
                        "{'growth': 5}",
                        "5")) {
            errors.clear();

            SpeciesData species = load(withOverrides(overrides));

            assertEquals(PACK_HEALTH, species.stats().maxHealth(), DELTA, overrides);
            assertEquals(List.of("", "jp"), idsOf(species), overrides);
            assertEquals(List.of(BiomeGroup.CAVES), SkinSets.of(species).get(1).biomeGroups());
            assertEquals(SkinSets.profile(species, ""), SkinSets.profile(species, "jp"), overrides);
            assertOneError("look.variants[0]", "(jp)", "overrides");
        }
    }

    /** 2.1 blocks × 1.1. */
    @Test
    void anOverrideOfElevenTenthsOfTheHeightGivesThatHeight() {
        SpeciesData species = load(withOverrides("{'growth': {'base_height_blocks': 2.31}}"));

        assertEquals(List.of(), errors);
        SkinSet set = SkinSets.resolve(SkinSets.of(species), "jp");
        assertEquals(2.31, set.numbers().adultHeightBlocks(), DELTA);
        assertEquals(2.31, SkinSets.profile(species, "jp").growth().baseHeightBlocks(), DELTA);
        assertEquals(2.1, SkinSets.of(species).getFirst().numbers().adultHeightBlocks(), DELTA);
        assertEquals(2.1, species.growth().baseHeightBlocks(), DELTA);
    }

    /** The lowest height is fine alone; the highest one of the species is below it. */
    @Test
    void anOverrideThatBreaksTheGrowthCheckIsRefused() {
        JsonObject file = fileWith(withOverrides("{'growth': {'height_range_min': 3}}"));
        file.getAsJsonObject("growth").addProperty("height_range_max", 2.5);

        SpeciesData species = load(file);

        assertEquals(PACK_HEALTH, species.stats().maxHealth(), DELTA);
        assertEquals(Optional.empty(), SkinSets.profile(species, "jp").growth().heightRangeMin());
        assertEquals(Optional.of(2.5), SkinSets.profile(species, "jp").growth().heightRangeMax());
        assertOneError("(jp)", "growth.height_range_min", "2.5");
    }

    /**
     * With a female 1.1 times as high as the base height, a set of 14 blocks would have females of
     * 15.4. A set of 13.6 blocks has females of 14.96.
     */
    @Test
    void aSetWithFemalesOverFifteenBlocksGetsTheSpeciesValues() {
        for (double height : new double[] {13.6, 14}) {
            errors.clear();
            JsonObject file =
                    fileWith(
                            withOverrides(
                                    "{'growth': {'base_height_blocks': "
                                            + height
                                            + "}, 'movement': {'run_speed': 8}}"));
            file.getAsJsonObject("growth")
                    .add("gender_size_weights", json("{'male': 1, 'female': 1.1}"));

            SpeciesData species = load(file);

            boolean fits = height < 14;
            assertEquals(PACK_HEALTH, species.stats().maxHealth(), DELTA);
            assertEquals(List.of("", "jp"), idsOf(species));
            SkinSet set = SkinSets.of(species).get(1);
            assertEquals(fits ? height : 2.1, set.numbers().adultHeightBlocks(), DELTA);
            assertEquals(fits ? 8 : 7.5, set.numbers().runSpeed(), DELTA);
            if (fits) {
                assertEquals(List.of(), errors);
            } else {
                assertOneError("(jp)", "growth.gender_size_weights.female", "14.0");
            }
        }
    }

    /** No code reads the speed stat, so a set with it would not be faster. */
    @Test
    void statsSpeedIsNoOverrideKey() {
        SpeciesData species =
                load(
                        withOverrides(
                                "{'stats': {'speed': 0.6},"
                                        + " 'growth': {'base_height_blocks': 2.4}}"));

        assertEquals(List.of("", "jp"), idsOf(species));
        assertEquals(2.1, SkinSets.of(species).get(1).numbers().adultHeightBlocks(), DELTA);
        assertOneError("unknown key look.variants[0].overrides.stats");
    }

    @Test
    void theSwitchSpeedIsAcceptedAsAnOverrideAndCheckedByItsRange() {
        String override = "{'movement': {'walk_to_run_switch_speed': %s}}";
        for (double allowed : new double[] {0.5, 4, 12}) {
            SpeciesData species = load(withOverrides(override.formatted(allowed)));

            assertEquals(List.of(), errors);
            assertEquals(
                    Optional.of(allowed),
                    SkinSets.profile(species, "jp").movement().walkToRunSwitchSpeed());
        }
        for (double refused : new double[] {0.4, 12.5}) {
            errors.clear();

            SpeciesData species = load(withOverrides(override.formatted(refused)));

            assertEquals(
                    Optional.empty(),
                    SkinSets.profile(species, "jp").movement().walkToRunSwitchSpeed());
            assertOneError("field=movement.walk_to_run_switch_speed value=" + refused);
        }
    }

    /** The range is one of the override alone: the file and the set stay with any species value. */
    @Test
    void aSwitchSpeedOfTheSpeciesNeedsNoRange() {
        for (double speed : new double[] {0, 0.4, 20}) {
            JsonObject file = fileWith(withOverrides("{'movement': {'walk_speed': 2.4}}"));
            file.getAsJsonObject("movement").addProperty("walk_to_run_switch_speed", speed);

            SpeciesData species = load(file);

            assertEquals(List.of(), errors);
            assertEquals(PACK_HEALTH, species.stats().maxHealth(), DELTA);
            SpeciesData.Movement movement = SkinSets.profile(species, "jp").movement();
            assertEquals(Optional.of(2.4), movement.walkSpeed());
            assertEquals(Optional.of(speed), movement.walkToRunSwitchSpeed());
        }
    }

    @Test
    void aGroupOfTwoSetsBelongsToTheFirstWithOneWarning() {
        SpeciesData species =
                load(
                        SORNA,
                        ISLA,
                        "{'id': 'jp', 'texture_set': 'jp',"
                                + " 'biome_groups': ['hills', 'caves', 'desert']}");

        assertEquals(List.of(), errors);
        List<SkinSet> sets = SkinSets.of(species);
        assertEquals(List.of(BiomeGroup.FOREST, BiomeGroup.HILLS), sets.get(1).biomeGroups());
        assertEquals(List.of(BiomeGroup.DESERT), sets.get(2).biomeGroups());
        assertEquals(List.of(BiomeGroup.CAVES), sets.get(3).biomeGroups());
        assertEquals(1, warnings.size(), warnings.toString());
        String line = warnings.getFirst();
        assertTrue(line.contains("projectnublar:velociraptor"), line);
        assertTrue(line.contains("(jp)") && line.contains("hills, desert"), line);
    }

    /**
     * Only a list of 1 to 16 entries is read entry by entry. Without its file the species has the
     * built-in one of the mod, with the Sorna set of that file and none of the broken list.
     */
    @Test
    void aListThatIsNoListOrTooLongStopsTheFile() {
        JsonObject noList = fileWith();
        noList.getAsJsonObject("look").add("variants", json(SORNA));
        SpeciesData builtIn = load(noList);
        assertEquals(SHIPPED_HEALTH, builtIn.stats().maxHealth(), DELTA);
        assertEquals(List.of("", "sorna"), idsOf(builtIn));
        assertEquals(1, errors.size(), errors.toString());

        for (int count : new int[] {16, 17}) {
            errors.clear();
            String[] entries = new String[count];
            for (int i = 0; i < count; i++) {
                entries[i] = entryOf("set_" + i, "jp");
            }

            SpeciesData species = load(entries);

            boolean loads = count == 16;
            assertEquals(loads ? PACK_HEALTH : SHIPPED_HEALTH, species.stats().maxHealth(), DELTA);
            List<String> expected = new ArrayList<>(List.of(""));
            if (loads) {
                for (int i = 0; i < count; i++) {
                    expected.add("set_" + i);
                }
            } else {
                expected.add("sorna");
            }
            assertEquals(expected, idsOf(species));
            assertEquals(loads ? 0 : 1, errors.size(), errors.toString());
        }
    }

    /** At a world start the same files are read two times. */
    @Test
    void aLoadLeavesTheFileAsItWas() {
        JsonObject file = fileWith(SORNA, "{'id': 'jp'}", withOverrides("{'stats': {'speed': 1}}"));
        JsonElement before = file.deepCopy();

        load(file);
        List<String> firstErrors = List.copyOf(errors);
        errors.clear();
        load(file);

        assertEquals(before, file);
        assertEquals(2, firstErrors.size(), firstErrors.toString());
        assertEquals(firstErrors, errors);
    }

    private void assertOneError(String... parts) {
        assertEquals(1, errors.size(), errors.toString());
        String line = errors.getFirst();
        assertTrue(line.contains("projectnublar:velociraptor"), line);
        for (String part : parts) {
            assertTrue(line.contains(part), part + " is not in: " + line);
        }
    }

    private static List<String> idsOf(SpeciesData species) {
        return SkinSets.of(species).stream().map(SkinSet::id).toList();
    }

    private static List<String> namedOf(SpeciesData species) {
        return species.look().namedVariants().stream().map(NamedVariant::id).toList();
    }

    private static String entryOf(String id, String textureSet) {
        return "{'id': '" + id + "', 'texture_set': '" + textureSet + "'}";
    }

    private static String withOverrides(String overrides) {
        return "{'id': 'jp', 'texture_set': 'jp', 'biome_groups': ['caves'], 'overrides': "
                + overrides
                + "}";
    }

    private SpeciesData load(String... entries) {
        return load(fileWith(entries));
    }

    private SpeciesData loadWithNamed(List<String> named, String... entries) {
        JsonObject file = fileWith(entries);
        JsonArray list = new JsonArray();
        named.forEach(entry -> list.add(json(entry)));
        file.getAsJsonObject("look").add("named_variants", list);
        return load(file);
    }

    /**
     * Loads one file as a data pack does. The cow type stands for the Velociraptor, which the unit
     * tests do not have.
     */
    private SpeciesData load(JsonObject file) {
        references = new ReferenceReport.SpeciesCheck(Set.of(RAPTOR));
        Map<EntityType<?>, SpeciesData> loaded =
                SpeciesReloadListener.decodeAll(
                        Map.of(RAPTOR, file),
                        SpeciesReloadListener::builtInFile,
                        id -> id.equals(RAPTOR) ? Optional.of(EntityTypes.COW) : Optional.empty(),
                        ColourGates.DEFAULTS,
                        errors::add,
                        warnings::add,
                        new SpeciesReloadListener.BodySheets(
                                WeightClassReloadListener.builtIn(),
                                WeightClassReloadListener.builtIn(),
                                warnings::add,
                                warnings::add),
                        references);
        SpeciesData species = loaded.get(EntityTypes.COW);
        assertNotNull(species, errors.toString());
        return species;
    }

    private static JsonObject fileWith(String... entries) {
        JsonObject file = SpeciesReloadListener.builtInFile(RAPTOR).orElseThrow().getAsJsonObject();
        file.getAsJsonObject("stats").addProperty("max_health", PACK_HEALTH);
        JsonArray variants = new JsonArray();
        for (String entry : entries) {
            variants.add(json(entry));
        }
        file.getAsJsonObject("look").add("variants", variants);
        return file;
    }

    /** The JSON of a text with single quotes for readability. */
    private static JsonElement json(String text) {
        return JsonParser.parseString(text.replace('\'', '"'));
    }
}
