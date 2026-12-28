package net.dumbcode.projectnublar.entity.vehicle.rule;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.entity.vehicle.rule.DyeAim.Area;
import net.dumbcode.projectnublar.entity.vehicle.rule.DyeAim.Box;
import net.dumbcode.projectnublar.entity.vehicle.rule.DyeAim.Place;
import net.dumbcode.projectnublar.entity.vehicle.rule.DyeAim.Plate;
import net.dumbcode.projectnublar.entity.vehicle.rule.DyeAim.Shape;
import net.dumbcode.projectnublar.entity.vehicle.rule.DyeAim.Target;
import net.dumbcode.projectnublar.entity.vehicle.rule.DyeAim.Wheel;
import org.junit.jupiter.api.Test;

/**
 * What a look ray meets first on a Jeep. Every place is forward, left and up from the Jeep's place,
 * in blocks. The Jeep of this test stands here in numbers; {@code DyeTargetTest} holds the areas of
 * the game against the models.
 */
class DyeAimTest {
    /** The number on each side with 0.15 around it, and the lettering on the sloping hood. */
    private static final List<Area> NUMBERS =
            List.of(
                    new Plate(
                            new Place(0.7555, 1.05, 1.3325),
                            new Place(0.0, 0.0, 0.369),
                            new Place(0.372, 0.0, 0.0)),
                    new Plate(
                            new Place(0.7555, -1.05, 1.3325),
                            new Place(0.372, 0.0, 0.0),
                            new Place(0.0, 0.0, 0.369)),
                    new Plate(
                            new Place(1.56, 0.0205, 1.7006),
                            new Place(0.4130, 0.0, -0.0404),
                            new Place(0.0, 0.735, 0.0)));

    private static final List<Area> SEATS =
            List.of(
                    box(-0.82, -0.03, 0.22, 0.92, 0.94, 1.11),
                    box(-0.82, -0.03, -0.92, -0.22, 0.94, 1.11),
                    box(-1.06, -0.65, 0.22, 0.92, 0.94, 2.09),
                    box(-1.06, -0.65, -0.92, -0.22, 0.94, 2.09),
                    box(-2.05, -1.25, -0.52, 0.52, 1.03, 1.38),
                    box(-2.20, -1.86, -0.52, 0.52, 1.28, 2.09));

    /** The dashboard, the two sides, the rear and the spare wheel. */
    private static final List<Area> WALLS =
            List.of(
                    box(0.10, 0.50, -0.96, 0.96, 0.50, 1.94),
                    box(-2.62, 0.40, 0.96, 1.04, 0.0, 1.55),
                    box(-2.62, 0.40, -1.04, -0.96, 0.0, 1.55),
                    box(-2.62, -2.52, -1.0, 1.0, 0.0, 1.55),
                    box(-3.05, -2.61, -0.46, 0.41, 1.0, 1.80));

    private static final Shape OPEN =
            new Shape(Map.of(Target.NUMBER, NUMBERS, Target.SEATS, SEATS), WALLS);
    private static final Shape SOFT_TOP = new Shape(Map.of(Target.NUMBER, NUMBERS), WALLS);
    private static final Shape ONLY_NUMBERS = new Shape(Map.of(Target.NUMBER, NUMBERS), List.of());
    private static final Shape ONLY_SEATS = new Shape(Map.of(Target.SEATS, SEATS), List.of());

    /** One wheel with its middle at left 1.0, and a stripe that lies on the left number. */
    private static final Shape WHEEL_AND_STRIPE =
            new Shape(
                    Map.of(
                            Target.NUMBER,
                            NUMBERS,
                            Target.STRIPES,
                            List.of(box(0.0, 1.5, 0.9, 1.05, 0.7, 1.8)),
                            Target.WHEELS,
                            List.of(new Wheel(new Place(-1.7, 1.0, 0.5), 0.5, 0.2))),
                    List.of(box(0.0, 1.5, 1.2, 1.3, 0.7, 0.9)));

    // ---- The number ----

    @Test
    void aRayAtTheTwentyOneOnEachSideMeetsTheNumber() {
        assertEquals(Target.NUMBER, aim(OPEN, 0.76, 3.0, 1.62, 0.76, 1.05, 1.33));
        assertEquals(Target.NUMBER, aim(OPEN, 0.76, -3.0, 1.62, 0.76, -1.05, 1.33));
        // From the front and from behind, and from a player who bends down.
        assertEquals(Target.NUMBER, aim(OPEN, 3.2, 2.6, 1.62, 0.60, 1.05, 1.20));
        assertEquals(Target.NUMBER, aim(OPEN, -1.5, -2.8, 1.27, 0.90, -1.05, 1.50));
    }

    @Test
    void aRayFromAboveAtTheHoodMeetsTheNumber() {
        assertEquals(Target.NUMBER, aim(OPEN, 1.56, 0.0, 4.0, 1.56, 0.0, 1.70));
        assertEquals(Target.NUMBER, aim(OPEN, 1.56, 2.4, 2.62, 1.40, 0.5, 1.71));
        assertEquals(Target.NUMBER, aim(OPEN, 4.2, -0.3, 2.62, 1.75, -0.4, 1.68));
    }

    /**
     * The lettering ends at forward 0.534 and 0.977, up 1.114 and 1.551; on the hood left 0.605.
     */
    @Test
    void aRayFifteenHundredthsBesideTheLetteringStillMeetsItAndTwentyFiveDoesNot() {
        assertEquals(Target.NUMBER, aim(OPEN, 1.127, 3.0, 1.33, 1.127, 1.05, 1.33));
        assertEquals(Target.NONE, aim(OPEN, 1.227, 3.0, 1.33, 1.227, 1.05, 1.33));
        assertEquals(Target.NUMBER, aim(OPEN, 0.384, -3.0, 1.33, 0.384, -1.05, 1.33));
        assertEquals(Target.NONE, aim(OPEN, 0.284, -3.0, 1.33, 0.284, -1.05, 1.33));
        assertEquals(Target.NUMBER, aim(OPEN, 0.76, 3.0, 1.701, 0.76, 1.05, 1.701));
        assertEquals(Target.NONE, aim(OPEN, 0.76, 3.0, 0.864, 0.76, 1.05, 0.864));
        assertEquals(Target.NUMBER, aim(OPEN, 1.56, 0.755, 3.0, 1.56, 0.755, 1.70));
        assertEquals(Target.NONE, aim(OPEN, 1.56, 0.855, 3.0, 1.56, 0.855, 1.70));
    }

    @Test
    void aRayAtTheDoorBelowTheNumberMeetsNothing() {
        assertEquals(Target.NONE, aim(OPEN, 0.76, 3.0, 1.62, 0.76, 1.05, 0.85));
        assertEquals(Target.NONE, aim(OPEN, 0.76, 3.0, 1.62, -0.50, 1.05, 1.20));
    }

    /** Without the body in between, the ray meets the left number from its rear side. */
    @Test
    void aRayThatEntersOnTheRightAndLeavesThroughTheLeftTwentyOneMeetsNothing() {
        assertEquals(Target.NONE, aim(OPEN, -2.5, -3.0, 1.62, 0.76, 1.05, 1.33));
        assertEquals(Target.NONE, aim(ONLY_NUMBERS, -2.5, -3.0, 1.62, 0.76, 1.05, 1.33));
    }

    /** The eye of a standing player is below the hood, so the ray meets it from below. */
    @Test
    void aRayFromBehindAlongTheSideMeetsNoHoodNumber() {
        assertEquals(Target.NONE, aim(OPEN, -2.6, -2.4, 1.62, 0.04, -1.05, 1.64));
        assertEquals(Target.NONE, aim(ONLY_NUMBERS, -2.6, -2.4, 1.62, 1.56, 0.0, 1.70));
        // From above he sees it over the seats and through the windscreen.
        assertEquals(Target.NUMBER, aim(OPEN, -2.6, 0.0, 3.0, 1.56, 0.0, 1.70));
    }

    /** Who sits in another car or stands in this one can have a number or a seat at his back. */
    @Test
    void whatLiesBehindTheEyeIsNotMet() {
        // From inside he looks at the right side: the left number is behind him.
        assertEquals(Target.NONE, aim(ONLY_NUMBERS, 0.76, 0.5, 1.33, 0.76, -0.5, 1.33));
        // Before the driver's backrest he looks ahead.
        assertEquals(Target.NONE, aim(OPEN, -0.5, 0.57, 1.9, 0.5, 0.57, 1.9));
        assertEquals(Target.NONE, aim(ONLY_SEATS, -0.5, 0.57, 1.9, 0.5, 0.57, 1.9));
        assertEquals(Target.SEATS, aim(ONLY_SEATS, -0.5, 0.57, 1.9, -1.5, 0.57, 1.9));
    }

    // ---- The seats ----

    @Test
    void aRayOverTheDoorAtABackrestMeetsTheSeats() {
        assertEquals(Target.SEATS, aim(OPEN, -0.85, 3.0, 1.62, -0.85, 0.92, 1.75));
        assertEquals(Target.SEATS, aim(OPEN, 0.5, -2.8, 1.62, -0.85, -0.70, 1.70));
        assertEquals(Target.SEATS, aim(OPEN, -0.85, 3.0, 2.46, -0.85, 0.57, 1.80));
    }

    @Test
    void aRayThroughTheDoorAtACushionMeetsNothing() {
        assertEquals(Target.NONE, aim(OPEN, -0.4, 3.0, 1.62, -0.4, 0.57, 1.11));
        assertEquals(Target.SEATS, aim(ONLY_SEATS, -0.4, 3.0, 1.62, -0.4, 0.57, 1.11));
    }

    @Test
    void aRayFromAboveAtTheRearCushionMeetsTheSeats() {
        assertEquals(Target.SEATS, aim(OPEN, -1.65, 0.0, 4.0, -1.65, 0.0, 1.38));
        assertEquals(Target.SEATS, aim(OPEN, -1.5, 1.9, 3.2, -1.65, 0.3, 1.38));
    }

    /** The colour goes to what the player sees, and not to the seat behind it. */
    @Test
    void aRayThatMeetsTheSpareWheelTheRearOrTheDashboardFirstMeetsNothing() {
        assertEquals(Target.NONE, aim(OPEN, -5.0, 0.0, 1.62, -2.0, 0.0, 1.70));
        assertEquals(Target.SEATS, aim(ONLY_SEATS, -5.0, 0.0, 1.62, -2.0, 0.0, 1.70));
        assertEquals(Target.NONE, aim(OPEN, -5.0, 0.8, 1.62, -1.65, 0.4, 1.30));
        assertEquals(Target.SEATS, aim(ONLY_SEATS, -5.0, 0.8, 1.62, -1.65, 0.4, 1.30));
        assertEquals(Target.NONE, aim(OPEN, 2.8, 0.6, 2.62, -0.6, 0.6, 1.0));
        assertEquals(Target.SEATS, aim(ONLY_SEATS, 2.8, 0.6, 2.62, -0.6, 0.6, 1.0));
    }

    @Test
    void underTheSoftTopNoRayFromOutsideMeetsASeat() {
        assertEquals(Target.NONE, aim(SOFT_TOP, -0.85, 3.0, 1.62, -0.85, 0.92, 1.75));
        assertEquals(Target.NONE, aim(SOFT_TOP, -1.65, 0.0, 4.0, -1.65, 0.0, 1.38));
        assertEquals(Target.NUMBER, aim(SOFT_TOP, 0.76, 3.0, 1.62, 0.76, 1.05, 1.33));
    }

    @Test
    void aRayThatMeetsTheNumberBeforeASeatGivesTheNumber() {
        assertEquals(Target.NUMBER, aim(OPEN, 3.0, 2.6, 1.9, 0.9, 1.05, 1.5));
        assertEquals(Target.SEATS, aim(ONLY_SEATS, 3.0, 2.6, 1.9, 0.9, 1.05, 1.5));
        // The other way round: over the top of the driver's backrest at the hood.
        assertEquals(Target.SEATS, aim(OPEN, -2.6, 0.57, 2.2, 1.56, 0.5, 1.70));
        assertEquals(Target.NUMBER, aim(ONLY_NUMBERS, -2.6, 0.57, 2.2, 1.56, 0.5, 1.70));
    }

    // ---- The other places ----

    @Test
    void whereTheNumberLiesOnTheStripeTheNumberWins() {
        assertEquals(Target.NUMBER, aim(WHEEL_AND_STRIPE, 0.76, 3.0, 1.33, 0.76, 1.05, 1.33));
        assertEquals(Target.STRIPES, aim(WHEEL_AND_STRIPE, 1.3, 3.0, 1.33, 1.3, 1.05, 1.33));
        assertEquals(Target.STRIPES, aim(WHEEL_AND_STRIPE, 0.76, 3.0, 0.93, 0.76, 1.05, 0.93));
    }

    @Test
    void aWallHidesOnlyWhatIsBehindIt() {
        assertEquals(Target.NONE, aim(WHEEL_AND_STRIPE, 1.3, 3.0, 0.8, 1.3, 1.05, 0.8));
        assertEquals(Target.STRIPES, aim(WHEEL_AND_STRIPE, 1.3, -3.0, 0.8, 1.3, 0.9, 0.8));
    }

    /** The corners of a box round the wheel would be the mudguard. */
    @Test
    void aWheelIsRound() {
        assertEquals(Target.WHEELS, aim(WHEEL_AND_STRIPE, -1.7, 3.0, 0.5, -1.7, 1.2, 0.5));
        assertEquals(Target.WHEELS, aim(WHEEL_AND_STRIPE, -1.7, 3.0, 0.97, -1.7, 1.2, 0.97));
        assertEquals(Target.WHEELS, aim(WHEEL_AND_STRIPE, -1.4, 3.0, 0.85, -1.4, 1.2, 0.85));
        assertEquals(Target.NONE, aim(WHEEL_AND_STRIPE, -1.3, 3.0, 0.9, -1.3, 1.2, 0.9));
        // At its tread from the front and from above, and past its two sides.
        assertEquals(Target.WHEELS, aim(WHEEL_AND_STRIPE, 1.0, 1.1, 0.5, -1.7, 1.1, 0.5));
        assertEquals(Target.WHEELS, aim(WHEEL_AND_STRIPE, -1.7, 1.1, 3.0, -1.7, 1.1, 1.0));
        assertEquals(Target.NONE, aim(WHEEL_AND_STRIPE, -3.0, 1.25, 0.5, -1.7, 1.25, 0.5));
        assertEquals(Target.NONE, aim(WHEEL_AND_STRIPE, -3.0, 0.75, 0.5, -1.7, 0.75, 0.5));
        // Behind the eye.
        assertEquals(Target.NONE, aim(WHEEL_AND_STRIPE, -1.7, 3.0, 0.5, -1.7, 4.0, 0.5));
    }

    @Test
    void theDistanceIsThatToTheFirstPlaceAndInfiniteWithNone() {
        double[] eye = {-1.7, 3.0, 0.5};
        double[] atTheWheel = {0.0, -0.9, 0.0};
        assertEquals(2.0, DyeAim.distance(WHEEL_AND_STRIPE, eye, atTheWheel), 1.0E-9);
        double[] past = {0.0, 0.9, 0.0};
        assertEquals(Double.POSITIVE_INFINITY, DyeAim.distance(WHEEL_AND_STRIPE, eye, past), 0.0);
    }

    // ---- Slopes ----

    /**
     * On a road that climbs 1 in 2 the Jeep points up by 26.6 degrees, and its left number is at
     * forward 0.08 and up 1.53, where a level Jeep has its door.
     */
    @Test
    void onASlopeOfOneInTwoTheAreasTurnWithTheBody() {
        GroundPose climb = jeepOn((forward, left) -> forward / 2.0);
        assertEquals(Target.NUMBER, aimOn(climb, 0.08, 3.0, 1.53, 0.0, -1.0, 0.0));
        assertEquals(Target.NONE, aimOn(jeepOn((f, l) -> 0.0), 0.08, 3.0, 1.53, 0.0, -1.0, 0.0));

        // The left side is high: its number is at left 0.34 and up 1.66 and faces up by 26.6
        // degrees.
        GroundPose bank = jeepOn((forward, left) -> left / 2.0);
        assertEquals(Target.NUMBER, aimOn(bank, 0.76, 2.13, 2.55, 0.0, -0.894, -0.447));
        assertEquals(
                Target.NONE, aimOn(jeepOn((f, l) -> 0.0), 0.76, 2.13, 2.55, 0.0, -0.894, -0.447));
    }

    /**
     * The car stands half a block above its place, with its nose or its right side 30 degrees up.
     */
    @Test
    void aPlaceTurnsBackAboutTheMiddleOfTheAxlesAndADirectionOnlyTurns() {
        GroundPose pose = smallCarOn((forward, left) -> forward > 1.0 ? 1.0 : 0.0);
        // One block along the raised nose from the middle, which stands half a block up.
        double[] place = {1.0 + 0.866_025, 0.3, 0.5 + 0.5};
        double[] direction = {0.866_025, 0.0, 0.5};
        DyeAim.turnIntoBody(pose, place, direction);
        assertArrayEquals(new double[] {2.0, 0.3, 0.0}, place, 1.0E-4);
        assertArrayEquals(new double[] {1.0, 0.0, 0.0}, direction, 1.0E-4);

        // One block out of the roof, which leans to the left; and a look along the raised right.
        pose = smallCarOn((forward, left) -> left < 0.0 ? 1.0 : 0.0);
        place = new double[] {1.3, 0.5, 0.5 + 0.866_025};
        direction = new double[] {0.0, -0.866_025, 0.5};
        DyeAim.turnIntoBody(pose, place, direction);
        assertArrayEquals(new double[] {1.3, 0.0, 1.0}, place, 1.0E-4);
        assertArrayEquals(new double[] {0.0, -1.0, 0.0}, direction, 1.0E-4);
    }

    // ---- Helpers ----

    private static Box box(
            double rear, double front, double right, double left, double bottom, double top) {
        return new Box(new Place(rear, right, bottom), new Place(front, left, top));
    }

    /** Looks from an eye (forward, left, up) at a point (forward, left, up). */
    private static Target aim(
            Shape shape,
            double eyeForward,
            double eyeLeft,
            double eyeUp,
            double forward,
            double left,
            double up) {
        return DyeAim.first(
                shape,
                new double[] {eyeForward, eyeLeft, eyeUp},
                new double[] {forward - eyeForward, left - eyeLeft, up - eyeUp});
    }

    /** Looks along a direction at an open Jeep that stands on some ground. */
    private static Target aimOn(
            GroundPose pose,
            double eyeForward,
            double eyeLeft,
            double eyeUp,
            double forward,
            double left,
            double up) {
        double[] eye = {eyeForward, eyeLeft, eyeUp};
        double[] look = {forward, left, up};
        DyeAim.turnIntoBody(pose, eye, look);
        return DyeAim.first(OPEN, eye, look);
    }

    /** A car with wheels at forward 0 and 2 and left 1 and -1, so it turns about forward 1. */
    private static GroundPose smallCarOn(GroundPose.Heights ground) {
        GroundPose pose = new GroundPose(4);
        GroundPose.solve(
                pose,
                ground,
                new double[] {2.0, 0.0, 2.0, 0.0},
                new double[] {1.0, 1.0, -1.0, -1.0},
                2.0,
                2.0,
                0.25);
        return pose;
    }

    private static GroundPose jeepOn(GroundPose.Heights ground) {
        GroundPose pose = new GroundPose(4);
        GroundPose.solve(
                pose,
                ground,
                new double[] {1.69, -1.69, 1.69, -1.69},
                new double[] {1.08, 1.08, -1.08, -1.08},
                3.37,
                2.16,
                0.264);
        return pose;
    }
}
