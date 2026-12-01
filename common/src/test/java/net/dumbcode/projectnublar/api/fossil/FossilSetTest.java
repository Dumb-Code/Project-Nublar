package net.dumbcode.projectnublar.api.fossil;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.data.FossilSetReloadListener;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

class FossilSetTest {
    private static final String FILE = """
            {"_basis":"test","pieces":[{"piece":"pack_piece","weight":35,"quantity_max":1}]}
            """;

    @Test
    void codecRoundTrip() {
        FossilSet set = FossilSet.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(FILE))
                .getOrThrow();
        assertEquals(List.of(new FossilSet.Entry("pack_piece", 35, 1)), set.pieces());
        JsonElement encoded = FossilSet.CODEC.encodeStart(JsonOps.INSTANCE, set).getOrThrow();
        assertEquals(set, FossilSet.CODEC.parse(JsonOps.INSTANCE, encoded).getOrThrow());
        assertEquals(35, set.totalWeight());
    }

    @Test
    void fabricConditionsAreAcceptedOnlyAtTheRoot() {
        assertRootCondition("fabric:load_conditions");
    }

    @Test
    void neoForgeConditionsAreAcceptedOnlyAtTheRoot() {
        assertRootCondition("neoforge:conditions");
    }

    private static void assertRootCondition(String key) {
        JsonObject json = JsonParser.parseString(FILE).getAsJsonObject();
        json.add(key, JsonParser.parseString("[]"));
        assertEquals(35, FossilSet.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow().totalWeight());
        json.getAsJsonArray("pieces").get(0).getAsJsonObject().add(key, json.remove(key));
        assertTrue(FossilSet.CODEC.parse(JsonOps.INSTANCE, json).error().orElseThrow()
                .message().contains(key));
    }

    @Test
    void aKeyTypoFails() {
        JsonObject json = JsonParser.parseString(FILE).getAsJsonObject();
        json.addProperty("peices", 1);
        assertTrue(FossilSet.CODEC.parse(JsonOps.INSTANCE, json).error().orElseThrow()
                .message().contains("peices"));
        json.remove("peices");
        json.getAsJsonArray("pieces").get(0).getAsJsonObject().addProperty("weigth", 35);
        assertTrue(FossilSet.CODEC.parse(JsonOps.INSTANCE, json).error().orElseThrow()
                .message().contains("weigth"));
    }

    @Test
    void aPieceNamedTwiceFails() {
        FossilSet.Entry neck = new FossilSet.Entry("neck", 35, 1);
        assertFalse(FossilSet.ruleBreaks(new FossilSet(List.of(neck, neck))).isEmpty());
    }

    @Test
    void aZeroTotalWeightFails() {
        FossilSet set = new FossilSet(List.of(new FossilSet.Entry("tail", 0, 1)));
        assertFalse(FossilSet.ruleBreaks(set).isEmpty());
    }

    @Test
    void aBrokenFileIsLeftOutAndNamed() {
        JsonElement good = JsonParser.parseString(FILE);
        JsonElement broken = JsonParser.parseString(FILE.replace("35", "-1")
                .replace("max\":1", "max\":0"));
        List<String> errors = new ArrayList<>();
        Identifier validId = Constants.modLoc("valid");
        Map<Identifier, FossilSet> sets = FossilSetReloadListener.decodeAll(
                Map.of(validId, good, Constants.modLoc("broken"), broken), errors::add);
        assertEquals(List.of(validId), List.copyOf(sets.keySet()));
        assertEquals(1, errors.size());
        String line = errors.getFirst();
        assertTrue(line.startsWith("Fossil set projectnublar:broken left out: "), line);
        assertTrue(line.contains("weight") && line.contains("quantity_max"), line);
    }
}
