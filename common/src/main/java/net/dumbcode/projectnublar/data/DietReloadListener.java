package net.dumbcode.projectnublar.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import org.jetbrains.annotations.Nullable;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.DinoDietData;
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
 * species eats, with the hunger it gives.
 *
 * <p>Each load is published through one {@code volatile} write, so a reader on another thread (a
 * client thread in an integrated game) sees the whole old load or the whole new one.
 */
public class DietReloadListener extends SimpleJsonResourceReloadListener<JsonElement> {

    private static final String FOLDER_PATH = "diet";
    private static final String VALID_FOOD_ITEMS_KEY = "valid_food_items";

    /**
     * The diets of the last load, by file id; empty before the first load and on a client of a
     * dedicated server.
     */
    private static volatile Map<Identifier, DinoDietData> dietDataMap = Collections.emptyMap();

    /** Creates the listener of the {@code diet} folder. */
    public DietReloadListener() {
        super(ExtraCodecs.JSON, FileToIdConverter.json(FOLDER_PATH));
    }

    @Override
    protected void apply(
            Map<Identifier, JsonElement> elements,
            ResourceManager resourceManager,
            ProfilerFiller profilerFiller) {
        Constants.LOG.info("Apply Diet Assignment Data(processing {} file)...", elements.size());
        Map<Identifier, DinoDietData> newMap = new HashMap<>();
        for (Map.Entry<Identifier, JsonElement> entry : elements.entrySet()) {
            Identifier fileId = entry.getKey();
            JsonElement element = entry.getValue();
            try {
                if (!element.isJsonObject()) {
                    Constants.LOG.error("Skipping Diet Assignment File {}: Root Element is not a JSON object", fileId);
                    continue;
                }
                newMap.put(fileId, parseDietData(fileId, element.getAsJsonObject()));
                Constants.LOG.debug("Loaded diet {}", fileId);
            } catch (Exception e) {
                Constants.LOG.error("Failed to parse diet type file: {} - Error: {}", fileId, e.getMessage());
            }
        }
        dietDataMap = newMap;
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
     * @throws JsonSyntaxException if the file has no {@code valid_food_items} object, or a food
     *                             value is not a finite number (JSON null, a string,
     *                             {@code 1e400}); {@link #apply} then skips the file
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
        return new DinoDietData(fileId.toString(), Map.copyOf(foodMap));
    }
}
