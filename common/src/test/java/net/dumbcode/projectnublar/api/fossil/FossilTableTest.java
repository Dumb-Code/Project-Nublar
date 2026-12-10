package net.dumbcode.projectnublar.api.fossil;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class FossilTableTest {
    static final Map<String, Band> BANDS = Map.of("carboniferous", new Band(-20, 8),
            "jurassic", new Band(9, 36), "cretaceous", new Band(37, 75));
    private static final Map<String, Double> RARITIES =
            Map.of("carboniferous", 0.5, "jurassic", 2.8, "cretaceous", 2.95);
    private final Map<Identifier, FossilSet> sets = new HashMap<>();
    private FossilTable table;

    @BeforeEach
    void load() throws IOException {
        List<SpeciesData> records = new ArrayList<>();
        for (Identifier id : SpeciesPieces.species()) {
            records.add(decode(ShippedFossilSetsTest.file("species", id)));
            sets.put(id, ShippedFossilSetsTest.set(id));
        }
        table = FossilTable.build(records, sets, BANDS, RARITIES::get, message -> fail(message));
    }

    private static SpeciesData decode(JsonObject json) {
        return SpeciesData.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
    }

    private static List<String> names(List<FossilTable.Entry> entries) {
        return entries.stream().map(entry -> entry.species().getPath()).toList();
    }

    @Test
    void sixSpeciesSortedById() {
        assertEquals(List.of("brachiosaurus", "dilophosaurus", "gallimimus", "triceratops",
                "tyrannosaurus_rex", "velociraptor"), names(table.species()));
    }

    @Test
    void badlandsColumn() {
        for (int y : List.of(-20, 30)) {
            assertEquals(List.of("dilophosaurus"), names(table.validAt(y, BiomeGroup.BADLANDS)));
        }
        for (int y = 31; y <= 34; y++) {
            assertEquals(List.of(), table.validAt(y, BiomeGroup.BADLANDS));
        }
        assertEquals(List.of("brachiosaurus"), names(table.validAt(35, BiomeGroup.BADLANDS)));
        assertEquals(List.of("brachiosaurus", "tyrannosaurus_rex"),
                names(table.validAt(40, BiomeGroup.BADLANDS)));
        assertEquals(List.of(), table.validAt(76, BiomeGroup.BADLANDS));
    }

    @Test
    void taigaHoldsOnlyItsTwoSpecies() {
        assertEquals(List.of("triceratops", "tyrannosaurus_rex"),
                names(table.validAt(60, BiomeGroup.TAIGA)));
    }

    @Test
    void anUnlistedGroupGivesNothing() {
        assertEquals(List.of(), table.validAt(10, BiomeGroup.SWAMP));
    }

    @Test
    void aSpeciesWithoutASetIsLeftOutWithOneLogLine() throws IOException {
        Identifier id = Constants.modLoc("triceratops");
        JsonObject json = ShippedFossilSetsTest.file("species", id);
        json.getAsJsonObject("fossil").remove("fossil_set");
        List<String> log = new ArrayList<>();
        FossilTable result = FossilTable.build(List.of(decode(json)), sets, BANDS,
                RARITIES::get, log::add);
        assertEquals(List.of(), result.species());
        assertEquals(1, log.size());
        assertTrue(log.getFirst().contains(id.toString()), log.getFirst());
    }

    @Test
    void missingDepthPairUsesPeriodAndMissingAmberHasZeroWeight() throws IOException {
        JsonObject json = ShippedFossilSetsTest.file("species", Constants.modLoc("triceratops"));
        JsonObject fossil = json.getAsJsonObject("fossil");
        fossil.remove("depth_min");
        fossil.remove("depth_max");
        fossil.remove("amber_weight");
        fossil.getAsJsonObject("biomes").addProperty("taiga", 0);
        FossilTable result = FossilTable.build(List.of(decode(json)), sets, BANDS, RARITIES::get,
                message -> fail(message));
        FossilTable.Entry entry = result.species().getFirst();
        assertEquals(BANDS.get("cretaceous"), entry.depth());
        assertEquals(0, entry.amberWeight(), 1e-9);
        assertEquals(2.95, entry.periodRarity(), 1e-9);
        assertEquals(List.of(), result.validAt(60, BiomeGroup.TAIGA));
    }

    @Test
    void depthBands() {
        assertEquals(DepthBand.CARBONIFEROUS, table.depthBandAt(-20));
        assertEquals(DepthBand.CARBONIFEROUS, table.depthBandAt(8));
        assertEquals(DepthBand.JURASSIC, table.depthBandAt(9));
        assertEquals(DepthBand.JURASSIC, table.depthBandAt(36));
        assertEquals(DepthBand.CRETACEOUS, table.depthBandAt(37));
        assertEquals(DepthBand.CRETACEOUS, table.depthBandAt(75));
        assertNull(table.depthBandAt(76));
    }

    /** D543: every species that lists forest, taiga or swamp has twice its F1.1 share there. */
    @Test
    void forestTaigaAndSwampSharesAreDoubled() throws IOException {
        Map<String, Map<String, Integer>> doubled = Map.of(
                "brachiosaurus", Map.of("forest", 60, "swamp", 30),
                "triceratops", Map.of("forest", 60, "taiga", 60),
                "tyrannosaurus_rex", Map.of("forest", 60, "taiga", 60),
                "velociraptor", Map.of("swamp", 30));
        for (Identifier id : SpeciesPieces.species()) {
            JsonObject biomes = ShippedFossilSetsTest.file("species", id)
                    .getAsJsonObject("fossil").getAsJsonObject("biomes");
            Map<String, Integer> shares = new HashMap<>();
            for (String group : List.of("forest", "taiga", "swamp")) {
                if (biomes.has(group)) {
                    shares.put(group, biomes.get(group).getAsInt());
                }
            }
            assertEquals(doubled.getOrDefault(id.getPath(), Map.of()), shares, id.toString());
        }
    }

    @Test
    void maxPeriodRarityIs2Point95() {
        assertEquals(2.95, table.maxPeriodRarity(), 1e-9);
    }
}
