package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class JourneyStateTest {
    private static final UUID MEMBER = new UUID(0L, 1L);
    private static final UUID OTHER = new UUID(0L, 2L);

    private static JourneyState roaming() {
        JourneyState journey = new JourneyState();
        journey.begin(JourneyPolicy.Kind.ROAM, 200, Double.NaN, 0);
        return journey;
    }

    @Test
    void aJourneyGoesThroughItsPhases() {
        JourneyState journey = new JourneyState();
        assertSame(JourneyState.Phase.NONE, journey.phase());
        assertSame(HerdState.GRAZE, journey.state());
        journey.begin(JourneyPolicy.Kind.ROAM, 200, Double.NaN, 0);
        assertSame(HerdState.TRAVEL, journey.state());
        journey.call();
        assertSame(JourneyState.Phase.CALLING, journey.phase());
        journey.setOff();
        assertSame(JourneyState.Phase.WALKING, journey.phase());
        journey.setStragglerSlow(true);
        assertSame(JourneyState.Phase.WAITING, journey.phase());
        assertFalse(journey.leaderStands(), "it walks slowly, it does not stand");
        journey.startPause(JourneyPolicy.Pause.REST, 100);
        assertSame(JourneyState.Phase.PAUSED, journey.phase());
        assertTrue(journey.leaderStands());
        journey.clearPause();
        assertSame(JourneyState.Phase.WALKING, journey.phase());
        journey.settle(200);
        assertSame(JourneyState.Phase.SETTLING, journey.phase());
        journey.stop();
        assertSame(JourneyState.Phase.NONE, journey.phase());
    }

    @Test
    void aDraggedLeaderThatStandsLetsItsHerdCloseUp() {
        JourneyState journey = new JourneyState();
        journey.begin(JourneyPolicy.Kind.URGENT, 0, 64, 0);
        journey.beginDrag(0, 64, 0);
        assertSame(JourneyState.Phase.WALKING, journey.phase());
        journey.countStill(0, 0);
        assertSame(JourneyState.Phase.SETTLING, journey.phase());
        assertTrue(journey.closesUp(MEMBER));
        journey.countStill(5, 0);
        assertSame(JourneyState.Phase.WALKING, journey.phase(), "it is dragged on");
    }

    @Test
    void aMemberThatStandsFarFromItsSlotHasNotArrived() {
        assertTrue(JourneyPolicy.hasArrived(0, 9, 9));
        assertTrue(JourneyPolicy.hasArrived(1.0, 9, 9));
        assertFalse(JourneyPolicy.hasArrived(1.1, 9, 9));
        assertFalse(JourneyPolicy.hasArrived(12, 3, 9), "near the leader, but not at its slot");
        JourneyState journey = roaming();
        journey.settle(100);
        assertTrue(journey.closesUp(MEMBER), "it goes on to its slot");
    }

    @Test
    void aMemberWhoseSlotLiesBehindTheStartOfTheTrailHasArrivedAsNearToTheLeaderAsItsSlot() {
        double noPlace = Double.NaN;
        assertFalse(JourneyPolicy.hasArrived(noPlace, 30, 14));
        assertFalse(JourneyPolicy.hasArrived(noPlace, 15.1, 14));
        assertTrue(JourneyPolicy.hasArrived(noPlace, 15, 14));
        assertTrue(JourneyPolicy.hasArrived(noPlace, 4, 14));
        assertTrue(JourneyPolicy.hasArrived(noPlace, 30, Double.NaN), "no slot at all");
    }

    @Test
    void afterFourHundredTicksTheHerdGrazesAndTheLateMemberStillWalksToItsSlot() {
        JourneyState journey = roaming();
        journey.settle(1000);
        assertFalse(JourneyPolicy.closeUpIsOver(journey.settledTicks(1399), 1));
        assertTrue(JourneyPolicy.closeUpIsOver(journey.settledTicks(1400), 1));
        journey.stop();
        journey.noteLate(List.of(MEMBER), 1400);
        assertSame(HerdState.GRAZE, journey.state());
        assertTrue(journey.closesUp(MEMBER));
        assertFalse(journey.closesUp(OTHER));

        for (int look = 0; look < 1000; look++) {
            journey.followLate(MEMBER, false, false);
        }
        assertTrue(journey.isLate(MEMBER), "however long it takes: no graze spot before its slot");
        journey.followLate(MEMBER, true, false);
        assertFalse(journey.isLate(MEMBER), "it is there");
    }

    /** From 200 ticks on a member at its slot keeps it: that needs the time of each kind of end. */
    @Test
    void theTimeOfTheCloseUpIsKnownAlsoForADragAndForALateMember() {
        JourneyState journey = new JourneyState();
        journey.begin(JourneyPolicy.Kind.URGENT, 0, 64, 0);
        journey.beginDrag(0, 64, 0);
        for (int tick = 1; tick <= 201; tick++) {
            journey.countStill(0, 0);
            assertEquals(tick, journey.settledTicks(5000 + tick), "ticks that the leader stood");
        }
        journey.stop();
        journey.noteLate(List.of(MEMBER), 5202);
        assertFalse(
                TravelOrder.mayChangeSlots(13, 1, 1, 11.8, journey.settledTicks(5300)),
                "the close-up is over");
    }

    @Test
    void aLateMemberThatTheStuckLadderDoesNotSetFreeGivesUp() {
        JourneyState journey = roaming();
        journey.stop();
        journey.noteLate(List.of(MEMBER), 0);
        for (int look = 0; look < 11; look++) {
            journey.followLate(MEMBER, false, true);
        }
        journey.followLate(MEMBER, false, false);
        for (int look = 0; look < 11; look++) {
            journey.followLate(MEMBER, false, true);
        }
        assertTrue(journey.isLate(MEMBER), "the last rung set it free once");
        journey.followLate(MEMBER, false, true);
        assertFalse(journey.isLate(MEMBER));
    }

    /** The next roaming journey can be due when the last one ends. */
    @Test
    void theNextRoamingJourneyWaitsForTheLateMembersButNotForEver() {
        JourneyState journey = roaming();
        journey.stop();
        assertFalse(journey.waitsForLate(1000), "nobody is late");
        journey.noteLate(List.of(MEMBER, OTHER), 1000);
        assertTrue(journey.waitsForLate(1000));
        journey.followLate(MEMBER, true, false);
        assertTrue(journey.waitsForLate(1599), "the other one is on its way");
        assertFalse(journey.waitsForLate(1600), "long enough");

        journey.noteLate(List.of(OTHER), 2000);
        assertTrue(journey.waitsForLate(2100));
        journey.followLate(OTHER, true, false);
        assertFalse(journey.waitsForLate(2100), "all are there");
    }

    @Test
    void aNewJourneyOrALeaveEndsTheLateWay() {
        JourneyState journey = roaming();
        journey.stop();
        journey.noteLate(List.of(MEMBER, OTHER), 0);
        journey.forget(OTHER);
        assertFalse(journey.isLate(OTHER));
        assertTrue(journey.isLate(MEMBER));
        journey.begin(JourneyPolicy.Kind.URGENT, 0, 64, 0);
        assertFalse(journey.isLate(MEMBER));
    }

    @Test
    void anAnimalIsAcrossWhenItIsNearerToTheFarBank() {
        JourneyState journey = roaming();
        journey.leaderSwims(20, 20);
        journey.leaderSwims(25, 25);
        assertFalse(journey.hasWaterBehind(), "it swims still");
        assertTrue(journey.closesRanks());
        journey.leaderIsOnLand(32);
        journey.leaderIsOnLand(33);
        assertTrue(journey.hasWaterBehind());
        assertEquals(8, journey.inlandBlocks(40), 1.0E-9);
        assertFalse(journey.isAcross(20), "on the bank from which they came");
        assertTrue(journey.isAcross(31), "it climbed out beside the leader's place");
    }

    @Test
    void aWalkThatEndsWhileAnotherAnimalHoldsTheLeaderDoesNotEndTheJourney() {
        JourneyState journey = roaming();
        assertTrue(journey.pathEnded(10, 0, 100), "the first end");
        journey.leaderIsHeld(180);
        assertTrue(journey.pathEnded(10.1, 0, 200), "held since then: it tries again");
        assertFalse(journey.pathEnded(10.1, 0, 300), "nobody held it this time");
    }

    @Test
    void aLeaderThatIsHeldForGoodEndsItsJourneyAfterSixHundredTicks() {
        JourneyState journey = roaming();
        // The first end that a hold caused is at tick 200.
        for (int now = 100; now < 1_400; now += 100) {
            assertTrue(journey.pathEnded(10, 0, now), "at tick " + now);
            journey.leaderIsHeld(now + 50);
        }
        assertFalse(journey.pathEnded(10, 0, 1_400));
    }

    @Test
    void aLeaderThatIsPushedToAndFroEndsItsJourneyToo() {
        JourneyState journey = roaming();
        assertTrue(journey.pathEnded(9, 0, 100));
        journey.leaderIsHeld(150);
        // At tick 200 it is as near to its target as it ever comes, and then a block back and
        // forth.
        for (int now = 200; now < 1_400; now += 100) {
            assertTrue(journey.pathEnded(now % 200 == 0 ? 10 : 9, 0, now), "at tick " + now);
            journey.leaderIsHeld(now + 50);
        }
        assertFalse(journey.pathEnded(10, 0, 1_400));
    }

    @Test
    void aShortHoldLongAfterAnotherOneDoesNotEndAJourneyThatGetsOn() {
        JourneyState journey = roaming();
        assertTrue(journey.pathEnded(100, 0, 900));
        journey.leaderIsHeld(950);
        assertTrue(journey.pathEnded(100, 0, 1_000), "100 blocks from its target");
        // Free, on a way round something.
        assertTrue(journey.pathEnded(97, 0, 1_250));
        assertTrue(journey.pathEnded(90, 0, 1_500));
        journey.leaderIsHeld(1_600);
        assertTrue(journey.pathEnded(88, 0, 1_750), "a new hold has its own time");
    }

    @Test
    void eachWalkThatAHoldEndsTurnsTheNextLeg() {
        JourneyState journey = roaming();
        assertTrue(journey.pathEnded(10, 0, 100));
        assertEquals(0, journey.turn(), "nobody held it");
        int[] turns = {1, 2, 3, 4, 0, 1};
        for (int i = 0; i < turns.length; i++) {
            int now = 200 + 100 * i;
            journey.leaderIsHeld(now);
            journey.pathEnded(10.1, 0, now);
            assertEquals(turns[i], journey.turn(), "at tick " + now);
        }
    }

    @Test
    void aLeaderThatGetsOnGoesStraightToItsTargetAgain() {
        JourneyState journey = roaming();
        journey.leaderIsHeld(100);
        journey.pathEnded(10, 0, 100);
        journey.leaderIsHeld(200);
        journey.pathEnded(10, 0, 200);
        assertEquals(2, journey.turn());
        journey.leaderIsHeld(300);
        journey.pathEnded(14, 0, 300);
        assertEquals(0, journey.turn(), "the turn took it nearer");
        journey.leaderIsHeld(400);
        journey.pathEnded(20, 0, 400);
        assertEquals(1, journey.turn(), "the way straight on is closed here too");
        journey.leaderIsHeld(420);
        journey.pathEnded(20, 0, 500);
        assertEquals(0, journey.turn(), "the hold was over long before the end");
        journey.leaderIsHeld(600);
        journey.pathEnded(20, 0, 600);
        assertEquals(1, journey.turn());
        journey.pathEnded(30, 0, 700);
        assertEquals(0, journey.turn(), "it walked freely");
    }

    @Test
    void aHeldLeaderThatGetsNearerToItsTargetGoesOn() {
        JourneyState journey = roaming();
        for (int now = 100; now <= 2_000; now += 100) {
            assertTrue(journey.pathEnded(now / 100.0, 0, now), "at tick " + now);
            journey.leaderIsHeld(now + 50);
        }
    }

    @Test
    void aSlotInTheWaterOrAtItsEdgeHasNoPlaceOnTheBank() {
        LeaderTrail trail = new LeaderTrail();
        for (int x = 0; x <= 25; x++) {
            boolean swims = x >= 14 && x <= 19;
            trail.record(x, 64, 0, swims ? LeaderTrail.Mark.SWIM : LeaderTrail.Mark.NONE, 0);
        }
        // The leader stood on land at 20.4.
        double land = 20.4;
        assertEquals(land, HerdLeading.shoreBehind(trail, land, 4), 1.0E-9, "on the near bank");
        assertEquals(land, HerdLeading.shoreBehind(trail, land, 16.5), 1.0E-9, "in the water");
        assertEquals(land, HerdLeading.shoreBehind(trail, land, 21.2), 1.0E-9, "at the edge");
        assertTrue(Double.isNaN(HerdLeading.shoreBehind(trail, land, 21.4)), "a block from it");
        // An urgent trip notes no shore: the marks of the trail tell it.
        assertEquals(20, HerdLeading.shoreBehind(trail, Double.NaN, 16.5), 1.0E-9);
        assertTrue(Double.isNaN(HerdLeading.shoreBehind(trail, Double.NaN, 21)));
        trail.record(26, 64, 0, LeaderTrail.Mark.SWIM, 0);
        assertTrue(Double.isNaN(HerdLeading.shoreBehind(trail, Double.NaN, 4)), "the leader swims");
    }

    @Test
    void aLeaderOnALeadNotesNoShore() {
        JourneyState journey = roaming();
        journey.leaderSwims(20, 20);
        journey.leaderIsOnLand(30);
        journey.turnIntoDrag(30, 0);
        assertTrue(Double.isNaN(journey.shoreArc()), "the lead can take it through more water");
    }

    /**
     * A leader walks through a stream of 1, 2 and 3 blocks, and the points of its trail lie each
     * time in other places. Whoever stands on the near bank has the water ahead, up to its edge,
     * and nobody on the far bank has.
     */
    @Test
    void alsoInANarrowStreamTheNearBankIsOpenAndTheFarBankIsClosed() {
        for (int width = 1; width <= 3; width++) {
            for (double start = 0; start < 1; start += 0.05) {
                JourneyState journey = roaming();
                LeaderTrail trail = new LeaderTrail();
                double bank = 14 + width;
                for (double x = start; x < bank + 5; x += 0.09) {
                    boolean swims = x >= 14 && x < bank;
                    trail.record(
                            x, 64, 0, swims ? LeaderTrail.Mark.SWIM : LeaderTrail.Mark.NONE, 0);
                    if (swims) {
                        journey.leaderSwims(trail.headArc(), HerdLeading.placeAhead(trail, x, 0));
                    } else if (x >= bank + 0.6) {
                        journey.leaderIsOnLand(trail.headArc());
                    }
                }
                double middle = journey.waterMiddle();
                String which = width + " blocks, start " + start;
                for (double x = 10; x < 14; x += 0.1) {
                    double arc = trail.project(x, 0, Double.NaN, 0);
                    assertTrue(HerdLeading.hasWaterAhead(trail, middle, arc), which + ", at " + x);
                    assertFalse(journey.isAcross(arc), "the leader waits for it: " + which);
                }
                for (double x = bank; x < bank + 4; x += 0.1) {
                    double arc = trail.project(x, 0, Double.NaN, 0);
                    assertFalse(HerdLeading.hasWaterAhead(trail, middle, arc), which + ", at " + x);
                }
            }
        }
    }

    @Test
    void withNoNotedWaterTheMarksOfTheTrailTellIt() {
        LeaderTrail trail = new LeaderTrail();
        for (int x = 0; x <= 30; x++) {
            boolean swims = x >= 14 && x <= 19;
            trail.record(x, 64, 0, swims ? LeaderTrail.Mark.SWIM : LeaderTrail.Mark.NONE, 0);
        }
        // An urgent trip notes no shore.
        assertTrue(HerdLeading.hasWaterAhead(trail, Double.NaN, 12));
        assertFalse(HerdLeading.hasWaterAhead(trail, Double.NaN, 20.5));
        assertFalse(HerdLeading.hasWaterAhead(trail, Double.NaN, 2), "too far ahead");
    }

    @Test
    void anOpenSearchMayLeadIntoWaterUnlessItIsADryOne() {
        LeaderJourney.LegSearch search = new LeaderJourney.LegSearch();
        assertFalse(search.mayLeadIntoWater(), "nothing is asked");
        search.open();
        assertTrue(search.mayLeadIntoWater(), "its last try swims");
        search.openDry();
        assertFalse(search.mayLeadIntoWater());
    }

    @Test
    void anAnimalOnAnIslandIsNotAcross() {
        JourneyState journey = roaming();
        journey.leaderSwims(20, 20);
        assertTrue(journey.leaderIsOnLand(30), "it came out");
        assertFalse(journey.leaderIsOnLand(31), "and that counts once");
        journey.makeRoom();
        assertTrue(journey.makesRoom(), "no dry way leads on from the island");
        assertFalse(journey.goesAshore(MEMBER));
        journey.gather(500);
        assertTrue(journey.goesAshore(MEMBER), "also one with its slot on the near bank");
        journey.goOn();
        assertFalse(journey.goesAshore(MEMBER));
        assertFalse(journey.makesRoom());
        assertEquals(30, journey.shoreArc(), 1.0E-9, "it may end soon: no slot in this water");
        journey.leaderSwims(40, 40);
        assertTrue(Double.isNaN(journey.shoreArc()));
        assertFalse(journey.hasWaterBehind(), "after the wait on the island it swims on");
        journey.leaderSwims(43, 43);
        journey.leaderIsOnLand(46);
        assertFalse(journey.isAcross(31));
        assertFalse(journey.isAcross(39), "the last water lies before it");
        assertTrue(journey.isAcross(46));
        assertEquals(4, journey.inlandBlocks(50), 1.0E-9);
    }

    @Test
    void aLeaderIsInACrossingFromItsFirstSwimUntilItStandsOnLand() {
        JourneyState journey = roaming();
        assertFalse(journey.isInCrossing());
        journey.leaderSwims(20, 20);
        assertTrue(journey.isInCrossing());
        journey.leaderIsOnLand(30);
        assertFalse(journey.isInCrossing(), "the water lies behind it");
        journey.leaderSwims(40, 40);
        assertTrue(journey.isInCrossing(), "the next water");
        journey.stop();
        assertFalse(journey.isInCrossing());
    }

    /** Its members look each 20 ticks, but only while the land where they are ticks. */
    @Test
    void aLeaderIsFrozenWhenItsMembersSeeItForAHundredTicksWithNoLongPause() {
        JourneyState journey = roaming();
        for (int now = 1000; now < 1100; now += 20) {
            assertFalse(journey.leaderStaysFrozen(now), "at tick " + now);
        }
        assertTrue(journey.leaderStaysFrozen(1100));
        // The whole herd stood still for a day. Its members tick a moment before the leader.
        assertFalse(journey.leaderStaysFrozen(25_000));
        assertFalse(journey.leaderStaysFrozen(25_020));
    }

    @Test
    void aLeaderThatTicksBetweenTwoLooksIsNotFrozen() {
        JourneyState journey = roaming();
        for (int now = 1000; now < 1080; now += 20) {
            assertFalse(journey.leaderStaysFrozen(now), "at tick " + now);
        }
        journey.leaderStep(0, 0, 1090);
        assertFalse(journey.leaderStaysFrozen(1100), "it ticked at 1090");
        assertFalse(journey.leaderStaysFrozen(1120));
    }

    @Test
    void aJourneyThatEndsBehindTheWaterKeepsItsRanksClosed() {
        JourneyState journey = roaming();
        journey.leaderSwims(20, 20);
        journey.leaderIsOnLand(30);
        assertNull(journey.endAfterWater());
        journey.endAfterWater(JourneyPolicy.End.ARRIVED);
        journey.endAfterWater(JourneyPolicy.End.NO_PROGRESS);
        assertSame(JourneyPolicy.End.ARRIVED, journey.endAfterWater(), "the first reason counts");
        journey.gather(500);
        journey.settle(700);
        assertTrue(journey.closesRanks(), "else the last slots would lie in the river");
        journey.stop();
        assertNull(journey.endAfterWater());
        assertTrue(journey.closesRanks());
    }

    @Test
    void whenTheHerdIsAcrossTheJourneyGoesOn() {
        JourneyState journey = roaming();
        journey.leaderSwims(20, 20);
        journey.leaderIsOnLand(30);
        journey.gather(500);
        assertSame(JourneyState.Phase.GATHERING, journey.phase());
        journey.goOn();
        assertSame(JourneyState.Phase.WALKING, journey.phase());
        assertFalse(journey.closesRanks());
        assertFalse(journey.hasWaterBehind());
    }

    @Test
    void whenTheGatherTimeEndsThePhaseIsSettlingAndNoLegFollows() {
        JourneyState journey = roaming();
        journey.leaderSwims(20, 20);
        journey.leaderIsOnLand(30);
        journey.gather(500);
        assertFalse(journey.gatherTimeIsOver(1699));
        assertTrue(journey.gatherTimeIsOver(1700));
        journey.settle(1700);
        assertSame(JourneyState.Phase.SETTLING, journey.phase());
        assertTrue(journey.leaderStands(), "no leg follows");
        journey.stop();
        assertTrue(journey.closesRanks(), "the slots stay on the far bank for those who come late");
        journey.begin(JourneyPolicy.Kind.ROAM, 0, 64, 0);
        assertFalse(journey.closesRanks());
    }

    @Test
    void theRiseOfAJumpIsMeasuredFromItsStart() {
        JourneyState journey = roaming();
        assertEquals(0, journey.followJump(64), 1.0E-9);
        assertEquals(1.75, journey.followJump(65.75), 1.0E-9);
        assertEquals(1.75, journey.followJump(65), 1.0E-9, "on its way down");
        journey.endJump();
        assertEquals(0, journey.followJump(65), 1.0E-9, "the next jump starts anew");
    }

    @Test
    void anAdultStaysWithAYoungAlsoAfterTheJourneyUntilTheNextOne() {
        JourneyState journey = roaming();
        journey.setGuards(Map.of(MEMBER, OTHER));
        assertTrue(journey.guardsYoung(MEMBER));
        assertFalse(journey.guardsYoung(OTHER), "the young is no guard");
        journey.stop();
        assertTrue(
                journey.guardsYoung(MEMBER), "the herd grazes, and the young still cannot follow");
        journey.begin(JourneyPolicy.Kind.ROAM, 0, 64, 0);
        assertFalse(journey.guardsYoung(MEMBER), "the next journey");
    }

    /** The leader walks 10 blocks, swims 6 (arcs 11 to 16) and walks on to arc 30. */
    private static LeaderTrail overARiver() {
        LeaderTrail trail = new LeaderTrail();
        for (int x = 0; x <= 30; x++) {
            boolean isWater = x > 10 && x <= 16;
            trail.record(x, 64, 0, isWater ? LeaderTrail.Mark.SWIM : LeaderTrail.Mark.NONE, 0);
        }
        return trail;
    }

    @Test
    void aSwimmerGoesOutWhereItsLeaderCameOutOnceTheBankIsNear() {
        LeaderTrail trail = overARiver();
        assertTrue(Double.isNaN(HerdLeading.bankAhead(trail, 7)), "arc 15 is water still");
        assertEquals(17, HerdLeading.bankAhead(trail, 10), 1.0E-9);
        assertEquals(17, HerdLeading.bankAhead(trail, 14), 1.0E-9);
        assertEquals(18, HerdLeading.bankAhead(trail, 18), 1.0E-9, "it presses against the bank");
        assertTrue(Double.isNaN(HerdLeading.bankAhead(trail, 25)), "no water near by");
    }

    @Test
    void whileTheLeaderSwimsNobodyKnowsAWayOut() {
        LeaderTrail trail = new LeaderTrail();
        for (int x = 0; x <= 14; x++) {
            trail.record(x, 64, 0, x > 10 ? LeaderTrail.Mark.SWIM : LeaderTrail.Mark.NONE, 0);
        }
        assertTrue(Double.isNaN(HerdLeading.bankAhead(trail, 12)));
    }
}
