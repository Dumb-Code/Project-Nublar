package net.dumbcode.projectnublar.client.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.client.vehicle.VehicleBonesTest.Drawing;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The arms of the driver, from his shoulders to the steering wheel. */
class DriverHandsLayerTest {
    private static final double CLOSE = 0.01;

    /**
     * An arm as it is drawn: x to the left of the vehicle's place, y up, z ahead of it.
     *
     * @param size how large each axis of the arm is against the arm of a player
     */
    private record Arm(Vector3f shoulder, Vector3f hand, Vector3f size) {}

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    /**
     * The steering wheel of the Jeep is 0.57 to the left and 1.76 up, that of the truck 0.69 and
     * 2.76. The hands hold it in its upper half, and the shoulders are where the driver sits.
     */
    @Test
    void bothArmsReachFromTheShouldersToTheRimOfTheWheel() throws IOException {
        for (PlayerModelType type : PlayerModelType.values()) {
            List<Arm> jeep = arms(VehicleKind.JEEP, "jeep_roll_bar", type, 0.0F, true, true);
            assertArm(jeep.get(0), 0.93, 1.37, -0.48, 0.738, 1.856, -0.038);
            assertArm(jeep.get(1), 0.21, 1.37, -0.48, 0.400, 1.856, -0.038);

            List<Arm> truck = arms(VehicleKind.TRUCK, "truck_fmtv", type, 0.0F, true, true);
            assertArm(truck.get(0), 1.04, 2.40, -0.05, 0.881, 2.871, 0.35);
            assertArm(truck.get(1), 0.34, 2.40, -0.05, 0.495, 2.871, 0.35);
        }
    }

    private static void assertArm(
            Arm arm, double left, double up, double ahead, double toLeft, double toUp, double to) {
        assertPoint(left, up, ahead, arm.shoulder());
        assertPoint(toLeft, toUp, to, arm.hand());
    }

    private static void assertPoint(double left, double up, double ahead, Vector3f point) {
        assertEquals(left, point.x, CLOSE, "left");
        assertEquals(up, point.y, CLOSE, "up");
        assertEquals(ahead, point.z, CLOSE, "ahead");
    }

    /** With the wheel full to the left the left hand goes down by 0.08 and the right one up. */
    @Test
    void theHandsGoALittleWayWithTheWheel() throws IOException {
        List<Arm> left = jeep(1.0F);
        assertPoint(0.763, 1.779, -0.038, left.get(0).hand());
        assertPoint(0.454, 1.917, -0.038, left.get(1).hand());
        List<Arm> right = jeep(-1.0F);
        assertPoint(0.683, 1.917, -0.038, right.get(0).hand());
        assertPoint(0.374, 1.779, -0.038, right.get(1).hand());
    }

    @Test
    void theArmsAre73PercentThickInAJeepAnd70InTheTruck() throws IOException {
        for (PlayerModelType type : PlayerModelType.values()) {
            assertThick(0.73, arms(VehicleKind.JEEP, "jeep_roll_bar", type, 0.0F, true, true));
            assertThick(0.73, arms(VehicleKind.JEEP, "jeep_soft_top", type, 0.0F, true, true));
            assertThick(0.73, arms(VehicleKind.JEEP, "jeep_open", type, 0.0F, true, true));
            assertThick(0.70, arms(VehicleKind.TRUCK, "truck_fmtv", type, 0.0F, true, true));
        }
    }

    /** The arms get longer and shorter with the wheel, but no thicker and no thinner. */
    @Test
    void theWidthIsTheSameAtFullLock() throws IOException {
        for (PlayerModelType type : PlayerModelType.values()) {
            for (float lock : new float[] {-1.0F, 1.0F}) {
                assertThick(0.73, arms(VehicleKind.JEEP, "jeep_roll_bar", type, lock, true, true));
                assertThick(0.70, arms(VehicleKind.TRUCK, "truck_fmtv", type, lock, true, true));
            }
        }
    }

    private static void assertThick(double share, List<Arm> arms) {
        assertEquals(2, arms.size());
        for (Arm arm : arms) {
            assertEquals(share, arm.size().x, 1.0E-4, "across");
            assertEquals(share, arm.size().z, 1.0E-4, "deep");
        }
    }

    @Test
    void aHandThatHoldsSomethingIsNotOnTheWheel() throws IOException {
        List<Arm> left =
                arms(VehicleKind.JEEP, "jeep_open", PlayerModelType.WIDE, 0.0F, true, false);
        assertEquals(1, left.size());
        assertTrue(left.getFirst().hand().x > 0.57F, "the left arm");
        List<Arm> right =
                arms(VehicleKind.JEEP, "jeep_open", PlayerModelType.WIDE, 0.0F, false, true);
        assertEquals(1, right.size());
        assertTrue(right.getFirst().hand().x < 0.57F, "the right arm");
    }

    @Test
    void nobodyElseHasArmsOnTheWheel() throws IOException {
        Drawing drawing = new Drawing(VehicleKind.JEEP, "jeep_open");
        assertEquals(List.of(), draw(drawing, VehicleBonesTest.frame(0b11_1111), 1.0F));
    }

    private static List<Arm> jeep(float lock) throws IOException {
        return arms(VehicleKind.JEEP, "jeep_roll_bar", PlayerModelType.WIDE, lock, true, true);
    }

    private static List<Arm> arms(
            VehicleKind kind,
            String file,
            PlayerModelType type,
            float lock,
            boolean left,
            boolean right)
            throws IOException {
        EntityRenderState frame = VehicleBonesTest.frame(0b11_1111_1111);
        PlayerSkin skin = DefaultPlayerSkin.getDefaultSkin();
        frame.addGeckolibData(
                DriverHandsLayer.SKIN, PlayerSkin.insecure(skin.body(), null, null, type));
        frame.addGeckolibData(DriverHandsLayer.LEFT_ARM, left);
        frame.addGeckolibData(DriverHandsLayer.RIGHT_ARM, right);
        frame.addGeckolibData(VehicleRenderKeys.LOCK, lock);
        // The middle of a slim arm is half a pixel beside its joint, that of a wide one a pixel.
        return draw(new Drawing(kind, file), frame, type == PlayerModelType.SLIM ? 0.5F : 1.0F);
    }

    /** Draws the layer in the order of GeckoLib and reads both ends of each arm. */
    private static List<Arm> draw(Drawing drawing, EntityRenderState frame, float middle) {
        DriverHandsLayer layer =
                new DriverHandsLayer(
                        drawing.renderer, VehicleBones.of(drawing.kind), model(false), model(true));
        var pass = drawing.pass(frame);
        layer.addPerBoneRender(pass, pass::addPerBoneRender);
        pass.captureModelRenderPose();
        SubmitNodeStorage tasks = new SubmitNodeStorage();
        drawing.renderer.submitPerBoneRenderTasks(pass, tasks);

        List<Arm> arms = new ArrayList<>();
        tasks.drainPhases(phase ->
                phase.sortInto((submit, _) -> {
                    var pose = ((ModelFeatureRenderer.Submit<?>) submit).pose();
                    // The first arm is the left one, when both are drawn.
                    float side = pose.pose().m30() > 0.57F ? middle : -middle;
                    arms.add(
                            new Arm(
                                    end(pose.pose(), side, -2.0F),
                                    end(pose.pose(), side, 10.0F),
                                    pose.pose().getScale(new Vector3f())));
                }));
        return arms;
    }

    /** An arm of the player model hangs from 2 pixels above its joint to 10 below it. */
    private static Vector3f end(Matrix4f pose, float side, float down) {
        return pose.transformPosition(side / 16.0F, down / 16.0F, 0.0F, new Vector3f());
    }

    private static PlayerModel model(boolean slim) {
        return new PlayerModel(
                LayerDefinition.create(PlayerModel.createMesh(CubeDeformation.NONE, slim), 64, 64)
                        .bakeRoot(),
                slim);
    }
}
