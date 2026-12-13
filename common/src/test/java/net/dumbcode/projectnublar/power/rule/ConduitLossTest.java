package net.dumbcode.projectnublar.power.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Prices in hundredths of an FE, before a network rounds its total. */
class ConduitLossTest {
    @Test
    void theSourcesSendMoreThanArrives() {
        assertEquals(1112L, ConduitLoss.price(10, 1000));
    }

    @Test
    void noLossCostsTheAmount() {
        assertEquals(1000L, ConduitLoss.price(10, 0));
        assertEquals(0L, ConduitLoss.price(0, 9000));
    }

    @Test
    void aSmallLossCostsLessThanOneHundredthMore() {
        assertEquals(1003L, ConduitLoss.price(10, 25));
        assertEquals(3009L, ConduitLoss.wholeFe(300 * ConduitLoss.price(10, 25)));
    }

    @Test
    void atTheCapNothingDividesByZero() {
        assertEquals(10_000L, ConduitLoss.price(10, 9000));
    }

    @Test
    void anAmountNearTheLargestIntDoesNotOverflow() {
        assertEquals(2_147_483_647_000L, ConduitLoss.price(Integer.MAX_VALUE, 9000));
    }

    @Test
    void aGoldLineCostsLessThanACopperLineOfTheSameLength() {
        assertTrue(ConduitLoss.price(190, 40 * 10) < ConduitLoss.price(190, 40 * 25));
    }

    @Test
    void thePercentageUsesThePriceBeforeRoundingAndRoundsHalvesUp() {
        assertEquals(5, ConduitLoss.percent(20, 2106));
        assertEquals(1, ConduitLoss.percent(199, 20_000));
        assertEquals(0, ConduitLoss.percent(10, 1003));
        assertEquals(0, ConduitLoss.percent(0, 0));
    }
}
