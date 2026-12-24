package net.dumbcode.projectnublar.entity.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.dumbcode.projectnublar.entity.vehicle.RiderSeats.Tilt;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/**
 * Where the tilted body of a vehicle has a point, for the server. At yaw 0 a vehicle looks to +z,
 * and its left side is at +x. The client has the same numbers in {@code RiderPoseTest}.
 */
class RiderSeatsTest {
    private static final double CLOSE = 0.001;

    /** The eyes of the driver of a Jeep on level ground. */
    private static final double FORWARD = -0.43;

    private static final double LEFT = 0.57;
    private static final double UP = 2.16;

    @Test
    void aLevelBodyMovesNothing() {
        Tilt level = new Tilt(0.0, 0.0, 0.0, 0.0);
        assertPoint(0.57, 2.16, -0.43, level.move(FORWARD, LEFT, UP, 0.0F));
        // At yaw 90 it looks to −x, and its left side is at +z.
        assertPoint(0.43, 2.16, 0.57, level.move(FORWARD, LEFT, UP, 90.0F));
    }

    /** On a slope of 1 in 2 the driver leans back by 0.92 and comes down by 0.42. */
    @Test
    void withTheNoseUpARiderGoesBackAndDown() {
        Tilt slope = new Tilt(26.565, 0.0, 0.0, 0.0);
        assertPoint(0.57, 1.7396, -1.3506, slope.move(FORWARD, LEFT, UP, 0.0F));
        assertPoint(1.3506, 1.7396, 0.57, slope.move(FORWARD, LEFT, UP, 90.0F));
    }

    @Test
    void withTheRightSideUpARiderGoesToTheLeft() {
        Tilt bank = new Tilt(0.0, 20.0, 0.0, 0.0);
        assertPoint(1.2744, 1.8348, -0.43, bank.move(FORWARD, LEFT, UP, 0.0F));
    }

    /** The truck turns about the middle of its axles, 4.16 behind its place. */
    @Test
    void theHeightAndThePlaceOfTheTurnCount() {
        Tilt up = new Tilt(30.0, 0.0, -1.5, -4.16);
        // The point is 4.16 ahead of the turn: it goes 2.08 up and 0.56 back.
        assertPoint(0.0, 0.58, -0.5573, up.move(0.0, 0.0, 0.0, 0.0F));
    }

    /**
     * The right wheels stand on a ledge, and a wall is at the left side, 1.40 from the middle of a
     * Jeep and 1.815 from that of a truck. The game looks for a block within 0.24 of the eyes.
     */
    @Test
    void aRiderWhoLeansTowardAWallKeepsHisEyesOutOfIt() {
        VehicleSpec jeep = VehicleSpec.JEEP;
        Vec3 leaning = new Tilt(0.0, 24.4, 0.0, 0.0).move(FORWARD, LEFT, UP, 0.0F);
        assertEquals(1.4114, leaning.x, CLOSE, "the body carries him this far");
        assertPoint(1.1, 1.7316, -0.43, RiderSeats.keepInside(jeep, 2.75, 0.0F, leaning));

        // At yaw 90 the left side is at +z. The passenger leans to the right side, at −z.
        Vec3 west = new Tilt(0.0, 24.4, 0.0, 0.0).move(FORWARD, LEFT, UP, 90.0F);
        assertPoint(0.43, 1.7316, 1.1, RiderSeats.keepInside(jeep, 2.75, 90.0F, west));
        Vec3 right = new Tilt(0.0, -24.4, 0.0, 0.0).move(FORWARD, -LEFT, UP, 90.0F);
        assertPoint(0.43, 1.7316, -1.1, RiderSeats.keepInside(jeep, 2.75, 90.0F, right));

        Vec3 truck = new Tilt(0.0, 20.1, 0.0, -4.16).move(0.0, 0.69, 3.08, 0.0F);
        assertEquals(1.7065, truck.x, CLOSE);
        Vec3 inside = RiderSeats.keepInside(VehicleSpec.TRUCK, 3.71, 0.0F, truck);
        assertPoint(1.515, 2.6553, 0.0, inside);
    }

    @Test
    void theEyesStayBelowTheRoofAndInAnOpenJeepBelowTheRollBar() {
        assertEquals(3.71, RiderSeats.topForEyes(VehicleSpec.TRUCK, 1, true), CLOSE);
        assertEquals(2.56, RiderSeats.topForEyes(VehicleSpec.JEEP, 2, true), CLOSE, "soft top");
        assertEquals(2.75, RiderSeats.topForEyes(VehicleSpec.JEEP, 1, false), CLOSE);
        assertEquals(2.55, RiderSeats.topForEyes(VehicleSpec.JEEP, 3, false), CLOSE);

        // The nose of a flying truck is up by 30 degrees: the driver would be 4.75 up.
        Vec3 flying = new Tilt(30.0, 0.0, 0.0, -4.16).move(0.0, 0.69, 3.08, 0.0F);
        assertEquals(4.7474, flying.y, CLOSE);
        assertEquals(3.71, RiderSeats.keepInside(VehicleSpec.TRUCK, 3.71, 0.0F, flying).y, CLOSE);
    }

    @Test
    void onLevelGroundTheLimitsMoveNobody() {
        for (VehicleKind kind : VehicleKind.values()) {
            VehicleSpec spec = kind.spec();
            for (int variation = 1; variation <= spec.variationCount(); variation++) {
                boolean closed = spec.closedRoof(variation, spec.allParts());
                double top = RiderSeats.topForEyes(spec, variation, closed);
                for (int seat = 0; seat < spec.seats().size(); seat++) {
                    VehicleSpec.Point place = spec.seats().get(seat);
                    double eyes = spec.seatUp(seat, variation) + 1.02;
                    Vec3 point = new Vec3(place.left(), eyes, place.forward());
                    Vec3 kept = RiderSeats.keepInside(spec, top, 0.0F, point);
                    assertPoint(point.x, point.y, point.z, kept);
                }
            }
        }
    }

    /** At the take-off the drawn body is still low, and comes up by 0.1 per tick. */
    @Test
    void atATakeOffARiderComesUpWithTheBodyAndDoesNotJump() {
        RiderSeats.OnServer server = new RiderSeats.OnServer();
        assertEquals(-1.25, server.heightOnGround(-1.25, 100), CLOSE);
        assertEquals(-1.15, server.heightInFlight(101, 0.0), CLOSE);
        assertEquals(
                -1.15, server.heightInFlight(101, 0.0), CLOSE, "the next rider in the same tick");
        assertEquals(-1.05, server.heightInFlight(102, 0.0), CLOSE);
        assertEquals(-0.05, server.heightInFlight(112, 0.0), CLOSE);
        assertEquals(0.0, server.heightInFlight(113, 0.0), CLOSE);
        assertEquals(0.0, server.heightInFlight(114, 0.0), CLOSE);

        server.heightOnGround(0.15, 200);
        assertEquals(0.05, server.heightInFlight(201, 0.0), CLOSE);
        assertEquals(0.0, server.heightInFlight(202, 0.0), CLOSE);
    }

    /** The winch lifts a Jeep: the middle of its body is half as high as its nose. */
    @Test
    void aRiderOfAJeepOnItsCableGoesUpWithTheMiddleOfTheBody() {
        RiderSeats.OnServer server = new RiderSeats.OnServer();
        server.heightOnGround(0.0, 100);
        assertEquals(-0.1, server.heightInFlight(101, -1.0), CLOSE);
        assertEquals(-1.0, server.heightInFlight(111, -1.0), CLOSE);
        assertEquals(-0.9, server.heightInFlight(112, 0.0), CLOSE, "the cable has let go");

        assertEquals(0.0, RiderSeats.heightOnTheCable(VehicleSpec.JEEP, 0.0), CLOSE);
        assertEquals(-0.5, RiderSeats.heightOnTheCable(VehicleSpec.JEEP, 17.262), 1.0E-4);
    }

    private static void assertPoint(double x, double y, double z, Vec3 point) {
        assertEquals(x, point.x, CLOSE, "x");
        assertEquals(y, point.y, CLOSE, "y");
        assertEquals(z, point.z, CLOSE, "z");
    }
}
