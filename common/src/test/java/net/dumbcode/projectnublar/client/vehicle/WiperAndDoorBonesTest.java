package net.dumbcode.projectnublar.client.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.geckolib.cache.model.GeoBone;
import com.geckolib.cache.model.cuboid.CuboidGeoBone;
import com.mojang.blaze3d.vertex.PoseStack;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.client.vehicle.VehicleBonesTest.Drawing;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSeats;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.dumbcode.projectnublar.entity.vehicle.rule.WiperStroke;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.level.biome.Biome;
import org.joml.Vector2f;
import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The wipers and the doors of the exported models, drawn by GeckoLib's own bone code. A place is in
 * blocks of the game: x to the left of the vehicle's place, y up, z ahead of it.
 */
class WiperAndDoorBonesTest {
    private static final double CLOSE = 0.005;

    private static final List<String> JEEPS =
            List.of("jeep_roll_bar", "jeep_soft_top", "jeep_open");

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    // ---- The wipers ----

    /** The end of a blade lies 0.4 block of the file to the right of its pivot, at rest. */
    @Test
    void theJeepWipersTurnTheSameWay() throws IOException {
        for (String file : JEEPS) {
            Drawing jeep = new Drawing(VehicleKind.JEEP, file);
            draw(jeep, frame(0.0F, 0.0F, 0.0F));
            assertPlace(0.096, 2.020, 0.445, jeepTip(jeep, "wiper_left"));
            assertPlace(-0.779, 2.020, 0.445, jeepTip(jeep, "wiper_right"));

            // On the way out and on the way back it goes over the same places.
            for (float stroke : new float[] {0.25F, 0.75F}) {
                draw(jeep, frame(stroke, 0.0F, 0.0F));
                assertPlace(0.389, 2.380, 0.262, jeepTip(jeep, "wiper_left"));
                assertPlace(-0.486, 2.380, 0.262, jeepTip(jeep, "wiper_right"));
            }

            // At the far end both have gone over the top to the driver's left, by 104 degrees.
            draw(jeep, frame(0.5F, 0.0F, 0.0F));
            assertPlace(0.888, 2.395, 0.254, jeepTip(jeep, "wiper_left"));
            assertPlace(0.013, 2.395, 0.254, jeepTip(jeep, "wiper_right"));
        }
    }

    private static Vector3f jeepTip(Drawing jeep, String wiper) {
        return jeep.place(wiper, 0.40008, 0.06144, 0.03481);
    }

    @Test
    void theTruckArmsSwingOutwardBySixtyFourDegreesAndTheBladesTipOnTheirJoints()
            throws IOException {
        Drawing truck = new Drawing(VehicleKind.TRUCK, "truck_fmtv");
        for (int side = -1; side <= 1; side += 2) {
            draw(truck, frame(0.0F, 0.0F, 0.0F));
            assertPlace(-0.272 * side, 3.238, 1.132, joint(truck, side));
            assertPlace(-0.208 * side, 2.893, 1.257, lowEnd(truck, side));
            Vector3f armAtRest = arm(truck, side);
            Vector3f bladeAtRest = blade(truck, side);

            draw(truck, frame(0.25F, 0.0F, 0.0F));
            assertPlace(-0.609 * side, 3.063, 1.197, joint(truck, side));
            assertPlace(-0.915 * side, 2.863, 1.268, lowEnd(truck, side));
            assertEquals(32.0, degreesBetween(armAtRest, arm(truck, side)), 0.1);
            // The blade turns with its arm, and by 33.1 degrees more on the joint.
            assertEquals(65.1, degreesBetween(bladeAtRest, blade(truck, side)), 0.1);

            draw(truck, frame(0.5F, 0.0F, 0.0F));
            assertPlace(-0.994 * side, 3.082, 1.190, joint(truck, side));
            assertPlace(-1.295 * side, 2.876, 1.263, lowEnd(truck, side));
            assertEquals(64.0, degreesBetween(armAtRest, arm(truck, side)), 0.1);
            assertEquals(64.0, degreesBetween(bladeAtRest, blade(truck, side)), 0.1);
        }
    }

    /** Returns the lower end of an arm, after a check that the blade still hangs on it. */
    private static Vector3f joint(Drawing truck, int side) {
        Vector3f onArm = truck.place(arm(side), -0.49387 * side, -0.46259, -0.17296);
        Vector3f onBlade = truck.place(bladeOf(side), 0, 0, 0);
        assertEquals(0.0, onArm.distance(onBlade), 1.0E-4, "the blade is off its joint");
        return onArm;
    }

    private static Vector3f lowEnd(Drawing truck, int side) {
        return truck.place(bladeOf(side), -0.06428 * side, -0.34515, -0.12504);
    }

    private static Vector3f arm(Drawing truck, int side) {
        return joint(truck, side).sub(truck.place(arm(side), 0, 0, 0));
    }

    private static Vector3f blade(Drawing truck, int side) {
        return lowEnd(truck, side).sub(joint(truck, side));
    }

    /** The side is −1 for the left one and 1 for the right one. */
    private static String arm(int side) {
        return side < 0 ? "wiper_left" : "wiper_right";
    }

    private static String bladeOf(int side) {
        return side < 0 ? "wiper_blade_left" : "wiper_blade_right";
    }

    private static double degreesBetween(Vector3f a, Vector3f b) {
        return Math.toDegrees(a.angle(b));
    }

    /**
     * A windscreen that leans back, in blocks from the vehicle's place. A wiper stays inside it.
     *
     * @param lean how far it leans back, in degrees
     * @param frame how far its frame stands out: a wiper that is nearer cuts through it
     * @param limit a wiper that is further out floats in the air
     * @param halfWidth half of the width of the glass
     * @param low the lowest place of a wiper, along the glass
     * @param high the highest one
     */
    private record Pane(
            double lean, double frame, double limit, double halfWidth, double low, double high) {
        /** The blades turn on the lower bar of the frame and never reach the upper one. */
        private static final Pane JEEP = new Pane(27.0, 1.303, 1.320, 0.963, 1.368, 2.243);

        /** The arms hang from the upper bar, and the blades never reach the lower one. */
        private static final Pane TRUCK = new Pane(20.5, 2.187, 2.200, 1.438, 2.180, 3.264);
    }

    /** Every corner of every wiper, all over the stroke. */
    @Test
    void theWipersStayOnTheGlassAllTheTime() throws IOException {
        for (String file : JEEPS) {
            Drawing jeep = new Drawing(VehicleKind.JEEP, file);
            assertOnGlass(jeep, List.of("wiper_left", "wiper_right"), Pane.JEEP);
        }
        Drawing truck = new Drawing(VehicleKind.TRUCK, "truck_fmtv");
        List<String> left = List.of("wiper_left", "wiper_blade_left");
        List<String> right = List.of("wiper_right", "wiper_blade_right");
        assertOnGlass(truck, left, Pane.TRUCK);
        assertOnGlass(truck, right, Pane.TRUCK);

        // The post in the middle of the truck's windscreen is an eighth of a block wide.
        for (int step = 0; step <= 40; step++) {
            draw(truck, frame(step / 40.0F, 0.0F, 0.0F));
            for (Vector3f corner : corners(truck, left)) {
                assertTrue(corner.x > 0.0625F, "the left wiper crosses the post");
            }
            for (Vector3f corner : corners(truck, right)) {
                assertTrue(corner.x < -0.0625F, "the right wiper crosses the post");
            }
        }
    }

    private static void assertOnGlass(Drawing drawing, List<String> wipers, Pane pane) {
        double sin = Math.sin(Math.toRadians(pane.lean));
        double cos = Math.cos(Math.toRadians(pane.lean));
        for (int step = 0; step <= 40; step++) {
            draw(drawing, frame(step / 40.0F, 0.0F, 0.0F));
            for (Vector3f corner : corners(drawing, wipers)) {
                double out = corner.y * sin + corner.z * cos;
                double along = corner.y * cos - corner.z * sin;
                String where = drawing.kind + " at " + step + ": " + corner;
                assertBetween(pane.frame, pane.limit, out, "away from the glass, " + where);
                assertBetween(-pane.halfWidth, pane.halfWidth, corner.x, "beside it, " + where);
                assertBetween(pane.low, pane.high, along, "along the glass, " + where);
            }
        }
    }

    private static void assertBetween(double low, double high, double value, String what) {
        assertTrue(value > low && value < high, () -> what + ", " + value);
    }

    /** Returns the drawn corners of every cube of some bones, four after another for each face. */
    static List<Vector3f> corners(Drawing drawing, List<String> bones) {
        List<Vector3f> corners = new ArrayList<>();
        PoseStack turned = new PoseStack();
        for (String name : bones) {
            GeoBone bone = drawing.exported(name);
            for (var cube : ((CuboidGeoBone) bone).cubes) {
                turned.pushPose();
                cube.translateToPivotPoint(turned);
                cube.rotate(turned);
                cube.translateAwayFromPivotPoint(turned);
                for (var quad : cube.quads()) {
                    for (int i = 0; quad != null && i < quad.vertices().length; i++) {
                        var corner = quad.vertices()[i];
                        Vector3f place = new Vector3f(corner.posX(), corner.posY(), corner.posZ());
                        turned.last().pose().transformPosition(place);
                        corners.add(drawing.pose(name).transformPosition(place));
                    }
                }
                turned.popPose();
            }
        }
        assertTrue(corners.size() >= 8, "no cube in " + bones);
        return corners;
    }

    /**
     * Twenty seconds of weather that changes all the time, in steps of a tenth of a tick. The end
     * of a blade sweeps 0.8 block; the fastest stroke moves it by less than 0.03 in such a step.
     */
    @Test
    void theStrokeHasNoJumpWhenTheWeatherChangesAndEndsAtRest() throws IOException {
        List<WiperStroke.Weather> weather =
                List.of(
                        WiperStroke.Weather.RAIN,
                        WiperStroke.Weather.NONE,
                        WiperStroke.Weather.THUNDERSTORM,
                        WiperStroke.Weather.SNOW,
                        WiperStroke.Weather.THUNDERSTORM,
                        WiperStroke.Weather.NONE,
                        WiperStroke.Weather.RAIN);
        WiperAndDoorBones wipers = new WiperAndDoorBones();
        Drawing jeep = new Drawing(VehicleKind.JEEP, "jeep_open");
        Vector3f before = null;
        double longest = 0.0;
        for (int tick = 0; tick < 400; tick++) {
            wipers.tick(weather.get(tick / 23 % weather.size()));
            for (int part = 0; part < 10; part++) {
                Vector3f tip = tip(jeep, wipers, part / 10.0F);
                longest = before == null ? 0.0 : Math.max(longest, tip.distance(before));
                before = tip;
            }
        }
        assertTrue(longest < 0.03, "a step of " + longest);
        assertTrue(longest > 0.01, "the wipers did not run: " + longest);

        for (int tick = 0; tick < 40; tick++) {
            wipers.tick(WiperStroke.Weather.NONE);
        }
        assertPlace(0.096, 2.020, 0.445, tip(jeep, wipers, 0.0F));
        assertPlace(0.096, 2.020, 0.445, tip(jeep, wipers, 0.7F));
    }

    private static Vector3f tip(Drawing jeep, WiperAndDoorBones wipers, float partialTick)
            throws IOException {
        draw(jeep, frame(wipers, partialTick));
        return jeepTip(jeep, "wiper_left");
    }

    /** A vehicle comes into view in the middle of a storm: its wipers start from rest. */
    @Test
    void theWipersOfAVehicleThatComesIntoViewStartFromRest() throws IOException {
        WiperAndDoorBones wipers = new WiperAndDoorBones();
        Drawing jeep = new Drawing(VehicleKind.JEEP, "jeep_open");
        assertPlace(0.096, 2.020, 0.445, tip(jeep, wipers, 0.5F));
        wipers.tick(WiperStroke.Weather.THUNDERSTORM);
        assertPlace(0.096, 2.020, 0.445, tip(jeep, wipers, 0.0F));
        // One tick of a stroke of 14: 104 × (0.5 − 0.5 cos 25.7) = 5.1 degrees of 0.57 block.
        assertEquals(0.051, tip(jeep, wipers, 1.0F).distance(tip(jeep, wipers, 0.0F)), 0.002);
    }

    @Test
    void aThunderstormIsFasterThanRainAndSnowIsSlowInAnyWeather() {
        assertEquals(
                WiperStroke.Weather.NONE,
                WiperAndDoorBones.weather(Biome.Precipitation.NONE, true),
                "under a roof, in a desert");
        assertEquals(
                WiperStroke.Weather.RAIN,
                WiperAndDoorBones.weather(Biome.Precipitation.RAIN, false));
        assertEquals(
                WiperStroke.Weather.THUNDERSTORM,
                WiperAndDoorBones.weather(Biome.Precipitation.RAIN, true));
        assertEquals(
                WiperStroke.Weather.SNOW,
                WiperAndDoorBones.weather(Biome.Precipitation.SNOW, false));
        assertEquals(
                WiperStroke.Weather.SNOW,
                WiperAndDoorBones.weather(Biome.Precipitation.SNOW, true));
    }

    // ---- The doors ----

    /** The rear edge of a door goes away from the cab, and forward, by 70 degrees. */
    @Test
    void anOpenDoorStandsOutToItsOwnSide() throws IOException {
        Drawing truck = new Drawing(VehicleKind.TRUCK, "truck_fmtv");
        draw(truck, frame(0.0F, 0.0F, 0.0F));
        assertPlace(1.520, 2.462, -0.098, leftEdge(truck));
        assertPlace(-1.520, 2.462, -0.098, rightEdge(truck));

        draw(truck, frame(0.0F, 70.0F, 0.0F));
        assertPlace(2.558, 2.462, 0.604, leftEdge(truck));
        assertPlace(-1.520, 2.462, -0.098, rightEdge(truck));

        draw(truck, frame(0.0F, 0.0F, 70.0F));
        assertPlace(1.520, 2.462, -0.098, leftEdge(truck));
        assertPlace(-2.518, 2.462, 0.595, rightEdge(truck));
    }

    private static Vector3f leftEdge(Drawing truck) {
        return truck.place("door_left", 0.0178, 0.0049, 1.0922);
    }

    private static Vector3f rightEdge(Drawing truck) {
        return truck.place("door_right", -0.0039, 0.0585, 1.0587);
    }

    /**
     * The closing sound of the truck's door comes 25 ticks after the event, when the clip of the
     * opening ends. So the door opens in 4 ticks, stays for 17 and closes in 4.
     */
    @Test
    void aDoorIsClosedTwentyFiveTicksAfterItsEvent() {
        WiperAndDoorBones bones = new WiperAndDoorBones();
        bones.tick(WiperStroke.Weather.NONE);
        bones.event(null, VehicleEntity.EVENT_DOOR_LEFT);
        assertDoors(0.0, 0.0, bones, 1.0F);
        for (int tick = 1; tick <= 25; tick++) {
            bones.tick(WiperStroke.Weather.NONE);
            double left = doors(bones, 1.0F).x;
            if (tick == 2 || tick == 23) {
                assertEquals(35.0, left, 0.01, "tick " + tick);
            } else if (tick >= 4 && tick <= 21) {
                assertEquals(70.0, left, 0.01, "tick " + tick);
            } else if (tick < 25) {
                assertTrue(left > 0.0 && left < 70.0, "tick " + tick);
            }
            assertEquals(0.0F, doors(bones, 1.0F).y, "the other door");
        }
        assertDoors(0.0, 0.0, bones, 1.0F);

        bones.event(null, VehicleEntity.EVENT_DOOR_RIGHT);
        for (int tick = 0; tick < 4; tick++) {
            bones.tick(WiperStroke.Weather.NONE);
        }
        assertDoors(0.0, 70.0, bones, 1.0F);
    }

    /**
     * The Jeep has the swing of the truck. Its door is 1.32 blocks long and turns by 70 degrees.
     */
    @Test
    void aJeepDoorIsOpenFourTicksAfterItsEventAndShutAfterTwentyFive() throws IOException {
        for (String file : JEEPS) {
            Drawing jeep = new Drawing(VehicleKind.JEEP, file);
            WiperAndDoorBones bones = new WiperAndDoorBones();
            draw(jeep, frame(bones, 1.0F));
            assertPlace(1.05, 1.259, -0.956, rearEdge(jeep, "door_left"));
            assertPlace(-1.05, 1.259, -0.956, rearEdge(jeep, "door_right"));

            bones.event(null, VehicleEntity.EVENT_DOOR_LEFT);
            tickAndDraw(jeep, bones, 4);
            assertPlace(2.292, 1.259, -0.087, rearEdge(jeep, "door_left"));
            assertPlace(-1.05, 1.259, -0.956, rearEdge(jeep, "door_right"));

            tickAndDraw(jeep, bones, 20);
            assertTrue(rearEdge(jeep, "door_left").x > 1.06F, "tick 24");
            tickAndDraw(jeep, bones, 1);
            assertPlace(1.05, 1.259, -0.956, rearEdge(jeep, "door_left"));
        }
    }

    @Test
    void theRearRiderOpensTheDoorOfHisSide() throws IOException {
        Drawing jeep = new Drawing(VehicleKind.JEEP, "jeep_open");
        for (int seat = 2; seat < VehicleSpec.JEEP.seats().size(); seat++) {
            WiperAndDoorBones bones = new WiperAndDoorBones();
            bones.event(null, VehicleSeats.doorEvent(VehicleSpec.JEEP, seat));
            tickAndDraw(jeep, bones, 4);

            boolean isLeft = VehicleSpec.JEEP.seats().get(seat).left() > 0.0;
            assertEquals(isLeft ? 2.292 : 1.05, rearEdge(jeep, "door_left").x, CLOSE);
            assertEquals(isLeft ? -1.05 : -2.292, rearEdge(jeep, "door_right").x, CLOSE);
        }
    }

    private static void tickAndDraw(Drawing drawing, WiperAndDoorBones bones, int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            bones.tick(WiperStroke.Weather.NONE);
        }
        draw(drawing, frame(bones, 1.0F));
    }

    /** The door panel is 15.1 pixels of the file long. */
    private static Vector3f rearEdge(Drawing jeep, String door) {
        return jeep.place(door, 0, 0, 15.1 / 16.0);
    }

    @Test
    void aLandingOpensNoDoor() {
        WiperAndDoorBones bones = new WiperAndDoorBones();
        bones.event(null, VehicleEntity.EVENT_LANDING);
        bones.event(null, VehicleEntity.EVENT_BAD_LANDING);
        bones.tick(WiperStroke.Weather.NONE);
        assertDoors(0.0, 0.0, bones, 1.0F);
    }

    /** A second player gets in while the door closes, and a third while it is open. */
    @Test
    void aDoorOpensAgainFromWhereItIsAndNeverJumps() {
        WiperAndDoorBones bones = new WiperAndDoorBones();
        double before = 0.0;
        double longest = 0.0;
        for (int tick = 0; tick < 60; tick++) {
            if (tick == 0 || tick == 23 || tick == 30) {
                bones.event(null, VehicleEntity.EVENT_DOOR_LEFT);
            }
            bones.tick(WiperStroke.Weather.NONE);
            for (int part = 0; part < 10; part++) {
                double now = doors(bones, part / 10.0F).x;
                longest = Math.max(longest, Math.abs(now - before));
                before = now;
            }
            if (tick >= 24 && tick <= 46) {
                assertEquals(70.0, doors(bones, 1.0F).x, 0.01, "tick " + tick);
            }
            if (tick >= 50) {
                assertDoors(0.0, 0.0, bones, 1.0F);
            }
        }
        // The middle of the swing is the fastest: 70 degrees × 1.875 in 4 ticks.
        assertTrue(longest > 3.0 && longest < 3.4, "a step of " + longest);
    }

    private static void assertDoors(
            double left, double right, WiperAndDoorBones bones, float partialTick) {
        assertEquals(left, doors(bones, partialTick).x, 0.01, "left");
        assertEquals(right, doors(bones, partialTick).y, 0.01, "right");
    }

    private static Vector2f doors(WiperAndDoorBones bones, float partialTick) {
        return new Vector2f(frame(bones, partialTick).getGeckolibData(VehicleRenderKeys.DOORS));
    }

    // ---- Helpers ----

    private static EntityRenderState frame(WiperAndDoorBones bones, float partialTick) {
        EntityRenderState frame = VehicleBonesTest.frame(0b1111_1111_1111);
        bones.addRenderData(frame, partialTick);
        return frame;
    }

    private static EntityRenderState frame(float stroke, float leftDoor, float rightDoor) {
        EntityRenderState frame = VehicleBonesTest.frame(0b1111_1111_1111);
        frame.addGeckolibData(VehicleRenderKeys.WIPER, stroke);
        frame.addGeckolibData(VehicleRenderKeys.DOORS, new Vector2f(leftDoor, rightDoor));
        return frame;
    }

    /** Draws the main pass as {@link VehicleRenderer} does: first its own bones, then these. */
    private static void draw(Drawing drawing, EntityRenderState frame) {
        var pass = drawing.pass(frame);
        pass.addBoneUpdater((posed, bones) -> WiperAndDoorBones.apply(drawing.kind, posed, bones));
        pass.renderPosed(() -> pass.model().render(pass, null, 0, 0, -1));
    }

    private static void assertPlace(double left, double up, double ahead, Vector3f place) {
        assertEquals(left, place.x, CLOSE, "left");
        assertEquals(up, place.y, CLOSE, "up");
        assertEquals(ahead, place.z, CLOSE, "ahead");
    }
}
