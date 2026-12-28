package net.dumbcode.projectnublar.client.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** Where the closed roof of a vehicle keeps the rain off, seen from above. */
class RoofShapeTest {
    private static final int ROLL_BAR = 1;
    private static final int SOFT_TOP = 2;
    private static final int OPEN = 3;

    /** The yaws of these tests: 22.5 degrees from one to the next. */
    private static final int YAWS = 16;

    /** The foot of the Jeep's windscreen, in blocks ahead of its place. */
    private static final double WINDSCREEN = 0.45;

    /** The nose of the Jeep, in blocks ahead of its place. */
    private static final double NOSE = 2.8;

    /** The rear wall of the truck's cab. The deck begins behind it and goes on to −10. */
    private static final double REAR_WALL = -1.04;

    /**
     * The corners of the room in the soft-top Jeep, on one side: over the cushions to the canvas,
     * from the rear canvas to the windscreen, whose foot stands ahead of its upper edge.
     */
    private static final List<VehicleSpec.Point> JEEP_ROOM =
            List.of(
                    new VehicleSpec.Point(-2.4, 0.96, 1.14),
                    new VehicleSpec.Point(-2.4, 0.96, 2.65),
                    new VehicleSpec.Point(0.1, 0.96, 2.65),
                    new VehicleSpec.Point(0.42, 0.96, 1.93),
                    new VehicleSpec.Point(0.42, 0.96, 1.14));

    /** The same in the cab of the truck. */
    private static final List<VehicleSpec.Point> TRUCK_ROOM =
            List.of(
                    new VehicleSpec.Point(-1.04, 1.44, 2.06),
                    new VehicleSpec.Point(-1.04, 1.44, 3.63),
                    new VehicleSpec.Point(0.95, 1.44, 3.63),
                    new VehicleSpec.Point(1.26, 1.44, 2.79),
                    new VehicleSpec.Point(1.26, 1.44, 2.06));

    private final RoofShape shape = new RoofShape();

    @Test
    void onLevelGroundTheRoofIsOverTheRearOfTheJeep() {
        BodyMotion.Pose level = pose(VehicleKind.JEEP, 0.0, 0.0);
        for (int step = 0; step < YAWS; step++) {
            float yaw = 360.0F * step / YAWS;
            assertTrue(take(VehicleKind.JEEP, SOFT_TOP, level, yaw));
            requireNoStripIn(JEEP_ROOM, level, yaw);
            assertEquals(2.66, shape.top(), 1.0E-4);
        }
    }

    /** One in two is 26.6 degrees; 37 and 32 degrees are the most that the ground tilts a car. */
    @Test
    void onNoSlopeAStripOfRainComesIntoTheRoom() {
        double[][] slopes = {{26.6, 0.0}, {-26.6, 0.0}, {0.0, 26.6}, {37.0, 32.0}, {-37.0, 32.0}};
        for (double[] slope : slopes) {
            BodyMotion.Pose jeep = pose(VehicleKind.JEEP, slope[0], slope[1]);
            BodyMotion.Pose truck = pose(VehicleKind.TRUCK, slope[0], slope[1]);
            for (int step = 0; step < YAWS; step++) {
                float yaw = 360.0F * step / YAWS;
                assertTrue(take(VehicleKind.JEEP, SOFT_TOP, jeep, yaw));
                requireNoStripIn(JEEP_ROOM, jeep, yaw);
                assertTrue(take(VehicleKind.TRUCK, ROLL_BAR, truck, yaw));
                requireNoStripIn(TRUCK_ROOM, truck, yaw);
            }
        }
    }

    @Test
    void onASlopeTheRoofMovesWithTheBody() {
        BodyMotion.Pose slope = pose(VehicleKind.JEEP, 30.0, 20.0);
        for (int step = 0; step < YAWS; step++) {
            float yaw = 360.0F * step / YAWS;
            assertTrue(take(VehicleKind.JEEP, SOFT_TOP, slope, yaw));
            requireNoStripIn(JEEP_ROOM, slope, yaw);

            // With the nose up the roof leans back, and with the right side up it leans to the
            // left.
            Vec3 middle = RiderPose.placeOf(slope, -1.24, 0.0, 2.66, yaw);
            assertTrue(VehicleSpec.forwardOf(middle.x, middle.z, yaw) < -1.24 - 0.9);
            assertTrue(VehicleSpec.leftOf(middle.x, middle.z, yaw) > 0.8);
            assertTrue(shape.covers(middle.x, middle.z));

            // The front right corner of the roof on level ground is in the rain now.
            assertFalse(
                    shape.covers(
                            VehicleSpec.offsetX(0.5, -1.3, yaw),
                            VehicleSpec.offsetZ(0.5, -1.3, yaw)));

            double highest = RiderPose.placeOf(slope, 0.14, -1.05, 2.66, yaw).y;
            assertEquals(highest, shape.top(), 1.0E-4, "its front right corner is the highest");
        }
    }

    @Test
    void theOpenJeepAndTheRollBarJeepHaveNoRoof() {
        BodyMotion.Pose level = pose(VehicleKind.JEEP, 0.0, 0.0);
        assertFalse(take(VehicleKind.JEEP, OPEN, level, 0.0F));
        assertFalse(take(VehicleKind.JEEP, ROLL_BAR, level, 0.0F));
    }

    @Test
    void theTruckWithNoCabHasNoRoof() {
        BodyMotion.Pose level = pose(VehicleKind.TRUCK, 0.0, 0.0);
        int noCab = VehicleSpec.TRUCK.allParts() & ~(1 << VehicleSpec.TRUCK.cabBit());
        assertFalse(shape.take(VehicleKind.TRUCK, 1, noCab, level, 0.0F));
        int onlyTheCab = 1 | 1 << VehicleSpec.TRUCK.cabBit();
        assertTrue(shape.take(VehicleKind.TRUCK, 1, onlyTheCab, level, 0.0F));
    }

    @Test
    void theHoodIsNotUnderTheRoof() {
        BodyMotion.Pose level = pose(VehicleKind.JEEP, 0.0, 0.0);
        for (int step = 0; step < YAWS; step++) {
            float yaw = 360.0F * step / YAWS;
            assertTrue(take(VehicleKind.JEEP, SOFT_TOP, level, yaw));
            requireRainBetween(WINDSCREEN + 0.5, NOSE, yaw);
        }
    }

    /** The solid boxes of the cab stand over the first block of the deck, its roof does not. */
    @Test
    void theDeckIsNotUnderTheRoofOfTheCab() {
        BodyMotion.Pose level = pose(VehicleKind.TRUCK, 0.0, 0.0);
        for (int step = 0; step < YAWS; step++) {
            float yaw = 360.0F * step / YAWS;
            assertTrue(take(VehicleKind.TRUCK, 1, level, yaw));
            requireRainBetween(REAR_WALL - 2.5, REAR_WALL - 0.5, yaw);
        }
    }

    /** Requires that no column is covered that lies wholly between two places on a vehicle. */
    private void requireRainBetween(double from, double to, float yaw) {
        int columns = 0;
        for (double x = -3.9; x < 4.0; x += 0.2) {
            for (double z = -3.9; z < 4.0; z += 0.2) {
                if (isBetween(from, to, x, z, yaw)) {
                    columns++;
                    assertFalse(shape.covers(x, z), "yaw " + yaw + ", " + x + ", " + z);
                }
            }
        }
        assertTrue(columns > 10, "only " + columns + " columns at yaw " + yaw);
    }

    private static boolean isBetween(double from, double to, double x, double z, float yaw) {
        for (int corner = 0; corner < 4; corner++) {
            double cornerX = x + (corner % 2 == 0 ? 0.5 : -0.5);
            double cornerZ = z + (corner < 2 ? 0.5 : -0.5);
            double forward = VehicleSpec.forwardOf(cornerX, cornerZ, yaw);
            if (forward < from || forward > to) {
                return false;
            }
        }
        return Math.abs(VehicleSpec.leftOf(x, z, yaw)) <= 1.0;
    }

    /**
     * Requires that each column is covered whose strip can come into a room, whatever way the
     * camera looks: those with their middle up to half a block from it. The outline has no dents,
     * so with the places round each corner all between them is covered.
     */
    private void requireNoStripIn(List<VehicleSpec.Point> room, BodyMotion.Pose pose, float yaw) {
        for (VehicleSpec.Point corner : room) {
            for (int side = -1; side <= 1; side += 2) {
                Vec3 place =
                        RiderPose.placeOf(
                                pose, corner.forward(), side * corner.left(), corner.up(), yaw);
                for (int way = 0; way < 16; way++) {
                    double angle = Math.PI * way / 8.0;
                    double x = place.x + 0.5 * Math.cos(angle);
                    double z = place.z + 0.5 * Math.sin(angle);
                    assertTrue(
                            shape.covers(x, z),
                            "yaw " + yaw + ", " + corner + ", side " + side + ", way " + way);
                }
            }
        }
    }

    private boolean take(VehicleKind kind, int variation, BodyMotion.Pose pose, float yaw) {
        return shape.take(kind, variation, kind.spec().allParts(), pose, yaw);
    }

    /** Returns how a parked vehicle is drawn on ground that lifts its nose and its right side. */
    private static BodyMotion.Pose pose(VehicleKind kind, double pitch, double roll) {
        BodyMotion body = new BodyMotion();
        body.step(
                kind,
                VehicleBonesTest.standing(),
                ground -> VehicleBonesTest.tilted(kind, ground, pitch, roll));
        return body.pose(1.0F);
    }
}
