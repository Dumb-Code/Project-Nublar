package net.dumbcode.projectnublar.entity.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.entity.vehicle.RiderSeats.Tilt;
import net.dumbcode.projectnublar.entity.vehicle.rule.GroundPose;
import net.dumbcode.projectnublar.entity.vehicle.rule.WheelGround;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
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

    /**
     * The nose of a truck in the air is down by 43 degrees. Its driver sits 4.16 ahead of the
     * middle of the axles, so his eyes would be 0.58 below the bottom of the truck: in the road,
     * when it is close above it.
     */
    @Test
    void theEyesOfATruckDriverStayAboveTheBottomOfATruckThatComesDownNoseFirst() {
        Vec3 falling = new Tilt(-43.0, 0.0, 0.0, -4.16).move(0.0, 0.69, 3.08, 0.0F);
        assertPoint(0.69, -0.5845, 0.983, falling);
        assertPoint(0.69, 0.3, 0.983, RiderSeats.keepOffTheGround(falling));

        Vec3 level = new Tilt(0.0, 0.0, 0.0, -4.16).move(0.0, 0.69, 3.08, 0.0F);
        assertPoint(0.69, 3.08, 0.0, RiderSeats.keepOffTheGround(level));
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
        standOn(server, -1.25, 100);
        assertEquals(-1.25, server.height(), CLOSE);
        assertEquals(-1.15, server.heightInFlight(101, 0.0), CLOSE);
        assertEquals(
                -1.15, server.heightInFlight(101, 0.0), CLOSE, "the next rider in the same tick");
        assertEquals(-1.05, server.heightInFlight(102, 0.0), CLOSE);
        assertEquals(-0.05, server.heightInFlight(112, 0.0), CLOSE);
        assertEquals(0.0, server.heightInFlight(113, 0.0), CLOSE);
        assertEquals(0.0, server.heightInFlight(114, 0.0), CLOSE);

        standOn(server, 0.15, 200);
        assertEquals(0.05, server.heightInFlight(201, 0.0), CLOSE);
        assertEquals(0.0, server.heightInFlight(202, 0.0), CLOSE);
    }

    /** The winch lifts a Jeep: the middle of its body is half as high as its nose. */
    @Test
    void aRiderOfAJeepOnItsCableGoesUpWithTheMiddleOfTheBody() {
        RiderSeats.OnServer server = new RiderSeats.OnServer();
        standOn(server, 0.0, 100);
        assertEquals(-0.1, server.heightInFlight(101, -1.0), CLOSE);
        assertEquals(-1.0, server.heightInFlight(111, -1.0), CLOSE);
        assertEquals(-0.9, server.heightInFlight(112, 0.0), CLOSE, "the cable has let go");

        assertEquals(0.0, RiderSeats.heightOnTheCable(VehicleSpec.JEEP, 0.0), CLOSE);
        assertEquals(-0.5, RiderSeats.heightOnTheCable(VehicleSpec.JEEP, 17.262), 1.0E-4);
    }

    /**
     * A truck goes at 20 blocks per second and yaw −10 up two steps of a stair, and off their side
     * at x 6. Its front wheels have no ground any more while the rear ones still climb.
     */
    @Test
    void overTheSideOfARampTheDriverOfATruckDoesNotHopAndFallBack() {
        RiderSeats.OnServer server = new RiderSeats.OnServer();
        VehicleSpec spec = VehicleSpec.TRUCK;
        WheelGround wheels =
                new WheelGround(spec.nose(), spec.tail(), spec.wheelForward(), spec.wheelLeft());
        // The middle of a stair is 0.25 below its top.
        double[] steps = {0.75, 1.75};
        WheelGround.Columns ramp =
                (x, z) -> x >= 6 || z < 0 ? 0.0 : z < steps.length ? steps[z] : 2.0;
        GroundPose pose = new GroundPose(6);
        VehicleSpec.Point seat = spec.seats().get(0);
        double[] eyes = new double[24];
        for (int tick = 0; tick < eyes.length; tick++) {
            // The place of the vehicle is as high as the highest step under its outline.
            double y = tick < 2 ? 0.0 : tick < 3 ? 1.0 : 2.0;
            double x = 3.759 + 0.1736 * tick;
            double z = -3.265 + 0.9848 * tick;
            wheels.read(ramp, x, y, z, -10.0F);
            solve(pose, wheels);
            server.stand(VehicleKind.TRUCK, pose, y, 1.0, tick);
            Tilt body = new Tilt(server.pitch(), pose.rollDegrees(), server.height(), -4.16);
            eyes[tick] = y + body.move(seat.forward(), seat.left(), seat.up() + 1.02, -10.0F).y;
        }
        for (int tick = 2; tick < eyes.length; tick++) {
            double rise = eyes[tick - 1] - eyes[tick - 2];
            double fall = eyes[tick - 1] - eyes[tick];
            assertTrue(
                    Math.min(rise, fall) < 0.15,
                    "up by " + rise + " and down by " + fall + " in tick " + tick);
        }
        assertTrue(eyes[6] > 4.5, "he goes up with the ramp, to " + eyes[6]);
    }

    /** The nose of a truck that has stopped on a slope of 1 in 5 still comes up to its angle. */
    @Test
    void aCarThatHasStoppedTurnsOnUntilItStandsOnItsSlope() {
        RiderSeats.OnServer server = new RiderSeats.OnServer();
        standOn(server, 0.0, 100);
        GroundPose slope = new GroundPose(6);
        solve(slope, (forward, left) -> 0.2 * forward);
        server.stand(VehicleKind.TRUCK, slope, 64.0, 0.0, 101);
        assertEquals(4.9, server.pitch(), CLOSE);
        server.stand(VehicleKind.TRUCK, slope, 64.0, 0.0, 102);
        assertEquals(9.8, server.pitch(), CLOSE);
        for (int tick = 103; tick < 108; tick++) {
            server.stand(VehicleKind.TRUCK, slope, 64.0, 0.0, tick);
        }
        assertEquals(11.31, server.pitch(), 0.01);
        assertEquals(slope.chassisHeight(), server.height(), 0.2);
    }

    /** The place of a truck that lies on an edge hops from slab to slab, and its riders do not. */
    @Test
    void withNoWheelOnTheGroundTheRidersStayUnlessTheBlocksCarryTheTruck() {
        RiderSeats.OnServer server = new RiderSeats.OnServer();
        GroundPose pose = new GroundPose(6);
        solve(pose, (forward, left) -> 0.0);
        server.stand(VehicleKind.TRUCK, pose, 64.0, 0.0, 100);
        solve(pose, (forward, left) -> Double.NaN);
        server.stand(VehicleKind.TRUCK, pose, 64.5, 0.2, 101);
        assertEquals(-0.5, server.height(), CLOSE);
        server.stand(VehicleKind.TRUCK, pose, 64.0, 0.2, 102);
        assertEquals(0.0, server.height(), CLOSE);

        // Now there are blocks as high as the place under all wheels: 0.4 may be in them.
        Arrays.fill(server.stance(VehicleKind.TRUCK).tops(), 0.0);
        server.stand(VehicleKind.TRUCK, pose, 64.5, 0.2, 103);
        assertEquals(-0.4, server.height(), CLOSE);
    }

    /** The game looks for a block 0.24 around the eyes, and so does the limit for them. */
    @Test
    void aCeilingBesideTheEyesCountsAsOneOverThem() {
        TestBootstrap.ensure();
        BlockGetter roof = new Roof();
        assertTrue(RiderSeats.hasCeiling(roof, 3.5, 67.2, 5.5), "under it");
        assertTrue(RiderSeats.hasCeiling(roof, 2.8, 67.2, 5.5), "0.2 beside it");
        assertTrue(RiderSeats.hasCeiling(roof, 3.5, 67.2, 6.2), "0.2 behind it");
        assertFalse(RiderSeats.hasCeiling(roof, 2.7, 67.2, 5.5), "0.3 beside it");
        assertTrue(RiderSeats.hasCeiling(roof, 3.5, 66.6, 5.5), "1.4 below it");
        assertFalse(RiderSeats.hasCeiling(roof, 3.5, 66.4, 5.5), "1.6 below it");
        assertFalse(RiderSeats.hasCeiling(roof, 3.5, 69.1, 5.5), "above it");
    }

    /** One block of stone in the air, at 3, 68, 5. */
    private static final class Roof implements BlockGetter {
        @Override
        public BlockState getBlockState(BlockPos place) {
            boolean isRoof = place.getX() == 3 && place.getY() == 68 && place.getZ() == 5;
            return (isRoof ? Blocks.STONE : Blocks.AIR).defaultBlockState();
        }

        @Override
        public FluidState getFluidState(BlockPos place) {
            return getBlockState(place).getFluidState();
        }

        @Override
        public @Nullable BlockEntity getBlockEntity(BlockPos place) {
            return null;
        }

        @Override
        public int getHeight() {
            return 384;
        }

        @Override
        public int getMinY() {
            return -64;
        }
    }

    /** Puts a truck on even ground at a height from the place of the vehicle. */
    private static void standOn(RiderSeats.OnServer server, double height, int tick) {
        GroundPose pose = new GroundPose(6);
        solve(pose, (forward, left) -> height);
        server.stand(VehicleKind.TRUCK, pose, 64.0, 0.0, tick);
    }

    private static void solve(GroundPose pose, GroundPose.Heights ground) {
        VehicleSpec spec = VehicleSpec.TRUCK;
        GroundPose.solve(pose, ground, spec.wheelForward(), spec.wheelLeft(), 7.32, 2.74, 0.223);
    }

    private static void assertPoint(double x, double y, double z, Vec3 point) {
        assertEquals(x, point.x, CLOSE, "x");
        assertEquals(y, point.y, CLOSE, "y");
        assertEquals(z, point.z, CLOSE, "z");
    }
}
