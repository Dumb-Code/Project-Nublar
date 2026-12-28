package net.dumbcode.projectnublar.api.dinosaur;

import java.util.List;
import java.util.Map;

/**
 * What the animals of a species eat: one diet file.
 *
 * @param dietType the id of the file
 * @param foodMap the hunger points of each food item, by the description id of the item
 * @param foodBlocks the plants that the animals eat where they stand, the first choice first; empty
 *     for a meat eater
 */
public record DinoDietData(
        String dietType,
        Map<String, Double> foodMap,
        List<PlantFood> foodBlocks
) {

}
