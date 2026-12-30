package net.dumbcode.projectnublar.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.BodyProfile;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.api.dinosaur.WeightClass;
import net.dumbcode.projectnublar.api.dinosaur.WeightClassSheet;
import net.dumbcode.projectnublar.api.fossil.FossilSet;
import net.dumbcode.projectnublar.api.fossil.FossilTable;
import net.dumbcode.projectnublar.config.ColourGates;
import net.dumbcode.projectnublar.config.InMemoryConfig;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.InactiveProfiler;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * {@link SpeciesReloadListener#decodeAll} and {@link SpeciesRegistry} (engineering backlog M0.B00
 * "Species data" and "Validation"): a broken species file takes the mod's built-in file with the
 * same id, or is left out when there is none, with one log line that names it; the other files
 * load, and a type with no record gets {@link SpeciesData#FALLBACK}. The unit tests have only
 * vanilla entity types, so the files name vanilla ones.
 */
class SpeciesReloadTest {
    private static final Identifier COW_FILE = Constants.modLoc("cow");
    private static final Identifier SHEEP_FILE = Constants.modLoc("sheep");
    private static final Identifier FIRST_COW_FILE = Constants.modLoc("a_cow");
    private static final Identifier SECOND_COW_FILE = Constants.modLoc("b_cow");
    /** The file id of the shipped velociraptor file. */
    private static final Identifier VELOCIRAPTOR_FILE = Constants.modLoc("velociraptor");
    /** The file id of the shipped triceratops file, and the entity type that it names. */
    private static final Identifier TRICERATOPS = Constants.modLoc("triceratops");
    /** The entity type that the shipped velociraptor file names. */
    private static final Identifier VELOCIRAPTOR_TYPE = Constants.modLoc("velociraptor");
    /** A condition type that NeoForge does not know, so the condition block does not decode. */
    private static final String UNKNOWN_CONDITION_TYPE = "projectnublar:no_such_condition";
    private static final String UNKNOWN_CONDITION =
            "[{\"type\": \"" + UNKNOWN_CONDITION_TYPE + "\"}]";
    /** A condition block that decodes; the tests' loader found it not met. */
    private static final String FEATURE_CONDITION =
            "[{\"type\": \"projectnublar:feature_enabled\", \"feature\": \"breeding\"}]";

    /** The weight classes of a data pack that has one class, with values unlike the mod's. */
    private static final WeightClassSheet ONLY_LIGHT =
            new WeightClassSheet(Map.of("light", new WeightClass(200, 7, 0.6, 0.4)));

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void twoPacksHoldTheSameFileAndTheLineNamesThePackThatWins() {
        var before = SpeciesRegistry.records();
        var config = CommentedConfig.inMemory();
        NublarConfig.SERVER_SPEC.correct(config);
        NublarConfig.SERVER_SPEC.acceptConfig(new InMemoryConfig(config));
        try {
            WeightClassReloadTest.assertPackError(
                    "species", COW_FILE, cowFile("lower").toString(), brokenCowFile().toString(),
                    (files, packs) -> new SpeciesReloadListener()
                            .apply(files, packs, InactiveProfiler.INSTANCE));
            assertEquals(Map.of(), SpeciesRegistry.records());
        } finally {
            NublarConfig.SERVER_SPEC.acceptConfig(null);
            SpeciesRegistry.replace(before);
            ReferenceReport.storeSpeciesFaults(ReferenceReport.SpeciesFaults.NONE);
        }
    }

    @Test
    void renamingASetAndItsReferencePublishesOnlyTheCompletedReload() {
        var id = Constants.modLoc("triceratops");
        var renamed = Constants.modLoc("renamed");
        var species = SpeciesReloadListener.builtInFile(id).orElseThrow().getAsJsonObject();
        var set = new FossilSet(List.of(new FossilSet.Entry("ribcage", 1, 1)));
        var json = FossilSet.CODEC.encodeStart(JsonOps.INSTANCE, set).getOrThrow();
        var listener = new FossilSetReloadListener();
        var oldRecords = SpeciesRegistry.records();
        var oldSets = new HashMap<Identifier, JsonElement>();
        FossilSetReloadListener.sets().forEach((key, value) -> oldSets.put(key,
                FossilSet.CODEC.encodeStart(JsonOps.INSTANCE, value).getOrThrow()));
        var config = CommentedConfig.inMemory();
        NublarConfig.COMMON_SPEC.correct(config);
        NublarConfig.COMMON_SPEC.acceptConfig(new InMemoryConfig(config));
        try {
            listener.apply(Map.of(id, json), ResourceManager.Empty.INSTANCE, InactiveProfiler.INSTANCE);
            SpeciesRegistry.replace(Map.of(EntityTypes.COW,
                    SpeciesData.CODEC.parse(JsonOps.INSTANCE, species).getOrThrow()));
            var previous = FossilTable.current();
            assertEquals(id, previous.species().getFirst().species());
            listener.apply(Map.of(renamed, json), ResourceManager.Empty.INSTANCE,
                    InactiveProfiler.INSTANCE);
            var between = FossilTable.current();
            species.getAsJsonObject("fossil").addProperty("fossil_set", renamed.toString());
            SpeciesRegistry.replace(Map.of(EntityTypes.COW,
                    SpeciesData.CODEC.parse(JsonOps.INSTANCE, species).getOrThrow()));
            assertSame(previous, between, "The sets listener published a partial reload");
            var reloaded = FossilTable.current().species().getFirst();
            assertEquals(id, reloaded.species());
            assertSame(FossilSetReloadListener.sets().get(renamed), reloaded.set());
        } finally {
            listener.apply(oldSets, ResourceManager.Empty.INSTANCE, InactiveProfiler.INSTANCE);
            NublarConfig.COMMON_SPEC.acceptConfig(null);
            SpeciesRegistry.replace(oldRecords);
        }
    }

    /** A species file that passes every check: the fallback record, for {@code entityType}. */
    private static JsonObject speciesFile(String entityType) {
        JsonObject json = SpeciesData.CODEC.encodeStart(JsonOps.INSTANCE, SpeciesData.FALLBACK)
                .getOrThrow().getAsJsonObject();
        json.addProperty("entity_type", entityType);
        return json;
    }

    /** A cow file that passes every check, with {@code clade} to tell it apart. */
    private static JsonObject cowFile(String clade) {
        JsonObject json = speciesFile("minecraft:cow");
        json.addProperty("clade", clade);
        return json;
    }

    /** A cow file that breaks a value rule: the group's minimum is above its maximum. */
    private static JsonObject brokenCowFile() {
        JsonObject json = speciesFile("minecraft:cow");
        json.getAsJsonObject("group").addProperty("group_size_min", 7);
        json.getAsJsonObject("group").addProperty("group_size_max", 3);
        return json;
    }

    /** Built-in files that hold only {@code json}, under the file id {@code fileId}. */
    private static Function<Identifier, Optional<JsonElement>> builtIn(Identifier fileId,
                                                                       JsonElement json) {
        return id -> id.equals(fileId) ? Optional.of(json) : Optional.empty();
    }

    /**
     * {@code files} decoded against the vanilla entity registry, with {@code builtInFiles} as the
     * mod's built-in files; each line goes to {@code log}.
     */
    private static Map<EntityType<?>, SpeciesData> decode(
            Map<Identifier, JsonElement> files,
            Function<Identifier, Optional<JsonElement>> builtInFiles,
            List<String> log) {
        return decodePack(files, builtInFiles, BuiltInRegistries.ENTITY_TYPE::getOptional, log);
    }

    private static Map<EntityType<?>, SpeciesData> decodePack(
            Map<Identifier, JsonElement> files,
            Function<Identifier, Optional<JsonElement>> builtInFiles,
            Function<Identifier, Optional<EntityType<?>>> entityLookup,
            List<String> log) {
        Map<Identifier, String> names = new HashMap<>();
        files.keySet().forEach(id -> names.put(id, "farm"));
        BodyLines lines = new BodyLines();
        return SpeciesReloadListener.decodeFiles(new PackNames.Files(files, names), builtInFiles,
                entityLookup, ColourGates.DEFAULTS, log::add, lines.warnings()::add,
                lines.sheets(WeightClassReloadListener.builtIn()), lines.references());
    }

    /** The one line of {@code log}, after a check that it starts with the left-out prefix. */
    private static String onlyLeftOutLine(List<String> log, Identifier fileId) {
        assertEquals(1, log.size(), "one line per broken file: " + log);
        String line = log.getFirst();
        assertTrue(line.startsWith("Species file " + fileId + " (data pack farm) left out: "), line);
        return line;
    }

    /**
     * A data pack override of the shipped velociraptor file, with max health 60 and the
     * {@code neoforge:conditions} block {@code conditions}, as file text.
     */
    private static String velociraptorOverride(String conditions) {
        JsonObject json = SpeciesReloadListener.builtInFile(VELOCIRAPTOR_FILE).orElseThrow()
                .getAsJsonObject().deepCopy();
        json.getAsJsonObject("stats").addProperty("max_health", 60);
        json.add("neoforge:conditions", JsonParser.parseString(conditions));
        return json.toString();
    }

    /**
     * What NeoForge's condition codec does with a file, for these tests: the condition block
     * decodes unless it names {@link #UNKNOWN_CONDITION_TYPE}.
     */
    private static boolean neoForgeDecodesConditions(JsonElement file) {
        JsonElement conditions = file.getAsJsonObject().get("neoforge:conditions");
        return conditions == null || !conditions.toString().contains(UNKNOWN_CONDITION_TYPE);
    }

    /**
     * The loader left the listed velociraptor override {@code override} out of its files; this
     * runs it through the listener with the shipped built-in files. The unit tests have no
     * dinosaur types, so the velociraptor entity type stands for the cow type.
     */
    private static Map<EntityType<?>, SpeciesData> decodeLeftOutOverride(String override,
                                                                          List<String> log) {
        boolean skipped = SpeciesReloadListener.wasSkippedByLoadConditions(
                new StringReader(override), SpeciesReloadTest::neoForgeDecodesConditions);
        Map<Identifier, JsonElement> files = SpeciesReloadListener.withUnreadableFiles(
                Map.of(), List.of(VELOCIRAPTOR_FILE), id -> skipped);
        return decodePack(files, SpeciesReloadListener::builtInFile,
                id -> id.equals(VELOCIRAPTOR_TYPE) ? Optional.of(EntityTypes.COW)
                        : Optional.empty(),
                log);
    }

    @Test
    void aBrokenFileIsLeftOutAndNamed() {
        JsonObject sheep = speciesFile("minecraft:sheep");
        sheep.getAsJsonObject("group").addProperty("group_size_min", 7);
        sheep.getAsJsonObject("group").addProperty("group_size_max", 3);
        List<String> log = new ArrayList<>();

        Map<EntityType<?>, SpeciesData> loaded = decode(
                Map.of(COW_FILE, speciesFile("minecraft:cow"), SHEEP_FILE, sheep),
                id -> Optional.empty(), log);

        assertEquals(Set.of(EntityTypes.COW), loaded.keySet(), "the good file still loads");
        assertEquals(Identifier.withDefaultNamespace("cow"),
                loaded.get(EntityTypes.COW).entityType());
        String line = onlyLeftOutLine(log, SHEEP_FILE);
        assertTrue(line.contains(
                "field=group.group_size_min value=7 rule=at most group.group_size_max (3)"), line);
    }

    /** A typo in an optional key: the codec skips the key, so only the key check catches it. */
    @Test
    void aKeyTypoLeavesTheFileOut() {
        JsonObject cow = speciesFile("minecraft:cow");
        cow.getAsJsonObject("stats").addProperty("health_regen_ticks_per_halfheart", 15);
        List<String> log = new ArrayList<>();

        Map<EntityType<?>, SpeciesData> loaded =
                decode(Map.of(COW_FILE, cow), id -> Optional.empty(), log);

        assertEquals(Map.of(), loaded);
        String line = onlyLeftOutLine(log, COW_FILE);
        assertTrue(line.contains("stats.health_regen_ticks_per_halfheart"), line);
    }

    @Test
    void anUnknownEntityTypeLeavesTheFileOut() {
        List<String> log = new ArrayList<>();

        Map<EntityType<?>, SpeciesData> loaded = decode(
                Map.of(COW_FILE, speciesFile("minecraft:not_an_entity")), id -> Optional.empty(),
                log);

        assertEquals(Map.of(), loaded);
        String line = onlyLeftOutLine(log, COW_FILE);
        assertTrue(line.contains("minecraft:not_an_entity"), line);
    }

    /**
     * A fraction for a biome percent fails the decode but leaves a partial record (the map
     * without that biome). The partial record must not load.
     */
    @Test
    void aDecodeErrorLeavesTheFileOutEvenWithAPartialValue() {
        JsonObject cow = speciesFile("minecraft:cow");
        cow.getAsJsonObject("fossil").getAsJsonObject("biomes").addProperty("desert", 45.5);
        List<String> log = new ArrayList<>();

        Map<EntityType<?>, SpeciesData> loaded =
                decode(Map.of(COW_FILE, cow), id -> Optional.empty(), log);

        assertEquals(Map.of(), loaded);
        String line = onlyLeftOutLine(log, COW_FILE);
        assertTrue(line.contains("45.5"), line);
    }

    /** The codec's own message names the value only; the line puts the block's name before it. */
    @Test
    void aNumberAsAStringNamesItsBlock() {
        JsonObject cow = speciesFile("minecraft:cow");
        cow.getAsJsonObject("stats").addProperty("max_health", "35");
        List<String> log = new ArrayList<>();

        Map<EntityType<?>, SpeciesData> loaded =
                decode(Map.of(COW_FILE, cow), id -> Optional.empty(), log);

        assertEquals(Map.of(), loaded);
        String line = onlyLeftOutLine(log, COW_FILE);
        assertTrue(line.contains("stats: Not a number: \"35\""), line);
    }

    /** A key at the root, outside every block, is named by the key itself. */
    @Test
    void aBadRootKeyNamesTheKey() {
        JsonObject cow = speciesFile("minecraft:cow");
        cow.addProperty("clade", 5);
        List<String> log = new ArrayList<>();

        decode(Map.of(COW_FILE, cow), id -> Optional.empty(), log);

        String line = onlyLeftOutLine(log, COW_FILE);
        assertTrue(line.contains("clade: Not a string: 5"), line);
    }

    /**
     * Two files for one type: the first by sorted file id loads, the later one is left out and
     * its line names both files. The map is built in the reverse of sorted order.
     */
    @Test
    void aSecondFileForOneTypeIsLeftOut() {
        Identifier first = Constants.modLoc("a_cow");
        Identifier second = Constants.modLoc("b_cow");
        JsonObject firstFile = speciesFile("minecraft:cow");
        firstFile.addProperty("clade", "first");
        JsonObject secondFile = speciesFile("minecraft:cow");
        secondFile.addProperty("clade", "second");
        Map<Identifier, JsonElement> files = new LinkedHashMap<>();
        files.put(second, secondFile);
        files.put(first, firstFile);
        List<String> log = new ArrayList<>();

        Map<EntityType<?>, SpeciesData> loaded = decode(files, id -> Optional.empty(), log);

        assertEquals(Set.of(EntityTypes.COW), loaded.keySet());
        assertEquals(Optional.of("first"), loaded.get(EntityTypes.COW).clade());
        String line = onlyLeftOutLine(log, second);
        assertTrue(line.contains(first.toString()), line);
    }

    @Test
    void aBrokenFileTakesTheBuiltInFile() {
        List<String> log = new ArrayList<>();

        Map<EntityType<?>, SpeciesData> loaded = decode(Map.of(COW_FILE, brokenCowFile()),
                builtIn(COW_FILE, cowFile("built_in")), log);

        assertEquals(Set.of(EntityTypes.COW), loaded.keySet());
        assertEquals(Optional.of("built_in"), loaded.get(EntityTypes.COW).clade());
        assertEquals(1, log.size(), "one line per broken file: " + log);
        String line = log.getFirst();
        assertTrue(line.startsWith("Species file projectnublar:cow (data pack farm) is broken: "), line);
        assertTrue(line.contains("field=group.group_size_min value=7"), line);
        assertTrue(line.endsWith("its species uses the mod's built-in file"), line);
    }

    @Test
    void aFileThatIsNotJsonTakesTheBuiltInFile() {
        List<String> log = new ArrayList<>();

        Map<EntityType<?>, SpeciesData> loaded = decode(Map.of(COW_FILE, JsonNull.INSTANCE),
                builtIn(COW_FILE, cowFile("built_in")), log);

        assertEquals(Set.of(EntityTypes.COW), loaded.keySet());
        assertEquals(Optional.of("built_in"), loaded.get(EntityTypes.COW).clade());
        assertEquals(1, log.size(), "one line per broken file: " + log);
        String line = log.getFirst();
        assertTrue(line.startsWith(
                "Species file projectnublar:cow (data pack farm) is broken: "
                        + "the file is not a JSON object"), line);
        assertTrue(line.endsWith("its species uses the mod's built-in file"), line);
    }

    @Test
    void aBrokenBuiltInFileLeavesTheFileOut() {
        List<String> log = new ArrayList<>();

        Map<EntityType<?>, SpeciesData> loaded = decode(Map.of(COW_FILE, brokenCowFile()),
                builtIn(COW_FILE, brokenCowFile()), log);

        assertEquals(Map.of(), loaded);
        String line = onlyLeftOutLine(log, COW_FILE);
        assertTrue(line.contains("the mod's built-in file also failed: "), line);
    }

    @Test
    void aBuiltInFileNeverReplacesAFileThatLoaded() {
        List<String> log = new ArrayList<>();

        Map<EntityType<?>, SpeciesData> loaded = decode(
                Map.of(FIRST_COW_FILE, cowFile("pack"), SECOND_COW_FILE, brokenCowFile()),
                builtIn(SECOND_COW_FILE, cowFile("built_in")), log);

        assertEquals(Optional.of("pack"), loaded.get(EntityTypes.COW).clade());
        String line = onlyLeftOutLine(log, SECOND_COW_FILE);
        assertTrue(line.contains(FIRST_COW_FILE.toString()), line);
    }

    /**
     * The broken file comes first by file id. Its built-in file still must not take the type of
     * the valid data pack file that comes after it.
     */
    @Test
    void aBuiltInFileNeverTakesTheTypeOfALaterFile() {
        List<String> log = new ArrayList<>();

        Map<EntityType<?>, SpeciesData> loaded = decode(
                Map.of(FIRST_COW_FILE, brokenCowFile(), SECOND_COW_FILE, cowFile("pack")),
                builtIn(FIRST_COW_FILE, cowFile("built_in")), log);

        assertEquals(Optional.of("pack"), loaded.get(EntityTypes.COW).clade());
        String line = onlyLeftOutLine(log, FIRST_COW_FILE);
        assertTrue(line.contains(SECOND_COW_FILE.toString()), line);
    }

    /** Vanilla leaves out a file with a JSON syntax error; its listed id must still be broken. */
    @Test
    void aListedFileThatDidNotParseCountsAsBroken() {
        Map<Identifier, JsonElement> unparsed = SpeciesReloadListener.withUnreadableFiles(
                Map.of(), List.of(COW_FILE), id -> false);
        assertEquals(Map.of(COW_FILE, JsonNull.INSTANCE), unparsed);

        JsonObject sheep = speciesFile("minecraft:sheep");
        Map<Identifier, JsonElement> parsed = SpeciesReloadListener.withUnreadableFiles(
                Map.of(SHEEP_FILE, sheep), List.of(SHEEP_FILE, COW_FILE), id -> false);
        assertSame(sheep, parsed.get(SHEEP_FILE));
        assertEquals(JsonNull.INSTANCE, parsed.get(COW_FILE));
    }

    /**
     * A loader leaves out a file whose load conditions are not met ({@code neoforge:conditions},
     * {@code fabric:load_conditions}). The file is valid JSON, so it is not broken: no line, and
     * its built-in file does not load because of it.
     */
    @Test
    void aListedFileSkippedByItsConditionsIsNotBroken() {
        Map<Identifier, JsonElement> skipped = SpeciesReloadListener.withUnreadableFiles(
                Map.of(), List.of(COW_FILE), id -> true);
        assertEquals(Map.of(), skipped);

        List<String> log = new ArrayList<>();
        Map<EntityType<?>, SpeciesData> loaded =
                decode(skipped, builtIn(COW_FILE, cowFile("built_in")), log);

        assertEquals(Map.of(), loaded);
        assertEquals(List.of(), log);
    }

    /**
     * NeoForge leaves out an override of a shipped species whose {@code neoforge:conditions}
     * block does not decode (here an unknown condition type). The file is broken: its species
     * takes the built-in file, with one line.
     */
    @Test
    void anOverrideWhoseConditionsDoNotDecodeIsBroken() {
        String override = velociraptorOverride(UNKNOWN_CONDITION);
        assertFalse(SpeciesReloadListener.wasSkippedByLoadConditions(
                new StringReader(override), SpeciesReloadTest::neoForgeDecodesConditions));
        assertFalse(SpeciesReloadListener.wasSkippedByLoadConditions(
                new StringReader("{ not json"), file -> true), "a syntax error is broken too");
        List<String> log = new ArrayList<>();

        Map<EntityType<?>, SpeciesData> loaded = decodeLeftOutOverride(override, log);

        assertEquals(Set.of(EntityTypes.COW), loaded.keySet());
        assertEquals(35.0, loaded.get(EntityTypes.COW).stats().maxHealth(), 1.0E-9,
                "the built-in velociraptor file loads, not the override's 60");
        assertEquals(1, log.size(), "one line per broken file: " + log);
        String line = log.getFirst();
        assertTrue(line.startsWith(
                "Species file projectnublar:velociraptor (data pack farm) is broken: "), line);
        assertTrue(line.endsWith("its species uses the mod's built-in file"), line);
    }

    /**
     * NeoForge leaves out an override of a shipped species whose {@code neoforge:conditions}
     * decode and are not met. The file is skipped, not broken: no line, and the built-in file
     * does not load because of it.
     */
    @Test
    void anOverrideWhoseConditionsAreNotMetIsSkipped() {
        String override = velociraptorOverride(FEATURE_CONDITION);
        assertTrue(SpeciesReloadListener.wasSkippedByLoadConditions(
                new StringReader(override), SpeciesReloadTest::neoForgeDecodesConditions));
        List<String> log = new ArrayList<>();

        Map<EntityType<?>, SpeciesData> loaded = decodeLeftOutOverride(override, log);

        assertEquals(Map.of(), loaded);
        assertEquals(List.of(), log);
    }

    /**
     * A loader hands on a file whose load conditions are met. Fabric keeps
     * {@code fabric:load_conditions} in it, and neither loader removes the other loader's key.
     * The file loads with its own values, not the built-in file's, and logs nothing.
     */
    @Test
    void aFileWithMetLoadConditionsLoadsWithItsOwnValues() {
        JsonObject cow = cowFile("pack");
        cow.add("fabric:load_conditions", JsonParser.parseString(
                "[{\"condition\": \"projectnublar:feature_enabled\", \"feature\": \"breeding\"}]"));
        JsonObject sheep = speciesFile("minecraft:sheep");
        sheep.addProperty("clade", "pack");
        sheep.add("neoforge:conditions", JsonParser.parseString(
                "[{\"type\": \"projectnublar:feature_enabled\", \"feature\": \"breeding\"}]"));
        List<String> log = new ArrayList<>();

        Map<EntityType<?>, SpeciesData> loaded = decode(Map.of(COW_FILE, cow, SHEEP_FILE, sheep),
                builtIn(COW_FILE, cowFile("built_in")), log);

        assertEquals(List.of(), log);
        assertEquals(Set.of(EntityTypes.COW, EntityTypes.SHEEP), loaded.keySet());
        assertEquals(Optional.of("pack"), loaded.get(EntityTypes.COW).clade());
        assertEquals(Optional.of("pack"), loaded.get(EntityTypes.SHEEP).clade());
    }

    @Test
    void theShippedBuiltInFileIsFound() {
        Optional<JsonElement> velociraptor =
                SpeciesReloadListener.builtInFile(Constants.modLoc("velociraptor"));

        assertTrue(velociraptor.isPresent(), "the mod jar ships species/velociraptor.json");
        assertEquals(35, velociraptor.get().getAsJsonObject().getAsJsonObject("stats")
                .get("max_health").getAsInt());
        assertEquals(Optional.empty(),
                SpeciesReloadListener.builtInFile(Constants.modLoc("no_such_species")));
        assertEquals(Optional.empty(), SpeciesReloadListener.builtInFile(
                Identifier.fromNamespaceAndPath("otherpack", "velociraptor")));
    }

    /** The pack file's other values go too: the built-in file replaces it whole (D436). */
    @Test
    void aSpeciesThatNamesAnUnknownClassTakesTheBuiltInFile() {
        JsonObject velociraptor = shippedFile(VELOCIRAPTOR_FILE);
        velociraptor.getAsJsonObject("stats").addProperty("max_health", 99);
        velociraptor.getAsJsonObject("body").addProperty("weight_class", "huge");
        BodyLines lines = new BodyLines();

        SpeciesData loaded = decodeShipped(VELOCIRAPTOR_FILE, velociraptor,
                WeightClassReloadListener.builtIn(), lines);

        assertEquals(35, loaded.stats().maxHealth(), 1.0E-9, "the built-in file's health");
        assertEquals(new BodyProfile(425, 6, 0.55, 0.61), loaded.bodyProfile());
        assertEquals(1, lines.errors().size(), lines.toString());
        String line = lines.errors().getFirst();
        assertTrue(line.startsWith(
                "Species file projectnublar:velociraptor (data pack farm) is broken: "), line);
        assertTrue(line.contains("1 bad reference(s)"), line);
        assertEquals(List.of("projectnublar:velociraptor: 1 bad references:"
                + " projectnublar:species/velociraptor.json body.weight_class huge (must be a class"
                + " of the weight class file [heavy, light, medium, titanic])"), lines.report());
        assertTrue(line.endsWith("its species uses the mod's built-in file"), line);
        assertEquals(List.of(), lines.infos());
        assertEquals(List.of(), lines.warnings());
    }

    /** A pack file from before the {@code body} block still loads with its own values. */
    @Test
    void aPackFileWithNoBodyKeepsItsHealthAndTakesTheBuiltInBody() {
        JsonObject velociraptor = shippedFile(VELOCIRAPTOR_FILE);
        velociraptor.getAsJsonObject("stats").addProperty("max_health", 99);
        velociraptor.remove("body");
        BodyLines lines = new BodyLines();

        SpeciesData loaded = decodeShipped(VELOCIRAPTOR_FILE, velociraptor,
                WeightClassReloadListener.builtIn(), lines);

        assertEquals(99, loaded.stats().maxHealth(), 1.0E-9, "the pack file's health");
        assertEquals(new BodyProfile(425, 6, 0.55, 0.61), loaded.bodyProfile());
        assertEquals(1, lines.infos().size(), lines.toString());
        assertTrue(lines.infos().getFirst().contains("projectnublar:velociraptor"),
                lines.toString());
        assertEquals(List.of(), lines.errors());
        assertEquals(List.of(), lines.warnings());
    }

    @Test
    void aPackOnlySpeciesWithNoBodyGetsTheFallbackProfile() {
        BodyLines lines = new BodyLines();

        Map<EntityType<?>, SpeciesData> loaded = SpeciesReloadListener.decodeFiles(
                new PackNames.Files(Map.of(COW_FILE, cowFile("pack")), Map.of(COW_FILE, "farm")),
                SpeciesReloadListener::builtInFile,
                BuiltInRegistries.ENTITY_TYPE::getOptional, ColourGates.DEFAULTS,
                lines.errors()::add, lines.warnings()::add,
                lines.sheets(WeightClassReloadListener.builtIn()), lines.references());

        SpeciesData cow = loaded.get(EntityTypes.COW);
        assertEquals(Optional.of("pack"), cow.clade());
        assertEquals(new BodyProfile(400, 8, 0.55, 0.5), cow.bodyProfile());
        assertEquals(1, lines.warnings().size(), lines.toString());
        assertTrue(lines.warnings().getFirst().startsWith(
                "Species file projectnublar:cow (data pack farm) has no body block"), lines.toString());
        assertEquals(List.of(), lines.errors());
        assertEquals(List.of(), lines.infos());
    }

    /**
     * A data pack replaces the weight classes with one class. The mod's own Triceratops file then
     * names a class that is not there, so its built-in file loads, with the built-in class.
     */
    @Test
    void withOnlyLightInThePackSheetTheTriceratopsResolvesHeavyFromTheBuiltInSheet() {
        BodyLines lines = new BodyLines();

        SpeciesData loaded = decodeShipped(TRICERATOPS, shippedFile(TRICERATOPS), ONLY_LIGHT,
                lines);

        assertEquals(new BodyProfile(6940, 20, 0.55, 0.45, 1.85), loaded.bodyProfile());
        assertEquals(1, lines.errors().size(), lines.toString());
        assertTrue(lines.errors().getFirst().contains("1 bad reference(s)"), lines.toString());
        assertEquals(List.of("projectnublar:triceratops: 1 bad references:"
                + " projectnublar:species/triceratops.json body.weight_class heavy (must be a class"
                + " of the weight class file [light])"), lines.report());
    }

    /** A class of the pack's sheet wins over the built-in one, also for a built-in body block. */
    @Test
    void aBodyFromTheBuiltInFileTakesTheClassOfThePackSheetFirst() {
        JsonObject withNoBody = shippedFile(VELOCIRAPTOR_FILE);
        withNoBody.remove("body");

        for (JsonObject file : List.of(shippedFile(VELOCIRAPTOR_FILE), withNoBody)) {
            SpeciesData loaded = decodeShipped(VELOCIRAPTOR_FILE, file, ONLY_LIGHT,
                    new BodyLines());
            assertEquals(new BodyProfile(425, 7, 0.6, 0.61), loaded.bodyProfile());
        }
    }

    /** A data pack may give a species of the mod a file with an id of its own. */
    @Test
    void aPackFileWithAnotherIdAndNoBodyTakesTheBuiltInBodyOfItsEntityType() {
        JsonObject velociraptor = shippedFile(VELOCIRAPTOR_FILE);
        velociraptor.remove("body");
        BodyLines lines = new BodyLines();

        SpeciesData loaded = decodeShipped(Identifier.fromNamespaceAndPath("otherpack", "raptor"),
                velociraptor, WeightClassReloadListener.builtIn(), lines);

        assertEquals(new BodyProfile(425, 6, 0.55, 0.61), loaded.bodyProfile());
        assertEquals(1, lines.infos().size(), lines.toString());
        assertTrue(lines.infos().getFirst().contains("otherpack:raptor"), lines.toString());
        assertEquals(List.of(), lines.errors());
        assertEquals(List.of(), lines.warnings());
    }

    /**
     * The load of the game itself reads the installed weight classes. The server config is there,
     * so the load keeps no files for a second check, and the test leaves no state behind.
     */
    @Test
    void aSpeciesLoadUsesTheInstalledWeightClasses() {
        JsonObject cow = cowFile("pack");
        cow.add("body", JsonParser.parseString(
                "{\"weight_class\": \"light\", \"adult_mass_kg\": 425}"));
        Map<EntityType<?>, SpeciesData> oldRecords = SpeciesRegistry.records();
        CommentedConfig config = CommentedConfig.inMemory();
        NublarConfig.SERVER_SPEC.correct(config);
        NublarConfig.SERVER_SPEC.acceptConfig(new InMemoryConfig(config));
        try {
            new WeightClassReloadListener().apply(DataResult.success(ONLY_LIGHT),
                    ResourceManager.Empty.INSTANCE, InactiveProfiler.INSTANCE);

            SpeciesReloadListener.load(Map.of(COW_FILE, cow));

            assertEquals(new BodyProfile(425, 7, 0.6, 0.4),
                    SpeciesRegistry.records().get(EntityTypes.COW).bodyProfile());
        } finally {
            WeightClassReloadListener.forget();
            NublarConfig.SERVER_SPEC.acceptConfig(null);
            SpeciesRegistry.replace(oldRecords);
        }
    }

    private static JsonObject shippedFile(Identifier fileId) {
        return SpeciesReloadListener.builtInFile(fileId).orElseThrow().getAsJsonObject();
    }

    /**
     * The record of one file of a shipped species, loaded with the shipped built-in files. The unit
     * tests have no dinosaur types, so the entity type of the file stands for the cow type.
     */
    private static SpeciesData decodeShipped(Identifier fileId, JsonObject file,
                                             WeightClassSheet installed, BodyLines lines) {
        Identifier species = Identifier.parse(file.get("entity_type").getAsString());
        Map<EntityType<?>, SpeciesData> loaded = SpeciesReloadListener.decodeFiles(
                new PackNames.Files(Map.of(fileId, file), Map.of(fileId, "farm")),
                SpeciesReloadListener::builtInFile,
                id -> id.equals(species) ? Optional.of(EntityTypes.COW) : Optional.empty(),
                ColourGates.DEFAULTS, lines.errors()::add, lines.warnings()::add,
                lines.sheets(installed), lines.references());
        assertEquals(Set.of(EntityTypes.COW), loaded.keySet(), lines.toString());
        return loaded.get(EntityTypes.COW);
    }

    /** The lines of one load, by log level, and its bad references. */
    private record BodyLines(List<String> errors, List<String> warnings, List<String> infos,
                             ReferenceReport.SpeciesCheck references) {
        BodyLines() {
            this(new ArrayList<>(), new ArrayList<>(), new ArrayList<>(),
                    new ReferenceReport.SpeciesCheck(Set.of(VELOCIRAPTOR_FILE, TRICERATOPS)));
        }

        /** The lines of the reference report of the load; the two species have good diets. */
        List<String> report() {
            return ReferenceReport.lines(references.faults(),
                    Map.of(VELOCIRAPTOR_FILE, List.of(), TRICERATOPS, List.of()));
        }

        /** The weight classes of a load whose lines come here. */
        SpeciesReloadListener.BodySheets sheets(WeightClassSheet installed) {
            return new SpeciesReloadListener.BodySheets(installed,
                    WeightClassReloadListener.builtIn(), infos::add, warnings::add);
        }
    }

    @Test
    void aMissingSpeciesGetsTheFallbackAndOneLogLine() {
        SpeciesData sheep = SpeciesData.CODEC.parse(JsonOps.INSTANCE,
                speciesFile("minecraft:sheep")).getOrThrow();
        SpeciesRegistry.replace(Map.of(EntityTypes.SHEEP, sheep));
        List<String> log = new ArrayList<>();

        assertSame(SpeciesData.FALLBACK, SpeciesRegistry.get(EntityTypes.COW, log::add));
        assertSame(SpeciesData.FALLBACK, SpeciesRegistry.get(EntityTypes.COW, log::add));
        assertEquals(1, log.size(), "one line per missing type per load: " + log);
        assertTrue(log.getFirst().contains("minecraft:cow"), log.getFirst());

        assertEquals(sheep, SpeciesRegistry.get(EntityTypes.SHEEP, log::add));
        assertNotEquals(SpeciesData.FALLBACK, SpeciesRegistry.get(EntityTypes.SHEEP, log::add));
        assertEquals(1, log.size(), "a loaded type logs nothing: " + log);

        SpeciesRegistry.replace(Map.of());
        assertSame(SpeciesData.FALLBACK, SpeciesRegistry.get(EntityTypes.COW, log::add));
        assertEquals(2, log.size(), "a new load logs the missing type once again: " + log);
    }

    /**
     * Before the first load (generation 0) a type has no record and nothing is logged: a client
     * connected to a dedicated server never loads the server's data.
     */
    @Test
    void nothingIsLoggedBeforeTheFirstLoad() {
        List<String> log = new ArrayList<>();
        SpeciesRegistry.Snapshot beforeFirstLoad = new SpeciesRegistry.Snapshot(Map.of(), 0);

        assertSame(SpeciesData.FALLBACK, beforeFirstLoad.get(EntityTypes.COW, log::add));
        assertEquals(List.of(), log);

        SpeciesRegistry.Snapshot firstLoad = new SpeciesRegistry.Snapshot(Map.of(), 1);
        assertSame(SpeciesData.FALLBACK, firstLoad.get(EntityTypes.COW, log::add));
        assertEquals(1, log.size(), "after a load a missing type logs once: " + log);
    }

    @Test
    void replaceRaisesTheGeneration() {
        int before = SpeciesRegistry.generation();
        SpeciesRegistry.replace(Map.of());
        assertEquals(before + 1, SpeciesRegistry.generation());
        SpeciesRegistry.replace(Map.of());
        assertEquals(before + 2, SpeciesRegistry.generation());
    }

    /** A change to the caller's map after {@code replace} does not reach the registry. */
    @Test
    void replaceKeepsItsOwnCopy() {
        Map<EntityType<?>, SpeciesData> loaded = new HashMap<>();
        SpeciesRegistry.replace(loaded);
        loaded.put(EntityTypes.COW, SpeciesData.FALLBACK);
        List<String> log = new ArrayList<>();

        SpeciesRegistry.get(EntityTypes.COW, log::add);

        assertEquals(1, log.size(), "the cow is still missing: " + log);
    }
}
