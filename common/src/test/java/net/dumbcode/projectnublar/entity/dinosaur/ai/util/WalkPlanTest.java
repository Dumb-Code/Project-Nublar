package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveLook.Walk;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep.Curve;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep.Limits;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep.Pose;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.Test;

/** The curves that a body keeps: a run-up to z 4 and the curve behind it, ways round, ways out. */
class WalkPlanTest {
    private static final double SPEED = 0.1;
    private static final Limits LIMITS =
            new Limits(2, Math.PI / 60, Math.toRadians(10), 0.01, 0.015, 0.0279);
    private static final Walk WALK = new Walk(SPEED, false, LIMITS);

    /** A body is pushed once in so many ticks. */
    private static final int PUSH_TICKS = 10;

    /** The curve behind the run-up leads there. */
    private static final DirectPlace GOAL = new DirectPlace(5, 14, 1, 0, 0);

    private final Pose start = new Pose(0, 0, 0, SPEED, 0);
    private final WalkPlannerTest.FakeBody body =
            new WalkPlannerTest.Scene(WalkPlannerTest.Species.VELOCIRAPTOR, SPEED).body;
    private final WalkPlan plan = new WalkPlan(this.body);

    /** Only a whole circle leads back to the end of the run-up, and that is no place. */
    @Test
    void aBodyThatCameDownPastItsRunUpGoesOnToThePlaceBehindIt() {
        this.takeTheWay();
        assertTrue(this.plan.workOutAgain(new Pose(0.4, 4.6, 0, SPEED, 0), WALK));
        assertTrue(this.plan.isOnLast());
        assertEquals(GOAL.placeZ(), this.plan.first().curve().placeZ());
    }

    @Test
    void aBodyBesideItsRunUpGoesBackToItsWay() {
        this.takeTheWay();
        assertTrue(this.plan.workOutAgain(new Pose(0.1, 1, 0, SPEED, 0), WALK));
        assertTrue(this.plan.endsWithARunUpAndItsTurn());
        assertEquals(4, this.plan.first().curve().placeZ());
    }

    /**
     * The long way round onto a line: three quarters of a circle to the left, for the right side
     * was closed. Small pushes on the way let it be worked out again. It goes on to the same side.
     */
    @Test
    void aPushOnTheLongWayRoundTurnsItNotToTheOtherSide() {
        Curve longWay =
                CurveStep.longWayOnto(this.start, -8, -3, Math.PI / 2, SPEED, LIMITS, false);
        assertTrue(
                this.plan.replace(
                        null, new WalkPlan.Leg(longWay, GOAL, 0, 0, false), this.start, WALK));

        Pose pose = this.start;
        int ticks = 0;
        while (!CurveStep.isAtEnd(this.plan.first().curve(), pose)) {
            assertTrue(++ticks < 2 * CurveStep.arrivalTicks(longWay, LIMITS), "it is at " + pose);
            pose = CurveStep.along(this.plan.first().curve(), pose, LIMITS);
            if (ticks % PUSH_TICKS == 0) {
                pose = new Pose(pose.x() + 0.01, pose.z(), pose.yaw(), SPEED, pose.bend());
                assertTrue(this.plan.workOutAgain(pose, WALK), "no way on from " + pose);
            }
        }
        assertEquals(-1.5 * Math.PI, pose.yaw(), Math.toRadians(5), "the turn to the left");
    }

    /** It stands turned a little since the look: only a circle backward leads to the end now. */
    @Test
    void aShortWayBackBesideTheBodyIsNotTaken() {
        Curve back = CurveStep.curveTo(this.start, 0, -1, Double.NaN, -SPEED, 0, LIMITS, false);
        Curve on = curve(CurveStep.endOf(back, LIMITS), GOAL.placeX(), GOAL.placeZ());
        for (double yaw : new double[] {0, 0.4}) {
            Pose now = new Pose(0, 0, yaw, 0, 0);
            boolean isTaken =
                    this.plan.replace(
                            new WalkPlan.Leg(back, GOAL, 0, 0, true),
                            new WalkPlan.Leg(on, GOAL, 0, 0, false),
                            now,
                            WALK);
            assertEquals(yaw == 0, isTaken, "turned by " + yaw);
            this.plan.clear();
        }
    }

    /** Else the next look finds the same place again, and so on until the body stands there. */
    @Test
    void aRunUpThatIsTakenBackLeavesWhatWasTriedBehindIt() {
        this.plan.replace(null, laneLeg(0, 4, false), this.start, WALK);
        this.extend(laneLeg(0, 6, true), laneLeg(1, 8, false));
        this.plan.takeBack();
        this.plan.takeBack();
        assertEquals(1L, this.plan.last().tried(), "the place behind a run-up");

        this.extend(null, laneLeg(2, 12, false));
        this.extend(laneLeg(2, 13, true), laneLeg(3, 16, false));
        this.plan.takeBack();
        this.plan.takeBack();
        assertEquals(3L, this.plan.last().tried(), "the place whose turn the run-up holds");
    }

    /**
     * The look cut its curve into intervals of 0.5 blocks. The trunk goes a hair too deep past a
     * corner between the ends of one of them: that is no reason to drop the curve. A block that
     * stands in the way for longer than an interval is one.
     */
    @Test
    void aCornerInsideOneIntervalOfTheLookDropsNoCurve() {
        this.body.interval = 0.5;
        for (double closedBlocks : new double[] {0.2, 1}) {
            this.body.closedEnds = z -> z > 5 && z < 5 + closedBlocks;
            this.takeTheWay();
            Pose pose = this.start;
            while (pose.z() < 8 && !this.plan.isEmpty()) {
                pose = this.plan.planned();
                this.plan.goOn(pose, WALK);
            }
            assertEquals(closedBlocks > 0.5, this.plan.isEmpty(), "closed for " + closedBlocks);
        }
    }

    /** Its way out leads onto a line far ahead. It is out when it goes straight on to there. */
    @Test
    void onceItsTurnIsOverItIsOut() {
        Curve onto = CurveStep.curveTo(this.start, 4, 30, 0, SPEED, SPEED, LIMITS, false);
        WalkPlan.Leg exit = new WalkPlan.Leg(onto, new Lane(), 0, 0, false);
        exit.markExit();
        this.plan.replace(null, exit, this.start, WALK);
        assertTrue(this.plan.isBackingOut(), "it has its turn before it");

        Pose pose = this.start;
        while (this.plan.isBackingOut()) {
            assertTrue(pose.z() < 10, "it still counts as on its way out at " + pose);
            pose = CurveStep.along(this.plan.first().curve(), pose, LIMITS);
            this.plan.goOn(pose, WALK);
        }
        assertFalse(CurveStep.isAtEnd(this.plan.first().curve(), pose), "it is at the end");
    }

    /** The body looks any way, so for some of them the curve goes on to its other side. */
    @Test
    void theTicksThatAreLeftAreThoseOfTheRestOfTheCurve() {
        for (double line : new double[] {Double.NaN, 0}) {
            for (int side = -1; side <= 1; side += 2) {
                Curve curve = new Curve(this.start, 1, 14, line, SPEED, SPEED, side, false);
                for (int degrees = -180; degrees < 180; degrees += 5) {
                    Pose pose = new Pose(0, 0, Math.toRadians(degrees), SPEED, 0);
                    Curve rest = WalkPlan.again(curve, pose, WALK);
                    double ticks =
                            rest == null
                                    ? Double.POSITIVE_INFINITY
                                    : CurveStep.arrivalTicks(rest, LIMITS);
                    assertEquals(
                            ticks,
                            WalkPlan.ticksLeft(curve, pose, WALK),
                            "to side " + side + " from " + pose);
                }
            }
        }
    }

    /** Four places in a lane along +z, 4 blocks apart. The first one has a line. */
    private record Lane() implements CurveLook.Places {
        @Override
        public int count() {
            return 4;
        }

        @Override
        public double x(int index) {
            return 0;
        }

        @Override
        public double z(int index) {
            return 4 + 4 * index;
        }

        @Override
        public double lineYaw(int index) {
            return index == 0 ? 0 : Double.NaN;
        }

        @Override
        public boolean isLevel(int from, int to) {
            return true;
        }

        @Override
        public double stopDistance() {
            return 0;
        }

        @Override
        public double goalSpeedX() {
            return 0;
        }

        @Override
        public double goalSpeedZ() {
            return 0;
        }
    }

    private void extend(@Nullable WalkPlan.Leg runUp, WalkPlan.Leg found) {
        assertTrue(this.plan.extend(runUp, found, this.start, WALK));
    }

    /** Returns a straight way along the lane from the start. */
    private WalkPlan.Leg laneLeg(int place, double endZ, boolean isRunUp) {
        Lane lane = new Lane();
        double line = isRunUp ? Double.NaN : lane.lineYaw(place);
        Curve way = CurveStep.curveTo(this.start, 0, endZ, line, SPEED, SPEED, LIMITS, false);
        return new WalkPlan.Leg(way, lane, place, 0, isRunUp);
    }

    private void takeTheWay() {
        Curve runUp = curve(this.start, 0, 4);
        Curve on = curve(CurveStep.endOf(runUp, LIMITS), GOAL.placeX(), GOAL.placeZ());
        assertTrue(
                this.plan.replace(
                        new WalkPlan.Leg(runUp, GOAL, 0, 0, true),
                        new WalkPlan.Leg(on, GOAL, 0, 0, false),
                        this.start,
                        WALK));
    }

    private static Curve curve(Pose from, double x, double z) {
        return CurveStep.curveTo(from, x, z, Double.NaN, SPEED, SPEED, LIMITS, false);
    }
}
