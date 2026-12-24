package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.action.ChaseWalk;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/**
 * An animal of each species turns to a place in open ground, tick by tick, by the rules of the turn
 * gate, the speed step and the friction. No animal walks round and round a place.
 */
class TurnWalkTest {
    private static final double TOP_RATE = 10;

    /** Half of the adult's box or less: the animal has come to its place. */
    private static final double THERE_BLOCKS = 0.35;

    /** The speed modifier of a follower that catches up; its speed rises with the square of it. */
    private static final double CATCH_UP = 1.2;

    /** The adults of the species files, with average genes. */
    enum Species {
        BRACHIOSAURUS(1.3, 2.9, 6, 3.1, 10.96, 30),
        /** Young ones: a third and a tenth of the adult's size, at their turn rate. */
        HALF_GROWN_BRACHIOSAURUS(1.0, 2.2, 2, 1.03, 3.65, 10),
        BRACHIOSAURUS_HATCHLING(0.5, 1.1, 0.6, 0.31, 1.1, 3),
        TYRANNOSAURUS(2.2, 6.5, 5, 0, 10.8, 20),
        TRICERATOPS(1.4, 4.0, 4, 0, 7.34, 20),
        DILOPHOSAURUS(2.3, 6.3, 2.5, 0, 7.37, 8),
        GALLIMIMUS(2.8, 8.6, 2.5, 1.1, 5.15, 6),
        VELOCIRAPTOR(2.2, 7.5, 2, 0.63, 4.61, 6),
        /** Of data packs: with no circle at the run, so it turns tighter there than at its walk. */
        LONG_WITH_NO_RADIUS(1.3, 2.9, 0, 0, 25, 30),
        WIDE_WALKER_WITH_NO_RUN_RADIUS(1.3, 2.9, 0, 3.1, 10.96, 30);

        private final TurnCircle circle;
        private final int accelerationTicks;

        Species(
                double walk,
                double run,
                double runRadius,
                double walkRadius,
                double bodyBlocks,
                int accelerationTicks) {
            this.circle =
                    new TurnCircle(
                            walk / 20,
                            run / 20,
                            runRadius,
                            walkRadius,
                            TOP_RATE,
                            TurnCircle.slowTurnDegrees(TOP_RATE, bodyBlocks),
                            0);
            this.accelerationTicks = accelerationTicks;
        }

        private TurnCircle circleFor(double wantedSpeed, boolean hunts) {
            return this.circle.withEffort(wantedSpeed, hunts);
        }
    }

    /**
     * From a stand, a walk and a run, to a walk, a little more and a run, with prey and without.
     */
    @ParameterizedTest
    @EnumSource
    void itComesToEachPlaceRoundItAndDoesNotCircleIt(Species species) {
        double walk = species.circle.walkSpeed();
        double run = species.circle.runSpeed();
        for (double distance = 0.5; distance <= 12; distance += 0.5) {
            for (int angle = 0; angle <= 180; angle += 10) {
                for (double reach : new double[] {0, 0.2, 0.39, 0.5}) {
                    assertComes(species, distance, angle, reach, 0, walk);
                    assertComes(species, distance, angle, reach, walk, walk);
                    assertComes(species, distance, angle, reach, walk, CATCH_UP * CATCH_UP * walk);
                    assertComes(species, distance, angle, reach, run, run);
                    assertComes(species, distance, angle, reach, 0, run);
                }
            }
        }
    }

    private static void assertComes(
            Species species,
            double distance,
            double angle,
            double reach,
            double speedNow,
            double wantedSpeed) {
        assertComes(species, distance, angle, reach, speedNow, wantedSpeed, false);
        assertComes(species, distance, angle, reach, speedNow, wantedSpeed, true);
    }

    private static void assertComes(
            Species species,
            double distance,
            double angle,
            double reach,
            double speedNow,
            double wantedSpeed,
            boolean hunts) {
        Walk walk = new Walk(species, distance, angle, reach, speedNow, hunts);
        double turned = 0;
        // The straight way at the walk, and three half turns on the spot.
        double most = distance / species.circle.walkSpeed() + 540 / species.circle.slowRate() + 60;
        int ticks = 0;
        while (walk.distance() > Math.max(THERE_BLOCKS, 2 * reach)) {
            turned += Math.abs(walk.tick(wantedSpeed));
            ticks++;
            assertTrue(
                    ticks <= most && turned <= 540,
                    species
                            + " circles a place "
                            + distance
                            + " blocks away at "
                            + angle
                            + " degrees, reach "
                            + reach
                            + ", from "
                            + speedNow
                            + " to "
                            + wantedSpeed
                            + (hunts ? " in a hunt" : "")
                            + ": after "
                            + ticks
                            + " ticks and "
                            + turned
                            + " degrees it is "
                            + walk.distance()
                            + " away");
        }
    }

    /**
     * A walk to a feeder behind an animal ended on the way: the library gives it 150 ticks at
     * least, and the curve of a Brachiosaurus alone takes about as many ({@link
     * ChaseWalk#MOST_TURN_TICKS}).
     */
    @ParameterizedTest
    @EnumSource(
            mode = EnumSource.Mode.EXCLUDE,
            names = {
                "BRACHIOSAURUS_HATCHLING",
                "LONG_WITH_NO_RADIUS",
                "WIDE_WALKER_WITH_NO_RUN_RADIUS"
            })
    void aWalkToAPlaceEightBlocksBehindEndsInItsTime(Species species) {
        double wanted = species.circle.walkSpeed();
        Walk walk = new Walk(species, 8, 180, 0.5, 0, false);
        int ticks = 0;
        int turnTicks = 0;
        // A body eats from 2 blocks away and more.
        while (walk.distance() > 2) {
            turnTicks += walk.degreesLeft() > HerdMoveControl.TURN_DEGREES ? 1 : 0;
            walk.tick(wanted);
            ticks++;
        }
        int counted = ticks - Math.min(turnTicks, ChaseWalk.MOST_TURN_TICKS);
        assertTrue(
                counted <= 150, species + " walks " + ticks + " ticks, " + turnTicks + " in turns");
    }

    /**
     * A Brachiosaurus that catches up with its herd keeps its wide curve. It turned at 4.4 degrees
     * there, on a circle of 0.86 blocks.
     */
    @Test
    void aFollowerThatCatchesUpKeepsTheCurveOfItsSpecies() {
        Species species = Species.BRACHIOSAURUS;
        double wanted = CATCH_UP * CATCH_UP * species.circle.walkSpeed();
        Walk walk = new Walk(species, 12, 175, 0.5, wanted, false);
        double fastest = 0;
        double farthest = 0;
        while (walk.degreesLeft() > HerdMoveControl.TURN_DEGREES) {
            fastest = Math.max(fastest, Math.abs(walk.tick(wanted)));
            farthest = Math.max(farthest, Math.abs(walk.x));
        }
        assertTrue(fastest < 1.5, fastest + " degrees in a tick");
        assertTrue(farthest > 5, "the curve is " + farthest + " wide");
    }

    /**
     * Each other follower turns quicker when it catches up: else two herds of Triceratops need more
     * than 2,400 ticks for a gap. At its walk it turns 3.5 degrees in a tick.
     */
    @Test
    void aTriceratopsThatCatchesUpTurnsQuicker() {
        TurnCircle calm = Species.TRICERATOPS.circle;
        double walk = calm.walkSpeed();
        double wanted = CATCH_UP * CATCH_UP * walk;
        TurnCircle follower = Species.TRICERATOPS.circleFor(wanted, false);
        assertTrue(follower.turnDegrees(walk) > 1.4 * calm.turnDegrees(walk));
        assertEquals(calm.turnDegrees(0), follower.turnDegrees(0), 1.0E-9, "on the spot");
    }

    /**
     * A hunter that stops from its run to turn where it stands takes its quick turn from its speed.
     * When it goes slower than the slowest walk it turns with small steps, as each animal does.
     */
    @Test
    void aHunterThatStandsTurnsSlowly() {
        TurnCircle circle =
                Species.TYRANNOSAURUS.circleFor(Species.TYRANNOSAURUS.circle.runSpeed(), true);
        assertTrue(circle.turnDegrees(0) < 2.5);
        assertTrue(circle.turnDegrees(GroundSpeed.MIN_WALK_BLOCKS_PER_TICK) < 4.5);
        assertTrue(circle.turnDegrees(circle.walkSpeed()) > 9.9);
    }

    /** The place is at 0, 0. */
    private static final class Walk {
        private final Species species;
        private final double reach;
        private final boolean hunts;
        private final SpeedStep step = new SpeedStep();
        private double x;
        private double z;
        private double yaw;
        private double velocityX;
        private double velocityZ;
        private float turn;

        Walk(
                Species species,
                double distance,
                double angle,
                double reach,
                double speedNow,
                boolean hunts) {
            this.reach = reach;
            this.hunts = hunts;
            this.species = species;
            this.z = -distance;
            this.yaw = angle;
            this.step.stoppedByGuard(speedNow);
            this.velocityX = -Math.sin(Math.toRadians(angle)) * speedNow;
            this.velocityZ = Math.cos(Math.toRadians(angle)) * speedNow;
        }

        double distance() {
            return Math.hypot(this.x, this.z);
        }

        double degreesLeft() {
            return Math.abs(this.delta());
        }

        private double delta() {
            double wantedYaw = Math.toDegrees(Math.atan2(-this.z, -this.x)) - 90;
            return ContextSteering.wrapDegrees(wantedYaw - this.yaw);
        }

        /** Returns how far it turned. */
        float tick(double wantedSpeed) {
            TurnCircle circle = this.species.circleFor(wantedSpeed, this.hunts);
            double delta = this.delta();
            double left = Math.abs(delta);
            double limit = BendBrake.speedForTurn(circle, left, this.distance(), this.reach);
            double speed = Math.min(wantedSpeed, Math.max(limit, 0.0279));
            if (left > HerdMoveControl.TURN_DEGREES) {
                double onCurve = TurnGate.curveSpeed(wantedSpeed, circle.walkSpeed(), left);
                speed = limit < 0.0279 ? 0 : Math.min(onCurve, limit);
            }
            int braking = Math.round(this.species.accelerationTicks * 2F / 3);
            speed = this.step.next(speed, this.species.accelerationTicks, braking);
            double moved = Math.hypot(this.velocityX, this.velocityZ);
            this.turn = TurnEasing.yawStep((float) delta, this.turn, circle.turnDegrees(moved));
            this.yaw += this.turn;
            double kept = GroundSpeed.VELOCITY_KEPT;
            double push = speed * (1 - kept);
            this.velocityX = this.velocityX * kept - Math.sin(Math.toRadians(this.yaw)) * push;
            this.velocityZ = this.velocityZ * kept + Math.cos(Math.toRadians(this.yaw)) * push;
            this.x += this.velocityX;
            this.z += this.velocityZ;
            return this.turn;
        }
    }
}
