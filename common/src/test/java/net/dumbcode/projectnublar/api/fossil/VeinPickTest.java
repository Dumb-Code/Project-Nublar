package net.dumbcode.projectnublar.api.fossil;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import com.mojang.serialization.JsonOps;
import it.unimi.dsi.fastutil.objects.Object2IntArrayMap;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class VeinPickTest {
    private static final int TRIES = 100_000;
    private static final double JURASSIC = 2.8;
    private static final double CRETACEOUS = 2.95;
    private static final List<String> JURASSIC_SPECIES = List.of("brachiosaurus", "dilophosaurus");
    private static final List<String> CRETACEOUS_SPECIES =
            List.of(
                    "gallimimus",
                    "parasaurolophus",
                    "triceratops",
                    "tyrannosaurus_rex",
                    "velociraptor");
    private static List<SpeciesData> records;
    private static Map<Identifier, FossilSet> sets;
    private static FossilTable shipped;

    @BeforeAll
    static void loadTable() throws IOException {
        var loadedRecords = new ArrayList<SpeciesData>();
        var loadedSets = new HashMap<Identifier, FossilSet>();
        for (Identifier id : SpeciesPieces.species()) {
            loadedRecords.add(
                    SpeciesData.CODEC
                            .parse(JsonOps.INSTANCE, ShippedFossilSetsTest.file("species", id))
                            .getOrThrow());
            loadedSets.put(id, ShippedFossilSetsTest.set(id));
        }
        records = List.copyOf(loadedRecords);
        sets = Map.copyOf(loadedSets);
        shipped = build(JURASSIC);
    }

    private static FossilTable build(double jurassicRarity) {
        var rarities =
                Map.of("carboniferous", 0.5, "jurassic", jurassicRarity, "cretaceous", CRETACEOUS);
        return FossilTable.build(
                records, sets, FossilTableTest.BANDS, rarities::get, message -> fail(message));
    }

    /** Rolls many tries with a fixed seed; checks each species and height on the way. */
    private static Map<Identifier, Integer> counts(FossilTable table, BiomeGroup group) {
        RandomSource random = RandomSource.create(20_261_210L);
        var counts = new HashMap<Identifier, Integer>();
        for (int i = 0; i < TRIES; i++) {
            VeinPick pick = VeinPick.roll(table, group, random);
            assertNotNull(pick);
            FossilTable.Entry species = pick.species();
            assertTrue(
                    species.biomePercent().getOrDefault(group, 0) > 0,
                    species.species() + " does not list " + group);
            Band depth = species.depth();
            assertTrue(
                    pick.y() >= depth.minY() && pick.y() <= depth.maxY(),
                    species.species() + " at y " + pick.y() + " is outside " + depth);
            counts.merge(species.species(), 1, Integer::sum);
        }
        return counts;
    }

    private static double share(Map<Identifier, Integer> counts, String species) {
        return counts.getOrDefault(Constants.modLoc(species), 0) / (double) TRIES;
    }

    private static double share(Map<Identifier, Integer> counts, List<String> species) {
        double total = 0;
        for (String name : species) {
            total += share(counts, name);
        }
        return total;
    }

    @Test
    void theSpeciesGetAbout24And10Percent() {
        var counts = counts(shipped, BiomeGroup.DESERT);
        for (String species : JURASSIC_SPECIES) {
            assertEquals(0.24, share(counts, species), 0.01, species);
        }
        for (String species : CRETACEOUS_SPECIES) {
            assertEquals(0.10, share(counts, species), 0.01, species);
        }
    }

    @Test
    void periodSharesFollowThePeriodRarities() {
        var counts = counts(shipped, BiomeGroup.DESERT);
        // The Carboniferous has a rarity but no species, so it takes no share.
        double jurassic = JURASSIC / (JURASSIC + CRETACEOUS);
        assertEquals(jurassic, share(counts, JURASSIC_SPECIES), 0.005);
        assertEquals(1 - jurassic, share(counts, CRETACEOUS_SPECIES), 0.005);
    }

    @Test
    void theSpeciesOfOnePeriodShareEqually() {
        var counts = counts(shipped, BiomeGroup.DESERT);
        double jurassic = share(counts, JURASSIC_SPECIES);
        for (String species : JURASSIC_SPECIES) {
            assertEquals(jurassic / 2, share(counts, species), 0.005, species);
        }
        double cretaceous = share(counts, CRETACEOUS_SPECIES);
        for (String species : CRETACEOUS_SPECIES) {
            assertEquals(cretaceous / 5, share(counts, species), 0.005, species);
        }
    }

    @Test
    void oneMoreSpeciesChangesTheSharesWithNoCodeChange() {
        var species = new ArrayList<>(shipped.species());
        FossilTable.Entry brachiosaurus = species.getFirst();
        species.add(
                new FossilTable.Entry(
                        Constants.modLoc("test_sauropod"),
                        "jurassic",
                        new Band(0, 10),
                        JURASSIC,
                        new Object2IntArrayMap<>(Map.of(BiomeGroup.DESERT, 50)),
                        brachiosaurus.set(),
                        0));
        var table = new FossilTable(species, shipped.bands(), shipped.maxPeriodRarity());
        var counts = counts(table, BiomeGroup.DESERT);
        double jurassic = JURASSIC / (JURASSIC + CRETACEOUS);
        for (String name : List.of("brachiosaurus", "dilophosaurus", "test_sauropod")) {
            assertEquals(jurassic / 3, share(counts, name), 0.005, name);
        }
        for (String name : CRETACEOUS_SPECIES) {
            assertEquals((1 - jurassic) / 5, share(counts, name), 0.005, name);
        }
    }

    @Test
    void onlyPeriodsWithASpeciesInTheGroupTakeTries() {
        var counts = counts(shipped, BiomeGroup.TAIGA);
        assertEquals(
                Set.of(
                        Constants.modLoc("parasaurolophus"),
                        Constants.modLoc("triceratops"),
                        Constants.modLoc("tyrannosaurus_rex")),
                counts.keySet());
        assertEquals(1 / 3.0, share(counts, "triceratops"), 0.01);
    }

    @Test
    void aPeriodWithZeroRarityTakesNoTries() {
        var counts = counts(build(0), BiomeGroup.DESERT);
        assertEquals(0, share(counts, JURASSIC_SPECIES), 0);
        for (String species : CRETACEOUS_SPECIES) {
            assertEquals(0.2, share(counts, species), 0.01, species);
        }
    }

    @Test
    void noListedSpeciesGivesNoPick() {
        RandomSource random = RandomSource.create(1);
        assertNull(VeinPick.roll(FossilTable.EMPTY, BiomeGroup.DESERT, random));
        FossilTable.Entry brachiosaurus = shipped.species().getFirst();
        var noTaiga = new FossilTable(List.of(brachiosaurus), Map.of(), JURASSIC);
        assertNull(VeinPick.roll(noTaiga, BiomeGroup.TAIGA, random));
        var zeroRarity =
                new FossilTable(
                        List.of(
                                new FossilTable.Entry(
                                        brachiosaurus.species(),
                                        brachiosaurus.period(),
                                        brachiosaurus.depth(),
                                        0,
                                        brachiosaurus.biomePercent(),
                                        brachiosaurus.set(),
                                        0)),
                        Map.of(),
                        0);
        assertNull(VeinPick.roll(zeroRarity, BiomeGroup.DESERT, random));
    }
}
