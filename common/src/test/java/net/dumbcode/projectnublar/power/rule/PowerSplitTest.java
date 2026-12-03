package net.dumbcode.projectnublar.power.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import org.junit.jupiter.api.Test;

/**
 * The split of one tick's energy (F1.11 decision 7): the running consumers' rated draw, then the
 * other energy blocks, then the consumer buffers; the generator keeps the rest.
 */
class PowerSplitTest {

    private static final int MACHINE_DRAW = 20;
    private static final int EMPTY_MACHINE_ROOM = 6_000;

    @Test
    void runningConsumersGetTheirDrawFirst() {
        PowerSplit split = new PowerSplit(3, 1);
        split.setConsumer(0, MACHINE_DRAW, EMPTY_MACHINE_ROOM);
        split.setConsumer(1, MACHINE_DRAW, EMPTY_MACHINE_ROOM);
        // An idle machine with an empty buffer: no draw, only room.
        split.setConsumer(2, 0, EMPTY_MACHINE_ROOM);
        split.setOther(0, 350);

        long kept = split.split(2L * MACHINE_DRAW);

        assertEquals(MACHINE_DRAW, split.consumerAmount(0));
        assertEquals(MACHINE_DRAW, split.consumerAmount(1));
        assertEquals(0, split.consumerAmount(2));
        assertEquals(0, split.otherAmount(0));
        assertEquals(0L, kept);
    }

    @Test
    void otherBlocksComeNext() {
        PowerSplit split = new PowerSplit(2, 1);
        split.setConsumer(0, MACHINE_DRAW, EMPTY_MACHINE_ROOM);
        split.setConsumer(1, MACHINE_DRAW, EMPTY_MACHINE_ROOM);
        split.setOther(0, 100);

        split.split(100L);
        assertEquals(MACHINE_DRAW, split.consumerAmount(0));
        assertEquals(MACHINE_DRAW, split.consumerAmount(1));
        assertEquals(60, split.otherAmount(0));

        split.split(200L);
        assertEquals(100, split.otherAmount(0));
        assertEquals(MACHINE_DRAW + 30, split.consumerAmount(0));
        assertEquals(MACHINE_DRAW + 30, split.consumerAmount(1));
    }

    @Test
    void buffersChargeBeforeTheGeneratorKeepsAnything() {
        PowerSplit split = new PowerSplit(2, 0);
        split.setConsumer(0, MACHINE_DRAW, 100);
        split.setConsumer(1, 0, 50);

        assertEquals(0L, split.split(150L));
        assertEquals(100, split.consumerAmount(0));
        assertEquals(50, split.consumerAmount(1));

        assertEquals(50L, split.split(200L));
        assertEquals(100, split.consumerAmount(0));
        assertEquals(50, split.consumerAmount(1));
    }

    @Test
    void theDrawShareCountsAgainstTheBufferRoom() {
        PowerSplit split = new PowerSplit(1, 0);
        // A nearly full buffer: its draw still comes first, and its room takes nothing more.
        split.setConsumer(0, MACHINE_DRAW, 10);

        assertEquals(80L, split.split(100L));
        assertEquals(MACHINE_DRAW, split.consumerAmount(0));
    }

    @Test
    void aShortSupplyIsSharedEvenly() {
        PowerSplit split = new PowerSplit(3, 0);
        split.setConsumer(0, 50, 0);
        split.setConsumer(1, 50, 0);
        split.setConsumer(2, 50, 0);

        split.split(90L);
        assertEquals(30, split.consumerAmount(0));
        assertEquals(30, split.consumerAmount(1));
        assertEquals(30, split.consumerAmount(2));

        // 100 does not divide by 3: the shares differ by 1 FE at most.
        split.split(100L);
        assertEquals(34, split.consumerAmount(0));
        assertEquals(33, split.consumerAmount(1));
        assertEquals(33, split.consumerAmount(2));

        // What one cannot take goes to the next.
        split.setConsumer(0, 10, 0);
        split.split(90L);
        assertEquals(10, split.consumerAmount(0));
        assertEquals(40, split.consumerAmount(1));
        assertEquals(40, split.consumerAmount(2));
    }

    @Test
    void theAmountsNeverPassTheOffer() {
        Random random = new Random(11L);
        for (int round = 0; round < 500; round++) {
            int consumers = random.nextInt(6);
            int others = random.nextInt(4);
            PowerSplit split = new PowerSplit(consumers, others);
            long wanted = 0L;
            for (int i = 0; i < consumers; i++) {
                int draw = random.nextInt(120);
                int room = random.nextInt(300);
                split.setConsumer(i, draw, room);
                wanted += Math.max(draw, room);
            }
            for (int i = 0; i < others; i++) {
                int room = random.nextInt(400);
                split.setOther(i, room);
                wanted += room;
            }
            long offer = random.nextInt(1_500);

            long kept = split.split(offer);

            long given = 0L;
            for (int i = 0; i < consumers; i++) {
                given += split.consumerAmount(i);
            }
            for (int i = 0; i < others; i++) {
                given += split.otherAmount(i);
            }
            assertTrue(given <= offer, "round " + round + " gave " + given + " of " + offer);
            assertEquals(offer, given + kept, "round " + round);
            assertEquals(Math.min(offer, wanted), given, "round " + round);
        }
    }

    @Test
    void aBadValueThrows() {
        PowerSplit split = new PowerSplit(1, 1);
        assertThrows(IllegalArgumentException.class, () -> new PowerSplit(-1, 0));
        assertThrows(IllegalArgumentException.class, () -> split.setConsumer(0, -1, 10));
        assertThrows(IllegalArgumentException.class, () -> split.setConsumer(0, 10, -1));
        assertThrows(IllegalArgumentException.class, () -> split.setOther(0, -1));
        assertThrows(IllegalArgumentException.class, () -> split.split(-1L));
        assertThrows(IndexOutOfBoundsException.class, () -> split.setConsumer(1, 10, 10));
        assertThrows(IndexOutOfBoundsException.class, () -> split.otherAmount(1));
    }
}
