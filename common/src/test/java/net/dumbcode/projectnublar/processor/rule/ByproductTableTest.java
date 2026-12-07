package net.dumbcode.projectnublar.processor.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class ByproductTableTest {
    private final int[] weights = {35, 35, 13, 12, 1};

    @Test
    void rejectsTheWrongNumberOfWeights() {
        assertThrows(IllegalArgumentException.class, () -> ByproductTable.pick(new int[4], 0));
        assertThrows(IllegalArgumentException.class, () -> ByproductTable.pick(new int[6], 0));
    }

    @Test
    void rejectsANegativeWeightEvenAfterTheChosenEntry() {
        int[] invalid = {35, 35, 13, 12, -1};
        assertThrows(IllegalArgumentException.class, () -> ByproductTable.pick(invalid, 0));
    }

    @Test
    void rejectsRollsOutsideTheHalfOpenInterval() {
        assertThrows(
                IllegalArgumentException.class,
                () -> ByproductTable.pick(weights, Math.nextDown(0.0)));
        assertThrows(IllegalArgumentException.class, () -> ByproductTable.pick(weights, 1.0));
        assertThrows(
                IllegalArgumentException.class, () -> ByproductTable.pick(weights, Double.NaN));
    }

    @Test
    void aRollPicksByWeight() {
        assertEquals(ByproductTable.SAND, ByproductTable.pick(weights, 0));
        assertEquals(ByproductTable.SAND, ByproductTable.pick(weights, Math.nextDown(35.0 / 96)));
        assertEquals(ByproductTable.GRAVEL, ByproductTable.pick(weights, 35.0 / 96));
        assertEquals(ByproductTable.IRON_NUGGET, ByproductTable.pick(weights, 70.0 / 96));
        assertEquals(ByproductTable.GOLD_NUGGET, ByproductTable.pick(weights, 83.0 / 96));
        assertEquals(ByproductTable.DIAMOND, ByproductTable.pick(weights, 95.5 / 96));
    }

    @Test
    void aZeroWeightIsNeverPicked() {
        int[] onlyIron = {0, 0, 13, 0, 0};
        assertEquals(ByproductTable.IRON_NUGGET, ByproductTable.pick(onlyIron, 0));
        assertEquals(ByproductTable.IRON_NUGGET, ByproductTable.pick(onlyIron, Math.nextDown(1.0)));
    }

    @Test
    void allZeroWeightsGiveNothing() {
        assertEquals(-1, ByproductTable.pick(new int[ByproductTable.COUNT], 0));
    }

    @Test
    void diamondIsAboutOneInAHundred() {
        int diamonds = 0;
        for (int ticket = 0; ticket < 96; ticket++) {
            if (ByproductTable.pick(weights, (ticket + 0.5) / 96) == ByproductTable.DIAMOND) {
                diamonds++;
            }
        }
        assertEquals(1, diamonds);
    }
}
