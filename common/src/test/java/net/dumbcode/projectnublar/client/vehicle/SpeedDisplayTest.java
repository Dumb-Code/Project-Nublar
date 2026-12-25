package net.dumbcode.projectnublar.client.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.geckolib.constant.DataTickets;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.client.vehicle.VehicleBonesTest.Drawing;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.minecraft.client.CameraType;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.feature.CustomFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.entity.HumanoidArm;
import org.joml.Intersectionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The speed of the driver: the number in the disc, and the needle on the dashboard. */
class SpeedDisplayTest {
    private static final double CLOSE = 0.002;
    private static final int RIM = 0xFFB7BDC2;
    private static final int INSIDE = 0xD913161B;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void theNumberIsTheSpeedInWholeBlocksPerSecond() {
        assertEquals(0, VehicleHud.wholeSpeed(0.0));
        assertEquals(0, VehicleHud.wholeSpeed(0.49));
        assertEquals(1, VehicleHud.wholeSpeed(0.51));
        assertEquals(27, VehicleHud.wholeSpeed(27.4));
        assertEquals(28, VehicleHud.wholeSpeed(27.6));
        assertEquals(35, VehicleHud.wholeSpeed(35.0));
        assertEquals(9, VehicleHud.wholeSpeed(-9.33), "in reverse");
    }

    @Test
    void noDiscForAPassengerOrWithTheSettingOff() {
        assertTrue(VehicleHud.showsSpeed(0, true));
        assertFalse(VehicleHud.showsSpeed(1, true));
        assertFalse(VehicleHud.showsSpeed(2, true));
        assertFalse(VehicleHud.showsSpeed(3, true));
        assertFalse(VehicleHud.showsSpeed(-1, true), "his seat is not known yet");
        assertFalse(VehicleHud.showsSpeed(0, false));
    }

    // ---- The disc ----

    /** Row by row: how far the disc reaches from its middle, and how far its dark inside does. */
    @Test
    void theDiscHasARadiusOfTwentyPixelsAndAClosedRim() {
        int[] outer = {
            20, 20, 20, 20, 20, 20, 20, 19, 19, 18, 18, 17, 17, 16, 15, 14, 13, 11, 10, 8, 4
        };
        int[] inner = {
            19, 19, 19, 19, 19, 19, 19, 18, 18, 17, 17, 16, 16, 15, 14, 13, 11, 10, 8, 4, -1
        };
        int[][] pixels = new int[43][43];
        for (VehicleHud.Strip strip : VehicleHud.disc()) {
            for (int y = strip.top(); y < strip.bottom(); y++) {
                for (int x = strip.left(); x < strip.right(); x++) {
                    assertEquals(0, pixels[y + 21][x + 21], "drawn twice: " + x + ", " + y);
                    pixels[y + 21][x + 21] = strip.colour();
                }
            }
        }
        for (int y = -21; y <= 21; y++) {
            for (int x = -21; x <= 21; x++) {
                int row = Math.abs(y);
                int column = Math.abs(x);
                int wanted = row > 20 || column > outer[row] ? 0 : RIM;
                if (row <= 20 && column <= inner[row]) {
                    wanted = INSIDE;
                }
                assertEquals(wanted, pixels[y + 21][x + 21], x + ", " + y);
            }
        }
    }

    /** The slot for the other hand of a left-handed player ends 120 pixels right of the middle. */
    @Test
    void theDiscLeavesTheHotbarFreeAlsoInANarrowWindow() {
        assertEquals(0, VehicleHud.lift(320, HumanoidArm.RIGHT));
        assertEquals(0, VehicleHud.lift(427, HumanoidArm.RIGHT));
        assertEquals(0, VehicleHud.lift(427, HumanoidArm.LEFT));
        assertEquals(19, VehicleHud.lift(320, HumanoidArm.LEFT));
        assertEquals(19, VehicleHud.lift(330, HumanoidArm.LEFT), "it would meet by one pixel");
        assertEquals(0, VehicleHud.lift(331, HumanoidArm.LEFT));

        // From the lower edge: the hotbar takes 23 pixels, and the disc begins above 26 − 21 + 19.
        assertEquals(26, VehicleHud.DISC_INSET);
        assertEquals(20, VehicleHud.DISC_RADIUS);
        // The disc ends at 26 + 21 = 47, and the last of the five lines at 99 − 4 × 10 − 9 = 50.
        assertEquals(99, VehicleHud.LIST_HEIGHT);
        assertEquals(10, KeyList.LINE_STEP);
    }

    // ---- The needle ----

    @Test
    void theNeedleRestsAtMinusOneHundredTwentyDegreesAndIsAtZeroAtFiveEighthsOfTopSpeed() {
        assertEquals(-120.0, SpeedNeedleLayer.needleDegrees(0.0, 28.0), 1.0E-9);
        assertEquals(0.0, SpeedNeedleLayer.needleDegrees(17.5, 28.0), 1.0E-9);
        assertEquals(72.0, SpeedNeedleLayer.needleDegrees(28.0, 28.0), 1.0E-9, "top speed");
        assertEquals(120.0, SpeedNeedleLayer.needleDegrees(35.0, 28.0), 1.0E-9);
        assertEquals(120.0, SpeedNeedleLayer.needleDegrees(44.0, 28.0), 1.0E-9, "never further");
        assertEquals(0.0, SpeedNeedleLayer.needleDegrees(-12.5, 20.0), 1.0E-9, "in reverse");
    }

    /**
     * The end of the needle as the driver sees it: to his right, and up along the dial. The dial of
     * the Jeep leans back by 12.5 degrees and that of the truck by 15.
     */
    @Test
    void theNeedleGoesFromTheLowerLeftOverTheTopToTheRight() throws IOException {
        // Half of the dial of 0.175 block: 0.0875 × sin 120, 0.0875 × cos 120.
        assertTip(VehicleKind.JEEP, "jeep_roll_bar", 1, 0.0F, -0.0758, -0.0438);
        assertTip(VehicleKind.JEEP, "jeep_roll_bar", 1, 17.5F, 0.0, 0.0875);
        assertTip(VehicleKind.JEEP, "jeep_roll_bar", 1, 35.0F, 0.0758, -0.0438);
        assertTip(VehicleKind.JEEP, "jeep_open", 3, 17.5F, 0.0, 0.0875);
        assertTip(VehicleKind.JEEP, "jeep_soft_top", 2, 17.5F, 0.0, 0.0655);
        assertTip(VehicleKind.TRUCK, "truck_fmtv", 1, 0.0F, -0.0812, -0.0469);
        assertTip(VehicleKind.TRUCK, "truck_fmtv", 1, 12.5F, 0.0, 0.0938);
    }

    private static void assertTip(
            VehicleKind kind, String file, int variation, float speed, double right, double up)
            throws IOException {
        Drawing drawing = new Drawing(kind, file);
        List<Vector3f> needles = needle(drawing, frame(variation, speed));
        assertEquals(kind == VehicleKind.JEEP ? 4 : 8, needles.size(), "the truck has two dials");

        // To the vehicle's own axes: x to the left of it, y up, z ahead.
        double lean = Math.toRadians(kind == VehicleKind.JEEP ? 12.5 : 15.0);
        Vector3f toDriver = new Vector3f(0.0F, (float) Math.sin(lean), (float) -Math.cos(lean));
        Vector3f upDial = new Vector3f(0.0F, (float) Math.cos(lean), (float) Math.sin(lean));
        drawing.draw(frame(variation, speed));
        for (int i = 0; i < needles.size() / 4; i++) {
            // The second dial of the truck is 7 pixels of the file to the right of the first.
            Vector3f dial = drawing.place("speed_dial", i * 0.4375, 0, 0);
            assertNeedle(needles.subList(4 * i, 4 * i + 4), dial, toDriver, upDial, right, up);
        }
    }

    private static void assertNeedle(
            List<Vector3f> corners,
            Vector3f dial,
            Vector3f toDriver,
            Vector3f upDial,
            double right,
            double up) {
        Vector3f root = middle(corners.get(0), corners.get(1)).sub(dial);
        Vector3f tip = middle(corners.get(2), corners.get(3)).sub(dial);

        assertEquals(0.0, root.x, CLOSE, "it starts in the middle of the dial");
        assertEquals(0.0, root.dot(upDial), CLOSE);
        assertEquals(right, -tip.x, CLOSE, "right");
        assertEquals(up, tip.dot(upDial), CLOSE, "up");
        assertEquals(0.02, corners.get(0).distance(corners.get(1)), 1.0E-4, "width");

        // Every corner lies the same small way in front of the dial, and the front face looks to
        // the driver: seen from him, its corners go round against the clock.
        for (Vector3f corner : corners) {
            assertEquals(0.005, corner.sub(dial, new Vector3f()).dot(toDriver), 1.0E-4);
        }
        Vector3f across = corners.get(1).sub(corners.get(0), new Vector3f());
        Vector3f along = corners.get(2).sub(corners.get(1), new Vector3f());
        assertTrue(across.cross(along).dot(toDriver) > 0.0F, "its front face");
    }

    /**
     * Looks from the eye of the truck's driver at twelve places along each needle, past the column
     * and the rim of his steering wheel. The rim hides the left needle at rest and at cruising
     * speed, and the right one in between.
     */
    @Test
    void theTruckDriverSeesPartOfANeedlePastTheRimAtEverySpeed() throws IOException {
        Drawing truck = new Drawing(VehicleKind.TRUCK, "truck_fmtv");
        // The camera of VehicleView in wheel mode.
        Vector3f eye = new Vector3f(0.69F, 3.39F, -0.5F);
        for (float speed : new float[] {0.0F, 5.0F, 10.0F, 15.0F, 20.0F}) {
            EntityRenderState frame = frame(1, speed);
            List<Vector3f> needles = needle(truck, frame);
            truck.draw(frame);
            List<Vector3f> wheel =
                    WiperAndDoorBonesTest.corners(
                            truck, List.of("steering_column", "steering_wheel"));
            int left = placesInSight(eye, needles.subList(0, 4), wheel);
            int right = placesInSight(eye, needles.subList(4, 8), wheel);
            assertTrue(Math.max(left, right) >= 4, speed + ": " + left + " and " + right);
        }
    }

    private static int placesInSight(Vector3f eye, List<Vector3f> needle, List<Vector3f> faces) {
        Vector3f root = middle(needle.get(0), needle.get(1));
        Vector3f tip = middle(needle.get(2), needle.get(3));
        int inSight = 0;
        for (int i = 0; i < 12; i++) {
            Vector3f place = root.lerp(tip, (i + 0.5F) / 12.0F, new Vector3f());
            boolean hidden = false;
            for (int face = 0; face < faces.size(); face += 4) {
                Vector3f a = faces.get(face);
                Vector3f c = faces.get(face + 2);
                hidden |=
                        meets(eye, place, a, faces.get(face + 1), c)
                                || meets(eye, place, a, c, faces.get(face + 3));
            }
            inSight += hidden ? 0 : 1;
        }
        return inSight;
    }

    private static boolean meets(Vector3f from, Vector3f to, Vector3f a, Vector3f b, Vector3f c) {
        return Intersectionf.testLineSegmentTriangle(from, to, a, b, c, 1.0E-6F);
    }

    private static Vector3f middle(Vector3f a, Vector3f b) {
        return a.add(b, new Vector3f()).mul(0.5F);
    }

    @Test
    void nobodyButTheDriverHasANeedle() throws IOException {
        assertTrue(SpeedNeedleLayer.seenByDriver(0, CameraType.FIRST_PERSON, true));
        assertFalse(SpeedNeedleLayer.seenByDriver(1, CameraType.FIRST_PERSON, true));
        assertFalse(SpeedNeedleLayer.seenByDriver(-1, CameraType.FIRST_PERSON, true));
        assertFalse(SpeedNeedleLayer.seenByDriver(0, CameraType.THIRD_PERSON_BACK, true));
        assertFalse(SpeedNeedleLayer.seenByDriver(0, CameraType.THIRD_PERSON_FRONT, true));
        assertFalse(SpeedNeedleLayer.seenByDriver(0, CameraType.FIRST_PERSON, false));

        EntityRenderState frame = VehicleBonesTest.frame(0b11_1111);
        assertEquals(List.of(), needle(new Drawing(VehicleKind.JEEP, "jeep_open"), frame));
    }

    private static EntityRenderState frame(int variation, float speed) {
        EntityRenderState frame = VehicleBonesTest.frame(0b11_1111_1111);
        frame.addGeckolibData(VehicleRenderKeys.VARIATION, variation);
        frame.addGeckolibData(VehicleRenderKeys.SPEED, speed);
        return frame;
    }

    /** Draws the layer in the order of GeckoLib and returns the corners of what it draws. */
    private static List<Vector3f> needle(Drawing drawing, EntityRenderState frame) {
        frame.addGeckolibData(DataTickets.PACKED_LIGHT, 0x00F0_00A0);
        SpeedNeedleLayer layer = new SpeedNeedleLayer(drawing.renderer, drawing.kind);
        var pass = drawing.pass(frame);
        layer.addPerBoneRender(pass, pass::addPerBoneRender);
        pass.captureModelRenderPose();
        SubmitNodeStorage tasks = new SubmitNodeStorage();
        drawing.renderer.submitPerBoneRenderTasks(pass, tasks);

        Corners corners = new Corners();
        tasks.drainPhases(phase ->
                phase.sortInto((submit, _) -> {
                    var draw = (CustomFeatureRenderer.Submit) submit;
                    assertEquals(RenderTypes.textBackground(), draw.renderType());
                    draw.customGeometryRenderer().render(draw.pose(), corners);
                }));
        return corners.places;
    }

    /** Notes the corners, and checks that each has the colour and the light of the vehicle. */
    private static final class Corners implements VertexConsumer {
        private final List<Vector3f> places = new ArrayList<>();

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            places.add(new Vector3f(x, y, z));
            return this;
        }

        @Override
        public VertexConsumer setColor(int argb) {
            assertEquals(0xFFC8281E, argb);
            return this;
        }

        @Override
        public VertexConsumer setLight(int light) {
            assertEquals(0x00F0_00A0, light);
            return this;
        }

        @Override
        public VertexConsumer setColor(int r, int g, int b, int a) {
            throw new AssertionError("one colour as a whole");
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            throw new AssertionError("no texture");
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            throw new AssertionError("no overlay");
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            throw new AssertionError("the light as a whole");
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            throw new AssertionError("no normal");
        }

        @Override
        public VertexConsumer setLineWidth(float width) {
            throw new AssertionError("no line");
        }
    }
}
