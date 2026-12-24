package net.dumbcode.projectnublar.client.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The red halos of the rear lamps, as a frame hands them to the game. */
class TailHaloTest {
    private static final double LIGHTS_ON = 1.0;
    private static final double BRAKING = 2.0;

    /** Straight ahead of the camera is −z, so this one looks to the south. */
    private static final Quaternionf TO_THE_SOUTH = new Quaternionf().rotationY((float) Math.PI);

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void theJeepHasTwoHalosAndTheTruckFour() {
        // Both look to the south, so their rear is in the north and their left in the east.
        List<Vector3f> jeep = middles(behind(VehicleKind.JEEP, LIGHTS_ON, 1000.0));
        assertEquals(2, jeep.size());
        // 0.35 blocks before the lamps, toward the camera.
        assertPlace(0.79, 1.05, -2.62 - 0.35, jeep.get(0));
        assertPlace(-0.79, 1.05, -2.62 - 0.35, jeep.get(1));

        List<Vector3f> truck = middles(behind(VehicleKind.TRUCK, LIGHTS_ON, 1000.0));
        assertEquals(4, truck.size());
        double[] left = {1.50, -1.50, 0.78, -0.78};
        for (double place : left) {
            assertTrue(
                    truck.stream().anyMatch(middle -> Math.abs(middle.x - place) < 0.01),
                    "no halo at " + place);
        }
        assertEquals(1.69, truck.getFirst().y, 0.01);
        assertEquals(-10.04 - 0.35, truck.getFirst().z, 0.01);
    }

    @Test
    void theHalosHaveTheirSizeAndTheirColour() {
        List<Corner> jeep = behind(VehicleKind.JEEP, LIGHTS_ON, 20.0);
        assertEquals(0.84, jeep.get(0).place.distance(jeep.get(1).place), 0.001);
        assertEquals(0.84, jeep.get(1).place.distance(jeep.get(2).place), 0.001);
        List<Corner> truck = behind(VehicleKind.TRUCK, LIGHTS_ON, 20.0);
        assertEquals(0.72, truck.get(0).place.distance(truck.get(1).place), 0.001);
        for (Corner corner : jeep) {
            assertEquals(0xFF2010, corner.colour & 0xFFFFFF);
        }
    }

    @Test
    void theHaloIsStrongerWhileBraking() {
        for (VehicleKind kind : VehicleKind.values()) {
            // 0.28 and 0.50 as a colour channel: 71 and 127 of 255.
            assertEquals(71, alpha(behind(kind, LIGHTS_ON, 1000.0)), 1);
            assertEquals(127, alpha(behind(kind, BRAKING, 1000.0)), 1);
            assertEquals(99, alpha(behind(kind, 1.5, 1000.0)), 1);
        }
    }

    @Test
    void fromBehindItIsFullAndFromTheSideAndTheFrontNone() {
        assertEquals(1.0, TailHalo.facing(1.0), 1.0E-9);
        // At 45 degrees: (0.7071 − 0.1) ÷ 0.9.
        assertEquals(0.6746, TailHalo.facing(Math.sqrt(0.5)), 1.0E-4);
        assertEquals(0.0, TailHalo.facing(0.1), 1.0E-9);
        assertEquals(0.0, TailHalo.facing(0.0), 1.0E-9);
        assertEquals(0.0, TailHalo.facing(-1.0), 1.0E-9);

        for (VehicleKind kind : VehicleKind.values()) {
            int lamps = kind == VehicleKind.JEEP ? 2 : 4;
            assertEquals(4 * lamps, seen(kind, 0.0F, 0.0, -100.0).size());
            assertEquals(0, seen(kind, 0.0F, 0.0, 100.0).size());
            assertEquals(0, seen(kind, 0.0F, 1000.0, 0.0).size());
            // A vehicle that looks to the west has its rear in the east.
            assertEquals(4 * lamps, seen(kind, 90.0F, 100.0, 0.0).size());
            assertEquals(0, seen(kind, 90.0F, -100.0, 0.0).size());
        }
    }

    @Test
    void noHaloWithTheLightsOffAndNoBrake() {
        assertEquals(0, behind(VehicleKind.JEEP, 0.0, 20.0).size());
        assertEquals(0, behind(VehicleKind.TRUCK, 0.0, 20.0).size());
    }

    @Test
    void theHaloFacesTheCamera() {
        List<Corner> corners = behind(VehicleKind.JEEP, LIGHTS_ON, 20.0);
        Vector3f first = new Vector3f(corners.get(1).place).sub(corners.get(0).place);
        Vector3f second = new Vector3f(corners.get(2).place).sub(corners.get(1).place);
        // The corners go round to the left for the camera in the north: the game draws that face.
        assertEquals(-1.0, first.cross(second).normalize().z, 1.0E-4);
        // The upper edge of the spot is that of its picture.
        assertEquals(1.0F, corners.get(0).v);
        assertTrue(corners.get(0).place.y < corners.get(1).place.y);
        assertEquals(0.0F, corners.get(1).v);
    }

    /** The lamps go with the body: on a climb the rear is low and looks down. */
    @Test
    void theHaloGoesWithTheTiltOfTheBody() {
        TailHalo halo = new TailHalo();
        BodyMotion climbs = new BodyMotion();
        climbs.step(
                VehicleKind.JEEP,
                VehicleBonesTest.standing(),
                pose -> VehicleBonesTest.tilted(VehicleKind.JEEP, pose, 20.0, 0.0));
        halo.extract(VehicleKind.JEEP.spec(), climbs.pose(1.0F), 0.0F, LIGHTS_ON);
        // −2.62 cos − 1.05 sin to the south and −2.62 sin + 1.05 cos up. Seen from far behind at
        // the slope of the climb the halo is full.
        double far = 1000.0;
        double angle = Math.toRadians(20.0);
        halo.look(0.0, -far * Math.sin(angle), -far * Math.cos(angle), TO_THE_SOUTH);
        List<Corner> corners = draw(halo);
        assertEquals(71, alpha(corners), 1);
        double back = 2.62 + 0.35;
        assertPlace(
                0.79,
                -back * Math.sin(angle) + 1.05 * Math.cos(angle),
                -back * Math.cos(angle) - 1.05 * Math.sin(angle),
                middles(corners).getFirst());
    }

    /** With a hard edge the square of the picture would show on a dark night. */
    @Test
    void theSpotIsRoundAndFadesToNothingBeforeItsEdges() {
        assertEquals(255, spot(32, 32), 1);
        // Half of the way out: (1 − 0.516²)² of 255.
        assertEquals(137, spot(48, 32), 1);
        assertEquals(spot(48, 32), spot(32, 48));
        assertEquals(spot(48, 32), spot(15, 31));
        assertTrue(spot(62, 32) <= 2);
        for (int i = 0; i < 64; i++) {
            assertEquals(0, spot(i, 0));
            assertEquals(0, spot(i, 63));
            assertEquals(0, spot(0, i));
            assertEquals(0, spot(63, i));
            // White also where it is clear: no dark rim.
            assertEquals(0xFFFFFF, LightPicture.spotPixel(i, i) & 0xFFFFFF);
        }
        for (int column = 33; column < 64; column++) {
            int step = spot(column - 1, 32) - spot(column, 32);
            // Steep in the middle and nearly flat at the rim, where an edge would show.
            int most = column < 60 ? 13 : 6;
            assertTrue(step >= 0 && step <= most, "a step of " + step + " at " + column);
        }
    }

    private static int spot(int column, int row) {
        return LightPicture.spotPixel(column, row) >>> 24;
    }

    private static List<Corner> behind(VehicleKind kind, double red, double way) {
        TailHalo halo = extracted(kind, 0.0F, red);
        halo.look(0.0, 1.3, -way, TO_THE_SOUTH);
        return draw(halo);
    }

    private static List<Corner> seen(VehicleKind kind, float yaw, double x, double z) {
        TailHalo halo = extracted(kind, yaw, LIGHTS_ON);
        halo.look(x, 1.3, z, TO_THE_SOUTH);
        return draw(halo);
    }

    private static TailHalo extracted(VehicleKind kind, float yaw, double red) {
        BodyMotion motion = new BodyMotion();
        motion.step(
                kind,
                VehicleBonesTest.standing(),
                pose -> VehicleBonesTest.tilted(kind, pose, 0.0, 0.0));
        TailHalo halo = new TailHalo();
        halo.extract(kind.spec(), motion.pose(1.0F), yaw, red);
        return halo;
    }

    private static List<Corner> draw(TailHalo halo) {
        Corners corners = new Corners();
        halo.draw(new PoseStack().last(), corners);
        return corners.all;
    }

    private static int alpha(List<Corner> corners) {
        return corners.getFirst().colour >>> 24;
    }

    private static List<Vector3f> middles(List<Corner> corners) {
        List<Vector3f> middles = new ArrayList<>();
        for (int i = 0; i < corners.size(); i += 4) {
            middles.add(new Vector3f(corners.get(i).place).add(corners.get(i + 2).place).mul(0.5F));
        }
        return middles;
    }

    private static void assertPlace(double x, double y, double z, Vector3f place) {
        assertEquals(x, place.x, 0.02);
        assertEquals(y, place.y, 0.02);
        assertEquals(z, place.z, 0.02);
    }

    /** One corner of a halo, from the drawn place of the vehicle. */
    private static final class Corner {
        private final Vector3f place;
        private int colour;
        private float v;

        private Corner(Vector3f place) {
            this.place = place;
        }
    }

    /** Takes the corners that the game would get. */
    private static final class Corners implements VertexConsumer {
        private final List<Corner> all = new ArrayList<>();

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            all.add(new Corner(new Vector3f(x, y, z)));
            return this;
        }

        @Override
        public VertexConsumer setColor(int color) {
            all.getLast().colour = color;
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            all.getLast().v = v;
            return this;
        }

        @Override
        public VertexConsumer setColor(int r, int g, int b, int a) {
            throw new AssertionError("One number is enough");
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            return this;
        }

        @Override
        public VertexConsumer setLineWidth(float width) {
            throw new AssertionError("No lines");
        }
    }
}
