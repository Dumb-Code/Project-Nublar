package net.dumbcode.projectnublar.client.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.client.vehicle.VehicleBonesTest.Drawing;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Where the beams of the headlights hang in the air, and how strong they are. */
class BeamLayerTest {
    private static final double CLOSE = 0.02;
    private static final int LEFT = 1;
    private static final int RIGHT = -1;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    /** At yaw 0 the nose looks to +z, and the left side is +x. */
    @Test
    void aBeamLeavesEachLampAndGoesTwentyTwoBlocksAhead() throws IOException {
        Beam jeep = new Beam(VehicleKind.JEEP, "jeep_soft_top", standing(VehicleKind.JEEP, 0.0));
        assertPlace(0.91, 1.43, 2.38, jeep.place(LEFT, 0.0F));
        assertPlace(-0.91, 1.43, 2.38, jeep.place(RIGHT, 0.0F));
        assertPlace(0.91, 1.43, 24.38, jeep.place(LEFT, 22.0F));

        Beam truck = new Beam(VehicleKind.TRUCK, "truck_fmtv", standing(VehicleKind.TRUCK, 0.0));
        assertPlace(1.18, 1.36, 1.37, truck.place(LEFT, 0.0F));
        assertPlace(-1.18, 1.36, 1.37, truck.place(RIGHT, 0.0F));
        assertPlace(-1.18, 1.36, 23.37, truck.place(RIGHT, 22.0F));
    }

    @Test
    void onAClimbTheBeamPointsUpWithTheRoad() throws IOException {
        Beam jeep = new Beam(VehicleKind.JEEP, "jeep_open", standing(VehicleKind.JEEP, 20.0));
        Vector3f way = jeep.place(LEFT, 22.0F).sub(jeep.place(LEFT, 0.0F));
        // 22 × sin 20 up and 22 × cos 20 ahead.
        assertPlace(0.0, 7.52, 20.67, way);
    }

    /**
     * The nose comes up by 3 degrees when the car pulls away: 1.2 blocks at the end of the beam.
     */
    @Test
    void theSpringsCarryTheLampAndDoNotSwingTheBeam() throws IOException {
        BodyMotion pullsAway = standing(VehicleKind.JEEP, 0.0);
        BodyMotion.Tick tick = VehicleBonesTest.standing();
        tick.count = 1;
        for (int i = 0; i < 6; i++) {
            tick.count++;
            tick.speed += 1.0;
            pullsAway.step(
                    VehicleKind.JEEP,
                    tick,
                    pose -> VehicleBonesTest.tilted(VehicleKind.JEEP, pose, 0.0, 0.0));
        }
        Beam jeep = new Beam(VehicleKind.JEEP, "jeep_open", pullsAway);
        Vector3f lamp = jeep.place(LEFT, 0.0F);
        assertTrue(lamp.y > 1.43 + 0.08, "the lamp stands at " + lamp.y);
        assertPlace(0.0, 0.0, 22.0, jeep.place(LEFT, 22.0F).sub(lamp));
    }

    @Test
    void theStripsGetWiderAndSinkOnTheirWay() {
        Corners corners = new Corners();
        BeamLayer.strips(16).render(new PoseStack().last(), corners);
        // Two strips of six pieces, each seen from both sides.
        assertEquals(2 * 6 * 2 * 4, corners.places.size());
        float widest = 0.0F;
        float highest = 0.0F;
        for (Vector3f corner : corners.places) {
            assertTrue(corner.z <= 0.0F && corner.z >= -22.0F, "ahead is −z: " + corner.z);
            float way = -corner.z / 22.0F;
            float half = 0.3F + 4.0F * way;
            float up = corner.y + 0.66F * way;
            boolean flat = Math.abs(up) < 1.0E-4F;
            assertEquals(half, flat ? Math.abs(corner.x) : Math.abs(up), 1.0E-4F);
            assertEquals(0.0F, flat ? up : corner.x, 1.0E-4F);
            widest = Math.max(widest, Math.abs(corner.x));
            highest = Math.max(highest, corner.y);
        }
        assertEquals(4.3F, widest, 1.0E-4F);
        assertEquals(4.3F - 0.66F, highest, 1.0E-4F);
        // Warm white, 16 of 255.
        assertEquals(0x10FFD98F, corners.colour);
    }

    @Test
    void theBeamShowsMoreInRainAndInSmoke() {
        assertEquals(16, BeamLayer.alpha(0.0F, false), "0.064 of 255");
        assertEquals(29, BeamLayer.alpha(1.0F, false), "0.115 of 255");
        int half = BeamLayer.alpha(0.5F, false);
        assertTrue(half > 21 && half < 24, "half way: " + half);
    }

    /** A pack makes the beam much brighter: with its full strength it was a streak on the road. */
    @Test
    void withAShaderPackTheBeamIsWeakerInClearAirAndInRain() {
        assertEquals(4, BeamLayer.alpha(0.0F, true), "0.27 of 0.064 of 255");
        assertEquals(7, BeamLayer.alpha(1.0F, true), "0.27 of 0.115 of 255");
    }

    @Test
    void theBeamIsBrightestAtTheLampAndClearAtItsEdges() {
        assertEquals(1.0, BeamLayer.strength(0.5, 0.0), 1.0E-9);
        assertEquals(0.25, BeamLayer.strength(0.25, 0.0), 1.0E-9);
        assertEquals(0.0, BeamLayer.strength(0.0, 0.0), 1.0E-9);
        assertEquals(0.0, BeamLayer.strength(1.0, 0.3), 1.0E-9);
        // 0.5 to the power of 1.6.
        assertEquals(0.3299, BeamLayer.strength(0.5, 0.5), 1.0E-4);
        assertEquals(0.0, BeamLayer.strength(0.5, 1.0), 1.0E-9);
    }

    /** Returns a vehicle that stands with its nose up by an angle. */
    private static BodyMotion standing(VehicleKind kind, double pitch) {
        BodyMotion motion = new BodyMotion();
        BodyMotion.Tick tick = VehicleBonesTest.standing();
        tick.count = 1;
        motion.step(kind, tick, pose -> VehicleBonesTest.tilted(kind, pose, pitch, 0.0));
        return motion;
    }

    private static void assertPlace(double left, double up, double ahead, Vector3f place) {
        assertEquals(left, place.x, CLOSE, "left");
        assertEquals(up, place.y, CLOSE, "up");
        assertEquals(ahead, place.z, CLOSE, "ahead");
    }

    /** The beams of a vehicle that is drawn with the pose of a body. */
    private static final class Beam {
        private final Drawing drawing;
        private final BeamLayer layer;
        private final BodyMotion.Pose pose;

        private Beam(VehicleKind kind, String file, BodyMotion motion) throws IOException {
            drawing = new Drawing(kind, file);
            layer = new BeamLayer(drawing.renderer, VehicleBones.of(kind));
            pose = motion.drawnPose(1.0F);
            EntityRenderState frame = VehicleBonesTest.frame(0b11_1111_1111);
            frame.addGeckolibData(VehicleRenderKeys.BODY_POSE, pose);
            drawing.draw(frame);
        }

        /** Returns the middle of a beam at a way from its lamp, without its sinking. */
        private Vector3f place(int side, float blocks) {
            PoseStack poses = new PoseStack();
            poses.last().pose().set(drawing.pose("body"));
            layer.putAtTheLamp(poses, pose, side);
            return poses.last().pose().transformPosition(0.0F, 0.0F, -blocks, new Vector3f());
        }
    }

    /** Notes the corners of the strips. */
    private static final class Corners implements VertexConsumer {
        private final List<Vector3f> places = new ArrayList<>();
        private int colour;

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            places.add(new Vector3f(x, y, z));
            return this;
        }

        @Override
        public VertexConsumer setColor(int argb) {
            colour = argb;
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            throw new UnsupportedOperationException();
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            return this;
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
            return this;
        }
    }
}
