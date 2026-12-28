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
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.feature.CustomFeatureRenderer;
import net.minecraft.client.renderer.feature.TextFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.HumanoidArm;
import org.joml.Intersectionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The speed of the driver: the number in the disc, and the instruments on the dashboard. */
class SpeedDisplayTest {
    private static final double CLOSE = 0.001;
    private static final int LIGHT = 0x00F0_00A0;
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
    }

    // ---- The instruments inside ----

    /**
     * The needle as the driver sees it. The dial of the Jeep leans back by 12.5 degrees and that of
     * the truck by 15.
     */
    @Test
    void theInsideNeedleGoesFromNinetyLeftToNinetyRightAtTopSpeed() throws IOException {
        // From the middle of the painted dial to that of the gauge, and the length of the needle.
        assertNeedle("jeep_roll_bar", 1, 28.0, -0.0085, 0.0219, 0.0376);
        assertNeedle("jeep_open", 3, 28.0, -0.0085, 0.0219, 0.0376);
        assertNeedle("jeep_soft_top", 2, 28.0, 0.0011, -0.0011, 0.0304);
        assertNeedle("truck_fmtv", 1, 20.0, -0.0541, 0.0569, 0.024);
    }

    private static void assertNeedle(
            String file, int variation, double top, double right, double up, double length)
            throws IOException {
        VehicleKind kind = file.startsWith("truck") ? VehicleKind.TRUCK : VehicleKind.JEEP;
        Drawing drawing = new Drawing(kind, file);
        // To the vehicle's own axes: x to the left of it, y up, z ahead.
        double lean = Math.toRadians(kind == VehicleKind.JEEP ? 12.5 : 15.0);
        Vector3f toDriver = new Vector3f(0.0F, (float) Math.sin(lean), (float) -Math.cos(lean));
        Vector3f upDial = new Vector3f(0.0F, (float) Math.cos(lean), (float) Math.sin(lean));

        for (double share : new double[] {0.0, 0.25, 0.5, 1.0, 1.25, -0.5}) {
            EntityRenderState frame = frame(variation, share * top, top, 0.0F);
            List<Vector3f> needle = instruments(drawing, frame).needles().subList(0, 4);
            drawing.draw(frame);
            Vector3f dial = drawing.place("speed_dial", 0, 0, 0);
            Vector3f root = middle(needle.get(1), needle.get(2)).sub(dial);
            Vector3f tip = middle(needle.get(0), needle.get(3)).sub(dial);
            String where = file + " at " + share;

            assertEquals(right, -root.x, CLOSE, where);
            assertEquals(up, root.dot(upDial), CLOSE, where);
            double degrees = -90.0 + 180.0 * Math.min(1.0, Math.abs(share));
            double sine = Math.sin(Math.toRadians(degrees));
            double cosine = Math.cos(Math.toRadians(degrees));
            assertEquals(right + length * sine, -tip.x, CLOSE, where);
            assertEquals(up + 0.965 * length * cosine, tip.dot(upDial), CLOSE, where);

            // It lies a little in front of the dial, with its front to the driver: seen from him,
            // its corners go round against the clock.
            assertEquals(0.006, root.dot(toDriver), 5.0E-4, where);
            assertTrue(front(needle).dot(toDriver) > 0.0F, where);
        }
    }

    /** Returns the way to which the front of a face looks. */
    private static Vector3f front(List<Vector3f> corners) {
        Vector3f across = corners.get(1).sub(corners.get(0), new Vector3f());
        return across.cross(corners.get(2).sub(corners.get(1), new Vector3f()));
    }

    /**
     * Looks from the eye of the truck's driver, past the column and the rim of his steering wheel,
     * at places along the speed needle and all over the number of the speed.
     */
    @Test
    void theTruckDriverReadsHisSpeedAtFullLock() throws IOException {
        Drawing truck = new Drawing(VehicleKind.TRUCK, "truck_fmtv");
        for (float lock : new float[] {-1.0F, 0.0F, 1.0F}) {
            for (double speed : new double[] {0.0, 10.0, 20.0}) {
                EntityRenderState frame = frame(1, speed, 20.0, lock);
                Instruments drawn = instruments(truck, frame);
                truck.draw(frame);
                List<Vector3f> wheel =
                        WiperAndDoorBonesTest.corners(
                                truck, List.of("steering_column", "steering_wheel"));
                String where = "lock " + lock + ", speed " + speed;
                // At full lock and top speed the rim touches the tip.
                assertTrue(inSight(drawn.needles().subList(0, 4), wheel) > 0.9, where);
                Written number = drawn.texts().getFirst();
                assertEquals(Integer.toString((int) speed), number.text());
                assertEquals(1.0, inSight(number.corners(), wheel), where);
            }
        }
    }

    /** The letter and the lamps lie on the steering column, which hides the dash behind it. */
    @Test
    void theTruckDriverSeesTheLetterOnTheSteeringColumn() throws IOException {
        Drawing truck = new Drawing(VehicleKind.TRUCK, "truck_fmtv");
        EntityRenderState frame = frame(1, 10.0, 20.0, 0.0F);
        Instruments drawn = instruments(truck, frame);
        truck.draw(frame);
        List<Vector3f> wheel =
                WiperAndDoorBonesTest.corners(truck, List.of("steering_column", "steering_wheel"));
        Written letter = drawn.texts().getLast();
        assertEquals("D", letter.text());
        assertEquals(1.0, inSight(letter.corners(), wheel));
        for (List<Vector3f> lamp : drawn.quads(0xFFC5F8F3)) {
            assertEquals(1.0, inSight(lamp, wheel));
        }
        assertEquals(1.0, front(letter.corners()).normalize().y, CLOSE, "it looks up");
    }

    /** Returns the share of 12 x 12 places on a face that the driver of a truck sees. */
    private static double inSight(List<Vector3f> corners, List<Vector3f> faces) {
        // The camera of VehicleView in wheel mode.
        Vector3f eye = new Vector3f(0.69F, 3.39F, -0.5F);
        int inSight = 0;
        for (int i = 0; i < 144; i++) {
            float down = (i / 12 + 0.5F) / 12.0F;
            float aside = (i % 12 + 0.5F) / 12.0F;
            Vector3f left = corners.get(0).lerp(corners.get(1), down, new Vector3f());
            Vector3f right = corners.get(3).lerp(corners.get(2), down, new Vector3f());
            Vector3f place = left.lerp(right, aside);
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
        return inSight / 144.0;
    }

    private static boolean meets(Vector3f from, Vector3f to, Vector3f a, Vector3f b, Vector3f c) {
        return Intersectionf.testLineSegmentTriangle(from, to, a, b, c, 1.0E-6F);
    }

    private static Vector3f middle(Vector3f a, Vector3f b) {
        return a.add(b, new Vector3f()).mul(0.5F);
    }

    /** What the page {@code vehicle-hud} shows: number, unit, letter and the two ends. */
    @Test
    void theJeepWithNoRoofHasTheTextsOfThePage() throws IOException {
        Drawing jeep = new Drawing(VehicleKind.JEEP, "jeep_roll_bar");
        List<Written> texts = instruments(jeep, frame(1, 14.0, 28.0, 0.0F)).texts();
        assertEquals(
                List.of("14", "b/s", "D", "0", "28"), texts.stream().map(Written::text).toList());
    }

    /** A resource pack can have wider signs: "b/s" is then 23 pixels wide and not 17. */
    @Test
    void aTextKeepsItsMiddleInAWiderFont() throws IOException {
        Drawing jeep = new Drawing(VehicleKind.JEEP, "jeep_roll_bar");
        EntityRenderState frame = frame(1, 14.0, 28.0, 0.0F);
        Vector3f usual = instruments(jeep, frame, 6).texts().get(1).corners().getFirst();
        Vector3f wide = instruments(jeep, frame, 8).texts().get(1).corners().getFirst();
        assertEquals(3 * 0.0437 / 18, usual.distance(wide), 1.0E-4);
        assertTrue(wide.x > usual.x, "it begins farther to the left");
    }

    @Test
    void nobodyButTheDriverHasANeedle() throws IOException {
        assertTrue(SpeedNeedleLayer.seenByDriver(0, CameraType.FIRST_PERSON, true));
        assertFalse(SpeedNeedleLayer.seenByDriver(1, CameraType.FIRST_PERSON, true));
        assertFalse(SpeedNeedleLayer.seenByDriver(-1, CameraType.FIRST_PERSON, true));
        assertFalse(SpeedNeedleLayer.seenByDriver(0, CameraType.THIRD_PERSON_BACK, true));
        assertFalse(SpeedNeedleLayer.seenByDriver(0, CameraType.THIRD_PERSON_FRONT, true));
        assertFalse(SpeedNeedleLayer.seenByDriver(0, CameraType.FIRST_PERSON, false));

        Instruments none =
                instruments(
                        new Drawing(VehicleKind.JEEP, "jeep_open"),
                        VehicleBonesTest.frame(0b11_1111));
        assertEquals(List.of(), none.places());
        assertEquals(List.of(), none.texts());
    }

    private static EntityRenderState frame(int variation, double speed, double top, float lock) {
        Dashboard.Car car = new Dashboard.Car();
        car.speed = speed;
        car.topSpeed = top;
        car.lights = true;
        EntityRenderState frame = VehicleBonesTest.frame(0b11_1111_1111);
        frame.addGeckolibData(VehicleRenderKeys.VARIATION, variation);
        frame.addGeckolibData(VehicleRenderKeys.LOCK, lock);
        frame.addGeckolibData(VehicleRenderKeys.DASHBOARD, Dashboard.of(car, new Dashboard()));
        return frame;
    }

    /** Draws the layer in the order of GeckoLib and returns what it draws. */
    private static Instruments instruments(Drawing drawing, EntityRenderState frame) {
        return instruments(drawing, frame, 6);
    }

    private static Instruments instruments(Drawing drawing, EntityRenderState frame, int advance) {
        frame.addGeckolibData(DataTickets.PACKED_LIGHT, LIGHT);
        SpeedNeedleLayer layer =
                new SpeedNeedleLayer(drawing.renderer, drawing.kind, font(advance));
        var pass = drawing.pass(frame);
        layer.addPerBoneRender(pass, pass::addPerBoneRender);
        pass.captureModelRenderPose();
        SubmitNodeStorage tasks = new SubmitNodeStorage();
        drawing.renderer.submitPerBoneRenderTasks(pass, tasks);

        Instruments drawn = new Instruments();
        tasks.drainPhases(phase ->
                phase.sortInto((submit, _) -> {
                    if (submit instanceof TextFeatureRenderer.Submit text) {
                        drawn.texts.add(Written.of(text));
                        return;
                    }
                    var draw = (CustomFeatureRenderer.Submit) submit;
                    assertEquals(RenderTypes.textBackground(), draw.renderType());
                    draw.customGeometryRenderer().render(draw.pose(), drawn);
                }));
        return drawn;
    }

    /** Returns a font that knows no picture; each sign takes the same room, a bold one 1 more. */
    private static Font font(int advance) {
        return new Font(null) {
            @Override
            public int width(FormattedCharSequence text) {
                int[] width = {0};
                text.accept((_, style, _) -> {
                    width[0] += style.isBold() ? advance + 1 : advance;
                    return true;
                });
                return width[0];
            }
        };
    }

    /** One text of the font of the game, with the corners of its signs. */
    private record Written(String text, List<Vector3f> corners) {
        static Written of(TextFeatureRenderer.Submit text) {
            assertEquals(LIGHT, text.lightCoords());
            StringBuilder signs = new StringBuilder();
            int[] width = {-1};
            text.string()
                    .accept((_, style, sign) -> {
                        signs.appendCodePoint(sign);
                        width[0] += style.isBold() ? 7 : 6;
                        return true;
                    });
            List<Vector3f> corners = new ArrayList<>();
            for (int[] corner : new int[][] {{0, 0}, {0, 7}, {width[0], 7}, {width[0], 0}}) {
                corners.add(
                        text.pose().transformPosition(corner[0], corner[1], 0.0F, new Vector3f()));
            }
            return new Written(signs.toString(), List.copyOf(corners));
        }
    }

    /** Notes the corners with their colours, and checks that each has the light of the vehicle. */
    private static final class Instruments implements VertexConsumer {
        private final List<Vector3f> places = new ArrayList<>();
        private final List<Integer> colours = new ArrayList<>();
        private final List<Written> texts = new ArrayList<>();

        List<Vector3f> places() {
            return places;
        }

        List<Written> texts() {
            return texts;
        }

        /** Returns the corners of the needles, four for each. */
        List<Vector3f> needles() {
            List<Vector3f> corners = new ArrayList<>();
            quads(0xFFFF6B51).forEach(corners::addAll);
            quads(0xFFFF8060).forEach(corners::addAll);
            return corners;
        }

        /** Returns every face of one colour. */
        List<List<Vector3f>> quads(int colour) {
            List<List<Vector3f>> quads = new ArrayList<>();
            for (int i = 0; i < places.size(); i += 4) {
                if (colours.get(i) == colour) {
                    quads.add(places.subList(i, i + 4));
                }
            }
            return quads;
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            places.add(new Vector3f(x, y, z));
            return this;
        }

        @Override
        public VertexConsumer setColor(int argb) {
            colours.add(argb);
            return this;
        }

        @Override
        public VertexConsumer setLight(int light) {
            assertEquals(LIGHT, light);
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
