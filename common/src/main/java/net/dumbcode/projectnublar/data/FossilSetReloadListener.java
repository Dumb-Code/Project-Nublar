package net.dumbcode.projectnublar.data;

import com.google.gson.JsonElement;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.fossil.FossilSet;
import net.dumbcode.projectnublar.api.fossil.FossilTable;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.profiling.ProfilerFiller;

/** Loads fossil sets and publishes immutable generation data on the server reload apply thread. */
public final class FossilSetReloadListener extends SimpleJsonResourceReloadListener<JsonElement> {
    private static final FileToIdConverter FILES = FileToIdConverter.json("fossil_sets");
    private static volatile Map<Identifier, FossilSet> sets = Map.of();

    /** Creates the server listener for the fossil_sets data pack folder. */
    public FossilSetReloadListener() {
        super(ExtraCodecs.JSON, FILES);
    }

    /** Replaces all previously loaded sets, including any removed by this reload. */
    @Override
    protected void apply(Map<Identifier, JsonElement> files, ResourceManager manager,
                         ProfilerFiller profiler) {
        var listed = PackNames.list(files, manager, FILES);
        sets = decodeAll(listed.json(), listed.packs(), message -> Constants.LOG.error("{}", message));
    }

    /** Returns an immutable map of valid sets and sends one diagnostic per rejected file. */
    public static Map<Identifier, FossilSet> decodeAll(Map<Identifier, JsonElement> files,
                                                      Consumer<String> errorLog) {
        return decodeAll(files, Map.of(), errorLog);
    }

    private static Map<Identifier, FossilSet> decodeAll(
            Map<Identifier, JsonElement> files, Map<Identifier, String> packs,
            Consumer<String> errorLog) {
        Map<Identifier, FossilSet> loaded = new HashMap<>();
        files.forEach((id, json) -> {
            DataResult<FossilSet> result = FossilSet.CODEC.parse(JsonOps.INSTANCE, json);
            if (result.isSuccess()) {
                FossilSet set = result.getOrThrow();
                List<String> errors = FossilSet.ruleBreaks(set);
                if (errors.isEmpty()) {
                    loaded.put(id, set);
                } else {
                    errorLog.accept("Fossil set " + PackNames.describe(id, packs)
                            + " left out: " + String.join("; ", errors));
                }
            } else {
                errorLog.accept("Fossil set " + PackNames.describe(id, packs) + " left out: "
                        + result.error().orElseThrow().message());
            }
        });
        return Map.copyOf(loaded);
    }

    /** Returns the sets of the last load, empty before the first load. */
    public static Map<Identifier, FossilSet> sets() {
        return sets;
    }

    /**
     * Publishes the join when the species listener applies, after the fossil sets on both loaders.
     */
    static void rebuildTable() {
        if (!NublarConfig.COMMON_SPEC.isLoaded()) {
            FossilTable.publish(FossilTable.EMPTY);
            return;
        }
        FossilTable.publish(FossilTable.build(SpeciesRegistry.records().values(), sets,
                SpeciesRegistry.periodBands(), NublarConfig::periodRarity,
                message -> Constants.LOG.warn("{}", message)));
    }
}
