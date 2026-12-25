package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.Test;

/** {@link PigmentGenes}: which condition shows, what a young gets, and the save form. */
class PigmentGenesTest {
    private static final long SEED = 20_261_224L;
    private static final int YOUNG = 4_000;

    private static PigmentGenes dark(PigmentCondition first, PigmentCondition second) {
        return PigmentGenes.NORMAL.with(PigmentGene.DARK, first, second);
    }

    private static CompoundTag encode(PigmentGenes genes) {
        return (CompoundTag) PigmentGenes.CODEC.encodeStart(NbtOps.INSTANCE, genes).getOrThrow();
    }

    private static PigmentGenes decode(CompoundTag tag) {
        return PigmentGenes.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow();
    }

    @Test
    void oneCopyShowsNothing() {
        PigmentGenes genes = dark(PigmentCondition.ALBINO, PigmentCondition.NORMAL);
        assertEquals(PigmentCondition.NORMAL, genes.shown(PigmentGene.DARK));
        assertEquals(List.of(), genes.shown());
        PigmentGenes swapped = dark(PigmentCondition.NORMAL, PigmentCondition.ALBINO);
        assertEquals(PigmentCondition.NORMAL, swapped.shown(PigmentGene.DARK));
        assertEquals(List.of(), PigmentGenes.NORMAL.shown());
    }

    @Test
    void twoEqualCopiesShowTheCondition() {
        PigmentGenes genes = dark(PigmentCondition.ALBINO, PigmentCondition.ALBINO);
        assertEquals(PigmentCondition.ALBINO, genes.shown(PigmentGene.DARK));
        assertEquals(PigmentCondition.NORMAL, genes.shown(PigmentGene.CELLS));
        assertEquals(List.of(PigmentCondition.ALBINO), genes.shown());
        assertThrows(
                IllegalArgumentException.class,
                () -> dark(PigmentCondition.PIEBALD, PigmentCondition.PIEBALD),
                "piebald is a condition of the cells gene");
    }

    /** The rarity table: the hatch reads the chances of a condition by its tier. */
    @Test
    void eachConditionHasTheTierOfTheRarityTable() {
        Map<PigmentCondition, PigmentTier> table =
                Map.ofEntries(
                        Map.entry(PigmentCondition.MELANISTIC, PigmentTier.COMMON),
                        Map.entry(PigmentCondition.HYPOMELANISTIC, PigmentTier.COMMON),
                        Map.entry(PigmentCondition.ERYTHRISTIC, PigmentTier.COMMON),
                        Map.entry(PigmentCondition.ABUNDANT, PigmentTier.UNCOMMON),
                        Map.entry(PigmentCondition.XANTHIC, PigmentTier.UNCOMMON),
                        Map.entry(PigmentCondition.ISABELLINE, PigmentTier.UNCOMMON),
                        Map.entry(PigmentCondition.PIEBALD, PigmentTier.UNCOMMON),
                        Map.entry(PigmentCondition.ALBINO, PigmentTier.RARE),
                        Map.entry(PigmentCondition.AMELANISTIC, PigmentTier.RARE),
                        Map.entry(PigmentCondition.ANERYTHRISTIC, PigmentTier.RARE),
                        Map.entry(PigmentCondition.AXANTHIC, PigmentTier.RARE),
                        Map.entry(PigmentCondition.INO, PigmentTier.RARE),
                        Map.entry(PigmentCondition.LEUCISTIC, PigmentTier.RARE),
                        Map.entry(PigmentCondition.CYAN, PigmentTier.VERY_RARE));
        for (PigmentCondition condition : PigmentCondition.values()) {
            assertEquals(table.get(condition), condition.tier(), condition.name());
        }
        assertEquals(15, PigmentCondition.values().length, "normal and the 14 of the table");
    }

    /** Common, uncommon, rare, very rare: the rarer one shows, whichever copy it is. */
    @Test
    void twoDifferentCopiesShowTheRarerOne() {
        assertShows(PigmentCondition.ALBINO, PigmentCondition.MELANISTIC, PigmentCondition.ALBINO);
        assertShows(
                PigmentCondition.ISABELLINE,
                PigmentCondition.HYPOMELANISTIC,
                PigmentCondition.ISABELLINE);
        assertShows(PigmentCondition.INO, PigmentCondition.ISABELLINE, PigmentCondition.INO);
        assertShows(PigmentCondition.AXANTHIC, PigmentCondition.XANTHIC, PigmentCondition.AXANTHIC);
        assertShows(PigmentCondition.CYAN, PigmentCondition.AXANTHIC, PigmentCondition.CYAN);
        assertShows(
                PigmentCondition.ANERYTHRISTIC,
                PigmentCondition.ERYTHRISTIC,
                PigmentCondition.ANERYTHRISTIC);
        assertShows(
                PigmentCondition.LEUCISTIC, PigmentCondition.ABUNDANT, PigmentCondition.LEUCISTIC);
    }

    @Test
    void withEqualRarityTheFirstOfTheListShows() {
        assertShows(PigmentCondition.ALBINO, PigmentCondition.AMELANISTIC, PigmentCondition.ALBINO);
        assertShows(
                PigmentCondition.AMELANISTIC, PigmentCondition.INO, PigmentCondition.AMELANISTIC);
        assertShows(
                PigmentCondition.HYPOMELANISTIC,
                PigmentCondition.MELANISTIC,
                PigmentCondition.HYPOMELANISTIC);
        assertShows(PigmentCondition.PIEBALD, PigmentCondition.ABUNDANT, PigmentCondition.PIEBALD);
    }

    private static void assertShows(
            PigmentCondition expected, PigmentCondition one, PigmentCondition other) {
        PigmentGene gene = expected.gene();
        assertEquals(expected, PigmentGenes.NORMAL.with(gene, one, other).shown(gene));
        assertEquals(expected, PigmentGenes.NORMAL.with(gene, other, one).shown(gene));
    }

    @Test
    void aYoungGetsOneCopyOfEachGeneFromEachParent() {
        PigmentGenes mother =
                dark(PigmentCondition.ALBINO, PigmentCondition.MELANISTIC)
                        .with(
                                PigmentGene.YELLOW,
                                PigmentCondition.AXANTHIC,
                                PigmentCondition.NORMAL)
                        .with(
                                PigmentGene.RED,
                                PigmentCondition.ANERYTHRISTIC,
                                PigmentCondition.ANERYTHRISTIC)
                        .with(
                                PigmentGene.CELLS,
                                PigmentCondition.LEUCISTIC,
                                PigmentCondition.PIEBALD);
        PigmentGenes father =
                dark(PigmentCondition.INO, PigmentCondition.ISABELLINE)
                        .with(PigmentGene.YELLOW, PigmentCondition.XANTHIC, PigmentCondition.CYAN)
                        .with(
                                PigmentGene.RED,
                                PigmentCondition.ERYTHRISTIC,
                                PigmentCondition.ERYTHRISTIC)
                        .with(
                                PigmentGene.CELLS,
                                PigmentCondition.ABUNDANT,
                                PigmentCondition.ABUNDANT);
        RandomSource random = RandomSource.create(SEED);
        int albino = 0;
        int ino = 0;
        for (int i = 0; i < YOUNG; i++) {
            PigmentGenes young = PigmentGenes.ofParents(mother, father, random);
            PigmentGenes.Copies dark = young.copies(PigmentGene.DARK);
            assertIn(dark.first(), PigmentCondition.ALBINO, PigmentCondition.MELANISTIC);
            assertIn(dark.second(), PigmentCondition.INO, PigmentCondition.ISABELLINE);
            PigmentGenes.Copies yellow = young.copies(PigmentGene.YELLOW);
            assertIn(yellow.first(), PigmentCondition.AXANTHIC, PigmentCondition.NORMAL);
            assertIn(yellow.second(), PigmentCondition.XANTHIC, PigmentCondition.CYAN);
            assertEquals(
                    new PigmentGenes.Copies(
                            PigmentCondition.ANERYTHRISTIC, PigmentCondition.ERYTHRISTIC),
                    young.copies(PigmentGene.RED));
            PigmentGenes.Copies cells = young.copies(PigmentGene.CELLS);
            assertIn(cells.first(), PigmentCondition.LEUCISTIC, PigmentCondition.PIEBALD);
            assertEquals(PigmentCondition.ABUNDANT, cells.second());
            albino += dark.first() == PigmentCondition.ALBINO ? 1 : 0;
            ino += dark.second() == PigmentCondition.INO ? 1 : 0;
        }
        assertEquals(0.5, albino / (double) YOUNG, 0.03, "even odds between the mother's copies");
        assertEquals(0.5, ino / (double) YOUNG, 0.03, "even odds between the father's copies");

        assertAQuarterOfTheYoungOfTwoCarriersShows();
    }

    private static void assertAQuarterOfTheYoungOfTwoCarriersShows() {
        PigmentGenes carrier =
                dark(PigmentCondition.ALBINO, PigmentCondition.NORMAL)
                        .with(PigmentGene.YELLOW, PigmentCondition.NORMAL, PigmentCondition.CYAN)
                        .with(
                                PigmentGene.RED,
                                PigmentCondition.ERYTHRISTIC,
                                PigmentCondition.NORMAL)
                        .with(PigmentGene.CELLS, PigmentCondition.NORMAL, PigmentCondition.PIEBALD);
        assertEquals(List.of(), carrier.shown());
        RandomSource random = RandomSource.create(SEED);
        int[] showing = new int[4];
        for (int i = 0; i < YOUNG; i++) {
            PigmentGenes young = PigmentGenes.ofParents(carrier, carrier, random);
            showing[0] += young.shown(PigmentGene.DARK) == PigmentCondition.ALBINO ? 1 : 0;
            showing[1] += young.shown(PigmentGene.YELLOW) == PigmentCondition.CYAN ? 1 : 0;
            showing[2] += young.shown(PigmentGene.RED) == PigmentCondition.ERYTHRISTIC ? 1 : 0;
            showing[3] += young.shown(PigmentGene.CELLS) == PigmentCondition.PIEBALD ? 1 : 0;
        }
        for (int count : showing) {
            assertEquals(0.25, count / (double) YOUNG, 0.03, "young of two carriers that show");
        }
    }

    private static void assertIn(
            PigmentCondition actual, PigmentCondition one, PigmentCondition other) {
        assertTrue(Set.of(one, other).contains(actual), () -> actual + " is no copy of the parent");
    }

    @Test
    void conditionsOfDifferentGenesShowTogether() {
        PigmentGenes genes =
                PigmentGenes.NORMAL
                        .with(PigmentGene.CELLS, PigmentCondition.PIEBALD, PigmentCondition.PIEBALD)
                        .with(
                                PigmentGene.RED,
                                PigmentCondition.ERYTHRISTIC,
                                PigmentCondition.NORMAL)
                        .with(PigmentGene.YELLOW, PigmentCondition.CYAN, PigmentCondition.XANTHIC)
                        .with(PigmentGene.DARK, PigmentCondition.INO, PigmentCondition.INO);
        assertEquals(
                List.of(PigmentCondition.INO, PigmentCondition.CYAN, PigmentCondition.PIEBALD),
                genes.shown(),
                "in gene order, without the one copy of the red gene");
        assertEquals(PigmentCondition.NORMAL, genes.shown(PigmentGene.RED));
    }

    /** One hidden copy of two genes: neither shows, and the line of a sample names both. */
    @Test
    void aCarrierOfTwoConditionsNamesBoth() {
        PigmentGenes carrier =
                dark(PigmentCondition.NORMAL, PigmentCondition.ALBINO)
                        .with(
                                PigmentGene.CELLS,
                                PigmentCondition.LEUCISTIC,
                                PigmentCondition.NORMAL);
        assertEquals(List.of(), carrier.shown());
        assertCarries(
                carrier,
                "pigment.projectnublar.carries.albino, pigment.projectnublar.carries.leucistic");
        assertCarries(
                dark(PigmentCondition.MELANISTIC, PigmentCondition.INO),
                "pigment.projectnublar.carries.melanistic, pigment.projectnublar.carries.ino");
        assertCarries(
                dark(PigmentCondition.ALBINO, PigmentCondition.ALBINO),
                "pigment.projectnublar.carries.albino");
    }

    @Test
    void aNormalAnimalCarriesNothing() {
        assertCarries(PigmentGenes.NORMAL, "pigment.projectnublar.carries.normal");
    }

    /** A test has no mod language file, so each name reads as its translation key. */
    private static void assertCarries(PigmentGenes genes, String names) {
        TranslatableContents line =
                (TranslatableContents) PigmentGenes.carriedText(genes).getContents();
        assertEquals("pigment.projectnublar.carries", line.getKey());
        assertEquals(1, line.getArgs().length);
        assertEquals(names, ((Component) line.getArgs()[0]).getString());
    }

    @Test
    void theCodecRoundTripsAndAnUnknownNameReadsAsNormal() {
        PigmentGenes genes =
                dark(PigmentCondition.ALBINO, PigmentCondition.HYPOMELANISTIC)
                        .with(PigmentGene.CELLS, PigmentCondition.NORMAL, PigmentCondition.PIEBALD);
        CompoundTag tag = encode(genes);
        assertEquals(genes, decode(tag));
        assertEquals("albino", tag.getCompoundOrEmpty("dark").getStringOr("first", ""));
        assertEquals("hypomelanistic", tag.getCompoundOrEmpty("dark").getStringOr("second", ""));
        assertEquals("piebald", tag.getCompoundOrEmpty("cells").getStringOr("second", ""));
        assertEquals(Set.of("dark", "cells"), tag.keySet(), "a gene of two normal copies: no key");
        assertTrue(encode(PigmentGenes.NORMAL).isEmpty(), "the normal value writes no key");
        assertEquals(PigmentGenes.NORMAL, decode(new CompoundTag()));

        CompoundTag unknown = encode(genes);
        unknown.getCompoundOrEmpty("dark").putString("first", "sparkling");
        // A condition of another gene is no name that this gene knows.
        unknown.getCompoundOrEmpty("cells").putString("first", "albino");
        PigmentGenes decoded = decode(unknown);
        assertEquals(
                new PigmentGenes.Copies(PigmentCondition.NORMAL, PigmentCondition.HYPOMELANISTIC),
                decoded.copies(PigmentGene.DARK));
        assertEquals(
                new PigmentGenes.Copies(PigmentCondition.NORMAL, PigmentCondition.PIEBALD),
                decoded.copies(PigmentGene.CELLS));
    }
}
