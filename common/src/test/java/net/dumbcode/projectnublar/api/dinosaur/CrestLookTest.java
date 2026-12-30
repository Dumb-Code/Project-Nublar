package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.JsonOps;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import net.dumbcode.projectnublar.config.EditGates;
import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The crest of a Parasaurolophus: by its fossil biome, by a pick, and by a parent (D1238). */
class CrestLookTest {
    private static final String WALKERI = "walkeri";
    private static final String TUBICEN = "tubicen";
    private static final String CYRTOCRISTATUS = "cyrtocristatus";
    private static final UUID ANIMAL = new UUID(0, 0);

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    /** The table of the lead (D1238). */
    @Test
    void eachBiomeGroupGivesItsCrest() {
        Map<BiomeGroup, String> expected =
                Map.of(
                        BiomeGroup.FOREST, WALKERI,
                        BiomeGroup.TAIGA, WALKERI,
                        BiomeGroup.HILLS, WALKERI,
                        BiomeGroup.RIVER, WALKERI,
                        BiomeGroup.CAVES, WALKERI,
                        BiomeGroup.DESERT, TUBICEN,
                        BiomeGroup.BADLANDS, TUBICEN,
                        BiomeGroup.PLAINS, CYRTOCRISTATUS,
                        BiomeGroup.SWAMP, CYRTOCRISTATUS);
        for (BiomeGroup group : BiomeGroup.values()) {
            assertEquals(expected.get(group), CrestLook.ofBiomes(Map.of(group, 1.0)), "" + group);
        }
    }

    @Test
    void theLargestGroupDecidesAndATieGivesTheWalkeriCrest() {
        assertEquals(
                CYRTOCRISTATUS,
                CrestLook.ofBiomes(Map.of(BiomeGroup.SWAMP, 0.6, BiomeGroup.DESERT, 0.4)));
        assertEquals(
                WALKERI, CrestLook.ofBiomes(Map.of(BiomeGroup.SWAMP, 0.5, BiomeGroup.DESERT, 0.5)));
        assertEquals(WALKERI, CrestLook.ofBiomes(Map.of()));
    }

    @Test
    void aPickLiesOverTheCrestThatTheAnimalWasGiven() {
        DinoData given = new DinoData().withCrest(TUBICEN);
        assertEquals(TUBICEN, CrestLook.shape(given, ANIMAL));
        DinoData picked = given.withLookChoices(pick(CYRTOCRISTATUS));
        assertEquals(CYRTOCRISTATUS, CrestLook.shape(picked, ANIMAL));
        assertEquals(
                TUBICEN,
                CrestLook.shape(given.withLookChoices(pick("horn1")), ANIMAL),
                "an id that is no crest");
    }

    @Test
    void animalsWithNoCrestInTheirGenomeShowAllThree() {
        Set<String> shapes = new HashSet<>();
        for (int i = 0; i < 100; i++) {
            shapes.add(
                    CrestLook.shape(new DinoData(), UUID.nameUUIDFromBytes(new byte[] {(byte) i})));
        }
        assertEquals(Set.copyOf(CrestLook.SHAPES), shapes);
    }

    @Test
    void theCrestIsSavedWithTheGenome() {
        DinoData genome = new DinoData().withCrest(TUBICEN);
        var saved = DinoData.CODEC.encodeStart(JsonOps.INSTANCE, genome).getOrThrow();
        DinoData loaded = DinoData.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow();
        assertEquals(Optional.of(TUBICEN), loaded.crest());
    }

    @Test
    void aYoungHasTheCrestOfOneOfItsParents() {
        SpeciesData species = SpeciesDataCodecTest.shipped("parasaurolophus");
        // The pick of the mother is the crest that she shows.
        DinoData mother = new DinoData().withLookChoices(pick(CYRTOCRISTATUS));
        mother = mother.withCrest(CrestLook.shape(mother, ANIMAL));
        DinoData father = new DinoData().withCrest(TUBICEN);
        Set<String> shapes = new HashSet<>();
        for (int seed = 0; seed < 40; seed++) {
            DinoData young =
                    CloneRoll.bredYoung(
                            mother, father, species, ANIMAL, RandomSource.create(seed * 7_919L));
            shapes.add(CrestLook.shape(young, ANIMAL));
            assertEquals(Optional.empty(), young.lookChoices().hornSet(), "a pick of the player");
        }
        assertEquals(Set.of(CYRTOCRISTATUS, TUBICEN), shapes);
    }

    @Test
    void theCrestListOpensAtFullDna() {
        BaseSpecies species = crested();
        assertTrue(species.hasCrests());
        assertEquals(CrestLook.SHAPES, EditRules.lookEntries(LookChoice.HORN_SET, species));
        EditGates gates = EditGates.DEFAULTS;
        assertFalse(EditRules.isOpen(LookChoice.HORN_SET, 99, species, gates));
        assertTrue(EditRules.isOpen(LookChoice.HORN_SET, 100, species, gates));
        assertFalse(EditRules.isOpen(LookChoice.HORN_COLOUR, 100, species, gates));
        assertFalse(EditRules.isOpen(LookChoice.YELLOW_TIPS, 100, species, gates));
    }

    /** Each set has a layer for each crest, in the last place under the closed eyes. */
    @Test
    void everySkinSetHasTheThreeCrestLayers() {
        BaseSpecies species = crested();
        for (String set : List.of("", "jp3", "jw", "tlw")) {
            for (Gender sex : Gender.values()) {
                List<String> crests =
                        species.detailNames(set, sex).stream().filter(CrestLook::isRow).toList();
                for (String shape : CrestLook.SHAPES) {
                    assertEquals(
                            1,
                            crests.stream().filter(row -> CrestLook.isRowOf(row, shape)).count(),
                            set + " " + sex + ": " + shape);
                }
                assertEquals(3, crests.size(), set + " " + sex);
            }
        }
    }

    private static BaseSpecies crested() {
        return BaseSpecies.ofLook(
                Constants.modLoc("parasaurolophus"),
                false,
                SpeciesDataCodecTest.shipped("parasaurolophus"));
    }

    private static LookChoices pick(String shape) {
        return new LookChoices(Phenotype.NONE, Optional.of(shape), Optional.empty(), List.of());
    }
}
