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
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.worldgen.FossilDepthBands.Band;
import net.minecraft.world.entity.EntityTypes;
import net.neoforged.fml.config.IConfigSpec;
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

    @Test
    void aTinyPeriodStillGetsOneLayer() {
        Map<String, Band> bands = FossilDepthBands.split(0, 9, List.of(
                Map.entry("tiny", 1), Map.entry("long_a", 500), Map.entry("long_b", 500)));

        assertEquals(1, size(bands.get("tiny")));
        assertEquals(10, size(bands.get("tiny")) + size(bands.get("long_a"))
                + size(bands.get("long_b")));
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
     * uneven, equal and extreme lengths: the bands cover the column once, oldest at the bottom,
     * and each band is 1 layer plus the whole part of its share of the rest, or one more.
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
        long rest = (long) topY - bottomY + 1 - periods.size();
        long totalLength = 0;
        for (Map.Entry<String, Integer> period : periods) {
            totalLength += period.getValue();
        }
        int nextY = bottomY;
        for (Map.Entry<String, Integer> period : periods) {
            Band band = bands.get(period.getKey());
            assertEquals(nextY, band.minY(), where);
            long wholeShare = rest * period.getValue() / totalLength;
            long extra = size(band) - 1 - wholeShare;
            assertTrue(extra == 0 || extra == 1, where);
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
        SpeciesRegistry.replace(Map.of(EntityTypes.COW,
                withFossil(new SpeciesData.Fossil("jurassic", Optional.of(-5), Optional.of(30),
                        Map.of(), Optional.empty(), Optional.empty()))));

        assertEquals(Optional.of(new Band(-5, 30)), SpeciesRegistry.fossilDepth(EntityTypes.COW));
    }

    /**
     * With the defaults the split is Carboniferous -20 to 8, Jurassic 9 to 36, Cretaceous 37 to
     * 75. A type with no record takes the fallback record's period, Cretaceous.
     */
    @Test
    void aSpeciesWithOnlyAPeriodTakesItsPeriodsBand() {
        loadCommonDefaults();
        try {
            SpeciesRegistry.replace(Map.of(
                    EntityTypes.COW, withPeriod("jurassic"),
                    EntityTypes.SHEEP, withPeriod("triassic")));

            assertEquals(Optional.of(new Band(9, 36)),
                    SpeciesRegistry.fossilDepth(EntityTypes.COW));
            assertEquals(Optional.of(new Band(37, 75)),
                    SpeciesRegistry.fossilDepth(EntityTypes.PIG));
            assertEquals(Optional.empty(), SpeciesRegistry.fossilDepth(EntityTypes.SHEEP),
                    "a period with no length has no band");
        } finally {
            NublarConfig.COMMON_SPEC.acceptConfig(null);
        }
    }

    /** {@code replace} runs in unit tests with no common file; the load then has no bands. */
    @Test
    void withNoCommonFileALoadHasNoPeriodBands() {
        SpeciesRegistry.replace(Map.of(EntityTypes.COW, withPeriod("jurassic")));

        assertEquals(Optional.empty(), SpeciesRegistry.fossilDepth(EntityTypes.COW));
    }

    /** A column with fewer layers than periods: the load has no bands, and replace still works. */
    @Test
    void aColumnTooShortForThePeriodsGivesNoPeriodBands() {
        CommentedConfig file = commonDefaults();
        file.set("fossils.column_bottom_y", 10);
        file.set("fossils.column_top_y", 11);
        NublarConfig.COMMON_SPEC.acceptConfig(loaded(file));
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

    /** The fallback record with {@code fossil} as its fossil block. */
    private static SpeciesData withFossil(SpeciesData.Fossil fossil) {
        SpeciesData base = SpeciesData.FALLBACK;
        return new SpeciesData(base.entityType(), base.clade(), base.stats(), base.group(),
                base.breeding(), base.growth(), base.behaviour(), base.diet(), fossil,
                base.movement(), base.look(), base.carriedOver());
    }

    /** A common file with every key at its default, as a loader writes it for a missing file. */
    private static CommentedConfig commonDefaults() {
        CommentedConfig file = CommentedConfig.inMemory();
        NublarConfig.COMMON_SPEC.correct(file);
        return file;
    }

    private static void loadCommonDefaults() {
        NublarConfig.COMMON_SPEC.acceptConfig(loaded(commonDefaults()));
    }

    /** {@code file} as a loaded file; saving does nothing, as the file has no disk copy. */
    private static IConfigSpec.ILoadedConfig loaded(CommentedConfig file) {
        return new IConfigSpec.ILoadedConfig() {
            @Override
            public CommentedConfig config() {
                return file;
            }

            @Override
            public void save() {
                // Nothing to write: the test file has no disk copy.
            }
        };
    }
}
