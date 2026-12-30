package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

class QueueWaitTest {
    private static final int ORDER = 4;
    private static final int OTHER_ID = 8;
    private static final int THIRD_ID = 11;
    private static final Vec3 HERE = new Vec3(5.5, 64, 5.5);
    private static final Vec3 BEFORE_IT = new Vec3(8.5, 64, 5.5);

    private final QueueWait queue = new QueueWait();

    /** The time of the last tick in which the animal waited. */
    private long now;

    /** Lets the animal wait for some ticks before a body that stands. */
    private void stand(int ticks, int otherId, Vec3 otherAt) {
        for (int i = 0; i < ticks; i++) {
            this.now++;
            this.queue.look(ORDER, HERE, otherId, otherAt);
            this.queue.count(this.now);
        }
    }

    private boolean isOver(int otherId, Vec3 otherAt) {
        return this.queue.isOver(ORDER, HERE, otherId, otherAt);
    }

    @Test
    void aQueueThatStandsStillEndsTheWaitAfter200Ticks() {
        this.stand(199, OTHER_ID, BEFORE_IT);
        assertFalse(this.isOver(OTHER_ID, BEFORE_IT));

        this.stand(1, OTHER_ID, BEFORE_IT);
        assertTrue(this.isOver(OTHER_ID, BEFORE_IT));
        assertTrue(this.isOver(OTHER_ID, BEFORE_IT.add(0.9, 0, 0)), "that is no whole block");
    }

    @Test
    void whenTheOneInTheWayGetsOnByABlockTheWaitBeginsAnew() {
        this.stand(200, OTHER_ID, BEFORE_IT);
        Vec3 fartherOn = BEFORE_IT.add(1, 0, 0);
        assertFalse(this.isOver(OTHER_ID, fartherOn));

        this.stand(199, OTHER_ID, fartherOn);
        assertFalse(this.isOver(OTHER_ID, fartherOn));
        this.stand(1, OTHER_ID, fartherOn);
        assertTrue(this.isOver(OTHER_ID, fartherOn));
    }

    @Test
    void whenAnotherOneIsInTheWayTheWaitBeginsAnew() {
        this.stand(200, OTHER_ID, BEFORE_IT);
        assertFalse(this.isOver(THIRD_ID, BEFORE_IT));

        this.stand(199, THIRD_ID, BEFORE_IT);
        assertFalse(this.isOver(THIRD_ID, BEFORE_IT));
        this.stand(1, THIRD_ID, BEFORE_IT);
        assertTrue(this.isOver(THIRD_ID, BEFORE_IT));
    }

    /** Each 100 ticks another one stands there, and that goes on for ever. */
    @Test
    void allWaitsAtOnePlaceTogetherEndAfter1200Ticks() {
        for (int id = 1; id <= 11; id++) {
            this.stand(100, id, BEFORE_IT);
            assertFalse(this.isOver(id, BEFORE_IT), "after " + this.now + " ticks");
        }
        this.stand(99, OTHER_ID, BEFORE_IT);
        assertFalse(this.isOver(THIRD_ID, BEFORE_IT));

        this.stand(1, OTHER_ID, BEFORE_IT);
        assertTrue(this.isOver(OTHER_ID, BEFORE_IT));
        assertTrue(this.isOver(THIRD_ID, BEFORE_IT), "the next one has no time of its own");
    }

    @Test
    void anotherPlaceAndAnotherOrderHaveTheirOwnTime() {
        this.stand(1200, OTHER_ID, BEFORE_IT);

        assertTrue(this.queue.isOver(ORDER, HERE.add(1.9, 0, 0), OTHER_ID, BEFORE_IT));
        assertFalse(this.queue.isOver(ORDER, HERE.add(2, 0, 0), OTHER_ID, BEFORE_IT));
        assertFalse(this.queue.isOver(ORDER + 1, HERE, OTHER_ID, BEFORE_IT));
    }

    @Test
    void moreThanOneCallInATickCountsOnce() {
        for (int i = 0; i < 200; i++) {
            this.queue.look(ORDER, HERE, OTHER_ID, BEFORE_IT);
            this.queue.count(1);
        }

        assertFalse(this.isOver(OTHER_ID, BEFORE_IT));
    }

    @Test
    void onlyTheSameOneGotOn() {
        assertFalse(this.queue.look(ORDER, HERE, OTHER_ID, BEFORE_IT), "it came just now");
        assertFalse(this.queue.look(ORDER, HERE, OTHER_ID, BEFORE_IT.add(0.9, 0, 0)));
        assertTrue(this.queue.look(ORDER, HERE, OTHER_ID, BEFORE_IT.add(1, 0, 0)));
        assertFalse(this.queue.look(ORDER, HERE, OTHER_ID, BEFORE_IT.add(1, 0, 0)));
        assertFalse(this.queue.look(ORDER, HERE, THIRD_ID, BEFORE_IT.add(4, 0, 0)));
    }
}
