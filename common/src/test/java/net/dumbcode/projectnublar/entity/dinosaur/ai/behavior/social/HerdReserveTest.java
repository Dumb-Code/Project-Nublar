package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** The places that a herd holds for members which have not come back since a restart. */
class HerdReserveTest {
    private static final long START = 1_000_000;
    private static final long NONE = DinoGroup.UNSET;

    private final HerdReserve reserve = new HerdReserve();

    @BeforeEach
    void open() {
        this.reserve.open(START);
    }

    @Test
    void eachMemberThatComesBackTakesOnePlaceAndTheHighestNumberCounts() {
        this.reserve.memberIsBack(1, 5, NONE, START, START);
        assertEquals(4, this.reserve.places());
        this.reserve.memberIsBack(2, 5, NONE, START, START);
        assertEquals(3, this.reserve.places());
        // It was saved when the herd had 12.
        this.reserve.memberIsBack(3, 12, NONE, START, START);
        assertEquals(9, this.reserve.places());
        // It was saved when the herd had 4.
        this.reserve.memberIsBack(4, 4, NONE, START, START);
        assertEquals(8, this.reserve.places());
    }

    @Test
    void aNewcomerTakesNoneOfThem() {
        this.reserve.memberIsBack(1, 5, NONE, START, START);
        // Member 2 is a newcomer.
        this.reserve.memberIsBack(3, 5, NONE, START, START);
        assertEquals(3, this.reserve.places());
    }

    /** 4 of 12 are back and 2 of them die. */
    @Test
    void aMemberThatDiesBeforeTheRestIsBackIsNotReservedAgain() {
        for (int size = 1; size <= 4; size++) {
            this.reserve.memberIsBack(size, 12, NONE, START, START);
        }
        assertEquals(8, this.reserve.places());
        for (int size = 3; size <= 10; size++) {
            this.reserve.memberIsBack(size, 12, NONE, START + 100, START + 100);
        }
        assertEquals(0, this.reserve.places());
    }

    /** The tail of 2 and one of the head of 3 are back, and the tail splits off. */
    @Test
    void aPartThatSplitsOffBeforeTheRestIsBackIsNotReservedAgain() {
        for (int size = 1; size <= 3; size++) {
            this.reserve.memberIsBack(size, 5, NONE, START, START);
        }
        this.reserve.memberIsBack(2, 5, NONE, START + 100, START + 100);
        this.reserve.memberIsBack(3, 5, NONE, START + 100, START + 100);
        assertEquals(0, this.reserve.places());
    }

    @Test
    void aSavedTimeThatCannotBeCountsAsNow() {
        for (long time : new long[] {Long.MAX_VALUE, START + 1, -1, Long.MIN_VALUE + 1}) {
            HerdReserve damaged = new HerdReserve();
            damaged.open(START);
            damaged.memberIsBack(1, 12, time, START, START);
            assertEquals(START, damaged.since(), "since for " + time);
            damaged.endWhenOver(START + 71_999);
            assertEquals(11, damaged.places());
            damaged.endWhenOver(START + 72_000);
            assertEquals(0, damaged.places());
        }
    }

    @Test
    void whatNobodyTookIsFreeAfter72000TicksAndNoNumberReservesItAgain() {
        this.reserve.memberIsBack(1, 5, NONE, START + 10, START + 10);
        this.reserve.endWhenOver(START + 10 + 71_999);
        assertEquals(4, this.reserve.places());
        this.reserve.endWhenOver(START + 10 + 72_000);
        assertEquals(0, this.reserve.places());
        assertEquals(NONE, this.reserve.since());

        this.reserve.memberIsBack(2, 5, NONE, START + 80_000, START + 80_000);
        assertEquals(0, this.reserve.places());
    }

    @Test
    void theTimeGoesOnOverASecondRestart() {
        this.reserve.memberIsBack(1, 5, NONE, START, START);
        long since = this.reserve.since();
        assertEquals(START, since);

        HerdReserve second = new HerdReserve();
        second.open(START + 50_000);
        second.memberIsBack(1, 5, since, START + 50_000, START + 50_000);
        second.memberIsBack(2, 5, since, START + 50_000, START + 50_000);
        assertEquals(3, second.places());
        second.endWhenOver(START + 72_000);
        assertEquals(0, second.places());
    }

    /** A member that was away for long still names places that others gave free since. */
    @Test
    void aNumberWhoseTimeIsOverReservesNothing() {
        this.reserve.memberIsBack(1, 5, START - 72_000, START, START);
        assertEquals(0, this.reserve.places());
        this.reserve.memberIsBack(2, 3, NONE, START, START);
        assertEquals(1, this.reserve.places());
    }

    @Test
    void anOldSaveADamagedNumberAndAHerdThatWasNotMadeAgainReserveNothingMore() {
        this.reserve.memberIsBack(1, 0, NONE, START, START);
        this.reserve.memberIsBack(2, -7, NONE, START, START);
        assertEquals(0, this.reserve.places());
        this.reserve.memberIsBack(3, Integer.MAX_VALUE, NONE, START, START);
        assertEquals(9_997, this.reserve.places());

        HerdReserve other = new HerdReserve();
        other.memberIsBack(3, 12, NONE, START, START);
        assertEquals(0, other.places());
        assertFalse(other.isGathering(START));
    }

    @Test
    void theHerdGathersForTwentyTicks() {
        assertTrue(this.reserve.isGathering(START + 19));
        assertFalse(this.reserve.isGathering(START + 20));
    }

    @Test
    void ofTwoHerdsTheLaterTimeCounts() {
        this.reserve.memberIsBack(1, 3, NONE, START, START);
        HerdReserve other = new HerdReserve();
        other.open(START + 500);
        other.memberIsBack(1, 4, NONE, START + 500, START + 500);
        this.reserve.takeOver(other);
        assertEquals(5, this.reserve.places());
        assertEquals(START + 500, this.reserve.since());
    }

    /** All members of the other herd are back. The place that waits here has no more time by it. */
    @Test
    void aHerdInWhichNoPlaceWaitsGivesNoMoreTime() {
        this.reserve.memberIsBack(1, 3, NONE, START, START);
        HerdReserve complete = new HerdReserve();
        complete.open(START + 71_000);
        complete.memberIsBack(1, 2, NONE, START + 71_000, START + 71_000);
        complete.memberIsBack(2, 2, NONE, START + 71_000, START + 71_000);

        this.reserve.takeOver(complete);

        assertEquals(2, this.reserve.places());
        this.reserve.endWhenOver(START + 72_000);
        assertEquals(0, this.reserve.places());
    }

    /** And the other way round: the time is that of the places that wait. */
    @Test
    void aHerdInWhichNoPlaceWaitsTakesTheTimeOfTheOther() {
        HerdReserve complete = new HerdReserve();
        complete.open(START + 71_000);
        complete.memberIsBack(1, 1, NONE, START + 71_000, START + 71_000);
        this.reserve.memberIsBack(1, 3, NONE, START, START);

        complete.takeOver(this.reserve);

        assertEquals(START, complete.since());
    }

    @Test
    void aPlaceThatIsReleasedIsNotReservedAgainByTheSameNumber() {
        this.reserve.memberIsBack(1, 5, NONE, START, START);
        this.reserve.release(3);
        assertEquals(1, this.reserve.places());
        this.reserve.memberIsBack(2, 5, NONE, START, START);
        assertEquals(0, this.reserve.places());
        this.reserve.release(1);
        assertEquals(0, this.reserve.places());
    }
}
