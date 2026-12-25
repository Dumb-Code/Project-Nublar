package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.dumbcode.projectnublar.api.dinosaur.BodySpine;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.LevelBodies.Body;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Unit tests of the snapshot of a level: its grid, its speeds and the seven questions. The animals
 * are adult Gallimimus that face along z: side by side they need 1.8 blocks, in a line 2.63.
 */
class LevelBodiesTest {
    private static final double EPSILON = 1.0E-9;

    /** So many bodies stand far away that a search reads the cells and not all bodies. */
    private static final int FAR_BODIES = 200;

    private static final DinoGroup HERD = TrunkGapTest.HERD;
    private static final DinoGroup OTHER_HERD = new DinoGroup(20);

    private static UUID id(long n) {
        return new UUID(0, n);
    }

    private static Body animal(int id, double x, double z) {
        return TrunkGapTest.gallimimus(id, x, z, 0);
    }

    private static LevelBodies snapshot(Body... bodies) {
        LevelBodies level = new LevelBodies();
        next(level, bodies);
        return level;
    }

    /** The snapshot of the next tick. */
    private static void next(LevelBodies level, Body... bodies) {
        level.begin(level.tick() == Long.MIN_VALUE ? 1 : level.tick() + 1);
        for (Body body : bodies) {
            level.add(body);
        }
        for (int i = 0; i < FAR_BODIES; i++) {
            level.add(animal(1000 + i, 5000 + 10 * i, 5000));
        }
    }

    private static Set<Integer> idsNear(LevelBodies level, double x, double z, double radius) {
        Set<Integer> ids = new HashSet<>();
        level.forEachNear(
                x, z, radius, body -> assertTrue(ids.add(body.entityId()), "a body came twice"));
        return ids;
    }

    // The grid.

    @Test
    void aBodySixteenPointOneBlocksAwayAcrossThreeCellsIsFoundWithARadiusOfSeventeen() {
        LevelBodies level = snapshot(animal(1, 7.9, 0), animal(2, 24, 0));
        assertEquals(Set.of(1, 2), idsNear(level, 7.9, 0, 17));
        assertEquals(Set.of(1, 2), idsNear(level, 24, 0, 17));
    }

    @Test
    void aBodyBeyondTheRadiusIsNotGiven() {
        LevelBodies level = snapshot(animal(1, 7.9, 0), animal(2, 24, 0));
        assertEquals(Set.of(1), idsNear(level, 7.9, 0, 16));
        // 12 along each side: in the square of the radius 16, and 16.97 blocks away.
        level = snapshot(animal(1, 0, 0), animal(2, 12, -12));
        assertEquals(Set.of(1), idsNear(level, 0, 0, 16));
        assertEquals(Set.of(1, 2), idsNear(level, 0, 0, 17));
    }

    @Test
    void
            aStandingGallimimusSixteenBlocksAwayIsFoundWithARadiusOfSixteenAndNotWithFifteenPointNine() {
        LevelBodies level = snapshot(animal(1, -3, 0), animal(2, -19, 0));
        assertEquals(Set.of(1, 2), idsNear(level, -3, 0, 16));
        assertEquals(Set.of(1), idsNear(level, -3, 0, 15.9));
    }

    @Test
    void
            aStandingGallimimusThirtyTwoBlocksAwayIsFoundWithARadiusOfThirtyTwoAndNotWithThirtyOnePointNine() {
        LevelBodies level = snapshot(animal(1, 0, 5), animal(2, 0, 37));
        assertEquals(Set.of(1, 2), idsNear(level, 0, 5, 32));
        assertEquals(Set.of(1), idsNear(level, 0, 5, 31.9));
    }

    @Test
    void bodiesOfTwoHerdsAreInOneSnapshot() {
        Body stranger = TrunkGapTest.body(2, OTHER_HERD, TrunkGapTest.BRACHIOSAURUS, 1, 3, 0, 0);
        LevelBodies level = snapshot(animal(1, 0, 0), stranger);
        assertEquals(Set.of(1, 2), idsNear(level, 0, 0, 5));
        assertSame(OTHER_HERD, level.bodyOf(id(2)).herd());
    }

    @Test
    void oneHundredBodiesInOneCellAreAllGiven() {
        Body[] crowd = new Body[100];
        Set<Integer> ids = new HashSet<>();
        for (int i = 0; i < crowd.length; i++) {
            crowd[i] = animal(i + 1, 8.1 + 0.07 * i, 8.5);
            ids.add(i + 1);
        }
        assertEquals(ids, idsNear(snapshot(crowd), 12, 12, 8));
    }

    @Test
    void aSearchWiderThanTheWorldOfTheBodiesGivesAllOfThem() {
        LevelBodies level = snapshot(animal(1, 0, 0));
        assertEquals(FAR_BODIES + 1, idsNear(level, 0, 0, 1.0E6).size());
    }

    @Test
    void aVisitorMayAskAQuestionOfItsOwn() {
        LevelBodies level = snapshot(animal(1, 0, 0), animal(2, 3, 0), animal(3, 6, 0));
        Set<Integer> ids = new HashSet<>();
        level.forEachNear(
                0,
                0,
                10,
                body -> {
                    ids.add(body.entityId());
                    level.forEachNear(5000, 5000, 100, far -> assertFalse(ids.contains(1000)));
                });
        assertEquals(Set.of(1, 2, 3), ids);
    }

    // The speeds.

    @Test
    void theSpeedIsTheMoveSinceTheSnapshotBeforePerTick() {
        LevelBodies level = snapshot(animal(1, 0, 0), animal(2, 10, 0));
        next(level, animal(2, 10.3, -0.4), animal(1, 0, 0), animal(3, 20, 0));
        assertEquals(0.3, level.bodyOf(id(2)).vx(), EPSILON);
        assertEquals(-0.4, level.bodyOf(id(2)).vz(), EPSILON);
        assertTrue(level.bodyOf(id(2)).isWalking());
        assertFalse(level.bodyOf(id(1)).isWalking());
        assertFalse(level.bodyOf(id(3)).isWalking(), "a body new to the snapshot has no speed");

        // Two ticks later it is 0.8 blocks on.
        level.begin(level.tick() + 2);
        level.add(animal(2, 11.1, -0.4));
        assertEquals(0.4, level.bodyOf(id(2)).vx(), EPSILON);
        assertEquals(1, level.count());
        assertNull(level.bodyOf(id(1)));
    }

    // The seven questions.

    /** Body 1 stands at the origin. It has the lowest id, so it yields to nobody of its herd. */
    private static LevelBodies herdOf(Body... others) {
        Body[] all = new Body[others.length + 1];
        all[0] = animal(1, 0, 0);
        System.arraycopy(others, 0, all, 1, others.length);
        return snapshot(all);
    }

    private static @Nullable Integer idOf(@Nullable Body body) {
        return body == null ? null : body.entityId();
    }

    private static Body self(LevelBodies level) {
        return level.bodyOf(id(1));
    }

    @Test
    void theCrowderIsTheNearestBodyThatMasksTheMove() {
        LevelBodies level = herdOf(animal(2, 0, 6), animal(3, 0, 4.5));
        assertEquals(3, idOf(level.crowder(self(level), 0, 1, 0.5)));
        assertNull(level.crowder(self(level), 0, -1, 0.5));
        assertNull(level.crowder(self(level), 0, 1, 0.1), "1.87 blocks of room for 1 block");
    }

    @Test
    void aBodyOfAnotherHerdMasksTheMoveToo() {
        LevelBodies level =
                herdOf(TrunkGapTest.body(2, OTHER_HERD, TrunkGapTest.GALLIMIMUS, 1, 0, 4, 0));
        assertEquals(2, idOf(level.crowder(self(level), 0, 1, 0.5)));
        assertEquals(2, idOf(level.nearestAhead(self(level), 0, 1, 10)));
    }

    @Test
    void aHeadingWhoseTurnSwingsTheTrunkIntoAnotherHerdIsMasked() {
        // Body 2 stands 1.65 beside the way along z. Body 1 faces 30 degrees away from it and is
        // clear. Turned along z it is 0.15 under the minimum, and the walk past body 2 never brings
        // it nearer.
        Body self = TrunkGapTest.gallimimus(1, 0, 0, 30);
        LevelBodies level =
                snapshot(
                        self,
                        TrunkGapTest.body(2, OTHER_HERD, TrunkGapTest.GALLIMIMUS, 1, 1.65, 0.8, 0));
        assertEquals(2, idOf(level.crowder(self, 0, 1, 0.05)));
        assertNull(level.crowder(self, -0.5, Math.sqrt(0.75), 0.05), "the way that it faces");
        level = snapshot(self, animal(2, 1.65, 0.8));
        assertNull(level.crowder(self, 0, 1, 0.05), "beside a mate a member may turn");
    }

    @Test
    void theTurnToAWayAsksForTheMateIntoWhichTheTrunkSwings() {
        // Along z the trunks lie 1.4 apart. Turned to x, the chest would come within 0.6 of it.
        Body self = animal(1, 0, 0);
        Body mate = animal(2, 2.2, 0);
        LevelBodies level = snapshot(self, mate);
        assertEquals(2, idOf(level.mateInTurn(self, 1, 0)));
        assertNull(level.mateInTurn(self, 0, 1), "the way that it faces");
        assertNull(snapshot(self, animal(2, 3.5, 0)).mateInTurn(self, 1, 0), "farther away");
    }

    @Test
    void aHalfTurnPastAMateAsksForItAlsoWhenItsEndIsClear() {
        Body self = animal(1, 0, 0);
        LevelBodies level = snapshot(self, animal(2, 2.2, 0), animal(3, -2.2, 0));
        assertNull(level.crowder(self, 0, -1, 0.05), "its end is as clear as its start");
        assertNotNull(level.mateInTurn(self, 0, -1));
    }

    @Test
    void aMateThatIsTooNearDoesNotCloseTheTurnAwayFromIt() {
        Body self = TrunkGapTest.gallimimus(1, 0, 0, -90);
        Body mate = TrunkGapTest.gallimimus(2, 2.4, 0, 0);
        LevelBodies level = snapshot(self, mate);
        assertTrue(HerdSpacing.trunkGap(self, mate) < HerdSpacing.GAP);
        assertNull(level.mateInTurn(self, -0.5, Math.sqrt(0.75)));
    }

    @Test
    void aTurnThatSweepsTheTrunkPastAnotherHerdIsMaskedAlsoWhenItsEndIsClear() {
        // Body 2 stands 2.2 beside body 1, on the side of yaw -90. The half turn is clear at both
        // ends. From yaw -10 it goes past body 2 (0.57 at the nearest), from yaw 10 it goes round
        // the other side.
        Body other = TrunkGapTest.body(2, OTHER_HERD, TrunkGapTest.GALLIMIMUS, 1, 2.2, 0, 0);
        Body self = TrunkGapTest.gallimimus(1, 0, 0, -10);
        assertEquals(2, idOf(snapshot(self, other).crowder(self, 0, -1, 0.05)));
        assertNull(snapshot(self, animal(2, 2.2, 0)).crowder(self, 0, -1, 0.05), "a mate");
        self = TrunkGapTest.gallimimus(1, 0, 0, 10);
        assertNull(snapshot(self, other).crowder(self, 0, -1, 0.05), "the free side");
    }

    @Test
    void onAPathATurnThatEndsTooNearToAnotherHerdIsHeldAlsoWhenTheWayIsFree() {
        // Body 1 looks 60 degrees away from its way (yaw 0) and is clear. On the way body 2 stands
        // 1.7 beside it, so it would walk along it with 0.9 between the trunks.
        Body self = TrunkGapTest.gallimimus(1, 0, 0, 60);
        Body other = TrunkGapTest.body(2, OTHER_HERD, TrunkGapTest.GALLIMIMUS, 1, 1.7, 0.6, 0);
        LevelBodies level = snapshot(self, other);
        assertEquals(2, idOf(level.turnBlocker(self, 50, 0, 1, 0.6, false)));
        assertNull(level.turnBlocker(self, 70, -1, 0, 0.6, false), "a turn away");
        level = snapshot(self, animal(2, 1.7, 0.6));
        assertNull(level.turnBlocker(self, 50, 0, 1, 0.6, false), "a mate");
    }

    @Test
    void ofTwoLeadersThatMeetTheOneThatStandsAskewIsStillAskedAside() {
        assertIsAskedAside(TrunkGapTest.TRICERATOPS, 3.0, 3.45);
        assertIsAskedAside(TrunkGapTest.BRACHIOSAURUS, 4.5, 4.2);
    }

    /**
     * Two leaders of two herds have met. The one that yields has stepped aside and stands with its
     * chest toward the line of the other. The chest still holds the other one, so it has to be
     * asked for one more step.
     *
     * @param beside how far beside the line the middle of the one that yields stands, in blocks.
     *     That is clear by the half widths.
     * @param ahead how far ahead of the other one it stands, in blocks
     */
    private static void assertIsAskedAside(BodySpine spine, double beside, double ahead) {
        Body first = TrunkGapTest.body(1, TrunkGapTest.HERD, spine, 1, 0, 0, 0);
        // It looks along -x, to the line.
        Body askew = TrunkGapTest.body(2, OTHER_HERD, spine, 1, beside, ahead, 90);
        LevelBodies level = snapshot(first, askew);
        assertTrue(HerdSpacing.trunkGap(first, askew) >= HerdSpacing.GAP, "both are clear now");
        assertEquals(2, idOf(level.blockerAt(first, 0, 1, HerdMoveControl.GUARD_AHEAD, false)));
        double width = 2 * spine.halfWidth();
        double byWidth = HerdSpacing.hardMinimum(width, width, false, false);
        assertTrue(beside > byWidth + CrowdRelief.SIDE_STEP_MARGIN, "clear by the half widths");
        assertTrue(beside < HerdSpacing.clearOfLine(first, askew, false), "not by the trunk");
    }

    @Test
    void inALaneBetweenTwoAnimalsOfAnotherHerdABodyGoesStraightOn() {
        // The logged places of a leader that stood for 1,000 ticks between two followers of the
        // other herd. Its way leads 6 degrees off its heading, and that turn is held.
        Body leader = triceratops(65, OTHER_HERD, 34.3615, 12.598, -89);
        Body north = triceratops(70, TrunkGapTest.HERD, 35.1801, 10.0857, 90);
        Body south = triceratops(71, TrunkGapTest.HERD, 33.54, 15.14, 90);
        LevelBodies level = snapshot(leader, north, south);
        double way = Math.toRadians(-95);
        double wayX = -Math.sin(way);
        double wayZ = Math.cos(way);
        assertEquals(70, idOf(level.turnBlocker(leader, -90, wayX, wayZ, 0.6, false)));
        assertTrue(level.mayGoStraightOn(leader, wayX, wayZ, 0.6, false));
        way = Math.toRadians(-140);
        assertFalse(
                level.mayGoStraightOn(leader, -Math.sin(way), Math.cos(way), 0.6, false),
                "its way leads 51 degrees off");
        Body ahead = triceratops(72, TrunkGapTest.HERD, 39.2, 12.6, 90);
        level = snapshot(leader, north, south, ahead);
        assertFalse(level.mayGoStraightOn(leader, wayX, wayZ, 0.6, false), "one stands ahead");
    }

    @Test
    void aBodyThatAHairHoldsOnItsWayGoesStraightOn() {
        // The other logged leader. It did not turn, and its way, 1 degree beside its heading, led
        // it nearer than the extra margin to the one beside it.
        Body leader = triceratops(149, OTHER_HERD, 34.08, 12.7042, -89);
        Body north = triceratops(154, TrunkGapTest.HERD, 35.3988, 10.2048, 90);
        Body south = triceratops(155, TrunkGapTest.HERD, 33.4934, 15.2924, 90);
        LevelBodies level = snapshot(leader, north, south);
        double way = Math.toRadians(-91);
        double wayX = -Math.sin(way);
        double wayZ = Math.cos(way);
        assertEquals(154, idOf(level.blockerAt(leader, wayX, wayZ, 0.6, false)));
        assertTrue(level.mayGoStraightOn(leader, wayX, wayZ, 0.6, false));
    }

    @Test
    void aTurnThatLeavesAnAnimalThatIsTooNearIsNotHeldByAMate() {
        // The logged leader 51: its turn swept past 49 of the other herd. A mate on its way stopped
        // the turn 0.04 too near to 49, and there it stood.
        Body leader = triceratops(51, OTHER_HERD, 31.58, 5.08, -12);
        Body other = triceratops(49, TrunkGapTest.HERD, 30.53, 8.42, -71);
        Body mate = triceratops(52, OTHER_HERD, 34.31, 7.85, 180);
        double way = Math.toRadians(-80);
        double wayX = -Math.sin(way);
        double wayZ = Math.cos(way);
        assertEquals(
                52, idOf(snapshot(leader, mate).turnBlocker(leader, -20, wayX, wayZ, 0.6, false)));
        LevelBodies level = snapshot(leader, other, mate);
        assertTrue(HerdSpacing.trunkGap(leader, other) < HerdSpacing.GAP);
        assertNull(level.turnBlocker(leader, -20, wayX, wayZ, 0.6, false));
    }

    @Test
    void aTurnOnAPathNeverSwingsThroughAnAnimalOfAnotherHerd() {
        // The logged leader 68: the way behind it was free, and its turn swung its chest through
        // 67.
        BodySpine spine = TrunkGapTest.BRACHIOSAURUS;
        Body leader = TrunkGapTest.body(68, OTHER_HERD, spine, 1, 30.45, 14.99, 180);
        Body other = TrunkGapTest.body(67, TrunkGapTest.HERD, spine, 1, 25.79, 15.51, -510);
        LevelBodies level = snapshot(leader, other);
        double way = Math.toRadians(20);
        double wayX = -Math.sin(way);
        double wayZ = Math.cos(way);
        assertNull(level.blockerAt(leader, wayX, wayZ, 0.6, false), "the way itself is free");
        assertEquals(67, idOf(level.turnBlocker(leader, 178, wayX, wayZ, 0.6, false)));
        // To the other side the trunk comes near, and the two never meet.
        double back = Math.toRadians(-160);
        double backX = -Math.sin(back);
        double backZ = Math.cos(back);
        assertNull(level.turnBlocker(leader, -178, backX, backZ, 0.6, false));
    }

    /** Nearer than the least gap of 1 on the way there, and never through the other one. */
    @Test
    void aTurnOnAPathThatSweepsTooNearToAnotherHerdIsHeldAlsoWhenItsEndIsClear() {
        double way = Math.toRadians(-160);
        double wayX = -Math.sin(way);
        double wayZ = Math.cos(way);
        Body walker = triceratops(1, OTHER_HERD, 0, 0, 0);
        Body other = triceratops(2, HERD, 3.2, 0, 0);
        Body atItsEnd = triceratops(1, OTHER_HERD, 0, 0, -160);
        Body onTheWay = triceratops(1, OTHER_HERD, 0, 0, -90);
        assertTrue(HerdSpacing.trunkGap(walker, other) > 1.05, "clear at the start");
        assertTrue(HerdSpacing.trunkGap(atItsEnd, other) > 1.05, "clear at the end");
        double sweep = HerdSpacing.trunkGap(onTheWay, other);
        assertTrue(sweep > 0.4 && sweep < 0.6, "on the way " + sweep);
        assertEquals(
                2, idOf(snapshot(walker, other).turnBlocker(walker, -10, wayX, wayZ, 0.6, false)));

        Body mate = triceratops(2, OTHER_HERD, 3.2, 0, 0);
        assertNull(snapshot(walker, mate).turnBlocker(walker, -10, wayX, wayZ, 0.6, false));
        // It is too near already, and the turn leads it away.
        assertNull(snapshot(onTheWay, other).turnBlocker(onTheWay, -100, wayX, wayZ, 0.6, false));
    }

    @Test
    void aTurnThatLeavesOneAnimalIsStillHeldBeforeItSwingsThroughAnother() {
        BodySpine spine = TrunkGapTest.BRACHIOSAURUS;
        Body leader = TrunkGapTest.body(68, OTHER_HERD, spine, 1, 30.45, 14.99, 180);
        Body through = TrunkGapTest.body(67, TrunkGapTest.HERD, spine, 1, 25.79, 15.51, -510);
        // It stands 0.9 beside the chest, on the side from which the turn leads away.
        Body left = TrunkGapTest.gallimimus(66, 32.935, 12.99, 180);
        double way = Math.toRadians(20);
        double wayX = -Math.sin(way);
        double wayZ = Math.cos(way);
        assertNull(snapshot(leader, left).turnBlocker(leader, 178, wayX, wayZ, 0.6, false));
        LevelBodies level = snapshot(leader, left, through);
        assertNotNull(level.turnBlocker(leader, 178, wayX, wayZ, 0.6, false));
    }

    @Test
    void insideOneHerdATurnMaySwingPastAMateAndIsHeldAlsoWhenItLeavesOne() {
        BodySpine spine = TrunkGapTest.BRACHIOSAURUS;
        Body walker = TrunkGapTest.body(68, OTHER_HERD, spine, 1, 30.45, 14.99, 180);
        Body mate = TrunkGapTest.body(67, OTHER_HERD, spine, 1, 25.79, 15.51, -510);
        double way = Math.toRadians(20);
        double wayX = -Math.sin(way);
        double wayZ = Math.cos(way);
        assertNull(snapshot(walker, mate).turnBlocker(walker, 178, wayX, wayZ, 0.6, false));
        // The places of 51, 49 and 52, now in one herd.
        Body turner = triceratops(51, OTHER_HERD, 31.58, 5.08, -12);
        Body left = triceratops(49, OTHER_HERD, 30.53, 8.42, -71);
        Body ahead = triceratops(52, OTHER_HERD, 34.31, 7.85, 180);
        way = Math.toRadians(-80);
        LevelBodies level = snapshot(turner, left, ahead);
        Body holder = level.turnBlocker(turner, -20, -Math.sin(way), Math.cos(way), 0.6, false);
        assertEquals(52, idOf(holder));
    }

    @Test
    void aWalkerWhoseTurnIsHeldNeedsRoomForItsChest() {
        // The trunk of a Brachiosaurus reaches 3.08 from its middle, that of a Gallimimus 1.23. An
        // animal 4.0 beside the line counts as clear for a walk past it, and not for the turn.
        BodySpine spine = TrunkGapTest.BRACHIOSAURUS;
        Body walker = TrunkGapTest.body(1, OTHER_HERD, spine, 1, 0, 0, 0);
        Body other = TrunkGapTest.gallimimus(2, 4, 0, 90);
        assertTrue(HerdSpacing.clearOfLine(walker, other, false) < 4);
        assertEquals(3.08 + 1.23, HerdSpacing.clearOfTurn(walker, other), 1e-6);
        assertEquals(2, idOf(snapshot(walker, other).turnBlocker(walker, -2, 1, 0, 0.6, false)));
    }

    @Test
    void aSpeciesWithNoSpineIsAskedAsideByItsHalfWidth() {
        Body walker = triceratops(1, OTHER_HERD, 0, 0, 0);
        BodySpine spine = BodySpine.ofBox(2.4, 3);
        Body box = TrunkGapTest.body(2, TrunkGapTest.HERD, spine, 1, 3, 3, 0);
        double clear = HerdSpacing.clearOfLine(walker, box, false);
        assertEquals(0.725 + 1.2 + HerdSpacing.GAP + HerdSpacing.OTHER_HERD_MARGIN, clear, 1e-6);
    }

    private static Body triceratops(int id, DinoGroup herd, double x, double z, float yaw) {
        return TrunkGapTest.body(id, herd, TrunkGapTest.TRICERATOPS, 1, x, z, yaw);
    }

    @Test
    void aMemberOnAHerdPathIsNotHeldByTheLeaderThatItHolds() {
        // The logged places of a herd of five that stood for 958 ticks: the mate 54 on its path and
        // the leader 51 face each other.
        Body leader = TrunkGapTest.gallimimus(51, 66.950, 68.356, 149.9F);
        Body mate = TrunkGapTest.gallimimus(54, 68.130, 65.327, 52.0F);
        LevelBodies level = snapshot(leader, mate);
        assertEquals(54, idOf(aheadOf(level, leader, false)));
        assertEquals(51, idOf(aheadOf(level, mate, false)));
        assertNull(aheadOf(level, mate, true), "it passes through the mates of its herd");
    }

    @Test
    void aMateThatStandsAskewIsAskedAsideAlsoWhereItsMiddleIsClear() {
        // The leader stands 2.2 beside the way of the member and looks to it. The half widths ask
        // for 1.8, and its chest still holds the member.
        Body leader = TrunkGapTest.gallimimus(1, 2.2, 2.4, 90);
        Body member = TrunkGapTest.gallimimus(2, 0, 0, 0);
        assertEquals(1, idOf(aheadOf(snapshot(leader, member), member, false)));
        assertTrue(2.2 > HerdSpacing.hardMinimum(0.8, 0.8, false, false), "clear by the middle");
        assertTrue(2.2 < HerdSpacing.clearOfLine(member, leader, false), "not by the trunk");
    }

    /** The body that the guard finds on the way that this one faces. */
    private static @Nullable Body aheadOf(LevelBodies level, Body body, boolean passesOwnHerd) {
        double yaw = Math.toRadians(body.yaw());
        return level.blockerAt(
                body, -Math.sin(yaw), Math.cos(yaw), HerdMoveControl.GUARD_AHEAD, passesOwnHerd);
    }

    @Test
    void aHalfTurnIsMaskedForABodyOnEitherSide() {
        // From yaw 90 to yaw -90 both ways round are equally long.
        Body self = TrunkGapTest.gallimimus(1, 0, 0, 90);
        for (double z : new double[] {-2.2, 2.2}) {
            Body other = TrunkGapTest.body(2, OTHER_HERD, TrunkGapTest.GALLIMIMUS, 1, 0, z, 90);
            Body crowder =
                    snapshot(self, other)
                            .crowder(self, ContextSteering.dirX(9), ContextSteering.dirZ(9), 0.05);
            assertEquals(2, idOf(crowder), "body 2 at z " + z);
        }
    }

    @Test
    void aBodyThatIsTooNearToAnotherHerdMayTurnAwayButNotDeeper() {
        // Body 2 stands 1.5 beside body 1, which looks half towards it (yaw -45): 0.11 between the
        // trunks. The ways away from it and along it are open, the way to it is closed.
        Body self = TrunkGapTest.gallimimus(1, 0, 0, -45);
        Body other = TrunkGapTest.body(2, OTHER_HERD, TrunkGapTest.GALLIMIMUS, 1, 1.5, 0, 0);
        LevelBodies level = snapshot(self, other);
        assertNull(level.crowder(self, -1, 0, 0.05), "away");
        assertNull(level.crowder(self, 0, 1, 0.05), "along it");
        assertEquals(2, idOf(level.crowder(self, 1, 0, 0.05)));
    }

    @Test
    void anAnimalKeepsALittleMoreThanTheLeastGapFromAnotherHerd() {
        // Side by side with 1.03 between the trunks, and a way that leads a little nearer.
        Body self = TrunkGapTest.gallimimus(1, 0, 0, 0);
        Body other = TrunkGapTest.body(2, OTHER_HERD, TrunkGapTest.GALLIMIMUS, 1, 1.83, 0, 0);
        double x = Math.sin(Math.toRadians(1));
        double z = Math.cos(Math.toRadians(1));
        assertEquals(2, idOf(snapshot(self, other).blockerAt(self, x, z, 0.6, false)));
        assertNull(snapshot(self, animal(2, 1.83, 0)).blockerAt(self, x, z, 0.6, false), "a mate");
        assertNull(snapshot(self, other).crowdedBy(self), "it is not too near");
    }

    /** Chest to chest, the longest trunks of the snapshot: 1.62 apart, and 1.02 after the step. */
    @Test
    void theSearchReachesAsFarAsTheMarginToAnotherHerd() {
        Body self = triceratops(1, HERD, 0, 0, 0);
        LevelBodies level = snapshot(self, triceratops(2, OTHER_HERD, 0, 5.62, 180));
        assertEquals(2, idOf(level.blockerAt(self, 0, 1, 0.6, false)), "the guard");
        assertEquals(2, idOf(level.crowder(self, 0, 1, 0.06)), "the steering");

        level = snapshot(self, triceratops(2, HERD, 0, 5.62, 180));
        assertNull(level.blockerAt(self, 0, 1, 0.6, false), "a mate");
        assertNull(level.crowder(self, 0, 1, 0.06), "a mate");
        level = snapshot(self, triceratops(2, OTHER_HERD, 0, 5.66, 180));
        assertNull(level.blockerAt(self, 0, 1, 0.6, false), "far enough away");
        assertNull(level.crowder(self, 0, 1, 0.06), "far enough away");
    }

    @Test
    void onlyAWalkingBodyThatGoesFirstMovesOnInThePrediction() {
        // Between two members with no rank the lower id goes first.
        LevelBodies level = snapshot(animal(1, -5, 4), animal(2, 0, 0), animal(3, 5, 4));
        next(level, animal(1, -4.6, 4), animal(2, 0, 0), animal(3, 4.6, 4));
        Body first = level.bodyOf(id(1));
        Body self = level.bodyOf(id(2));
        Body last = level.bodyOf(id(3));
        assertTrue(LevelBodies.isPredicted(self, first));
        assertFalse(LevelBodies.isPredicted(self, last), "it waits for this one");
        assertFalse(LevelBodies.isPredicted(last, self), "a standing body stands");
        // Body 1 crosses the way within 10 ticks. Body 3 stands beside the way for the question.
        assertEquals(1, idOf(level.crowder(self, 0, 1, 0.2)));
        assertEquals(0.4, first.speedAlong(1, 0), EPSILON);
        assertEquals(0, first.speedAlong(-1, 0), EPSILON);
    }

    @Test
    void tightGroundOfEitherBodyLowersTheGap() {
        Body tight =
                new Body(
                        2,
                        id(2),
                        HERD,
                        0,
                        64,
                        2.4,
                        0,
                        0,
                        0,
                        1,
                        TrunkGapTest.GALLIMIMUS,
                        440,
                        false,
                        true,
                        false,
                        false);
        LevelBodies level = herdOf(tight);
        // 0.77 blocks between the trunks: more than the 0.5 of tight ground, less than the 1.
        assertNull(level.crowdedBy(level.bodyOf(id(2))));
        assertTrue(level.inside(self(level)).isEmpty());
        level = herdOf(animal(2, 0, 2.4));
        assertEquals(1, idOf(level.crowdedBy(level.bodyOf(id(2)))));
        assertEquals(1, level.inside(self(level)).size());
    }

    @Test
    void theGuardFindsTheBodyAhead() {
        LevelBodies level = herdOf(animal(2, 0, 3));
        assertEquals(2, idOf(level.blockerAt(self(level), 0, 1, 0.6, false)));
        assertNull(level.blockerAt(self(level), 0, -1, 0.6, false));
    }

    @Test
    void onAFallbackPathOnlyABodyOfAnotherHerdStopsTheGuard() {
        LevelBodies level = herdOf(animal(2, 0, 3));
        assertNull(level.blockerAt(self(level), 0, 1, 0.6, true));
        level = herdOf(TrunkGapTest.body(2, OTHER_HERD, TrunkGapTest.GALLIMIMUS, 1, 0, 3, 0));
        assertEquals(2, idOf(level.blockerAt(self(level), 0, 1, 0.6, true)));
    }

    @Test
    void theGuardLetsAFollowerHoldATightSlotBehindAMateThatWalksAsFast() {
        LevelBodies level = snapshot(animal(1, 0, 2.7), animal(2, 0, -0.1));
        next(level, animal(1, 0, 2.8), animal(2, 0, 0));
        Body follower = level.bodyOf(id(2));
        assertNull(level.blockerAt(follower, 0, 1, 0.6, false));
        // The mate stops: 1.17 blocks between the trunks, and 0.57 after the look ahead.
        next(level, animal(1, 0, 2.8), animal(2, 0, 0));
        assertEquals(1, idOf(level.blockerAt(level.bodyOf(id(2)), 0, 1, 0.6, false)));
    }

    @Test
    void aTurnThatSwingsTheTrunkIntoAMateOnThatWayIsBlocked() {
        // Side by side at 1.9, both face along z. The mate stands on the way along x.
        LevelBodies level = herdOf(animal(2, 1.9, 0));
        Body self = self(level);
        assertEquals(2, idOf(level.turnBlocker(self, -10, 1, 0, 0.6, false)));
        assertNull(level.turnBlocker(self, 10, -1, 0, 0.6, false), "the way out on the other side");
        assertNull(level.turnBlocker(self, -10, 1, 0, 0.6, true), "it passes its own herd");
        assertNull(level.turnBlocker(self, 0, 1, 0, 0.6, false), "it did not turn");
        // The trunk swings past the mate, but the way behind is free.
        assertNull(level.turnBlocker(self, -10, 0, -1, 0.6, false));
    }

    @ParameterizedTest
    @ValueSource(doubles = {0.12, 0.198, 0.25})
    void aFasterBodyThatComesFromBehindDoesNotHoldTheGuard(double pace) {
        // Body 1 goes first. It walks behind the one that asks, 1.05 blocks from trunk to trunk.
        LevelBodies level = snapshot(animal(1, 0, -2.68 - pace), animal(2, 0, -0.088));
        next(level, animal(1, 0, -2.68), animal(2, 0, 0));
        assertNull(level.blockerAt(level.bodyOf(id(2)), 0, 1, 0.6, false));
    }

    @Test
    void theRowStepOfAJourneyCountsOnlyWhileTheHerdTravels() {
        // A journey through a narrow place, so the rows are close: 2.8 and not 4.18.
        DinoGroup herd = herdOnANarrowTrail();
        Body follower = TrunkGapTest.body(3, herd, TrunkGapTest.GALLIMIMUS, 1, 0, 0, 0);
        Body ahead = TrunkGapTest.body(2, herd, TrunkGapTest.GALLIMIMUS, 1, 0, 10, 0);
        LevelBodies level = snapshot(ahead, follower);
        double left = ContextSteering.MATCH_SETTLE_FREE;
        assertEquals(10 - 2.8 + left, level.freeTo(follower, ahead, 0, 1), EPSILON);
        herd.endJourney(0, 64, 40);
        assertEquals(10 - 4.18 + left, level.freeTo(follower, ahead, 0, 1), EPSILON);
    }

    /** A herd of three on a journey along z, laid out in tight ground. */
    private static DinoGroup herdOnANarrowTrail() {
        TravelOrder.Members members = new WalkingMembers();
        DinoGroup herd = new DinoGroup(20);
        for (int i = 1; i <= 3; i++) {
            herd.add(id(i), new Loaded());
        }
        herd.startJourney(JourneyPolicy.Kind.ROAM, 0, 64, 100, List.of(id(2), id(3)), 0);
        for (int z = 0; z <= 40; z++) {
            herd.trail().setRoom(herd.trail().record(0, 64, z), 0.5F, 0.5F);
        }
        herd.refreshLayout(1, Band.Rule.ONE_BAND, members);
        return herd;
    }

    /** Every member is loaded, and the lowest id leads. */
    private static final class Loaded implements DinoGroup.Roster {
        @Override
        public boolean isPresent(UUID member) {
            return true;
        }

        @Override
        public float dominance(UUID member) {
            return -member.getLeastSignificantBits();
        }
    }

    /** Adult Gallimimus that all walk along, and stand at the start of the trail. */
    private static final class WalkingMembers implements TravelOrder.Members {
        @Override
        public boolean isPresent(UUID member) {
            return true;
        }

        @Override
        public TravelOrder.Size sizeOf(UUID member, TravelOrder.@Nullable Size last) {
            return new TravelOrder.Size(TrunkGapTest.GALLIMIMUS, 1, 0.8, Double.NaN, Double.NaN);
        }

        @Override
        public boolean walksAlong(UUID member) {
            return true;
        }

        @Override
        public double x(UUID member) {
            return 0;
        }

        @Override
        public double z(UUID member) {
            return 0;
        }
    }

    @Test
    void theNearestAheadIsTheBodyThatLimitsTheWay() {
        LevelBodies level = herdOf(animal(2, 0, 9), animal(3, 0, 6), animal(4, 5, 0));
        assertEquals(3, idOf(level.nearestAhead(self(level), 0, 1, 10)));
        assertEquals(2.82, level.freeTo(self(level), level.bodyOf(id(3)), 0, 1), EPSILON);
        assertNull(level.nearestAhead(self(level), 0, 1, 2.8), "beyond the cap");
        assertNull(level.nearestAhead(self(level), -1, 0, 10), "nobody on that side");
        assertEquals(
                Double.POSITIVE_INFINITY, level.freeTo(self(level), level.bodyOf(id(3)), 0, -1));
    }

    @Test
    void aWalkerDoesNotSlowForABodyThatItDoesNotSee() {
        // It faces along z and wants to turn back: the body behind it waits, not this one.
        LevelBodies level = herdOf(animal(2, 0, -5));
        assertNull(level.nearestAhead(self(level), 0, -1, 10));
        // The hard minimum holds all round.
        assertEquals(2, idOf(level.crowder(self(level), 0, -1, 0.5)));
        // 110 degrees to the side it does see.
        level = herdOf(animal(2, 5, -1.8));
        assertEquals(2, idOf(level.nearestAhead(self(level), 0.94, -0.34, 10)));
    }

    @Test
    void aBodyInACaveBelowIsNotInTheWay() {
        Body below =
                new Body(
                        2,
                        id(2),
                        OTHER_HERD,
                        0,
                        60,
                        3,
                        0,
                        0,
                        0,
                        1,
                        TrunkGapTest.GALLIMIMUS,
                        440,
                        false,
                        false,
                        false,
                        false);
        LevelBodies level = herdOf(below);
        Body self = self(level);
        assertNull(level.crowder(self, 0, 1, 0.5));
        assertNull(level.blockerAt(self, 0, 1, 0.6, false));
        assertNull(level.nearestAhead(self, 0, 1, 10));
        assertFalse(level.anyWithin(self, 0, 1, 5));
        assertEquals(Set.of(1, 2), idsNear(level, 0, 0, 5), "the search itself has no such rule");
    }

    @Test
    void anyWithinSeesABodyInsideTheSpacing() {
        LevelBodies level = herdOf(animal(2, 0, 6));
        assertTrue(level.anyWithin(self(level), 0, 2.5, 3.8));
        assertFalse(level.anyWithin(self(level), 0, 2, 3.8));
        assertFalse(level.anyWithin(self(level), 0, -1, 3.8), "it does not count itself");
    }

    @Test
    void theOneThatYieldsIsCrowdedAndTheOtherStaysPut() {
        LevelBodies level = herdOf(animal(2, 1, 0));
        assertEquals(1, idOf(level.crowdedBy(level.bodyOf(id(2)))));
        assertNull(level.crowdedBy(self(level)));
        level = herdOf(animal(2, 1.81, 0));
        assertNull(level.crowdedBy(level.bodyOf(id(2))));
    }

    @Test
    void insideListsOnlyTheBodiesThatAreTooNear() {
        LevelBodies level = herdOf(animal(2, 1, 0), animal(3, 9, 0));
        List<HerdSpacing.Neighbour> inside = level.inside(self(level));
        assertEquals(1, inside.size());
        assertEquals(1, inside.getFirst().dx(), EPSILON);
        assertEquals(1.8, inside.getFirst().space(), EPSILON);
        assertTrue(level.inside(level.bodyOf(id(3))).isEmpty());
    }

    @Test
    void threeBodiesOnOneSpotPartInThreeDirections() {
        LevelBodies level = herdOf(animal(2, 0, 0), animal(3, 0, 0));
        var first = HerdSpacing.away(level.inside(level.bodyOf(id(2))));
        var second = HerdSpacing.away(level.inside(level.bodyOf(id(3))));
        assertEquals(1, first.length(), EPSILON);
        assertEquals(1, second.length(), EPSILON);
        // Not nearly the same way: the angle between them is 137.5 degrees.
        assertEquals(Math.cos(Math.toRadians(137.5)), first.dot(second), 1.0E-6);
    }
}
