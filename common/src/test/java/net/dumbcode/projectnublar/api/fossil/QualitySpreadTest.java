package net.dumbcode.projectnublar.api.fossil;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.Test;

class QualitySpreadTest {
    @Test
    void boundaries() {
        assertEquals(Quality.COMMON, QualitySpread.near(Quality.COMMON, 0.69, 70, 15, 15));
        assertEquals(Quality.PRISTINE, QualitySpread.near(Quality.COMMON, 0.70, 70, 15, 15));
        assertEquals(Quality.PRISTINE, QualitySpread.near(Quality.COMMON, 0.84, 70, 15, 15));
        assertEquals(Quality.POOR, QualitySpread.near(Quality.COMMON, 0.85, 70, 15, 15));
    }

    @Test
    void clampsAtBothEnds() {
        assertEquals(Quality.PRISTINE, QualitySpread.near(Quality.PRISTINE, 0.75, 70, 15, 15));
        assertEquals(Quality.FRAGMENTED,
                QualitySpread.near(Quality.FRAGMENTED, 0.9, 70, 15, 15));
    }

    @Test
    void distributionIs70_15_15() {
        RandomSource random = RandomSource.create(6);
        var counts = new EnumMap<Quality, Integer>(Quality.class);
        for (int i = 0; i < 10_000; i++) {
            counts.merge(QualitySpread.near(Quality.COMMON, random.nextDouble(), 0.7, 0.15, 0.15),
                    1, Integer::sum);
        }
        assertEquals(7_000, counts.get(Quality.COMMON), 200);
        assertEquals(1_500, counts.get(Quality.PRISTINE), 200);
        assertEquals(1_500, counts.get(Quality.POOR), 200);
    }

    @Test
    void zeroWeightsKeepTheBase() {
        assertEquals(Quality.POOR, QualitySpread.near(Quality.POOR, 0.99, 0, 0, 0));
    }

    @Test
    void baseFollowsTheWeights() {
        var weights = Map.of(Quality.FRAGMENTED, 40, Quality.POOR, 20, Quality.COMMON, 15,
                Quality.PRISTINE, 4);
        RandomSource random = RandomSource.create(6);
        var counts = new EnumMap<Quality, Integer>(Quality.class);
        for (int i = 0; i < 7_900; i++) {
            counts.merge(QualitySpread.base(weights::get, random), 1, Integer::sum);
        }
        weights.forEach((quality, weight) -> assertEquals(weight * 100, counts.get(quality), 150));
    }

    @Test
    void eachBaseRollReadsEachWeightOnce() {
        for (int weight : List.of(0, 1, Integer.MAX_VALUE)) {
            var reads = new EnumMap<Quality, Integer>(Quality.class);
            QualitySpread.base(quality -> {
                reads.merge(quality, 1, Integer::sum);
                return weight;
            }, RandomSource.create(6));
            for (Quality quality : Quality.values()) {
                assertEquals(1, reads.get(quality), quality.getName());
            }
        }
    }

    @Test
    void aZeroQualityTotalGivesNoBase() {
        assertNull(QualitySpread.base(quality -> 0, RandomSource.create(6)));
    }

    @Test
    void largeConfiguredWeightsStillGiveABase() {
        RandomSource random = RandomSource.create(6);
        var counts = new EnumMap<Quality, Integer>(Quality.class);
        for (int i = 0; i < 10_000; i++) {
            counts.merge(QualitySpread.base(quality -> Integer.MAX_VALUE, random), 1, Integer::sum);
        }
        for (Quality quality : Quality.values()) {
            assertEquals(2_500, counts.get(quality), 200);
        }
    }
}
