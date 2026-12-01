package net.dumbcode.projectnublar.api.fossil;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import com.mojang.serialization.JsonOps;
import it.unimi.dsi.fastutil.objects.Object2IntArrayMap;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class SpeciesSelectorTest {
    private static FossilTable shipped;

    @BeforeAll
    static void loadTable() throws IOException {
        var records = new ArrayList<SpeciesData>();
        var sets = new HashMap<Identifier, FossilSet>();
        for (Identifier id : SpeciesPieces.species()) {
            records.add(SpeciesData.CODEC.parse(JsonOps.INSTANCE,
                    ShippedFossilSetsTest.file("species", id)).getOrThrow());
            sets.put(id, ShippedFossilSetsTest.set(id));
        }
        var rarities = Map.of("carboniferous", 0.5, "jurassic", 2.8, "cretaceous", 2.95);
        shipped = FossilTable.build(records, sets, FossilTableTest.BANDS, rarities::get,
                message -> fail(message));
    }

    @Test
    void theSameSeedAndCellGiveTheSameSpecies() {
        var valid = shipped.validAt(56, BiomeGroup.TAIGA);
        for (long seed = 0; seed < 100; seed++) {
            int index = Math.floorMod(SpeciesSelector.cellSeed(seed, -1, 7, -2), valid.size());
            var expected = valid.get(index);
            assertSame(expected, SpeciesSelector.pick(seed, new BlockPos(-8, 56, -16),
                    BiomeGroup.TAIGA, shipped));
            assertSame(expected, SpeciesSelector.pick(seed, new BlockPos(-1, 63, -9),
                    BiomeGroup.TAIGA, shipped));
        }
    }

    @Test
    void thePickIsNeverInvalid() {
        RandomSource random = RandomSource.create(6);
        for (int i = 0; i < 10_000; i++) {
            int y = -30 + i % 111;
            var origin = new BlockPos(random.nextInt(), y, random.nextInt());
            for (BiomeGroup group : BiomeGroup.values()) {
                var valid = shipped.validAt(y, group);
                var pick = SpeciesSelector.pick(6, origin, group, shipped);
                if (valid.isEmpty()) {
                    assertNull(pick);
                } else {
                    assertTrue(valid.contains(pick));
                }
            }
        }
    }

    @Test
    void everyValidSpeciesGetsAnEqualShare() {
        var counts = new HashMap<Identifier, Integer>();
        for (int cell = -4_500; cell < 4_500; cell++) {
            var entry = SpeciesSelector.pick(6, new BlockPos(cell * 8, 60, 0),
                    BiomeGroup.TAIGA, shipped);
            counts.merge(entry.species(), 1, Integer::sum);
        }
        assertEquals(4_500, counts.get(Constants.modLoc("triceratops")), 300);
        assertEquals(4_500, counts.get(Constants.modLoc("tyrannosaurus_rex")), 300);
    }

    private static FossilTable twoSpecies(double firstWeight, double secondWeight) {
        return twoSpecies(firstWeight, secondWeight, 75);
    }

    private static FossilTable twoSpecies(double firstWeight, double secondWeight,
                                         int firstBiomePercent) {
        Band depth = new Band(0, 8);
        var biomes = new Object2IntArrayMap<>(Map.of(BiomeGroup.DESERT, 75));
        FossilSet set = shipped.species().getFirst().set();
        var first = new FossilTable.Entry(Constants.modLoc("brachiosaurus"), depth, 1,
                new Object2IntArrayMap<>(Map.of(BiomeGroup.DESERT, firstBiomePercent)),
                set, firstWeight);
        var second = new FossilTable.Entry(Constants.modLoc("triceratops"), depth, 1,
                biomes, set, secondWeight);
        return new FossilTable(List.of(second, first), Map.of(DepthBand.CRETACEOUS, depth), 1);
    }

    private static Map<Identifier, Integer> amberCounts(FossilTable table) {
        RandomSource random = RandomSource.create(6);
        var counts = new HashMap<Identifier, Integer>();
        for (int i = 0; i < 10_000; i++) {
            var id = SpeciesSelector.rollAmber(DepthBand.CRETACEOUS, BiomeGroup.DESERT,
                    random.nextDouble(), table);
            counts.merge(id, 1, Integer::sum);
        }
        return counts;
    }

    @Test
    void amberSkipsASpeciesWithZeroBiomePercent() {
        assertEquals(Constants.modLoc("triceratops"), SpeciesSelector.rollAmber(
                DepthBand.CRETACEOUS, BiomeGroup.DESERT, 0, twoSpecies(1, 1, 0)));
    }

    @Test
    void amberRollFollowsTheWeights() {
        var counts = amberCounts(twoSpecies(1, 3));
        assertEquals(2_500, counts.get(Constants.modLoc("brachiosaurus")), 200);
        assertEquals(7_500, counts.get(Constants.modLoc("triceratops")), 200);
    }

    @Test
    void equalAmberWeightsGiveEqualShares() {
        var counts = amberCounts(shipped);
        assertEquals(5, counts.size());
        for (String species : List.of("brachiosaurus", "gallimimus", "triceratops",
                "tyrannosaurus_rex", "velociraptor")) {
            assertEquals(2_000, counts.get(Constants.modLoc(species)), 200, species);
        }
    }

    @Test
    void amberWithNoValidSpeciesTakesTheNearestDepth() {
        assertEquals(Constants.modLoc("dilophosaurus"), SpeciesSelector.rollAmber(
                DepthBand.CARBONIFEROUS, BiomeGroup.TAIGA, 0.9, shipped));
    }

    @Test
    void zeroAmberWeightsBreakDepthTiesByLowestId() {
        assertEquals(Constants.modLoc("brachiosaurus"), SpeciesSelector.rollAmber(
                DepthBand.CRETACEOUS, BiomeGroup.DESERT, 0.99, twoSpecies(0, 0)));
    }

    @Test
    void anEmptyTableGivesNoAmberSpecies() {
        assertNull(SpeciesSelector.rollAmber(DepthBand.CRETACEOUS, BiomeGroup.DESERT,
                0, FossilTable.EMPTY));
    }
}
