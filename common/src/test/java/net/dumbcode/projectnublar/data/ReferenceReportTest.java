package net.dumbcode.projectnublar.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.SpecialGenes;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.api.fossil.FossilSet;
import net.dumbcode.projectnublar.config.ColourConfig;
import net.dumbcode.projectnublar.config.ColourGates;
import net.dumbcode.projectnublar.config.InMemoryConfig;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.InactiveProfiler;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.Filter;
import org.apache.logging.log4j.core.Logger;
import org.apache.logging.log4j.core.appender.WriterAppender;
import org.apache.logging.log4j.core.filter.ThresholdFilter;
import org.apache.logging.log4j.core.layout.PatternLayout;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * {@link ReferenceReport} (F2.1A): one data load logs one error per species, and one per named
 * variant, that names each bad reference of the species file and its diet file. The unit tests have
 * no dinosaur types, so vanilla types stand for them.
 */
class ReferenceReportTest {
    private static final Identifier VELOCIRAPTOR = Constants.modLoc("velociraptor");
    private static final Identifier COW_FILE = Constants.modLoc("cow");
    private static final Map<Identifier, EntityType<?>> STAND_INS =
            Map.of(
                    Constants.modLoc("tyrannosaurus_rex"),
                    EntityTypes.PIG,
                    VELOCIRAPTOR,
                    EntityTypes.COW,
                    Constants.modLoc("dilophosaurus"),
                    EntityTypes.SHEEP,
                    Constants.modLoc("gallimimus"),
                    EntityTypes.CHICKEN,
                    Constants.modLoc("triceratops"),
                    EntityTypes.HORSE,
                    Constants.modLoc("brachiosaurus"),
                    EntityTypes.CAMEL,
                    Constants.modLoc("parasaurolophus"),
                    EntityTypes.WOLF);

    /** The diet line of {@link #dietWith} with {@code item.othermod.steak}. */
    private static final String STEAK_FAULT =
            "projectnublar:diet/velociraptor.json valid_food_items item.othermod.steak"
                    + " (must be the description id of a registered item)";

    private final DietReloadListener dietListener = new DietReloadListener();
    private final FossilSetReloadListener fossilSetListener = new FossilSetReloadListener();
    private final Map<EntityType<?>, SpeciesData> oldRecords = SpeciesRegistry.records();
    private final Map<Identifier, FossilSet> oldSets = FossilSetReloadListener.sets();

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @AfterEach
    void putTheStateBack() {
        NublarConfig.SERVER_SPEC.acceptConfig(null);
        NublarConfig.colours().useShades(ColourConfig.Shades.DEFAULTS);
        applyDiets(Map.of());
        applyFossilSets(oldSets);
        SpeciesRegistry.replace(oldRecords);
        ReferenceReport.storeSpeciesFaults(ReferenceReport.SpeciesFaults.NONE);
        ReferenceReport.clearDietFaults();
        ReferenceReport.afterReload();
    }

    @Test
    void theShippedSpeciesGiveNoLine() {
        List<String> fallbacks = new ArrayList<>();
        Map<EntityType<?>, SpeciesData> loaded = applySpecies(shipped("species"), fallbacks);
        applyDiets(shipped("diet"));

        assertEquals(List.of(), report());
        assertEquals(List.of(), fallbacks);
        assertEquals(7, loaded.size());
        Set<String> genes =
                loaded.values().stream()
                        .flatMap(data -> data.behaviour().defaultSpecialGene().stream())
                        .collect(Collectors.toSet());
        assertEquals(Set.of("hyper_intelligence", "poison"), genes);
    }

    @Test
    void aSpeciesWithThreeFaultsGetsOneLineThatNamesAllThree() {
        JsonObject file = species();
        file.getAsJsonObject("body").addProperty("weight_class", "huge");
        file.getAsJsonObject("fossil").addProperty("fossil_set", "projectnublar:no_set");
        applySpecies(Map.of(VELOCIRAPTOR, file), new ArrayList<>());
        applyDiets(Map.of(VELOCIRAPTOR, dietWith("item.othermod.steak")));

        assertEquals(
                List.of(
                        "projectnublar:velociraptor: 3 bad references:"
                                + " projectnublar:species/velociraptor.json fossil.fossil_set"
                                + " projectnublar:no_set (must be a loaded fossil set);"
                                + " projectnublar:species/velociraptor.json body.weight_class huge"
                                + " (must be a class of the weight class file"
                                + " [heavy, light, medium, titanic]); "
                                + STEAK_FAULT),
                report());
    }

    @Test
    void anUnknownSpecialGeneIsNamed() {
        JsonObject file = species();
        file.getAsJsonObject("behaviour").addProperty("default_special_gene", "laser_eyes");
        List<String> fallbacks = new ArrayList<>();
        applySpecies(Map.of(VELOCIRAPTOR, file), fallbacks);

        List<String> report = report();

        assertEquals(1, report.size(), report::toString);
        assertTrue(
                report.getFirst()
                        .startsWith(
                                "projectnublar:velociraptor: 1 bad references:"
                                        + " projectnublar:species/velociraptor.json"
                                        + " behaviour.default_special_gene laser_eyes ("),
                report::toString);
        assertEquals(List.of(), fallbacks, "the file still loads");
    }

    @Test
    void theCatalogueHoldsTheSevenDecidedGenes() {
        assertEquals(
                Set.of(
                        "poison",
                        "gender_swapping",
                        "lysine_contingency",
                        "camouflage",
                        "bioluminescence",
                        "hyper_intelligence",
                        "thermal_detection"),
                SpecialGenes.NAMES);
    }

    @Test
    void aNamedVariantWithAnUnknownSkinGetsItsOwnLine() {
        JsonObject file = speciesWithAnUnknownSkin();
        file.getAsJsonObject("fossil").addProperty("fossil_set", "projectnublar:no_set");
        applySpecies(Map.of(VELOCIRAPTOR, file), new ArrayList<>());

        assertEquals(
                List.of(
                        "projectnublar:velociraptor: 1 bad references:"
                                + " projectnublar:species/velociraptor.json fossil.fossil_set"
                                + " projectnublar:no_set (must be a loaded fossil set)",
                        "projectnublar:velociraptor/blue: 1 bad references:"
                                + " projectnublar:species/velociraptor.json"
                                + " look.named_variants[0].skin no_skin"
                                + " (must be an id of look.variants)"),
                report());
    }

    @Test
    void anUnknownDietItemIsDroppedAndTheOtherItemsKeepTheirKeys() {
        applyDiets(Map.of(VELOCIRAPTOR, dietWith("item.othermod.steak")));

        var diet = DietReloadListener.getDietInfoForType(VELOCIRAPTOR);

        assertNotNull(diet);
        assertEquals(Map.of("item.minecraft.beef", 5.0), diet.foodMap());
    }

    /** A diet file that is not there, and one that is there but does not load. */
    @Test
    void aSpeciesWithAnUnknownDietIsNamed() {
        JsonObject file = species();
        file.getAsJsonObject("diet").addProperty("diet", "projectnublar:no_diet");
        List<String> fallbacks = new ArrayList<>();
        var loaded = applySpecies(Map.of(VELOCIRAPTOR, file), fallbacks);
        List<String> expected =
                List.of(
                        "projectnublar:velociraptor: 1 bad references:"
                                + " projectnublar:species/velociraptor.json diet.diet"
                                + " projectnublar:no_diet (no such diet file)");

        applyDiets(shipped("diet"));
        assertEquals(expected, report());

        Map<Identifier, JsonElement> withABrokenFile = new HashMap<>(shipped("diet"));
        withABrokenFile.put(Constants.modLoc("no_diet"), new JsonObject());
        applyDiets(withABrokenFile);
        assertEquals(expected, report());

        assertEquals(List.of(), fallbacks, "the species file still loads");
        assertEquals(Constants.modLoc("no_diet"), loaded.get(EntityTypes.COW).diet().diet());
    }

    @Test
    void theDietNoneIsNoFault() {
        JsonObject file = species();
        file.getAsJsonObject("diet").addProperty("diet", "projectnublar:none");
        applySpecies(Map.of(VELOCIRAPTOR, file), new ArrayList<>());
        applyDiets(shipped("diet"));

        assertEquals(List.of(), report());
    }

    @Test
    void aGoodSpeciesGetsNoLine() {
        JsonObject bad = species();
        bad.addProperty("entity_type", "projectnublar:gallimimus");
        bad.getAsJsonObject("fossil").addProperty("fossil_set", "projectnublar:no_set");
        Identifier badFile = Constants.modLoc("gallimimus");
        applySpecies(Map.of(VELOCIRAPTOR, species(), badFile, bad), new ArrayList<>());

        List<String> report = report();

        assertEquals(1, report.size(), report::toString);
        assertTrue(report.getFirst().startsWith("projectnublar:gallimimus: "), report::toString);
    }

    @Test
    void oneLoadGivesOneReport() {
        JsonObject file = species();
        file.getAsJsonObject("fossil").addProperty("fossil_set", "projectnublar:no_set");
        Map<Identifier, JsonElement> species = Map.of(VELOCIRAPTOR, file);
        Map<Identifier, JsonElement> diets = Map.of(VELOCIRAPTOR, dietWith("item.othermod.steak"));

        List<String> speciesFirst =
                errorsOf(() -> {
                    applySpecies(species, new ArrayList<>());
                    applyDiets(diets);
                    ReferenceReport.afterReload();
                });
        List<String> dietsFirst =
                errorsOf(() -> {
                    applyDiets(diets);
                    applySpecies(species, new ArrayList<>());
                    ReferenceReport.afterReload();
                });

        assertEquals(1, speciesFirst.size(), speciesFirst::toString);
        assertTrue(speciesFirst.getFirst().contains(": 2 bad references: "));
        assertTrue(speciesFirst.getFirst().endsWith(STEAK_FAULT), speciesFirst::toString);
        assertEquals(speciesFirst, dietsFirst);
    }

    @Test
    void aFailedDietApplyLeavesNoOldFaults() {
        applySpecies(Map.of(VELOCIRAPTOR, species()), new ArrayList<>());
        applyDiets(Map.of(VELOCIRAPTOR, dietWith("item.othermod.steak")));
        assertEquals(1, report().size());

        assertThrows(NullPointerException.class, () -> applyDiets(null));

        assertEquals(List.of(), report());
    }

    @Test
    void aFailedSpeciesApplyLeavesNoOldFaults() {
        applySpecies(Map.of(VELOCIRAPTOR, speciesWithAnUnknownSkin()), new ArrayList<>());
        assertEquals(1, report().size());

        assertThrows(
                NullPointerException.class,
                () ->
                        new SpeciesReloadListener()
                                .apply(
                                        null,
                                        ResourceManager.Empty.INSTANCE,
                                        InactiveProfiler.INSTANCE));

        assertEquals(List.of(), report());
    }

    /** A world start: the server config loads after the data load has made its report. */
    @Test
    void aConfigRecheckWithTheSameFaultsLogsNothing() {
        JsonObject cow = cowFile();
        cow.getAsJsonObject("behaviour").addProperty("default_special_gene", "laser_eyes");
        SpeciesReloadListener.load(Map.of(COW_FILE, cow));
        assertEquals(1, report().size());
        int generation = SpeciesRegistry.generation();

        assertEquals(List.of(), errorsOf(ReferenceReportTest::loadAnotherServerConfig));

        assertEquals(generation + 1, SpeciesRegistry.generation(), "the files were checked again");
    }

    @Test
    void aConfigRecheckWithOtherFaultsLogsThem() {
        Identifier set = Constants.modLoc("cow_bones");
        applyFossilSets(Map.of(set, new FossilSet(List.of(new FossilSet.Entry("ribcage", 1, 1)))));
        JsonObject cow = cowFile();
        cow.getAsJsonObject("fossil").addProperty("fossil_set", set.toString());
        SpeciesReloadListener.load(Map.of(COW_FILE, cow));
        assertEquals(List.of(), report());
        applyFossilSets(Map.of());

        List<String> errors = errorsOf(ReferenceReportTest::loadAnotherServerConfig);

        assertEquals(1, errors.size(), errors::toString);
        assertTrue(errors.getFirst().startsWith("minecraft:cow: 1 bad references: "));
    }

    @Test
    void aReferenceFaultIsLoggedOnce() {
        JsonObject file = speciesWithAnUnknownSkin();
        file.getAsJsonObject("body").addProperty("weight_class", "huge");
        List<String> fallbacks = new ArrayList<>();

        applySpecies(Map.of(VELOCIRAPTOR, file), fallbacks);

        assertEquals(1, fallbacks.size(), fallbacks::toString);
        String line = fallbacks.getFirst();
        assertTrue(line.startsWith("Species file projectnublar:velociraptor is broken: "), line);
        assertTrue(line.endsWith("; its species uses the mod's built-in file"), line);
        for (String part : List.of("weight_class", "huge", "skin", "no_skin")) {
            assertFalse(line.contains(part), line);
        }
        String report = String.join("\n", report());
        assertEquals(2, report.split("huge", -1).length, report);
        assertEquals(2, report.split("no_skin", -1).length, report);
    }

    /** Runs one species load with the shipped fossil sets and weight classes. */
    private static Map<EntityType<?>, SpeciesData> applySpecies(
            Map<Identifier, JsonElement> files, List<String> fallbacks) {
        Map<Identifier, FossilSet> sets =
                FossilSetReloadListener.decodeAll(shipped("fossil_sets"), fallbacks::add);
        var references = new ReferenceReport.SpeciesCheck(sets.keySet());
        Map<EntityType<?>, SpeciesData> loaded =
                SpeciesReloadListener.decodeAll(
                        files,
                        SpeciesReloadListener::builtInFile,
                        id -> Optional.ofNullable(STAND_INS.get(id)),
                        ColourGates.DEFAULTS,
                        fallbacks::add,
                        fallbacks::add,
                        new SpeciesReloadListener.BodySheets(
                                WeightClassReloadListener.builtIn(),
                                WeightClassReloadListener.builtIn(),
                                fallbacks::add,
                                fallbacks::add),
                        references);
        ReferenceReport.storeSpeciesFaults(references.faults());
        return loaded;
    }

    private void applyDiets(Map<Identifier, JsonElement> files) {
        dietListener.apply(files, ResourceManager.Empty.INSTANCE, InactiveProfiler.INSTANCE);
    }

    private void applyFossilSets(Map<Identifier, FossilSet> sets) {
        Map<Identifier, JsonElement> files = new HashMap<>();
        sets.forEach((id, set) ->
                files.put(id, FossilSet.CODEC.encodeStart(JsonOps.INSTANCE, set).getOrThrow()));
        fossilSetListener.apply(files, ResourceManager.Empty.INSTANCE, InactiveProfiler.INSTANCE);
    }

    /** Loads a server config whose shade values differ from those of the species load. */
    private static void loadAnotherServerConfig() {
        CommentedConfig file = CommentedConfig.inMemory();
        NublarConfig.SERVER_SPEC.correct(file);
        file.set("colors.min_difference", 2.0);
        NublarConfig.SERVER_SPEC.acceptConfig(new InMemoryConfig(file));
        ColourConfigCheck.rulesChanged();
    }

    private static List<String> report() {
        return errorsOf(ReferenceReport::afterReload);
    }

    /** Returns the lines that the mod logs as errors while {@code action} runs. */
    private static List<String> errorsOf(Runnable action) {
        StringWriter output = new StringWriter();
        WriterAppender appender =
                WriterAppender.newBuilder()
                        .setName("reference-report-errors")
                        .setTarget(output)
                        .setLayout(PatternLayout.newBuilder().setPattern("%m%n").build())
                        .setFilter(
                                ThresholdFilter.createFilter(
                                        Level.ERROR, Filter.Result.ACCEPT, Filter.Result.DENY))
                        .build();
        Logger logger = (Logger) LogManager.getLogger(Constants.LOG.getName());
        appender.start();
        logger.addAppender(appender);
        try {
            action.run();
        } finally {
            logger.removeAppender(appender);
            appender.stop();
        }
        return output.toString().lines().toList();
    }

    /** The six shipped files of a data folder of the mod, by file id. */
    private static Map<Identifier, JsonElement> shipped(String folder) {
        return STAND_INS.keySet().stream()
                .collect(Collectors.toMap(id -> id, id -> shippedFile(folder, id)));
    }

    private static JsonElement shippedFile(String folder, Identifier id) {
        String path = "/data/projectnublar/" + folder + "/" + id.getPath() + ".json";
        try (InputStream stream = ReferenceReportTest.class.getResourceAsStream(path)) {
            assertNotNull(stream, path);
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new AssertionError("Could not read " + path, e);
        }
    }

    private static JsonObject species() {
        return shippedFile("species", VELOCIRAPTOR).getAsJsonObject();
    }

    private static JsonObject speciesWithAnUnknownSkin() {
        JsonObject file = species();
        file.getAsJsonObject("look")
                .add(
                        "named_variants",
                        JsonParser.parseString(
                                "[{\"id\": \"blue\", \"skin\": \"no_skin\","
                                        + " \"genes\": {\"agility\": 10}}]"));
        return file;
    }

    /** A file of the cow that passes every check. */
    private static JsonObject cowFile() {
        JsonObject file =
                SpeciesData.CODEC
                        .encodeStart(JsonOps.INSTANCE, SpeciesData.FALLBACK)
                        .getOrThrow()
                        .getAsJsonObject();
        file.addProperty("entity_type", "minecraft:cow");
        return file;
    }

    /** A diet of beef and one more item. */
    private static JsonObject dietWith(String item) {
        JsonObject foods = new JsonObject();
        foods.addProperty("item.minecraft.beef", 5.0);
        foods.addProperty(item, 7.0);
        JsonObject diet = new JsonObject();
        diet.add("valid_food_items", foods);
        return diet;
    }
}
