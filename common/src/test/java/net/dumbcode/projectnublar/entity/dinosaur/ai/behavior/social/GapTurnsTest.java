package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;
import net.dumbcode.projectnublar.api.dinosaur.BodySpine;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.GapTurns.Claim;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.GapTurns.Gap;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.GapTurns.InLane;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.GapTurns.Lane;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.GapTurns.Leader;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.GapTurns.Place;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.GapTurns.Turn;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.GapTurns.Visit;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.LevelBodies.Body;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

class GapTurnsTest {
    private static final double LIGHT = 400;
    private static final double HEAVY = 6000;
    private static final UUID WALKER = new UUID(0, 1);
    private static final UUID SLEEPER = new UUID(0, 2);

    /** Two leaders alike: the herd that has the turn keeps it. */
    private static final Function<DinoGroup, Leader> LEADERS = herd -> new Leader(HEAVY, 1);

    private final DinoGroup herd = new DinoGroup(6);
    private final DinoGroup other = new DinoGroup(6);
    private final Turn turn = new Turn();

    private static Claim outside(DinoGroup herd, double leaderKg, int leaderId) {
        return new Claim(herd, leaderKg, leaderId, false, false, 0);
    }

    private static Claim inside(DinoGroup herd, double leaderKg, int leaderId, boolean getsOn) {
        return new Claim(herd, leaderKg, leaderId, true, getsOn, 0);
    }

    @Test
    void theHerdInTheGapKeepsIt() {
        Claim heavier = outside(this.other, HEAVY, 1);
        this.turn.settle(0, List.of(inside(this.herd, LIGHT, 2, true), heavier));
        assertSame(this.herd, this.turn.first());

        // Between two members nobody is in the gap.
        this.turn.settle(5, List.of(outside(this.herd, LIGHT, 2), heavier));
        assertSame(this.herd, this.turn.first());

        // The last one is through.
        this.turn.settle(10, List.of(heavier));
        assertSame(this.other, this.turn.first());
        this.turn.settle(15, List.of());
        assertNull(this.turn.first());
    }

    @Test
    void theHerdThatIsInTheGapWhenTheOtherOneComesGoesFirst() {
        this.turn.settle(
                0, List.of(outside(this.other, HEAVY, 1), inside(this.herd, LIGHT, 2, true)));
        assertSame(this.herd, this.turn.first());
    }

    @Test
    void withNobodyInsideTheHeavierLeaderGoesFirstThenTheLowerId() {
        Claim light = outside(this.herd, LIGHT, 1);
        this.turn.settle(0, List.of(light));
        assertSame(this.herd, this.turn.first());
        // The heavier one comes later, and nobody has gone in yet.
        this.turn.settle(5, List.of(light, outside(this.other, HEAVY, 2)));
        assertSame(this.other, this.turn.first());

        Turn equal = new Turn();
        equal.settle(0, List.of(outside(this.herd, HEAVY, 8), outside(this.other, HEAVY, 7)));
        assertSame(this.other, equal.first());
    }

    @Test
    void afterTwoHundredTicksWithNoProgressTheOrderChanges() {
        Claim waiting = outside(this.other, LIGHT, 2);
        this.turn.settle(0, List.of(inside(this.herd, HEAVY, 1, true), waiting));
        List<Claim> held = List.of(inside(this.herd, HEAVY, 1, false), waiting);
        for (int now = 5; now < 200; now += 5) {
            this.turn.settle(now, held);
            assertSame(this.herd, this.turn.first());
        }
        this.turn.settle(200, held);
        assertSame(this.other, this.turn.first());

        // The herd in the gap does not take the turn back, although it is heavier too.
        for (int now = 205; now < 400; now += 5) {
            this.turn.settle(now, held);
            assertSame(this.other, this.turn.first());
        }
        this.turn.settle(400, held);
        assertSame(this.herd, this.turn.first());
    }

    /** It stops for a moment on its way out: the herd whose turn it is now still waits. */
    @Test
    void whoStopsOnItsWayOutHoldsTheNextHerdForAHundredTicks() {
        Visit leaving = new Visit();
        this.count(leaving, 0, true, 0);
        for (int now = 5; now < 100; now += 5) {
            this.count(leaving, 2, false, now);
            assertEquals(2, leaving.leavingBlocks(), "tick " + now);
        }
        this.count(leaving, 2, false, 100);
        assertEquals(Double.POSITIVE_INFINITY, leaving.leavingBlocks());

        // It walks again. One that sleeps nearer to the gap does not count.
        this.count(leaving, 5, true, 105);
        leaving.countOut(SLEEPER, 1, false, 105);
        assertEquals(5, leaving.leavingBlocks());
    }

    /** A leader 5 blocks before the gap goes in when the last one of the other herd is past it. */
    @Test
    void theNextHerdGoesWhenTheLastOneIsPast() {
        Gap gap = new Gap();
        this.count(gap.visitOf(this.herd), 0, true, 0);
        gap.settleTurn(0, LEADERS);
        gap.visitOf(this.other).ask(5, 4);
        this.count(gap.visitOf(this.herd), 0, true, 5);
        gap.settleTurn(5, LEADERS);
        assertSame(this.herd, gap.comingOut(this.other));
        // It would walk 1 block more to the line, but somebody comes out.
        assertTrue(gap.stopsLeader(this.other, 4, 5));

        // The last one has left the gap: it is the turn of the other herd, and that one waits.
        gap.visitOf(this.other).ask(10, 4);
        this.count(gap.visitOf(this.herd), 4, true, 10);
        gap.settleTurn(10, LEADERS);
        assertFalse(gap.mayEnter(this.other, 5));
        assertTrue(gap.stopsLeader(this.other, 4, 5));
        assertSame(this.herd, gap.comingOut(this.other));
        assertEquals(4, gap.laneStart(this.other));

        gap.visitOf(this.other).ask(15, 4);
        this.count(gap.visitOf(this.herd), 5.5, true, 15);
        gap.settleTurn(15, LEADERS);
        assertTrue(gap.mayEnter(this.other, 5));
        // A mate 10 blocks behind the leader still stays aside.
        assertFalse(gap.mayEnter(this.other, 10));
    }

    /**
     * The second herd gets the turn, and one of the first herd walks to and fro right behind the
     * gap. The time of the second herd does not run while it waits for that one, but it begins
     * after 300 ticks at the latest.
     */
    @Test
    void theTimeOfAHerdBeginsWhenTheWayOutIsFreeOrAfterThreeHundredTicks() {
        Gap gap = new Gap();
        int turnTick = 0;
        int now = 0;
        for (; now < 1000 && (turnTick == 0 || !gap.mayEnter(this.herd, 5)); now += 5) {
            if (now > 0) {
                gap.visitOf(this.other).ask(now, 4);
            }
            // It stands in the gap until the order changes.
            this.count(
                    gap.visitOf(this.herd), turnTick == 0 ? 0 : 2, now == 0 || turnTick > 0, now);
            gap.visitOf(this.herd).noteMember(now);
            gap.settleTurn(now, LEADERS);
            if (!gap.mayEnter(this.other, 5)) {
                gap.visitOf(this.other).noteRefused(now);
            }
            if (turnTick == 0 && gap.comingOut(this.herd) == this.other) {
                turnTick = now;
            }
        }
        assertEquals(200, turnTick, 5);
        assertEquals(500, now - turnTick, 5);
    }

    /**
     * The first herd is through and grazes. One of it walks to and fro right behind the gap, and
     * nobody of it wants to come through again. So no other turn ends the wait of the second herd.
     */
    @Test
    void whoWalksToAndFroBehindTheGapDoesNotHoldTheNextHerdForGood() {
        Gap gap = new Gap();
        this.count(gap.visitOf(this.herd), 0, true, 0);
        gap.settleTurn(0, LEADERS);
        int now = 0;
        while (now < 1000 && !(now > 0 && gap.mayEnter(this.other, 5))) {
            now += 5;
            gap.visitOf(this.other).ask(now, 4);
            this.count(gap.visitOf(this.herd), now % 10 == 0 ? 2 : 1, true, now);
            gap.settleTurn(now, LEADERS);
        }
        assertEquals(310, now, 5);
    }

    /** Its herd is through and grazes there. Each 100 ticks it touches the gap once more. */
    @Test
    void whoTouchesTheGapAgainAndAgainDoesNotHoldTheNextHerdForGood() {
        Gap gap = new Gap();
        this.count(gap.visitOf(this.herd), 0, true, 0);
        gap.settleTurn(0, LEADERS);
        int now = 0;
        while (now < 1000 && !(now > 0 && gap.mayEnter(this.other, 5))) {
            now += 5;
            gap.visitOf(this.other).ask(now, 4);
            this.count(
                    gap.visitOf(this.herd), now % 100 == 0 ? 0 : now % 10 == 0 ? 2 : 1, true, now);
            gap.settleTurn(now, LEADERS);
        }
        assertEquals(310, now, 5);
        this.count(gap.visitOf(this.herd), 0, true, now + 5);
        assertFalse(gap.mayEnter(this.other, 5), "while it is in the gap");
    }

    /** One that walks 0.03 blocks per tick is on its way out for as long as it gets on. */
    @Test
    void whoWalksOutSlowlyHoldsTheNextHerdUntilItIsPast() {
        Visit leaving = new Visit();
        this.count(leaving, 0, true, 0);
        for (int now = 5; now <= 600; now += 5) {
            this.count(leaving, 0.03 * now, true, now);
            assertEquals(0.03 * now, leaving.leavingBlocks(), 1.0E-9, "tick " + now);
        }
    }

    /** The gap ends at x = 53, and the leader walks on to the west. */
    @Test
    void theEdgeOfTheGapIsNotAheadOfALeaderThatHasComeOut() {
        Vec3 edge = new Vec3(53, 0, 57);
        Vec3 next = new Vec3(52, 0, 57);
        assertTrue(GapTurns.isPast(new Vec3(52.7, 0, 57.1), edge, next));
        assertFalse(GapTurns.isPast(new Vec3(53.3, 0, 57.1), edge, next));

        // The way in turns at the edge: one that stands beside it still has it ahead.
        Vec3 inside = new Vec3(54, 0, 57);
        assertFalse(GapTurns.isPast(new Vec3(52.7, 0, 60), edge, inside));
    }

    /**
     * The gap ends at x = 53, where the path turns by 45 degrees to the south. The leader has come
     * out 0.1 blocks and walks 0.3 beside its path, on the outer side of the turn.
     */
    @Test
    void aLeaderThatComesOutOnTheOuterSideOfATurnIsPastTheEdge() {
        Vec3 inside = new Vec3(54, 0, 57);
        Vec3 edge = new Vec3(53, 0, 57);
        Vec3 next = new Vec3(52, 0, 58);
        Vec3 out = new Vec3(52.9, 0, 56.7);
        assertFalse(GapTurns.isPast(out, edge, next), "by the way behind the turn");
        assertTrue(GapTurns.isOutBeside(out, inside, edge));
        assertFalse(GapTurns.isOutBeside(new Vec3(53.1, 0, 56.7), inside, edge), "still in it");
        assertFalse(GapTurns.isOutBeside(new Vec3(52.9, 0, 55), inside, edge), "far beside it");
    }

    /**
     * The wide places of the first gap reach over the middle of the second one, 3 blocks beside it.
     * A path between the two joins them. Then no cell points to the second gap any more: two herds
     * could each have the turn at one place.
     */
    @Test
    void afterTwoGapsBecomeOneEachOfTheirCellsBelongsToIt() {
        GapTurns turns = new GapTurns();
        Gap first = turns.gapWith(List.of(narrow(0.5, 0.5, 3)));
        Gap second = turns.gapWith(List.of(narrow(3.5, 0.5, 2)));
        assertNotSame(first, second);
        assertSame(first, turns.gapWith(List.of(narrow(0.5, 1.2, 3))));
        assertSame(first, turns.gapAt(3.5, 64, 0.5), "the middle of the second gap");
        assertSame(second, turns.gapAt(5.5, 64, 0.5), "its far side");

        assertSame(first, turns.gapWith(List.of(narrow(2, 0.5, 1))));

        for (double x = -2.5; x < 6; x++) {
            assertSame(first, turns.gapAt(x, 64, 0.5), "x " + x);
        }
    }

    /** A passage through a hill, and one right above it: herds find both again and again. */
    @Test
    void twoGapsOnTwoFloorsKeepTheirCells() throws ReflectiveOperationException {
        GapTurns turns = new GapTurns();
        List<Place> low = List.of(new Place(new Vec3(0.5, 64, 0.5), 0, 1, 2));
        List<Place> high = List.of(new Place(new Vec3(0.5, 72, 0.5), 0, 1, 2));
        Gap lower = turns.gapWith(low);
        Gap upper = turns.gapWith(high);
        assertNotSame(lower, upper);
        for (int look = 0; look < 100; look++) {
            assertSame(lower, turns.gapWith(low));
            assertSame(upper, turns.gapWith(high));
            assertSame(lower, turns.gapAt(0.5, 64, 0.5), "the lower floor");
            assertSame(upper, turns.gapAt(0.5, 72, 0.5), "the upper floor");
        }
        assertNull(turns.gapAt(0.5, 68, 0.5), "between the floors");
        assertEquals(1, countPlaces(lower));
        assertEquals(1, countPlaces(upper));
    }

    /** Each of the two reaches over the middle of the other one, so it takes cells from it. */
    @Test
    void twoWideGapsBesideEachOtherNoteEachPlaceOnce() throws ReflectiveOperationException {
        GapTurns turns = new GapTurns();
        Gap first = turns.gapWith(List.of(narrow(0.5, 0.5, 3)));
        Gap second = turns.gapWith(List.of(narrow(3.5, 0.5, 3)));
        assertNotSame(first, second);
        for (int look = 0; look < 100; look++) {
            assertSame(first, turns.gapWith(List.of(narrow(0.5, 0.5, 3))));
            assertSame(second, turns.gapWith(List.of(narrow(3.5, 0.5, 3))));
        }
        assertEquals(1, countPlaces(first));
        assertEquals(1, countPlaces(second));
    }

    private static int countPlaces(Gap gap) throws ReflectiveOperationException {
        Field places = Gap.class.getDeclaredField("places");
        places.setAccessible(true);
        return ((List<?>) places.get(gap)).size();
    }

    /** A place of a way to the south, as wide to each side as {@code reach}. */
    private static Place narrow(double x, double z, double reach) {
        return new Place(new Vec3(x, 64, z), 0, 1, reach);
    }

    /** One look at an animal so many blocks behind the gap, or in it. */
    private void count(Visit visit, double blocks, boolean isWalking, int now) {
        visit.startCount();
        if (blocks > 0) {
            visit.countOut(WALKER, blocks, isWalking, now);
        } else {
            visit.countInside(WALKER, isWalking, now);
        }
    }

    /**
     * The last one of the first herd walks into the gap and falls asleep there. The order changes
     * after 200 ticks, and the other herd does not wait for the sleeper then.
     */
    @Test
    void whoStaysInTheGapForGoodDoesNotHoldTheNextHerd() {
        Visit sleeper = new Visit();
        Visit waiting = new Visit();
        for (int now = 0; now <= 200; now += 5) {
            this.count(sleeper, 0, now == 0, now);
            sleeper.noteComing(1);
            waiting.noteComing(2);
            this.settle(now, sleeper, waiting);
            assertSame(now < 200 ? this.herd : this.other, this.turn.first(), "tick " + now);
        }
        assertEquals(Double.POSITIVE_INFINITY, sleeper.leavingBlocks());
    }

    /**
     * Both leaders are through, each on its own side, and members of both herds still come. No
     * leader asks any more, and they go one herd after the other all the same.
     */
    @Test
    void twoHerdsWhoseLeadersAreThroughGoOneAfterTheOther() {
        Visit first = new Visit();
        Visit second = new Visit();
        int now = 0;
        for (int coming = 3; coming > 0; coming--) {
            // Each one takes 100 ticks, and the next one walks into the gap behind it.
            for (int i = 0; i < 20; i++, now += 5) {
                this.count(first, 0, true, now);
                first.noteComing(coming);
                second.noteComing(3);
                this.settle(now, first, second);
                assertSame(this.herd, this.turn.first(), "tick " + now);
            }
        }
        // The last one has come out.
        this.count(first, 1, true, now);
        first.noteComing(0);
        this.settle(now, first, second);
        assertSame(this.other, this.turn.first());
    }

    /** The journey of a herd ends while two members still stand before the gap. */
    @Test
    void aLateMemberComesAlsoAfterTheJourneyUntilItIsThroughOrTheNextOneBegins() {
        List<UUID> members = List.of(WALKER, SLEEPER);
        this.herd.startJourney(JourneyPolicy.Kind.ROAM, 60, 64, 0, members, 0);
        this.herd.trail().record(0, 64, 0);
        Visit visit = new Visit();
        assertFalse(visit.isExpected(this.herd, WALKER, false));
        visit.leaderIsInside(this.herd, 0);
        assertTrue(visit.isExpected(this.herd, WALKER, false));
        assertTrue(visit.isExpected(this.herd, SLEEPER, false));

        this.herd.endJourney(60, 64, 0);
        this.herd.journey().noteLate(List.of(WALKER), 0);
        assertTrue(visit.isExpected(this.herd, WALKER, false));
        assertFalse(visit.isExpected(this.herd, WALKER, true), "it sleeps");
        assertFalse(visit.isExpected(this.herd, SLEEPER, false));
        this.herd.journey().followLate(WALKER, true, false);
        assertFalse(visit.isExpected(this.herd, WALKER, false));

        this.herd.journey().noteLate(List.of(WALKER), 0);
        this.herd.startJourney(JourneyPolicy.Kind.ROAM, 0, 64, 0, members, 1_000);
        assertFalse(visit.isExpected(this.herd, WALKER, false));
    }

    /** One look at the turn, as the gap does it: a herd that is through asks for nothing. */
    private void settle(int now, Visit first, Visit second) {
        List<Claim> claims = new ArrayList<>();
        if (first.wantsThrough(now)) {
            claims.add(first.claim(this.herd, HEAVY, 1, now));
        }
        if (second.wantsThrough(now)) {
            claims.add(second.claim(this.other, LIGHT, 2, now));
        }
        this.turn.settle(now, claims);
    }

    /**
     * Both leaders are through, and one of the other herd steps back into the gap. Only members of
     * the herd with the turn come to it: they look whose turn it is too, else it would never end.
     */
    @Test
    void aMemberLooksWhoseTurnItIsAlsoWhenItsOwnHerdHasIt() {
        Gap gap = new Gap();
        for (int now = 0; now < 10; now++) {
            if (now > 0) {
                this.count(gap.visitOf(this.other), 0, false, now);
            }
            boolean looks = gap.memberComes(this.herd, now);
            assertEquals(now % 5 == 0, looks, "tick " + now);
            if (looks) {
                gap.settleTurn(now, LEADERS);
            }
            assertEquals(now < 5, gap.mayEnter(this.herd, 5), "tick " + now);
        }
    }

    /** Its chest was in the opening on its own side: it holds the other herd only after that. */
    @Test
    void whoStepsBackFromTheOpeningDoesNotComeOutWhileItsLeaderAsks() {
        Body body = this.body(-5, 0);
        Visit visit = new Visit();
        this.count(visit, 0, true, 0);
        visit.ask(0, 2);
        assertFalse(visit.hasComeOut(body, 10));
        assertTrue(visit.hasComeOut(body, 11));
    }

    @Test
    void aHerdThatGetsOnKeepsItsTurnHoweverLongItIs() {
        List<Claim> claims =
                List.of(inside(this.herd, LIGHT, 1, true), outside(this.other, HEAVY, 2));
        for (int now = 0; now < 1000; now += 5) {
            this.turn.settle(now, claims);
            assertSame(this.herd, this.turn.first());
        }
    }

    /**
     * The light leader walks twice as fast, so it is the first at the line 3 blocks before the gap.
     * The heavy one is on its way, and the turn is its own.
     */
    @Test
    void aLighterLeaderThatComesToTheLineFirstDoesNotTakeTheTurn() {
        Visit light = new Visit();
        Visit heavy = new Visit();
        for (int now = 0; now < 120; now += 5) {
            double lightBlocks = Math.max(2.9, 5.5 - 0.088 * now);
            this.look(light, this.herd, lightBlocks, now, light, heavy);
            this.look(heavy, this.other, 5.2 - 0.045 * now, now, light, heavy);
            assertSame(this.other, this.turn.first(), "tick " + now);
        }
    }

    /** A leader that had the turn when it came to the line goes in: nobody takes the turn then. */
    @Test
    void aLeaderThatHasPassedTheLineKeepsItsTurn() {
        Visit light = new Visit();
        Visit heavy = new Visit();
        light.ask(0, 2.9);
        this.turn.settle(0, List.of(light.claim(this.herd, LIGHT, 2, 0)));
        light.passLine(true, 2.9);
        this.look(heavy, this.other, 5.9, 5, light, heavy);
        assertSame(this.herd, this.turn.first());
    }

    /** One look of a leader, as the gap does it. */
    private void look(
            Visit visit, DinoGroup asker, double blocks, int now, Visit light, Visit heavy) {
        visit.ask(now, blocks);
        this.turn.settle(
                now,
                List.of(
                        light.claim(this.herd, LIGHT, 2, now),
                        heavy.claim(this.other, HEAVY, 1, now)));
        visit.passLine(this.turn.first() == asker, blocks);
    }

    /** Two heavy herds that do not get on give the turn to the third one too. */
    @Test
    void theTurnGoesToTheHerdThatHasWaitedLongest() {
        DinoGroup third = new DinoGroup(6);
        List<DinoGroup> herds = List.of(this.herd, this.other, third);
        List<Visit> visits = List.of(new Visit(), new Visit(), new Visit());
        double[] kg = {HEAVY, HEAVY - 1, LIGHT};
        int[] turns = new int[3];
        for (int now = 0; now < 1800; now += 5) {
            List<Claim> claims = new ArrayList<>();
            for (int i = 0; i < 3; i++) {
                claims.add(visits.get(i).claim(herds.get(i), kg[i], i, now));
            }
            this.turn.settle(now, claims);
            for (int i = 0; i < 3; i++) {
                boolean hasTurn = this.turn.first() == herds.get(i);
                visits.get(i).noteTurn(hasTurn, now);
                turns[i] += hasTurn ? 5 : 0;
            }
        }
        assertArrayEquals(new int[] {600, 600, 600}, turns);
    }

    /** Two herds wait when the first one is through, and the heavier one came later. */
    @Test
    void whenTheFirstHerdIsThroughTheOneThatHasWaitedLongestGoesNext() {
        Claim light = new Claim(this.other, LIGHT, 2, false, false, 5);
        Claim heavy = new Claim(new DinoGroup(6), HEAVY, 3, false, false, 50);
        Claim first = inside(this.herd, HEAVY, 1, true);
        this.turn.settle(5, List.of(first, light));
        this.turn.settle(50, List.of(first, light, heavy));
        assertSame(this.herd, this.turn.first());

        this.turn.settle(55, List.of(light, heavy));
        assertSame(this.other, this.turn.first());
        // Its leader is still on its way to the gap.
        this.turn.settle(60, List.of(light, heavy));
        assertSame(this.other, this.turn.first());
    }

    // The lane of the herd that waits.

    private static final double CLEAR = 3.6;

    private InLane at(double along, double beside) {
        return new InLane(this.body(along, beside), along, beside);
    }

    /** An animal so far along and beside the lane; a trunk is 3.35 long. */
    private Body body(double along, double beside) {
        BodySpine.TrunkBox trunk = new BodySpine.TrunkBox(0, 1.67, 0.9, 2.81);
        BodySpine spine = new BodySpine(3.46, 2, 1.35, 3.88, 0.725, trunk, trunk);
        return new Body(
                1,
                new UUID(0, 1),
                this.herd,
                along,
                0,
                beside,
                0,
                0,
                0,
                1,
                spine,
                HEAVY,
                false,
                false,
                false,
                false);
    }

    private static double[] places(List<InLane> members) {
        List<InLane> sorted = new ArrayList<>(members);
        sorted.sort(Comparator.comparingDouble(InLane::blocks));
        GapTurns.settleLane(sorted, CLEAR);
        return members.stream().mapToDouble(InLane::wanted).toArray();
    }

    /** Two rows that stand beside the lane, nearer to each other than their trunks are long. */
    @Test
    void aHerdBesideTheLaneStandsStill() {
        List<InLane> members =
                List.of(at(6, 4), at(6, 7), at(12, 3.7), at(12.3, 6), at(12, 8.5), at(9, -5));
        assertArrayEquals(new double[] {4, 7, 3.7, 6, 8.5, 5}, places(members), 1.0E-9);
        members.forEach(member -> assertFalse(member.stepsAside()));
    }

    /** The lane goes to the east, 20 blocks long and 3.6 to each side. */
    @Test
    void theLaneCoversTheWayOutAndNothingBehindOrBeside() {
        Lane lane = new Lane(new Vec3(10, 0, 5), new Vec3(1, 0, 0), 0, CLEAR);
        assertTrue(lane.covers(12, 5));
        assertTrue(lane.covers(29, 8.5));
        assertFalse(lane.covers(12, 8.7));
        assertFalse(lane.covers(12, 1.3));
        assertFalse(lane.covers(9, 5));
        assertFalse(lane.covers(31, 5));

        // The last one that comes out is 4 blocks behind the gap: the part before that is free.
        Lane rest = new Lane(new Vec3(10, 0, 5), new Vec3(1, 0, 0), 4, CLEAR);
        assertFalse(rest.covers(13, 5));
        assertTrue(rest.covers(15, 5));
    }

    /**
     * The middle one of a row of three steps aside, and the one on that side makes room for it. The
     * one on the other side and the next row stay.
     */
    @Test
    void aMemberOnTheLaneStepsAsideAndTheOneBesideItMakesRoom() {
        List<InLane> members = List.of(at(12, 0), at(12, 4.6), at(12, -4.6), at(18, 4.6));
        assertArrayEquals(new double[] {CLEAR, CLEAR + 4.35, 4.6, 4.6}, places(members), 1.0E-9);
    }

    /** The time counts from when the second herd comes, not from the last walk of the first one. */
    @Test
    void aHerdThatComesLaterWaitsTheWholeTime() {
        Claim held = inside(this.herd, LIGHT, 1, false);
        for (int now = 0; now < 1000; now += 5) {
            this.turn.settle(now, List.of(held));
        }
        List<Claim> both = List.of(held, outside(this.other, HEAVY, 2));
        for (int now = 1000; now < 1195; now += 5) {
            this.turn.settle(now, both);
            assertSame(this.herd, this.turn.first());
        }
        this.turn.settle(1200, both);
        assertSame(this.other, this.turn.first());
    }
}
