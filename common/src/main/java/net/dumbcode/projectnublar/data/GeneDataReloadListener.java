package net.dumbcode.projectnublar.data;

import com.google.gson.JsonElement;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import dev.architectury.utils.GameInstance;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.gene.GeneData;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.config.RuleReloads;
import net.dumbcode.projectnublar.network.s2c.GeneDataSyncPayload;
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
 * Loads per-entity gene data from the {@code gene_data} datapack folder into
 * {@link GeneTable#loaded()}. Each file name must be an entity type id; note the Forge datagen
 * provider writes these files into the {@code minecraft} namespace (frozen contract). A file for
 * an entity type that the game does not have is left out. A file that does not parse, or that has
 * more than {@link GeneDataSyncPayload#MAX_PARTS} genes, coats or colours of a coat, is left out
 * with one error line that names it; the other files load. Each load replaces the whole table at
 * once.
 *
 * <p>The listener also builds the server's sync of the gene data ({@link #syncPayload()}) and
 * gives a client the gene data that the server sent ({@link #acceptSyncPayload}).
 *
 * <p>Registered on both loaders through {@code NublarReloadListeners}.
 */
public class GeneDataReloadListener extends SimpleJsonResourceReloadListener<JsonElement> {
    private static final FileToIdConverter FILES = FileToIdConverter.json("gene_data");
    private static final Consumer<String> ERROR_LOG = message -> Constants.LOG.error("{}", message);
    private static final Consumer<String> WARN_LOG = message -> Constants.LOG.warn("{}", message);

    /** Creates the listener of the {@code gene_data} folder. */
    public GeneDataReloadListener() {
        super(ExtraCodecs.JSON, FILES);
    }

    @Override
    protected void apply(
            Map<Identifier, JsonElement> elements,
            ResourceManager resourceManager,
            ProfilerFiller profiler) {
        var listed = PackNames.list(elements, resourceManager, FILES);
        GeneTable.publishLoaded(readAll(listed.json(), listed.packs(), ERROR_LOG));
        RuleReloads.changed();
    }

    /**
     * Reads the gene data of each file, as the class Javadoc says, and sends one line for each bad
     * file to {@code errorLog}. Package-private for {@code GeneDataReloadListenerTest}.
     */
    static Map<EntityType<?>, GeneData> readAll(
            Map<Identifier, JsonElement> files, Consumer<String> errorLog) {
        return readAll(files, Map.of(), errorLog);
    }

    static Map<EntityType<?>, GeneData> readAll(
            Map<Identifier, JsonElement> files,
            Map<Identifier, String> packs,
            Consumer<String> errorLog) {
        Map<EntityType<?>, GeneData> animals = HashMap.newHashMap(files.size());
        for (var entry : files.entrySet()) {
            Identifier fileId = entry.getKey();
            JsonElement file = entry.getValue();
            if (file.isJsonNull()) {
                errorLog.accept("Gene data file " + PackNames.describe(fileId, packs)
                        + " left out: it is not a JSON object");
                continue;
            }
            EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(fileId).orElse(null);
            if (type != null) {
                GeneData.CODEC.parse(JsonOps.INSTANCE, file)
                        .flatMap(GeneDataReloadListener::checkSize)
                        .ifSuccess(data -> animals.put(type, data))
                        .ifError(error -> errorLog.accept(
                                "Gene data file " + PackNames.describe(fileId, packs)
                                        + " left out: " + error.message()));
            }
        }
        return animals;
    }

    /** An error for gene data that the sync cannot carry, so one file never stops the sync. */
    private static DataResult<GeneData> checkSize(GeneData data) {
        boolean fits = data.genes().size() <= GeneDataSyncPayload.MAX_PARTS
                && data.colors().size() <= GeneDataSyncPayload.MAX_PARTS;
        for (List<Integer> colours : data.colors().values()) {
            fits &= colours.size() <= GeneDataSyncPayload.MAX_PARTS;
        }
        return fits
                ? DataResult.success(data)
                : DataResult.error(() -> "it has more than " + GeneDataSyncPayload.MAX_PARTS
                        + " genes, coats or colours of a coat");
    }

    /**
     * Returns the payload that gives a client the gene data of the current load. Server side: the
     * loaders call it when a player joins and after {@code /reload}. A load with more than
     * {@link GeneDataSyncPayload#MAX_ANIMALS} animals sends that many and logs one warning.
     *
     * @return a new payload
     */
    public static GeneDataSyncPayload syncPayload() {
        return syncPayload(
                GeneTable.loaded().animals(), GeneDataSyncPayload.MAX_ANIMALS, WARN_LOG);
    }

    /**
     * Returns the payload of {@code animals}, or of {@code most} of them after one line to
     * {@code warnLog}. Package-private for {@code GeneDataReloadListenerTest}.
     */
    static GeneDataSyncPayload syncPayload(
            Map<EntityType<?>, GeneData> animals, int most, Consumer<String> warnLog) {
        Map<EntityType<?>, GeneDataSyncPayload.Animal> sent = HashMap.newHashMap(animals.size());
        for (Map.Entry<EntityType<?>, GeneData> animal : animals.entrySet()) {
            if (sent.size() == most) {
                warnLog.accept("The gene data sync sends " + most + " of " + animals.size()
                        + " animals; clients get no gene data for the rest");
                break;
            }
            GeneData data = animal.getValue();
            Map<String, Double> genes = LinkedHashMap.newLinkedHashMap(data.genes().size());
            data.genes().forEach((gene, value) -> genes.put(gene.name(), value));
            sent.put(animal.getKey(), new GeneDataSyncPayload.Animal(genes, data.colors()));
        }
        return new GeneDataSyncPayload(sent);
    }

    /**
     * Gives this client the gene data that the server sent, in place of all that it had. Client
     * side: the sync handler calls it on the client thread. In the game that runs the server
     * (single player, or the host of a LAN world) it changes nothing: the client reads the table
     * that the server loaded, and the server must never read a table from a payload, which can be
     * older than the last load.
     *
     * @param payload the server's sync
     */
    public static void acceptSyncPayload(GeneDataSyncPayload payload) {
        if (GameInstance.getServer() == null) {
            GeneTable.acceptSynced(animalsOf(payload, Genes::byName, WARN_LOG));
        }
    }

    /**
     * Returns the gene data of a payload. A gene that {@code geneByName} does not know is left out
     * with one line to {@code warnLog}. Package-private for {@code GeneDataReloadListenerTest}.
     */
    static Map<EntityType<?>, GeneData> animalsOf(
            GeneDataSyncPayload payload,
            Function<String, Genes.@Nullable Gene> geneByName,
            Consumer<String> warnLog) {
        Map<EntityType<?>, GeneData> animals = HashMap.newHashMap(payload.animals().size());
        payload.animals().forEach((type, animal) -> {
            Map<Genes.Gene, Double> genes = LinkedHashMap.newLinkedHashMap(animal.genes().size());
            animal.genes().forEach((name, value) -> {
                Genes.Gene gene = geneByName.apply(name);
                if (gene == null) {
                    warnLog.accept("The gene data sync of " + EntityType.getKey(type)
                            + " names gene " + name + ", which this client does not have; it is"
                            + " left out");
                } else {
                    genes.put(gene, value);
                }
            });
            animals.put(type, new GeneData(genes, animal.colours()));
        });
        return animals;
    }
}
