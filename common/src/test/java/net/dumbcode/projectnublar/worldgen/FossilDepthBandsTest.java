package net.dumbcode.projectnublar.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.electronwill.nightconfig.core.CommentedConfig;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.api.fossil.Band;
import net.dumbcode.projectnublar.config.InMemoryConfig;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The split of the fossil column into one depth band per period (engineering backlog M0.B00
 * "Fossil depth"), and {@link SpeciesRegistry#fossilDepth}, which hands a species its own pair or
 * its period's band.
 */
class FossilDepthBandsTest {
    /** The L8 defaults, oldest first, in million years. */
    private static final List<Map.Entry<String, Integer>> DEFAULT_PERIODS = List.of(
            Map.entry("carboniferous", 60), Map.entry("jurassic", 56), Map.entry("cretaceous", 79));

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    private static int size(Band band) {
        return band.maxY() - band.minY() + 1;
    }

    @Test
    void everyPeriodGetsAtLeastOneLayerAndEveryLayerIsUsed() {
        Map<String, Band> bands = FossilDepthBands.split(-20, 75, DEFAULT_PERIODS);

        assertEquals(3, bands.size());
        List<Band> bottomUp = new ArrayList<>(bands.values());
        bottomUp.sort(Comparator.comparingInt(Band::minY));
        int sum = 0;
        int nextY = -20;
        for (Band band : bottomUp) {
            assertTrue(size(band) >= 1, band::toString);
            assertEquals(nextY, band.minY(), "no gap and no overlap: " + bottomUp);
            nextY = band.maxY() + 1;
            sum += size(band);
        }
        assertEquals(96, sum);
        assertEquals(76, nextY, "the top band ends at y 75: " + bottomUp);
    }

    @Test
    void theYoungestPeriodIsOnTop() {
        Map<String, Band> bands = FossilDepthBands.split(-20, 75, DEFAULT_PERIODS);

        assertEquals(75, bands.get("cretaceous").maxY());
        assertEquals(-20, bands.get("carboniferous").minY());
        assertTrue(bands.get("jurassic").minY() > bands.get("carboniferous").maxY());
        assertTrue(bands.get("cretaceous").minY() > bands.get("jurassic").maxY());
    }

    /**
     * The shares are 0.01, 4.995 and 4.995: largest remainder gives 0, 5, 5, and the tiny period
     * takes 1 layer from the larger of the two equal ones, the older.
     */
    @Test
    void aTinyPeriodStillGetsOneLayer() {
        Map<String, Band> bands = FossilDepthBands.split(0, 9, List.of(
                Map.entry("tiny", 1), Map.entry("long_a", 500), Map.entry("long_b", 500)));

        assertEquals(new Band(0, 0), bands.get("tiny"));
        assertEquals(new Band(1, 4), bands.get("long_a"));
        assertEquals(new Band(5, 9), bands.get("long_b"));
    }

    /** Shares that are whole numbers come out exactly: 1, 1 and 8 of 10 layers. */
    @Test
    void wholeSharesComeOutExactly() {
        Map<String, Band> bands = FossilDepthBands.split(0, 9, List.of(
                Map.entry("first", 1), Map.entry("second", 1), Map.entry("third", 8)));

        assertEquals(new Band(0, 0), bands.get("first"));
        assertEquals(new Band(1, 1), bands.get("second"));
        assertEquals(new Band(2, 9), bands.get("third"));
    }

    /** Lengths 1 and 4 over 10 layers: 2 and 8, the share of the whole column. */
    @Test
    void theShareIsOfTheWholeColumn() {
        Map<String, Band> bands = FossilDepthBands.split(0, 9,
                List.of(Map.entry("short", 1), Map.entry("long", 4)));

        assertEquals(new Band(0, 1), bands.get("short"));
        assertEquals(new Band(2, 9), bands.get("long"));
    }

    /**
     * The shares are 3.99, 0.004, 0.004 and 0.004 of 4 layers: largest remainder gives 4, 0, 0
     * and 0, and the long period gives 1 layer to each of the others. It ends below its whole
     * share.
     */
    @Test
    void theLargestPeriodGivesALayerToEachPeriodWithNone() {
        Map<String, Band> bands = FossilDepthBands.split(0, 3, List.of(Map.entry("long", 999),
                Map.entry("a", 1), Map.entry("b", 1), Map.entry("c", 1)));

        assertEquals(new Band(0, 0), bands.get("long"));
        assertEquals(new Band(1, 1), bands.get("a"));
        assertEquals(new Band(2, 2), bands.get("b"));
        assertEquals(new Band(3, 3), bands.get("c"));
    }

    /**
     * The shares are 0.1, 1.97 and 3.93 of 6 layers: largest remainder gives 0, 2 and 4, and the
     * empty period takes its layer from the period with the most (4), not from the next one.
     */
    @Test
    void anEmptyPeriodTakesItsLayerFromThePeriodWithTheMost() {
        Map<String, Band> bands = FossilDepthBands.split(0, 5, List.of(Map.entry("short", 1),
                Map.entry("middle", 20), Map.entry("long", 40)));

        assertEquals(new Band(0, 0), bands.get("short"));
        assertEquals(new Band(1, 2), bands.get("middle"));
        assertEquals(new Band(3, 5), bands.get("long"));
    }

    /** The bands that {@code docs/config-reference.md} gives for the default column. */
    @Test
    void theDefaultColumnGivesTheDocumentedBands() {
        Map<String, Band> bands = FossilDepthBands.split(-20, 75, DEFAULT_PERIODS);

        assertEquals(new Band(-20, 8), bands.get("carboniferous"));
        assertEquals(new Band(9, 36), bands.get("jurassic"));
        assertEquals(new Band(37, 75), bands.get("cretaceous"));
    }

    @Test
    void fewerLayersThanPeriodsThrows() {
        assertThrows(IllegalArgumentException.class,
                () -> FossilDepthBands.split(0, 1, DEFAULT_PERIODS));
        assertThrows(IllegalArgumentException.class,
                () -> FossilDepthBands.split(10, 0, DEFAULT_PERIODS));
    }

    /** Three equal periods over 10 layers: 3 each, and the one layer left goes to the first. */
    @Test
    void theSplitFollowsLargestRemainder() {
        Map<String, Band> bands = FossilDepthBands.split(0, 9, List.of(
                Map.entry("oldest", 1), Map.entry("middle", 1), Map.entry("youngest", 1)));

        assertEquals(new Band(0, 3), bands.get("oldest"));
        assertEquals(new Band(4, 6), bands.get("middle"));
        assertEquals(new Band(7, 9), bands.get("youngest"));
    }

    /**
     * Columns of every height from one layer per period to 60 layers, at odd bottoms, with
     * uneven, equal and extreme lengths: the bands cover the column once, oldest at the bottom.
     * A period whose share of the column (layers × length ÷ total) has a whole part of 0 gets
     * exactly 1 layer. When no share rounds down to 0, each band is the whole part or one more;
     * else a band can also be smaller, by the layers it gave to the periods that had none.
     */
    @Test
    void everyLayerIsUsedOnceForEveryColumnThatFits() {
        List<List<Integer>> lengthSets = List.of(List.of(7), List.of(1, 1000), List.of(3, 3, 3),
                List.of(1, 500, 500), List.of(999, 1, 1, 1), List.of(60, 56, 79),
                List.of(2, 3, 5, 7, 11));
        for (List<Integer> lengths : lengthSets) {
            List<Map.Entry<String, Integer>> periods = new ArrayList<>();
            for (int i = 0; i < lengths.size(); i++) {
                periods.add(Map.entry("period_" + i, lengths.get(i)));
            }
            for (int bottomY : new int[] {-64, -1, 0, 37}) {
                for (int layers = periods.size(); layers <= 60; layers++) {
                    assertCoversOnce(bottomY, bottomY + layers - 1, periods);
                }
            }
        }
    }

    private static void assertCoversOnce(int bottomY, int topY,
                                         List<Map.Entry<String, Integer>> periods) {
        Map<String, Band> bands = FossilDepthBands.split(bottomY, topY, periods);
        String where = "y " + bottomY + " to " + topY + " " + periods + ": " + bands;
        long layers = (long) topY - bottomY + 1;
        long totalLength = 0;
        for (Map.Entry<String, Integer> period : periods) {
            totalLength += period.getValue();
        }
        boolean anyShareRoundsToZero = false;
        for (Map.Entry<String, Integer> period : periods) {
            anyShareRoundsToZero |= layers * period.getValue() / totalLength == 0;
        }
        int nextY = bottomY;
        for (Map.Entry<String, Integer> period : periods) {
            Band band = bands.get(period.getKey());
            assertEquals(nextY, band.minY(), where);
            long wholeShare = layers * period.getValue() / totalLength;
            if (wholeShare == 0) {
                assertEquals(1, size(band), where);
            } else {
                assertTrue(size(band) <= wholeShare + 1, where);
                assertTrue(anyShareRoundsToZero || size(band) >= wholeShare, where);
            }
            nextY = band.maxY() + 1;
        }
        assertEquals(topY + 1, nextY, where);
    }

    @Test
    void theResultIsImmutable() {
        Map<String, Band> bands = FossilDepthBands.split(-20, 75, DEFAULT_PERIODS);

        assertThrows(UnsupportedOperationException.class,
                () -> bands.put("triassic", new Band(0, 0)));
    }

    @Test
    void aSpeciesKeepsItsOwnDepthPair() {
        SpeciesRegistry.replace(Map.of(EntityTypes.COW, withPair("jurassic", -5, 30)));

        assertEquals(Optional.of(new Band(-5, 30)), SpeciesRegistry.fossilDepth(EntityTypes.COW));
    }

    /**
     * A reversed pair is a caller's error, found in {@code replace} on the loading thread, not in
     * a worldgen call; the load before it stays current.
     */
    @Test
    void aReversedOwnPairFailsInReplaceAndKeepsTheLoad() {
        SpeciesRegistry.replace(Map.of(EntityTypes.COW, withPair("jurassic", -5, 30)));
        int generation = SpeciesRegistry.generation();

        assertThrows(IllegalArgumentException.class, () -> SpeciesRegistry.replace(
                Map.of(EntityTypes.COW, withPair("jurassic", 30, -5))));

        assertEquals(generation, SpeciesRegistry.generation());
        assertEquals(Optional.of(new Band(-5, 30)), SpeciesRegistry.fossilDepth(EntityTypes.COW));
    }

    /**
     * With the defaults the split is Carboniferous -20 to 8, Jurassic 9 to 36, Cretaceous 37 to
     * 75. A type with no record takes the fallback record's period, Cretaceous. A pair with one
     * end only (no loaded file has one) counts as no pair.
     */
    @Test
    void aSpeciesWithOnlyAPeriodTakesItsPeriodsBand() {
        NublarConfig.COMMON_SPEC.acceptConfig(new InMemoryConfig(commonDefaults()));
        try {
            SpeciesRegistry.replace(Map.of(
                    EntityTypes.COW, withPeriod("jurassic"),
                    EntityTypes.SHEEP, withPeriod("triassic"),
                    EntityTypes.CHICKEN, withFossil(new SpeciesData.Fossil("carboniferous",
                            Optional.of(0), Optional.empty(), Map.of(), Optional.empty(),
                            Optional.empty()))));

            assertEquals(Optional.of(new Band(9, 36)),
                    SpeciesRegistry.fossilDepth(EntityTypes.COW));
            assertEquals(Optional.of(new Band(37, 75)),
                    SpeciesRegistry.fossilDepth(EntityTypes.PIG));
            assertEquals(Optional.empty(), SpeciesRegistry.fossilDepth(EntityTypes.SHEEP),
                    "a period with no length has no band");
            assertEquals(Optional.of(new Band(-20, 8)),
                    SpeciesRegistry.fossilDepth(EntityTypes.CHICKEN));
        } finally {
            NublarConfig.COMMON_SPEC.acceptConfig(null);
        }
    }

    /**
     * {@code replace} with no common file: the load has no bands. The test unloads the file
     * first, so it does not depend on what other tests left loaded.
     */
    @Test
    void withNoCommonFileALoadHasNoPeriodBands() {
        NublarConfig.COMMON_SPEC.acceptConfig(null);
        SpeciesRegistry.replace(Map.of(EntityTypes.COW, withPeriod("jurassic")));

        assertEquals(Optional.empty(), SpeciesRegistry.fossilDepth(EntityTypes.COW));
    }

    /** A column with fewer layers than periods: the load has no bands, and replace still works. */
    @Test
    void aColumnTooShortForThePeriodsGivesNoPeriodBands() {
        CommentedConfig file = commonDefaults();
        file.set("fossils.column_bottom_y", 10);
        file.set("fossils.column_top_y", 11);
        NublarConfig.COMMON_SPEC.acceptConfig(new InMemoryConfig(file));
        try {
            SpeciesRegistry.replace(Map.of(EntityTypes.COW, withPeriod("jurassic")));

            assertEquals(Optional.empty(), SpeciesRegistry.fossilDepth(EntityTypes.COW));
        } finally {
            NublarConfig.COMMON_SPEC.acceptConfig(null);
        }
    }

    private static SpeciesData withPeriod(String period) {
        return withFossil(new SpeciesData.Fossil(period, Optional.empty(), Optional.empty(),
                Map.of(), Optional.empty(), Optional.empty()));
    }

    private static SpeciesData withPair(String period, int depthMin, int depthMax) {
        return withFossil(new SpeciesData.Fossil(period, Optional.of(depthMin),
                Optional.of(depthMax), Map.of(), Optional.empty(), Optional.empty()));
    }

    /** The fallback record with {@code fossil} as its fossil block. */
    private static SpeciesData withFossil(SpeciesData.Fossil fossil) {
        SpeciesData base = SpeciesData.FALLBACK;
        return new SpeciesData(base.entityType(), base.clade(), base.stats(), base.group(),
                base.breeding(), base.growth(), base.behaviour(), base.diet(), fossil,
                base.movement(), base.look(), base.carriedOver(), base.body(), base.mouth(),
                base.bodyProfile());
    }

    /** A common file with every key at its default, as a loader writes it for a missing file. */
    private static CommentedConfig commonDefaults() {
        CommentedConfig file = CommentedConfig.inMemory();
        NublarConfig.COMMON_SPEC.correct(file);
        return file;
    }
}
