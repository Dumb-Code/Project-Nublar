package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.Random;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep.Curve;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep.Limits;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep.Pose;
import org.junit.jupiter.api.Test;

class CurveStepTest {
    private static final double TINY = 1.0E-9;
    private static final double TICKS_PER_SECOND = 20;

    /** The top rate of turn of a sprint in these tests, in degrees per tick (a guess). */
    private static final double TOP_DEGREES = 10;

    /** 0.56 blocks per second: the slowest pace of a Brachiosaurus (design, rule 6). */
    private static final double SLOWEST_PACE = 0.0279;

    private static final double NO_LINE = Double.NaN;

    /** Longer than each curve of these tests, in ticks: a play that does not end fails there. */
    private static final int TOO_LONG = 5000;

    /** The adults, with the numbers of the design, section 4, in blocks and seconds. */
    private enum Species {
        TYRANNOSAURUS(5, 4, 2.9, 4.1, 3.9, 6.5, 80),
        TRICERATOPS(4, 6, 1.8, 2.5, 2.1, 4.0, 120),
        BRACHIOSAURUS(6, 9.5, 0.9, 1.2, 2.0, 2.9, 190),
        GALLIMIMUS(2.5, 2.5, 12.9, 18.1, 3.1, 8.6, 50),
        VELOCIRAPTOR(2, 1.4, 11.2, 15.7, 4.5, 7.5, 28),
        DILOPHOSAURUS(2.5, 2.7, 7.1, 9.9, 2.9, 6.3, 54),
        PARASAUROLOPHUS(3.5, 5, 2.7, 3.8, 2.2, 6.0, 100);

        private final double radius;
        private final double circlePace;
        private final double run;
        private final int halfTurnTicks;
        private final Limits limits;

        Species(
                double radius,
                double halfTurnSeconds,
                double speedUp,
                double brake,
                double circlePace,
                double run,
                int halfTurnTicks) {
            this.radius = radius;
            this.circlePace = circlePace / TICKS_PER_SECOND;
            this.run = run / TICKS_PER_SECOND;
            this.halfTurnTicks = halfTurnTicks;
            this.limits =
                    new Limits(
                            radius,
                            Math.PI / (halfTurnSeconds * TICKS_PER_SECOND),
                            Math.toRadians(TOP_DEGREES),
                            speedUp / (TICKS_PER_SECOND * TICKS_PER_SECOND),
                            brake / (TICKS_PER_SECOND * TICKS_PER_SECOND),
                            SLOWEST_PACE);
        }
    }

    /** The end of a played curve, and what it needed. */
    private record Played(Pose end, int ticks, double topSpeed, double farthestAside) {}

    /** The look tests a way at the poses of its play, and the body walks the steps. */
    @Test
    void aPlayShowsThePoseOfEachStep() {
        Random random = new Random(11);
        for (Species species : Species.values()) {
            for (int i = 0; i < 200; i++) {
                double yaw = random.nextDouble() * 2 * Math.PI;
                Pose from = new Pose(random.nextDouble(), 0.3, yaw, 0, 0);
                double x = random.nextDouble() * 30 - 15;
                double z = random.nextDouble() * 30 - 15;
                double line = i % 2 == 0 ? NO_LINE : random.nextDouble() * 6;
                int side = i % 3 == 0 ? 1 : -1;
                double speed = i % 5 == 0 ? -species.run / 2 : species.run;
                Curve curve = new Curve(from, x, z, line, speed, 0, side, false);
                Pose[] now = {from};
                int[] steps = {0};
                int most = random.nextInt(1, 200);
                int ticks =
                        CurveStep.arrivalTicks(
                                curve,
                                species.limits,
                                (atX, atZ, atYaw, atSpeed, bend) -> {
                                    now[0] = CurveStep.along(curve, now[0], species.limits);
                                    assertEquals(now[0], new Pose(atX, atZ, atYaw, atSpeed, bend));
                                    steps[0]++;
                                    return steps[0] < most;
                                });
                assertTrue(ticks == steps[0] || ticks == Integer.MAX_VALUE, "after " + ticks);
                assertTrue(steps[0] <= most, "it goes on for " + steps[0]);
                if (CurveStep.arrivalTicks(curve, species.limits) == steps[0]) {
                    assertEquals(now[0], CurveStep.endOf(curve, species.limits));
                }
            }
        }
    }

    /** Its order is a sprint: the top rate, the fast start and the hard braking are for forward. */
    @Test
    void backwardNoOrderIsASprint() {
        for (Species species : Species.values()) {
            Limits calm = species.limits;
            Limits sprint =
                    new Limits(
                            calm.radius(),
                            calm.calmRate(),
                            calm.topRate(),
                            3 * calm.speedUp(),
                            4 * calm.brake(),
                            calm.slowestPace(),
                            calm.speedUp(),
                            calm.brake());
            Pose from = new Pose(0, 0, 0, 0, 0);
            double speed = -species.run / 2;
            Curve inCalm =
                    CurveStep.onItsSide(new Curve(from, 4, -20, NO_LINE, speed, 0, 1, false), calm);
            Curve inSprint = new Curve(from, 4, -20, NO_LINE, speed, 0, inCalm.side(), true);
            Pose now = from;
            for (int tick = 0; !CurveStep.isAtEnd(inCalm, now); tick++) {
                assertTrue(tick < TOO_LONG, species + " is at " + now);
                Pose next = CurveStep.along(inCalm, now, calm);
                assertEquals(next, CurveStep.along(inSprint, now, sprint), species.name());
                now = next;
            }
            assertEquals(
                    CurveStep.arrivalTicks(inCalm, calm),
                    CurveStep.arrivalTicks(inSprint, sprint),
                    species.name());
            assertEquals(calm.brakingWay(speed), sprint.brakingWay(speed), species.name());
            assertTrue(sprint.brakingWay(-speed) < calm.brakingWay(-speed), species.name());
        }
    }

    @Test
    void aStandingBodyDoesNotTurn() {
        for (Species species : Species.values()) {
            Pose now = new Pose(3, 4, 1, 0, 1 / species.radius);
            Pose next = CurveStep.next(now, 0, 1 / species.radius, species.limits, false);
            assertEquals(now, next, species.name());
        }
    }

    @Test
    void theTurnOfATickIsNeverMoreThanTheMoveOverTheRadius() {
        Random random = new Random(7);
        for (Species species : Species.values()) {
            Pose now = new Pose(0, 0, 0, 0, 0);
            for (int i = 0; i < 10_000; i++) {
                double wantedSpeed = (random.nextDouble() * 2 - 1) * species.run;
                double wantedBend = (random.nextDouble() * 6 - 3) / species.radius;
                boolean isSprint = random.nextBoolean();
                Pose planned =
                        CurveStep.next(now, wantedSpeed, wantedBend, species.limits, isSprint);
                double turn = Math.abs(planned.yaw() - now.yaw());
                double way = Math.hypot(planned.x() - now.x(), planned.z() - now.z());
                assertEquals(Math.abs(planned.speed()), way, TINY);
                assertTrue(turn <= way / species.radius + TINY, species + " turned " + turn);
                double rate = isSprint ? species.limits.topRate() : species.limits.calmRate();
                assertTrue(turn <= rate + TINY, species + " turned " + turn);

                double ownWay = way * random.nextDouble();
                Pose real = CurveStep.after(now, planned, ownWay, 1, 2, species.limits);
                double realTurn = Math.abs(real.yaw() - now.yaw());
                assertTrue(realTurn <= ownWay / species.radius + TINY, species + " " + realTurn);
                now = planned;
            }
        }
    }

    @Test
    void aBlockedStepGivesNoTurn() {
        for (Species species : Species.values()) {
            Pose before = onTheCircle(species, species.circlePace);
            Pose planned = fullTurnStep(before, species);
            assertTrue(planned.yaw() > before.yaw());

            // Something else pushed it to another place meanwhile.
            Pose after = CurveStep.after(before, planned, 0, 0.3, -0.2, species.limits);
            assertEquals(before.yaw(), after.yaw());
            assertEquals(0, after.speed());
            assertEquals(0.3, after.x());
            assertEquals(-0.2, after.z());
        }
    }

    @Test
    void aHalfStepGivesHalfTheTurnAtMost() {
        for (Species species : Species.values()) {
            for (int side = -1; side <= 1; side += 2) {
                Pose before = new Pose(0, 0, 0, 0.8 * species.circlePace, side / species.radius);
                Pose planned =
                        CurveStep.next(
                                before, before.speed(), before.bend(), species.limits, false);
                double half = planned.speed() / 2;
                Pose after = CurveStep.after(before, planned, half, 0, half, species.limits);
                assertEquals(planned.yaw() / 2, after.yaw(), TINY, species.name());
                assertEquals(half, after.speed(), TINY, species.name());
            }
        }
    }

    @Test
    void theBendGrowsOverTwoFifthsOfTheRadius() {
        for (Species species : Species.values()) {
            for (double pace : new double[] {SLOWEST_PACE, 0.99 * species.circlePace}) {
                Pose now = new Pose(0, 0, 0, pace, 0);
                double way = 0;
                while (now.bend() < 1 / species.radius - TINY) {
                    now = CurveStep.next(now, pace, 1 / species.radius, species.limits, false);
                    way += pace;
                    double share = Math.min(1, way / (0.4 * species.radius));
                    assertEquals(share, now.bend() * species.radius, TINY, species.name());
                }
                assertEquals(0.4 * species.radius, way, pace, species.name());
            }
        }
    }

    @Test
    void aCalmHalfTurnOnTheSmallestCircle() {
        for (Species species : Species.values()) {
            int ticks = halfTurnTicks(species, species.circlePace);
            double room = 0.03 * species.halfTurnTicks;
            assertEquals(species.halfTurnTicks, ticks, room, species.name());
        }
    }

    @Test
    void fasterThanThatTheCalmRateWidensTheCurve() {
        for (Species species : Species.values()) {
            double pace = 1.4 * species.circlePace;
            Pose now = onTheCircle(species, pace);
            Pose next = CurveStep.next(now, pace, 1 / species.radius, species.limits, false);
            assertEquals(species.limits.calmRate(), next.yaw(), TINY, species.name());
            double widerRadius = pace / species.limits.calmRate();
            assertTrue(widerRadius > 1.3 * species.radius, species.name());
            assertEquals(1 / widerRadius, next.bend(), TINY, species.name());
        }
    }

    @Test
    void aSprintIsHeldByTheCircleAndTheTopRateOnly() {
        // On its circle a Velociraptor at its run would turn 10.7° in a tick: too much.
        for (Species species : Species.values()) {
            Pose now = onTheCircle(species, species.run);
            Pose next = CurveStep.next(now, species.run, now.bend(), species.limits, true);
            double onTheCircle = species.run / species.radius;
            double expected =
                    species == Species.VELOCIRAPTOR ? Math.toRadians(TOP_DEGREES) : onTheCircle;
            assertEquals(expected, next.yaw(), TINY, species.name());
            assertTrue(next.yaw() > 1.4 * species.limits.calmRate(), species.name());
        }
    }

    @Test
    void backwardKeepsTheSideOfTheBend() {
        for (Species species : Species.values()) {
            double pace = 0.5 * species.circlePace;
            Pose forward = fullTurnStep(onTheCircle(species, pace), species);
            Pose backward = fullTurnStep(onTheCircle(species, -pace), species);
            assertTrue(forward.yaw() > 0, species.name());
            assertEquals(forward.yaw(), backward.yaw(), TINY, species.name());

            // Yaw 0 looks to +z, and a turn that lets the yaw grow goes to -x.
            assertTrue(forward.z() > 0 && forward.x() < 0, species.name());
            assertEquals(-forward.x(), backward.x(), TINY, species.name());
            assertEquals(-forward.z(), backward.z(), TINY, species.name());
        }
    }

    @Test
    void throughTheChangeOfDirectionNoTickStands() {
        for (Species species : Species.values()) {
            for (int way = -1; way <= 1; way += 2) {
                double pace = way * 0.5 * species.circlePace;
                Pose now = onTheCircle(species, pace);
                while (now.speed() != -pace) {
                    Pose next = CurveStep.next(now, -pace, now.bend(), species.limits, false);
                    assertTrue(Math.abs(next.speed()) >= 0.01, species + " at " + next.speed());
                    assertTrue(next.yaw() > now.yaw(), species.name());
                    if (next.speed() * now.speed() < 0) {
                        assertEquals(way * 0.01, now.speed(), TINY, species.name());
                        assertEquals(-way * 0.01, next.speed(), TINY, species.name());
                    }
                    now = next;
                }
            }
        }
    }

    @Test
    void aBrachiosaurusAtItsSlowestPaceStillGetsItsHalfCircle() {
        Species species = Species.BRACHIOSAURUS;
        assertEquals(673, halfTurnTicks(species, SLOWEST_PACE), 0.03 * 673);

        // Behind it, on the far side of its circle.
        Pose from = new Pose(0, 0, 0, SLOWEST_PACE, 0);
        Curve curve = curveTo(species, from, -2.1 * species.radius, -1, NO_LINE, 0);
        assertNotNull(curve);
        assertTrue(CurveStep.arrivalTicks(curve, species.limits) > 673);
    }

    @Test
    void aCurveArrivesAtItsArriveSpeed() {
        for (Species species : Species.values()) {
            double pace = species.circlePace;
            for (double arrive : new double[] {0, 0.45 * pace, pace}) {
                Pose from = new Pose(0, 0, 0, 0, 0);
                double aside = 3 * species.radius;
                Curve curve =
                        CurveStep.curveTo(
                                from, aside, aside, NO_LINE, pace, arrive, species.limits, false);
                assertNotNull(curve, species.name());
                assertEquals(-1, curve.side(), species.name());

                Played played = play(curve, species);
                assertEquals(pace, played.topSpeed, TINY, species.name());
                // The end lies between two ticks, and a tick changes the speed by the brake.
                double room = 2 * species.limits.brake();
                assertEquals(arrive, played.end.speed(), room, species + " to " + arrive);
                assertEquals(aside, played.end.x(), 0.25, species.name());
                assertEquals(aside, played.end.z(), 0.25, species.name());
                assertEquals(
                        CurveStep.arrivalTicks(curve, species.limits),
                        played.ticks,
                        species.name());
            }
        }
    }

    @Test
    void aCurveBackwardEndsTailFirst() {
        for (Species species : Species.values()) {
            double back = 0.5 * species.circlePace;
            Pose from = new Pose(0, 0, 0, -back, 0);
            double far = 3 * species.radius;
            Curve curve =
                    CurveStep.curveTo(from, far, -far, NO_LINE, -back, back, species.limits, false);
            assertNotNull(curve, species.name());
            Played played = play(curve, species);
            assertEquals(far, played.end.x(), 0.25, species.name());
            assertEquals(-far, played.end.z(), 0.25, species.name());
            assertEquals(-back, played.end.speed(), TINY, species.name());
            // The tail swings to +x, so the head turns to -x.
            assertTrue(played.end.yaw() > Math.PI / 4, species.name());
            assertTrue(played.end.yaw() < Math.PI / 2, species.name());
        }
    }

    @Test
    void ontoALineEndsOnItAndAlongIt() {
        for (Species species : Species.values()) {
            double radius = species.radius;
            double right = Math.PI / 2;
            // A gate round a corner to each side, one straight ahead but a block aside, one that
            // looks back, one that it comes to on the far side of its circle, and one that it
            // walks past, to turn onto the line by more than a half circle.
            endsOnLine(species, -2.5 * radius, 2.5 * radius, right);
            endsOnLine(species, 2.5 * radius, 2.5 * radius, -right);
            endsOnLine(species, 1, 5 * radius, 0);
            endsOnLine(species, -4 * radius, 0, Math.PI);
            endsOnLine(species, -4 * radius, 3 * radius, -0.8 * Math.PI);
            endsOnLine(species, -4.28 * radius, 2.4 * radius, 4.5);
        }
    }

    /** A wall beside the body can stand on the side of the shorter turn. */
    @Test
    void theLongWayOntoALineBeginsToTheOtherSide() {
        for (Species species : Species.values()) {
            Pose from = new Pose(0, 0, 0, species.circlePace, 0);
            double x = -2.5 * species.radius;
            double z = 2.5 * species.radius;
            double line = Math.PI / 2;
            Curve shortWay = curveTo(species, from, x, z, line, from.speed());
            Curve longWay =
                    CurveStep.longWayOnto(from, x, z, line, from.speed(), species.limits, false);

            assertNotNull(longWay, species.name());
            assertEquals(-shortWay.side(), longWay.side(), species.name());
            Pose end = play(longWay, species).end;
            assertEquals(z, end.z(), 0.25, species.name());
            double turned = Math.IEEEremainder(end.yaw() - line, 2 * Math.PI);
            assertEquals(0, Math.toDegrees(turned), 3, species.name());
        }
    }

    /**
     * A line across the way, as at a gate round a corner, at each whole block from 1.5 to 6 radii
     * ahead and aside, to the two sides in turn. An adult sprints at its run all the way, and in a
     * second play brakes to a stop there. Other angles of the line are not covered, nor are the
     * young: a small one that turns up to 20° in a tick can miss its line at a sprint.
     */
    @Test
    void atARunItEndsOnEachLineRoundACorner() {
        for (Species species : Species.values()) {
            Pose from = new Pose(0, 0, 0, species.run, 0);
            int nearest = (int) Math.ceil(1.5 * species.radius);
            for (int aside = nearest; aside <= 6 * species.radius; aside++) {
                for (int ahead = nearest; ahead <= 6 * species.radius; ahead++) {
                    int side = (aside + ahead) % 2 == 0 ? 1 : -1;
                    double lineYaw = side * Math.PI / 2;
                    endsOnLine(species, from, -side * aside, ahead, lineYaw, species.run, true);
                    endsOnLine(species, from, -side * aside, ahead, lineYaw, 0, true);
                }
            }
        }
    }

    /** The same corner tail first, at half the calm pace on the smallest circle, to both sides. */
    @Test
    void backwardItEndsOnALineRoundACorner() {
        for (Species species : Species.values()) {
            double back = 0.5 * species.circlePace;
            Pose from = new Pose(0, 0, 0, -back, 0);
            double far = 2.5 * species.radius;
            // The tail goes to -z and then to the side, so the head ends to the other side.
            endsOnLine(species, from, far, -far, Math.PI / 2, back, false);
            endsOnLine(species, from, -far, -far, -Math.PI / 2, back, false);
        }
    }

    /**
     * Random curves that end in a stop, to a place and onto a line, from a stand and from a walk,
     * with the first turn to either side: also those that cannot arrive. Each play must end, and no
     * body may slow to a creep while it is still far from its place.
     */
    @Test
    void aStopNeverEndsInACreepShortOfThePlace() {
        // The case that was found: the place lies in the middle of the circle that the body turns.
        Pose found = new Pose(0, 0, 5.57207514526082, 0, 0);
        double foundX = 2.233522832875628;
        double foundZ = -1.3003013766914007;
        playsToAnEnd(
                Species.DILOPHOSAURUS,
                new Curve(found, foundX, foundZ, NO_LINE, 0.175, 0, -1, false));

        Random random = new Random(11);
        for (Species species : Species.values()) {
            for (int i = 0; i < 4000; i++) {
                double pace = species.circlePace;
                Pose from = new Pose(0, 0, 0, i % 2 == 0 ? 0 : pace, 0);
                double x = (random.nextDouble() * 6 - 3) * species.radius;
                double z = (random.nextDouble() * 6 - 3) * species.radius;
                double lineYaw = i % 4 < 2 ? NO_LINE : random.nextDouble() * 2 * Math.PI;
                int side = random.nextBoolean() ? 1 : -1;
                playsToAnEnd(species, new Curve(from, x, z, lineYaw, pace, 0, side, false));
            }
        }
    }

    /** The way and the turn alone would end this play only after some 70,000 ticks. */
    @Test
    void aCurveFarBelowTheSlowestPaceIsGivenUp() {
        Pose from = new Pose(0, 0, 0, 0, 0);
        Curve creep = new Curve(from, 5, 5, NO_LINE, SLOWEST_PACE / 279, 0, -1, false);
        assertEquals(
                Integer.MAX_VALUE, CurveStep.arrivalTicks(creep, Species.DILOPHOSAURUS.limits));
    }

    @Test
    void limitsNeedASlowestPace() {
        assertThrows(
                IllegalArgumentException.class, () -> new Limits(5, 0.04, 0.17, 0.007, 0.01, 0));
    }

    @Test
    void aLineThatItCannotGetOntoInTimeGivesNull() {
        for (Species species : Species.values()) {
            Pose from = new Pose(0, 0, 0, species.circlePace, 0);
            double near = species.radius / 2;
            assertNull(curveTo(species, from, 0, near, Math.PI / 2, 0), species.name());
            assertNotNull(curveTo(species, from, 0, near, NO_LINE, 0), species.name());
        }
    }

    @Test
    void aPlaceInsideTheSmallestCircleGivesNull() {
        for (Species species : Species.values()) {
            Pose from = new Pose(0, 0, 0, species.circlePace, 0);
            for (int side = -1; side <= 1; side += 2) {
                double inside = side * species.radius;
                assertNull(curveTo(species, from, inside, 0, NO_LINE, 0), species.name());
                double outside = side * 2.2 * species.radius;
                assertNotNull(curveTo(species, from, outside, 0, NO_LINE, 0), species.name());
            }
        }
    }

    @Test
    void theDiameterOfAHalfTurnIsAtMost1Point3TimesTheCircle() {
        for (Species species : Species.values()) {
            Pose from = new Pose(0, 0, 0, species.circlePace, 0);
            Curve curve = curveTo(species, from, 0, -4 * species.radius, NO_LINE, 0);
            assertNotNull(curve, species.name());
            double widest = play(curve, species).farthestAside;
            assertTrue(widest >= 2 * species.radius, species + " " + widest);
            assertTrue(widest <= 1.3 * 2 * species.radius, species + " " + widest);
        }
    }

    private static void playsToAnEnd(Species species, Curve curve) {
        int ticks =
                assertTimeoutPreemptively(
                        Duration.ofSeconds(5),
                        () -> CurveStep.arrivalTicks(curve, species.limits),
                        () -> species + " does not end " + curve);
        assertTrue(ticks == Integer.MAX_VALUE || ticks < TOO_LONG, species + " " + ticks);

        Pose now = curve.from();
        for (int i = 0; i < 400 && !CurveStep.isAtEnd(curve, now); i++) {
            Pose next = CurveStep.along(curve, now, species.limits);
            double left = Math.hypot(curve.placeX() - now.x(), curve.placeZ() - now.z());
            if (left > 1 && next.speed() < now.speed()) {
                assertTrue(next.speed() >= SLOWEST_PACE, species + " creeps on " + curve);
            }
            now = next;
        }
    }

    private static void endsOnLine(Species species, double x, double z, double lineYaw) {
        Pose from = new Pose(0, 0, 0, species.circlePace, 0);
        endsOnLine(species, from, x, z, lineYaw, species.circlePace, false);
    }

    private static void endsOnLine(
            Species species,
            Pose from,
            double x,
            double z,
            double lineYaw,
            double arrive,
            boolean isSprint) {
        String name = species + " to " + x + ", " + z + ", " + lineYaw + " at " + arrive;
        Curve curve =
                CurveStep.curveTo(
                        from, x, z, lineYaw, from.speed(), arrive, species.limits, isSprint);
        assertNotNull(curve, name);

        Pose end = play(curve, species).end;
        double beside = (end.x() - x) * Math.cos(lineYaw) + (end.z() - z) * Math.sin(lineYaw);
        assertEquals(0, beside, 0.25, name);
        double turned = Math.IEEEremainder(end.yaw() - lineYaw, 2 * Math.PI);
        assertEquals(0, Math.toDegrees(turned), 3, name);

        // Along the line it may end up to a step past the place.
        double step = Math.max(0.25, Math.abs(end.speed()));
        assertEquals(0, Math.hypot(end.x() - x, end.z() - z), Math.hypot(0.25, step), name);
        // So many ticks before its rest it may be there. The Parasaurolophus needs 4.6 at most.
        double room = (species == Species.PARASAUROLOPHUS ? 5 : 4) * species.limits.brake();
        assertEquals(arrive, Math.abs(end.speed()), room, name);
    }

    private static Curve curveTo(
            Species species, Pose from, double x, double z, double lineYaw, double arrive) {
        return CurveStep.curveTo(from, x, z, lineYaw, from.speed(), arrive, species.limits, false);
    }

    private static Played play(Curve curve, Species species) {
        Pose now = curve.from();
        int ticks = 0;
        double topSpeed = 0;
        double farthestAside = 0;
        while (!CurveStep.isAtEnd(curve, now)) {
            Pose next = CurveStep.along(curve, now, species.limits);
            double most = Math.abs(next.speed()) / species.radius;
            assertEquals(now.yaw(), next.yaw(), most + TINY, species.name());
            now = next;
            ticks++;
            assertTrue(ticks < TOO_LONG, species + " does not end " + curve);
            topSpeed = Math.max(topSpeed, Math.abs(now.speed()));
            farthestAside = Math.max(farthestAside, Math.abs(now.x()));
        }
        return new Played(now, ticks, topSpeed, farthestAside);
    }

    /** Returns the ticks from a full bend until the body looks back. */
    private static int halfTurnTicks(Species species, double pace) {
        Pose now = onTheCircle(species, pace);
        int ticks = 0;
        while (now.yaw() < Math.PI) {
            now = CurveStep.next(now, pace, 1 / species.radius, species.limits, false);
            ticks++;
        }
        return ticks;
    }

    private static Pose onTheCircle(Species species, double speed) {
        return new Pose(0, 0, 0, speed, 1 / species.radius);
    }

    private static Pose fullTurnStep(Pose now, Species species) {
        return CurveStep.next(now, now.speed(), 1 / species.radius, species.limits, false);
    }

    @Test
    void onlyAStandingBodyWithTheSameBendStandsWhereItStood() {
        Pose stand = new Pose(3, 4, 1, 0, 0);
        assertTrue(stand.isSameStand(new Pose(3.03, 3.97, 1, 0, 0)));
        assertFalse(stand.isSameStand(new Pose(3.06, 4, 1, 0, 0)));
        assertFalse(stand.isSameStand(new Pose(3, 4, 1.01, 0, 0)));
        assertFalse(stand.isSameStand(new Pose(3, 4, 1, 0, 0.2)));
        assertFalse(stand.isSameStand(new Pose(3, 4, 1, 0.01, 0)));
    }
}
