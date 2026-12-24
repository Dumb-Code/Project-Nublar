package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import net.dumbcode.projectnublar.api.dinosaur.BodySpine;
import net.dumbcode.projectnublar.api.dinosaur.BodySpine.TrunkBox;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.HerdSpacing.Trunk;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.LevelBodies.Body;
import org.junit.jupiter.api.Test;

/** Unit tests of the trunk of a body as a capsule. A yaw of 0 faces along z, one of -90 along x. */
class TrunkGapTest {
    /** The spines of two species files. */
    static final BodySpine GALLIMIMUS =
            new BodySpine(
                    2.20,
                    1.23,
                    0.40,
                    2.95,
                    0.40,
                    new TrunkBox(0.82, 0.81, 1.32, 2.39),
                    new TrunkBox(0.01, 0.81, 1.32, 2.39));

    static final BodySpine TRICERATOPS =
            new BodySpine(
                    3.46,
                    2.00,
                    1.35,
                    3.88,
                    0.725,
                    new TrunkBox(1.17, 1.67, 0.90, 2.81),
                    new TrunkBox(-0.51, 1.67, 0.90, 2.81));

    static final BodySpine BRACHIOSAURUS =
            new BodySpine(
                    3.45,
                    3.08,
                    2.47,
                    7.51,
                    1.185,
                    new TrunkBox(1.69, 2.77, 1.72, 5.74),
                    new TrunkBox(-1.09, 2.77, 1.72, 5.74));

    static final DinoGroup HERD = new DinoGroup(200);

    private static final double EPSILON = 1.0E-9;

    /** An adult Gallimimus of {@link #HERD} that stands at (x, z) and faces a yaw. */
    static Body gallimimus(int id, double x, double z, float yaw) {
        return body(id, HERD, GALLIMIMUS, 1, x, z, yaw);
    }

    static Body body(
            int id,
            DinoGroup herd,
            BodySpine spine,
            double sizeRatio,
            double x,
            double z,
            float yaw) {
        double massKg = spine == BRACHIOSAURUS ? 56_000 : 440;
        return new Body(
                id,
                new UUID(0, id),
                herd,
                x,
                64,
                z,
                0,
                0,
                yaw,
                sizeRatio,
                spine,
                massKg * sizeRatio * sizeRatio * sizeRatio,
                false,
                false,
                false,
                false);
    }

    private static Body brachiosaurus(int id, double z) {
        return body(id, HERD, BRACHIOSAURUS, 1, 0, z, 0);
    }

    private static Trunk trunk(double x, double z, float yaw) {
        return Trunk.of(gallimimus(1, x, z, yaw));
    }

    @Test
    void twoGallimimusSideBySideAtOnePointEightBlocksHaveAGapOfOne() {
        Body left = gallimimus(1, 0, 0, 0);
        assertEquals(1, HerdSpacing.trunkGap(left, gallimimus(2, 1.8, 0, 0)), EPSILON);
        assertEquals(0.5, HerdSpacing.trunkGap(left, gallimimus(2, 1.3, 0, 0)), EPSILON);
        assertEquals(1, HerdSpacing.trunkGap(gallimimus(2, 1.8, 0, 0), left), EPSILON);
    }

    @Test
    void inLineTheyNeedTwoPointSixThree() {
        Body follower = gallimimus(1, 0, 0, 0);
        assertEquals(1, HerdSpacing.trunkGap(follower, gallimimus(2, 0, 2.63, 0)), EPSILON);
        assertTrue(HerdSpacing.trunkGap(follower, gallimimus(2, 0, 2.6, 0)) < 1);
        // Chest to chest, 1.23 and 1.23 and the gap.
        assertEquals(1, HerdSpacing.trunkGap(follower, gallimimus(2, 0, 3.46, 180)), EPSILON);
    }

    @Test
    void twoBrachiosaurusInLineAtThreePointFourOverlap() {
        Body follower = brachiosaurus(1, 0);
        assertEquals(-2.15, HerdSpacing.trunkGap(follower, brachiosaurus(2, 3.4)), EPSILON);
        assertEquals(1, HerdSpacing.trunkGap(follower, brachiosaurus(2, 6.55)), EPSILON);
    }

    @Test
    void aHalfGrownAnimalHasHalfTheCapsule() {
        Body follower = body(1, HERD, GALLIMIMUS, 0.5, 0, 0, 0);
        Body beside = body(2, HERD, GALLIMIMUS, 0.5, 1.4, 0, 0);
        Body ahead = body(3, HERD, GALLIMIMUS, 0.5, 0, 1.815, 0);
        assertEquals(1, HerdSpacing.trunkGap(follower, beside), EPSILON);
        assertEquals(1, HerdSpacing.trunkGap(follower, ahead), EPSILON);
    }

    @Test
    void crossedTrunksOverlapByTheirWidths() {
        // One stands across the chest of the other: the two axes cross.
        Body across = body(2, HERD, BRACHIOSAURUS, 1, 0, 1, -90);
        assertEquals(-2.37, HerdSpacing.trunkGap(brachiosaurus(1, 0), across), EPSILON);
    }

    @Test
    void anAnimalWithNoReachIsACircle() {
        BodySpine box = BodySpine.ofBox(2, 3);
        Body one = body(1, HERD, box, 1, 0, 0, 30);
        assertEquals(1, HerdSpacing.trunkGap(one, body(2, HERD, box, 1, 0, 3, 70)), EPSILON);
        assertEquals(1, HerdSpacing.trunkGap(one, body(2, HERD, box, 1, -3, 0, 0)), EPSILON);
    }

    @Test
    void theChestIsAtTheTailTipAtFourPointOneEight() {
        Body follower = gallimimus(1, 0, 0, 0);
        assertEquals(
                0, HerdSpacing.chestBehindTail(follower, gallimimus(2, 0, 4.18, 0)), EPSILON);
        assertEquals(
                -1.38, HerdSpacing.chestBehindTail(follower, gallimimus(2, 0, 2.8, 0)), EPSILON);
    }

    // The mask and the guard, each with the open gap of 1 block.

    @Test
    void headingStraightAtAStandingBodyCrowds() {
        Trunk ahead = trunk(0, 6, 0);
        // 3.37 blocks of room; within 10 ticks it goes 3.5 blocks, and 3.3 with the slower step.
        assertTrue(HerdSpacing.wouldCrowd(trunk(0, 0, 0), 0, 0.35, ahead, 0, 0, 1, 10));
        assertFalse(HerdSpacing.wouldCrowd(trunk(0, 0, 0), 0, 0.33, ahead, 0, 0, 1, 10));
        // A body that goes away as fast is never reached.
        assertFalse(HerdSpacing.wouldCrowd(trunk(0, 0, 0), 0, 0.35, ahead, 0, 0.35, 1, 10));
    }

    @Test
    void passingWideDoesNotCrowd() {
        assertFalse(HerdSpacing.wouldCrowd(trunk(0, 0, 0), 0, 0.5, trunk(1.81, 3, 0), 0, 0, 1, 10));
        assertTrue(HerdSpacing.wouldCrowd(trunk(0, 0, 0), 0, 0.5, trunk(1.79, 3, 0), 0, 0, 1, 10));
    }

    @Test
    void aBodyThatIsPassedBetweenTwoLooksCrowds() {
        // It starts and ends 5 blocks from the other one, and goes through it in between.
        assertTrue(HerdSpacing.wouldCrowd(trunk(0, 0, 0), 0, 1, trunk(0, 5, -90), 0, 0, 1, 10));
    }

    @Test
    void steppingAwayWhenAlreadyTooCloseIsAllowed() {
        Trunk own = trunk(0, 0, 90);
        assertFalse(HerdSpacing.wouldCrowd(own, -0.3, 0, trunk(1, 0, 0), 0, 0, 1, 10));
        assertTrue(
                HerdSpacing.wouldCrowd(
                        own.facing(1, 0), 0.3, 0, trunk(1.9, 0, 0), 0, 0, 1, 10));
        // Axes that cross: only the way out is open.
        assertFalse(HerdSpacing.wouldCrowd(own, -0.3, 0, trunk(0.1, 0, 90), 0, 0, 1, 10));
        assertTrue(HerdSpacing.wouldCrowd(own, 0.3, 0, trunk(0.1, 0, 90), 0, 0, 1, 10));
    }

    @Test
    void standingStillNeverCrowds() {
        assertFalse(HerdSpacing.wouldCrowd(trunk(0, 0, 0), 0, 0, trunk(1, 0, 0), 0, 0, 1, 10));
    }

    @Test
    void stepCrowdsOnlyWhenGettingCloser() {
        Trunk own = trunk(0, 0, 0);
        assertTrue(HerdSpacing.stepCrowds(own, 0, 0.6, trunk(0, 3.2, 0), 1));
        assertFalse(HerdSpacing.stepCrowds(own, 0, 0.6, trunk(0, 3.24, 0), 1));
        assertFalse(HerdSpacing.stepCrowds(own, 0, -0.6, trunk(0, 2, 0), 1));
    }

    // How far a walker is free to go.

    @Test
    void inOpenGroundAFollowerIsFreeToTheTailTipAndInTightGroundToTheTrunk() {
        Body follower = gallimimus(1, 0, 0, 0);
        Body ahead = gallimimus(2, 0, 6, 0);
        // The slot is 4.18 blocks behind, and 1 block of the free distance is left there.
        assertEquals(2.82, free(follower, ahead, Double.NaN), EPSILON);
        assertEquals(2.82, free(follower, ahead, 4.18), EPSILON);
        // With the tight pitch the slot is 2.8 blocks behind.
        assertEquals(4.2, free(follower, ahead, 2.8), EPSILON);
    }

    @Test
    void aBodyBehindOrBesideTheWayLeavesItFree() {
        Body walker = gallimimus(1, 0, 0, 0);
        assertEquals(
                Double.POSITIVE_INFINITY, free(walker, gallimimus(2, 0, -5, 0), Double.NaN));
        assertEquals(
                Double.POSITIVE_INFINITY, free(walker, gallimimus(2, 1.81, 5, 0), Double.NaN));
        // It is too near already, but the walker goes away from it.
        assertEquals(
                Double.POSITIVE_INFINITY, free(walker, gallimimus(2, 0, -1, 0), Double.NaN));
    }

    @Test
    void theLongSideOfABodyAcrossTheWayStopsTheWalker() {
        // The Brachiosaurus faces along x. Its side is 1.185 blocks from its middle, the chest of
        // the walker 1.23 from its own, and 1 block stays free between them.
        Body across = body(2, HERD, BRACHIOSAURUS, 1, -0.5, 10, -90);
        double hardMinimum = 10 - 1.185 - 1.23 - 1;
        assertEquals(
                hardMinimum,
                Trunk.of(gallimimus(1, 0, 0, 0)).freeAhead(Trunk.of(across), 1),
                EPSILON);
    }

    @Test
    void aTurnThatComesTooNearOnlyAtAPoseInItsMiddleIsSeen() {
        // Body 2 looks away and stands so that body 1 comes 0.003 under the gap at yaw 130 only: 5
        // degrees beside that it is clear again.
        double angle = Math.toRadians(130);
        Body other = gallimimus(2, -Math.sin(angle) * 2.677, Math.cos(angle) * 2.677, 130);
        Trunk standing = trunk(0, 0, 0);
        double end = Math.toRadians(150);
        Trunk turned = standing.facing(-Math.sin(end), Math.cos(end));
        assertTrue(HerdSpacing.turnCrowds(standing, turned, Trunk.of(other), 1.05));
        assertFalse(HerdSpacing.turnCrowds(standing, turned, Trunk.of(other), 1.046));
    }

    private static double free(Body walker, Body ahead, double laidPitch) {
        return HerdSpacing.freeBehind(walker, ahead, Trunk.of(walker), Trunk.of(ahead), laidPitch);
    }

    // Who yields, and which bodies meet.

    @Test
    void aMateHasPassedWhenItsHipIsPastTheTrunkOfTheOneThatStandsAside() {
        // The one aside looks along the way: its chest reaches 1.23 ahead. The hip of the walker is
        // 0.40 behind its middle.
        Body aside = gallimimus(1, 2.5, 0, 0);
        assertFalse(HerdSpacing.hasPassed(walker(0, 1.6, 0, true), aside, 0, 1));
        assertTrue(HerdSpacing.hasPassed(walker(0, 1.7, 0, true), aside, 0, 1));
        // Across the way it reaches only its half width, 0.40.
        Body across = gallimimus(1, 2.5, 0, 90);
        assertFalse(HerdSpacing.hasPassed(walker(0, 0.7, 0, true), across, 0, 1));
        assertTrue(HerdSpacing.hasPassed(walker(0, 0.9, 0, true), across, 0, 1));
    }

    @Test
    void nobodyStandsAsideForAMateThatGoesAnotherWayOrNowhere() {
        Body aside = gallimimus(1, 2.5, 0, 0);
        assertFalse(HerdSpacing.hasPassed(walker(0, -3, 80, true), aside, 0, 1));
        assertTrue(HerdSpacing.hasPassed(walker(0, -3, 100, true), aside, 0, 1), "turned away");
        assertFalse(
                HerdSpacing.hasPassed(walker(0, -3, 0, false), aside, 0, 1), "between two walks");
    }

    /** A Gallimimus with a way to go, or without one. */
    private static Body walker(double x, double z, float yaw, boolean wantsToMove) {
        return new Body(
                2,
                new UUID(0, 2),
                HERD,
                x,
                64,
                z,
                0,
                0,
                yaw,
                1,
                GALLIMIMUS,
                440,
                false,
                false,
                wantsToMove,
                false);
    }

    @Test
    void betweenTwoHerdsTheLighterBodyYieldsThenTheHigherEntityId() {
        DinoGroup other = new DinoGroup(5);
        Body small = gallimimus(1, 0, 0, 0);
        Body large = body(2, other, BRACHIOSAURUS, 1, 5, 0, 0);
        assertTrue(HerdSpacing.yields(small, large));
        assertFalse(HerdSpacing.yields(large, small));
        Body equal = body(3, other, GALLIMIMUS, 1, 5, 0, 0);
        assertTrue(HerdSpacing.yields(equal, small));
        assertFalse(HerdSpacing.yields(small, equal));
    }

    @Test
    void aBodyInACaveUnderAnotherOneIsNotInItsWay() {
        Body above = gallimimus(1, 0, 0, 0);
        assertTrue(HerdSpacing.meetInHeight(above, lowered(2, 2.3)));
        assertTrue(HerdSpacing.meetInHeight(lowered(2, 2.3), above));
        assertFalse(HerdSpacing.meetInHeight(above, lowered(2, 2.4)));
        assertFalse(HerdSpacing.meetInHeight(lowered(2, 2.4), above));
    }

    private static Body lowered(int id, double blocks) {
        Body body = gallimimus(id, 0, 0, 0);
        return new Body(
                id,
                body.id(),
                HERD,
                0,
                64 - blocks,
                0,
                0,
                0,
                0,
                1,
                GALLIMIMUS,
                body.massKg(),
                false,
                false,
                false,
                false);
    }
}
