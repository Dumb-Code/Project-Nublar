package net.dumbcode.projectnublar.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonPrimitive;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.BodyProfile;
import net.dumbcode.projectnublar.api.dinosaur.NamedVariant;
import net.dumbcode.projectnublar.api.dinosaur.Palette;
import net.dumbcode.projectnublar.api.dinosaur.SkinProfile;
import net.dumbcode.projectnublar.api.dinosaur.SkinSet;
import net.dumbcode.projectnublar.api.dinosaur.SkinSets;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesCapabilities;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesValidation;
import net.dumbcode.projectnublar.api.dinosaur.WeightClass;
import net.dumbcode.projectnublar.api.dinosaur.WeightClassSheet;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import net.dumbcode.projectnublar.config.ColourConfig;
import net.dumbcode.projectnublar.config.ColourGates;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.platform.Services;
import net.dumbcode.projectnublar.platform.services.IPlatformHelper;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.StrictJsonParser;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/**
 * Loads the species files, {@code data/<namespace>/species/<name>.json} (engineering backlog
 * M0.B00 "Species data"), into {@link SpeciesRegistry} on every data pack load and reload.
 *
 * <p>A broken file takes the mod's built-in file with the same file id (the file in the mod jar,
 * {@link #builtInFile}), and the other files load. Broken means: it is not valid JSON, fails the
 * decode, has a key that the codec does not know, breaks a value rule of
 * {@link SpeciesValidation}, names a {@code body.weight_class} that the weight class file does not
 * have, names an {@code entity_type} that is not registered, or names the same {@code entity_type}
 * as a file that loaded before it. The built-in file goes through the same checks, after every data
 * pack file, so it never takes the entity type of a data pack file that loads. Each broken file
 * logs one error line. The file id includes its data pack name. Messages are joined by {@code "; "}:
 * <ul>
 *   <li>{@code Species file <file id> is broken: <messages>; its species uses the mod's built-in
 *       file} when the built-in file loads;</li>
 *   <li>{@code Species file <file id> left out: <messages>} when there is no built-in file (only
 *       the {@code projectnublar} namespace has them);</li>
 *   <li>{@code Species file <file id> left out: <messages>; the mod's built-in file also failed:
 *       <its messages>} when the built-in file has problems too.</li>
 * </ul>
 * A decode message starts with the block or root key that failed ({@link SpeciesData#MAP_CODEC}),
 * such as {@code stats: Not a number: "35"}; an unknown key is named by its path. A reference that
 * names nothing, such as an unknown weight class, is not in the line: the line counts these, and
 * {@link ReferenceReport} names them. Vanilla logs a
 * file that is not valid JSON and leaves it out of the map it hands to {@link #apply}; the
 * listener lists the folder again to find it ({@link #withUnreadableFiles}), so the log has
 * vanilla's line and one line from this listener.
 *
 * <p>A skin set, an entry of {@code look.variants}, never breaks its file ({@link SkinSetEntries}).
 * The listener reads each entry alone. A broken entry gives no skin set, and the named variants
 * that wear it go with it; an entry with broken {@code overrides} gives a set with the values of
 * its species. The log gets one error line for each. A biome group that two entries name belongs
 * to the first one, with one warning. Only a list of 1 to {@link SpeciesData.Look#MAX_VARIANTS}
 * entries is read in this way: any other {@code variants} value breaks the file.
 *
 * <p>Each record gets its body values here ({@link SpeciesData#bodyProfile()}): the values of its
 * weight class, each replaced by the species' own one ({@link BodyProfile#of}). A file with no
 * {@code body} block keeps its other values and takes the {@code body} block of the mod's built-in
 * file for its entity type, with one info line. With no such block it gets
 * {@link BodyProfile#FALLBACK}, with one warning. The class of a {@code body} block of a built-in
 * file can also come from the mod's built-in weight classes, so a data pack that drops a class
 * leaves no species of the mod without a body.
 *
 * <p>A palette that repeats in the list of one colour layer does not break a file: the first entry
 * stays, the others go, and the log gets one warning for the layer. The shade check of {@link
 * SpeciesValidation} reads the {@code colors} block of the server config. Each load first tests
 * that block with the mod's own files ({@link ColourConfigCheck}). At a world start the data packs
 * load before the server config, so the files are judged by the default values first, and again
 * when the config loads with other ones ({@link #judgeEarlyLoadAgain}).
 *
 * <p>A file that the loader skipped by its load conditions ({@code neoforge:conditions},
 * {@code fabric:load_conditions}) is not broken. It is also missing from that map, but it parses
 * as JSON and the loader can decode its condition block, so this listener logs nothing for it
 * and loads no built-in file because of it. Its species takes another file for its entity type,
 * or the fallback of {@link SpeciesRegistry}. A NeoForge file whose {@code neoforge:conditions}
 * block does not decode is broken: NeoForge logs its error and leaves it out, and this listener
 * treats it as a file that is not valid JSON
 * ({@link #wasSkippedByLoadConditions(Reader, Predicate)}).
 *
 * <p>Both loaders order this listener after fossil sets so the joined table uses one load, and
 * after {@link WeightClassReloadListener} so the body values use the weight classes of that load.
 * Each load names the behaviours that the brain of a species goes without
 * ({@link SpeciesCapabilities}), one info line for each.
 *
 * <p>Vanilla scans the files on a worker thread and calls {@link #apply}
 * on the thread that drives the load; {@link SpeciesRegistry#replace} is safe from any thread.
 */
public final class SpeciesReloadListener extends SimpleJsonResourceReloadListener<JsonElement> {
    /** The data pack folder of the species files. */
    private static final String FOLDER = "species";
    /** The file id rule of the folder: vanilla's scan, the listing in apply and builtInFile. */
    private static final FileToIdConverter FILE_TO_ID = FileToIdConverter.json(FOLDER);
    private static final Consumer<String> ERROR_LOG =
            message -> Constants.LOG.error("{}", message);
    private static final Consumer<String> WARNING_LOG =
            message -> Constants.LOG.warn("{}", message);
    private static final Consumer<String> INFO_LOG =
            message -> Constants.LOG.info("{}", message);
    /** The last load when it ran before the server config and waits for it; else null. */
    private static final AtomicReference<@Nullable EarlyLoad> earlyLoad = new AtomicReference<>();

    /** Creates the listener of the {@code species} folder. */
    public SpeciesReloadListener() {
        // ExtraCodecs.JSON passes the raw JSON through, so decodeAll sees the keys the codec skips.
        super(ExtraCodecs.JSON, FILE_TO_ID);
    }

    /** Adds the files that the scan could not read, then loads every file ({@link #load}). */
    @Override
    protected void apply(
            Map<Identifier, JsonElement> files,
            ResourceManager resourceManager,
            ProfilerFiller profiler) {
        // First, so that an apply that fails leaves no faults of the load before it.
        ReferenceReport.storeSpeciesFaults(ReferenceReport.SpeciesFaults.NONE);
        loadFiles(PackNames.list(files, resourceManager, FILE_TO_ID));
    }

    /**
     * Decodes the files of one data load, publishes the records and logs one summary line. A load
     * that runs before the server config keeps its files for {@link #judgeEarlyLoadAgain}.
     *
     * @param files the species files, by file id
     */
    static void load(Map<Identifier, JsonElement> files) {
        loadFiles(new PackNames.Files(files, Map.of()));
    }

    private static void loadFiles(PackNames.Files files) {
        ColourGates colours = ColourConfigCheck.testForLoad(files.json().keySet());
        Set<String> logged = new HashSet<>();
        earlyLoad.set(NublarConfig.SERVER_SPEC.isLoaded()
                ? null
                : new EarlyLoad(files, ColourConfig.Shades.of(colours), logged));
        publish(files, colours, logged);
    }

    /**
     * Ends the wait of a load that ran before the server config, once that config is loaded: with
     * other shade values than the load used, it decodes the files again, also those that it left
     * out, and publishes the records. The report of bad references is logged again only when it
     * changed. Each load is judged again one time at most. After that the
     * files are gone, so a live change of the config judges no file before {@code /reload}: the
     * clients get the species only when they join and at {@code /reload}.
     */
    static void judgeEarlyLoadAgain() {
        if (!NublarConfig.SERVER_SPEC.isLoaded()) {
            return;
        }
        EarlyLoad early = earlyLoad.getAndSet(null);
        ColourGates colours = NublarConfig.colours().gates();
        if (early != null && !ColourConfig.Shades.of(colours).equals(early.shades())) {
            Constants.LOG.info("Checking the species files again with the colors values of the"
                    + " server config");
            publish(early.files(), colours, early.logged());
            if (ReferenceReport.differsFromLastReport()) {
                ReferenceReport.afterReload();
            }
        }
    }

    /**
     * Decodes and publishes the files, and stores their bad references for {@link
     * ReferenceReport}; a line that {@code logged} holds is not logged again.
     */
    private static void publish(PackNames.Files files, ColourGates colours,
                                Set<String> logged) {
        Consumer<String> warningLog = newLines(logged, WARNING_LOG);
        ReferenceReport.SpeciesCheck references =
                new ReferenceReport.SpeciesCheck(FossilSetReloadListener.sets().keySet());
        Map<EntityType<?>, SpeciesData> loaded = decodeFiles(files,
                SpeciesReloadListener::builtInFile, BuiltInRegistries.ENTITY_TYPE::getOptional,
                colours, newLines(logged, ERROR_LOG), warningLog,
                BodySheets.inUse(newLines(logged, INFO_LOG), warningLog), references);
        ReferenceReport.storeSpeciesFaults(references.faults());
        SpeciesRegistry.replace(loaded);
        Constants.LOG.info("Loaded {} species records from {} species files", loaded.size(),
                files.json().size());
        logLeftOutBehaviours(loaded.keySet(), newLines(logged, INFO_LOG));
    }

    /**
     * Names the behaviours that the brain of each species goes without ({@link
     * SpeciesCapabilities}), sorted by species. Here and not at the build of a brain, so it is said
     * once for a species and not for each animal.
     */
    private static void logLeftOutBehaviours(Set<EntityType<?>> species, Consumer<String> infoLog) {
        species.stream()
                .sorted(Comparator.comparing(EntityType::getKey))
                .flatMap(type -> SpeciesCapabilities.leftOutLines(type).stream())
                .forEach(infoLog);
    }

    private static Consumer<String> newLines(Set<String> logged, Consumer<String> log) {
        return line -> {
            if (logged.add(line)) {
                log.accept(line);
            }
        };
    }

    /**
     * Returns {@code files} plus {@link JsonNull#INSTANCE} for each listed file id that
     * {@code files} does not hold and that was not skipped by its load conditions: a file that
     * the loader could not read. {@link #decodeAll} reports such an element as "the file is not
     * a JSON object". A listed file that was skipped by its load conditions stays out.
     *
     * @param files                   the files that the loader's scan kept, by file id
     * @param listedFileIds           the file ids of every file in the folder
     * @param skippedByLoadConditions whether the loader skipped the file of a listed file id by
     *                                its load conditions
     *                                ({@link #wasSkippedByLoadConditions(Reader, Predicate)})
     * @return the files with the unreadable ones added; unmodifiable
     */
    static Map<Identifier, JsonElement> withUnreadableFiles(
            Map<Identifier, JsonElement> files,
            Collection<Identifier> listedFileIds,
            Predicate<Identifier> skippedByLoadConditions) {
        Map<Identifier, JsonElement> allFiles = new HashMap<>(files);
        for (Identifier fileId : listedFileIds) {
            if (!files.containsKey(fileId) && !skippedByLoadConditions.test(fileId)) {
                allFiles.put(fileId, JsonNull.INSTANCE);
            }
        }
        return Map.copyOf(allFiles);
    }

    /**
     * Opens {@code resource} for {@link #wasSkippedByLoadConditions(Reader, Predicate)} with the
     * loader's check; {@link FossilSetReloadListener} uses it too. A file that cannot be opened
     * counts as broken.
     */
    static boolean wasSkippedByLoadConditions(Resource resource) {
        try (Reader reader = resource.openAsReader()) {
            return wasSkippedByLoadConditions(reader,
                    file -> Services.PLATFORM.canDecodeLoadConditions(file));
        } catch (IOException _) {
            // Vanilla's scan could not open it either and has logged its error already.
            return false;
        }
    }

    /**
     * Returns whether a listed file that the loader's scan left out was skipped by its load
     * conditions: it parses as JSON with the parser of vanilla's scan, and the loader can decode
     * its load-condition block. Any other file that the scan left out is broken: a JSON syntax
     * error, or a NeoForge {@code neoforge:conditions} block that does not decode.
     *
     * @param file               the text of the file
     * @param loaderDecodesBlock whether the loader can decode the load-condition block of the
     *                           parsed file ({@link IPlatformHelper#canDecodeLoadConditions})
     * @return true when the file was skipped, false when it is broken
     */
    static boolean wasSkippedByLoadConditions(Reader file,
                                              Predicate<JsonElement> loaderDecodesBlock) {
        JsonElement json;
        try {
            json = StrictJsonParser.parse(file);
        } catch (IllegalArgumentException | JsonParseException _) {
            // The same exceptions as vanilla's scan, which has logged this file's error already.
            return false;
        }
        return loaderDecodesBlock.test(json);
    }

    /**
     * Returns the JSON of the mod's built-in species file with the id {@code fileId}:
     * {@code /data/<namespace>/species/<path>.json} on the mod's class path. Empty when the
     * namespace is not {@link Constants#MODID}, when there is no such file, or when opening or
     * parsing the file fails. A read or parse failure is logged as an error.
     *
     * @param fileId the file id of a species file
     * @return the parsed JSON, or empty
     */
    static Optional<JsonElement> builtInFile(Identifier fileId) {
        if (!Constants.MODID.equals(fileId.getNamespace())) {
            return Optional.empty();
        }
        Identifier file = FILE_TO_ID.idToFile(fileId);
        String path = "/data/" + file.getNamespace() + "/" + file.getPath();
        try (InputStream stream = SpeciesReloadListener.class.getResourceAsStream(path)) {
            if (stream == null) {
                return Optional.empty();
            }
            try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                return Optional.of(StrictJsonParser.parse(reader));
            }
        } catch (IOException | IllegalArgumentException | JsonParseException e) {
            Constants.LOG.error("Could not read the mod's built-in species file {}", path, e);
            return Optional.empty();
        }
    }

    /**
     * {@link #decodeAll(Map, Function, Function, ColourGates, Consumer, Consumer)} with the default
     * {@code colors} values, and each warning in the log of the mod.
     */
    static Map<EntityType<?>, SpeciesData> decodeAll(
            Map<Identifier, JsonElement> files,
            Function<Identifier, Optional<JsonElement>> builtInFiles,
            Function<Identifier, Optional<EntityType<?>>> entityLookup,
            Consumer<String> errorLog) {
        return decodeAll(files, builtInFiles, entityLookup, ColourGates.DEFAULTS, errorLog,
                WARNING_LOG);
    }

    /**
     * {@link #decodeAll(Map, Function, Function, ColourGates, Consumer, Consumer, BodySheets)} with
     * the weight classes in use, and the lines about a missing {@code body} block in the log of the
     * mod.
     */
    static Map<EntityType<?>, SpeciesData> decodeAll(
            Map<Identifier, JsonElement> files,
            Function<Identifier, Optional<JsonElement>> builtInFiles,
            Function<Identifier, Optional<EntityType<?>>> entityLookup,
            ColourGates colours,
            Consumer<String> errorLog,
            Consumer<String> warningLog) {
        return decodeAll(files, builtInFiles, entityLookup, colours, errorLog, warningLog,
                BodySheets.inUse(INFO_LOG, WARNING_LOG));
    }

    /**
     * {@link #decodeAll(Map, Function, Function, ColourGates, Consumer, Consumer, BodySheets,
     * ReferenceReport.SpeciesCheck)} with the loaded fossil sets, for a caller that needs no list
     * of the bad references.
     */
    static Map<EntityType<?>, SpeciesData> decodeAll(
            Map<Identifier, JsonElement> files,
            Function<Identifier, Optional<JsonElement>> builtInFiles,
            Function<Identifier, Optional<EntityType<?>>> entityLookup,
            ColourGates colours,
            Consumer<String> errorLog,
            Consumer<String> warningLog,
            BodySheets bodySheets) {
        return decodeAll(files, builtInFiles, entityLookup, colours, errorLog, warningLog,
                bodySheets,
                new ReferenceReport.SpeciesCheck(FossilSetReloadListener.sets().keySet()));
    }

    /**
     * Decodes the species files of one load (see the class Javadoc): each broken file takes its
     * built-in file when that loads, else it is left out, with one line to {@code errorLog} per
     * broken file. The files are read in sorted file id order, so when two files name one entity
     * type, the first by file id loads whatever the iteration order of {@code files}; the line of
     * the later file names both. The built-in files are read after all of {@code files}. Pure: it
     * changes nothing outside the returned map, the lines it sends and {@code references}.
     *
     * @param files        the species files, by file id
     * @param builtInFiles the built-in file of a file id, empty when there is none
     * @param entityLookup the entity type of an id, empty when none is registered
     * @param colours      the {@code colors} values of the shade check
     * @param errorLog     receives one line per broken file, per broken skin set and per skin set
     *                     with broken overrides
     * @param warningLog   receives one line per colour layer of a loaded file that lists a palette
     *                     more than one time, and one per skin set that names a biome group of an
     *                     earlier one
     * @param bodySheets   the weight classes, and the logs of a loaded file with no {@code body}
     *                     block
     * @param references   receives the bad references of each file that decodes
     * @return the records that loaded, by entity type; unmodifiable
     */
    static Map<EntityType<?>, SpeciesData> decodeAll(
            Map<Identifier, JsonElement> files,
            Function<Identifier, Optional<JsonElement>> builtInFiles,
            Function<Identifier, Optional<EntityType<?>>> entityLookup,
            ColourGates colours,
            Consumer<String> errorLog,
            Consumer<String> warningLog,
            BodySheets bodySheets,
            ReferenceReport.SpeciesCheck references) {
        return decodeFiles(new PackNames.Files(files, Map.of()), builtInFiles, entityLookup,
                colours, errorLog, warningLog, bodySheets, references);
    }

    static Map<EntityType<?>, SpeciesData> decodeFiles(
            PackNames.Files files,
            Function<Identifier, Optional<JsonElement>> builtInFiles,
            Function<Identifier, Optional<EntityType<?>>> entityLookup,
            ColourGates colours,
            Consumer<String> errorLog,
            Consumer<String> warningLog,
            BodySheets bodySheets,
            ReferenceReport.SpeciesCheck references) {
        List<Identifier> fileIds = new ArrayList<>(files.json().keySet());
        Collections.sort(fileIds);
        Records records = new Records(builtInFiles, entityLookup, colours, errorLog, warningLog,
                bodySheets, references);
        Map<Identifier, List<String>> brokenFiles = new LinkedHashMap<>();
        for (Identifier fileId : fileIds) {
            List<String> problems = records.load(fileId, files.json().get(fileId),
                    Origin.DATA_PACKS, PackNames.describe(fileId, files.packs()));
            if (!problems.isEmpty()) {
                brokenFiles.put(fileId, problems);
            }
        }
        for (Map.Entry<Identifier, List<String>> broken : brokenFiles.entrySet()) {
            Identifier id = broken.getKey();
            errorLog.accept(loadBuiltIn(id, PackNames.describe(id, files.packs()),
                    broken.getValue(), builtInFiles, records));
        }
        return Map.copyOf(records.byType);
    }

    /** Loads the built-in file of a broken file when it passes every check; returns the line. */
    private static String loadBuiltIn(Identifier fileId, String name,
                                      List<String> problems,
                                      Function<Identifier, Optional<JsonElement>> builtInFiles,
                                      Records records) {
        String messages = String.join("; ", problems);
        JsonElement builtIn = builtInFiles.apply(fileId).orElse(null);
        if (builtIn == null) {
            return "Species file " + name + " left out: " + messages;
        }
        List<String> builtInProblems =
                records.load(fileId, builtIn, Origin.MOD_JAR, fileId.toString());
        if (builtInProblems.isEmpty()) {
            return "Species file " + name + " is broken: " + messages
                    + "; its species uses the mod's built-in file";
        }
        return "Species file " + name + " left out: " + messages
                + "; the mod's built-in file also failed: " + String.join("; ", builtInProblems);
    }

    /**
     * Returns the record of one file, or null when the decode fails, and adds each unknown key,
     * the decode error and each rule break to {@code problems}, but no unknown skin of a named
     * variant: that is a bad reference. A decode error leaves the file out even when the codec
     * offers a partial record. The entries of {@code look.variants} go to {@code skinSets}, and the
     * record has the good ones, without their overrides.
     */
    @Nullable
    private static SpeciesData decode(JsonElement json, ColourGates colours,
                                      SkinSetEntries skinSets, List<String> problems) {
        if (!json.isJsonObject()) {
            problems.add("the file is not a JSON object");
            return null;
        }
        JsonObject root = skinSets.takeOutOf(json.getAsJsonObject());
        for (String key : SpeciesValidation.unknownKeys(root)) {
            problems.add("unknown key " + key);
        }
        DataResult<SpeciesData> result = SpeciesData.CODEC.parse(JsonOps.INSTANCE, root);
        if (result instanceof DataResult.Error<SpeciesData> error) {
            problems.add(error.message());
            return null;
        }
        SpeciesData data = result.getOrThrow();
        problems.addAll(SpeciesValidation.valueBreaks(data, colours));
        return skinSets.putInto(data);
    }

    /** Returns the registered entity type of {@code data}, or null after a line to problems. */
    @Nullable
    private static EntityType<?> lookUp(SpeciesData data,
                                        Function<Identifier, Optional<EntityType<?>>> entityLookup,
                                        List<String> problems) {
        EntityType<?> type = entityLookup.apply(data.entityType()).orElse(null);
        if (type == null) {
            problems.add("entity_type " + data.entityType() + " is not a registered entity type");
        }
        return type;
    }

    /**
     * Returns {@code data} with each palette of a colour layer one time, after one warning for each
     * layer that repeats one.
     */
    private static SpeciesData withoutRepeatedPalettes(String fileId, SpeciesData data,
                                                       Consumer<String> warningLog) {
        for (Palette.Layer layer : data.look().palettes()) {
            int repeats = layer.palettes().size() - layer.withoutRepeats().palettes().size();
            if (repeats > 0) {
                String variant = layer.key().variant();
                warningLog.accept("Species file " + fileId + ": layer " + layer.key().layer()
                        + (variant.isEmpty() ? "" : " of variant " + variant)
                        + layer.sex().map(sex -> " (" + sex.getSerializedName() + ")").orElse("")
                        + " lists " + repeats + " repeated palette(s); the first entry of each"
                        + " stays");
            }
        }
        return data.withoutRepeatedPalettes();
    }

    /**
     * A load that ran before the server config. One thread has it at a time.
     *
     * @param files  the raw files and their winning pack names, by file id
     * @param shades the shade values that the load used
     * @param logged the lines that the load has logged; a second decode adds its own
     */
    private record EarlyLoad(PackNames.Files files, ColourConfig.Shades shades,
                             Set<String> logged) {
    }

    /** Where a species file comes from. */
    private enum Origin {
        /** The files of the load, also the mod's own ones that no data pack replaces. */
        DATA_PACKS,
        /** The mod's built-in file, for a broken or missing part of a file of the load. */
        MOD_JAR
    }

    /**
     * What the {@code body} blocks of one load are resolved with.
     *
     * @param installed  the weight classes of the load
     * @param builtIn    the weight classes of the mod's jar
     * @param infoLog    receives one line per loaded file with no {@code body} block that takes the
     *                   block of the mod's built-in file
     * @param warningLog receives one line per loaded file with no {@code body} block whose species
     *                   has no built-in one
     */
    record BodySheets(WeightClassSheet installed, WeightClassSheet builtIn,
                      Consumer<String> infoLog, Consumer<String> warningLog) {
        /** The weight classes in use now, with these logs. */
        static BodySheets inUse(Consumer<String> infoLog, Consumer<String> warningLog) {
            return new BodySheets(WeightClassReloadListener.installed(),
                    WeightClassReloadListener.builtIn(), infoLog, warningLog);
        }

        /**
         * Returns the body values of {@code body}, a block of a file from {@code origin}; empty
         * when its weight class is not known.
         */
        private Optional<BodyProfile> resolve(SpeciesData.Body body, Origin origin) {
            Optional<WeightClass> weightClass = installed.byName(body.weightClass());
            if (weightClass.isEmpty() && origin == Origin.MOD_JAR) {
                weightClass = builtIn.byName(body.weightClass());
            }
            return weightClass.map(found -> BodyProfile.of(found, body));
        }
    }

    /**
     * The skin sets of one species file, the entries of {@code look.variants}: each is read alone,
     * so a mistake in one costs only that set. Not thread-safe; one per file.
     */
    private static final class SkinSetEntries {
        private static final String LOOK_KEY = "look";
        private static final String VARIANTS_KEY = "variants";
        private static final String NAMED_VARIANTS_KEY = "named_variants";
        private static final String OVERRIDES_KEY = "overrides";

        private final String fileId;
        private final Consumer<String> errorLog;
        private final Consumer<String> warningLog;
        /** The good entries, in file order. */
        private final List<GoodEntry> good = new ArrayList<>();
        private final Set<String> goodIds = new HashSet<>();
        /** The places in the list of named variants whose entry left with its skin set. */
        private final Set<Integer> emptyPlaces = new HashSet<>();

        SkinSetEntries(String fileId, Consumer<String> errorLog,
                       Consumer<String> warningLog) {
            this.fileId = fileId;
            this.errorLog = errorLog;
            this.warningLog = warningLog;
        }

        /**
         * Reads the skin sets of a species file, with one error line per broken one. Returns the
         * file without its {@code look.variants} list; {@code root} stays as it is. A named variant
         * that wears a broken set leaves an empty place ({@link #emptyPlace}), which
         * {@link #finish} takes out. A file with no list of skin sets, an empty one or one that is
         * too long comes back as it is.
         */
        JsonObject takeOutOf(JsonObject root) {
            if (!(root.get(LOOK_KEY) instanceof JsonObject look)
                    || !(look.get(VARIANTS_KEY) instanceof JsonArray entries)
                    || entries.isEmpty()
                    || entries.size() > SpeciesData.Look.MAX_VARIANTS) {
                return root;
            }
            List<BrokenEntry> broken = new ArrayList<>();
            for (int i = 0; i < entries.size(); i++) {
                read(pathOf(i), entries.get(i), broken);
            }

            JsonObject otherLook = shallowCopy(look);
            otherLook.remove(VARIANTS_KEY);
            JsonArray otherNamed = new JsonArray();
            if (look.get(NAMED_VARIANTS_KEY) instanceof JsonArray named) {
                named.forEach(otherNamed::add);
                otherLook.add(NAMED_VARIANTS_KEY, otherNamed);
            }
            for (BrokenEntry entry : broken) {
                errorLog.accept(lineOf(entry, takeWearers(entry.id(), otherNamed)));
            }
            JsonObject others = shallowCopy(root);
            others.add(LOOK_KEY, otherLook);
            return others;
        }

        /** Adds the entry to the good ones, or to {@code broken} with every problem of it. */
        private void read(String path, JsonElement json, List<BrokenEntry> broken) {
            if (!(json instanceof JsonObject whole)) {
                broken.add(new BrokenEntry(path, "", List.of("the entry is not a JSON object")));
                return;
            }
            JsonObject entry = shallowCopy(whole);
            JsonElement overrides = entry.remove(OVERRIDES_KEY);
            List<String> problems = new ArrayList<>();
            for (String key : SpeciesValidation.unknownKeys(path, entry)) {
                problems.add("unknown key " + key);
            }
            DataResult<SpeciesData.Variant> result =
                    SpeciesData.Variant.CODEC.parse(JsonOps.INSTANCE, entry);
            result.error().ifPresent(error -> problems.add(error.message()));
            result.result().ifPresent(variant -> {
                problems.addAll(SpeciesValidation.variantBreaks(path, variant));
                if (goodIds.contains(variant.id())) {
                    problems.add("an earlier entry has the id " + variant.id());
                }
            });
            if (problems.isEmpty()) {
                SpeciesData.Variant variant = result.getOrThrow();
                goodIds.add(variant.id());
                good.add(new GoodEntry(path, variant, overrides));
            } else {
                broken.add(new BrokenEntry(path, textOf(entry, "id"), problems));
            }
        }

        /**
         * Puts an empty place in {@code named} for each named variant that wears the broken set
         * {@code id}, and returns the ids of these variants. An id that a good entry also has is
         * still a skin of the species.
         */
        private List<String> takeWearers(String id, JsonArray named) {
            List<String> wearers = new ArrayList<>();
            if (id.isEmpty() || goodIds.contains(id)) {
                return wearers;
            }
            for (int i = 0; i < named.size(); i++) {
                if (named.get(i) instanceof JsonObject entry
                        && textOf(entry, "skin").equals(id)) {
                    wearers.add(textOf(entry, "id"));
                    named.set(i, emptyPlace(named));
                    emptyPlaces.add(i);
                }
            }
            return wearers;
        }

        /**
         * A named variant that breaks no rule, with an id that no entry of {@code named} has. It
         * holds the place of one that left, so that a message about a later entry names the index
         * that the entry has in the file.
         */
        private static JsonObject emptyPlace(JsonArray named) {
            Set<String> taken = new HashSet<>();
            for (JsonElement entry : named) {
                if (entry instanceof JsonObject variant) {
                    taken.add(textOf(variant, "id"));
                }
            }
            int number = 0;
            while (taken.contains("left_out_" + number)) {
                number++;
            }
            JsonObject genes = new JsonObject();
            genes.addProperty(NamedVariant.GENES.getFirst(), 0);
            JsonObject place = new JsonObject();
            place.addProperty("id", "left_out_" + number);
            place.add("genes", genes);
            return place;
        }

        private String lineOf(BrokenEntry entry, List<String> wearers) {
            String line = "Species file " + fileId + ": skin set " + entry.path()
                    + (entry.id().isEmpty() ? "" : " (" + entry.id() + ")") + " left out: "
                    + String.join("; ", entry.problems());
            return wearers.isEmpty()
                    ? line
                    : line + "; its named variants left out: " + String.join(", ", wearers);
        }

        /** Returns {@code data} with the good entries as its skin sets, without their overrides. */
        SpeciesData putInto(SpeciesData data) {
            return good.isEmpty() ? data : withVariants(data, GoodEntry::variant);
        }

        /**
         * Returns {@code data}, a record that loads, as the game uses it: with the overrides of its
         * skin sets, and without the empty places of its named variants. Overrides with a mistake
         * stay out, with one error line. A set that names a biome group of an earlier one gets one
         * warning.
         */
        SpeciesData finish(SpeciesData data) {
            SpeciesData named = emptyPlaces.isEmpty() ? data : withoutEmptyPlaces(data);
            if (good.isEmpty()) {
                return named;
            }
            SpeciesData whole = withVariants(named,
                    entry -> entry.variant().withOverrides(overridesOf(entry, data)));
            warnOfTakenGroups(SkinSets.of(whole));
            return whole;
        }

        private SpeciesData withoutEmptyPlaces(SpeciesData data) {
            List<NamedVariant> named = data.look().namedVariants();
            List<NamedVariant> left = new ArrayList<>(named.size());
            for (int i = 0; i < named.size(); i++) {
                if (!emptyPlaces.contains(i)) {
                    left.add(named.get(i));
                }
            }
            return data.withLook(data.look().withNamedVariants(left));
        }

        private SpeciesData withVariants(SpeciesData data,
                                         Function<GoodEntry, SpeciesData.Variant> variantOf) {
            return data.withLook(data.look().withVariants(good.stream().map(variantOf).toList()));
        }

        /** The overrides of a set; none after an error line when they break a rule. */
        private SkinProfile.Overrides overridesOf(GoodEntry entry, SpeciesData species) {
            JsonElement json = entry.overrides();
            if (json == null || json.isJsonNull()) {
                return SkinProfile.Overrides.NONE;
            }
            List<String> problems = new ArrayList<>();
            if (json instanceof JsonObject keys) {
                String path = entry.path() + "." + OVERRIDES_KEY;
                for (String key : SpeciesValidation.unknownKeys(path, keys)) {
                    problems.add("unknown key " + key);
                }
            }
            DataResult<SkinProfile.Overrides> result =
                    SkinProfile.Overrides.CODEC.parse(JsonOps.INSTANCE, json);
            result.error().ifPresent(error -> problems.add(error.message()));
            result.result().ifPresent(overrides ->
                    problems.addAll(SpeciesValidation.overrideBreaks(species, overrides)));
            if (problems.isEmpty()) {
                return result.getOrThrow();
            }
            errorLog.accept("Species file " + fileId + ": skin set " + entry.path() + " ("
                    + entry.variant().id() + ") gets the values of the species, because its"
                    + " overrides are broken: " + String.join("; ", problems));
            return SkinProfile.Overrides.NONE;
        }

        /** @param sets the skin sets of the file, the base set first and then the good entries */
        private void warnOfTakenGroups(List<SkinSet> sets) {
            for (int i = 0; i < good.size(); i++) {
                GoodEntry entry = good.get(i);
                List<String> has = sets.get(i + 1).biomeGroups().stream()
                        .map(BiomeGroup::getSerializedName).toList();
                List<String> taken = entry.variant().biomeGroups().stream()
                        .filter(group -> !has.contains(group)).distinct().toList();
                if (!taken.isEmpty()) {
                    warningLog.accept("Species file " + fileId + ": skin set " + entry.path()
                            + " (" + entry.variant().id() + ") does not get the biome group(s) "
                            + String.join(", ", taken) + ": an earlier skin set has them");
                }
            }
        }

        private static String pathOf(int index) {
            return LOOK_KEY + "." + VARIANTS_KEY + "[" + index + "]";
        }

        /** The text of a key; empty when the object has no such key or its value is no text. */
        private static String textOf(JsonObject object, String key) {
            return object.get(key) instanceof JsonPrimitive value && value.isString()
                    ? value.getAsString()
                    : "";
        }

        /** A new object with the same values: a caller changes its keys, never a value. */
        private static JsonObject shallowCopy(JsonObject object) {
            JsonObject copy = new JsonObject();
            object.entrySet().forEach(entry -> copy.add(entry.getKey(), entry.getValue()));
            return copy;
        }

        /**
         * An entry that gives a skin set.
         *
         * @param path      its path in the file
         * @param variant   the entry without its overrides
         * @param overrides its {@code overrides} value, not read yet; null when the key is absent
         */
        private record GoodEntry(String path, SpeciesData.Variant variant,
                                 @Nullable JsonElement overrides) {
        }

        /**
         * An entry that gives no skin set.
         *
         * @param path     its path in the file
         * @param id       its id; empty when it has none
         * @param problems what is wrong with it, at least one line
         */
        private record BrokenEntry(String path, String id, List<String> problems) {
        }
    }

    /** The records of one {@link #decodeAll} call and the file each came from. Not thread-safe. */
    private static final class Records {
        private final Function<Identifier, Optional<JsonElement>> builtInFiles;
        private final Function<Identifier, Optional<EntityType<?>>> entityLookup;
        private final ColourGates colours;
        private final Consumer<String> errorLog;
        private final Consumer<String> warningLog;
        private final BodySheets bodySheets;
        private final ReferenceReport.SpeciesCheck references;
        private final Map<EntityType<?>, SpeciesData> byType = new HashMap<>();
        private final Map<EntityType<?>, String> fileOf = new HashMap<>();

        Records(Function<Identifier, Optional<JsonElement>> builtInFiles,
                Function<Identifier, Optional<EntityType<?>>> entityLookup, ColourGates colours,
                Consumer<String> errorLog, Consumer<String> warningLog, BodySheets bodySheets,
                ReferenceReport.SpeciesCheck references) {
            this.builtInFiles = builtInFiles;
            this.entityLookup = entityLookup;
            this.colours = colours;
            this.errorLog = errorLog;
            this.warningLog = warningLog;
            this.bodySheets = bodySheets;
            this.references = references;
        }

        /**
         * Loads the record of {@code json}, from the file {@code fileId} of {@code origin}, when it
         * passes every check; returns the problems, empty when it loaded.
         */
        List<String> load(Identifier fileId, JsonElement json, Origin origin, String name) {
            List<String> problems = new ArrayList<>();
            SkinSetEntries skinSets = new SkinSetEntries(name, errorLog, warningLog);
            SpeciesData data = decode(json, colours, skinSets, problems);
            EntityType<?> type = data == null ? null : lookUp(data, entityLookup, problems);
            Optional<BodyProfile> own = data == null
                    ? Optional.empty()
                    : data.body().flatMap(body -> bodySheets.resolve(body, origin));
            if (data != null) {
                int stopping = badReferences(fileId, data, own);
                if (stopping > 0) {
                    problems.add(stopping + " bad reference(s), named in the report of bad"
                            + " references of this data load");
                }
            }
            if (type != null && problems.isEmpty()) {
                String firstFile = fileOf.putIfAbsent(type, name);
                if (firstFile != null) {
                    problems.add("entity_type " + data.entityType()
                            + " already loaded from species file " + firstFile);
                } else {
                    BodyProfile body = own.orElseGet(() -> bodyOfTheMod(name, data));
                    SpeciesData whole = skinSets.finish(data);
                    byType.put(type, withoutRepeatedPalettes(name, whole, warningLog)
                            .withBodyProfile(body));
                }
            }
            return problems;
        }

        /**
         * Gives {@link #references} each bad reference of a file, and returns how many of them stop
         * the file: an unknown skin of a named variant, and a weight class that is not known, so
         * that {@code own} is empty.
         */
        private int badReferences(Identifier fileId, SpeciesData data, Optional<BodyProfile> own) {
            Identifier file = FILE_TO_ID.idToFile(fileId);
            int stopping = references.check(file, data);
            if (data.body().isPresent() && own.isEmpty()) {
                references.addUnknownWeightClass(file, data.entityType(),
                        data.body().orElseThrow().weightClass(),
                        bodySheets.installed().classes().keySet());
                stopping++;
            }
            return stopping;
        }

        /**
         * Returns the body values of the mod's built-in file for the entity type of {@code data}, a
         * file with no {@code body} block, or the fallback ones, after one line for either. A
         * built-in file has the id of its entity type.
         */
        private BodyProfile bodyOfTheMod(String fileId, SpeciesData data) {
            Optional<BodyProfile> builtIn = builtInFiles.apply(data.entityType())
                    .flatMap(file -> SpeciesData.CODEC.parse(JsonOps.INSTANCE, file).result())
                    .flatMap(SpeciesData::body)
                    .flatMap(body -> bodySheets.resolve(body, Origin.MOD_JAR));
            if (builtIn.isPresent()) {
                bodySheets.infoLog().accept("Species file " + fileId + " has no body block; its"
                        + " species takes the block of the mod's built-in file");
                return builtIn.orElseThrow();
            }
            bodySheets.warningLog().accept("Species file " + fileId + " has no body block, and the"
                    + " mod has no built-in one for " + data.entityType() + "; its species gets "
                    + BodyProfile.FALLBACK);
            return BodyProfile.FALLBACK;
        }
    }
}
