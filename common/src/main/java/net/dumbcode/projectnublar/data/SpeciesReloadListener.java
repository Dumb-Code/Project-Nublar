package net.dumbcode.projectnublar.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesValidation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/**
 * Loads the species files, {@code data/<namespace>/species/<name>.json} (engineering backlog
 * M0.B00 "Species data"), into {@link SpeciesRegistry} on every data pack load and reload.
 *
 * <p>A broken file is left out and the other files load. Broken means: it fails the decode, has a
 * key that the codec does not know, breaks a value rule of {@link SpeciesValidation}, names an
 * {@code entity_type} that is not registered, or names the same {@code entity_type} as a file
 * that loaded before it. Each broken file logs one error line,
 * {@code Species file <file id> left out: <messages joined by "; ">}. A decode message starts with
 * the block or root key that failed ({@link SpeciesData#MAP_CODEC}), such as
 * {@code stats: Not a number: "35"}; an unknown key is named by its path. A file that is not valid
 * JSON never reaches this listener: vanilla logs it and leaves it out.
 *
 * <p>The listener reads no other listener's data, so the order in which a loader runs the
 * listeners does not matter. Vanilla scans the files on a worker thread and calls {@link #apply}
 * on the thread that drives the load; {@link SpeciesRegistry#replace} is safe from any thread.
 */
public final class SpeciesReloadListener extends SimpleJsonResourceReloadListener<JsonElement> {
    /** The data pack folder of the species files. */
    private static final String FOLDER = "species";
    private static final Consumer<String> ERROR_LOG =
            message -> Constants.LOG.error("{}", message);

    /** Creates the listener of the {@code species} folder. */
    public SpeciesReloadListener() {
        // ExtraCodecs.JSON passes the raw JSON through, so decodeAll sees the keys the codec skips.
        super(ExtraCodecs.JSON, FileToIdConverter.json(FOLDER));
    }

    /** Decodes every file, publishes the result and logs one summary line. */
    @Override
    protected void apply(
            Map<Identifier, JsonElement> files,
            ResourceManager resourceManager,
            ProfilerFiller profiler) {
        Map<EntityType<?>, SpeciesData> loaded =
                decodeAll(files, BuiltInRegistries.ENTITY_TYPE::getOptional, ERROR_LOG);
        SpeciesRegistry.replace(loaded);
        Constants.LOG.info("Loaded {} species records from {} species files", loaded.size(),
                files.size());
    }

    /**
     * Decodes the species files of one load and leaves out each broken file (see the class
     * Javadoc), with one line to {@code errorLog} per broken file. The files are read in sorted
     * file id order, so when two files name one entity type, the first by file id loads whatever
     * the iteration order of {@code files}; the line of the later file names both. Pure: it
     * changes nothing outside the returned map and the lines it sends.
     *
     * @param files        the species files, by file id
     * @param entityLookup the entity type of an id, empty when none is registered
     * @param errorLog     receives each left-out line
     * @return the records that loaded, by entity type; unmodifiable
     */
    static Map<EntityType<?>, SpeciesData> decodeAll(
            Map<Identifier, JsonElement> files,
            Function<Identifier, Optional<EntityType<?>>> entityLookup,
            Consumer<String> errorLog) {
        List<Identifier> fileIds = new ArrayList<>(files.keySet());
        Collections.sort(fileIds);
        Map<EntityType<?>, SpeciesData> loaded = new HashMap<>();
        Map<EntityType<?>, Identifier> loadedFrom = new HashMap<>();
        for (Identifier fileId : fileIds) {
            List<String> problems = new ArrayList<>();
            SpeciesData data = decode(files.get(fileId), problems);
            EntityType<?> type = data == null ? null : lookUp(data, entityLookup, problems);
            if (type != null && problems.isEmpty()) {
                Identifier firstFile = loadedFrom.putIfAbsent(type, fileId);
                if (firstFile != null) {
                    problems.add("entity_type " + data.entityType()
                            + " already loaded from species file " + firstFile);
                }
            }
            if (problems.isEmpty()) {
                loaded.put(type, data);
            } else {
                errorLog.accept("Species file " + fileId + " left out: "
                        + String.join("; ", problems));
            }
        }
        return Map.copyOf(loaded);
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
}
