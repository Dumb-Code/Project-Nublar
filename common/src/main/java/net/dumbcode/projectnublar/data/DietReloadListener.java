package net.dumbcode.projectnublar.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import com.mojang.serialization.JsonOps;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.jetbrains.annotations.Nullable;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.DinoDietData;
import net.dumbcode.projectnublar.api.dinosaur.PlantFood;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;

/**
 * Loads the diet files, {@code data/<namespace>/diet/<name>.json}, on every data pack load and
 * reload. A diet's id is its file id ({@code projectnublar:velociraptor} for
 * {@code data/projectnublar/diet/velociraptor.json}); a species file names it in
 * {@code diet.diet}. A file holds {@code valid_food_items}: the description id of each item the
 * species eats, with the hunger it gives. An id that no registered item has is left out of the
 * diet, and {@link ReferenceReport} names it; the other items of the file stay. The file of a plant
 * eater also holds {@code food_blocks}: the plants that it eats where they stand ({@link
 * PlantFood}), its first choice first.
 *
 * <p>Each load is published through one {@code volatile} write, so a reader on another thread (a
 * client thread in an integrated game) sees the whole old load or the whole new one.
 */
public class DietReloadListener extends SimpleJsonResourceReloadListener<JsonElement> {

    private static final String FOLDER_PATH = "diet";
    private static final FileToIdConverter FILE_TO_ID = FileToIdConverter.json(FOLDER_PATH);
    private static final String VALID_FOOD_ITEMS_KEY = "valid_food_items";
    private static final String FOOD_BLOCKS_KEY = "food_blocks";

    /**
     * The diets of the last load, by file id; empty before the first load and on a client of a
     * dedicated server.
     */
    private static volatile Map<Identifier, DinoDietData> dietDataMap = Collections.emptyMap();

    /** Creates the listener of the {@code diet} folder. */
    public DietReloadListener() {
        super(ExtraCodecs.JSON, FILE_TO_ID);
    }

    @Override
    protected void apply(
            Map<Identifier, JsonElement> elements,
            ResourceManager resourceManager,
            ProfilerFiller profilerFiller) {
        // First, so that an apply that fails leaves no faults of the load before it.
        ReferenceReport.clearDietFaults();
        var listed = PackNames.list(elements, resourceManager, FILE_TO_ID);
        Constants.LOG.info("Apply Diet Assignment Data(processing {} file)...", listed.json().size());
        Set<String> itemIds = ReferenceReport.itemDescriptionIds();
        Map<Identifier, List<ReferenceReport.Fault>> faults = new HashMap<>();
        Map<Identifier, DinoDietData> newMap = new HashMap<>();
        for (Map.Entry<Identifier, JsonElement> entry : listed.json().entrySet()) {
            Identifier fileId = entry.getKey();
            JsonElement element = entry.getValue();
            try {
                if (!element.isJsonObject()) {
                    Constants.LOG.error(
                            "Skipping Diet Assignment File {}: Root Element is not a JSON object",
                            PackNames.describe(fileId, listed.packs()));
                    continue;
                }
                DinoDietData diet = parseDietData(fileId, element.getAsJsonObject());
                Set<String> unknown = unknownItems(diet, itemIds);
                newMap.put(fileId, without(unknown, diet));
                faults.put(fileId, faultsOf(fileId, unknown));
                Constants.LOG.debug("Loaded diet {}", fileId);
            } catch (Exception e) {
                Constants.LOG.error("Failed to parse diet type file: {} - Error: {}",
                        PackNames.describe(fileId, listed.packs()), e.getMessage());
            }
        }
        dietDataMap = newMap;
        ReferenceReport.storeDietFaults(faults);
        Constants.LOG.info("Finished applying Diet Assignment Data. Loaded {} valid entries",
                newMap.size());
    }

    /**
     * Returns the diet of the last load with this file id, or null when no diet file has it (a
     * species with no diet, such as the fallback's {@code projectnublar:none}; any diet on a
     * client connected to a dedicated server, which loads no server data). Takes no lock and does
     * not allocate.
     *
     * @param dietId a diet file id, the {@code diet.diet} of a species file
     * @return the diet, or null
     */
    public static @Nullable DinoDietData getDietInfoForType(Identifier dietId) {
        return dietDataMap.get(dietId);
    }

    /**
     * Reads one diet file into the diet with that file id. Package-private for
     * {@code DietReloadListenerTest}.
     *
     * @throws JsonSyntaxException if the file has no {@code valid_food_items} object, a food value
     *                             is not a finite number (JSON null, a string, {@code 1e400}), or
     *                             an entry of {@code food_blocks} is no {@link PlantFood};
     *                             {@link #apply} then skips the file
     */
    static DinoDietData parseDietData(Identifier fileId, JsonObject jsonObject) {
        JsonObject foods = GsonHelper.getAsJsonObject(jsonObject, VALID_FOOD_ITEMS_KEY);
        Map<String, Double> foodMap = HashMap.newHashMap(foods.size());
        for (Map.Entry<String, JsonElement> food : foods.entrySet()) {
            JsonElement value = food.getValue();
            boolean number = value.isJsonPrimitive() && value.getAsJsonPrimitive().isNumber();
            double hunger = number ? value.getAsDouble() : Double.NaN;
            if (!Double.isFinite(hunger)) {
                throw new JsonSyntaxException("Diet " + fileId + ": food " + food.getKey()
                        + " has no finite hunger value: " + value);
            }
            foodMap.put(food.getKey(), hunger);
        }
        return new DinoDietData(
                fileId.toString(), Map.copyOf(foodMap), parseFoodBlocks(fileId, jsonObject));
    }

    /** The plants of a diet file, or none when it names none. */
    private static List<PlantFood> parseFoodBlocks(Identifier fileId, JsonObject jsonObject) {
        JsonElement blocks = jsonObject.get(FOOD_BLOCKS_KEY);
        if (blocks == null) {
            return List.of();
        }
        return PlantFood.CODEC.listOf()
                .parse(JsonOps.INSTANCE, blocks)
                .getOrThrow(error -> new JsonSyntaxException(
                        "Diet " + fileId + ": " + FOOD_BLOCKS_KEY + ": " + error));
    }

    /** The keys of {@code diet} that are not in {@code itemIds}, sorted. */
    private static Set<String> unknownItems(DinoDietData diet, Set<String> itemIds) {
        Set<String> unknown = new TreeSet<>(diet.foodMap().keySet());
        unknown.removeAll(itemIds);
        return unknown;
    }

    private static DinoDietData without(Set<String> unknown, DinoDietData diet) {
        if (unknown.isEmpty()) {
            return diet;
        }
        Map<String, Double> known = new HashMap<>(diet.foodMap());
        known.keySet().removeAll(unknown);
        return new DinoDietData(diet.dietType(), Map.copyOf(known), diet.foodBlocks());
    }

    private static List<ReferenceReport.Fault> faultsOf(Identifier fileId, Set<String> unknown) {
        Identifier file = FILE_TO_ID.idToFile(fileId);
        return unknown.stream()
                .map(item -> new ReferenceReport.Fault(file, VALID_FOOD_ITEMS_KEY, item,
                        "must be the description id of a registered item"))
                .toList();
    }
}
