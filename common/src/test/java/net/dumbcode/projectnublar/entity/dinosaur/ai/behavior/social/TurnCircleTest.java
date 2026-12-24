package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** The numbers are those of an adult Tyrannosaurus: walk 2.2, run 6.5 blocks per second. */
class TurnCircleTest {
    private static final double WALK = 0.11;
    private static final double RUN = 0.325;
    private static final double RADIUS = 5;
    private static final double TOP = 10;

    /** From its nose to the tip of its tail, in blocks. */
    private static final double LENGTH = 10.8;

    private static final TurnCircle TYRANNOSAURUS = circle(WALK, RUN, RADIUS);
    private static final double TOLERANCE = 0.001;

    /** 10 x 2.6 / 10.8. The Brachiosaurus, 10.96 long, needs 80 ticks: 4 seconds. */
    @Test
    void aLongAnimalTurnsSlowlyOnTheSpot() {
        assertEquals(2.407, TYRANNOSAURUS.turnDegrees(0), TOLERANCE);
        assertEquals(80, 180 / TurnCircle.slowTurnDegrees(TOP, 10.96), 5);
        // The Velociraptor, the shortest of the six adults.
        assertEquals(5.64, TurnCircle.slowTurnDegrees(TOP, 4.61), TOLERANCE);
        assertTrue(TurnCircle.slowTurnDegrees(30, 10.96) > TurnCircle.slowTurnDegrees(10, 10.96));
    }

    /**
     * The Brachiosaurus of its species file: a curve of 3.1 blocks at its walk, so a half turn
     * takes 150 ticks and the ramps. On the spot it needs 76, as with no curve of its own.
     */
    @Test
    void aSpeciesCanHaveAWideCurveAtItsWalk() {
        TurnCircle wide = brachiosaurus(3.1);
        assertEquals(3.1, wide.radiusBlocks(0.065), TOLERANCE);
        assertEquals(1.201, wide.turnDegrees(0.065), TOLERANCE);
        assertEquals(brachiosaurus(0).turnDegrees(0), wide.turnDegrees(0), TOLERANCE);
        assertEquals(6, brachiosaurus(9).radiusBlocks(0.065), TOLERANCE, "no wider than its run");
        assertEquals(TOP, brachiosaurus(0.1).turnDegrees(0.065), TOLERANCE);
    }

    /** The Velociraptor of its species file turns at its top rate at its walk and on the spot. */
    @Test
    void aNimbleSpeciesTurnsFastOnTheSpotToo() {
        double slow = TurnCircle.slowTurnDegrees(TOP, 4.61);
        TurnCircle raptor = new TurnCircle(0.11, 0.375, 2, 0.63, TOP, slow, 0);
        assertEquals(TOP, raptor.turnDegrees(0), TOLERANCE);
        assertEquals(TOP, raptor.turnDegrees(0.11), TOLERANCE);
    }

    private static TurnCircle brachiosaurus(double walkRadius) {
        double slow = TurnCircle.slowTurnDegrees(TOP, 10.96);
        return new TurnCircle(0.065, 0.145, 6, walkRadius, TOP, slow, 0);
    }

    @Test
    void aHatchlingKeepsItsTopRate() {
        assertEquals(12, TurnCircle.slowTurnDegrees(12, 2.6), TOLERANCE);
        assertEquals(12, TurnCircle.slowTurnDegrees(12, 0.7), TOLERANCE);
    }

    @Test
    void theWalkIsACurveAndNoSpin() {
        assertEquals(2.407, TYRANNOSAURUS.turnDegrees(WALK), TOLERANCE);
        assertEquals(2.618, TYRANNOSAURUS.radiusBlocks(WALK), TOLERANCE);
        assertEquals(0, TYRANNOSAURUS.radiusBlocks(0), TOLERANCE);
    }

    /** 57.3 x 0.325 / 5, and above the run 57.3 x 0.4 / 5. */
    @Test
    void atTheRunItKeepsTheCircleOfItsSpecies() {
        assertEquals(3.724, TYRANNOSAURUS.turnDegrees(RUN), TOLERANCE);
        assertEquals(RADIUS, TYRANNOSAURUS.radiusBlocks(RUN), TOLERANCE);
        assertEquals(4.584, TYRANNOSAURUS.turnDegrees(0.4), TOLERANCE);
        assertEquals(TOP, TYRANNOSAURUS.turnDegrees(2), TOLERANCE);
    }

    /** Half way between the walk and the run: (2.407 + 3.724) / 2. */
    @Test
    void betweenWalkAndRunTheRateChangesInAStraightLine() {
        assertEquals(3.066, TYRANNOSAURUS.turnDegrees(0.2175), TOLERANCE);
    }

    /** From south to west, to its right, and from south to east. Half a circle leads beside it. */
    @Test
    void aCurveLeadsAheadAndToTheSideOfTheTurn() {
        assertEquals(0, TurnCircle.wayOnCurve(0, 90, 3).distanceTo(new Vec3(-3, 0, 3)), TOLERANCE);
        assertEquals(0, TurnCircle.wayOnCurve(0, -90, 3).distanceTo(new Vec3(3, 0, 3)), TOLERANCE);
        assertEquals(
                0, TurnCircle.wayOnCurve(90, 180, 2).distanceTo(new Vec3(0, 0, -4)), TOLERANCE);
    }

    /** The brake before a bend searches for a speed by its circle, so there may be one only. */
    @Test
    void aFasterAnimalWalksAWiderCircle() {
        for (double effort : new double[] {0, 0.3, 1}) {
            // The last one runs on a circle that is narrower than half of its slow curve.
            for (TurnCircle circle :
                    List.of(circle(WALK, RUN, RADIUS, effort), circle(0.14, 0.43, 2.5, effort))) {
                double before = 0;
                for (double speed = 0.01; speed <= circle.runSpeed(); speed += 0.01) {
                    double radius = circle.radiusBlocks(speed);
                    assertTrue(
                            radius >= before - 1.0E-9,
                            circle + " at " + speed + " blocks per tick");
                    before = radius;
                }
            }
        }
    }

    /**
     * From its walk on it turns as before the slow turns: 10 degrees at the walk, and a straight
     * line to the circle of the run. On the spot it turns slowly also then.
     */
    @Test
    void aHunterAtItsRunTurnsQuickly() {
        TurnCircle hunter = circle(WALK, RUN, RADIUS, 1);
        assertEquals(TOP, hunter.turnDegrees(WALK), TOLERANCE);
        assertEquals(6.862, hunter.turnDegrees(0.2175), TOLERANCE);
        assertEquals(3.724, hunter.turnDegrees(RUN), TOLERANCE);
        assertEquals(2.407, hunter.turnDegrees(0), TOLERANCE);
    }

    @Test
    void theEffortIsHowFarTheWantedSpeedIsAboveTheWalk() {
        assertEquals(0, TurnCircle.effort(0.05, WALK, RUN), TOLERANCE);
        assertEquals(0, TurnCircle.effort(WALK, WALK, RUN), TOLERANCE);
        assertEquals(0.5, TurnCircle.effort(0.2175, WALK, RUN), TOLERANCE);
        assertEquals(1, TurnCircle.effort(1, WALK, RUN), TOLERANCE);
        assertEquals(0, TurnCircle.effort(1, WALK, WALK), TOLERANCE);
    }

    @Test
    void aRadiusOfZeroGivesTheTopRateAtTheRun() {
        assertEquals(TOP, circle(WALK, RUN, 0).turnDegrees(RUN), TOLERANCE);
        assertEquals(2.407, circle(WALK, RUN, 0).turnDegrees(WALK), TOLERANCE);
    }

    /** A species with one speed only: above it the circle holds at once. */
    @Test
    void aRunThatIsNoFasterThanTheWalkHasNoLineBetweenThem() {
        assertEquals(2.407, circle(WALK, WALK, RADIUS).turnDegrees(WALK), TOLERANCE);
        assertEquals(1.375, circle(WALK, WALK, RADIUS).turnDegrees(0.12), TOLERANCE);
    }

    private static TurnCircle circle(double walk, double run, double radius) {
        return circle(walk, run, radius, 0);
    }

    private static TurnCircle circle(double walk, double run, double radius, double effort) {
        double slow = TurnCircle.slowTurnDegrees(TOP, LENGTH);
        return new TurnCircle(walk, run, radius, 0, TOP, slow, effort);
    }
}
