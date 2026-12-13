package net.dumbcode.projectnublar.power.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** A whole-FE split paid from a common budget, including the last FE of a buffer. */
class LineLossSplitTest {
    @Test
    void withNoLossTheSplitIsTodaysSplit() {
        PowerSplit plain = new PowerSplit(2, 1);
        plain.setConsumer(0, 10, 35);
        plain.setConsumer(1, 20, 50);
        plain.setOther(0, 15);
        LineLossSplit split = mixed(0, 0, 0);
        for (long offer :
                new long[] {0, 1, 9, 21, 30, 31, 44, 45, 46, 83, 100, 800, Long.MAX_VALUE}) {
            plain.split(offer);
            split.split(offer);
            assertEquals(plain.consumerAmount(0), split.amount(0));
            assertEquals(plain.consumerAmount(1), split.amount(1));
            assertEquals(plain.otherAmount(0), split.amount(2));
            assertEquals(1, split.passes());
            assertFalse(split.isUnpayable());
        }
    }

    @Test
    void withEnoughSupplyOnePassIsEnough() {
        LineLossSplit split = mixed(25, 500, 9000);
        split.split(800);
        assertEquals(1, split.passes());
        assertEquals(35, split.amount(0));
        assertEquals(50, split.amount(1));
        assertEquals(15, split.amount(2));
    }

    @Test
    void aShortOfferIsCutUntilTheSourcesCanPay() {
        LineLossSplit split = mixed(5000, 5000, 5000);
        split.split(81);
        assertEquals(10, split.amount(0));
        assertEquals(20, split.amount(1));
        assertEquals(10, split.amount(2));
    }

    @Test
    void theResultNeverCostsMoreThanTheOffer() {
        for (int loss : new int[] {0, 25, 500, 5000, 9000}) {
            checkBudget(loss, loss, loss);
            checkBudget(loss, 9000, 25);
        }
    }

    private static void checkBudget(int first, int second, int storage) {
        LineLossSplit split = mixed(first, second, storage);
        for (int offer = 0; offer <= 300; offer++) {
            split.split(offer);
            long price =
                    ConduitLoss.price(split.amount(0), first)
                            + ConduitLoss.price(split.amount(1), second)
                            + ConduitLoss.price(split.amount(2), storage);
            assertTrue(price <= offer * 100L, "price " + price + " for " + offer + " FE");
        }
    }

    @Test
    void theLargestPayableOfferIsFound() {
        LineLossSplit split = mixed(25, 500, 5000);
        PowerSplit next = new PowerSplit(2, 1);
        next.setConsumer(0, 10, 35);
        next.setConsumer(1, 20, 50);
        next.setOther(0, 15);
        for (int offer = 2; offer <= 100; offer++) {
            split.split(offer);
            int delivered = split.amount(0) + split.amount(1) + split.amount(2);
            next.split(delivered + 1);
            long price =
                    ConduitLoss.price(next.consumerAmount(0), 25)
                            + ConduitLoss.price(next.consumerAmount(1), 500)
                            + ConduitLoss.price(next.otherAmount(0), 5000);
            assertTrue(price > offer * 100L, "could deliver more than " + delivered);
        }
    }

    @Test
    void oneFeGoesToTheReceiverThatCanBePaid() {
        LineLossSplit split = new LineLossSplit(2);
        for (int near = 0; near < 2; near++) {
            split.setConsumer(near, 10, 10, 0);
            split.setConsumer(1 - near, 10, 10, 25);
            split.split(1);
            assertEquals(1, split.amount(near));
            assertEquals(0, split.amount(1 - near));
            assertFalse(split.isUnpayable());
        }
    }

    @Test
    void theLastFeSkipsAFullRunningConsumer() {
        LineLossSplit split = new LineLossSplit(3);
        split.setConsumer(0, 10, 10, 25);
        split.setConsumer(1, 10, 0, 0);
        split.setConsumer(2, 10, 10, 0);
        split.split(1);
        assertEquals(0, split.amount(0));
        assertEquals(0, split.amount(1));
        assertEquals(1, split.amount(2));
        assertFalse(split.isUnpayable());

        // The ordinary split still gives the running consumer its rated draw.
        split.split(31);
        assertEquals(10, split.amount(1));
    }

    @Test
    void aCheaperReceiverOfALaterStepGetsTheLastFe() {
        LineLossSplit split = new LineLossSplit(2);
        split.setConsumer(0, 10, 10, 25);
        split.setOther(1, 10, 0);
        split.split(1);
        assertEquals(0, split.amount(0));
        assertEquals(1, split.amount(1));
        assertFalse(split.isUnpayable());
    }

    @Test
    void anOfferThatNoReceiverCanBePaidFromGivesNothing() {
        LineLossSplit split = mixed(25, 25, 25);
        split.split(1);
        assertEquals(0, split.amount(0) + split.amount(1) + split.amount(2));
        assertTrue(split.isUnpayable());
        split.split(0);
        assertFalse(split.isUnpayable());
        split.setConsumer(0, 0, 0, 25);
        split.setConsumer(1, 0, 0, 25);
        split.setOther(2, 0, 25);
        split.split(1);
        assertFalse(split.isUnpayable());
    }

    @Test
    void singleFesFillCheaperReceiversInIndexOrder() {
        LineLossSplit split = new LineLossSplit(4);
        split.setConsumer(0, 10, 10, 9000);
        split.setOther(1, 3, 25);
        split.setConsumer(2, 0, 10, 25);
        split.setOther(3, 2, 0);
        split.split(9);
        assertEquals(0, split.amount(0));
        assertEquals(3, split.amount(1));
        assertEquals(3, split.amount(2));
        assertEquals(2, split.amount(3));
    }

    @Test
    void theBisectionEndsWithinTheBitLengthOfTheOffer() {
        LineLossSplit split = new LineLossSplit(2);
        int draw = 1_000_000_000;
        split.setConsumer(0, draw, draw, 0);
        split.setOther(1, Integer.MAX_VALUE, 9000);
        for (long offer : new long[] {Integer.MAX_VALUE, 4_000_000_000L}) {
            split.split(offer);
            assertEquals(draw, split.amount(0));
            assertEquals((offer - draw) / 10, split.amount(1));
            assertTrue(split.passes() <= Long.SIZE - Long.numberOfLeadingZeros(offer) + 2);
        }
    }

    @Test
    void aNearReceiverGetsItsFullDrawWhileAFarOnePays() {
        LineLossSplit split = new LineLossSplit(2);
        split.setConsumer(0, 10, 10, 0);
        split.setConsumer(1, 10, 10, 1000);
        split.split(21);
        assertEquals(10, split.amount(0));
        assertEquals(9, split.amount(1));
    }

    private static LineLossSplit mixed(int first, int second, int storage) {
        LineLossSplit split = new LineLossSplit(3);
        split.setConsumer(0, 10, 35, first);
        split.setConsumer(1, 20, 50, second);
        split.setOther(2, 15, storage);
        return split;
    }
}
