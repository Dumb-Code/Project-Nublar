package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.entity.dinosaur.ai.util.Passage.Meeting;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.Passage.Side;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.Passage.Turn;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

class PassageTest {
    private static final BlockPos PLACE = new BlockPos(5, 64, 5);
    private static final BlockPos ELSEWHERE = new BlockPos(5, 64, 7);
    private static final int LOW_ID = 3;
    private static final int HIGH_ID = 8;
    private static final int THIRD_ID = 11;
    private static final int ORDER = 4;
    private static final double SHARE = 0.5;
    private static final double MASS = 1000;
    private static final boolean WAY_BACK = true;
    private static final boolean NO_WAY_BACK = false;

    private final Passage low = new Passage();
    private final Passage high = new Passage();

    /** A body in no greater need and no heavier than the other one, before the passage. */
    private static Side side(int id) {
        return new Side(id, ORDER, false, SHARE, MASS);
    }

    /** Checks who goes, whichever of the two settles it. */
    private static void assertGoesFirst(Side first, Side second) {
        assertGoesFirst(first, second, new Passage().settle(PLACE, first, second, null, 0));
        assertGoesFirst(first, second, new Passage().settle(PLACE, second, first, null, 0));
    }

    private static void assertGoesFirst(Side first, Side second, Meeting meeting) {
        assertEquals(Turn.GO, meeting.turnOf(first.id(), WAY_BACK, 1));
        assertEquals(Turn.BACK_OUT, meeting.turnOf(second.id(), WAY_BACK, 1));
        assertEquals(Turn.WAIT, meeting.turnOf(second.id(), NO_WAY_BACK, 1));
    }

    @Test
    void theOneInsideGoes() {
        Side inside = new Side(HIGH_ID, ORDER, true, 0.9, 10);
        Side hungryAndHeavy = new Side(LOW_ID, ORDER, false, 0.1, 5000);

        assertGoesFirst(inside, hungryAndHeavy);
    }

    @Test
    void thenTheOneInMoreNeed() {
        Side hungry = new Side(HIGH_ID, ORDER, false, 0.2, 10);
        Side heavy = new Side(LOW_ID, ORDER, false, 0.3, 5000);

        assertGoesFirst(hungry, heavy);
    }

    @Test
    void thenTheHeavier() {
        Side heavy = new Side(HIGH_ID, ORDER, false, SHARE, 1001);

        assertGoesFirst(heavy, side(LOW_ID));
    }

    @Test
    void thenTheLowerId() {
        assertGoesFirst(side(LOW_ID), side(HIGH_ID));
    }

    @Test
    void withBothInsideTheOneInMoreNeedGoes() {
        Side hungry = new Side(HIGH_ID, ORDER, true, 0.2, MASS);
        Side full = new Side(LOW_ID, ORDER, true, 0.9, MASS);

        assertGoesFirst(hungry, full);
    }

    @Test
    void itIsSettledOnceForAPlaceAndAnOrder() {
        Side winner = side(LOW_ID);
        Side loser = side(HIGH_ID);
        Meeting settled = low.settle(PLACE, winner, loser, high, 0);

        // The loser is starving now and stands inside, and it meets the winner one cell farther on.
        Side starving = new Side(HIGH_ID, ORDER, true, 0, 5000);
        assertSame(settled, low.settle(PLACE, winner, starving, high, 10));
        assertSame(settled, high.settle(PLACE.east(), starving, winner, low, 10));
        assertEquals(Turn.WAIT, settled.turnOf(HIGH_ID, NO_WAY_BACK, 10));

        // They touch again farther on in the passage.
        assertSame(settled, low.settle(ELSEWHERE, winner, starving, high, 10));
        assertSame(settled, high.settle(ELSEWHERE, starving, winner, low, 10));

        // Another animal, and another order of the loser: each is a meeting of its own.
        assertNotSame(settled, low.settle(ELSEWHERE, winner, side(THIRD_ID), new Passage(), 10));
        Side withNewOrder = new Side(HIGH_ID, ORDER + 1, true, 0, 5000);
        Meeting anew = high.settle(PLACE, withNewOrder, winner, low, 10);
        assertNotSame(settled, anew);
        assertEquals(Turn.GO, anew.turnOf(HIGH_ID, NO_WAY_BACK, 10));
    }

    @Test
    void whatIsSettledIsKnownToBothAndNothingElse() {
        Side first = side(LOW_ID);
        Side second = side(HIGH_ID);
        assertNull(low.known(PLACE, first, second, 0));
        Meeting settled = low.settle(PLACE, first, second.at(true), high, 0);

        assertEquals(Turn.GO, settled.turnOf(HIGH_ID, WAY_BACK, 0), "the one inside goes");
        assertSame(settled, low.known(PLACE, first, second, 10));
        assertSame(settled, high.known(PLACE, second, first, 10));
        assertNull(low.known(PLACE, first, side(THIRD_ID), 10));
    }

    @Test
    void afterThePassageWasClearTheSameTwoSettleAnew() {
        Meeting settled = low.settle(PLACE, side(LOW_ID), side(HIGH_ID), high, 0);
        settled.noteClear();

        Side starving = new Side(HIGH_ID, ORDER, false, 0, MASS);
        Meeting anew = high.settle(ELSEWHERE, starving, side(LOW_ID), low, 300);
        assertNotSame(settled, anew);
        assertSame(anew, low.settle(ELSEWHERE, side(LOW_ID), starving, high, 300));
        assertEquals(Turn.GO, anew.turnOf(HIGH_ID, WAY_BACK, 300));
    }

    @Test
    void theMeetingEndsForBothAfter100TicksInWhichNobodyGetsOn() {
        Meeting meeting = low.settle(PLACE, side(LOW_ID), side(HIGH_ID), high, 0);

        assertEquals(Turn.GO, meeting.turnOf(LOW_ID, NO_WAY_BACK, 99));
        assertEquals(Turn.WAIT, meeting.turnOf(HIGH_ID, NO_WAY_BACK, 99));
        assertEquals(Turn.END, meeting.turnOf(LOW_ID, NO_WAY_BACK, 100));
        assertEquals(Turn.END, meeting.turnOf(HIGH_ID, WAY_BACK, 100));
    }

    @Test
    void aWayBackThatGetsOnIsNeverTimedOut() {
        Meeting meeting = low.settle(PLACE, side(LOW_ID), side(HIGH_ID), high, 0);
        for (int tick = 1; tick <= 500; tick++) {
            meeting.noteWay(tick);
        }

        assertFalse(meeting.isOver(599));
        assertTrue(meeting.isOver(600));
    }

    @Test
    void aMeetingThatIsOverStaysOverForTheOrder() {
        Meeting meeting = low.settle(PLACE, side(LOW_ID), side(HIGH_ID), high, 0);
        meeting.noteWay(100);

        assertTrue(meeting.isOver(100));
        assertSame(meeting, high.settle(PLACE, side(HIGH_ID), side(LOW_ID), low, 150));
        meeting.notePassed(150);
        assertTrue(meeting.isOver(150), "the two went past each other after the end");
    }

    /** The one that waited in vain comes to its next try, and a third animal stands there now. */
    @Test
    void whereAMeetingIsOverAThirdAnimalIsWaitedForAnew() {
        Meeting over = low.settle(PLACE, side(LOW_ID), side(HIGH_ID), high, 0);
        Meeting withThird = low.settle(PLACE, side(LOW_ID), side(THIRD_ID), new Passage(), 150);

        assertNotSame(over, withThird);
        assertEquals(Turn.GO, withThird.turnOf(LOW_ID, NO_WAY_BACK, 249));
        assertEquals(Turn.END, withThird.turnOf(LOW_ID, NO_WAY_BACK, 250));
    }

    /** The one that lost in the first passage is inside the second one, so it goes there. */
    @Test
    void twoThatPassedEachOtherSettleAnewAtTheNextPassage() {
        Meeting first = low.settle(PLACE, side(LOW_ID), side(HIGH_ID), high, 0);
        first.notePassed(20);

        Side inside = side(HIGH_ID).at(true);
        assertNull(high.known(ELSEWHERE, inside, side(LOW_ID), 300));
        Meeting next = high.settle(ELSEWHERE, inside, side(LOW_ID), low, 300);
        assertNotSame(first, next);
        assertEquals(Turn.GO, next.turnOf(HIGH_ID, WAY_BACK, 300));
        assertSame(next, low.settle(ELSEWHERE.east(), side(LOW_ID), inside, high, 310));
    }

    /** They come back to it: what they settled there stands, and they wait as long as before. */
    @Test
    void twoThatPassedEachOtherNeverSettleItAgainAtTheSamePassage() {
        Meeting meeting = low.settle(PLACE, side(LOW_ID), side(HIGH_ID), high, 0);
        meeting.notePassed(20);

        Side inside = side(HIGH_ID).at(true);
        assertSame(meeting, high.settle(PLACE.east(), inside, side(LOW_ID), low, 300));
        assertEquals(Turn.GO, meeting.turnOf(LOW_ID, WAY_BACK, 399));
        assertTrue(meeting.isOver(400));
    }

    /** The two settle it from afar, and stand somewhere else when it ends. */
    @Test
    void aMeetingEndsWhereTheTwoMetLast() {
        Meeting meeting = low.settle(PLACE, side(LOW_ID), side(HIGH_ID), high, 0);
        assertSame(meeting, high.settle(ELSEWHERE, side(HIGH_ID), side(LOW_ID), low, 50));

        assertSame(meeting, low.settle(ELSEWHERE, side(LOW_ID), side(HIGH_ID), high, 100));
        assertNotSame(meeting, low.settle(PLACE.west(), side(LOW_ID), side(HIGH_ID), high, 100));
    }

    @Test
    void whoGetsOnKeepsAllItsMeetingsGoing() {
        Meeting one = low.settle(PLACE, side(LOW_ID), side(HIGH_ID), high, 0);
        Meeting other = low.settle(PLACE, side(LOW_ID), side(THIRD_ID), new Passage(), 0);
        low.noteWay(60);

        assertFalse(one.isOver(159));
        assertFalse(other.isOver(159));
        assertTrue(one.isOver(160));
    }

    @Test
    void aBodyWithNoOrderIsWaitedForAsLongAndNobodyBacksOutForIt() {
        Side player = new Side(HIGH_ID, Passage.NO_ORDER, false, 1, 70);
        Meeting meeting = low.settle(PLACE, side(LOW_ID), player, null, 0);

        assertEquals(Turn.WAIT, meeting.turnOf(LOW_ID, WAY_BACK, 99));
        assertEquals(Turn.END, meeting.turnOf(LOW_ID, WAY_BACK, 100));
    }
}
