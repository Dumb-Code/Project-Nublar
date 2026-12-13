package net.dumbcode.projectnublar.api.gene;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * {@link GeneTable}: a load or a sync replaces the whole table, so a removed donor goes away and no
 * entry is there two times. The table that the server sent wins on a client until the client
 * leaves, and never changes the loaded one. Each test puts back the loaded animals that were there
 * before, and leaves no synced table.
 */
class GeneTableTest {
    private static final double TOLERANCE = 1e-9;
    private static final Genes.Gene JUMP =
            new Genes.Gene("jump", GeneGroup.BREEDING_SURVIVAL, GeneKind.NUMBER);
    private static final Genes.Gene SPEED =
            new Genes.Gene("speed", GeneGroup.CORE, GeneKind.NUMBER);

    private Map<EntityType<?>, GeneData> loadedBefore = Map.of();

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @BeforeEach
    void keepTheLoadedAnimals() {
        this.loadedBefore = GeneTable.loaded().animals();
    }

    @AfterEach
    void putTheLoadedAnimalsBack() {
        GeneTable.publishLoaded(this.loadedBefore);
        GeneTable.clearSynced();
    }

    private static GeneData genes(Genes.Gene gene, double value) {
        return new GeneData(Map.of(gene, value), Map.of());
    }

    @Test
    void theDonorsOfAGeneAreTheAnimalsThatHaveIt() {
        GeneTable.publishLoaded(
                Map.of(
                        EntityTypes.HORSE,
                        new GeneData(Map.of(JUMP, 1.3, SPEED, 1.5), Map.of()),
                        EntityTypes.RABBIT,
                        genes(JUMP, 1.5),
                        EntityTypes.COW,
                        new GeneData(Map.of(), Map.of())));

        GeneTable table = GeneTable.current();

        assertEquals(Set.of(EntityTypes.HORSE, EntityTypes.RABBIT), Set.copyOf(table.donors(JUMP)));
        assertEquals(List.of(EntityTypes.HORSE), table.donors(SPEED));
        assertEquals(
                List.of(),
                table.donors(new Genes.Gene("gender", GeneGroup.LOOK, GeneKind.GENDER)),
                "no animal gives it");
        assertEquals(genes(JUMP, 1.5), table.of(EntityTypes.RABBIT));
        assertNull(table.of(EntityTypes.PIG), "the load had no pig");
    }

    /** A second load with a changed value and one donor less adds nothing and keeps nothing. */
    @Test
    void aLoadReplacesTheWholeTable() {
        GeneTable.publishLoaded(
                Map.of(EntityTypes.HORSE, genes(JUMP, 1.3), EntityTypes.RABBIT, genes(JUMP, 1.5)));
        GeneTable first = GeneTable.current();

        GeneTable.publishLoaded(Map.of(EntityTypes.HORSE, genes(JUMP, 1.7)));

        assertEquals(List.of(EntityTypes.HORSE), GeneTable.current().donors(JUMP));
        assertEquals(genes(JUMP, 1.7), GeneTable.current().of(EntityTypes.HORSE));
        assertNull(GeneTable.current().of(EntityTypes.RABBIT), "the second load had no rabbit");
        assertEquals(2, first.donors(JUMP).size(), "the first table stays as it was");
        assertNotSame(first, GeneTable.current(), "an open screen sees the reload");
    }

    @Test
    void aSyncReplacesTheSyncBeforeItAndNeverTheLoadedTable() {
        Map<EntityType<?>, GeneData> loaded = Map.of(EntityTypes.COW, genes(SPEED, 0.5));
        GeneTable.publishLoaded(loaded);
        GeneTable.acceptSynced(
                Map.of(EntityTypes.HORSE, genes(JUMP, 1.3), EntityTypes.RABBIT, genes(JUMP, 1.5)));
        assertEquals(2, GeneTable.current().donors(JUMP).size());
        assertEquals(List.of(), GeneTable.current().donors(SPEED), "no donor of an older world");

        GeneTable.acceptSynced(Map.of(EntityTypes.RABBIT, genes(JUMP, 1.6)));

        assertEquals(List.of(EntityTypes.RABBIT), GeneTable.current().donors(JUMP));
        assertEquals(genes(JUMP, 1.6), GeneTable.current().of(EntityTypes.RABBIT));
        assertNull(GeneTable.current().of(EntityTypes.HORSE), "the second sync had no horse");
        assertEquals(loaded, GeneTable.loaded().animals(), "a sync changes no loaded animal");
    }

    /** A server with no gene data sends an empty table, which is not the same as no sync. */
    @Test
    void anEmptySyncHidesTheLoadedTableUntilTheClientLeaves() {
        GeneTable.publishLoaded(Map.of(EntityTypes.COW, genes(SPEED, 0.5)));

        GeneTable.acceptSynced(Map.of());
        assertNull(GeneTable.current().of(EntityTypes.COW));

        GeneTable.clearSynced();
        assertSame(GeneTable.loaded(), GeneTable.current());
        assertEquals(List.of(EntityTypes.COW), GeneTable.current().donors(SPEED));
    }

    /** A payload can run after the client left its server; the next world must not read it. */
    @Test
    void aLoadRemovesASyncThatCameTooLate() {
        GeneTable.clearSynced();
        GeneTable.acceptSynced(Map.of(EntityTypes.HORSE, genes(JUMP, 1.3)));

        GeneTable.publishLoaded(Map.of(EntityTypes.COW, genes(SPEED, 0.5)));

        assertSame(GeneTable.loaded(), GeneTable.current());
        assertEquals(List.of(EntityTypes.COW), GeneTable.current().donors(SPEED));
        assertEquals(List.of(), GeneTable.current().donors(JUMP));
    }

    /** The table keeps no link to the maps and lists that it was made from. */
    @Test
    void aTableDoesNotChange() {
        List<Integer> colours = new ArrayList<>(List.of(0x112DEC));
        Map<String, List<Integer>> coats = new HashMap<>(Map.of("blue", colours));
        Map<Genes.Gene, Double> genes = new HashMap<>(Map.of(JUMP, 1.3));
        Map<EntityType<?>, GeneData> animals = new HashMap<>();
        animals.put(EntityTypes.PARROT, new GeneData(genes, coats));
        GeneTable.publishLoaded(animals);

        colours.add(0);
        coats.clear();
        genes.clear();
        animals.clear();

        GeneTable table = GeneTable.current();
        GeneData parrot = new GeneData(Map.of(JUMP, 1.3), Map.of("blue", List.of(0x112DEC)));
        assertEquals(Map.of(EntityTypes.PARROT, parrot), table.animals());
        assertThrows(UnsupportedOperationException.class, () -> table.animals().clear());
        assertThrows(UnsupportedOperationException.class, () -> table.donors(JUMP).clear());
        assertThrows(UnsupportedOperationException.class, () -> parrot.genes().clear());
        assertThrows(UnsupportedOperationException.class, () -> parrot.colors().clear());
    }

    /** The colour of a horse's swatch is the first colour of its first coat. */
    @Test
    void theCoatsKeepTheirOrder() {
        List<String> names = new ArrayList<>();
        Map<String, List<Integer>> coats = new LinkedHashMap<>();
        for (int i = 20; i > 0; i--) {
            names.add("coat_" + i);
            coats.put("coat_" + i, List.of(i));
        }

        GeneData horse = new GeneData(Map.of(), coats);

        assertEquals(names, List.copyOf(horse.colors().keySet()));
    }

    /** The size of a dinosaur on a client, its tooltip and the Edit tab read the synced table. */
    @Test
    void aGenomeTakesItsInheritedGenesFromTheCurrentTable() {
        DinoData genome = new DinoData();
        genome.addEntity(new DinoData.EntityInfo(EntityTypes.RABBIT, null), 25);
        genome.addEntity(new DinoData.EntityInfo(EntityTypes.PIG, null), 10);
        // What an empty slider of the Edit tab adds.
        genome.addEntity(new DinoData.EntityInfo(null, null), 5);
        GeneTable.publishLoaded(Map.of());
        assertEquals(0, genome.getGeneValue(JUMP), TOLERANCE);

        GeneTable.acceptSynced(
                Map.of(EntityTypes.RABBIT, genes(JUMP, 30), EntityTypes.PIG, genes(SPEED, 50)));

        // A donor gives its value times its share of the most share, 50 % by default.
        assertEquals(30 * 25 / 50.0, genome.getGeneValue(JUMP), TOLERANCE);
        assertEquals(50 * 10 / 50.0, genome.getGeneValue(SPEED), TOLERANCE);
    }
}
