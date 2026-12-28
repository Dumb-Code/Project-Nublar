package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.UUID;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.gene.GeneKind;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The egg UUID fixes both the success draw and the clone that follows it. */
class EggHatchTest {
    private static final UUID FIRST = new UUID(0, 1);
    private static final UUID SECOND = new UUID(0, 2);

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    private static DinoData genome() {
        DinoData egg = new DinoData();
        egg.setBaseDino(EntityTypes.PIG);
        egg.setBasePercentage(100);
        egg.setGeneValue(Genes.byName("speed"), 1.25);
        return egg;
    }

    @Test
    void aPinnedEggIdGivesItsPinnedBabyId() {
        // MD5 of fifteen zero bytes, 01 and 68 61 74 63 68 gives
        // d9e44f0e-fb79-51f3-4162-373ffbc277c0. Set version 3 and the RFC variant.
        UUID expected = UUID.fromString("d9e44f0e-fb79-31f3-8162-373ffbc277c0");
        assertEquals(expected, EggHatch.babyId(FIRST));
    }

    @Test
    void oneEggIdAlwaysGivesOneResult() {
        DinoData egg = genome();
        SpeciesData species = SpeciesDataCodecTest.full();
        UUID id = new UUID(7, 6);
        var first = EggHatch.roll(egg, species, id, EggOrigin.LAB);
        assertEquals(first, EggHatch.roll(egg, species, id, EggOrigin.LAB));
        assertEquals(EggHatch.babyId(id), first.babyId());
        RandomSource random = RandomSource.create(7 ^ 6);
        assertTrue(random.nextDouble() < species.breeding().labHatchSuccess());
        assertTrue(first.hatched());
        HatchInput input = HatchInput.of(EggHatch.babyId(id), EggOrigin.LAB);
        assertEquals(CloneRoll.roll(egg, species, input, random), first.rolled());
    }

    @Test
    void aLabEggUsesTheLabRateAndANestEggTheCardRate() {
        SpeciesData species = SpeciesDataCodecTest.full();
        assertEquals(0.75, EggHatch.rate(species, EggOrigin.LAB), 1e-9);
        assertEquals(0.06, EggHatch.rate(species, EggOrigin.NEST), 1e-9);
        assertTrue(EggHatch.roll(genome(), species, FIRST, EggOrigin.LAB).hatched());
        assertFalse(EggHatch.roll(genome(), species, FIRST, EggOrigin.NEST).hatched());
    }

    @Test
    void atRateOneEveryEggHatchesAndAtRateZeroNone() {
        for (int i = 0; i < 100; i++) {
            UUID id = new UUID(0, i);
            assertTrue(EggHatch.hatches(id, 1));
            assertFalse(EggHatch.hatches(id, 0));
        }
    }

    @Test
    void tenThousandEggIdsAreNearTheRate() {
        // Adjacent small seeds give correlated first draws. Sample reproducible UUID halves.
        RandomSource ids = RandomSource.create(725);
        int hatched = 0;
        int count = 10_000;
        for (int i = 0; i < count; i++) {
            if (EggHatch.hatches(new UUID(ids.nextLong(), ids.nextLong()), 0.75)) {
                hatched++;
            }
        }
        assertEquals(0.75, (double) hatched / count, 0.02);
    }

    @Test
    void aFailedRollReturnsTheGenomeUnrolled() {
        DinoData egg = genome();
        var result = EggHatch.roll(egg, SpeciesData.FALLBACK, FIRST, EggOrigin.LAB);
        assertFalse(result.hatched());
        assertSame(egg, result.rolled());
        assertTrue(result.rolled().variation().isEmpty());
    }

    @Test
    void aSureRollKeepsEveryLaterDraw() {
        SpeciesData species = SpeciesDataCodecTest.full();
        int compared = 0;
        for (int i = 0; compared < 200; i++) {
            UUID id = fixedId(i);
            if (!EggHatch.hatches(id, 0.75)) {
                continue;
            }
            var rolled = EggHatch.roll(genome(), species, id, EggOrigin.LAB, false);
            assertTrue(rolled.hatched());
            assertFalse(rolled.rolled().variation().isEmpty());
            assertEquals(rolled, EggHatch.roll(genome(), species, id, EggOrigin.LAB, true));
            compared++;
        }
    }

    @Test
    void aSureRollHatchesAnIdThatFails() {
        SpeciesData species = SpeciesDataCodecTest.full();
        int n = 0;
        while (EggHatch.hatches(fixedId(n), 0.75)) {
            n++;
        }
        UUID id = fixedId(n);
        assertFalse(EggHatch.roll(genome(), species, id, EggOrigin.LAB, false).hatched());
        var sure = EggHatch.roll(genome(), species, id, EggOrigin.LAB, true);
        assertTrue(sure.hatched());
        assertEquals(EggHatch.babyId(id), sure.babyId());
        assertFalse(sure.rolled().variation().isEmpty());
    }

    /** Hashed, because ids that follow each other give first draws that are close together. */
    private static UUID fixedId(int n) {
        return UUID.nameUUIDFromBytes(("egg-" + n).getBytes(StandardCharsets.US_ASCII));
    }

    @Test
    void twoEggIdsOfOneGenomeRollEveryStatWithinEightPercentAndEqualGenes() {
        DinoData egg = genome();
        SpeciesData species = SpeciesDataCodecTest.full();
        var first = EggHatch.roll(egg, species, FIRST, EggOrigin.LAB);
        var second = EggHatch.roll(egg, species, SECOND, EggOrigin.LAB);
        assertTrue(first.hatched());
        assertTrue(second.hatched());
        assertTrue(egg.variation().isEmpty());
        assertEquals(egg.getAdvancedGenes(), first.rolled().getAdvancedGenes());
        assertEquals(egg.getAdvancedGenes(), second.rolled().getAdvancedGenes());
        var left = first.rolled().variation().statFactors();
        var right = second.rolled().variation().statFactors();
        assertFalse(left.isEmpty());
        for (Genes.Gene gene : GeneInit.getList()) {
            if (gene.kind() == GeneKind.NUMBER && !gene.equals(Genes.byName("size"))) {
                assertEquals(1.0, left.get(gene), 0.08, gene.name());
                assertEquals(1.0, right.get(gene), 0.08, gene.name());
                assertNotEquals(left.get(gene), right.get(gene), gene.name());
            }
        }
    }
}
