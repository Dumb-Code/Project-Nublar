package net.dumbcode.projectnublar.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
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
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesValidation;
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
 * {@link SpeciesValidation}, names an {@code entity_type} that is not registered, or names the
 * same {@code entity_type} as a file that loaded before it. The built-in file goes through the
 * same checks, after every data pack file, so it never takes the entity type of a data pack file
 * that loads. Each broken file logs one error line, with its messages joined by {@code "; "}:
 * <ul>
 *   <li>{@code Species file <file id> is broken: <messages>; its species uses the mod's built-in
 *       file} when the built-in file loads;</li>
 *   <li>{@code Species file <file id> left out: <messages>} when there is no built-in file (only
 *       the {@code projectnublar} namespace has them);</li>
 *   <li>{@code Species file <file id> left out: <messages>; the mod's built-in file also failed:
 *       <its messages>} when the built-in file has problems too.</li>
 * </ul>
 * A decode message starts with the block or root key that failed ({@link SpeciesData#MAP_CODEC}),
 * such as {@code stats: Not a number: "35"}; an unknown key is named by its path. Vanilla logs a
 * file that is not valid JSON and leaves it out of the map it hands to {@link #apply}; the
 * listener lists the folder again to find it ({@link #withUnreadableFiles}), so the log has
 * vanilla's line and one line from this listener.
 *
 * <p>A file that the loader skipped by its load conditions ({@code neoforge:conditions},
 * {@code fabric:load_conditions}) is not broken. It is also missing from that map, but it parses
 * as JSON, so this listener logs nothing for it and loads no built-in file because of it. Its
 * species takes another file for its entity type, or the fallback of {@link SpeciesRegistry}.
 *
 * <p>The listener reads no other listener's data, so the order in which a loader runs the
 * listeners does not matter. Vanilla scans the files on a worker thread and calls {@link #apply}
 * on the thread that drives the load; {@link SpeciesRegistry#replace} is safe from any thread.
 */
public final class SpeciesReloadListener extends SimpleJsonResourceReloadListener<JsonElement> {
    /** The data pack folder of the species files. */
    private static final String FOLDER = "species";
    /** The file id rule of the folder: vanilla's scan, the listing in apply and builtInFile. */
    private static final FileToIdConverter FILE_TO_ID = FileToIdConverter.json(FOLDER);
    private static final Consumer<String> ERROR_LOG =
            message -> Constants.LOG.error("{}", message);

    /** Creates the listener of the {@code species} folder. */
    public SpeciesReloadListener() {
        // ExtraCodecs.JSON passes the raw JSON through, so decodeAll sees the keys the codec skips.
        super(ExtraCodecs.JSON, FILE_TO_ID);
    }

    /** Decodes every file, publishes the result and logs one summary line. */
    @Override
    protected void apply(
            Map<Identifier, JsonElement> files,
            ResourceManager resourceManager,
            ProfilerFiller profiler) {
        Map<Identifier, Resource> listedFiles = new HashMap<>();
        for (Map.Entry<Identifier, Resource> entry
                : FILE_TO_ID.listMatchingResources(resourceManager).entrySet()) {
            listedFiles.put(FILE_TO_ID.fileToId(entry.getKey()), entry.getValue());
        }
        Map<Identifier, JsonElement> allFiles = withUnreadableFiles(files, listedFiles.keySet(),
                fileId -> parsesAsJson(listedFiles.get(fileId)));
        Map<EntityType<?>, SpeciesData> loaded = decodeAll(allFiles,
                SpeciesReloadListener::builtInFile, BuiltInRegistries.ENTITY_TYPE::getOptional,
                ERROR_LOG);
        SpeciesRegistry.replace(loaded);
        Constants.LOG.info("Loaded {} species records from {} species files", loaded.size(),
                allFiles.size());
    }

    /**
     * Returns {@code files} plus {@link JsonNull#INSTANCE} for each listed file id that
     * {@code files} does not hold and that does not parse as JSON: a file that vanilla could not
     * parse. {@link #decodeAll} reports such an element as "the file is not a JSON object". A
     * listed file that parses but is not in {@code files} was skipped by its load conditions; it
     * stays out.
     *
     * @param files         the files that the loader's scan kept, by file id
     * @param listedFileIds the file ids of every file in the folder
     * @param parsesAsJson  whether the file of a listed file id parses as JSON
     * @return the files with the unreadable ones added; unmodifiable
     */
    static Map<Identifier, JsonElement> withUnreadableFiles(
            Map<Identifier, JsonElement> files,
            Collection<Identifier> listedFileIds,
            Predicate<Identifier> parsesAsJson) {
        Map<Identifier, JsonElement> allFiles = new HashMap<>(files);
        for (Identifier fileId : listedFileIds) {
            if (!files.containsKey(fileId) && !parsesAsJson.test(fileId)) {
                allFiles.put(fileId, JsonNull.INSTANCE);
            }
        }
        return Map.copyOf(allFiles);
    }

    /** Returns whether {@code resource} parses as JSON with the parser of vanilla's scan. */
    private static boolean parsesAsJson(Resource resource) {
        try (Reader reader = resource.openAsReader()) {
            StrictJsonParser.parse(reader);
            return true;
        } catch (IllegalArgumentException | IOException | JsonParseException _) {
            // The same exceptions as vanilla's scan, which has logged this file's error already.
            return false;
        }
    }

    /**
     * Returns the JSON of the mod's built-in species file with the id {@code fileId}:
     * {@code /data/<namespace>/species/<path>.json} on the mod's class path. Empty when the
     * namespace is not {@link Constants#MODID}, when there is no such file, and when the file is
     * not valid JSON (logged as an error: the mod jar is broken).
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
        } catch (IOException | JsonParseException e) {
            Constants.LOG.error("Could not read the mod's built-in species file {}", path, e);
            return Optional.empty();
        }
    }

    /**
     * Decodes the species files of one load (see the class Javadoc): each broken file takes its
     * built-in file when that loads, else it is left out, with one line to {@code errorLog} per
     * broken file. The files are read in sorted file id order, so when two files name one entity
     * type, the first by file id loads whatever the iteration order of {@code files}; the line of
     * the later file names both. The built-in files are read after all of {@code files}. Pure: it
     * changes nothing outside the returned map and the lines it sends.
     *
     * @param files        the species files, by file id
     * @param builtInFiles the built-in file of a file id, empty when there is none
     * @param entityLookup the entity type of an id, empty when none is registered
     * @param errorLog     receives one line per broken file
     * @return the records that loaded, by entity type; unmodifiable
     */
    static Map<EntityType<?>, SpeciesData> decodeAll(
            Map<Identifier, JsonElement> files,
            Function<Identifier, Optional<JsonElement>> builtInFiles,
            Function<Identifier, Optional<EntityType<?>>> entityLookup,
            Consumer<String> errorLog) {
        List<Identifier> fileIds = new ArrayList<>(files.keySet());
        Collections.sort(fileIds);
        Records records = new Records(entityLookup);
        Map<Identifier, List<String>> brokenFiles = new LinkedHashMap<>();
        for (Identifier fileId : fileIds) {
            List<String> problems = records.load(fileId, files.get(fileId));
            if (!problems.isEmpty()) {
                brokenFiles.put(fileId, problems);
            }
        }
        for (Map.Entry<Identifier, List<String>> broken : brokenFiles.entrySet()) {
            errorLog.accept(loadBuiltIn(broken.getKey(), broken.getValue(), builtInFiles, records));
        }
        return Map.copyOf(records.byType);
    }

    /** Loads the built-in file of a broken file when it passes every check; returns the line. */
    private static String loadBuiltIn(Identifier fileId, List<String> problems,
                                      Function<Identifier, Optional<JsonElement>> builtInFiles,
                                      Records records) {
        String messages = String.join("; ", problems);
        JsonElement builtIn = builtInFiles.apply(fileId).orElse(null);
        if (builtIn == null) {
            return "Species file " + fileId + " left out: " + messages;
        }
        List<String> builtInProblems = records.load(fileId, builtIn);
        if (builtInProblems.isEmpty()) {
            return "Species file " + fileId + " is broken: " + messages
                    + "; its species uses the mod's built-in file";
        }
        return "Species file " + fileId + " left out: " + messages
                + "; the mod's built-in file also failed: " + String.join("; ", builtInProblems);
    }

    /**
     * Returns the record of one file, or null when the decode fails, and adds each unknown key,
     * the decode error and each rule break to {@code problems}. A decode error leaves the file
     * out even when the codec offers a partial record.
     */
    @Nullable
    private static SpeciesData decode(JsonElement json, List<String> problems) {
        if (!json.isJsonObject()) {
            problems.add("the file is not a JSON object");
            return null;
        }
        JsonObject root = json.getAsJsonObject();
        for (String key : SpeciesValidation.unknownKeys(root)) {
            problems.add("unknown key " + key);
        }
        DataResult<SpeciesData> result = SpeciesData.CODEC.parse(JsonOps.INSTANCE, root);
        if (result instanceof DataResult.Error<SpeciesData> error) {
            problems.add(error.message());
            return null;
        }
        SpeciesData data = result.getOrThrow();
        problems.addAll(SpeciesValidation.ruleBreaks(data));
        return data;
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

    /** The records of one {@link #decodeAll} call and the file each came from. Not thread-safe. */
    private static final class Records {
        private final Function<Identifier, Optional<EntityType<?>>> entityLookup;
        private final Map<EntityType<?>, SpeciesData> byType = new HashMap<>();
        private final Map<EntityType<?>, Identifier> fileOf = new HashMap<>();

        Records(Function<Identifier, Optional<EntityType<?>>> entityLookup) {
            this.entityLookup = entityLookup;
        }

        /**
         * Loads the record of {@code json}, from the file {@code fileId}, when it passes every
         * check; returns the problems, empty when it loaded.
         */
        List<String> load(Identifier fileId, JsonElement json) {
            List<String> problems = new ArrayList<>();
            SpeciesData data = decode(json, problems);
            EntityType<?> type = data == null ? null : lookUp(data, entityLookup, problems);
            if (type != null && problems.isEmpty()) {
                Identifier firstFile = fileOf.putIfAbsent(type, fileId);
                if (firstFile != null) {
                    problems.add("entity_type " + data.entityType()
                            + " already loaded from species file " + firstFile);
                } else {
                    byType.put(type, data);
                }
            }
            return problems;
        }
    }
}
