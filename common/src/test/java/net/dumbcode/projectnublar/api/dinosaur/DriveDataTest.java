package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import net.dumbcode.projectnublar.api.gene.GeneGroup;
import net.dumbcode.projectnublar.api.gene.GeneKind;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.DyeColor;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * {@link DriveData}: how samples add to a drive, the biome share, gene completion and the egg
 * counts.
 */
class DriveDataTest {
    private static final String COW = "minecraft:cow";
    private static final double TOLERANCE = 1e-9;
    private static final Genes.Gene COLOUR_GENE =
            new Genes.Gene("color", GeneGroup.LOOK, GeneKind.COLOUR);

    /** A look variant of a species (D811), as a species file's {@code look.variants} names it. */
    private static final String SORNA = "sorna";

    private static final UUID DRIVE = UUID.fromString("00000000-0000-0000-0000-0000000000d1");

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    private static DNAData sample(EntityType<?> type, @Nullable String variant, double fraction) {
        DNAData data = new DNAData();
        data.setEntityType(type);
        data.setVariant(variant);
        data.setDnaPercentage(fraction);
        return data;
    }

    private static DNAData sample(EntityType<?> type, double fraction, BiomeGroup group) {
        DNAData data = sample(type, null, fraction);
        data.setBiomeGroup(group);
        return data;
    }

    @Test
    void aSampleAddsItsPercent() {
        DriveData drive = DriveData.EMPTY.withSample(sample(EntityTypes.COW, null, 0.25));

        assertEquals(2_500, drive.percentHundredths(COW));
        assertEquals(25.0, drive.percent(COW), TOLERANCE);
        assertEquals(Set.of(COW), drive.ids());
        assertEquals(new DriveData.Entry(EntityTypes.COW, null, 2_500), drive.entry(COW));
        assertEquals(0, drive.percentHundredths("minecraft:pig"));
        assertNull(drive.entry("minecraft:pig"));
    }

    @Test
    void twoSamplesOfOneSpeciesAdd() {
        DriveData drive =
                DriveData.EMPTY
                        .withSample(sample(EntityTypes.COW, null, 0.25))
                        .withSample(sample(EntityTypes.COW, null, 0.3));

        assertEquals(5_500, drive.percentHundredths(COW));
        assertEquals(1, drive.ids().size());
    }

    @Test
    void theSumStopsAtOneHundred() {
        DriveData drive =
                DriveData.EMPTY
                        .withSample(sample(EntityTypes.COW, null, 0.75))
                        .withSample(sample(EntityTypes.COW, null, 0.5));

        assertEquals(DriveData.FULL_HUNDREDTHS, drive.percentHundredths(COW));
        assertEquals(100.0, drive.percent(COW), TOLERANCE);
    }

    /** A second tube of the same species must not reset progress (backlog). */
    @Test
    void aSecondTubeNeverLowersTheEntry() {
        DriveData first = DriveData.EMPTY.withSample(sample(EntityTypes.COW, null, 0.6));

        assertEquals(
                6_001,
                first.withSample(sample(EntityTypes.COW, null, 0.0001)).percentHundredths(COW));
        assertEquals(
                6_000, first.withSample(sample(EntityTypes.COW, null, 0)).percentHundredths(COW));
        DriveData full = first.withSample(sample(EntityTypes.COW, null, 0.4));
        assertEquals(
                DriveData.FULL_HUNDREDTHS,
                full.withSample(sample(EntityTypes.COW, null, 0.1)).percentHundredths(COW));
    }

    /**
     * A sample's fraction is rounded half up once, to whole hundredths of a percent (decision 5).
     */
    @Test
    void aFractionRoundsHalfUpToHundredthsOfAPercent() {
        assertEquals(
                13,
                DriveData.EMPTY
                        .withSample(sample(EntityTypes.COW, null, 0.00125))
                        .percentHundredths(COW));
        assertEquals(
                12,
                DriveData.EMPTY
                        .withSample(sample(EntityTypes.COW, null, 0.001249))
                        .percentHundredths(COW));
    }

    @Test
    void twoParrotColoursGiveTwoEntries() {
        DriveData drive =
                DriveData.EMPTY
                        .withSample(sample(EntityTypes.PARROT, "red_blue", 0.5))
                        .withSample(sample(EntityTypes.PARROT, "green", 0.25));
        String red = DNAData.createStorageKey(EntityTypes.PARROT, "red_blue");
        String green = DNAData.createStorageKey(EntityTypes.PARROT, "green");

        assertEquals(Set.of(red, green), drive.ids());
        assertEquals(5_000, drive.percentHundredths(red));
        assertEquals(2_500, drive.percentHundredths(green));
        assertEquals(new DriveData.Entry(EntityTypes.PARROT, "green", 2_500), drive.entry(green));
    }

    @Test
    void aDesertTubeChangesTheBiomeShare() {
        DriveData plainsOnly =
                DriveData.EMPTY.withSample(sample(EntityTypes.COW, 0.3, BiomeGroup.PLAINS));
        DriveData both = plainsOnly.withSample(sample(EntityTypes.COW, 0.1, BiomeGroup.DESERT));

        assertEquals(Map.of(BiomeGroup.PLAINS, 1.0), plainsOnly.biomeShare(EntityTypes.COW));
        Map<BiomeGroup, Double> share = both.biomeShare(EntityTypes.COW);
        assertEquals(0.75, share.get(BiomeGroup.PLAINS), TOLERANCE);
        assertEquals(0.25, share.get(BiomeGroup.DESERT), TOLERANCE);
        assertEquals(
                1.0, share.values().stream().mapToDouble(Double::doubleValue).sum(), TOLERANCE);
        assertTrue(
                both.biomeShare(EntityTypes.PIG).isEmpty(), "a species with no data has no share");
    }

    /**
     * Sequencing identifies amber DNA: the entry names the hidden species, and the state is not
     * kept.
     */
    @Test
    void anAmberSampleGivesANamedEntryOfItsSpecies() {
        DNAData amber = sample(EntityTypes.CHICKEN, null, 0.2);
        amber.setSource(DnaSource.AMBER);
        amber.setState(DnaState.UNIDENTIFIED);
        String id = DNAData.createStorageKey(EntityTypes.CHICKEN, null);

        DriveData drive = DriveData.EMPTY.withSample(amber);

        assertEquals(Set.of(id), drive.ids());
        assertEquals(new DriveData.Entry(EntityTypes.CHICKEN, null, 2_000), drive.entry(id));
    }

    @Test
    void threeFishColoursGiveThreeFifteenths() {
        DriveData drive =
                DriveData.EMPTY
                        .withFishColour(DyeColor.RED)
                        .withFishColour(DyeColor.LIME)
                        .withFishColour(DyeColor.BLUE)
                        .withFishColour(DyeColor.RED);

        assertEquals(3.0 / 15.0, drive.geneCompletion(COLOUR_GENE, List.of()), TOLERANCE);
    }

    @Test
    void blackAddsNothing() {
        DriveData drive =
                DriveData.EMPTY
                        .withFishColour(DyeColor.BLACK)
                        .withSample(sample(EntityTypes.TROPICAL_FISH, null, 0.5));

        assertEquals(0.0, drive.geneCompletion(COLOUR_GENE, List.of()), TOLERANCE);
        assertEquals(DriveData.EMPTY, DriveData.EMPTY.withFishColour(DyeColor.BLACK));
    }

    /** Gender has no donor species: its completion is 0, never NaN (backlog: fix the NaN). */
    @Test
    void aGeneWithNoDonorIsZeroNotNaN() {
        DriveData drive = DriveData.EMPTY.withSample(sample(EntityTypes.COW, null, 1.0));

        double completion =
                drive.geneCompletion(
                        new Genes.Gene("gender", GeneGroup.LOOK, GeneKind.GENDER), List.of());

        assertFalse(Double.isNaN(completion));
        assertEquals(0.0, completion, TOLERANCE);
    }

    @Test
    void geneCompletionIsTheMeanOfItsDonors() {
        DriveData drive =
                DriveData.EMPTY
                        .withSample(sample(EntityTypes.COW, null, 1.0))
                        .withSample(sample(EntityTypes.PIG, null, 0.5))
                        .withSample(sample(EntityTypes.HORSE, null, 0.9));

        double completion =
                drive.geneCompletion(
                        new Genes.Gene("strength", GeneGroup.CORE, GeneKind.NUMBER),
                        List.of(EntityTypes.COW, EntityTypes.PIG, EntityTypes.SHEEP));

        assertEquals(0.5, completion, TOLERANCE);
    }

    /** Two full variants of one donor are one full donor: the other donor still counts. */
    @Test
    void aDonorCountsForAtMostOneHundredPercentOfAGene() {
        DriveData drive =
                DriveData.EMPTY
                        .withSample(sample(EntityTypes.PARROT, "blue", 1.0))
                        .withSample(sample(EntityTypes.PARROT, "green", 1.0));

        double completion =
                drive.geneCompletion(
                        new Genes.Gene("intelligence", GeneGroup.BEHAVIOUR, GeneKind.NUMBER),
                        List.of(EntityTypes.PARROT, EntityTypes.WOLF));

        assertEquals(0.5, completion, TOLERANCE);
        assertEquals(DriveData.FULL_HUNDREDTHS, drive.speciesHundredths(EntityTypes.PARROT));
        assertEquals(0, drive.speciesHundredths(EntityTypes.WOLF));
    }

    @Test
    void hatchAndFailedCountsRisePerSpecies() {
        DriveData drive =
                DriveData.EMPTY
                        .withHatch(EntityTypes.COW)
                        .withHatch(EntityTypes.COW)
                        .withFailedEgg(EntityTypes.COW)
                        .withHatch(EntityTypes.PIG);

        assertEquals(2, drive.hatched(EntityTypes.COW));
        assertEquals(1, drive.failed(EntityTypes.COW));
        assertEquals(1, drive.hatched(EntityTypes.PIG));
        assertEquals(0, drive.failed(EntityTypes.PIG));
        assertEquals(0, drive.hatched(EntityTypes.SHEEP));
        assertTrue(drive.ids().isEmpty(), "an egg count adds no DNA entry");
    }

    /**
     * A drive value is shared by every copy of the stack, so no change may reach the value it
     * starts from.
     */
    @Test
    void aChangedCopyLeavesTheFirstAlone() {
        DriveData first =
                DriveData.EMPTY.withSample(sample(EntityTypes.COW, 0.25, BiomeGroup.PLAINS));

        DriveData changed =
                first.withSample(sample(EntityTypes.COW, 0.25, BiomeGroup.DESERT))
                        .withSample(sample(EntityTypes.PIG, null, 0.5))
                        .withHatch(EntityTypes.COW)
                        .withFailedEgg(EntityTypes.COW)
                        .withFishColour(DyeColor.RED);

        assertEquals(Set.of(COW), first.ids());
        assertEquals(2_500, first.percentHundredths(COW));
        assertEquals(Map.of(BiomeGroup.PLAINS, 1.0), first.biomeShare(EntityTypes.COW));
        assertEquals(0, first.hatched(EntityTypes.COW));
        assertEquals(0, first.failed(EntityTypes.COW));
        assertEquals(0.0, first.geneCompletion(COLOUR_GENE, List.of()), TOLERANCE);
        assertTrue(DriveData.EMPTY.ids().isEmpty());
        assertEquals(5_000, changed.percentHundredths(COW));
    }

    /** D577: the clone count of a species is its hatches and failed eggs, of no other species. */
    @Test
    void theCloneCountCountsOneSpeciesOnly() {
        DriveData drive =
                DriveData.EMPTY
                        .withHatch(EntityTypes.COW)
                        .withHatch(EntityTypes.COW)
                        .withFailedEgg(EntityTypes.COW)
                        .withHatch(EntityTypes.PIG)
                        .withHatch(EntityTypes.PIG)
                        .withHatch(EntityTypes.PIG)
                        .withFailedEgg(EntityTypes.PIG)
                        .withFailedEgg(EntityTypes.PIG);

        assertEquals(3, drive.cloneCount(EntityTypes.COW));
        assertEquals(5, drive.cloneCount(EntityTypes.PIG));
        assertEquals(0, drive.cloneCount(EntityTypes.SHEEP));
    }

    /**
     * D811: the drive counts the hatches of each look variant of a species beside its hatch count.
     * A hatch with no variant is one of the animal's own set; a failed egg counts in no variant.
     */
    @Test
    void aHatchCountsUnderItsLookVariant() {
        DriveData drive =
                DriveData.EMPTY
                        .withHatch(EntityTypes.COW, SORNA)
                        .withHatch(EntityTypes.COW, SORNA)
                        .withHatch(EntityTypes.COW)
                        .withFailedEgg(EntityTypes.COW)
                        .withHatch(EntityTypes.PIG, SORNA);

        assertEquals(2, drive.hatched(EntityTypes.COW, SORNA));
        assertEquals(1, drive.hatched(EntityTypes.COW, VariantLayer.OWN_SET));
        assertEquals(0, drive.hatched(EntityTypes.COW, "isla_nublar"));
        assertEquals(3, drive.hatched(EntityTypes.COW));
        assertEquals(4, drive.cloneCount(EntityTypes.COW));
        assertEquals(1, drive.hatched(EntityTypes.PIG, SORNA));
        assertEquals(0, drive.hatched(EntityTypes.SHEEP, VariantLayer.OWN_SET));
    }

    /** A drive with no id is the empty drive; an id stays through every later change. */
    @Test
    void theIdStaysThroughEveryChange() {
        DriveData named = DriveData.EMPTY.withId(DRIVE);

        DriveData changed =
                named.withSample(sample(EntityTypes.COW, 0.25, BiomeGroup.PLAINS))
                        .withHatch(EntityTypes.COW, SORNA)
                        .withFailedEgg(EntityTypes.COW)
                        .withFishColour(DyeColor.RED);

        assertEquals(Optional.empty(), DriveData.EMPTY.id());
        assertEquals(Optional.of(DRIVE), named.id());
        assertFalse(named.equals(DriveData.EMPTY), "a named drive is not the empty drive");
        assertEquals(Optional.of(DRIVE), changed.id());
        assertEquals(2_500, changed.percentHundredths(COW));
        assertEquals(
                DriveData.EMPTY.withHatch(EntityTypes.COW).withId(DRIVE),
                DriveData.EMPTY.withId(DRIVE).withHatch(EntityTypes.COW),
                "the id and the counts do not depend on their order");
    }
}
