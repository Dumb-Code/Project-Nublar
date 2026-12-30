package net.dumbcode.projectnublar.api.fossil;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import net.dumbcode.projectnublar.Constants;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

class ShippedFossilSetsTest {
    static JsonObject file(String folder, Identifier species) throws IOException {
        String path = "/data/projectnublar/" + folder + "/" + species.getPath() + ".json";
        var stream = ShippedFossilSetsTest.class.getResourceAsStream(path);
        assertNotNull(stream, path);
        try (var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }

    static FossilSet set(Identifier species) throws IOException {
        return FossilSet.CODEC.parse(JsonOps.INSTANCE, file("fossil_sets", species)).getOrThrow();
    }

    @Test
    void everyShippedSetParsesWithNoRuleBreak() throws IOException {
        for (Identifier species : SpeciesPieces.species()) {
            assertEquals(List.of(), FossilSet.ruleBreaks(set(species)), species.toString());
        }
    }

    @Test
    void everySetHoldsExactlyTheBlockPiecesOfItsSpecies() throws IOException {
        for (Identifier species : SpeciesPieces.species()) {
            assertEquals(SpeciesPieces.of(species).stream().map(FossilPiece::getSerializedName)
                            .collect(Collectors.toSet()),
                    set(species).pieces().stream().map(FossilSet.Entry::piece)
                            .collect(Collectors.toSet()), species.toString());
        }
    }

    @Test
    void totalWeights() throws IOException {
        var totals = Map.of("tyrannosaurus_rex", 345, "velociraptor", 260, "gallimimus", 260,
                "dilophosaurus", 260, "triceratops", 220, "brachiosaurus", 220,
                "parasaurolophus", 220);
        for (var total : totals.entrySet()) {
            assertEquals(total.getValue(), set(Constants.modLoc(total.getKey())).totalWeight());
        }
    }

    @Test
    void everyPelvisIs35And1() throws IOException {
        for (Identifier species : SpeciesPieces.species()) {
            String name = species.getPath().equals("tyrannosaurus_rex")
                    ? "tyrannosaurus_pelvis" : "pelvis";
            assertTrue(set(species).pieces().contains(new FossilSet.Entry(name, 35, 1)),
                    species.toString());
        }
    }

    @Test
    void theSixCardRowsAreInTheTyrannosaurusSet() throws IOException {
        var rows = List.of(new FossilSet.Entry("tyrannosaurus_skull", 25, 1),
                new FossilSet.Entry("neck", 35, 1), new FossilSet.Entry("bipedal_arm", 40, 2),
                new FossilSet.Entry("ribcage", 35, 1), new FossilSet.Entry("tail", 45, 1),
                new FossilSet.Entry("bipedal_leg", 45, 2));
        assertTrue(set(Constants.modLoc("tyrannosaurus_rex")).pieces().containsAll(rows));
    }
}
