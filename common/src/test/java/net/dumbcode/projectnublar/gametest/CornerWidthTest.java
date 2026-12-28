package net.dumbcode.projectnublar.gametest;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep;
import net.dumbcode.projectnublar.gametest.MoveMetrics.Feasible;
import net.dumbcode.projectnublar.gametest.WalkMeasureGameTests.Bodies;
import net.dumbcode.projectnublar.gametest.WalkMeasureGameTests.Body;
import net.dumbcode.projectnublar.gametest.WalkMeasureGameTests.Corner;
import net.dumbcode.projectnublar.gametest.WalkMeasureGameTests.Corners;
import net.dumbcode.projectnublar.gametest.WalkMeasureGameTests.Verdict;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

/**
 * Establishes the corners of {@link WalkMeasureGameTests} from the bodies alone: which square
 * corner a body gets round, with which turn, and which it cannot. It asks no class of the walk.
 *
 * <p>The body is its movement box and the two squares of its trunk. A square stays in line with the
 * blocks when the body turns, only its middle moves. A trunk square counts as no wider than the
 * whole blocks that the movement box needs (design, rule 1).
 *
 * <p>The first lane goes to higher x with its outer wall at z = 0, the second one to higher z
 * between x = 0 and x = the width. The inner corner is at x = 0 and z = the width. The turn is a
 * quarter turn on the smallest circle, whose bend grows and goes back over 0.4 of the radius.
 */
class CornerWidthTest {
    private static final double EASE_RADII = 0.4;
    private static final double QUARTER = Math.PI / 2;

    /** The parts of a turn: half a degree each at most, and finer for the check values. */
    private static final int PARTS = 400;

    private static final int FINE_PARTS = 4_000;

    /** The offsets to the middle of a lane are tried in steps of a tenth of a block. */
    private static final int STEPS_PER_BLOCK = 10;

    /** A body that touches a wall still fits. */
    private static final double TOUCH = 1.0E-9;

    /** So near must a centred lane come to a check value of the plan, in blocks. */
    private static final double CHECK = 0.1;

    /** A square of the body: how far ahead its middle lies, and half its side. */
    private record Square(double ahead, double half) {}

    /**
     * The places of a turn that begins at x = 0 and z = 0 and looks to higher x.
     *
     * @param angles the heading at each place, in radians from x to z
     */
    private record Turn(double[] x, double[] z, double[] angles) {
        /** Returns how far the turn goes along the first lane, and as far along the second. */
        double reach() {
            return this.x[this.x.length - 1];
        }
    }

    /** One turn in one lane: its two offsets and the least room that it leaves. */
    private record Fit(double startAcross, double endAcross, double room) {}

    @Test
    void theTableHasTheNumbersOfTheSpeciesFiles() {
        for (Body body : Bodies.ALL) {
            JsonObject file = file(body);
            double width = 2 * spine(file).get("half_width").getAsDouble();
            double radius =
                    file.getAsJsonObject("movement").get("turn_radius_blocks").getAsDouble();
            assertEquals(width, body.species().width(), 1.0E-6, body.name());
            assertEquals(radius, body.species().radius(), 1.0E-6, body.name());
        }
        assertEquals(1.5, Bodies.MADE_UP.width(), 1.0E-6);
        assertEquals(3, Bodies.MADE_UP.radius(), 1.0E-6);
    }

    /** The plan's numbers of a centred turn. They check this geometry and are no limit. */
    @Test
    void aCentredTurnNeedsTheLaneOfTheCheckValues() {
        assertAll(
                centred("tyrannosaurus_rex", 4.56, 4.49),
                centred("triceratops", 4.02, 3.97),
                centred("brachiosaurus", 6.23, 6.15),
                centred("gallimimus", 2.31, 2.27),
                centred("velociraptor", 1.87, 1.84),
                centred("dilophosaurus", 2.49, 2.46));
    }

    private static Executable centred(String name, double eased, double onCircle) {
        Body body = body(name);
        double easedNeed = centredNeed(body, turn(body.radius(), EASE_RADII, FINE_PARTS));
        double circleNeed = centredNeed(body, turn(body.radius(), 0, FINE_PARTS));
        return () -> {
            assertEquals(eased, easedNeed, CHECK, name + " with the easing");
            assertEquals(onCircle, circleNeed, CHECK, name + " on a circle");
        };
    }

    /** Works out each row of the record again; the message holds the rows as they must be. */
    @Test
    void theRecordHoldsTheNarrowestCornerThatPassesAndTheOnesThatCannot() {
        List<Corner> corners = new ArrayList<>();
        for (Body body : allBodies()) {
            corners.addAll(establish(body));
        }
        String rows = corners.stream().map(CornerWidthTest::row).collect(Collectors.joining(",\n"));
        String record =
                Corners.ALL.stream().map(CornerWidthTest::row).collect(Collectors.joining(",\n"));
        assertEquals(rows, record, "the rows must be\n" + rows + "\n");
    }

    /**
     * Between its last tick along the first lane and its first one along the second, a body walks
     * at least a radius along each. When its heading is half-way, it still has 1 - sin 45° of a
     * radius to go along x, and has made as much along z. At that place its box must be in one of
     * the two lanes. So with less spare room than that no walk forward gets round, from any start.
     * The one way back that W13 permits does not help: its exit turns the body by a half circle in
     * one go, and that needs more than a radius of room across. This says nothing of a body that
     * changes its direction more often; no rule permits that.
     */
    @Test
    void aCornerWithNoTurnHasTooLittleRoomForAnyCurve() {
        List<Corner> corners =
                Corners.ALL.stream().filter(one -> one.verdict() == Verdict.NO_TURN).toList();
        assertTrue(!corners.isEmpty(), "no corner of the record refuses a body that fits in");
        for (Corner corner : corners) {
            Body body = body(corner.body());
            double room = corner.width() - body.width();
            assertTrue(room >= 0, row(corner) + " lets the body not in");
            assertTrue(room < leastRoom(body), row(corner) + " has room for a curve");
            assertNull(bestFit(body, corner.width()), row(corner) + " holds a turn");
        }
    }

    /**
     * A deadline needs a way: each goal of the scenes in open ground has one for each body. It is
     * no shorter than the straight line, and no longer than this way, all at the pace of the
     * smallest circle: straight on for two radii, a whole circle with its easing, and the line to
     * the goal.
     */
    @Test
    void eachGoalInOpenGroundHasAFeasibleWay() {
        double[][] goals = {{-10, 0}, {0, 4}, {0, 1.5}, {-30, 0}};
        for (Body body : allBodies()) {
            CurveStep.Limits limits = limits(body);
            double calmRate = limits.calmRate();
            for (double[] goal : goals) {
                // A slow walk and a fast run of all bodies, in blocks per tick.
                for (double speed : new double[] {0.04, 0.5}) {
                    String what = body.name() + " to " + goal[0] + ", " + goal[1] + " at " + speed;
                    Feasible way = Feasible.toPlace(goal[0], goal[1], limits, speed);
                    assertNotNull(way, what);
                    double least = Math.hypot(goal[0], goal[1]) / speed;
                    assertTrue(way.ticks() >= least * 0.8, what + " takes only " + way.ticks());
                    double pace = Math.min(speed, calmRate * body.radius());
                    double blocks =
                            Math.hypot(goal[0], goal[1]) + (2 + 2 * Math.PI + 0.8) * body.radius();
                    double changes = (pace / limits.speedUp() + pace / limits.brake()) / 2;
                    double most = blocks / pace + changes;
                    assertTrue(way.ticks() <= most, what + " takes " + way.ticks() + " > " + most);
                }
            }
        }
    }

    /** Worked out apart from the code, with the design's speeds; without the wait. */
    @Test
    void theTimeOfAWayWithBendsIsThatOfABodyThatPassesThemAtSpeed() {
        assertAll(
                () -> assertEquals(349, fiveBends("tyrannosaurus_rex", 6.5), 1),
                () -> assertEquals(1302, fiveBends("brachiosaurus", 1.3), 1),
                () -> assertEquals(140, fiveBends("velociraptor", 7.5), 1),
                () -> assertEquals(149, way("tyrannosaurus_rex", 6.5, 90, 8, 10), 1),
                () -> assertEquals(305, way("brachiosaurus", 2.9, 90, 8, 10), 1),
                // 40 blocks at 0.325 a tick, and half of 0.325 / 0.00725 + 0.325 / 0.01025.
                () -> assertEquals(161.4, way("tyrannosaurus_rex", 6.5, 0, 40), 1));
    }

    private static int fiveBends(String name, double blocksPerSecond) {
        Body body = body(name);
        double speed = blocksPerSecond / 20;
        return Feasible.alongEqualBends(limits(body), speed, 60, 6, body.bendLength()).ticks();
    }

    private static int way(
            String name, double blocksPerSecond, double bendDegrees, double... stretches) {
        CurveStep.Limits limits = limits(body(name));
        return Feasible.alongBends(limits, blocksPerSecond / 20, bendDegrees, stretches).ticks();
    }

    /** The tangent of the time of a bend is that of the turn that the corners are made of. */
    @Test
    void theBendTakesAsMuchOfTheStraightWayAsItsTurnReaches() {
        assertEquals(turn(5, EASE_RADII, FINE_PARTS).reach(), Feasible.tangent(5, 90), 0.02);
    }

    /** The half turn, not the longer curve that comes back to the line of the goal. */
    @Test
    void aGoalBehindNeedsAHalfTurnAndOneBesideTheLeastTurnOfItsCurves() {
        for (Body body : allBodies()) {
            CurveStep.Limits limits = limits(body);
            assertEquals(180, Feasible.toPlace(-10, 0, limits, 0.1).turnDegrees(), 0, body.name());
            double beside = Feasible.toPlace(0, 4, limits, 0.1).turnDegrees();
            // Straight on far enough and then round is little more than a half turn for each body.
            assertTrue(beside > 90 && beside < 201, body.name() + " turns " + beside);
        }
    }

    // The corners of one body.

    private static List<Corner> establish(Body body) {
        List<Corner> corners = new ArrayList<>();
        int narrowest = body.cells();
        Fit fit = bestFit(body, narrowest);
        while (fit == null) {
            narrowest++;
            fit = bestFit(body, narrowest);
        }
        corners.add(corner(Verdict.PASSES, body, narrowest, fit));
        corners.add(corner(Verdict.PASSES, body, narrowest + 1, bestFit(body, narrowest + 1)));
        double spare = body.cells() - body.width();
        if (spare < leastRoom(body)) {
            corners.add(corner(Verdict.NO_TURN, body, body.cells(), middle(body.cells())));
        }
        if (body.cells() > 1) {
            corners.add(corner(Verdict.NO_ENTRY, body, body.cells() - 1, middle(body.cells() - 1)));
        }
        return corners;
    }

    private static Fit middle(int width) {
        return new Fit(width / 2.0, width / 2.0, 0);
    }

    private static Corner corner(Verdict verdict, Body body, int width, Fit fit) {
        double reach = turn(body.radius(), EASE_RADII, FINE_PARTS).reach();
        double bendBefore = width - fit.endAcross + reach;
        return new Corner(verdict, body.name(), width, fit.startAcross, fit.endAcross, bendBefore);
    }

    /** Returns a corner with the two decimals that the record has. */
    private static String row(Corner corner) {
        return String.format(
                Locale.ROOT,
                "%s of %s: %d wide, from %.2f to %.2f, %.2f before",
                corner.verdict(),
                corner.body(),
                corner.width(),
                corner.startAcross(),
                corner.endAcross(),
                corner.bendBefore());
    }

    /** Returns the spare room of a lane under which no curve gets round its corner, in blocks. */
    private static double leastRoom(Body body) {
        return body.radius() * (1 - Math.sin(QUARTER / 2));
    }

    // The geometry.

    /** Returns the quarter turn; with an easing of 0 it is a plain circle. */
    private static Turn turn(double radius, double easeRadii, int parts) {
        double ease = easeRadii * radius;
        double length = QUARTER * radius + ease;
        double step = length / parts;
        double[] x = new double[parts + 1];
        double[] z = new double[parts + 1];
        double[] angles = new double[parts + 1];
        for (int i = 0; i < parts; i++) {
            double way = (i + 0.5) * step;
            double share = ease == 0 ? 1 : Math.min(1, Math.min(way, length - way) / ease);
            angles[i + 1] = angles[i] + share * step / radius;
            double middle = (angles[i] + angles[i + 1]) / 2;
            x[i + 1] = x[i] + step * Math.cos(middle);
            z[i + 1] = z[i] + step * Math.sin(middle);
        }
        return new Turn(x, z, angles);
    }

    /** Returns the turn with the most room in a lane, or null when none of the tried ones fits. */
    private static Fit bestFit(Body body, int width) {
        Turn turn = turn(body.radius(), EASE_RADII, PARTS);
        List<Square> squares = squares(body);
        int most = (int) Math.floor((width - body.width()) / 2 * STEPS_PER_BLOCK);
        Fit best = null;
        for (int start = -most; start <= most; start++) {
            for (int end = -most; end <= most; end++) {
                double startAcross = width / 2.0 + (double) start / STEPS_PER_BLOCK;
                double endAcross = width / 2.0 + (double) end / STEPS_PER_BLOCK;
                double room = room(turn, squares, width, startAcross, endAcross);
                if (room >= -TOUCH && (best == null || room > best.room + TOUCH)) {
                    best = new Fit(startAcross, endAcross, room);
                }
            }
        }
        return best;
    }

    /**
     * Returns the least room between the body and the walls through a turn; below 0 it goes into
     * one. It looks at both outer walls and at the inner corner.
     */
    private static double room(
            Turn turn, List<Square> squares, double width, double startAcross, double endAcross) {
        double least = Double.POSITIVE_INFINITY;
        for (int i = 0; i < turn.angles.length; i++) {
            double cos = Math.cos(turn.angles[i]);
            double sin = Math.sin(turn.angles[i]);
            for (Square square : squares) {
                double x = endAcross - turn.reach() + turn.x[i] + square.ahead * cos;
                double z = startAcross + turn.z[i] + square.ahead * sin;
                double toOuterWalls = Math.min(z, width - x) - square.half;
                double toInnerCorner = Math.max(x, width - z) - square.half;
                least = Math.min(least, Math.min(toOuterWalls, toInnerCorner));
            }
        }
        return least;
    }

    /** Returns the narrowest lane for a turn from the middle of one lane to that of the other. */
    private static double centredNeed(Body body, Turn turn) {
        List<Square> squares = squares(body);
        double narrow = 0;
        double wide = 4 * body.radius();
        for (int i = 0; i < 40; i++) {
            double width = (narrow + wide) / 2;
            if (room(turn, squares, width, width / 2, width / 2) < 0) {
                narrow = width;
            } else {
                wide = width;
            }
        }
        return wide;
    }

    /** Returns the movement box and both trunk squares, at the size of the body. */
    private static List<Square> squares(Body body) {
        JsonArray trunk = spine(file(body)).getAsJsonArray("trunk");
        List<Square> squares = new ArrayList<>();
        squares.add(new Square(0, body.width() / 2));
        for (int i = 0; i < trunk.size(); i++) {
            JsonObject box = trunk.get(i).getAsJsonObject();
            double side = Math.min(box.get("side").getAsDouble() * body.size(), body.cells());
            squares.add(new Square(box.get("ahead").getAsDouble() * body.size(), side / 2));
        }
        return squares;
    }

    // The bodies.

    private static CurveStep.Limits limits(Body body) {
        double calmRate = Math.PI / (body.species().halfTurnSeconds() * 20);
        return new CurveStep.Limits(
                body.radius(),
                calmRate,
                calmRate,
                body.species().speedUp() / 400 / body.size(),
                body.species().brake() / 400 / body.size(),
                0.0279);
    }

    private static Body body(String name) {
        return allBodies().stream()
                .filter(body -> body.name().equals(name))
                .findFirst()
                .orElseThrow();
    }

    private static List<Body> allBodies() {
        List<Body> bodies = new ArrayList<>(Bodies.ALL);
        bodies.add(Bodies.MADE_UP);
        return bodies;
    }

    private static JsonObject spine(JsonObject file) {
        return file.getAsJsonObject("body").getAsJsonObject("spine");
    }

    private static JsonObject file(Body body) {
        String path = "/data/projectnublar/species/" + body.species().id() + ".json";
        try (Reader reader =
                new InputStreamReader(
                        CornerWidthTest.class.getResourceAsStream(path), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        } catch (IOException e) {
            throw new IllegalStateException("cannot read " + path, e);
        }
    }
}
