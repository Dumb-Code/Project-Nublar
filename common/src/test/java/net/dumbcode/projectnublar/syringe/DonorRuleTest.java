package net.dumbcode.projectnublar.syringe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.gene.GeneData;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The loaded or synced gene rows decide which animal a syringe can sample. */
class DonorRuleTest {
    private static final Set<String> SILVERFISH_GENES =
            Set.of("projectnublar:size", "projectnublar:speed");
    private static final double TOLERANCE = 1.0E-9;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void aTypeWithARowIsADonorAndATypeWithoutOneIsNot() {
        var before = GeneTable.loaded().animals();
        var row = new GeneData(Map.of(), Map.of());
        try {
            GeneTable.publishLoaded(Map.of(EntityTypes.COW, row));
            assertTrue(DonorRule.isDonor(EntityTypes.COW));
            assertFalse(DonorRule.isDonor(EntityTypes.ALLAY));

            GeneTable.acceptSynced(Map.of(EntityTypes.ALLAY, row));
            assertTrue(DonorRule.isDonor(EntityTypes.ALLAY));
            assertFalse(DonorRule.isDonor(EntityTypes.COW));
        } finally {
            GeneTable.publishLoaded(before);
        }
    }

    @Test
    void aTraderLlamaGivesTheLlamaType() {
        assertSame(EntityTypes.LLAMA, DonorRule.donorType(EntityTypes.TRADER_LLAMA));
        assertSame(EntityTypes.COW, DonorRule.donorType(EntityTypes.COW));
    }

    @Test
    void theShippedGeneDataHasNoAllayFile() {
        assertNotNull(getClass().getResource("/data/minecraft/gene_data/cow.json"));
        assertNull(getClass().getResource("/data/minecraft/gene_data/allay.json"));
    }

    @Test
    void theSilverfishIsADonor() {
        assertNotNull(getClass().getResource("/data/minecraft/gene_data/silverfish.json"));
    }

    @Test
    void theSilverfishIsOnTheScaleOfTheBeesRow() throws IOException {
        var bee = shippedRow("bee").getAsJsonObject("genes");
        var silverfish = shippedRow("silverfish").getAsJsonObject("genes");
        for (String gene : SILVERFISH_GENES) {
            assertEquals(
                    bee.get(gene).getAsDouble(),
                    silverfish.get(gene).getAsDouble(),
                    TOLERANCE,
                    gene);
        }
    }

    @Test
    void theSilverfishGivesNoOtherGene() throws IOException {
        assertEquals(SILVERFISH_GENES, shippedRow("silverfish").getAsJsonObject("genes").keySet());
    }

    @Test
    void theSilverfishHasOneStoneGreyBaseColour() throws IOException {
        var colours = shippedRow("silverfish").getAsJsonObject("colors");
        assertEquals(Set.of("base"), colours.keySet());
        assertEquals(List.of(new JsonPrimitive(0x7F7F7F)), colours.getAsJsonArray("base").asList());
    }

    private static JsonObject shippedRow(String animal) throws IOException {
        String path = "/data/minecraft/gene_data/" + animal + ".json";
        var stream = DonorRuleTest.class.getResourceAsStream(path);
        assertNotNull(stream, path);
        try (var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }
}
