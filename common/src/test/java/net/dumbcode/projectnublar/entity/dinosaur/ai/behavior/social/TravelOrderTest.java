package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import net.dumbcode.projectnublar.api.dinosaur.BodySpine;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;
import java.util.function.DoublePredicate;
import java.util.function.DoubleUnaryOperator;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TravelOrderTest {

    private static final double EPSILON = 1.0E-9D;
    /** Personal space 3 (a 2-wide body), so lanes 5 apart in open ground and 4 in tight ground. */
    private static final double OPEN = 5D;
    private static final double TIGHT = 4D;
    /** The rows of that body: tail 4 and chest 2 in open ground; hip 1.4, chest 2 and 1.1 in tight ground. */
    private static final double OPEN_PITCH = 6D;
    private static final double TIGHT_PITCH = 4.5D;
    private static final TravelOrder.Size BODY = size(2D, 1.4D, 4D, 2D, 1D);
    private static final TravelOrder.Size GALLIMIMUS = size(1.23D, 0.40D, 2.95D, 0.80D, 1D);

    /** No mate stands on the trail. */
    private static final DoublePredicate FREE = arc -> true;

    /** An animal by the reaches of an adult, its own width and its size ratio. */
    private static TravelOrder.Size size(double chest, double hip, double tail, double width, double ratio) {
        BodySpine.TrunkBox trunk = new BodySpine.TrunkBox(0D, 1D, 0D, 1D);
        return new TravelOrder.Size(new BodySpine(chest, chest, hip, tail, 0.5D, trunk, trunk), ratio, width,
                Double.NaN, Double.NaN);
    }

    /** So many followers of {@link #BODY} behind a leader at arc 100. */
    private static TravelOrder.Rows laidOut(int followers, double openness, DoubleUnaryOperator roomAtArc) {
        TravelOrder.Rows rows = new TravelOrder.Rows(roomAtArc);
        rows.reserve(followers);
        for (int i = 0; i < followers; i++) {
            rows.setSize(i, BODY);
        }
        rows.start(100D, BODY);
        rows.lay(0, followers, openness);
        return rows;
    }

    private static void assertSlots(double[] expectedArcs, double[] expectedOffsets, TravelOrder.Rows rows) {
        for (int i = 0; i < expectedArcs.length; i++) {
            assertEquals(expectedArcs[i], rows.arcOf(i), EPSILON, "arc of follower " + i);
            assertEquals(expectedOffsets[i], rows.offsetOf(i), EPSILON, "offset of follower " + i);
        }
    }

    private static LeaderTrail straightTrail(int length) {
        LeaderTrail trail = new LeaderTrail();
        for (int x = 0; x <= length; x++) {
            trail.record(x, 64D, 0D);
        }
        return trail;
    }

    @Test
    void spacingIsPersonalSpacePlusTwoInTheOpenAndPlusOneWhenTight() {
        assertEquals(OPEN, TravelOrder.openSpacing(3D), EPSILON);
        assertEquals(TIGHT, TravelOrder.tightSpacing(3D), EPSILON);
    }

    @Test
    void justShortOfTheStopLineCountsAsWaiting() {
        // The stop line is AHEAD_GAP past the target arc; less than MIN_PROGRESS of arc is left before it.
        double arc = 10D;
        double targetArcAtStopLine = arc + TravelOrder.AHEAD_GAP;
        assertTrue(TravelOrder.nearStopLine(targetArcAtStopLine + ProgressMonitor.MIN_PROGRESS - 0.01D, arc));
    }

    @Test
    void farBehindTheStopLineIsNotWaiting() {
        assertFalse(TravelOrder.nearStopLine(20D, 10D));
        // Exactly MIN_PROGRESS short: the member can still make the progress the monitor wants.
        assertFalse(TravelOrder.nearStopLine(10D + TravelOrder.AHEAD_GAP + ProgressMonitor.MIN_PROGRESS, 10D));
    }

    /** A trail along x with room for three on all of it. */
    private static LeaderTrail openTrail(int length) {
        LeaderTrail trail = new LeaderTrail();
        for (int x = 0; x <= length; x++) {
            trail.setRoom(trail.record(x, 64D, 0D), 5.5F, 5.5F);
        }
        return trail;
    }

    /** A trail of 60 blocks along x with room for one animal at 20 to 30, for a body 0.80 wide. */
    private static LeaderTrail trailWithAGap() {
        LeaderTrail trail = new LeaderTrail();
        for (int x = 0; x <= 60; x++) {
            float room = x >= 20 && x <= 30 ? 0.6F : 5.5F;
            trail.setRoom(trail.record(x, 64D, 0D), room, room);
        }
        return trail;
    }

    @Test
    void aFallbackPathDoesNotEndWhereAMateStands() {
        LeaderTrail trail = openTrail(100);
        assertEquals(28D, TravelOrder.fallbackArc(trail, 20D, 50D, 0.80D, FREE), 1.0E-9D, "8 blocks ahead");
        DoublePredicate mateAt28 = arc -> Math.abs(arc - 28D) >= 2.6D;
        assertEquals(31D, TravelOrder.fallbackArc(trail, 20D, 50D, 0.80D, mateAt28), 1.0E-9D, "behind it");
        assertEquals(25D, TravelOrder.fallbackArc(trail, 20D, 30D, 0.80D, mateAt28), 1.0E-9D, "or before it");
        assertEquals(Double.NaN, TravelOrder.fallbackArc(trail, 20D, 50D, 0.80D, arc -> false), "or not taken");
    }

    @Test
    void atTheEndOfAJourneyAMemberGetsAPathToItsOwnSlotWhenNoPlaceIsFree() {
        LeaderTrail trail = openTrail(100);
        DoublePredicate nowhere = arc -> false;
        assertEquals(25.5D, TravelOrder.arcAtTheEnd(trail, 20D, 25.5D, 0.80D, nowhere, FREE), 1.0E-9D, "its slot");
        assertEquals(28D, TravelOrder.arcAtTheEnd(trail, 20D, 50D, 0.80D, FREE, FREE), 1.0E-9D, "a free place first");
        assertEquals(Double.NaN, TravelOrder.arcAtTheEnd(trail, 20D, 25.5D, 0.80D, nowhere, nowhere), "a mate is in it");
        LeaderTrail gap = trailWithAGap();
        assertEquals(Double.NaN, TravelOrder.arcAtTheEnd(gap, 18D, 25D, 0.80D, nowhere, FREE), "no room for two");
    }

    @Test
    void atTheEndOfAJourneyNobodyWaitsForAMateThatHasArrived() {
        assertFalse(TravelOrder.waitsOnPurpose(true, 1.0D), "it stays where it is");
        assertFalse(TravelOrder.waitsOnPurpose(true, 0D), "the leader");
        assertTrue(TravelOrder.waitsOnPurpose(true, 1.1D), "it goes on to its slot");
        assertTrue(TravelOrder.waitsOnPurpose(true, Double.NaN), "it has no slot");
        assertTrue(TravelOrder.waitsOnPurpose(false, 0.5D), "the herd walks");
    }

    @Test
    void aPathToTheTailEndsAtTheFirstPlaceWhereNoMateStands() {
        LeaderTrail trail = openTrail(100);
        assertEquals(3D, TravelOrder.firstFreeArc(trail, 3D, 8D, FREE), 1.0E-9D);
        assertEquals(6D, TravelOrder.firstFreeArc(trail, 3D, 8D, arc -> arc > 5.5D), 1.0E-9D);
        assertEquals(Double.NaN, TravelOrder.firstFreeArc(trail, 3D, 8D, arc -> arc > 11.5D), "too far on");
        assertEquals(Double.NaN, TravelOrder.firstFreeArc(trail, 98D, 8D, arc -> arc > 100.5D), "past the leader");
    }

    @Test
    void theGoalOfAFallbackPathLiesWhereTwoAnimalsFit() {
        LeaderTrail trail = trailWithAGap();
        assertEquals(18D, TravelOrder.fallbackArc(trail, 10D, 50D, 0.80D, FREE), 1.0E-9D, "8 ahead, before the gap");
        // 8 ahead is in the gap. The goal is behind it, and a path that ends 2 blocks early is out of it too.
        assertEquals(33D, TravelOrder.fallbackArc(trail, 15D, 50D, 0.80D, FREE), 1.0E-9D);
        assertEquals(18D, TravelOrder.fallbackArc(trail, 14D, 25D, 0.80D, FREE), 1.0E-9D, "the slot is in the gap: before it");
        assertEquals(Double.NaN, TravelOrder.fallbackArc(trail, 18D, 25D, 0.80D, FREE), "no such place on the way");
        assertEquals(34D, TravelOrder.fallbackArc(trail, 26D, 50D, 0.80D, FREE), 1.0E-9D, "from inside the gap");
    }

    /** One path reaches about 43 blocks. One to the exit would end on the way, in the lane of the mates. */
    @Test
    void noFallbackPathGoesToTheExitOfACorridorThatIsLongerThanAPath() {
        LeaderTrail trail = new LeaderTrail();
        trail.holdColumn(200D);
        for (int x = 0; x <= 200; x++) {
            float room = x >= 20 && x <= 160 ? 0.6F : 5.5F;
            trail.setRoom(trail.record(x, 64D, 0D), room, room);
        }
        assertEquals(18D, TravelOrder.fallbackArc(trail, 10D, 179D, 0.80D, FREE), 1.0E-9D, "before it");
        assertEquals(Double.NaN, TravelOrder.fallbackArc(trail, 18D, 179D, 0.80D, FREE), "at its mouth");
        assertEquals(Double.NaN, TravelOrder.fallbackArc(trail, 60D, 179D, 0.80D, FREE), "inside it");
        assertEquals(163D, TravelOrder.fallbackArc(trail, 140D, 179D, 0.80D, FREE), 1.0E-9D, "near the exit");
        assertEquals(Double.NaN, TravelOrder.arcAtTheEnd(trail, 60D, 175D, 0.80D, arc -> false, FREE), "its slot");
    }

    @Test
    void aFallbackPathGoesThroughAPassageThatOnePathCanCross() {
        LeaderTrail trail = new LeaderTrail();
        for (int x = 0; x <= 100; x++) {
            float room = x >= 20 && x <= 50 ? 0.6F : 5.5F;
            trail.setRoom(trail.record(x, 64D, 0D), room, room);
        }
        assertEquals(53D, TravelOrder.fallbackArc(trail, 17D, 95D, 0.80D, FREE), 1.0E-9D);
    }

    @Test
    void theGoalOfAFallbackPathLiesNotPastTheLastArc() {
        LeaderTrail trail = trailWithAGap();
        assertEquals(45D, TravelOrder.fallbackArc(trail, 40D, 45D, 0.80D, FREE), 1.0E-9D);
        assertEquals(60D, TravelOrder.fallbackArc(trail, 55D, 90D, 0.80D, FREE), 1.0E-9D, "not past the leader");
        assertEquals(Double.NaN, TravelOrder.fallbackArc(trail, 40D, 43D, 0.80D, FREE), "too near for a path");
    }

    @Test
    void onlyAPartWithRoomForOneAnimalIsWalkedInSingleFile() {
        LeaderTrail trail = trailWithAGap();
        assertFalse(TravelOrder.isSingleFile(trail, 10D, 17D, 0.80D));
        assertTrue(TravelOrder.isSingleFile(trail, 14D, 21D, 0.80D), "the gap begins 6 ahead");
        assertFalse(TravelOrder.isSingleFile(trail, 32D, 39D, 0.80D));
        assertFalse(TravelOrder.isSingleFile(new LeaderTrail(), 0D, 7D, 0.80D), "the side room is unknown");
    }

    @Test
    void inSingleFileTheOneFirstInTheOrderGoesAndTheNextWaitsForATightRowStep() {
        assertTrue(TravelOrder.waitsInFile(20D, 9, 20.4D, 3, true, 2.8D), "beside a mate of a rank before its own");
        assertFalse(TravelOrder.waitsInFile(20.4D, 3, 20D, 9, true, 2.8D), "that mate goes");
        assertTrue(TravelOrder.waitsInFile(20.4D, 9, 20D, 3, true, 2.8D), "also when the mate is a little behind");
        assertFalse(TravelOrder.waitsInFile(21D, 9, 20D, 3, true, 2.8D), "a mate 1 behind changes places with it");
        assertTrue(TravelOrder.waitsInFile(20D, 9, 22.2D, 3, true, 2.8D), "2.2 behind it");
        assertFalse(TravelOrder.waitsInFile(20D, 9, 22.4D, 3, true, 2.8D), "2.4 behind it, as near as to a slot");
        assertFalse(TravelOrder.waitsInFile(20D, 9, 20.4D, 3, false, 2.8D), "a mate ahead of its slot stands");
        assertFalse(TravelOrder.waitsInFile(20D, 9, 20.4D, 3, true, Double.NaN), "a mate with no slot is in no file");
    }

    @Test
    void theRightOfWayStaysWhileTwoComeToAGapSideBySide() {
        // Logged in a corridor, each 10 ticks: rank 11 comes from the wall, rank 12 along the trail. Both went, and
        // they stood in the entrance for 80 ticks.
        double[] eleventh = {9.6D, 11D, 12.4D};
        double[] twelfth = {10.5D, 10.9D, 11.2D};
        for (int i = 0; i < 3; i++) {
            assertFalse(TravelOrder.waitsInFile(eleventh[i], 11, twelfth[i], 12, true, 2.8D), "rank 11 goes, look " + i);
            assertTrue(TravelOrder.waitsInFile(twelfth[i], 12, eleventh[i], 11, true, 2.8D), "rank 12 waits, look " + i);
        }
    }

    /** A Gallimimus that stands in single file. */
    private static LevelBodies.Body standing(int id, DinoGroup herd, double x, double z, float yaw) {
        return new LevelBodies.Body(id, new UUID(0L, id), herd, x, 64D, z, 0D, 0D, yaw, 1D, TrunkGapTest.GALLIMIMUS,
                440D, false, true, false, false);
    }

    /** Whether the first animal has a way straight into the opening (heading 0), past one that waits. */
    private static boolean hasWay(double x, double z, double waitingX, double waitingZ, float waitingYaw) {
        DinoGroup herd = new DinoGroup(20);
        LevelBodies bodies = new LevelBodies();
        for (int tick = 1; tick <= 2; tick++) {
            bodies.begin(tick);
            bodies.add(standing(1, herd, x, z, 330F));
            bodies.add(standing(2, herd, waitingX, waitingZ, waitingYaw));
        }
        return bodies.crowder(bodies.bodyOf(new UUID(0L, 1L)), 0D, 1D, 0.198D) == null;
    }

    @Test
    void theOneThatWaitsStepsBackFromAMateForWhichItClosesTheWay() {
        // Logged before a corridor: the first one in the opening, the waiting one behind it, both for 160 ticks.
        double[][] pairs = {{13.3D, 10.6D, 11.4D, 11.5D, 300D}, {12.7D, 9.1D, 10.8D, 10.2D, 294D}};
        for (double[] pair : pairs) {
            assertFalse(hasWay(pair[0], pair[1], pair[2], pair[3], (float) pair[4]), "where they stood");
            TravelOrder.Target back = TravelOrder.stepBack(pair[2], 64D, pair[3], pair[0], pair[1]);
            assertEquals(TravelOrder.CATCH_UP_SPEED, back.speed(), EPSILON, "it does not stand");
            double x = pair[2] + (back.x() - pair[2]) * 0.25D / 3D;
            double z = pair[3] + (back.z() - pair[3]) * 0.25D / 3D;
            assertTrue(hasWay(pair[0], pair[1], x, z, (float) pair[4]), "a quarter of a block back");
        }
    }

    @Test
    void withTwoMatesThatStandTheWaitEnds() {
        TravelOrder.Turn turn = new TravelOrder.Turn();
        for (int tick = 0; tick < 2_000; tick++) {
            turn.look();
            turn.see(new UUID(0L, 3L), 3);
            turn.see(new UUID(0L, 4L), 4);
            assertEquals(tick < 320, turn.waits(160), "160 ticks for each of the two, at tick " + tick);
        }
    }

    @Test
    void theLastOfALongFileWaitsWhileTheFileMovesOn() {
        TravelOrder.Turn turn = new TravelOrder.Turn();
        for (int tick = 0; tick < 600; tick++) {
            turn.look();
            int next = tick / 30;
            turn.see(new UUID(0L, next + 1), next + 1);
            turn.see(new UUID(0L, next), next);
            assertTrue(turn.waits(160), "at tick " + tick + " one goes in each 30 ticks");
        }
    }

    @Test
    void aMateThatStandsForTheLongestWaitIsWaitedForNoMoreButTheNextOneIs() {
        TravelOrder.Turn turn = new TravelOrder.Turn();
        UUID stuck = new UUID(0L, 3L);
        UUID next = new UUID(0L, 4L);
        for (int tick = 0; tick < 160 + 159; tick++) {
            turn.look();
            turn.see(stuck, 3);
            turn.see(next, 4);
            assertTrue(turn.waits(160), "for the first, then for the second, at tick " + tick);
        }
        turn.look();
        turn.see(stuck, 3);
        assertFalse(turn.waits(160), "the second has gone, and the first is given up");
        turn.clear();
        turn.look();
        turn.see(stuck, 3);
        assertTrue(turn.waits(160), "at the next gap it counts again");
    }

    @Test
    void anAnimalInTheOpeningGoesBeforeOneAtTheWallBesideIt() {
        LeaderTrail trail = trailWithAGap();
        double inOpening = TravelOrder.placeInFile(trail, 18.61D, 0.3D, 18.61D);
        double atWall = TravelOrder.placeInFile(trail, 18.66D, 4.1D, 18.66D);
        assertEquals(18.31D, inOpening, 1.0E-9D);
        assertEquals(14.56D, atWall, 1.0E-9D);
        assertFalse(TravelOrder.waitsInFile(inOpening, 9, atWall, 19, true, 2.8D));
        // 3.75 apart: the one at the wall may come at once, right behind the other.
        assertFalse(TravelOrder.waitsInFile(atWall, 19, inOpening, 9, true, 2.8D));
    }

    @Test
    void behindAStandingLeaderOnlyAMemberNearItsSlotEasesIn() {
        assertTrue(TravelOrder.easesIn(20D, 16D, true), "4 behind");
        assertFalse(TravelOrder.easesIn(20D, 15.9D, true), "farther behind it can be stuck");
        assertFalse(TravelOrder.easesIn(60D, 15D, true), "45 behind, in a crowd before a gap");
        assertFalse(TravelOrder.easesIn(20D, 16D, false), "the leader walks");
        assertTrue(TravelOrder.easesIn(20D, 20.1D, false), "0.4 before the stop line, which is 0.5 ahead of the slot");
    }

    @Test
    void atTheEndAMemberAheadOfItsSlotGoesStraightToItFromAnyDistance() {
        assertTrue(TravelOrder.goesStraightToSlot(20D, 32D, 12D), "12 ahead");
        assertTrue(TravelOrder.goesStraightToSlot(20D, 16D, 4D), "4 behind");
        assertFalse(TravelOrder.goesStraightToSlot(20D, 15.9D, 4.1D), "farther behind it comes along the trail");
        assertTrue(TravelOrder.goesStraightToSlot(20D, 20D, 1.1D), "beside its lane");
        assertFalse(TravelOrder.goesStraightToSlot(20D, 20D, 1D), "it has arrived");
        assertFalse(TravelOrder.goesStraightToSlot(20D, 20D, Double.NaN), "no slot on the trail");
    }

    @Test
    void twoThatStandInTheLanesOfEachOtherChangeSlots() {
        // The end of an urgent trip: slots at lanes -2.8 and 0, the animals at -0.1 and -2.5.
        assertTrue(TravelOrder.shouldChangeSlots(2.7D, 2.5D, 0.1D, 0.3D));
        assertFalse(TravelOrder.shouldChangeSlots(3D, 0D, 1.5D, 2D), "a mate at its slot stays, with nothing to gain");
        assertFalse(TravelOrder.shouldChangeSlots(1.5D, 1.5D, 1.1D, 1.1D), "a gain of 0.8 is no reason");
        assertFalse(TravelOrder.shouldChangeSlots(5D, Double.NaN, 0D, 0D), "the leader has no slot");
    }

    @Test
    void onTheWayAMateTakesTheHoleAheadOfIt() {
        // In a line: the hole is 5.3 ahead, a mate at its slot walks in between.
        assertTrue(TravelOrder.closesHole(5.3D, 1D, 2.6D, 3.7D));
        // From side to side: the slot is 6.5 beside the animal, a mate in the middle lane.
        assertTrue(TravelOrder.closesHole(6.5D, 1D, 3.8D, 3.9D));
        // Beside each other, each in the lane of the other.
        assertTrue(TravelOrder.closesHole(5.4D, 1.55D, 0.85D, 4.93D));
        assertFalse(TravelOrder.closesHole(3D, 0D, 1.5D, 2D), "a small gain is no reason");
        assertFalse(TravelOrder.closesHole(5D, Double.NaN, 0D, 0D), "the leader has no slot");
    }

    @Test
    void lateInTheCloseUpAMemberAtItsSlotKeepsIt() {
        long late = JourneyPolicy.CLOSE_UP_TICKS / 2;
        assertTrue(TravelOrder.mayChangeSlots(13D, 1D, 1D, 11.8D, late - 1));
        assertFalse(TravelOrder.mayChangeSlots(13D, 1D, 1D, 11.8D, late));
        assertFalse(TravelOrder.mayChangeSlots(1D, 13D, 11.8D, 1D, late));
        assertTrue(TravelOrder.mayChangeSlots(2.7D, 2.5D, 0.1D, 0.3D, late), "both come nearer");
    }

    @Test
    void lanesFollowTheSideRoom() {
        assertEquals(3, TravelOrder.lanes(5D, OPEN));
        assertEquals(2, TravelOrder.lanes(2.5D, OPEN));
        assertEquals(1, TravelOrder.lanes(2.4D, OPEN));
        assertEquals(1, TravelOrder.lanes(Double.NaN, OPEN));
        assertEquals(3, TravelOrder.lanes(4D, TIGHT));
    }

    @Test
    void byDistanceIsNearestFirst() {
        UUID a = new UUID(0L, 1L);
        UUID b = new UUID(0L, 2L);
        UUID c = new UUID(0L, 3L);
        List<UUID> order = TravelOrder.byDistance(0D, 0D, List.of(a, b, c), new double[]{9D, 1D, 4D}, new double[]{0D, 0D, 0D});
        assertEquals(List.of(b, c, a), order);
    }

    @Test
    void openGroundMakesAWideWedge() {
        TravelOrder.Rows rows = laidOut(9, 1D, arc -> 6D);
        double[] expectedArcs = {94D, 94D, 88D, 88D, 88D, 82D, 82D, 82D, 76D};
        double[] expectedOffsets = {-2.5D, 2.5D, -5D, 0D, 5D, -5D, 0D, 5D, 0D};
        assertSlots(expectedArcs, expectedOffsets, rows);
    }

    @Test
    void rowsHoldOneTwoThreeThree() {
        // Row 1 is the lead animal; the row of an animal is its count of steps of 6 behind it.
        TravelOrder.Rows rows = laidOut(11, 1D, arc -> 6D);
        int[] inRow = new int[5];
        for (int i = 0; i < 11; i++) {
            inRow[(int) Math.round((100D - rows.arcOf(i)) / OPEN_PITCH)]++;
        }
        assertArrayEquals(new int[]{0, 2, 3, 3, 3}, inRow);
    }

    @Test
    void theOpenPitchOfGallimimusIsFourPointOneEightAndTheTightOneTwoPointEight() {
        assertEquals(4.18D, TravelOrder.openPitch(GALLIMIMUS, GALLIMIMUS), EPSILON);
        assertEquals(2.8D, TravelOrder.tightPitch(GALLIMIMUS, GALLIMIMUS), EPSILON);
    }

    @Test
    void theTightPitchOfABrachiosaurusIsItsTrunkLengthPlusOnePointOne() {
        TravelOrder.Size brachiosaurus = size(3.08D, 2.47D, 7.51D, 2.37D, 1D);
        assertEquals(6.65D, TravelOrder.tightPitch(brachiosaurus, brachiosaurus), EPSILON);
        assertEquals(10.59D, TravelOrder.openPitch(brachiosaurus, brachiosaurus), EPSILON);
    }

    @Test
    void aYoungFirstMemberDoesNotPullTheAdultsTogether() {
        // A young one of 60 % and an adult share the first row; the row keeps the step and the lanes of the adult.
        TravelOrder.Size young = size(1.23D, 0.40D, 2.95D, 0.80D * 0.6D, 0.6D);
        TravelOrder.Rows rows = new TravelOrder.Rows(arc -> 6D);
        rows.reserve(5);
        rows.setSize(0, young);
        for (int i = 1; i < 5; i++) {
            rows.setSize(i, GALLIMIMUS);
        }
        rows.start(100D, GALLIMIMUS);
        rows.lay(0, 5, 1D);
        assertEquals(100D - 4.18D, rows.arcOf(0), EPSILON);
        assertEquals(100D - 4.18D, rows.arcOf(1), EPSILON);
        assertEquals(3.8D, rows.offsetOf(1) - rows.offsetOf(0), EPSILON);
        assertEquals(100D - 8.36D, rows.arcOf(2), EPSILON, "the adult ahead sets the step of the second row");
    }

    @Test
    void aPitchOfTheSpeciesFileWinsAndFollowsTheSize() {
        TravelOrder.Size named = new TravelOrder.Size(GALLIMIMUS.spine(), 0.5D, 0.4D, 8D, 5D);
        assertEquals(4D, TravelOrder.openPitch(GALLIMIMUS, named), EPSILON);
        assertEquals(2.5D, TravelOrder.tightPitch(GALLIMIMUS, named), EPSILON);
    }

    @Test
    void aSpeciesWithNoReachInItsFileKeepsTheTightStep() {
        TravelOrder.Size box = new TravelOrder.Size(BodySpine.ofBox(2D, 2D), 1D, 2D, Double.NaN, Double.NaN);
        assertEquals(4D, TravelOrder.openPitch(box, box), EPSILON);
    }

    @Test
    void tightGroundUsesTheTightSpacing() {
        // Room 4: the first row (2 lanes wanted) still fits 5 apart; rows of 3 fit only 4 apart.
        TravelOrder.Rows rows = laidOut(7, 1D, arc -> 4D);
        double[] expectedArcs = {94D, 94D, 89.5D, 89.5D, 89.5D, 85D, 85D};
        double[] expectedOffsets = {-2.5D, 2.5D, -4D, 0D, 4D, -2D, 2D};
        assertSlots(expectedArcs, expectedOffsets, rows);
    }

    @Test
    void narrowGroundIsSingleFileAtTheTightSpacing() {
        TravelOrder.Rows rows = laidOut(5, 1D, arc -> 1D);
        for (int i = 0; i < 5; i++) {
            assertEquals(100D - (i + 1) * TIGHT_PITCH, rows.arcOf(i), EPSILON);
            assertEquals(0D, rows.offsetOf(i), EPSILON);
        }
    }

    @Test
    void fixedSpacingDebugUsesOneSpacingEverywhere() {
        TravelOrder.Rows rows = laidOut(3, 0D, arc -> 6D);
        assertSlots(new double[]{95.5D, 95.5D, 91D}, new double[]{-2D, 2D, 0D}, rows);
    }

    @Test
    void everyFollowerGetsItsOwnTargetInEveryKindOfGround() {
        for (double room : new double[]{Double.NaN, 1D, 2.5D, 4D, 6D}) {
            for (int followers = 1; followers <= 20; followers++) {
                TravelOrder.Rows rows = laidOut(followers, 1D, arc -> room);
                for (int i = 0; i < followers; i++) {
                    for (int j = i + 1; j < followers; j++) {
                        assertFalse(Math.abs(rows.arcOf(i) - rows.arcOf(j)) < EPSILON
                                        && Math.abs(rows.offsetOf(i) - rows.offsetOf(j)) < EPSILON,
                                "followers " + i + " and " + j + " share a target with side room " + room);
                    }
                }
            }
        }
    }

    @Test
    void aGapNarrowsOnlyTheRowsInsideIt() {
        // Rows that land in the gap (arc 83 to 90) go single file at the tight step; the open rows around it stay 6 apart.
        TravelOrder.Rows rows = laidOut(8, 1D, arc -> arc >= 83D && arc <= 90D ? 1D : 6D);
        double[] expectedArcs = {94D, 94D, 89.5D, 85D, 79D, 79D, 79D, 73D};
        for (int i = 0; i < 8; i++) {
            assertEquals(expectedArcs[i], rows.arcOf(i), EPSILON, "arc of follower " + i);
        }
    }

    @Test
    void eachPlaceKnowsWhetherItsRowIsOpenOrTight() {
        // The second row, 12 blocks behind the leader, lands in a gap with room for one lane.
        TravelOrder.Rows rows = laidOut(6, 1D, arc -> arc < 91D && arc > 80D ? 0D : 10D);
        assertEquals(1D, rows.formOf(0));
        assertEquals(1D, rows.formOf(1));
        assertEquals(0D, rows.formOf(2));
        assertEquals(0.5D, laidOut(6, 0.5D, arc -> 10D).formOf(5));
        assertEquals(0D, laidOut(6, 0D, arc -> 10D).formOf(0));
    }

    @Test
    void singleFollowerWalksOnTheTrail() {
        TravelOrder.Rows rows = laidOut(1, 1D, arc -> 6D);
        assertSlots(new double[]{94D}, new double[]{0D}, rows);
    }

    @Test
    void theGoalInALaneIsHeldInsideTheSideRoomThere() {
        // The room is 1 at arc 10 only: a slot looks ahead and is pulled in from arc 3 on, a goal at arc 8 is not.
        LeaderTrail trail = new LeaderTrail();
        for (int x = 0; x <= 20; x++) {
            float room = x == 10 ? 1F : 5F;
            trail.setRoom(trail.record(x, 64D, 0D), room, room);
        }
        assertEquals(4D, TravelOrder.inLane(trail, 8D, 4D).z(), EPSILON);
        assertEquals(1D, TravelOrder.slot(trail, 8D, 4D).z(), EPSILON);
        assertEquals(1D, TravelOrder.inLane(trail, 10D, 4D).z(), EPSILON);
        assertNull(TravelOrder.inLane(new LeaderTrail(), 8D, 4D));
    }

    @Test
    void followSpeedIsZeroAheadAndCatchesUpBehind() {
        assertEquals(0D, TravelOrder.followSpeed(-1D), EPSILON);
        assertEquals(0D, TravelOrder.followSpeed(TravelOrder.AHEAD_GAP), EPSILON);
        // Half-way up the ramp the ground speed is half the catch-up ground speed: the modifier is
        // CATCH_UP_SPEED x sqrt(0.5), because the ground speed is quadratic in the modifier.
        assertEquals(TravelOrder.CATCH_UP_SPEED * Math.sqrt(0.5D), TravelOrder.followSpeed(1.25D), EPSILON);
        assertEquals(TravelOrder.CATCH_UP_SPEED, TravelOrder.followSpeed(3D), EPSILON);
        assertEquals(TravelOrder.CATCH_UP_SPEED, TravelOrder.followSpeed(30D), EPSILON);
    }

    @Test
    void followerHoldsItsSlotBehindALeaderAtJourneySpeed() {
        // The ramp must reach the leader's journey speed well inside BEHIND_GAP, so a follower settles
        // about a block behind its slot instead of falling back to the catch-up gap.
        double fraction = (JourneyPolicy.JOURNEY_SPEED / TravelOrder.CATCH_UP_SPEED) * (JourneyPolicy.JOURNEY_SPEED / TravelOrder.CATCH_UP_SPEED);
        double equilibriumGap = TravelOrder.AHEAD_GAP + fraction * (TravelOrder.BEHIND_GAP - TravelOrder.AHEAD_GAP);
        assertEquals(JourneyPolicy.JOURNEY_SPEED, TravelOrder.followSpeed(equilibriumGap), 1.0E-6D);
        assertTrue(equilibriumGap < TravelOrder.TIGHT_MARGIN + 0.5D, "settles " + equilibriumGap + " behind the slot");
        // A follower in its slot still walks (above the animation stop threshold) until it is nearly there.
        assertTrue(TravelOrder.followSpeed(0D) >= GroundSpeed.WALK_STOP_MODIFIER);
    }

    @Test
    void followAimsAheadOfItsProjectionButNeverPastTheLeader() {
        LeaderTrail trail = straightTrail(20);
        assertEquals(13D, TravelOrder.follow(trail, 10D, 6D, 0D).x(), EPSILON);
        assertEquals(20D, TravelOrder.follow(trail, 19D, 15D, 0D).x(), EPSILON);
    }

    @Test
    void followKeepsTheLaneOffsetInsideTheSideRoom() {
        LeaderTrail trail = new LeaderTrail();
        for (int x = 0; x <= 20; x++) {
            trail.setRoom(trail.record(x, 64D, 0D), 1F, 5F);
        }
        // Travel along +x: positive offsets lie toward (-dirZ, dirX) = +z, negative toward -z.
        TravelOrder.Target left = TravelOrder.follow(trail, 10D, 6D, 4D);
        assertEquals(13D, left.x(), EPSILON);
        assertEquals(1D, left.z(), EPSILON);
        assertEquals(-4D, TravelOrder.follow(trail, 10D, 6D, -4D).z(), EPSILON);
    }

    @Test
    void followKeepsTheLaneOffsetInsideTheRoomAhead() {
        // Side room 5 up to x 15, then 1. A follower at arc 10 (look-ahead 13) already sees the narrowing
        // ROOM_AHEAD past its look-ahead point; one at arc 5 does not.
        LeaderTrail trail = new LeaderTrail();
        for (int x = 0; x <= 20; x++) {
            float room = x >= 16 ? 1F : 5F;
            trail.setRoom(trail.record(x, 64D, 0D), room, room);
        }
        assertEquals(1D, TravelOrder.follow(trail, 10D, 6D, 4D).z(), EPSILON);
        assertEquals(4D, TravelOrder.follow(trail, 5D, 1D, 4D).z(), EPSILON);
    }

    @Test
    void slotIsClampedLikeTheFollowersOwnTarget() {
        // Side room 1 toward +z and 5 toward -z up to x 15, then 1 both sides. The slot at arc 6 with lane
        // +4 is clamped to 1 (its side); lane -4 keeps -4; the slot at arc 10 with lane -4 sees the
        // narrowing LOOK_AHEAD + ROOM_AHEAD past it (x 17), as the follower standing there would.
        LeaderTrail trail = new LeaderTrail();
        for (int x = 0; x <= 20; x++) {
            trail.setRoom(trail.record(x, 64D, 0D), 1F, x >= 16 ? 1F : 5F);
        }
        TravelOrder.Target slot = TravelOrder.slot(trail, 6D, 4D);
        assertEquals(6D, slot.x(), EPSILON);
        assertEquals(64D, slot.y(), EPSILON);
        assertEquals(1D, slot.z(), EPSILON);
        assertEquals(-4D, TravelOrder.slot(trail, 6D, -4D).z(), EPSILON);
        assertEquals(-1D, TravelOrder.slot(trail, 10D, -4D).z(), EPSILON);
        // A follower standing at its slot steers to the same clamp.
        assertEquals(TravelOrder.follow(trail, 10D, 10D, -4D).z(), TravelOrder.slot(trail, 10D, -4D).z(), EPSILON);
    }

    @Test
    void slotHasNoOffsetWhereTheRoomIsUnknownAndNoneOnAnEmptyTrail() {
        assertEquals(0D, TravelOrder.slot(straightTrail(20), 6D, 4D).z(), EPSILON);
        assertNull(TravelOrder.slot(new LeaderTrail(), 6D, 4D));
    }

    @Test
    void followWaitsWhileItsTargetIsNotOnTheTrailYet() {
        LeaderTrail trail = straightTrail(5);
        assertEquals(0D, TravelOrder.follow(trail, 0D, -4D, 0D).speed(), EPSILON);
    }
}
